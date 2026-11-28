package com.example

import com.example.audio.PronunciationEvaluator
import com.example.audio.PronunciationWordState
import com.example.data.remote.PRIVATE_WORD_ID_MAX
import com.example.data.remote.PRIVATE_WORD_ID_MIN
import com.example.data.remote.PrivateDailySeedCatalog
import com.example.data.remote.PrivateDailySentenceDocument
import com.example.data.remote.deriveFocusPhrase
import com.example.data.remote.isOwnerPrivateAccount
import com.example.ui.screens.normalizeForTypingCheck
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivateDailyListTest {

    @Test
    fun `owner email check is case-insensitive and requires verification`() {
        assertTrue(isOwnerPrivateAccount("dhaichione@gmail.com", true))
        assertTrue(isOwnerPrivateAccount(" Dhaichione@gmail.com ", true))
        assertTrue(isOwnerPrivateAccount("DHAICHIONE@GMAIL.COM", true))

        assertFalse(isOwnerPrivateAccount("dhaichione@gmail.com", false))
        assertFalse(isOwnerPrivateAccount("otheruser@gmail.com", true))
        assertFalse(isOwnerPrivateAccount(null, true))
        assertFalse(isOwnerPrivateAccount("", true))
    }

    @Test
    fun `seed catalog contains all 18 requested sentences with valid ids and translations`() {
        val entries = PrivateDailySeedCatalog.initialEntries
        assertEquals(18, entries.size)
        assertEquals(18, entries.map { it.docId }.toSet().size)
        assertEquals(18, entries.map { it.stableWordId }.toSet().size)
        assertTrue(entries.all { it.stableWordId in PRIVATE_WORD_ID_MIN..PRIVATE_WORD_ID_MAX })
        assertTrue(entries.all { it.germanText.isNotBlank() && it.arabicTranslation.isNotBlank() })

        val expectedGerman = listOf(
            "Ich fahre einen Lkw.",
            "Ich trinke Wasser.",
            "Ich esse Brot.",
            "Ich sehe einen Bus.",
            "Ich gehe nach Hause.",
            "Ich bin Fahrer.",
            "Der Bus kommt.",
            "Ich koche heute.",
            "Das Haus ist groß.",
            "Das ist die Schule.",
            "Wir essen heute.",
            "Ich zähle: eins, zwei, drei, vier, fünf.",
            "Ich bin neununddreißig Jahre alt.",
            "Es ist acht Uhr morgens.",
            "Die Schule beginnt um acht Uhr.",
            "Heute ist Dienstag. Morgen ist Mittwoch.",
            "Ich lerne jeden Tag eine Stunde Deutsch.",
            "Wie spät ist es? — Es ist halb neun."
        )
        assertEquals(expectedGerman, entries.map { it.germanText })

        val docs = entries.map {
            PrivateDailySentenceDocument(
                id = it.docId,
                userId = "uid_owner",
                germanText = it.germanText,
                arabicTranslation = it.arabicTranslation,
                focusWord = it.focusWord,
                stableWordId = it.stableWordId.toLong(),
                orderIndex = it.orderIndex.toLong()
            )
        }
        val unit = PrivateDailySeedCatalog.buildCurriculumUnit(docs)
        assertEquals(18, unit.words.size)
        assertEquals(0, unit.unitNumber)
    }

    @Test
    fun `em-dash and punctuation normalize cleanly for typing and pronunciation`() {
        val target = "Wie spät ist es? — Es ist halb neun."
        val typed = "Wie spät ist es Es ist halb neun"
        assertEquals(normalizeForTypingCheck(target), normalizeForTypingCheck(typed))

        val evaluated = PronunciationEvaluator.evaluateSentence(
            targetSentence = target,
            spokenTranscript = "Wie spät ist es es ist halb neun"
        )
        assertTrue(evaluated.isNotEmpty())
        assertTrue(evaluated.all { it.state == PronunciationWordState.MATCHED })

        assertEquals("einen Lkw", deriveFocusPhrase("Ich fahre einen Lkw."))
    }
}
