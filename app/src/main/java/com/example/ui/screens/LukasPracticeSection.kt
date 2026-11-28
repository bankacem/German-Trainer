package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TheaterComedy
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.GermanScenario
import com.example.ai.LukasChatMessage
import com.example.ai.LukasUiState
import com.example.audio.GermanSpeechRecognizerHelper
import com.example.ui.MainViewModel
import com.example.ui.components.GermanUmlautHelperBar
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
import com.example.ui.theme.WarningOrange
import com.example.ui.theme.WarningOrangeBg

@Composable
fun LukasPracticeSection(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val messages by viewModel.lukasMessages.collectAsStateWithLifecycle()
    val uiState by viewModel.lukasUiState.collectAsStateWithLifecycle()
    val activeScenario by viewModel.activeScenario.collectAsStateWithLifecycle()
    val selectedLevel by viewModel.selectedCefrLevel.collectAsStateWithLifecycle()
    val autoSpeak by viewModel.autoSpeakLukas.collectAsStateWithLifecycle()
    val lukasRemainingToday by viewModel.lukasRemainingToday.collectAsStateWithLifecycle()

    var inputText by remember { mutableStateOf("") }
    var showScenariosGrid by remember { mutableStateOf(true) }
    var showArabicTranslations by remember { mutableStateOf(true) }
    var showUmlautBar by remember { mutableStateOf(false) }

    var isListening by remember { mutableStateOf(false) }
    var voiceError by remember { mutableStateOf<String?>(null) }
    var showMicDeniedModal by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()

    val speechHelper = remember {
        GermanSpeechRecognizerHelper(
            context = context,
            onListeningStateChange = { listening -> isListening = listening },
            onResult = { transcript ->
                voiceError = null
                inputText = transcript
            },
            onError = { err -> voiceError = err }
        )
    }

    DisposableEffect(speechHelper) {
        onDispose { speechHelper.stopAndDestroy() }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            voiceError = null
            speechHelper.startListening()
        } else {
            showMicDeniedModal = true
        }
    }

    LaunchedEffect(messages.size, uiState) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // Section A Top Bar: Lukas AI Status + Scenarios Toggle + Voice/Arabic Controls
        Surface(
            color = Color(0xFFF8FAFC),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, SlateBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(CatlanguBlue),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Lukas AI",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Lukas • AI Partner",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = SlateTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                color = CatlanguBlueLight,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = selectedLevel.code,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CatlanguBlueDark,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(5.dp))
                            Surface(
                                color = if (lukasRemainingToday > 5) Color(0xFFDCFCE7) else WarningOrangeBg,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.testTag("badge_lukas_daily_quota")
                            ) {
                                Text(
                                    text = "$lukasRemainingToday/${MainViewModel.LUKAS_DAILY_FREE_QUOTA} مجاني",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (lukasRemainingToday > 5) SuccessGreen else WarningOrange,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = activeScenario?.let { "${it.emoji} ${it.titleGerman}" }
                                ?: "Free Conversation • 24/7 German",
                            fontSize = 11.sp,
                            color = SlateTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Toggle Scenarios Grid visibility
                    Surface(
                        color = if (showScenariosGrid) CatlanguBlue else Color.White,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .border(1.dp, if (showScenariosGrid) CatlanguBlue else SlateBorder, RoundedCornerShape(10.dp))
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showScenariosGrid = !showScenariosGrid }
                            .testTag("btn_toggle_scenarios")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.TheaterComedy,
                                contentDescription = "Scenarios",
                                tint = if (showScenariosGrid) Color.White else CatlanguBlue,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Scenarios",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (showScenariosGrid) Color.White else CatlanguBlue
                            )
                        }
                    }

                    IconButton(
                        onClick = { showArabicTranslations = !showArabicTranslations },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("btn_lukas_toggle_arabic")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Translate,
                            contentDescription = "Toggle Arabic translations",
                            tint = if (showArabicTranslations) CatlanguBlue else SlateTextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    IconButton(
                        onClick = { viewModel.toggleAutoSpeakLukas() },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("btn_lukas_autospeak")
                    ) {
                        Icon(
                            imageVector = if (autoSpeak) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                            contentDescription = "Auto-speak Lukas replies",
                            tint = if (autoSpeak) CatlanguBlue else SlateTextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            viewModel.resetLukasToFreeChat()
                            showScenariosGrid = true
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("btn_lukas_reset")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Reset Conversation",
                            tint = SlateTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Scrollable Chat + Collapsible Real-Life Scenarios Grid
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (showScenariosGrid) {
                item(key = "scenarios_section") {
                    RealLifeScenariosGridCard(
                        activeScenario = activeScenario,
                        onSelectScenario = { scenario ->
                            showScenariosGrid = false
                            viewModel.startLukasScenario(scenario)
                        },
                        onSelectFreeTalk = {
                            showScenariosGrid = false
                            viewModel.resetLukasToFreeChat()
                        }
                    )
                }
            }

            items(messages, key = { it.id }) { msg ->
                LukasChatBubbleItem(
                    message = msg,
                    showArabic = showArabicTranslations,
                    onSpeak = { viewModel.speakSlow(msg.germanText, rate = 0.92f) }
                )
            }

            if (uiState is LukasUiState.Loading) {
                item(key = "lukas_loading") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        Surface(
                            color = Color(0xFFF8FAFC),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.border(1.dp, SlateBorder, RoundedCornerShape(16.dp))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = CatlanguBlue
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Lukas is replying in German...",
                                    fontSize = 13.sp,
                                    color = SlateTextSecondary
                                )
                            }
                        }
                    }
                }
            }

            if (uiState is LukasUiState.Error) {
                val errorState = uiState as LukasUiState.Error
                item(key = "lukas_error") {
                    Surface(
                        color = ErrorRedBg,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFFFCA5A5), RoundedCornerShape(14.dp))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Could not reach Lukas AI",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = ErrorRed
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = errorState.message,
                                fontSize = 12.sp,
                                color = SlateTextPrimary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = { viewModel.retryLastLukasTurn() },
                                colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("btn_lukas_retry")
                            ) {
                                Text("Retry", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Quick Reply Starter Chips when in an active Scenario
        val scenarioForChips = activeScenario
        if (scenarioForChips != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                scenarioForChips.quickReplies.forEachIndexed { idx, chipText ->
                    Surface(
                        color = CatlanguBlueLight,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .border(1.dp, Color(0xFFBFDBFE), RoundedCornerShape(20.dp))
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { viewModel.sendLukasMessage(chipText) }
                            .testTag("chip_scenario_quick_$idx")
                    ) {
                        Text(
                            text = chipText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = CatlanguBlueDark,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = !voiceError.isNullOrBlank()) {
            Text(
                text = voiceError.orEmpty(),
                fontSize = 12.sp,
                color = ErrorRed,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        AnimatedVisibility(visible = showUmlautBar) {
            GermanUmlautHelperBar(
                onInsertChar = { ch -> inputText += ch },
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }

        // Bottom Composer: Umlauts + Text Input + de-DE Voice Mic + Send
        Surface(
            color = Color.White,
            shadowElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, SlateBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = if (showUmlautBar) CatlanguBlueLight else Color(0xFFF1F5F9),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showUmlautBar = !showUmlautBar }
                        .testTag("btn_lukas_umlaut_toggle")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "äöü",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (showUmlautBar) CatlanguBlueDark else SlateTextSecondary
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFFF8FAFC))
                        .border(1.dp, SlateBorder, RoundedCornerShape(22.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (inputText.isEmpty()) {
                        Text(
                            text = if (isListening) "Listening (de-DE)..." else "Reply in German...",
                            color = if (isListening) CatlanguBlue else SlateTextMuted,
                            fontSize = 14.sp
                        )
                    }
                    BasicTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        singleLine = false,
                        maxLines = 3,
                        textStyle = TextStyle(
                            color = SlateTextPrimary,
                            fontSize = 14.sp
                        ),
                        cursorBrush = SolidColor(CatlanguBlue),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (inputText.isNotBlank()) {
                                    viewModel.sendLukasMessage(inputText)
                                    inputText = ""
                                }
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_lukas_message")
                    )
                }

                // Voice Input (de-DE)
                Surface(
                    color = if (isListening) ErrorRed else CatlanguBlueLight,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable {
                            if (isListening) {
                                speechHelper.stopListening()
                            } else {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    voiceError = null
                                    speechHelper.startListening()
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        }
                        .testTag("btn_lukas_voice_input")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                            contentDescription = if (isListening) "Stop listening" else "Speak German to Lukas",
                            tint = if (isListening) Color.White else CatlanguBlueDark,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Send Button
                Surface(
                    color = if (inputText.isNotBlank() && uiState !is LukasUiState.Loading) {
                        CatlanguBlue
                    } else {
                        Color(0xFFCBD5E1)
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(enabled = inputText.isNotBlank() && uiState !is LukasUiState.Loading) {
                            viewModel.sendLukasMessage(inputText)
                            inputText = ""
                        }
                        .testTag("btn_lukas_send")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send to Lukas",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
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
}

@Composable
private fun RealLifeScenariosGridCard(
    activeScenario: GermanScenario?,
    onSelectScenario: (GermanScenario) -> Unit,
    onSelectFreeTalk: () -> Unit
) {
    Surface(
        color = Color(0xFFF8FAFC),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, SlateBorder, RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Real-Life German Scenarios",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = SlateTextPrimary
                    )
                    Text(
                        text = "Tap any situation to start roleplaying with Lukas",
                        fontSize = 12.sp,
                        color = SlateTextSecondary
                    )
                }
                if (activeScenario != null) {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .border(1.dp, CatlanguBlue, RoundedCornerShape(10.dp))
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectFreeTalk() }
                    ) {
                        Text(
                            text = "Free Chat",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = CatlanguBlue,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val scenarios = GermanScenario.values().toList()
            val rows = scenarios.chunked(2)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { scenario ->
                            val isSelected = activeScenario == scenario
                            Surface(
                                color = if (isSelected) CatlanguBlueLight else Color.White,
                                shape = RoundedCornerShape(14.dp),
                                shadowElevation = if (isSelected) 2.dp else 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .border(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) CatlanguBlue else SlateBorder,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSelectScenario(scenario) }
                                    .testTag("card_scenario_${scenario.id}")
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(text = scenario.emoji, fontSize = 20.sp)
                                        Surface(
                                            color = CatlanguBlueLight,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = scenario.cefrBadge,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = CatlanguBlueDark,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = scenario.titleGerman,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SlateTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${scenario.titleEnglish} • ${scenario.titleArabic}",
                                        fontSize = 11.sp,
                                        color = SlateTextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        lineHeight = 14.sp
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LukasChatBubbleItem(
    message: LukasChatMessage,
    showArabic: Boolean,
    onSpeak: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (message.isUser) Alignment.End else Alignment.Start
    ) {
        if (message.isUser) {
            Surface(
                color = CatlanguBlue,
                shape = RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp),
                modifier = Modifier.widthIn(max = 300.dp)
            ) {
                Text(
                    text = message.germanText,
                    fontSize = 14.sp,
                    color = Color.White,
                    lineHeight = 20.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }

            // Subtle Grammar Correction & Arabic Tip Box whenever the user made a mistake
            if (message.hasGrammarMistake) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = WarningOrangeBg,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .widthIn(max = 320.dp)
                        .border(1.dp, Color(0xFFFCD34D), RoundedCornerShape(14.dp))
                        .testTag("box_grammar_correction")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Lightbulb,
                                contentDescription = "Grammar Tip",
                                tint = WarningOrange,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Grammar Correction & Arabic Tip",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF92400E)
                            )
                        }
                        if (message.correctedGerman.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = SuccessGreen,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = message.correctedGerman,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SlateTextPrimary
                                )
                            }
                        }
                        if (message.arabicTip.isNotBlank()) {
                            Text(
                                text = message.arabicTip,
                                fontSize = 12.sp,
                                color = Color(0xFF78350F),
                                lineHeight = 17.sp
                            )
                        }
                    }
                }
            }
        } else {
            Surface(
                color = Color(0xFFF8FAFC),
                shape = RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp),
                modifier = Modifier
                    .widthIn(max = 310.dp)
                    .border(1.dp, SlateBorder, RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp))
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = message.germanText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SlateTextPrimary,
                            lineHeight = 20.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            color = CatlanguBlueLight,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable { onSpeak() }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.VolumeUp,
                                    contentDescription = "Listen to Lukas",
                                    tint = CatlanguBlueDark,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                    AnimatedVisibility(visible = showArabic && message.arabicTranslation.isNotBlank()) {
                        Column {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = message.arabicTranslation,
                                fontSize = 12.sp,
                                color = SlateTextSecondary,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
