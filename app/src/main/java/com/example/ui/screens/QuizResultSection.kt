package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.QuizResultAttempt
import com.example.model.QuizReviewFilter
import com.example.model.QuizSessionState
import com.example.model.RootCauseEngineState
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.ScoreRingGauge
import com.example.ui.components.SectionHeader
import com.example.ui.components.SkillBridgeCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.SkillBridgeTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuizResultsContent(
    session: QuizSessionState,
    onFilterSelected: (QuizReviewFilter) -> Unit,
    onRetakeFullQuiz: () -> Unit,
    onRetryMissed: () -> Unit,
    onChooseAnotherSubject: () -> Unit,
    onReturnDashboard: () -> Unit,
    onViewGapAnalysis: () -> Unit,
    onAnalyzeRootCauses: () -> Unit = onViewGapAnalysis,
    rootCauseState: RootCauseEngineState = RootCauseEngineState(),
    cloudSyncError: String? = null,
    onSelectDiagnosticAnswer: (String, Int) -> Unit = { _, _ -> },
    onSubmitDiagnosticChecks: () -> Unit = {},
    onToggleExpandedConfirmedGap: (String) -> Unit = {},
    onSelectProgressivePracticeOption: (String, String, Int) -> Unit = { _, _, _ -> },
    onSubmitGapReassessment: (String) -> Unit = {},
    onSyncConfirmedGapsToLearningPath: () -> Unit = {},
    onOpenLearningPath: () -> Unit = {},
    onRetryRootCauseAnalysis: () -> Unit = onAnalyzeRootCauses,
    onResetRootCauseEngine: () -> Unit = {},
    generatingPracticeGapId: String? = null,
    onGeneratePractice: ((String) -> Unit)? = null,
    isGeneratingGapPlan: Boolean = false,
    onGenerateGapPlan: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val ext = SkillBridgeTheme.colors
    val total = session.attempts.size.coerceAtLeast(1)
    val percent = session.scorePercent

    val (accent, track, bandLabel, headline) = when {
        percent >= 85 -> ResultTone(
            ext.mastery,
            ext.masteryContainer,
            "Mastery Achieved",
            "Outstanding command of ${session.selectedSubjectTitle}!"
        )
        percent >= 70 -> ResultTone(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.primaryContainer,
            "Proficient",
            "Strong performance — a few targeted reviews will push you to mastery."
        )
        percent >= 50 -> ResultTone(
            ext.focus,
            ext.focusContainer,
            "Developing",
            "Good diagnostic progress. Focus on the missed concepts below."
        )
        else -> ResultTone(
            ext.gap,
            ext.gapContainer,
            "Needs Focus",
            "Clear gaps identified — review the explanations and prerequisite skills below."
        )
    }

    val filteredAttempts = when (session.reviewFilter) {
        QuizReviewFilter.ALL -> session.attempts
        QuizReviewFilter.INCORRECT -> session.attempts.filter { it.selectedOptionIndex != null && !it.isCorrect }
        QuizReviewFilter.CORRECT -> session.attempts.filter { it.isCorrect }
        QuizReviewFilter.UNANSWERED -> session.attempts.filter { it.selectedOptionIndex == null }
    }

    val minutes = session.elapsedSeconds / 60
    val seconds = session.elapsedSeconds % 60
    val timeLabel = if (minutes > 0) "${minutes}m ${seconds}s" else "${seconds}s"

    val listState = rememberLazyListState()
    val filterScrollState = rememberScrollState()
    val missedOrSkippedCount = session.incorrectCount + session.unansweredCount
    val scrollbarThumbColor = MaterialTheme.colorScheme.onSurfaceVariant

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .lazyListVerticalScrollbar(state = listState, thumbColor = scrollbarThumbColor)
            .testTag("quiz_results_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Compact Score & Performance Hero Card
        item(key = "score_hero") {
            SkillBridgeCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("score_hero_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            label = bandLabel,
                            containerColor = track,
                            contentColor = accent,
                            leadingIcon = Icons.Rounded.EmojiEvents
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "$timeLabel • +${session.xpEarned} XP",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ScoreRingGauge(
                            percent = percent,
                            accentColor = accent,
                            trackColor = track,
                            size = 60.dp,
                            strokeWidth = 7.dp
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "${session.correctCount} / $total Correct",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = headline,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Breakdown tiles
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ResultStatTile(
                            label = "Correct",
                            value = "${session.correctCount}",
                            color = ext.mastery,
                            container = ext.masteryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        ResultStatTile(
                            label = "Incorrect",
                            value = "${session.incorrectCount}",
                            color = ext.gap,
                            container = ext.gapContainer,
                            modifier = Modifier.weight(1f)
                        )
                        ResultStatTile(
                            label = "Skipped",
                            value = "${session.unansweredCount}",
                            color = ext.focus,
                            container = ext.focusContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }

                }
            }
        }

        // 2. Prominent AI Root Cause Analysis (directly below Score Summary, above Prerequisite Skills)
        item(key = "root_cause_engine") {
            RootCauseEngineSection(
                state = rootCauseState,
                pendingIncorrectCount = missedOrSkippedCount,
                hasFinishedQuiz = session.isFinished,
                onStartAnalysis = onAnalyzeRootCauses,
                onTakeQuiz = onChooseAnotherSubject,
                onSelectDiagnosticAnswer = onSelectDiagnosticAnswer,
                onSubmitDiagnostics = onSubmitDiagnosticChecks,
                onToggleExpandedGap = onToggleExpandedConfirmedGap,
                onSelectPracticeOption = onSelectProgressivePracticeOption,
                onSubmitReassessment = onSubmitGapReassessment,
                onSyncLearningPath = onSyncConfirmedGapsToLearningPath,
                onOpenLearningPath = onOpenLearningPath,
                onRetry = onRetryRootCauseAnalysis,
                onReset = onResetRootCauseEngine,
                titleText = "AI Root Cause Analysis",
                subtitleText = if (missedOrSkippedCount > 0) {
                    "Uncover missing prerequisites & 3 progressive drills per gap."
                } else {
                    "Perfect score! You had no incorrect or skipped answers to analyze."
                },
                primaryButtonText = "Analyze Root Causes",
                primaryButtonTestTag = "quiz_results_root_cause_button",
                primaryButtonEnabled = missedOrSkippedCount > 0,
                showTakeQuizWhenEmpty = false,
                cloudSyncError = cloudSyncError,
                onOpenFullGapAnalysis = onViewGapAnalysis,
                generatingPracticeGapId = generatingPracticeGapId,
                onGeneratePractice = onGeneratePractice,
                isGeneratingGapPlan = isGeneratingGapPlan,
                onGenerateGapPlan = onGenerateGapPlan
            )
        }

        // 3. Responsive Quiz Actions (1 row on wide screens, 2 compact rows on phones)
        item(key = "quiz_actions") {
            SkillBridgeCard(modifier = Modifier.fillMaxWidth()) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                ) {
                    val isWide = maxWidth >= 520.dp
                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GradientPrimaryButton(
                                text = "Back to Dashboard",
                                onClick = onReturnDashboard,
                                horizontalPadding = 16.dp,
                                testTag = "quiz_results_dashboard_button"
                            )
                            if (missedOrSkippedCount > 0) {
                                OutlinedButton(
                                    onClick = onRetryMissed,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, ext.gap.copy(alpha = 0.5f)),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("quiz_retry_missed_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        tint = ext.gap,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Retry Missed ($missedOrSkippedCount)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ext.gap,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = onRetakeFullQuiz,
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("quiz_retake_full_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Retake Quiz",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = onChooseAnotherSubject,
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("quiz_switch_subject_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapHoriz,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Subjects",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                GradientPrimaryButton(
                                    text = "Back to Dashboard",
                                    onClick = onReturnDashboard,
                                    fullWidth = true,
                                    horizontalPadding = 10.dp,
                                    testTag = "quiz_results_dashboard_button",
                                    modifier = Modifier.weight(1.3f)
                                )
                                OutlinedButton(
                                    onClick = onChooseAnotherSubject,
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(0.75f)
                                        .heightIn(min = 48.dp)
                                        .testTag("quiz_switch_subject_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SwapHoriz,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Subjects",
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (missedOrSkippedCount > 0) {
                                    OutlinedButton(
                                        onClick = onRetryMissed,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, ext.gap.copy(alpha = 0.5f)),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("quiz_retry_missed_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = null,
                                            tint = ext.gap,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Retry Missed ($missedOrSkippedCount)",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ext.gap,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = onRetakeFullQuiz,
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("quiz_retake_full_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Retake Quiz",
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Topic Performance Breakdown
        if (session.topicBreakdown.isNotEmpty()) {
            item(key = "topic_breakdown") {
                SkillBridgeCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("topic_breakdown_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Performance by Topic",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        session.topicBreakdown.forEach { (topic, correct, topicTotal) ->
                            val ratio = correct.toFloat() / topicTotal.coerceAtLeast(1)
                            val barColor = when {
                                ratio >= 0.8f -> ext.mastery
                                ratio >= 0.6f -> MaterialTheme.colorScheme.primary
                                else -> ext.gap
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = topic,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "$correct / $topicTotal (${(ratio * 100).toInt()}%)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = barColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = barColor,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Prerequisite Skills to Reinforce (from incorrect/unanswered questions)
        if (session.prerequisiteGaps.isNotEmpty()) {
            item(key = "prerequisite_skills") {
                SkillBridgeCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("prerequisite_skills_card"),
                    containerColor = ext.aiNoticeSurface,
                    borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountTree,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Prerequisite Skills to Reinforce",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Text(
                            text = "Derived directly from the questions you missed or skipped in this quiz:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            session.prerequisiteGaps.forEach { (skill, count) ->
                                StatusPill(
                                    label = if (count > 1) "$skill ($count×)" else skill,
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onViewGapAnalysis,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Psychology,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open AI Gap Analysis", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // 5. Answer Review Header
        item(key = "answer_review_header") {
            SectionHeader(
                title = "Answer Review & Explanations",
                subtitle = "Compare your selections against correct answers, topics, and prerequisite skills",
                modifier = Modifier.testTag("answer_review_header")
            )
        }

        // 6. Answer Review Filter Chips (own item so scroll/focus reveals chips completely)
        item(key = "answer_review_filters") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(filterScrollState),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuizReviewFilter.entries.forEach { filter ->
                    val count = when (filter) {
                        QuizReviewFilter.ALL -> session.attempts.size
                        QuizReviewFilter.INCORRECT -> session.incorrectCount
                        QuizReviewFilter.CORRECT -> session.correctCount
                        QuizReviewFilter.UNANSWERED -> session.unansweredCount
                    }
                    FilterChip(
                        selected = session.reviewFilter == filter,
                        onClick = { onFilterSelected(filter) },
                        label = { Text("${filter.label} ($count)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("review_filter_${filter.name.lowercase()}")
                    )
                }
            }
        }

        if (filteredAttempts.isEmpty()) {
            item(key = "review_empty") {
                SkillBridgeCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No questions match this filter.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(filteredAttempts, key = { it.question.id }) { attempt ->
                val qNum = session.attempts.indexOfFirst { it.question.id == attempt.question.id } + 1
                AttemptReviewCard(
                    questionNumber = qNum,
                    attempt = attempt
                )
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

private fun Modifier.lazyListVerticalScrollbar(
    state: LazyListState,
    thumbColor: Color,
    width: Dp = 4.dp
): Modifier = drawWithContent {
    drawContent()
    val layoutInfo = state.layoutInfo
    val visibleItems = layoutInfo.visibleItemsInfo
    val totalCount = layoutInfo.totalItemsCount
    if (visibleItems.isEmpty() || totalCount == 0) return@drawWithContent
    if (!state.canScrollForward && !state.canScrollBackward) return@drawWithContent

    val viewportHeight = size.height
    if (viewportHeight <= 0f) return@drawWithContent

    val contentPaddingTotal = (layoutInfo.beforeContentPadding + layoutInfo.afterContentPadding).toFloat()
    val spacing = layoutInfo.mainAxisItemSpacing.toFloat()
    val averageItemHeight = (visibleItems.sumOf { it.size }.toFloat() / visibleItems.size) + spacing
    val estimatedTotalHeight = (averageItemHeight * totalCount + contentPaddingTotal)
        .coerceAtLeast(viewportHeight + 1f)
    val firstVisible = visibleItems.first()
    val rawOffset = firstVisible.index * averageItemHeight - firstVisible.offset + layoutInfo.beforeContentPadding
    val maxScrollOffset = (estimatedTotalHeight - viewportHeight).coerceAtLeast(1f)
    val estimatedOffset = rawOffset.coerceIn(0f, maxScrollOffset)

    val minThumbPx = 36.dp.toPx()
    val thumbHeight = ((viewportHeight / estimatedTotalHeight) * viewportHeight)
        .coerceIn(minThumbPx, viewportHeight)
    val scrollableTrack = (viewportHeight - thumbHeight).coerceAtLeast(0f)
    val thumbTop = (estimatedOffset / maxScrollOffset) * scrollableTrack

    val scrollbarWidthPx = width.toPx()
    val endInsetPx = 3.dp.toPx()
    val alpha = if (state.isScrollInProgress) 0.72f else 0.36f
    val cornerRadius = CornerRadius(scrollbarWidthPx / 2f, scrollbarWidthPx / 2f)

    drawRoundRect(
        color = thumbColor.copy(alpha = 0.10f),
        topLeft = Offset(size.width - scrollbarWidthPx - endInsetPx, 0f),
        size = Size(scrollbarWidthPx, viewportHeight),
        cornerRadius = cornerRadius
    )
    drawRoundRect(
        color = thumbColor.copy(alpha = alpha),
        topLeft = Offset(size.width - scrollbarWidthPx - endInsetPx, thumbTop),
        size = Size(scrollbarWidthPx, thumbHeight),
        cornerRadius = cornerRadius
    )
}

@Composable
private fun ResultStatTile(
    label: String,
    value: String,
    color: Color,
    container: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = container.copy(alpha = 0.6f)
    ) {
        Row(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = color,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AttemptReviewCard(
    questionNumber: Int,
    attempt: QuizResultAttempt
) {
    val ext = SkillBridgeTheme.colors
    val q = attempt.question
    val isSkipped = attempt.selectedOptionIndex == null

    val (badgeLabel, badgeBg, badgeFg, badgeIcon, cardBorder) = when {
        attempt.isCorrect -> ReviewBadgeMeta(
            "Correct",
            ext.masteryContainer,
            ext.onMasteryContainer,
            Icons.Rounded.CheckCircle,
            ext.mastery.copy(alpha = 0.35f)
        )
        isSkipped -> ReviewBadgeMeta(
            "Skipped",
            ext.focusContainer,
            ext.onFocusContainer,
            Icons.AutoMirrored.Rounded.HelpOutline,
            ext.focus.copy(alpha = 0.35f)
        )
        else -> ReviewBadgeMeta(
            "Incorrect",
            ext.gapContainer,
            ext.onGapContainer,
            Icons.Rounded.Cancel,
            ext.gap.copy(alpha = 0.4f)
        )
    }

    SkillBridgeCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = cardBorder
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header badges
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        label = "Question $questionNumber",
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                    StatusPill(
                        label = badgeLabel,
                        containerColor = badgeBg,
                        contentColor = badgeFg,
                        leadingIcon = badgeIcon
                    )
                }
                StatusPill(
                    label = "${q.topicLabel} • ${q.subTopic}",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            // Question Prompt
            Text(
                text = q.prompt,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            // User's answer (if incorrect or correct)
            if (attempt.selectedOptionIndex != null) {
                val chosenText = q.options.getOrNull(attempt.selectedOptionIndex).orEmpty()
                val chosenBg = if (attempt.isCorrect) ext.masteryContainer.copy(alpha = 0.45f) else ext.gapContainer.copy(alpha = 0.45f)
                val chosenFg = if (attempt.isCorrect) ext.onMasteryContainer else ext.onGapContainer
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = chosenBg
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (attempt.isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                            contentDescription = null,
                            tint = if (attempt.isCorrect) ext.mastery else ext.gap,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Your Answer",
                                style = MaterialTheme.typography.labelSmall,
                                color = chosenFg
                            )
                            Text(
                                text = "${'A' + attempt.selectedOptionIndex}. $chosenText",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // Explicit Correct Answer (shown whenever missed or skipped)
            if (!attempt.isCorrect) {
                val correctText = q.options.getOrNull(q.correctIndex).orEmpty()
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = ext.masteryContainer.copy(alpha = 0.5f)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = ext.mastery,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Correct Answer",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.onMasteryContainer
                            )
                            Text(
                                text = "${'A' + q.correctIndex}. $correctText",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Explanation box
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, ext.cardBorder)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Explanation",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = q.explanation,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Prerequisite skills tags
            if (q.prerequisiteSkills.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Prerequisites:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    q.prerequisiteSkills.forEach { prereq ->
                        StatusPill(
                            label = prereq,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }
    }
}

private data class ResultTone(
    val accent: Color,
    val track: Color,
    val bandLabel: String,
    val headline: String
)

private data class ReviewBadgeMeta(
    val label: String,
    val bg: Color,
    val fg: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val border: Color
)
