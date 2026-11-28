package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sentences")
data class SentenceEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val sentence: String,
    val targetWord: String,
    val arabicTranslation: String,
    val note: String = "",
    val completedTimes: Int = 0,
    val lastCompletedTimestamp: Long = 0L,
    val isCustom: Boolean = false
)
