package com.example.data

import com.google.firebase.ai.type.Schema

/**
 * Structured JSON schemas for Gemini calls via Firebase AI Logic.
 * Uses Schema.obj(...) (Kotlin SDK factory) with raw JSON output enabled.
 */
object GeminiSchemas {

    val gapAnalysisSchema: Schema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "Short diagnostic headline (max 12 words)"),
            "summary" to Schema.string(description = "2-3 sentence analysis of student strengths and weaknesses"),
            "focusStrategy" to Schema.string(description = "Actionable 1-2 sentence study strategy"),
            "gaps" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "skillName" to Schema.string(),
                        "domain" to Schema.string(),
                        "topicKey" to Schema.enumeration(listOf("dsa", "dp", "os", "ml", "dbms", "cn")),
                        "severity" to Schema.enumeration(listOf("HIGH", "MEDIUM", "LOW")),
                        "confidencePercent" to Schema.integer(),
                        "estimatedGainPercent" to Schema.integer(),
                        "rootCause" to Schema.string(),
                        "recommendation" to Schema.string(),
                        "prerequisiteChain" to Schema.string()
                    )
                ),
                description = "Top 3 detected learning gaps ordered by impact"
            )
        )
    )

    val learningPathSchema: Schema = Schema.obj(
        properties = mapOf(
            "steps" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(),
                        "domain" to Schema.string(),
                        "topicKey" to Schema.enumeration(listOf("dsa", "dp", "os", "ml", "dbms", "cn", "all")),
                        "description" to Schema.string(),
                        "durationMinutes" to Schema.integer(),
                        "resourceType" to Schema.enumeration(listOf("CONCEPT_LAB", "ADAPTIVE_DRILL", "VIDEO_BRIEF", "MOCK_TEST")),
                        "masteryBoostPoints" to Schema.integer(),
                        "keyConcepts" to Schema.array(items = Schema.string())
                    )
                ),
                description = "Exactly 4 personalized sequential learning path steps"
            )
        )
    )

    val rootCauseHypothesesSchema: Schema = Schema.obj(
        properties = mapOf(
            "hypotheses" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "questionId" to Schema.string(description = "Exact questionId from the input"),
                        "underlyingConcept" to Schema.string(),
                        "suspectedPrerequisites" to Schema.array(items = Schema.string()),
                        "likelyReasonCategory" to Schema.enumeration(
                            listOf("CONCEPT_GAP", "APPLICATION_ERROR", "CARELESS_SLIP", "MISREAD_PROMPT")
                        ),
                        "whyPossiblyWrong" to Schema.string(
                            description = "Explain why mistake may be a prerequisite gap OR a slip; do not assume gap without verification"
                        ),
                        "prerequisiteSkillToTest" to Schema.string(),
                        "diagnosticPrompt" to Schema.string(
                            description = "Short multiple-choice verification question testing the suspected prerequisite directly"
                        ),
                        "diagnosticOptions" to Schema.array(
                            items = Schema.string(),
                            description = "Exactly 4 concise multiple-choice options"
                        ),
                        "diagnosticCorrectIndex" to Schema.integer(
                            description = "0-based index (0..3) of the correct option"
                        ),
                        "diagnosticExplanation" to Schema.string()
                    )
                )
            )
        )
    )

    val diagnosticEvaluationSchema: Schema = Schema.obj(
        properties = mapOf(
            "summaryHeadline" to Schema.string(),
            "summaryBody" to Schema.string(),
            "ruledOut" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "questionId" to Schema.string(),
                        "prerequisiteSkill" to Schema.string(),
                        "originalSubTopic" to Schema.string(),
                        "verdictNote" to Schema.string()
                    )
                )
            ),
            "confirmedGaps" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "questionId" to Schema.string(),
                        "missingSkillName" to Schema.string(),
                        "domain" to Schema.string(),
                        "topicKey" to Schema.enumeration(listOf("dsa", "dp", "os", "ml", "dbms", "cn")),
                        "conceptExplanation" to Schema.string(),
                        "whyStudentStruggled" to Schema.string(),
                        "evidenceSummary" to Schema.string(),
                        "resources" to Schema.array(
                            items = Schema.obj(
                                properties = mapOf(
                                    "title" to Schema.string(),
                                    "type" to Schema.string(),
                                    "durationMinutes" to Schema.integer(),
                                    "focusNote" to Schema.string()
                                )
                            ),
                            description = "3 targeted learning resources"
                        ),
                        "progressiveQuestions" to Schema.array(
                            items = Schema.obj(
                                properties = mapOf(
                                    "difficulty" to Schema.enumeration(listOf("FOUNDATION", "APPLICATION", "MASTERY")),
                                    "prompt" to Schema.string(),
                                    "hint" to Schema.string(description = "Short guiding hint before viewing explanation"),
                                    "options" to Schema.array(items = Schema.string()),
                                    "correctIndex" to Schema.integer(),
                                    "explanation" to Schema.string()
                                )
                            ),
                            description = "Exactly 3 progressive practice questions: FOUNDATION, APPLICATION, MASTERY"
                        )
                    )
                )
            ),
            "learningPathSteps" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(),
                        "domain" to Schema.string(),
                        "topicKey" to Schema.enumeration(listOf("dsa", "dp", "os", "ml", "dbms", "cn", "all")),
                        "description" to Schema.string(),
                        "durationMinutes" to Schema.integer(),
                        "resourceType" to Schema.enumeration(listOf("CONCEPT_LAB", "ADAPTIVE_DRILL", "VIDEO_BRIEF", "MOCK_TEST")),
                        "masteryBoostPoints" to Schema.integer(),
                        "keyConcepts" to Schema.array(items = Schema.string())
                    )
                )
            )
        )
    )

    val progressivePracticeSchema: Schema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "difficulty" to Schema.enumeration(listOf("FOUNDATION", "APPLICATION", "MASTERY")),
                        "prompt" to Schema.string(description = "Clear CS multiple-choice question matching the difficulty level"),
                        "hint" to Schema.string(description = "One-sentence hint nudging the student toward the core principle without revealing the answer"),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "Exactly 4 concise multiple-choice options"
                        ),
                        "correctIndex" to Schema.integer(description = "0-based index (0..3) of the correct option"),
                        "explanation" to Schema.string(description = "Clear explanation of why the correct option works and why common mistakes fail")
                    )
                ),
                description = "Exactly 3 progressive questions ordered from FOUNDATION to APPLICATION to MASTERY"
            )
        )
    )

    val reassessmentSchema: Schema = Schema.obj(
        properties = mapOf(
            "feedbackMessage" to Schema.string(
                description = "Personalized encouraging coaching message grounded in which progressive questions were answered right or wrong"
            ),
            "recommendedMasteryDelta" to Schema.integer(
                description = "Suggested mastery percentage gain from 0 to 15 based on reassessment accuracy"
            ),
            "demonstratedSufficientUnderstanding" to Schema.boolean(
                description = "Whether the student demonstrated sufficient mastery to close the gap"
            ),
            "nextFocusAdvice" to Schema.string(
                description = "Concrete next step: either how to lock in mastery or which exact sub-concept to revisit before retrying"
            )
        )
    )
}
