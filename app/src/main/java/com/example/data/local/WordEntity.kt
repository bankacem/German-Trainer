package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "words")
data class WordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val german: String,
    val arabicPronunciation: String,
    val arabicMeaning: String,
    val article: String = "", // "der", "die", "das", or ""
    val isKnown: Boolean = false,
    val srsStage: Int = 0, // 0 = initial, 1 = 1 day, 2 = 3 days, 3 = 7 days, 4 = 14 days, 5 = 30 days
    val nextReviewTimestamp: Long = 0L,
    val timesReviewed: Int = 0,
    val timesCorrect: Int = 0,
    val isCustom: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
