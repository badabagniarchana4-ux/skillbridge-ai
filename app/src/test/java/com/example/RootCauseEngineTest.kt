package com.example

import com.example.data.PlaceholderAiLearningRepository
import com.example.data.QuizQuestionBank
import com.example.model.DiagnosticEngineStage
import com.example.model.PracticeDifficulty
import com.example.model.QuizResultAttempt
import com.example.ui.SkillBridgeViewModel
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
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RootCauseEngineTest {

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
    fun `empty mistakes triggers actionable error state and retry recovers after quiz miss`() = runTest {
        val viewModel = SkillBridgeViewModel(PlaceholderAiLearningRepository())

        // No quiz taken yet -> ERROR stage with actionable message
        viewModel.startRootCauseAnalysisFromLatestQuiz()
        advanceUntilIdle()

        val errorState = viewModel.uiState.value.rootCauseState
        assertEquals(DiagnosticEngineStage.ERROR, errorState.stage)
        assertNotNull(errorState.errorMessage)
        assertTrue(errorState.errorMessage!!.contains("quiz", ignoreCase = true))

        // Take DP quiz and submit with skipped/incorrect answers
        viewModel.startQuizForTopic("dp")
        viewModel.selectQuizOption((viewModel.uiState.value.quizSession.questions.first().correctIndex + 1) % 4)
        viewModel.submitQuiz()

        // Retry should now analyze the missed questions and generate verification checks
        viewModel.retryRootCauseAnalysis()
        advanceUntilIdle()

        val verState = viewModel.uiState.value.rootCauseState
        assertEquals(DiagnosticEngineStage.VERIFICATION_QUIZ, verState.stage)
        assertTrue("Expected hypotheses from missed DP quiz", verState.hypotheses.isNotEmpty())
        assertTrue("Must remain clearly labeled sample placeholder", verState.isSamplePlaceholder)
    }

    @Test
    fun `passing diagnostic check rules out gap while failing confirms gap with 3 progressive questions`() = runTest {
        val repository = PlaceholderAiLearningRepository()
        val sampleQuestions = QuizQuestionBank.questionsForSubject("dp").take(2)
        val attempts = sampleQuestions.map { q ->
            QuizResultAttempt(
                question = q,
                selectedOptionIndex = (q.correctIndex + 1) % q.options.size,
                isCorrect = false
            )
        }

        val hypotheses = repository.analyzeIncorrectAnswers(attempts)
        assertEquals(2, hypotheses.size)

        val viewModel = SkillBridgeViewModel(repository)
        viewModel.startQuizForTopic("dp")
        // Answer first 2 wrong, remaining correctly
        val questions = viewModel.uiState.value.quizSession.questions
        questions.forEachIndexed { idx, q ->
            viewModel.jumpToQuizQuestion(idx)
            val pick = if (idx < 2) (q.correctIndex + 1) % q.options.size else q.correctIndex
            viewModel.selectQuizOption(pick)
        }
        viewModel.submitQuiz()

        viewModel.startRootCauseAnalysisFromLatestQuiz()
        advanceUntilIdle()

        val generated = viewModel.uiState.value.rootCauseState.hypotheses
        assertEquals(2, generated.size)
        // Pass check #1, fail check #2
        val d1 = generated[0].diagnosticQuestion
        val d2 = generated[1].diagnosticQuestion
        viewModel.selectDiagnosticAnswer(d1.id, d1.correctIndex)
        viewModel.selectDiagnosticAnswer(d2.id, (d2.correctIndex + 1) % d2.options.size)

        viewModel.submitDiagnosticChecks()
        advanceUntilIdle()

        val report = viewModel.uiState.value.rootCauseState
        assertEquals(DiagnosticEngineStage.CONFIRMED_GAPS_REPORT, report.stage)
        assertEquals("Passed prerequisite should be ruled out", 1, report.ruledOutHypotheses.size)
        assertEquals("Failed prerequisite should be confirmed", 1, report.confirmedGaps.size)

        val confirmedGap = report.confirmedGaps.first()
        assertEquals(3, confirmedGap.progressiveQuestions.size)
        assertEquals(
            listOf(
                PracticeDifficulty.FOUNDATION,
                PracticeDifficulty.APPLICATION,
                PracticeDifficulty.MASTERY
            ),
            confirmedGap.progressiveQuestions.map { it.difficulty }
        )
        assertTrue(confirmedGap.recommendedResources.size >= 3)
        assertTrue(confirmedGap.conceptExplanation.isNotBlank())
        assertTrue(confirmedGap.whyStudentStruggled.isNotBlank())
        assertTrue(report.generatedPathSteps.isNotEmpty())
    }

    @Test
    fun `reassessment updates mastery across gap report skills dashboard profile and path sync`() = runTest {
        val viewModel = SkillBridgeViewModel(PlaceholderAiLearningRepository())
        viewModel.startQuizForTopic("os")
        // Miss 1st question, answer rest correctly
        val questions = viewModel.uiState.value.quizSession.questions
        questions.forEachIndexed { idx, q ->
            viewModel.jumpToQuizQuestion(idx)
            val pick = if (idx == 0) (q.correctIndex + 1) % q.options.size else q.correctIndex
            viewModel.selectQuizOption(pick)
        }
        viewModel.submitQuiz()

        viewModel.startRootCauseAnalysisFromLatestQuiz()
        advanceUntilIdle()

        val diag = viewModel.uiState.value.rootCauseState.hypotheses.first().diagnosticQuestion
        // Fail diagnostic check to confirm gap
        viewModel.selectDiagnosticAnswer(diag.id, (diag.correctIndex + 1) % diag.options.size)
        viewModel.submitDiagnosticChecks()
        advanceUntilIdle()

        val beforeState = viewModel.uiState.value
        val beforeMastery = beforeState.studentProfile.overallMasteryPercent
        val beforeOsSkill = beforeState.skills.first { it.topicKey == "os" }.masteryPercent
        val gap = beforeState.rootCauseState.confirmedGaps.first()

        // Answer all 3 progressive practice questions correctly
        gap.progressiveQuestions.forEach { pq ->
            viewModel.selectProgressivePracticeOption(gap.id, pq.id, pq.correctIndex)
        }
        viewModel.submitGapReassessment(gap.id)
        advanceUntilIdle()

        val afterState = viewModel.uiState.value
        val updatedGap = afterState.rootCauseState.confirmedGaps.first()
        val afterOsSkill = afterState.skills.first { it.topicKey == "os" }.masteryPercent

        assertTrue(updatedGap.isReassessed)
        assertEquals(3, updatedGap.reassessmentCorrectCount)
        assertEquals(100, updatedGap.reassessmentScorePercent)
        assertTrue(updatedGap.masteryAfterPercent!! > updatedGap.masteryBeforePercent)
        assertTrue("Matching OS skill mastery should rise", afterOsSkill > beforeOsSkill)
        assertTrue("Overall profile mastery should rise", afterState.studentProfile.overallMasteryPercent > beforeMastery)
        assertNotNull(afterState.rootCauseState.lastReassessmentFeedback)

        // Sync confirmed gaps to learning path
        assertFalse(afterState.rootCauseState.isPathSynced)
        viewModel.syncConfirmedGapsToLearningPath()
        assertTrue(viewModel.uiState.value.rootCauseState.isPathSynced)
        assertEquals(
            viewModel.uiState.value.rootCauseState.generatedPathSteps,
            viewModel.uiState.value.learningPath
        )
    }
}
