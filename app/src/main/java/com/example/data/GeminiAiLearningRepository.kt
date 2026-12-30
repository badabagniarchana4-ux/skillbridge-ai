package com.example.data

import android.util.Log
import com.example.model.AiAnalysisSummary
import com.example.model.ConfirmedGapReport
import com.example.model.DiagnosticCheckQuestion
import com.example.model.DiagnosticEvaluationOutput
import com.example.model.GAP_RESOLUTION_THRESHOLD_PERCENT
import com.example.model.GapSeverity
import com.example.model.GapStatus
import com.example.model.LearningGapItem
import com.example.model.LearningPathStep
import com.example.model.MistakeCategory
import com.example.model.PracticeDifficulty
import com.example.model.ProgressivePracticeQuestion
import com.example.model.QuizResultAttempt
import com.example.model.ReassessmentOutcome
import com.example.model.RecommendedResource
import com.example.model.ResourceType
import com.example.model.RootCauseHypothesis
import com.example.model.RuledOutHypothesis
import com.example.model.SkillMetric
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import kotlin.math.roundToInt

private const val TAG = "GeminiAiRepo"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private const val SYSTEM_INSTRUCTION =
    "You are SkillBridge AI, an expert Computer Science tutor and adaptive learning diagnostician. " +
        "Your mission is to understand WHY students make mistakes rather than simply marking answers wrong. " +
        "Never assume every incorrect answer reflects a missing prerequisite—distinguish potential slips and application errors from true foundational gaps."

/**
 * Live Gemini implementation backed by Firebase AI Logic (`Firebase.ai`) and App Check.
 * Uses `gemini-4-hydrogen` (ThinkingLevel.LOW) with split-timeout failover to
 * `gemini-3.5-flash-lite` (ThinkingLevel.MINIMAL) on transient errors only.
 */
class GeminiAiLearningRepository : AiLearningRepository {

    override val isLiveAiEnabled: Boolean = true

    private fun buildJsonModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        maxTokens: Int
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = content { text(SYSTEM_INSTRUCTION) },
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private val primaryGapModel by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, GeminiSchemas.gapAnalysisSchema, 4096) }
    private val fallbackGapModel by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, GeminiSchemas.gapAnalysisSchema, 4096) }

    private val primaryPathModel by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, GeminiSchemas.learningPathSchema, 4096) }
    private val fallbackPathModel by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, GeminiSchemas.learningPathSchema, 4096) }

    private val primaryHypothesisModel by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, GeminiSchemas.rootCauseHypothesesSchema, 8192) }
    private val fallbackHypothesisModel by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, GeminiSchemas.rootCauseHypothesesSchema, 8192) }

    private val primaryEvalModel by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, GeminiSchemas.diagnosticEvaluationSchema, 8192) }
    private val fallbackEvalModel by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, GeminiSchemas.diagnosticEvaluationSchema, 8192) }

    private val primaryPracticeModel by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, GeminiSchemas.progressivePracticeSchema, 4096) }
    private val fallbackPracticeModel by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, GeminiSchemas.progressivePracticeSchema, 4096) }

    private val primaryReassessModel by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, GeminiSchemas.reassessmentSchema, 2048) }
    private val fallbackReassessModel by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, GeminiSchemas.reassessmentSchema, 2048) }

    private suspend fun executeJsonWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        prompt: String,
        stageLabel: String
    ): String = runJsonRequestWithFallback(
        stageLabel = stageLabel,
        // Use unary generateContent for structured JSON payloads to avoid SSE chunk-framing
        // JsonDecodingException ("Expected end of the object '}', but had 'EOF'") in APIController.generateContentStream.
        primaryCall = { generateJsonText(primary, prompt) },
        fallbackCall = { generateJsonText(fallback, prompt) }
    )

    internal suspend fun runJsonRequestWithFallback(
        stageLabel: String,
        primaryCall: suspend () -> String,
        fallbackCall: suspend () -> String
    ): String {
        val raw = try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                primaryCall()
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "[$stageLabel] Primary model ($PRIMARY_MODEL) timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back to $FALLBACK_MODEL", e)
            runFallbackJsonRequest(fallbackCall, stageLabel)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!GeminiErrorFormatter.isTransientAiFailure(e)) {
                Log.e(TAG, "[$stageLabel] Non-transient error from $PRIMARY_MODEL: ${GeminiErrorFormatter.formatCauseSummary(e)}", e)
                throw GeminiDiagnosticException(GeminiErrorFormatter.format(e, stageLabel), e)
            }
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "[$stageLabel] Transient error from $PRIMARY_MODEL (${GeminiErrorFormatter.formatCauseSummary(e)}); falling back to $FALLBACK_MODEL", e)
            runFallbackJsonRequest(fallbackCall, stageLabel)
        }

        if (raw.isBlank()) {
            throw GeminiDiagnosticException(
                "Gemini returned an empty response during $stageLabel. Please tap Retry."
            )
        }
        return raw
    }

    private suspend fun runFallbackJsonRequest(
        fallbackCall: suspend () -> String,
        stageLabel: String
    ): String {
        return try {
            withTimeout(FALLBACK_TIMEOUT_MS) {
                fallbackCall()
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "[$stageLabel] Fallback model ($FALLBACK_MODEL) timed out after ${FALLBACK_TIMEOUT_MS}ms", e)
            throw GeminiDiagnosticException(GeminiErrorFormatter.format(e, stageLabel), e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "[$stageLabel] Fallback model ($FALLBACK_MODEL) failed: ${GeminiErrorFormatter.formatCauseSummary(e)}", e)
            throw GeminiDiagnosticException(GeminiErrorFormatter.format(e, stageLabel), e)
        }
    }

    private suspend fun generateJsonText(model: GenerativeModel, prompt: String): String {
        return model.generateContent(prompt).text.orEmpty()
    }

    private fun parseJsonObjectOrThrow(raw: String, stageLabel: String): JSONObject {
        return try {
            JSONObject(raw.trim())
        } catch (e: JSONException) {
            Log.e(TAG, "[$stageLabel] Invalid JSON returned by Gemini (length=${raw.length})", e)
            throw GeminiDiagnosticException(GeminiErrorFormatter.format(e, stageLabel), e)
        }
    }

    override suspend fun analyzeLearningGaps(
        skills: List<SkillMetric>,
        currentSummary: AiAnalysisSummary
    ): Pair<AiAnalysisSummary, List<LearningGapItem>> {
        val skillLines = skills.joinToString("\n") { s ->
            "- ${s.name} (domain=${s.domain}, topicKey=${s.topicKey}, mastery=${s.masteryPercent}%, target=${s.targetPercent}%, hint=${s.focusHint})"
        }
        val prompt = """
            Analyze this student's current CS skill metrics and identify their top 3 learning gaps:
            $skillLines

            Provide a crisp diagnostic headline, summary, focusStrategy, and exactly 3 gaps ordered by highest impact.
        """.trimIndent()

        val jsonText = executeJsonWithFallback(
            primaryGapModel,
            fallbackGapModel,
            prompt,
            stageLabel = "gap analysis"
        )
        val root = parseJsonObjectOrThrow(jsonText, stageLabel = "gap analysis")

        val summary = try {
            AiAnalysisSummary(
                headline = root.getString("headline"),
                summary = root.getString("summary"),
                focusStrategy = root.getString("focusStrategy"),
                lastUpdatedLabel = "Live Gemini analysis updated just now",
                isSamplePlaceholder = false
            )
        } catch (e: JSONException) {
            throw GeminiDiagnosticException(GeminiErrorFormatter.format(e, "gap analysis"), e)
        }

        val gapsArray = root.optJSONArray("gaps") ?: JSONArray()
        val gaps = (0 until gapsArray.length()).mapNotNull { i ->
            val g = gapsArray.optJSONObject(i) ?: return@mapNotNull null
            val severity = enumValues<GapSeverity>().firstOrNull { it.name == g.optString("severity") }
                ?: GapSeverity.MEDIUM
            val skillName = g.optString("skillName").ifBlank { return@mapNotNull null }
            LearningGapItem(
                id = "gap_gemini_${i}_${g.optString("topicKey", "dsa")}",
                skillName = skillName,
                domain = g.optString("domain", "CS"),
                severity = severity,
                confidencePercent = g.optInt("confidencePercent", 85).coerceIn(50, 99),
                estimatedGainPercent = g.optInt("estimatedGainPercent", 8).coerceIn(3, 25),
                rootCause = g.optString("rootCause"),
                recommendation = g.optString("recommendation"),
                prerequisiteChain = g.optString("prerequisiteChain"),
                topicKey = g.optString("topicKey", "dsa")
            )
        }
        if (gaps.isEmpty()) {
            throw GeminiDiagnosticException("Gemini returned no structured learning gaps. Please tap Retry.")
        }
        return summary to gaps
    }

    override suspend fun regenerateLearningPath(
        skills: List<SkillMetric>,
        gaps: List<LearningGapItem>,
        currentPath: List<LearningPathStep>
    ): List<LearningPathStep> {
        val completedIds = currentPath.filter { it.isCompleted }.map { it.title }.toSet()
        val skillLines = skills.joinToString("\n") { "- ${it.name} (${it.topicKey}): ${it.masteryPercent}%" }
        val gapLines = gaps.joinToString("\n") { "- ${it.skillName} [${it.severity}]: ${it.rootCause}" }

        val prompt = """
            Generate a personalized 4-step adaptive learning path based on:
            Skills:
            $skillLines

            Active Gaps:
            $gapLines

            Previously completed step titles: ${completedIds.joinToString(", ").ifBlank { "none" }}
            Order steps from foundational repair to a mastery checkpoint.
        """.trimIndent()

        val jsonText = executeJsonWithFallback(
            primaryPathModel,
            fallbackPathModel,
            prompt,
            stageLabel = "learning path generation"
        )
        val root = parseJsonObjectOrThrow(jsonText, stageLabel = "learning path generation")
        val stepsArray = root.optJSONArray("steps")
            ?: throw GeminiDiagnosticException("Gemini returned no learning path steps. Please tap Retry.")
        return parseLearningPathSteps(stepsArray, prefix = "lp_gemini")
    }

    override suspend fun analyzeIncorrectAnswers(
        incorrectAttempts: List<QuizResultAttempt>
    ): List<RootCauseHypothesis> {
        if (incorrectAttempts.isEmpty()) {
            throw IllegalArgumentException(
                "No incorrect or skipped quiz answers found to diagnose. Take a quiz and miss or skip at least one question first."
            )
        }

        // Cap batch at 6 items per request so structured JSON stays fast and well inside token budget.
        val targetAttempts = incorrectAttempts.take(6)
        val prompt = buildIncorrectAttemptPrompt(targetAttempts)

        val jsonText = executeJsonWithFallback(
            primaryHypothesisModel,
            fallbackHypothesisModel,
            prompt,
            stageLabel = "root cause analysis"
        )
        return parseRootCauseHypothesesJson(jsonText, targetAttempts)
    }

    internal fun buildIncorrectAttemptPrompt(targetAttempts: List<QuizResultAttempt>): String {
        val itemsText = targetAttempts.mapIndexed { idx, attempt ->
            val q = attempt.question
            val status = if (attempt.selectedOptionIndex == null) "Skipped" else "Incorrect"
            val chosen = attempt.selectedOptionIndex?.let { q.options.getOrNull(it) } ?: "Skipped (no answer)"
            val correct = q.options.getOrNull(q.correctIndex).orEmpty()
            val prereqs = q.prerequisiteSkills.joinToString(", ").ifBlank { q.subTopic }
            """
            Item ${idx + 1}:
            - questionId: ${q.id}
            - status: $status
            - topic: ${q.topicLabel} (subTopic: ${q.subTopic}, difficulty: ${q.difficulty})
            - prompt: ${q.prompt.replace(Regex("\\s+"), " ").trim()}
            - studentChosenAnswer: ${chosen.replace(Regex("\\s+"), " ").trim()}
            - correctAnswer: ${correct.replace(Regex("\\s+"), " ").trim()}
            - mappedPrerequisiteSkills: $prereqs
            """.trimIndent()
        }.joinToString("\n\n")

        return """
            Analyze each incorrect or skipped quiz answer below. Your goal is to identify the underlying knowledge gaps and missing prerequisite concepts behind WHY the student struggled — do NOT simply repeat or paraphrase the incorrect question.
            For EVERY item, generate one root-cause hypothesis (distinguishing possible slips from prerequisite gaps) and ONE short multiple-choice diagnostic verification question that tests the suspected prerequisite skill directly.

            $itemsText

            Return exactly ${targetAttempts.size} hypothesis entries matching the exact questionId values. Each diagnosticOptions list must have exactly 4 concise options, with diagnosticCorrectIndex in 0..3.
        """.trimIndent()
    }

    internal fun parseRootCauseHypothesesJson(
        jsonText: String,
        targetAttempts: List<QuizResultAttempt>
    ): List<RootCauseHypothesis> {
        val root = parseJsonObjectOrThrow(jsonText, stageLabel = "root cause analysis")
        val arr = root.optJSONArray("hypotheses")
            ?: throw GeminiDiagnosticException(
                "Gemini response did not include root-cause hypotheses. Tap Retry to run the diagnosis again."
            )
        val attemptById = targetAttempts.associateBy { it.question.id }

        val parsed = (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            val qId = obj.optString("questionId")
            val attempt = attemptById[qId] ?: targetAttempts.getOrNull(i) ?: return@mapNotNull null
            val q = attempt.question
            val chosenText = attempt.selectedOptionIndex?.let { q.options.getOrNull(it) } ?: "Skipped (no answer selected)"
            val correctText = q.options.getOrNull(q.correctIndex).orEmpty()

            val category = enumValues<MistakeCategory>().firstOrNull {
                it.name == obj.optString("likelyReasonCategory")
            } ?: MistakeCategory.CONCEPT_GAP

            val prereqList = obj.optJSONArray("suspectedPrerequisites").toStringList()
                .ifEmpty { q.prerequisiteSkills }
            val prereqToTest = obj.optString("prerequisiteSkillToTest")
                .ifBlank { prereqList.firstOrNull() ?: q.subTopic }
            val diagnosticPrompt = obj.optString("diagnosticPrompt").trim()
            if (diagnosticPrompt.isBlank()) {
                throw GeminiDiagnosticException(
                    "Gemini returned an incomplete diagnostic question for ${q.subTopic}. Please tap Retry."
                )
            }
            val options = obj.optJSONArray("diagnosticOptions").toStringList().take(4)
            if (options.size < 2) {
                throw GeminiDiagnosticException(
                    "Gemini returned malformed diagnostic options for ${q.subTopic}. Please tap Retry."
                )
            }
            val safeCorrectIdx = obj.optInt("diagnosticCorrectIndex", 0).coerceIn(0, options.lastIndex)

            RootCauseHypothesis(
                id = "hyp_${q.id}",
                questionId = q.id,
                questionPrompt = q.prompt,
                subjectTitle = q.topicLabel,
                subTopic = q.subTopic,
                topicKey = q.topicKey,
                studentChosenAnswer = chosenText,
                correctAnswer = correctText,
                underlyingConcept = obj.optString("underlyingConcept").ifBlank { "${q.subTopic} (${q.topicLabel})" },
                suspectedPrerequisites = prereqList,
                likelyReasonCategory = category,
                whyPossiblyWrong = obj.optString("whyPossiblyWrong"),
                diagnosticQuestion = DiagnosticCheckQuestion(
                    id = "diag_${q.id}",
                    prerequisiteSkill = prereqToTest,
                    domain = q.topicLabel,
                    topicKey = q.topicKey,
                    prompt = diagnosticPrompt,
                    options = options,
                    correctIndex = safeCorrectIdx,
                    explanation = obj.optString("diagnosticExplanation")
                )
            )
        }
        if (parsed.isEmpty()) {
            throw GeminiDiagnosticException(
                "Gemini did not return any usable prerequisite checks for your missed answers. Please tap Retry."
            )
        }
        return parsed
    }

    override suspend fun evaluateDiagnosticChecks(
        hypotheses: List<RootCauseHypothesis>,
        diagnosticAnswers: Map<String, Int>,
        skills: List<SkillMetric>
    ): DiagnosticEvaluationOutput {
        if (hypotheses.isEmpty()) {
            throw IllegalArgumentException("No diagnostic hypotheses are available to evaluate.")
        }

        val summaryLines = hypotheses.joinToString("\n\n") { h ->
            val d = h.diagnosticQuestion
            val picked = diagnosticAnswers[d.id]
            val passed = picked != null && picked == d.correctIndex
            val pickedText = picked?.let { d.options.getOrNull(it) } ?: "Skipped"
            """
            - questionId: "${h.questionId}"
            - subject: "${h.subjectTitle}" (topicKey: "${h.topicKey}", subTopic: "${h.subTopic}")
            - originalMiss: chose "${h.studentChosenAnswer}" instead of "${h.correctAnswer}"
            - prerequisiteTested: "${d.prerequisiteSkill}"
            - diagnosticPrompt: "${d.prompt}"
            - studentDiagnosticAnswer: "$pickedText" (PASSED_CHECK=$passed)
            """.trimIndent()
        }

        val prompt = """
            Evaluate these prerequisite diagnostic check outcomes:

            $summaryLines

            Rules:
            - Items with PASSED_CHECK=true MUST go into "ruledOut" (NOT confirmedGaps). Explain why the original miss was likely a slip or application oversight rather than a missing prerequisite.
            - Items with PASSED_CHECK=false MUST go into "confirmedGaps". For each confirmed gap provide:
              * missingSkillName, domain, topicKey, conceptExplanation, whyStudentStruggled, evidenceSummary
              * exactly 3 practical recommended learning resources (title, type, durationMinutes, focusNote)
              * exactly 3 progressive practice questions in order: FOUNDATION, APPLICATION, MASTERY (each with 4 options, correctIndex 0..3, and explanation).
            - Provide personalized "learningPathSteps" strictly targeting the confirmed gaps (empty list if none confirmed).
            - Provide summaryHeadline and summaryBody.
        """.trimIndent()

        val jsonText = executeJsonWithFallback(
            primaryEvalModel,
            fallbackEvalModel,
            prompt,
            stageLabel = "diagnostic evaluation"
        )
        val root = parseJsonObjectOrThrow(jsonText, stageLabel = "diagnostic evaluation")

        val ruledOutArr = root.optJSONArray("ruledOut") ?: JSONArray()
        val ruledOut = (0 until ruledOutArr.length()).map { i ->
            val r = ruledOutArr.getJSONObject(i)
            RuledOutHypothesis(
                id = "ruled_${r.optString("questionId", "i$i")}",
                prerequisiteSkill = r.optString("prerequisiteSkill"),
                originalSubTopic = r.optString("originalSubTopic"),
                verdictNote = r.optString("verdictNote")
            )
        }

        val confirmedArr = root.optJSONArray("confirmedGaps") ?: JSONArray()
        val confirmed = (0 until confirmedArr.length()).map { i ->
            val c = confirmedArr.getJSONObject(i)
            val qId = c.optString("questionId", "gap_$i")
            val topicKey = c.optString("topicKey", "dsa")
            val masteryBefore = skills.firstOrNull { it.topicKey == topicKey }?.masteryPercent ?: 52

            val resArr = c.optJSONArray("resources") ?: JSONArray()
            val resources = (0 until resArr.length()).map { rIdx ->
                val r = resArr.getJSONObject(rIdx)
                RecommendedResource(
                    title = r.optString("title"),
                    type = r.optString("type", "Concept Brief"),
                    durationMinutes = r.optInt("durationMinutes", 15).coerceIn(5, 60),
                    focusNote = r.optString("focusNote")
                )
            }

            val pqArr = c.optJSONArray("progressiveQuestions") ?: JSONArray()
            val progressiveQuestions = (0 until pqArr.length()).map { pIdx ->
                val p = pqArr.getJSONObject(pIdx)
                val diff = enumValues<PracticeDifficulty>().firstOrNull {
                    it.name == p.optString("difficulty")
                } ?: PracticeDifficulty.entries.getOrElse(pIdx) { PracticeDifficulty.FOUNDATION }
                val opts = p.optJSONArray("options").toStringList()
                val safeCorrect = p.optInt("correctIndex", 0).coerceIn(0, (opts.size - 1).coerceAtLeast(0))
                ProgressivePracticeQuestion(
                    id = "pp_${qId}_${pIdx + 1}",
                    difficulty = diff,
                    prompt = p.optString("prompt"),
                    options = opts,
                    correctIndex = safeCorrect,
                    explanation = p.optString("explanation"),
                    hint = p.optString("hint")
                )
            }

            ConfirmedGapReport(
                id = "cgap_${qId}_$i",
                missingSkillName = c.optString("missingSkillName"),
                domain = c.optString("domain", "Computer Science"),
                topicKey = topicKey,
                conceptExplanation = c.optString("conceptExplanation"),
                whyStudentStruggled = c.optString("whyStudentStruggled"),
                evidenceSummary = c.optString("evidenceSummary", "Quiz mistake + failed diagnostic check"),
                recommendedResources = resources,
                progressiveQuestions = progressiveQuestions,
                masteryBeforePercent = masteryBefore
            )
        }

        val pathSteps = parseLearningPathSteps(
            root.optJSONArray("learningPathSteps") ?: JSONArray(),
            prefix = "lp_root_gemini"
        )

        return DiagnosticEvaluationOutput(
            confirmedGaps = confirmed,
            ruledOutHypotheses = ruledOut,
            generatedPathSteps = pathSteps,
            summaryHeadline = root.optString("summaryHeadline", "Diagnostic complete"),
            summaryBody = root.optString("summaryBody")
        )
    }

    override suspend fun generatePersonalizedPlanForConfirmedGaps(
        confirmedGaps: List<ConfirmedGapReport>,
        skills: List<SkillMetric>
    ): List<LearningPathStep> {
        if (confirmedGaps.isEmpty()) {
            throw IllegalArgumentException(
                "No confirmed learning gaps are available yet. Run Root Cause Analysis to confirm gaps first."
            )
        }
        val targetGaps = confirmedGaps.take(3)
        val gapLines = targetGaps.mapIndexed { idx, gap ->
            val mastery = skills.firstOrNull { it.topicKey == gap.topicKey }?.masteryPercent
                ?: gap.masteryBeforePercent
            """
            Gap ${idx + 1}:
            - skill: ${gap.missingSkillName}
            - domain: ${gap.domain} (topicKey: ${gap.topicKey}, currentMastery: $mastery%, status: ${gap.status.name})
            - conceptExplanation: ${gap.conceptExplanation.take(300)}
            - whyStudentStruggled: ${gap.whyStudentStruggled.take(300)}
            """.trimIndent()
        }.joinToString("\n\n")

        val prompt = """
            Build a personalized 4-step improvement plan targeting these confirmed learning gaps (${targetGaps.size} gap(s)):
            $gapLines

            Requirements:
            - Steps 1..${targetGaps.size} must each focus directly on closing one of the confirmed gaps in priority order, moving from foundational intuition to guided application.
            - Step 4 (or the final step) must be a cross-gap mastery verification checkpoint (MOCK_TEST) confirming readiness to score 80%+ on progressive practice.
            - Keep descriptions concrete, practical, and tailored to why the student struggled.
            - Use exact topicKey values from [dsa, dp, os, ml, dbms, cn, all].
        """.trimIndent()

        val jsonText = executeJsonWithFallback(
            primaryPathModel,
            fallbackPathModel,
            prompt,
            stageLabel = "personalized 3-gap learning plan"
        )
        val root = parseJsonObjectOrThrow(jsonText, stageLabel = "personalized 3-gap learning plan")
        val stepsArray = root.optJSONArray("steps")
            ?: throw GeminiDiagnosticException("Gemini returned no learning plan steps. Please tap Retry.")
        val steps = parseLearningPathSteps(stepsArray, prefix = "lp_gap_gemini")
        if (steps.isEmpty()) {
            throw GeminiDiagnosticException("Gemini returned an empty learning plan. Please tap Retry.")
        }
        return steps
    }

    override suspend fun generateProgressivePracticeForGap(
        gap: ConfirmedGapReport,
        skills: List<SkillMetric>
    ): List<ProgressivePracticeQuestion> {
        val currentMastery = skills.firstOrNull { it.topicKey == gap.topicKey }?.masteryPercent
            ?: gap.masteryBeforePercent
        val attemptLabel = if (gap.practiceAttemptsCount > 0) {
            "This is practice set #${gap.practiceAttemptsCount + 1}. Generate FRESH scenarios distinct from generic textbook definitions."
        } else {
            "This is the student's first targeted progressive practice set for this gap."
        }

        val prompt = """
            Generate exactly 3 progressive multiple-choice practice questions to help a CS student master this confirmed learning gap:
            - Missing Prerequisite Skill: ${gap.missingSkillName}
            - Domain: ${gap.domain} (topicKey: ${gap.topicKey}, currentMastery: $currentMastery%, status: ${gap.status.name})
            - Concept Explanation: ${gap.conceptExplanation.take(400)}
            - Why Student Struggled: ${gap.whyStudentStruggled.take(400)}
            - Note: $attemptLabel

            Strict progression rules:
            1. Question 1 (FOUNDATION): Basic intuition, definition, or invariant recall.
            2. Question 2 (APPLICATION): Applying the concept in a realistic small scenario or trace.
            3. Question 3 (MASTERY): Diagnosing an edge case, subtle bug, or trade-off.

            Every question must include:
            - exactly 4 concise options
            - valid 0-based correctIndex (0..3)
            - a helpful 1-sentence hint (without giving away the answer)
            - a clear explanation shown immediately after the student picks an option.
        """.trimIndent()

        val jsonText = executeJsonWithFallback(
            primaryPracticeModel,
            fallbackPracticeModel,
            prompt,
            stageLabel = "progressive practice generation"
        )
        return parseProgressivePracticeQuestionsJson(jsonText, gap.id, gap.practiceAttemptsCount)
    }

    internal fun parseProgressivePracticeQuestionsJson(
        jsonText: String,
        gapId: String,
        attemptNumber: Int
    ): List<ProgressivePracticeQuestion> {
        val root = parseJsonObjectOrThrow(jsonText, stageLabel = "progressive practice generation")
        val arr = root.optJSONArray("questions")
            ?: throw GeminiDiagnosticException("Gemini did not return progressive practice questions. Please tap Retry.")

        val parsed = (0 until arr.length()).mapNotNull { idx ->
            val p = arr.optJSONObject(idx) ?: return@mapNotNull null
            val promptText = p.optString("prompt").trim()
            if (promptText.isBlank()) return@mapNotNull null
            val opts = p.optJSONArray("options").toStringList().take(4)
            if (opts.size < 2) {
                throw GeminiDiagnosticException("Gemini returned malformed options for practice question ${idx + 1}. Please tap Retry.")
            }
            val diff = enumValues<PracticeDifficulty>().firstOrNull {
                it.name == p.optString("difficulty")
            } ?: PracticeDifficulty.entries.getOrElse(idx) { PracticeDifficulty.FOUNDATION }
            val safeCorrect = p.optInt("correctIndex", 0).coerceIn(0, opts.lastIndex)
            ProgressivePracticeQuestion(
                id = "pp_${gapId}_a${attemptNumber}_${idx + 1}",
                difficulty = diff,
                prompt = promptText,
                options = opts,
                correctIndex = safeCorrect,
                explanation = p.optString("explanation").ifBlank { "Review the core principle behind ${diff.label} for this concept." },
                hint = p.optString("hint")
            )
        }.sortedBy { it.difficulty.level }

        if (parsed.isEmpty()) {
            throw GeminiDiagnosticException("Gemini returned zero usable practice questions. Please tap Retry.")
        }
        // Guarantee distinct Basic -> Application -> Mastery labels when 3 questions are returned.
        return if (parsed.size == 3 && parsed.map { it.difficulty }.distinct().size < 3) {
            parsed.mapIndexed { idx, q ->
                q.copy(difficulty = PracticeDifficulty.entries[idx])
            }
        } else {
            parsed
        }
    }

    override suspend fun evaluateReassessment(
        gap: ConfirmedGapReport,
        answers: Map<String, Int>
    ): ReassessmentOutcome {
        if (gap.progressiveQuestions.isEmpty()) {
            throw IllegalArgumentException("No progressive practice questions are attached to this learning gap.")
        }

        val correctCount = gap.progressiveQuestions.count { answers[it.id] == it.correctIndex }
        val totalCount = gap.progressiveQuestions.size
        val scorePercent = ((correctCount.toFloat() / totalCount) * 100f).roundToInt()

        val details = gap.progressiveQuestions.joinToString("\n") { q ->
            val picked = answers[q.id]
            val ok = picked == q.correctIndex
            "- [${q.difficulty.label}] ${q.prompt} -> student got ${if (ok) "CORRECT" else "INCORRECT"}"
        }

        val prompt = """
            A student re-evaluated their confirmed learning gap "${gap.missingSkillName}" (${gap.domain}) with score $correctCount/$totalCount ($scorePercent%).
            Objective mastery resolution threshold: $GAP_RESOLUTION_THRESHOLD_PERCENT%+.
            Attempt history: ${gap.practiceAttemptsCount + 1}.

            Breakdown:
            $details

            Provide:
            - feedbackMessage: specific 1-2 sentence coaching message referencing which levels passed or missed
            - recommendedMasteryDelta: integer from 0 to 15 (keep modest if below $GAP_RESOLUTION_THRESHOLD_PERCENT%)
            - demonstratedSufficientUnderstanding: boolean reflecting whether the student showed sufficient mastery
            - nextFocusAdvice: concrete 1-sentence next action (review target if unresolved, retention tip if resolved).
        """.trimIndent()

        val jsonText = executeJsonWithFallback(
            primaryReassessModel,
            fallbackReassessModel,
            prompt,
            stageLabel = "reassessment evaluation"
        )
        return parseReassessmentOutcomeJson(jsonText, gap, correctCount, totalCount, scorePercent)
    }

    internal fun parseReassessmentOutcomeJson(
        jsonText: String,
        gap: ConfirmedGapReport,
        correctCount: Int,
        totalCount: Int,
        scorePercent: Int
    ): ReassessmentOutcome {
        val root = parseJsonObjectOrThrow(jsonText, stageLabel = "reassessment evaluation")

        // Hard objective resolution gate: never mark resolved below 80% even if model says true.
        val isResolved = scorePercent >= GAP_RESOLUTION_THRESHOLD_PERCENT
        val recommendedStatus = when {
            isResolved -> GapStatus.RESOLVED
            correctCount > 0 -> GapStatus.IN_PROGRESS
            else -> GapStatus.ACTIVE
        }
        val maxDelta = when {
            isResolved -> 15
            correctCount > 0 -> 6
            else -> 1
        }
        val delta = root.optInt("recommendedMasteryDelta", if (isResolved) 10 else correctCount * 2)
            .coerceIn(0, maxDelta)
        val currentMastery = gap.masteryAfterPercent ?: gap.masteryBeforePercent
        val newMastery = (currentMastery + delta).coerceIn(20, 99)

        val rawFeedback = root.optString("feedbackMessage").trim()
        val feedback = rawFeedback.ifBlank {
            if (isResolved) {
                "Mastery verified ($correctCount/$totalCount, $scorePercent%)! ${gap.missingSkillName} is now resolved."
            } else {
                "You scored $correctCount/$totalCount ($scorePercent%). Score $GAP_RESOLUTION_THRESHOLD_PERCENT%+ to mark ${gap.missingSkillName} resolved."
            }
        }
        val nextFocus = root.optString("nextFocusAdvice").trim().ifBlank {
            if (isResolved) {
                "Keep this concept sharp with a mixed cross-topic review quiz."
            } else {
                "Review the missed explanations and generate a new progressive practice set for ${gap.missingSkillName}."
            }
        }

        return ReassessmentOutcome(
            gapId = gap.id,
            correctCount = correctCount,
            totalCount = totalCount,
            scorePercent = scorePercent,
            masteryDelta = delta,
            newMasteryPercent = newMastery,
            feedbackMessage = feedback,
            isResolved = isResolved,
            recommendedStatus = recommendedStatus,
            nextFocusAdvice = nextFocus
        )
    }

    private fun parseLearningPathSteps(arr: JSONArray, prefix: String): List<LearningPathStep> {
        return (0 until arr.length()).map { i ->
            val s = arr.getJSONObject(i)
            val rType = enumValues<ResourceType>().firstOrNull {
                it.name == s.optString("resourceType")
            } ?: ResourceType.CONCEPT_LAB
            LearningPathStep(
                id = "${prefix}_$i",
                stepNumber = i + 1,
                title = s.optString("title"),
                domain = s.optString("domain", "Computer Science"),
                description = s.optString("description"),
                durationMinutes = s.optInt("durationMinutes", 20).coerceIn(5, 90),
                resourceType = rType,
                masteryBoostPoints = s.optInt("masteryBoostPoints", 8).coerceIn(2, 20),
                isCompleted = false,
                isCurrent = i == 0,
                keyConcepts = s.optJSONArray("keyConcepts").toStringList(),
                topicKey = s.optString("topicKey", "all")
            )
        }
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return (0 until length())
            .map { optString(it).trim() }
            .filter { it.isNotEmpty() }
    }
}
