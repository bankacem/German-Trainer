package com.example

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.example.ui.screens.CharTypingState
import com.example.ui.screens.WordTypingStage
import com.example.ui.screens.computeSentenceWordStages
import com.example.ui.screens.normalizeForTypingCheck
import com.example.ui.screens.sanitizeTypingTextFieldValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TypingCheckTest {

    @Test
    fun `matches sentence ignoring trailing punctuation and case`() {
        val target = "Ich habe am Montag Unterricht."
        assertEquals(
            normalizeForTypingCheck(target),
            normalizeForTypingCheck("ich habe am montag unterricht")
        )
    }

    @Test
    fun `treats eszett and ss equivalently for German typing`() {
        val target = "Das Haus ist groß!"
        assertEquals(
            normalizeForTypingCheck(target),
            normalizeForTypingCheck("das haus ist gross")
        )
    }

    @Test
    fun `does not match incomplete sentence`() {
        val target = "Guten Morgen, wie geht es Ihnen?"
        assertNotEquals(
            normalizeForTypingCheck(target),
            normalizeForTypingCheck("Guten Morgen")
        )
    }

    @Test
    fun `computeSentenceWordStages marks completed words green and current word active`() {
        val target = "Ich gehe nach Hause"
        val stages = computeSentenceWordStages(target, "ich gehe n")

        assertEquals(4, stages.size)
        assertEquals(WordTypingStage.COMPLETED, stages[0].stage) // Ich
        assertEquals(WordTypingStage.COMPLETED, stages[1].stage) // gehe
        assertEquals(WordTypingStage.ACTIVE, stages[2].stage)    // nach
        assertEquals(WordTypingStage.UPCOMING, stages[3].stage)  // Hause
    }

    @Test
    fun `leading and double spaces do not turn subsequent words red`() {
        val target = "Meine Mutter kocht heute sehr gut."
        val stages = computeSentenceWordStages(target, "  Meine   Mutter  ko")

        assertEquals(WordTypingStage.COMPLETED, stages[0].stage)
        assertEquals(WordTypingStage.COMPLETED, stages[1].stage)
        assertEquals(WordTypingStage.ACTIVE, stages[2].stage)
        assertTrue(stages[2].charFeedbacks.take(2).all { it.state == CharTypingState.MATCHED })
        assertFalse(stages.flatMap { it.charFeedbacks }.any { it.state == CharTypingState.INCORRECT })
    }

    @Test
    fun `typing ss for eszett does not shift subsequent words into red`() {
        val target = "Das Haus ist groß und hell."
        val stages = computeSentenceWordStages(target, "Das Haus ist gross u")

        assertEquals(WordTypingStage.COMPLETED, stages[3].stage) // groß matched by gross
        assertEquals(WordTypingStage.ACTIVE, stages[4].stage)    // und
        assertEquals(CharTypingState.MATCHED, stages[4].charFeedbacks[0].state) // 'u' matched, NOT red
        assertTrue(stages[4].charFeedbacks[1].isCursor)
        assertFalse(stages.flatMap { it.charFeedbacks }.any { it.state == CharTypingState.INCORRECT })
    }

    @Test
    fun `halfway ss typing on eszett does not flash red`() {
        val target = "Das Haus ist groß und hell."
        val stages = computeSentenceWordStages(target, "Das Haus ist gros")

        assertEquals(WordTypingStage.ACTIVE, stages[3].stage)
        assertFalse(stages[3].charFeedbacks.any { it.state == CharTypingState.INCORRECT })
        assertTrue(stages[3].charFeedbacks.last().isCursor)
    }

    @Test
    fun `skipping mid-sentence comma keeps following words aligned and green or blue`() {
        val target = "Guten Morgen, wie geht es Ihnen?"
        val stages = computeSentenceWordStages(target, "Guten Morgen w")

        assertEquals(WordTypingStage.COMPLETED, stages[0].stage)
        assertEquals(WordTypingStage.COMPLETED, stages[1].stage) // Morgen,
        assertEquals(WordTypingStage.ACTIVE, stages[2].stage)    // wie
        assertEquals(CharTypingState.MATCHED, stages[2].charFeedbacks[0].state)
        assertFalse(stages.flatMap { it.charFeedbacks }.any { it.state == CharTypingState.INCORRECT })
    }

    @Test
    fun `decomposed NFD umlauts normalize and match precomposed German words`() {
        val decomposed = "o\u0308ffnen"
        assertEquals(normalizeForTypingCheck("öffnen"), normalizeForTypingCheck(decomposed))
        val stages = computeSentenceWordStages("öffnen", decomposed)
        assertEquals(WordTypingStage.COMPLETED, stages[0].stage)
        assertTrue(stages[0].charFeedbacks.all { it.state == CharTypingState.MATCHED })
    }

    @Test
    fun `tap selection change snaps caret back to end so next key never prepends at index zero`() {
        val previous = TextFieldValue(text = "Mutt", selection = TextRange(4))
        val tappedAtStart = TextFieldValue(text = "Mutt", selection = TextRange(0))

        val sanitized = sanitizeTypingTextFieldValue(previous, tappedAtStart)
        assertEquals("Mutt", sanitized.text)
        assertEquals(TextRange(4), sanitized.selection)
    }
}

