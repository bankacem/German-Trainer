package com.example.ui.screens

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CurriculumUnit
import com.example.ui.MainViewModel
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

enum class ChatSubTab(val label: String) {
    ROOMS_AND_PARTNERS("Rooms & Partners"),
    GUIDED_DIALOGUES("Guided Dialogues")
}

@Composable
fun ChatScreen(
    viewModel: MainViewModel,
    units: List<CurriculumUnit>,
    onSpeakText: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeSubTab by remember { mutableStateOf(ChatSubTab.ROOMS_AND_PARTNERS) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // Segmented Switcher: Rooms & Partners | Guided Dialogues
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFFF1F5F9))
                .border(1.dp, SlateBorder, RoundedCornerShape(14.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ChatSubTab.values().forEach { tab ->
                val isSelected = activeSubTab == tab
                Surface(
                    color = if (isSelected) CatlanguBlue else Color.Transparent,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { activeSubTab = tab }
                        .testTag("chat_subtab_${tab.name.lowercase()}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = tab.label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Color.White else SlateTextSecondary
                        )
                    }
                }
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            when (activeSubTab) {
                ChatSubTab.ROOMS_AND_PARTNERS -> CommunityChatSection(
                    viewModel = viewModel,
                    onSpeakText = onSpeakText
                )
                ChatSubTab.GUIDED_DIALOGUES -> GuidedDialoguesContent(
                    units = units,
                    onSpeakText = onSpeakText
                )
            }
        }
    }
}

@Composable
private fun GuidedDialoguesContent(
    units: List<CurriculumUnit>,
    onSpeakText: (String) -> Unit
) {
    val unitsWithDialogues = remember(units) { units.filter { it.dialogue != null } }
    var selectedUnitNum by remember(unitsWithDialogues) {
        mutableStateOf(unitsWithDialogues.firstOrNull()?.unitNumber ?: 1)
    }

    val activeUnit = unitsWithDialogues.firstOrNull { it.unitNumber == selectedUnitNum }
        ?: unitsWithDialogues.firstOrNull()
    val dialogue = activeUnit?.dialogue

    var visibleTurnCount by remember(unitsWithDialogues, selectedUnitNum) { mutableStateOf(2) }
    var showTranslations by remember { mutableStateOf(true) }
    var wrongOptionSelected by remember(unitsWithDialogues, selectedUnitNum, visibleTurnCount) { mutableStateOf<String?>(null) }

    val turns = dialogue?.turns ?: emptyList()
    val visibleTurns = turns.take(visibleTurnCount)
    val currentTurn = visibleTurns.lastOrNull()
    val isWaitingForUser = currentTurn?.isUserTurn == true && visibleTurnCount <= turns.size
    val isDialogueComplete = visibleTurnCount > turns.size

    LaunchedEffect(selectedUnitNum, visibleTurnCount) {
        val newest = turns.getOrNull(visibleTurnCount - 1)
        if (newest != null && !newest.isUserTurn) {
            onSpeakText(newest.german)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                unitsWithDialogues.forEach { unit ->
                    val isSelected = unit.unitNumber == selectedUnitNum
                    Surface(
                        color = if (isSelected) CatlanguBlue else Color(0xFFF8FAFC),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .border(
                                1.dp,
                                if (isSelected) CatlanguBlue else SlateBorder,
                                RoundedCornerShape(18.dp)
                            )
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                selectedUnitNum = unit.unitNumber
                                visibleTurnCount = 2
                            }
                    ) {
                        Text(
                            text = "Unit ${unit.unitNumber}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Color.White else SlateTextSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            IconButton(
                onClick = { showTranslations = !showTranslations },
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = if (showTranslations) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                    contentDescription = "Toggle Arabic",
                    tint = SlateTextSecondary
                )
            }
        }

        if (dialogue != null) {
            Surface(
                color = Color(0xFFF8FAFC),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = dialogue.title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = SlateTextPrimary
                        )
                        Text(
                            text = dialogue.titleArabic,
                            fontSize = 12.sp,
                            color = SlateTextSecondary
                        )
                    }
                    IconButton(
                        onClick = { visibleTurnCount = 2 },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Restart Dialogue",
                            tint = CatlanguBlue
                        )
                    }
                }
            }
            HorizontalDivider(color = Color(0xFFF1F5F9))

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(visibleTurns) { idx, turn ->
                    val isPendingUserPrompt = idx == visibleTurnCount - 1 && turn.isUserTurn && !isDialogueComplete
                    if (!isPendingUserPrompt) {
                        val isUser = turn.isUserTurn
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                        ) {
                            Surface(
                                color = if (isUser) CatlanguBlue else Color(0xFFF1F5F9),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .widthIn(max = 300.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onSpeakText(turn.german) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = turn.speaker,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isUser) Color.White.copy(alpha = 0.85f) else CatlanguBlueDark
                                        )
                                        Icon(
                                            imageVector = Icons.Default.VolumeUp,
                                            contentDescription = "Listen",
                                            tint = if (isUser) Color.White else CatlanguBlue,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = turn.german,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isUser) Color.White else SlateTextPrimary
                                    )
                                    AnimatedVisibility(visible = showTranslations) {
                                        Text(
                                            text = turn.arabic,
                                            fontSize = 13.sp,
                                            color = if (isUser) Color.White.copy(alpha = 0.9f) else SlateTextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = Color(0xFFF1F5F9))
            Surface(
                color = Color.White,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isWaitingForUser && currentTurn != null) {
                        Text(
                            text = "Choose your German reply:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = SlateTextMuted
                        )
                        val shuffledOptions = remember(selectedUnitNum, visibleTurnCount) {
                            currentTurn.options.shuffled()
                        }
                        shuffledOptions.forEach { option ->
                            val isWrong = wrongOptionSelected == option
                            Surface(
                                color = if (isWrong) ErrorRedBg else CatlanguBlueLight,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        1.dp,
                                        if (isWrong) ErrorRed else Color(0xFFBFDBFE),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        if (option == currentTurn.german) {
                                            wrongOptionSelected = null
                                            onSpeakText(option)
                                            visibleTurnCount += 2
                                        } else {
                                            wrongOptionSelected = option
                                        }
                                    }
                                    .testTag("chat_option")
                            ) {
                                Text(
                                    text = option,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isWrong) ErrorRed else SlateTextPrimary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                )
                            }
                        }
                    } else if (isDialogueComplete) {
                        Surface(
                            color = SuccessGreenBg,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Dialogue Complete!",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = SuccessGreen
                                    )
                                    Text(
                                        text = "Tap any message above to listen again.",
                                        fontSize = 12.sp,
                                        color = SlateTextSecondary
                                    )
                                }
                                Surface(
                                    color = SuccessGreen,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { visibleTurnCount = 2 }
                                ) {
                                    Text(
                                        text = "Replay",
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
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
