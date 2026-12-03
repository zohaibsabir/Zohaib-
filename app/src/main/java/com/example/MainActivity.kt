package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.FirebaseAiTutorEngine
import com.example.auth.attemptAutoSignIn
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.billing.BillingManager
import com.example.core.UiState
import com.example.core.configureAppCheck
import com.example.data.SpeakMateCurriculum
import com.example.data.SpeakMateRepository
import com.example.model.PracticeMode
import com.example.model.UserProfile
import com.example.speech.AndroidSpeechRecognizerEngine
import com.example.speech.AndroidTextToSpeechEngine
import com.example.ui.SpeakMateViewModel
import com.example.ui.components.SpeakMateProPaywallSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DailyLessonScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PracticeHubScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.SpeakingStudioScreen
import com.example.ui.screens.VocabularyScreen
import com.example.ui.theme.SpeakMateTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            SpeakMateTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    SpeakMateAppNavigation()
                }
            }
        }
    }
}

private enum class AppDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("dashboard", R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home),
    SPEAK("speaking", R.string.nav_speak, Icons.Filled.Mic, Icons.Outlined.Mic),
    PRACTICE("practice", R.string.nav_practice, Icons.Filled.Forum, Icons.Outlined.Forum),
    VOCAB("vocabulary", R.string.nav_vocab, Icons.AutoMirrored.Filled.MenuBook, Icons.AutoMirrored.Outlined.MenuBook),
    PROGRESS("progress", R.string.nav_progress, Icons.AutoMirrored.Filled.TrendingUp, Icons.AutoMirrored.Outlined.TrendingUp)
}

@Composable
fun SpeakMateAppNavigation() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    LaunchedEffect(Unit) {
        if (auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            AuthenticatedSpeakMateShell(
                currentUserId = user.uid,
                displayName = user.displayName.orEmpty(),
                onSignOutRequested = {
                    signOut(credentialManager = credentialManager, scope = scope)
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedSpeakMateShell(
    currentUserId: String,
    displayName: String,
    onSignOutRequested: () -> Unit
) {
    val context = LocalContext.current
    val viewModel: SpeakMateViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                SpeakMateViewModel(
                    repository = SpeakMateRepository(db),
                    aiTutor = FirebaseAiTutorEngine(),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val sttEngine = remember(context) { AndroidSpeechRecognizerEngine(context) }
    val ttsEngine = remember(context) { AndroidTextToSpeechEngine(context) }
    val billingManager = remember(context) { BillingManager(context) }

    DisposableEffect(sttEngine, ttsEngine, billingManager) {
        onDispose {
            sttEngine.release()
            ttsEngine.release()
            billingManager.release()
        }
    }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val sessionsState by viewModel.sessionsState.collectAsStateWithLifecycle()
    val vocabularyState by viewModel.vocabularyState.collectAsStateWithLifecycle()
    val subscriptionConfig by viewModel.subscriptionConfig.collectAsStateWithLifecycle()
    val onboardingBusy by viewModel.onboardingBusy.collectAsStateWithLifecycle()
    val onboardingError by viewModel.onboardingError.collectAsStateWithLifecycle()
    val conversationState by viewModel.conversationState.collectAsStateWithLifecycle()
    val chatState by viewModel.chatState.collectAsStateWithLifecycle()
    val pronunciationState by viewModel.pronunciationState.collectAsStateWithLifecycle()
    val vocabGenBusy by viewModel.vocabGenBusy.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()

    val sttState by sttEngine.state.collectAsStateWithLifecycle()
    val isTtsSpeaking by ttsEngine.isSpeaking.collectAsStateWithLifecycle()
    val isProActive by billingManager.isProActive.collectAsStateWithLifecycle()
    val productDetailsMap by billingManager.productDetailsMap.collectAsStateWithLifecycle()
    val billingStatus by billingManager.statusMessage.collectAsStateWithLifecycle()

    LaunchedEffect(subscriptionConfig) {
        billingManager.connectAndSync(subscriptionConfig)
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    when (val pState = profileState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = pState.message,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
        is UiState.Success -> {
            val profile = pState.data
            if (profile == null || !profile.onboardingDone) {
                OnboardingScreen(
                    initialName = displayName,
                    isSaving = onboardingBusy,
                    errorMessage = onboardingError,
                    onComplete = { name, ageRange, level, nativeLang, goal, mins ->
                        viewModel.completeOnboarding(name, ageRange, level, nativeLang, goal, mins)
                    }
                )
            } else {
                SpeakMateMainScaffold(
                    profile = profile,
                    viewModel = viewModel,
                    sessionsState = sessionsState,
                    vocabularyState = vocabularyState,
                    subscriptionConfig = subscriptionConfig,
                    conversationState = conversationState,
                    chatState = chatState,
                    pronunciationState = pronunciationState,
                    vocabGenBusy = vocabGenBusy,
                    sttState = sttState,
                    isTtsSpeaking = isTtsSpeaking,
                    isProActive = isProActive,
                    productDetailsMap = productDetailsMap,
                    billingStatus = billingStatus,
                    snackbarHostState = snackbarHostState,
                    onStartListening = { sttEngine.startListening("en-US") },
                    onStopListening = { sttEngine.stopListening() },
                    onResetStt = { sttEngine.resetState() },
                    onSpeakText = { txt, rate -> ttsEngine.speak(txt, rate) },
                    onStopTts = { ttsEngine.stop() },
                    onLaunchBilling = { activity, productId -> billingManager.launchSubscriptionFlow(activity, productId) },
                    onClearBillingMsg = { billingManager.clearMessage() },
                    onSignOut = {
                        ttsEngine.stop()
                        sttEngine.release()
                        onSignOutRequested()
                    }
                )
            }
        }
    }
}

@Composable
private fun SpeakMateMainScaffold(
    profile: UserProfile,
    viewModel: SpeakMateViewModel,
    sessionsState: UiState<List<com.example.model.PracticeSession>>,
    vocabularyState: UiState<List<com.example.model.VocabularyWord>>,
    subscriptionConfig: com.example.model.SubscriptionConfig,
    conversationState: com.example.ui.ConversationUiState,
    chatState: com.example.ui.ChatUiState,
    pronunciationState: com.example.ui.PronunciationUiState,
    vocabGenBusy: Boolean,
    sttState: com.example.speech.SttState,
    isTtsSpeaking: Boolean,
    isProActive: Boolean,
    productDetailsMap: Map<String, com.android.billingclient.api.ProductDetails>,
    billingStatus: String?,
    snackbarHostState: SnackbarHostState,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onResetStt: () -> Unit,
    onSpeakText: (String, Float) -> Unit,
    onStopTts: () -> Unit,
    onLaunchBilling: (android.app.Activity, String) -> Unit,
    onClearBillingMsg: () -> Unit,
    onSignOut: () -> Unit
) {
    var activeDest by remember { mutableStateOf(AppDestination.HOME) }
    var showDailyLesson by remember { mutableStateOf(false) }
    var practiceInitialTab by remember { mutableIntStateOf(0) }
    var showPaywall by remember { mutableStateOf(false) }

    if (showDailyLesson) {
        BackHandler { showDailyLesson = false }
    } else if (activeDest != AppDestination.HOME) {
        BackHandler {
            onStopTts()
            activeDest = AppDestination.HOME
        }
    }

    val showBottomChrome = !showDailyLesson && activeDest != AppDestination.SPEAK

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showBottomChrome && !useRail) {
                    NavigationBar {
                        AppDestination.entries.forEach { dest ->
                            val selected = activeDest == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeDest = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes), maxLines = 1) },
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showBottomChrome && useRail) {
                    NavigationRail {
                        AppDestination.entries.forEach { dest ->
                            val selected = activeDest == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeDest = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    if (showDailyLesson) {
                        DailyLessonScreen(
                            profile = profile,
                            onSpeakText = { onSpeakText(it, 1.0f) },
                            onSaveWord = { viewModel.saveWord(it, profile, isProActive) },
                            onStartSpeakingPrompt = { prompt ->
                                showDailyLesson = false
                                viewModel.startSpeakingSession(
                                    mode = PracticeMode.SPEAKING,
                                    topic = "Daily Lesson Speaking",
                                    starterPrompt = prompt
                                )
                                activeDest = AppDestination.SPEAK
                                onSpeakText(prompt, 1.0f)
                            },
                            onLessonCompleted = { title, pct, speakingDone ->
                                viewModel.completeDailyLesson(profile, title, pct, speakingDone)
                            },
                            onBack = { showDailyLesson = false }
                        )
                    } else {
                        when (activeDest) {
                            AppDestination.HOME -> DashboardScreen(
                                profile = profile,
                                isProActive = isProActive,
                                freeDailyMinutesLimit = subscriptionConfig.freeDailyMinutes,
                                onStartSpeaking = {
                                    val starter = "Hi ${profile.name}! How was your day today?"
                                    viewModel.startSpeakingSession(
                                        mode = PracticeMode.SPEAKING,
                                        topic = "Daily Speaking Practice",
                                        starterPrompt = starter
                                    )
                                    activeDest = AppDestination.SPEAK
                                    onSpeakText(starter, 1.0f)
                                },
                                onDailyLesson = { showDailyLesson = true },
                                onPracticeConversation = {
                                    practiceInitialTab = 0
                                    activeDest = AppDestination.PRACTICE
                                },
                                onInterviewPractice = {
                                    practiceInitialTab = 1
                                    activeDest = AppDestination.PRACTICE
                                },
                                onVocabulary = { activeDest = AppDestination.VOCAB },
                                onMyProgress = { activeDest = AppDestination.PROGRESS },
                                onOpenPro = { showPaywall = true }
                            )

                            AppDestination.SPEAK -> SpeakingStudioScreen(
                                state = conversationState,
                                profile = profile,
                                sttState = sttState,
                                isTtsSpeaking = isTtsSpeaking,
                                isProActive = isProActive,
                                freeDailyMinutesLimit = subscriptionConfig.freeDailyMinutes,
                                onStartDefaultSpeaking = {
                                    val starter = "Hi ${profile.name}! How was your day today?"
                                    viewModel.startSpeakingSession(
                                        mode = PracticeMode.SPEAKING,
                                        topic = "Daily Speaking Practice",
                                        starterPrompt = starter
                                    )
                                    onSpeakText(starter, 1.0f)
                                },
                                onStartListening = onStartListening,
                                onStopListening = onStopListening,
                                onResetStt = onResetStt,
                                onSpeakText = { onSpeakText(it, 1.0f) },
                                onStopSpeaking = onStopTts,
                                onSendMessage = { msg ->
                                    viewModel.sendSpokenOrTypedMessage(msg, profile) { reply ->
                                        onSpeakText(reply, 1.0f)
                                    }
                                },
                                onAdvanceIeltsStage = { stageIdx, prompt ->
                                    viewModel.advanceIeltsStage(stageIdx, prompt)
                                },
                                onToggleExplanationLanguage = { viewModel.updateExplanationLanguage(it) },
                                onFinishAndScore = {
                                    onStopTts()
                                    viewModel.finishAndEvaluateSession(profile)
                                },
                                onCloseReportAndReturn = {
                                    viewModel.clearSessionReport()
                                    activeDest = AppDestination.HOME
                                },
                                onOpenPro = { showPaywall = true },
                                onBack = { activeDest = AppDestination.HOME }
                            )

                            AppDestination.PRACTICE -> PracticeHubScreen(
                                initialTab = practiceInitialTab,
                                isProActive = isProActive,
                                profile = profile,
                                pronunciationState = pronunciationState,
                                chatState = chatState,
                                sttState = sttState,
                                onStartTopic = { topic ->
                                    viewModel.startSpeakingSession(
                                        mode = PracticeMode.SPEAKING,
                                        topic = topic.title,
                                        starterPrompt = topic.starterPrompt
                                    )
                                    activeDest = AppDestination.SPEAK
                                    onSpeakText(topic.starterPrompt, 1.0f)
                                },
                                onStartInterviewRole = { role ->
                                    viewModel.startSpeakingSession(
                                        mode = PracticeMode.INTERVIEW,
                                        topic = role.title,
                                        starterPrompt = role.openingQuestion,
                                        interviewRole = role
                                    )
                                    activeDest = AppDestination.SPEAK
                                    onSpeakText(role.openingQuestion, 1.0f)
                                },
                                onStartIelts = {
                                    val intro = "Welcome to the IELTS-style speaking practice session. Please introduce yourself briefly, and let's start Part 1: ${SpeakMateCurriculum.defaultIeltsScenario.part1Questions.first()}"
                                    viewModel.startSpeakingSession(
                                        mode = PracticeMode.IELTS,
                                        topic = SpeakMateCurriculum.defaultIeltsScenario.title,
                                        starterPrompt = intro
                                    )
                                    activeDest = AppDestination.SPEAK
                                    onSpeakText(intro, 1.0f)
                                },
                                onSelectPronunciationPrompt = { viewModel.selectPronunciationPrompt(it) },
                                onSpeakText = onSpeakText,
                                onStartListening = onStartListening,
                                onStopListening = onStopListening,
                                onResetStt = onResetStt,
                                onEvaluatePronunciation = { viewModel.evaluatePronunciation(it, profile) },
                                onSelectChatPersonality = { viewModel.setChatPersonality(it) },
                                onSendChatMessage = { viewModel.sendTextChatMessage(it, profile) },
                                onOpenPro = { showPaywall = true }
                            )

                            AppDestination.VOCAB -> VocabularyScreen(
                                profile = profile,
                                vocabularyState = vocabularyState,
                                isGenerating = vocabGenBusy,
                                isProActive = isProActive,
                                freeMaxWords = subscriptionConfig.freeMaxWords,
                                onSpeakText = { onSpeakText(it, 1.0f) },
                                onSaveWord = { viewModel.saveWord(it, profile, isProActive) },
                                onPracticeWord = { viewModel.practiceWord(it) },
                                onRemoveWord = { viewModel.removeWord(it) },
                                onGenerateAiWords = { viewModel.generateAiWords(profile, isProActive) },
                                onOpenPro = { showPaywall = true }
                            )

                            AppDestination.PROGRESS -> ProgressScreen(
                                profile = profile,
                                sessionsState = sessionsState,
                                isProActive = isProActive,
                                onChangeLevel = { viewModel.updateCefrLevel(it) },
                                onChangeExplanationLanguage = { viewModel.updateExplanationLanguage(it) },
                                onChangeDailyGoal = { viewModel.updateDailyGoal(it) },
                                onOpenPro = { showPaywall = true },
                                onSignOut = onSignOut
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPaywall) {
        SpeakMateProPaywallSheet(
            config = subscriptionConfig,
            productDetailsMap = productDetailsMap,
            isProActive = isProActive,
            billingStatusMessage = billingStatus,
            onDismiss = {
                onClearBillingMsg()
                showPaywall = false
            },
            onSelectPlan = onLaunchBilling
        )
    }
}
