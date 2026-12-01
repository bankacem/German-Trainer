package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MicNone
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.configureAppCheck
import com.example.audio.PackDownloadState
import com.example.auth.AuthHelper
import com.example.auth.LearnerSessionInfo
import com.example.data.CefrLevel
import com.example.ui.MainViewModel
import com.example.ui.components.CatlanguTopHeader
import com.example.ui.components.CefrLevelSelectorBar
import com.example.ui.components.ProfileSummaryDialog
import com.example.ui.components.SavedWordsBottomSheet
import com.example.ui.screens.AddSentenceDialog
import com.example.ui.screens.AddWordDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.LearnScreen
import com.example.ui.screens.ListenTypeSayScreen
import com.example.ui.screens.PracticeScreen
import com.example.ui.screens.YouTubeShadowingScreen
import com.example.ui.theme.CatlanguBlue
import com.example.ui.theme.CatlanguBlueLight
import com.example.ui.theme.GermanTrainerTheme
import com.example.ui.theme.SlateTextMuted
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.SlateTextSecondary
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

enum class MainTab(
    val title: String,
    val unselectedIcon: ImageVector,
    val selectedIcon: ImageVector
) {
    LEARN("Learn", Icons.Outlined.Edit, Icons.Filled.Edit),
    SHADOWING("Shadowing", Icons.Outlined.RecordVoiceOver, Icons.Filled.RecordVoiceOver),
    PRACTICE("Practice", Icons.Outlined.MicNone, Icons.Filled.Mic),
    FEED("Feed", Icons.Outlined.Public, Icons.Filled.Public),
    CHAT("Chat", Icons.Outlined.ChatBubbleOutline, Icons.Filled.ChatBubble)
}

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI, ViewModel, or Firebase call
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            GermanTrainerTheme(darkTheme = false) {
                GermanTrainerRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun GermanTrainerRoot(viewModel: MainViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) {
        try {
            CredentialManager.create(context)
        } catch (_: Throwable) {
            null
        }
    }

    var firebaseUser by remember {
        mutableStateOf(
            try {
                Firebase.auth.currentUser
            } catch (_: Throwable) {
                null
            }
        )
    }
    val isGuestSession by viewModel.isGuestSession.collectAsStateWithLifecycle()

    DisposableEffect(Unit) {
        val auth = try {
            Firebase.auth
        } catch (_: Throwable) {
            null
        }
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val user = try {
                firebaseAuth.currentUser
            } catch (_: Throwable) {
                null
            }
            firebaseUser = user
            if (user != null) {
                viewModel.bindAuthenticatedUser(
                    uid = user.uid,
                    displayName = user.displayName,
                    email = user.email,
                    photoUrl = user.photoUrl?.toString()
                )
            }
        }
        try {
            auth?.addAuthStateListener(listener)
        } catch (_: Throwable) {
        }
        onDispose {
            try {
                auth?.removeAuthStateListener(listener)
            } catch (_: Throwable) {
            }
        }
    }

    LaunchedEffect(Unit) {
        if (firebaseUser == null && !isGuestSession && credentialManager != null) {
            try {
                AuthHelper.attemptAutoSignIn(
                    context = context,
                    credentialManager = credentialManager,
                    onAuthSuccess = {
                        firebaseUser = try {
                            Firebase.auth.currentUser
                        } catch (_: Throwable) {
                            null
                        }
                    },
                    onUnauthenticated = {},
                    scope = scope
                )
            } catch (_: Throwable) {
            }
        }
    }

    val activeUser = firebaseUser
    val rootPackState by viewModel.offlinePackState.collectAsStateWithLifecycle()
    if (activeUser == null && !isGuestSession) {
        AuthScreen(
            onGoogleSignInSuccess = {
                firebaseUser = try {
                    Firebase.auth.currentUser
                } catch (_: Throwable) {
                    null
                }
            },
            onContinueAsGuest = {
                viewModel.enterGuestMode()
            },
            topBanner = {
                OfflinePackDownloadBanner(
                    state = rootPackState,
                    onRetry = { viewModel.retryOfflinePackDownload() }
                )
            }
        )
    } else {
        val sessionKey = activeUser?.uid ?: "guest"
        val sessionInfo = if (activeUser != null) {
            LearnerSessionInfo(
                uid = activeUser.uid,
                displayName = activeUser.displayName?.takeIf { it.isNotBlank() } ?: "German Learner",
                email = activeUser.email,
                photoUrl = activeUser.photoUrl?.toString(),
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

        key(sessionKey) {
            GermanTrainerApp(
                viewModel = viewModel,
                learnerSession = sessionInfo,
                onLogOut = {
                    viewModel.detachCloudSyncOnSignOut()
                    if (credentialManager != null) {
                        AuthHelper.signOut(
                            credentialManager = credentialManager,
                            scope = scope,
                            onSignOutComplete = {
                                firebaseUser = null
                            }
                        )
                    } else {
                        try {
                            Firebase.auth.signOut()
                        } catch (_: Throwable) {
                        }
                        firebaseUser = null
                    }
                },
                onGoogleSignInSuccess = {
                    firebaseUser = try {
                        Firebase.auth.currentUser
                    } catch (_: Throwable) {
                        null
                    }
                }
            )
        }
    }
}

@Composable
fun GermanTrainerApp(
    viewModel: MainViewModel,
    learnerSession: LearnerSessionInfo = viewModel.currentLearnerSession(),
    onLogOut: () -> Unit = {},
    onGoogleSignInSuccess: () -> Unit = {}
) {
    var selectedTab by remember { mutableStateOf(MainTab.LEARN) }
    var isLessonFlowActive by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showSavedWordsSheet by remember { mutableStateOf(false) }
    var lockedLevelDialog by remember { mutableStateOf<CefrLevel?>(null) }

    val xp by viewModel.xp.collectAsStateWithLifecycle()
    val streakDays by viewModel.streakDays.collectAsStateWithLifecycle()
    val completedUnitsCount by viewModel.completedUnitsCount.collectAsStateWithLifecycle()

    BackHandler(enabled = isLessonFlowActive || selectedTab != MainTab.LEARN) {
        if (isLessonFlowActive) {
            isLessonFlowActive = false
        } else {
            selectedTab = MainTab.LEARN
        }
    }

    val a1Units by viewModel.a1Units.collectAsStateWithLifecycle()
    val a2Units by viewModel.a2Units.collectAsStateWithLifecycle()
    val b1Units by viewModel.b1Units.collectAsStateWithLifecycle()
    val b1PlusUnits by viewModel.b1PlusUnits.collectAsStateWithLifecycle()
    val b2Units by viewModel.b2Units.collectAsStateWithLifecycle()
    val careerUnits by viewModel.careerUnits.collectAsStateWithLifecycle()
    val isCareerMode by viewModel.isCareerMode.collectAsStateWithLifecycle()
    val privateDailyUnit by viewModel.privateDailyUnit.collectAsStateWithLifecycle()
    val privateDailySentences by viewModel.privateDailySentences.collectAsStateWithLifecycle()
    val isPrivateDailySaving by viewModel.isPrivateDailySaving.collectAsStateWithLifecycle()
    val privateDailyError by viewModel.privateDailyError.collectAsStateWithLifecycle()
    val selectedLevel by viewModel.selectedCefrLevel.collectAsStateWithLifecycle()
    val completedWordIds by viewModel.allCompletedWordIds.collectAsStateWithLifecycle()
    val savedWordIds by viewModel.savedWordIds.collectAsStateWithLifecycle()
    val weakWordIds by viewModel.weakWordIds.collectAsStateWithLifecycle()
    val todayWordsCount by viewModel.todayWordsCount.collectAsStateWithLifecycle()
    val dailyGoalTarget by viewModel.dailyGoalTarget.collectAsStateWithLifecycle()
    val isDailyReminderEnabled by viewModel.isDailyReminderEnabled.collectAsStateWithLifecycle()

    val activeUnits = remember(isCareerMode, selectedLevel, a1Units, a2Units, b1Units, b1PlusUnits, b2Units, careerUnits) {
        if (isCareerMode) {
            careerUnits
        } else {
            when (selectedLevel) {
                CefrLevel.A1 -> a1Units
                CefrLevel.A2 -> a2Units
                CefrLevel.B1 -> b1Units
                CefrLevel.B1_PLUS -> b1PlusUnits
                CefrLevel.B2 -> b2Units
            }
        }
    }
    val allPublicUnits = remember(a1Units, a2Units, b1Units, b1PlusUnits, b2Units, careerUnits) {
        a1Units + a2Units + b1Units + b1PlusUnits + b2Units + careerUnits
    }
    val allCurriculumWords = remember(allPublicUnits, privateDailyUnit) {
        (listOfNotNull(privateDailyUnit) + allPublicUnits).flatMap { it.words }
    }
    val activeLevelWords = remember(activeUnits) {
        activeUnits.flatMap { it.words }
    }
    val weakWords = remember(allCurriculumWords, weakWordIds) {
        allCurriculumWords.filter { it.id in weakWordIds }
    }
    val savedWords = remember(allCurriculumWords, savedWordIds) {
        allCurriculumWords.filter { it.id in savedWordIds }
    }
    val totalPublicWords = remember(allPublicUnits) { allPublicUnits.sumOf { it.words.size } }

    val shadowingWords by viewModel.shadowingWords.collectAsStateWithLifecycle()
    val shadowingIndex by viewModel.shadowingIndex.collectAsStateWithLifecycle()
    val activeShadowingTitle by viewModel.activeShadowingTitle.collectAsStateWithLifecycle()

    val activeDeck by viewModel.activeCardDeck.collectAsStateWithLifecycle()
    val currentCardIndex by viewModel.currentCardIndex.collectAsStateWithLifecycle()
    val isCardFlipped by viewModel.isCardFlipped.collectAsStateWithLifecycle()
    val cardFilterMode by viewModel.cardFilterMode.collectAsStateWithLifecycle()
    val cardStudyMode by viewModel.cardStudyMode.collectAsStateWithLifecycle()
    val cardTypedWord by viewModel.cardTypedWord.collectAsStateWithLifecycle()
    val cardTypeFeedback by viewModel.cardTypeFeedback.collectAsStateWithLifecycle()
    val cardLetterHintCount by viewModel.cardLetterHintCount.collectAsStateWithLifecycle()

    val quizQuestions by viewModel.quizQuestions.collectAsStateWithLifecycle()
    val currentQuizIndex by viewModel.currentQuizIndex.collectAsStateWithLifecycle()
    val roundScore by viewModel.roundScore.collectAsStateWithLifecycle()
    val isQuizFinished by viewModel.isQuizFinished.collectAsStateWithLifecycle()
    val quizStats by viewModel.quizStats.collectAsStateWithLifecycle()

    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val currentSpeechRate by viewModel.currentSpeechRate.collectAsStateWithLifecycle()

    val showAddDialog by viewModel.showAddWordDialog.collectAsStateWithLifecycle()
    val showAddSentenceDialog by viewModel.showAddSentenceDialog.collectAsStateWithLifecycle()
    val offlinePackState by viewModel.offlinePackState.collectAsStateWithLifecycle()
    val audioError by viewModel.audioError.collectAsStateWithLifecycle()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        val isWideScreen = maxWidth >= 600.dp

        if (isWideScreen) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                NavigationRail(
                    modifier = Modifier.fillMaxHeight(),
                    containerColor = Color.White
                ) {
                    Spacer(modifier = Modifier.padding(top = 12.dp))
                    MainTab.values().forEach { tab ->
                        val isSelected = selectedTab == tab
                        NavigationRailItem(
                            selected = !isLessonFlowActive && isSelected,
                            onClick = {
                                isLessonFlowActive = false
                                selectedTab = tab
                            },
                            icon = {
                                Icon(
                                    imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.title
                                )
                            },
                            label = {
                                Text(
                                    text = tab.title,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = CatlanguBlue,
                                selectedTextColor = CatlanguBlue,
                                unselectedIconColor = SlateTextMuted,
                                unselectedTextColor = SlateTextMuted,
                                indicatorColor = CatlanguBlueLight
                            ),
                            modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(Color.White),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(modifier = Modifier.widthIn(max = 840.dp)) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            if (!isLessonFlowActive && selectedTab != MainTab.SHADOWING) {
                                CatlanguTopHeader(
                                    streakDays = streakDays,
                                    savedWordsCount = savedWordIds.size,
                                    onProfileClick = { showProfileDialog = true },
                                    onSavedWordsClick = { showSavedWordsSheet = true },
                                    learnerSession = learnerSession
                                )
                                if (selectedTab == MainTab.LEARN && !isCareerMode) {
                                    CefrLevelSelectorBar(
                                        selectedLevel = selectedLevel,
                                        onSelectLevel = { viewModel.selectCefrLevel(it) },
                                        onLockedLevelClick = { lockedLevelDialog = it }
                                    )
                                }
                            }

                            OfflinePackDownloadBanner(
                                state = offlinePackState,
                                onRetry = { viewModel.retryOfflinePackDownload() }
                            )
                            if (!isLessonFlowActive && !audioError.isNullOrBlank()) {
                                AudioStatusNoticeBanner(
                                    message = audioError!!,
                                    onDismiss = { viewModel.clearAudioError() }
                                )
                            }

                            Box(modifier = Modifier.weight(1f)) {
                                TabContentSwitch(
                                    selectedTab = selectedTab,
                                    isLessonFlowActive = isLessonFlowActive,
                                    viewModel = viewModel,
                                    activeUnits = activeUnits,
                                    allCurriculumWords = allCurriculumWords,
                                    activeLevelWords = activeLevelWords,
                                    isCareerMode = isCareerMode,
                                    weakWords = weakWords,
                                    todayWordsCount = todayWordsCount,
                                    dailyGoalTarget = dailyGoalTarget,
                                    privateDailyUnit = privateDailyUnit,
                                    privateDailySentences = privateDailySentences,
                                    isPrivateDailySaving = isPrivateDailySaving,
                                    privateDailyError = privateDailyError,
                                    selectedLevel = selectedLevel,
                                    completedWordIds = completedWordIds,
                                    savedWordIds = savedWordIds,
                                    shadowingWords = shadowingWords,
                                    shadowingIndex = shadowingIndex,
                                    activeShadowingTitle = activeShadowingTitle,
                                    activeDeck = activeDeck,
                                    currentCardIndex = currentCardIndex,
                                    isCardFlipped = isCardFlipped,
                                    cardFilterMode = cardFilterMode,
                                    cardStudyMode = cardStudyMode,
                                    cardTypedWord = cardTypedWord,
                                    cardTypeFeedback = cardTypeFeedback,
                                    cardLetterHintCount = cardLetterHintCount,
                                    currentSpeechRate = currentSpeechRate,
                                    isSpeaking = isSpeaking,
                                    quizQuestions = quizQuestions,
                                    currentQuizIndex = currentQuizIndex,
                                    roundScore = roundScore,
                                    isQuizFinished = isQuizFinished,
                                    quizStats = quizStats,
                                    onOpenLessonFlow = { isLessonFlowActive = true },
                                    onCloseLessonFlow = { isLessonFlowActive = false }
                                )
                            }
                        }
                    }
                }
            }
        } else {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.White,
                bottomBar = {
                    if (!isLessonFlowActive) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White)
                                .navigationBarsPadding()
                        ) {
                            HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                            NavigationBar(
                                containerColor = Color.White,
                                tonalElevation = 0.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                MainTab.values().forEach { tab ->
                                    val isSelected = selectedTab == tab
                                    NavigationBarItem(
                                        selected = isSelected,
                                        onClick = {
                                            isLessonFlowActive = false
                                            selectedTab = tab
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.title
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = tab.title,
                                                fontSize = 10.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = CatlanguBlue,
                                            selectedTextColor = CatlanguBlue,
                                            unselectedIconColor = SlateTextMuted,
                                            unselectedTextColor = SlateTextMuted,
                                            indicatorColor = Color.Transparent
                                        ),
                                        modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .background(Color.White)
                ) {
                    if (!isLessonFlowActive && selectedTab != MainTab.SHADOWING) {
                        CatlanguTopHeader(
                            streakDays = streakDays,
                            savedWordsCount = savedWordIds.size,
                            onProfileClick = { showProfileDialog = true },
                            onSavedWordsClick = { showSavedWordsSheet = true },
                            learnerSession = learnerSession
                        )
                        if (selectedTab == MainTab.LEARN && !isCareerMode) {
                            CefrLevelSelectorBar(
                                selectedLevel = selectedLevel,
                                onSelectLevel = { viewModel.selectCefrLevel(it) },
                                onLockedLevelClick = { lockedLevelDialog = it }
                            )
                        }
                    }

                    OfflinePackDownloadBanner(
                        state = offlinePackState,
                        onRetry = { viewModel.retryOfflinePackDownload() }
                    )
                    if (!isLessonFlowActive && !audioError.isNullOrBlank()) {
                        AudioStatusNoticeBanner(
                            message = audioError!!,
                            onDismiss = { viewModel.clearAudioError() }
                        )
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        TabContentSwitch(
                            selectedTab = selectedTab,
                            isLessonFlowActive = isLessonFlowActive,
                            viewModel = viewModel,
                            activeUnits = activeUnits,
                            allCurriculumWords = allCurriculumWords,
                            activeLevelWords = activeLevelWords,
                            isCareerMode = isCareerMode,
                            weakWords = weakWords,
                            todayWordsCount = todayWordsCount,
                            dailyGoalTarget = dailyGoalTarget,
                            privateDailyUnit = privateDailyUnit,
                            privateDailySentences = privateDailySentences,
                            isPrivateDailySaving = isPrivateDailySaving,
                            privateDailyError = privateDailyError,
                            selectedLevel = selectedLevel,
                            completedWordIds = completedWordIds,
                            savedWordIds = savedWordIds,
                            shadowingWords = shadowingWords,
                            shadowingIndex = shadowingIndex,
                            activeShadowingTitle = activeShadowingTitle,
                            activeDeck = activeDeck,
                            currentCardIndex = currentCardIndex,
                            isCardFlipped = isCardFlipped,
                            cardFilterMode = cardFilterMode,
                            cardStudyMode = cardStudyMode,
                            cardTypedWord = cardTypedWord,
                            cardTypeFeedback = cardTypeFeedback,
                            cardLetterHintCount = cardLetterHintCount,
                            currentSpeechRate = currentSpeechRate,
                            isSpeaking = isSpeaking,
                            quizQuestions = quizQuestions,
                            currentQuizIndex = currentQuizIndex,
                            roundScore = roundScore,
                            isQuizFinished = isQuizFinished,
                            quizStats = quizStats,
                            onOpenLessonFlow = { isLessonFlowActive = true },
                            onCloseLessonFlow = { isLessonFlowActive = false }
                        )
                    }
                }
            }
        }
    }

    if (showSavedWordsSheet) {
        SavedWordsBottomSheet(
            savedWords = savedWords,
            onSpeakWord = { text -> viewModel.speakSlow(text) },
            onToggleSave = { wordId -> viewModel.toggleSaveWord(wordId) },
            onStartSavedDrill = { words ->
                viewModel.startSavedWordsDrill(words)
                isLessonFlowActive = true
            },
            onPracticeSingleWord = { word ->
                viewModel.startShadowingForSingleWord(word)
                isLessonFlowActive = true
            },
            onDismiss = { showSavedWordsSheet = false }
        )
    }

    if (showProfileDialog) {
        ProfileSummaryDialog(
            learnerSession = learnerSession,
            completedCount = completedWordIds.size,
            totalA1Words = totalPublicWords,
            completedUnitsCount = completedUnitsCount,
            totalUnitsCount = allPublicUnits.size,
            xp = xp,
            streakDays = streakDays,
            quizStats = quizStats,
            isDailyReminderEnabled = isDailyReminderEnabled,
            onToggleDailyReminder = { enabled -> viewModel.setDailyReminderEnabled(enabled) },
            onAddCustomWord = { viewModel.openAddWordDialog() },
            onAddCustomSentence = { viewModel.openAddSentenceDialog() },
            onGoogleSignInSuccess = onGoogleSignInSuccess,
            onLogOut = onLogOut,
            onDismiss = { showProfileDialog = false }
        )
    }

    lockedLevelDialog?.let { locked ->
        AlertDialog(
            onDismissRequest = { lockedLevelDialog = null },
            containerColor = Color.White,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = CatlanguBlue
                    )
                    Spacer(modifier = Modifier.padding(4.dp))
                    Text(
                        text = "Level ${locked.code} Locked",
                        fontWeight = FontWeight.Bold,
                        color = SlateTextPrimary
                    )
                }
            },
            text = {
                Text(
                    text = "${locked.code} (${locked.subtitle}) unlocks automatically as you complete the A1 and A2 German units.",
                    color = SlateTextSecondary,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = { lockedLevelDialog = null },
                    colors = ButtonDefaults.buttonColors(containerColor = CatlanguBlue)
                ) {
                    Text("Got it")
                }
            }
        )
    }

    if (showAddDialog) {
        AddWordDialog(
            onDismiss = { viewModel.closeAddWordDialog() },
            onAddWord = { german, pronunciation, meaning ->
                viewModel.addNewWord(german, pronunciation, meaning)
            }
        )
    }

    if (showAddSentenceDialog) {
        AddSentenceDialog(
            onDismiss = { viewModel.closeAddSentenceDialog() },
            onAddSentence = { sentence, targetWord, arabicTranslation, note ->
                viewModel.addNewSentence(sentence, targetWord, arabicTranslation, note)
            }
        )
    }
}

@Composable
private fun TabContentSwitch(
    selectedTab: MainTab,
    isLessonFlowActive: Boolean,
    viewModel: MainViewModel,
    activeUnits: List<com.example.data.CurriculumUnit>,
    allCurriculumWords: List<com.example.data.CurriculumWord>,
    activeLevelWords: List<com.example.data.CurriculumWord>,
    isCareerMode: Boolean,
    weakWords: List<com.example.data.CurriculumWord>,
    todayWordsCount: Int,
    dailyGoalTarget: Int,
    privateDailyUnit: com.example.data.CurriculumUnit?,
    privateDailySentences: List<com.example.data.remote.PrivateDailySentenceDocument>,
    isPrivateDailySaving: Boolean,
    privateDailyError: String?,
    selectedLevel: CefrLevel,
    completedWordIds: Set<Int>,
    savedWordIds: Set<Int>,
    shadowingWords: List<com.example.data.CurriculumWord>,
    shadowingIndex: Int,
    activeShadowingTitle: String,
    activeDeck: List<com.example.data.local.WordEntity>,
    currentCardIndex: Int,
    isCardFlipped: Boolean,
    cardFilterMode: com.example.ui.CardFilterMode,
    cardStudyMode: com.example.ui.CardStudyMode,
    cardTypedWord: String,
    cardTypeFeedback: com.example.ui.TypeFeedback,
    cardLetterHintCount: Int,
    currentSpeechRate: Float,
    isSpeaking: Boolean,
    quizQuestions: List<com.example.ui.QuizQuestion>,
    currentQuizIndex: Int,
    roundScore: Int,
    isQuizFinished: Boolean,
    quizStats: com.example.data.local.QuizStatsEntity,
    onOpenLessonFlow: () -> Unit,
    onCloseLessonFlow: () -> Unit
) {
    if (isLessonFlowActive) {
        ListenTypeSayScreen(
            viewModel = viewModel,
            words = shadowingWords,
            currentIndex = shadowingIndex,
            completedCount = completedWordIds.size,
            savedWordIds = savedWordIds,
            lessonTitle = activeShadowingTitle,
            onToggleSaveWord = { wordId -> viewModel.toggleSaveWord(wordId) },
            onNavigateBack = onCloseLessonFlow
        )
        return
    }

    when (selectedTab) {
        MainTab.LEARN -> LearnScreen(
            units = activeUnits,
            selectedLevel = selectedLevel,
            completedWordIds = completedWordIds,
            savedWordIds = savedWordIds,
            onToggleSaveWord = { wordId -> viewModel.toggleSaveWord(wordId) },
            onStartUnitShadowing = { unit ->
                viewModel.startShadowingForUnit(unit)
                onOpenLessonFlow()
            },
            onStartWordShadowing = { word ->
                viewModel.startShadowingForSingleWord(word)
                onOpenLessonFlow()
            },
            onSpeakText = { text -> viewModel.speakSlow(text) },
            isCareerMode = isCareerMode,
            onToggleCareerMode = { enabled -> viewModel.setCareerMode(enabled) },
            weakWords = weakWords,
            onStartWeakWordsDrill = { words ->
                viewModel.startWeakWordsDrill(words)
                onOpenLessonFlow()
            },
            todayWordsCount = todayWordsCount,
            dailyGoalTarget = dailyGoalTarget,
            onCycleDailyGoal = { viewModel.cycleDailyGoalTarget() },
            privateDailyUnit = privateDailyUnit,
            privateSentences = privateDailySentences,
            isPrivateSaving = isPrivateDailySaving,
            privateError = privateDailyError,
            onClearPrivateError = { viewModel.clearPrivateDailyError() },
            onAddPrivateSentence = { german, arabic, focus, onSuccess ->
                viewModel.addPrivateDailySentence(german, arabic, focus, onSuccess)
            },
            onUpdatePrivateSentence = { id, german, arabic, focus, onSuccess ->
                viewModel.updatePrivateDailySentence(id, german, arabic, focus, onSuccess)
            },
            onDeletePrivateSentence = { id, onSuccess ->
                viewModel.deletePrivateDailySentence(id, onSuccess)
            }
        )
        MainTab.SHADOWING -> YouTubeShadowingScreen(
            viewModel = viewModel,
            onOpenWordDrill = onOpenLessonFlow
        )
        MainTab.PRACTICE -> PracticeScreen(
            viewModel = viewModel,
            allCurriculumWords = allCurriculumWords,
            levelCurriculumWords = activeLevelWords,
            selectedLevel = selectedLevel,
            cardDeck = activeDeck,
            currentCardIndex = currentCardIndex,
            isCardFlipped = isCardFlipped,
            cardFilterMode = cardFilterMode,
            cardStudyMode = cardStudyMode,
            cardTypedWord = cardTypedWord,
            cardTypeFeedback = cardTypeFeedback,
            cardLetterHintCount = cardLetterHintCount,
            currentSpeechRate = currentSpeechRate,
            isSpeaking = isSpeaking,
            quizQuestions = quizQuestions,
            currentQuizIndex = currentQuizIndex,
            roundScore = roundScore,
            isQuizFinished = isQuizFinished,
            quizStats = quizStats
        )
        MainTab.FEED -> FeedScreen(
            viewModel = viewModel,
            units = activeUnits,
            completedWordIds = completedWordIds,
            onSpeakText = { text -> viewModel.speakSlow(text) },
            onPracticeWordInShadowing = { word ->
                viewModel.startShadowingForSingleWord(word)
                onOpenLessonFlow()
            },
            onAddCustomWord = { viewModel.openAddWordDialog() }
        )
        MainTab.CHAT -> ChatScreen(
            viewModel = viewModel,
            units = activeUnits,
            onSpeakText = { text -> viewModel.speakSlow(text) }
        )
    }
}

@Composable
private fun OfflinePackDownloadBanner(
    state: PackDownloadState,
    onRetry: () -> Unit
) {
    when (state) {
        is PackDownloadState.Ready,
        is PackDownloadState.ConfigurationNeeded -> Unit

        is PackDownloadState.NeedsDownload,
        is PackDownloadState.Downloading -> {
            val progressPct = if (state is PackDownloadState.Downloading) state.progressPercent else 0
            val label = if (state is PackDownloadState.Downloading) {
                state.stageLabel
            } else {
                "جاري تجهيز ملفات الصوت والنطق أوفلاين..."
            }
            val sizeLabel = if (state is PackDownloadState.Downloading && state.totalMb > 0.1f) {
                String.format(java.util.Locale.US, "%.1f / %.1f MB", state.downloadedMb, state.totalMb)
            } else {
                "$progressPct%"
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("offline_pack_downloading_banner"),
                shape = RoundedCornerShape(14.dp),
                color = CatlanguBlueLight
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudDownload,
                            contentDescription = "Offline audio download",
                            tint = CatlanguBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = label,
                            color = SlateTextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = sizeLabel,
                            color = CatlanguBlue,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { (progressPct / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                        color = CatlanguBlue,
                        trackColor = Color.White
                    )
                }
            }
        }

        is PackDownloadState.Error -> {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("offline_pack_error_banner"),
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFFFEF2F2)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ErrorOutline,
                        contentDescription = "Offline download error",
                        tint = Color(0xFFB91C1C),
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = state.message,
                        color = Color(0xFF991B1B),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    TextButton(
                        onClick = onRetry,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("retry_offline_pack_button")
                    ) {
                        Text(
                            text = "إعادة المحاولة",
                            color = CatlanguBlue,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioStatusNoticeBanner(
    message: String,
    onDismiss: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .testTag("audio_status_notice_banner"),
        shape = RoundedCornerShape(12.dp),
        color = CatlanguBlueLight
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.CloudDownload,
                contentDescription = "Audio status",
                tint = CatlanguBlue,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                color = SlateTextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = "إخفاء",
                    color = CatlanguBlue,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }
    }
}
