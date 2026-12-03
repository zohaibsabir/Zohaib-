package com.example.ai

import android.util.Log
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
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "FirebaseAiTutor"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

class FirebaseAiTutorEngine : AiTutorEngine {

    private val transientHttpStatusRegex = Regex("\\b(?:429|503|504)\\b")
    private val nonTransientHttpStatusRegex = Regex("\\b(?:400|401|403)\\b")
    private val transientPhrases = listOf(
        "unavailable", "overloaded", "high demand", "resource exhausted",
        "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
    )

    private val coachResponseSchema = Schema.obj(
        properties = mapOf(
            "reply" to Schema.string(description = "Warm, natural English response continuing the conversation with one engaging follow-up question."),
            "hasImportantMistake" to Schema.boolean(description = "True only if the learner made a meaningful grammar or phrasing mistake worth noting."),
            "mistakeOriginal" to Schema.string(description = "Short phrase the learner said incorrectly, or empty if none."),
            "mistakeCorrected" to Schema.string(description = "Corrected phrase, or empty if none."),
            "naturalEnglish" to Schema.string(description = "How a fluent speaker would express the learner's whole message naturally."),
            "explanationEn" to Schema.string(description = "Very simple 1-sentence English explanation of the correction."),
            "explanationUr" to Schema.string(description = "Clear Roman Urdu 1-sentence explanation (e.g., 'Yahan went use hoga kyun ke kaam past mein hua tha')."),
            "estimatedCefrLevel" to Schema.enumeration(listOf("A1", "A2", "B1", "B2", "C1", "C2"))
        )
    )

    private val evaluationSchema = Schema.obj(
        properties = mapOf(
            "overallScore" to Schema.integer(description = "Overall score 0-100"),
            "grammarScore" to Schema.integer(description = "Grammar accuracy 0-100"),
            "vocabularyScore" to Schema.integer(description = "Vocabulary richness 0-100"),
            "fluencyScore" to Schema.integer(description = "Fluency & flow 0-100"),
            "structureScore" to Schema.integer(description = "Sentence structure 0-100"),
            "pronunciationScore" to Schema.integer(description = "Clarity/phrasing estimate 0-100"),
            "confidenceScore" to Schema.integer(description = "Confidence & completeness 0-100"),
            "estimatedLevel" to Schema.enumeration(listOf("A1", "A2", "B1", "B2", "C1", "C2")),
            "tips" to Schema.array(items = Schema.string(), description = "3 concrete improvement tips"),
            "summaryFeedback" to Schema.string(description = "Encouraging 2-3 sentence summary"),
            "suggestedAnswers" to Schema.array(items = Schema.string(), description = "2 stronger sample answers"),
            "weakAreas" to Schema.array(items = Schema.string(), description = "2 specific weak areas to practice"),
            "ieltsPracticeBand" to Schema.string(description = "Practice band estimate e.g. '6.5' for IELTS mode, else empty", nullable = true)
        ),
        optionalProperties = listOf("ieltsPracticeBand")
    )

    private val pronunciationSchema = Schema.obj(
        properties = mapOf(
            "clarityEstimateScore" to Schema.integer(description = "0-100 word match & phrasing clarity estimate"),
            "matchedWords" to Schema.array(items = Schema.string(), description = "Words accurately matched"),
            "focusWords" to Schema.array(items = Schema.string(), description = "Words that need clearer pronunciation"),
            "tipEn" to Schema.string(description = "Simple English pronunciation tip"),
            "tipUr" to Schema.string(description = "Simple Roman Urdu pronunciation tip")
        )
    )

    private val vocabularySchema = Schema.obj(
        properties = mapOf(
            "words" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "word" to Schema.string(),
                        "pronunciation" to Schema.string(),
                        "englishMeaning" to Schema.string(),
                        "urduMeaning" to Schema.string(description = "Clear Roman Urdu meaning"),
                        "exampleSentence" to Schema.string(),
                        "difficultyLevel" to Schema.enumeration(listOf("A1", "A2", "B1", "B2", "C1", "C2"))
                    )
                )
            )
        )
    )

    private val primaryTextModel by lazy { createTextModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackTextModel by lazy { createTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private val primaryCoachModel by lazy { createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, coachResponseSchema) }
    private val fallbackCoachModel by lazy { createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, coachResponseSchema) }

    private val primaryEvalModel by lazy { createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, evaluationSchema) }
    private val fallbackEvalModel by lazy { createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, evaluationSchema) }

    private val primaryPronModel by lazy { createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, pronunciationSchema) }
    private val fallbackPronModel by lazy { createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, pronunciationSchema) }

    private val primaryVocabModel by lazy { createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, vocabularySchema) }
    private val fallbackVocabModel by lazy { createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, vocabularySchema) }

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private fun createJsonModel(modelName: String, level: ThinkingLevel, schema: Schema): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || nonTransientHttpStatusRegex.containsMatchIn(msg)) return false
            return transientHttpStatusRegex.containsMatchIn(msg) || transientPhrases.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun collectStream(model: GenerativeModel, prompt: String): String {
        val sb = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) sb.append(delta)
        }
        return sb.toString()
    }

    override suspend fun generatePersonalizedPlan(profile: UserProfile): String {
        val prompt = """
            Create a warm, encouraging 3-sentence personalized daily English speaking plan for ${profile.name}.
            Current CEFR level: ${profile.englishLevel}.
            Native language: ${profile.nativeLanguage}.
            Main goal: ${profile.mainGoal}.
            Daily target: ${profile.dailyGoalMinutes} minutes per day.
            Keep it practical, supportive, and easy to understand (under 450 characters).
        """.trimIndent()

        return runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            collectStream(model, prompt).trim()
        }.take(580)
    }

    override suspend fun converseWithSpeakingCoach(
        history: List<SpeakingTurn>,
        userMessage: String,
        topic: String,
        level: CefrLevel,
        explanationLanguage: ExplanationLanguage,
        personality: TutorPersonality,
        mode: PracticeMode,
        interviewRole: String?,
        ieltsStage: String?
    ): CoachReplyResult {
        val historySummary = history.takeLast(8).joinToString("\n") { turn ->
            val role = if (turn.isUser) "Learner" else "Tutor"
            "$role: ${turn.text}"
        }
        val modeInstruction = when (mode) {
            PracticeMode.INTERVIEW -> "Act as a realistic ${interviewRole ?: "Job"} interviewer. Ask one clear follow-up interview question at a time."
            PracticeMode.IELTS -> "Act as a friendly IELTS speaking examiner in stage '${ieltsStage ?: "Part 1"}'. Keep the conversation natural and ask one focused follow-up question."
            else -> "Keep the conversation natural, supportive, and never like a test. ${personality.instruction}"
        }

        val prompt = """
            You are SpeakMate AI, an English speaking coach for international learners (Pakistan, India, Bangladesh, UAE, Saudi Arabia).
            $modeInstruction
            Topic: $topic
            Target learner level: ${level.code} (${level.label})
            Preferred explanation language: ${explanationLanguage.label}

            Recent conversation:
            $historySummary

            Learner just said:
            "$userMessage"

            Instructions:
            1. Reply naturally in English to continue the conversation and ask 1 friendly follow-up question.
            2. Only mark hasImportantMistake=true if there is an important grammar/tense/word error. Do not nitpick tiny punctuation.
            3. Always provide naturalEnglish showing a smooth, natural way to say what the learner meant.
            4. Always provide simple explanationEn AND clear Roman Urdu explanationUr (e.g., "Yahan 'went' use hoga kyun ke kaam past mein hua tha.").
            5. Estimate the learner's CEFR level based on grammar, vocabulary, structure, and complexity.
        """.trimIndent()

        val jsonStr = runWithFallback(primaryCoachModel, fallbackCoachModel) { model ->
            collectStream(model, prompt)
        }
        val obj = JSONObject(jsonStr)
        val reply = obj.optString("reply").ifBlank { "That sounds interesting! Could you tell me a bit more about that?" }
        val feedback = SpeakingTurnFeedback(
            hasImportantMistake = obj.optBoolean("hasImportantMistake", false),
            mistakeOriginal = obj.optString("mistakeOriginal"),
            mistakeCorrected = obj.optString("mistakeCorrected"),
            naturalEnglish = obj.optString("naturalEnglish"),
            explanationEn = obj.optString("explanationEn"),
            explanationUr = obj.optString("explanationUr"),
            estimatedCefrLevel = CefrLevel.fromCode(obj.optString("estimatedCefrLevel", level.code)).code
        )
        return CoachReplyResult(replyText = reply, feedback = feedback)
    }

    override suspend fun evaluateSpeakingSession(
        turns: List<SpeakingTurn>,
        mode: PracticeMode,
        topic: String,
        currentLevel: CefrLevel,
        explanationLanguage: ExplanationLanguage
    ): SpeakingEvaluationReport {
        val transcript = turns.joinToString("\n") {
            "${if (it.isUser) "Learner" else "AI"}: ${it.text}"
        }
        val prompt = """
            Evaluate this English speaking practice session honestly and encouragingly.
            Mode: ${mode.title}
            Topic: $topic
            Learner current level: ${currentLevel.code}
            Explanation preference: ${explanationLanguage.label}

            Transcript:
            $transcript

            Provide 0-100 scores for overallScore, grammarScore, vocabularyScore, fluencyScore, structureScore, pronunciationScore (clarity/phrasing estimate), and confidenceScore.
            Give 3 specific, practical improvement tips, 2 weakAreas, and 2 suggestedAnswers (stronger example sentences).
            If Mode is IELTS-Style Practice, include an AI-estimated practice band like "6.5" in ieltsPracticeBand (never claim official IELTS).
        """.trimIndent()

        val jsonStr = runWithFallback(primaryEvalModel, fallbackEvalModel) { model ->
            collectStream(model, prompt)
        }
        val obj = JSONObject(jsonStr)
        return SpeakingEvaluationReport(
            mode = mode,
            topic = topic,
            overallScore = obj.optInt("overallScore", 74).coerceIn(0, 100),
            grammarScore = obj.optInt("grammarScore", 72).coerceIn(0, 100),
            vocabularyScore = obj.optInt("vocabularyScore", 75).coerceIn(0, 100),
            fluencyScore = obj.optInt("fluencyScore", 76).coerceIn(0, 100),
            structureScore = obj.optInt("structureScore", 73).coerceIn(0, 100),
            pronunciationScore = obj.optInt("pronunciationScore", 74).coerceIn(0, 100),
            confidenceScore = obj.optInt("confidenceScore", 78).coerceIn(0, 100),
            estimatedLevel = CefrLevel.fromCode(obj.optString("estimatedLevel", currentLevel.code)),
            tips = jsonArrayToList(obj.optJSONArray("tips")).take(3).ifEmpty {
                listOf("Speak in full sentences with clear connectors.", "Watch past-tense verbs like 'went' and 'met'.", "Practice 10 minutes daily out loud.")
            },
            summaryFeedback = obj.optString("summaryFeedback").ifBlank { "Great practice session! Keep speaking consistently every day." },
            suggestedAnswers = jsonArrayToList(obj.optJSONArray("suggestedAnswers")).take(3),
            weakAreas = jsonArrayToList(obj.optJSONArray("weakAreas")).take(3),
            ieltsPracticeBand = obj.optString("ieltsPracticeBand").takeIf { it.isNotBlank() && it != "null" }
        )
    }

    override suspend fun analyzePronunciationAttempt(
        targetSentence: String,
        spokenTranscript: String,
        explanationLanguage: ExplanationLanguage
    ): PronunciationFeedback {
        val prompt = """
            Compare what the learner was asked to say with the speech-to-text transcript.
            Target sentence: "$targetSentence"
            Recognized speech: "$spokenTranscript"
            Note: Speech-to-text may slightly miss accents; give supportive, realistic practice guidance (not medical accuracy).
            Return clarityEstimateScore (0-100), matchedWords, focusWords (difficult or missed words), tipEn, and Roman Urdu tipUr.
        """.trimIndent()

        val jsonStr = runWithFallback(primaryPronModel, fallbackPronModel) { model ->
            collectStream(model, prompt)
        }
        val obj = JSONObject(jsonStr)
        return PronunciationFeedback(
            clarityEstimateScore = obj.optInt("clarityEstimateScore", 78).coerceIn(0, 100),
            matchedWords = jsonArrayToList(obj.optJSONArray("matchedWords")),
            focusWords = jsonArrayToList(obj.optJSONArray("focusWords")),
            tipEn = obj.optString("tipEn").ifBlank { "Speak slowly and stress each syllable clearly." },
            tipUr = obj.optString("tipUr").ifBlank { "Har lafz ko aahista aur wazeh ada karein." }
        )
    }

    override fun streamTextChat(
        history: List<SpeakingTurn>,
        userMessage: String,
        personality: TutorPersonality,
        level: CefrLevel,
        explanationLanguage: ExplanationLanguage
    ): Flow<String> = flow {
        val langHint = if (explanationLanguage == ExplanationLanguage.UR) {
            "If the learner makes a key mistake, briefly include a helpful tip in English + Roman Urdu at the end."
        } else {
            "If the learner makes a key mistake, briefly include a simple 1-line grammar tip at the end."
        }
        val systemPrompt = """
            You are SpeakMate AI in Text Chat Mode.
            Personality: ${personality.title} — ${personality.instruction}
            Learner level: ${level.code}.
            Keep the main chat reply in natural English. $langHint
        """.trimIndent()

        val chatHistory: List<Content> = buildList {
            add(content("user") { text(systemPrompt) })
            add(content("model") { text("Understood! I'm ready to practice English with you.") })
            history.takeLast(10).forEach { turn ->
                add(content(if (turn.isUser) "user" else "model") { text(turn.text) })
            }
        }

        val fullText = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val chat = model.startChat(history = chatHistory)
            val sb = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                    emit(sb.toString())
                }
            }
            sb.toString()
        }
        if (fullText.isBlank()) {
            throw IllegalStateException("AI tutor returned an empty response.")
        }
    }

    override suspend fun generateVocabularyForGoal(
        goal: String,
        level: CefrLevel,
        existingWords: List<String>
    ): List<VocabularyWord> {
        val prompt = """
            Generate 5 practical English vocabulary words for a learner whose goal is "$goal" at CEFR level ${level.code}.
            Avoid repeating these words: ${existingWords.take(20).joinToString(", ")}.
            Include IPA pronunciation, simple English meaning, clear Roman Urdu meaning, natural example sentence, and difficultyLevel.
        """.trimIndent()

        val jsonStr = runWithFallback(primaryVocabModel, fallbackVocabModel) { model ->
            collectStream(model, prompt)
        }
        val arr = JSONObject(jsonStr).optJSONArray("words") ?: JSONArray()
        return (0 until arr.length()).mapNotNull { idx ->
            val item = arr.optJSONObject(idx) ?: return@mapNotNull null
            val word = item.optString("word").trim()
            if (word.isBlank()) return@mapNotNull null
            VocabularyWord(
                word = word,
                pronunciation = item.optString("pronunciation"),
                englishMeaning = item.optString("englishMeaning"),
                urduMeaning = item.optString("urduMeaning"),
                exampleSentence = item.optString("exampleSentence"),
                difficultyLevel = CefrLevel.fromCode(item.optString("difficultyLevel", level.code)).code
            )
        }
    }

    private fun jsonArrayToList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            arr.optString(i).takeIf { it.isNotBlank() }
        }
    }
}
