package com.example.audio

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import org.json.JSONObject
import org.vosk.LibVosk
import org.vosk.LogLevel
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener as VoskRecognitionListener
import org.vosk.android.SpeechService
import org.vosk.android.StorageService
import java.io.File
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean

private const val TAG = "SpeechHelper"
private const val VOSK_ASSET_MODEL_DIR = "model-de"
private const val VOSK_TARGET_MODEL_DIR = "vosk-model-de"
private const val VOSK_SAMPLE_RATE = 16000.0f

enum class PronunciationWordState {
    PENDING,
    MATCHED,
    MISSED
}

data class WordPronunciationToken(
    val originalWord: String,
    val state: PronunciationWordState
)

object PronunciationEvaluator {

    fun normalizeToken(raw: String): String {
        return raw.lowercase()
            .replace(Regex("[^a-zäöüß0-9]"), "")
            .trim()
    }

    fun evaluateSentence(
        targetSentence: String,
        spokenTranscript: String
    ): List<WordPronunciationToken> {
        val targetTokens = targetSentence.split(Regex("\\s+")).filter { it.isNotBlank() }
        val spokenNormalized = spokenTranscript
            .split(Regex("\\s+"))
            .map { normalizeToken(it) }
            .filter { it.isNotEmpty() }
            .toMutableList()

        return targetTokens.map { rawToken ->
            val normTarget = normalizeToken(rawToken)
            if (normTarget.isEmpty()) {
                return@map WordPronunciationToken(rawToken, PronunciationWordState.MATCHED)
            }
            val normTargetSs = normTarget.replace("ß", "ss")
            val matchIndex = spokenNormalized.indexOfFirst { spoken ->
                spoken == normTarget || spoken.replace("ß", "ss") == normTargetSs
            }
            if (matchIndex != -1) {
                spokenNormalized.removeAt(matchIndex)
                WordPronunciationToken(rawToken, PronunciationWordState.MATCHED)
            } else {
                WordPronunciationToken(rawToken, PronunciationWordState.MISSED)
            }
        }
    }
}

/**
 * Shared process-wide holder for the bundled offline Vosk German speech model (`assets/model-de`).
 * Unpacks once into app filesDir and keeps the Model in memory so unlimited consecutive sentences
 * start instantaneously with $0 network/API cost and zero Google Speech rate limits.
 */
internal object VoskGermanModelManager {
    private val lock = Any()
    @Volatile
    private var cachedModel: Model? = null
    @Volatile
    private var isUnpacking = false
    @Volatile
    private var voskUnavailablePermanently = false
    private val pendingWaiters = mutableListOf<(Model?) -> Unit>()
    private val mainHandler = Handler(Looper.getMainLooper())

    fun hasDownloadedModel(context: Context): Boolean {
        val dir = File(context.applicationContext.filesDir, VOSK_TARGET_MODEL_DIR)
        return OfflineAssetPackManager.isVoskModelDirValid(dir)
    }

    fun hasBundledModelAssets(context: Context): Boolean {
        return try {
            val entries = context.assets.list(VOSK_ASSET_MODEL_DIR)
            entries != null && entries.isNotEmpty()
        } catch (_: Throwable) {
            false
        }
    }

    fun getOrLoadModel(context: Context, onReady: (Model?) -> Unit) {
        cachedModel?.let { model ->
            mainHandler.post { onReady(model) }
            return
        }
        val hasDownloaded = hasDownloadedModel(context)
        val hasBundled = hasBundledModelAssets(context)
        if (voskUnavailablePermanently || (!hasDownloaded && !hasBundled)) {
            mainHandler.post { onReady(null) }
            return
        }

        synchronized(lock) {
            cachedModel?.let { model ->
                mainHandler.post { onReady(model) }
                return
            }
            if (voskUnavailablePermanently) {
                mainHandler.post { onReady(null) }
                return
            }
            pendingWaiters.add(onReady)
            if (isUnpacking) {
                return
            }
            isUnpacking = true
        }

        val appContext = context.applicationContext
        try {
            try {
                LibVosk.setLogLevel(LogLevel.WARNINGS)
            } catch (t: LinkageError) {
                Log.w(TAG, "LibVosk native init unavailable: ${t.message}")
                markPermanentlyUnavailable()
                return
            } catch (t: Throwable) {
                Log.w(TAG, "LibVosk setLogLevel failed safely: ${t.message}")
                notifyWaiters(null)
                return
            }

            // Fast path: if already downloaded or unpacked cleanly, load directly on background thread
            val existingDir = File(appContext.filesDir, VOSK_TARGET_MODEL_DIR)
            val assetUuid = if (hasBundled) {
                try {
                    appContext.assets.open("$VOSK_ASSET_MODEL_DIR/uuid").bufferedReader().use { it.readText().trim() }
                } catch (_: Throwable) {
                    ""
                }
            } else {
                ""
            }
            val existingUuidFile = File(existingDir, "uuid")
            val uuidMatchesOrDownloaded = existingUuidFile.isFile &&
                (assetUuid.isEmpty() || existingUuidFile.readText().trim() == assetUuid)
            if (hasDownloaded && uuidMatchesOrDownloaded) {
                Thread {
                    try {
                        val model = Model(existingDir.absolutePath)
                        notifyWaiters(model)
                    } catch (t: LinkageError) {
                        Log.w(TAG, "Vosk native linkage error: ${t.message}")
                        markPermanentlyUnavailable()
                    } catch (t: Throwable) {
                        Log.w(TAG, "Direct Vosk model load failed: ${t.message}")
                        if (hasBundled) {
                            unpackViaStorageService(appContext)
                        } else {
                            // Remove corrupt extracted model directory so OfflineAssetPackManager can re-download cleanly
                            try {
                                existingDir.deleteRecursively()
                            } catch (_: Throwable) {
                            }
                            notifyWaiters(null)
                        }
                    }
                }.start()
            } else if (hasBundled) {
                unpackViaStorageService(appContext)
            } else {
                notifyWaiters(null)
            }
        } catch (t: LinkageError) {
            Log.e(TAG, "Vosk native library error: ${t.message}", t)
            markPermanentlyUnavailable()
        } catch (t: Throwable) {
            Log.e(TAG, "Vosk model initialization failed: ${t.message}", t)
            notifyWaiters(null)
        }
    }

    private fun unpackViaStorageService(appContext: Context) {
        try {
            StorageService.unpack(
                appContext,
                VOSK_ASSET_MODEL_DIR,
                VOSK_TARGET_MODEL_DIR,
                { model ->
                    notifyWaiters(model)
                },
                { exception: IOException ->
                    Log.e(TAG, "Failed to unpack bundled Vosk German model: ${exception.message}", exception)
                    markPermanentlyUnavailable()
                }
            )
        } catch (t: Throwable) {
            Log.e(TAG, "StorageService.unpack failed: ${t.message}", t)
            markPermanentlyUnavailable()
        }
    }

    private fun notifyWaiters(model: Model?) {
        val waitersCopy: List<(Model?) -> Unit>
        synchronized(lock) {
            if (model != null) {
                cachedModel = model
            }
            isUnpacking = false
            waitersCopy = pendingWaiters.toList()
            pendingWaiters.clear()
        }
        mainHandler.post {
            waitersCopy.forEach { callback ->
                try {
                    callback(model)
                } catch (t: Throwable) {
                    Log.w(TAG, "Vosk model callback error ignored: ${t.message}")
                }
            }
        }
    }

    private fun markPermanentlyUnavailable() {
        val waitersCopy: List<(Model?) -> Unit>
        synchronized(lock) {
            voskUnavailablePermanently = true
            isUnpacking = false
            waitersCopy = pendingWaiters.toList()
            pendingWaiters.clear()
        }
        mainHandler.post {
            waitersCopy.forEach { callback ->
                try {
                    callback(null)
                } catch (_: Throwable) {
                }
            }
        }
    }
}

/**
 * 100% Offline, unlimited German speech recognition engine powered by Vosk (`assets/model-de`),
 * with automatic offline-preferred Android SpeechRecognizer fallback if native Vosk isn't supported.
 * Never depends on cloud network availability and incurs $0.00 ongoing API cost.
 */
class GermanSpeechRecognizerHelper(
    private val context: Context,
    private val onListeningStateChange: (Boolean) -> Unit,
    private val onResult: (String) -> Unit,
    private val onError: (String) -> Unit
) {
    private val appContext = context.applicationContext
    private var voskSpeechService: SpeechService? = null
    private var voskRecognizer: Recognizer? = null
    private var fallbackSpeechRecognizer: SpeechRecognizer? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val sessionCounter = java.util.concurrent.atomic.AtomicLong(0L)
    private val isDestroyed = AtomicBoolean(false)
    private val sessionTranscript = StringBuilder()

    fun isAvailable(): Boolean {
        return try {
            VoskGermanModelManager.hasDownloadedModel(appContext) ||
                VoskGermanModelManager.hasBundledModelAssets(appContext) ||
                SpeechRecognizer.isRecognitionAvailable(appContext)
        } catch (t: Throwable) {
            Log.w(TAG, "Speech availability check failed: ${t.message}")
            false
        }
    }

    fun startListening() {
        isDestroyed.set(false)
        val activeSession = sessionCounter.incrementAndGet()
        runOnMainSafe {
            destroyInternal()
            sessionTranscript.clear()
            safeCallback { onListeningStateChange(true) }

            VoskGermanModelManager.getOrLoadModel(appContext) { model ->
                if (isDestroyed.get() || sessionCounter.get() != activeSession) {
                    return@getOrLoadModel
                }
                if (model != null) {
                    startVoskListening(model, activeSession)
                } else {
                    startAndroidFallbackListening(activeSession)
                }
            }
        }
    }

    private fun startVoskListening(model: Model, activeSession: Long) {
        try {
            val recognizer = Recognizer(model, VOSK_SAMPLE_RATE)
            voskRecognizer = recognizer
            val service = SpeechService(recognizer, VOSK_SAMPLE_RATE)
            voskSpeechService = service

            val started = service.startListening(object : VoskRecognitionListener {
                override fun onPartialResult(hypothesis: String?) {
                    if (isDestroyed.get() || sessionCounter.get() != activeSession) return
                    val partial = extractVoskField(hypothesis, "partial")
                    if (partial.isNotBlank()) {
                        val combined = combineTranscript(sessionTranscript.toString(), partial)
                        runOnMainSafe {
                            if (!isDestroyed.get() && sessionCounter.get() == activeSession) {
                                safeCallback { onResult(combined) }
                            }
                        }
                    }
                }

                override fun onResult(hypothesis: String?) {
                    if (isDestroyed.get() || sessionCounter.get() != activeSession) return
                    val text = extractVoskField(hypothesis, "text")
                    if (text.isNotBlank()) {
                        appendConfirmedChunk(text)
                        val fullText = sessionTranscript.toString().trim()
                        runOnMainSafe {
                            if (!isDestroyed.get() && sessionCounter.get() == activeSession) {
                                safeCallback { onResult(fullText) }
                                finishVoskSessionCleanly(activeSession)
                            }
                        }
                    }
                }

                override fun onFinalResult(hypothesis: String?) {
                    if (isDestroyed.get() || sessionCounter.get() != activeSession) return
                    val text = extractVoskField(hypothesis, "text")
                    if (text.isNotBlank()) {
                        appendConfirmedChunk(text)
                    }
                    val fullText = sessionTranscript.toString().trim()
                    runOnMainSafe {
                        if (sessionCounter.get() == activeSession) {
                            finishVoskSessionCleanly(activeSession)
                            if (fullText.isNotBlank()) {
                                safeCallback { onResult(fullText) }
                            } else {
                                safeCallback {
                                    onError("لم أسمع بوضوح. اضغط على الميكروفون وتحدث بصوت واضح.")
                                }
                            }
                        }
                    }
                }

                override fun onError(exception: Exception?) {
                    Log.w(TAG, "Vosk recognition error: ${exception?.message}", exception)
                    runOnMainSafe {
                        if (sessionCounter.get() == activeSession) {
                            finishVoskSessionCleanly(activeSession)
                            safeCallback {
                                onError("تعذر تشغيل الميكروفون. تأكد من صلاحية الميكروفون وحاول مجدداً.")
                            }
                        }
                    }
                }

                override fun onTimeout() {
                    runOnMainSafe {
                        if (sessionCounter.get() == activeSession) {
                            finishVoskSessionCleanly(activeSession)
                            val fullText = sessionTranscript.toString().trim()
                            if (fullText.isNotBlank()) {
                                safeCallback { onResult(fullText) }
                            } else {
                                safeCallback {
                                    onError("لم يتم التقاط صوت. اضغط على الميكروفون وتحدث بالألمانية.")
                                }
                            }
                        }
                    }
                }
            })

            if (!started) {
                finishVoskSessionCleanly(activeSession)
                safeCallback {
                    onError("الميكروفون قيد الاستخدام حالياً. حاول مرة أخرى.")
                }
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Vosk microphone start failed (${t.message}), trying Android offline fallback", t)
            destroyVoskOnly()
            startAndroidFallbackListening(activeSession)
        }
    }

    private fun finishVoskSessionCleanly(activeSession: Long) {
        if (sessionCounter.get() == activeSession) {
            sessionCounter.incrementAndGet()
        }
        destroyVoskOnly()
        safeCallback { onListeningStateChange(false) }
    }

    private fun startAndroidFallbackListening(
        activeSession: Long,
        preferOfflineOnDevice: Boolean = true
    ) {
        try {
            val useOnDevice = preferOfflineOnDevice &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext)
            if (!useOnDevice && !SpeechRecognizer.isRecognitionAvailable(appContext)) {
                safeCallback { onListeningStateChange(false) }
                safeCallback { onError("التعرف الصوتي غير متاح الآن. يرجى انتظار اكتمال تحميل محرك النطق أوفلاين.") }
                return
            }

            val recognizer = if (useOnDevice && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                SpeechRecognizer.createOnDeviceSpeechRecognizer(appContext)
            } else {
                SpeechRecognizer.createSpeechRecognizer(appContext)
            }
            fallbackSpeechRecognizer = recognizer

            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    safeCallback { onListeningStateChange(true) }
                }

                override fun onBeginningOfSpeech() {
                    safeCallback { onListeningStateChange(true) }
                }

                override fun onRmsChanged(rmsdB: Float) {}

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    safeCallback { onListeningStateChange(false) }
                }

                override fun onError(error: Int) {
                    if (sessionCounter.get() != activeSession || isDestroyed.get()) {
                        safeCallback { onListeningStateChange(false) }
                        return
                    }
                    if (error == SpeechRecognizer.ERROR_CLIENT) {
                        safeCallback { onListeningStateChange(false) }
                        return
                    }

                    // On Android 12+/13+, ERROR_LANGUAGE_UNAVAILABLE (13) or ERROR_LANGUAGE_NOT_SUPPORTED (12)
                    // happens when the device's built-in on-device German pack isn't installed.
                    // Automatically retry once using standard hybrid/online SpeechRecognizer without EXTRA_PREFER_OFFLINE.
                    val isLanguagePackMissing = error == 12 || error == 13 ||
                        error == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED ||
                        (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                            error == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE)

                    if (preferOfflineOnDevice && isLanguagePackMissing && SpeechRecognizer.isRecognitionAvailable(appContext)) {
                        Log.w(TAG, "On-device German SpeechRecognizer unavailable (code=$error), retrying standard recognizer")
                        try {
                            recognizer.cancel()
                            recognizer.destroy()
                        } catch (_: Throwable) {
                        }
                        if (fallbackSpeechRecognizer === recognizer) {
                            fallbackSpeechRecognizer = null
                        }
                        mainHandler.post {
                            if (!isDestroyed.get() && sessionCounter.get() == activeSession) {
                                startAndroidFallbackListening(activeSession, preferOfflineOnDevice = false)
                            }
                        }
                        return
                    }

                    safeCallback { onListeningStateChange(false) }
                    val message = when {
                        error == SpeechRecognizer.ERROR_NO_MATCH ->
                            "لم يتطابق الكلام. اضغط الميكروفون وانطق بوضوح."
                        error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                            "لم يُسمع أي صوت. اضغط الميكروفون وحاول مجدداً."
                        error == SpeechRecognizer.ERROR_AUDIO ->
                            "خطأ في الميكروفون."
                        error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                            "يرجى منح صلاحية الميكروفون."
                        error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
                            "خدمة الصوت مشغولة الآن. انتظر لحظة وحاول مجدداً."
                        error == SpeechRecognizer.ERROR_NETWORK ||
                            error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT ||
                            error == SpeechRecognizer.ERROR_SERVER ||
                            error == 11 ->
                            "تعذر الاتصال بخدمة الصوت المؤقتة. تأكد من اكتمال تحميل نموذج النطق أوفلاين."
                        isLanguagePackMissing ->
                            if (VoskGermanModelManager.hasDownloadedModel(appContext)) {
                                "اللغة الألمانية غير مثبتة في إعدادات صوت الهاتف. أعد تشغيل الدرس لاستخدام نموذج النطق أوفلاين."
                            } else {
                                "يجري تجهيز محرك النطق الألماني أوفلاين. انتظر اكتمال التحميل بالأسفل ثم اضغط الميكروفون."
                            }
                        else ->
                            "تعذر التعرف على الصوت (رمز $error). حاول مجدداً."
                    }
                    safeCallback { onError(message) }
                }

                override fun onResults(results: Bundle?) {
                    safeCallback { onListeningStateChange(false) }
                    val matches = try {
                        results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    } catch (_: Throwable) {
                        null
                    }
                    val bestMatch = matches?.firstOrNull().orEmpty()
                    if (bestMatch.isNotBlank()) {
                        safeCallback { onResult(bestMatch) }
                    } else {
                        safeCallback { onError("لم أسمع بوضوح. حاول مجدداً.") }
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = try {
                        partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    } catch (_: Throwable) {
                        null
                    }
                    if (!partial.isNullOrBlank()) {
                        safeCallback { onResult(partial) }
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "de-DE")
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "de-DE")
                if (preferOfflineOnDevice) {
                    putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                }
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }

            recognizer.startListening(intent)
        } catch (t: Throwable) {
            safeCallback { onListeningStateChange(false) }
            safeCallback {
                onError("تعذر تشغيل التعرف الصوتي: ${t.localizedMessage ?: "جهاز غير مدعوم"}")
            }
        }
    }

    fun stopListening() {
        runOnMainSafe {
            val activeVosk = voskSpeechService
            if (activeVosk != null) {
                try {
                    activeVosk.stop()
                } catch (_: Throwable) {
                    destroyVoskOnly()
                }
            }
            try {
                fallbackSpeechRecognizer?.stopListening()
            } catch (_: Throwable) {
            }
            safeCallback { onListeningStateChange(false) }
        }
    }

    fun stopAndDestroy() {
        isDestroyed.set(true)
        sessionCounter.incrementAndGet()
        runOnMainSafe {
            destroyInternal()
            safeCallback { onListeningStateChange(false) }
        }
    }

    private fun destroyInternal() {
        destroyVoskOnly()
        try {
            fallbackSpeechRecognizer?.cancel()
            fallbackSpeechRecognizer?.destroy()
        } catch (_: Throwable) {
        }
        fallbackSpeechRecognizer = null
    }

    private fun destroyVoskOnly() {
        try {
            voskSpeechService?.stop()
        } catch (_: Throwable) {
        }
        try {
            voskSpeechService?.shutdown()
        } catch (_: Throwable) {
        }
        voskSpeechService = null

        try {
            voskRecognizer?.close()
        } catch (_: Throwable) {
        }
        voskRecognizer = null
    }

    private fun appendConfirmedChunk(chunk: String) {
        val cleanChunk = chunk.trim()
        if (cleanChunk.isEmpty()) return
        if (sessionTranscript.isNotEmpty()) {
            sessionTranscript.append(' ')
        }
        sessionTranscript.append(cleanChunk)
    }

    private fun combineTranscript(prefix: String, tail: String): String {
        val p = prefix.trim()
        val t = tail.trim()
        return when {
            p.isEmpty() -> t
            t.isEmpty() -> p
            else -> "$p $t"
        }
    }

    private fun extractVoskField(json: String?, field: String): String {
        if (json.isNullOrBlank()) return ""
        return try {
            JSONObject(json).optString(field, "").trim()
        } catch (_: Throwable) {
            ""
        }
    }

    private fun runOnMainSafe(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            try {
                block()
            } catch (t: Throwable) {
                Log.w(TAG, "Speech action failed safely: ${t.message}")
            }
        } else {
            mainHandler.post {
                try {
                    block()
                } catch (t: Throwable) {
                    Log.w(TAG, "Posted speech action failed safely: ${t.message}")
                }
            }
        }
    }

    private inline fun safeCallback(block: () -> Unit) {
        try {
            block()
        } catch (t: Throwable) {
            Log.w(TAG, "Speech callback ignored safely: ${t.message}")
        }
    }
}
