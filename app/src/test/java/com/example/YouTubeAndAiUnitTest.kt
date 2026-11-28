package com.example

import com.example.ai.GermanScenario
import com.example.ai.LukasResponseParser
import com.example.community.ChatRoomsSeedData
import com.example.community.ChatThreadType
import com.example.community.CommunitySeedData
import com.example.community.DiffOp
import com.example.community.InlineDiffBuilder
import com.example.shadowing.CuratedGermanClipsRepository
import com.example.shadowing.YouTubeUrlParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubeAndAiUnitTest {

    @Test
    fun extractVideoId_handlesAllStandardFormats() {
        assertEquals(
            "4-eDoThe6qo",
            YouTubeUrlParser.extractVideoId("https://www.youtube.com/watch?v=4-eDoThe6qo")
        )
        assertEquals(
            "4-eDoThe6qo",
            YouTubeUrlParser.extractVideoId("https://youtu.be/4-eDoThe6qo?t=15")
        )
        assertEquals(
            "S8d-h04L4w8",
            YouTubeUrlParser.extractVideoId("https://www.youtube.com/shorts/S8d-h04L4w8")
        )
        assertEquals(
            "p2N1r3wI6uM",
            YouTubeUrlParser.extractVideoId("https://www.youtube.com/embed/p2N1r3wI6uM")
        )
        assertEquals(
            "u5e9n8P_h1E",
            YouTubeUrlParser.extractVideoId("u5e9n8P_h1E")
        )
        assertNull(YouTubeUrlParser.extractVideoId("https://example.com/not-youtube"))
        assertNull(YouTubeUrlParser.extractVideoId("   "))
    }

    @Test
    fun parseManualTranscriptLines_parsesTimestampsAndPlainSentences() {
        val raw = """
            0:05 | Guten Morgen!
            1:10 | Wie geht es Ihnen?
            Ich heiße Lukas.
        """.trimIndent()

        val parsed = YouTubeUrlParser.parseManualTranscriptLines(raw, defaultIntervalSeconds = 5)
        assertEquals(3, parsed.size)
        assertEquals(5, parsed[0].startSec)
        assertEquals("Guten Morgen!", parsed[0].germanText)
        assertEquals(70, parsed[1].startSec)
        assertEquals("Wie geht es Ihnen?", parsed[1].germanText)
        assertEquals(75, parsed[2].startSec)
        assertEquals("Ich heiße Lukas.", parsed[2].germanText)
    }

    @Test
    fun curatedClipsAndScenarios_containExpectedContent() {
        assertTrue(CuratedGermanClipsRepository.clips.size >= 4)
        CuratedGermanClipsRepository.clips.forEach { clip ->
            assertNotNull(YouTubeUrlParser.extractVideoId(clip.videoId))
            assertTrue(clip.subtitles.isNotEmpty())
            assertTrue(clip.subtitles.all { it.germanText.isNotBlank() && it.arabicText.isNotBlank() })
        }

        val scenarioTitles = GermanScenario.values().map { it.titleGerman }
        assertTrue(scenarioTitles.contains("Beim Arzt"))
        assertTrue(scenarioTitles.contains("Im Café bestellen"))
        assertTrue(scenarioTitles.contains("Vorstellungsgespräch"))
        assertTrue(scenarioTitles.contains("Auf dem Amt"))
        assertTrue(scenarioTitles.contains("Wegbeschreibung"))
    }

    @Test
    fun parseTurnJson_parsesMistakeAndCleanReplies() {
        val mistakeJson = """
            {
              "replyGerman": "Gerne! Welche Größe möchten Sie?",
              "replyArabic": "بكل سرور! ما الحجم الذي تريده؟",
              "hasGrammarMistake": true,
              "correctedGerman": "Ich möchte einen Kaffee, bitte.",
              "arabicTip": "كلمة Kaffee مذكر في الألمانية (der Kaffee) وفي حالة المفعول به (Akkusativ) تصبح einen Kaffee."
            }
        """.trimIndent()

        val parsedMistake = LukasResponseParser.parseTurnJson(mistakeJson)
        assertTrue(parsedMistake.hasGrammarMistake)
        assertEquals("Gerne! Welche Größe möchten Sie?", parsedMistake.replyGerman)
        assertEquals("Ich möchte einen Kaffee, bitte.", parsedMistake.correctedGerman)
        assertTrue(parsedMistake.arabicTip.isNotBlank())

        val cleanJson = """
            {
              "replyGerman": "Das macht drei Euro, bitte.",
              "replyArabic": "الحساب ثلاثة يورو، من فضلك.",
              "hasGrammarMistake": false,
              "correctedGerman": "",
              "arabicTip": ""
            }
        """.trimIndent()

        val parsedClean = LukasResponseParser.parseTurnJson(cleanJson)
        assertFalse(parsedClean.hasGrammarMistake)
        assertEquals("Das macht drei Euro, bitte.", parsedClean.replyGerman)
    }

    @Test
    fun parseTranslatedSubtitlesJson_parsesAllPairs() {
        val json = """
            {
              "lines": [
                {"german": "Guten Tag!", "arabic": "نهارك سعيد!"},
                {"german": "Wo ist der Bahnhof?", "arabic": "أين محطة القطار؟"}
              ]
            }
        """.trimIndent()

        val lines = LukasResponseParser.parseTranslatedSubtitlesJson(json)
        assertEquals(2, lines.size)
        assertEquals("Guten Tag!", lines[0].germanText)
        assertEquals("أين محطة القطار؟", lines[1].arabicText)
    }

    @Test
    fun inlineDiffBuilder_marksRemovedErrorsAndAddedCorrections() {
        val segments = InlineDiffBuilder.computeDiff(
            original = "Ich gehe morgen in die Supermarkt.",
            corrected = "Ich gehe morgen in den Supermarkt."
        )
        assertTrue(segments.any { it.op == DiffOp.REMOVED && it.text == "die" })
        assertTrue(segments.any { it.op == DiffOp.ADDED && it.text == "den" })
        assertTrue(segments.any { it.op == DiffOp.EQUAL && it.text == "Supermarkt." })
    }

    @Test
    fun communityAndChatSeeds_haveExpectedRoomsAndPosts() {
        assertTrue(CommunitySeedData.samplePosts.size >= 5)
        assertTrue(CommunitySeedData.samplePosts.any { it.authorLocation.contains("Morocco") })
        assertTrue(CommunitySeedData.samplePosts.any { it.isVoiceNote })

        val speakingRooms = ChatRoomsSeedData.initialThreads.filter { it.type == ChatThreadType.SPEAKING_ROOM }
        assertTrue(speakingRooms.size >= 3)
        assertTrue(speakingRooms.all { it.maxSeats == 8 && it.participants.size <= 8 })

        val partners = ChatRoomsSeedData.initialThreads.filter { it.type == ChatThreadType.PRACTICE_PARTNER }
        assertTrue(partners.size >= 3)
    }

    @Test
    fun parseDraftCheckJson_parsesCorrectionAndExplanation() {
        val json = """
            {
              "isCorrect": false,
              "correctedGerman": "Ich habe einen Termin am Montag.",
              "arabicExplanation": "كلمة Termin مذكر فتأخذ einen في حالة النصب."
            }
        """.trimIndent()

        val result = LukasResponseParser.parseDraftCheckJson("Ich habe ein Termin am Montag.", json)
        assertFalse(result.isCorrect)
        assertEquals("Ich habe einen Termin am Montag.", result.correctedGerman)
        assertTrue(result.arabicExplanation.isNotBlank())
    }
}
