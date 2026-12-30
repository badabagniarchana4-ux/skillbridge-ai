package com.example

import com.example.data.AiLearningRepository
import com.example.data.GeminiAiLearningRepository
import com.example.data.GeminiErrorFormatter
import com.example.data.PlaceholderAiLearningRepository
import com.example.data.QuizQuestionBank
import com.example.model.AiAnalysisSummary
import com.example.model.ConfirmedGapReport
import com.example.model.DiagnosticEngineStage
import com.example.model.DiagnosticEvaluationOutput
import com.example.model.LearningGapItem
import com.example.model.LearningPathStep
import com.example.model.QuizResultAttempt
import com.example.model.ReassessmentOutcome
import com.example.model.RootCauseHypothesis
import com.example.model.SkillMetric
import com.example.ui.SkillBridgeViewModel
import com.google.firebase.ai.type.APINotConfiguredException
import com.google.firebase.ai.type.InvalidAPIKeyException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ServiceDisabledException
import com.google.firebase.ai.type.UnknownException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.json.JSONException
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
import java.net.UnknownHostException

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GeminiErrorHandlingTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun <T : Throwable> newAiException(
        clazz: Class<T>,
        message: String,
        cause: Throwable? = null
    ): T {
        val ctor = clazz.getDeclaredConstructor(String::class.java, Throwable::class.java)
        ctor.isAccessible = true
        return ctor.newInstance(message, cause)
    }

    private fun newRequestTimeout(message: String, cause: Throwable? = null): RequestTimeoutException {
        val ctor = RequestTimeoutException::class.java.getDeclaredConstructor(
            String::class.java,
            Throwable::class.java,
            List::class.java
        )
        ctor.isAccessible = true
        return ctor.newInstance(message, cause, emptyList<Any>())
    }

    private fun newResponseStopped(): ResponseStoppedException {
        val inferenceSourceClass = Class.forName("com.google.firebase.ai.InferenceSource")
        val inCloud = inferenceSourceClass.getDeclaredField("IN_CLOUD").apply { isAccessible = true }.get(null)
        val finishReasonClass = Class.forName("com.google.firebase.ai.type.FinishReason")
        val maxTokens = finishReasonClass.getDeclaredField("MAX_TOKENS").apply { isAccessible = true }.get(null)
        val candidateClass = Class.forName("com.google.firebase.ai.type.Candidate")
        val candidateCtor = candidateClass.declaredConstructors.first { it.parameterCount == 7 }
        candidateCtor.isAccessible = true
        val content = com.google.firebase.ai.type.content("model") { text("partial") }
        val candidate = candidateCtor.newInstance(content, emptyList<Any>(), null, maxTokens, null, null, null)
        val responseClass = Class.forName("com.google.firebase.ai.type.GenerateContentResponse")
        val responseCtor = responseClass.declaredConstructors.first { it.parameterCount == 5 }
        responseCtor.isAccessible = true
        val response = responseCtor.newInstance(listOf(candidate), inCloud, null, null, null)
        val ctor = ResponseStoppedException::class.java.declaredConstructors.first { it.parameterCount == 2 }
        ctor.isAccessible = true
        return ctor.newInstance(response, null) as ResponseStoppedException
    }

    @Test
    fun `unwraps UnknownException network cause instead of generic message`() {
        val error = newAiException(
            UnknownException::class.java,
            "Something unexpected happened.",
            UnknownHostException("Unable to resolve host firebasevertexai.googleapis.com")
        )

        val formatted = GeminiErrorFormatter.format(error, "root cause analysis")

        assertFalse("Must never show generic SDK fallback message", formatted.contains("Something unexpected happened", ignoreCase = true))
        assertTrue("Expected network diagnostic message, got: $formatted", formatted.contains("Network error", ignoreCase = true))
        assertTrue(GeminiErrorFormatter.isTransientAiFailure(error))
    }

    @Test
    fun `unwraps UnknownException App Check 403 cause and disables transient failover`() {
        val error = newAiException(
            UnknownException::class.java,
            "Something unexpected happened.",
            IllegalStateException("HTTP 403 App Check token is invalid.")
        )

        val formatted = GeminiErrorFormatter.format(error, "root cause analysis")

        assertFalse(formatted.contains("Something unexpected happened", ignoreCase = true))
        assertTrue("Expected App Check message, got: $formatted", formatted.contains("App Check", ignoreCase = true))
        assertFalse("App Check errors must not fail over to fallback model", GeminiErrorFormatter.isTransientAiFailure(error))
    }

    @Test
    fun `classifies quota timeout server config response stopped and json errors`() {
        val quota = newAiException(QuotaExceededException::class.java, "Resource exhausted 429")
        assertTrue(GeminiErrorFormatter.format(quota).contains("quota", ignoreCase = true))
        assertTrue(GeminiErrorFormatter.isTransientAiFailure(quota))

        val timeout = newRequestTimeout("Timed out")
        assertTrue(GeminiErrorFormatter.format(timeout).contains("timed out", ignoreCase = true))
        assertTrue(GeminiErrorFormatter.isTransientAiFailure(timeout))

        val badRequest = newAiException(ServerException::class.java, "HTTP 400 INVALID_ARGUMENT: thinkingLevel")
        assertTrue(GeminiErrorFormatter.format(badRequest).contains("HTTP 400", ignoreCase = true))
        assertFalse(GeminiErrorFormatter.isTransientAiFailure(badRequest))

        val busyServer = newAiException(ServerException::class.java, "HTTP 503 Service Unavailable")
        assertTrue(GeminiErrorFormatter.format(busyServer).contains("temporarily busy", ignoreCase = true))
        assertTrue(GeminiErrorFormatter.isTransientAiFailure(busyServer))

        val disabled = newAiException(ServiceDisabledException::class.java, "Service disabled")
        assertTrue(GeminiErrorFormatter.format(disabled).contains("not enabled", ignoreCase = true))
        assertFalse(GeminiErrorFormatter.isTransientAiFailure(disabled))

        val notConfigured = newAiException(APINotConfiguredException::class.java, "AI Logic not configured")
        assertTrue(GeminiErrorFormatter.format(notConfigured).contains("not enabled", ignoreCase = true))
        assertFalse(GeminiErrorFormatter.isTransientAiFailure(notConfigured))

        val invalidKey = newAiException(InvalidAPIKeyException::class.java, "API key not valid")
        assertTrue(GeminiErrorFormatter.format(invalidKey).contains("authentication", ignoreCase = true))
        assertFalse(GeminiErrorFormatter.isTransientAiFailure(invalidKey))

        val stopped = newResponseStopped()
        assertTrue(GeminiErrorFormatter.format(stopped).contains("token limit", ignoreCase = true))

        val badJson = JSONException("No value for hypotheses")
        assertTrue(GeminiErrorFormatter.format(badJson).contains("unexpected format", ignoreCase = true))
    }

    @Test
    fun `redacts API keys and bearer tokens from formatted errors`() {
        val leaked = newAiException(
            UnknownException::class.java,
            "Something unexpected happened.",
            RuntimeException("Auth failed for key AIzaSyBcz1Po4ZiK8m4T5zoWY6uryse5Ua5gB8 Bearer secret_tok_123")
        )

        val formatted = GeminiErrorFormatter.format(leaked, "root cause analysis")

        assertFalse(formatted.contains("AIzaSy"))
        assertFalse(formatted.contains("secret_tok_123"))
        assertTrue(formatted.contains("[REDACTED_KEY]"))
        assertTrue(formatted.contains("[REDACTED]"))
    }

    @Test
    fun `prompt includes both incorrect and skipped answers with prerequisite mappings`() {
        val repo = GeminiAiLearningRepository()
        val questions = QuizQuestionBank.questionsForSubject("dsa").take(2)
        val incorrectAttempt = QuizResultAttempt(
            question = questions[0],
            selectedOptionIndex = (questions[0].correctIndex + 1) % questions[0].options.size,
            isCorrect = false
        )
        val skippedAttempt = QuizResultAttempt(
            question = questions[1],
            selectedOptionIndex = null,
            isCorrect = false
        )

        val prompt = repo.buildIncorrectAttemptPrompt(listOf(incorrectAttempt, skippedAttempt))

        assertTrue(prompt.contains(questions[0].id))
        assertTrue(prompt.contains("status: Incorrect"))
        assertTrue(prompt.contains(questions[0].prerequisiteSkills.first()))

        assertTrue(prompt.contains(questions[1].id))
        assertTrue(prompt.contains("status: Skipped"))
        assertTrue(prompt.contains("Skipped (no answer)"))
        assertTrue(prompt.contains(questions[1].prerequisiteSkills.first()))
    }

    @Test
    fun `parses valid Gemini hypothesis JSON cleanly and reports malformed JSON clearly`() {
        val repo = GeminiAiLearningRepository()
        val q = QuizQuestionBank.questionsForSubject("dp").first()
        val attempt = QuizResultAttempt(
            question = q,
            selectedOptionIndex = null,
            isCorrect = false
        )

        val validJson = """
            {
              "hypotheses": [
                {
                  "questionId": "${q.id}",
                  "underlyingConcept": "Overlapping subproblems",
                  "suspectedPrerequisites": ["Recursion", "Memoization"],
                  "likelyReasonCategory": "CONCEPT_GAP",
                  "whyPossiblyWrong": "Skipped because recurrence relation may be unclear.",
                  "prerequisiteSkillToTest": "Base cases in recursion",
                  "diagnosticPrompt": "Which component prevents infinite recursion?",
                  "diagnosticOptions": ["Base case", "Loop counter", "Hash seed", "Global variable"],
                  "diagnosticCorrectIndex": 0,
                  "diagnosticExplanation": "A base case terminates recursive calls."
                }
              ]
            }
        """.trimIndent()

        val parsed = repo.parseRootCauseHypothesesJson(validJson, listOf(attempt))
        assertEquals(1, parsed.size)
        assertEquals(q.id, parsed[0].questionId)
        assertEquals("Skipped (no answer selected)", parsed[0].studentChosenAnswer)
        assertEquals("Which component prevents infinite recursion?", parsed[0].diagnosticQuestion.prompt)
        assertEquals(4, parsed[0].diagnosticQuestion.options.size)

        var caughtMessage: String? = null
        try {
            repo.parseRootCauseHypothesesJson("{ not valid json", listOf(attempt))
        } catch (e: Exception) {
            caughtMessage = e.message
        }
        assertNotNull(caughtMessage)
        assertTrue(caughtMessage!!.contains("unexpected format", ignoreCase = true))
    }

    @Test
    fun `viewModel surfaces actionable error and retries evaluation without losing diagnostic answers`() = runTest {
        val delegate = PlaceholderAiLearningRepository()
        var failAnalyzeOnce = true
        var failEvaluateOnce = true
        var analyzeCalls = 0
        var evaluateCalls = 0

        val flakyRepo = object : AiLearningRepository {
            override val isLiveAiEnabled: Boolean = true

            override suspend fun analyzeLearningGaps(
                skills: List<SkillMetric>,
                currentSummary: AiAnalysisSummary
            ): Pair<AiAnalysisSummary, List<LearningGapItem>> = delegate.analyzeLearningGaps(skills, currentSummary)

            override suspend fun regenerateLearningPath(
                skills: List<SkillMetric>,
                gaps: List<LearningGapItem>,
                currentPath: List<LearningPathStep>
            ): List<LearningPathStep> = delegate.regenerateLearningPath(skills, gaps, currentPath)

            override suspend fun analyzeIncorrectAnswers(
                incorrectAttempts: List<QuizResultAttempt>
            ): List<RootCauseHypothesis> {
                analyzeCalls++
                if (failAnalyzeOnce) {
                    failAnalyzeOnce = false
                    throw newAiException(
                        UnknownException::class.java,
                        "Something unexpected happened.",
                        IllegalStateException("App Check attestation failed (HTTP 403)")
                    )
                }
                return delegate.analyzeIncorrectAnswers(incorrectAttempts)
            }

            override suspend fun evaluateDiagnosticChecks(
                hypotheses: List<RootCauseHypothesis>,
                diagnosticAnswers: Map<String, Int>,
                skills: List<SkillMetric>
            ): DiagnosticEvaluationOutput {
                evaluateCalls++
                if (failEvaluateOnce) {
                    failEvaluateOnce = false
                    throw newRequestTimeout("Timed out")
                }
                return delegate.evaluateDiagnosticChecks(hypotheses, diagnosticAnswers, skills)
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

        val viewModel = SkillBridgeViewModel(flakyRepo)
        viewModel.startQuizForTopic("dp")
        viewModel.selectQuizOption((viewModel.uiState.value.quizSession.questions.first().correctIndex + 1) % 4)
        viewModel.submitQuiz()

        // First attempt hits UnknownException wrapping App Check 403
        viewModel.startRootCauseAnalysisFromLatestQuiz()
        advanceUntilIdle()

        val firstError = viewModel.uiState.value.rootCauseState
        assertEquals(DiagnosticEngineStage.ERROR, firstError.stage)
        assertEquals(DiagnosticEngineStage.ANALYZING_MISTAKES, firstError.lastFailedStage)
        assertFalse(firstError.errorMessage.orEmpty().contains("Something unexpected happened", ignoreCase = true))
        assertTrue(firstError.errorMessage.orEmpty().contains("App Check", ignoreCase = true))

        // Retry succeeds and populates verification quiz
        viewModel.retryRootCauseAnalysis()
        advanceUntilIdle()
        assertEquals(2, analyzeCalls)
        assertEquals(DiagnosticEngineStage.VERIFICATION_QUIZ, viewModel.uiState.value.rootCauseState.stage)

        val diagId = viewModel.uiState.value.rootCauseState.hypotheses.first().diagnosticQuestion.id
        viewModel.selectDiagnosticAnswer(diagId, 1)

        // Evaluation times out — hypotheses and diagnostic answer must be preserved
        viewModel.submitDiagnosticChecks()
        advanceUntilIdle()

        val evalError = viewModel.uiState.value.rootCauseState
        assertEquals(DiagnosticEngineStage.ERROR, evalError.stage)
        assertEquals(DiagnosticEngineStage.EVALUATING_DIAGNOSTIC, evalError.lastFailedStage)
        assertEquals(1, evalError.diagnosticAnswers[diagId])
        assertTrue(evalError.errorMessage.orEmpty().contains("timed out", ignoreCase = true))

        // Retry evaluation resumes submitDiagnosticChecks directly without re-running analyzeIncorrectAnswers
        viewModel.retryRootCauseAnalysis()
        advanceUntilIdle()
        assertEquals(2, analyzeCalls)
        assertEquals(2, evaluateCalls)
        assertEquals(DiagnosticEngineStage.CONFIRMED_GAPS_REPORT, viewModel.uiState.value.rootCauseState.stage)
        assertEquals(null, viewModel.uiState.value.rootCauseState.lastFailedStage)
    }

    private fun newJsonDecodingException(message: String): Throwable {
        val clazz = Class.forName("kotlinx.serialization.json.internal.JsonDecodingException")
        val ctor = clazz.getDeclaredConstructor(String::class.java)
        ctor.isAccessible = true
        return ctor.newInstance(message) as Throwable
    }

    @Test
    fun `classifies truncated JsonDecodingException EOF as transient and formats clearly`() {
        val eofError = newAiException(
            UnknownException::class.java,
            "Something unexpected happened.",
            newJsonDecodingException("Expected end of the object '}', but had 'EOF' instead at path: $ JSON input: {")
        )

        assertTrue(
            "Truncated EOF response should trigger transient failover",
            GeminiErrorFormatter.isTransientAiFailure(eofError)
        )
        val formatted = GeminiErrorFormatter.format(eofError, "root cause analysis")
        assertFalse(formatted.contains("Something unexpected happened", ignoreCase = true))
        assertFalse(formatted.contains("Firebase AI Logic setup", ignoreCase = true))
        assertTrue("Expected interrupted response message, got: $formatted", formatted.contains("interrupted", ignoreCase = true))
    }

    @Test
    fun `runJsonRequestWithFallback fails over on truncated JsonDecodingException and stops on App Check error`() = runTest {
        val repo = GeminiAiLearningRepository()
        val eofError = newAiException(
            UnknownException::class.java,
            "Something unexpected happened.",
            newJsonDecodingException("Expected end of the object '}', but had 'EOF' instead at path: $ JSON input: {")
        )

        var primaryCalls = 0
        var fallbackCalls = 0
        val recovered = repo.runJsonRequestWithFallback(
            stageLabel = "root cause analysis",
            primaryCall = {
                primaryCalls++
                throw eofError
            },
            fallbackCall = {
                fallbackCalls++
                """{"hypotheses":[]}"""
            }
        )
        assertEquals(1, primaryCalls)
        assertEquals(1, fallbackCalls)
        assertEquals("""{"hypotheses":[]}""", recovered)

        var nonTransientFallbackCalls = 0
        var caughtMessage: String? = null
        try {
            repo.runJsonRequestWithFallback(
                stageLabel = "root cause analysis",
                primaryCall = {
                    throw newAiException(
                        UnknownException::class.java,
                        "Something unexpected happened.",
                        IllegalStateException("HTTP 403 App Check token is invalid.")
                    )
                },
                fallbackCall = {
                    nonTransientFallbackCalls++
                    """{"hypotheses":[]}"""
                }
            )
        } catch (e: Exception) {
            caughtMessage = e.message
        }
        assertEquals(0, nonTransientFallbackCalls)
        assertTrue(caughtMessage.orEmpty().contains("App Check", ignoreCase = true))
    }
}
