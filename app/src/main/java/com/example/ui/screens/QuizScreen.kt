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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.QuizQuestionBank
import com.example.model.QuizReviewFilter
import com.example.model.QuizScoreCardData
import com.example.model.QuizSessionState
import com.example.model.QuizSubjectOption
import com.example.model.RootCauseEngineState
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.SkillBridgeCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.SkillBridgeTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuizScreen(
    session: QuizSessionState,
    quizScores: List<QuizScoreCardData>,
    onSelectTopic: (String) -> Unit,
    onBeginQuiz: () -> Unit,
    onReturnToLobby: () -> Unit,
    onSelectOption: (Int) -> Unit,
    onJumpToQuestion: (Int) -> Unit,
    onPreviousQuestion: () -> Unit,
    onNextQuestion: () -> Unit,
    onRequestSubmitQuiz: () -> Unit,
    onConfirmSubmitQuiz: () -> Unit,
    onDismissSubmitDialog: () -> Unit,
    onSelectReviewFilter: (QuizReviewFilter) -> Unit,
    onRetryMissed: () -> Unit,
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
    if (session.isFinished) {
        QuizResultsContent(
            session = session,
            onFilterSelected = onSelectReviewFilter,
            onRetakeFullQuiz = onBeginQuiz,
            onRetryMissed = onRetryMissed,
            onChooseAnotherSubject = onReturnToLobby,
            onReturnDashboard = onReturnDashboard,
            onViewGapAnalysis = onViewGapAnalysis,
            onAnalyzeRootCauses = onAnalyzeRootCauses,
            rootCauseState = rootCauseState,
            cloudSyncError = cloudSyncError,
            onSelectDiagnosticAnswer = onSelectDiagnosticAnswer,
            onSubmitDiagnosticChecks = onSubmitDiagnosticChecks,
            onToggleExpandedConfirmedGap = onToggleExpandedConfirmedGap,
            onSelectProgressivePracticeOption = onSelectProgressivePracticeOption,
            onSubmitGapReassessment = onSubmitGapReassessment,
            onSyncConfirmedGapsToLearningPath = onSyncConfirmedGapsToLearningPath,
            onOpenLearningPath = onOpenLearningPath,
            onRetryRootCauseAnalysis = onRetryRootCauseAnalysis,
            onResetRootCauseEngine = onResetRootCauseEngine,
            generatingPracticeGapId = generatingPracticeGapId,
            onGeneratePractice = onGeneratePractice,
            isGeneratingGapPlan = isGeneratingGapPlan,
            onGenerateGapPlan = onGenerateGapPlan,
            modifier = modifier
        )
        return
    }

    if (session.showSubmitConfirmDialog) {
        val unansweredCount = session.questions.count { !session.selectedAnswers.containsKey(it.id) }
        AlertDialog(
            onDismissRequest = onDismissSubmitDialog,
            title = { Text("Submit Quiz?") },
            text = {
                Text("You still have $unansweredCount unanswered question(s). Unanswered items will be marked skipped and counted as incorrect when calculating your score.")
            },
            confirmButton = {
                TextButton(
                    onClick = onConfirmSubmitQuiz,
                    modifier = Modifier.testTag("confirm_submit_quiz_button")
                ) {
                    Text("Submit Now")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissSubmitDialog) {
                    Text("Keep Answering")
                }
            }
        )
    }

    if (!session.isStarted) {
        SubjectSelectionLobby(
            selectedTopicKey = session.selectedTopicKey,
            quizScores = quizScores,
            onSelectTopic = onSelectTopic,
            onBeginQuiz = onBeginQuiz,
            modifier = modifier
        )
    } else {
        ActiveQuizContent(
            session = session,
            onReturnToLobby = onReturnToLobby,
            onSelectOption = onSelectOption,
            onJumpToQuestion = onJumpToQuestion,
            onPreviousQuestion = onPreviousQuestion,
            onNextQuestion = onNextQuestion,
            onRequestSubmitQuiz = onRequestSubmitQuiz,
            modifier = modifier
        )
    }
}

@Composable
private fun SubjectSelectionLobby(
    selectedTopicKey: String,
    quizScores: List<QuizScoreCardData>,
    onSelectTopic: (String) -> Unit,
    onBeginQuiz: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = SkillBridgeTheme.colors
    val subjects = QuizQuestionBank.subjects
    val activeSubject = subjects.firstOrNull { it.topicKey == selectedTopicKey } ?: subjects.first()

    Column(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(
                        label = "10 Questions • Full Diagnostic Review",
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        leadingIcon = Icons.Rounded.AutoAwesome
                    )
                    Text(
                        text = "Select a Subject",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tap any subject card below to select it, then click Start Quiz to jump straight to Question 1 of 10.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Responsive subject cards grid
            item {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val isWide = maxWidth >= 600.dp
                    if (isWide) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            subjects.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    pair.forEach { option ->
                                        SubjectOptionCard(
                                            option = option,
                                            isSelected = option.topicKey == selectedTopicKey,
                                            previousScore = quizScores.firstOrNull { it.topicKey == option.topicKey }?.scorePercent,
                                            onClick = { onSelectTopic(option.topicKey) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (pair.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            subjects.forEach { option ->
                                SubjectOptionCard(
                                    option = option,
                                    isSelected = option.topicKey == selectedTopicKey,
                                    previousScore = quizScores.firstOrNull { it.topicKey == option.topicKey }?.scorePercent,
                                    onClick = { onSelectTopic(option.topicKey) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(6.dp)) }
        }

        // Persistent prominent Start Quiz bar — always visible on mobile and desktop
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("quiz_sticky_launch_bar"),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            shadowElevation = 6.dp
        ) {
            Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
                HorizontalDivider(color = ext.cardBorder)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SELECTED SUBJECT",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = activeSubject.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("selected_subject_title")
                        )
                        Text(
                            text = "${activeSubject.questionCount} questions • ~${activeSubject.estimatedMinutes} min",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    GradientPrimaryButton(
                        text = "Start Quiz",
                        onClick = onBeginQuiz,
                        leadingIcon = Icons.Rounded.PlayArrow,
                        testTag = "quiz_lobby_start_button"
                    )
                }
            }
        }
    }
}

@Composable
private fun SubjectOptionCard(
    option: QuizSubjectOption,
    isSelected: Boolean,
    previousScore: Int?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = SkillBridgeTheme.colors
    SkillBridgeCard(
        modifier = modifier
            .semantics { selected = isSelected }
            .testTag("subject_card_${option.topicKey}"),
        onClick = onClick,
        containerColor = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        borderColor = if (isSelected) MaterialTheme.colorScheme.primary else ext.cardBorder,
        borderWidth = if (isSelected) 2.dp else 1.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        label = option.shortCode,
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    if (previousScore != null) {
                        val (bg, fg) = when {
                            previousScore >= 85 -> ext.masteryContainer to ext.onMasteryContainer
                            previousScore >= 68 -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
                            else -> ext.focusContainer to ext.onFocusContainer
                        }
                        StatusPill(label = "Best: $previousScore%", containerColor = bg, contentColor = fg)
                    }
                }
                if (isSelected) {
                    StatusPill(
                        label = "Selected",
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White,
                        leadingIcon = Icons.Rounded.CheckCircle
                    )
                }
            }
            Text(
                text = option.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = option.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Quiz,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${option.questionCount} questions",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "~${option.estimatedMinutes} min",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveQuizContent(
    session: QuizSessionState,
    onReturnToLobby: () -> Unit,
    onSelectOption: (Int) -> Unit,
    onJumpToQuestion: (Int) -> Unit,
    onPreviousQuestion: () -> Unit,
    onNextQuestion: () -> Unit,
    onRequestSubmitQuiz: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = SkillBridgeTheme.colors
    val question = session.questions.getOrNull(session.currentIndex) ?: return
    val total = session.questions.size
    val answeredCount = session.questions.count { session.selectedAnswers.containsKey(it.id) }
    val selectedOption = session.selectedAnswers[question.id]
    val isLastQuestion = session.currentIndex == total - 1

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + Progress + Submit Shortcut
        item {
            SkillBridgeCard(modifier = Modifier.fillMaxWidth()) {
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
                                text = session.selectedSubjectTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Question ${session.currentIndex + 1} of $total • $answeredCount/$total answered",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = onReturnToLobby,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Change Subject")
                        }
                    }

                    LinearProgressIndicator(
                        progress = { answeredCount.toFloat() / total.coerceAtLeast(1) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primaryContainer
                    )

                    // Interactive 1..10 question navigator strip
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(session.questions) { idx, q ->
                            val isCurrent = idx == session.currentIndex
                            val isAnswered = session.selectedAnswers.containsKey(q.id)
                            val bg = when {
                                isCurrent -> MaterialTheme.colorScheme.primary
                                isAnswered -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                            val fg = when {
                                isCurrent -> Color.White
                                isAnswered -> MaterialTheme.colorScheme.onPrimaryContainer
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Surface(
                                onClick = { onJumpToQuestion(idx) },
                                shape = CircleShape,
                                color = bg,
                                border = if (isCurrent) BorderStroke(2.dp, MaterialTheme.colorScheme.secondary) else null,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("quiz_nav_q_${idx + 1}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = fg,
                                        fontWeight = if (isCurrent || isAnswered) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Question Card with topic & prerequisite metadata
        item {
            SkillBridgeCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusPill(
                            label = question.topicLabel,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        StatusPill(
                            label = question.subTopic,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                        StatusPill(
                            label = question.difficulty,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }

                    Text(
                        text = question.prompt,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    // Selectable options A-D
                    question.options.forEachIndexed { idx, optionText ->
                        val isPicked = selectedOption == idx
                        val badgeLabel = ('A' + idx).toString()

                        Surface(
                            onClick = { onSelectOption(idx) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .testTag("quiz_option_$idx"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (isPicked) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = BorderStroke(
                                width = if (isPicked) 2.dp else 1.dp,
                                color = if (isPicked) MaterialTheme.colorScheme.primary else ext.cardBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isPicked) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = badgeLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isPicked) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = optionText,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isPicked) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Selected option",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Prerequisite skill metadata strip
                    if (question.prerequisiteSkills.isNotEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = ext.aiNoticeSurface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountTree,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Prerequisites: ${question.prerequisiteSkills.joinToString(" • ")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Navigation + Submit Controls
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onPreviousQuestion,
                        enabled = session.currentIndex > 0,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("quiz_prev_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Previous")
                    }

                    if (!isLastQuestion) {
                        GradientPrimaryButton(
                            text = "Next",
                            onClick = onNextQuestion,
                            trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                            testTag = "quiz_next_question_button"
                        )
                    } else {
                        GradientPrimaryButton(
                            text = "Submit Quiz",
                            onClick = onRequestSubmitQuiz,
                            leadingIcon = Icons.AutoMirrored.Rounded.Send,
                            testTag = "quiz_submit_button"
                        )
                    }
                }

                if (!isLastQuestion) {
                    OutlinedButton(
                        onClick = onRequestSubmitQuiz,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("quiz_early_submit_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Submit Quiz ($answeredCount/$total answered)")
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}
