package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.SpeakMateCurriculum
import com.example.model.ExplanationLanguage
import com.example.model.PracticeMode
import com.example.model.SpeakingEvaluationReport
import com.example.model.SpeakingTurn
import com.example.model.UserProfile
import com.example.speech.SttState
import com.example.ui.ConversationUiState
import com.example.ui.components.CefrBadge
import com.example.ui.components.ScoreRingIndicator
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeakingStudioScreen(
    state: ConversationUiState,
    profile: UserProfile,
    sttState: SttState,
    isTtsSpeaking: Boolean,
    isProActive: Boolean,
    freeDailyMinutesLimit: Long,
    onStartDefaultSpeaking: () -> Unit,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onResetStt: () -> Unit,
    onSpeakText: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onSendMessage: (String) -> Unit,
    onAdvanceIeltsStage: (Int, String) -> Unit,
    onToggleExplanationLanguage: (ExplanationLanguage) -> Unit,
    onFinishAndScore: () -> Unit,
    onCloseReportAndReturn: () -> Unit,
    onOpenPro: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var draftText by remember { mutableStateOf("") }
    var permissionDeniedNote by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    val explanationLang = ExplanationLanguage.fromCode(profile.explanationLanguage)

    val reachedFreeLimit = !isProActive && profile.minutesPracticedToday >= freeDailyMinutesLimit

    LaunchedEffect(state.isActive) {
        if (!state.isActive && state.evaluationReport == null) {
            onStartDefaultSpeaking()
        }
    }

    LaunchedEffect(state.turns.size) {
        if (state.turns.isNotEmpty()) {
            listState.animateScrollToItem(state.turns.lastIndex)
        }
    }

    LaunchedEffect(sttState) {
        when (sttState) {
            is SttState.Partial -> if (sttState.text.isNotBlank()) draftText = sttState.text
            is SttState.Result -> {
                val spoken = sttState.text
                onResetStt()
                draftText = ""
                if (spoken.isNotBlank()) {
                    onSendMessage(spoken)
                }
            }
            else -> Unit
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedNote = null
            onStopSpeaking()
            onStartListening()
        } else {
            permissionDeniedNote = "Microphone access denied. You can enable it in Settings or type your message below."
        }
    }

    // Show full-screen evaluation report if completed
    val report = state.evaluationReport
    if (report != null) {
        EvaluationReportView(
            report = report,
            onDone = onCloseReportAndReturn,
            modifier = modifier
        )
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
    ) {
        TopAppBar(
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.img_tutor_avatar),
                        contentDescription = "AI Tutor",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = state.topic,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = "${state.mode.title} • Level ${profile.englishLevel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            navigationIcon = {
                IconButton(
                    onClick = {
                        onStopSpeaking()
                        onBack()
                    },
                    modifier = Modifier.testTag("speaking_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                IconButton(
                    onClick = {
                        val next = if (explanationLang == ExplanationLanguage.EN) {
                            ExplanationLanguage.UR
                        } else {
                            ExplanationLanguage.EN
                        }
                        onToggleExplanationLanguage(next)
                    },
                    modifier = Modifier.testTag("speaking_toggle_lang_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Translate, contentDescription = "Toggle English or Urdu explanations")
                    }
                }
                if (state.turns.any { it.isUser }) {
                    OutlinedButton(
                        onClick = onFinishAndScore,
                        enabled = !state.isEvaluating && !state.isAiThinking,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .testTag("finish_and_score_button")
                    ) {
                        if (state.isEvaluating) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.Assessment, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Score", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        )

        // IELTS stage guide & Part 2 prep timer if in IELTS mode
        if (state.mode == PracticeMode.IELTS) {
            IeltsStageHeader(
                stageIndex = state.ieltsStageIndex,
                onSelectStage = { idx, prompt ->
                    onAdvanceIeltsStage(idx, prompt)
                    onSpeakText(prompt)
                }
            )
        }

        // Free tier limit notice (gentle, no ads shown in speaking mode!)
        if (reachedFreeLimit) {
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "You've reached today's ${freeDailyMinutesLimit}m free limit.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = onOpenPro,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("speaking_upgrade_button")
                    ) {
                        Text("Go Pro", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // Conversation list
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(state.turns, key = { it.id }) { turn ->
                SpeakingTurnCard(
                    turn = turn,
                    explanationLanguage = explanationLang,
                    onPlayAudio = { onSpeakText(turn.text) }
                )
            }

            if (state.isAiThinking) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "SpeakMate AI is listening & preparing feedback...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Errors & STT status
        val statusNote = state.errorMessage ?: permissionDeniedNote ?: (sttState as? SttState.Error)?.message
        AnimatedVisibility(visible = !statusNote.isNullOrBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = statusNote.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        // Voice & Text Input Dock
        Surface(
            tonalElevation = 3.dp,
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val isListening = sttState is SttState.Listening || sttState is SttState.Partial
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = draftText,
                        onValueChange = { draftText = it },
                        placeholder = {
                            Text(if (isListening) "Listening..." else "Speak or type in English...")
                        },
                        maxLines = 3,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("speaking_text_input")
                    )

                    if (draftText.isNotBlank() && !isListening) {
                        IconButton(
                            onClick = {
                                val msg = draftText
                                draftText = ""
                                onSendMessage(msg)
                            },
                            enabled = !state.isAiThinking && !reachedFreeLimit,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .testTag("speaking_send_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send response",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    } else {
                        MicPulseButton(
                            isListening = isListening,
                            enabled = !state.isAiThinking && !reachedFreeLimit,
                            onClick = {
                                if (isListening) {
                                    onStopListening()
                                } else {
                                    val hasPerm = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasPerm) {
                                        permissionDeniedNote = null
                                        onStopSpeaking()
                                        onStartListening()
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            }
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                ) {
                    Text(
                        text = "Explanations: ${if (explanationLang == ExplanationLanguage.UR) "Urdu + EN" else "English"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isTtsSpeaking) {
                        Text(
                            text = "Stop AI Voice",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clickable(onClick = onStopSpeaking)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MicPulseButton(
    isListening: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "mic_pulse")
    val pulse by transition.animateFloat(
        initialValue = 1f,
        targetValue = if (isListening) 1.18f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(550),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(54.dp)
            .scale(pulse)
            .clip(CircleShape)
            .background(
                if (isListening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
            .testTag("speaking_mic_button")
    ) {
        Icon(
            imageVector = if (isListening) Icons.Filled.Stop else Icons.Filled.Mic,
            contentDescription = if (isListening) "Stop listening" else "Start speaking",
            tint = Color.White,
            modifier = Modifier.size(26.dp)
        )
    }
}

@Composable
private fun SpeakingTurnCard(
    turn: SpeakingTurn,
    explanationLanguage: ExplanationLanguage,
    onPlayAudio: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (turn.isUser) Alignment.End else Alignment.Start
    ) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (turn.isUser) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
            ),
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (turn.isUser) 18.dp else 4.dp,
                bottomEnd = if (turn.isUser) 4.dp else 18.dp
            ),
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = turn.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (turn.isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                )
                if (!turn.isUser) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onPlayAudio)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Listen to AI reply",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Listen",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        val fb = turn.feedback
        if (turn.isUser && fb != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Lightbulb,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (fb.hasImportantMistake) "Grammar & Natural Tip" else "Great! Natural Version",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = "Est. ${fb.estimatedCefrLevel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (fb.hasImportantMistake && fb.mistakeOriginal.isNotBlank()) {
                        Text(
                            text = "You said: \"${fb.mistakeOriginal}\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = "Better: \"${fb.mistakeCorrected}\"",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (fb.naturalEnglish.isNotBlank()) {
                        Text(
                            text = "Natural English: \"${fb.naturalEnglish}\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    val explanationText = if (explanationLanguage == ExplanationLanguage.UR) {
                        fb.explanationUr.ifBlank { fb.explanationEn }
                    } else {
                        fb.explanationEn
                    }
                    if (explanationText.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Why? $explanationText",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IeltsStageHeader(
    stageIndex: Int,
    onSelectStage: (Int, String) -> Unit
) {
    val scenario = SpeakMateCurriculum.defaultIeltsScenario
    val stages = listOf("Intro", "Part 1", "Part 2", "Part 3")
    var prepSeconds by remember { mutableIntStateOf(60) }
    var prepRunning by remember { mutableStateOf(false) }

    LaunchedEffect(prepRunning) {
        while (prepRunning && prepSeconds > 0) {
            delay(1000L)
            prepSeconds--
        }
        if (prepSeconds == 0) prepRunning = false
    }

    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
            Text(
                text = stringResource(R.string.ielts_disclaimer),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                stages.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = stageIndex == idx,
                        onClick = {
                            val prompt = when (idx) {
                                0 -> "Welcome to the IELTS-style practice interview. Please state your full name and what you currently do."
                                1 -> scenario.part1Questions.first()
                                2 -> "Part 2 Cue Card: ${scenario.part2CueCardTitle}. Points to cover: ${scenario.part2BulletPoints.joinToString(", ")}."
                                else -> scenario.part3Questions.first()
                            }
                            onSelectStage(idx, prompt)
                        },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
            if (stageIndex == 2) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = scenario.part2CueCardTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        scenario.part2BulletPoints.forEach { bullet ->
                            Text("• $bullet", style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "1-Min Prep Timer: ${prepSeconds}s",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            OutlinedButton(
                                onClick = {
                                    if (prepRunning) prepRunning = false
                                    else {
                                        if (prepSeconds == 0) prepSeconds = 60
                                        prepRunning = true
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                            ) {
                                Text(if (prepRunning) "Pause" else "Start Prep")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EvaluationReportView(
    report: SpeakingEvaluationReport,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "${report.mode.title} Report",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            if (report.mode == PracticeMode.IELTS) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${stringResource(R.string.ielts_disclaimer)}${report.ieltsPracticeBand?.let { " • Estimated Practice Band: $it" } ?: ""}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(18.dp)
                ) {
                    ScoreRingIndicator(
                        score = report.overallScore,
                        label = "/100",
                        ringSize = 96.dp
                    )
                    Spacer(modifier = Modifier.width(18.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Overall: ${report.overallScore}/100",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        CefrBadge(level = report.estimatedLevel)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = report.summaryFeedback,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Skill Breakdown", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    ScoreBarRow("Grammar", report.grammarScore)
                    ScoreBarRow("Vocabulary", report.vocabularyScore)
                    ScoreBarRow("Fluency", report.fluencyScore)
                    ScoreBarRow("Sentence Structure", report.structureScore)
                    ScoreBarRow("Pronunciation (Est.)", report.pronunciationScore)
                    ScoreBarRow("Confidence", report.confidenceScore)
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("3 Improvement Tips", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    report.tips.forEach { tip ->
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(tip, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            if (report.suggestedAnswers.isNotEmpty() || report.weakAreas.isNotEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (report.weakAreas.isNotEmpty()) {
                            Text("Focus Areas", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            report.weakAreas.forEach { area ->
                                Text("• $area", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        if (report.suggestedAnswers.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Stronger Sample Phrases", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            report.suggestedAnswers.forEach { ans ->
                                Text("\"$ans\"", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onDone,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("report_done_button")
            ) {
                Text("Save & Continue", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun ScoreBarRow(label: String, score: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text("$score/100", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
        LinearProgressIndicator(
            progress = { (score / 100f).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}
