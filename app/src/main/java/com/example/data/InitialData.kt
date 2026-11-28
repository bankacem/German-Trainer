package com.example.data

import com.example.data.local.SentenceEntity
import com.example.data.local.WordEntity

object InitialData {

    fun getDefaultWords(): List<WordEntity> = listOf(
        WordEntity(id = 1, german = "der Apfel", arabicPronunciation = "دِيرْ أَبْفِلْ", arabicMeaning = "تفاحة", article = "der"),
        WordEntity(id = 2, german = "der Bus", arabicPronunciation = "دِيرْ بُوسْ", arabicMeaning = "حافلة", article = "der"),
        WordEntity(id = 3, german = "Danke", arabicPronunciation = "دَانْكِهْ", arabicMeaning = "شكراً", article = ""),
        WordEntity(id = 4, german = "bitte", arabicPronunciation = "بِتِّهْ", arabicMeaning = "من فضلك", article = ""),
        WordEntity(id = 5, german = "Gerne", arabicPronunciation = "گِيرْنِهْ", arabicMeaning = "بكل سرور", article = ""),
        WordEntity(id = 6, german = "das Geld", arabicPronunciation = "دَاسْ گِيلْتْ", arabicMeaning = "مال", article = "das"),
        WordEntity(id = 7, german = "das Haus", arabicPronunciation = "دَاسْ هَاوْسْ", arabicMeaning = "منزل", article = "das"),
        WordEntity(id = 8, german = "die Gabel", arabicPronunciation = "دِي گَابِلْ", arabicMeaning = "شوكة", article = "die"),
        WordEntity(id = 9, german = "das Leben / leben", arabicPronunciation = "دَاسْ لِيبِنْ / لِيبِنْ", arabicMeaning = "الحياة / يعيش", article = "das"),
        WordEntity(id = 10, german = "kochen", arabicPronunciation = "كُوخِنْ", arabicMeaning = "يطبخ", article = ""),
        WordEntity(id = 11, german = "Putzen", arabicPronunciation = "پُوتْسِنْ", arabicMeaning = "ينظف", article = ""),
        WordEntity(id = 12, german = "Essen", arabicPronunciation = "إِسِّنْ", arabicMeaning = "يأكل", article = ""),
        WordEntity(id = 13, german = "das Obst", arabicPronunciation = "دَاسْ أُوبْسْتْ", arabicMeaning = "فاكهة", article = "das"),
        WordEntity(id = 14, german = "die Dose", arabicPronunciation = "دِي دُوزِهْ", arabicMeaning = "علبة", article = "die"),
        WordEntity(id = 15, german = "die Qualle", arabicPronunciation = "دِي كْڤَالِهْ", arabicMeaning = "قنديل البحر", article = "die"),
        WordEntity(id = 16, german = "die Qualität", arabicPronunciation = "دِي كْڤَالِيتِيتْ", arabicMeaning = "جودة", article = "die"),
        WordEntity(id = 17, german = "der Regen", arabicPronunciation = "دِيرْ رِيگِنْ", arabicMeaning = "مطر", article = "der"),
        WordEntity(id = 18, german = "Rot", arabicPronunciation = "رُوتْ", arabicMeaning = "أحمر", article = ""),
        WordEntity(id = 19, german = "die Suppe", arabicPronunciation = "دِي زُوپِّهْ", arabicMeaning = "حساء", article = "die"),
        WordEntity(id = 20, german = "das Tier", arabicPronunciation = "دَاسْ تِيرْ", arabicMeaning = "حيوان", article = "das"),
        WordEntity(id = 21, german = "der Zug", arabicPronunciation = "دِيرْ تْسُوگْ", arabicMeaning = "قطار", article = "der"),
        WordEntity(id = 22, german = "das Land", arabicPronunciation = "دَاسْ لَانْتْ", arabicMeaning = "دولة / بلد", article = "das"),
        WordEntity(id = 23, german = "der Morgen", arabicPronunciation = "دِيرْ مُورْگِنْ", arabicMeaning = "صباح", article = "der"),
        WordEntity(id = 24, german = "die Nacht", arabicPronunciation = "دِي نَاخْتْ", arabicMeaning = "ليل", article = "die"),
        WordEntity(id = 25, german = "das Kleid", arabicPronunciation = "دَاسْ كْلَايْتْ", arabicMeaning = "فستان", article = "das"),
        WordEntity(id = 26, german = "der Journalist", arabicPronunciation = "دِيرْ يُورْنَالِيسْتْ", arabicMeaning = "صحفي", article = "der"),
        WordEntity(id = 27, german = "ja", arabicPronunciation = "يَا", arabicMeaning = "نعم", article = ""),
        WordEntity(id = 28, german = "der Vogel", arabicPronunciation = "دِيرْ فُوگِلْ", arabicMeaning = "طائر", article = "der"),
        WordEntity(id = 29, german = "das Wasser", arabicPronunciation = "دَاسْ ڤَاسَرْ", arabicMeaning = "ماء", article = "das"),
        WordEntity(id = 30, german = "die Hexe", arabicPronunciation = "دِي هِكْسِهْ", arabicMeaning = "ساحرة", article = "die"),
        WordEntity(id = 31, german = "Typisch", arabicPronunciation = "تُيبِيشْ", arabicMeaning = "نموذجي", article = ""),
        WordEntity(id = 32, german = "die Zeit", arabicPronunciation = "دِي تْسَايْتْ", arabicMeaning = "وقت", article = "die"),
        WordEntity(id = 33, german = "die Ärztin", arabicPronunciation = "دِي إيرْتْسْتِينْ", arabicMeaning = "طبيبة", article = "die"),
        WordEntity(id = 34, german = "böse", arabicPronunciation = "بُوزِهْ", arabicMeaning = "شرير / غاضب", article = ""),
        WordEntity(id = 35, german = "die Bücher", arabicPronunciation = "دِي بُيشَرْ", arabicMeaning = "كتب", article = "die"),
        WordEntity(id = 36, german = "der Fuß", arabicPronunciation = "دِيرْ فُوسْ", arabicMeaning = "قدم", article = "der"),
        WordEntity(id = 37, german = "das Klavier", arabicPronunciation = "دَاسْ كْلَاڤِيرْ", arabicMeaning = "بيانو", article = "das"),
        WordEntity(id = 38, german = "die Liebe", arabicPronunciation = "دِي لِيبِهْ", arabicMeaning = "حب", article = "die"),
        WordEntity(id = 39, german = "das Ei", arabicPronunciation = "دَاسْ آيْ", arabicMeaning = "بيضة", article = "das"),
        WordEntity(id = 40, german = "die Eule", arabicPronunciation = "دِي أُويْلِهْ", arabicMeaning = "بومة", article = "die"),
        WordEntity(id = 41, german = "die Schule", arabicPronunciation = "دِي شُولِهْ", arabicMeaning = "مدرسة", article = "die"),
        WordEntity(id = 42, german = "der Fahrer", arabicPronunciation = "دِيرْ فَارَرْ", arabicMeaning = "سائق", article = "der")
    )

    fun getDefaultSentences(): List<SentenceEntity> = listOf(
        SentenceEntity(
            id = 1,
            sentence = "Ich bin Fahrer.",
            targetWord = "Fahrer",
            arabicTranslation = "أنا سائق",
            note = ""
        ),
        SentenceEntity(
            id = 2,
            sentence = "Der Bus kommt.",
            targetWord = "Bus",
            arabicTranslation = "الحافلة جاية",
            note = "kommt = كتجي"
        ),
        SentenceEntity(
            id = 3,
            sentence = "Das Haus ist groß.",
            targetWord = "Haus",
            arabicTranslation = "المنزل كبير",
            note = "groß = كبير"
        ),
        SentenceEntity(
            id = 4,
            sentence = "Ich trinke Wasser.",
            targetWord = "Wasser",
            arabicTranslation = "كنشرب الماء",
            note = "trinke = كنشرب"
        ),
        SentenceEntity(
            id = 5,
            sentence = "Das ist die Schule.",
            targetWord = "Schule",
            arabicTranslation = "هادي هي المدرسة",
            note = ""
        ),
        SentenceEntity(
            id = 6,
            sentence = "Ich koche heute.",
            targetWord = "koche",
            arabicTranslation = "كنطبخ اليوم",
            note = "heute = اليوم"
        ),
        SentenceEntity(
            id = 7,
            sentence = "Wir essen heute.",
            targetWord = "essen",
            arabicTranslation = "كناكلو اليوم",
            note = ""
        )
    )
}
