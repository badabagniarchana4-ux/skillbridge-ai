package com.example.data

import com.example.model.ConfirmedGapReport
import com.example.model.DiagnosticCheckQuestion
import com.example.model.MistakeCategory
import com.example.model.PracticeDifficulty
import com.example.model.ProgressivePracticeQuestion
import com.example.model.QuizResultAttempt
import com.example.model.RecommendedResource
import com.example.model.RootCauseHypothesis

/**
 * Provides domain-accurate, clearly labeled sample placeholder content for the
 * Root Cause Learning Gap Detection Engine when Firebase AI Logic is not enabled.
 * All returned hypotheses, diagnostic questions, resources, and progressive practice
 * questions are keyed to the student's actual incorrect quiz answers and prerequisites.
 */
object RootCauseSampleBuilder {

    fun buildHypothesisForAttempt(attempt: QuizResultAttempt, index: Int): RootCauseHypothesis {
        val q = attempt.question
        val chosenText = attempt.selectedOptionIndex?.let { q.options.getOrNull(it) } ?: "Skipped (no answer selected)"
        val correctText = q.options.getOrNull(q.correctIndex).orEmpty()
        val primaryPrereq = q.prerequisiteSkills.firstOrNull() ?: q.subTopic

        val category = when {
            attempt.selectedOptionIndex == null -> MistakeCategory.CONCEPT_GAP
            q.difficulty.equals("Hard", ignoreCase = true) -> MistakeCategory.APPLICATION_ERROR
            index % 3 == 2 -> MistakeCategory.MISREAD_PROMPT
            else -> MistakeCategory.CONCEPT_GAP
        }

        val whyPossibly = when (category) {
            MistakeCategory.CONCEPT_GAP ->
                "The missed item relies heavily on $primaryPrereq. We'll run a quick prerequisite check before assuming a fundamental gap."
            MistakeCategory.APPLICATION_ERROR ->
                "You may know the core definition of ${q.subTopic}, but tripped while applying $primaryPrereq to a harder scenario."
            MistakeCategory.MISREAD_PROMPT ->
                "Choosing \"$chosenText\" often happens from overlooking a boundary constraint or negation rather than lacking $primaryPrereq."
            MistakeCategory.CARELESS_SLIP ->
                "This may be a quick slip. Let's confirm $primaryPrereq with one fast check."
        }

        return RootCauseHypothesis(
            id = "hyp_${q.id}",
            questionId = q.id,
            questionPrompt = q.prompt,
            subjectTitle = q.topicLabel,
            subTopic = q.subTopic,
            topicKey = q.topicKey,
            studentChosenAnswer = chosenText,
            correctAnswer = correctText,
            underlyingConcept = "${q.subTopic} (${q.topicLabel})",
            suspectedPrerequisites = q.prerequisiteSkills,
            likelyReasonCategory = category,
            whyPossiblyWrong = whyPossibly,
            diagnosticQuestion = buildDiagnosticCheck(q.id, primaryPrereq, q.topicLabel, q.topicKey, q.subTopic)
        )
    }

    private fun buildDiagnosticCheck(
        questionId: String,
        prereq: String,
        domain: String,
        topicKey: String,
        subTopic: String
    ): DiagnosticCheckQuestion {
        val key = prereq.lowercase()
        return when {
            "recursion" in key || "call stack" in key -> DiagnosticCheckQuestion(
                id = "diag_$questionId",
                prerequisiteSkill = prereq,
                domain = domain,
                topicKey = topicKey,
                prompt = "Quick check ($prereq): What is the essential requirement so a recursive function terminates instead of overflowing the stack?",
                options = listOf(
                    "A base case reached by shrinking subproblems",
                    "Using a global array instead of parameters",
                    "Declaring all variables as constants",
                    "Calling the function at least three times per step"
                ),
                correctIndex = 0,
                explanation = "Every recursive call must move toward a clear base case to unwind the call stack cleanly."
            )

            "recurrence" in key || "state" in key || "2d" in key || "1d" in key || "knapsack" in key -> DiagnosticCheckQuestion(
                id = "diag_$questionId",
                prerequisiteSkill = prereq,
                domain = domain,
                topicKey = topicKey,
                prompt = "Quick check ($prereq): When designing a DP state dp[i], what must dp[i] uniquely specify?",
                options = listOf(
                    "The exact answer to the subproblem defined by index/constraint i",
                    "Only the final output array length",
                    "The average of all input elements",
                    "A random seed for backtracking"
                ),
                correctIndex = 0,
                explanation = "A well-defined state lets you express larger answers cleanly in terms of smaller solved subproblems."
            )

            "chain rule" in key || "derivative" in key || "activation" in key -> DiagnosticCheckQuestion(
                id = "diag_$questionId",
                prerequisiteSkill = prereq,
                domain = domain,
                topicKey = topicKey,
                prompt = "Quick check ($prereq): If z = f(y) and y = g(x), what is dz/dx by the chain rule?",
                options = listOf("f'(y) + g'(x)", "f'(y) × g'(x)", "f(y) / g(x)", "g'(y) - f'(x)"),
                correctIndex = 1,
                explanation = "Backpropagation multiplies local gradients backward through each composed layer via f'(y) × g'(x)."
            )

            "semaphore" in key || "concurrency" in key || "critical" in key || "mutual" in key || "thread" in key -> DiagnosticCheckQuestion(
                id = "diag_$questionId",
                prerequisiteSkill = prereq,
                domain = domain,
                topicKey = topicKey,
                prompt = "Quick check ($prereq): What happens when a thread calls wait()/P() on a semaphore whose value is currently 0?",
                options = listOf(
                    "It skips the critical section without waiting",
                    "It blocks until another thread signals/increments the semaphore",
                    "It resets the semaphore to N",
                    "It terminates the parent process"
                ),
                correctIndex = 1,
                explanation = "wait() blocks when no permit is available, preventing race conditions inside critical sections."
            )

            "paging" in key || "virtual" in key || "memory" in key || "locality" in key -> DiagnosticCheckQuestion(
                id = "diag_$questionId",
                prerequisiteSkill = prereq,
                domain = domain,
                topicKey = topicKey,
                prompt = "Quick check ($prereq): In paged memory, which component translates a virtual page number to a physical frame number?",
                options = listOf("CPU Register ALU", "Page Table (accelerated by TLB)", "Disk Controller", "Linker"),
                correctIndex = 1,
                explanation = "The OS maintains page tables mapping virtual pages to physical frames; the TLB caches hot mappings."
            )

            "functional" in key || "candidate" in key || "superkey" in key || "3nf" in key -> DiagnosticCheckQuestion(
                id = "diag_$questionId",
                prerequisiteSkill = prereq,
                domain = domain,
                topicKey = topicKey,
                prompt = "Quick check ($prereq): What does functional dependency A → B mean in a relational table?",
                options = listOf(
                    "Two rows with the same A value must share the same B value",
                    "B must always be greater than A",
                    "A and B must be foreign keys",
                    "B uniquely identifies A in every row"
                ),
                correctIndex = 0,
                explanation = "A determines B means knowing A uniquely fixes the value of B across all valid tuples."
            )

            "b+ tree" in key || "index" in key || "disk" in key || "range" in key -> DiagnosticCheckQuestion(
                id = "diag_$questionId",
                prerequisiteSkill = prereq,
                domain = domain,
                topicKey = topicKey,
                prompt = "Quick check ($prereq): Why are all actual row pointers stored in linked leaf nodes of a B+ Tree?",
                options = listOf(
                    "To make sequential range scans fast without climbing back up the tree",
                    "To disallow sorting by primary key",
                    "To eliminate the root node",
                    "To force full table scans"
                ),
                correctIndex = 0,
                explanation = "Linked leaf pages allow databases to traverse BETWEEN and ORDER BY ranges sequentially."
            )

            "flow" in key || "rtt" in key || "aimd" in key || "tcp" in key || "congestion" in key || "ack" in key -> DiagnosticCheckQuestion(
                id = "diag_$questionId",
                prerequisiteSkill = prereq,
                domain = domain,
                topicKey = topicKey,
                prompt = "Quick check ($prereq): What is the key difference between TCP Flow Control and Congestion Control?",
                options = listOf(
                    "Flow control protects the receiver buffer; congestion control protects the network links",
                    "They both only encrypt packets",
                    "Congestion control is used only by UDP",
                    "Flow control replaces IP routing"
                ),
                correctIndex = 0,
                explanation = "Receiver window (rwnd) prevents overflowing the receiver; congestion window (cwnd) prevents saturating routers."
            )

            "queue" in key || "stack" in key || "fifo" in key || "lifo" in key -> DiagnosticCheckQuestion(
                id = "diag_$questionId",
                prerequisiteSkill = prereq,
                domain = domain,
                topicKey = topicKey,
                prompt = "Quick check ($prereq): If items A, B, C are pushed onto a Queue in that order, which item exits first?",
                options = listOf("C", "B", "A", "Random item"),
                correctIndex = 2,
                explanation = "A Queue follows First-In, First-Out (FIFO), so A exits first (this underpins BFS)."
            )

            "binary" in key || "tree" in key || "graph" in key || "heap" in key -> DiagnosticCheckQuestion(
                id = "diag_$questionId",
                prerequisiteSkill = prereq,
                domain = domain,
                topicKey = topicKey,
                prompt = "Quick check ($prereq): What is the maximum number of nodes at level L (root is L = 0) in a binary tree?",
                options = listOf("2 × L", "2^L", "L²", "L + 1"),
                correctIndex = 1,
                explanation = "Each node branches into at most two children, doubling capacity each level (1, 2, 4, 8, ...)."
            )

            "bias" in key || "variance" in key || "overfit" in key || "regularization" in key || "loss" in key -> DiagnosticCheckQuestion(
                id = "diag_$questionId",
                prerequisiteSkill = prereq,
                domain = domain,
                topicKey = topicKey,
                prompt = "Quick check ($prereq): Which symptom directly signals model overfitting (high variance)?",
                options = listOf(
                    "Low training error and high validation error",
                    "High training error and high validation error",
                    "Equal low error on both training and validation",
                    "Constant zero gradient on the first batch"
                ),
                correctIndex = 0,
                explanation = "Overfitting captures noise unique to the training split, causing a large generalization gap."
            )

            else -> DiagnosticCheckQuestion(
                id = "diag_$questionId",
                prerequisiteSkill = prereq,
                domain = domain,
                topicKey = topicKey,
                prompt = "Quick check ($prereq): Which habit best verifies your grasp of $prereq before solving $subTopic problems?",
                options = listOf(
                    "Explaining the invariant/definition and tracing a minimal 2-step example by hand",
                    "Memorizing final answers from past quizzes without reasoning",
                    "Skipping base cases and jumping directly to code",
                    "Only checking the multiple-choice letter pattern"
                ),
                correctIndex = 0,
                explanation = "Tracing a minimal example exposes subtle gaps in $prereq immediately."
            )
        }
    }

    fun buildConfirmedGap(
        hypothesis: RootCauseHypothesis,
        masteryBefore: Int
    ): ConfirmedGapReport {
        val prereq = hypothesis.diagnosticQuestion.prerequisiteSkill
        return ConfirmedGapReport(
            id = "cgap_${hypothesis.questionId}",
            missingSkillName = prereq,
            domain = hypothesis.subjectTitle,
            topicKey = hypothesis.topicKey,
            conceptExplanation = "${hypothesis.diagnosticQuestion.explanation} Mastering $prereq directly unlocks ${hypothesis.subTopic} problems across ${hypothesis.subjectTitle}.",
            whyStudentStruggled = "You missed both the original ${hypothesis.subTopic} question (selecting \"${hypothesis.studentChosenAnswer}\") and the targeted verification check on $prereq — confirming an underlying prerequisite gap rather than a simple slip.",
            evidenceSummary = "Quiz mistake + failed diagnostic check on $prereq",
            recommendedResources = listOf(
                RecommendedResource(
                    title = "Visual Guide to $prereq",
                    type = "Concept Brief",
                    durationMinutes = 10,
                    focusNote = "Rebuild intuition with diagrams and a step-by-step mental model."
                ),
                RecommendedResource(
                    title = "Worked Trace Lab: $prereq → ${hypothesis.subTopic}",
                    type = "Interactive Lab",
                    durationMinutes = 15,
                    focusNote = "Connect the prerequisite directly to the exact exam pattern you missed."
                ),
                RecommendedResource(
                    title = "Error-Spotting Drill for ${hypothesis.subjectTitle}",
                    type = "Micro-Drill",
                    durationMinutes = 10,
                    focusNote = "Compare common traps and edge cases before reassessing."
                )
            ),
            progressiveQuestions = buildThreeProgressiveQuestions(hypothesis.questionId, prereq, hypothesis.subTopic, hypothesis.subjectTitle),
            masteryBeforePercent = masteryBefore
        )
    }

    private fun buildThreeProgressiveQuestions(
        seedId: String,
        prereq: String,
        subTopic: String,
        domain: String
    ): List<ProgressivePracticeQuestion> = listOf(
        ProgressivePracticeQuestion(
            id = "pp_${seedId}_1",
            difficulty = PracticeDifficulty.FOUNDATION,
            prompt = "Foundation: Which statement accurately describes the core role of $prereq within $domain?",
            options = listOf(
                "It establishes the foundational rule/invariant required to reason reliably about $subTopic",
                "It is only an optional formatting detail unrelated to correctness",
                "It replaces all problem constraints with random guessing",
                "It eliminates the need to analyze edge cases"
            ),
            correctIndex = 0,
            explanation = "Starting from the core invariant of $prereq prevents memorization errors when problems change slightly."
        ),
        ProgressivePracticeQuestion(
            id = "pp_${seedId}_2",
            difficulty = PracticeDifficulty.APPLICATION,
            prompt = "Application: When applying $prereq to a fresh $subTopic problem, which step should come FIRST?",
            options = listOf(
                "Pick the longest formula available and plug numbers in blindly",
                "Identify constraints/boundary cases and map how $prereq governs each step",
                "Skip tracing small inputs to save time",
                "Assume worst-case and average-case behavior are always identical"
            ),
            correctIndex = 1,
            explanation = "Mapping constraints through $prereq catches the exact edge cases responsible for most exam mistakes."
        ),
        ProgressivePracticeQuestion(
            id = "pp_${seedId}_3",
            difficulty = PracticeDifficulty.MASTERY,
            prompt = "Mastery Check: How can you confirm your fix on $prereq will hold up under unseen exam variations of $subTopic?",
            options = listOf(
                "Verify your solution on both a minimal base case and a non-trivial edge case, explaining why each transition holds",
                "Reread the exact same answer letter twice",
                "Ignore why the distractor looked tempting",
                "Only solve problems that repeat identical wording"
            ),
            correctIndex = 0,
            explanation = "Stress-testing base cases and explaining transitions proves transferable concept mastery beyond rote recall."
        )
    )
}
