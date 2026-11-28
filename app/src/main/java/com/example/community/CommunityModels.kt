package com.example.community

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ErrorRedBg
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenBg

enum class DiffOp {
    EQUAL,
    REMOVED,
    ADDED
}

data class DiffSegment(
    val text: String,
    val op: DiffOp
)

object InlineDiffBuilder {

    fun computeDiff(original: String, corrected: String): List<DiffSegment> {
        val origTokens = original.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        val corrTokens = corrected.trim().split(Regex("\\s+")).filter { it.isNotBlank() }

        val m = origTokens.size
        val n = corrTokens.size
        val dp = Array(m + 1) { IntArray(n + 1) }

        for (i in m - 1 downTo 0) {
            for (j in n - 1 downTo 0) {
                dp[i][j] = if (origTokens[i] == corrTokens[j]) {
                    1 + dp[i + 1][j + 1]
                } else {
                    maxOf(dp[i + 1][j], dp[i][j + 1])
                }
            }
        }

        val segments = mutableListOf<DiffSegment>()
        var i = 0
        var j = 0
        while (i < m && j < n) {
            if (origTokens[i] == corrTokens[j]) {
                segments.add(DiffSegment(origTokens[i], DiffOp.EQUAL))
                i++
                j++
            } else if (dp[i + 1][j] >= dp[i][j + 1]) {
                segments.add(DiffSegment(origTokens[i], DiffOp.REMOVED))
                i++
            } else {
                segments.add(DiffSegment(corrTokens[j], DiffOp.ADDED))
                j++
            }
        }
        while (i < m) {
            segments.add(DiffSegment(origTokens[i], DiffOp.REMOVED))
            i++
        }
        while (j < n) {
            segments.add(DiffSegment(corrTokens[j], DiffOp.ADDED))
            j++
        }
        return segments
    }

    fun buildAnnotatedDiff(original: String, corrected: String): AnnotatedString {
        val segments = computeDiff(original, corrected)
        return buildAnnotatedString {
            segments.forEachIndexed { index, segment ->
                if (index > 0) append(" ")
                when (segment.op) {
                    DiffOp.EQUAL -> withStyle(
                        SpanStyle(color = SlateTextPrimary, fontWeight = FontWeight.Medium)
                    ) {
                        append(segment.text)
                    }
                    DiffOp.REMOVED -> withStyle(
                        SpanStyle(
                            color = ErrorRed,
                            background = ErrorRedBg,
                            textDecoration = TextDecoration.LineThrough,
                            fontWeight = FontWeight.SemiBold
                        )
                    ) {
                        append(segment.text)
                    }
                    DiffOp.ADDED -> withStyle(
                        SpanStyle(
                            color = SuccessGreen,
                            background = SuccessGreenBg,
                            fontWeight = FontWeight.Bold
                        )
                    ) {
                        append(segment.text)
                    }
                }
            }
        }
    }
}

data class SentenceCorrection(
    val id: String,
    val reviewerName: String,
    val reviewerFlag: String,
    val originalSentence: String,
    val suggestedSentence: String,
    val note: String,
    val timeAgo: String
)

data class CommunityComment(
    val id: String,
    val authorName: String,
    val authorLocation: String,
    val timeAgo: String,
    val germanText: String,
    val corrections: List<SentenceCorrection> = emptyList()
)

data class CommunityPost(
    val id: String,
    val authorName: String,
    val authorLocation: String,
    val cefrLevel: String,
    val timeAgo: String,
    val germanText: String,
    val arabicTranslation: String,
    val isVoiceNote: Boolean = false,
    val voiceDurationSec: Int = 0,
    val helpfulCount: Int = 0,
    val isHelpfulByMe: Boolean = false,
    val corrections: List<SentenceCorrection> = emptyList(),
    val comments: List<CommunityComment> = emptyList()
)

object CommunitySeedData {
    val samplePosts: List<CommunityPost> = listOf(
        CommunityPost(
            id = "post_1",
            authorName = "Youssef El Amrani",
            authorLocation = "Casablanca, Morocco 🇲🇦",
            cefrLevel = "A1",
            timeAgo = "2h ago",
            germanText = "Ich gehe morgen in die Supermarkt und kaufe Brot und Kaffee.",
            arabicTranslation = "سأذهب غداً إلى السوبرماركت وأشتري خبزاً وقهوة.",
            isVoiceNote = false,
            helpfulCount = 14,
            corrections = listOf(
                SentenceCorrection(
                    id = "corr_1",
                    reviewerName = "Lina Weber",
                    reviewerFlag = "🇩🇪",
                    originalSentence = "Ich gehe morgen in die Supermarkt und kaufe Brot und Kaffee.",
                    suggestedSentence = "Ich gehe morgen in den Supermarkt und kaufe Brot und Kaffee.",
                    note = "Supermarkt is masculine (der Supermarkt). After 'in' + movement (wohin?), use Akkusativ: 'in den Supermarkt'.",
                    timeAgo = "1h ago"
                )
            ),
            comments = listOf(
                CommunityComment(
                    id = "comm_1",
                    authorName = "Salma Benali",
                    authorLocation = "Rabat, Morocco 🇲🇦",
                    timeAgo = "45m ago",
                    germanText = "Danke Lina! Diese Regel hilft mir auch sehr."
                )
            )
        ),
        CommunityPost(
            id = "post_2",
            authorName = "Salma Benali",
            authorLocation = "Rabat, Morocco 🇲🇦",
            cefrLevel = "A1",
            timeAgo = "4h ago",
            germanText = "Hallo zusammen! Ich lerne jeden Morgen zwanzig Minuten Deutsch mit meinem Kaffee.",
            arabicTranslation = "مرحباً جميعاً! أتعلم الألمانية كل صباح لمدة عشرين دقيقة مع قهوتي.",
            isVoiceNote = true,
            voiceDurationSec = 9,
            helpfulCount = 21,
            comments = listOf(
                CommunityComment(
                    id = "comm_2",
                    authorName = "Tariq Ziani",
                    authorLocation = "Tangier, Morocco 🇲🇦",
                    timeAgo = "3h ago",
                    germanText = "Sehr klare Aussprache! Ich lerne auch am Morgen."
                )
            )
        ),
        CommunityPost(
            id = "post_3",
            authorName = "Kareem Mansour",
            authorLocation = "Cairo, Egypt 🇪🇬",
            cefrLevel = "A2",
            timeAgo = "6h ago",
            germanText = "Gestern ich habe einen Termin beim Arzt gemacht, weil ich hatte Kopfschmerzen.",
            arabicTranslation = "أمس حجزت موعداً عند الطبيب لأنني كنت أعاني من صداع.",
            isVoiceNote = false,
            helpfulCount = 9
        ),
        CommunityPost(
            id = "post_4",
            authorName = "Amina Chraibi",
            authorLocation = "Marrakech, Morocco 🇲🇦",
            cefrLevel = "A1",
            timeAgo = "1d ago",
            germanText = "Meine Familie wohnt in Marrakesch, aber ich möchte nächstes Jahr in Deutschland arbeiten.",
            arabicTranslation = "عائلتي تعيش في مراكش، لكنني أريد العمل في ألمانيا العام القادم.",
            isVoiceNote = false,
            helpfulCount = 27
        ),
        CommunityPost(
            id = "post_5",
            authorName = "Nadia Haddad",
            authorLocation = "Amman, Jordan 🇯🇴",
            cefrLevel = "A2",
            timeAgo = "1d ago",
            germanText = "Entschuldigung, können Sie bitte langsamer sprechen? Ich verstehe nicht alles.",
            arabicTranslation = "عفواً، هل يمكنك التحدث ببطء أكثر من فضلك؟ لا أفهم كل شيء.",
            isVoiceNote = true,
            voiceDurationSec = 11,
            helpfulCount = 19
        )
    )
}
