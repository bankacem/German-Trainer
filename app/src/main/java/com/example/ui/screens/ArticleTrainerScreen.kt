package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CefrLevel
import com.example.data.CurriculumWord
import com.example.data.GermanArticleHelper
import com.example.ui.MainViewModel
import com.example.ui.components.WordVisualArtwork
import com.example.ui.theme.ArticleDasGreen
import com.example.ui.theme.ArticleDasGreenBg
import com.example.ui.theme.ArticleDerBlue
import com.example.ui.theme.ArticleDerBlueBg
import com.example.ui.theme.ArticleDieRed
import com.example.ui.theme.ArticleDieRedBg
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
fun ArticleTrainerScreen(
    viewModel: MainViewModel,
    allWords: List<CurriculumWord>,
    levelWords: List<CurriculumWord>,
    selectedLevel: CefrLevel,
    bestAccuracyPercent: Int,
    totalAnswered: Int,
    modifier: Modifier = Modifier
) {
    var filterCurrentLevelOnly by remember { mutableStateOf(false) }
    var roundSeed by remember { mutableIntStateOf(0) }

    val deck = remember(allWords, levelWords, filterCurrentLevelOnly, roundSeed) {
        val source = if (filterCurrentLevelOnly && levelWords.isNotEmpty()) levelWords else allWords
        GermanArticleHelper.buildArticleDeck(source)
            .shuffled()
            .take(15)
    }

    var currentIndex by remember(deck) { mutableIntStateOf(0) }
    var selectedArticle by remember(deck) { mutableStateOf<String?>(null) }
    var roundCorrectCount by remember(deck) { mutableIntStateOf(0) }
    var isRoundFinished by remember(deck) { mutableStateOf(false) }

    val currentWord = deck.getOrNull(currentIndex)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + Stats Banner
        Surface(
            color = Color(0xFFF8FAFC),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, SlateBorder, RoundedCornerShape(16.dp))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "der / die / das • تدريب الأدوات",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = SlateTextPrimary
                        )
                        Text(
                            text = "أتقن جنس الأسماء الألمانية مع قواعد سريعة بالعربية",
                            fontSize = 12.sp,
                            color = SlateTextSecondary
                        )
                    }
                    Surface(
                        color = CatlanguBlueLight,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = if (totalAnswered > 0) "أفضل دقة: $bestAccuracyPercent%" else "$totalAnswered إجابة",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = CatlanguBlueDark,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }

                // Scope Switcher: All Nouns vs Current Level
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ArticleScopeChip(
                        label = "كل الأسماء (${GermanArticleHelper.buildArticleDeck(allWords).size})",
                        isSelected = !filterCurrentLevelOnly,
                        onClick = {
                            filterCurrentLevelOnly = false
                            roundSeed += 1
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chip_article_scope_all")
                    )
                    ArticleScopeChip(
                        label = "مستوى ${selectedLevel.code} فقط",
                        isSelected = filterCurrentLevelOnly,
                        onClick = {
                            filterCurrentLevelOnly = true
                            roundSeed += 1
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chip_article_scope_level")
                    )
                }
            }
        }

        if (deck.isEmpty()) {
            Surface(
                color = Color(0xFFF8FAFC),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SlateBorder, RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "لا توجد أسماء كافية في هذا القسم حالياً",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = SlateTextPrimary
                    )
                    OutlinedButton(onClick = { filterCurrentLevelOnly = false }) {
                        Text("عرض كل المستويات")
                    }
                }
            }
        } else if (isRoundFinished) {
            val percent = ((roundCorrectCount.toFloat() / deck.size.toFloat()) * 100f).toInt().coerceIn(0, 100)
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(22.dp),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, CatlanguBlueLight, RoundedCornerShape(22.dp))
                    .testTag("card_article_round_summary")
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(SuccessGreenBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = "Round Complete",
                            tint = SuccessGreen,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    Text(
                        text = "نتيجتك: $roundCorrectCount / ${deck.size} ($percent%)",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = SlateTextPrimary
                    )
                    Text(
                        text = if (percent >= 80) {
                            "ممتاز! إتقان رائع لأدوات التعريف الألمانية."
                        } else {
                            "استمر في التدريب — تذكّر أن الكلمات الصعبة تُضاف تلقائياً لمراجعة الأخطاء."
                        },
                        fontSize = 13.sp,
                        color = SlateTextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = { roundSeed += 1 },
                        colors = ButtonDefaults.buttonColors(containerColor = CatlanguBlue),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("btn_article_play_again")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("جولة جديدة (15 اسماً)", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
            }
        } else if (currentWord != null) {
            val expectedArticle = currentWord.article.trim().lowercase()
            val nounOnly = remember(currentWord) {
                val raw = currentWord.targetWord.ifBlank { currentWord.word }
                val firstToken = raw.substringBefore(" ").lowercase()
                if (firstToken in setOf("der", "die", "das", "ein", "eine")) {
                    raw.substringAfter(" ").trim()
                } else {
                    raw.trim()
                }
            }
            val isAnswered = selectedArticle != null
            val isCorrect = selectedArticle == expectedArticle

            // Progress Bar
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "الكلمة ${currentIndex + 1} من ${deck.size}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = SlateTextSecondary
                    )
                    Text(
                        text = "الصحيح: $roundCorrectCount",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = SuccessGreen
                    )
                }
                LinearProgressIndicator(
                    progress = { (currentIndex + 1).toFloat() / deck.size.toFloat() },
                    color = CatlanguBlue,
                    trackColor = Color(0xFFE2E8F0),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }

            // Noun Card (Hide article until answered!)
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(22.dp),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SlateBorder, RoundedCornerShape(22.dp))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    WordVisualArtwork(
                        word = currentWord.word,
                        targetWord = currentWord.targetWord,
                        exampleSentence = currentWord.exampleSentence,
                        article = if (isAnswered) expectedArticle else "",
                        arabicTranslation = currentWord.arabicTranslation,
                        size = 86.dp,
                        cornerRadius = 20.dp
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = if (isAnswered) "$expectedArticle $nounOnly" else "___ $nounOnly",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = when {
                                !isAnswered -> SlateTextPrimary
                                isCorrect -> SuccessGreen
                                else -> ErrorRed
                            },
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = CatlanguBlueLight,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable { viewModel.speakSlow("$expectedArticle $nounOnly") }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.VolumeUp,
                                    contentDescription = "Listen",
                                    tint = CatlanguBlueDark,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = currentWord.arabicTranslation,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = CatlanguBlue,
                        textAlign = TextAlign.Center
                    )

                    if (currentWord.exampleSentence.isNotBlank()) {
                        Text(
                            text = currentWord.exampleSentence,
                            fontSize = 13.sp,
                            color = SlateTextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // 3 Distinct der / die / das Choice Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val articleSpecs = listOf(
                    Triple("der", ArticleDerBlue, ArticleDerBlueBg),
                    Triple("die", ArticleDieRed, ArticleDieRedBg),
                    Triple("das", ArticleDasGreen, ArticleDasGreenBg)
                )
                articleSpecs.forEach { (art, accentColor, softBg) ->
                    val chosenThis = selectedArticle == art
                    val isRightAnswer = expectedArticle == art
                    val buttonBg = when {
                        !isAnswered -> softBg
                        isRightAnswer -> SuccessGreenBg
                        chosenThis && !isCorrect -> ErrorRedBg
                        else -> Color(0xFFF8FAFC)
                    }
                    val borderColor = when {
                        !isAnswered -> accentColor.copy(alpha = 0.35f)
                        isRightAnswer -> SuccessGreen
                        chosenThis && !isCorrect -> ErrorRed
                        else -> SlateBorder
                    }
                    val labelColor = when {
                        !isAnswered -> accentColor
                        isRightAnswer -> SuccessGreen
                        chosenThis && !isCorrect -> ErrorRed
                        else -> SlateTextMuted
                    }

                    Surface(
                        color = buttonBg,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.5.dp, borderColor),
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(enabled = !isAnswered) {
                                selectedArticle = art
                                val right = art == expectedArticle
                                if (right) {
                                    roundCorrectCount += 1
                                }
                                viewModel.recordArticleAnswer(currentWord, right)
                                viewModel.speakSlow("$expectedArticle $nounOnly")
                            }
                            .testTag("btn_article_choice_$art")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = art,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = labelColor
                            )
                            Text(
                                text = when (art) {
                                    "der" -> "مذكر"
                                    "die" -> "مؤنث"
                                    else -> "محايد"
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = labelColor
                            )
                        }
                    }
                }
            }

            // Instant Rule Explanation + Next Button
            AnimatedVisibility(visible = isAnswered) {
                val ruleTip = remember(currentWord.id) {
                    GermanArticleHelper.explainArticleInArabic(currentWord.word, expectedArticle)
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = if (isCorrect) SuccessGreenBg else ErrorRedBg,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                if (isCorrect) Color(0xFF86EFAC) else Color(0xFFFCA5A5),
                                RoundedCornerShape(16.dp)
                            )
                            .testTag("card_article_tip")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (isCorrect) Icons.Default.CheckCircle else Icons.Default.Close,
                                    contentDescription = null,
                                    tint = if (isCorrect) SuccessGreen else ErrorRed,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isCorrect) {
                                        "إجابة صحيحة: $expectedArticle $nounOnly"
                                    } else {
                                        "الأداة الصحيحة هي: $expectedArticle $nounOnly"
                                    },
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isCorrect) SuccessGreen else ErrorRed
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lightbulb,
                                    contentDescription = null,
                                    tint = CatlanguBlueDark,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .padding(top = 2.dp)
                                )
                                Text(
                                    text = ruleTip.arabicRule,
                                    fontSize = 13.sp,
                                    color = SlateTextPrimary,
                                    lineHeight = 19.sp
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            selectedArticle = null
                            if (currentIndex + 1 < deck.size) {
                                currentIndex += 1
                            } else {
                                isRoundFinished = true
                                val finalPct = ((roundCorrectCount.toFloat() / deck.size.toFloat()) * 100f)
                                    .toInt()
                                    .coerceIn(0, 100)
                                viewModel.recordArticleRoundAccuracy(finalPct)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CatlanguBlue),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("btn_article_next")
                    ) {
                        Text(
                            text = if (currentIndex + 1 < deck.size) "الكلمة التالية" else "عرض النتيجة النهائية",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArticleScopeChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (isSelected) CatlanguBlue else Color.White,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (isSelected) CatlanguBlue else SlateBorder),
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) Color.White else SlateTextSecondary
            )
        }
    }
}
