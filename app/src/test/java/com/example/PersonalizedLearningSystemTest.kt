package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.example.data.GeminiAiLearningRepository
import com.example.data.PlaceholderAiLearningRepository
import com.example.model.ConfirmedGapReport
import com.example.model.GAP_RESOLUTION_THRESHOLD_PERCENT
import com.example.model.GapStatus
import com.example.model.PracticeDifficulty
import com.example.model.ProgressivePracticeQuestion
import com.example.model.RecommendedResource
import com.example.ui.SkillBridgeUiState
import com.example.ui.SkillBridgeViewModel
import com.example.ui.screens.ConfirmedGapCard
import com.example.ui.screens.DashboardScreen
import com.example.ui.theme.SkillBridgeAITheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PersonalizedLearningSystemTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `progressive practice parser orders Basic to Application to Mastery with hints and explanations`() {
        val repo = GeminiAiLearningRepository()
        // Intentionally shuffled order in JSON to verify strict level sorting.
        val rawJson = """
            {
              "questions": [
                {
                  "difficulty": "MASTERY",
                  "prompt": "Edge case prompt",
                  "hint": "Check boundary inputs.",
                  "options": ["A", "B", "C", "D"],
                  "correctIndex": 3,
                  "explanation": "Mastery explanation text"
                },
                {
                  "difficulty": "FOUNDATION",
                  "prompt": "Basic prompt",
                  "hint": "Recall the definition.",
                  "options": ["A", "B", "C", "D"],
                  "correctIndex": 0,
                  "explanation": "Basic explanation text"
                },
                {
                  "difficulty": "APPLICATION",
                  "prompt": "Apply prompt",
                  "hint": "Trace one step.",
                  "options": ["A", "B", "C", "D"],
                  "correctIndex": 1,
                  "explanation": "Application explanation text"
                }
              ]
            }
        """.trimIndent()

        val parsed = repo.parseProgressivePracticeQuestionsJson(rawJson, gapId = "gap_1", attemptNumber = 0)
        assertEquals(3, parsed.size)
        assertEquals(PracticeDifficulty.FOUNDATION, parsed[0].difficulty)
        assertEquals(PracticeDifficulty.APPLICATION, parsed[1].difficulty)
        assertEquals(PracticeDifficulty.MASTERY, parsed[2].difficulty)
        assertEquals("Recall the definition.", parsed[0].hint)
        assertEquals("Basic explanation text", parsed[0].explanation)
    }

    @Test
    fun `reassessment outcome strictly enforces 80 percent resolution threshold even if model says true`() {
        val repo = GeminiAiLearningRepository()
        val gap = sampleConfirmedGap("gap_os", "Semaphores", "os")

        val jsonClaimingResolved = """
            {
              "feedbackMessage": "Good effort overall.",
              "recommendedMasteryDelta": 15,
              "demonstratedSufficientUnderstanding": true,
              "nextFocusAdvice": "Revisit blocking queues."
            }
        """.trimIndent()

        // 2/3 = 67% < 80% -> MUST remain IN_PROGRESS and NOT resolved
        val partialOutcome = repo.parseReassessmentOutcomeJson(
            jsonText = jsonClaimingResolved,
            gap = gap,
            correctCount = 2,
            totalCount = 3,
            scorePercent = 67
        )
        assertFalse(partialOutcome.isResolved)
        assertEquals(GapStatus.IN_PROGRESS, partialOutcome.recommendedStatus)
        assertTrue("Mastery delta should be capped modest when unresolved", partialOutcome.masteryDelta <= 6)

        // 0/3 = 0% -> ACTIVE and NOT resolved
        val zeroOutcome = repo.parseReassessmentOutcomeJson(
            jsonText = jsonClaimingResolved,
            gap = gap,
            correctCount = 0,
            totalCount = 3,
            scorePercent = 0
        )
        assertFalse(zeroOutcome.isResolved)
        assertEquals(GapStatus.ACTIVE, zeroOutcome.recommendedStatus)

        // 3/3 = 100% >= 80% -> RESOLVED
        val resolvedOutcome = repo.parseReassessmentOutcomeJson(
            jsonText = jsonClaimingResolved,
            gap = gap,
            correctCount = 3,
            totalCount = 3,
            scorePercent = 100
        )
        assertTrue(resolvedOutcome.isResolved)
        assertEquals(GapStatus.RESOLVED, resolvedOutcome.recommendedStatus)
        assertEquals("Revisit blocking queues.", resolvedOutcome.nextFocusAdvice)
    }

    @Test
    fun `personalized plan generated from 3 confirmed gaps and re-evaluation tracks topic progress`() = runTest {
        val vm = SkillBridgeViewModel(PlaceholderAiLearningRepository())

        // Take a mixed quiz and miss 3 questions to produce 3 confirmed gaps
        vm.startQuizForTopic("all")
        val questions = vm.uiState.value.quizSession.questions
        questions.forEachIndexed { idx, q ->
            vm.jumpToQuizQuestion(idx)
            val pick = if (idx < 3) (q.correctIndex + 1) % q.options.size else q.correctIndex
            vm.selectQuizOption(pick)
        }
        vm.submitQuiz()
        advanceUntilIdle()

        // Quiz submission should populate topic progress
        assertTrue(vm.uiState.value.topicProgress.isNotEmpty())

        // Analyze mistakes and fail all 3 diagnostic checks -> 3 confirmed gaps
        vm.startRootCauseAnalysisFromLatestQuiz()
        advanceUntilIdle()
        val hypotheses = vm.uiState.value.rootCauseState.hypotheses.take(3)
        assertTrue(hypotheses.isNotEmpty())
        hypotheses.forEach { h ->
            val d = h.diagnosticQuestion
            vm.selectDiagnosticAnswer(d.id, (d.correctIndex + 1) % d.options.size)
        }
        vm.submitDiagnosticChecks()
        advanceUntilIdle()

        val confirmedGaps = vm.uiState.value.practiceHubGaps
        assertTrue(confirmedGaps.isNotEmpty())

        // Generate personalized improvement plan from confirmed gaps
        vm.generatePlanFromConfirmedGaps()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.learningPath.isNotEmpty())
        assertTrue(vm.uiState.value.rootCauseState.isPathSynced)
        assertNotNull(vm.uiState.value.gapPlanStatusMessage)

        // Generate fresh progressive practice set for first gap
        val firstGapId = confirmedGaps.first().id
        val firstGapTopic = confirmedGaps.first().topicKey
        vm.generateProgressivePractice(firstGapId)
        advanceUntilIdle()

        val gapWithPractice = vm.uiState.value.practiceHubGaps.first { it.id == firstGapId }
        assertEquals(3, gapWithPractice.progressiveQuestions.size)

        // Attempt 1: score 2/3 (67% < 80%) -> IN_PROGRESS (NOT resolved)
        gapWithPractice.progressiveQuestions.forEachIndexed { idx, q ->
            val pick = if (idx < 2) q.correctIndex else (q.correctIndex + 1) % q.options.size
            vm.selectProgressivePracticeOption(firstGapId, q.id, pick)
        }
        vm.submitGapReassessment(firstGapId)
        advanceUntilIdle()

        val afterPartial = vm.uiState.value.practiceHubGaps.first { it.id == firstGapId }
        assertFalse(afterPartial.isResolved)
        assertEquals(GapStatus.IN_PROGRESS, afterPartial.status)
        assertEquals(1, afterPartial.practiceAttemptsCount)
        assertTrue(afterPartial.reassessmentScorePercent!! < GAP_RESOLUTION_THRESHOLD_PERCENT)

        // Attempt 2: score 3/3 (100% >= 80%) -> RESOLVED
        afterPartial.progressiveQuestions.forEach { q ->
            vm.selectProgressivePracticeOption(firstGapId, q.id, q.correctIndex)
        }
        vm.submitGapReassessment(firstGapId)
        advanceUntilIdle()

        val afterMastery = vm.uiState.value.practiceHubGaps.first { it.id == firstGapId }
        assertTrue(afterMastery.isResolved)
        assertEquals(GapStatus.RESOLVED, afterMastery.status)
        assertEquals(2, afterMastery.practiceAttemptsCount)

        val tp = vm.uiState.value.topicProgress[firstGapTopic]
        assertNotNull(tp)
        assertTrue(tp!!.practiceAnsweredCount >= 6L)
        assertTrue(tp.practiceCorrectCount >= 5L)
        assertTrue(tp.resolvedGapCount >= 1L)
    }

    @Test
    fun `confirmed gap card shows explanation immediately on selecting single option and displays status pill`() {
        val gap = sampleConfirmedGap("gap_ui", "State Transition", "dp")

        composeTestRule.setContent {
            var selectedOption by remember { mutableStateOf<Int?>(null) }
            SkillBridgeAITheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    ConfirmedGapCard(
                        gap = gap.copy(
                            practiceAnswers = if (selectedOption != null) {
                                mapOf(gap.progressiveQuestions.first().id to selectedOption!!)
                            } else {
                                emptyMap()
                            }
                        ),
                        isExpanded = true,
                        isReassessing = false,
                        onToggleExpand = {},
                        onSelectPracticeOption = { _, idx -> selectedOption = idx },
                        onSubmitReassessment = {}
                    )
                }
            }
        }

        // Before answering, explanation is not displayed
        composeTestRule.onNodeWithTag("pp_explanation_q_basic").assertDoesNotExist()
        composeTestRule.onNodeWithText("Active Gap").assertIsDisplayed()

        // Selecting a single option shows its explanation immediately
        composeTestRule.onNodeWithTag("pp_option_q_basic_0")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pp_explanation_q_basic")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Basic explanation appears immediately.")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `progressive practice explanation renders immediately when one answer is present and resolved pill shows`() {
        val gap = sampleConfirmedGap("gap_ui_2", "Memoization", "dp").copy(
            practiceAnswers = mapOf("q_basic" to 0),
            status = GapStatus.RESOLVED,
            isResolved = true,
            isReassessed = true,
            reassessmentCorrectCount = 3,
            reassessmentScorePercent = 100,
            masteryAfterPercent = 72
        )

        composeTestRule.setContent {
            SkillBridgeAITheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    ConfirmedGapCard(
                        gap = gap,
                        isExpanded = true,
                        isReassessing = false,
                        onToggleExpand = {},
                        onSelectPracticeOption = { _, _ -> },
                        onSubmitReassessment = {}
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("Resolved").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pp_explanation_q_basic")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Basic explanation appears immediately.")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w412dp-h915dp-mdpi")
    fun `dashboard shows gap resolution and learning progress card`() {
        val gapResolved = sampleConfirmedGap("g1", "Recursion", "dp").copy(
            isResolved = true,
            status = GapStatus.RESOLVED,
            isReassessed = true
        )
        val gapInProgress = sampleConfirmedGap("g2", "Semaphores", "os").copy(
            isResolved = false,
            status = GapStatus.IN_PROGRESS,
            isReassessed = true
        )
        val uiState = SkillBridgeUiState(practiceHubGaps = listOf(gapResolved, gapInProgress))

        composeTestRule.setContent {
            SkillBridgeAITheme {
                DashboardScreen(
                    uiState = uiState,
                    onStartQuiz = {},
                    onTimeframeSelected = {},
                    onChartPointSelected = {},
                    onRunGapAnalysis = {},
                    onRegeneratePath = {},
                    onTogglePathStep = {},
                    onNavigate = {}
                )
            }
        }

        composeTestRule.onNode(hasScrollAction())
            .performScrollToNode(hasTestTag("dashboard_gap_resolution_card"))
        composeTestRule.onNodeWithTag("dashboard_gap_resolution_card").assertIsDisplayed()
    }

    private fun sampleConfirmedGap(id: String, skill: String, topicKey: String): ConfirmedGapReport =
        ConfirmedGapReport(
            id = id,
            missingSkillName = skill,
            domain = "Dynamic Programming",
            topicKey = topicKey,
            conceptExplanation = "Core concept explanation.",
            whyStudentStruggled = "Missed prerequisite verification.",
            evidenceSummary = "Quiz mistake + failed diagnostic check",
            recommendedResources = listOf(
                RecommendedResource("Concept Lab", "Lab", 15, "Build intuition")
            ),
            progressiveQuestions = listOf(
                ProgressivePracticeQuestion(
                    id = "q_basic",
                    difficulty = PracticeDifficulty.FOUNDATION,
                    prompt = "Basic question?",
                    options = listOf("Right", "Wrong 1", "Wrong 2", "Wrong 3"),
                    correctIndex = 0,
                    explanation = "Basic explanation appears immediately.",
                    hint = "Think about the invariant."
                ),
                ProgressivePracticeQuestion(
                    id = "q_app",
                    difficulty = PracticeDifficulty.APPLICATION,
                    prompt = "Application question?",
                    options = listOf("Wrong", "Right", "Wrong 2", "Wrong 3"),
                    correctIndex = 1,
                    explanation = "Application explanation.",
                    hint = "Trace carefully."
                ),
                ProgressivePracticeQuestion(
                    id = "q_mastery",
                    difficulty = PracticeDifficulty.MASTERY,
                    prompt = "Mastery question?",
                    options = listOf("Wrong", "Wrong 1", "Right", "Wrong 3"),
                    correctIndex = 2,
                    explanation = "Mastery explanation.",
                    hint = "Watch edge cases."
                )
            ),
            masteryBeforePercent = 54
        )

    @Test
    fun `progressive practice parser normalizes duplicate difficulty labels into Basic Application Mastery`() {
        val repo = GeminiAiLearningRepository()
        val rawJson = """
            {
              "questions": [
                {
                  "difficulty": "FOUNDATION",
                  "prompt": "Q1",
                  "options": ["A", "B", "C", "D"],
                  "correctIndex": 0,
                  "explanation": "E1"
                },
                {
                  "difficulty": "FOUNDATION",
                  "prompt": "Q2",
                  "options": ["A", "B", "C", "D"],
                  "correctIndex": 1,
                  "explanation": "E2"
                },
                {
                  "difficulty": "FOUNDATION",
                  "prompt": "Q3",
                  "options": ["A", "B", "C", "D"],
                  "correctIndex": 2,
                  "explanation": "E3"
                }
              ]
            }
        """.trimIndent()

        val parsed = repo.parseProgressivePracticeQuestionsJson(rawJson, gapId = "gap_dup", attemptNumber = 0)
        assertEquals(3, parsed.size)
        assertEquals(PracticeDifficulty.FOUNDATION, parsed[0].difficulty)
        assertEquals(PracticeDifficulty.APPLICATION, parsed[1].difficulty)
        assertEquals(PracticeDifficulty.MASTERY, parsed[2].difficulty)
    }

    @Test
    fun `reassessment accumulates mastery from previous attempt and blocks duplicate identical resubmission`() = runTest {
        val repo = GeminiAiLearningRepository()
        val firstAttemptGap = sampleConfirmedGap("gap_acc", "Recursion", "dp").copy(
            masteryBeforePercent = 50,
            masteryAfterPercent = 56
        )
        val outcome = repo.parseReassessmentOutcomeJson(
            jsonText = """
                {
                  "feedbackMessage": "Mastery achieved.",
                  "recommendedMasteryDelta": 10,
                  "demonstratedSufficientUnderstanding": true,
                  "nextFocusAdvice": "Keep practicing."
                }
            """.trimIndent(),
            gap = firstAttemptGap,
            correctCount = 3,
            totalCount = 3,
            scorePercent = 100
        )
        assertEquals(66, outcome.newMasteryPercent)

        val vm = SkillBridgeViewModel(PlaceholderAiLearningRepository())
        vm.startQuizForTopic("dp")
        val firstQ = vm.uiState.value.quizSession.questions.first()
        vm.selectQuizOption((firstQ.correctIndex + 1) % firstQ.options.size)
        vm.submitQuiz()
        advanceUntilIdle()

        vm.startRootCauseAnalysisFromLatestQuiz()
        advanceUntilIdle()
        val h = vm.uiState.value.rootCauseState.hypotheses.first()
        vm.selectDiagnosticAnswer(h.diagnosticQuestion.id, (h.diagnosticQuestion.correctIndex + 1) % h.diagnosticQuestion.options.size)
        vm.submitDiagnosticChecks()
        advanceUntilIdle()

        val gap = vm.uiState.value.practiceHubGaps.first()
        gap.progressiveQuestions.forEach { q ->
            vm.selectProgressivePracticeOption(gap.id, q.id, q.correctIndex)
        }
        vm.submitGapReassessment(gap.id)
        advanceUntilIdle()

        val xpAfterFirst = vm.uiState.value.studentProfile.xpPoints
        val attemptsAfterFirst = vm.uiState.value.practiceHubGaps.first { it.id == gap.id }.practiceAttemptsCount
        assertEquals(1, attemptsAfterFirst)

        // Exact duplicate submit must be ignored (no XP/attempt inflation)
        vm.submitGapReassessment(gap.id)
        advanceUntilIdle()
        assertEquals(xpAfterFirst, vm.uiState.value.studentProfile.xpPoints)
        assertEquals(1, vm.uiState.value.practiceHubGaps.first { it.id == gap.id }.practiceAttemptsCount)

        // Generating a fresh practice set resets the guard and unlocks a new attempt
        vm.generateProgressivePractice(gap.id)
        advanceUntilIdle()
        val refreshedGap = vm.uiState.value.practiceHubGaps.first { it.id == gap.id }
        assertEquals(null, refreshedGap.lastSubmittedPracticeSignature)
        assertEquals(3, refreshedGap.progressiveQuestions.size)
    }
}
