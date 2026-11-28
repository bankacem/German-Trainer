package com.example

import com.example.data.CefrLevel
import com.example.data.CurriculumLoader
import com.example.data.GermanArticleHelper
import com.example.data.GoetheExamCatalog
import com.example.ui.components.resolveWordVisualSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CurriculumLoaderTest {

    private fun readAssetJson(fileName: String): String {
        val candidates = listOf(
            File("src/main/assets/$fileName"),
            File("app/src/main/assets/$fileName")
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("Could not locate $fileName in ${candidates.map { it.absolutePath }}")
        return file.readText()
    }

    @Test
    fun `verify all 5 CEFR levels are unlocked and load 8 full units with 20 words each`() {
        val allWordIds = mutableSetOf<Int>()

        CefrLevel.values().forEach { level ->
            assertFalse("Level ${level.code} should be unlocked", level.isLocked)

            val assetName = CurriculumLoader.assetFileForLevel(level)
            val units = CurriculumLoader.parseUnitsFromJson(readAssetJson(assetName), level)

            assertEquals("Level ${level.code} should contain 8 units", 8, units.size)

            units.forEachIndexed { index, unit ->
                assertEquals(index + 1, unit.unitNumber)
                assertFalse(unit.isCareerTrack)
                assertTrue("Unit ${level.code}-${unit.unitNumber} titleGerman blank", unit.titleGerman.isNotBlank())
                assertTrue("Unit ${level.code}-${unit.unitNumber} titleEnglish blank", unit.titleEnglish.isNotBlank())
                assertTrue("Unit ${level.code}-${unit.unitNumber} titleArabic blank", unit.titleArabic.isNotBlank())
                assertEquals(
                    "Unit ${level.code}-${unit.unitNumber} should have 20 words",
                    20,
                    unit.words.size
                )
                assertEquals(4, unit.lessons.size)
                assertNotNull("Unit ${level.code}-${unit.unitNumber} should have a dialogue", unit.dialogue)
                assertTrue(
                    "Unit ${level.code}-${unit.unitNumber} dialogue should have >= 4 turns",
                    (unit.dialogue?.turns?.size ?: 0) >= 4
                )

                unit.words.forEach { word ->
                    assertTrue("Word ${word.id} word blank", word.word.isNotBlank())
                    assertTrue("Word ${word.id} targetWord blank", word.targetWord.isNotBlank())
                    assertTrue("Word ${word.id} arabicTranslation blank", word.arabicTranslation.isNotBlank())
                    assertTrue("Word ${word.id} germanDefinition blank", word.germanDefinition.isNotBlank())
                    assertTrue("Word ${word.id} arabicDefinition blank", word.arabicDefinition.isNotBlank())
                    assertTrue("Word ${word.id} exampleSentence blank", word.exampleSentence.isNotBlank())
                    assertTrue("Word ${word.id} exampleArabic blank", word.exampleArabic.isNotBlank())
                    assertTrue(
                        "Duplicate word id ${word.id} found in ${level.code}",
                        allWordIds.add(word.id)
                    )

                    val visual = resolveWordVisualSpec(
                        word = word.word,
                        targetWord = word.targetWord,
                        exampleSentence = word.exampleSentence,
                        article = word.article,
                        arabicTranslation = word.arabicTranslation
                    )
                    assertTrue(visual.conceptKey.isNotBlank())
                }
            }
        }

        // 5 levels * 8 units * 20 words = 800 unique curriculum words (safely within Firestore 1000 limit)
        assertEquals(800, allWordIds.size)
    }

    @Test
    fun `verify Career track loads 8 specialized units with 25 words each and zero ID collisions`() {
        val cefrIds = CefrLevel.values().flatMap { level ->
            val assetName = CurriculumLoader.assetFileForLevel(level)
            CurriculumLoader.parseUnitsFromJson(readAssetJson(assetName), level)
                .flatMap { unit -> unit.words.map { it.id } }
        }.toSet()

        val careerUnits = CurriculumLoader.parseUnitsFromJson(
            jsonText = readAssetJson("career_units.json"),
            level = CefrLevel.B1,
            isCareerTrack = true
        )
        assertEquals("Career track should contain 8 units", 8, careerUnits.size)

        val careerIds = mutableSetOf<Int>()
        careerUnits.forEachIndexed { idx, unit ->
            assertEquals(idx + 1, unit.unitNumber)
            assertTrue(unit.isCareerTrack)
            assertEquals("Career unit ${unit.unitNumber} should have 25 words", 25, unit.words.size)
            assertNotNull("Career unit ${unit.unitNumber} should have a dialogue", unit.dialogue)
            assertTrue((unit.dialogue?.turns?.size ?: 0) >= 4)
            unit.words.forEach { w ->
                assertTrue("Career word ${w.id} outside 800000 range", w.id in 800101..800825)
                assertTrue("Duplicate career id ${w.id}", careerIds.add(w.id))
                assertFalse("ID collision with CEFR word ${w.id}", w.id in cefrIds)
                assertTrue(w.word.isNotBlank())
                assertTrue(w.arabicTranslation.isNotBlank())
                assertTrue(w.exampleSentence.isNotBlank())
                val visual = resolveWordVisualSpec(
                    word = w.word,
                    targetWord = w.targetWord,
                    exampleSentence = w.exampleSentence,
                    article = w.article,
                    arabicTranslation = w.arabicTranslation
                )
                assertTrue(visual.conceptKey.isNotBlank())
            }
        }
        assertEquals(200, careerIds.size)
        assertEquals(1000, cefrIds.size + careerIds.size)
    }

    @Test
    fun `verify Goethe exam catalog provides 12 questions per A1-B2 level and Arabic explanations`() {
        listOf(CefrLevel.A1, CefrLevel.A2, CefrLevel.B1, CefrLevel.B2).forEach { level ->
            val qs = GoetheExamCatalog.questionsForLevel(level)
            assertEquals("Expected 12 Goethe exam questions for ${level.code}", 12, qs.size)
            qs.forEach { q ->
                assertTrue(q.promptGerman.isNotBlank())
                assertTrue(q.promptArabicHint.isNotBlank())
                assertEquals(4, q.options.size)
                assertTrue(q.correctOption in q.options)
                assertTrue(q.arabicExplanation.isNotBlank())
            }
        }
        assertEquals(12, GoetheExamCatalog.questionsForLevel(CefrLevel.B1_PLUS).size)
    }

    @Test
    fun `verify GermanArticleHelper matches Arabic grammar suffix rules`() {
        val ungTip = GermanArticleHelper.explainArticleInArabic("die Zeitung", "die")
        assertTrue(ungTip.arabicRule.contains("-ung"))

        val chenTip = GermanArticleHelper.explainArticleInArabic("das Mädchen", "das")
        assertTrue(chenTip.arabicRule.contains("-chen"))

        val erTip = GermanArticleHelper.explainArticleInArabic("der Lehrer", "der")
        assertTrue(erTip.arabicRule.contains("-er"))
    }

    @Test
    fun `verify bespoke word visuals differentiate core semantic concepts`() {
        val bus = resolveWordVisualSpec(word = "der Bus", article = "der")
        val water = resolveWordVisualSpec(word = "das Wasser", article = "das")
        val book = resolveWordVisualSpec(word = "das Buch", article = "das")
        val doctor = resolveWordVisualSpec(word = "der Arzt", article = "der")
        val truck = resolveWordVisualSpec(word = "der Auflieger", article = "der")

        assertEquals("bus", bus.conceptKey)
        assertEquals("water", water.conceptKey)
        assertEquals("book", book.conceptKey)
        assertEquals("doctor_hospital", doctor.conceptKey)
        assertEquals("lkw_truck", truck.conceptKey)
        assertNotEquals(bus.conceptKey, water.conceptKey)
        assertNotEquals(water.conceptKey, book.conceptKey)
    }

    @Test
    fun `verify pronunciation evaluator highlights matched and missed German words`() {
        val evaluated = com.example.audio.PronunciationEvaluator.evaluateSentence(
            targetSentence = "Der Bus kommt um acht Uhr.",
            spokenTranscript = "der bus um acht uhr"
        )
        assertEquals(6, evaluated.size)
        assertEquals(com.example.audio.PronunciationWordState.MATCHED, evaluated[0].state)
        assertEquals(com.example.audio.PronunciationWordState.MATCHED, evaluated[1].state)
        assertEquals(com.example.audio.PronunciationWordState.MISSED, evaluated[2].state)
        assertEquals(com.example.audio.PronunciationWordState.MATCHED, evaluated[3].state)
        assertEquals(com.example.audio.PronunciationWordState.MATCHED, evaluated[4].state)
        assertEquals(com.example.audio.PronunciationWordState.MATCHED, evaluated[5].state)
    }

    private fun resolveAssetsDir(): File {
        val candidates = listOf(File("src/main/assets"), File("app/src/main/assets"))
        return candidates.firstOrNull { it.isDirectory }
            ?: error("Could not locate assets directory")
    }

    private fun readStringsXml(): String {
        val candidates = listOf(File("src/main/res/values/strings.xml"), File("app/src/main/res/values/strings.xml"))
        return candidates.firstOrNull { it.isFile }?.readText()
            ?: error("Could not locate strings.xml")
    }

    @Test
    fun `verify Vosk German offline speech model is either bundled or configured via GitHub Release`() {
        val modelDir = File(resolveAssetsDir(), "model-de")
        if (modelDir.isDirectory) {
            assertTrue("Missing uuid file", File(modelDir, "uuid").isFile)
            assertTrue("Missing am dir", File(modelDir, "am").isDirectory)
            assertTrue("Missing conf dir", File(modelDir, "conf").isDirectory)
            assertTrue("Missing graph dir", File(modelDir, "graph").isDirectory)
            assertTrue("Missing ivector dir", File(modelDir, "ivector").isDirectory)
        } else {
            val stringsXml = readStringsXml()
            assertTrue(
                "Vosk model-de removed from assets without configuring github_release_assets_base_url",
                stringsXml.contains("https://github.com/") && stringsXml.contains("/releases/download/")
            )
        }
    }

    @Test
    fun `verify pre-recorded studio audio is bundled or configured via GitHub Release`() {
        val assetsDir = resolveAssetsDir()
        val pakFile = File(assetsDir, "german_audio.pak")
        val idxFile = File(assetsDir, "german_audio.idx")
        if (!pakFile.isFile && !idxFile.isFile) {
            val stringsXml = readStringsXml()
            assertTrue(
                "Audio pack removed from assets without configuring github_release_assets_base_url",
                stringsXml.contains("https://github.com/") && stringsXml.contains("/releases/download/")
            )
            return
        }

        assertTrue("Missing bundled audio pack file german_audio.pak", pakFile.isFile && pakFile.length() > 100_000L)
        assertTrue("Missing bundled audio index file german_audio.idx", idxFile.isFile && idxFile.length() > 10_000L)

        val pakLength = pakFile.length()
        val indexMap = mutableMapOf<String, Pair<Long, Long>>()
        idxFile.forEachLine { rawLine ->
            val line = rawLine.trim()
            if (line.isNotEmpty()) {
                val parts = line.split(' ')
                assertEquals("Malformed index line: $line", 3, parts.size)
                val offset = parts[1].toLong()
                val length = parts[2].toLong()
                assertTrue("Invalid slice bounds for ${parts[0]}", offset >= 0L && length > 200L && offset + length <= pakLength)
                indexMap[parts[0]] = offset to length
            }
        }

        fun cleanSpeech(raw: String): String {
            val trimmed = if (raw.contains("/")) raw.substringBefore("/").trim() else raw.trim()
            return trimmed.replace(Regex("\\s+"), " ")
        }

        val allFiles = listOf(
            "a1_units.json" to CefrLevel.A1,
            "a2_units.json" to CefrLevel.A2,
            "b1_units.json" to CefrLevel.B1,
            "b1_plus_units.json" to CefrLevel.B1_PLUS,
            "b2_units.json" to CefrLevel.B2,
            "career_units.json" to CefrLevel.B1
        )

        var checkedClips = 0
        allFiles.forEach { (fileName, level) ->
            val units = CurriculumLoader.parseUnitsFromJson(
                jsonText = readAssetJson(fileName),
                level = level,
                isCareerTrack = fileName == "career_units.json"
            )
            units.forEach { unit ->
                unit.words.forEach { word ->
                    listOf(word.word, word.exampleSentence).forEach { phrase ->
                        val cleaned = cleanSpeech(phrase)
                        if (cleaned.isNotBlank()) {
                            val key = com.example.audio.WavAudioUtils.cacheKeyForText(cleaned)
                            assertTrue(
                                "Missing pre-recorded audio in pack for '$cleaned' ($key)",
                                key in indexMap
                            )
                            checkedClips++
                        }
                    }
                }
                unit.dialogue?.turns?.forEach { turn ->
                    val cleaned = cleanSpeech(turn.german)
                    if (cleaned.isNotBlank()) {
                        val key = com.example.audio.WavAudioUtils.cacheKeyForText(cleaned)
                        assertTrue(
                            "Missing pre-recorded dialogue audio in pack for '$cleaned' ($key)",
                            key in indexMap
                        )
                        checkedClips++
                    }
                }
            }
        }
        assertTrue("Expected over 2000 pre-recorded curriculum clips, found $checkedClips", checkedClips >= 2000)

        com.example.data.InitialData.getDefaultWords().forEach { w ->
            val cleaned = cleanSpeech(w.german)
            if (cleaned.isNotBlank()) {
                val key = com.example.audio.WavAudioUtils.cacheKeyForText(cleaned)
                assertTrue("Missing pack audio for InitialData word '$cleaned'", key in indexMap)
            }
        }
        com.example.data.GoetheExamCatalog.allQuestions.forEach { q ->
            listOf(q.promptGerman, q.correctOption).forEach { phrase ->
                val cleaned = cleanSpeech(phrase)
                if (cleaned.isNotBlank()) {
                    val key = com.example.audio.WavAudioUtils.cacheKeyForText(cleaned)
                    assertTrue("Missing pack audio for exam phrase '$cleaned'", key in indexMap)
                }
            }
        }
    }

    @Test
    fun `verify studio voice catalog uses warm female voice only`() {
        val options = com.example.audio.STUDIO_VOICE_OPTIONS
        assertEquals(1, options.size)
        assertEquals("Seraphina", options.first().first)
        assertFalse(options.any { it.first.contains("Thorsten", ignoreCase = true) })
    }
}

