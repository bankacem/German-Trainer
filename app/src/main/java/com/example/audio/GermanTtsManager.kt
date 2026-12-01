package com.example.audio

import android.content.Context
import android.content.res.AssetFileDescriptor
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong

private const val TAG = "GermanStudioAudio"
private const val PREFS_NAME = "german_studio_audio_prefs"
private const val KEY_VOICE_NAME = "studio_voice_name"
private const val DEFAULT_VOICE_NAME = "Seraphina"
private const val OFFLINE_PACKS_DIR = "offline_packs"
private const val BUNDLED_AUDIO_DIR = "audio"
private const val BUNDLED_AUDIO_PAK = "german_audio.pak"
private const val BUNDLED_AUDIO_IDX = "german_audio.idx"

val STUDIO_VOICE_OPTIONS = listOf(
    "Seraphina" to "صوت نسائي دافئ (أوفلاين)"
)

internal fun buildGermanStudioTtsPrompt(speechText: String): String {
    return """
        Synthesize speech for the performance defined below.

        Profile: Native German language coach in a quiet recording studio. Speak standard Hochdeutsch clearly, warmly, and naturally with authentic native pronunciation.
        Scene: High-clarity studio German pronunciation recording for language learners.

        #### TRANSCRIPT
        $speechText
    """.trimIndent()
}

/**
 * 100% $0-cost, instant-playback German audio engine:
 * 1) Plays pre-recorded studio German `.ogg` audio from the bundled single-file pack
 *    (`assets/german_audio.pak` + `german_audio.idx`) or `assets/audio/` for all curriculum words,
 *    sentences, dialogues, and exam prompts (works offline with zero API calls).
 * 2) Checks local disk cache for any previously cached custom clips.
 * 3) Falls back cleanly to Android's zero-cost on-device `TextToSpeech` (de-DE) for dynamic user
 *    text or live Lukas AI chat replies — guaranteeing $0.00 ongoing cloud TTS billing.
 */
class GermanTtsManager(private val context: Context) {

    private val appContext = context.applicationContext
    private val playbackRequestCounter = AtomicLong(0L)
    private val packIndexLock = Any()

    @Volatile
    private var packIndex: Map<String, Pair<Long, Long>>? = null

    private var mediaPlayer: MediaPlayer? = null
    private var localTts: TextToSpeech? = null
    private var localTtsReady = false
    private var localTtsInitializing = false
    private var pendingLocalSpeech: Pair<String, Float>? = null

    @Volatile
    var packStateProvider: (() -> PackDownloadState)? = null

    @Volatile
    var onRequestAudioPackDownload: (() -> Unit)? = null

    private val prefs by lazy {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val _selectedVoice = MutableStateFlow(loadSavedVoice())
    val selectedVoice: StateFlow<String> = _selectedVoice.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isSynthesizing = MutableStateFlow(false)
    val isSynthesizing: StateFlow<Boolean> = _isSynthesizing.asStateFlow()

    private val _audioError = MutableStateFlow<String?>(null)
    val audioError: StateFlow<String?> = _audioError.asStateFlow()

    private val _currentRate = MutableStateFlow(1.0f)
    val currentRate: StateFlow<Float> = _currentRate.asStateFlow()

    private val voiceCacheDir: File by lazy {
        // Purge any legacy v2 cache (which may contain older male/mixed voices on existing devices)
        try {
            File(appContext.filesDir, "german_voice_cache_v2").takeIf { it.exists() }?.deleteRecursively()
        } catch (_: Throwable) {
        }
        File(appContext.filesDir, "german_voice_cache_v3_female").apply {
            if (!exists()) mkdirs()
        }
    }

    private fun loadSavedVoice(): String {
        return try {
            val saved = prefs.getString(KEY_VOICE_NAME, DEFAULT_VOICE_NAME)
            if (STUDIO_VOICE_OPTIONS.any { it.first == saved }) saved!! else DEFAULT_VOICE_NAME
        } catch (_: Throwable) {
            DEFAULT_VOICE_NAME
        }
    }

    fun setStudioVoice(voiceName: String) {
        val valid = STUDIO_VOICE_OPTIONS.firstOrNull { it.first == voiceName }?.first ?: return
        _selectedVoice.value = valid
        try {
            prefs.edit().putString(KEY_VOICE_NAME, valid).apply()
        } catch (_: Throwable) {
        }
    }

    fun hasStudioAudio(text: String): Boolean {
        return try {
            cleanForSpeech(text).isNotBlank()
        } catch (_: Throwable) {
            false
        }
    }

    fun setSpeechRate(rate: Float) {
        _currentRate.value = rate.coerceIn(0.5f, 1.5f)
    }

    fun clearAudioError() {
        _audioError.value = null
    }

    /**
     * Plays crystal-clear German audio at $0 cost:
     * 1) Instant playback from pre-recorded bundled `assets/german_audio.pak` (or `assets/audio/`)
     * 2) Local persistent cache if already stored
     * 3) Zero-cost on-device Android `TextToSpeech` (de-DE) for dynamic user/AI text
     */
    fun speak(text: String, rate: Float? = null) {
        try {
            val speechText = cleanForSpeech(text)
            if (speechText.isBlank()) return
            val targetRate = (rate ?: _currentRate.value).coerceIn(0.5f, 1.5f)
            playbackRequestCounter.incrementAndGet()
            _audioError.value = null
            _isSynthesizing.value = false

            val key = bundledAssetKey(speechText)

            // 1) Bundled or downloaded single-file studio audio pack (.pak)
            val currentIndex = getPackIndex()
            val packSlice = currentIndex[key]
            if (packSlice != null) {
                playBundledPackSlice(key, packSlice.first, packSlice.second, targetRate)
                return
            }

            // 1b) Individual bundled asset fallback if present
            val assetPath = findBundledAudioAssetPath(key)
            if (assetPath != null) {
                playBundledAssetAudio(assetPath, targetRate)
                return
            }

            // 2) Previously cached local disk clip
            val cachedFile = findAnyCachedFile(speechText)
            if (cachedFile != null) {
                playAudioFile(cachedFile, targetRate)
                return
            }

            // 3) Do NOT silently fall back to robotic phone TTS if the Seraphina offline pack isn't ready yet
            if (currentIndex.isEmpty()) {
                stopPlaybackEngines()
                _isSpeaking.value = false
                when (val packState = packStateProvider?.invoke()) {
                    is PackDownloadState.Downloading -> {
                        _audioError.value =
                            "جاري تحميل الصوت النسائي الاحترافي (${packState.progressPercent}%)... انتظر لحظة."
                    }
                    is PackDownloadState.NeedsDownload,
                    is PackDownloadState.Error -> {
                        onRequestAudioPackDownload?.invoke()
                        _audioError.value =
                            "جاري تحميل الصوت النسائي الاحترافي (22 MB) لأول مرة... تحقق من الإنترنت."
                    }
                    else -> {
                        onRequestAudioPackDownload?.invoke()
                        _audioError.value =
                            "حزمة الصوت الاحترافي قيد التجهيز، يرجى الانتظار قليلاً."
                    }
                }
                return
            }

            // 4) Free on-device Android TextToSpeech (de-DE) ONLY for dynamic custom/chat texts once studio pack is ready
            speakWithLocalAndroidTts(speechText, targetRate)
        } catch (t: Throwable) {
            _isSynthesizing.value = false
            _isSpeaking.value = false
            Log.e(TAG, "Safe speak error handled", t)
        }
    }

    /**
     * No-op: curriculum audio is pre-bundled inside assets/german_audio.pak so no network pre-fetching is needed.
     */
    fun prefetchTexts(texts: List<String>) {
        // Pre-recorded studio clips are already bundled offline at zero API cost.
    }

    private fun bundledAssetKey(speechText: String): String {
        return WavAudioUtils.cacheKeyForText(speechText)
    }

    fun reloadPackIndex() {
        synchronized(packIndexLock) {
            packIndex = null
        }
    }

    private fun localPackIdxFile(): File = File(File(appContext.filesDir, OFFLINE_PACKS_DIR), BUNDLED_AUDIO_IDX)

    private fun localPackPakFile(): File = File(File(appContext.filesDir, OFFLINE_PACKS_DIR), BUNDLED_AUDIO_PAK)

    private fun hasValidDownloadedAudioPack(): Boolean {
        val pak = localPackPakFile()
        val idx = localPackIdxFile()
        return pak.isFile && pak.length() > 100_000L && idx.isFile && idx.length() > 1_000L
    }

    private fun parseIndexStream(
        lines: Sequence<String>,
        into: MutableMap<String, Pair<Long, Long>>
    ) {
        lines.forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isNotEmpty()) {
                val parts = line.split(' ')
                if (parts.size == 3) {
                    val key = parts[0]
                    val offset = parts[1].toLongOrNull()
                    val length = parts[2].toLongOrNull()
                    if (key.isNotEmpty() && offset != null && length != null && length > 0L) {
                        into[key] = offset to length
                    }
                }
            }
        }
    }

    private fun getPackIndex(): Map<String, Pair<Long, Long>> {
        packIndex?.let { return it }
        synchronized(packIndexLock) {
            packIndex?.let { return it }
            val loaded = mutableMapOf<String, Pair<Long, Long>>()
            if (hasValidDownloadedAudioPack()) {
                try {
                    localPackIdxFile().bufferedReader().useLines { lines ->
                        parseIndexStream(lines, loaded)
                    }
                } catch (t: Throwable) {
                    Log.w(TAG, "Failed reading downloaded audio pack index: ${t.message}")
                    loaded.clear()
                }
            }
            if (loaded.isEmpty()) {
                try {
                    appContext.assets.open(BUNDLED_AUDIO_IDX).bufferedReader().useLines { lines ->
                        parseIndexStream(lines, loaded)
                    }
                } catch (t: Throwable) {
                    Log.w(TAG, "No bundled audio pack index loaded: ${t.message}")
                }
            }
            if (loaded.isNotEmpty()) {
                packIndex = loaded
            }
            return loaded
        }
    }

    private fun playBundledPackSlice(
        key: String,
        offset: Long,
        length: Long,
        rate: Float
    ) {
        stopPlaybackEngines()
        val localPak = localPackPakFile()
        if (hasValidDownloadedAudioPack() && offset >= 0L && length > 0L && offset + length <= localPak.length()) {
            try {
                val clipFile = File(appContext.cacheDir, "clip_$key.ogg")
                val ready = if (clipFile.isFile && clipFile.length() == length && hasOggHeader(clipFile)) {
                    true
                } else {
                    extractPackSliceToFile(localPak, offset, length, clipFile).also { ok ->
                        if (ok) trimClipCacheIfNeeded()
                    }
                }
                if (ready) {
                    playAudioFile(clipFile, rate)
                    return
                }
            } catch (localErr: Throwable) {
                Log.w(TAG, "Local pack slice extraction failed for '$key': ${localErr.message}")
            }
        }

        var afd: AssetFileDescriptor? = null
        try {
            afd = appContext.assets.openFd(BUNDLED_AUDIO_PAK)
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(afd.fileDescriptor, afd.startOffset + offset, length)
            }
            afd.close()
            afd = null
            startConfiguredPlayer(player, rate)
        } catch (fdError: Throwable) {
            try {
                afd?.close()
            } catch (_: Throwable) {
            }
            // Fallback if pack was compressed by packaging tool: copy only the requested slice once
            try {
                val tmpFile = File(appContext.cacheDir, "clip_$key.ogg")
                if (!tmpFile.exists() || tmpFile.length() != length) {
                    appContext.assets.open(BUNDLED_AUDIO_PAK).use { input ->
                        var remainingSkip = offset
                        while (remainingSkip > 0) {
                            val skipped = input.skip(remainingSkip)
                            if (skipped <= 0) break
                            remainingSkip -= skipped
                        }
                        val buffer = ByteArray(length.toInt())
                        var totalRead = 0
                        while (totalRead < buffer.size) {
                            val n = input.read(buffer, totalRead, buffer.size - totalRead)
                            if (n <= 0) break
                            totalRead += n
                        }
                        tmpFile.outputStream().use { out ->
                            out.write(buffer, 0, totalRead)
                        }
                    }
                }
                playAudioFile(tmpFile, rate)
            } catch (t: Throwable) {
                Log.e(TAG, "Failed playing pack audio '$key': ${t.message}", t)
                _isSpeaking.value = false
                _audioError.value = "تعذر تشغيل المقطع الصوتي."
                releaseMediaPlayer()
            }
        }
    }

    private fun trimClipCacheIfNeeded() {
        try {
            val clips = appContext.cacheDir.listFiles { _, name ->
                name.startsWith("clip_") && name.endsWith(".ogg")
            } ?: return
            if (clips.size > 600) {
                clips.sortedBy { it.lastModified() }
                    .take(clips.size - 450)
                    .forEach { it.delete() }
            }
        } catch (_: Throwable) {
        }
    }

    private fun findBundledAudioAssetPath(key: String): String? {
        val candidates = listOf(
            "$BUNDLED_AUDIO_DIR/$key.ogg",
            "$BUNDLED_AUDIO_DIR/$key.mp3",
            "$BUNDLED_AUDIO_DIR/$key.wav"
        )
        for (path in candidates) {
            try {
                appContext.assets.openFd(path).use {
                    return path
                }
            } catch (_: Throwable) {
                try {
                    appContext.assets.open(path).use {
                        return path
                    }
                } catch (_: Throwable) {
                }
            }
        }
        return null
    }

    private fun findAnyCachedFile(speechText: String): File? {
        return try {
            val cacheKey = WavAudioUtils.cacheKeyForText("v3|${_selectedVoice.value}|$speechText")
            listOf("wav", "mp3", "ogg", "m4a")
                .map { ext -> File(voiceCacheDir, "$cacheKey.$ext") }
                .firstOrNull { it.exists() && it.length() > 44L }
        } catch (_: Throwable) {
            null
        }
    }

    private fun playBundledAssetAudio(assetPath: String, rate: Float) {
        stopPlaybackEngines()
        var afd: AssetFileDescriptor? = null
        try {
            afd = appContext.assets.openFd(assetPath)
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            }
            afd.close()
            afd = null
            startConfiguredPlayer(player, rate)
        } catch (fdError: Throwable) {
            try {
                afd?.close()
            } catch (_: Throwable) {
            }
            try {
                val tmpFile = File(appContext.cacheDir, "play_${assetPath.substringAfterLast('/')}")
                appContext.assets.open(assetPath).use { input ->
                    tmpFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                playAudioFile(tmpFile, rate)
            } catch (t: Throwable) {
                Log.e(TAG, "Failed playing bundled audio '$assetPath': ${t.message}", t)
                _isSpeaking.value = false
                releaseMediaPlayer()
            }
        }
    }

    private fun playAudioFile(file: File, rate: Float) {
        stopPlaybackEngines()
        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(file.absolutePath)
            }
            startConfiguredPlayer(player, rate)
        } catch (t: Throwable) {
            Log.e(TAG, "Exception playing cached audio file: ${t.message}", t)
            _isSpeaking.value = false
            releaseMediaPlayer()
        }
    }

    private fun startConfiguredPlayer(player: MediaPlayer, rate: Float) {
        mediaPlayer = player
        player.setOnCompletionListener {
            _isSpeaking.value = false
            releaseMediaPlayer()
        }
        player.setOnErrorListener { _, what, extra ->
            Log.e(TAG, "MediaPlayer error: what=$what extra=$extra")
            _isSpeaking.value = false
            releaseMediaPlayer()
            true
        }
        player.setOnPreparedListener { preparedPlayer ->
            applySpeedAndStart(preparedPlayer, rate)
        }
        player.prepareAsync()
    }

    private fun applySpeedAndStart(player: MediaPlayer, rate: Float) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && kotlin.math.abs(rate - 1.0f) > 0.02f) {
                try {
                    player.playbackParams = PlaybackParams().setSpeed(rate)
                } catch (e: Throwable) {
                    Log.w(TAG, "Could not set playback speed: ${e.message}")
                }
            }
            _isSpeaking.value = true
            player.start()
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to start MediaPlayer: ${t.message}", t)
            _isSpeaking.value = false
            releaseMediaPlayer()
        }
    }

    private fun speakWithLocalAndroidTts(speechText: String, rate: Float) {
        stopPlaybackEngines()
        if (localTtsReady && localTts != null) {
            dispatchLocalTts(speechText, rate)
            return
        }

        pendingLocalSpeech = speechText to rate
        if (localTtsInitializing) {
            return
        }
        localTtsInitializing = true
        try {
            localTts = TextToSpeech(appContext) { status ->
                localTtsInitializing = false
                val tts = localTts
                if (status == TextToSpeech.SUCCESS && tts != null) {
                    val langResult = tts.setLanguage(Locale.GERMANY)
                    if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                        val fallbackLang = tts.setLanguage(Locale.GERMAN)
                        if (fallbackLang == TextToSpeech.LANG_MISSING_DATA || fallbackLang == TextToSpeech.LANG_NOT_SUPPORTED) {
                            localTtsReady = false
                            _isSpeaking.value = false
                            _audioError.value = "لتشغيل النصوص المخصصة أوفلاين، ثبّت الصوت الألماني في إعدادات الهاتف."
                            pendingLocalSpeech = null
                            return@TextToSpeech
                        }
                    }
                    selectWarmFemaleGermanVoice(tts)
                    tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _isSpeaking.value = true
                        }

                        override fun onDone(utteranceId: String?) {
                            _isSpeaking.value = false
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _isSpeaking.value = false
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            _isSpeaking.value = false
                        }
                    })
                    localTtsReady = true
                    val queued = pendingLocalSpeech
                    pendingLocalSpeech = null
                    if (queued != null) {
                        dispatchLocalTts(queued.first, queued.second)
                    }
                } else {
                    localTtsReady = false
                    pendingLocalSpeech = null
                    _isSpeaking.value = false
                    _audioError.value = "محرك النطق المحلي غير متاح لهذا النص المخصص."
                }
            }
        } catch (t: Throwable) {
            localTtsInitializing = false
            localTtsReady = false
            pendingLocalSpeech = null
            Log.e(TAG, "Local Android TTS initialization failed: ${t.message}", t)
            _audioError.value = "تعذر تشغيل النطق المحلي."
        }
    }

    private fun selectWarmFemaleGermanVoice(tts: TextToSpeech) {
        try {
            val voices = tts.voices ?: return
            val germanVoices = voices.filter { v ->
                v.locale?.language?.equals("de", ignoreCase = true) == true
            }
            if (germanVoices.isEmpty()) return

            val maleMarkers = listOf(
                "male", "mann", "thorsten", "stefan", "markus", "klaus",
                "hans", "karl", "florian", "christoph", "jonas", "-jan",
                "x-deb", "x-deg"
            )
            val femaleMarkers = listOf(
                "female", "woman", "frau", "seraphina", "amala", "katja",
                "tanja", "hedda", "katrin", "steffi", "anna", "marlene",
                "vicki", "petra", "eva", "kerstin", "ramona", "ingrid",
                "leni", "x-dea", "x-nfh"
            )

            val nonMaleVoices = germanVoices.filterNot { v ->
                val name = v.name.lowercase()
                val features = v.features?.joinToString(" ")?.lowercase().orEmpty()
                maleMarkers.any { marker ->
                    (marker == "male" && (name.contains("female") || features.contains("female")))
                        .let { isFemaleFalsePositive ->
                            !isFemaleFalsePositive && (name.contains(marker) || features.contains(marker))
                        }
                }
            }

            val candidates = nonMaleVoices.ifEmpty { germanVoices }
            val chosen = candidates.maxByOrNull { v ->
                val name = v.name.lowercase()
                val features = v.features?.joinToString(" ")?.lowercase().orEmpty()
                var score = 0
                if (v.locale.country.equals("DE", ignoreCase = true)) score += 10
                if (!v.isNetworkConnectionRequired) score += 8
                if (femaleMarkers.any { name.contains(it) || features.contains(it) }) score += 20
                if (v.quality >= android.speech.tts.Voice.QUALITY_HIGH) score += 4
                score
            }

            if (chosen != null) {
                tts.voice = chosen
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Could not select female German TTS voice: ${t.message}")
        }
    }

    private fun dispatchLocalTts(speechText: String, rate: Float) {
        val tts = localTts ?: return
        try {
            tts.setSpeechRate(rate)
            val params = Bundle()
            _isSpeaking.value = true
            tts.speak(speechText, TextToSpeech.QUEUE_FLUSH, params, UUID.randomUUID().toString())
        } catch (t: Throwable) {
            _isSpeaking.value = false
            Log.e(TAG, "Local Android TTS speak failed: ${t.message}", t)
        }
    }

    fun stop() {
        playbackRequestCounter.incrementAndGet()
        pendingLocalSpeech = null
        _isSynthesizing.value = false
        stopPlaybackEngines()
        _isSpeaking.value = false
    }

    private fun stopPlaybackEngines() {
        stopMediaPlayerOnly()
        try {
            localTts?.stop()
        } catch (_: Throwable) {
        }
    }

    private fun stopMediaPlayerOnly() {
        try {
            mediaPlayer?.let {
                if (it.isPlaying) {
                    it.stop()
                }
            }
        } catch (_: Throwable) {
        } finally {
            releaseMediaPlayer()
        }
    }

    private fun releaseMediaPlayer() {
        try {
            mediaPlayer?.release()
        } catch (_: Throwable) {
        }
        mediaPlayer = null
    }

    fun shutdown() {
        stop()
        try {
            localTts?.shutdown()
        } catch (_: Throwable) {
        }
        localTts = null
        localTtsReady = false
    }

    internal fun cleanForSpeech(text: String): String {
        val trimmed = if (text.contains("/")) {
            text.substringBefore("/").trim()
        } else {
            text.trim()
        }
        return trimmed.replace(Regex("\\s+"), " ")
    }

    companion object {
        private const val MAX_CLIP_BYTES = 5_000_000L

        internal fun hasOggHeader(file: File): Boolean {
            if (!file.isFile || file.length() < 4L) return false
            return try {
                FileInputStream(file).use { fis ->
                    val hdr = ByteArray(4)
                    fis.read(hdr) == 4 &&
                        hdr[0] == 'O'.code.toByte() &&
                        hdr[1] == 'g'.code.toByte() &&
                        hdr[2] == 'g'.code.toByte() &&
                        hdr[3] == 'S'.code.toByte()
                }
            } catch (_: Throwable) {
                false
            }
        }

        internal fun extractPackSliceToFile(
            pakFile: File,
            offset: Long,
            length: Long,
            destFile: File
        ): Boolean {
            if (!pakFile.isFile || offset < 0L || length !in 4L..MAX_CLIP_BYTES) return false
            if (offset + length > pakFile.length()) return false
            val byteLength = length.toInt()
            val bytes = ByteArray(byteLength)
            RandomAccessFile(pakFile, "r").use { raf ->
                raf.seek(offset)
                raf.readFully(bytes)
            }
            if (bytes[0] != 'O'.code.toByte() ||
                bytes[1] != 'g'.code.toByte() ||
                bytes[2] != 'g'.code.toByte() ||
                bytes[3] != 'S'.code.toByte()
            ) {
                return false
            }
            destFile.parentFile?.mkdirs()
            val tmp = File(destFile.parentFile, "${destFile.name}.${System.nanoTime()}.tmp")
            return try {
                FileOutputStream(tmp).use { out ->
                    out.write(bytes)
                    out.flush()
                }
                if (destFile.exists()) destFile.delete()
                if (!tmp.renameTo(destFile)) {
                    tmp.copyTo(destFile, overwrite = true)
                    tmp.delete()
                }
                destFile.isFile && destFile.length() == length
            } catch (_: Throwable) {
                tmp.delete()
                false
            }
        }
    }
}
