package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.GermanSpeechRecognizerHelper
import com.example.community.CommunityComment
import com.example.community.CommunityPost
import com.example.community.InlineDiffBuilder
import com.example.community.SentenceCorrection
import com.example.ui.MainViewModel
import com.example.ui.components.GermanUmlautHelperBar
import com.example.ui.components.MicrophonePermissionDeniedDialog
import com.example.ui.theme.CatlanguBlue
import com.example.ui.theme.CatlanguBlueDark
import com.example.ui.theme.CatlanguBlueLight
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateTextMuted
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.SlateTextSecondary
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenBg

private sealed interface CorrectionTarget {
    data class PostTarget(val post: CommunityPost) : CorrectionTarget
    data class CommentTarget(val postId: String, val comment: CommunityComment) : CorrectionTarget
}

@Composable
fun CommunityFeedSection(
    viewModel: MainViewModel,
    onSpeakText: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val posts by viewModel.communityPosts.collectAsStateWithLifecycle()

    var showComposer by remember { mutableStateOf(false) }
    var isVoicePostMode by remember { mutableStateOf(false) }
    var draftGerman by remember { mutableStateOf("") }
    var draftArabic by remember { mutableStateOf("") }
    var recordedSeconds by remember { mutableIntStateOf(0) }
    var isRecording by remember { mutableStateOf(false) }
    var showMicDeniedModal by remember { mutableStateOf(false) }
    var activeCorrectionTarget by remember { mutableStateOf<CorrectionTarget?>(null) }

    val speechHelper = remember {
        GermanSpeechRecognizerHelper(
            context = context,
            onListeningStateChange = { listening ->
                isRecording = listening
                if (!listening && draftGerman.isNotBlank() && recordedSeconds == 0) {
                    recordedSeconds = (draftGerman.split(Regex("\\s+")).size).coerceIn(3, 18)
                }
            },
            onResult = { transcript ->
                draftGerman = transcript
                isVoicePostMode = true
                recordedSeconds = (transcript.split(Regex("\\s+")).size).coerceIn(4, 20)
            },
            onError = { _ -> isRecording = false }
        )
    }

    DisposableEffect(speechHelper) {
        onDispose { speechHelper.stopAndDestroy() }
    }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            isVoicePostMode = true
            speechHelper.startListening()
        } else {
            showMicDeniedModal = true
        }
    }

    fun requestOrStartVoiceRecording() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            isVoicePostMode = true
            speechHelper.startListening()
        } else {
            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // Community Composer Trigger Card
        Surface(
            color = Color(0xFFF8FAFC),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .border(1.dp, SlateBorder, RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "German Learners Community",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = SlateTextPrimary
                        )
                        Text(
                            text = "Write a German post or voice note for feedback",
                            fontSize = 11.sp,
                            color = SlateTextSecondary
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            color = CatlanguBlueLight,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    showComposer = true
                                    if (isRecording) speechHelper.stopListening()
                                    else requestOrStartVoiceRecording()
                                }
                                .testTag("btn_feed_voice_post")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp)
                            ) {
                                Icon(
                                    imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                                    contentDescription = "Voice note",
                                    tint = if (isRecording) ErrorRed else CatlanguBlueDark,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isRecording) "Stop" else "Voice",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isRecording) ErrorRed else CatlanguBlueDark
                                )
                            }
                        }

                        Surface(
                            color = CatlanguBlue,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showComposer = !showComposer }
                                .testTag("btn_feed_new_post")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "New Post",
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (showComposer) "Close" else "New Post",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = showComposer) {
                    Column(
                        modifier = Modifier.padding(top = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                color = if (!isVoicePostMode) CatlanguBlue else Color.White,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .border(1.dp, if (!isVoicePostMode) CatlanguBlue else SlateBorder, RoundedCornerShape(10.dp))
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { isVoicePostMode = false }
                            ) {
                                Text(
                                    text = "Text Post",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (!isVoicePostMode) Color.White else SlateTextSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                            Surface(
                                color = if (isVoicePostMode) CatlanguBlue else Color.White,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .border(1.dp, if (isVoicePostMode) CatlanguBlue else SlateBorder, RoundedCornerShape(10.dp))
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        isVoicePostMode = true
                                        if (recordedSeconds == 0) recordedSeconds = 6
                                    }
                            ) {
                                Text(
                                    text = "Voice Note (${if (recordedSeconds > 0) "${recordedSeconds}s" else "0:06"})",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isVoicePostMode) Color.White else SlateTextSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        GermanUmlautHelperBar(
                            onInsertChar = { ch -> draftGerman += ch }
                        )

                        OutlinedTextField(
                            value = draftGerman,
                            onValueChange = { draftGerman = it },
                            placeholder = {
                                Text(
                                    if (isRecording) "Listening (de-DE)..." else "Write a German sentence (e.g., Ich lerne heute Deutsch)...",
                                    fontSize = 13.sp
                                )
                            },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White,
                                focusedBorderColor = CatlanguBlue,
                                unfocusedBorderColor = SlateBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_feed_post_german")
                        )

                        OutlinedTextField(
                            value = draftArabic,
                            onValueChange = { draftArabic = it },
                            placeholder = { Text("Arabic meaning (optional)...", fontSize = 12.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White,
                                focusedBorderColor = CatlanguBlue,
                                unfocusedBorderColor = SlateBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = {
                                if (draftGerman.isNotBlank()) {
                                    viewModel.createCommunityPost(
                                        germanText = draftGerman,
                                        arabicTranslation = draftArabic,
                                        isVoiceNote = isVoicePostMode,
                                        voiceDurationSec = recordedSeconds.coerceAtLeast(5)
                                    )
                                    draftGerman = ""
                                    draftArabic = ""
                                    recordedSeconds = 0
                                    isVoicePostMode = false
                                    showComposer = false
                                }
                            },
                            enabled = draftGerman.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = CatlanguBlue),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("btn_publish_feed_post")
                        ) {
                            Text("Publish to Community", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }

        // Community Posts List
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(posts, key = { it.id }) { post ->
                CommunityPostCard(
                    post = post,
                    onSpeakText = onSpeakText,
                    onToggleHelpful = { viewModel.togglePostHelpful(post.id) },
                    onOpenPostCorrection = { activeCorrectionTarget = CorrectionTarget.PostTarget(post) },
                    onAddComment = { text -> viewModel.addPostComment(post.id, text) },
                    onOpenCommentCorrection = { comment ->
                        activeCorrectionTarget = CorrectionTarget.CommentTarget(post.id, comment)
                    }
                )
            }
        }
    }

    // Inline Correction Dialog (suggest red strikethrough -> green correction)
    activeCorrectionTarget?.let { target ->
        val original = when (target) {
            is CorrectionTarget.PostTarget -> target.post.germanText
            is CorrectionTarget.CommentTarget -> target.comment.germanText
        }
        SuggestSentenceCorrectionDialog(
            originalSentence = original,
            onDismiss = { activeCorrectionTarget = null },
            onSubmit = { suggested, note ->
                when (target) {
                    is CorrectionTarget.PostTarget ->
                        viewModel.addPostCorrection(target.post.id, suggested, note)
                    is CorrectionTarget.CommentTarget ->
                        viewModel.addCommentCorrection(target.postId, target.comment.id, suggested, note)
                }
                activeCorrectionTarget = null
            }
        )
    }

    if (showMicDeniedModal) {
        MicrophonePermissionDeniedDialog(
            onRetryRequest = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) },
            onDismiss = { showMicDeniedModal = false }
        )
    }
}

@Composable
private fun CommunityPostCard(
    post: CommunityPost,
    onSpeakText: (String) -> Unit,
    onToggleHelpful: () -> Unit,
    onOpenPostCorrection: () -> Unit,
    onAddComment: (String) -> Unit,
    onOpenCommentCorrection: (CommunityComment) -> Unit
) {
    var showComments by remember { mutableStateOf(post.comments.isNotEmpty() || post.corrections.isNotEmpty()) }
    var commentDraft by remember { mutableStateOf("") }

    Surface(
        color = Color.White,
        shape = RoundedCornerShape(18.dp),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, SlateBorder, RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Author Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(CatlanguBlueLight),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = post.authorName.take(1).uppercase(),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = CatlanguBlueDark
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = post.authorName,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = SlateTextPrimary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                color = CatlanguBlueLight,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = post.cefrLevel,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CatlanguBlueDark,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "${post.authorLocation} • ${post.timeAgo}",
                            fontSize = 11.sp,
                            color = SlateTextSecondary
                        )
                    }
                }

                Surface(
                    color = CatlanguBlueLight,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable { onSpeakText(post.germanText) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.VolumeUp,
                            contentDescription = "Listen to post",
                            tint = CatlanguBlueDark,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Voice Note Player Pill if applicable
            if (post.isVoiceNote) {
                Surface(
                    color = CatlanguBlueLight,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFFBFDBFE), RoundedCornerShape(12.dp))
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSpeakText(post.germanText) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(CatlanguBlue),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Play voice note",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = null,
                            tint = CatlanguBlueDark,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "German Voice Note • 0:${"%02d".format(post.voiceDurationSec)}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = CatlanguBlueDark
                        )
                    }
                }
            }

            // German Post Text + Arabic Translation
            Text(
                text = post.germanText,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = SlateTextPrimary,
                lineHeight = 22.sp
            )

            if (post.arabicTranslation.isNotBlank()) {
                Text(
                    text = post.arabicTranslation,
                    fontSize = 13.sp,
                    color = SlateTextSecondary,
                    lineHeight = 19.sp
                )
            }

            // Existing Inline Corrections (red strikethrough vs green corrected)
            post.corrections.forEach { correction ->
                InlineCorrectionCard(correction = correction)
            }

            HorizontalDivider(color = Color(0xFFF1F5F9))

            // Action Strip: Helpful | Correct Sentence | Comments
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onToggleHelpful)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ThumbUp,
                        contentDescription = "Helpful",
                        tint = if (post.isHelpfulByMe) CatlanguBlue else SlateTextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "${post.helpfulCount}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (post.isHelpfulByMe) CatlanguBlueDark else SlateTextSecondary
                    )
                }

                Surface(
                    color = SuccessGreenBg,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenPostCorrection)
                        .testTag("btn_correct_post_${post.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Correct Sentence",
                            tint = SuccessGreen,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Correct Sentence",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = SuccessGreen
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showComments = !showComments }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Comment,
                        contentDescription = "Comments",
                        tint = SlateTextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "${post.comments.size}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = SlateTextSecondary
                    )
                }
            }

            // Comments & Comment-level Corrections
            AnimatedVisibility(visible = showComments) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    post.comments.forEach { comment ->
                        Surface(
                            color = Color(0xFFF8FAFC),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${comment.authorName} • ${comment.authorLocation}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = CatlanguBlueDark
                                    )
                                    Text(
                                        text = "Correct Sentence",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SuccessGreen,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { onOpenCommentCorrection(comment) }
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                            .testTag("btn_correct_comment_${comment.id}")
                                    )
                                }
                                Text(
                                    text = comment.germanText,
                                    fontSize = 13.sp,
                                    color = SlateTextPrimary
                                )
                                comment.corrections.forEach { cCorr ->
                                    InlineCorrectionCard(correction = cCorr)
                                }
                            }
                        }
                    }

                    // Add comment bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = commentDraft,
                            onValueChange = { commentDraft = it },
                            placeholder = { Text("Reply in German...", fontSize = 12.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color(0xFFF8FAFC),
                                unfocusedContainerColor = Color(0xFFF8FAFC),
                                focusedBorderColor = CatlanguBlue,
                                unfocusedBorderColor = SlateBorder
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            color = if (commentDraft.isNotBlank()) CatlanguBlue else Color(0xFFCBD5E1),
                            shape = CircleShape,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .clickable(enabled = commentDraft.isNotBlank()) {
                                    onAddComment(commentDraft)
                                    commentDraft = ""
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Send Comment",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InlineCorrectionCard(
    correction: SentenceCorrection,
    modifier: Modifier = Modifier
) {
    val diffText = remember(correction.originalSentence, correction.suggestedSentence) {
        InlineDiffBuilder.buildAnnotatedDiff(
            original = correction.originalSentence,
            corrected = correction.suggestedSentence
        )
    }

    Surface(
        color = Color(0xFFF0FDF4),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFFBBF7D0), RoundedCornerShape(12.dp))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "${correction.reviewerFlag} ${correction.reviewerName} suggested a correction • ${correction.timeAgo}",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = SuccessGreen
            )
            Text(
                text = diffText,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
            if (correction.note.isNotBlank()) {
                Text(
                    text = correction.note,
                    fontSize = 12.sp,
                    color = SlateTextSecondary
                )
            }
        }
    }
}

@Composable
private fun SuggestSentenceCorrectionDialog(
    originalSentence: String,
    onDismiss: () -> Unit,
    onSubmit: (String, String) -> Unit
) {
    var correctedDraft by remember(originalSentence) { mutableStateOf(originalSentence) }
    var noteDraft by remember { mutableStateOf("") }

    val previewDiff = remember(originalSentence, correctedDraft) {
        InlineDiffBuilder.buildAnnotatedDiff(originalSentence, correctedDraft)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Text(
                text = "Suggest Grammar Correction",
                fontWeight = FontWeight.Bold,
                color = SlateTextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Edit the sentence below. Errors appear struck-through in red, corrections in green.",
                    fontSize = 12.sp,
                    color = SlateTextSecondary
                )
                Surface(
                    color = Color(0xFFF8FAFC),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, SlateBorder, RoundedCornerShape(10.dp))
                ) {
                    Text(
                        text = previewDiff,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                GermanUmlautHelperBar(onInsertChar = { ch -> correctedDraft += ch })
                OutlinedTextField(
                    value = correctedDraft,
                    onValueChange = { correctedDraft = it },
                    label = { Text("Corrected German Sentence") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_correction_sentence")
                )
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it },
                    label = { Text("Tip or explanation (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(correctedDraft, noteDraft) },
                enabled = correctedDraft.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                modifier = Modifier.testTag("btn_submit_correction")
            ) {
                Text("Post Correction", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SlateTextSecondary)
            }
        }
    )
}
