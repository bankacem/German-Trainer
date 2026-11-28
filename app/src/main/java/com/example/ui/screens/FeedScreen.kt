package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.data.CurriculumWord
import com.example.ui.MainViewModel
import com.example.ui.components.ArticleBadge
import com.example.ui.components.WordVisualArtwork
import com.example.ui.theme.CatlanguBlue
import com.example.ui.theme.CatlanguBlueDark
import com.example.ui.theme.CatlanguBlueLight
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateTextMuted
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.SlateTextSecondary
import com.example.ui.theme.SuccessGreen

enum class FeedSubTab(val label: String) {
    COMMUNITY("Community"),
    VOCABULARY("Vocabulary")
}

@Composable
fun FeedScreen(
    viewModel: MainViewModel,
    units: List<CurriculumUnit>,
    completedWordIds: Set<Int>,
    onSpeakText: (String) -> Unit,
    onPracticeWordInShadowing: (CurriculumWord) -> Unit,
    onAddCustomWord: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeSubTab by remember { mutableStateOf(FeedSubTab.COMMUNITY) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // Segmented Switcher: Community Feed | Vocabulary Feed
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
            FeedSubTab.values().forEach { tab ->
                val isSelected = activeSubTab == tab
                Surface(
                    color = if (isSelected) CatlanguBlue else Color.Transparent,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { activeSubTab = tab }
                        .testTag("feed_subtab_${tab.name.lowercase()}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = tab.label,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Color.White else SlateTextSecondary
                        )
                    }
                }
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            when (activeSubTab) {
                FeedSubTab.COMMUNITY -> CommunityFeedSection(
                    viewModel = viewModel,
                    onSpeakText = onSpeakText
                )
                FeedSubTab.VOCABULARY -> VocabularyFeedContent(
                    units = units,
                    completedWordIds = completedWordIds,
                    onSpeakText = onSpeakText,
                    onPracticeWordInShadowing = onPracticeWordInShadowing,
                    onAddCustomWord = onAddCustomWord
                )
            }
        }
    }
}

@Composable
private fun VocabularyFeedContent(
    units: List<CurriculumUnit>,
    completedWordIds: Set<Int>,
    onSpeakText: (String) -> Unit,
    onPracticeWordInShadowing: (CurriculumWord) -> Unit,
    onAddCustomWord: () -> Unit
) {
    var selectedUnitNumber by remember { mutableStateOf<Int?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    val allWords = remember(units) { units.flatMap { it.words } }
    val filteredWords = remember(allWords, selectedUnitNumber, searchQuery) {
        allWords.filter { word ->
            val matchesUnit = selectedUnitNumber == null || word.unitNumber == selectedUnitNumber
            val matchesSearch = searchQuery.isBlank() ||
                word.word.contains(searchQuery, ignoreCase = true) ||
                word.arabicTranslation.contains(searchQuery, ignoreCase = true) ||
                word.exampleSentence.contains(searchQuery, ignoreCase = true)
            matchesUnit && matchesSearch
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search German or Arabic...", fontSize = 14.sp) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = SlateTextMuted
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color(0xFFF8FAFC),
                    unfocusedContainerColor = Color(0xFFF8FAFC),
                    focusedBorderColor = CatlanguBlue,
                    unfocusedBorderColor = SlateBorder
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("input_feed_search")
            )

            Surface(
                color = CatlanguBlue,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onAddCustomWord)
                    .testTag("btn_feed_add_word")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add Word",
                        tint = Color.White
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FeedFilterPill(
                label = "All (${allWords.size})",
                isSelected = selectedUnitNumber == null,
                onClick = { selectedUnitNumber = null }
            )
            units.forEach { unit ->
                FeedFilterPill(
                    label = "Unit ${unit.unitNumber}: ${unit.titleGerman}",
                    isSelected = selectedUnitNumber == unit.unitNumber,
                    onClick = { selectedUnitNumber = unit.unitNumber }
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        HorizontalDivider(color = Color(0xFFF1F5F9))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(filteredWords, key = { it.id }) { word ->
                val isCompleted = word.id in completedWordIds
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(18.dp),
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            if (isCompleted) Color(0xFFBBF7D0) else SlateBorder,
                            RoundedCornerShape(18.dp)
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                WordVisualArtwork(
                                    word = word.word,
                                    targetWord = word.targetWord,
                                    exampleSentence = word.exampleSentence,
                                    article = word.article,
                                    arabicTranslation = word.arabicTranslation,
                                    size = 46.dp,
                                    cornerRadius = 13.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = word.word,
                                            fontSize = 19.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = SlateTextPrimary,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (isCompleted) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = "Mastered",
                                                tint = SuccessGreen,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    if (word.article.isNotEmpty()) {
                                        ArticleBadge(article = word.article)
                                    }
                                }
                            }

                            Surface(
                                color = CatlanguBlueLight,
                                shape = CircleShape,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .clickable { onSpeakText(word.word) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.VolumeUp,
                                        contentDescription = "Listen Word",
                                        tint = CatlanguBlue,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = word.arabicTranslation,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = CatlanguBlue
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = word.germanDefinition,
                                fontSize = 13.sp,
                                color = SlateTextSecondary
                            )
                            Text(
                                text = word.arabicDefinition,
                                fontSize = 13.sp,
                                color = SlateTextMuted
                            )
                        }

                        Surface(
                            color = Color(0xFFF8FAFC),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = word.exampleSentence,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SlateTextPrimary
                                    )
                                    Text(
                                        text = word.exampleArabic,
                                        fontSize = 13.sp,
                                        color = SlateTextSecondary
                                    )
                                }
                                IconButton(
                                    onClick = { onSpeakText(word.exampleSentence) },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.VolumeUp,
                                        contentDescription = "Listen Sentence",
                                        tint = CatlanguBlueDark,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Unit ${word.unitNumber}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SlateTextMuted
                            )
                            Surface(
                                color = CatlanguBlueLight,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onPracticeWordInShadowing(word) }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Mic,
                                        contentDescription = null,
                                        tint = CatlanguBlueDark,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "Type & Speak",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = CatlanguBlueDark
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

@Composable
private fun FeedFilterPill(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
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
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (isSelected) Color.White else SlateTextSecondary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}
