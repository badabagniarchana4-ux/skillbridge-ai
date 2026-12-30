package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AiTaskState
import com.example.model.NavDestination
import com.example.ui.SkillBridgeUiState
import com.example.ui.components.AiSampleNoticeBanner
import com.example.ui.components.DomainMasteryRadarChart
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.LocalDrawableImage
import com.example.ui.components.SectionHeader
import com.example.ui.components.SeverityBadge
import com.example.ui.components.SkillBridgeCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.SkillBridgeTheme

@Composable
fun GapAnalysisScreen(
    uiState: SkillBridgeUiState,
    onRunGapAnalysis: () -> Unit,
    onStartTopicQuiz: (String) -> Unit,
    onNavigate: (NavDestination) -> Unit,
    onStartRootCauseAnalysis: () -> Unit = {},
    onSelectDiagnosticAnswer: (String, Int) -> Unit = { _, _ -> },
    onSubmitDiagnosticChecks: () -> Unit = {},
    onToggleExpandedConfirmedGap: (String) -> Unit = {},
    onSelectProgressivePracticeOption: (String, String, Int) -> Unit = { _, _, _ -> },
    onSubmitGapReassessment: (String) -> Unit = {},
    onSyncConfirmedGapsToLearningPath: () -> Unit = {},
    onRetryRootCauseAnalysis: () -> Unit = {},
    onResetRootCauseEngine: () -> Unit = {},
    onGenerateProgressivePractice: (String) -> Unit = {},
    onGenerateGapPlan: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val ext = SkillBridgeTheme.colors
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Banner card
        item {
            SkillBridgeCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    ) {
                        LocalDrawableImage(
                            resId = R.drawable.img_ai_analysis_banner_1798631614793,
                            contentDescription = stringResource(R.string.cd_ai_banner),
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xE60F172A), Color(0xAA172554), Color(0x447C3AED))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatusPill(
                                label = "Diagnostic Intelligence",
                                containerColor = Color.White.copy(alpha = 0.16f),
                                contentColor = Color.White,
                                leadingIcon = Icons.Rounded.AutoAwesome
                            )
                            Text(
                                text = "AI Learning Gap Analysis",
                                style = MaterialTheme.typography.headlineLarge,
                                color = Color.White
                            )
                            Text(
                                text = uiState.aiSummary.lastUpdatedLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AiSampleNoticeBanner()
                        if (!uiState.cloudSyncError.isNullOrBlank()) {
                            Text(
                                text = "Cloud sync notice: ${uiState.cloudSyncError}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.gap
                            )
                        }
                        Text(
                            text = uiState.aiSummary.headline,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = uiState.aiSummary.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TrackChanges,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Recommended Focus Strategy",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = uiState.aiSummary.focusStrategy,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        when (val gapState = uiState.aiGapTaskState) {
                            is AiTaskState.Success -> Text(
                                text = gapState.message,
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.mastery
                            )
                            is AiTaskState.Error -> Text(
                                text = gapState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.gap
                            )
                            else -> Unit
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GradientPrimaryButton(
                                text = if (uiState.aiGapTaskState is AiTaskState.Loading) "Running Analysis..." else "Refresh AI Report",
                                onClick = onRunGapAnalysis,
                                enabled = uiState.aiGapTaskState !is AiTaskState.Loading,
                                leadingIcon = Icons.Rounded.AutoAwesome,
                                testTag = "gap_screen_refresh_button"
                            )
                            if (uiState.aiGapTaskState is AiTaskState.Loading) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                            } else {
                                OutlinedButton(
                                    onClick = { onNavigate(NavDestination.LEARNING_PATH) },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("View Path", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Interactive Root Cause Learning Gap Detection Engine
        item {
            val pendingIncorrect = uiState.quizSession.attempts.count { !it.isCorrect }
            RootCauseEngineSection(
                state = uiState.rootCauseState,
                pendingIncorrectCount = pendingIncorrect,
                hasFinishedQuiz = uiState.quizSession.isFinished,
                onStartAnalysis = onStartRootCauseAnalysis,
                onTakeQuiz = { onStartTopicQuiz("all") },
                onSelectDiagnosticAnswer = onSelectDiagnosticAnswer,
                onSubmitDiagnostics = onSubmitDiagnosticChecks,
                onToggleExpandedGap = onToggleExpandedConfirmedGap,
                onSelectPracticeOption = onSelectProgressivePracticeOption,
                onSubmitReassessment = onSubmitGapReassessment,
                onSyncLearningPath = onSyncConfirmedGapsToLearningPath,
                onOpenLearningPath = { onNavigate(NavDestination.LEARNING_PATH) },
                onRetry = onRetryRootCauseAnalysis,
                onReset = onResetRootCauseEngine,
                cloudSyncError = uiState.cloudSyncError,
                generatingPracticeGapId = uiState.generatingPracticeGapId,
                onGeneratePractice = onGenerateProgressivePractice,
                isGeneratingGapPlan = uiState.isGeneratingGapPlan,
                onGenerateGapPlan = onGenerateGapPlan
            )
        }

        // Radar chart comparison
        item {
            DomainMasteryRadarChart(domains = uiState.domainComparisons)
        }

        // Root-cause Gap Cards
        item {
            SectionHeader(
                title = "Detected Concept Gaps",
                subtitle = "Sorted by impact on your overall semester mastery"
            )
        }

        items(uiState.learningGaps, key = { it.id }) { gap ->
            SkillBridgeCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = gap.domain.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = gap.skillName,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        SeverityBadge(gap.severity)
                    }

                    Text(
                        text = gap.rootCause,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, ext.cardBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountTree,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Prerequisite Chain",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = gap.prerequisiteChain,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    Text(
                        text = "Action Plan: ${gap.recommendation}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPill(
                                label = "+${gap.estimatedGainPercent}% lift",
                                containerColor = ext.masteryContainer,
                                contentColor = ext.onMasteryContainer
                            )
                            StatusPill(
                                label = "${gap.confidencePercent}% match",
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        OutlinedButton(
                            onClick = { onStartTopicQuiz(gap.topicKey) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Drill Topic", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}
