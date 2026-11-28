package com.example.data

import android.content.Context
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

enum class CefrLevel(val code: String, val isLocked: Boolean, val subtitle: String) {
    A1("A1", false, "Beginner Basics • المستوى التأسيسي"),
    A2("A2", false, "Everyday German • الحياة اليومية"),
    B1("B1", false, "Intermediate • المستوى المتوسط"),
    B1_PLUS("B1+", false, "Upper Intermediate • متوسط متقدم"),
    B2("B2", false, "Fluent & Professional • مستوى متقدم")
}

data class CurriculumWord(
    val id: Int,
    val unitNumber: Int,
    val word: String,
    val article: String,
    val targetWord: String,
    val arabicTranslation: String,
    val germanDefinition: String,
    val arabicDefinition: String,
    val exampleSentence: String,
    val exampleArabic: String
)

data class CurriculumLesson(
    val lessonId: String,
    val unitNumber: Int,
    val lessonNumber: Int,
    val title: String,
    val words: List<CurriculumWord>
)

data class DialogueTurn(
    val speaker: String,
    val german: String,
    val arabic: String,
    val isUserTurn: Boolean,
    val options: List<String>
)

data class UnitDialogue(
    val unitNumber: Int,
    val title: String,
    val titleArabic: String,
    val turns: List<DialogueTurn>
)

data class CurriculumUnit(
    val level: CefrLevel,
    val unitNumber: Int,
    val titleGerman: String,
    val titleEnglish: String,
    val titleArabic: String,
    val dailySpeechPercent: Int,
    val tag: String,
    val words: List<CurriculumWord>,
    val lessons: List<CurriculumLesson>,
    val dialogue: UnitDialogue?,
    val isCareerTrack: Boolean = false
)

object CurriculumLoader {

    fun assetFileForLevel(level: CefrLevel): String = when (level) {
        CefrLevel.A1 -> "a1_units.json"
        CefrLevel.A2 -> "a2_units.json"
        CefrLevel.B1 -> "b1_units.json"
        CefrLevel.B1_PLUS -> "b1_plus_units.json"
        CefrLevel.B2 -> "b2_units.json"
    }

    fun loadUnitsForLevel(context: Context, level: CefrLevel): List<CurriculumUnit> {
        val assetName = assetFileForLevel(level)
        return try {
            val jsonText = context.assets.open(assetName).bufferedReader().use { it.readText() }
            val parsed = parseUnitsFromJson(jsonText, level)
            if (parsed.isNotEmpty() || level != CefrLevel.A2) parsed else getA2PreviewUnits()
        } catch (e: Exception) {
            android.util.Log.e("CurriculumLoader", "Error loading $assetName: ${e.message}")
            if (level == CefrLevel.A2) getA2PreviewUnits() else emptyList()
        }
    }

    fun loadA1Units(context: Context): List<CurriculumUnit> {
        return loadUnitsForLevel(context, CefrLevel.A1)
    }

    fun loadCareerUnits(context: Context): List<CurriculumUnit> {
        return try {
            val jsonText = context.assets.open("career_units.json").bufferedReader().use { it.readText() }
            parseUnitsFromJson(jsonText, CefrLevel.B1, isCareerTrack = true)
        } catch (e: Exception) {
            android.util.Log.e("CurriculumLoader", "Error loading career_units.json: ${e.message}")
            emptyList()
        }
    }

    private data class JsonUnitsRoot(val units: List<JsonUnitDto> = emptyList())
    private data class JsonUnitDto(
        val unitNumber: Int = 1,
        val titleGerman: String = "",
        val titleEnglish: String = "",
        val titleArabic: String = "",
        val dailySpeechPercent: Int = 0,
        val tag: String = "Type & Speak",
        val words: List<JsonWordDto> = emptyList(),
        val dialogue: JsonDialogueDto? = null
    )
    private data class JsonWordDto(
        val id: Int = 0,
        val word: String = "",
        val article: String = "",
        val targetWord: String = "",
        val arabicTranslation: String = "",
        val germanDefinition: String = "",
        val arabicDefinition: String = "",
        val exampleSentence: String = "",
        val exampleArabic: String = ""
    )
    private data class JsonDialogueDto(
        val title: String = "",
        val titleArabic: String = "",
        val turns: List<JsonTurnDto> = emptyList()
    )
    private data class JsonTurnDto(
        val speaker: String = "",
        val german: String = "",
        val arabic: String = "",
        val isUserTurn: Boolean = false,
        val options: List<String> = emptyList()
    )

    private val moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    internal fun parseUnitsFromJson(
        jsonText: String,
        level: CefrLevel,
        isCareerTrack: Boolean = false
    ): List<CurriculumUnit> {
        val root = moshi.adapter(JsonUnitsRoot::class.java).fromJson(jsonText) ?: return emptyList()
        return root.units.map { u ->
            val words = u.words.map { w ->
                CurriculumWord(
                    id = w.id,
                    unitNumber = u.unitNumber,
                    word = w.word,
                    article = w.article,
                    targetWord = w.targetWord,
                    arabicTranslation = w.arabicTranslation,
                    germanDefinition = w.germanDefinition,
                    arabicDefinition = w.arabicDefinition,
                    exampleSentence = w.exampleSentence,
                    exampleArabic = w.exampleArabic
                )
            }
            val prefix = if (isCareerTrack) "CAREER" else level.code
            val lessons = words.chunked(5).mapIndexed { lessonIdx, chunk ->
                CurriculumLesson(
                    lessonId = "${prefix}_u${u.unitNumber}_l${lessonIdx + 1}",
                    unitNumber = u.unitNumber,
                    lessonNumber = lessonIdx + 1,
                    title = "Lektion ${lessonIdx + 1}",
                    words = chunk
                )
            }
            val dialogue = u.dialogue?.let { d ->
                UnitDialogue(
                    unitNumber = u.unitNumber,
                    title = d.title,
                    titleArabic = d.titleArabic,
                    turns = d.turns.map { t ->
                        DialogueTurn(
                            speaker = t.speaker,
                            german = t.german,
                            arabic = t.arabic,
                            isUserTurn = t.isUserTurn,
                            options = t.options
                        )
                    }
                )
            }
            CurriculumUnit(
                level = level,
                unitNumber = u.unitNumber,
                titleGerman = u.titleGerman,
                titleEnglish = u.titleEnglish,
                titleArabic = u.titleArabic,
                dailySpeechPercent = u.dailySpeechPercent,
                tag = u.tag,
                words = words,
                lessons = lessons,
                dialogue = dialogue,
                isCareerTrack = isCareerTrack
            )
        }
    }

    fun getA2PreviewUnits(): List<CurriculumUnit> {
        val unit1Words = listOf(
            CurriculumWord(
                id = 601,
                unitNumber = 1,
                word = "der Bahnhof",
                article = "der",
                targetWord = "Bahnhof",
                arabicTranslation = "محطة القطار",
                germanDefinition = "Ein großer Ort, wo Züge ankommen und abfahren.",
                arabicDefinition = "المكان الذي تنطلق منه وتصل إليه القطارات",
                exampleSentence = "Der Bahnhof liegt direkt im Zentrum.",
                exampleArabic = "محطة القطار تقع في وسط المدينة مباشرة."
            ),
            CurriculumWord(
                id = 602,
                unitNumber = 1,
                word = "die Fahrkarte",
                article = "die",
                targetWord = "Fahrkarte",
                arabicTranslation = "تذكرة السفر",
                germanDefinition = "Ein Ticket für Bus, Bahn oder Zug.",
                arabicDefinition = "بطاقة مدفوعة لركوب الحافلة أو القطار",
                exampleSentence = "Ich kaufe eine Fahrkarte am Automat.",
                exampleArabic = "أشتري تذكرة سفر من الآلة."
            ),
            CurriculumWord(
                id = 603,
                unitNumber = 1,
                word = "das Gepäck",
                article = "das",
                targetWord = "Gepäck",
                arabicTranslation = "الأمتعة",
                germanDefinition = "Koffer und Taschen, die man auf Reisen mitnimmt.",
                arabicDefinition = "الحقائب والأغراض التي نحملها في السفر",
                exampleSentence = "Mein Gepäck steht neben der Tür.",
                exampleArabic = "أمتعتي موضوعة بجانب الباب."
            ),
            CurriculumWord(
                id = 604,
                unitNumber = 1,
                word = "umsteigen",
                article = "",
                targetWord = "umsteigen",
                arabicTranslation = "يبدل القطار / المواصلات",
                germanDefinition = "Aus einem Zug aussteigen und in einen anderen gehen.",
                arabicDefinition = "النزول من وسيلة نقل وركوب أخرى لإكمال الرحلة",
                exampleSentence = "In Köln müssen wir einmal umsteigen.",
                exampleArabic = "في كولن يجب علينا تبديل القطار مرة واحدة."
            ),
            CurriculumWord(
                id = 605,
                unitNumber = 1,
                word = "die Verspätung",
                article = "die",
                targetWord = "Verspätung",
                arabicTranslation = "التأخير",
                germanDefinition = "Wenn ein Zug oder Bus später als geplant kommt.",
                arabicDefinition = "وصول الحافلة أو القطار بعد الموعد المحدد",
                exampleSentence = "Der Zug hat heute zehn Minuten Verspätung.",
                exampleArabic = "القطار متأخر عشر دقائق اليوم."
            )
        )

        val unit2Words = listOf(
            CurriculumWord(
                id = 701,
                unitNumber = 2,
                word = "der Beruf",
                article = "der",
                targetWord = "Beruf",
                arabicTranslation = "المهنة",
                germanDefinition = "Die Arbeit, die jemand gelernt hat und regelmäßig macht.",
                arabicDefinition = "العمل أو الوظيفة التي يزاولها الشخص",
                exampleSentence = "Was sind Sie von Beruf?",
                exampleArabic = "ما هي مهنتك؟"
            ),
            CurriculumWord(
                id = 702,
                unitNumber = 2,
                word = "das Büro",
                article = "das",
                targetWord = "Büro",
                arabicTranslation = "المكتب",
                germanDefinition = "Ein Raum mit Computern, in dem man arbeitet.",
                arabicDefinition = "مكان للعمل الإداري والمكتبي",
                exampleSentence = "Ich arbeite von neun bis fünf im Büro.",
                exampleArabic = "أعمل من التاسعة إلى الخامسة في المكتب."
            ),
            CurriculumWord(
                id = 703,
                unitNumber = 2,
                word = "der Termin",
                article = "der",
                targetWord = "Termin",
                arabicTranslation = "الموعد",
                germanDefinition = "Ein festes Datum und eine feste Uhrzeit für ein Treffen.",
                arabicDefinition = "تاريخ ووقت محدد للقاء أو عمل",
                exampleSentence = "Ich habe morgen einen wichtigen Termin.",
                exampleArabic = "لدي غداً موعد مهم."
            ),
            CurriculumWord(
                id = 704,
                unitNumber = 2,
                word = "die Erfahrung",
                article = "die",
                targetWord = "Erfahrung",
                arabicTranslation = "الخبرة",
                germanDefinition = "Wissen und Können aus früherer Arbeit.",
                arabicDefinition = "المهارة المكتسبة من الممارسة السابقة",
                exampleSentence = "Sie hat viel Erfahrung als Lehrerin.",
                exampleArabic = "لديها خبرة كبيرة كمعلمة."
            ),
            CurriculumWord(
                id = 705,
                unitNumber = 2,
                word = "unterschreiben",
                article = "",
                targetWord = "unterschreiben",
                arabicTranslation = "يوقّع",
                germanDefinition = "Seinen Namen unter ein Dokument setzen.",
                arabicDefinition = "كتابة التوقيع على وثيقة أو عقد",
                exampleSentence = "Bitte unterschreiben Sie hier unten.",
                exampleArabic = "من فضلك وقّع هنا في الأسفل."
            )
        )

        return listOf(
            CurriculumUnit(
                level = CefrLevel.A2,
                unitNumber = 1,
                titleGerman = "Reisen & Verkehr",
                titleEnglish = "Travel & Transport",
                titleArabic = "السفر والمواصلات",
                dailySpeechPercent = 11,
                tag = "Type & Speak",
                words = unit1Words,
                lessons = listOf(
                    CurriculumLesson("A2_u1_l1", 1, 1, "Bahnhof & Tickets", unit1Words)
                ),
                dialogue = UnitDialogue(
                    unitNumber = 1,
                    title = "Am Bahnhof",
                    titleArabic = "في محطة القطار",
                    turns = listOf(
                        DialogueTurn(
                            speaker = "Reisender",
                            german = "Entschuldigung, fährt dieser Zug nach München?",
                            arabic = "عفواً، هل يتجه هذا القطار إلى ميونخ؟",
                            isUserTurn = false,
                            options = emptyList()
                        ),
                        DialogueTurn(
                            speaker = "Du",
                            german = "Ja, aber in Nürnberg müssen wir umsteigen.",
                            arabic = "نعم، لكن في نورنبرغ يجب علينا تبديل القطار.",
                            isUserTurn = true,
                            options = listOf(
                                "Ja, aber in Nürnberg müssen wir umsteigen.",
                                "Mein Büro ist kalt.",
                                "Ich möchte Käse."
                            )
                        )
                    )
                )
            ),
            CurriculumUnit(
                level = CefrLevel.A2,
                unitNumber = 2,
                titleGerman = "Arbeit & Beruf",
                titleEnglish = "Work & Career",
                titleArabic = "العمل والمهنة",
                dailySpeechPercent = 10,
                tag = "Type & Speak",
                words = unit2Words,
                lessons = listOf(
                    CurriculumLesson("A2_u2_l1", 2, 1, "Büro & Termine", unit2Words)
                ),
                dialogue = UnitDialogue(
                    unitNumber = 2,
                    title = "Im Büro",
                    titleArabic = "في المكتب",
                    turns = listOf(
                        DialogueTurn(
                            speaker = "Kollegin",
                            german = "Haben wir heute noch einen Termin?",
                            arabic = "هل لدينا موعد آخر اليوم؟",
                            isUserTurn = false,
                            options = emptyList()
                        ),
                        DialogueTurn(
                            speaker = "Du",
                            german = "Ja, um vierzehn Uhr im Büro.",
                            arabic = "نعم، في الساعة الثانية بعد الظهر في المكتب.",
                            isUserTurn = true,
                            options = listOf(
                                "Ja, um vierzehn Uhr im Büro.",
                                "Der Apfel ist rot.",
                                "Gute Nacht!"
                            )
                        )
                    )
                )
            )
        )
    }
}
