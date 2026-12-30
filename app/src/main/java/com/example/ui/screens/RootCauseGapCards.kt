package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ConfirmedGapReport
import com.example.model.GAP_RESOLUTION_THRESHOLD_PERCENT
import com.example.model.GapStatus
import com.example.model.ProgressivePracticeQuestion
import com.example.model.RuledOutHypothesis
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.SkillBridgeTheme

@Composable
fun RuledOutHypothesisCard(
    ruledOut: RuledOutHypothesis,
    modifier: Modifier = Modifier
) {
    val ext = SkillBridgeTheme.colors
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("ruled_out_${ruledOut.id}"),
        shape = RoundedCornerShape(14.dp),
        color = ext.masteryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, ext.mastery.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = ext.mastery,
                modifier = Modifier.size(20.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "${ruledOut.prerequisiteSkill} (Passed Check)",
                    style = MaterialTheme.typography.titleSmall,
                    color = ext.onMasteryContainer,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = ruledOut.verdictNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConfirmedGapCard(
    gap: ConfirmedGapReport,
    isExpanded: Boolean,
    isReassessing: Boolean,
    onToggleExpand: () -> Unit,
    onSelectPracticeOption: (String, Int) -> Unit,
    onSubmitReassessment: () -> Unit,
    modifier: Modifier = Modifier,
    isGeneratingPractice: Boolean = false,
    onGeneratePractice: (() -> Unit)? = null
) {
    val ext = SkillBridgeTheme.colors
    val cardBorder = when {
        gap.isResolved -> ext.mastery.copy(alpha = 0.55f)
        gap.status == GapStatus.IN_PROGRESS -> ext.focus.copy(alpha = 0.5f)
        else -> ext.gap.copy(alpha = 0.35f)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("confirmed_gap_${gap.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, cardBorder)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Expandable header (native Surface click for clean 48dp+ touch target)
            Surface(
                onClick = onToggleExpand,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("confirmed_gap_header_${gap.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            StatusPill(
                                label = gap.domain,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            when {
                                gap.isResolved -> StatusPill(
                                    label = "Resolved",
                                    containerColor = ext.masteryContainer,
                                    contentColor = ext.onMasteryContainer,
                                    leadingIcon = Icons.Rounded.CheckCircle
                                )
                                gap.status == GapStatus.IN_PROGRESS -> StatusPill(
                                    label = "In Progress",
                                    containerColor = ext.focusContainer,
                                    contentColor = ext.onFocusContainer,
                                    leadingIcon = Icons.AutoMirrored.Rounded.TrendingUp
                                )
                                else -> StatusPill(
                                    label = "Active Gap",
                                    containerColor = ext.gapContainer,
                                    contentColor = ext.onGapContainer
                                )
                            }
                            if (gap.isReassessed && gap.masteryAfterPercent != null) {
                                StatusPill(
                                    label = "${gap.masteryBeforePercent}% → ${gap.masteryAfterPercent}%",
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    leadingIcon = Icons.AutoMirrored.Rounded.TrendingUp
                                )
                            }
                        }
                        Text(
                            text = gap.missingSkillName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = buildString {
                                append(gap.evidenceSummary)
                                if (!gap.isResolved) {
                                    append(" • Score $GAP_RESOLUTION_THRESHOLD_PERCENT%+ to resolve")
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (isExpanded) "Collapse gap details" else "Expand gap details",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(color = ext.cardBorder)

                    // Concept explanation & why student struggled
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Concept Explanation",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = gap.conceptExplanation,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Why You Struggled",
                            style = MaterialTheme.typography.labelMedium,
                            color = ext.gap
                        )
                        Text(
                            text = gap.whyStudentStruggled,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Recommended learning resources (when available from current session)
                    if (gap.recommendedResources.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoStories,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Recommended Resources",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            gap.recommendedResources.forEach { res ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, ext.cardBorder)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = res.title,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "${res.durationMinutes} min",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Text(
                                            text = "${res.type} • ${res.focusNote}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Last evaluation coaching note & next focus advice
                    if (!gap.lastFeedbackMessage.isNullOrBlank() || !gap.nextFocusAdvice.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("gap_feedback_box_${gap.id}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (gap.isResolved) {
                                ext.masteryContainer.copy(alpha = 0.55f)
                            } else {
                                ext.focusContainer.copy(alpha = 0.55f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (gap.isResolved) ext.mastery.copy(alpha = 0.4f) else ext.focus.copy(alpha = 0.4f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (gap.isResolved) "Gap Resolved" else "Latest Re-Evaluation (${gap.reassessmentScorePercent ?: 0}%)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (gap.isResolved) ext.onMasteryContainer else ext.onFocusContainer
                                )
                                if (!gap.lastFeedbackMessage.isNullOrBlank()) {
                                    Text(
                                        text = gap.lastFeedbackMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (!gap.nextFocusAdvice.isNullOrBlank()) {
                                    Text(
                                        text = "Next step: ${gap.nextFocusAdvice}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Progressive Practice Questions header + optional Generate button
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Progressive Practice (Basic → Mastery)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            if (gap.practiceAttemptsCount > 0) {
                                Text(
                                    text = "Attempt #${gap.practiceAttemptsCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (gap.progressiveQuestions.isEmpty()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, ext.cardBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Ready to practice this saved gap",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Generate 3 tailored progressive questions (Basic → Application → Mastery) with instant explanations to re-evaluate your understanding.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            gap.progressiveQuestions.forEach { pq ->
                                ProgressivePracticeBlock(
                                    question = pq,
                                    selectedOptionIndex = gap.practiceAnswers[pq.id],
                                    onSelectOption = { optIdx -> onSelectPracticeOption(pq.id, optIdx) }
                                )
                            }
                        }
                    }

                    if (onGeneratePractice != null) {
                        OutlinedButton(
                            onClick = onGeneratePractice,
                            enabled = !isGeneratingPractice && !isReassessing,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("generate_practice_${gap.id}")
                        ) {
                            if (isGeneratingPractice) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Generating 3 Progressive Questions...")
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    if (gap.progressiveQuestions.isEmpty()) "Generate Practice Set" else "New Practice Set"
                                )
                            }
                        }
                    }

                    if (gap.progressiveQuestions.isNotEmpty()) {
                        val answeredAll = gap.progressiveQuestions.all { gap.practiceAnswers.containsKey(it.id) }
                        val currentPracticeSignature = gap.progressiveQuestions
                            .joinToString("|") { "${it.id}=${gap.practiceAnswers[it.id] ?: -1}" }
                        val alreadySubmittedThisSet = gap.lastSubmittedPracticeSignature == currentPracticeSignature
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GradientPrimaryButton(
                                text = when {
                                    isReassessing -> "Evaluating Understanding..."
                                    gap.isResolved && alreadySubmittedThisSet -> "Verified Resolved (${gap.reassessmentCorrectCount}/${gap.progressiveQuestions.size})"
                                    gap.isReassessed && alreadySubmittedThisSet -> "Evaluated (${gap.reassessmentCorrectCount}/${gap.progressiveQuestions.size})"
                                    gap.isReassessed -> "Re-evaluate (${gap.reassessmentCorrectCount}/${gap.progressiveQuestions.size})"
                                    else -> "Re-evaluate & Check Resolution"
                                },
                                onClick = onSubmitReassessment,
                                enabled = answeredAll && !alreadySubmittedThisSet && !isReassessing && !isGeneratingPractice,
                                leadingIcon = Icons.Rounded.Verified,
                                testTag = "reassess_submit_${gap.id}",
                                modifier = Modifier.weight(1f)
                            )
                            if (isReassessing) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                            }
                        }
                        if (!answeredAll && !gap.isReassessed) {
                            Text(
                                text = "Answer all ${gap.progressiveQuestions.size} progressive questions to unlock re-evaluation (score $GAP_RESOLUTION_THRESHOLD_PERCENT%+ to mark Resolved).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else if (alreadySubmittedThisSet && !gap.isResolved) {
                            Text(
                                text = "Update an answer or tap New Practice Set to re-evaluate (score $GAP_RESOLUTION_THRESHOLD_PERCENT%+ to resolve).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgressivePracticeBlock(
    question: ProgressivePracticeQuestion,
    selectedOptionIndex: Int?,
    onSelectOption: (Int) -> Unit
) {
    val ext = SkillBridgeTheme.colors
    var showHint by remember(question.id) { mutableStateOf(false) }
    val hasAnswered = selectedOptionIndex != null
    val isCorrectAnswer = hasAnswered && selectedOptionIndex == question.correctIndex

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            when {
                hasAnswered && isCorrectAnswer -> ext.mastery.copy(alpha = 0.45f)
                hasAnswered -> ext.gap.copy(alpha = 0.4f)
                else -> ext.cardBorder
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    label = question.difficulty.label,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
                if (question.hint.isNotBlank() && !hasAnswered) {
                    TextButton(
                        onClick = { showHint = !showHint },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pp_hint_toggle_${question.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lightbulb,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (showHint) "Hide Hint" else "Hint")
                    }
                }
            }

            Text(
                text = question.prompt,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )

            AnimatedVisibility(visible = showHint && !hasAnswered && question.hint.isNotBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = ext.focusContainer.copy(alpha = 0.45f)
                ) {
                    Text(
                        text = "Hint: ${question.hint}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.onFocusContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            question.options.forEachIndexed { idx, optText ->
                // Highlight immediately upon answering this question so learners get instant feedback.
                val correctFlag = if (hasAnswered) {
                    when {
                        idx == question.correctIndex -> true
                        selectedOptionIndex == idx && idx != question.correctIndex -> false
                        else -> null
                    }
                } else {
                    null
                }
                RootCauseOptionRow(
                    label = "${'A' + idx}. $optText",
                    isSelected = selectedOptionIndex == idx,
                    isCorrectHighlight = correctFlag,
                    onClick = { onSelectOption(idx) },
                    testTag = "pp_option_${question.id}_$idx"
                )
            }

            AnimatedVisibility(visible = hasAnswered) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pp_explanation_${question.id}"),
                    shape = RoundedCornerShape(10.dp),
                    color = if (isCorrectAnswer) {
                        ext.masteryContainer.copy(alpha = 0.45f)
                    } else {
                        ext.gapContainer.copy(alpha = 0.42f)
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isCorrectAnswer) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                            contentDescription = null,
                            tint = if (isCorrectAnswer) ext.mastery else ext.gap,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (isCorrectAnswer) "Correct — Explanation" else "Not quite — Explanation",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isCorrectAnswer) ext.onMasteryContainer else ext.onGapContainer
                            )
                            Text(
                                text = question.explanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RootCauseOptionRow(
    label: String,
    isSelected: Boolean,
    isCorrectHighlight: Boolean?,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val ext = SkillBridgeTheme.colors
    val (bg, borderColor, iconTint) = when {
        isCorrectHighlight == true -> Triple(ext.masteryContainer.copy(alpha = 0.5f), ext.mastery, ext.mastery)
        isCorrectHighlight == false -> Triple(ext.gapContainer.copy(alpha = 0.5f), ext.gap, ext.gap)
        isSelected -> Triple(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f), MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary)
        else -> Triple(MaterialTheme.colorScheme.surface, ext.cardBorder, MaterialTheme.colorScheme.onSurfaceVariant)
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = bg,
        border = BorderStroke(if (isSelected || isCorrectHighlight != null) 1.5.dp else 1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .semantics { selected = isSelected }
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (isSelected) Icons.Rounded.RadioButtonChecked else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
