package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Translate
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
import com.example.data.GoetheExamCatalog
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
import com.example.ui.theme.WarningOrange
import com.example.ui.theme.WarningOrangeBg

@Composable
fun GoetheExamScreen(
    viewModel: MainViewModel,
    selectedLevel: CefrLevel,
    bestScoresByLevel: Map<String, Int>,
    modifier: Modifier = Modifier
) {
    val initialExamLevel = remember(selectedLevel) {
        if (selectedLevel == CefrLevel.B1_PLUS) CefrLevel.B1 else selectedLevel
    }
    var examLevel by remember(initialExamLevel) { mutableStateOf(initialExamLevel) }
    var examAttemptSeed by remember { mutableIntStateOf(0) }

    val questions = remember(examLevel, examAttemptSeed) {
        GoetheExamCatalog.questionsForLevel(examLevel)
    }

    var currentIndex by remember(examLevel, examAttemptSeed) { mutableIntStateOf(0) }
    var selectedOption by remember(examLevel, examAttemptSeed) { mutableStateOf<String?>(null) }
    var score by remember(examLevel, examAttemptSeed) { mutableIntStateOf(0) }
    var showHint by remember(examLevel, examAttemptSeed) { mutableStateOf(false) }
    var isExamFinished by remember(examLevel, examAttemptSeed) { mutableStateOf(false) }

    val examLevels = remember { listOf(CefrLevel.A1, CefrLevel.A2, CefrLevel.B1, CefrLevel.B2) }
    val currentQuestion = questions.getOrNull(currentIndex)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Exam Header & Level Selector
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(CatlanguBlueLight),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.School,
                                contentDescription = "Goethe TELC Exam",
                                tint = CatlanguBlueDark,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "محاكي امتحان Goethe / TELC",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = SlateTextPrimary
                            )
                            Text(
                                text = "نماذج قراءة وقواعد ومواقف رسمية مع الشرح بالعربية",
                                fontSize = 11.sp,
                                color = SlateTextSecondary
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    examLevels.forEach { lvl ->
                        val isSelected = examLevel == lvl
                        val best = bestScoresByLevel[lvl.code] ?: 0
                        val qCount = GoetheExamCatalog.questionsForLevel(lvl).size
                        Surface(
                            color = if (isSelected) CatlanguBlue else Color.White,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (isSelected) CatlanguBlue else SlateBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    examLevel = lvl
                                    examAttemptSeed += 1
                                }
                                .testTag("chip_goethe_level_${lvl.code.lowercase()}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = lvl.code,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isSelected) Color.White else SlateTextPrimary
                                )
                                Text(
                                    text = if (best > 0) "أفضل: $best/$qCount" else "$qCount سؤال",
                                    fontSize = 10.sp,
                                    color = if (isSelected) Color.White.copy(alpha = 0.9f) else SlateTextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isExamFinished && questions.isNotEmpty()) {
            val percent = ((score.toFloat() / questions.size.toFloat()) * 100f).toInt().coerceIn(0, 100)
            val passed = percent >= 60

            Surface(
                color = Color.White,
                shape = RoundedCornerShape(22.dp),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.5.dp,
                        if (passed) Color(0xFF86EFAC) else Color(0xFFFCD34D),
                        RoundedCornerShape(22.dp)
                    )
                    .testTag("card_goethe_result")
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .clip(CircleShape)
                            .background(if (passed) SuccessGreenBg else WarningOrangeBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = "Exam Result",
                            tint = if (passed) SuccessGreen else WarningOrange,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    Surface(
                        color = if (passed) SuccessGreenBg else WarningOrangeBg,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = if (passed) "Bestanden ✅ • ناجح في نموذج ${examLevel.code}" else "يحتاج مراجعة • حد النجاح 60%",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (passed) SuccessGreen else WarningOrange,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                    Text(
                        text = "$score / ${questions.size} ($percent%)",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = SlateTextPrimary
                    )
                    Text(
                        text = if (passed) {
                            "أداء قوي! يمكنك الانتقال لتحدي المستوى التالي أو تحسين نتيجتك إلى 100%."
                        } else {
                            "راجع القواعد ومواقف التواصل في مستوى ${examLevel.code} ثم أعد المحاولة."
                        },
                        fontSize = 13.sp,
                        color = SlateTextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = { examAttemptSeed += 1 },
                        colors = ButtonDefaults.buttonColors(containerColor = CatlanguBlue),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("btn_goethe_retry")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("إعادة امتحان ${examLevel.code}", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
            }
        } else if (currentQuestion != null) {
            val isAnswered = selectedOption != null
            val isCorrect = selectedOption == currentQuestion.correctOption

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "السؤال ${currentIndex + 1} من ${questions.size}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = SlateTextSecondary
                    )
                    Text(
                        text = "النقاط: $score",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = CatlanguBlueDark
                    )
                }
                LinearProgressIndicator(
                    progress = { (currentIndex + 1).toFloat() / questions.size.toFloat() },
                    color = CatlanguBlue,
                    trackColor = Color(0xFFE2E8F0),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }

            // Question Card
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(20.dp),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SlateBorder, RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = CatlanguBlueLight,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "${currentQuestion.section.titleGerman} • ${currentQuestion.section.titleArabic}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = CatlanguBlueDark,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                color = Color(0xFFF1F5F9),
                                shape = CircleShape,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable { showHint = !showHint }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Translate,
                                        contentDescription = "Arabic Hint",
                                        tint = if (showHint) CatlanguBlue else SlateTextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Surface(
                                color = CatlanguBlueLight,
                                shape = CircleShape,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable { viewModel.speakSlow(currentQuestion.promptGerman) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.VolumeUp,
                                        contentDescription = "Listen to Question",
                                        tint = CatlanguBlueDark,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = currentQuestion.promptGerman,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = SlateTextPrimary,
                        lineHeight = 24.sp
                    )

                    AnimatedVisibility(visible = showHint || isAnswered) {
                        Surface(
                            color = Color(0xFFF8FAFC),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = currentQuestion.promptArabicHint,
                                fontSize = 13.sp,
                                color = CatlanguBlueDark,
                                lineHeight = 19.sp,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }

            // Options
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                currentQuestion.options.forEachIndexed { idx, option ->
                    val isThisSelected = selectedOption == option
                    val isRightOption = option == currentQuestion.correctOption

                    val bg = when {
                        !isAnswered -> Color.White
                        isRightOption -> SuccessGreenBg
                        isThisSelected && !isCorrect -> ErrorRedBg
                        else -> Color(0xFFF8FAFC)
                    }
                    val border = when {
                        !isAnswered -> SlateBorder
                        isRightOption -> SuccessGreen
                        isThisSelected && !isCorrect -> ErrorRed
                        else -> SlateBorder
                    }
                    val textColor = when {
                        !isAnswered -> SlateTextPrimary
                        isRightOption -> SuccessGreen
                        isThisSelected && !isCorrect -> ErrorRed
                        else -> SlateTextMuted
                    }

                    Surface(
                        color = bg,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.3.dp, border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = !isAnswered) {
                                selectedOption = option
                                if (option == currentQuestion.correctOption) {
                                    score += 1
                                }
                            }
                            .testTag("btn_goethe_option_$idx")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = option,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = textColor,
                                modifier = Modifier.weight(1f)
                            )
                            if (isAnswered && isRightOption) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Correct",
                                    tint = SuccessGreen,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else if (isAnswered && isThisSelected && !isCorrect) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Wrong",
                                    tint = ErrorRed,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = isAnswered) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = if (isCorrect) SuccessGreenBg else WarningOrangeBg,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                if (isCorrect) Color(0xFF86EFAC) else Color(0xFFFCD34D),
                                RoundedCornerShape(14.dp)
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lightbulb,
                                contentDescription = null,
                                tint = if (isCorrect) SuccessGreen else WarningOrange,
                                modifier = Modifier
                                    .size(18.dp)
                                    .padding(top = 2.dp)
                            )
                            Text(
                                text = currentQuestion.arabicExplanation,
                                fontSize = 13.sp,
                                color = SlateTextPrimary,
                                lineHeight = 19.sp
                            )
                        }
                    }

                    Button(
                        onClick = {
                            selectedOption = null
                            showHint = false
                            if (currentIndex + 1 < questions.size) {
                                currentIndex += 1
                            } else {
                                isExamFinished = true
                                viewModel.recordGoetheExamResult(
                                    level = examLevel,
                                    score = score,
                                    total = questions.size
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CatlanguBlue),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("btn_goethe_next")
                    ) {
                        Text(
                            text = if (currentIndex + 1 < questions.size) "السؤال التالي" else "إنهاء الامتحان وعرض النتيجة",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }
    }
}
