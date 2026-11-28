package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.TextView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.GermanSpeechRecognizerHelper
import com.example.audio.PronunciationEvaluator
import com.example.audio.PronunciationWordState
import com.example.shadowing.CuratedGermanClip
import com.example.shadowing.SubtitleLine
import com.example.shadowing.YouTubeUrlParser
import com.example.ui.MainViewModel
import com.example.ui.components.MicrophonePermissionDeniedDialog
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun YouTubeShadowingScreen(
    viewModel: MainViewModel,
    onOpenWordDrill: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activeClip by viewModel.activeYouTubeClip.collectAsStateWithLifecycle()
    val activeLine by viewModel.activeSubtitleLine.collectAsStateWithLifecycle()
    val urlError by viewModel.youtubeUrlError.collectAsStateWithLifecycle()
    val isTranslatingSubtitles by viewModel.isTranslatingSubtitles.collectAsStateWithLifecycle()
    val subtitleTranslationError by viewModel.subtitleTranslationError.collectAsStateWithLifecycle()

    var urlInput by remember { mutableStateOf("") }
    var showArabicSubtitles by remember { mutableStateOf(true) }
    var isLoopActive by remember { mutableStateOf(false) }
    var showTranscriptEditor by remember { mutableStateOf(false) }

    // Shadowing Voice Comparison State
    var isListening by remember(activeLine?.id, activeClip.videoId) { mutableStateOf(false) }
    var spokenTranscript by remember(activeLine?.id, activeClip.videoId) { mutableStateOf("") }
    var speechError by remember(activeLine?.id, activeClip.videoId) { mutableStateOf<String?>(null) }
    var showMicDeniedModal by remember { mutableStateOf(false) }

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var loadedVideoId by remember { mutableStateOf("") }

    val speechHelper = remember(activeLine?.id, activeClip.videoId) {
        GermanSpeechRecognizerHelper(
            context = context,
            onListeningStateChange = { listening -> isListening = listening },
            onResult = { transcript ->
                speechError = null
                spokenTranscript = transcript
            },
            onError = { err -> speechError = err }
        )
    }

    DisposableEffect(speechHelper) {
        onDispose { speechHelper.stopAndDestroy() }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            speechError = null
            speechHelper.startListening()
        } else {
            showMicDeniedModal = true
        }
    }

    // Load new video in embedded YouTube IFrame WebView whenever activeClip changes
    LaunchedEffect(activeClip.videoId, webViewRef) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (loadedVideoId.isNotEmpty() && loadedVideoId != activeClip.videoId) {
            isLoopActive = false
            safeEvalJs(wv, "window.loadNewVideo('${activeClip.videoId}');")
            loadedVideoId = activeClip.videoId
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // 1. Studio Top Header + Curated / Word Drill Switch
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = ErrorRedBg,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.SmartDisplay,
                            contentDescription = "Video Shadowing Studio",
                            tint = ErrorRed,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "YouTube Shadowing Studio",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = SlateTextPrimary
                    )
                    Text(
                        text = "Listen • Loop Segment • Speak & Compare",
                        fontSize = 11.sp,
                        color = SlateTextSecondary
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (onOpenWordDrill != null) {
                    Surface(
                        color = CatlanguBlueLight,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .border(1.dp, Color(0xFFBFDBFE), RoundedCornerShape(10.dp))
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onOpenWordDrill() }
                            .testTag("btn_open_word_drill")
                    ) {
                        Text(
                            text = "3-Step Drill",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = CatlanguBlueDark,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                        )
                    }
                }
                Surface(
                    color = if (showArabicSubtitles) CatlanguBlue else Color(0xFFF1F5F9),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showArabicSubtitles = !showArabicSubtitles }
                        .testTag("btn_shadowing_toggle_arabic")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Translate,
                            contentDescription = "Toggle Arabic Subtitles",
                            tint = if (showArabicSubtitles) Color.White else SlateTextSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }

        // 2. Paste Any YouTube URL Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFF8FAFC))
                    .border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (urlInput.isEmpty()) {
                    Text(
                        text = "Paste any German YouTube URL...",
                        color = SlateTextMuted,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    singleLine = true,
                    textStyle = TextStyle(color = SlateTextPrimary, fontSize = 13.sp),
                    cursorBrush = SolidColor(CatlanguBlue),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(
                        onGo = {
                            viewModel.loadCustomYouTubeUrl(urlInput)
                            isLoopActive = false
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_youtube_url")
                )
            }

            Button(
                onClick = {
                    viewModel.loadCustomYouTubeUrl(urlInput)
                    isLoopActive = false
                },
                colors = ButtonDefaults.buttonColors(containerColor = CatlanguBlue),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .height(44.dp)
                    .testTag("btn_load_youtube_url")
            ) {
                Text("Load", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }

            Surface(
                color = Color(0xFFF1F5F9),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(44.dp)
                    .border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showTranscriptEditor = true }
                    .testTag("btn_edit_subtitles")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Edit transcript",
                        tint = CatlanguBlueDark,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "Lines",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = SlateTextPrimary
                    )
                }
            }
        }

        if (!urlError.isNullOrBlank()) {
            Text(
                text = urlError!!,
                fontSize = 12.sp,
                color = ErrorRed,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        // 3. Curated German A1/A2 Clip Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            viewModel.curatedYouTubeClips.forEach { clip ->
                val isSelected = activeClip.id == clip.id
                Surface(
                    color = if (isSelected) CatlanguBlue else Color(0xFFF8FAFC),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .border(
                            1.dp,
                            if (isSelected) CatlanguBlue else SlateBorder,
                            RoundedCornerShape(12.dp)
                        )
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            isLoopActive = false
                            viewModel.selectCuratedClip(clip)
                        }
                        .testTag("chip_curated_clip_${clip.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Surface(
                            color = if (isSelected) Color.White.copy(alpha = 0.22f) else CatlanguBlueLight,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = clip.level,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isSelected) Color.White else CatlanguBlueDark,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = clip.title,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSelected) Color.White else SlateTextPrimary
                        )
                    }
                }
            }
        }

        // 4. Embedded YouTube IFrame Video Player + Loop Controls
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0F172A))
                .border(1.dp, SlateBorder, RoundedCornerShape(16.dp))
        ) {
            YouTubeIFrameWebView(
                initialVideoId = activeClip.videoId,
                onWebViewReady = { wv ->
                    webViewRef = wv
                    loadedVideoId = activeClip.videoId
                }
            )
        }

        // Loop Status Strip under Video
        val currentLine = activeLine
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = if (isLoopActive) CatlanguBlueLight else Color(0xFFF1F5F9),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Loop,
                            contentDescription = "Loop segment",
                            tint = if (isLoopActive) CatlanguBlueDark else SlateTextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (currentLine != null) {
                                val start = YouTubeUrlParser.formatTimestamp(currentLine.startSec)
                                val end = YouTubeUrlParser.formatTimestamp(currentLine.endSec)
                                if (isLoopActive) "Looping $start–$end" else "Segment $start–$end"
                            } else {
                                "Select a sentence"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isLoopActive) CatlanguBlueDark else SlateTextSecondary
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isLoopActive) {
                    Surface(
                        color = ErrorRedBg,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                isLoopActive = false
                                safeEvalJs(webViewRef, "window.stopLoopSegment();")
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Pause,
                                contentDescription = "Pause loop",
                                tint = ErrorRed,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Pause Loop", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ErrorRed)
                        }
                    }
                } else if (currentLine != null) {
                    Surface(
                        color = CatlanguBlue,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                isLoopActive = true
                                safeEvalJs(
                                    webViewRef,
                                    "window.playLoopSegment(${currentLine.startSec}, ${currentLine.endSec});"
                                )
                            }
                            .testTag("btn_loop_active_line")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Loop Clip",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Loop Clip", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }

        // 5. Interactive Sentence-by-Sentence Subtitles + Side-by-Side Comparison Scroll Area
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (currentLine != null) {
                item(key = "active_shadowing_studio_card") {
                    ShadowingRecorderAndComparisonCard(
                        activeLine = currentLine,
                        isListening = isListening,
                        spokenTranscript = spokenTranscript,
                        speechError = speechError,
                        onListenNativeSlow = { viewModel.speakSlow(currentLine.germanText, rate = 0.72f) },
                        onLoopSegment = {
                            isLoopActive = true
                            safeEvalJs(
                                webViewRef,
                                "window.playLoopSegment(${currentLine.startSec}, ${currentLine.endSec});"
                            )
                        },
                        onToggleMic = {
                            if (isListening) {
                                speechHelper.stopListening()
                            } else {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    speechError = null
                                    speechHelper.startListening()
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        }
                    )
                }
            }

            item(key = "subtitles_section_label") {
                Text(
                    text = "Interactive Subtitles (${activeClip.subtitles.size} sentences) — Tap to loop",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = SlateTextSecondary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            items(activeClip.subtitles, key = { "${activeClip.id}_${it.id}" }) { line ->
                val isSelected = activeLine?.id == line.id
                Surface(
                    color = if (isSelected) CatlanguBlueLight else Color(0xFFF8FAFC),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) CatlanguBlue else SlateBorder,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            viewModel.selectSubtitleLine(line)
                            isLoopActive = true
                            safeEvalJs(
                                webViewRef,
                                "window.playLoopSegment(${line.startSec}, ${line.endSec});"
                            )
                        }
                        .testTag("subtitle_line_${line.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = if (isSelected) CatlanguBlue else Color.White,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.border(
                                1.dp,
                                if (isSelected) CatlanguBlue else SlateBorder,
                                RoundedCornerShape(8.dp)
                            )
                        ) {
                            Text(
                                text = YouTubeUrlParser.formatTimestamp(line.startSec),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else SlateTextSecondary,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = line.germanText,
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                color = SlateTextPrimary,
                                lineHeight = 19.sp
                            )
                            AnimatedVisibility(visible = showArabicSubtitles && line.arabicText.isNotBlank()) {
                                Text(
                                    text = line.arabicText,
                                    fontSize = 12.sp,
                                    color = SlateTextSecondary,
                                    modifier = Modifier.padding(top = 3.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            color = Color.White,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(36.dp)
                                .border(1.dp, SlateBorder, CircleShape)
                                .clip(CircleShape)
                                .clickable {
                                    viewModel.selectSubtitleLine(line)
                                    viewModel.speakSlow(line.germanText, rate = 0.85f)
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.VolumeUp,
                                    contentDescription = "Speak sentence",
                                    tint = CatlanguBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTranscriptEditor) {
        var awaitingAiTranslation by remember { mutableStateOf(false) }
        LaunchedEffect(isTranslatingSubtitles, subtitleTranslationError) {
            if (awaitingAiTranslation && !isTranslatingSubtitles) {
                awaitingAiTranslation = false
                if (subtitleTranslationError == null) {
                    showTranscriptEditor = false
                }
            }
        }
        CustomTranscriptDialog(
            initialLines = activeClip.subtitles,
            isTranslating = isTranslatingSubtitles,
            errorText = subtitleTranslationError,
            onDismiss = { showTranscriptEditor = false },
            onApply = { rawText, translateWithAi ->
                if (translateWithAi) {
                    awaitingAiTranslation = true
                }
                viewModel.updateActiveClipTranscript(rawText, translateWithAi)
                if (!translateWithAi) {
                    showTranscriptEditor = false
                }
            }
        )
    }

    if (showMicDeniedModal) {
        MicrophonePermissionDeniedDialog(
            onRetryRequest = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
            onDismiss = { showMicDeniedModal = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShadowingRecorderAndComparisonCard(
    activeLine: SubtitleLine,
    isListening: Boolean,
    spokenTranscript: String,
    speechError: String?,
    onListenNativeSlow: () -> Unit,
    onLoopSegment: () -> Unit,
    onToggleMic: () -> Unit
) {
    val evaluatedTokens = remember(activeLine.germanText, spokenTranscript) {
        if (spokenTranscript.isBlank()) {
            activeLine.germanText.split(Regex("\\s+")).filter { it.isNotBlank() }.map {
                com.example.audio.WordPronunciationToken(it, PronunciationWordState.PENDING)
            }
        } else {
            PronunciationEvaluator.evaluateSentence(activeLine.germanText, spokenTranscript)
        }
    }

    val matchPercent = remember(evaluatedTokens, spokenTranscript) {
        if (spokenTranscript.isBlank() || evaluatedTokens.isEmpty()) 0
        else (evaluatedTokens.count { it.state == PronunciationWordState.MATCHED } * 100) / evaluatedTokens.size
    }

    Surface(
        color = Color(0xFFF8FAFC),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFFBFDBFE), RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Shadowing Mic & Side-by-Side Check",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = CatlanguBlueDark
                )
                if (spokenTranscript.isNotBlank()) {
                    Surface(
                        color = if (matchPercent >= 75) SuccessGreenBg else ErrorRedBg,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "$matchPercent% Match",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (matchPercent >= 75) SuccessGreen else ErrorRed,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Side-by-Side Comparison Boxes: Target Sentence vs Spoken Recognition
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Target Side
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Native Target",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = SlateTextMuted
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            evaluatedTokens.forEach { token ->
                                when (token.state) {
                                    PronunciationWordState.PENDING -> Text(
                                        text = token.originalWord,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SlateTextPrimary
                                    )
                                    PronunciationWordState.MATCHED -> Surface(
                                        color = SuccessGreenBg,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = token.originalWord,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SuccessGreen,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                        )
                                    }
                                    PronunciationWordState.MISSED -> Surface(
                                        color = ErrorRedBg,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = token.originalWord,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = ErrorRed,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // User Spoken Speech Side
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Your Voice (de-DE)",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = SlateTextMuted
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = if (isListening) {
                                "Listening in German..."
                            } else if (spokenTranscript.isBlank()) {
                                "Tap Record and repeat the German sentence."
                            } else {
                                spokenTranscript
                            },
                            fontSize = 13.sp,
                            fontWeight = if (spokenTranscript.isNotBlank()) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isListening) CatlanguBlue else if (spokenTranscript.isBlank()) SlateTextMuted else SlateTextPrimary
                        )
                    }
                }
            }

            if (!speechError.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = speechError,
                    fontSize = 11.sp,
                    color = ErrorRed
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Controls Row: Listen Slow | Record Mic | Loop Clip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onListenNativeSlow,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.height(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.VolumeUp,
                        contentDescription = "Listen slow",
                        tint = CatlanguBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("0.7x", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CatlanguBlueDark)
                }

                Button(
                    onClick = onToggleMic,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isListening) ErrorRed else CatlanguBlue
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("btn_shadowing_record_mic")
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                        contentDescription = "Record Shadowing",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isListening) "Stop" else "Record Voice",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                OutlinedButton(
                    onClick = onLoopSegment,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.height(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Loop,
                        contentDescription = "Loop",
                        tint = CatlanguBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Loop", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CatlanguBlueDark)
                }
            }
        }
    }
}

private fun safeEvalJs(webView: WebView?, script: String) {
    if (webView == null) return
    try {
        webView.evaluateJavascript(script, null)
    } catch (_: Throwable) {
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun YouTubeIFrameWebView(
    initialVideoId: String,
    onWebViewReady: (WebView) -> Unit
) {
    val htmlTemplate = remember(initialVideoId) {
        buildYouTubeEmbedHtml(initialVideoId)
    }

    var createdWebView by remember { mutableStateOf<WebView?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            try {
                createdWebView?.apply {
                    stopLoading()
                    loadUrl("about:blank")
                    destroy()
                }
            } catch (_: Throwable) {
            }
            createdWebView = null
        }
    }

    AndroidView(
        factory = { ctx ->
            try {
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = false
                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun onRenderProcessGone(
                            view: WebView?,
                            detail: RenderProcessGoneDetail?
                        ): Boolean {
                            createdWebView = null
                            return true
                        }
                    }
                    loadDataWithBaseURL(
                        "https://www.youtube-nocookie.com",
                        htmlTemplate,
                        "text/html",
                        "utf-8",
                        null
                    )
                    createdWebView = this
                    onWebViewReady(this)
                }
            } catch (_: Throwable) {
                TextView(ctx).apply {
                    text = "Video player unavailable on this device. Use Listen Native & Record below."
                    setTextColor(android.graphics.Color.WHITE)
                    setPadding(32, 32, 32, 32)
                }
            }
        },
        modifier = Modifier.fillMaxSize()
    )
}

private fun buildYouTubeEmbedHtml(videoId: String): String {
    return """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0">
            <style>
                html, body { margin: 0; padding: 0; width: 100%; height: 100%; background: #0f172a; overflow: hidden; }
                #player { width: 100%; height: 100%; }
            </style>
        </head>
        <body>
            <div id="player"></div>
            <script src="https://www.youtube.com/iframe_api"></script>
            <script>
                var player;
                var loopStart = 0;
                var loopEnd = 0;
                var loopEnabled = false;
                var pendingVideoId = '$videoId';

                function onYouTubeIframeAPIReady() {
                    player = new YT.Player('player', {
                        videoId: pendingVideoId,
                        playerVars: {
                            'playsinline': 1,
                            'rel': 0,
                            'modestbranding': 1,
                            'enablejsapi': 1
                        },
                        events: {
                            'onReady': function() {
                                setInterval(function() {
                                    if (loopEnabled && player && typeof player.getCurrentTime === 'function') {
                                        var t = player.getCurrentTime();
                                        if (loopEnd > loopStart && t >= loopEnd) {
                                            player.seekTo(loopStart, true);
                                        }
                                    }
                                }, 250);
                            }
                        }
                    });
                }

                window.playLoopSegment = function(startSec, endSec) {
                    loopStart = startSec;
                    loopEnd = endSec;
                    loopEnabled = true;
                    if (player && typeof player.seekTo === 'function') {
                        player.seekTo(startSec, true);
                        player.playVideo();
                    }
                };

                window.stopLoopSegment = function() {
                    loopEnabled = false;
                    if (player && typeof player.pauseVideo === 'function') {
                        player.pauseVideo();
                    }
                };

                window.loadNewVideo = function(newId) {
                    loopEnabled = false;
                    pendingVideoId = newId;
                    if (player && typeof player.cueVideoById === 'function') {
                        player.cueVideoById(newId);
                    }
                };
            </script>
        </body>
        </html>
    """.trimIndent()
}

@Composable
private fun CustomTranscriptDialog(
    initialLines: List<SubtitleLine>,
    isTranslating: Boolean,
    errorText: String?,
    onDismiss: () -> Unit,
    onApply: (String, Boolean) -> Unit
) {
    var transcriptText by remember {
        mutableStateOf(
            initialLines.joinToString("\n") { line ->
                "${YouTubeUrlParser.formatTimestamp(line.startSec)} | ${line.germanText}"
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Text(
                text = "Custom German Subtitles",
                fontWeight = FontWeight.Bold,
                color = SlateTextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Enter one German sentence per line (optional timestamp like 0:12 | Sentence).",
                    fontSize = 12.sp,
                    color = SlateTextSecondary
                )
                OutlinedTextField(
                    value = transcriptText,
                    onValueChange = { transcriptText = it },
                    minLines = 5,
                    maxLines = 8,
                    placeholder = { Text("0:05 | Guten Tag, wie geht es Ihnen?") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (!errorText.isNullOrBlank()) {
                    Text(text = errorText, fontSize = 12.sp, color = ErrorRed)
                }
                if (isTranslating) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = CatlanguBlue)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Translating to Arabic with Gemini AI...", fontSize = 12.sp, color = SlateTextSecondary)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onApply(transcriptText, true) },
                enabled = !isTranslating,
                colors = ButtonDefaults.buttonColors(containerColor = CatlanguBlue)
            ) {
                Text("AI Arabic + Apply", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = SlateTextSecondary)
                }
                TextButton(
                    onClick = { onApply(transcriptText, false) },
                    enabled = !isTranslating
                ) {
                    Text("German Only", color = CatlanguBlueDark)
                }
            }
        }
    )
}
