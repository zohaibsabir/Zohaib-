package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.data.SpeakMateCurriculum
import com.example.model.CefrLevel
import com.example.model.ExplanationLanguage
import com.example.model.UserProfile
import com.example.model.VocabularyWord
import com.example.ui.components.CefrBadge
import com.example.ui.components.FreeUserSponsorBanner

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyLessonScreen(
    profile: UserProfile,
    onSpeakText: (String) -> Unit,
    onSaveWord: (VocabularyWord) -> Unit,
    onStartSpeakingPrompt: (String) -> Unit,
    onLessonCompleted: (lessonTitle: String, quizPercent: Int, speakingDone: Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lessons = SpeakMateCurriculum.dailyLessons
    val lessonIndex = (profile.lessonsCompletedCount.toInt()) % lessons.size
    val lesson = lessons[lessonIndex]
    val useUrdu = ExplanationLanguage.fromCode(profile.explanationLanguage) == ExplanationLanguage.UR

    var questionIdx by remember(lesson.dayNumber) { mutableIntStateOf(0) }
    var selectedOption by remember(lesson.dayNumber) { mutableStateOf<Int?>(null) }
    var correctCount by remember(lesson.dayNumber) { mutableIntStateOf(0) }
    var quizFinished by remember(lesson.dayNumber) { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text("Day ${lesson.dayNumber}: ${lesson.topicTitle}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Grammar: ${lesson.grammarFocus}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("lesson_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Grammar spotlight
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Grammar Focus: ${lesson.grammarFocus}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(lesson.grammarTipEn, style = MaterialTheme.typography.bodyMedium)
                        if (useUrdu) {
                            Text("Urdu: ${lesson.grammarTipUr}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                // 5 Vocabulary Words
                Text("Today's 5 Key Words", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                lesson.vocabulary.forEach { word ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${word.word}  ${word.pronunciation}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(word.englishMeaning, style = MaterialTheme.typography.bodySmall)
                                Text("Urdu: ${word.urduMeaning}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { onSpeakText(word.word) }) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Pronounce ${word.word}")
                            }
                            IconButton(onClick = { onSaveWord(word) }) {
                                Icon(Icons.Filled.BookmarkAdd, contentDescription = "Save ${word.word}")
                            }
                        }
                    }
                }

                // Speaking exercise
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Speaking Exercise", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("\"${lesson.speakingPrompt}\"", style = MaterialTheme.typography.bodyMedium)
                        OutlinedButton(
                            onClick = { onStartSpeakingPrompt(lesson.speakingPrompt) },
                            modifier = Modifier.testTag("lesson_practice_speaking_button")
                        ) {
                            Text("Practice with AI Voice Coach")
                        }
                    }
                }

                // 5-Question Interactive Practice
                val questions = lesson.quizQuestions
                if (!quizFinished) {
                    val q = questions[questionIdx]
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Practice Question ${questionIdx + 1} of ${questions.size}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Text(q.question, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                            q.options.forEachIndexed { idx, opt ->
                                val chosen = selectedOption != null
                                val isCorrect = idx == q.correctIndex
                                val isSelected = selectedOption == idx
                                val container = when {
                                    !chosen -> MaterialTheme.colorScheme.surface
                                    isCorrect -> MaterialTheme.colorScheme.primaryContainer
                                    isSelected -> MaterialTheme.colorScheme.errorContainer
                                    else -> MaterialTheme.colorScheme.surface
                                }
                                OutlinedButton(
                                    onClick = {
                                        if (selectedOption == null) {
                                            selectedOption = idx
                                            if (idx == q.correctIndex) correctCount++
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("lesson_option_$idx")
                                ) {
                                    Surface(color = container, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = opt,
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.padding(6.dp)
                                        )
                                    }
                                }
                            }

                            if (selectedOption != null) {
                                Text(
                                    text = if (useUrdu) "${q.explanationEn}\nUrdu: ${q.explanationUr}" else q.explanationEn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = {
                                        if (questionIdx + 1 < questions.size) {
                                            questionIdx++
                                            selectedOption = null
                                        } else {
                                            quizFinished = true
                                            val pct = (correctCount * 100) / questions.size.coerceAtLeast(1)
                                            onLessonCompleted(lesson.topicTitle, pct, true)
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("lesson_next_question_button")
                                ) {
                                    Text(if (questionIdx + 1 < questions.size) "Next Question" else "Finish Daily Lesson")
                                }
                            }
                        }
                    }
                } else {
                    val finalScore = (((correctCount * 100) / questions.size) * 0.65f + 82f * 0.35f).toInt().coerceIn(50, 100)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Daily Score: $finalScore/100", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                            Text("Quiz: $correctCount/${questions.size} correct • Saved to your streak!", style = MaterialTheme.typography.bodyMedium)
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                                Text("Back to Dashboard")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VocabularyScreen(
    profile: UserProfile,
    vocabularyState: UiState<List<VocabularyWord>>,
    isGenerating: Boolean,
    isProActive: Boolean,
    freeMaxWords: Long,
    onSpeakText: (String) -> Unit,
    onSaveWord: (VocabularyWord) -> Unit,
    onPracticeWord: (VocabularyWord) -> Unit,
    onRemoveWord: (VocabularyWord) -> Unit,
    onGenerateAiWords: () -> Unit,
    onOpenPro: () -> Unit,
    modifier: Modifier = Modifier
) {
    var quizMode by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        if (quizMode) {
            val savedList = (vocabularyState as? UiState.Success)?.data.orEmpty()
            val pool = (savedList + SpeakMateCurriculum.starterVocabulary).distinctBy { it.word.lowercase() }
            VocabularyQuizView(
                words = pool,
                onFinish = { quizMode = false },
                modifier = Modifier.widthIn(max = 640.dp)
            )
            return@Box
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text("Vocabulary Builder", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        val count = (vocabularyState as? UiState.Success)?.data?.size ?: 0
                        Text(
                            text = if (isProActive) "$count saved words (Unlimited Pro)" else "$count / $freeMaxWords free words saved",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = { quizMode = true },
                        modifier = Modifier.testTag("vocab_daily_quiz_button")
                    ) {
                        Icon(Icons.Filled.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Quiz")
                    }
                }
            }

            item {
                Button(
                    onClick = onGenerateAiWords,
                    enabled = !isGenerating,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("vocab_generate_ai_button")
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Generating Words for ${profile.mainGoal}...")
                    } else {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("AI Generate 5 Words (${profile.mainGoal})")
                    }
                }
            }

            when (vocabularyState) {
                is UiState.Loading -> item {
                    CircularProgressIndicator(modifier = Modifier.padding(16.dp))
                }
                is UiState.Error -> item {
                    Text(vocabularyState.message, color = MaterialTheme.colorScheme.error)
                }
                is UiState.Success -> {
                    if (vocabularyState.data.isEmpty()) {
                        item {
                            Text(
                                text = "Your saved vocabulary is empty. Tap '+' on any starter word below or generate AI words for your goal!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        item {
                            Text("My Saved Words", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        items(vocabularyState.data, key = { it.id.ifBlank { it.word } }) { item ->
                            VocabularyWordCard(
                                word = item,
                                isSaved = true,
                                onListen = { onSpeakText(item.word) },
                                onPractice = {
                                    onSpeakText("${item.word}. ${item.exampleSentence}")
                                    onPracticeWord(item)
                                },
                                onSaveOrRemove = { onRemoveWord(item) }
                            )
                        }
                    }
                }
            }

            item {
                Text("Essential Starter Words (Urdu Support)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(SpeakMateCurriculum.starterVocabulary, key = { "starter_${it.word}" }) { starter ->
                VocabularyWordCard(
                    word = starter,
                    isSaved = false,
                    onListen = { onSpeakText(starter.word) },
                    onPractice = { onSpeakText("${starter.word}. ${starter.exampleSentence}") },
                    onSaveOrRemove = { onSaveWord(starter) }
                )
            }

            if (!isProActive) {
                item {
                    FreeUserSponsorBanner(onUpgradeClick = onOpenPro)
                }
            }
        }
    }
}

@Composable
private fun VocabularyWordCard(
    word: VocabularyWord,
    isSaved: Boolean,
    onListen: () -> Unit,
    onPractice: () -> Unit,
    onSaveOrRemove: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(word.word, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (word.pronunciation.isNotBlank()) {
                        Text(word.pronunciation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                CefrBadge(level = CefrLevel.fromCode(word.difficultyLevel))
            }

            Text(word.englishMeaning, style = MaterialTheme.typography.bodyMedium)
            Text("Urdu: ${word.urduMeaning}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
            Text("\"${word.exampleSentence}\"", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 4.dp)
            ) {
                OutlinedButton(onClick = onListen, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Listen", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(onClick = onPractice, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
                    Text(if (word.mastered) "Practiced (${word.practiceCount})" else "Practice Word", style = MaterialTheme.typography.labelMedium)
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = onSaveOrRemove) {
                    Icon(
                        imageVector = if (isSaved) Icons.Filled.Delete else Icons.Filled.Add,
                        contentDescription = if (isSaved) "Remove word" else "Save word",
                        tint = if (isSaved) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun VocabularyQuizView(
    words: List<VocabularyWord>,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val quizItems = remember(words) { words.shuffled().take(5) }
    var idx by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf<Int?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (idx >= quizItems.size) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                ) {
                    Text("Vocabulary Quiz Complete!", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("You scored $score / ${quizItems.size}", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(onClick = onFinish, modifier = Modifier.fillMaxWidth()) {
                        Text("Back to Vocabulary")
                    }
                }
            }
        } else {
            val target = quizItems[idx]
            val distractors = remember(idx, quizItems) {
                (SpeakMateCurriculum.starterVocabulary + words)
                    .filter { !it.word.equals(target.word, ignoreCase = true) }
                    .distinctBy { it.word }
                    .shuffled()
                    .take(3)
            }
            val options = remember(idx, target) {
                (listOf(target) + distractors).shuffled()
            }
            val correctIdx = options.indexOfFirst { it.word == target.word }

            Text("Daily Vocabulary Quiz • ${idx + 1}/${quizItems.size}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Which English word means:", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text(target.englishMeaning, style = MaterialTheme.typography.titleMedium)
                    Text("Urdu: ${target.urduMeaning}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.tertiary)

                    options.forEachIndexed { optIdx, optWord ->
                        OutlinedButton(
                            onClick = {
                                if (selected == null) {
                                    selected = optIdx
                                    if (optIdx == correctIdx) score++
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(optWord.word)
                        }
                    }

                    if (selected != null) {
                        Text(
                            text = if (selected == correctIdx) "Correct! '${target.word}'" else "Correct answer: '${target.word}'",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (selected == correctIdx) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                        Button(
                            onClick = {
                                idx++
                                selected = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (idx + 1 < quizItems.size) "Next Word" else "See Results")
                        }
                    }
                }
            }
        }
    }
}
