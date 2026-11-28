package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CefrLevel
import com.example.data.CurriculumUnit
import com.example.data.CurriculumWord
import com.example.data.remote.PRIVATE_DAILY_UNIT_NUMBER
import com.example.data.remote.PrivateDailySentenceDocument
import com.example.ui.components.ArticleBadge
import com.example.ui.components.WordVisualArtwork
import com.example.ui.components.unitIllustrationRes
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LearnScreen(
    units: List<CurriculumUnit>,
    selectedLevel: CefrLevel,
    completedWordIds: Set<Int>,
    savedWordIds: Set<Int>,
    onToggleSaveWord: (Int) -> Unit,
    onStartUnitShadowing: (CurriculumUnit) -> Unit,
    onStartWordShadowing: (CurriculumWord) -> Unit,
    onSpeakText: (String) -> Unit,
    isCareerMode: Boolean = false,
    onToggleCareerMode: (Boolean) -> Unit = {},
    weakWords: List<CurriculumWord> = emptyList(),
    onStartWeakWordsDrill: (List<CurriculumWord>) -> Unit = {},
    todayWordsCount: Int = 0,
    dailyGoalTarget: Int = 10,
    onCycleDailyGoal: () -> Unit = {},
    privateDailyUnit: CurriculumUnit? = null,
    privateSentences: List<PrivateDailySentenceDocument> = emptyList(),
    isPrivateSaving: Boolean = false,
    privateError: String? = null,
    onClearPrivateError: () -> Unit = {},
    onAddPrivateSentence: (germanText: String, arabicTranslation: String, focusWord: String, onSuccess: () -> Unit) -> Unit = { _, _, _, _ -> },
    onUpdatePrivateSentence: (sentenceId: String, germanText: String, arabicTranslation: String, focusWord: String, onSuccess: () -> Unit) -> Unit = { _, _, _, _, _ -> },
    onDeletePrivateSentence: (sentenceId: String, onSuccess: () -> Unit) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    var selectedUnitNumberForSheet by remember { mutableStateOf<Int?>(null) }
    var showPrivateEditorDialog by remember { mutableStateOf(false) }
    var editingPrivateSentence by remember { mutableStateOf<PrivateDailySentenceDocument?>(null) }
    var deletingPrivateSentence by remember { mutableStateOf<PrivateDailySentenceDocument?>(null) }

    val activeUnit = remember(selectedUnitNumberForSheet, privateDailyUnit, units) {
        when (val unitNum = selectedUnitNumberForSheet) {
            null -> null
            PRIVATE_DAILY_UNIT_NUMBER -> privateDailyUnit
            else -> units.firstOrNull { it.unitNumber == unitNum }
        }
    }

    val totalLevelWords = remember(units) { units.sumOf { it.words.size }.coerceAtLeast(1) }
    val completedLevelWords = remember(units, completedWordIds) {
        units.sumOf { unit -> unit.words.count { it.id in completedWordIds } }
    }
    val levelPercent = remember(completedLevelWords, totalLevelWords) {
        ((completedLevelWords.toFloat() / totalLevelWords.toFloat()) * 100f).toInt().coerceIn(0, 100)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Level / Track Hero Progress Card + Daily Habit Goal
            item {
                val dailyFraction = if (dailyGoalTarget > 0) {
                    (todayWordsCount.toFloat() / dailyGoalTarget.toFloat()).coerceIn(0f, 1f)
                } else 0f
                val goalDone = todayWordsCount >= dailyGoalTarget && dailyGoalTarget > 0

                Surface(
                    color = Color(0xFFE7F0FD),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("card_level_progress")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (isCareerMode) "Beruf & Leben" else selectedLevel.code,
                                    fontSize = if (isCareerMode) 24.sp else 36.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = SlateTextPrimary
                                )
                                Text(
                                    text = if (isCareerMode) "مسار العمل والحياة في ألمانيا • 200 كلمة" else selectedLevel.subtitle,
                                    fontSize = 11.sp,
                                    color = SlateTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    color = Color.White,
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isCareerMode) Icons.Default.Work else Icons.Default.LibraryBooks,
                                            contentDescription = null,
                                            tint = CatlanguBlue,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "$completedLevelWords/$totalLevelWords",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = SlateTextPrimary
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            // Circular white-track progress ring with top dot
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(84.dp)
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val stroke = 8.dp.toPx()
                                    val inset = stroke / 2f
                                    drawArc(
                                        color = Color.White,
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = Size(size.width - stroke, size.height - stroke),
                                        style = Stroke(width = stroke)
                                    )
                                    val sweep = if (levelPercent > 0) 360f * (levelPercent / 100f) else 0f
                                    if (sweep > 0f) {
                                        drawArc(
                                            color = CatlanguBlue,
                                            startAngle = -90f,
                                            sweepAngle = sweep,
                                            useCenter = false,
                                            topLeft = Offset(inset, inset),
                                            size = Size(size.width - stroke, size.height - stroke),
                                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                                        )
                                    }
                                    drawCircle(
                                        color = CatlanguBlue,
                                        radius = 4.5.dp.toPx(),
                                        center = Offset(size.width / 2f, inset)
                                    )
                                }
                                Text(
                                    text = "$levelPercent%",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = SlateTextPrimary
                                )
                            }
                        }

                        // Daily Habit Goal Bar
                        Surface(
                            color = Color.White.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (goalDone) {
                                            "هدف اليوم مكتمل 🎉 ($todayWordsCount/$dailyGoalTarget)"
                                        } else {
                                            "هدف اليوم: $todayWordsCount / $dailyGoalTarget كلمة"
                                        },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (goalDone) SuccessGreen else SlateTextPrimary
                                    )
                                    Surface(
                                        color = CatlanguBlueLight,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onCycleDailyGoal() }
                                            .testTag("btn_cycle_daily_goal")
                                    ) {
                                        Text(
                                            text = "الهدف: $dailyGoalTarget ↻",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = CatlanguBlueDark,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { dailyFraction },
                                    color = if (goalDone) SuccessGreen else CatlanguBlue,
                                    trackColor = Color(0xFFDBEAFE),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                            }
                        }
                    }
                }
            }

            // Curriculum Track Switcher: CEFR Levels (A1-B2) vs Career & Germany Life (Beruf & Leben)
            item(key = "curriculum_track_switcher") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFF1F5F9))
                        .border(1.dp, SlateBorder, RoundedCornerShape(16.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        color = if (!isCareerMode) CatlanguBlue else Color.Transparent,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onToggleCareerMode(false) }
                            .testTag("tab_curriculum_cefr")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                            Text(
                                text = "المستويات A1–B2",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = if (!isCareerMode) Color.White else SlateTextSecondary
                            )
                        }
                    }
                    Surface(
                        color = if (isCareerMode) CatlanguBlue else Color.Transparent,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.15f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onToggleCareerMode(true) }
                            .testTag("tab_curriculum_career")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                            Text(
                                text = "العمل والحياة في ألمانيا 🇩🇪",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = if (isCareerMode) Color.White else SlateTextSecondary
                            )
                        }
                    }
                }
            }

            // Smart Mistake Review Card (Shown whenever the user has missed words/articles)
            if (weakWords.isNotEmpty()) {
                item(key = "smart_weak_words_review") {
                    Surface(
                        color = Color(0xFFFFFBEB),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.2.dp, Color(0xFFFDE68A), RoundedCornerShape(18.dp))
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onStartWeakWordsDrill(weakWords) }
                            .testTag("card_smart_weak_review")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFFEF3C7)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "Review mistakes",
                                        tint = Color(0xFFD97706),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "مراجعة الأخطاء الذكية",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = SlateTextPrimary
                                    )
                                    Text(
                                        text = "لديك ${weakWords.size} كلمة تحتاج تثبيتاً سريعاً",
                                        fontSize = 12.sp,
                                        color = Color(0xFF92400E)
                                    )
                                }
                            }
                            Surface(
                                color = Color(0xFFD97706),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "تدرب الآن",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Owner-Only Private Daily Unit Card (Visible ONLY to dhaichione@gmail.com)
            if (privateDailyUnit != null) {
                item(key = "owner_private_daily_unit") {
                    PrivateDailyUnitSpotlightCard(
                        unit = privateDailyUnit,
                        completedWordIds = completedWordIds,
                        onOpenSheet = { selectedUnitNumberForSheet = PRIVATE_DAILY_UNIT_NUMBER },
                        onStartPractice = { onStartUnitShadowing(privateDailyUnit) }
                    )
                }
            }

            // Winding Clean Illustrated Topic Nodes
            itemsIndexed(units, key = { _, unit -> "${if (unit.isCareerTrack) "CAREER" else unit.level.code}_${unit.unitNumber}" }) { idx, unit ->
                val completedInUnit = unit.words.count { it.id in completedWordIds }
                val unitPercent = if (unit.words.isNotEmpty()) {
                    ((completedInUnit.toFloat() / unit.words.size.toFloat()) * 100f).toInt().coerceIn(0, 100)
                } else 0
                val earnedStars = when {
                    unitPercent >= 95 -> 3
                    unitPercent >= 50 -> 2
                    completedInUnit > 0 -> 1
                    else -> 0
                }
                val remainingCount = (unit.words.size - completedInUnit).coerceAtLeast(0)

                val horizontalOffsetDp = when (idx % 4) {
                    0 -> 0.dp
                    1 -> 58.dp
                    2 -> 72.dp
                    else -> (-36).dp
                }

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    WindingTopicNode(
                        unit = unit,
                        unitPercent = unitPercent,
                        earnedStars = earnedStars,
                        badgeCount = remainingCount,
                        onClick = { selectedUnitNumberForSheet = unit.unitNumber },
                        modifier = Modifier.offset(x = horizontalOffsetDp)
                    )
                }
            }
        }
    }

    // Unit Preview & Management Sheet
    if (activeUnit != null) {
        val isPrivateUnit = activeUnit.unitNumber == PRIVATE_DAILY_UNIT_NUMBER
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedUnitNumberForSheet = null },
            sheetState = sheetState,
            containerColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(if (isPrivateUnit) Color(0xFFFEF3C7) else Color(0xFFEFF6FF)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isPrivateUnit) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = activeUnit.titleEnglish,
                                tint = CatlanguBlueDark,
                                modifier = Modifier.size(28.dp)
                            )
                        } else {
                            Image(
                                painter = painterResource(
                                    id = unitIllustrationRes(
                                        unitNumber = activeUnit.unitNumber,
                                        level = activeUnit.level,
                                        isCareerTrack = activeUnit.isCareerTrack
                                    )
                                ),
                                contentDescription = activeUnit.titleEnglish,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeUnit.titleEnglish,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = SlateTextPrimary
                        )
                        Text(
                            text = "${activeUnit.titleGerman} • ${activeUnit.titleArabic}",
                            fontSize = 13.sp,
                            color = SlateTextSecondary
                        )
                        if (isPrivateUnit) {
                            Text(
                                text = "Private • Only visible to your Google account",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = CatlanguBlueDark
                            )
                        }
                    }
                }

                if (isPrivateUnit && privateError != null) {
                    Surface(
                        color = ErrorRedBg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = privateError,
                                fontSize = 12.sp,
                                color = ErrorRed,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = onClearPrivateError,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Dismiss error",
                                    tint = ErrorRed,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                if (isPrivateUnit) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                val unitToLaunch = activeUnit
                                selectedUnitNumberForSheet = null
                                onStartUnitShadowing(unitToLaunch)
                            },
                            enabled = activeUnit.words.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = CatlanguBlue),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("btn_sheet_start_shadowing")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Practice (${activeUnit.words.size})",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                editingPrivateSentence = null
                                showPrivateEditorDialog = true
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("btn_add_private_sentence")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = CatlanguBlueDark,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "إضافة",
                                fontWeight = FontWeight.Bold,
                                color = CatlanguBlueDark,
                                fontSize = 14.sp
                            )
                        }
                    }
                } else {
                    Button(
                        onClick = {
                            val unitToLaunch = activeUnit
                            selectedUnitNumberForSheet = null
                            onStartUnitShadowing(unitToLaunch)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CatlanguBlue),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("btn_sheet_start_shadowing")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Start Practice (${activeUnit.words.size} Words)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }

                HorizontalDivider(color = Color(0xFFF1F5F9))

                if (isPrivateUnit && activeUnit.words.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "قائمتك اليومية فارغة حالياً",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = SlateTextPrimary
                        )
                        Text(
                            text = "أضف جملة ألمانية مع ترجمتها للتدرب عليها بالصوت الاحترافي.",
                            fontSize = 13.sp,
                            color = SlateTextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(350.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(activeUnit.words, key = { idx, w -> "${w.id}_$idx" }) { _, item ->
                            val isDone = item.id in completedWordIds
                            val isSaved = item.id in savedWordIds
                            val matchingPrivateDoc = if (isPrivateUnit) {
                                privateSentences.firstOrNull { it.stableWordId.toInt() == item.id }
                            } else null

                            Surface(
                                color = if (isDone) Color(0xFFF0FDF4) else Color(0xFFF8FAFC),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        1.dp,
                                        if (isDone) Color(0xFFBBF7D0) else SlateBorder,
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        selectedUnitNumberForSheet = null
                                        onStartWordShadowing(item)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    WordVisualArtwork(
                                        word = item.word,
                                        targetWord = item.targetWord,
                                        exampleSentence = item.exampleSentence,
                                        article = item.article,
                                        arabicTranslation = item.arabicTranslation,
                                        size = 44.dp,
                                        cornerRadius = 12.dp
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = if (isPrivateUnit) item.exampleSentence else item.word,
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = SlateTextPrimary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (isDone) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Done",
                                                    tint = SuccessGreen,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = item.arabicTranslation,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = CatlanguBlue,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (!isPrivateUnit && item.article.isNotEmpty()) {
                                            ArticleBadge(article = item.article)
                                        }
                                        if (!isPrivateUnit) {
                                            Text(
                                                text = item.exampleSentence,
                                                fontSize = 12.sp,
                                                color = SlateTextSecondary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        } else if (item.word.isNotBlank() && item.word != item.exampleSentence) {
                                            Text(
                                                text = "التركيز: ${item.word}",
                                                fontSize = 12.sp,
                                                color = SlateTextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                onSpeakText(
                                                    if (isPrivateUnit) item.exampleSentence else item.word
                                                )
                                            },
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.VolumeUp,
                                                contentDescription = "Listen",
                                                tint = CatlanguBlue,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        if (isPrivateUnit && matchingPrivateDoc != null) {
                                            IconButton(
                                                onClick = {
                                                    editingPrivateSentence = matchingPrivateDoc
                                                    showPrivateEditorDialog = true
                                                },
                                                modifier = Modifier.size(40.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Edit,
                                                    contentDescription = "Edit sentence",
                                                    tint = SlateTextSecondary,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = { deletingPrivateSentence = matchingPrivateDoc },
                                                modifier = Modifier.size(40.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.DeleteOutline,
                                                    contentDescription = "Delete sentence",
                                                    tint = ErrorRed,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                        } else {
                                            IconButton(
                                                onClick = { onToggleSaveWord(item.id) },
                                                modifier = Modifier.size(40.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                                    contentDescription = "Save word",
                                                    tint = if (isSaved) CatlanguBlue else SlateTextMuted,
                                                    modifier = Modifier.size(20.dp)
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
    }

    if (showPrivateEditorDialog) {
        val targetEdit = editingPrivateSentence
        PrivateDailySentenceEditorDialog(
            initialSentence = targetEdit,
            isSaving = isPrivateSaving,
            onDismiss = {
                showPrivateEditorDialog = false
                editingPrivateSentence = null
            },
            onConfirmSave = { german, arabic, focus ->
                if (targetEdit == null) {
                    onAddPrivateSentence(german, arabic, focus) {
                        showPrivateEditorDialog = false
                    }
                } else {
                    onUpdatePrivateSentence(targetEdit.id, german, arabic, focus) {
                        showPrivateEditorDialog = false
                        editingPrivateSentence = null
                    }
                }
            }
        )
    }

    val pendingDelete = deletingPrivateSentence
    if (pendingDelete != null) {
        DeletePrivateSentenceConfirmDialog(
            sentence = pendingDelete,
            isSaving = isPrivateSaving,
            onDismiss = { deletingPrivateSentence = null },
            onConfirmDelete = {
                onDeletePrivateSentence(pendingDelete.id) {
                    deletingPrivateSentence = null
                }
            }
        )
    }
}

@Composable
private fun PrivateDailyUnitSpotlightCard(
    unit: CurriculumUnit,
    completedWordIds: Set<Int>,
    onOpenSheet: () -> Unit,
    onStartPractice: () -> Unit
) {
    val totalCount = unit.words.size
    val completedCount = unit.words.count { it.id in completedWordIds }
    val progressFraction = if (totalCount > 0) {
        (completedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        color = Color.White,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.5.dp, Color(0xFFBFDBFE), RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpenSheet)
            .testTag("card_private_daily_unit")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color(0xFFF8FBFF), Color(0xFFEFF6FF))
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color(0xFFFEF3C7),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Private unit",
                            tint = Color(0xFF92400E),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "خاص بك فقط • Private",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF92400E)
                        )
                    }
                }

                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.border(1.dp, SlateBorder, RoundedCornerShape(10.dp))
                ) {
                    Text(
                        text = "$completedCount/$totalCount جملة",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = CatlanguBlueDark,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = unit.titleEnglish,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = SlateTextPrimary
                    )
                    Text(
                        text = "${unit.titleArabic} • ${unit.titleGerman}",
                        fontSize = 13.sp,
                        color = SlateTextSecondary
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Button(
                    onClick = onStartPractice,
                    enabled = totalCount > 0,
                    colors = ButtonDefaults.buttonColors(containerColor = CatlanguBlue),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("btn_private_daily_quick_start")
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "تدرب الآن",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progressFraction },
                color = if (completedCount == totalCount && totalCount > 0) SuccessGreen else CatlanguBlue,
                trackColor = Color(0xFFDBEAFE),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
        }
    }
}

@Composable
private fun WindingTopicNode(
    unit: CurriculumUnit,
    unitPercent: Int,
    earnedStars: Int,
    badgeCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isComplete = unitPercent >= 100
    val ringColor = if (isComplete) SuccessGreen else CatlanguBlue

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .testTag("unit_node_${unit.unitNumber}")
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(3) { starIndex ->
                val isEarned = starIndex < earnedStars
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = if (isEarned) Color(0xFFFACC15) else Color(0xFFE2E8F0),
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(96.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 4.5.dp.toPx()
                val inset = stroke / 2f
                drawArc(
                    color = Color(0xFFE2E8F0),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - stroke, size.height - stroke),
                    style = Stroke(width = stroke)
                )
                val arcSweep = when {
                    unitPercent > 0 -> 360f * (unitPercent / 100f)
                    unit.unitNumber == 1 -> 55f
                    else -> 0f
                }
                if (arcSweep > 0f) {
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = arcSweep,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - stroke, size.height - stroke),
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(78.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFEFF6FF)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(
                        id = unitIllustrationRes(
                            unitNumber = unit.unitNumber,
                            level = unit.level,
                            isCareerTrack = unit.isCareerTrack
                        )
                    ),
                    contentDescription = unit.titleEnglish,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(70.dp)
                        .clip(CircleShape)
                )
            }

            if (badgeCount > 0 && unit.unitNumber == 1) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-2).dp, y = 4.dp)
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEF4444))
                        .border(2.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$badgeCount",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = unit.titleEnglish,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = SlateTextPrimary,
            textAlign = TextAlign.Center
        )
        if (unit.isCareerTrack) {
            Text(
                text = unit.titleArabic,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = CatlanguBlueDark,
                textAlign = TextAlign.Center
            )
        }
    }
}
