package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AiTaskState
import com.example.model.ChartTimeframe
import com.example.model.GapStatus
import com.example.model.NavDestination
import com.example.model.SkillTier
import com.example.ui.SkillBridgeUiState
import com.example.ui.components.AiSampleNoticeBanner
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.KpiStatCard
import com.example.ui.components.LearningPathTimelineRow
import com.example.ui.components.LearningProgressChartCard
import com.example.ui.components.LocalDrawableImage
import com.example.ui.components.QuizScoreCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SeverityBadge
import com.example.ui.components.SkillBridgeCard
import com.example.ui.components.SkillProgressRow
import com.example.ui.components.StatusPill
import com.example.ui.theme.SkillBridgeTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    uiState: SkillBridgeUiState,
    onStartQuiz: (String) -> Unit,
    onTimeframeSelected: (ChartTimeframe) -> Unit,
    onChartPointSelected: (Int) -> Unit,
    onRunGapAnalysis: () -> Unit,
    onRegeneratePath: () -> Unit,
    onTogglePathStep: (String) -> Unit,
    onNavigate: (NavDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = SkillBridgeTheme.colors
    val strongSkills = uiState.skills.filter { it.tier == SkillTier.STRONG }
    val weakSkills = uiState.skills.filter { it.tier == SkillTier.WEAK }.sortedBy { it.masteryPercent }
    val masteredCount = strongSkills.size
    val totalSkills = uiState.skills.size
    val completedPathCount = uiState.learningPath.count { it.isCompleted }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 1. Welcome Banner with Start Quiz button
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, ext.cardBorder)
            ) {
                Box(
                    modifier = Modifier.background(
                        Brush.linearGradient(listOf(ext.heroTintTop, MaterialTheme.colorScheme.surface, ext.heroTintBottom)),
                        RoundedCornerShape(24.dp)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    StatusPill(
                                        label = "${uiState.studentProfile.streakDays}-day streak",
                                        containerColor = ext.focusContainer,
                                        contentColor = ext.onFocusContainer,
                                        leadingIcon = Icons.Rounded.LocalFireDepartment
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    StatusPill(
                                        label = uiState.studentProfile.levelLabel,
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Welcome back, ${uiState.studentProfile.firstName}!",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "You're ${uiState.studentProfile.overallMasteryPercent}% toward semester mastery. Closing 2 weak skills can push you past 85%.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            LocalDrawableImage(
                                resId = R.drawable.img_student_avatar_1798631615549,
                                contentDescription = stringResource(R.string.cd_student_avatar),
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(CircleShape)
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GradientPrimaryButton(
                                text = stringResource(R.string.cta_start_quiz),
                                onClick = { onStartQuiz("all") },
                                leadingIcon = Icons.Rounded.PlayArrow,
                                testTag = "dashboard_start_quiz_button"
                            )
                            OutlinedButton(
                                onClick = { onNavigate(NavDestination.GAP_ANALYSIS) },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("dashboard_gap_analysis_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Psychology,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Gap Insights",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Student Performance Overview (4 KPI Stat Cards)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(
                    title = "Performance Overview",
                    subtitle = "${uiState.studentProfile.program} • ${uiState.studentProfile.semester}"
                )
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val isWide = maxWidth >= 680.dp
                    val kpiMastery = @Composable { m: Modifier ->
                        KpiStatCard(
                            title = "Overall Mastery",
                            value = "${uiState.studentProfile.overallMasteryPercent}%",
                            supportingText = "${uiState.studentProfile.xpPoints} XP earned",
                            trendText = "+${uiState.studentProfile.weeklyMasteryDelta}%",
                            isPositiveTrend = true,
                            icon = Icons.AutoMirrored.Rounded.TrendingUp,
                            accentColor = MaterialTheme.colorScheme.primary,
                            accentContainer = MaterialTheme.colorScheme.primaryContainer,
                            modifier = m
                        )
                    }
                    val kpiQuiz = @Composable { m: Modifier ->
                        KpiStatCard(
                            title = "Avg Quiz Score",
                            value = "${uiState.studentProfile.avgQuizScore}%",
                            supportingText = "${uiState.studentProfile.totalQuizzesTaken} quizzes taken",
                            trendText = "+4.1%",
                            isPositiveTrend = true,
                            icon = Icons.Rounded.Quiz,
                            accentColor = MaterialTheme.colorScheme.secondary,
                            accentContainer = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = m
                        )
                    }
                    val kpiSkills = @Composable { m: Modifier ->
                        KpiStatCard(
                            title = "Skills Mastered",
                            value = "$masteredCount / $totalSkills",
                            supportingText = "${weakSkills.size} weak topics flagged",
                            trendText = "Active",
                            isPositiveTrend = true,
                            icon = Icons.Rounded.EmojiEvents,
                            accentColor = ext.mastery,
                            accentContainer = ext.masteryContainer,
                            modifier = m
                        )
                    }
                    val kpiStreak = @Composable { m: Modifier ->
                        KpiStatCard(
                            title = "Study Streak",
                            value = "${uiState.studentProfile.streakDays} Days",
                            supportingText = "Best: ${uiState.studentProfile.bestStreakDays} days",
                            trendText = "${uiState.studentProfile.studyHoursThisWeek}h",
                            isPositiveTrend = true,
                            icon = Icons.Rounded.LocalFireDepartment,
                            accentColor = ext.focus,
                            accentContainer = ext.focusContainer,
                            modifier = m
                        )
                    }

                    if (isWide) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            kpiMastery(Modifier.weight(1f))
                            kpiQuiz(Modifier.weight(1f))
                            kpiSkills(Modifier.weight(1f))
                            kpiStreak(Modifier.weight(1f))
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                kpiMastery(Modifier.weight(1f))
                                kpiQuiz(Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                kpiSkills(Modifier.weight(1f))
                                kpiStreak(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // 2b. Gap Resolution & Learning Progress Summary Card
        item(key = "dashboard_gap_resolution_progress") {
            val allGaps = uiState.practiceHubGaps.ifEmpty { uiState.rootCauseState.confirmedGaps }
            val resolvedCount = allGaps.count { it.isResolved }
            val inProgressCount = allGaps.count { it.status == GapStatus.IN_PROGRESS }
            val activeCount = allGaps.count { it.status == GapStatus.ACTIVE }
            val totalGaps = allGaps.size
            val gapFraction = if (totalGaps > 0) resolvedCount.toFloat() / totalGaps else 0f
            val planFraction = completedPathCount.toFloat() / uiState.learningPath.size.coerceAtLeast(1)

            SkillBridgeCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dashboard_gap_resolution_card"),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Gap Resolution & Learning Progress",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (totalGaps == 0) {
                                    "Run Root Cause Analysis to track and close prerequisite gaps."
                                } else {
                                    "$resolvedCount of $totalGaps confirmed gap(s) resolved • $completedPathCount/${uiState.learningPath.size} plan steps done"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (totalGaps > 0) {
                            StatusPill(
                                label = "${(gapFraction * 100).toInt()}% closed",
                                containerColor = if (resolvedCount == totalGaps) ext.masteryContainer else ext.focusContainer,
                                contentColor = if (resolvedCount == totalGaps) ext.onMasteryContainer else ext.onFocusContainer
                            )
                        }
                    }

                    if (totalGaps > 0) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Confirmed Gaps Resolved",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "$resolvedCount / $totalGaps",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            LinearProgressIndicator(
                                progress = { gapFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = ext.mastery,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatusPill(
                                label = "$resolvedCount Resolved",
                                containerColor = ext.masteryContainer,
                                contentColor = ext.onMasteryContainer
                            )
                            StatusPill(
                                label = "$inProgressCount In Progress",
                                containerColor = ext.focusContainer,
                                contentColor = ext.onFocusContainer
                            )
                            StatusPill(
                                label = "$activeCount Active",
                                containerColor = ext.gapContainer,
                                contentColor = ext.onGapContainer
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Personalized Plan Completion",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$completedPathCount / ${uiState.learningPath.size} steps",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        LinearProgressIndicator(
                            progress = { planFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }

                    if (uiState.topicProgress.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            uiState.topicProgress.values.sortedBy { it.masteryPercent }.take(4).forEach { tp ->
                                StatusPill(
                                    label = "${tp.topicLabel}: ${tp.accuracyPercent}% acc",
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GradientPrimaryButton(
                            text = "Continue Plan",
                            onClick = { onNavigate(NavDestination.LEARNING_PATH) },
                            leadingIcon = Icons.Rounded.Route,
                            testTag = "dashboard_continue_plan_button"
                        )
                        OutlinedButton(
                            onClick = {
                                onNavigate(if (totalGaps > 0) NavDestination.LEARNING_PATH else NavDestination.GAP_ANALYSIS)
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("dashboard_practice_gaps_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Psychology,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (totalGaps > 0) "Practice Gaps" else "Analyze Gaps")
                        }
                    }
                }
            }
        }

        // 3. Quiz Score Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(
                    title = "Recent Quiz Scores",
                    subtitle = "Tap any subject card to launch a targeted retake",
                    actionLabel = "All Quizzes",
                    onActionClick = { onStartQuiz("all") }
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(end = 4.dp)
                ) {
                    items(uiState.quizScores, key = { it.id }) { quiz ->
                        QuizScoreCard(
                            data = quiz,
                            onPracticeClick = { onStartQuiz(quiz.topicKey) },
                            modifier = Modifier.width(264.dp)
                        )
                    }
                }
            }
        }

        // 4. Learning Progress Chart
        item {
            LearningProgressChartCard(
                allPoints = uiState.progressPoints,
                timeframe = uiState.selectedTimeframe,
                selectedIndex = uiState.selectedChartPointIndex,
                onTimeframeSelected = onTimeframeSelected,
                onPointSelected = onChartPointSelected
            )
        }

        // 5. Weak Skills & Strong Skills Sections
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isWide = maxWidth >= 680.dp
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        WeakSkillsCard(
                            weakSkills = weakSkills,
                            onPractice = onStartQuiz,
                            onViewAll = { onNavigate(NavDestination.SKILLS) },
                            modifier = Modifier.weight(1f)
                        )
                        StrongSkillsCard(
                            strongSkills = strongSkills,
                            onViewAll = { onNavigate(NavDestination.SKILLS) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        WeakSkillsCard(
                            weakSkills = weakSkills,
                            onPractice = onStartQuiz,
                            onViewAll = { onNavigate(NavDestination.SKILLS) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        StrongSkillsCard(
                            strongSkills = strongSkills,
                            onViewAll = { onNavigate(NavDestination.SKILLS) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // 6. AI Learning Gap Analysis Section
        item {
            SkillBridgeCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    // Header Banner Image with Overlay Text
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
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
                                        listOf(
                                            Color(0xE00F172A),
                                            Color(0x99172554),
                                            Color(0x337C3AED)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatusPill(
                                label = "AI Diagnostic Engine",
                                containerColor = Color.White.copy(alpha = 0.16f),
                                contentColor = Color.White,
                                leadingIcon = Icons.Rounded.AutoAwesome
                            )
                            Text(
                                text = "AI Learning Gap Analysis",
                                style = MaterialTheme.typography.headlineMedium,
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

                        Text(
                            text = uiState.aiSummary.headline,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = uiState.aiSummary.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Top 2 detected gap snippets
                        uiState.learningGaps.take(2).forEach { gap ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, ext.cardBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = gap.skillName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        SeverityBadge(gap.severity)
                                    }
                                    Text(
                                        text = gap.rootCause,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Est. +${gap.estimatedGainPercent}% mastery lift • ${gap.confidencePercent}% diagnostic match",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary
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
                                text = if (uiState.aiGapTaskState is AiTaskState.Loading) "Analyzing..." else "Analyze My Gaps",
                                onClick = onRunGapAnalysis,
                                enabled = uiState.aiGapTaskState !is AiTaskState.Loading,
                                leadingIcon = Icons.Rounded.AutoAwesome,
                                testTag = "dashboard_run_ai_gap_button"
                            )
                            if (uiState.aiGapTaskState is AiTaskState.Loading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.5.dp
                                )
                            } else {
                                OutlinedButton(
                                    onClick = { onNavigate(NavDestination.GAP_ANALYSIS) },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Full Report", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 7. Personalized Learning Path Section
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(
                    title = "Personalized Learning Path",
                    subtitle = "$completedPathCount of ${uiState.learningPath.size} adaptive steps completed",
                    actionLabel = "Full Path",
                    onActionClick = { onNavigate(NavDestination.LEARNING_PATH) }
                )

                SkillBridgeCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            StatusPill(
                                label = "Adaptive Sequence",
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                leadingIcon = Icons.Rounded.AutoAwesome
                            )
                            OutlinedButton(
                                onClick = onRegeneratePath,
                                enabled = uiState.aiPathTaskState !is AiTaskState.Loading,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("dashboard_regenerate_path_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (uiState.aiPathTaskState is AiTaskState.Loading) "Updating..." else "Refresh",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        if (uiState.aiPathTaskState is AiTaskState.Error) {
                            Text(
                                text = uiState.aiPathTaskState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.gap,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }

                        val previewSteps = uiState.learningPath.take(4)
                        previewSteps.forEachIndexed { index, step ->
                            LearningPathTimelineRow(
                                step = step,
                                isLast = index == previewSteps.lastIndex,
                                onToggleComplete = { onTogglePathStep(step.id) },
                                onPracticeTopic = { onStartQuiz(step.topicKey) }
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun WeakSkillsCard(
    weakSkills: List<com.example.model.SkillMetric>,
    onPractice: (String) -> Unit,
    onViewAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = SkillBridgeTheme.colors
    SkillBridgeCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ext.gapContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = ext.gap,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Weak Skills",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Prioritize these to close gaps fast",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                StatusPill(
                    label = "${weakSkills.size}",
                    containerColor = ext.gapContainer,
                    contentColor = ext.onGapContainer
                )
            }
            weakSkills.forEach { skill ->
                SkillProgressRow(
                    skill = skill,
                    onPracticeClick = { onPractice(skill.topicKey) }
                )
            }
            OutlinedButton(
                onClick = onViewAll,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text("Inspect Full Skills Matrix", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun StrongSkillsCard(
    strongSkills: List<com.example.model.SkillMetric>,
    onViewAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = SkillBridgeTheme.colors
    SkillBridgeCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ext.masteryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = ext.mastery,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Strong Skills",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Consistently exceeding mastery targets",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                StatusPill(
                    label = "${strongSkills.size}",
                    containerColor = ext.masteryContainer,
                    contentColor = ext.onMasteryContainer
                )
            }
            strongSkills.forEach { skill ->
                SkillProgressRow(skill = skill)
            }
            OutlinedButton(
                onClick = onViewAll,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text("Explore All Strengths", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
