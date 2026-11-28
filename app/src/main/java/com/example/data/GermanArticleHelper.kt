package com.example.data

import androidx.compose.runtime.Immutable

@Immutable
data class GermanArticleRuleTip(
    val article: String,
    val arabicRule: String
)

object GermanArticleHelper {

    fun explainArticleInArabic(word: String, article: String): GermanArticleRuleTip {
        val cleanWord = word.substringAfter(" ").trim().lowercase()
        val tip = when {
            article == "die" && cleanWord.endsWith("ung") -> "الأسماء المنتهية بـ (-ung) في الألمانية تأخذ دائماً أداة التعريف المؤنثة (die)."
            article == "die" && cleanWord.endsWith("heit") -> "الأسماء المنتهية بـ (-heit) تأخذ دائماً أداة التعريف (die)."
            article == "die" && cleanWord.endsWith("keit") -> "الأسماء المنتهية بـ (-keit) تأخذ دائماً أداة التعريف (die)."
            article == "die" && cleanWord.endsWith("schaft") -> "الأسماء المنتهية بـ (-schaft) تأخذ دائماً (die)."
            article == "die" && cleanWord.endsWith("tion") -> "الأسماء المنتهية بـ (-tion) تأخذ دائماً (die)."
            article == "die" && cleanWord.endsWith("tät") -> "الأسماء المنتهية بـ (-tät) تأخذ دائماً (die)."
            article == "die" && cleanWord.endsWith("ik") -> "معظم الأسماء المنتهية بـ (-ik) مثل Politik/Technik تأخذ (die)."
            article == "das" && cleanWord.endsWith("chen") -> "التصغير المنتهي بـ (-chen) يأخذ دائماً (das) حتى لو كان لمذكر أو مؤنث."
            article == "das" && cleanWord.endsWith("lein") -> "التصغير المنتهي بـ (-lein) يأخذ دائماً (das)."
            article == "das" && cleanWord.endsWith("ment") -> "معظم الأسماء المنتهية بـ (-ment) مثل Medikament/Dokument تأخذ (das)."
            article == "das" && cleanWord.endsWith("um") -> "معظم الأسماء المنتهية بـ (-um) مثل Praktikum/Zentrum تأخذ (das)."
            article == "das" && cleanWord.endsWith("nis") -> "معظم الأسماء المنتهية بـ (-nis) مثل Zeugnis/Ergebnis تأخذ (das)."
            article == "der" && cleanWord.endsWith("er") -> "المهن والأدوات والأسماء المنتهية بـ (-er) غالباً ما تأخذ (der)."
            article == "der" && cleanWord.endsWith("ling") -> "الأسماء المنتهية بـ (-ling) تأخذ دائماً (der)."
            article == "der" && cleanWord.endsWith("ismus") -> "الأسماء المنتهية بـ (-ismus) تأخذ دائماً (der)."
            article == "der" && cleanWord in listOf("montag", "dienstag", "mittwoch", "donnerstag", "freitag", "samstag", "sonntag", "januar", "februar", "märz", "april", "mai", "juni", "juli", "august", "frühling", "sommer", "herbst", "winter", "regen", "schnee", "wind") ->
                "أيام الأسبوع والشهور والفصول وحالات الطقس في الألمانية تأخذ (der)."
            article == "der" -> "هذه الكلمة مذكرة (Maskulin) وتأخذ أداة التعريف (der). احفظها دائماً مقترنة بالأداة."
            article == "die" -> "هذه الكلمة مؤنثة (Feminin) أو جمع، وتأخذ أداة التعريف (die)."
            else -> "هذه الكلمة محايدة (Neutrum) وتأخذ أداة التعريف (das)."
        }
        return GermanArticleRuleTip(article = article, arabicRule = tip)
    }

    fun buildArticleDeck(
        allWords: List<CurriculumWord>,
        preferredArticles: Set<String> = setOf("der", "die", "das")
    ): List<CurriculumWord> {
        return allWords
            .filter { w ->
                val art = w.article.trim().lowercase()
                art in preferredArticles && w.targetWord.isNotBlank()
            }
            .distinctBy { it.targetWord.lowercase() }
    }
}
