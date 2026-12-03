package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.model.CefrLevel
import com.example.model.ExplanationLanguage
import com.example.model.PracticeMode
import com.example.model.PracticeSession
import com.example.model.SubscriptionConfig
import com.example.model.UserProfile
import com.example.model.VocabularyWord
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.Firebase
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class SpeakMateRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeSessions(userId: String): Flow<List<PracticeSession>> = flow {
        val path = "users/$userId/sessions"
        emitAll(
            db.collection("users").document(userId).collection("sessions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PracticeSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeVocabulary(userId: String): Flow<List<VocabularyWord>> = flow {
        val path = "users/$userId/vocabulary"
        emitAll(
            db.collection("users").document(userId).collection("vocabulary")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(VocabularyWord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createOrCompleteOnboarding(profile: UserProfile): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (!existing.exists()) {
                docRef.set(profile.copy(userId = uid, onboardingDone = true).toCreateMap(uid)).await()
            } else {
                docRef.update(
                    mapOf(
                        "name" to profile.name.trim().ifBlank { "Learner" }.take(60),
                        "ageRange" to profile.ageRange.take(20),
                        "englishLevel" to CefrLevel.fromCode(profile.englishLevel).code,
                        "estimatedLevel" to CefrLevel.fromCode(profile.estimatedLevel).code,
                        "nativeLanguage" to profile.nativeLanguage.trim().ifBlank { "Urdu" }.take(30),
                        "mainGoal" to profile.mainGoal.trim().ifBlank { "Speaking fluency" }.take(50),
                        "dailyGoalMinutes" to profile.dailyGoalMinutes.coerceIn(5L, 120L),
                        "explanationLanguage" to ExplanationLanguage.fromCode(profile.explanationLanguage).code,
                        "onboardingDone" to true,
                        "planSummary" to profile.planSummary.take(600),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePreferences(
        englishLevel: CefrLevel? = null,
        explanationLanguage: ExplanationLanguage? = null,
        dailyGoalMinutes: Long? = null
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            englishLevel?.let { updates["englishLevel"] = it.code }
            explanationLanguage?.let { updates["explanationLanguage"] = it.code }
            dailyGoalMinutes?.let { updates["dailyGoalMinutes"] = it.coerceIn(5L, 120L) }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordPracticeSession(
        currentProfile: UserProfile,
        session: PracticeSession
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/sessions"
        return try {
            val uid = requireUserId()
            val sessionRef = db.collection("users").document(uid).collection("sessions").document()
            docPath = sessionRef.path
            sessionRef.set(session.toCreateMap(uid)).await()

            val todayStr = todayDateString()
            val yesterdayStr = yesterdayDateString()
            val lastDate = currentProfile.lastPracticeDate

            val isSameDay = lastDate == todayStr
            val isConsecutive = lastDate == yesterdayStr
            val newStreak = when {
                isSameDay && currentProfile.currentStreak > 0L -> currentProfile.currentStreak
                isConsecutive -> currentProfile.currentStreak + 1L
                else -> 1L
            }
            val newLongest = maxOf(currentProfile.longestStreak, newStreak)
            val newTotalDays = if (isSameDay && currentProfile.totalPracticeDays > 0L) {
                currentProfile.totalPracticeDays
            } else {
                currentProfile.totalPracticeDays + 1L
            }
            val minutesToday = if (isSameDay) {
                (currentProfile.minutesPracticedToday + session.durationMinutes).coerceAtMost(1440L)
            } else {
                session.durationMinutes.coerceAtMost(1440L)
            }

            val dayIndex = mondayBasedDayIndex()
            val baseWeekly = if (currentProfile.weeklyMinutes.size == 7) {
                currentProfile.weeklyMinutes.toMutableList()
            } else {
                mutableListOf(0L, 0L, 0L, 0L, 0L, 0L, 0L)
            }
            baseWeekly[dayIndex] = (baseWeekly[dayIndex] + session.durationMinutes).coerceAtMost(1440L)

            val lessonsCompleted = if (session.mode == PracticeMode.DAILY_LESSON.wireValue) {
                currentProfile.lessonsCompletedCount + 1L
            } else {
                currentProfile.lessonsCompletedCount
            }

            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            userRef.update(
                mapOf(
                    "estimatedLevel" to CefrLevel.fromCode(session.estimatedLevel).code,
                    "currentStreak" to newStreak.coerceIn(0L, 10000L),
                    "longestStreak" to newLongest.coerceIn(0L, 10000L),
                    "totalPracticeDays" to newTotalDays.coerceIn(0L, 100000L),
                    "totalMinutesPracticed" to (currentProfile.totalMinutesPracticed + session.durationMinutes).coerceIn(0L, 1000000L),
                    "minutesPracticedToday" to minutesToday,
                    "lastPracticeDate" to todayStr,
                    "weeklyMinutes" to baseWeekly,
                    "latestSpeakingScore" to session.overallScore.coerceIn(0L, 100L),
                    "lessonsCompletedCount" to lessonsCompleted.coerceIn(0L, 10000L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveVocabularyWord(currentProfile: UserProfile?, word: VocabularyWord): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/vocabulary"
        return try {
            val uid = requireUserId()
            require(word.word.isNotBlank()) { "Word cannot be blank" }
            val docRef = db.collection("users").document(uid).collection("vocabulary").document()
            docPath = docRef.path
            docRef.set(word.toCreateMap(uid)).await()

            if (currentProfile != null) {
                db.collection("users").document(uid).update(
                    mapOf(
                        "wordsLearnedCount" to (currentProfile.wordsLearnedCount + 1L).coerceIn(0L, 100000L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markWordPracticed(wordId: String, currentCount: Long, mastered: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/vocabulary/$wordId"
        return try {
            val uid = requireUserId()
            require(wordId.isNotBlank()) { "Word ID must not be blank" }
            val docRef = db.collection("users").document(uid).collection("vocabulary").document(wordId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "mastered" to mastered,
                    "practiceCount" to (currentCount + 1L).coerceIn(0L, 10000L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteVocabularyWord(wordId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/vocabulary/$wordId"
        return try {
            val uid = requireUserId()
            require(wordId.isNotBlank()) { "Word ID must not be blank" }
            val docRef = db.collection("users").document(uid).collection("vocabulary").document(wordId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun fetchSubscriptionConfig(): SubscriptionConfig {
        val path = "app_config/subscription"
        return try {
            val snapshot = db.collection("app_config").document("subscription").get().await()
            if (!snapshot.exists()) {
                SubscriptionConfig()
            } else {
                val data = snapshot.data.orEmpty()
                SubscriptionConfig(
                    monthlyPriceUsd = (data["monthlyPriceUsd"] as? Number)?.toDouble() ?: 4.99,
                    yearlyPriceUsd = (data["yearlyPriceUsd"] as? Number)?.toDouble() ?: 39.99,
                    monthlyProductId = (data["monthlyProductId"] as? String)?.takeIf { it.isNotBlank() } ?: "speakmate_pro_monthly",
                    yearlyProductId = (data["yearlyProductId"] as? String)?.takeIf { it.isNotBlank() } ?: "speakmate_pro_yearly",
                    freeDailyMinutes = (data["freeDailyMinutes"] as? Number)?.toLong() ?: 10L,
                    freeMaxWords = (data["freeMaxWords"] as? Number)?.toLong() ?: 25L,
                    yearlyDiscountLabel = (data["yearlyDiscountLabel"] as? String)?.takeIf { it.isNotBlank() } ?: "Save 33%"
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            SubscriptionConfig()
        }
    }

    private fun todayDateString(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun yesterdayDateString(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    private fun mondayBasedDayIndex(): Int {
        val day = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        return when (day) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            else -> 6
        }
    }
}
