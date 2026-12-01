package com.example.ui

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GermanDraftCheckResult
import com.example.ai.GermanScenario
import com.example.ai.LukasAiRepository
import com.example.ai.LukasChatMessage
import com.example.ai.LukasUiState
import com.example.audio.GermanTtsManager
import com.example.audio.OfflineAssetPackManager
import com.example.audio.PackDownloadState
import com.example.community.ChatRoomsSeedData
import com.example.community.ChatThreadSummary
import com.example.community.CommunityComment
import com.example.community.CommunityPost
import com.example.community.CommunitySeedData
import com.example.community.RoomMessage
import com.example.community.RoomParticipant
import com.example.community.SentenceCorrection
import com.example.auth.LearnerSessionInfo
import com.example.data.CefrLevel
import com.example.data.CurriculumLesson
import com.example.data.CurriculumLoader
import com.example.data.CurriculumUnit
import com.example.data.CurriculumWord
import com.example.data.StreakCalculator
import com.example.data.local.AppDatabase
import com.example.data.local.QuizStatsEntity
import com.example.data.local.SentenceEntity
import com.example.data.local.WordEntity
import com.example.data.remote.PRIVATE_WORD_ID_MAX
import com.example.data.remote.PRIVATE_WORD_ID_MIN
import com.example.data.remote.PrivateDailyListRepository
import com.example.data.remote.PrivateDailySeedCatalog
import com.example.data.remote.PrivateDailySentenceDocument
import com.example.data.remote.UserProgressFirestoreRepository
import com.example.data.remote.isOwnerPrivateAccount
import com.example.data.repository.GermanTrainerRepository
import com.example.notifications.DailyStudyReminder
import com.example.shadowing.CuratedGermanClip
import com.example.shadowing.CuratedGermanClipsRepository
import com.example.shadowing.SubtitleLine
import com.example.shadowing.YouTubeUrlParser
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

enum class CardFilterMode {
    DUE_TODAY,
    ALL_WORDS,
    STILL_LEARNING
}

enum class CardStudyMode {
    FLIP_CARD,
    TYPE_WORD
}

enum class CatlanguStep {
    HEAR,
    TYPE,
    SAY
}

enum class TypeFeedback {
    NONE,
    CORRECT,
    INCORRECT
}

enum class QuizQuestionType {
    ARABIC_TO_GERMAN,
    GERMAN_TO_ARABIC
}

data class QuizQuestion(
    val id: Int,
    val type: QuizQuestionType,
    val promptText: String,
    val promptPronunciation: String? = null,
    val promptArticle: String? = null,
    val correctAnswer: String,
    val options: List<String>,
    val selectedOption: String? = null,
    val isAnswered: Boolean = false,
    val isCorrect: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val repository = GermanTrainerRepository(database)
    val ttsManager = GermanTtsManager(application)
    private val offlineAssetPackManager = OfflineAssetPackManager(application) {
        ttsManager.reloadPackIndex()
        ttsManager.clearAudioError()
    }
    val offlinePackState: StateFlow<PackDownloadState> = offlineAssetPackManager.state

    val isSpeaking: StateFlow<Boolean> = ttsManager.isSpeaking
    val isSynthesizingAudio: StateFlow<Boolean> = ttsManager.isSynthesizing
    val audioError: StateFlow<String?> = ttsManager.audioError
    val currentSpeechRate: StateFlow<Float> = ttsManager.currentRate
    val selectedStudioVoice: StateFlow<String> = ttsManager.selectedVoice

    val allWords: StateFlow<List<WordEntity>> = repository.allWords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSentences: StateFlow<List<SentenceEntity>> = repository.allSentences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val quizStats: StateFlow<QuizStatsEntity> = repository.quizStats
        .map { it ?: QuizStatsEntity() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), QuizStatsEntity())

    // Cards state
    private val _cardFilterMode = MutableStateFlow(CardFilterMode.ALL_WORDS)
    val cardFilterMode: StateFlow<CardFilterMode> = _cardFilterMode.asStateFlow()

    private val _cardStudyMode = MutableStateFlow(CardStudyMode.FLIP_CARD)
    val cardStudyMode: StateFlow<CardStudyMode> = _cardStudyMode.asStateFlow()

    private val _currentCardIndex = MutableStateFlow(0)
    val currentCardIndex: StateFlow<Int> = _currentCardIndex.asStateFlow()

    private val _isCardFlipped = MutableStateFlow(false)
    val isCardFlipped: StateFlow<Boolean> = _isCardFlipped.asStateFlow()

    // Active typing practice on Cards
    private val _cardTypedWord = MutableStateFlow("")
    val cardTypedWord: StateFlow<String> = _cardTypedWord.asStateFlow()

    private val _cardTypeFeedback = MutableStateFlow(TypeFeedback.NONE)
    val cardTypeFeedback: StateFlow<TypeFeedback> = _cardTypeFeedback.asStateFlow()

    private val _cardLetterHintCount = MutableStateFlow(0)
    val cardLetterHintCount: StateFlow<Int> = _cardLetterHintCount.asStateFlow()

    val activeCardDeck: StateFlow<List<WordEntity>> = combine(
        allWords,
        _cardFilterMode
    ) { words, mode ->
        val now = System.currentTimeMillis()
        when (mode) {
            CardFilterMode.DUE_TODAY -> words.filter { it.nextReviewTimestamp <= now }
            CardFilterMode.ALL_WORDS -> words
            CardFilterMode.STILL_LEARNING -> words.filter { !it.isKnown }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Catlangu / Listen-Type-Say state
    private val _catlanguSentenceIndex = MutableStateFlow(0)
    val catlanguSentenceIndex: StateFlow<Int> = _catlanguSentenceIndex.asStateFlow()

    private val _catlanguStep = MutableStateFlow(CatlanguStep.HEAR)
    val catlanguStep: StateFlow<CatlanguStep> = _catlanguStep.asStateFlow()

    private val _typedWord = MutableStateFlow("")
    val typedWord: StateFlow<String> = _typedWord.asStateFlow()

    private val _typeFeedback = MutableStateFlow(TypeFeedback.NONE)
    val typeFeedback: StateFlow<TypeFeedback> = _typeFeedback.asStateFlow()

    private val _sayRepetitions = MutableStateFlow(0)
    val sayRepetitions: StateFlow<Int> = _sayRepetitions.asStateFlow()

    private val _sentenceLetterHintCount = MutableStateFlow(0)
    val sentenceLetterHintCount: StateFlow<Int> = _sentenceLetterHintCount.asStateFlow()

    // Quiz state
    private val _quizQuestions = MutableStateFlow<List<QuizQuestion>>(emptyList())
    val quizQuestions: StateFlow<List<QuizQuestion>> = _quizQuestions.asStateFlow()

    private val _currentQuizIndex = MutableStateFlow(0)
    val currentQuizIndex: StateFlow<Int> = _currentQuizIndex.asStateFlow()

    private val _roundScore = MutableStateFlow(0)
    val roundScore: StateFlow<Int> = _roundScore.asStateFlow()

    private val _isQuizFinished = MutableStateFlow(false)
    val isQuizFinished: StateFlow<Boolean> = _isQuizFinished.asStateFlow()

    // Add Word & Sentence Dialogs
    private val _showAddWordDialog = MutableStateFlow(false)
    val showAddWordDialog: StateFlow<Boolean> = _showAddWordDialog.asStateFlow()

    private val _showAddSentenceDialog = MutableStateFlow(false)
    val showAddSentenceDialog: StateFlow<Boolean> = _showAddSentenceDialog.asStateFlow()

    // --- Catlangu Curriculum, Auth Session & Progress State ---
    private val progressPrefs = try {
        application.getSharedPreferences("catlangu_progress", Context.MODE_PRIVATE)
    } catch (_: Throwable) {
        null
    }
    private val firestoreRepository by lazy { UserProgressFirestoreRepository(application) }
    private val privateDailyRepository by lazy { PrivateDailyListRepository(application) }
    private var firestoreSyncJob: Job? = null
    private var privateDailySyncJob: Job? = null

    private val _a1Units = MutableStateFlow<List<CurriculumUnit>>(emptyList())
    val a1Units: StateFlow<List<CurriculumUnit>> = _a1Units.asStateFlow()

    private val _a2Units = MutableStateFlow<List<CurriculumUnit>>(emptyList())
    val a2Units: StateFlow<List<CurriculumUnit>> = _a2Units.asStateFlow()

    private val _b1Units = MutableStateFlow<List<CurriculumUnit>>(emptyList())
    val b1Units: StateFlow<List<CurriculumUnit>> = _b1Units.asStateFlow()

    private val _b1PlusUnits = MutableStateFlow<List<CurriculumUnit>>(emptyList())
    val b1PlusUnits: StateFlow<List<CurriculumUnit>> = _b1PlusUnits.asStateFlow()

    private val _b2Units = MutableStateFlow<List<CurriculumUnit>>(emptyList())
    val b2Units: StateFlow<List<CurriculumUnit>> = _b2Units.asStateFlow()

    private val _careerUnits = MutableStateFlow<List<CurriculumUnit>>(emptyList())
    val careerUnits: StateFlow<List<CurriculumUnit>> = _careerUnits.asStateFlow()

    private val _isCareerMode = MutableStateFlow(false)
    val isCareerMode: StateFlow<Boolean> = _isCareerMode.asStateFlow()

    private val _isOwnerPrivateListEnabled = MutableStateFlow(false)
    val isOwnerPrivateListEnabled: StateFlow<Boolean> = _isOwnerPrivateListEnabled.asStateFlow()

    private val _privateDailySentences = MutableStateFlow<List<PrivateDailySentenceDocument>>(emptyList())
    val privateDailySentences: StateFlow<List<PrivateDailySentenceDocument>> = _privateDailySentences.asStateFlow()

    private val _isPrivateDailySaving = MutableStateFlow(false)
    val isPrivateDailySaving: StateFlow<Boolean> = _isPrivateDailySaving.asStateFlow()

    private val _privateDailyError = MutableStateFlow<String?>(null)
    val privateDailyError: StateFlow<String?> = _privateDailyError.asStateFlow()

    val privateDailyUnit: StateFlow<CurriculumUnit?> = combine(
        _isOwnerPrivateListEnabled,
        _privateDailySentences
    ) { enabled, sentences ->
        if (!enabled) null else PrivateDailySeedCatalog.buildCurriculumUnit(sentences)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _selectedCefrLevel = MutableStateFlow(CefrLevel.A1)
    val selectedCefrLevel: StateFlow<CefrLevel> = _selectedCefrLevel.asStateFlow()

    private val _completedCurriculumWordIds = MutableStateFlow<Set<Int>>(emptySet())
    val completedCurriculumWordIds: StateFlow<Set<Int>> = _completedCurriculumWordIds.asStateFlow()

    // Career word IDs (800101..800825) are persisted locally on-device so Firestore <= 1000 rule stays intact ($0 cost)
    private val _careerCompletedWordIds = MutableStateFlow<Set<Int>>(emptySet())
    val allCompletedWordIds: StateFlow<Set<Int>> = combine(
        _completedCurriculumWordIds,
        _careerCompletedWordIds
    ) { cefrIds, careerIds ->
        cefrIds + careerIds
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    private val _savedWordIds = MutableStateFlow<Set<Int>>(emptySet())
    val savedWordIds: StateFlow<Set<Int>> = _savedWordIds.asStateFlow()

    // Smart Review weak words, Daily Habit Goal, Article & Goethe Stats, and Daily Reminder (all $0 local)
    private val _weakWordIds = MutableStateFlow<Set<Int>>(emptySet())
    val weakWordIds: StateFlow<Set<Int>> = _weakWordIds.asStateFlow()

    private val _dailyGoalTarget = MutableStateFlow(10)
    val dailyGoalTarget: StateFlow<Int> = _dailyGoalTarget.asStateFlow()

    private val _todayWordsCount = MutableStateFlow(0)
    val todayWordsCount: StateFlow<Int> = _todayWordsCount.asStateFlow()

    private val _articleBestAccuracy = MutableStateFlow(0)
    val articleBestAccuracy: StateFlow<Int> = _articleBestAccuracy.asStateFlow()

    private val _articleTotalAnswered = MutableStateFlow(0)
    val articleTotalAnswered: StateFlow<Int> = _articleTotalAnswered.asStateFlow()

    private val _goetheBestScores = MutableStateFlow<Map<String, Int>>(emptyMap())
    val goetheBestScores: StateFlow<Map<String, Int>> = _goetheBestScores.asStateFlow()

    private val _isDailyReminderEnabled = MutableStateFlow(false)
    val isDailyReminderEnabled: StateFlow<Boolean> = _isDailyReminderEnabled.asStateFlow()

    private val _lukasRemainingToday = MutableStateFlow(LUKAS_DAILY_FREE_QUOTA)
    val lukasRemainingToday: StateFlow<Int> = _lukasRemainingToday.asStateFlow()

    private val _xp = MutableStateFlow(0)
    val xp: StateFlow<Int> = _xp.asStateFlow()

    private val _streakDays = MutableStateFlow(0)
    val streakDays: StateFlow<Int> = _streakDays.asStateFlow()

    private val _lastActiveDate = MutableStateFlow("")
    val lastActiveDate: StateFlow<String> = _lastActiveDate.asStateFlow()

    private val _isGuestSession = MutableStateFlow(
        safePrefGetBoolean("is_guest_session", false)
    )
    val isGuestSession: StateFlow<Boolean> = _isGuestSession.asStateFlow()

    private val _cloudSyncError = MutableStateFlow<String?>(null)
    val cloudSyncError: StateFlow<String?> = _cloudSyncError.asStateFlow()

    private val allCurriculumUnitsFlow: StateFlow<List<CurriculumUnit>> = combine(
        _a1Units,
        _a2Units,
        _b1Units,
        _b1PlusUnits,
        _b2Units
    ) { a1, a2, b1, b1Plus, b2 ->
        a1 + a2 + b1 + b1Plus + b2
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val completedUnitsCount: StateFlow<Int> = combine(
        allCurriculumUnitsFlow,
        _completedCurriculumWordIds
    ) { allUnits, completedIds ->
        StreakCalculator.computeCompletedUnitsCount(allUnits, completedIds)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Active Shadowing (Catlangu 3-step) queue built from CurriculumWord items
    private val _shadowingWords = MutableStateFlow<List<CurriculumWord>>(emptyList())
    val shadowingWords: StateFlow<List<CurriculumWord>> = _shadowingWords.asStateFlow()

    private val _shadowingIndex = MutableStateFlow(0)
    val shadowingIndex: StateFlow<Int> = _shadowingIndex.asStateFlow()

    private val _activeShadowingTitle = MutableStateFlow("Unit 1 • Wichtige Wörter")
    val activeShadowingTitle: StateFlow<String> = _activeShadowingTitle.asStateFlow()

    // --- Lukas AI German Partner & Scenarios ---
    private val lukasRepository by lazy { LukasAiRepository() }

    private val _activeScenario = MutableStateFlow<GermanScenario?>(null)
    val activeScenario: StateFlow<GermanScenario?> = _activeScenario.asStateFlow()

    private val _lukasMessages = MutableStateFlow<List<LukasChatMessage>>(
        listOf(
            LukasChatMessage(
                id = "lukas_welcome",
                isUser = false,
                germanText = "Hallo! Ich bin Lukas, dein deutscher Sprachpartner. Worüber möchtest du heute sprechen?",
                arabicTranslation = "مرحباً! أنا لوكاس، شريكك لتعلم اللغة الألمانية. عمَّ تود التحدث اليوم؟"
            )
        )
    )
    val lukasMessages: StateFlow<List<LukasChatMessage>> = _lukasMessages.asStateFlow()

    private val _lukasUiState = MutableStateFlow<LukasUiState>(LukasUiState.Idle)
    val lukasUiState: StateFlow<LukasUiState> = _lukasUiState.asStateFlow()

    private val _autoSpeakLukas = MutableStateFlow(true)
    val autoSpeakLukas: StateFlow<Boolean> = _autoSpeakLukas.asStateFlow()

    private var lastPendingUserMessage: String? = null

    // --- YouTube Shadowing Studio State ---
    val curatedYouTubeClips: List<CuratedGermanClip> = CuratedGermanClipsRepository.clips

    private val _activeYouTubeClip = MutableStateFlow(CuratedGermanClipsRepository.clips.first())
    val activeYouTubeClip: StateFlow<CuratedGermanClip> = _activeYouTubeClip.asStateFlow()

    private val _activeSubtitleLine = MutableStateFlow<SubtitleLine?>(
        CuratedGermanClipsRepository.clips.first().subtitles.firstOrNull()
    )
    val activeSubtitleLine: StateFlow<SubtitleLine?> = _activeSubtitleLine.asStateFlow()

    private val _youtubeUrlError = MutableStateFlow<String?>(null)
    val youtubeUrlError: StateFlow<String?> = _youtubeUrlError.asStateFlow()

    private val _isTranslatingSubtitles = MutableStateFlow(false)
    val isTranslatingSubtitles: StateFlow<Boolean> = _isTranslatingSubtitles.asStateFlow()

    private val _subtitleTranslationError = MutableStateFlow<String?>(null)
    val subtitleTranslationError: StateFlow<String?> = _subtitleTranslationError.asStateFlow()

    // --- Community Feed State ---
    private val _communityPosts = MutableStateFlow(CommunitySeedData.samplePosts)
    val communityPosts: StateFlow<List<CommunityPost>> = _communityPosts.asStateFlow()

    // --- Chat Speaking Rooms & Practice Partners State ---
    private val _chatThreads = MutableStateFlow(ChatRoomsSeedData.initialThreads)
    val chatThreads: StateFlow<List<ChatThreadSummary>> = _chatThreads.asStateFlow()

    private val _activeChatThreadId = MutableStateFlow(ChatRoomsSeedData.initialThreads.first().id)
    val activeChatThreadId: StateFlow<String> = _activeChatThreadId.asStateFlow()

    private val _joinedSpeakingRoomIds = MutableStateFlow<Set<String>>(emptySet())
    val joinedSpeakingRoomIds: StateFlow<Set<String>> = _joinedSpeakingRoomIds.asStateFlow()

    private val _isRoomMicLive = MutableStateFlow(false)
    val isRoomMicLive: StateFlow<Boolean> = _isRoomMicLive.asStateFlow()

    private val _isCheckingDraft = MutableStateFlow(false)
    val isCheckingDraft: StateFlow<Boolean> = _isCheckingDraft.asStateFlow()

    private val _draftCheckResult = MutableStateFlow<GermanDraftCheckResult?>(null)
    val draftCheckResult: StateFlow<GermanDraftCheckResult?> = _draftCheckResult.asStateFlow()

    private val _draftCheckError = MutableStateFlow<String?>(null)
    val draftCheckError: StateFlow<String?> = _draftCheckError.asStateFlow()

    init {
        val loadedA1 = CurriculumLoader.loadUnitsForLevel(application, CefrLevel.A1)
        val loadedA2 = CurriculumLoader.loadUnitsForLevel(application, CefrLevel.A2)
        val loadedB1 = CurriculumLoader.loadUnitsForLevel(application, CefrLevel.B1)
        val loadedB1Plus = CurriculumLoader.loadUnitsForLevel(application, CefrLevel.B1_PLUS)
        val loadedB2 = CurriculumLoader.loadUnitsForLevel(application, CefrLevel.B2)
        val loadedCareer = CurriculumLoader.loadCareerUnits(application)
        _a1Units.value = loadedA1
        _a2Units.value = loadedA2
        _b1Units.value = loadedB1
        _b1PlusUnits.value = loadedB1Plus
        _b2Units.value = loadedB2
        _careerUnits.value = loadedCareer
        _completedCurriculumWordIds.value = loadCompletedWordIds()
        _careerCompletedWordIds.value = loadIntSetPref("career_completed_word_ids")
        _savedWordIds.value = loadSavedWordIds()
        _weakWordIds.value = loadIntSetPref("weak_word_ids")
        _dailyGoalTarget.value = safePrefGetInt("daily_goal_target", 10).coerceIn(5, 30)
        _todayWordsCount.value = loadTodayWordsCount()
        _articleBestAccuracy.value = safePrefGetInt("article_best_accuracy", 0)
        _articleTotalAnswered.value = safePrefGetInt("article_total_answered", 0)
        _goetheBestScores.value = loadGoetheBestScores()
        _isDailyReminderEnabled.value = safePrefGetBoolean("daily_reminder_enabled", false)
        _lukasRemainingToday.value = computeRemainingLukasTurns()
        _xp.value = safePrefGetInt("user_xp", 0)
        _streakDays.value = safePrefGetInt("streak_days", 0)
        _lastActiveDate.value = safePrefGetString("last_active_date", "")
        _shadowingWords.value = loadedA1.firstOrNull()?.words ?: emptyList()

        viewModelScope.launch {
            try {
                repository.ensureInitialDataLoaded()
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.w("MainViewModel", "Initial DB seed skipped safely: ${t.message}")
            }
        }

        ttsManager.packStateProvider = { offlineAssetPackManager.state.value }
        ttsManager.onRequestAudioPackDownload = { retryOfflinePackDownload() }
        ensureOfflinePacks()
    }

    fun ensureOfflinePacks() {
        viewModelScope.launch {
            offlineAssetPackManager.downloadMissingPacksIfConfigured()
        }
    }

    fun retryOfflinePackDownload() {
        viewModelScope.launch {
            offlineAssetPackManager.downloadMissingPacksIfConfigured()
        }
    }

    private fun safePrefGetInt(key: String, default: Int): Int = try {
        progressPrefs?.getInt(key, default) ?: default
    } catch (_: Throwable) {
        default
    }

    private fun safePrefGetBoolean(key: String, default: Boolean): Boolean = try {
        progressPrefs?.getBoolean(key, default) ?: default
    } catch (_: Throwable) {
        default
    }

    private fun safePrefGetString(key: String, default: String): String = try {
        progressPrefs?.getString(key, default) ?: default
    } catch (_: Throwable) {
        default
    }

    private fun loadIntSetPref(key: String): Set<Int> {
        return try {
            val raw = progressPrefs?.getStringSet(key, emptySet()) ?: emptySet()
            raw.mapNotNull { it.toIntOrNull() }.toSet()
        } catch (_: Throwable) {
            emptySet()
        }
    }

    private fun saveIntSetPref(key: String, values: Set<Int>) {
        try {
            progressPrefs?.edit()
                ?.putStringSet(key, values.map { it.toString() }.toSet())
                ?.apply()
        } catch (_: Throwable) {
        }
    }

    private fun loadCompletedWordIds(): Set<Int> = loadIntSetPref("completed_word_ids")

    private fun loadSavedWordIds(): Set<Int> = loadIntSetPref("saved_word_ids")

    private fun loadTodayWordsCount(): Int {
        val today = StreakCalculator.todayDateString()
        val storedDate = safePrefGetString("daily_goal_date", "")
        return if (storedDate == today) safePrefGetInt("daily_words_count", 0).coerceAtLeast(0) else 0
    }

    private fun incrementTodayWordsCount() {
        val today = StreakCalculator.todayDateString()
        val next = loadTodayWordsCount() + 1
        _todayWordsCount.value = next
        try {
            progressPrefs?.edit()
                ?.putString("daily_goal_date", today)
                ?.putInt("daily_words_count", next)
                ?.apply()
        } catch (_: Throwable) {
        }
    }

    private fun loadGoetheBestScores(): Map<String, Int> {
        return listOf("A1", "A2", "B1", "B2").associateWith { code ->
            safePrefGetInt("goethe_best_$code", 0)
        }
    }

    private fun computeRemainingLukasTurns(): Int {
        val today = StreakCalculator.todayDateString()
        val storedDate = safePrefGetString("lukas_quota_date", "")
        val used = if (storedDate == today) safePrefGetInt("lukas_used_today", 0).coerceAtLeast(0) else 0
        return (LUKAS_DAILY_FREE_QUOTA - used).coerceIn(0, LUKAS_DAILY_FREE_QUOTA)
    }

    private fun consumeLukasFreeTurn(): Boolean {
        val today = StreakCalculator.todayDateString()
        val storedDate = safePrefGetString("lukas_quota_date", "")
        val used = if (storedDate == today) safePrefGetInt("lukas_used_today", 0).coerceAtLeast(0) else 0
        if (used >= LUKAS_DAILY_FREE_QUOTA) {
            _lukasRemainingToday.value = 0
            return false
        }
        val nextUsed = used + 1
        _lukasRemainingToday.value = (LUKAS_DAILY_FREE_QUOTA - nextUsed).coerceAtLeast(0)
        try {
            progressPrefs?.edit()
                ?.putString("lukas_quota_date", today)
                ?.putInt("lukas_used_today", nextUsed)
                ?.apply()
        } catch (_: Throwable) {
        }
        return true
    }

    fun toggleSaveWord(wordId: Int) {
        val current = _savedWordIds.value
        val updated = if (wordId in current) current - wordId else current + wordId
        _savedWordIds.value = updated
        saveIntSetPref("saved_word_ids", updated)
    }

    private fun persistLocalProgress() {
        try {
            progressPrefs?.edit()
                ?.putStringSet("completed_word_ids", _completedCurriculumWordIds.value.map { it.toString() }.toSet())
                ?.putInt("user_xp", _xp.value)
                ?.putInt("streak_days", _streakDays.value)
                ?.putString("last_active_date", _lastActiveDate.value)
                ?.apply()
        } catch (t: Throwable) {
            Log.w("MainViewModel", "Local progress write failed safely: ${t.message}")
        }
    }

    fun enterGuestMode() {
        clearPrivateDailyListState()
        _isGuestSession.value = true
        try {
            progressPrefs?.edit()?.putBoolean("is_guest_session", true)?.apply()
        } catch (_: Throwable) {
        }
    }

    fun exitGuestMode() {
        _isGuestSession.value = false
        try {
            progressPrefs?.edit()?.putBoolean("is_guest_session", false)?.apply()
        } catch (_: Throwable) {
        }
    }

    private fun clearPrivateDailyListState() {
        privateDailySyncJob?.cancel()
        privateDailySyncJob = null
        _isOwnerPrivateListEnabled.value = false
        _privateDailySentences.value = emptyList()
        _isPrivateDailySaving.value = false
        _privateDailyError.value = null
    }

    fun bindAuthenticatedUser(uid: String, displayName: String?, email: String?, photoUrl: String?) {
        if (uid.isBlank()) return
        exitGuestMode()
        firestoreSyncJob?.cancel()
        firestoreSyncJob = viewModelScope.launch {
            _cloudSyncError.value = null
            try {
                // Push initial or merged local state once, then stay synced with user doc
                syncProgressToFirestore(uid, displayName, email, photoUrl)
                firestoreRepository.observeUserProgress(uid)
                    .collect { remoteDoc ->
                        if (remoteDoc != null) {
                            val mergedWords = _completedCurriculumWordIds.value + remoteDoc.completedWordIds.map { it.toInt() }
                            val mergedXp = maxOf(_xp.value, remoteDoc.xp.toInt())
                            val mergedStreak = maxOf(_streakDays.value, remoteDoc.streakDays.toInt())
                            val mergedDate = if (_lastActiveDate.value >= remoteDoc.lastActiveDate) {
                                _lastActiveDate.value
                            } else {
                                remoteDoc.lastActiveDate
                            }
                            if (mergedWords != _completedCurriculumWordIds.value ||
                                mergedXp != _xp.value ||
                                mergedStreak != _streakDays.value ||
                                mergedDate != _lastActiveDate.value
                            ) {
                                _completedCurriculumWordIds.value = mergedWords
                                _xp.value = mergedXp
                                _streakDays.value = mergedStreak
                                _lastActiveDate.value = mergedDate
                                persistLocalProgress()
                            }
                        }
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.w("MainViewModel", "Cloud sync paused safely: ${t.message}")
                _cloudSyncError.value = t.localizedMessage
            }
        }

        val currentUser = safeCurrentFirebaseUser()
        val resolvedEmail = email ?: currentUser?.email
        val isVerified = currentUser?.isEmailVerified == true
        if (isOwnerPrivateAccount(resolvedEmail, isVerified)) {
            bindOwnerPrivateDailyList(uid)
        } else {
            clearPrivateDailyListState()
        }
    }

    private fun bindOwnerPrivateDailyList(uid: String) {
        privateDailySyncJob?.cancel()
        _isOwnerPrivateListEnabled.value = true
        _privateDailyError.value = null
        privateDailySyncJob = viewModelScope.launch {
            try {
                val seededKey = "private_daily_seeded_$uid"
                if (!safePrefGetBoolean(seededKey, false)) {
                    val seedResult = privateDailyRepository.seedInitialListIfEmpty(uid)
                    seedResult.onSuccess {
                        try {
                            progressPrefs?.edit()?.putBoolean(seededKey, true)?.apply()
                        } catch (_: Throwable) {
                        }
                    }
                    seedResult.onFailure { err ->
                        _privateDailyError.value = err.localizedMessage
                    }
                }
                privateDailyRepository.observePrivateSentences(uid)
                    .collect { docs ->
                        _privateDailySentences.value = docs
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.w("MainViewModel", "Private daily list sync paused safely: ${t.message}")
                _privateDailyError.value = t.localizedMessage
            }
        }
    }

    fun clearPrivateDailyError() {
        _privateDailyError.value = null
    }

    fun addPrivateDailySentence(
        germanText: String,
        arabicTranslation: String,
        focusWord: String = "",
        onSuccess: () -> Unit = {}
    ) {
        val currentUser = safeCurrentFirebaseUser()
        if (currentUser == null ||
            !isOwnerPrivateAccount(currentUser.email, currentUser.isEmailVerified)
        ) {
            return
        }
        if (_isPrivateDailySaving.value) return
        _isPrivateDailySaving.value = true
        _privateDailyError.value = null

        val existing = _privateDailySentences.value
        val nextOrder = (existing.maxOfOrNull { it.orderIndex.toInt() } ?: 0) + 1
        val usedIds = existing.map { it.stableWordId.toInt() }.toSet()
        var candidateId = (existing.maxOfOrNull { it.stableWordId.toInt() } ?: (PRIVATE_WORD_ID_MIN - 1)) + 1
        if (candidateId !in PRIVATE_WORD_ID_MIN..PRIVATE_WORD_ID_MAX || candidateId in usedIds) {
            candidateId = (PRIVATE_WORD_ID_MIN..PRIVATE_WORD_ID_MAX).firstOrNull { it !in usedIds }
                ?: PRIVATE_WORD_ID_MAX
        }

        viewModelScope.launch {
            val result = privateDailyRepository.addSentence(
                userId = currentUser.uid,
                germanText = germanText,
                arabicTranslation = arabicTranslation,
                focusWord = focusWord,
                nextOrderIndex = nextOrder,
                nextStableWordId = candidateId
            )
            _isPrivateDailySaving.value = false
            result.onSuccess { onSuccess() }
            result.onFailure { err ->
                _privateDailyError.value = err.localizedMessage
                    ?: "Could not save your sentence right now."
            }
        }
    }

    fun updatePrivateDailySentence(
        sentenceId: String,
        germanText: String,
        arabicTranslation: String,
        focusWord: String = "",
        onSuccess: () -> Unit = {}
    ) {
        val currentUser = safeCurrentFirebaseUser()
        if (currentUser == null ||
            !isOwnerPrivateAccount(currentUser.email, currentUser.isEmailVerified)
        ) {
            return
        }
        if (_isPrivateDailySaving.value) return
        _isPrivateDailySaving.value = true
        _privateDailyError.value = null

        viewModelScope.launch {
            val result = privateDailyRepository.updateSentence(
                userId = currentUser.uid,
                sentenceId = sentenceId,
                germanText = germanText,
                arabicTranslation = arabicTranslation,
                focusWord = focusWord
            )
            _isPrivateDailySaving.value = false
            result.onSuccess { onSuccess() }
            result.onFailure { err ->
                _privateDailyError.value = err.localizedMessage
                    ?: "Could not update your sentence right now."
            }
        }
    }

    fun deletePrivateDailySentence(
        sentenceId: String,
        onSuccess: () -> Unit = {}
    ) {
        val currentUser = safeCurrentFirebaseUser()
        if (currentUser == null ||
            !isOwnerPrivateAccount(currentUser.email, currentUser.isEmailVerified)
        ) {
            return
        }
        if (_isPrivateDailySaving.value) return
        _isPrivateDailySaving.value = true
        _privateDailyError.value = null

        viewModelScope.launch {
            val result = privateDailyRepository.deleteSentence(
                userId = currentUser.uid,
                sentenceId = sentenceId
            )
            _isPrivateDailySaving.value = false
            result.onSuccess { onSuccess() }
            result.onFailure { err ->
                _privateDailyError.value = err.localizedMessage
                    ?: "Could not delete your sentence right now."
            }
        }
    }

    fun detachCloudSyncOnSignOut() {
        firestoreSyncJob?.cancel()
        firestoreSyncJob = null
        clearPrivateDailyListState()
        _cloudSyncError.value = null
        exitGuestMode()
    }

    private fun safeCurrentFirebaseUser() = try {
        Firebase.auth.currentUser
    } catch (_: Throwable) {
        null
    }

    private fun syncProgressToFirestoreIfSignedIn() {
        val currentUser = safeCurrentFirebaseUser() ?: return
        viewModelScope.launch {
            try {
                syncProgressToFirestore(
                    uid = currentUser.uid,
                    displayName = currentUser.displayName,
                    email = currentUser.email,
                    photoUrl = currentUser.photoUrl?.toString()
                )
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.w("MainViewModel", "Progress sync skipped safely: ${t.message}")
            }
        }
    }

    private suspend fun syncProgressToFirestore(
        uid: String,
        displayName: String?,
        email: String?,
        photoUrl: String?
    ) {
        val allPublicUnits = _a1Units.value + _a2Units.value + _b1Units.value + _b1PlusUnits.value + _b2Units.value
        val unitsCount = StreakCalculator.computeCompletedUnitsCount(
            allPublicUnits,
            _completedCurriculumWordIds.value
        )
        val stats = quizStats.value
        val result = firestoreRepository.saveUserProgress(
            userId = uid,
            displayName = displayName?.ifBlank { null } ?: "German Learner",
            email = email,
            photoUrl = photoUrl,
            xp = _xp.value,
            streakDays = _streakDays.value,
            lastActiveDate = _lastActiveDate.value,
            completedWordIds = _completedCurriculumWordIds.value,
            completedUnitsCount = unitsCount,
            totalQuizzesTaken = stats.totalQuizzesTaken,
            bestQuizScore = stats.bestScore
        )
        result.onFailure { err ->
            _cloudSyncError.value = err.localizedMessage
        }
    }

    fun currentLearnerSession(): LearnerSessionInfo {
        val user = safeCurrentFirebaseUser()
        return if (user != null) {
            LearnerSessionInfo(
                uid = user.uid,
                displayName = user.displayName?.takeIf { it.isNotBlank() } ?: "German Learner",
                email = user.email,
                photoUrl = user.photoUrl?.toString(),
                isGuest = false
            )
        } else {
            LearnerSessionInfo(
                uid = "guest",
                displayName = "Guest Learner",
                email = null,
                photoUrl = null,
                isGuest = true
            )
        }
    }

    private fun recordLearningXp(xpGain: Int) {
        val today = StreakCalculator.todayDateString()
        val (nextStreak, nextDate) = StreakCalculator.computeUpdatedStreak(
            currentStreak = _streakDays.value,
            lastActiveDate = _lastActiveDate.value,
            todayDate = today
        )
        _xp.value += xpGain.coerceAtLeast(0)
        _streakDays.value = nextStreak
        _lastActiveDate.value = nextDate
        persistLocalProgress()
        syncProgressToFirestoreIfSignedIn()
    }

    fun awardTypingStepXp() {
        recordLearningXp(5)
    }

    fun setCareerMode(enabled: Boolean) {
        _isCareerMode.value = enabled
        val firstUnit = if (enabled) {
            _careerUnits.value.firstOrNull()
        } else {
            when (_selectedCefrLevel.value) {
                CefrLevel.A1 -> _a1Units.value.firstOrNull()
                CefrLevel.A2 -> _a2Units.value.firstOrNull()
                CefrLevel.B1 -> _b1Units.value.firstOrNull()
                CefrLevel.B1_PLUS -> _b1PlusUnits.value.firstOrNull()
                CefrLevel.B2 -> _b2Units.value.firstOrNull()
            }
        }
        if (firstUnit != null) {
            _shadowingWords.value = firstUnit.words
            _shadowingIndex.value = 0
            _activeShadowingTitle.value = if (enabled) {
                "Beruf & Leben • ${firstUnit.titleGerman}"
            } else {
                "${_selectedCefrLevel.value.code} • Unit ${firstUnit.unitNumber} • ${firstUnit.titleGerman}"
            }
        }
    }

    fun selectCefrLevel(level: CefrLevel) {
        if (!level.isLocked) {
            _isCareerMode.value = false
            _selectedCefrLevel.value = level
            val firstUnit = when (level) {
                CefrLevel.A1 -> _a1Units.value.firstOrNull()
                CefrLevel.A2 -> _a2Units.value.firstOrNull()
                CefrLevel.B1 -> _b1Units.value.firstOrNull()
                CefrLevel.B1_PLUS -> _b1PlusUnits.value.firstOrNull()
                CefrLevel.B2 -> _b2Units.value.firstOrNull()
            }
            if (firstUnit != null) {
                _shadowingWords.value = firstUnit.words
                _shadowingIndex.value = 0
                _activeShadowingTitle.value = "${level.code} • Unit ${firstUnit.unitNumber} • ${firstUnit.titleGerman}"
            }
        }
    }

    fun startShadowingForUnit(unit: CurriculumUnit, startWordIndex: Int = 0) {
        if (unit.words.isEmpty()) return
        _shadowingWords.value = unit.words
        _shadowingIndex.value = startWordIndex.coerceIn(unit.words.indices)
        _activeShadowingTitle.value = unit.titleEnglish
        resetCatlanguSentenceSteps()
        prefetchCurriculumAudio(unit.words)
    }

    fun startShadowingForLesson(unit: CurriculumUnit, lesson: CurriculumLesson) {
        if (lesson.words.isEmpty()) return
        _shadowingWords.value = lesson.words
        _shadowingIndex.value = 0
        _activeShadowingTitle.value = "${unit.titleEnglish} • ${lesson.title}"
        resetCatlanguSentenceSteps()
        prefetchCurriculumAudio(lesson.words)
    }

    fun startShadowingForSingleWord(word: CurriculumWord) {
        val candidateUnits = listOfNotNull(privateDailyUnit.value) +
            _a1Units.value + _a2Units.value + _b1Units.value + _b1PlusUnits.value + _b2Units.value + _careerUnits.value
        val allUnitWords = candidateUnits
            .firstOrNull { it.unitNumber == word.unitNumber && it.words.any { w -> w.id == word.id } }
            ?.words ?: listOf(word)
        _shadowingWords.value = allUnitWords
        _shadowingIndex.value = allUnitWords.indexOfFirst { it.id == word.id }.coerceAtLeast(0)
        _activeShadowingTitle.value = if (word.unitNumber == 0) {
            "My Daily List"
        } else {
            word.word
        }
        resetCatlanguSentenceSteps()
        prefetchCurriculumAudio(allUnitWords.drop(_shadowingIndex.value).take(4))
    }

    fun startSavedWordsDrill(words: List<CurriculumWord>) {
        if (words.isEmpty()) return
        _shadowingWords.value = words
        _shadowingIndex.value = 0
        _activeShadowingTitle.value = "Saved Words"
        resetCatlanguSentenceSteps()
        prefetchCurriculumAudio(words)
    }

    fun startWeakWordsDrill(words: List<CurriculumWord>) {
        if (words.isEmpty()) return
        _shadowingWords.value = words
        _shadowingIndex.value = 0
        _activeShadowingTitle.value = "Schwierige Wörter • مراجعة الأخطاء"
        resetCatlanguSentenceSteps()
        prefetchCurriculumAudio(words)
    }

    fun recordWeakWord(wordId: Int) {
        if (wordId <= 0 || wordId in _weakWordIds.value) return
        val updated = _weakWordIds.value + wordId
        _weakWordIds.value = updated
        saveIntSetPref("weak_word_ids", updated)
    }

    fun clearWeakWord(wordId: Int) {
        if (wordId !in _weakWordIds.value) return
        val updated = _weakWordIds.value - wordId
        _weakWordIds.value = updated
        saveIntSetPref("weak_word_ids", updated)
    }

    fun setDailyGoalTarget(target: Int) {
        val normalized = target.coerceIn(5, 30)
        _dailyGoalTarget.value = normalized
        try {
            progressPrefs?.edit()?.putInt("daily_goal_target", normalized)?.apply()
        } catch (_: Throwable) {
        }
    }

    fun cycleDailyGoalTarget() {
        val next = when (_dailyGoalTarget.value) {
            10 -> 15
            15 -> 20
            else -> 10
        }
        setDailyGoalTarget(next)
    }

    fun recordArticleAnswer(word: CurriculumWord, isCorrect: Boolean) {
        val nextTotal = _articleTotalAnswered.value + 1
        _articleTotalAnswered.value = nextTotal
        try {
            progressPrefs?.edit()?.putInt("article_total_answered", nextTotal)?.apply()
        } catch (_: Throwable) {
        }
        if (isCorrect) {
            clearWeakWord(word.id)
            recordLearningXp(5)
        } else {
            recordWeakWord(word.id)
        }
    }

    fun recordArticleRoundAccuracy(accuracyPercent: Int) {
        val clamped = accuracyPercent.coerceIn(0, 100)
        if (clamped > _articleBestAccuracy.value) {
            _articleBestAccuracy.value = clamped
            try {
                progressPrefs?.edit()?.putInt("article_best_accuracy", clamped)?.apply()
            } catch (_: Throwable) {
            }
        }
    }

    fun recordGoetheExamResult(level: CefrLevel, score: Int, total: Int) {
        val key = if (level == CefrLevel.B1_PLUS) "B1" else level.code
        val currentMap = _goetheBestScores.value
        val existingBest = currentMap[key] ?: 0
        if (score > existingBest) {
            val updated = currentMap + (key to score)
            _goetheBestScores.value = updated
            try {
                progressPrefs?.edit()?.putInt("goethe_best_$key", score)?.apply()
            } catch (_: Throwable) {
            }
        }
        val xpBonus = if (total > 0 && score * 100 / total >= 60) 30 else 10
        recordLearningXp(xpBonus)
    }

    fun setDailyReminderEnabled(enabled: Boolean) {
        _isDailyReminderEnabled.value = enabled
        try {
            progressPrefs?.edit()?.putBoolean("daily_reminder_enabled", enabled)?.apply()
        } catch (_: Throwable) {
        }
        try {
            DailyStudyReminder.scheduleOrCancel(getApplication(), enabled)
        } catch (_: Throwable) {
        }
    }

    private fun prefetchCurriculumAudio(words: List<CurriculumWord>) {
        val texts = words.take(4).flatMap { listOf(it.word, it.exampleSentence) }
        ttsManager.prefetchTexts(texts)
    }

    fun markCurriculumWordCompleted(wordId: Int) {
        val isCareerWord = wordId in 800000..899999
        val isNewWord = if (isCareerWord) {
            val fresh = wordId !in _careerCompletedWordIds.value
            val updated = _careerCompletedWordIds.value + wordId
            _careerCompletedWordIds.value = updated
            saveIntSetPref("career_completed_word_ids", updated)
            fresh
        } else {
            val fresh = wordId !in _completedCurriculumWordIds.value
            val updated = _completedCurriculumWordIds.value + wordId
            _completedCurriculumWordIds.value = updated
            fresh
        }
        clearWeakWord(wordId)
        if (isNewWord) {
            incrementTodayWordsCount()
        }
        recordLearningXp(if (isNewWord) 15 else 5)
    }

    fun setShadowingIndex(index: Int) {
        val list = _shadowingWords.value
        if (list.isNotEmpty() && index in list.indices) {
            _shadowingIndex.value = index
            resetCatlanguSentenceSteps()
        }
    }

    fun goToNextShadowingWord() {
        val list = _shadowingWords.value
        if (list.isEmpty()) return
        if (_shadowingIndex.value + 1 < list.size) {
            _shadowingIndex.value += 1
        } else {
            _shadowingIndex.value = 0
        }
        resetCatlanguSentenceSteps()
    }

    fun goToPreviousShadowingWord() {
        if (_shadowingIndex.value > 0) {
            _shadowingIndex.value -= 1
            resetCatlanguSentenceSteps()
        }
    }

    // --- TTS Actions ---
    fun speakSlow(text: String, rate: Float? = null) {
        ttsManager.speak(text, rate = rate)
    }

    fun hasStudioAudio(text: String): Boolean {
        return ttsManager.hasStudioAudio(text)
    }

    fun setStudioVoice(voiceName: String) {
        ttsManager.setStudioVoice(voiceName)
    }

    fun clearAudioError() {
        ttsManager.clearAudioError()
    }

    fun stopAudio() {
        ttsManager.stop()
    }

    fun setSpeechRate(rate: Float) {
        ttsManager.setSpeechRate(rate)
    }

    // --- Cards / Flashcard Actions ---
    fun setCardFilter(mode: CardFilterMode) {
        _cardFilterMode.value = mode
        _currentCardIndex.value = 0
        resetCardTypeState()
    }

    fun setCardStudyMode(mode: CardStudyMode) {
        _cardStudyMode.value = mode
        resetCardTypeState()
    }

    fun flipCard() {
        _isCardFlipped.value = !_isCardFlipped.value
    }

    fun updateCardTypedWord(text: String) {
        _cardTypedWord.value = text
        _cardTypeFeedback.value = TypeFeedback.NONE
    }

    fun appendCardUmlaut(char: String) {
        _cardTypedWord.value = _cardTypedWord.value + char
        _cardTypeFeedback.value = TypeFeedback.NONE
    }

    fun provideCardLetterHint(targetWord: String) {
        val clean = targetWord.trim()
        val next = (_cardLetterHintCount.value + 1).coerceAtMost(clean.length)
        _cardLetterHintCount.value = next
        _cardTypedWord.value = clean.take(next)
    }

    fun checkCardTypedWord(targetWord: String) {
        val cleanInput = _cardTypedWord.value.trim().lowercase()
        val cleanTarget = targetWord.trim().lowercase()

        // Match exact or match noun without article (e.g. "Apfel" for "der Apfel")
        val withoutArticle = if (cleanTarget.contains(" ")) cleanTarget.substringAfter(" ").trim() else cleanTarget
        val isMatch = cleanInput == cleanTarget || cleanInput == withoutArticle
        _cardTypeFeedback.value = if (isMatch) TypeFeedback.CORRECT else TypeFeedback.INCORRECT

        if (isMatch) {
            speakSlow(targetWord)
        }
    }

    fun startTypingWord(word: WordEntity) {
        val deck = activeCardDeck.value
        val index = deck.indexOfFirst { it.id == word.id }
        if (index != -1) {
            _currentCardIndex.value = index
        }
        _cardStudyMode.value = CardStudyMode.TYPE_WORD
        resetCardTypeState()
    }

    private fun findMatchingCurriculumWordId(germanText: String): Int? {
        val normalized = germanText.trim().lowercase()
        if (normalized.isEmpty()) return null
        val pool = _a1Units.value + _a2Units.value + _b1Units.value + _b1PlusUnits.value + _b2Units.value + _careerUnits.value
        return pool.asSequence()
            .flatMap { it.words.asSequence() }
            .firstOrNull {
                it.word.trim().lowercase() == normalized ||
                    it.targetWord.trim().lowercase() == normalized
            }
            ?.id
    }

    fun markCardKnown(word: WordEntity) {
        viewModelScope.launch {
            repository.markWordKnown(word)
            findMatchingCurriculumWordId(word.german)?.let { clearWeakWord(it) }
            resetCardTypeState()
            advanceCard()
        }
    }

    fun markCardStillLearning(word: WordEntity) {
        viewModelScope.launch {
            repository.markWordStillLearning(word)
            findMatchingCurriculumWordId(word.german)?.let { recordWeakWord(it) }
            resetCardTypeState()
            advanceCard()
        }
    }

    private fun resetCardTypeState() {
        _isCardFlipped.value = false
        _cardTypedWord.value = ""
        _cardTypeFeedback.value = TypeFeedback.NONE
        _cardLetterHintCount.value = 0
    }

    private fun advanceCard() {
        val deckSize = activeCardDeck.value.size
        if (deckSize > 0) {
            _currentCardIndex.value = (_currentCardIndex.value + 1).coerceAtMost(deckSize)
        }
    }

    fun restartCardsDeck() {
        _currentCardIndex.value = 0
        resetCardTypeState()
    }

    // --- Catlangu (Listen-Type-Say) Actions ---
    fun setCatlanguSentenceIndex(index: Int) {
        val sentences = allSentences.value
        if (sentences.isNotEmpty() && index in sentences.indices) {
            _catlanguSentenceIndex.value = index
            resetCatlanguSentenceSteps()
            speakSlow(sentences[index].sentence)
        }
    }

    fun goToNextCatlanguSentence() {
        val sentences = allSentences.value
        if (_catlanguSentenceIndex.value + 1 < sentences.size) {
            _catlanguSentenceIndex.value += 1
            resetCatlanguSentenceSteps()
            speakSlow(sentences[_catlanguSentenceIndex.value].sentence)
        }
    }

    fun goToPreviousCatlanguSentence() {
        if (_catlanguSentenceIndex.value > 0) {
            _catlanguSentenceIndex.value -= 1
            resetCatlanguSentenceSteps()
            speakSlow(allSentences.value[_catlanguSentenceIndex.value].sentence)
        }
    }

    private fun resetCatlanguSentenceSteps() {
        _catlanguStep.value = CatlanguStep.HEAR
        _typedWord.value = ""
        _typeFeedback.value = TypeFeedback.NONE
        _sayRepetitions.value = 0
        _sentenceLetterHintCount.value = 0
    }

    fun proceedToTypeStep() {
        _catlanguStep.value = CatlanguStep.TYPE
        _typedWord.value = ""
        _typeFeedback.value = TypeFeedback.NONE
        _sentenceLetterHintCount.value = 0
    }

    fun updateTypedWord(input: String) {
        _typedWord.value = input
        _typeFeedback.value = TypeFeedback.NONE
    }

    fun appendUmlautChar(char: String) {
        _typedWord.value = _typedWord.value + char
        _typeFeedback.value = TypeFeedback.NONE
    }

    fun deleteLastTypedChar() {
        if (_typedWord.value.isNotEmpty()) {
            _typedWord.value = _typedWord.value.dropLast(1)
            _typeFeedback.value = TypeFeedback.NONE
        }
    }

    fun retryTypedAnswer() {
        _typeFeedback.value = TypeFeedback.NONE
        _typedWord.value = ""
    }

    fun provideSentenceLetterHint(targetWord: String) {
        val clean = targetWord.trim()
        val next = (_sentenceLetterHintCount.value + 1).coerceAtMost(clean.length)
        _sentenceLetterHintCount.value = next
        _typedWord.value = clean.take(next)
    }

    fun checkTypedAnswer(targetWord: String) {
        val trimmedInput = _typedWord.value.trim()
        val isMatch = trimmedInput.equals(targetWord.trim(), ignoreCase = true)
        _typeFeedback.value = if (isMatch) TypeFeedback.CORRECT else TypeFeedback.INCORRECT
        if (isMatch) {
            speakSlow(targetWord)
            val currentSentence = allSentences.value.getOrNull(_catlanguSentenceIndex.value)
            if (currentSentence != null) {
                viewModelScope.launch {
                    repository.markSentenceCompleted(currentSentence.id)
                }
            }
        }
    }

    fun proceedToSayStep(sentence: String) {
        _catlanguStep.value = CatlanguStep.SAY
        _sayRepetitions.value = 0
        speakSlow(sentence)
    }

    fun incrementSayCounter(sentenceId: Int) {
        val next = _sayRepetitions.value + 1
        _sayRepetitions.value = next.coerceAtMost(3)
        if (next >= 3) {
            viewModelScope.launch {
                repository.markSentenceCompleted(sentenceId)
            }
        }
    }

    // --- Quiz Actions ---
    fun startNewQuiz() {
        val words = allWords.value
        if (words.size < 4) return

        val shuffledWords = words.shuffled()
        val selectedWords = shuffledWords.take(10.coerceAtMost(shuffledWords.size))

        val questions = selectedWords.mapIndexed { index, targetWord ->
            val isArabicToGerman = index % 2 == 0
            val distractors = words.filter { it.id != targetWord.id }.shuffled().take(3)
            val allChoices = (distractors + targetWord).shuffled()

            if (isArabicToGerman) {
                QuizQuestion(
                    id = index + 1,
                    type = QuizQuestionType.ARABIC_TO_GERMAN,
                    promptText = targetWord.arabicMeaning,
                    promptPronunciation = targetWord.arabicPronunciation,
                    promptArticle = null,
                    correctAnswer = targetWord.german,
                    options = allChoices.map { it.german }
                )
            } else {
                QuizQuestion(
                    id = index + 1,
                    type = QuizQuestionType.GERMAN_TO_ARABIC,
                    promptText = targetWord.german,
                    promptPronunciation = targetWord.arabicPronunciation,
                    promptArticle = targetWord.article,
                    correctAnswer = targetWord.arabicMeaning,
                    options = allChoices.map { it.arabicMeaning }
                )
            }
        }

        _quizQuestions.value = questions
        _currentQuizIndex.value = 0
        _roundScore.value = 0
        _isQuizFinished.value = false
    }

    fun selectQuizOption(selectedOption: String) {
        val currentQuestions = _quizQuestions.value.toMutableList()
        val index = _currentQuizIndex.value
        if (index !in currentQuestions.indices) return

        val current = currentQuestions[index]
        if (current.isAnswered) return

        val isCorrect = selectedOption == current.correctAnswer
        val updatedQuestion = current.copy(
            selectedOption = selectedOption,
            isAnswered = true,
            isCorrect = isCorrect
        )
        currentQuestions[index] = updatedQuestion
        _quizQuestions.value = currentQuestions

        if (isCorrect) {
            _roundScore.value += 1
        }

        if (current.type == QuizQuestionType.GERMAN_TO_ARABIC) {
            speakSlow(current.promptText)
        } else {
            speakSlow(current.correctAnswer)
        }
    }

    fun nextQuizQuestion() {
        val questions = _quizQuestions.value
        if (_currentQuizIndex.value + 1 < questions.size) {
            _currentQuizIndex.value += 1
        } else {
            _isQuizFinished.value = true
            viewModelScope.launch {
                repository.recordQuizResult(
                    score = _roundScore.value,
                    totalQuestions = questions.size
                )
            }
        }
    }

    // --- Custom Word Management ---
    fun openAddWordDialog() {
        _showAddWordDialog.value = true
    }

    fun closeAddWordDialog() {
        _showAddWordDialog.value = false
    }

    fun addNewWord(german: String, pronunciation: String, meaning: String) {
        viewModelScope.launch {
            repository.addNewWord(german, pronunciation, meaning)
            closeAddWordDialog()
        }
    }

    fun deleteWord(id: Int) {
        viewModelScope.launch {
            repository.deleteWord(id)
        }
    }

    // --- Custom Sentence Management (Catlangu) ---
    fun openAddSentenceDialog() {
        _showAddSentenceDialog.value = true
    }

    fun closeAddSentenceDialog() {
        _showAddSentenceDialog.value = false
    }

    fun addNewSentence(sentence: String, targetWord: String, arabicTranslation: String, note: String) {
        viewModelScope.launch {
            repository.addNewSentence(sentence, targetWord, arabicTranslation, note)
            closeAddSentenceDialog()
            _catlanguSentenceIndex.value = (allSentences.value.size).coerceAtLeast(0)
            resetCatlanguSentenceSteps()
        }
    }

    fun deleteSentence(sentenceId: Int) {
        viewModelScope.launch {
            repository.deleteSentence(sentenceId)
            if (_catlanguSentenceIndex.value > 0) {
                _catlanguSentenceIndex.value -= 1
            }
            resetCatlanguSentenceSteps()
        }
    }

    // --- Lukas AI Partner Actions ---
    fun toggleAutoSpeakLukas() {
        _autoSpeakLukas.value = !_autoSpeakLukas.value
    }

    fun resetLukasToFreeChat() {
        _activeScenario.value = null
        _lukasUiState.value = LukasUiState.Idle
        lastPendingUserMessage = null
        _lukasMessages.value = listOf(
            LukasChatMessage(
                id = "lukas_welcome_${UUID.randomUUID()}",
                isUser = false,
                germanText = "Hallo! Ich bin Lukas. Lass uns auf Deutsch plaudern! Wie war dein Tag?",
                arabicTranslation = "مرحباً! أنا لوكاس. لنتحدث بالألمانية! كيف كان يومك؟"
            )
        )
    }

    fun startLukasScenario(scenario: GermanScenario) {
        if (!consumeLukasFreeTurn()) {
            _lukasUiState.value = LukasUiState.Error(
                "بلغت الحد اليومي المجاني لمحادثات لوكاس ($LUKAS_DAILY_FREE_QUOTA/يوم) لحماية التطبيق بدون رسوم. يمكنك متابعة التدريب في الدروس والأدوات وامتحان غوته مجاناً بلا حدود، ويتجدد لوكاس غداً."
            )
            return
        }
        _activeScenario.value = scenario
        _lukasMessages.value = emptyList()
        _lukasUiState.value = LukasUiState.Loading
        lastPendingUserMessage = null

        viewModelScope.launch {
            try {
                val reply = lukasRepository.startScenarioRoleplay(
                    scenario = scenario,
                    cefrLevel = _selectedCefrLevel.value
                )
                val lukasMsg = LukasChatMessage(
                    id = "lukas_${UUID.randomUUID()}",
                    isUser = false,
                    germanText = reply.replyGerman,
                    arabicTranslation = reply.replyArabic,
                    hasGrammarMistake = false
                )
                _lukasMessages.value = listOf(lukasMsg)
                _lukasUiState.value = LukasUiState.Idle
                if (_autoSpeakLukas.value) {
                    ttsManager.speak(reply.replyGerman, rate = 0.92f)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("MainViewModel", "Failed to start Lukas scenario", e)
                _lukasUiState.value = LukasUiState.Error(
                    e.localizedMessage ?: "Could not connect to Lukas AI. Please try again."
                )
            }
        }
    }

    fun sendLukasMessage(rawText: String) {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty() || _lukasUiState.value is LukasUiState.Loading) return
        if (!consumeLukasFreeTurn()) {
            _lukasUiState.value = LukasUiState.Error(
                "بلغت الحد اليومي المجاني لمحادثات لوكاس ($LUKAS_DAILY_FREE_QUOTA/يوم) لحماية التطبيق بدون رسوم. يمكنك متابعة التدريب في الدروس والأدوات وامتحان غوته مجاناً بلا حدود، ويتجدد لوكاس غداً."
            )
            return
        }

        val userMsg = LukasChatMessage(
            id = "user_${UUID.randomUUID()}",
            isUser = true,
            germanText = trimmed
        )
        val historyBeforeTurn = _lukasMessages.value
        _lukasMessages.value = historyBeforeTurn + userMsg
        _lukasUiState.value = LukasUiState.Loading
        lastPendingUserMessage = trimmed

        viewModelScope.launch {
            try {
                val reply = lukasRepository.sendMessageToLukas(
                    userMessage = trimmed,
                    history = historyBeforeTurn,
                    cefrLevel = _selectedCefrLevel.value,
                    scenario = _activeScenario.value
                )

                val updatedUserMsg = userMsg.copy(
                    hasGrammarMistake = reply.hasGrammarMistake,
                    correctedGerman = reply.correctedGerman,
                    arabicTip = reply.arabicTip
                )
                val lukasMsg = LukasChatMessage(
                    id = "lukas_${UUID.randomUUID()}",
                    isUser = false,
                    germanText = reply.replyGerman,
                    arabicTranslation = reply.replyArabic
                )

                _lukasMessages.value = historyBeforeTurn + updatedUserMsg + lukasMsg
                _lukasUiState.value = LukasUiState.Idle
                lastPendingUserMessage = null

                if (_autoSpeakLukas.value) {
                    ttsManager.speak(reply.replyGerman, rate = 0.92f)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("MainViewModel", "Failed to send message to Lukas", e)
                _lukasUiState.value = LukasUiState.Error(
                    e.localizedMessage ?: "Failed to reach Lukas AI. Check your connection and retry."
                )
            }
        }
    }

    fun retryLastLukasTurn() {
        val pending = lastPendingUserMessage
        val scenario = _activeScenario.value
        if (pending != null) {
            // Remove failed trailing user turn before retrying cleanly
            val currentList = _lukasMessages.value
            val trimmedHistory = if (currentList.lastOrNull()?.isUser == true) {
                currentList.dropLast(1)
            } else {
                currentList
            }
            _lukasMessages.value = trimmedHistory
            sendLukasMessage(pending)
        } else if (scenario != null && _lukasMessages.value.isEmpty()) {
            startLukasScenario(scenario)
        } else {
            _lukasUiState.value = LukasUiState.Idle
        }
    }

    // --- YouTube Shadowing Studio Actions ---
    fun selectCuratedClip(clip: CuratedGermanClip) {
        _youtubeUrlError.value = null
        _subtitleTranslationError.value = null
        _activeYouTubeClip.value = clip
        _activeSubtitleLine.value = clip.subtitles.firstOrNull()
    }

    fun selectSubtitleLine(line: SubtitleLine) {
        _activeSubtitleLine.value = line
    }

    fun loadCustomYouTubeUrl(urlInput: String) {
        val videoId = YouTubeUrlParser.extractVideoId(urlInput)
        if (videoId == null) {
            _youtubeUrlError.value = "Invalid YouTube link. Paste a youtube.com/watch?v=... or youtu.be/... URL."
            return
        }
        _youtubeUrlError.value = null
        _subtitleTranslationError.value = null

        val defaultStarterLines = listOf(
            SubtitleLine(1, 0, 6, "Guten Tag! Willkommen zum deutschen Schattenlesen.", "نهارك سعيد! أهلاً بك في تدريب التظليل الألماني."),
            SubtitleLine(2, 6, 12, "Hören Sie genau zu und sprechen Sie jeden Satz laut nach.", "استمع جيداً وكرر كل جملة بصوت عالٍ."),
            SubtitleLine(3, 12, 18, "Sie können eigene Sätze aus diesem Video unten hinzufügen.", "يمكنك إضافة جمل مخصصة من هذا الفيديو أدناه.")
        )

        val customClip = CuratedGermanClip(
            id = "custom_$videoId",
            title = "Custom Video ($videoId)",
            titleArabic = "فيديو يوتيوب مخصص",
            level = _selectedCefrLevel.value.code,
            topicTag = "Custom YouTube",
            videoId = videoId,
            durationLabel = "YouTube",
            subtitles = defaultStarterLines
        )
        _activeYouTubeClip.value = customClip
        _activeSubtitleLine.value = defaultStarterLines.firstOrNull()
    }

    fun updateActiveClipTranscript(rawTranscript: String, translateWithAi: Boolean) {
        val parsed = YouTubeUrlParser.parseManualTranscriptLines(rawTranscript)
        if (parsed.isEmpty()) {
            _subtitleTranslationError.value = "Please enter at least one German sentence."
            return
        }
        _subtitleTranslationError.value = null

        if (!translateWithAi) {
            val updated = _activeYouTubeClip.value.copy(subtitles = parsed)
            _activeYouTubeClip.value = updated
            _activeSubtitleLine.value = updated.subtitles.firstOrNull()
            return
        }

        _isTranslatingSubtitles.value = true
        viewModelScope.launch {
            try {
                val translations = lukasRepository.translateGermanLinesToArabic(
                    parsed.map { it.germanText }
                )
                val merged = parsed.mapIndexed { idx, line ->
                    val translated = translations.getOrNull(idx)
                    line.copy(
                        germanText = translated?.germanText?.ifBlank { line.germanText } ?: line.germanText,
                        arabicText = translated?.arabicText ?: ""
                    )
                }
                val updated = _activeYouTubeClip.value.copy(subtitles = merged)
                _activeYouTubeClip.value = updated
                _activeSubtitleLine.value = updated.subtitles.firstOrNull()
                _isTranslatingSubtitles.value = false
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("MainViewModel", "Failed to translate transcript lines", e)
                _isTranslatingSubtitles.value = false
                _subtitleTranslationError.value =
                    e.localizedMessage ?: "Failed to translate lines with Gemini AI."
            }
        }
    }

    // --- Community Feed Actions ---
    fun createCommunityPost(
        germanText: String,
        arabicTranslation: String,
        isVoiceNote: Boolean,
        voiceDurationSec: Int
    ) {
        val cleanGerman = germanText.trim()
        if (cleanGerman.isEmpty()) return
        val newPost = CommunityPost(
            id = "post_${UUID.randomUUID()}",
            authorName = "You (Learner)",
            authorLocation = "Morocco • Community",
            cefrLevel = _selectedCefrLevel.value.code,
            timeAgo = "Just now",
            germanText = cleanGerman,
            arabicTranslation = arabicTranslation.trim(),
            isVoiceNote = isVoiceNote,
            voiceDurationSec = voiceDurationSec.coerceAtLeast(if (isVoiceNote) 4 else 0),
            helpfulCount = 0
        )
        _communityPosts.value = listOf(newPost) + _communityPosts.value
    }

    fun togglePostHelpful(postId: String) {
        _communityPosts.value = _communityPosts.value.map { post ->
            if (post.id != postId) post
            else if (post.isHelpfulByMe) {
                post.copy(isHelpfulByMe = false, helpfulCount = (post.helpfulCount - 1).coerceAtLeast(0))
            } else {
                post.copy(isHelpfulByMe = true, helpfulCount = post.helpfulCount + 1)
            }
        }
    }

    fun addPostCorrection(postId: String, suggestedSentence: String, note: String) {
        val cleanSuggested = suggestedSentence.trim()
        if (cleanSuggested.isEmpty()) return
        _communityPosts.value = _communityPosts.value.map { post ->
            if (post.id != postId) post
            else {
                val correction = SentenceCorrection(
                    id = "corr_${UUID.randomUUID()}",
                    reviewerName = "You",
                    reviewerFlag = "✨",
                    originalSentence = post.germanText,
                    suggestedSentence = cleanSuggested,
                    note = note.trim(),
                    timeAgo = "Just now"
                )
                post.copy(corrections = post.corrections + correction)
            }
        }
    }

    fun addPostComment(postId: String, commentText: String) {
        val cleanText = commentText.trim()
        if (cleanText.isEmpty()) return
        _communityPosts.value = _communityPosts.value.map { post ->
            if (post.id != postId) post
            else {
                val comment = CommunityComment(
                    id = "comm_${UUID.randomUUID()}",
                    authorName = "You",
                    authorLocation = _selectedCefrLevel.value.code,
                    timeAgo = "Just now",
                    germanText = cleanText
                )
                post.copy(comments = post.comments + comment)
            }
        }
    }

    fun addCommentCorrection(
        postId: String,
        commentId: String,
        suggestedSentence: String,
        note: String
    ) {
        val cleanSuggested = suggestedSentence.trim()
        if (cleanSuggested.isEmpty()) return
        _communityPosts.value = _communityPosts.value.map { post ->
            if (post.id != postId) post
            else {
                post.copy(
                    comments = post.comments.map { comment ->
                        if (comment.id != commentId) comment
                        else {
                            val correction = SentenceCorrection(
                                id = "ccorr_${UUID.randomUUID()}",
                                reviewerName = "You",
                                reviewerFlag = "✨",
                                originalSentence = comment.germanText,
                                suggestedSentence = cleanSuggested,
                                note = note.trim(),
                                timeAgo = "Just now"
                            )
                            comment.copy(corrections = comment.corrections + correction)
                        }
                    }
                )
            }
        }
    }

    // --- Chat Speaking Rooms & Pre-Send AI Checker Actions ---
    fun selectChatThread(threadId: String) {
        _activeChatThreadId.value = threadId
        clearDraftCheckResult()
    }

    fun toggleJoinSpeakingRoom(roomId: String) {
        val joined = _joinedSpeakingRoomIds.value
        val alreadyIn = roomId in joined
        _chatThreads.value = _chatThreads.value.map { thread ->
            if (thread.id != roomId) thread
            else {
                val withoutMe = thread.participants.filterNot { it.isCurrentUser }
                if (alreadyIn) {
                    thread.copy(participants = withoutMe)
                } else if (withoutMe.size < thread.maxSeats) {
                    val mySeat = RoomParticipant(
                        id = "me_seat",
                        name = "You",
                        flag = "🇲🇦",
                        city = "Learner",
                        level = _selectedCefrLevel.value.code,
                        isSpeaking = _isRoomMicLive.value,
                        isCurrentUser = true
                    )
                    thread.copy(participants = withoutMe + mySeat)
                } else {
                    thread
                }
            }
        }
        if (alreadyIn) {
            _joinedSpeakingRoomIds.value = joined - roomId
            _isRoomMicLive.value = false
        } else {
            _joinedSpeakingRoomIds.value = joined + roomId
        }
    }

    fun setRoomMicLive(isLive: Boolean) {
        _isRoomMicLive.value = isLive
        val activeId = _activeChatThreadId.value
        _chatThreads.value = _chatThreads.value.map { thread ->
            if (thread.id != activeId) thread
            else thread.copy(
                participants = thread.participants.map { p ->
                    if (p.isCurrentUser) p.copy(isSpeaking = isLive) else p
                }
            )
        }
    }

    fun sendRoomMessage(threadId: String, rawText: String) {
        val cleanText = rawText.trim()
        if (cleanText.isEmpty()) return
        clearDraftCheckResult()

        val message = RoomMessage(
            id = "rmsg_${UUID.randomUUID()}",
            senderName = "You",
            senderFlag = "🇲🇦",
            isMe = true,
            germanText = cleanText,
            timestamp = "Now"
        )
        _chatThreads.value = _chatThreads.value.map { thread ->
            if (thread.id == threadId) thread.copy(messages = thread.messages + message)
            else thread
        }
    }

    fun checkGermanDraftBeforeSending(draftText: String) {
        val clean = draftText.trim()
        if (clean.isEmpty() || _isCheckingDraft.value) return
        _isCheckingDraft.value = true
        _draftCheckError.value = null
        _draftCheckResult.value = null

        viewModelScope.launch {
            try {
                val result = lukasRepository.checkGermanDraft(
                    draftText = clean,
                    cefrLevel = _selectedCefrLevel.value
                )
                _draftCheckResult.value = result
                _isCheckingDraft.value = false
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("MainViewModel", "Draft check failed", e)
                _isCheckingDraft.value = false
                _draftCheckError.value = e.localizedMessage
                    ?: "Could not check German right now. Please try again."
            }
        }
    }

    fun clearDraftCheckResult() {
        _draftCheckResult.value = null
        _draftCheckError.value = null
    }

    override fun onCleared() {
        super.onCleared()
        firestoreSyncJob?.cancel()
        privateDailySyncJob?.cancel()
        ttsManager.shutdown()
    }

    companion object {
        const val LUKAS_DAILY_FREE_QUOTA = 30
    }
}
