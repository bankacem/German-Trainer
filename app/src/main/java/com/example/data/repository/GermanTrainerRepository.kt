package com.example.data.repository

import com.example.data.InitialData
import com.example.data.local.AppDatabase
import com.example.data.local.QuizStatsEntity
import com.example.data.local.SentenceEntity
import com.example.data.local.WordEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class GermanTrainerRepository(private val db: AppDatabase) {

    private val wordDao = db.wordDao()
    private val sentenceDao = db.sentenceDao()
    private val quizStatsDao = db.quizStatsDao()

    val allWords: Flow<List<WordEntity>> = wordDao.getAllWords()
    val allSentences: Flow<List<SentenceEntity>> = sentenceDao.getAllSentences()
    val quizStats: Flow<QuizStatsEntity?> = quizStatsDao.getStats()

    suspend fun ensureInitialDataLoaded() = withContext(Dispatchers.IO) {
        try {
            if (wordDao.getWordCount() == 0) {
                wordDao.insertWords(InitialData.getDefaultWords())
            }
            if (sentenceDao.getSentenceCount() == 0) {
                sentenceDao.insertSentences(InitialData.getDefaultSentences())
            }
            val currentStats = quizStatsDao.getStats().first()
            if (currentStats == null) {
                quizStatsDao.insertOrUpdate(QuizStatsEntity())
            }
        } catch (e: Exception) {
            android.util.Log.e("Repository", "Initial data load note: ${e.message}")
        }
    }

    suspend fun markWordKnown(word: WordEntity) = withContext(Dispatchers.IO) {
        val nextStage = (word.srsStage + 1).coerceAtMost(5)
        val intervalDays = when (nextStage) {
            1 -> 1L
            2 -> 3L
            3 -> 7L
            4 -> 14L
            else -> 30L
        }
        val intervalMs = intervalDays * 24L * 60L * 60L * 1000L
        val updatedWord = word.copy(
            isKnown = true,
            srsStage = nextStage,
            nextReviewTimestamp = System.currentTimeMillis() + intervalMs,
            timesReviewed = word.timesReviewed + 1,
            timesCorrect = word.timesCorrect + 1
        )
        wordDao.updateWord(updatedWord)
    }

    suspend fun markWordStillLearning(word: WordEntity) = withContext(Dispatchers.IO) {
        val updatedWord = word.copy(
            isKnown = false,
            srsStage = 0,
            nextReviewTimestamp = System.currentTimeMillis() - 1000L, // due now / next session
            timesReviewed = word.timesReviewed + 1
        )
        wordDao.updateWord(updatedWord)
    }

    suspend fun addNewWord(german: String, arabicPronunciation: String, arabicMeaning: String) = withContext(Dispatchers.IO) {
        val cleanGerman = german.trim()
        val lowerGerman = cleanGerman.lowercase()
        val detectedArticle = when {
            lowerGerman.startsWith("der ") -> "der"
            lowerGerman.startsWith("die ") -> "die"
            lowerGerman.startsWith("das ") -> "das"
            else -> ""
        }
        val newWord = WordEntity(
            german = cleanGerman,
            arabicPronunciation = arabicPronunciation.trim(),
            arabicMeaning = arabicMeaning.trim(),
            article = detectedArticle,
            isKnown = false,
            srsStage = 0,
            nextReviewTimestamp = 0L,
            isCustom = true
        )
        wordDao.insertWord(newWord)
    }

    suspend fun deleteWord(wordId: Int) = withContext(Dispatchers.IO) {
        wordDao.deleteWord(wordId)
    }

    suspend fun markSentenceCompleted(sentenceId: Int) = withContext(Dispatchers.IO) {
        val currentList = sentenceDao.getAllSentences().first()
        val sentence = currentList.find { it.id == sentenceId } ?: return@withContext
        val updated = sentence.copy(
            completedTimes = sentence.completedTimes + 1,
            lastCompletedTimestamp = System.currentTimeMillis()
        )
        sentenceDao.updateSentence(updated)
    }

    suspend fun addNewSentence(
        sentence: String,
        targetWord: String,
        arabicTranslation: String,
        note: String
    ) = withContext(Dispatchers.IO) {
        val newSentence = SentenceEntity(
            sentence = sentence.trim(),
            targetWord = targetWord.trim(),
            arabicTranslation = arabicTranslation.trim(),
            note = note.trim(),
            completedTimes = 0,
            lastCompletedTimestamp = 0L,
            isCustom = true
        )
        sentenceDao.insertSentence(newSentence)
    }

    suspend fun deleteSentence(sentenceId: Int) = withContext(Dispatchers.IO) {
        sentenceDao.deleteSentence(sentenceId)
    }

    suspend fun recordQuizResult(score: Int, totalQuestions: Int) = withContext(Dispatchers.IO) {
        val current = quizStatsDao.getStats().first() ?: QuizStatsEntity()
        val updated = current.copy(
            totalQuizzesTaken = current.totalQuizzesTaken + 1,
            totalQuestionsAnswered = current.totalQuestionsAnswered + totalQuestions,
            totalCorrectAnswers = current.totalCorrectAnswers + score,
            bestScore = maxOf(current.bestScore, score)
        )
        quizStatsDao.insertOrUpdate(updated)
    }
}
