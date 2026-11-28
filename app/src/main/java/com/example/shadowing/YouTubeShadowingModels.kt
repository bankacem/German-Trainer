package com.example.shadowing

data class SubtitleLine(
    val id: Int,
    val startSec: Int,
    val endSec: Int,
    val germanText: String,
    val arabicText: String
)

data class CuratedGermanClip(
    val id: String,
    val title: String,
    val titleArabic: String,
    val level: String,
    val topicTag: String,
    val videoId: String,
    val durationLabel: String,
    val subtitles: List<SubtitleLine>
)

object YouTubeUrlParser {

    private val videoIdRegex = Regex("^[A-Za-z0-9_-]{11}$")

    fun extractVideoId(rawInput: String): String? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return null

        if (videoIdRegex.matches(trimmed)) {
            return trimmed
        }

        // Standard watch?v=VIDEO_ID
        val watchMatch = Regex("[?&]v=([A-Za-z0-9_-]{11})").find(trimmed)
        if (watchMatch != null) {
            return watchMatch.groupValues[1]
        }

        // Short youtu.be/VIDEO_ID, /shorts/VIDEO_ID, /embed/VIDEO_ID, /live/VIDEO_ID
        val pathMatch = Regex(
            "(?:youtu\\.be/|youtube\\.com/(?:shorts|embed|live|v)/)([A-Za-z0-9_-]{11})"
        ).find(trimmed)
        if (pathMatch != null) {
            return pathMatch.groupValues[1]
        }

        return null
    }

    fun formatTimestamp(seconds: Int): String {
        val safe = seconds.coerceAtLeast(0)
        val mins = safe / 60
        val secs = safe % 60
        return "%d:%02d".format(mins, secs)
    }

    fun parseManualTranscriptLines(
        rawTranscript: String,
        defaultIntervalSeconds: Int = 5
    ): List<SubtitleLine> {
        val lines = rawTranscript
            .lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }

        var runningStart = 0
        return lines.mapIndexed { index, rawLine ->
            // Optional leading timestamp like "0:12 | Hallo!" or "[0:12] Hallo!"
            val tsMatch = Regex("^\\[?(\\d{1,2}):(\\d{2})]?\\s*[|-]?\\s*(.+)$").find(rawLine)
            val start = if (tsMatch != null) {
                val m = tsMatch.groupValues[1].toIntOrNull() ?: 0
                val s = tsMatch.groupValues[2].toIntOrNull() ?: 0
                m * 60 + s
            } else {
                runningStart
            }
            val sentenceText = tsMatch?.groupValues?.get(3)?.trim() ?: rawLine
            val end = start + defaultIntervalSeconds
            runningStart = end
            SubtitleLine(
                id = index + 1,
                startSec = start,
                endSec = end,
                germanText = sentenceText,
                arabicText = ""
            )
        }
    }
}

object CuratedGermanClipsRepository {
    val clips: List<CuratedGermanClip> = listOf(
        CuratedGermanClip(
            id = "a1_morning_coffee",
            title = "Im Café & Begrüßung (Everyday A1)",
            titleArabic = "في المقهى والتحية اليومية",
            level = "A1",
            topicTag = "Café & Small Talk",
            videoId = "4-eDoThe6qo",
            durationLabel = "3:20",
            subtitles = listOf(
                SubtitleLine(1, 0, 6, "Guten Morgen! Wie geht es Ihnen heute?", "صباح الخير! كيف حالكم اليوم؟"),
                SubtitleLine(2, 6, 12, "Mir geht es gut, danke. Und Ihnen?", "أنا بخير، شكراً. وحضرتك؟"),
                SubtitleLine(3, 12, 18, "Ich möchte bitte einen Kaffee mit Milch.", "أريد قهوة بالحليب من فضلك."),
                SubtitleLine(4, 18, 25, "Möchten Sie den Kaffee hier trinken oder mitnehmen?", "هل تود شرب القهوة هنا أم أخذها معك؟"),
                SubtitleLine(5, 25, 32, "Zum Mitnehmen, bitte. Was kostet das?", "سفري من فضلك. كم يكلف هذا؟"),
                SubtitleLine(6, 32, 39, "Das macht drei Euro fünfzig. Vielen Dank!", "المبلغ ثلاثة يورو وخمسون سنتاً. شكراً جزيلاً!")
            )
        ),
        CuratedGermanClip(
            id = "a1_self_intro",
            title = "Sich vorstellen in Berlin",
            titleArabic = "التعريف بالنفس في برلين",
            level = "A1",
            topicTag = "Introduction",
            videoId = "S8d-h04L4w8",
            durationLabel = "4:05",
            subtitles = listOf(
                SubtitleLine(1, 2, 8, "Hallo! Ich heiße Anna und komme aus Deutschland.", "مرحباً! اسمي آنا وأنا من ألمانيا."),
                SubtitleLine(2, 8, 15, "Ich wohne seit zwei Jahren in Berlin.", "أعيش في برلين منذ سنتين."),
                SubtitleLine(3, 15, 22, "Ich spreche Deutsch, Englisch und ein bisschen Arabisch.", "أتحدث الألمانية والإنجليزية وقليلاً من العربية."),
                SubtitleLine(4, 22, 29, "Am Wochenende treffe ich gern meine Freunde.", "في عطلة نهاية الأسبوع أحب لقاء أصدقائي."),
                SubtitleLine(5, 29, 36, "Woher kommst du und was machst du beruflich?", "من أين أنت وماذا تعمل؟")
            )
        ),
        CuratedGermanClip(
            id = "a2_doctor_visit",
            title = "Termin beim Hausarzt",
            titleArabic = "موعد عند الطبيب",
            level = "A2",
            topicTag = "Doctor & Health",
            videoId = "p2N1r3wI6uM",
            durationLabel = "3:45",
            subtitles = listOf(
                SubtitleLine(1, 0, 7, "Guten Tag! Ich habe heute um zehn Uhr einen Termin.", "نهارك سعيد! لدي موعد اليوم في الساعة العاشرة."),
                SubtitleLine(2, 7, 14, "Haben Sie Ihre Gesundheitskarte dabei?", "هل معك بطاقة التأمين الصحي الخاصة بك؟"),
                SubtitleLine(3, 14, 21, "Ja, hier bitte. Ich habe seit zwei Tagen Halsschmerzen.", "نعم، تفضل. أعاني من ألم في الحلق منذ يومين."),
                SubtitleLine(4, 21, 28, "Nehmen Sie bitte im Wartezimmer Platz.", "تفضل بالجلوس في غرفة الانتظار."),
                SubtitleLine(5, 28, 36, "Der Arzt ruft Sie gleich auf.", "سيناديك الطبيب حالاً.")
            )
        ),
        CuratedGermanClip(
            id = "a2_train_station",
            title = "Am Bahnhof & Weg fragen",
            titleArabic = "في محطة القطار والسؤال عن الطريق",
            level = "A2",
            topicTag = "Travel & City",
            videoId = "u5e9n8P_h1E",
            durationLabel = "2:55",
            subtitles = listOf(
                SubtitleLine(1, 0, 6, "Entschuldigung, fährt dieser Zug nach München?", "عفواً، هل يتجه هذا القطار إلى ميونخ؟"),
                SubtitleLine(2, 6, 13, "Nein, der Zug nach München fährt auf Gleis vier.", "لا، القطار المتجه إلى ميونخ ينطلق من الرصيف الرابع."),
                SubtitleLine(3, 13, 20, "Gehen Sie hier rechts und dann die Treppe hinunter.", "اذهب هنا يميناً ثم انزل الدرج."),
                SubtitleLine(4, 20, 27, "Wie lange dauert die Fahrt ungefähr?", "كم تستغرق الرحلة تقريباً؟"),
                SubtitleLine(5, 27, 34, "Ungefähr eine Stunde und zwanzig Minuten.", "حوالي ساعة وعشرين دقيقة.")
            )
        )
    )
}
