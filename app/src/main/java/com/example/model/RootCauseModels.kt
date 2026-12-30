package com.example.model

enum class MistakeCategory(val label: String) {
    CONCEPT_GAP("Suspected Prerequisite Gap"),
    APPLICATION_ERROR("Application Error"),
    CARELESS_SLIP("Possible Careless Slip"),
    MISREAD_PROMPT("Boundary / Condition Oversight")
}

enum class DiagnosticEngineStage {
    IDLE,
    ANALYZING_MISTAKES,
    VERIFICATION_QUIZ,
    EVALUATING_DIAGNOSTIC,
    CONFIRMED_GAPS_REPORT,
    ERROR
}

const val GAP_RESOLUTION_THRESHOLD_PERCENT = 80

enum class GapStatus(val label: String) {
    ACTIVE("Active Gap"),
    IN_PROGRESS("In Progress"),
    RESOLVED("Resolved")
}

enum class PracticeDifficulty(val label: String, val level: Int) {
    FOUNDATION("Level 1 • Basic", 1),
    APPLICATION("Level 2 • Application", 2),
    MASTERY("Level 3 • Mastery Check", 3)
}

data class DiagnosticCheckQuestion(
    val id: String,
    val prerequisiteSkill: String,
    val domain: String,
    val topicKey: String,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class RootCauseHypothesis(
    val id: String,
    val questionId: String,
    val questionPrompt: String,
    val subjectTitle: String,
    val subTopic: String,
    val topicKey: String,
    val studentChosenAnswer: String,
    val correctAnswer: String,
    val underlyingConcept: String,
    val suspectedPrerequisites: List<String>,
    val likelyReasonCategory: MistakeCategory,
    val whyPossiblyWrong: String,
    val diagnosticQuestion: DiagnosticCheckQuestion
)

data class RecommendedResource(
    val title: String,
    val type: String,
    val durationMinutes: Int,
    val focusNote: String
)

data class ProgressivePracticeQuestion(
    val id: String,
    val difficulty: PracticeDifficulty,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val hint: String = ""
)

data class ConfirmedGapReport(
    val id: String,
    val missingSkillName: String,
    val domain: String,
    val topicKey: String,
    val conceptExplanation: String,
    val whyStudentStruggled: String,
    val evidenceSummary: String,
    val recommendedResources: List<RecommendedResource>,
    val progressiveQuestions: List<ProgressivePracticeQuestion>,
    val practiceAnswers: Map<String, Int> = emptyMap(),
    val isReassessed: Boolean = false,
    val reassessmentCorrectCount: Int = 0,
    val reassessmentScorePercent: Int? = null,
    val masteryBeforePercent: Int = 50,
    val masteryAfterPercent: Int? = null,
    val status: GapStatus = GapStatus.ACTIVE,
    val isResolved: Boolean = false,
    val practiceAttemptsCount: Int = 0,
    val lastFeedbackMessage: String? = null,
    val nextFocusAdvice: String? = null,
    val lastSubmittedPracticeSignature: String? = null
)

data class RuledOutHypothesis(
    val id: String,
    val prerequisiteSkill: String,
    val originalSubTopic: String,
    val verdictNote: String
)

data class DiagnosticEvaluationOutput(
    val confirmedGaps: List<ConfirmedGapReport>,
    val ruledOutHypotheses: List<RuledOutHypothesis>,
    val generatedPathSteps: List<LearningPathStep>,
    val summaryHeadline: String,
    val summaryBody: String
)

data class ReassessmentOutcome(
    val gapId: String,
    val correctCount: Int,
    val totalCount: Int,
    val scorePercent: Int,
    val masteryDelta: Int,
    val newMasteryPercent: Int,
    val feedbackMessage: String,
    val isResolved: Boolean = scorePercent >= GAP_RESOLUTION_THRESHOLD_PERCENT,
    val recommendedStatus: GapStatus = when {
        scorePercent >= GAP_RESOLUTION_THRESHOLD_PERCENT -> GapStatus.RESOLVED
        correctCount > 0 -> GapStatus.IN_PROGRESS
        else -> GapStatus.ACTIVE
    },
    val nextFocusAdvice: String = ""
)

data class RootCauseEngineState(
    val stage: DiagnosticEngineStage = DiagnosticEngineStage.IDLE,
    val loadingMessage: String = "",
    val errorMessage: String? = null,
    val sourceLabel: String = "No recent quiz mistakes analyzed yet",
    val hypotheses: List<RootCauseHypothesis> = emptyList(),
    val diagnosticAnswers: Map<String, Int> = emptyMap(),
    val confirmedGaps: List<ConfirmedGapReport> = emptyList(),
    val ruledOutHypotheses: List<RuledOutHypothesis> = emptyList(),
    val summaryHeadline: String = "",
    val summaryBody: String = "",
    val generatedPathSteps: List<LearningPathStep> = emptyList(),
    val isReassessingGapId: String? = null,
    val lastReassessmentFeedback: String? = null,
    val isPathSynced: Boolean = false,
    val expandedGapId: String? = null,
    val isSamplePlaceholder: Boolean = true,
    val cloudSaveStatus: String? = null,
    val lastFailedStage: DiagnosticEngineStage? = null
)
