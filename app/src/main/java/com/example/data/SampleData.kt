package com.example.data

import com.example.model.AiAnalysisSummary
import com.example.model.DomainComparison
import com.example.model.GapSeverity
import com.example.model.LearningGapItem
import com.example.model.LearningPathStep
import com.example.model.QuizScoreCardData
import com.example.model.ResourceType
import com.example.model.SkillMetric
import com.example.model.SkillTier
import com.example.model.StudentProfile
import com.example.model.WeeklyProgressPoint

object SampleData {

    val initialProfile = StudentProfile(
        name = "Aarav Sharma",
        firstName = "Aarav",
        program = "B.Tech Computer Science",
        semester = "Semester 6",
        levelLabel = "Mastery Tier 4",
        streakDays = 14,
        bestStreakDays = 21,
        overallMasteryPercent = 78.4f,
        weeklyMasteryDelta = 6.2f,
        avgQuizScore = 84.2f,
        totalQuizzesTaken = 12,
        studyHoursThisWeek = 11.5f,
        xpPoints = 4280
    )

    val initialQuizScores = listOf(
        QuizScoreCardData(
            id = "q_dsa",
            subject = "Data Structures",
            shortCode = "DSA",
            scorePercent = 92,
            questionsCorrect = 23,
            totalQuestions = 25,
            deltaPercent = 7,
            dateLabel = "2 days ago",
            statusLabel = "Mastered",
            topicKey = "dsa"
        ),
        QuizScoreCardData(
            id = "q_ml",
            subject = "Machine Learning",
            shortCode = "ML",
            scorePercent = 71,
            questionsCorrect = 14,
            totalQuestions = 20,
            deltaPercent = 4,
            dateLabel = "4 days ago",
            statusLabel = "Improving",
            topicKey = "ml"
        ),
        QuizScoreCardData(
            id = "q_dbms",
            subject = "Database Systems",
            shortCode = "DBMS",
            scorePercent = 88,
            questionsCorrect = 22,
            totalQuestions = 25,
            deltaPercent = 5,
            dateLabel = "6 days ago",
            statusLabel = "Strong",
            topicKey = "dbms"
        ),
        QuizScoreCardData(
            id = "q_os",
            subject = "Operating Systems",
            shortCode = "OS",
            scorePercent = 64,
            questionsCorrect = 16,
            totalQuestions = 25,
            deltaPercent = -3,
            dateLabel = "1 week ago",
            statusLabel = "Needs Focus",
            topicKey = "os"
        ),
        QuizScoreCardData(
            id = "q_cn",
            subject = "Computer Networks",
            shortCode = "CN",
            scorePercent = 85,
            questionsCorrect = 17,
            totalQuestions = 20,
            deltaPercent = 6,
            dateLabel = "1 week ago",
            statusLabel = "Strong",
            topicKey = "cn"
        ),
        QuizScoreCardData(
            id = "q_dp",
            subject = "Dynamic Programming",
            shortCode = "DP",
            scorePercent = 52,
            questionsCorrect = 10,
            totalQuestions = 19,
            deltaPercent = 2,
            dateLabel = "2 weeks ago",
            statusLabel = "Gap Alert",
            topicKey = "dp"
        )
    )

    val semesterProgress = listOf(
        WeeklyProgressPoint("W1", 58f, 62f, 6.0f, "Baseline diagnostic complete"),
        WeeklyProgressPoint("W2", 62f, 68f, 7.5f, "Arrays & Hashmaps mastered"),
        WeeklyProgressPoint("W3", 65f, 72f, 8.2f, "SQL Joins & Indexing drill"),
        WeeklyProgressPoint("W4", 68f, 75f, 9.0f, "Mid-module checkpoint passed"),
        WeeklyProgressPoint("W5", 71f, 78f, 10.4f, "Graph BFS/DFS streak unlocked"),
        WeeklyProgressPoint("W6", 73f, 80f, 9.8f, "Identified OS deadlock gap"),
        WeeklyProgressPoint("W7", 75.5f, 82f, 10.9f, "ML evaluation metrics boosted"),
        WeeklyProgressPoint("W8", 78.4f, 84.2f, 11.5f, "Highest weekly velocity yet")
    )

    val initialSkills = listOf(
        SkillMetric(
            id = "s_trees",
            name = "Trees & Graph Traversal",
            domain = "CS Core",
            masteryPercent = 94,
            targetPercent = 85,
            tier = SkillTier.STRONG,
            quizzesCount = 5,
            lastPracticed = "Yesterday",
            topicKey = "dsa",
            focusHint = "Ready for advanced shortest-path optimizations."
        ),
        SkillMetric(
            id = "s_sql",
            name = "SQL & Normalization",
            domain = "Databases",
            masteryPercent = 91,
            targetPercent = 85,
            tier = SkillTier.STRONG,
            quizzesCount = 4,
            lastPracticed = "3 days ago",
            topicKey = "dbms",
            focusHint = "Strong command of 3NF/BCNF and complex joins."
        ),
        SkillMetric(
            id = "s_api",
            name = "REST API & System Basics",
            domain = "Software Eng",
            masteryPercent = 89,
            targetPercent = 80,
            tier = SkillTier.STRONG,
            quizzesCount = 3,
            lastPracticed = "5 days ago",
            topicKey = "cn",
            focusHint = "Consistent accuracy across stateless HTTP patterns."
        ),
        SkillMetric(
            id = "s_numpy",
            name = "Python Data Pipelines",
            domain = "AI & Data",
            masteryPercent = 87,
            targetPercent = 80,
            tier = SkillTier.STRONG,
            quizzesCount = 4,
            lastPracticed = "4 days ago",
            topicKey = "ml",
            focusHint = "Clean vectorization and preprocessing fluency."
        ),
        SkillMetric(
            id = "s_indexing",
            name = "Query Optimization & B+ Trees",
            domain = "Databases",
            masteryPercent = 76,
            targetPercent = 85,
            tier = SkillTier.DEVELOPING,
            quizzesCount = 3,
            lastPracticed = "1 week ago",
            topicKey = "dbms",
            focusHint = "Practice composite index selectivity tradeoffs."
        ),
        SkillMetric(
            id = "s_prob",
            name = "Probability & Bayes Theorem",
            domain = "AI & Data",
            masteryPercent = 74,
            targetPercent = 85,
            tier = SkillTier.DEVELOPING,
            quizzesCount = 2,
            lastPracticed = "6 days ago",
            topicKey = "ml",
            focusHint = "Review conditional independence assumptions."
        ),
        SkillMetric(
            id = "s_tcp",
            name = "TCP Congestion Control",
            domain = "Systems",
            masteryPercent = 61,
            targetPercent = 80,
            tier = SkillTier.WEAK,
            quizzesCount = 2,
            lastPracticed = "8 days ago",
            topicKey = "cn",
            focusHint = "Revisit slow start vs. congestion avoidance thresholds."
        ),
        SkillMetric(
            id = "s_backprop",
            name = "Backpropagation & Gradients",
            domain = "AI & Data",
            masteryPercent = 58,
            targetPercent = 80,
            tier = SkillTier.WEAK,
            quizzesCount = 2,
            lastPracticed = "4 days ago",
            topicKey = "ml",
            focusHint = "Trace chain-rule derivatives step-by-step on small nets."
        ),
        SkillMetric(
            id = "s_sync",
            name = "Process Synchronization",
            domain = "Systems",
            masteryPercent = 52,
            targetPercent = 80,
            tier = SkillTier.WEAK,
            quizzesCount = 3,
            lastPracticed = "1 week ago",
            topicKey = "os",
            focusHint = "Compare mutexes, semaphores, and deadlock prevention."
        ),
        SkillMetric(
            id = "s_dp",
            name = "Dynamic Programming",
            domain = "CS Core",
            masteryPercent = 46,
            targetPercent = 85,
            tier = SkillTier.WEAK,
            quizzesCount = 3,
            lastPracticed = "2 weeks ago",
            topicKey = "dp",
            focusHint = "Focus on defining state transitions before coding."
        )
    )

    val initialDomainComparisons = listOf(
        DomainComparison("DSA", "Data Structures", 82f, 90f),
        DomainComparison("DB", "Databases", 88f, 88f),
        DomainComparison("AI/ML", "Machine Learning", 71f, 85f),
        DomainComparison("OS", "Operating Systems", 58f, 80f),
        DomainComparison("CN", "Computer Networks", 79f, 82f),
        DomainComparison("DP", "Dynamic Prog.", 46f, 85f)
    )

    val initialAiSummary = AiAnalysisSummary(
        headline = "High CS fundamentals, targeted bottleneck in state & concurrency reasoning",
        summary = "Your recent quiz accuracy shows strong mastery in structural concepts (Trees, SQL, APIs), while 3 high-impact gaps in Dynamic Programming, Process Synchronization, and Backpropagation account for 68% of missed questions.",
        focusStrategy = "Allocate 45 min/day for the next 5 days: pair visual recursion-tree drills with short adaptive quizzes before advancing to mock interviews.",
        lastUpdatedLabel = "Initial sample snapshot",
        isSamplePlaceholder = true
    )

    val initialGaps = listOf(
        LearningGapItem(
            id = "g_dp",
            skillName = "Dynamic Programming State Design",
            domain = "CS Core",
            severity = GapSeverity.HIGH,
            confidencePercent = 94,
            estimatedGainPercent = 14,
            rootCause = "Recurring confusion converting top-down recursive subproblems into bottom-up DP tables.",
            recommendation = "Complete 3 visual memoization walkthroughs (Knapsack, Coin Change, LIS) and take the DP Adaptive Quiz.",
            prerequisiteChain = "Recursion → Overlapping Subproblems → Memoization → Tabulation",
            topicKey = "dp"
        ),
        LearningGapItem(
            id = "g_os",
            skillName = "Process Synchronization & Deadlocks",
            domain = "Operating Systems",
            severity = GapSeverity.HIGH,
            confidencePercent = 89,
            estimatedGainPercent = 11,
            rootCause = "Missed 6 of 9 scenario questions distinguishing counting semaphores from binary mutexes.",
            recommendation = "Review Producer-Consumer & Banker's Algorithm trace cards before practicing concurrency drills.",
            prerequisiteChain = "Threads → Critical Section → Mutex/Semaphore → Deadlock Avoidance",
            topicKey = "os"
        ),
        LearningGapItem(
            id = "g_ml",
            skillName = "Backpropagation & Vanishing Gradients",
            domain = "Machine Learning",
            severity = GapSeverity.MEDIUM,
            confidencePercent = 86,
            estimatedGainPercent = 9,
            rootCause = "Strong conceptual recall of loss functions, but calculation slips on layered chain-rule updates.",
            recommendation = "Run the 15-minute matrix calculus refresher and compare ReLU vs. Sigmoid gradient flow.",
            prerequisiteChain = "Partial Derivatives → Chain Rule → Activation Gradients → Optimizers",
            topicKey = "ml"
        ),
        LearningGapItem(
            id = "g_cn",
            skillName = "TCP Congestion Control Windows",
            domain = "Computer Networks",
            severity = GapSeverity.LOW,
            confidencePercent = 81,
            estimatedGainPercent = 5,
            rootCause = "Minor mix-up between fast retransmit and timeout recovery behavior in TCP Reno.",
            recommendation = "Trace a single cwnd timeline chart with one triple-duplicate ACK event.",
            prerequisiteChain = "Flow Control → RTT Estimation → AIMD → TCP Reno States",
            topicKey = "cn"
        )
    )

    val initialLearningPath = listOf(
        LearningPathStep(
            id = "lp_1",
            stepNumber = 1,
            title = "Recursion to Memoization Bridge",
            domain = "Dynamic Programming",
            description = "Map overlapping subproblem trees for Fibonacci, Climbing Stairs, and House Robber.",
            durationMinutes = 25,
            resourceType = ResourceType.CONCEPT_LAB,
            masteryBoostPoints = 6,
            isCompleted = true,
            isCurrent = false,
            keyConcepts = listOf("Base cases", "State variables", "Top-down cache"),
            topicKey = "dp"
        ),
        LearningPathStep(
            id = "lp_2",
            stepNumber = 2,
            title = "Bottom-Up DP Table Transitions",
            domain = "Dynamic Programming",
            description = "Practice filling 1D & 2D DP tables systematically for 0/1 Knapsack and Edit Distance.",
            durationMinutes = 35,
            resourceType = ResourceType.ADAPTIVE_DRILL,
            masteryBoostPoints = 9,
            isCompleted = false,
            isCurrent = true,
            keyConcepts = listOf("Transition recurrence", "Space optimization", "Boundary init"),
            topicKey = "dp"
        ),
        LearningPathStep(
            id = "lp_3",
            stepNumber = 3,
            title = "Semaphores & Critical Sections",
            domain = "Operating Systems",
            description = "Interactive trace of race conditions, wait/signal semantics, and Dining Philosophers.",
            durationMinutes = 30,
            resourceType = ResourceType.VIDEO_BRIEF,
            masteryBoostPoints = 8,
            isCompleted = false,
            isCurrent = false,
            keyConcepts = listOf("Mutual exclusion", "Progress", "Bounded waiting"),
            topicKey = "os"
        ),
        LearningPathStep(
            id = "lp_4",
            stepNumber = 4,
            title = "Deadlock Detection Mini-Check",
            domain = "Operating Systems",
            description = "Apply Banker's Algorithm safety checks and resource allocation graphs under time pressure.",
            durationMinutes = 20,
            resourceType = ResourceType.MOCK_TEST,
            masteryBoostPoints = 7,
            isCompleted = false,
            isCurrent = false,
            keyConcepts = listOf("Coffman conditions", "Safe sequence", "Recovery"),
            topicKey = "os"
        ),
        LearningPathStep(
            id = "lp_5",
            stepNumber = 5,
            title = "Chain Rule in Neural Networks",
            domain = "Machine Learning",
            description = "Step through forward and backward passes on a 2-layer perceptron with ReLU activation.",
            durationMinutes = 40,
            resourceType = ResourceType.MINI_PROJECT,
            masteryBoostPoints = 10,
            isCompleted = false,
            isCurrent = false,
            keyConcepts = listOf("Gradient flow", "Vanishing gradients", "Learning rate"),
            topicKey = "ml"
        )
    )

    val quizTopicFilters = QuizQuestionBank.subjects.map { it.topicKey to it.title }

    val questionBank = QuizQuestionBank.allQuestions
}
