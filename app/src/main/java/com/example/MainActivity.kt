package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.GeminiAiLearningRepository
import com.example.data.SkillBridgeFirestoreRepository
import com.example.firebase.configureAppCheck
import com.example.firebase.signOut
import com.example.model.NavDestination
import com.example.ui.SkillBridgeUiState
import com.example.ui.SkillBridgeViewModel
import com.example.ui.components.SkillBridgeSidebarContent
import com.example.ui.components.SkillBridgeTopBar
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.GapAnalysisScreen
import com.example.ui.screens.LandingScreen
import com.example.ui.screens.LearningPathScreen
import com.example.ui.screens.QuizScreen
import com.example.ui.screens.SkillsMatrixScreen
import com.example.ui.theme.SkillBridgeAITheme
import com.example.ui.theme.SkillBridgeTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must run before setContent, ViewModels, or any Firebase operation.
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            SkillBridgeAITheme {
                AuthGatedRoot()
            }
        }
    }
}

@Composable
private fun AuthGatedRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val user = currentUser!!
        val uid = user.uid
        key(uid) {
            val viewModel: SkillBridgeViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        SkillBridgeViewModel(
                            aiRepository = GeminiAiLearningRepository(),
                            firestoreRepository = SkillBridgeFirestoreRepository(context.applicationContext),
                            userDisplayName = user.displayName,
                            userEmail = user.email
                        )
                    }
                }
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            DisposableEffect(uid) {
                viewModel.ensureCloudSyncActive()
                onDispose {
                    viewModel.stopCloudSync()
                }
            }

            SkillBridgeAITheme(darkTheme = uiState.isDarkMode) {
                SkillBridgeApp(
                    uiState = uiState,
                    viewModel = viewModel,
                    onSignOut = {
                        viewModel.stopCloudSync()
                        signOut(
                            credentialManager = credentialManager,
                            scope = scope,
                            onSignOutComplete = { currentUser = null }
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun SkillBridgeApp(
    uiState: SkillBridgeUiState,
    viewModel: SkillBridgeViewModel,
    onSignOut: () -> Unit
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    BackHandler(enabled = drawerState.isOpen || uiState.currentDestination != NavDestination.LANDING) {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else {
            viewModel.navigateBack()
        }
    }

    val pendingPathCount = uiState.learningPath.count { !it.isCompleted }
    val gapCount = uiState.learningGaps.size

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val usePermanentSidebar = maxWidth >= 840.dp

        val sidebarContent: @Composable () -> Unit = {
            SkillBridgeSidebarContent(
                currentDestination = uiState.currentDestination,
                profile = uiState.studentProfile,
                gapCount = gapCount,
                pendingPathCount = pendingPathCount,
                isDarkMode = uiState.isDarkMode,
                onNavigate = { destination ->
                    viewModel.navigateTo(destination)
                    if (!usePermanentSidebar) {
                        scope.launch { drawerState.close() }
                    }
                },
                onToggleDarkMode = viewModel::toggleDarkMode,
                onResetSampleData = viewModel::resetPrototypeData,
                onSignOut = onSignOut
            )
        }

        val appBody: @Composable () -> Unit = {
            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    SkillBridgeTopBar(
                        currentDestination = uiState.currentDestination,
                        showMenuButton = !usePermanentSidebar,
                        isDarkMode = uiState.isDarkMode,
                        onOpenMenu = { scope.launch { drawerState.open() } },
                        onStartQuiz = { viewModel.startQuizForTopic("all") },
                        onToggleDarkMode = viewModel::toggleDarkMode,
                        onAvatarClick = { viewModel.navigateTo(NavDestination.DASHBOARD) }
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier.fillMaxSize()

                    Crossfade(
                        targetState = uiState.currentDestination,
                        modifier = Modifier
                            .widthIn(max = 1120.dp)
                            .fillMaxSize()
                            .clipToBounds(),
                        animationSpec = tween(durationMillis = 220),
                        label = "screen_crossfade"
                    ) { destination ->
                        when (destination) {
                            NavDestination.LANDING -> LandingScreen(
                                onExploreDashboard = { viewModel.navigateTo(NavDestination.DASHBOARD) },
                                onStartQuiz = { viewModel.startQuizForTopic("all") },
                                onOpenGapAnalysis = { viewModel.navigateTo(NavDestination.GAP_ANALYSIS) },
                                modifier = contentModifier
                            )

                            NavDestination.DASHBOARD -> DashboardScreen(
                                uiState = uiState,
                                onStartQuiz = viewModel::startQuizForTopic,
                                onTimeframeSelected = viewModel::selectTimeframe,
                                onChartPointSelected = viewModel::selectChartPoint,
                                onRunGapAnalysis = viewModel::runAiGapAnalysis,
                                onRegeneratePath = viewModel::regenerateLearningPath,
                                onTogglePathStep = viewModel::toggleLearningPathStep,
                                onNavigate = viewModel::navigateTo,
                                modifier = contentModifier
                            )

                            NavDestination.QUIZ -> QuizScreen(
                                session = uiState.quizSession,
                                quizScores = uiState.quizScores,
                                onSelectTopic = viewModel::selectQuizTopicChip,
                                onBeginQuiz = viewModel::beginCurrentQuiz,
                                onReturnToLobby = viewModel::returnToQuizLobby,
                                onSelectOption = viewModel::selectQuizOption,
                                onJumpToQuestion = viewModel::jumpToQuizQuestion,
                                onPreviousQuestion = viewModel::previousQuizQuestion,
                                onNextQuestion = viewModel::nextQuizQuestion,
                                onRequestSubmitQuiz = viewModel::requestSubmitQuiz,
                                onConfirmSubmitQuiz = viewModel::submitQuiz,
                                onDismissSubmitDialog = viewModel::dismissSubmitDialog,
                                onSelectReviewFilter = viewModel::setQuizReviewFilter,
                                onRetryMissed = viewModel::retryMissedQuestions,
                                onReturnDashboard = { viewModel.navigateTo(NavDestination.DASHBOARD) },
                                onViewGapAnalysis = { viewModel.navigateTo(NavDestination.GAP_ANALYSIS) },
                                onAnalyzeRootCauses = viewModel::startRootCauseAnalysisFromLatestQuiz,
                                rootCauseState = uiState.rootCauseState,
                                cloudSyncError = uiState.cloudSyncError,
                                onSelectDiagnosticAnswer = viewModel::selectDiagnosticAnswer,
                                onSubmitDiagnosticChecks = viewModel::submitDiagnosticChecks,
                                onToggleExpandedConfirmedGap = viewModel::toggleExpandedConfirmedGap,
                                onSelectProgressivePracticeOption = viewModel::selectProgressivePracticeOption,
                                onSubmitGapReassessment = viewModel::submitGapReassessment,
                                onSyncConfirmedGapsToLearningPath = viewModel::syncConfirmedGapsToLearningPath,
                                onOpenLearningPath = { viewModel.navigateTo(NavDestination.LEARNING_PATH) },
                                onRetryRootCauseAnalysis = viewModel::retryRootCauseAnalysis,
                                onResetRootCauseEngine = viewModel::resetRootCauseEngine,
                                generatingPracticeGapId = uiState.generatingPracticeGapId,
                                onGeneratePractice = viewModel::generateProgressivePractice,
                                isGeneratingGapPlan = uiState.isGeneratingGapPlan,
                                onGenerateGapPlan = viewModel::generatePlanFromConfirmedGaps,
                                modifier = contentModifier
                            )

                            NavDestination.GAP_ANALYSIS -> GapAnalysisScreen(
                                uiState = uiState,
                                onRunGapAnalysis = viewModel::runAiGapAnalysis,
                                onStartTopicQuiz = viewModel::startQuizForTopic,
                                onNavigate = viewModel::navigateTo,
                                onStartRootCauseAnalysis = viewModel::startRootCauseAnalysisFromLatestQuiz,
                                onSelectDiagnosticAnswer = viewModel::selectDiagnosticAnswer,
                                onSubmitDiagnosticChecks = viewModel::submitDiagnosticChecks,
                                onToggleExpandedConfirmedGap = viewModel::toggleExpandedConfirmedGap,
                                onSelectProgressivePracticeOption = viewModel::selectProgressivePracticeOption,
                                onSubmitGapReassessment = viewModel::submitGapReassessment,
                                onSyncConfirmedGapsToLearningPath = viewModel::syncConfirmedGapsToLearningPath,
                                onRetryRootCauseAnalysis = viewModel::retryRootCauseAnalysis,
                                onResetRootCauseEngine = viewModel::resetRootCauseEngine,
                                onGenerateProgressivePractice = viewModel::generateProgressivePractice,
                                onGenerateGapPlan = viewModel::generatePlanFromConfirmedGaps,
                                modifier = contentModifier
                            )

                            NavDestination.LEARNING_PATH -> LearningPathScreen(
                                uiState = uiState,
                                onToggleStep = viewModel::toggleLearningPathStep,
                                onRegeneratePath = viewModel::regenerateLearningPath,
                                onStartTopicQuiz = viewModel::startQuizForTopic,
                                onGeneratePlanFromConfirmedGaps = viewModel::generatePlanFromConfirmedGaps,
                                onToggleExpandedGap = viewModel::toggleExpandedConfirmedGap,
                                onGenerateProgressivePractice = viewModel::generateProgressivePractice,
                                onSelectProgressivePracticeOption = viewModel::selectProgressivePracticeOption,
                                onSubmitGapReassessment = viewModel::submitGapReassessment,
                                onOpenGapAnalysis = { viewModel.navigateTo(NavDestination.GAP_ANALYSIS) },
                                modifier = contentModifier
                            )

                            NavDestination.SKILLS -> SkillsMatrixScreen(
                                skills = uiState.skills,
                                onStartTopicQuiz = viewModel::startQuizForTopic,
                                modifier = contentModifier
                            )
                        }
                    }
                }
            }
        }

        if (usePermanentSidebar) {
            PermanentNavigationDrawer(
                drawerContent = {
                    PermanentDrawerSheet {
                        Row {
                            sidebarContent()
                            VerticalDivider(color = SkillBridgeTheme.colors.cardBorder)
                        }
                    }
                },
                content = appBody
            )
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                gesturesEnabled = drawerState.isOpen || uiState.currentDestination != NavDestination.QUIZ,
                drawerContent = {
                    ModalDrawerSheet {
                        sidebarContent()
                    }
                },
                content = appBody
            )
        }
    }
}
