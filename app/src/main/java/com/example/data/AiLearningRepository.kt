package com.example.data

import com.example.model.AiAnalysisSummary
import com.example.model.ConfirmedGapReport
import com.example.model.DiagnosticEvaluationOutput
import com.example.model.GAP_RESOLUTION_THRESHOLD_PERCENT
import com.example.model.GapSeverity
import com.example.model.GapStatus
import com.example.model.LearningGapItem
import com.example.model.LearningPathStep
import com.example.model.PracticeDifficulty
import com.example.model.ProgressivePracticeQuestion
import com.example.model.QuizResultAttempt
import com.example.model.ReassessmentOutcome
import com.example.model.ResourceType
import com.example.model.RootCauseHypothesis
import com.example.model.RuledOutHypothesis
import com.example.model.SkillMetric
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Single AI boundary for SkillBridge AI.
 *
 * Firebase setup was declined for this build, so this repository is backed by
 * [PlaceholderAiLearningRepository], which returns clearly labeled sample responses.
 * When Firebase AI Logic is enabled later, drop in a Gemini-backed implementation
 * of this interface without changing UI or ViewModel contracts.
 */
interface AiLearningRepository {
    val isLiveAiEnabled: Boolean

    suspend fun analyzeLearningGaps(
        skills: List<SkillMetric>,
        currentSummary: AiAnalysisSummary
    ): Pair<AiAnalysisSummary, List<LearningGapItem>>

    suspend fun regenerateLearningPath(
        skills: List<SkillMetric>,
        gaps: List<LearningGapItem>,
        currentPath: List<LearningPathStep>
    ): List<LearningPathStep>

    suspend fun analyzeIncorrectAnswers(
        incorrectAttempts: List<QuizResultAttempt>
    ): List<RootCauseHypothesis>

    suspend fun evaluateDiagnosticChecks(
        hypotheses: List<RootCauseHypothesis>,
        diagnosticAnswers: Map<String, Int>,
        skills: List<SkillMetric>
    ): DiagnosticEvaluationOutput

    suspend fun generatePersonalizedPlanForConfirmedGaps(
        confirmedGaps: List<ConfirmedGapReport>,
        skills: List<SkillMetric>
    ): List<LearningPathStep>

    suspend fun generateProgressivePracticeForGap(
        gap: ConfirmedGapReport,
        skills: List<SkillMetric>
    ): List<ProgressivePracticeQuestion>

    suspend fun evaluateReassessment(
        gap: ConfirmedGapReport,
        answers: Map<String, Int>
    ): ReassessmentOutcome
}

class PlaceholderAiLearningRepository : AiLearningRepository {

    override val isLiveAiEnabled: Boolean = false

    override suspend fun analyzeLearningGaps(
        skills: List<SkillMetric>,
        currentSummary: AiAnalysisSummary
    ): Pair<AiAnalysisSummary, List<LearningGapItem>> {
        delay(850L)

        val sortedWeak = skills.sortedBy { it.masteryPercent }.take(3)
        val weakestNames = sortedWeak.joinToString(", ") { it.name.substringBefore(" ") }
        val avgWeak = if (sortedWeak.isNotEmpty()) sortedWeak.map { it.masteryPercent }.average().toInt() else 55

        val updatedSummary = AiAnalysisSummary(
            headline = "Sample Diagnostic: Prioritize $weakestNames for fastest lift",
            summary = "Based on your live prototype skill scores (lowest 3 averaging $avgWeak%), closing your top concept gaps could raise overall mastery by an estimated +9–14% over the next two weeks.",
            focusStrategy = "Use 20-minute adaptive drills on your weakest topic first, then reinforce with a short cross-topic quiz to lock in retention.",
            lastUpdatedLabel = "Sample preview updated just now",
            isSamplePlaceholder = true
        )

        val refreshedGaps = sortedWeak.mapIndexed { index, skill ->
            val gapDelta = (skill.targetPercent - skill.masteryPercent).coerceAtLeast(6)
            val severity = when {
                skill.masteryPercent < 55 -> GapSeverity.HIGH
                skill.masteryPercent < 70 -> GapSeverity.MEDIUM
                else -> GapSeverity.LOW
            }
            LearningGapItem(
                id = "gap_refreshed_${skill.id}",
                skillName = skill.name,
                domain = skill.domain,
                severity = severity,
                confidencePercent = (95 - index * 4).coerceAtLeast(78),
                estimatedGainPercent = (gapDelta / 3).coerceIn(5, 16),
                rootCause = "Recent score trend (${skill.masteryPercent}%) sits ${gapDelta}% below your ${skill.targetPercent}% mastery target.",
                recommendation = skill.focusHint,
                prerequisiteChain = when (skill.topicKey) {
                    "dp" -> "Recursion → Subproblem Overlap → Memoization → Tabulation"
                    "os" -> "Threads → Critical Section → Semaphores → Deadlock Safety"
                    "ml" -> "Linear Algebra → Chain Rule → Backprop → Regularization"
                    "cn" -> "TCP Framing → Sliding Window → AIMD → Recovery"
                    else -> "Foundations → Pattern Recognition → Timed Practice"
                },
                topicKey = skill.topicKey
            )
        }

        return updatedSummary to refreshedGaps
    }

    override suspend fun regenerateLearningPath(
        skills: List<SkillMetric>,
        gaps: List<LearningGapItem>,
        currentPath: List<LearningPathStep>
    ): List<LearningPathStep> {
        delay(800L)

        val completedIds = currentPath.filter { it.isCompleted }.map { it.id }.toSet()
        val topSkill = skills.minByOrNull { it.masteryPercent } ?: skills.first()
        val secondSkill = skills.sortedBy { it.masteryPercent }.getOrNull(1) ?: topSkill

        val refreshed = listOf(
            LearningPathStep(
                id = "lp_ai_1",
                stepNumber = 1,
                title = "Core Pattern Reset: ${topSkill.name}",
                domain = topSkill.domain,
                description = "Sample adaptive warm-up focused on removing your biggest accuracy drop (${topSkill.masteryPercent}%).",
                durationMinutes = 20,
                resourceType = ResourceType.CONCEPT_LAB,
                masteryBoostPoints = 7,
                isCompleted = completedIds.contains("lp_ai_1") || completedIds.contains("lp_1"),
                isCurrent = false,
                keyConcepts = listOf("Diagnostic check", "Visual intuition", "Worked example"),
                topicKey = topSkill.topicKey
            ),
            LearningPathStep(
                id = "lp_ai_2",
                stepNumber = 2,
                title = "Guided Practice Drill: ${topSkill.domain}",
                domain = topSkill.domain,
                description = topSkill.focusHint,
                durationMinutes = 30,
                resourceType = ResourceType.ADAPTIVE_DRILL,
                masteryBoostPoints = 9,
                isCompleted = completedIds.contains("lp_ai_2"),
                isCurrent = false,
                keyConcepts = listOf("Stepwise hints", "Error tagging", "Speed calibration"),
                topicKey = topSkill.topicKey
            ),
            LearningPathStep(
                id = "lp_ai_3",
                stepNumber = 3,
                title = "Bridge Gap: ${secondSkill.name}",
                domain = secondSkill.domain,
                description = secondSkill.focusHint,
                durationMinutes = 25,
                resourceType = ResourceType.VIDEO_BRIEF,
                masteryBoostPoints = 8,
                isCompleted = completedIds.contains("lp_ai_3"),
                isCurrent = false,
                keyConcepts = listOf("Mental model", "Edge cases", "Comparison sheet"),
                topicKey = secondSkill.topicKey
            ),
            LearningPathStep(
                id = "lp_ai_4",
                stepNumber = 4,
                title = "Cross-Topic Mastery Checkpoint",
                domain = "Mixed CS",
                description = "Verify retention across ${topSkill.domain} and ${secondSkill.domain} with a timed adaptive quiz.",
                durationMinutes = 20,
                resourceType = ResourceType.MOCK_TEST,
                masteryBoostPoints = 10,
                isCompleted = completedIds.contains("lp_ai_4"),
                isCurrent = false,
                keyConcepts = listOf("Timed recall", "Confidence grading", "Gap verification"),
                topicKey = "all"
            )
        )

        var markedCurrent = false
        return refreshed.map { step ->
            if (!step.isCompleted && !markedCurrent) {
                markedCurrent = true
                step.copy(isCurrent = true)
            } else {
                step.copy(isCurrent = false)
            }
        }
    }

    override suspend fun analyzeIncorrectAnswers(
        incorrectAttempts: List<QuizResultAttempt>
    ): List<RootCauseHypothesis> {
        delay(650L)
        if (incorrectAttempts.isEmpty()) {
            throw IllegalArgumentException("No incorrect or skipped quiz answers found to diagnose. Take a quiz and miss or skip at least one question first.")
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
        delay(600L)
        if (hypotheses.isEmpty()) {
            throw IllegalArgumentException("No diagnostic hypotheses are available to evaluate.")
        }

        val confirmed = mutableListOf<ConfirmedGapReport>()
        val ruledOut = mutableListOf<RuledOutHypothesis>()

        hypotheses.forEach { hypothesis ->
            val diag = hypothesis.diagnosticQuestion
            val selected = diagnosticAnswers[diag.id]
            val passed = selected != null && selected == diag.correctIndex

            if (passed) {
                ruledOut += RuledOutHypothesis(
                    id = "ruled_${hypothesis.questionId}",
                    prerequisiteSkill = diag.prerequisiteSkill,
                    originalSubTopic = hypothesis.subTopic,
                    verdictNote = "You answered the verification check correctly, so ${diag.prerequisiteSkill} is likely NOT a missing prerequisite. The original miss on ${hypothesis.subTopic} looks more like an application slip or misread constraint."
                )
            } else {
                val matchedSkill = skills.firstOrNull { it.topicKey == hypothesis.topicKey }
                val masteryBefore = matchedSkill?.masteryPercent ?: 54
                confirmed += RootCauseSampleBuilder.buildConfirmedGap(
                    hypothesis = hypothesis,
                    masteryBefore = masteryBefore
                )
            }
        }

        // Deduplicate confirmed gaps by missing skill name (keeping first evidence)
        val uniqueConfirmed = confirmed.distinctBy { it.missingSkillName.lowercase() }

        val generatedPathSteps = uniqueConfirmed.mapIndexed { idx, gap ->
            LearningPathStep(
                id = "lp_root_${gap.id}",
                stepNumber = idx + 1,
                title = "Repair Gap: ${gap.missingSkillName}",
                domain = gap.domain,
                description = gap.whyStudentStruggled,
                durationMinutes = gap.recommendedResources.sumOf { it.durationMinutes }.coerceAtLeast(15),
                resourceType = if (idx % 2 == 0) ResourceType.CONCEPT_LAB else ResourceType.ADAPTIVE_DRILL,
                masteryBoostPoints = 8,
                isCompleted = false,
                isCurrent = idx == 0,
                keyConcepts = listOf(gap.missingSkillName, "Progressive Practice", "Reassessment"),
                topicKey = gap.topicKey
            )
        } + if (uniqueConfirmed.isNotEmpty()) {
            listOf(
                LearningPathStep(
                    id = "lp_root_reassess_all",
                    stepNumber = uniqueConfirmed.size + 1,
                    title = "Mastery Reassessment Checkpoint",
                    domain = "Mixed CS",
                    description = "Complete all 3 progressive checks for each confirmed gap to verify retention and update dashboard mastery.",
                    durationMinutes = 15,
                    resourceType = ResourceType.MOCK_TEST,
                    masteryBoostPoints = 10,
                    isCompleted = false,
                    isCurrent = false,
                    keyConcepts = listOf("Foundation", "Application", "Mastery Check"),
                    topicKey = uniqueConfirmed.first().topicKey
                )
            )
        } else {
            emptyList()
        }

        val headline = when {
            uniqueConfirmed.isEmpty() ->
                "No missing prerequisites confirmed across ${ruledOut.size} check(s)"
            ruledOut.isEmpty() ->
                "${uniqueConfirmed.size} prerequisite gap(s) confirmed for targeted repair"
            else ->
                "${uniqueConfirmed.size} gap(s) confirmed • ${ruledOut.size} ruled out as slips"
        }

        val body = when {
            uniqueConfirmed.isEmpty() ->
                "Great sign: every prerequisite check passed. Focus on careful reading, pacing, and harder exam applications rather than re-studying basics."
            else ->
                "We verified each mistake before assigning remedial study. Work through the 3 progressive practice questions inside each confirmed gap below to reassess mastery."
        }

        return DiagnosticEvaluationOutput(
            confirmedGaps = uniqueConfirmed,
            ruledOutHypotheses = ruledOut,
            generatedPathSteps = generatedPathSteps,
            summaryHeadline = headline,
            summaryBody = body
        )
    }

    override suspend fun generatePersonalizedPlanForConfirmedGaps(
        confirmedGaps: List<ConfirmedGapReport>,
        skills: List<SkillMetric>
    ): List<LearningPathStep> {
        delay(500L)
        if (confirmedGaps.isEmpty()) {
            throw IllegalArgumentException("No confirmed learning gaps are available to generate a plan.")
        }
        val targetGaps = confirmedGaps.take(3)
        val gapSteps = targetGaps.mapIndexed { idx, gap ->
            val currentMastery = skills.firstOrNull { it.topicKey == gap.topicKey }?.masteryPercent
                ?: gap.masteryBeforePercent
            LearningPathStep(
                id = "lp_gap_plan_${gap.id}",
                stepNumber = idx + 1,
                title = "Close Gap: ${gap.missingSkillName}",
                domain = gap.domain,
                description = "Target ${gap.missingSkillName} (currently $currentMastery% mastery) with concept review and progressive practice.",
                durationMinutes = 20 + idx * 5,
                resourceType = if (idx == 0) ResourceType.CONCEPT_LAB else ResourceType.ADAPTIVE_DRILL,
                masteryBoostPoints = 8,
                isCompleted = false,
                isCurrent = idx == 0,
                keyConcepts = listOf(gap.missingSkillName, "Basic → Mastery", "Re-evaluation"),
                topicKey = gap.topicKey
            )
        }
        return gapSteps + LearningPathStep(
            id = "lp_gap_plan_checkpoint",
            stepNumber = gapSteps.size + 1,
            title = "3-Gap Resolution Checkpoint",
            domain = "Mixed CS",
            description = "Re-evaluate all targeted gaps and confirm 80%+ accuracy on progressive practice checks.",
            durationMinutes = 20,
            resourceType = ResourceType.MOCK_TEST,
            masteryBoostPoints = 10,
            isCompleted = false,
            isCurrent = false,
            keyConcepts = targetGaps.map { it.missingSkillName },
            topicKey = targetGaps.first().topicKey
        )
    }

    override suspend fun generateProgressivePracticeForGap(
        gap: ConfirmedGapReport,
        skills: List<SkillMetric>
    ): List<ProgressivePracticeQuestion> {
        delay(450L)
        return listOf(
            ProgressivePracticeQuestion(
                id = "pp_${gap.id}_basic",
                difficulty = PracticeDifficulty.FOUNDATION,
                prompt = "Which statement best captures the core idea of ${gap.missingSkillName}?",
                hint = "Start with the fundamental invariant or guarantee behind ${gap.missingSkillName}.",
                options = listOf(
                    "It enforces the core invariant required by ${gap.domain}",
                    "It ignores preconditions and always runs in O(1)",
                    "It only applies to unsorted text strings",
                    "It removes the need for boundary checks"
                ),
                correctIndex = 0,
                explanation = "${gap.missingSkillName} provides the foundational guarantee needed to reason correctly about ${gap.domain} problems."
            ),
            ProgressivePracticeQuestion(
                id = "pp_${gap.id}_app",
                difficulty = PracticeDifficulty.APPLICATION,
                prompt = "When applying ${gap.missingSkillName} in a problem, what should you verify first?",
                hint = "Think about edge conditions and state updates before trusting the result.",
                options = listOf(
                    "Ignore base cases until runtime fails",
                    "Verify the precondition and transition invariant step-by-step",
                    "Always pick the greedy shortcut without proof",
                    "Replace structured state with random sampling"
                ),
                correctIndex = 1,
                explanation = "Checking preconditions and transition invariants prevents the classic mistake behind ${gap.missingSkillName}."
            ),
            ProgressivePracticeQuestion(
                id = "pp_${gap.id}_mastery",
                difficulty = PracticeDifficulty.MASTERY,
                prompt = "A teammate solves a tricky ${gap.domain} case by skipping the ${gap.missingSkillName} check. What is the likeliest consequence?",
                hint = "Consider how violations compound on boundary or concurrent inputs.",
                options = listOf(
                    "Performance always improves with zero risk",
                    "Memory usage drops to zero automatically",
                    "Subtle correctness failures occur on edge cases or competing states",
                    "The problem reduces to constant-time lookup"
                ),
                correctIndex = 2,
                explanation = "Skipping ${gap.missingSkillName} typically passes simple examples but breaks on edge cases and stress conditions."
            )
        )
    }

    override suspend fun evaluateReassessment(
        gap: ConfirmedGapReport,
        answers: Map<String, Int>
    ): ReassessmentOutcome {
        delay(450L)
        if (gap.progressiveQuestions.isEmpty()) {
            throw IllegalArgumentException("No progressive practice questions are attached to this learning gap.")
        }
        val correct = gap.progressiveQuestions.count { q -> answers[q.id] == q.correctIndex }
        val total = gap.progressiveQuestions.size
        val scorePercent = ((correct.toFloat() / total) * 100f).roundToInt()
        val isResolved = scorePercent >= GAP_RESOLUTION_THRESHOLD_PERCENT
        val recommendedStatus = when {
            isResolved -> GapStatus.RESOLVED
            correct > 0 -> GapStatus.IN_PROGRESS
            else -> GapStatus.ACTIVE
        }

        val masteryDelta = when {
            isResolved && correct == total -> 11
            isResolved -> 8
            correct > 0 -> 4
            else -> 0
        }
        val newMastery = (gap.masteryBeforePercent + masteryDelta).coerceIn(20, 99)

        val feedback = when {
            isResolved -> "Mastery verified ($correct/$total, $scorePercent%)! ${gap.missingSkillName} is now resolved (+${masteryDelta}% mastery)."
            correct > 0 -> "Good progress ($correct/$total, $scorePercent%). Reach $GAP_RESOLUTION_THRESHOLD_PERCENT%+ to mark ${gap.missingSkillName} resolved (+${masteryDelta}% mastery)."
            else -> "Keep building ($correct/$total). Review the concept explanations below and retry a fresh practice set."
        }
        val nextFocus = when {
            isResolved -> "Maintain retention with a mixed cross-topic quiz later this week."
            else -> "Re-read the missed explanation(s) for ${gap.missingSkillName} and generate a new 3-question progressive set to re-evaluate."
        }

        return ReassessmentOutcome(
            gapId = gap.id,
            correctCount = correct,
            totalCount = total,
            scorePercent = scorePercent,
            masteryDelta = masteryDelta,
            newMasteryPercent = newMastery,
            feedbackMessage = feedback,
            isResolved = isResolved,
            recommendedStatus = recommendedStatus,
            nextFocusAdvice = nextFocus
        )
    }
}
