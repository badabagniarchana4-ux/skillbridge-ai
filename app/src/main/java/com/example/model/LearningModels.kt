package com.example.model

enum class NavDestination(val route: String, val label: String) {
    LANDING("landing", "Landing Home"),
    DASHBOARD("dashboard", "Dashboard"),
    QUIZ("quiz", "Adaptive Quiz"),
    GAP_ANALYSIS("gap_analysis", "AI Gap Analysis"),
    LEARNING_PATH("learning_path", "Learning Path"),
    SKILLS("skills", "Skills Matrix")
}

enum class SkillTier {
    STRONG,
    DEVELOPING,
    WEAK
}

enum class GapSeverity(val label: String) {
    HIGH("High Priority"),
    MEDIUM("Moderate"),
    LOW("Refinement")
}

enum class ChartTimeframe(val label: String) {
    FOUR_WEEKS("4W"),
    EIGHT_WEEKS("8W"),
    SEMESTER("Sem")
}

enum class ResourceType(val label: String) {
    CONCEPT_LAB("Interactive Lab"),
    VIDEO_BRIEF("Concept Brief"),
    ADAPTIVE_DRILL("Adaptive Drill"),
    MINI_PROJECT("Mini Project"),
    MOCK_TEST("Topic Quiz")
}

enum class QuizReviewFilter(val label: String) {
    ALL("All"),
    INCORRECT("Incorrect"),
    CORRECT("Correct"),
    UNANSWERED("Skipped")
}

data class QuizSubjectOption(
    val topicKey: String,
    val title: String,
    val shortCode: String,
    val description: String,
    val questionCount: Int,
    val estimatedMinutes: Int
)

data class StudentProfile(
    val name: String,
    val firstName: String,
    val program: String,
    val semester: String,
    val levelLabel: String,
    val streakDays: Int,
    val bestStreakDays: Int,
    val overallMasteryPercent: Float,
    val weeklyMasteryDelta: Float,
    val avgQuizScore: Float,
    val totalQuizzesTaken: Int,
    val studyHoursThisWeek: Float,
    val xpPoints: Int
)

data class QuizScoreCardData(
    val id: String,
    val subject: String,
    val shortCode: String,
    val scorePercent: Int,
    val questionsCorrect: Int,
    val totalQuestions: Int,
    val deltaPercent: Int,
    val dateLabel: String,
    val statusLabel: String,
    val topicKey: String
)

data class WeeklyProgressPoint(
    val label: String,
    val masteryPercent: Float,
    val quizAveragePercent: Float,
    val hoursStudied: Float,
    val milestoneNote: String
)

data class SkillMetric(
    val id: String,
    val name: String,
    val domain: String,
    val masteryPercent: Int,
    val targetPercent: Int,
    val tier: SkillTier,
    val quizzesCount: Int,
    val lastPracticed: String,
    val topicKey: String,
    val focusHint: String
)

data class DomainComparison(
    val domainShort: String,
    val domainFull: String,
    val currentPercent: Float,
    val targetPercent: Float
)

data class LearningGapItem(
    val id: String,
    val skillName: String,
    val domain: String,
    val severity: GapSeverity,
    val confidencePercent: Int,
    val estimatedGainPercent: Int,
    val rootCause: String,
    val recommendation: String,
    val prerequisiteChain: String,
    val topicKey: String
)

data class LearningPathStep(
    val id: String,
    val stepNumber: Int,
    val title: String,
    val domain: String,
    val description: String,
    val durationMinutes: Int,
    val resourceType: ResourceType,
    val masteryBoostPoints: Int,
    val isCompleted: Boolean,
    val isCurrent: Boolean,
    val keyConcepts: List<String>,
    val topicKey: String
)

data class QuizQuestion(
    val id: String,
    val topicKey: String,
    val topicLabel: String,
    val subTopic: String,
    val difficulty: String,
    val prerequisiteSkills: List<String>,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class QuizResultAttempt(
    val question: QuizQuestion,
    val selectedOptionIndex: Int?,
    val isCorrect: Boolean
)

data class QuizSessionState(
    val selectedTopicKey: String = "dsa",
    val selectedSubjectTitle: String = "Data Structures",
    val isStarted: Boolean = false,
    val isFinished: Boolean = false,
    val isRetryMissedMode: Boolean = false,
    val showSubmitConfirmDialog: Boolean = false,
    val questions: List<QuizQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val selectedAnswers: Map<String, Int> = emptyMap(),
    val startedAtMillis: Long = 0L,
    val elapsedSeconds: Int = 0,
    val correctCount: Int = 0,
    val incorrectCount: Int = 0,
    val unansweredCount: Int = 0,
    val scorePercent: Int = 0,
    val xpEarned: Int = 0,
    val reviewFilter: QuizReviewFilter = QuizReviewFilter.ALL,
    val attempts: List<QuizResultAttempt> = emptyList(),
    val prerequisiteGaps: List<Pair<String, Int>> = emptyList(),
    val topicBreakdown: List<Triple<String, Int, Int>> = emptyList()
)

data class AiAnalysisSummary(
    val headline: String,
    val summary: String,
    val focusStrategy: String,
    val lastUpdatedLabel: String,
    val isSamplePlaceholder: Boolean = true
)

sealed interface AiTaskState {
    data object Idle : AiTaskState
    data object Loading : AiTaskState
    data class Success(val message: String) : AiTaskState
    data class Error(val message: String) : AiTaskState
}
