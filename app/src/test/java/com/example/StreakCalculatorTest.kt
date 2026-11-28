package com.example

import com.example.data.CefrLevel
import com.example.data.CurriculumUnit
import com.example.data.CurriculumWord
import com.example.data.StreakCalculator
import org.junit.Assert.assertEquals
import org.junit.Test

class StreakCalculatorTest {

    @Test
    fun `first day sets streak to 1`() {
        val (streak, date) = StreakCalculator.computeUpdatedStreak(
            currentStreak = 0,
            lastActiveDate = "",
            todayDate = "2026-11-18"
        )
        assertEquals(1, streak)
        assertEquals("2026-11-18", date)
    }

    @Test
    fun `same calendar day keeps current streak`() {
        val (streak, date) = StreakCalculator.computeUpdatedStreak(
            currentStreak = 4,
            lastActiveDate = "2026-11-18",
            todayDate = "2026-11-18"
        )
        assertEquals(4, streak)
        assertEquals("2026-11-18", date)
    }

    @Test
    fun `consecutive day increments streak`() {
        val (streak, date) = StreakCalculator.computeUpdatedStreak(
            currentStreak = 4,
            lastActiveDate = "2026-11-17",
            todayDate = "2026-11-18"
        )
        assertEquals(5, streak)
        assertEquals("2026-11-18", date)
    }

    @Test
    fun `gap larger than one day resets streak to 1`() {
        val (streak, date) = StreakCalculator.computeUpdatedStreak(
            currentStreak = 7,
            lastActiveDate = "2026-11-15",
            todayDate = "2026-11-18"
        )
        assertEquals(1, streak)
        assertEquals("2026-11-18", date)
    }

    @Test
    fun `completed units counts only units with all words completed`() {
        val unit1 = sampleUnit(1, listOf(101, 102))
        val unit2 = sampleUnit(2, listOf(201, 202))
        val count = StreakCalculator.computeCompletedUnitsCount(
            units = listOf(unit1, unit2),
            completedWordIds = setOf(101, 102, 201)
        )
        assertEquals(1, count)
    }

    private fun sampleUnit(unitNum: Int, wordIds: List<Int>): CurriculumUnit {
        return CurriculumUnit(
            level = CefrLevel.A1,
            unitNumber = unitNum,
            titleGerman = "Unit $unitNum",
            titleEnglish = "Unit $unitNum",
            titleArabic = "وحدة $unitNum",
            dailySpeechPercent = 20,
            tag = "Type & Speak",
            words = wordIds.map { id ->
                CurriculumWord(
                    id = id,
                    unitNumber = unitNum,
                    word = "Wort $id",
                    article = "",
                    targetWord = "Wort",
                    arabicTranslation = "كلمة",
                    germanDefinition = "Def",
                    arabicDefinition = "تعريف",
                    exampleSentence = "Satz $id.",
                    exampleArabic = "جملة"
                )
            },
            lessons = emptyList(),
            dialogue = null
        )
    }
}
