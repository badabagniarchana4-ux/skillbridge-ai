package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AiTaskState
import com.example.model.GAP_RESOLUTION_THRESHOLD_PERCENT
import com.example.model.GapStatus
import com.example.ui.SkillBridgeUiState
import com.example.ui.components.AiSampleNoticeBanner
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.LearningPathTimelineRow
import com.example.ui.components.SkillBridgeCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.SkillBridgeTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LearningPathScreen(
    uiState: SkillBridgeUiState,
    onToggleStep: (String) -> Unit,
    onRegeneratePath: () -> Unit,
    onStartTopicQuiz: (String) -> Unit,
    modifier: Modifier = Modifier,
    onGeneratePlanFromConfirmedGaps: () -> Unit = {},
    onToggleExpandedGap: (String) -> Unit = {},
    onGenerateProgressivePractice: (String) -> Unit = {},
    onSelectProgressivePracticeOption: (String, String, Int) -> Unit = { _, _, _ -> },
    onSubmitGapReassessment: (String) -> Unit = {},
    onOpenGapAnalysis: () -> Unit = {}
) {
    val ext = SkillBridgeTheme.colors
    var selectedFilter by remember { mutableStateOf("All") }
    val filters = listOf("All", "Up Next", "Completed", "Pending")

    val completedCount = uiState.learningPath.count { it.isCompleted }
    val totalCount = uiState.learningPath.size.coerceAtLeast(1)
    val progressFraction = completedCount.toFloat() / totalCount
    val remainingMinutes = uiState.learningPath.filter { !it.isCompleted }.sumOf { it.durationMinutes }

    val filteredSteps = when (selectedFilter) {
        "Up Next" -> uiState.learningPath.filter { it.isCurrent }
        "Completed" -> uiState.learningPath.filter { it.isCompleted }
        "Pending" -> uiState.learningPath.filter { !it.isCompleted }
        else -> uiState.learningPath
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Summary Banner
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = Color.Transparent
            ) {
                Box(
                    modifier = Modifier
                        .background(ext.bannerGradient, RoundedCornerShape(24.dp))
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                label = "Adaptive Mastery Track",
                                containerColor = Color.White.copy(alpha = 0.16f),
                                contentColor = Color.White,
                                leadingIcon = Icons.Rounded.AutoAwesome
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "$remainingMinutes min left",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
                            }
                        }

                        Text(
                            text = "Personalized Learning Path",
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White
                        )
                        Text(
                            text = "Check off steps as you study — each completed milestone lifts your mastery score and unlocks the next recommended topic.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.85f)
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "$completedCount of ${uiState.learningPath.size} completed",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                                Text(
                                    text = "${(progressFraction * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progressFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = Color(0xFF93C5FD),
                                trackColor = Color.White.copy(alpha = 0.22f)
                            )
                        }
                    }
                }
            }
        }

        item {
            AiSampleNoticeBanner(
                text = if (uiState.isAiLiveEnabled) {
                    "Powered by Gemini via Firebase AI Logic • Progress saved to Cloud Firestore"
                } else {
                    "Sample AI preview — live Gemini insights require Firebase AI Logic."
                }
            )
        }

        // Personalized Plan Generator from Confirmed Gaps (up to 3)
        item(key = "three_gap_plan_card") {
            val allGaps = uiState.practiceHubGaps.ifEmpty { uiState.rootCauseState.confirmedGaps }
            val targetedGaps = allGaps.sortedBy { if (it.isResolved) 1 else 0 }.take(3)
            val resolvedCount = allGaps.count { it.isResolved }

            SkillBridgeCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("three_gap_plan_card"),
                borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "3-Gap Improvement Plan",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (allGaps.isEmpty()) {
                                    "Confirm gaps with Root Cause Analysis to unlock a tailored plan."
                                } else {
                                    "$resolvedCount of ${allGaps.size} confirmed gap(s) resolved • Score $GAP_RESOLUTION_THRESHOLD_PERCENT%+ to close each gap."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (allGaps.isNotEmpty()) {
                            StatusPill(
                                label = "$resolvedCount/${allGaps.size} Resolved",
                                containerColor = if (resolvedCount == allGaps.size) ext.masteryContainer else ext.focusContainer,
                                contentColor = if (resolvedCount == allGaps.size) ext.onMasteryContainer else ext.onFocusContainer
                            )
                        }
                    }

                    if (targetedGaps.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            targetedGaps.forEach { gap ->
                                StatusPill(
                                    label = "${gap.missingSkillName} (${gap.status.label})",
                                    containerColor = when {
                                        gap.isResolved -> ext.masteryContainer
                                        gap.status == GapStatus.IN_PROGRESS -> ext.focusContainer
                                        else -> ext.gapContainer
                                    },
                                    contentColor = when {
                                        gap.isResolved -> ext.onMasteryContainer
                                        gap.status == GapStatus.IN_PROGRESS -> ext.onFocusContainer
                                        else -> ext.onGapContainer
                                    }
                                )
                            }
                        }
                    }

                    if (!uiState.gapPlanErrorMessage.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = ext.gapContainer.copy(alpha = 0.45f)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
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
                                    text = uiState.gapPlanErrorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.onGapContainer
                                )
                            }
                        }
                    } else if (!uiState.gapPlanStatusMessage.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = ext.masteryContainer.copy(alpha = 0.45f)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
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
                                    text = uiState.gapPlanStatusMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.onMasteryContainer
                                )
                            }
                        }
                    }

                    if (allGaps.isNotEmpty()) {
                        GradientPrimaryButton(
                            text = if (uiState.isGeneratingGapPlan) {
                                "Generating Plan from Confirmed Gaps..."
                            } else {
                                "Generate Plan from ${targetedGaps.size} Confirmed Gap(s)"
                            },
                            onClick = onGeneratePlanFromConfirmedGaps,
                            enabled = !uiState.isGeneratingGapPlan,
                            fullWidth = true,
                            leadingIcon = Icons.Rounded.AutoAwesome,
                            testTag = "path_generate_3gap_plan_button"
                        )
                    } else {
                        OutlinedButton(
                            onClick = onOpenGapAnalysis,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("path_open_root_cause_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Psychology,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Run Root Cause Analysis")
                        }
                    }
                }
            }
        }

        // Filters + Regenerate button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filters) { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = { Text(filter) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(
                    onClick = onRegeneratePath,
                    enabled = uiState.aiPathTaskState !is AiTaskState.Loading,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("path_screen_regenerate_button")
                ) {
                    if (uiState.aiPathTaskState is AiTaskState.Loading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Regenerate", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Timeline Card
        item {
            SkillBridgeCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    if (filteredSteps.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "No steps in this filter",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Switch filters to view your full adaptive learning roadmap.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        filteredSteps.forEachIndexed { index, step ->
                            LearningPathTimelineRow(
                                step = step,
                                isLast = index == filteredSteps.lastIndex,
                                onToggleComplete = { onToggleStep(step.id) },
                                onPracticeTopic = { onStartTopicQuiz(step.topicKey) }
                            )
                        }
                    }
                }
            }
        }

        // Confirmed Gaps Practice & Re-Evaluation Hub
        if (uiState.practiceHubGaps.isNotEmpty()) {
            item(key = "practice_hub_header") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Confirmed Gaps • Practice & Re-Evaluation",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Work from Basic → Application → Mastery. Instant explanations appear after every answer.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(uiState.practiceHubGaps, key = { "hub_${it.id}" }) { gap ->
                ConfirmedGapCard(
                    gap = gap,
                    isExpanded = uiState.rootCauseState.expandedGapId == gap.id,
                    isReassessing = uiState.rootCauseState.isReassessingGapId == gap.id,
                    onToggleExpand = { onToggleExpandedGap(gap.id) },
                    onSelectPracticeOption = { qId, optIdx ->
                        onSelectProgressivePracticeOption(gap.id, qId, optIdx)
                    },
                    onSubmitReassessment = { onSubmitGapReassessment(gap.id) },
                    isGeneratingPractice = uiState.generatingPracticeGapId == gap.id,
                    onGeneratePractice = { onGenerateProgressivePractice(gap.id) }
                )
            }
        }

        // Topic Performance Tracker
        if (uiState.topicProgress.isNotEmpty()) {
            item(key = "topic_progress_tracker") {
                SkillBridgeCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("topic_progress_tracker_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Topic Performance Tracker",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        uiState.topicProgress.values.sortedBy { it.masteryPercent }.forEach { tp ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, ext.cardBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = tp.topicLabel,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${tp.masteryPercent}% mastery",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { (tp.masteryPercent / 100f).coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(50)),
                                        color = when {
                                            tp.masteryPercent >= 80 -> ext.mastery
                                            tp.masteryPercent >= 65 -> ext.focus
                                            else -> ext.gap
                                        },
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        StatusPill(
                                            label = "Quiz Acc: ${tp.accuracyPercent}%",
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (tp.practiceAnsweredCount > 0L) {
                                            StatusPill(
                                                label = "Practice: ${tp.practiceCorrectCount}/${tp.practiceAnsweredCount}",
                                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                        if (tp.resolvedGapCount > 0L) {
                                            StatusPill(
                                                label = "${tp.resolvedGapCount} resolved",
                                                containerColor = ext.masteryContainer,
                                                contentColor = ext.onMasteryContainer
                                            )
                                        }
                                        if (tp.activeGapCount > 0L) {
                                            StatusPill(
                                                label = "${tp.activeGapCount} active",
                                                containerColor = ext.gapContainer,
                                                contentColor = ext.onGapContainer
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Key Concepts Breakdown
        item {
            SkillBridgeCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Key Concepts Covered",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val allConcepts = uiState.learningPath.flatMap { it.keyConcepts }.distinct()
                        items(allConcepts) { concept ->
                            StatusPill(
                                label = concept,
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}
