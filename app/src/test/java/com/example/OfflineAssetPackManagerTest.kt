package com.example

import com.example.ai.LukasChatMessage
import com.example.ai.LukasResponseParser
import com.example.audio.GermanTtsManager
import com.example.audio.OfflineAssetPackManager
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class OfflineAssetPackManagerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `strings xml contains github_release_assets_base_url resource and preserves app_name`() {
        val candidates = listOf(
            File("src/main/res/values/strings.xml"),
            File("app/src/main/res/values/strings.xml")
        )
        val stringsFile = candidates.firstOrNull { it.isFile }
            ?: error("Could not locate strings.xml")
        val content = stringsFile.readText()
        assertTrue(content.contains("""name="app_name">German Trainer</string>"""))
        assertTrue(
            content.contains(
                """name="github_release_assets_base_url" translatable="false">https://github.com/bankacem/German-Trainer/releases/download/offline-packs-v1/</string>"""
            )
        )
    }

    @Test
    fun `normalizeReleaseBaseUrl appends trailing slash when non-empty`() {
        assertEquals("", OfflineAssetPackManager.normalizeReleaseBaseUrl("   "))
        assertEquals(
            "https://github.com/user/repo/releases/download/v1.0/",
            OfflineAssetPackManager.normalizeReleaseBaseUrl("  https://github.com/user/repo/releases/download/v1.0 ")
        )
        assertEquals(
            "https://github.com/user/repo/releases/download/v1.0/",
            OfflineAssetPackManager.normalizeReleaseBaseUrl("https://github.com/user/repo/releases/download/v1.0/")
        )
    }

    @Test
    fun `audio pack validation checks sizes and OggS magic header`() {
        val dir = tempFolder.newFolder("packs")
        val idx = File(dir, "german_audio.idx")
        val pak = File(dir, "german_audio.pak")

        assertFalse(OfflineAssetPackManager.isAudioPackFilesValid(idx, pak))
        assertFalse(OfflineAssetPackManager.hasOggMagicHeader(pak))

        idx.writeText("abc 0 10\n")
        pak.writeBytes(ByteArray(128))
        assertFalse(OfflineAssetPackManager.isAudioPackFilesValid(idx, pak))

        idx.writeText("a".repeat(2_000))
        val badMagic = ByteArray(150_000)
        pak.writeBytes(badMagic)
        assertTrue(OfflineAssetPackManager.isAudioPackFilesValid(idx, pak))
        assertFalse(OfflineAssetPackManager.hasOggMagicHeader(pak))

        badMagic[0] = 'O'.code.toByte()
        badMagic[1] = 'g'.code.toByte()
        badMagic[2] = 'g'.code.toByte()
        badMagic[3] = 'S'.code.toByte()
        pak.writeBytes(badMagic)
        assertTrue(OfflineAssetPackManager.hasOggMagicHeader(pak))
    }

    @Test
    fun `extractVoskZipSafelyToDir extracts standard and nested model archives and validates structure`() {
        val zipFile = File(tempFolder.root, "model-de.zip")
        ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
            zos.putNextEntry(ZipEntry("model-de/uuid"))
            zos.write("vosk-de-123".toByteArray())
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("model-de/am/final.mdl"))
            zos.write(byteArrayOf(1, 2, 3))
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("model-de/conf/model.conf"))
            zos.write("--mfcc-config=conf/mfcc.conf".toByteArray())
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("model-de/graph/Gr.fst"))
            zos.write(byteArrayOf(4, 5, 6))
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("model-de/ivector/final.ie"))
            zos.write(byteArrayOf(7, 8, 9))
            zos.closeEntry()
        }

        val targetDir = File(tempFolder.root, "vosk-model-de")
        assertFalse(OfflineAssetPackManager.isVoskModelDirValid(targetDir))

        OfflineAssetPackManager.extractVoskZipSafelyToDir(zipFile, targetDir)
        assertTrue(OfflineAssetPackManager.isVoskModelDirValid(targetDir))
        assertEquals("vosk-de-123", File(targetDir, "uuid").readText())

        // Removing graph/Gr.fst must invalidate the model so partial installs trigger repair
        assertTrue(File(targetDir, "graph/Gr.fst").delete())
        assertFalse(OfflineAssetPackManager.isVoskModelDirValid(targetDir))
    }

    @Test(expected = SecurityException::class)
    fun `extractVoskZipSafelyToDir blocks path traversal zip-slip entries`() {
        val maliciousZip = File(tempFolder.root, "evil.zip")
        ZipOutputStream(FileOutputStream(maliciousZip)).use { zos ->
            zos.putNextEntry(ZipEntry("../../escaped.txt"))
            zos.write("pwn".toByteArray())
            zos.closeEntry()
        }

        val targetDir = File(tempFolder.root, "vosk-out")
        OfflineAssetPackManager.extractVoskZipSafelyToDir(maliciousZip, targetDir)
    }

    @Test
    fun `extractPackSliceToFile extracts exact Ogg clip bytes and rejects invalid slices`() {
        val pakFile = File(tempFolder.root, "german_audio.pak")
        val prefixPadding = ByteArray(256) { 0x11 }
        val oggClip = byteArrayOf('O'.code.toByte(), 'g'.code.toByte(), 'g'.code.toByte(), 'S'.code.toByte(), 1, 2, 3, 4, 5, 6)
        val suffixPadding = ByteArray(128) { 0x22 }
        pakFile.writeBytes(prefixPadding + oggClip + suffixPadding)

        val destClip = File(tempFolder.root, "cache/clip_test.ogg")
        assertTrue(
            GermanTtsManager.extractPackSliceToFile(
                pakFile = pakFile,
                offset = prefixPadding.size.toLong(),
                length = oggClip.size.toLong(),
                destFile = destClip
            )
        )
        assertArrayEquals(oggClip, destClip.readBytes())

        // Invalid magic slice should be rejected
        val invalidClip = File(tempFolder.root, "cache/clip_bad.ogg")
        assertFalse(
            GermanTtsManager.extractPackSliceToFile(
                pakFile = pakFile,
                offset = 0L,
                length = 16L,
                destFile = invalidClip
            )
        )
        assertFalse(invalidClip.exists())
    }

    @Test
    fun `LukasResponseParser parses turns subtitles and drafts without reflection`() {
        val sampleMsg = LukasChatMessage(
            id = "m1",
            isUser = false,
            germanText = "Wie geht es dir heute?",
            arabicTranslation = "كيف حالك اليوم؟",
            hasGrammarMistake = true,
            correctedGerman = "Ich gehe nach Hause.",
            arabicTip = "نستخدم nach مع المنزل."
        )
        val encoded = LukasResponseParser.serializeTurnJson(sampleMsg)
        val decoded = LukasResponseParser.parseTurnJson("```json\n$encoded\n```")
        assertEquals("Wie geht es dir heute?", decoded.replyGerman)
        assertEquals("كيف حالك اليوم؟", decoded.replyArabic)
        assertTrue(decoded.hasGrammarMistake)
        assertEquals("Ich gehe nach Hause.", decoded.correctedGerman)
        assertEquals("نستخدم nach مع المنزل.", decoded.arabicTip)

        val subtitles = LukasResponseParser.parseTranslatedSubtitlesJson(
            """{"lines":[{"german":"Guten Morgen","arabic":"صباح الخير"},{"german":"","arabic":"تجاهل"}]}"""
        )
        assertEquals(1, subtitles.size)
        assertEquals("Guten Morgen", subtitles.first().germanText)
        assertEquals("صباح الخير", subtitles.first().arabicText)

        val draft = LukasResponseParser.parseDraftCheckJson(
            original = "Ich bin Hause",
            jsonString = """{"isCorrect":false,"correctedGerman":"Ich bin zu Hause.","arabicExplanation":"نقول zu Hause."}"""
        )
        assertFalse(draft.isCorrect)
        assertEquals("Ich bin zu Hause.", draft.correctedGerman)
        assertEquals("نقول zu Hause.", draft.arabicExplanation)
    }
}
