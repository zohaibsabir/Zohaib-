package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class CefrLevel(val code: String, val label: String, val description: String) {
    A1("A1", "A1 Beginner", "Simple everyday phrases and basic introductions"),
    A2("A2", "A2 Elementary", "Routine conversations, family, shopping, and simple past"),
    B1("B1", "B1 Intermediate", "Work, travel, opinions, and connected stories"),
    B2("B2", "B2 Upper Intermediate", "Fluent discussions, meetings, and clear arguments"),
    C1("C1", "C1 Advanced", "Nuanced expression, presentations, and complex topics"),
    C2("C2", "C2 Mastery", "Effortless precision in academic and executive English");

    companion object {
        fun fromCode(raw: String?): CefrLevel =
            entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: B1
    }
}

enum class ExplanationLanguage(val code: String, val label: String) {
    EN("EN", "English"),
    UR("UR", "Urdu (Roman / Clear)");

    companion object {
        fun fromCode(raw: String?): ExplanationLanguage =
            entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: EN
    }
}

enum class PracticeMode(val wireValue: String, val title: String) {
    SPEAKING("SPEAKING", "Speaking Practice"),
    INTERVIEW("INTERVIEW", "Job Interview"),
    IELTS("IELTS", "IELTS-Style Practice"),
    DAILY_LESSON("DAILY_LESSON", "Daily Lesson");

    companion object {
        fun fromWire(raw: String?): PracticeMode =
            entries.firstOrNull { it.wireValue == raw } ?: SPEAKING
    }
}

enum class TutorPersonality(val title: String, val tagline: String, val instruction: String) {
    FRIENDLY_TEACHER(
        "Friendly Teacher",
        "Warm, patient, and encouraging",
        "You are a warm, patient, encouraging English teacher who celebrates small wins and explains simply."
    ),
    STRICT_TEACHER(
        "Strict Teacher",
        "High accuracy and crisp corrections",
        "You are a focused, detail-oriented English teacher who spots tense, preposition, and article mistakes clearly."
    ),
    INTERVIEWER(
        "Interviewer",
        "Realistic hiring manager tone",
        "You are a polite but realistic hiring interviewer asking structured follow-ups and evaluating clarity."
    ),
    CONVERSATION_PARTNER(
        "Conversation Partner",
        "Casual everyday friend",
        "You are a natural, friendly conversation partner chatting smoothly about everyday life."
    ),
    PROFESSIONAL_COACH(
        "Professional Coach",
        "Executive & office English",
        "You are a corporate communication coach focusing on polite, concise, confident workplace English."
    )
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val ageRange: String = "18-24",
    val englishLevel: String = "A2",
    val estimatedLevel: String = "A2",
    val nativeLanguage: String = "Urdu",
    val mainGoal: String = "Speaking fluency",
    val dailyGoalMinutes: Long = 10L,
    val explanationLanguage: String = "EN",
    val onboardingDone: Boolean = false,
    val currentStreak: Long = 0L,
    val longestStreak: Long = 0L,
    val totalPracticeDays: Long = 0L,
    val totalMinutesPracticed: Long = 0L,
    val minutesPracticedToday: Long = 0L,
    val lastPracticeDate: String = "",
    val weeklyMinutes: List<Long> = listOf(0L, 0L, 0L, 0L, 0L, 0L, 0L),
    val latestSpeakingScore: Long = 0L,
    val wordsLearnedCount: Long = 0L,
    val lessonsCompletedCount: Long = 0L,
    val planSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> {
        val safeWeekly = if (weeklyMinutes.size == 7) weeklyMinutes else listOf(0L, 0L, 0L, 0L, 0L, 0L, 0L)
        return mapOf(
            "userId" to uid,
            "name" to name.trim().ifBlank { "Learner" }.take(60),
            "ageRange" to ageRange.take(20),
            "englishLevel" to CefrLevel.fromCode(englishLevel).code,
            "estimatedLevel" to CefrLevel.fromCode(estimatedLevel).code,
            "nativeLanguage" to nativeLanguage.trim().ifBlank { "Urdu" }.take(30),
            "mainGoal" to mainGoal.trim().ifBlank { "Speaking fluency" }.take(50),
            "dailyGoalMinutes" to dailyGoalMinutes.coerceIn(5L, 120L),
            "explanationLanguage" to ExplanationLanguage.fromCode(explanationLanguage).code,
            "onboardingDone" to onboardingDone,
            "currentStreak" to currentStreak.coerceIn(0L, 10000L),
            "longestStreak" to longestStreak.coerceIn(0L, 10000L),
            "totalPracticeDays" to totalPracticeDays.coerceIn(0L, 100000L),
            "totalMinutesPracticed" to totalMinutesPracticed.coerceIn(0L, 1000000L),
            "minutesPracticedToday" to minutesPracticedToday.coerceIn(0L, 1440L),
            "lastPracticeDate" to lastPracticeDate.take(20),
            "weeklyMinutes" to safeWeekly,
            "latestSpeakingScore" to latestSpeakingScore.coerceIn(0L, 100L),
            "wordsLearnedCount" to wordsLearnedCount.coerceIn(0L, 100000L),
            "lessonsCompletedCount" to lessonsCompletedCount.coerceIn(0L, 10000L),
            "planSummary" to planSummary.take(600),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class PracticeSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mode: String = "SPEAKING",
    val topic: String = "",
    val overallScore: Long = 0L,
    val grammarScore: Long = 0L,
    val vocabularyScore: Long = 0L,
    val fluencyScore: Long = 0L,
    val structureScore: Long = 0L,
    val pronunciationScore: Long = 0L,
    val confidenceScore: Long = 0L,
    val estimatedLevel: String = "B1",
    val durationMinutes: Long = 5L,
    val tips: List<String> = emptyList(),
    val summaryFeedback: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "mode" to PracticeMode.fromWire(mode).wireValue,
        "topic" to topic.trim().ifBlank { "Free Speaking" }.take(100),
        "overallScore" to overallScore.coerceIn(0L, 100L),
        "grammarScore" to grammarScore.coerceIn(0L, 100L),
        "vocabularyScore" to vocabularyScore.coerceIn(0L, 100L),
        "fluencyScore" to fluencyScore.coerceIn(0L, 100L),
        "structureScore" to structureScore.coerceIn(0L, 100L),
        "pronunciationScore" to pronunciationScore.coerceIn(0L, 100L),
        "confidenceScore" to confidenceScore.coerceIn(0L, 100L),
        "estimatedLevel" to CefrLevel.fromCode(estimatedLevel).code,
        "durationMinutes" to durationMinutes.coerceIn(1L, 180L),
        "tips" to tips.take(5).map { it.take(220) },
        "summaryFeedback" to summaryFeedback.take(1200),
        "createdAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class VocabularyWord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val word: String = "",
    val pronunciation: String = "",
    val englishMeaning: String = "",
    val urduMeaning: String = "",
    val exampleSentence: String = "",
    val difficultyLevel: String = "B1",
    val mastered: Boolean = false,
    val practiceCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "word" to word.trim().take(60),
        "pronunciation" to pronunciation.trim().take(80),
        "englishMeaning" to englishMeaning.trim().ifBlank { "Useful English vocabulary" }.take(300),
        "urduMeaning" to urduMeaning.trim().ifBlank { "Urdu meaning" }.take(300),
        "exampleSentence" to exampleSentence.trim().ifBlank { word }.take(400),
        "difficultyLevel" to CefrLevel.fromCode(difficultyLevel).code,
        "mastered" to mastered,
        "practiceCount" to practiceCount.coerceIn(0L, 10000L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class SubscriptionConfig(
    val monthlyPriceUsd: Double = 4.99,
    val yearlyPriceUsd: Double = 39.99,
    val monthlyProductId: String = "speakmate_pro_monthly",
    val yearlyProductId: String = "speakmate_pro_yearly",
    val freeDailyMinutes: Long = 10L,
    val freeMaxWords: Long = 25L,
    val yearlyDiscountLabel: String = "Save 33%"
)

data class TopicCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val topics: List<ConversationTopic>
)

data class ConversationTopic(
    val id: String,
    val categoryId: String,
    val title: String,
    val starterPrompt: String,
    val levelTag: CefrLevel,
    val proOnly: Boolean = false
)

data class SpeakingTurnFeedback(
    val hasImportantMistake: Boolean = false,
    val mistakeOriginal: String = "",
    val mistakeCorrected: String = "",
    val naturalEnglish: String = "",
    val explanationEn: String = "",
    val explanationUr: String = "",
    val estimatedCefrLevel: String = "B1"
)

data class SpeakingTurn(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val feedback: SpeakingTurnFeedback? = null
)

data class SpeakingEvaluationReport(
    val mode: PracticeMode,
    val topic: String,
    val overallScore: Int,
    val grammarScore: Int,
    val vocabularyScore: Int,
    val fluencyScore: Int,
    val structureScore: Int,
    val pronunciationScore: Int,
    val confidenceScore: Int,
    val estimatedLevel: CefrLevel,
    val tips: List<String>,
    val summaryFeedback: String,
    val suggestedAnswers: List<String> = emptyList(),
    val weakAreas: List<String> = emptyList(),
    val ieltsPracticeBand: String? = null
)

data class PronunciationFeedback(
    val clarityEstimateScore: Int,
    val matchedWords: List<String>,
    val focusWords: List<String>,
    val tipEn: String,
    val tipUr: String
)

data class PronunciationPrompt(
    val id: String,
    val sentence: String,
    val phoneticHint: String,
    val difficultWords: List<String>,
    val level: CefrLevel
)

data class DailyQuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanationEn: String,
    val explanationUr: String
)

data class DailyLessonContent(
    val dayNumber: Int,
    val topicTitle: String,
    val grammarFocus: String,
    val grammarTipEn: String,
    val grammarTipUr: String,
    val speakingPrompt: String,
    val vocabulary: List<VocabularyWord>,
    val quizQuestions: List<DailyQuizQuestion>
)

data class InterviewRole(
    val id: String,
    val title: String,
    val subtitle: String,
    val openingQuestion: String,
    val proOnly: Boolean = false
)

data class IeltsScenario(
    val id: String,
    val title: String,
    val part1Questions: List<String>,
    val part2CueCardTitle: String,
    val part2BulletPoints: List<String>,
    val part3Questions: List<String>
)
