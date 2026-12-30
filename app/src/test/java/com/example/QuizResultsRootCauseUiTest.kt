package com.example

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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.ScrollWheel
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AiLearningRepository
import com.example.data.PlaceholderAiLearningRepository
import com.example.data.RootCauseSampleBuilder
import com.example.model.AiAnalysisSummary
import com.example.model.ConfirmedGapReport
import com.example.model.DiagnosticEngineStage
import com.example.model.DiagnosticEvaluationOutput
import com.example.model.LearningGapItem
import com.example.model.LearningPathStep
import com.example.model.NavDestination
import com.example.model.QuizResultAttempt
import com.example.model.ReassessmentOutcome
import com.example.model.RootCauseHypothesis
import com.example.model.RuledOutHypothesis
import com.example.model.SkillMetric
import com.example.ui.SkillBridgeViewModel
import com.example.ui.components.SkillBridgeSidebarContent
import com.example.ui.components.SkillBridgeTopBar
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.QuizScreen
import com.example.ui.theme.SkillBridgeAITheme
import com.example.ui.theme.SkillBridgeTheme
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuizResultsRootCauseUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Composable
    private fun AppShellQuizScreen(
        viewModel: SkillBridgeViewModel
    ) {
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

        SkillBridgeAITheme(darkTheme = false) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val usePermanentSidebar = maxWidth >= 840.dp
                val sidebarContent: @Composable () -> Unit = {
                    SkillBridgeSidebarContent(
                        currentDestination = NavDestination.QUIZ,
                        profile = uiState.studentProfile,
                        gapCount = uiState.learningGaps.size,
                        pendingPathCount = uiState.learningPath.count { !it.isCompleted },
                        isDarkMode = false,
                        onNavigate = {},
                        onToggleDarkMode = {},
                        onResetSampleData = {}
                    )
                }
                val appBody: @Composable () -> Unit = {
                    Scaffold(
                        contentWindowInsets = WindowInsets.safeDrawing,
                        topBar = {
                            SkillBridgeTopBar(
                                currentDestination = NavDestination.QUIZ,
                                showMenuButton = !usePermanentSidebar,
                                isDarkMode = false,
                                onOpenMenu = {},
                                onStartQuiz = {},
                                onToggleDarkMode = {},
                                onAvatarClick = {}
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
                            Crossfade(
                                targetState = NavDestination.QUIZ,
                                modifier = Modifier
                                    .widthIn(max = 1120.dp)
                                    .fillMaxSize()
                                    .clipToBounds(),
                                animationSpec = tween(durationMillis = 220),
                                label = "test_crossfade"
                            ) {
                                QuizScreen(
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
                                    modifier = Modifier.fillMaxSize()
                                )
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
                        gesturesEnabled = drawerState.isOpen,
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
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    @Config(qualifiers = "w360dp-h640dp-mdpi")
    fun `small screen shows full Analyze button and scrolls via touch and mouse wheel`() {
        val viewModel = SkillBridgeViewModel(PlaceholderAiLearningRepository())
        viewModel.startQuizForTopic("dp")
        val questions = viewModel.uiState.value.quizSession.questions
        questions.forEachIndexed { idx, q ->
            viewModel.jumpToQuizQuestion(idx)
            val pick = if (idx < 2) (q.correctIndex + 1) % q.options.size else q.correctIndex
            viewModel.selectQuizOption(pick)
        }
        viewModel.submitQuiz()

        composeTestRule.setContent {
            AppShellQuizScreen(viewModel = viewModel)
        }
        composeTestRule.waitForIdle()

        // 1. Verify Analyze Root Causes button is fully visible & unclipped above the fold on 360x640dp
        val summaryBounds = composeTestRule.onNodeWithTag("root_cause_missed_summary")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        val buttonBounds = composeTestRule.onNodeWithTag("quiz_results_root_cause_button")
            .assertIsDisplayed()
            .assertIsEnabled()
            .getUnclippedBoundsInRoot()
        assertTrue(
            "Analyze Root Causes button should sit strictly below missed count summary (summaryBottom=${summaryBounds.bottom}, buttonTop=${buttonBounds.top})",
            buttonBounds.top >= summaryBounds.bottom
        )
        assertTrue(
            "Analyze Root Causes button should not be cut off at bottom on 360x640dp (buttonBottom=${buttonBounds.bottom})",
            buttonBounds.bottom <= 640.dp
        )

        // 2. Verify mouse wheel scrolling moves the list down and back up
        val listNode = composeTestRule.onNodeWithTag("quiz_results_list")
        val initialCardTop = composeTestRule.onNodeWithTag("root_cause_engine_card")
            .getUnclippedBoundsInRoot().top
        listNode.performMouseInput {
            moveTo(center)
            scroll(6f, ScrollWheel.Vertical)
        }
        composeTestRule.waitForIdle()
        val afterWheelCardTop = composeTestRule.onNodeWithTag("root_cause_engine_card")
            .getUnclippedBoundsInRoot().top
        assertTrue(
            "Mouse wheel scroll down should move root cause card upward (before=$initialCardTop, after=$afterWheelCardTop)",
            afterWheelCardTop < initialCardTop
        )

        // Scroll back up with mouse wheel
        listNode.performMouseInput {
            moveTo(center)
            scroll(-6f, ScrollWheel.Vertical)
        }
        composeTestRule.waitForIdle()
        val afterWheelBackTop = composeTestRule.onNodeWithTag("root_cause_engine_card")
            .getUnclippedBoundsInRoot().top
        assertTrue(
            "Mouse wheel scroll up should restore root cause card position (scrolled=$afterWheelCardTop, restored=$afterWheelBackTop)",
            afterWheelBackTop > afterWheelCardTop
        )

        // 3. Verify finger swipe starting DIRECTLY on the Analyze Root Causes button still scrolls the screen
        val beforeButtonSwipeScroll = listNode.fetchSemanticsNode()
            .config[SemanticsProperties.VerticalScrollAxisRange].value()
        composeTestRule.onNodeWithTag("quiz_results_root_cause_button").performTouchInput {
            swipeUp(startY = centerY, endY = centerY - 220f)
        }
        composeTestRule.waitForIdle()
        val afterButtonSwipeScroll = listNode.fetchSemanticsNode()
            .config[SemanticsProperties.VerticalScrollAxisRange].value()
        assertTrue(
            "Swiping vertically from the button must scroll the list (before=$beforeButtonSwipeScroll, after=$afterButtonSwipeScroll)",
            afterButtonSwipeScroll > beforeButtonSwipeScroll
        )

        // 4. Verify finger swipe starting on the card moves further down to Performance by Topic,
        // Prerequisite Skills, Answer Review, and Question 10
        listNode.performTouchInput {
            swipeUp(startY = bottom * 0.8f, endY = top + 20f)
        }
        composeTestRule.waitForIdle()

        listNode.performScrollToNode(hasText("Performance by Topic"))
        composeTestRule.onNodeWithText("Performance by Topic")
            .assertIsDisplayed()

        listNode.performScrollToNode(hasText("Prerequisite Skills to Reinforce"))
        composeTestRule.onNodeWithText("Prerequisite Skills to Reinforce")
            .assertIsDisplayed()

        listNode.performScrollToNode(hasText("Answer Review & Explanations"))
        composeTestRule.onNodeWithText("Answer Review & Explanations")
            .assertIsDisplayed()

        listNode.performScrollToNode(hasTestTag("review_filter_all"))
        val allChipSmall = composeTestRule.onNodeWithTag("review_filter_all").assertIsDisplayed()
        allChipSmall.performClick()
        composeTestRule.waitForIdle()
        assertEquals(
            "Expected ALL after clicking ${allChipSmall.fetchSemanticsNode().boundsInRoot} / ${allChipSmall.fetchSemanticsNode().config}",
            com.example.model.QuizReviewFilter.ALL,
            viewModel.uiState.value.quizSession.reviewFilter
        )

        listNode.performScrollToNode(hasText("Question 10"))
        composeTestRule.onNodeWithText("Question 10")
            .assertIsDisplayed()

        // Scroll back to top with touch gesture
        listNode.performScrollToNode(hasTestTag("quiz_results_dashboard_button"))
        listNode.performTouchInput {
            swipeDown(startY = top + 40f, endY = bottom * 0.9f)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("quiz_results_root_cause_button")
            .assertIsDisplayed()
            .assertIsEnabled()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    @Config(qualifiers = "w840dp-h1200dp-mdpi")
    fun `large screen displays Analyze Root Causes immediately, scrolls smoothly, and renders results below button`() {
        val delegate = PlaceholderAiLearningRepository()
        val pendingGate = CompletableDeferred<Unit>()
        var failNext = true
        var lastAttemptCount = 0

        val fakeRepo = object : AiLearningRepository {
            override val isLiveAiEnabled: Boolean = true
            override suspend fun analyzeLearningGaps(
                skills: List<SkillMetric>,
                currentSummary: AiAnalysisSummary
            ): Pair<AiAnalysisSummary, List<LearningGapItem>> =
                delegate.analyzeLearningGaps(skills, currentSummary)

            override suspend fun regenerateLearningPath(
                skills: List<SkillMetric>,
                gaps: List<LearningGapItem>,
                currentPath: List<LearningPathStep>
            ): List<LearningPathStep> = delegate.regenerateLearningPath(skills, gaps, currentPath)

            override suspend fun analyzeIncorrectAnswers(
                incorrectAttempts: List<QuizResultAttempt>
            ): List<RootCauseHypothesis> {
                lastAttemptCount = incorrectAttempts.size
                pendingGate.await()
                if (failNext) {
                    failNext = false
                    throw IllegalStateException("Simulated Gemini network error")
                }
                return incorrectAttempts.mapIndexed { index, attempt ->
                    RootCauseSampleBuilder.buildHypothesisForAttempt(attempt, index)
                }
            }

            override suspend fun evaluateDiagnosticChecks(
                hypotheses: List<RootCauseHypothesis>,
                diagnosticAnswers: Map<String, Int>,
                skills: List<SkillMetric>
            ): DiagnosticEvaluationOutput {
                val confirmed = mutableListOf<ConfirmedGapReport>()
                val ruledOut = mutableListOf<RuledOutHypothesis>()
                hypotheses.forEach { h ->
                    val d = h.diagnosticQuestion
                    val passed = diagnosticAnswers[d.id] == d.correctIndex
                    if (passed) {
                        ruledOut += RuledOutHypothesis(
                            id = "ruled_${h.questionId}",
                            prerequisiteSkill = d.prerequisiteSkill,
                            originalSubTopic = h.subTopic,
                            verdictNote = "Passed check — likely not a missing prerequisite."
                        )
                    } else {
                        confirmed += RootCauseSampleBuilder.buildConfirmedGap(
                            hypothesis = h,
                            masteryBefore = skills.firstOrNull { it.topicKey == h.topicKey }?.masteryPercent ?: 54
                        )
                    }
                }
                return DiagnosticEvaluationOutput(
                    confirmedGaps = confirmed,
                    ruledOutHypotheses = ruledOut,
                    generatedPathSteps = emptyList(),
                    summaryHeadline = "${confirmed.size} confirmed gap(s), ${ruledOut.size} ruled out",
                    summaryBody = "Diagnostic verification separated true prerequisite gaps from slips."
                )
            }

            override suspend fun generatePersonalizedPlanForConfirmedGaps(
                confirmedGaps: List<ConfirmedGapReport>,
                skills: List<SkillMetric>
            ): List<LearningPathStep> = delegate.generatePersonalizedPlanForConfirmedGaps(confirmedGaps, skills)

            override suspend fun generateProgressivePracticeForGap(
                gap: ConfirmedGapReport,
                skills: List<SkillMetric>
            ) = delegate.generateProgressivePracticeForGap(gap, skills)

            override suspend fun evaluateReassessment(
                gap: ConfirmedGapReport,
                answers: Map<String, Int>
            ): ReassessmentOutcome = delegate.evaluateReassessment(gap, answers)
        }

        val viewModel = SkillBridgeViewModel(fakeRepo)
        viewModel.startQuizForTopic("os")
        val questions = viewModel.uiState.value.quizSession.questions
        // 1 incorrect + 1 skipped + 8 correct
        questions.forEachIndexed { idx, q ->
            if (idx == 0) {
                viewModel.jumpToQuizQuestion(idx)
                viewModel.selectQuizOption((q.correctIndex + 1) % q.options.size)
            } else if (idx >= 2) {
                viewModel.jumpToQuizQuestion(idx)
                viewModel.selectQuizOption(q.correctIndex)
            }
        }
        viewModel.submitQuiz()

        composeTestRule.setContent {
            AppShellQuizScreen(viewModel = viewModel)
        }
        composeTestRule.waitForIdle()

        // Immediately visible without scrolling on large screen
        val buttonBottom = composeTestRule.onNodeWithTag("quiz_results_root_cause_button")
            .assertIsDisplayed()
            .assertIsEnabled()
            .getUnclippedBoundsInRoot().bottom
        assertTrue("Button should sit cleanly inside 1200dp viewport", buttonBottom <= 1200.dp)

        // Click Analyze Root Causes -> loading indicator renders BELOW button
        composeTestRule.onNodeWithTag("quiz_results_root_cause_button").performClick()
        composeTestRule.waitForIdle()
        val loadingTop = composeTestRule.onNodeWithTag("root_cause_loading_state")
            .performScrollTo()
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot().top
        assertTrue("Loading indicator should render below button", loadingTop >= buttonBottom)

        // Release gate to trigger failure -> error banner + retry button appear below button
        pendingGate.complete(Unit)
        composeTestRule.waitUntil(5_000) {
            viewModel.uiState.value.rootCauseState.stage == DiagnosticEngineStage.ERROR
        }
        composeTestRule.waitForIdle()
        assertEquals("Both incorrect and skipped answers should be sent", 2, lastAttemptCount)
        composeTestRule.onNodeWithTag("quiz_results_root_cause_button")
            .performScrollTo()
            .assertIsDisplayed()
            .assertIsEnabled()
        composeTestRule.onNodeWithTag("root_cause_error_state")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Simulated Gemini network error", substring = true)
            .assertIsDisplayed()

        // Retry succeeds -> diagnostic verification quiz renders inline BELOW button
        composeTestRule.onNodeWithTag("root_cause_retry_button")
            .performScrollTo()
            .performClick()
        composeTestRule.waitUntil(5_000) {
            viewModel.uiState.value.rootCauseState.stage == DiagnosticEngineStage.VERIFICATION_QUIZ
        }
        composeTestRule.waitForIdle()

        val hypotheses = viewModel.uiState.value.rootCauseState.hypotheses
        assertEquals(2, hypotheses.size)
        val d1 = hypotheses[0].diagnosticQuestion
        val d2 = hypotheses[1].diagnosticQuestion
        viewModel.selectDiagnosticAnswer(d1.id, (d1.correctIndex + 1) % d1.options.size)
        viewModel.selectDiagnosticAnswer(d2.id, d2.correctIndex)
        composeTestRule.onNodeWithTag("root_cause_evaluate_button")
            .performScrollTo()
            .performClick()

        composeTestRule.waitUntil(5_000) {
            viewModel.uiState.value.rootCauseState.stage == DiagnosticEngineStage.CONFIRMED_GAPS_REPORT
        }
        composeTestRule.waitForIdle()

        val listNode = composeTestRule.onNodeWithTag("quiz_results_list")
        listNode.performScrollToNode(hasTestTag("root_cause_report_summary"))
        composeTestRule.onNodeWithTag("root_cause_report_summary").assertIsDisplayed()

        val reportTop = composeTestRule.onNodeWithTag("root_cause_report_summary")
            .getUnclippedBoundsInRoot().top
        val recheckButtonBottom = composeTestRule.onNodeWithTag("quiz_results_root_cause_button")
            .getUnclippedBoundsInRoot().bottom
        assertTrue(
            "AI analysis report should render below the Analyze Root Causes button",
            reportTop >= recheckButtonBottom
        )

        composeTestRule.onNodeWithText("Progressive Practice", substring = true)
            .performScrollTo()
            .assertIsDisplayed()

        // Confirm Performance by Topic, Prerequisite Skills, and mouse wheel reach Question 10 on 840x1200dp
        listNode.performScrollToNode(hasText("Performance by Topic"))
        composeTestRule.onNodeWithText("Performance by Topic").assertIsDisplayed()

        listNode.performScrollToNode(hasText("Prerequisite Skills to Reinforce"))
        composeTestRule.onNodeWithText("Prerequisite Skills to Reinforce").assertIsDisplayed()

        listNode.performScrollToNode(hasTestTag("review_filter_all"))
        val allChipLarge = composeTestRule.onNodeWithTag("review_filter_all").assertIsDisplayed()
        allChipLarge.performClick()
        composeTestRule.waitForIdle()
        assertEquals(
            "Expected ALL after clicking ${allChipLarge.fetchSemanticsNode().boundsInRoot} / ${allChipLarge.fetchSemanticsNode().config}",
            com.example.model.QuizReviewFilter.ALL,
            viewModel.uiState.value.quizSession.reviewFilter
        )

        listNode.performMouseInput {
            moveTo(center)
            scroll(12f, ScrollWheel.Vertical)
        }
        composeTestRule.waitForIdle()
        listNode.performScrollToNode(hasText("Question 10"))
        composeTestRule.onNodeWithText("Question 10").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-mdpi")
    fun `perfect score keeps Analyze Root Causes visible and cleanly disabled`() {
        val viewModel = SkillBridgeViewModel(PlaceholderAiLearningRepository())
        viewModel.startQuizForTopic("dsa")
        val questions = viewModel.uiState.value.quizSession.questions
        questions.forEachIndexed { idx, q ->
            viewModel.jumpToQuizQuestion(idx)
            viewModel.selectQuizOption(q.correctIndex)
        }
        viewModel.submitQuiz()

        composeTestRule.setContent {
            AppShellQuizScreen(viewModel = viewModel)
        }
        composeTestRule.waitForIdle()

        val buttonBounds = composeTestRule.onNodeWithTag("quiz_results_root_cause_button")
            .assertIsDisplayed()
            .assertIsNotEnabled()
            .getUnclippedBoundsInRoot()
        assertTrue("Disabled button should still fit above the fold on 360x640dp", buttonBounds.bottom <= 640.dp)
        composeTestRule.onNodeWithText("Perfect score!", substring = true)
            .assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w360dp-h480dp-mdpi")
    fun `auth screen scrolls vertically on short mobile screens`() {
        composeTestRule.setContent {
            SkillBridgeAITheme(darkTheme = false) {
                AuthScreen(onAuthSuccess = {}, autoCheckSession = false)
            }
        }
        composeTestRule.waitForIdle()

        val scrollContainer = composeTestRule.onNodeWithTag("auth_scroll_container")
        val initialScroll = scrollContainer.fetchSemanticsNode()
            .config[SemanticsProperties.VerticalScrollAxisRange].value()

        scrollContainer.performTouchInput {
            swipeUp(startY = bottom * 0.85f, endY = top + 16f)
        }
        composeTestRule.waitForIdle()

        val afterScroll = scrollContainer.fetchSemanticsNode()
            .config[SemanticsProperties.VerticalScrollAxisRange].value()
        assertTrue(
            "Auth screen should scroll vertically on short mobile viewports (before=$initialScroll, after=$afterScroll)",
            afterScroll > initialScroll
        )
        composeTestRule.onNodeWithTag("google_sign_in_button")
            .assertIsDisplayed()
            .assertIsEnabled()
    }
}
