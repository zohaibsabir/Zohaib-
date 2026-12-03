package com.example.ai

import com.example.model.CefrLevel
import com.example.model.ExplanationLanguage
import com.example.model.PracticeMode
import com.example.model.PronunciationFeedback
import com.example.model.SpeakingEvaluationReport
import com.example.model.SpeakingTurn
import com.example.model.SpeakingTurnFeedback
import com.example.model.TutorPersonality
import com.example.model.UserProfile
import com.example.model.VocabularyWord
import kotlinx.coroutines.flow.Flow

data class CoachReplyResult(
    val replyText: String,
    val feedback: SpeakingTurnFeedback
)

/**
 * Provider-agnostic AI tutoring contract so AI backends can be swapped cleanly
 * without changing UI or ViewModel logic.
 */
interface AiTutorEngine {
    suspend fun generatePersonalizedPlan(profile: UserProfile): String

    suspend fun converseWithSpeakingCoach(
        history: List<SpeakingTurn>,
        userMessage: String,
        topic: String,
        level: CefrLevel,
        explanationLanguage: ExplanationLanguage,
        personality: TutorPersonality,
        mode: PracticeMode = PracticeMode.SPEAKING,
        interviewRole: String? = null,
        ieltsStage: String? = null
    ): CoachReplyResult

    suspend fun evaluateSpeakingSession(
        turns: List<SpeakingTurn>,
        mode: PracticeMode,
        topic: String,
        currentLevel: CefrLevel,
        explanationLanguage: ExplanationLanguage
    ): SpeakingEvaluationReport

    suspend fun analyzePronunciationAttempt(
        targetSentence: String,
        spokenTranscript: String,
        explanationLanguage: ExplanationLanguage
    ): PronunciationFeedback

    fun streamTextChat(
        history: List<SpeakingTurn>,
        userMessage: String,
        personality: TutorPersonality,
        level: CefrLevel,
        explanationLanguage: ExplanationLanguage
    ): Flow<String>

    suspend fun generateVocabularyForGoal(
        goal: String,
        level: CefrLevel,
        existingWords: List<String>
    ): List<VocabularyWord>
}
