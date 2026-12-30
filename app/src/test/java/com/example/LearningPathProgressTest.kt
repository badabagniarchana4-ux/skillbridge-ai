package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import com.example.data.PlaceholderAiLearningRepository
import com.example.data.SampleData
import com.example.model.LearningPathStep
import com.example.model.QuizResultAttempt
import com.example.model.QuizSessionState
import com.example.model.ResourceType
import com.example.model.SkillMetric
import com.example.model.SkillTier
import com.example.ui.SkillBridgeViewModel
import com.example.ui.autoCompleteMasteredLearningPathSteps
import com.example.ui.reindexCurrentLearningPathStep
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LearningPathScreen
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
class LearningPathProgressTest {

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
    fun `dp quiz scoring 80 percent auto completes dp pending step and leaves other topics pending`() = runTest {
        val vm = SkillBridgeViewModel(PlaceholderAiLearningRepository())
        assertEquals(1, vm.uiState.value.learningPath.count { it.isCompleted })
        assertEquals("lp_2", vm.uiState.value.learningPath.first { it.isCurrent }.id)

        vm.startQuizForTopic("dp")
        vm.beginCurrentQuiz()
        val questions = vm.uiState.value.quizSession.questions
        assertEquals(10, questions.size)

        // Score exactly 8/10 = 80% on DP
        questions.forEachIndexed { idx, q ->
            vm.jumpToQuizQuestion(idx)
            val choice = if (idx < 8) q.correctIndex else (q.correctIndex + 1) % q.options.size
            vm.selectQuizOption(choice)
        }
        vm.submitQuiz()
        advanceUntilIdle()

        val steps = vm.uiState.value.learningPath
        assertEquals(80, vm.uiState.value.quizSession.scorePercent)
        assertTrue("lp_1 should remain completed", steps.first { it.id == "lp_1" }.isCompleted)
        assertTrue("lp_2 (DP) should auto-complete at 80%", steps.first { it.id == "lp_2" }.isCompleted)
        assertFalse("lp_3 (OS) must remain pending", steps.first { it.id == "lp_3" }.isCompleted)
        assertFalse("lp_4 (OS) must remain pending", steps.first { it.id == "lp_4" }.isCompleted)
        assertFalse("lp_5 (ML) must remain pending", steps.first { it.id == "lp_5" }.isCompleted)
        assertEquals("lp_3", steps.first { it.isCurrent }.id)
        assertNotNull(vm.uiState.value.gapPlanStatusMessage)
        assertTrue(vm.uiState.value.gapPlanStatusMessage!!.contains("80%"))
    }

    @Test
    fun `dp quiz scoring 60 percent keeps all pending learning steps pending`() = runTest {
        val vm = SkillBridgeViewModel(PlaceholderAiLearningRepository())

        vm.startQuizForTopic("dp")
        vm.beginCurrentQuiz()
        val questions = vm.uiState.value.quizSession.questions

        // Score 6/10 = 60% (< 80%) on DP
        questions.forEachIndexed { idx, q ->
            vm.jumpToQuizQuestion(idx)
            val choice = if (idx < 6) q.correctIndex else (q.correctIndex + 1) % q.options.size
            vm.selectQuizOption(choice)
        }
        vm.submitQuiz()
        advanceUntilIdle()

        val steps = vm.uiState.value.learningPath
        assertEquals(60, vm.uiState.value.quizSession.scorePercent)
        assertTrue(steps.first { it.id == "lp_1" }.isCompleted)
        assertFalse("lp_2 must remain pending below 80%", steps.first { it.id == "lp_2" }.isCompleted)
        assertFalse("lp_3 must remain pending", steps.first { it.id == "lp_3" }.isCompleted)
        assertFalse("lp_4 must remain pending", steps.first { it.id == "lp_4" }.isCompleted)
        assertFalse("lp_5 must remain pending", steps.first { it.id == "lp_5" }.isCompleted)
        assertEquals("lp_2", steps.first { it.isCurrent }.id)
    }

    @Test
    fun `os quiz at 90 percent completes os steps without marking earlier dp or later ml complete`() = runTest {
        val vm = SkillBridgeViewModel(PlaceholderAiLearningRepository())

        vm.startQuizForTopic("os")
        vm.beginCurrentQuiz()
        val questions = vm.uiState.value.quizSession.questions

        // Score 9/10 = 90% on OS while DP step lp_2 is still pending
        questions.forEachIndexed { idx, q ->
            vm.jumpToQuizQuestion(idx)
            val choice = if (idx < 9) q.correctIndex else (q.correctIndex + 1) % q.options.size
            vm.selectQuizOption(choice)
        }
        vm.submitQuiz()
        advanceUntilIdle()

        val steps = vm.uiState.value.learningPath
        assertTrue("lp_1 remains completed", steps.first { it.id == "lp_1" }.isCompleted)
        assertFalse("lp_2 (DP) must stay pending", steps.first { it.id == "lp_2" }.isCompleted)
        assertTrue("lp_3 (OS) should auto-complete", steps.first { it.id == "lp_3" }.isCompleted)
        assertTrue("lp_4 (OS) should auto-complete", steps.first { it.id == "lp_4" }.isCompleted)
        assertFalse("lp_5 (ML) must stay pending", steps.first { it.id == "lp_5" }.isCompleted)
        assertEquals("First remaining pending step stays Up Next", "lp_2", steps.first { it.isCurrent }.id)
    }

    @Test
    fun `retry missed mode at 100 percent does not falsely complete unmastered topic step`() = runTest {
        val vm = SkillBridgeViewModel(PlaceholderAiLearningRepository())

        // First fail 1 DP question (9/10) -> wait: fail 4 DP questions (6/10) so dp stays pending
        vm.startQuizForTopic("dp")
        vm.beginCurrentQuiz()
        val questions = vm.uiState.value.quizSession.questions
        questions.forEachIndexed { idx, q ->
            vm.jumpToQuizQuestion(idx)
            val choice = if (idx < 6) q.correctIndex else (q.correctIndex + 1) % q.options.size
            vm.selectQuizOption(choice)
        }
        vm.submitQuiz()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.learningPath.first { it.id == "lp_2" }.isCompleted)

        // Retry only the 4 missed questions and get 100%
        vm.retryMissedQuestions()
        val retryQuestions = vm.uiState.value.quizSession.questions
        assertTrue(vm.uiState.value.quizSession.isRetryMissedMode)
        retryQuestions.forEachIndexed { idx, q ->
            vm.jumpToQuizQuestion(idx)
            vm.selectQuizOption(q.correctIndex)
        }
        vm.submitQuiz()
        advanceUntilIdle()

        // Skill mastery for DP is still well below 80%, so retry mode must not auto-complete lp_2
        val dpMastery = vm.uiState.value.skills.first { it.topicKey == "dp" }.masteryPercent
        assertTrue("Expected DP mastery < 80, was $dpMastery", dpMastery < 80)
        assertFalse(vm.uiState.value.learningPath.first { it.id == "lp_2" }.isCompleted)
    }

    @Test
    fun `toggling step completed then back to pending reindexes Up Next cleanly`() = runTest {
        val vm = SkillBridgeViewModel(PlaceholderAiLearningRepository())

        vm.toggleLearningPathStep("lp_2")
        assertTrue(vm.uiState.value.learningPath.first { it.id == "lp_2" }.isCompleted)
        assertEquals("lp_3", vm.uiState.value.learningPath.first { it.isCurrent }.id)
        assertEquals(2, vm.uiState.value.learningPath.count { it.isCompleted })

        // Toggle back to pending
        vm.toggleLearningPathStep("lp_2")
        assertFalse(vm.uiState.value.learningPath.first { it.id == "lp_2" }.isCompleted)
        assertEquals("lp_2", vm.uiState.value.learningPath.first { it.isCurrent }.id)
        assertEquals(1, vm.uiState.value.learningPath.count { it.isCompleted })

        // Verify reindex clears isCurrent when all steps are completed
        val allDone = reindexCurrentLearningPathStep(
            SampleData.initialLearningPath.map { it.copy(isCompleted = true) }
        )
        assertTrue(allDone.none { it.isCurrent })
    }

    @Test
    fun `mixed diagnostic single question does not falsely complete unmastered topic step`() {
        val dpQuestion = SampleData.questionBank.first { it.topicKey == "dp" }
        val osQuestion = SampleData.questionBank.first { it.topicKey == "os" }
        val steps = listOf(
            LearningPathStep(
                id = "s_dp",
                stepNumber = 1,
                title = "DP Step",
                domain = "Dynamic Programming",
                description = "DP",
                durationMinutes = 20,
                resourceType = ResourceType.CONCEPT_LAB,
                masteryBoostPoints = 8,
                isCompleted = false,
                isCurrent = true,
                keyConcepts = listOf("DP"),
                topicKey = "dp"
            ),
            LearningPathStep(
                id = "s_all",
                stepNumber = 2,
                title = "Overall Review",
                domain = "All CS",
                description = "Review",
                durationMinutes = 20,
                resourceType = ResourceType.MOCK_TEST,
                masteryBoostPoints = 8,
                isCompleted = false,
                isCurrent = false,
                keyConcepts = listOf("Review"),
                topicKey = "all"
            )
        )
        val lowSkills = listOf(
            SkillMetric("sk_dp", "DP", "CS Core", 48, 85, SkillTier.WEAK, 1, "Now", "dp", ""),
            SkillMetric("sk_os", "OS", "Systems", 52, 80, SkillTier.WEAK, 1, "Now", "os", "")
        )
        val mixedSession = QuizSessionState(
            selectedTopicKey = "all",
            selectedSubjectTitle = "Mixed Diagnostic",
            isFinished = true,
            scorePercent = 100,
            attempts = listOf(
                QuizResultAttempt(dpQuestion, dpQuestion.correctIndex, isCorrect = true),
                QuizResultAttempt(osQuestion, osQuestion.correctIndex, isCorrect = true)
            )
        )

        val result = autoCompleteMasteredLearningPathSteps(steps, mixedSession, lowSkills)
        assertFalse("1/1 DP question inside mixed quiz should not complete DP step below 80% mastery",
            result.updatedSteps.first { it.id == "s_dp" }.isCompleted)
        assertTrue("80%+ mixed diagnostic should complete 'all' step",
            result.updatedSteps.first { it.id == "s_all" }.isCompleted)
        assertEquals("s_dp", result.updatedSteps.first { it.isCurrent }.id)
    }

    @Test
    fun `dashboard and learning path screens display accurate step counts after 80 percent quiz`() = runTest {
        val vm = SkillBridgeViewModel(PlaceholderAiLearningRepository())

        vm.startQuizForTopic("dp")
        vm.beginCurrentQuiz()
        val questions = vm.uiState.value.quizSession.questions
        questions.forEachIndexed { idx, q ->
            vm.jumpToQuizQuestion(idx)
            val choice = if (idx < 8) q.correctIndex else (q.correctIndex + 1) % q.options.size
            vm.selectQuizOption(choice)
        }
        vm.submitQuiz()
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(2, state.learningPath.count { it.isCompleted })
        assertEquals(5, state.learningPath.size)

        composeTestRule.setContent {
            SkillBridgeAITheme {
                LearningPathScreen(
                    uiState = state,
                    onToggleStep = {},
                    onRegeneratePath = {},
                    onStartTopicQuiz = {}
                )
            }
        }
        composeTestRule.onNodeWithText("2 of 5 completed").assertIsDisplayed()
        composeTestRule.onNodeWithText("40%").assertIsDisplayed()
    }

    @Test
    fun `dashboard card displays updated personalized plan completion count`() = runTest {
        val vm = SkillBridgeViewModel(PlaceholderAiLearningRepository())
        vm.toggleLearningPathStep("lp_2")
        val state = vm.uiState.value

        composeTestRule.setContent {
            SkillBridgeAITheme {
                DashboardScreen(
                    uiState = state,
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
        composeTestRule.onNodeWithTag("dashboard_gap_resolution_card")
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("2 / 5 steps").assertIsDisplayed()
    }
}
