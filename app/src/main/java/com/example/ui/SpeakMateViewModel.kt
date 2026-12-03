package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiTutorEngine
import com.example.core.UiState
import com.example.data.SpeakMateCurriculum
import com.example.data.SpeakMateRepository
import com.example.model.CefrLevel
import com.example.model.ExplanationLanguage
import com.example.model.InterviewRole
import com.example.model.PracticeMode
import com.example.model.PracticeSession
import com.example.model.PronunciationFeedback
import com.example.model.SpeakingEvaluationReport
import com.example.model.SpeakingTurn
import com.example.model.SubscriptionConfig
import com.example.model.TutorPersonality
import com.example.model.UserProfile
import com.example.model.VocabularyWord
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "SpeakMateVM"

data class ConversationUiState(
    val isActive: Boolean = false,
    val mode: PracticeMode = PracticeMode.SPEAKING,
    val topic: String = "Daily Conversation",
    val interviewRole: InterviewRole? = null,
    val ieltsStageIndex: Int = 0,
    val personality: TutorPersonality = TutorPersonality.FRIENDLY_TEACHER,
    val turns: List<SpeakingTurn> = emptyList(),
    val isAiThinking: Boolean = false,
    val isEvaluating: Boolean = false,
    val evaluationReport: SpeakingEvaluationReport? = null,
    val errorMessage: String? = null,
    val startedAtMs: Long = System.currentTimeMillis()
)

data class ChatUiState(
    val personality: TutorPersonality = TutorPersonality.FRIENDLY_TEACHER,
    val messages: List<SpeakingTurn> = listOf(
        SpeakingTurn(
            id = "chat_welcome",
            isUser = false,
            text = "Hello! I'm your SpeakMate AI text tutor. Write anything in English—about your day, work, or a question—and let's chat!"
        )
    ),
    val streamingBuffer: String = "",
    val isStreaming: Boolean = false,
    val errorMessage: String? = null
)

data class PronunciationUiState(
    val selectedPromptIndex: Int = 0,
    val recognizedTranscript: String = "",
    val isAnalyzing: Boolean = false,
    val feedback: PronunciationFeedback? = null,
    val errorMessage: String? = null
)

class SpeakMateViewModel(
    private val repository: SpeakMateRepository,
    private val aiTutor: AiTutorEngine,
    private val currentUserId: String
) : ViewModel() {

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing profile", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val sessionsState: StateFlow<UiState<List<PracticeSession>>> = repository.observeSessions(currentUserId)
        .map<List<PracticeSession>, UiState<List<PracticeSession>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing sessions", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load sessions"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val vocabularyState: StateFlow<UiState<List<VocabularyWord>>> = repository.observeVocabulary(currentUserId)
        .map<List<VocabularyWord>, UiState<List<VocabularyWord>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing vocabulary", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load vocabulary"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    private val _subscriptionConfig = MutableStateFlow(SubscriptionConfig())
    val subscriptionConfig: StateFlow<SubscriptionConfig> = _subscriptionConfig.asStateFlow()

    private val _onboardingBusy = MutableStateFlow(false)
    val onboardingBusy: StateFlow<Boolean> = _onboardingBusy.asStateFlow()

    private val _onboardingError = MutableStateFlow<String?>(null)
    val onboardingError: StateFlow<String?> = _onboardingError.asStateFlow()

    private val _conversationState = MutableStateFlow(ConversationUiState())
    val conversationState: StateFlow<ConversationUiState> = _conversationState.asStateFlow()

    private val _chatState = MutableStateFlow(ChatUiState())
    val chatState: StateFlow<ChatUiState> = _chatState.asStateFlow()

    private val _pronunciationState = MutableStateFlow(PronunciationUiState())
    val pronunciationState: StateFlow<PronunciationUiState> = _pronunciationState.asStateFlow()

    private val _vocabGenBusy = MutableStateFlow(false)
    val vocabGenBusy: StateFlow<Boolean> = _vocabGenBusy.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    init {
        viewModelScope.launch {
            _subscriptionConfig.value = repository.fetchSubscriptionConfig()
        }
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun completeOnboarding(
        name: String,
        ageRange: String,
        englishLevel: CefrLevel,
        nativeLanguage: String,
        mainGoal: String,
        dailyGoalMinutes: Long
    ) {
        viewModelScope.launch {
            _onboardingBusy.value = true
            _onboardingError.value = null
            try {
                val baseProfile = UserProfile(
                    userId = currentUserId,
                    name = name.trim().ifBlank { "Learner" },
                    ageRange = ageRange,
                    englishLevel = englishLevel.code,
                    estimatedLevel = englishLevel.code,
                    nativeLanguage = nativeLanguage,
                    mainGoal = mainGoal,
                    dailyGoalMinutes = dailyGoalMinutes,
                    explanationLanguage = if (nativeLanguage.equals("Urdu", ignoreCase = true)) "UR" else "EN",
                    onboardingDone = true
                )
                val plan = try {
                    aiTutor.generatePersonalizedPlan(baseProfile)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Plan generation fell back to structured summary", e)
                    "Daily $dailyGoalMinutes-minute plan focused on $mainGoal at ${englishLevel.label}, with gentle grammar feedback and real-life speaking practice."
                }
                val result = repository.createOrCompleteOnboarding(baseProfile.copy(planSummary = plan))
                if (result.isFailure) {
                    _onboardingError.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to save profile."
                }
            } finally {
                _onboardingBusy.value = false
            }
        }
    }

    fun updateCefrLevel(level: CefrLevel) {
        viewModelScope.launch {
            val result = repository.updatePreferences(englishLevel = level)
            if (result.isFailure) {
                _bannerMessage.value = result.exceptionOrNull()?.localizedMessage ?: "Could not update level."
            }
        }
    }

    fun updateExplanationLanguage(language: ExplanationLanguage) {
        viewModelScope.launch {
            val result = repository.updatePreferences(explanationLanguage = language)
            if (result.isFailure) {
                _bannerMessage.value = result.exceptionOrNull()?.localizedMessage ?: "Could not update language."
            }
        }
    }

    fun updateDailyGoal(minutes: Long) {
        viewModelScope.launch {
            val result = repository.updatePreferences(dailyGoalMinutes = minutes)
            if (result.isFailure) {
                _bannerMessage.value = result.exceptionOrNull()?.localizedMessage ?: "Could not update daily goal."
            }
        }
    }

    fun startSpeakingSession(
        mode: PracticeMode,
        topic: String,
        starterPrompt: String,
        interviewRole: InterviewRole? = null,
        personality: TutorPersonality = TutorPersonality.FRIENDLY_TEACHER
    ) {
        _conversationState.value = ConversationUiState(
            isActive = true,
            mode = mode,
            topic = topic,
            interviewRole = interviewRole,
            ieltsStageIndex = 0,
            personality = personality,
            turns = listOf(
                SpeakingTurn(
                    id = UUID.randomUUID().toString(),
                    isUser = false,
                    text = starterPrompt
                )
            ),
            startedAtMs = System.currentTimeMillis()
        )
    }

    fun advanceIeltsStage(stageIndex: Int, promptText: String) {
        val current = _conversationState.value
        _conversationState.value = current.copy(
            ieltsStageIndex = stageIndex,
            turns = current.turns + SpeakingTurn(
                id = UUID.randomUUID().toString(),
                isUser = false,
                text = promptText
            )
        )
    }

    fun sendSpokenOrTypedMessage(
        userText: String,
        profile: UserProfile,
        onAiReplyReady: (String) -> Unit
    ) {
        val clean = userText.trim()
        if (clean.isBlank() || _conversationState.value.isAiThinking) return

        val current = _conversationState.value
        val updatedTurns = current.turns + SpeakingTurn(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = clean
        )
        _conversationState.value = current.copy(
            turns = updatedTurns,
            isAiThinking = true,
            errorMessage = null
        )

        viewModelScope.launch {
            try {
                val ieltsStageName = if (current.mode == PracticeMode.IELTS) {
                    listOf("Introduction", "Part 1", "Part 2 Cue Card", "Part 3 Discussion")
                        .getOrElse(current.ieltsStageIndex) { "Part 1" }
                } else null

                val result = aiTutor.converseWithSpeakingCoach(
                    history = updatedTurns.dropLast(1),
                    userMessage = clean,
                    topic = current.topic,
                    level = CefrLevel.fromCode(profile.englishLevel),
                    explanationLanguage = ExplanationLanguage.fromCode(profile.explanationLanguage),
                    personality = current.personality,
                    mode = current.mode,
                    interviewRole = current.interviewRole?.title,
                    ieltsStage = ieltsStageName
                )

                val turnsWithFeedback = updatedTurns.dropLast(1) +
                    updatedTurns.last().copy(feedback = result.feedback) +
                    SpeakingTurn(
                        id = UUID.randomUUID().toString(),
                        isUser = false,
                        text = result.replyText
                    )

                _conversationState.value = _conversationState.value.copy(
                    turns = turnsWithFeedback,
                    isAiThinking = false
                )
                onAiReplyReady(result.replyText)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Speaking coach timed out", e)
                _conversationState.value = _conversationState.value.copy(
                    isAiThinking = false,
                    errorMessage = "AI tutor timed out. Please try sending your message again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Speaking coach error", e)
                _conversationState.value = _conversationState.value.copy(
                    isAiThinking = false,
                    errorMessage = e.localizedMessage ?: "AI tutor request failed."
                )
            }
        }
    }

    fun finishAndEvaluateSession(profile: UserProfile) {
        val current = _conversationState.value
        if (current.isEvaluating || current.turns.none { it.isUser }) return

        _conversationState.value = current.copy(isEvaluating = true, errorMessage = null)
        viewModelScope.launch {
            try {
                val report = aiTutor.evaluateSpeakingSession(
                    turns = current.turns,
                    mode = current.mode,
                    topic = current.topic,
                    currentLevel = CefrLevel.fromCode(profile.englishLevel),
                    explanationLanguage = ExplanationLanguage.fromCode(profile.explanationLanguage)
                )
                val elapsedMinutes = (((System.currentTimeMillis() - current.startedAtMs) / 60_000L).coerceAtLeast(2L)).coerceAtMost(60L)
                val session = PracticeSession(
                    userId = currentUserId,
                    mode = current.mode.wireValue,
                    topic = current.topic,
                    overallScore = report.overallScore.toLong(),
                    grammarScore = report.grammarScore.toLong(),
                    vocabularyScore = report.vocabularyScore.toLong(),
                    fluencyScore = report.fluencyScore.toLong(),
                    structureScore = report.structureScore.toLong(),
                    pronunciationScore = report.pronunciationScore.toLong(),
                    confidenceScore = report.confidenceScore.toLong(),
                    estimatedLevel = report.estimatedLevel.code,
                    durationMinutes = elapsedMinutes,
                    tips = report.tips,
                    summaryFeedback = report.summaryFeedback
                )
                val saveRes = repository.recordPracticeSession(profile, session)
                if (saveRes.isFailure) {
                    _bannerMessage.value = "Score generated, but cloud save failed: ${saveRes.exceptionOrNull()?.localizedMessage}"
                }
                _conversationState.value = _conversationState.value.copy(
                    isEvaluating = false,
                    evaluationReport = report
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Evaluation timed out", e)
                _conversationState.value = _conversationState.value.copy(
                    isEvaluating = false,
                    errorMessage = "Scoring timed out. Please tap Finish & Score again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Evaluation failed", e)
                _conversationState.value = _conversationState.value.copy(
                    isEvaluating = false,
                    errorMessage = e.localizedMessage ?: "Could not evaluate session."
                )
            }
        }
    }

    fun clearSessionReport() {
        _conversationState.value = ConversationUiState()
    }

    fun selectPronunciationPrompt(index: Int) {
        _pronunciationState.value = PronunciationUiState(selectedPromptIndex = index)
    }

    fun evaluatePronunciation(spokenTranscript: String, profile: UserProfile) {
        val prompts = SpeakMateCurriculum.pronunciationPrompts
        val target = prompts.getOrElse(_pronunciationState.value.selectedPromptIndex) { prompts.first() }
        val clean = spokenTranscript.trim()
        if (clean.isBlank()) return

        _pronunciationState.value = _pronunciationState.value.copy(
            recognizedTranscript = clean,
            isAnalyzing = true,
            errorMessage = null
        )
        viewModelScope.launch {
            try {
                val fb = aiTutor.analyzePronunciationAttempt(
                    targetSentence = target.sentence,
                    spokenTranscript = clean,
                    explanationLanguage = ExplanationLanguage.fromCode(profile.explanationLanguage)
                )
                _pronunciationState.value = _pronunciationState.value.copy(
                    isAnalyzing = false,
                    feedback = fb
                )
            } catch (e: TimeoutCancellationException) {
                _pronunciationState.value = _pronunciationState.value.copy(
                    isAnalyzing = false,
                    errorMessage = "Pronunciation analysis timed out. Try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _pronunciationState.value = _pronunciationState.value.copy(
                    isAnalyzing = false,
                    errorMessage = e.localizedMessage ?: "Pronunciation check failed."
                )
            }
        }
    }

    fun setChatPersonality(personality: TutorPersonality) {
        _chatState.value = _chatState.value.copy(personality = personality)
    }

    fun sendTextChatMessage(userText: String, profile: UserProfile) {
        val clean = userText.trim()
        if (clean.isBlank() || _chatState.value.isStreaming) return

        val current = _chatState.value
        val updatedMessages = current.messages + SpeakingTurn(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = clean
        )
        _chatState.value = current.copy(
            messages = updatedMessages,
            isStreaming = true,
            streamingBuffer = "",
            errorMessage = null
        )

        viewModelScope.launch {
            try {
                var latestText = ""
                aiTutor.streamTextChat(
                    history = updatedMessages.dropLast(1),
                    userMessage = clean,
                    personality = current.personality,
                    level = CefrLevel.fromCode(profile.englishLevel),
                    explanationLanguage = ExplanationLanguage.fromCode(profile.explanationLanguage)
                ).collect { accumulated ->
                    latestText = accumulated
                    _chatState.value = _chatState.value.copy(streamingBuffer = accumulated)
                }
                _chatState.value = _chatState.value.copy(
                    messages = updatedMessages + SpeakingTurn(
                        id = UUID.randomUUID().toString(),
                        isUser = false,
                        text = latestText
                    ),
                    streamingBuffer = "",
                    isStreaming = false
                )
            } catch (e: TimeoutCancellationException) {
                _chatState.value = _chatState.value.copy(
                    isStreaming = false,
                    streamingBuffer = "",
                    errorMessage = "Chat timed out. Please try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat error", e)
                _chatState.value = _chatState.value.copy(
                    isStreaming = false,
                    streamingBuffer = "",
                    errorMessage = e.localizedMessage ?: "Chat failed."
                )
            }
        }
    }

    fun saveWord(word: VocabularyWord, profile: UserProfile?, isPro: Boolean) {
        val currentWords = (vocabularyState.value as? UiState.Success)?.data.orEmpty()
        if (!isPro && currentWords.size >= _subscriptionConfig.value.freeMaxWords) {
            _bannerMessage.value = "Free plan supports up to ${_subscriptionConfig.value.freeMaxWords} saved words. Upgrade to SpeakMate Pro for unlimited vocabulary!"
            return
        }
        if (currentWords.any { it.word.equals(word.word, ignoreCase = true) }) {
            _bannerMessage.value = "'${word.word}' is already in your Vocabulary Builder."
            return
        }
        viewModelScope.launch {
            val res = repository.saveVocabularyWord(profile, word)
            _bannerMessage.value = if (res.isSuccess) {
                "Saved '${word.word}' to your vocabulary."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Could not save word."
            }
        }
    }

    fun practiceWord(word: VocabularyWord) {
        if (word.id.isBlank()) return
        viewModelScope.launch {
            val res = repository.markWordPracticed(word.id, word.practiceCount, mastered = true)
            if (res.isFailure) {
                _bannerMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Update failed."
            }
        }
    }

    fun removeWord(word: VocabularyWord) {
        if (word.id.isBlank()) return
        viewModelScope.launch {
            val res = repository.deleteVocabularyWord(word.id)
            if (res.isFailure) {
                _bannerMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Delete failed."
            }
        }
    }

    fun generateAiWords(profile: UserProfile, isPro: Boolean) {
        val currentWords = (vocabularyState.value as? UiState.Success)?.data.orEmpty()
        if (!isPro && currentWords.size >= _subscriptionConfig.value.freeMaxWords) {
            _bannerMessage.value = "Free vocabulary limit reached (${_subscriptionConfig.value.freeMaxWords} words). Upgrade to SpeakMate Pro for unlimited AI word packs!"
            return
        }
        viewModelScope.launch {
            _vocabGenBusy.value = true
            try {
                val generated = aiTutor.generateVocabularyForGoal(
                    goal = profile.mainGoal,
                    level = CefrLevel.fromCode(profile.englishLevel),
                    existingWords = currentWords.map { it.word }
                )
                var savedCount = 0
                for (item in generated) {
                    val existingNow = currentWords.size + savedCount
                    if (!isPro && existingNow >= _subscriptionConfig.value.freeMaxWords) break
                    if (currentWords.none { it.word.equals(item.word, ignoreCase = true) }) {
                        val r = repository.saveVocabularyWord(profile, item)
                        if (r.isSuccess) savedCount++
                    }
                }
                _bannerMessage.value = if (savedCount > 0) {
                    "Added $savedCount new words tailored to ${profile.mainGoal}!"
                } else {
                    "All suggested words are already saved."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _bannerMessage.value = e.localizedMessage ?: "Could not generate new words."
            } finally {
                _vocabGenBusy.value = false
            }
        }
    }

    fun completeDailyLesson(
        profile: UserProfile,
        lessonTitle: String,
        quizScorePercent: Int,
        speakingCompleted: Boolean
    ) {
        val overall = if (speakingCompleted) {
            ((quizScorePercent * 0.65f) + (82f * 0.35f)).toInt().coerceIn(50, 100)
        } else {
            quizScorePercent.coerceIn(0, 100)
        }
        viewModelScope.launch {
            val session = PracticeSession(
                userId = currentUserId,
                mode = PracticeMode.DAILY_LESSON.wireValue,
                topic = lessonTitle,
                overallScore = overall.toLong(),
                grammarScore = quizScorePercent.toLong(),
                vocabularyScore = (quizScorePercent + 4).coerceAtMost(100).toLong(),
                fluencyScore = (if (speakingCompleted) 80 else 70).toLong(),
                structureScore = quizScorePercent.toLong(),
                pronunciationScore = 76L,
                confidenceScore = (if (speakingCompleted) 84 else 72).toLong(),
                estimatedLevel = profile.englishLevel,
                durationMinutes = 8L,
                tips = listOf(
                    "Review today's 5 vocabulary words in sentences.",
                    "Speak your self-introduction out loud twice tomorrow."
                ),
                summaryFeedback = "Completed Daily Lesson '$lessonTitle' with a score of $overall/100."
            )
            val res = repository.recordPracticeSession(profile, session)
            _bannerMessage.value = if (res.isSuccess) {
                "Daily Score: $overall/100 saved to your streak!"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to save daily lesson."
            }
        }
    }
}
