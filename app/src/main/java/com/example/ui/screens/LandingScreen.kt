package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Verified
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.AiSampleNoticeBanner
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.LocalDrawableImage
import com.example.ui.components.SkillBridgeCard
import com.example.ui.components.SkillBridgeLogoMark
import com.example.ui.components.StatusPill
import com.example.ui.theme.SkillBridgeTheme

private data class FeatureHighlight(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val isPurple: Boolean
)

@Composable
fun LandingScreen(
    onExploreDashboard: () -> Unit,
    onStartQuiz: () -> Unit,
    onOpenGapAnalysis: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = SkillBridgeTheme.colors
    val features = listOf(
        FeatureHighlight(
            title = "AI Learning Gap Analysis",
            description = "Diagnose exact prerequisite gaps behind missed questions rather than just showing marks.",
            icon = Icons.Rounded.Psychology,
            isPurple = true
        ),
        FeatureHighlight(
            title = "Personalized Learning Path",
            description = "Auto-sequenced labs, briefs, and drills adapted dynamically to your weakest domains.",
            icon = Icons.Rounded.Route,
            isPurple = false
        ),
        FeatureHighlight(
            title = "Adaptive Smart Quizzes",
            description = "Interactive concept checks with instant rationales that recalibrate your mastery scores.",
            icon = Icons.Rounded.Quiz,
            isPurple = false
        ),
        FeatureHighlight(
            title = "Mastery Progress Analytics",
            description = "Visual multi-week growth curves, domain radar comparisons, and streak insights.",
            icon = Icons.Rounded.Insights,
            isPurple = true
        )
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Hero Banner Section
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.dp, ext.cardBorder),
                color = Color.Transparent
            ) {
                Box(
                    modifier = Modifier.background(
                        Brush.verticalGradient(listOf(ext.heroTintTop, MaterialTheme.colorScheme.surface, ext.heroTintBottom))
                    )
                ) {
                    BoxWithConstraints(modifier = Modifier.padding(20.dp)) {
                        val isWide = maxWidth >= 680.dp
                        if (isWide) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(24.dp)
                            ) {
                                HeroTextColumn(
                                    modifier = Modifier.weight(1.1f),
                                    onExploreDashboard = onExploreDashboard,
                                    onStartQuiz = onStartQuiz
                                )
                                HeroIllustrationBox(modifier = Modifier.weight(0.95f))
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                                HeroTextColumn(
                                    modifier = Modifier.fillMaxWidth(),
                                    onExploreDashboard = onExploreDashboard,
                                    onStartQuiz = onStartQuiz
                                )
                                HeroIllustrationBox(modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }
        }

        // Prototype Metrics Strip
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isWide = maxWidth >= 560.dp
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        LandingMetricTile("12,400+", "Active Learners", Modifier.weight(1f))
                        LandingMetricTile("94%", "Concept Retention", Modifier.weight(1f))
                        LandingMetricTile("38", "Skill Tracks", Modifier.weight(1f))
                        LandingMetricTile("2.4×", "Faster Mastery", Modifier.weight(1f))
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            LandingMetricTile("12,400+", "Active Learners", Modifier.weight(1f))
                            LandingMetricTile("94%", "Concept Retention", Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            LandingMetricTile("38", "Skill Tracks", Modifier.weight(1f))
                            LandingMetricTile("2.4×", "Faster Mastery", Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Sample AI Notice
        item {
            AiSampleNoticeBanner()
        }

        // Core Capabilities Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Built for Deep Concept Mastery",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Everything a modern college student needs to pinpoint learning gaps and turn weak topics into strengths.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val isWide = maxWidth >= 600.dp
                    if (isWide) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                FeatureHighlightCard(features[0], Modifier.weight(1f))
                                FeatureHighlightCard(features[1], Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                FeatureHighlightCard(features[2], Modifier.weight(1f))
                                FeatureHighlightCard(features[3], Modifier.weight(1f))
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            features.forEach { FeatureHighlightCard(it, Modifier.fillMaxWidth()) }
                        }
                    }
                }
            }
        }

        // How SkillBridge AI Works (3-step flow)
        item {
            SkillBridgeCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SkillBridgeLogoMark(size = 32.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "How Adaptive Mastery Works",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "From raw quiz attempts to targeted skill growth",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    WorkflowStepRow(
                        number = "1",
                        title = "Assess Your Baseline",
                        subtitle = "Take quick topic quizzes across DSA, OS, DBMS, ML, and Networks."
                    )
                    WorkflowStepRow(
                        number = "2",
                        title = "Uncover Hidden Learning Gaps",
                        subtitle = "Inspect root-cause diagnostics, weak prerequisites, and mastery scores."
                    )
                    WorkflowStepRow(
                        number = "3",
                        title = "Follow Your Mastery Path",
                        subtitle = "Work through bite-sized labs and drills to climb toward 85%+ mastery."
                    )
                }
            }
        }

        // Bottom CTA Banner
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = Color.Transparent
            ) {
                Box(
                    modifier = Modifier
                        .background(ext.bannerGradient, RoundedCornerShape(24.dp))
                        .padding(22.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatusPill(
                            label = "Ready to try the prototype?",
                            containerColor = Color.White.copy(alpha = 0.16f),
                            contentColor = Color.White,
                            leadingIcon = Icons.Rounded.Verified
                        )
                        Text(
                            text = "Jump into Aarav's live student dashboard or test the gap analyzer.",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Text(
                            text = "Completing a quiz or checking off learning path steps dynamically updates your dashboard mastery in real time.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = onExploreDashboard,
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("landing_bottom_dashboard_cta")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Open Dashboard",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = onOpenGapAnalysis,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("landing_gap_analysis_cta")
                            ) {
                                Text(
                                    text = "Gap Analysis",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun HeroTextColumn(
    onExploreDashboard: () -> Unit,
    onStartQuiz: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        StatusPill(
            label = "AI-Powered Adaptive Learning",
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            leadingIcon = Icons.Rounded.AutoAwesome
        )
        Text(
            text = "Beyond Marks,\nTowards Mastery.",
            style = MaterialTheme.typography.displayLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "SkillBridge AI transforms ordinary quiz scores into deep concept diagnostics, personalized roadmaps, and measurable academic growth.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GradientPrimaryButton(
                text = stringResource(R.string.cta_explore_dashboard),
                onClick = onExploreDashboard,
                trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                testTag = "landing_explore_dashboard_button"
            )
            OutlinedButton(
                onClick = onStartQuiz,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("landing_start_quiz_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.cta_start_quiz),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun HeroIllustrationBox(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surface)
    ) {
        LocalDrawableImage(
            resId = R.drawable.img_hero_learning_1798631614246,
            contentDescription = stringResource(R.string.cd_hero_illustration),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
        )
        Surface(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, SkillBridgeTheme.colors.cardBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(SkillBridgeTheme.colors.mastery)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Student Mastery +6.2% this week",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun LandingMetricTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    SkillBridgeCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun FeatureHighlightCard(
    item: FeatureHighlight,
    modifier: Modifier = Modifier
) {
    val iconColor = if (item.isPurple) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
    val iconContainer = if (item.isPurple) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }

    SkillBridgeCard(modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = item.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun WorkflowStepRow(
    number: String,
    title: String,
    subtitle: String
) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(SkillBridgeTheme.colors.primaryGradient),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
