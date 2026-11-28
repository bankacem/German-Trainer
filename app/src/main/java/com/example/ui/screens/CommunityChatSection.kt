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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Spellcheck
import androidx.compose.material.icons.filled.Stop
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
import com.example.audio.GermanSpeechRecognizerHelper
import com.example.community.ChatThreadSummary
import com.example.community.ChatThreadType
import com.example.community.InlineDiffBuilder
import com.example.community.RoomMessage
import com.example.community.RoomParticipant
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

@Composable
fun CommunityChatSection(
    viewModel: MainViewModel,
    onSpeakText: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val threads by viewModel.chatThreads.collectAsStateWithLifecycle()
    val activeThreadId by viewModel.activeChatThreadId.collectAsStateWithLifecycle()
    val joinedRoomIds by viewModel.joinedSpeakingRoomIds.collectAsStateWithLifecycle()
    val isRoomMicLive by viewModel.isRoomMicLive.collectAsStateWithLifecycle()
    val isCheckingDraft by viewModel.isCheckingDraft.collectAsStateWithLifecycle()
    val draftCheckResult by viewModel.draftCheckResult.collectAsStateWithLifecycle()
    val draftCheckError by viewModel.draftCheckError.collectAsStateWithLifecycle()

    val activeThread = remember(threads, activeThreadId) {
        threads.firstOrNull { it.id == activeThreadId } ?: threads.first()
    }
    val isJoinedInActiveRoom = activeThread.id in joinedRoomIds

    var messageDraft by remember(activeThread.id) { mutableStateOf("") }
    var isDictating by remember { mutableStateOf(false) }
    var showMicDeniedModal by remember { mutableStateOf(false) }
    var pendingMicPurpose by remember { mutableStateOf("dictate") }

    val listState = rememberLazyListState()

    val speechHelper = remember {
        GermanSpeechRecognizerHelper(
            context = context,
            onListeningStateChange = { listening -> isDictating = listening },
            onResult = { transcript -> messageDraft = transcript },
            onError = { _ -> isDictating = false }
        )
    }

    DisposableEffect(speechHelper) {
        onDispose { speechHelper.stopAndDestroy() }
    }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (pendingMicPurpose == "room_live") {
                if (!isJoinedInActiveRoom) {
                    viewModel.toggleJoinSpeakingRoom(activeThread.id)
                }
                viewModel.setRoomMicLive(true)
            } else {
                speechHelper.startListening()
            }
        } else {
            showMicDeniedModal = true
        }
    }

    fun requestMicFor(purpose: String) {
        pendingMicPurpose = purpose
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            if (purpose == "room_live") {
                if (!isJoinedInActiveRoom) {
                    viewModel.toggleJoinSpeakingRoom(activeThread.id)
                }
                viewModel.setRoomMicLive(!isRoomMicLive)
            } else {
                if (isDictating) speechHelper.stopListening() else speechHelper.startListening()
            }
        } else {
            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(activeThread.messages.size, activeThread.id) {
        if (activeThread.messages.isNotEmpty()) {
            listState.animateScrollToItem(activeThread.messages.lastIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // Horizontal Selector: Speaking Rooms (up to 8 learners) & Practice Partners
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            threads.forEach { thread ->
                val isSelected = thread.id == activeThread.id
                Surface(
                    color = if (isSelected) CatlanguBlue else Color(0xFFF8FAFC),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .border(
                            1.dp,
                            if (isSelected) CatlanguBlue else SlateBorder,
                            RoundedCornerShape(14.dp)
                        )
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { viewModel.selectChatThread(thread.id) }
                        .testTag("chat_thread_${thread.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(text = thread.avatarEmoji, fontSize = 15.sp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = thread.title,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else SlateTextPrimary
                            )
                            Text(
                                text = if (thread.type == ChatThreadType.SPEAKING_ROOM) {
                                    "${thread.participants.size}/${thread.maxSeats} learners"
                                } else {
                                    thread.levelBadge
                                },
                                fontSize = 10.sp,
                                color = if (isSelected) Color.White.copy(alpha = 0.85f) else SlateTextSecondary
                            )
                        }
                    }
                }
            }
        }

        // Active Thread Header + 8-Learner Speaking Room Grid (for Speaking Rooms)
        if (activeThread.type == ChatThreadType.SPEAKING_ROOM) {
            SpeakingRoomSeatsCard(
                thread = activeThread,
                isJoined = isJoinedInActiveRoom,
                isMicLive = isRoomMicLive,
                onToggleJoin = { viewModel.toggleJoinSpeakingRoom(activeThread.id) },
                onToggleMicLive = { requestMicFor("room_live") }
            )
        } else {
            Surface(
                color = Color(0xFFF8FAFC),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SlateBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "${activeThread.avatarEmoji} ${activeThread.title}",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = SlateTextPrimary
                        )
                        Text(
                            text = "${activeThread.subtitle} • ${activeThread.topicArabic}",
                            fontSize = 11.sp,
                            color = SlateTextSecondary
                        )
                    }
                }
            }
        }

        // Messages Feed
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            items(activeThread.messages, key = { it.id }) { msg ->
                RoomChatBubble(
                    message = msg,
                    onSpeakText = { onSpeakText(msg.germanText) }
                )
            }
        }

        // Pre-Send AI Grammar Check Feedback Card ("Check my German before sending")
        AnimatedVisibility(visible = isCheckingDraft || draftCheckResult != null || !draftCheckError.isNullOrBlank()) {
            Surface(
                color = when {
                    !draftCheckError.isNullOrBlank() -> ErrorRedBg
                    draftCheckResult?.isCorrect == true -> SuccessGreenBg
                    else -> Color(0xFFEFF6FF)
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .border(
                        1.dp,
                        when {
                            !draftCheckError.isNullOrBlank() -> Color(0xFFFCA5A5)
                            draftCheckResult?.isCorrect == true -> Color(0xFFBBF7D0)
                            else -> Color(0xFFBFDBFE)
                        },
                        RoundedCornerShape(14.dp)
                    )
                    .testTag("card_ai_draft_check")
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    when {
                        isCheckingDraft -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = CatlanguBlue
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Checking your German with Gemini AI...",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CatlanguBlueDark
                                )
                            }
                        }
                        !draftCheckError.isNullOrBlank() -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = draftCheckError!!,
                                    fontSize = 12.sp,
                                    color = ErrorRed,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { viewModel.clearDraftCheckResult() },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Close", tint = ErrorRed, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        draftCheckResult != null -> {
                            val check = draftCheckResult!!
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (check.isCorrect) Icons.Default.CheckCircle else Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = if (check.isCorrect) SuccessGreen else CatlanguBlueDark,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (check.isCorrect) "Perfekt! Ready to send" else "AI Suggested Polish",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (check.isCorrect) SuccessGreen else CatlanguBlueDark
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.clearDraftCheckResult() },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = SlateTextSecondary, modifier = Modifier.size(16.dp))
                                }
                            }
                            if (!check.isCorrect) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = InlineDiffBuilder.buildAnnotatedDiff(
                                        check.originalGerman,
                                        check.correctedGerman
                                    ),
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp
                                )
                            }
                            if (check.arabicExplanation.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = check.arabicExplanation,
                                    fontSize = 12.sp,
                                    color = SlateTextSecondary,
                                    lineHeight = 17.sp
                                )
                            }
                            if (!check.isCorrect) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Button(
                                    onClick = {
                                        messageDraft = check.correctedGerman
                                        viewModel.clearDraftCheckResult()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = CatlanguBlue),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .height(34.dp)
                                        .testTag("btn_apply_draft_correction")
                                ) {
                                    Text("Apply Correction", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Message Composer Bar with Built-in "Check my German before sending" AI Helper
        Surface(
            color = Color.White,
            shadowElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, SlateBorder)
        ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xFFF8FAFC))
                            .border(1.dp, SlateBorder, RoundedCornerShape(22.dp))
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (messageDraft.isEmpty()) {
                            Text(
                                text = if (isDictating) "Listening (de-DE)..." else "Write in German...",
                                color = if (isDictating) CatlanguBlue else SlateTextMuted,
                                fontSize = 13.sp
                            )
                        }
                        BasicTextField(
                            value = messageDraft,
                            onValueChange = {
                                messageDraft = it
                                if (draftCheckResult != null) viewModel.clearDraftCheckResult()
                            },
                            singleLine = false,
                            maxLines = 3,
                            textStyle = TextStyle(color = SlateTextPrimary, fontSize = 13.sp),
                            cursorBrush = SolidColor(CatlanguBlue),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (messageDraft.isNotBlank()) {
                                        viewModel.sendRoomMessage(activeThread.id, messageDraft)
                                        messageDraft = ""
                                    }
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_chat_room_message")
                        )
                    }

                    // Built-in "Check my German before sending" AI Helper Button
                    Surface(
                        color = if (messageDraft.isNotBlank()) CatlanguBlueLight else Color(0xFFF1F5F9),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(44.dp)
                            .border(
                                1.dp,
                                if (messageDraft.isNotBlank()) Color(0xFFBFDBFE) else SlateBorder,
                                RoundedCornerShape(14.dp)
                            )
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = messageDraft.isNotBlank() && !isCheckingDraft) {
                                viewModel.checkGermanDraftBeforeSending(messageDraft)
                            }
                            .testTag("btn_check_german_before_sending")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Spellcheck,
                                contentDescription = "Check my German before sending",
                                tint = if (messageDraft.isNotBlank()) CatlanguBlueDark else SlateTextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Check",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (messageDraft.isNotBlank()) CatlanguBlueDark else SlateTextMuted
                            )
                        }
                    }

                    // Voice Dictation Button
                    Surface(
                        color = if (isDictating) ErrorRed else Color(0xFFF1F5F9),
                        shape = CircleShape,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable { requestMicFor("dictate") }
                            .testTag("btn_chat_voice_dictate")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isDictating) Icons.Default.Stop else Icons.Default.Mic,
                                contentDescription = "Voice Input",
                                tint = if (isDictating) Color.White else CatlanguBlueDark,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Send Button
                    Surface(
                        color = if (messageDraft.isNotBlank()) CatlanguBlue else Color(0xFFCBD5E1),
                        shape = CircleShape,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable(enabled = messageDraft.isNotBlank()) {
                                viewModel.sendRoomMessage(activeThread.id, messageDraft)
                                messageDraft = ""
                            }
                            .testTag("btn_chat_send")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send Message",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showMicDeniedModal) {
        MicrophonePermissionDeniedDialog(
            onRetryRequest = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) },
            onDismiss = { showMicDeniedModal = false }
        )
    }
}

@Composable
private fun SpeakingRoomSeatsCard(
    thread: ChatThreadSummary,
    isJoined: Boolean,
    isMicLive: Boolean,
    onToggleJoin: () -> Unit,
    onToggleMicLive: () -> Unit
) {
    Surface(
        color = Color(0xFFF8FAFC),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, SlateBorder)
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Default.Groups,
                        contentDescription = null,
                        tint = CatlanguBlue,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = "${thread.title} (${thread.participants.size}/${thread.maxSeats})",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = SlateTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = thread.topicArabic,
                            fontSize = 11.sp,
                            color = SlateTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        color = if (isJoined) ErrorRedBg else CatlanguBlue,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onToggleJoin)
                            .testTag("btn_join_leave_room")
                    ) {
                        Text(
                            text = if (isJoined) "Leave Seat" else "Join Seat",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isJoined) ErrorRed else Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }

                    if (isJoined) {
                        Surface(
                            color = if (isMicLive) SuccessGreen else Color.White,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .border(
                                    1.dp,
                                    if (isMicLive) SuccessGreen else SlateBorder,
                                    RoundedCornerShape(10.dp)
                                )
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onToggleMicLive)
                                .testTag("btn_room_mic_live")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = if (isMicLive) Icons.Default.Mic else Icons.Default.MicOff,
                                    contentDescription = "Room Mic",
                                    tint = if (isMicLive) Color.White else SlateTextSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = if (isMicLive) "Live" else "Muted",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isMicLive) Color.White else SlateTextSecondary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 8-Seat Speaking Room Strip (4x2 seats)
            val seats: List<RoomParticipant?> = List(thread.maxSeats) { idx ->
                thread.participants.getOrNull(idx)
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                seats.chunked(4).forEach { rowSeats ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rowSeats.forEach { participant ->
                            if (participant != null) {
                                Surface(
                                    color = Color.White,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .border(
                                            width = if (participant.isSpeaking) 1.5.dp else 1.dp,
                                            color = if (participant.isSpeaking) SuccessGreen else SlateBorder,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(text = participant.flag, fontSize = 13.sp)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = participant.name,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = SlateTextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (participant.isSpeaking) "Speaking" else participant.level,
                                                fontSize = 9.sp,
                                                color = if (participant.isSpeaking) SuccessGreen else SlateTextMuted,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            } else {
                                Surface(
                                    color = Color(0xFFF1F5F9),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(enabled = !isJoined, onClick = onToggleJoin)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = "+ Seat",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = SlateTextMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoomChatBubble(
    message: RoomMessage,
    onSpeakText: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (message.isMe) Alignment.End else Alignment.Start
    ) {
        Surface(
            color = if (message.isMe) CatlanguBlue else Color(0xFFF8FAFC),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .widthIn(max = 310.dp)
                .border(
                    1.dp,
                    if (message.isMe) CatlanguBlue else SlateBorder,
                    RoundedCornerShape(16.dp)
                )
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onSpeakText)
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${message.senderFlag} ${message.senderName} • ${message.timestamp}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (message.isMe) Color.White.copy(alpha = 0.85f) else CatlanguBlueDark
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Default.VolumeUp,
                        contentDescription = "Listen",
                        tint = if (message.isMe) Color.White else CatlanguBlue,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = message.germanText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (message.isMe) Color.White else SlateTextPrimary,
                    lineHeight = 20.sp
                )
                if (message.arabicNote.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = message.arabicNote,
                        fontSize = 12.sp,
                        color = if (message.isMe) Color.White.copy(alpha = 0.88f) else SlateTextSecondary
                    )
                }
            }
        }
    }
}
