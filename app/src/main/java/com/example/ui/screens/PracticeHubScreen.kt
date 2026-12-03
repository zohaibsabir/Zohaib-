package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.SpeakMateCurriculum
import com.example.model.ConversationTopic
import com.example.model.ExplanationLanguage
import com.example.model.InterviewRole
import com.example.model.TutorPersonality
import com.example.model.UserProfile
import com.example.speech.SttState
import com.example.ui.ChatUiState
import com.example.ui.PronunciationUiState
import com.example.ui.components.CefrBadge

@Composable
fun PracticeHubScreen(
    initialTab: Int = 0,
    isProActive: Boolean,
    profile: UserProfile,
    pronunciationState: PronunciationUiState,
    chatState: ChatUiState,
    sttState: SttState,
    onStartTopic: (ConversationTopic) -> Unit,
    onStartInterviewRole: (InterviewRole) -> Unit,
    onStartIelts: () -> Unit,
    onSelectPronunciationPrompt: (Int) -> Unit,
    onSpeakText: (String, Float) -> Unit,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onResetStt: () -> Unit,
    onEvaluatePronunciation: (String) -> Unit,
    onSelectChatPersonality: (TutorPersonality) -> Unit,
    onSendChatMessage: (String) -> Unit,
    onOpenPro: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 4)) }
    val tabs = listOf("Topics", "Interview", "IELTS", "Pronounce", "AI Chat")

    Column(modifier = modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title, maxLines = 1, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.testTag("practice_tab_${title.lowercase().replace(" ", "_")}")
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            when (selectedTab) {
                0 -> TopicsBrowserView(
                    isProActive = isProActive,
                    onSelectTopic = { topic ->
                        if (topic.proOnly && !isProActive) onOpenPro() else onStartTopic(topic)
                    },
                    modifier = Modifier.widthIn(max = 640.dp)
                )
                1 -> InterviewRolesView(
                    isProActive = isProActive,
                    onSelectRole = { role ->
                        if (role.proOnly && !isProActive) onOpenPro() else onStartInterviewRole(role)
                    },
                    modifier = Modifier.widthIn(max = 640.dp)
                )
                2 -> IeltsLauncherView(
                    isProActive = isProActive,
                    onStartIelts = {
                        if (!isProActive) onOpenPro() else onStartIelts()
                    },
                    modifier = Modifier.widthIn(max = 640.dp)
                )
                3 -> PronunciationPracticeView(
                    state = pronunciationState,
                    profile = profile,
                    sttState = sttState,
                    onSelectPrompt = onSelectPronunciationPrompt,
                    onSpeakText = onSpeakText,
                    onStartListening = onStartListening,
                    onStopListening = onStopListening,
                    onResetStt = onResetStt,
                    onEvaluate = onEvaluatePronunciation,
                    modifier = Modifier.widthIn(max = 640.dp)
                )
                else -> AiTextChatView(
                    state = chatState,
                    onSelectPersonality = onSelectChatPersonality,
                    onSendMessage = onSendChatMessage,
                    onSpeakText = { onSpeakText(it, 1.0f) },
                    modifier = Modifier.widthIn(max = 640.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TopicsBrowserView(
    isProActive: Boolean,
    onSelectTopic: (ConversationTopic) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(SpeakMateCurriculum.topicCategories, key = { it.id }) { category ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Forum,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(category.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(category.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        category.topics.forEach { topic ->
                            val locked = topic.proOnly && !isProActive
                            FilterChip(
                                selected = false,
                                onClick = { onSelectTopic(topic) },
                                label = { Text(topic.title) },
                                leadingIcon = if (locked) {
                                    { Icon(Icons.Filled.Lock, contentDescription = "Pro Topic", modifier = Modifier.size(16.dp)) }
                                } else null,
                                modifier = Modifier.testTag("topic_chip_${topic.id}")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InterviewRolesView(
    isProActive: Boolean,
    onSelectRole: (InterviewRole) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "AI Interview Simulator",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Select a role. SpeakMate AI interviews you one question at a time and scores communication, grammar, confidence & suggested answers.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        items(SpeakMateCurriculum.interviewRoles, key = { it.id }) { role ->
            val locked = role.proOnly && !isProActive
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectRole(role) }
                    .testTag("interview_role_${role.id}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Icon(
                        imageVector = if (locked) Icons.Filled.Lock else Icons.Filled.Work,
                        contentDescription = null,
                        tint = if (locked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(role.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(role.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        text = if (locked) "PRO" else "Start",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (locked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun IeltsLauncherView(
    isProActive: Boolean,
    onStartIelts: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scenario = SpeakMateCurriculum.defaultIeltsScenario
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.tertiaryContainer,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = stringResource(R.string.ielts_disclaimer),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.padding(12.dp)
            )
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "IELTS-Style Speaking Simulator",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "Topic: ${scenario.title}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text("• Introduction & warm-up", style = MaterialTheme.typography.bodyMedium)
                Text("• Part 1: Familiar work & hometown Q&A", style = MaterialTheme.typography.bodyMedium)
                Text("• Part 2: Cue Card with 1-minute prep timer", style = MaterialTheme.typography.bodyMedium)
                Text("• Part 3: Analytical two-way discussion", style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = onStartIelts,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("start_ielts_button")
                ) {
                    if (!isProActive) {
                        Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Unlock with SpeakMate Pro")
                    } else {
                        Text("Start IELTS-Style Practice")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PronunciationPracticeView(
    state: PronunciationUiState,
    profile: UserProfile,
    sttState: SttState,
    onSelectPrompt: (Int) -> Unit,
    onSpeakText: (String, Float) -> Unit,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onResetStt: () -> Unit,
    onEvaluate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prompts = SpeakMateCurriculum.pronunciationPrompts
    val current = prompts.getOrElse(state.selectedPromptIndex) { prompts.first() }
    var manualAttempt by remember { mutableStateOf("") }
    var permNote by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(sttState) {
        if (sttState is SttState.Result) {
            val text = sttState.text
            onResetStt()
            manualAttempt = text
            onEvaluate(text)
        }
    }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permNote = null
            onStartListening()
        } else {
            permNote = "Microphone permission is needed to capture pronunciation."
        }
    }

    val isListening = sttState is SttState.Listening || sttState is SttState.Partial

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = stringResource(R.string.pronunciation_disclaimer),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(10.dp)
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            prompts.forEachIndexed { idx, p ->
                FilterChip(
                    selected = state.selectedPromptIndex == idx,
                    onClick = { onSelectPrompt(idx) },
                    label = { Text("Sentence ${idx + 1}") }
                )
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Practice Sentence", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    CefrBadge(level = current.level)
                }
                Text(
                    text = "\"${current.sentence}\"",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = current.phoneticHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "Focus words: ${current.difficultWords.joinToString(" • ")}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.tertiary
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = { onSpeakText(current.sentence, 1.0f) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pronounce_normal_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Normal")
                    }
                    OutlinedButton(
                        onClick = { onSpeakText(current.sentence, 0.68f) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pronounce_slow_button")
                    ) {
                        Icon(Icons.Filled.SlowMotionVideo, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Slow")
                    }
                }

                Button(
                    onClick = {
                        if (isListening) {
                            onStopListening()
                        } else {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) {
                                permNote = null
                                onStartListening()
                            } else {
                                micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("pronounce_record_button")
                ) {
                    Icon(if (isListening) Icons.Filled.Stop else Icons.Filled.Mic, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isListening) "Stop Recording" else "Speak & Check Pronunciation")
                }

                OutlinedTextField(
                    value = manualAttempt,
                    onValueChange = { manualAttempt = it },
                    label = { Text("Recognized / Typed Practice Check") },
                    trailingIcon = {
                        IconButton(onClick = { onEvaluate(manualAttempt) }) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Check")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (!permNote.isNullOrBlank() || !state.errorMessage.isNullOrBlank()) {
            Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = permNote ?: state.errorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        if (state.isAnalyzing) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Text("Analyzing clarity & focus words...")
            }
        }

        val fb = state.feedback
        if (fb != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Practice Clarity Estimate: ${fb.clarityEstimateScore}/100",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (fb.focusWords.isNotEmpty()) {
                        Text(
                            text = "Practice these words slowly: ${fb.focusWords.joinToString(", ")}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    val tip = if (ExplanationLanguage.fromCode(profile.explanationLanguage) == ExplanationLanguage.UR) {
                        "${fb.tipEn}\nUrdu Tip: ${fb.tipUr}"
                    } else fb.tipEn
                    Text(tip, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiTextChatView(
    state: ChatUiState,
    onSelectPersonality: (TutorPersonality) -> Unit,
    onSendMessage: (String) -> Unit,
    onSpeakText: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var input by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            TutorPersonality.entries.forEach { p ->
                FilterChip(
                    selected = state.personality == p,
                    onClick = { onSelectPersonality(p) },
                    label = { Text(p.title, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(state.messages, key = { it.id }) { msg ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = if (msg.isUser) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (msg.isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.widthIn(max = 310.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (msg.isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                            if (!msg.isUser) {
                                Spacer(modifier = Modifier.height(4.dp))
                                IconButton(
                                    onClick = { onSpeakText(msg.text) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "Listen",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (state.isStreaming) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.widthIn(max = 310.dp)
                    ) {
                        Text(
                            text = state.streamingBuffer.ifBlank { "Typing..." },
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }

        if (!state.errorMessage.isNullOrBlank()) {
            Surface(color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = state.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Chat with ${state.personality.title}...") },
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_chat_input")
            )
            IconButton(
                onClick = {
                    val msg = input
                    input = ""
                    onSendMessage(msg)
                },
                enabled = input.isNotBlank() && !state.isStreaming,
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .testTag("ai_chat_send")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Color.White)
            }
        }
    }
}
