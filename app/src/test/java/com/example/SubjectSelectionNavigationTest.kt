package com.example

import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.QuizQuestionBank
import com.example.model.NavDestination
import com.example.ui.SkillBridgeViewModel
import com.example.ui.screens.QuizScreen
import com.example.ui.theme.SkillBridgeAITheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SubjectSelectionNavigationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `every subject provides exactly 10 unique questions with prerequisites`() {
        val expectedKeys = listOf("dsa", "dp", "os", "ml", "dbms", "cn", "all")
        expectedKeys.forEach { key ->
            val questions = QuizQuestionBank.questionsForSubject(key)
            assertEquals("Subject $key should have 10 questions", 10, questions.size)
            assertEquals(
                "Subject $key questions should be unique",
                10,
                questions.map { it.id }.toSet().size
            )
            questions.forEach { q ->
                assertTrue("Question ${q.id} needs topicLabel", q.topicLabel.isNotBlank())
                assertTrue("Question ${q.id} needs prerequisites", q.prerequisiteSkills.isNotEmpty())
                assertTrue("Question ${q.id} needs explanation", q.explanation.isNotBlank())
            }
        }
    }

    @Test
    fun `selecting each subject card updates selection and Start Quiz launches question 1 of 10`() {
        val viewModel = SkillBridgeViewModel()

        composeTestRule.setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            SkillBridgeAITheme(darkTheme = false) {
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
                    onViewGapAnalysis = { viewModel.navigateTo(NavDestination.GAP_ANALYSIS) }
                )
            }
        }

        val subjectsToVerify = listOf(
            "dsa" to "Data Structures",
            "dp" to "Dynamic Programming",
            "os" to "Operating Systems",
            "ml" to "Machine Learning",
            "dbms" to "Database Systems",
            "cn" to "Computer Networks"
        )

        subjectsToVerify.forEach { (key, expectedTitle) ->
            // Scroll subject card into view and tap it
            composeTestRule.onNodeWithTag("subject_card_$key")
                .performScrollTo()
                .performClick()
            composeTestRule.waitForIdle()

            // Selected state and sticky Start Quiz bar update immediately
            composeTestRule.onNodeWithTag("subject_card_$key")
                .assertIsSelected()
            composeTestRule.onNodeWithTag("selected_subject_title")
                .assertTextContains(expectedTitle)
            composeTestRule.onNodeWithTag("quiz_lobby_start_button")
                .assertIsDisplayed()

            // Click prominent Start Quiz button
            composeTestRule.onNodeWithTag("quiz_lobby_start_button")
                .performClick()
            composeTestRule.waitForIdle()

            // Verify quiz immediately opened on Question 1 of 10 for the selected subject
            val session = viewModel.uiState.value.quizSession
            assertTrue("Quiz should be started for $key", session.isStarted)
            assertFalse("Quiz should not be finished for $key", session.isFinished)
            assertEquals(expectedTitle, session.selectedSubjectTitle)
            assertEquals(10, session.questions.size)
            assertEquals(0, session.currentIndex)

            composeTestRule.onNodeWithText("Question 1 of 10", substring = true)
                .assertIsDisplayed()

            // Return to lobby to verify the next subject card
            composeTestRule.onNodeWithText("Change Subject")
                .performScrollTo()
                .performClick()
            composeTestRule.waitForIdle()
        }
    }

    @Test
    fun `complete quiz flow from Operating Systems selection to scored review works`() {
        val viewModel = SkillBridgeViewModel()
        viewModel.selectQuizTopicChip("os")
        viewModel.beginCurrentQuiz()

        val questions = viewModel.uiState.value.quizSession.questions
        assertEquals("Operating Systems", viewModel.uiState.value.quizSession.selectedSubjectTitle)
        assertEquals(10, questions.size)

        // Answer first 7 correctly, last 3 incorrectly
        questions.forEachIndexed { idx, q ->
            viewModel.jumpToQuizQuestion(idx)
            val pick = if (idx < 7) q.correctIndex else (q.correctIndex + 1) % q.options.size
            viewModel.selectQuizOption(pick)
        }

        viewModel.submitQuiz()
        val result = viewModel.uiState.value.quizSession

        assertTrue(result.isFinished)
        assertEquals(7, result.correctCount)
        assertEquals(3, result.incorrectCount)
        assertEquals(0, result.unansweredCount)
        assertEquals(70, result.scorePercent)
        assertTrue("Missed questions should surface prerequisites", result.prerequisiteGaps.isNotEmpty())
        assertEquals(10, result.attempts.size)
    }

    @Test
    fun `dashboard startQuizForTopic jumps straight into selected subject question 1 of 10`() {
        val viewModel = SkillBridgeViewModel()
        viewModel.startQuizForTopic("dbms")
        val state = viewModel.uiState.value

        assertEquals(NavDestination.QUIZ, state.currentDestination)
        assertTrue(state.quizSession.isStarted)
        assertEquals("Database Systems", state.quizSession.selectedSubjectTitle)
        assertEquals(10, state.quizSession.questions.size)
        assertEquals(0, state.quizSession.currentIndex)
    }
}
