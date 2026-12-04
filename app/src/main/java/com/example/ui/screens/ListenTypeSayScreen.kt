package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.text.Normalizer
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.GermanSpeechRecognizerHelper
import com.example.audio.PackDownloadState
import com.example.audio.PronunciationEvaluator
import com.example.audio.PronunciationWordState
import com.example.audio.STUDIO_VOICE_OPTIONS
import com.example.audio.WordPronunciationToken
import com.example.data.CurriculumWord
import com.example.ui.MainViewModel
import com.example.ui.components.MicrophonePermissionDeniedDialog
import com.example.ui.components.WordVisualArtwork
import com.example.ui.theme.CatlanguBlue
import com.example.ui.theme.CatlanguBlueDark
import com.example.ui.theme.CatlanguBlueLight
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ErrorRedBg
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateTextMuted
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.SlateTextSecondary
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenBg
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class LessonStep {
    WORD_INTRODUCTION,
    ACTIVE_RECALL_TYPING,
    LIVE_PRONUNCIATION
}

internal enum class WordTypingStage {
    UPCOMING,
    ACTIVE,
    COMPLETED
}

internal enum class CharTypingState {
    PENDING,
    MATCHED,
    INCORRECT
}

internal data class CharFeedback(
    val targetChar: Char,
    val state: CharTypingState,
    val isCursor: Boolean
)

internal data class WordSegmentFeedback(
    val token: String,
    val startIndex: Int,
    val stage: WordTypingStage,
    val charFeedbacks: List<CharFeedback> = emptyList(),
    val showSpaceCursorAfter: Boolean = false
)

private fun Char.isTypingPunctuation(): Boolean {
    return this in ".!?,;:\"'„“‚‘—–-"
}

internal fun sanitizeRawTypingText(raw: String): String {
    return Normalizer.normalize(raw, Normalizer.Form.NFC)
        .replace('\u00A0', ' ')
        .replace('\n', ' ')
        .replace('\r', ' ')
        .replace('\t', ' ')
        .replace(Regex("[\\u200B\\uFEFF\\u200C\\u200D]"), "")
        .trimStart()
        .replace(Regex(" {2,}"), " ")
}

internal fun sanitizeTypingTextFieldValue(
    previous: TextFieldValue,
    incoming: TextFieldValue
): TextFieldValue {
    val cleanIncoming = sanitizeRawTypingText(incoming.text)
    if (cleanIncoming == previous.text) {
        return TextFieldValue(
            text = cleanIncoming,
            selection = TextRange(cleanIncoming.length),
            composition = null
        )
    }
    if (cleanIncoming != incoming.text) {
        val delta = incoming.text.length - cleanIncoming.length
        val adjustedCursor = (incoming.selection.end - delta).coerceIn(0, cleanIncoming.length)
        return TextFieldValue(
            text = cleanIncoming,
            selection = TextRange(adjustedCursor),
            composition = null
        )
    }
    val clampedStart = incoming.selection.start.coerceIn(0, cleanIncoming.length)
    val clampedEnd = incoming.selection.end.coerceIn(0, cleanIncoming.length)
    return incoming.copy(
        text = cleanIncoming,
        selection = TextRange(clampedStart, clampedEnd)
    )
}

private fun alignWordCharacters(
    targetToken: String,
    typedWord: String?,
    isWordCompleted: Boolean,
    isLastTypedToken: Boolean,
    allowSpaceCursorAfter: Boolean,
    isWholeMatched: Boolean
): Pair<List<CharFeedback>, Boolean> {
    if (isWordCompleted || isWholeMatched) {
        return targetToken.map { ch ->
            CharFeedback(
                targetChar = ch,
                state = CharTypingState.MATCHED,
                isCursor = false
            )
        } to (isLastTypedToken && allowSpaceCursorAfter && !isWholeMatched)
    }

    if (typedWord == null) {
        return targetToken.map { ch ->
            CharFeedback(
                targetChar = ch,
                state = CharTypingState.PENDING,
                isCursor = false
            )
        } to false
    }

    val feedbacks = ArrayList<CharFeedback>(targetToken.length)
    var ui = 0
    var cursorPlaced = false

    for (ti in targetToken.indices) {
        val targetChar = targetToken[ti]

        // Allow learners to naturally skip punctuation marks (e.g. quotes, hyphens, trailing commas)
        // without shifting all subsequent letter indices off by one.
        if (targetChar.isTypingPunctuation()) {
            if (ui < typedWord.length && typedWord[ui] == targetChar) {
                feedbacks.add(CharFeedback(targetChar, CharTypingState.MATCHED, isCursor = false))
                ui++
            } else if (ui < typedWord.length && !typedWord[ui].isTypingPunctuation()) {
                feedbacks.add(CharFeedback(targetChar, CharTypingState.PENDING, isCursor = false))
            } else {
                val isCursorHere = isLastTypedToken && !cursorPlaced
                if (isCursorHere) cursorPlaced = true
                feedbacks.add(CharFeedback(targetChar, CharTypingState.PENDING, isCursor = isCursorHere))
            }
            continue
        }

        if (ui >= typedWord.length) {
            val isCursorHere = isLastTypedToken && !cursorPlaced
            if (isCursorHere) cursorPlaced = true
            feedbacks.add(CharFeedback(targetChar, CharTypingState.PENDING, isCursor = isCursorHere))
            continue
        }

        if (targetChar.lowercaseChar() == 'ß') {
            val typedChar = typedWord[ui]
            when {
                typedChar.lowercaseChar() == 'ß' -> {
                    feedbacks.add(CharFeedback(targetChar, CharTypingState.MATCHED, isCursor = false))
                    ui++
                }
                typedWord.substring(ui).startsWith("ss", ignoreCase = true) -> {
                    feedbacks.add(CharFeedback(targetChar, CharTypingState.MATCHED, isCursor = false))
                    ui += 2
                }
                typedChar.lowercaseChar() == 's' && ui + 1 == typedWord.length && isLastTypedToken -> {
                    // Halfway through typing "ss" for "ß": keep active without flashing red.
                    cursorPlaced = true
                    feedbacks.add(CharFeedback(targetChar, CharTypingState.PENDING, isCursor = true))
                    ui++
                }
                else -> {
                    feedbacks.add(CharFeedback(targetChar, CharTypingState.INCORRECT, isCursor = false))
                    ui++
                }
            }
            continue
        }

        val typedChar = typedWord[ui]
        if (typedChar.lowercaseChar() == targetChar.lowercaseChar()) {
            feedbacks.add(CharFeedback(targetChar, CharTypingState.MATCHED, isCursor = false))
        } else {
            feedbacks.add(CharFeedback(targetChar, CharTypingState.INCORRECT, isCursor = false))
        }
        ui++
    }

    val showSpaceCursor = isLastTypedToken && allowSpaceCursorAfter && !cursorPlaced
    return feedbacks to showSpaceCursor
}

internal fun computeSentenceWordStages(
    targetText: String,
    typedText: String
): List<WordSegmentFeedback> {
    val normalizedTargetText = Normalizer.normalize(targetText, Normalizer.Form.NFC)
    val words = normalizedTargetText.split(Regex("\\s+")).filter { it.isNotEmpty() }
    val cleanTyped = sanitizeRawTypingText(typedText)
    val normalizedWhole = normalizeForTypingCheck(cleanTyped) == normalizeForTypingCheck(normalizedTargetText)
    val typedTokens = cleanTyped.split(' ')

    val result = mutableListOf<WordSegmentFeedback>()
    var cursor = 0
    var typedWordIdx = 0
    var activeAssigned = false

    words.forEachIndexed { index, wordToken ->
        val start = cursor
        val end = start + wordToken.length
        val isPunctuationOnly = normalizeForTypingCheck(wordToken).isEmpty()

        if (isPunctuationOnly) {
            if (typedTokens.getOrNull(typedWordIdx) == wordToken) {
                typedWordIdx++
            }
            val (chars, _) = alignWordCharacters(
                targetToken = wordToken,
                typedWord = wordToken,
                isWordCompleted = true,
                isLastTypedToken = false,
                allowSpaceCursorAfter = false,
                isWholeMatched = normalizedWhole
            )
            result.add(
                WordSegmentFeedback(
                    token = wordToken,
                    startIndex = start,
                    stage = WordTypingStage.COMPLETED,
                    charFeedbacks = chars,
                    showSpaceCursorAfter = false
                )
            )
        } else {
            val typedWord = typedTokens.getOrNull(typedWordIdx)
            val isLastTypedToken = typedWord != null && typedWordIdx == typedTokens.lastIndex
            val isWordCompleted = normalizedWhole ||
                (typedWord != null && normalizeForTypingCheck(typedWord) == normalizeForTypingCheck(wordToken))

            val stage = when {
                isWordCompleted -> WordTypingStage.COMPLETED
                !activeAssigned && (isLastTypedToken || (typedWord == null && typedWordIdx == typedTokens.size)) -> {
                    activeAssigned = true
                    WordTypingStage.ACTIVE
                }
                !activeAssigned && index == 0 && cleanTyped.isEmpty() -> {
                    activeAssigned = true
                    WordTypingStage.ACTIVE
                }
                else -> WordTypingStage.UPCOMING
            }

            val (chars, showSpaceCursorAfter) = alignWordCharacters(
                targetToken = wordToken,
                typedWord = typedWord,
                isWordCompleted = isWordCompleted,
                isLastTypedToken = isLastTypedToken,
                allowSpaceCursorAfter = index < words.lastIndex,
                isWholeMatched = normalizedWhole
            )

            result.add(
                WordSegmentFeedback(
                    token = wordToken,
                    startIndex = start,
                    stage = stage,
                    charFeedbacks = chars,
                    showSpaceCursorAfter = showSpaceCursorAfter
                )
            )
            typedWordIdx++
        }
        cursor = end + 1
    }
    return result
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun ListenTypeSayScreen(
    viewModel: MainViewModel,
    words: List<CurriculumWord>,
    currentIndex: Int,
    completedCount: Int,
    savedWordIds: Set<Int>,
    lessonTitle: String,
    onToggleSaveWord: (Int) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val localView = LocalView.current
    val coroutineScope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current
    val scrollState = rememberScrollState()
    val typingFocusRequester = remember { FocusRequester() }
    val typingBringIntoViewRequester = remember { BringIntoViewRequester() }
    val totalWords = words.size
    val currentWord = words.getOrNull(currentIndex)
    val isSynthesizingAudio by viewModel.isSynthesizingAudio.collectAsStateWithLifecycle()
    val audioError by viewModel.audioError.collectAsStateWithLifecycle()
    val offlinePackState by viewModel.offlinePackState.collectAsStateWithLifecycle()
    val selectedStudioVoice by viewModel.selectedStudioVoice.collectAsStateWithLifecycle()

    fun openNativeKeyboardSafely() {
        try {
            typingFocusRequester.requestFocus()
        } catch (_: Throwable) {
        }
        try {
            keyboardController?.show()
        } catch (_: Throwable) {
        }
        try {
            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.showSoftInput(localView, InputMethodManager.SHOW_IMPLICIT)
        } catch (_: Throwable) {
        }
    }

    fun hideKeyboardSafely() {
        try {
            keyboardController?.hide()
        } catch (_: Throwable) {
        }
    }

    var step by remember(currentIndex, lessonTitle) { mutableStateOf(LessonStep.WORD_INTRODUCTION) }
    var showTargetLetters by remember(currentIndex, step, lessonTitle) { mutableStateOf(true) }
    var showArabicTranslations by remember { mutableStateOf(true) }
    var showGermanDefinition by remember { mutableStateOf(false) }
    var audioRate by remember { mutableStateOf(1.0f) } // 1.0f normal, 0.65f turtle slow
    var showSettingsDialog by remember { mutableStateOf(false) }

    // Step 1 (Word) & Step 2 (Sentence) Typing State
    var typedInput by remember(currentIndex, step, lessonTitle, currentWord?.id) {
        mutableStateOf(TextFieldValue(""))
    }
    var isGermanBarUppercase by remember(currentIndex, step, lessonTitle, currentWord?.id) {
        mutableStateOf(false)
    }
    var hasAutoAdvanced by remember(currentIndex, step, lessonTitle, currentWord?.id) { mutableStateOf(false) }
    var isTypingFocused by remember(currentIndex, step, lessonTitle, currentWord?.id) { mutableStateOf(false) }

    fun handleWordTyping(newValue: TextFieldValue) {
        val word = currentWord ?: return
        val sanitized = sanitizeTypingTextFieldValue(typedInput, newValue)
        typedInput = sanitized
        val normalizedTarget = normalizeForTypingCheck(word.word)
        if (!hasAutoAdvanced && normalizeForTypingCheck(sanitized.text) == normalizedTarget) {
            hasAutoAdvanced = true
            viewModel.awardTypingStepXp()
            coroutineScope.launch {
                viewModel.speakSlow(word.word, rate = audioRate)
                delay(420)
                step = LessonStep.ACTIVE_RECALL_TYPING
            }
        }
    }

    fun handleSentenceTyping(newValue: TextFieldValue) {
        val word = currentWord ?: return
        val sanitized = sanitizeTypingTextFieldValue(typedInput, newValue)
        typedInput = sanitized
        val normalizedTarget = normalizeForTypingCheck(word.exampleSentence)
        if (!hasAutoAdvanced && normalizeForTypingCheck(sanitized.text) == normalizedTarget) {
            hasAutoAdvanced = true
            viewModel.awardTypingStepXp()
            coroutineScope.launch {
                viewModel.speakSlow(word.exampleSentence, rate = audioRate)
                delay(420)
                step = LessonStep.LIVE_PRONUNCIATION
            }
        }
    }

    fun insertGermanCharacter(ch: String) {
        val currentText = typedInput.text
        val selStart = typedInput.selection.start.coerceIn(0, currentText.length)
        val selEnd = typedInput.selection.end.coerceIn(0, currentText.length)
        val start = minOf(selStart, selEnd)
        val end = maxOf(selStart, selEnd)
        val rawInserted = currentText.substring(0, start) + ch + currentText.substring(end)
        val cleanInserted = sanitizeRawTypingText(rawInserted)
        val nextCursor = (start + ch.length).coerceIn(0, cleanInserted.length)
        val nextValue = TextFieldValue(
            text = cleanInserted,
            selection = TextRange(nextCursor),
            composition = null
        )
        when (step) {
            LessonStep.WORD_INTRODUCTION -> handleWordTyping(nextValue)
            LessonStep.ACTIVE_RECALL_TYPING -> handleSentenceTyping(nextValue)
            LessonStep.LIVE_PRONUNCIATION -> Unit
        }
        if (isGermanBarUppercase && ch != "ß") {
            isGermanBarUppercase = false
        }
        openNativeKeyboardSafely()
    }

    // Step 3 (Live Speaking) State
    var isListening by remember(currentIndex, lessonTitle) { mutableStateOf(false) }
    var spokenTranscript by remember(currentIndex, lessonTitle) { mutableStateOf("") }
    var speechStatusMessage by remember(currentIndex, lessonTitle) { mutableStateOf<String?>(null) }
    var showMicDeniedModal by remember { mutableStateOf(false) }
    var pronunciationTokens by remember(currentIndex, lessonTitle, currentWord?.id) {
        mutableStateOf<List<WordPronunciationToken>>(
            currentWord?.exampleSentence
                ?.split(Regex("\\s+"))
                ?.filter { it.isNotBlank() }
                ?.map { WordPronunciationToken(it, PronunciationWordState.PENDING) }
                ?: emptyList()
        )
    }

    val speechHelper = remember(currentWord?.id) {
        GermanSpeechRecognizerHelper(
            context = context,
            onListeningStateChange = { listening -> isListening = listening },
            onResult = { transcript ->
                spokenTranscript = transcript
                speechStatusMessage = null
                if (currentWord != null) {
                    val evaluated = PronunciationEvaluator.evaluateSentence(
                        targetSentence = currentWord.exampleSentence,
                        spokenTranscript = transcript
                    )
                    pronunciationTokens = evaluated
                    if (evaluated.isNotEmpty() && evaluated.all { it.state == PronunciationWordState.MATCHED }) {
                        viewModel.markCurriculumWordCompleted(currentWord.id)
                    } else if (evaluated.any { it.state == PronunciationWordState.MISSED }) {
                        viewModel.recordWeakWord(currentWord.id)
                    }
                }
            },
            onError = { errorMsg ->
                speechStatusMessage = errorMsg
            }
        )
    }

    DisposableEffect(speechHelper) {
        onDispose {
            speechHelper.stopAndDestroy()
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            speechStatusMessage = null
            if (offlinePackState is PackDownloadState.NeedsDownload || offlinePackState is PackDownloadState.Error) {
                viewModel.retryOfflinePackDownload()
            }
            speechHelper.startListening()
        } else {
            showMicDeniedModal = true
        }
    }

    LaunchedEffect(Unit) {
        if (offlinePackState is PackDownloadState.NeedsDownload || offlinePackState is PackDownloadState.Error) {
            viewModel.ensureOfflinePacks()
        }
    }

    LaunchedEffect(offlinePackState) {
        if (offlinePackState is PackDownloadState.Ready) {
            speechStatusMessage = null
        }
    }

    // Play studio German voice & manage native soft keyboard cleanly per step
    LaunchedEffect(currentIndex, step, lessonTitle) {
        viewModel.clearAudioError()
        if (currentWord != null) {
            when (step) {
                LessonStep.WORD_INTRODUCTION -> {
                    viewModel.speakSlow(currentWord.word, rate = audioRate)
                    delay(140)
                    openNativeKeyboardSafely()
                    try {
                        typingBringIntoViewRequester.bringIntoView()
                    } catch (_: Throwable) {
                    }
                }
                LessonStep.ACTIVE_RECALL_TYPING -> {
                    viewModel.speakSlow(currentWord.exampleSentence, rate = audioRate)
                    delay(140)
                    openNativeKeyboardSafely()
                    try {
                        typingBringIntoViewRequester.bringIntoView()
                    } catch (_: Throwable) {
                    }
                }
                LessonStep.LIVE_PRONUNCIATION -> {
                    hideKeyboardSafely()
                    viewModel.speakSlow(currentWord.exampleSentence, rate = audioRate)
                }
            }
        }
    }

    val targetProgress = remember(currentIndex, step, totalWords) {
        if (totalWords <= 0) 0f
        else {
            val stepOffset = when (step) {
                LessonStep.WORD_INTRODUCTION -> 0.25f
                LessonStep.ACTIVE_RECALL_TYPING -> 0.62f
                LessonStep.LIVE_PRONUNCIATION -> 1.0f
            }
            ((currentIndex + stepOffset) / totalWords.toFloat()).coerceIn(0f, 1f)
        }
    }
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 320),
        label = "lesson_progress"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ==========================================
            // TOP BAR: Minimal clean bar matching Screenshots 1-9
            // ==========================================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = {
                        speechHelper.stopAndDestroy()
                        when (step) {
                            LessonStep.LIVE_PRONUNCIATION -> step = LessonStep.ACTIVE_RECALL_TYPING
                            LessonStep.ACTIVE_RECALL_TYPING -> step = LessonStep.WORD_INTRODUCTION
                            LessonStep.WORD_INTRODUCTION -> {
                                if (currentIndex > 0) {
                                    viewModel.goToPreviousShadowingWord()
                                } else {
                                    onNavigateBack()
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("btn_lesson_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Back",
                        tint = SlateTextPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = CatlanguBlue,
                        trackColor = Color(0xFFE5E7EB)
                    )
                }

                if (step != LessonStep.LIVE_PRONUNCIATION) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LibraryBooks,
                            contentDescription = "Learned Words",
                            tint = CatlanguBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "$completedCount",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = SlateTextPrimary,
                            modifier = Modifier.testTag("text_lesson_counter")
                        )
                    }

                    IconButton(
                        onClick = { showSettingsDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_lesson_settings")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Lesson Settings",
                            tint = SlateTextSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Optional subtle audio error pill (never robotic TTS fallback)
            if (!audioError.isNullOrBlank()) {
                Surface(
                    color = ErrorRedBg,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                ) {
                    Text(
                        text = audioError!!,
                        fontSize = 12.sp,
                        color = ErrorRed,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // ==========================================
            // MAIN INTERACTIVE BODY
            // ==========================================
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = if (step == LessonStep.LIVE_PRONUNCIATION) {
                    Arrangement.Center
                } else {
                    Arrangement.Top
                }
            ) {
                if (currentWord != null) {
                    val isWordSaved = currentWord.id in savedWordIds

                    when (step) {
                        // ====================================================
                        // STEP 1: WORD INTRO + FILL-IN-THE-BLANKS TYPING (Screenshots 4, 5, 6)
                        // ====================================================
                        LessonStep.WORD_INTRODUCTION -> {
                            val targetWordText = currentWord.word
                            val normalizedTarget = normalizeForTypingCheck(targetWordText)

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                // Side Action Icons Row + Center Illustration (Screenshots 4, 5, 6)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp)
                                ) {
                                    // Left controls: Speaker + Turtle slow mode
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.align(Alignment.TopStart)
                                    ) {
                                        StudioSpeakerButton(
                                            isSynthesizing = isSynthesizingAudio,
                                            onClick = { viewModel.speakSlow(targetWordText, rate = audioRate) },
                                            modifier = Modifier.testTag("btn_step1_speaker")
                                        )
                                        TurtleSlowButton(
                                            isSlowActive = audioRate < 0.9f,
                                            onClick = {
                                                val nextRate = if (audioRate < 0.9f) 1.0f else 0.65f
                                                audioRate = nextRate
                                                viewModel.speakSlow(targetWordText, rate = nextRate)
                                            },
                                            modifier = Modifier.testTag("btn_step1_turtle")
                                        )
                                    }

                                    // Center Bespoke Word Visual Illustration
                                    WordVisualArtwork(
                                        word = currentWord.word,
                                        targetWord = currentWord.targetWord,
                                        exampleSentence = currentWord.exampleSentence,
                                        article = currentWord.article,
                                        arabicTranslation = currentWord.arabicTranslation,
                                        size = 116.dp,
                                        cornerRadius = 28.dp,
                                        modifier = Modifier.align(Alignment.Center)
                                    )

                                    // Right controls: Eye toggle + Bookmark save
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.align(Alignment.TopEnd)
                                    ) {
                                        IconButton(
                                            onClick = { showTargetLetters = !showTargetLetters },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("btn_step1_toggle_eye")
                                        ) {
                                            Icon(
                                                imageVector = if (showTargetLetters) {
                                                    Icons.Default.Visibility
                                                } else {
                                                    Icons.Default.VisibilityOff
                                                },
                                                contentDescription = "Toggle target word visibility",
                                                tint = SlateTextSecondary,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }

                                        IconButton(
                                            onClick = { onToggleSaveWord(currentWord.id) },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("btn_step1_bookmark")
                                        ) {
                                            Icon(
                                                imageVector = if (isWordSaved) {
                                                    Icons.Default.Bookmark
                                                } else {
                                                    Icons.Default.BookmarkBorder
                                                },
                                                contentDescription = "Save word",
                                                tint = if (isWordSaved) CatlanguBlue else SlateTextSecondary,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Center Fill-in-the-Blanks Word Typing Area + Transparent Native Input
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 140.dp)
                                        .bringIntoViewRequester(typingBringIntoViewRequester)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            openNativeKeyboardSafely()
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        SentenceBlanksOverlay(
                                            targetText = targetWordText,
                                            typedText = typedInput.text,
                                            showTargetLetters = showTargetLetters,
                                            isWholeMatched = hasAutoAdvanced ||
                                                normalizeForTypingCheck(typedInput.text) == normalizedTarget,
                                            letterSizeSp = 36
                                        )

                                        AnimatedVisibility(visible = showArabicTranslations) {
                                            Text(
                                                text = currentWord.arabicTranslation,
                                                fontSize = 30.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = CatlanguBlue,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.padding(top = 14.dp)
                                            )
                                        }

                                        // Meaning description + AR / DE toggle pill (Screenshots 4, 5, 6)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 12.dp, start = 4.dp, end = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = if (showGermanDefinition) {
                                                    currentWord.germanDefinition
                                                } else {
                                                    currentWord.arabicDefinition
                                                },
                                                fontSize = 14.sp,
                                                color = SlateTextSecondary,
                                                textAlign = TextAlign.Center,
                                                lineHeight = 20.sp,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Surface(
                                                color = Color.White,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier
                                                    .border(1.dp, SlateBorder, RoundedCornerShape(14.dp))
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable { showGermanDefinition = !showGermanDefinition }
                                            ) {
                                                Text(
                                                    text = if (showGermanDefinition) "DE" else "AR",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = SlateTextPrimary,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }

                                    BasicTextField(
                                        value = typedInput,
                                        onValueChange = { handleWordTyping(it) },
                                        singleLine = true,
                                        textStyle = TextStyle(color = Color.Transparent, fontSize = 18.sp),
                                        cursorBrush = SolidColor(Color.Transparent),
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Text,
                                            autoCorrectEnabled = false,
                                            imeAction = ImeAction.Next
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onNext = { step = LessonStep.ACTIVE_RECALL_TYPING }
                                        ),
                                        decorationBox = { inner -> Box(modifier = Modifier.fillMaxSize()) { inner() } },
                                        modifier = Modifier
                                            .matchParentSize()
                                            .focusRequester(typingFocusRequester)
                                            .onFocusChanged { focusState ->
                                                isTypingFocused = focusState.isFocused
                                                if (focusState.isFocused) {
                                                    val endIdx = typedInput.text.length
                                                    if (typedInput.selection != TextRange(endIdx)) {
                                                        typedInput = typedInput.copy(
                                                            selection = TextRange(endIdx),
                                                            composition = null
                                                        )
                                                    }
                                                    try {
                                                        keyboardController?.show()
                                                    } catch (_: Throwable) {
                                                    }
                                                }
                                            }
                                            .testTag("input_word_typing")
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                // Circular < and > step arrows matching Screenshots 4-6
                                StepNavigationArrowsRow(
                                    showPrevious = currentIndex > 0,
                                    onPrevious = { viewModel.goToPreviousShadowingWord() },
                                    showNext = true,
                                    onNext = { step = LessonStep.ACTIVE_RECALL_TYPING },
                                    nextTestTag = "btn_step1_continue"
                                )
                            }
                        }

                        // ====================================================
                        // STEP 2: SENTENCE FILL-IN-THE-BLANKS TYPING (Screenshots 1, 2, 8)
                        // ====================================================
                        LessonStep.ACTIVE_RECALL_TYPING -> {
                            val targetSentence = currentWord.exampleSentence
                            val normalizedTarget = normalizeForTypingCheck(targetSentence)

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                // Left: Speaker + Turtle | Right: Eye toggle + Bookmark
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp, bottom = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        StudioSpeakerButton(
                                            isSynthesizing = isSynthesizingAudio,
                                            onClick = { viewModel.speakSlow(targetSentence, rate = audioRate) },
                                            modifier = Modifier.testTag("btn_step2_speaker")
                                        )
                                        TurtleSlowButton(
                                            isSlowActive = audioRate < 0.9f,
                                            onClick = {
                                                val nextRate = if (audioRate < 0.9f) 1.0f else 0.65f
                                                audioRate = nextRate
                                                viewModel.speakSlow(targetSentence, rate = nextRate)
                                            },
                                            modifier = Modifier.testTag("btn_step2_turtle")
                                        )
                                    }

                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        IconButton(
                                            onClick = { showTargetLetters = !showTargetLetters },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("btn_step2_toggle_eye")
                                        ) {
                                            Icon(
                                                imageVector = if (showTargetLetters) {
                                                    Icons.Default.Visibility
                                                } else {
                                                    Icons.Default.VisibilityOff
                                                },
                                                contentDescription = "Toggle target sentence visibility",
                                                tint = SlateTextSecondary,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { onToggleSaveWord(currentWord.id) },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("btn_step2_bookmark")
                                        ) {
                                            Icon(
                                                imageVector = if (isWordSaved) {
                                                    Icons.Default.Bookmark
                                                } else {
                                                    Icons.Default.BookmarkBorder
                                                },
                                                contentDescription = "Save word",
                                                tint = if (isWordSaved) CatlanguBlue else SlateTextSecondary,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                }

                                // Center word cue with word visual icon
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                    verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 14.dp)
                                ) {
                                    WordVisualArtwork(
                                        word = currentWord.word,
                                        targetWord = currentWord.targetWord,
                                        exampleSentence = currentWord.exampleSentence,
                                        article = currentWord.article,
                                        arabicTranslation = currentWord.arabicTranslation,
                                        size = 40.dp,
                                        cornerRadius = 11.dp
                                    )
                                    if (showTargetLetters) {
                                        Text(
                                            text = currentWord.word,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = CatlanguBlue
                                        )
                                        if (showArabicTranslations) {
                                            Text(
                                                text = "|",
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = CatlanguBlue
                                            )
                                        }
                                    }
                                    if (showArabicTranslations) {
                                        Text(
                                            text = currentWord.arabicTranslation,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = SlateTextPrimary
                                        )
                                    }
                                }

                                // Center Fill-in-the-Blanks Typing Overlay + Full-Area Transparent Native Input
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 165.dp)
                                        .bringIntoViewRequester(typingBringIntoViewRequester)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            openNativeKeyboardSafely()
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        SentenceBlanksOverlay(
                                            targetText = targetSentence,
                                            typedText = typedInput.text,
                                            showTargetLetters = showTargetLetters,
                                            isWholeMatched = hasAutoAdvanced ||
                                                normalizeForTypingCheck(typedInput.text) == normalizedTarget,
                                            letterSizeSp = 28
                                        )

                                        AnimatedVisibility(visible = showArabicTranslations) {
                                            Text(
                                                text = currentWord.exampleArabic,
                                                fontSize = 17.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = SlateTextSecondary,
                                                textAlign = TextAlign.Center,
                                                lineHeight = 25.sp,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 18.dp, start = 12.dp, end = 12.dp)
                                            )
                                        }
                                    }

                                    BasicTextField(
                                        value = typedInput,
                                        onValueChange = { handleSentenceTyping(it) },
                                        singleLine = true,
                                        textStyle = TextStyle(color = Color.Transparent, fontSize = 18.sp),
                                        cursorBrush = SolidColor(Color.Transparent),
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Text,
                                            autoCorrectEnabled = false,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onDone = {
                                                if (normalizeForTypingCheck(typedInput.text) == normalizedTarget &&
                                                    !hasAutoAdvanced
                                                ) {
                                                    handleSentenceTyping(typedInput)
                                                } else {
                                                    step = LessonStep.LIVE_PRONUNCIATION
                                                }
                                            }
                                        ),
                                        decorationBox = { inner -> Box(modifier = Modifier.fillMaxSize()) { inner() } },
                                        modifier = Modifier
                                            .matchParentSize()
                                            .focusRequester(typingFocusRequester)
                                            .onFocusChanged { focusState ->
                                                isTypingFocused = focusState.isFocused
                                                if (focusState.isFocused) {
                                                    val endIdx = typedInput.text.length
                                                    if (typedInput.selection != TextRange(endIdx)) {
                                                        typedInput = typedInput.copy(
                                                            selection = TextRange(endIdx),
                                                            composition = null
                                                        )
                                                    }
                                                    try {
                                                        keyboardController?.show()
                                                    } catch (_: Throwable) {
                                                    }
                                                }
                                            }
                                            .testTag("input_catlangu_text")
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                // Circular < and > step navigation matching Screenshots 1 & 2
                                StepNavigationArrowsRow(
                                    showPrevious = true,
                                    onPrevious = { step = LessonStep.WORD_INTRODUCTION },
                                    showNext = true,
                                    onNext = { step = LessonStep.LIVE_PRONUNCIATION },
                                    nextTestTag = "btn_step2_next"
                                )
                            }
                        }

                        // ====================================================
                        // STEP 3: LIVE SPEAKING CHECK (Screenshots 7 & 9)
                        // ====================================================
                        LessonStep.LIVE_PRONUNCIATION -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp)
                            ) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.Center,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    pronunciationTokens.forEach { token ->
                                        when (token.state) {
                                            PronunciationWordState.PENDING -> {
                                                Text(
                                                    text = token.originalWord,
                                                    fontSize = 29.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = SlateTextPrimary,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 4.dp)
                                                )
                                            }
                                            PronunciationWordState.MATCHED -> {
                                                Surface(
                                                    color = SuccessGreenBg,
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.padding(4.dp)
                                                ) {
                                                    Text(
                                                        text = token.originalWord,
                                                        fontSize = 27.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = SuccessGreen,
                                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                                                    )
                                                }
                                            }
                                            PronunciationWordState.MISSED -> {
                                                Surface(
                                                    color = ErrorRedBg,
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.padding(4.dp)
                                                ) {
                                                    Text(
                                                        text = token.originalWord,
                                                        fontSize = 27.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = ErrorRed,
                                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                AnimatedVisibility(visible = showArabicTranslations && spokenTranscript.isNotBlank()) {
                                    Text(
                                        text = currentWord.exampleArabic,
                                        fontSize = 16.sp,
                                        color = SlateTextSecondary,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(top = 14.dp)
                                    )
                                }

                                if (!speechStatusMessage.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = speechStatusMessage!!,
                                        fontSize = 12.sp,
                                        color = ErrorRed,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    )
                                }

                                when (val packState = offlinePackState) {
                                    is PackDownloadState.Downloading -> {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Surface(
                                            color = CatlanguBlueLight,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(
                                                    text = "${packState.stageLabel} (${packState.progressPercent}%)",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = SlateTextPrimary,
                                                    textAlign = TextAlign.Center
                                                )
                                                Spacer(modifier = Modifier.height(6.dp))
                                                LinearProgressIndicator(
                                                    progress = { (packState.progressPercent / 100f).coerceIn(0f, 1f) },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(5.dp)
                                                        .clip(RoundedCornerShape(4.dp)),
                                                    color = CatlanguBlue,
                                                    trackColor = Color.White
                                                )
                                            }
                                        }
                                    }
                                    is PackDownloadState.Error -> {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Surface(
                                            color = ErrorRedBg,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .padding(horizontal = 12.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { viewModel.retryOfflinePackDownload() }
                                        ) {
                                            Text(
                                                text = "تعذر تحميل محرك النطق أوفلاين • اضغط لإعادة المحاولة",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = ErrorRed,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                    else -> Unit
                                }
                            }
                        }
                    }
                }
            }

            // ==========================================
            // DOCKED GERMAN SPECIAL-CHARACTER BAR ABOVE KEYBOARD (Steps 1 & 2)
            // ==========================================
            if (currentWord != null &&
                (step == LessonStep.WORD_INTRODUCTION || step == LessonStep.ACTIVE_RECALL_TYPING)
            ) {
                GermanKeyboardAccessoryBar(
                    isUppercase = isGermanBarUppercase,
                    onToggleCase = { isGermanBarUppercase = !isGermanBarUppercase },
                    onInsertChar = { ch -> insertGermanCharacter(ch) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 4.dp)
                )
            }

            // ==========================================
            // BOTTOM CONTROLS FOR STEP 3 (Screenshots 7 & 9)
            // ==========================================
            if (currentWord != null && step == LessonStep.LIVE_PRONUNCIATION) {
                val pulseTransition = rememberInfiniteTransition(label = "mic_pulse")
                val pulseScale by pulseTransition.animateFloat(
                    initialValue = 1.0f,
                    targetValue = 1.12f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(550),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "scale"
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp, horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StudioSpeakerButton(
                        isSynthesizing = isSynthesizingAudio,
                        onClick = { viewModel.speakSlow(currentWord.exampleSentence, rate = audioRate) },
                        modifier = Modifier.testTag("btn_step3_speaker")
                    )

                    Surface(
                        color = if (isListening) ErrorRed else CatlanguBlue,
                        shape = RoundedCornerShape(30.dp),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .width(104.dp)
                            .height(54.dp)
                            .scale(if (isListening) pulseScale else 1f)
                            .clip(RoundedCornerShape(30.dp))
                            .clickable {
                                if (isListening) {
                                    speechHelper.stopListening()
                                } else {
                                    val hasMicPerm = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasMicPerm) {
                                        speechStatusMessage = null
                                        if (offlinePackState is PackDownloadState.NeedsDownload || offlinePackState is PackDownloadState.Error) {
                                            viewModel.retryOfflinePackDownload()
                                        }
                                        speechHelper.startListening()
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            }
                            .testTag("btn_catlangu_mic")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                                contentDescription = if (isListening) "Stop Listening" else "Speak German",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .border(1.dp, Color(0xFFD1D5DB), RoundedCornerShape(24.dp))
                            .clip(RoundedCornerShape(24.dp))
                            .clickable {
                                speechHelper.stopAndDestroy()
                                viewModel.markCurriculumWordCompleted(currentWord.id)
                                viewModel.goToNextShadowingWord()
                                step = LessonStep.WORD_INTRODUCTION
                            }
                            .testTag("btn_catlangu_next")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        ) {
                            Text(
                                text = "Next",
                                color = SlateTextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            }
        }
    }

    if (showMicDeniedModal) {
        MicrophonePermissionDeniedDialog(
            onRetryRequest = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
            onDismiss = { showMicDeniedModal = false }
        )
    }

    if (showSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            containerColor = Color.White,
            title = {
                Text(
                    text = "Lesson Settings",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = SlateTextPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Arabic Translations",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SlateTextPrimary
                            )
                            Text(
                                text = "Show Arabic meanings and explanations",
                                fontSize = 12.sp,
                                color = SlateTextSecondary
                            )
                        }
                        Switch(
                            checked = showArabicTranslations,
                            onCheckedChange = { showArabicTranslations = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = CatlanguBlue)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Studio Voice Speed",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SlateTextPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SpeedOptionPill(
                                label = "1.0x",
                                isSelected = audioRate >= 0.9f,
                                onClick = { audioRate = 1.0f }
                            )
                            SpeedOptionPill(
                                label = "0.65x",
                                isSelected = audioRate < 0.9f,
                                onClick = { audioRate = 0.65f }
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Studio German Voice",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SlateTextPrimary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            STUDIO_VOICE_OPTIONS.forEach { (voiceId, label) ->
                                SpeedOptionPill(
                                    label = label,
                                    isSelected = selectedStudioVoice == voiceId,
                                    onClick = {
                                        viewModel.setStudioVoice(voiceId)
                                        currentWord?.let {
                                            viewModel.speakSlow(it.word, rate = audioRate)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSettingsDialog = false }) {
                    Text("Done", color = CatlanguBlue, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SentenceBlanksOverlay(
    targetText: String,
    typedText: String,
    showTargetLetters: Boolean,
    isWholeMatched: Boolean,
    letterSizeSp: Int
) {
    val wordSegments = remember(targetText, typedText) {
        computeSentenceWordStages(targetText, typedText)
    }

    FlowRow(
        horizontalArrangement = Arrangement.Center,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
    ) {
        wordSegments.forEachIndexed { wordIdx, segment ->
            Row(
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 4.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                segment.charFeedbacks.forEach { charFeedback ->
                    val letterColor = when {
                        isWholeMatched || segment.stage == WordTypingStage.COMPLETED -> SuccessGreen
                        charFeedback.state == CharTypingState.INCORRECT -> ErrorRed
                        charFeedback.state == CharTypingState.MATCHED -> CatlanguBlue
                        !showTargetLetters -> Color.Transparent
                        segment.stage == WordTypingStage.ACTIVE -> Color(0xFF93C5FD)
                        else -> Color(0xFFCBD5E1)
                    }

                    val underlineColor = when {
                        isWholeMatched || segment.stage == WordTypingStage.COMPLETED -> SuccessGreen
                        charFeedback.isCursor -> CatlanguBlue
                        charFeedback.state == CharTypingState.INCORRECT -> ErrorRed
                        charFeedback.state == CharTypingState.MATCHED -> CatlanguBlue
                        segment.stage == WordTypingStage.ACTIVE -> Color(0xFF93C5FD)
                        else -> Color(0xFFE2E8F0)
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 0.5.dp)
                    ) {
                        Text(
                            text = charFeedback.targetChar.toString(),
                            fontSize = letterSizeSp.sp,
                            fontWeight = FontWeight.Bold,
                            color = letterColor
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .width(15.dp)
                                .height(if (charFeedback.isCursor || isWholeMatched) 2.8.dp else 1.8.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(underlineColor)
                        )
                    }
                }

                if (wordIdx < wordSegments.lastIndex) {
                    val isSpaceCursor = !isWholeMatched && segment.showSpaceCursorAfter
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Spacer(modifier = Modifier.height((letterSizeSp + 6).dp))
                        Box(
                            modifier = Modifier
                                .width(10.dp)
                                .height(if (isSpaceCursor) 2.8.dp else 1.8.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (isSpaceCursor) CatlanguBlue else Color.Transparent)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioSpeakerButton(
    isSynthesizing: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.size(48.dp)
    ) {
        if (isSynthesizing) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = CatlanguBlue,
                strokeWidth = 2.2.dp
            )
        } else {
            Icon(
                imageVector = Icons.Default.VolumeUp,
                contentDescription = "Listen in studio German voice",
                tint = CatlanguBlue,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
private fun TurtleSlowButton(
    isSlowActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .padding(6.dp),
        verticalArrangement = Arrangement.Center
    ) {
        // Minimal clean blue turtle icon + 3 speed dots matching Screenshots 1, 2, 4, 5, 6, 8
        Canvas(modifier = Modifier.size(22.dp)) {
            val w = size.width
            val h = size.height
            val color = if (isSlowActive) CatlanguBlueDark else CatlanguBlue
            // Shell arc
            drawArc(
                color = color,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(w * 0.14f, h * 0.25f),
                size = Size(w * 0.60f, h * 0.54f),
                style = Stroke(width = 2.dp.toPx())
            )
            // Base line
            drawLine(
                color = color,
                start = Offset(w * 0.12f, h * 0.56f),
                end = Offset(w * 0.78f, h * 0.56f),
                strokeWidth = 2.dp.toPx()
            )
            // Head
            drawCircle(
                color = color,
                radius = w * 0.11f,
                center = Offset(w * 0.84f, h * 0.48f),
                style = Stroke(width = 1.8.dp.toPx())
            )
            // Feet
            drawLine(
                color = color,
                start = Offset(w * 0.26f, h * 0.56f),
                end = Offset(w * 0.26f, h * 0.75f),
                strokeWidth = 2.dp.toPx()
            )
            drawLine(
                color = color,
                start = Offset(w * 0.60f, h * 0.56f),
                end = Offset(w * 0.60f, h * 0.75f),
                strokeWidth = 2.dp.toPx()
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(3) { idx ->
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSlowActive && idx == 0) CatlanguBlue else Color(0xFFCBD5E1)
                        )
                )
            }
        }
    }
}

@Composable
private fun StepNavigationArrowsRow(
    showPrevious: Boolean,
    onPrevious: () -> Unit,
    showNext: Boolean,
    onNext: () -> Unit,
    nextTestTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showPrevious) {
            Surface(
                color = Color(0xFFF3F4F6),
                shape = CircleShape,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onPrevious)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous",
                        tint = SlateTextPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        } else {
            Spacer(modifier = Modifier.size(48.dp))
        }

        if (showNext) {
            Surface(
                color = Color(0xFFF3F4F6),
                shape = CircleShape,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onNext)
                    .testTag(nextTestTag)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next step",
                        tint = SlateTextPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        } else {
            Spacer(modifier = Modifier.size(48.dp))
        }
    }
}

internal fun normalizeForTypingCheck(text: String): String {
    return Normalizer.normalize(text, Normalizer.Form.NFC)
        .lowercase()
        .replace('\u00A0', ' ')
        .replace("ß", "ss")
        .replace(Regex("[.!?,;:\"'„“‚‘—–\\-]"), "")
        .replace(Regex("\\s+"), " ")
        .trim()
}

@Composable
private fun GermanKeyboardAccessoryBar(
    isUppercase: Boolean,
    onToggleCase: () -> Unit,
    onInsertChar: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val letters = if (isUppercase) {
        listOf("Ä", "Ö", "Ü", "ß")
    } else {
        listOf("ä", "ö", "ü", "ß")
    }

    Surface(
        color = Color(0xFFF8FAFC),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        modifier = modifier.testTag("german_keyboard_accessory_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onToggleCase,
                color = if (isUppercase) CatlanguBlueLight else Color.White,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isUppercase) CatlanguBlue else Color(0xFFDCE3EC)
                ),
                modifier = Modifier
                    .width(52.dp)
                    .heightIn(min = 48.dp)
                    .testTag("btn_german_key_shift")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = if (isUppercase) "A" else "a",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isUppercase) CatlanguBlueDark else SlateTextSecondary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            letters.forEach { char ->
                Surface(
                    onClick = { onInsertChar(char) },
                    color = Color.White,
                    shape = RoundedCornerShape(12.dp),
                    shadowElevation = 1.dp,
                    border = BorderStroke(1.dp, Color(0xFFDCE3EC)),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("btn_german_key_$char")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = char,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SlateTextPrimary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeedOptionPill(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (isSelected) CatlanguBlueLight else Color(0xFFF8FAFC),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .border(
                1.dp,
                if (isSelected) CatlanguBlue else SlateBorder,
                RoundedCornerShape(10.dp)
            )
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (isSelected) CatlanguBlueDark else SlateTextSecondary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}
