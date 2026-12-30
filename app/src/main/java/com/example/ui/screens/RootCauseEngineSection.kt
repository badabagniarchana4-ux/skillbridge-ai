package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.DiagnosticEngineStage
import com.example.model.RootCauseEngineState
import com.example.model.RootCauseHypothesis
import com.example.ui.components.AiSampleNoticeBanner
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.SkillBridgeCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.SkillBridgeTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RootCauseEngineSection(
    state: RootCauseEngineState,
    pendingIncorrectCount: Int,
    hasFinishedQuiz: Boolean,
    onStartAnalysis: () -> Unit,
    onTakeQuiz: () -> Unit,
    onSelectDiagnosticAnswer: (String, Int) -> Unit,
    onSubmitDiagnostics: () -> Unit,
    onToggleExpandedGap: (String) -> Unit,
    onSelectPracticeOption: (String, String, Int) -> Unit,
    onSubmitReassessment: (String) -> Unit,
    onSyncLearningPath: () -> Unit,
    onOpenLearningPath: () -> Unit,
    onRetry: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
    titleText: String = "Why Mistakes Happened",
    subtitleText: String = "Verifies prerequisite skills before labeling a learning gap.",
    primaryButtonText: String = "Detect Root Cause Gaps",
    primaryButtonTestTag: String = "root_cause_start_button",
    primaryButtonEnabled: Boolean = true,
    showTakeQuizWhenEmpty: Boolean = true,
    cloudSyncError: String? = null,
    onOpenFullGapAnalysis: (() -> Unit)? = null,
    generatingPracticeGapId: String? = null,
    onGeneratePractice: ((String) -> Unit)? = null,
    isGeneratingGapPlan: Boolean = false,
    onGenerateGapPlan: (() -> Unit)? = null
) {
    val ext = SkillBridgeTheme.colors

    SkillBridgeCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("root_cause_engine_card"),
        borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        StatusPill(
                            label = "Gemini",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            leadingIcon = Icons.Rounded.Psychology
                        )
                    }
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (state.stage != DiagnosticEngineStage.IDLE &&
                    state.stage != DiagnosticEngineStage.ANALYZING_MISTAKES &&
                    state.stage != DiagnosticEngineStage.EVALUATING_DIAGNOSTIC
                ) {
                    TextButton(
                        onClick = onReset,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("root_cause_reset_button")
                    ) {
                        Text("Reset")
                    }
                }
            }

            // Description & missed-question count (always shown directly above the button)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("root_cause_missed_summary"),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, ext.cardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = when {
                            hasFinishedQuiz && pendingIncorrectCount > 0 ->
                                "$pendingIncorrectCount missed or skipped quiz answer(s) ready for diagnosis."
                            hasFinishedQuiz ->
                                "0 incorrect or skipped answers in your latest quiz."
                            else ->
                                "Complete a subject quiz first to analyze incorrect answers."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Analyze → Verify prerequisites → Confirmed gaps & 3 drills",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Always-visible primary action button placed below description & missed-question count
            val isAnalyzing = state.stage == DiagnosticEngineStage.ANALYZING_MISTAKES
            val isEvaluating = state.stage == DiagnosticEngineStage.EVALUATING_DIAGNOSTIC
            GradientPrimaryButton(
                text = if (isAnalyzing) "Analyzing..." else primaryButtonText,
                onClick = onStartAnalysis,
                enabled = primaryButtonEnabled && !isAnalyzing && !isEvaluating,
                fullWidth = true,
                leadingIcon = Icons.Rounded.Psychology,
                testTag = primaryButtonTestTag,
                modifier = Modifier.heightIn(min = 48.dp)
            )

            if (showTakeQuizWhenEmpty && (!hasFinishedQuiz || pendingIncorrectCount == 0)) {
                OutlinedButton(
                    onClick = onTakeQuiz,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("root_cause_take_quiz_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Quiz,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Take Quiz", style = MaterialTheme.typography.labelLarge)
                }
            }

            AiSampleNoticeBanner(
                text = if (state.isSamplePlaceholder) {
                    "Sample AI preview — live Gemini insights require Firebase AI Logic."
                } else {
                    "Powered by Gemini via Firebase AI Logic • Cloud-synced to Firestore"
                }
            )

            when (state.stage) {
                DiagnosticEngineStage.IDLE -> {
                    // Ready state — button and missed-question summary are already visible above.
                }

                DiagnosticEngineStage.ANALYZING_MISTAKES,
                DiagnosticEngineStage.EVALUATING_DIAGNOSTIC -> {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("root_cause_loading_state"),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(28.dp),
                                strokeWidth = 3.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (state.stage == DiagnosticEngineStage.ANALYZING_MISTAKES) {
                                        "Analyzing Mistake Patterns"
                                    } else {
                                        "Verifying Prerequisite Skills"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = state.loadingMessage.ifBlank { "Working..." },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                DiagnosticEngineStage.ERROR -> {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("root_cause_error_state"),
                        shape = RoundedCornerShape(14.dp),
                        color = ext.gapContainer.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, ext.gap.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = ext.gap,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Unable to Run Diagnosis",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ext.onGapContainer
                                )
                                Text(
                                    text = state.errorMessage ?: "Please complete a quiz with at least one missed answer and try again.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onRetry,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("root_cause_retry_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (state.lastFailedStage == DiagnosticEngineStage.EVALUATING_DIAGNOSTIC) {
                                    "Retry Evaluation"
                                } else {
                                    "Retry"
                                }
                            )
                        }
                        GradientPrimaryButton(
                            text = "Take Subject Quiz",
                            onClick = onTakeQuiz,
                            leadingIcon = Icons.Rounded.Quiz,
                            testTag = "root_cause_error_quiz_button"
                        )
                    }
                }

                DiagnosticEngineStage.VERIFICATION_QUIZ -> {
                    if (!cloudSyncError.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("root_cause_cloud_error"),
                            shape = RoundedCornerShape(12.dp),
                            color = ext.gapContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, ext.gap.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = ext.gap,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Cloud save error: $cloudSyncError",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.onGapContainer
                                )
                            }
                        }
                    } else if (!state.cloudSaveStatus.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("root_cause_cloud_saved"),
                            shape = RoundedCornerShape(12.dp),
                            color = ext.masteryContainer.copy(alpha = 0.5f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudDone,
                                    contentDescription = null,
                                    tint = ext.mastery,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = state.cloudSaveStatus,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.onMasteryContainer
                                )
                            }
                        }
                    }

                    val answeredCount = state.hypotheses.count { state.diagnosticAnswers.containsKey(it.diagnosticQuestion.id) }
                    Text(
                        text = "Prerequisite Verification (${answeredCount}/${state.hypotheses.size} answered)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "We never assume every wrong answer is a missing prerequisite. Answer these short checks to separate real gaps from simple slips.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    state.hypotheses.forEachIndexed { idx, hypothesis ->
                        DiagnosticHypothesisCard(
                            index = idx + 1,
                            hypothesis = hypothesis,
                            selectedOptionIndex = state.diagnosticAnswers[hypothesis.diagnosticQuestion.id],
                            onSelectOption = { optIdx ->
                                onSelectDiagnosticAnswer(hypothesis.diagnosticQuestion.id, optIdx)
                            }
                        )
                    }

                    GradientPrimaryButton(
                        text = "Evaluate Diagnostic Answers",
                        onClick = onSubmitDiagnostics,
                        fullWidth = true,
                        leadingIcon = Icons.Rounded.Verified,
                        testTag = "root_cause_evaluate_button"
                    )
                }

                DiagnosticEngineStage.CONFIRMED_GAPS_REPORT -> {
                    // Summary banner
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("root_cause_report_summary"),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = state.summaryHeadline,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = state.summaryBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // Cloud Firestore persistence feedback
                    if (!cloudSyncError.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("root_cause_cloud_error"),
                            shape = RoundedCornerShape(12.dp),
                            color = ext.gapContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, ext.gap.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = ext.gap,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Cloud save error: $cloudSyncError",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.onGapContainer
                                )
                            }
                        }
                    } else if (!state.cloudSaveStatus.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("root_cause_cloud_saved"),
                            shape = RoundedCornerShape(12.dp),
                            color = ext.masteryContainer.copy(alpha = 0.5f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudDone,
                                    contentDescription = null,
                                    tint = ext.mastery,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = state.cloudSaveStatus,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.onMasteryContainer
                                )
                            }
                        }
                    }

                    // Inline reassessment feedback if available
                    if (!state.lastReassessmentFeedback.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("root_cause_reassessment_feedback"),
                            shape = RoundedCornerShape(12.dp),
                            color = ext.masteryContainer.copy(alpha = 0.6f)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = ext.mastery,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = state.lastReassessmentFeedback,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.onMasteryContainer
                                )
                            }
                        }
                    }

                    // Error banner if reassessment failed
                    if (!state.errorMessage.isNullOrBlank()) {
                        Text(
                            text = state.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.gap
                        )
                    }

                    // Ruled-out hypotheses (not missing prerequisites)
                    if (state.ruledOutHypotheses.isNotEmpty()) {
                        Text(
                            text = "Ruled Out — Likely Not Missing Prerequisites",
                            style = MaterialTheme.typography.titleSmall,
                            color = ext.mastery
                        )
                        state.ruledOutHypotheses.forEach { ruledOut ->
                            RuledOutHypothesisCard(ruledOut = ruledOut)
                        }
                    }

                    // Confirmed Learning Gaps with resources & 3 progressive drills
                    if (state.confirmedGaps.isNotEmpty()) {
                        Text(
                            text = "Confirmed Learning Gaps (${state.confirmedGaps.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = ext.gap
                        )
                        state.confirmedGaps.forEach { gap ->
                            ConfirmedGapCard(
                                gap = gap,
                                isExpanded = state.expandedGapId == gap.id,
                                isReassessing = state.isReassessingGapId == gap.id,
                                onToggleExpand = { onToggleExpandedGap(gap.id) },
                                onSelectPracticeOption = { qId, optIdx ->
                                    onSelectPracticeOption(gap.id, qId, optIdx)
                                },
                                onSubmitReassessment = { onSubmitReassessment(gap.id) },
                                isGeneratingPractice = generatingPracticeGapId == gap.id,
                                onGeneratePractice = onGeneratePractice?.let { cb -> { cb(gap.id) } }
                            )
                        }

                        // Sync to Personalized Learning Path
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GradientPrimaryButton(
                                text = if (state.isPathSynced) "Synced to Learning Path" else "Apply to Learning Path",
                                onClick = {
                                    if (state.isPathSynced) onOpenLearningPath() else onSyncLearningPath()
                                },
                                leadingIcon = if (state.isPathSynced) Icons.Rounded.CheckCircle else Icons.Rounded.Route,
                                testTag = "root_cause_sync_path_button"
                            )
                            if (onGenerateGapPlan != null) {
                                OutlinedButton(
                                    onClick = onGenerateGapPlan,
                                    enabled = !isGeneratingGapPlan,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("root_cause_generate_3gap_plan_button")
                                ) {
                                    if (isGeneratingGapPlan) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Building Plan...")
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Generate 3-Gap Plan")
                                    }
                                }
                            }
                            if (state.isPathSynced) {
                                OutlinedButton(
                                    onClick = onOpenLearningPath,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Open Learning Path")
                                }
                            }
                            if (onOpenFullGapAnalysis != null) {
                                OutlinedButton(
                                    onClick = onOpenFullGapAnalysis,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Open AI Gap Analysis")
                                }
                            }
                        }
                    } else if (onOpenFullGapAnalysis != null) {
                        OutlinedButton(
                            onClick = onOpenFullGapAnalysis,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Open AI Gap Analysis")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiagnosticHypothesisCard(
    index: Int,
    hypothesis: RootCauseHypothesis,
    selectedOptionIndex: Int?,
    onSelectOption: (Int) -> Unit
) {
    val ext = SkillBridgeTheme.colors
    val diag = hypothesis.diagnosticQuestion

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("diagnostic_hypothesis_${hypothesis.questionId}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, ext.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusPill(
                    label = "Check $index",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
                StatusPill(
                    label = hypothesis.likelyReasonCategory.label,
                    containerColor = ext.focusContainer,
                    contentColor = ext.onFocusContainer
                )
            }

            Text(
                text = "Missed: ${hypothesis.underlyingConcept}",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "You picked \"${hypothesis.studentChosenAnswer}\" • Correct: \"${hypothesis.correctAnswer}\"",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = hypothesis.whyPossiblyWrong,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = diag.prompt,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            diag.options.forEachIndexed { optIdx, optionText ->
                RootCauseOptionRow(
                    label = "${'A' + optIdx}. $optionText",
                    isSelected = selectedOptionIndex == optIdx,
                    isCorrectHighlight = null,
                    onClick = { onSelectOption(optIdx) },
                    testTag = "diag_option_${diag.id}_$optIdx"
                )
            }
        }
    }
}
