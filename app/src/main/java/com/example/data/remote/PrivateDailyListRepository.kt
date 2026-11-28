package com.example.data.remote

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.data.CefrLevel
import com.example.data.CurriculumLesson
import com.example.data.CurriculumUnit
import com.example.data.CurriculumWord
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

const val OWNER_PRIVATE_LIST_EMAIL = "dhaichione@gmail.com"
const val PRIVATE_DAILY_UNIT_NUMBER = 0
const val PRIVATE_WORD_ID_MIN = 900_001
const val PRIVATE_WORD_ID_MAX = 999_999

fun isOwnerPrivateAccount(email: String?, isEmailVerified: Boolean): Boolean {
    if (!isEmailVerified) return false
    return email?.trim()?.lowercase() == OWNER_PRIVATE_LIST_EMAIL
}

@Keep
@IgnoreExtraProperties
data class PrivateDailySentenceDocument(
    @DocumentId val id: String = "",
    val userId: String = "",
    val germanText: String = "",
    val arabicTranslation: String = "",
    val focusWord: String = "",
    val stableWordId: Long = 0L,
    val orderIndex: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCurriculumWord(): CurriculumWord {
        val cleanGerman = germanText.trim()
        val cleanArabic = arabicTranslation.trim()
        val cleanFocus = focusWord.trim().ifEmpty { deriveFocusPhrase(cleanGerman) }
        return CurriculumWord(
            id = stableWordId.toInt(),
            unitNumber = PRIVATE_DAILY_UNIT_NUMBER,
            word = cleanFocus,
            article = "",
            targetWord = cleanGerman,
            arabicTranslation = cleanArabic,
            germanDefinition = cleanGerman,
            arabicDefinition = "جملتي اليومية: $cleanArabic",
            exampleSentence = cleanGerman,
            exampleArabic = cleanArabic
        )
    }
}

data class PrivateDailySeedEntry(
    val docId: String,
    val stableWordId: Int,
    val orderIndex: Int,
    val germanText: String,
    val arabicTranslation: String,
    val focusWord: String
)

object PrivateDailySeedCatalog {
    val initialEntries: List<PrivateDailySeedEntry> = listOf(
        PrivateDailySeedEntry(
            docId = "daily_01",
            stableWordId = 900_001,
            orderIndex = 1,
            germanText = "Ich fahre einen Lkw.",
            arabicTranslation = "أنا أقود شاحنة.",
            focusWord = "einen Lkw"
        ),
        PrivateDailySeedEntry(
            docId = "daily_02",
            stableWordId = 900_002,
            orderIndex = 2,
            germanText = "Ich trinke Wasser.",
            arabicTranslation = "أنا أشرب الماء.",
            focusWord = "Wasser"
        ),
        PrivateDailySeedEntry(
            docId = "daily_03",
            stableWordId = 900_003,
            orderIndex = 3,
            germanText = "Ich esse Brot.",
            arabicTranslation = "أنا آكل الخبز.",
            focusWord = "Brot"
        ),
        PrivateDailySeedEntry(
            docId = "daily_04",
            stableWordId = 900_004,
            orderIndex = 4,
            germanText = "Ich sehe einen Bus.",
            arabicTranslation = "أنا أرى حافلة.",
            focusWord = "einen Bus"
        ),
        PrivateDailySeedEntry(
            docId = "daily_05",
            stableWordId = 900_005,
            orderIndex = 5,
            germanText = "Ich gehe nach Hause.",
            arabicTranslation = "أنا أذهب إلى المنزل.",
            focusWord = "nach Hause"
        ),
        PrivateDailySeedEntry(
            docId = "daily_06",
            stableWordId = 900_006,
            orderIndex = 6,
            germanText = "Ich bin Fahrer.",
            arabicTranslation = "أنا سائق.",
            focusWord = "Fahrer"
        ),
        PrivateDailySeedEntry(
            docId = "daily_07",
            stableWordId = 900_007,
            orderIndex = 7,
            germanText = "Der Bus kommt.",
            arabicTranslation = "الحافلة قادمة.",
            focusWord = "Der Bus"
        ),
        PrivateDailySeedEntry(
            docId = "daily_08",
            stableWordId = 900_008,
            orderIndex = 8,
            germanText = "Ich koche heute.",
            arabicTranslation = "أنا أطبخ اليوم.",
            focusWord = "heute"
        ),
        PrivateDailySeedEntry(
            docId = "daily_09",
            stableWordId = 900_009,
            orderIndex = 9,
            germanText = "Das Haus ist groß.",
            arabicTranslation = "البيت كبير.",
            focusWord = "groß"
        ),
        PrivateDailySeedEntry(
            docId = "daily_10",
            stableWordId = 900_010,
            orderIndex = 10,
            germanText = "Das ist die Schule.",
            arabicTranslation = "هذه هي المدرسة.",
            focusWord = "die Schule"
        ),
        PrivateDailySeedEntry(
            docId = "daily_11",
            stableWordId = 900_011,
            orderIndex = 11,
            germanText = "Wir essen heute.",
            arabicTranslation = "نحن نأكل اليوم.",
            focusWord = "Wir essen"
        ),
        PrivateDailySeedEntry(
            docId = "daily_12",
            stableWordId = 900_012,
            orderIndex = 12,
            germanText = "Ich zähle: eins, zwei, drei, vier, fünf.",
            arabicTranslation = "أنا أعدّ: واحد، اثنان، ثلاثة، أربعة، خمسة.",
            focusWord = "eins, zwei, drei"
        ),
        PrivateDailySeedEntry(
            docId = "daily_13",
            stableWordId = 900_013,
            orderIndex = 13,
            germanText = "Ich bin neununddreißig Jahre alt.",
            arabicTranslation = "عمري تسعة وثلاثون عاماً.",
            focusWord = "neununddreißig"
        ),
        PrivateDailySeedEntry(
            docId = "daily_14",
            stableWordId = 900_014,
            orderIndex = 14,
            germanText = "Es ist acht Uhr morgens.",
            arabicTranslation = "الساعة الثامنة صباحاً.",
            focusWord = "acht Uhr"
        ),
        PrivateDailySeedEntry(
            docId = "daily_15",
            stableWordId = 900_015,
            orderIndex = 15,
            germanText = "Die Schule beginnt um acht Uhr.",
            arabicTranslation = "تبدأ المدرسة في الساعة الثامنة.",
            focusWord = "um acht Uhr"
        ),
        PrivateDailySeedEntry(
            docId = "daily_16",
            stableWordId = 900_016,
            orderIndex = 16,
            germanText = "Heute ist Dienstag. Morgen ist Mittwoch.",
            arabicTranslation = "اليوم هو الثلاثاء. غداً هو الأربعاء.",
            focusWord = "Dienstag"
        ),
        PrivateDailySeedEntry(
            docId = "daily_17",
            stableWordId = 900_017,
            orderIndex = 17,
            germanText = "Ich lerne jeden Tag eine Stunde Deutsch.",
            arabicTranslation = "أتعلم الألمانية ساعة واحدة كل يوم.",
            focusWord = "jeden Tag"
        ),
        PrivateDailySeedEntry(
            docId = "daily_18",
            stableWordId = 900_018,
            orderIndex = 18,
            germanText = "Wie spät ist es? — Es ist halb neun.",
            arabicTranslation = "كم الساعة؟ — إنها الثامنة والنصف.",
            focusWord = "halb neun"
        )
    )

    fun buildCurriculumUnit(sentences: List<PrivateDailySentenceDocument>): CurriculumUnit {
        val words = sentences.map { it.toCurriculumWord() }
        val lesson = CurriculumLesson(
            lessonId = "private_daily_lesson",
            unitNumber = PRIVATE_DAILY_UNIT_NUMBER,
            lessonNumber = 1,
            title = "My Daily Practice",
            words = words
        )
        return CurriculumUnit(
            level = CefrLevel.A1,
            unitNumber = PRIVATE_DAILY_UNIT_NUMBER,
            titleGerman = "Meine tägliche Liste",
            titleEnglish = "My Daily List",
            titleArabic = "قائمتي اليومية الخاصة",
            dailySpeechPercent = 100,
            tag = "Private • Listen, Type & Speak",
            words = words,
            lessons = if (words.isNotEmpty()) listOf(lesson) else emptyList(),
            dialogue = null
        )
    }
}

internal fun deriveFocusPhrase(germanSentence: String): String {
    val cleanWords = germanSentence
        .trim()
        .split(Regex("\\s+"))
        .map { it.trim(',', '.', '!', '?', ':', ';', '—', '-', '"', '\'') }
        .filter { it.isNotEmpty() }
    val picked = when {
        cleanWords.isEmpty() -> germanSentence.trim()
        cleanWords.size <= 2 -> cleanWords.joinToString(" ")
        else -> cleanWords.takeLast(2).joinToString(" ")
    }
    return picked.take(100).ifEmpty { "Deutsch" }
}

class PrivateDailyListRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireOwnerUserId(expectedUid: String? = null): String {
        val user = auth.currentUser
            ?: throw IllegalStateException("Google Sign-In required.")
        if (expectedUid != null && user.uid != expectedUid) {
            throw IllegalStateException("Signed-in user changed; refusing cross-user access.")
        }
        if (!isOwnerPrivateAccount(user.email, user.isEmailVerified)) {
            throw SecurityException("Private Daily List is restricted to the verified owner account.")
        }
        return user.uid
    }

    fun observePrivateSentences(userId: String): Flow<List<PrivateDailySentenceDocument>> = flow {
        val uid = requireOwnerUserId(userId)
        val path = "users/$uid/privateDailySentences"
        val query = db.collection("users")
            .document(uid)
            .collection("privateDailySentences")
            .orderBy("orderIndex", Query.Direction.ASCENDING)
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.documents.map { parseDocumentSafely(it) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun seedInitialListIfEmpty(userId: String): Result<Boolean> = try {
        val uid = requireOwnerUserId(userId)
        val colRef = db.collection("users").document(uid).collection("privateDailySentences")
        val existingSnap = colRef.limit(1).get().await()
        if (!existingSnap.isEmpty) {
            Result.success(false)
        } else {
            val batch = db.batch()
            PrivateDailySeedCatalog.initialEntries.forEach { entry ->
                val docRef = colRef.document(entry.docId)
                val payload = mapOf(
                    "userId" to uid,
                    "germanText" to entry.germanText.take(220),
                    "arabicTranslation" to entry.arabicTranslation.take(260),
                    "focusWord" to entry.focusWord.take(100),
                    "stableWordId" to entry.stableWordId.toLong(),
                    "orderIndex" to entry.orderIndex.toLong(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(docRef, payload)
            }
            batch.commit().await()
            Result.success(true)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/$userId/privateDailySentences")
        Result.failure(e)
    }

    suspend fun addSentence(
        userId: String,
        germanText: String,
        arabicTranslation: String,
        focusWord: String?,
        nextOrderIndex: Int,
        nextStableWordId: Int
    ): Result<Unit> {
        val docId = "daily_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "users/$userId/privateDailySentences/$docId"
        return try {
            val uid = requireOwnerUserId(userId)
            val cleanGerman = germanText.trim().take(220)
            val cleanArabic = arabicTranslation.trim().take(260)
            require(cleanGerman.isNotEmpty()) { "German sentence cannot be empty." }
            require(cleanArabic.isNotEmpty()) { "Arabic translation cannot be empty." }
            val cleanFocus = focusWord?.trim()?.takeIf { it.isNotEmpty() }?.take(100)
                ?: deriveFocusPhrase(cleanGerman)
            val boundedStableId = nextStableWordId.coerceIn(PRIVATE_WORD_ID_MIN, PRIVATE_WORD_ID_MAX).toLong()
            val boundedOrder = nextOrderIndex.coerceIn(0, 10_000).toLong()

            val payload = mapOf(
                "userId" to uid,
                "germanText" to cleanGerman,
                "arabicTranslation" to cleanArabic,
                "focusWord" to cleanFocus,
                "stableWordId" to boundedStableId,
                "orderIndex" to boundedOrder,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users")
                .document(uid)
                .collection("privateDailySentences")
                .document(docId)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSentence(
        userId: String,
        sentenceId: String,
        germanText: String,
        arabicTranslation: String,
        focusWord: String?
    ): Result<Unit> {
        val path = "users/$userId/privateDailySentences/$sentenceId"
        return try {
            val uid = requireOwnerUserId(userId)
            require(sentenceId.isNotBlank()) { "Sentence ID cannot be blank." }
            val cleanGerman = germanText.trim().take(220)
            val cleanArabic = arabicTranslation.trim().take(260)
            require(cleanGerman.isNotEmpty()) { "German sentence cannot be empty." }
            require(cleanArabic.isNotEmpty()) { "Arabic translation cannot be empty." }
            val cleanFocus = focusWord?.trim()?.takeIf { it.isNotEmpty() }?.take(100)
                ?: deriveFocusPhrase(cleanGerman)

            val updatePayload = mapOf(
                "germanText" to cleanGerman,
                "arabicTranslation" to cleanArabic,
                "focusWord" to cleanFocus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users")
                .document(uid)
                .collection("privateDailySentences")
                .document(sentenceId)
                .update(updatePayload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSentence(userId: String, sentenceId: String): Result<Unit> {
        val path = "users/$userId/privateDailySentences/$sentenceId"
        return try {
            val uid = requireOwnerUserId(userId)
            require(sentenceId.isNotBlank()) { "Sentence ID cannot be blank." }
            db.collection("users")
                .document(uid)
                .collection("privateDailySentences")
                .document(sentenceId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun parseDocumentSafely(snapshot: DocumentSnapshot): PrivateDailySentenceDocument {
        val raw = snapshot.data ?: emptyMap()
        return PrivateDailySentenceDocument(
            id = snapshot.id,
            userId = raw["userId"] as? String ?: "",
            germanText = raw["germanText"] as? String ?: "",
            arabicTranslation = raw["arabicTranslation"] as? String ?: "",
            focusWord = raw["focusWord"] as? String ?: "",
            stableWordId = (raw["stableWordId"] as? Number)?.toLong() ?: 0L,
            orderIndex = (raw["orderIndex"] as? Number)?.toLong() ?: 0L,
            createdAt = snapshot.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = snapshot.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }
}
