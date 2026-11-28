package com.example.data.remote

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.R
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
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write")
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = Firebase.auth
    val currentUser = auth.currentUser

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

@Keep
@IgnoreExtraProperties
data class UserProgressDocument(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val photoUrl: String? = null,
    val xp: Long = 0L,
    val streakDays: Long = 0L,
    val lastActiveDate: String = "",
    val completedWordIds: List<Long> = emptyList(),
    val completedUnitsCount: Long = 0L,
    val totalQuizzesTaken: Long = 0L,
    val bestQuizScore: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

class UserProgressFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeUserProgress(userId: String): Flow<UserProgressDocument?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user read." }
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        null
                    } else {
                        parseSnapshotSafely(snapshot)
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    handleFirestoreError(error, OperationType.GET, "users/$uid")
                    throw error
                }
        )
    }

    suspend fun saveUserProgress(
        userId: String,
        displayName: String,
        email: String?,
        photoUrl: String?,
        xp: Int,
        streakDays: Int,
        lastActiveDate: String,
        completedWordIds: Set<Int>,
        completedUnitsCount: Int,
        totalQuizzesTaken: Int,
        bestQuizScore: Int
    ): Result<Unit> = try {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
        val docRef = db.collection("users").document(uid)
        val existingSnap = docRef.get().await()

        val boundedName = displayName.trim().take(100).ifEmpty { "German Learner" }
        val boundedEmail = email?.trim()?.take(120)?.takeIf { it.isNotEmpty() }
        val boundedPhoto = photoUrl?.trim()?.take(500)?.takeIf { it.isNotEmpty() }
        val boundedWords = completedWordIds.sorted().take(1000).map { it.toLong() }
        val boundedXp = xp.coerceIn(0, 10_000_000).toLong()
        val boundedStreak = streakDays.coerceIn(0, 10_000).toLong()
        val boundedDate = lastActiveDate.take(20)
        val boundedUnits = completedUnitsCount.coerceIn(0, 50).toLong()
        val boundedQuizzes = totalQuizzesTaken.coerceIn(0, 100_000).toLong()
        val boundedBest = bestQuizScore.coerceIn(0, 10).toLong()

        if (existingSnap.exists()) {
            val updateMap = mutableMapOf<String, Any>(
                "displayName" to boundedName,
                "xp" to boundedXp,
                "streakDays" to boundedStreak,
                "lastActiveDate" to boundedDate,
                "completedWordIds" to boundedWords,
                "completedUnitsCount" to boundedUnits,
                "totalQuizzesTaken" to boundedQuizzes,
                "bestQuizScore" to boundedBest,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (boundedEmail != null) updateMap["email"] = boundedEmail
            if (boundedPhoto != null) updateMap["photoUrl"] = boundedPhoto
            docRef.update(updateMap).await()
        } else {
            val createMap = mutableMapOf<String, Any?>(
                "userId" to uid,
                "displayName" to boundedName,
                "email" to boundedEmail,
                "photoUrl" to boundedPhoto,
                "xp" to boundedXp,
                "streakDays" to boundedStreak,
                "lastActiveDate" to boundedDate,
                "completedWordIds" to boundedWords,
                "completedUnitsCount" to boundedUnits,
                "totalQuizzesTaken" to boundedQuizzes,
                "bestQuizScore" to boundedBest,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            docRef.set(createMap).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/$userId")
        Result.failure(e)
    }

    private fun parseSnapshotSafely(snapshot: DocumentSnapshot): UserProgressDocument {
        val raw = snapshot.data ?: emptyMap()
        val rawWordList = (raw["completedWordIds"] as? List<*>)
            ?.mapNotNull { (it as? Number)?.toLong() }
            ?: emptyList()
        return UserProgressDocument(
            id = snapshot.id,
            userId = raw["userId"] as? String ?: snapshot.id,
            displayName = raw["displayName"] as? String ?: "German Learner",
            email = raw["email"] as? String,
            photoUrl = raw["photoUrl"] as? String,
            xp = (raw["xp"] as? Number)?.toLong() ?: 0L,
            streakDays = (raw["streakDays"] as? Number)?.toLong() ?: 0L,
            lastActiveDate = raw["lastActiveDate"] as? String ?: "",
            completedWordIds = rawWordList,
            completedUnitsCount = (raw["completedUnitsCount"] as? Number)?.toLong() ?: 0L,
            totalQuizzesTaken = (raw["totalQuizzesTaken"] as? Number)?.toLong() ?: 0L,
            bestQuizScore = (raw["bestQuizScore"] as? Number)?.toLong() ?: 0L,
            createdAt = snapshot.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = snapshot.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }
}
