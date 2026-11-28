package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object StreakCalculator {
    private const val DATE_PATTERN = "yyyy-MM-dd"

    fun todayDateString(nowMillis: Long = System.currentTimeMillis()): String {
        val formatter = SimpleDateFormat(DATE_PATTERN, Locale.US)
        return formatter.format(Date(nowMillis))
    }

    fun computeUpdatedStreak(
        currentStreak: Int,
        lastActiveDate: String,
        todayDate: String
    ): Pair<Int, String> {
        if (todayDate.isBlank()) return maxOf(1, currentStreak) to lastActiveDate
        if (lastActiveDate == todayDate) {
            return maxOf(1, currentStreak) to todayDate
        }
        val yesterdayDate = shiftDateByDays(todayDate, -1)
        val nextStreak = if (lastActiveDate.isNotBlank() && lastActiveDate == yesterdayDate) {
            (currentStreak.coerceAtLeast(0)) + 1
        } else {
            1
        }
        return nextStreak to todayDate
    }

    fun computeCompletedUnitsCount(
        units: List<CurriculumUnit>,
        completedWordIds: Set<Int>
    ): Int {
        return units.count { unit ->
            unit.words.isNotEmpty() && unit.words.all { it.id in completedWordIds }
        }
    }

    private fun shiftDateByDays(dateStr: String, deltaDays: Int): String? {
        return try {
            val formatter = SimpleDateFormat(DATE_PATTERN, Locale.US).apply {
                isLenient = false
            }
            val parsed = formatter.parse(dateStr) ?: return null
            val cal = Calendar.getInstance()
            cal.time = parsed
            cal.add(Calendar.DAY_OF_YEAR, deltaDays)
            formatter.format(cal.time)
        } catch (_: Exception) {
            null
        }
    }
}
