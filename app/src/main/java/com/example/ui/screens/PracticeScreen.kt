package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CefrLevel
import com.example.data.CurriculumWord
import com.example.data.local.QuizStatsEntity
import com.example.data.local.WordEntity
import com.example.ui.CardFilterMode
import com.example.ui.CardStudyMode
import com.example.ui.MainViewModel
import com.example.ui.QuizQuestion
import com.example.ui.TypeFeedback
import com.example.ui.theme.CatlanguBlue
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateTextSecondary

enum class PracticeSubTab(val label: String) {
    LUKAS_AI("Lukas AI"),
    ARTICLES("Artikel"),
    GOETHE("Goethe"),
    FLASHCARDS("Cards"),
    TYPE_WORDS("Type"),
    QUIZ("Quiz")
}

@Composable
fun PracticeScreen(
    viewModel: MainViewModel,
    allCurriculumWords: List<CurriculumWord>,
    levelCurriculumWords: List<CurriculumWord>,
    selectedLevel: CefrLevel,
    cardDeck: List<WordEntity>,
    currentCardIndex: Int,
    isCardFlipped: Boolean,
    cardFilterMode: CardFilterMode,
    cardStudyMode: CardStudyMode,
    cardTypedWord: String,
    cardTypeFeedback: TypeFeedback,
    cardLetterHintCount: Int,
    currentSpeechRate: Float,
    isSpeaking: Boolean,
    quizQuestions: List<QuizQuestion>,
    currentQuizIndex: Int,
    roundScore: Int,
    isQuizFinished: Boolean,
    quizStats: QuizStatsEntity,
    modifier: Modifier = Modifier
) {
    var activeSubTab by remember { mutableStateOf(PracticeSubTab.LUKAS_AI) }
    val articleBestAccuracy by viewModel.articleBestAccuracy.collectAsStateWithLifecycle()
    val articleTotalAnswered by viewModel.articleTotalAnswered.collectAsStateWithLifecycle()
    val goetheBestScores by viewModel.goetheBestScores.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // Crisp Horizontally-Scrollable White-and-Blue Segmented Switcher (6 practice modes)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFFF1F5F9))
                .border(1.dp, SlateBorder, RoundedCornerShape(14.dp))
                .horizontalScroll(rememberScrollState())
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            PracticeSubTab.values().forEach { subTab ->
                val isSelected = activeSubTab == subTab
                Surface(
                    color = if (isSelected) CatlanguBlue else Color.Transparent,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            activeSubTab = subTab
                            when (subTab) {
                                PracticeSubTab.FLASHCARDS -> viewModel.setCardStudyMode(CardStudyMode.FLIP_CARD)
                                PracticeSubTab.TYPE_WORDS -> viewModel.setCardStudyMode(CardStudyMode.TYPE_WORD)
                                else -> {}
                            }
                        }
                        .testTag("practice_subtab_${subTab.name.lowercase()}")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    ) {
                        Text(
                            text = subTab.label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = if (isSelected) Color.White else SlateTextSecondary
                        )
                    }
                }
            }
        }

        // Active Practice Content
        Box(modifier = Modifier.weight(1f)) {
            when (activeSubTab) {
                PracticeSubTab.LUKAS_AI -> LukasPracticeSection(
                    viewModel = viewModel
                )
                PracticeSubTab.ARTICLES -> ArticleTrainerScreen(
                    viewModel = viewModel,
                    allWords = allCurriculumWords,
                    levelWords = levelCurriculumWords,
                    selectedLevel = selectedLevel,
                    bestAccuracyPercent = articleBestAccuracy,
                    totalAnswered = articleTotalAnswered
                )
                PracticeSubTab.GOETHE -> GoetheExamScreen(
                    viewModel = viewModel,
                    selectedLevel = selectedLevel,
                    bestScoresByLevel = goetheBestScores
                )
                PracticeSubTab.FLASHCARDS, PracticeSubTab.TYPE_WORDS -> CardsScreen(
                    viewModel = viewModel,
                    cardDeck = cardDeck,
                    currentIndex = currentCardIndex,
                    isFlipped = isCardFlipped,
                    filterMode = cardFilterMode,
                    studyMode = if (activeSubTab == PracticeSubTab.TYPE_WORDS) CardStudyMode.TYPE_WORD else CardStudyMode.FLIP_CARD,
                    cardTypedWord = cardTypedWord,
                    cardTypeFeedback = cardTypeFeedback,
                    cardLetterHintCount = cardLetterHintCount,
                    currentSpeechRate = currentSpeechRate,
                    isSpeaking = isSpeaking
                )
                PracticeSubTab.QUIZ -> QuizScreen(
                    viewModel = viewModel,
                    questions = quizQuestions,
                    currentIndex = currentQuizIndex,
                    roundScore = roundScore,
                    isQuizFinished = isQuizFinished,
                    quizStats = quizStats
                )
            }
        }
    }
}
