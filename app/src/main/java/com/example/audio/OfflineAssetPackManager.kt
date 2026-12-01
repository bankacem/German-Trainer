package com.example.audio

import android.content.Context
import android.util.Log
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream

private const val TAG = "OfflineAssetPackManager"
private const val PACKS_DIR = "offline_packs"
private const val AUDIO_PAK_FILE = "german_audio.pak"
private const val AUDIO_IDX_FILE = "german_audio.idx"
private const val VOSK_MODEL_ZIP = "model-de.zip"
private const val VOSK_TARGET_DIR = "vosk-model-de"
private const val VOSK_ASSET_DIR = "model-de"

sealed interface PackDownloadState {
    data object Ready : PackDownloadState
    data object ConfigurationNeeded : PackDownloadState
    data object NeedsDownload : PackDownloadState
    data class Downloading(
        val progressPercent: Int,
        val stageLabel: String,
        val downloadedMb: Float,
        val totalMb: Float
    ) : PackDownloadState
    data class Error(val message: String) : PackDownloadState
}

/**
 * Manages zero-cost ($0) offline German audio & Vosk speech-model packs.
 * Supports:
 * 1) Already-installed files in app internal storage (`filesDir`)
 * 2) Pre-bundled APK assets (`assets/german_audio.pak` + `assets/model-de/`) if present
 * 3) One-time download from public GitHub Releases (`github_release_assets_base_url`)
 *    into internal storage so the app installs small and still runs 100% offline forever.
 */
class OfflineAssetPackManager(
    context: Context,
    private val onAudioPackReady: () -> Unit = {}
) {
    private val appContext = context.applicationContext
    private val downloadMutex = Mutex()

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private val _state = MutableStateFlow(computeInitialState())
    val state: StateFlow<PackDownloadState> = _state.asStateFlow()

    fun packsDir(): File = File(appContext.filesDir, PACKS_DIR).apply { if (!exists()) mkdirs() }

    fun localAudioPakFile(): File = File(packsDir(), AUDIO_PAK_FILE)

    fun localAudioIdxFile(): File = File(packsDir(), AUDIO_IDX_FILE)

    fun localVoskModelDir(): File = File(appContext.filesDir, VOSK_TARGET_DIR)

    fun isDownloadedAudioPackReady(): Boolean {
        return isAudioPackFilesValid(localAudioIdxFile(), localAudioPakFile())
    }

    fun isBundledAudioPackPresent(): Boolean {
        return try {
            val assetsList = appContext.assets.list("")?.toSet().orEmpty()
            AUDIO_PAK_FILE in assetsList && AUDIO_IDX_FILE in assetsList
        } catch (_: Throwable) {
            false
        }
    }

    fun isDownloadedVoskModelReady(): Boolean {
        return isVoskModelDirValid(localVoskModelDir())
    }

    fun isBundledVoskModelPresent(): Boolean {
        return VoskGermanModelManager.hasBundledModelAssets(appContext)
    }

    fun areAllPacksReady(): Boolean {
        val audioReady = isDownloadedAudioPackReady() || isBundledAudioPackPresent()
        val voskReady = isDownloadedVoskModelReady() || isBundledVoskModelPresent()
        return audioReady && voskReady
    }

    fun configuredReleaseBaseUrl(): String {
        return try {
            normalizeReleaseBaseUrl(appContext.getString(R.string.github_release_assets_base_url))
        } catch (_: Throwable) {
            ""
        }
    }

    private fun computeInitialState(): PackDownloadState {
        return when {
            areAllPacksReady() -> PackDownloadState.Ready
            configuredReleaseBaseUrl().isBlank() -> PackDownloadState.ConfigurationNeeded
            else -> PackDownloadState.NeedsDownload
        }
    }

    suspend fun downloadMissingPacksIfConfigured(baseUrlOverride: String? = null) {
        downloadMutex.withLock {
            if (areAllPacksReady()) {
                _state.value = PackDownloadState.Ready
                return
            }

            val baseUrl = baseUrlOverride?.let { normalizeReleaseBaseUrl(it) }?.takeIf { it.isNotEmpty() }
                ?: configuredReleaseBaseUrl()

            if (baseUrl.isBlank()) {
                _state.value = PackDownloadState.ConfigurationNeeded
                return
            }

            try {
                withContext(Dispatchers.IO) {
                    val needAudio = !(isDownloadedAudioPackReady() || isBundledAudioPackPresent())
                    val needVosk = !(isDownloadedVoskModelReady() || isBundledVoskModelPresent())

                    if (needAudio) {
                        val idxTmp = File(packsDir(), "$AUDIO_IDX_FILE.tmp")
                        downloadFileWithProgress(
                            url = "$baseUrl$AUDIO_IDX_FILE",
                            destTmp = idxTmp,
                            stageLabel = "جاري تحميل فهرس الصوت الألماني...",
                            progressStart = 0,
                            progressEnd = 5
                        )
                        if (idxTmp.length() < 1_000L) {
                            throw IOException("Invalid audio index file size.")
                        }
                        replaceAtomically(idxTmp, localAudioIdxFile())

                        val pakTmp = File(packsDir(), "$AUDIO_PAK_FILE.tmp")
                        downloadFileWithProgress(
                            url = "$baseUrl$AUDIO_PAK_FILE",
                            destTmp = pakTmp,
                            stageLabel = "جاري تحميل الصوت النسائي أوفلاين...",
                            progressStart = 5,
                            progressEnd = if (needVosk) 40 else 98
                        )
                        if (!hasOggMagic(pakTmp)) {
                            throw IOException("Downloaded audio pack failed verification.")
                        }
                        replaceAtomically(pakTmp, localAudioPakFile())
                        onAudioPackReady()
                    }

                    if (needVosk) {
                        val zipTmp = File(packsDir(), "$VOSK_MODEL_ZIP.tmp")
                        val unzipStart = if (needAudio) 40 else 0
                        downloadFileWithProgress(
                            url = "$baseUrl$VOSK_MODEL_ZIP",
                            destTmp = zipTmp,
                            stageLabel = "جاري تحميل محرك النطق أوفلاين...",
                            progressStart = unzipStart,
                            progressEnd = 90
                        )
                        _state.value = PackDownloadState.Downloading(
                            progressPercent = 92,
                            stageLabel = "جاري تجهيز نموذج النطق للاستخدام أوفلاين...",
                            downloadedMb = zipTmp.length() / (1024f * 1024f),
                            totalMb = zipTmp.length() / (1024f * 1024f)
                        )
                        extractVoskZipSafely(zipTmp, localVoskModelDir())
                        zipTmp.delete()
                    }
                }

                if (areAllPacksReady()) {
                    _state.value = PackDownloadState.Ready
                } else {
                    _state.value = PackDownloadState.Error("لم تكتمل جميع ملفات الأوفلاين. حاول مجدداً.")
                }
            } catch (t: Throwable) {
                Log.e(TAG, "Offline pack download failed: ${t.message}", t)
                _state.value = PackDownloadState.Error(
                    "تعذر تحميل ملفات الأوفلاين. تحقق من الإنترنت وحاول مرة أخرى."
                )
            }
        }
    }

    private fun downloadFileWithProgress(
        url: String,
        destTmp: File,
        stageLabel: String,
        progressStart: Int,
        progressEnd: Int
    ) {
        destTmp.parentFile?.mkdirs()
        if (destTmp.exists()) destTmp.delete()

        val request = Request.Builder().url(url).build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code} downloading $url")
            }
            val body = response.body ?: throw IOException("Empty response body for $url")
            val rawContentLength = body.contentLength()
            val estimatedBytes = when {
                rawContentLength > 0L -> rawContentLength
                url.endsWith(VOSK_MODEL_ZIP) -> 39_000_000L
                url.endsWith(AUDIO_PAK_FILE) -> 23_000_000L
                else -> 120_000L
            }
            var downloadedBytes = 0L

            body.byteStream().use { input ->
                FileOutputStream(destTmp).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                        downloadedBytes += read
                        val fraction = (downloadedBytes.toDouble() / estimatedBytes.toDouble()).coerceIn(0.0, 0.99)
                        val pct = progressStart + ((progressEnd - progressStart) * fraction).toInt()
                        _state.value = PackDownloadState.Downloading(
                            progressPercent = pct.coerceIn(0, 100),
                            stageLabel = stageLabel,
                            downloadedMb = downloadedBytes / (1024f * 1024f),
                            totalMb = if (rawContentLength > 0L) rawContentLength / (1024f * 1024f) else 0f
                        )
                    }
                    output.flush()
                }
            }
        }
    }

    private fun extractVoskZipSafely(zipFile: File, targetDir: File) {
        extractVoskZipSafelyToDir(zipFile = zipFile, targetDir = targetDir, stagingParentDir = packsDir())
    }

    private fun hasOggMagic(file: File): Boolean = hasOggMagicHeader(file)

    private fun replaceAtomically(tmpFile: File, targetFile: File) {
        targetFile.parentFile?.mkdirs()
        if (targetFile.exists()) targetFile.delete()
        if (!tmpFile.renameTo(targetFile)) {
            tmpFile.copyTo(targetFile, overwrite = true)
            tmpFile.delete()
        }
    }

    companion object {
        internal fun normalizeReleaseBaseUrl(rawUrl: String): String {
            val trimmed = rawUrl.trim()
            return if (trimmed.isNotEmpty() && !trimmed.endsWith("/")) "$trimmed/" else trimmed
        }

        internal fun isAudioPackFilesValid(idxFile: File, pakFile: File): Boolean {
            return pakFile.isFile && pakFile.length() > 100_000L &&
                idxFile.isFile && idxFile.length() > 1_000L
        }

        internal fun isVoskModelDirValid(modelDir: File): Boolean {
            if (!modelDir.isDirectory) return false
            val uuid = File(modelDir, "uuid")
            val finalMdl = File(modelDir, "am/final.mdl")
            val modelConf = File(modelDir, "conf/model.conf")
            val grFst = File(modelDir, "graph/Gr.fst")
            val finalIe = File(modelDir, "ivector/final.ie")
            return uuid.isFile && uuid.length() > 0L &&
                finalMdl.isFile && finalMdl.length() > 0L &&
                modelConf.isFile && modelConf.length() > 0L &&
                grFst.isFile && grFst.length() > 0L &&
                finalIe.isFile && finalIe.length() > 0L
        }

        internal fun hasOggMagicHeader(file: File): Boolean {
            if (!file.isFile || file.length() < 100_000L) return false
            return FileInputStream(file).use { fis ->
                val hdr = ByteArray(4)
                fis.read(hdr) == 4 &&
                    hdr[0] == 'O'.code.toByte() &&
                    hdr[1] == 'g'.code.toByte() &&
                    hdr[2] == 'g'.code.toByte() &&
                    hdr[3] == 'S'.code.toByte()
            }
        }

        internal fun extractVoskZipSafelyToDir(
            zipFile: File,
            targetDir: File,
            stagingParentDir: File = targetDir.parentFile ?: zipFile.parentFile ?: File(".")
        ) {
            stagingParentDir.mkdirs()
            val stagingDir = File(stagingParentDir, "vosk_staging_${System.nanoTime()}")
            if (stagingDir.exists()) stagingDir.deleteRecursively()
            stagingDir.mkdirs()

            try {
                val canonicalTarget = stagingDir.canonicalPath
                ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { zis ->
                    val buffer = ByteArray(16 * 1024)
                    var entry = zis.nextEntry
                    while (entry != null) {
                        val normalizedName = entry.name
                            .replace('\\', '/')
                            .removePrefix("$VOSK_ASSET_DIR/")
                            .trimStart('/')
                        if (normalizedName.isNotBlank()) {
                            val outFile = File(stagingDir, normalizedName)
                            val canonicalOut = outFile.canonicalPath
                            if (!canonicalOut.startsWith(canonicalTarget + File.separator)) {
                                throw SecurityException("Blocked unsafe zip entry: ${entry.name}")
                            }
                            if (entry.isDirectory) {
                                outFile.mkdirs()
                            } else {
                                outFile.parentFile?.mkdirs()
                                FileOutputStream(outFile).use { out ->
                                    var count: Int
                                    while (zis.read(buffer).also { count = it } != -1) {
                                        out.write(buffer, 0, count)
                                    }
                                }
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }

                if (!isVoskModelDirValid(stagingDir)) {
                    val children = stagingDir.listFiles()?.filter { it.isDirectory }.orEmpty()
                    if (children.size == 1 && isVoskModelDirValid(children.first())) {
                        val nestedRoot = children.first()
                        if (targetDir.exists()) targetDir.deleteRecursively()
                        if (!nestedRoot.renameTo(targetDir)) {
                            nestedRoot.copyRecursively(targetDir, overwrite = true)
                        }
                        stagingDir.deleteRecursively()
                        return
                    }
                    throw IOException("Extracted Vosk zip is missing model files.")
                }

                if (targetDir.exists()) targetDir.deleteRecursively()
                if (!stagingDir.renameTo(targetDir)) {
                    stagingDir.copyRecursively(targetDir, overwrite = true)
                    stagingDir.deleteRecursively()
                }
            } catch (t: Throwable) {
                stagingDir.deleteRecursively()
                throw t
            }
        }
    }
}
