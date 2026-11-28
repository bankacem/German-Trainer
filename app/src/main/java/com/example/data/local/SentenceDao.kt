package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SentenceDao {
    @Query("SELECT * FROM sentences ORDER BY id ASC")
    fun getAllSentences(): Flow<List<SentenceEntity>>

    @Query("SELECT COUNT(*) FROM sentences")
    suspend fun getSentenceCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSentences(sentences: List<SentenceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSentence(sentence: SentenceEntity): Long

    @Update
    suspend fun updateSentence(sentence: SentenceEntity)

    @Query("DELETE FROM sentences WHERE id = :id")
    suspend fun deleteSentence(id: Int)
}
