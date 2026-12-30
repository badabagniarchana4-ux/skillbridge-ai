package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiLearningRepository
import com.example.data.GeminiErrorFormatter
import com.example.data.PlaceholderAiLearningRepository
import com.example.data.QuizQuestionBank
import com.example.data.SampleData
import com.example.data.SkillBridgeFirestoreRepository
import com.example.firebase.formatFirestoreErrorMessage
import com.example.model.AiAnalysisSummary
import com.example.model.AiTaskState
import com.example.model.ChartTimeframe
import com.example.model.ConfirmedGapRecord
import com.example.model.ConfirmedGapReport
import com.example.model.DiagnosticEngineStage
import com.example.model.DomainComparison
import com.example.model.GAP_RESOLUTION_THRESHOLD_PERCENT
import com.example.model.GapStatus
import com.example.model.LearningGapItem
import com.example.model.LearningPathStep
import com.example.model.LearningPathStepRecord
import com.example.model.NavDestination
import com.example.model.QuizResultAttempt
import com.example.model.QuizResultRecord
import com.example.model.QuizReviewFilter
import com.example.model.QuizScoreCardData
import com.example.model.QuizSessionState
import com.example.model.ResourceType
import com.example.model.RootCauseAnalysisRecord
import com.example.model.RootCauseEngineState
import com.example.model.SkillMetric
import com.example.model.SkillTier
import com.example.model.StudentProfile
import com.example.model.TopicProgressRecord
import com.example.model.WeeklyProgressPoint
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val VM_TAG = "SkillBridgeVM"

data class SkillBridgeUiState(
    val currentDestination: NavDestination = NavDestination.LANDING,
    val navigationHistory: List<NavDestination> = emptyList(),
    val isDarkMode: Boolean = false,
    val studentProfile: StudentProfile = SampleData.initialProfile,
    val quizScores: List<QuizScoreCardData> = SampleData.initialQuizScores,
    val progressPoints: List<WeeklyProgressPoint> = SampleData.semesterProgress,
    val selectedTimeframe: ChartTimeframe = ChartTimeframe.EIGHT_WEEKS,
    val selectedChartPointIndex: Int = SampleData.semesterProgress.lastIndex,
    val skills: List<SkillMetric> = SampleData.initialSkills,
    val domainComparisons: List<DomainComparison> = SampleData.initialDomainComparisons,
    val aiSummary: AiAnalysisSummary = SampleData.initialAiSummary,
    val learningGaps: List<LearningGapItem> = SampleData.initialGaps,
    val learningPath: List<LearningPathStep> = SampleData.initialLearningPath,
    val aiGapTaskState: AiTaskState = AiTaskState.Idle,
    val aiPathTaskState: AiTaskState = AiTaskState.Idle,
    val quizSession: QuizSessionState = QuizSessionState(
        selectedTopicKey = "dsa",
        selectedSubjectTitle = "Data Structures",
        questions = QuizQuestionBank.questionsForSubject("dsa")
    ),
    val rootCauseState: RootCauseEngineState = RootCauseEngineState(),
    val cloudQuizResults: List<QuizResultRecord> = emptyList(),
    val cloudConfirmedGaps: List<ConfirmedGapRecord> = emptyList(),
    val cloudRootCauseAnalyses: List<RootCauseAnalysisRecord> = emptyList(),
    val topicProgress: Map<String, TopicProgressRecord> = emptyMap(),
    val practiceHubGaps: List<ConfirmedGapReport> = emptyList(),
    val generatingPracticeGapId: String? = null,
    val isGeneratingGapPlan: Boolean = false,
    val gapPlanErrorMessage: String? = null,
    val gapPlanStatusMessage: String? = null,
    val cloudSyncError: String? = null,
    val isAiLiveEnabled: Boolean = false
)

class SkillBridgeViewModel(
    private val aiRepository: AiLearningRepository = PlaceholderAiLearningRepository(),
    private val firestoreRepository: SkillBridgeFirestoreRepository? = null,
    private val userDisplayName: String? = null,
    private val userEmail: String? = null
) : ViewModel() {

    private val initialProfile = if (!userDisplayName.isNullOrBlank()) {
        SampleData.initialProfile.copy(name = userDisplayName)
    } else {
        SampleData.initialProfile
    }

    private val _uiState = MutableStateFlow(
        SkillBridgeUiState(
            studentProfile = initialProfile,
            aiSummary = SampleData.initialAiSummary.copy(
                isSamplePlaceholder = !aiRepository.isLiveAiEnabled
            ),
            rootCauseState = RootCauseEngineState(
                isSamplePlaceholder = !aiRepository.isLiveAiEnabled
            ),
            isAiLiveEnabled = aiRepository.isLiveAiEnabled
        )
    )
    val uiState: StateFlow<SkillBridgeUiState> = _uiState.asStateFlow()

    private var hasHydratedSkillsFromCloud = false
    private var cloudSyncJobs: List<Job> = emptyList()

    init {
        if (firestoreRepository != null) {
            ensureCloudSyncActive()
        }
    }

    /**
     * Starts Firestore profile hydration and snapshot observers if they are not already active.
     * Safe to call again after signing back in during the same Activity session.
     */
    fun ensureCloudSyncActive() {
        if (firestoreRepository == null) return
        if (cloudSyncJobs.any { it.isActive }) return
        hasHydratedSkillsFromCloud = false
        cloudSyncJobs = listOf(syncInitialProfile()) + observeCloudData()
    }

    /**
     * Cancels active Firestore listeners immediately on sign-out or account switch
     * so unauthenticated snapshot errors cannot terminate sync permanently.
     */
    fun stopCloudSync() {
        cloudSyncJobs.forEach { it.cancel() }
        cloudSyncJobs = emptyList()
    }

    private fun syncInitialProfile(): Job {
        val repo = firestoreRepository ?: return Job().apply { complete() }
        return viewModelScope.launch {
            val loaded = repo.loadUserProfile()
            val existing = loaded.getOrNull()
            if (existing != null) {
                // Hydrate persisted stats instead of overwriting Firestore with SampleData defaults.
                _uiState.update { state ->
                    val hydratedProfile = state.studentProfile.copy(
                        name = existing.displayName.ifBlank { state.studentProfile.name },
                        overallMasteryPercent = existing.overallMasteryPercent.toFloat().coerceIn(0f, 100f),
                        avgQuizScore = existing.avgQuizScore.toFloat().coerceIn(0f, 100f),
                        totalQuizzesTaken = existing.totalQuizzesTaken.toInt().coerceAtLeast(0),
                        xpPoints = existing.xpPoints.toInt().coerceAtLeast(0)
                    )
                    state.copy(studentProfile = hydratedProfile, cloudSyncError = null)
                }
                return@launch
            }
            if (loaded.isFailure) {
                loaded.exceptionOrNull()?.let { e ->
                    _uiState.update {
                        it.copy(cloudSyncError = formatFirestoreErrorMessage(e, "Unable to load profile from Firestore."))
                    }
                }
                return@launch
            }
            val result = repo.upsertUserProfile(
                displayName = userDisplayName ?: _uiState.value.studentProfile.name,
                email = userEmail,
                profile = _uiState.value.studentProfile
            )
            result.onFailure { e ->
                _uiState.update {
                    it.copy(cloudSyncError = formatFirestoreErrorMessage(e, "Unable to sync profile to Firestore."))
                }
            }
        }
    }

    private fun observeCloudData(): List<Job> {
        val repo = firestoreRepository ?: return emptyList()
        val jobs = mutableListOf<Job>()
        jobs += viewModelScope.launch {
            repo.observeQuizResults()
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val root = firestoreError ?: error
                    _uiState.update { it.copy(cloudSyncError = root.message ?: "Failed to load saved quiz results.") }
                }
                .collect { records ->
                    _uiState.update { it.copy(cloudQuizResults = records, cloudSyncError = null) }
                }
        }
        jobs += viewModelScope.launch {
            repo.observeConfirmedGaps()
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val root = firestoreError ?: error
                    _uiState.update { it.copy(cloudSyncError = root.message ?: "Failed to load saved learning gaps.") }
                }
                .collect { records ->
                    _uiState.update { state ->
                        val mergedGaps = mergeConfirmedGaps(
                            existing = state.practiceHubGaps,
                            sessionGaps = state.rootCauseState.confirmedGaps,
                            cloudRecords = records
                        )
                        state.copy(
                            cloudConfirmedGaps = records,
                            practiceHubGaps = mergedGaps,
                            cloudSyncError = null
                        )
                    }
                }
        }
        jobs += viewModelScope.launch {
            repo.observeRootCauseAnalyses()
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val root = firestoreError ?: error
                    _uiState.update { it.copy(cloudSyncError = root.message ?: "Failed to load saved root-cause analyses.") }
                }
                .collect { records ->
                    _uiState.update { it.copy(cloudRootCauseAnalyses = records, cloudSyncError = null) }
                }
        }
        jobs += viewModelScope.launch {
            repo.observeTopicProgress()
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val root = firestoreError ?: error
                    _uiState.update { it.copy(cloudSyncError = root.message ?: "Failed to load topic progress.") }
                }
                .collect { records ->
                    val shouldHydrateSkills = !hasHydratedSkillsFromCloud && records.isNotEmpty()
                    if (shouldHydrateSkills) hasHydratedSkillsFromCloud = true
                    _uiState.update { state ->
                        val merged = state.topicProgress.toMutableMap()
                        records.forEach { rec ->
                            val key = rec.topicKey.ifBlank { rec.id }
                            if (key.isNotBlank()) merged[key] = rec
                        }
                        if (shouldHydrateSkills) {
                            val hydratedSkills = state.skills.map { skill ->
                                val rec = merged[skill.topicKey]
                                val hasProgress = rec != null && (
                                    rec.attemptsCount > 0L || rec.practiceAnsweredCount > 0L || rec.resolvedGapCount > 0L
                                )
                                if (hasProgress) {
                                    val mastery = rec.masteryPercent.toInt().coerceIn(20, 99)
                                    val newTier = when {
                                        mastery >= 82 -> SkillTier.STRONG
                                        mastery >= 68 -> SkillTier.DEVELOPING
                                        else -> SkillTier.WEAK
                                    }
                                    skill.copy(masteryPercent = mastery, tier = newTier)
                                } else {
                                    skill
                                }
                            }
                            state.copy(
                                topicProgress = merged,
                                skills = hydratedSkills,
                                domainComparisons = recomputeDomainComparisons(hydratedSkills),
                                cloudSyncError = null
                            )
                        } else {
                            state.copy(topicProgress = merged, cloudSyncError = null)
                        }
                    }
                }
        }
        jobs += viewModelScope.launch {
            repo.observeLearningPathSteps()
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val root = firestoreError ?: error
                    _uiState.update { it.copy(cloudSyncError = root.message ?: "Failed to load saved learning path.") }
                }
                .collect { records ->
                    if (records.isNotEmpty()) {
                        val mappedSteps = records.sortedBy { it.stepNumber }.map { it.toLearningPathStep() }
                        _uiState.update { state ->
                            state.copy(learningPath = mappedSteps, cloudSyncError = null)
                        }
                    }
                }
        }
        return jobs
    }

    fun navigateTo(destination: NavDestination) {
        _uiState.update { state ->
            if (state.currentDestination == destination) {
                state
            } else {
                state.copy(
                    currentDestination = destination,
                    navigationHistory = (state.navigationHistory + state.currentDestination).takeLast(12)
                )
            }
        }
    }

    fun navigateBack(): Boolean {
        val currentState = _uiState.value
        val previous = currentState.navigationHistory.lastOrNull()
        return if (previous != null) {
            _uiState.update { state ->
                state.copy(
                    currentDestination = previous,
                    navigationHistory = state.navigationHistory.dropLast(1)
                )
            }
            true
        } else if (currentState.currentDestination != NavDestination.LANDING) {
            _uiState.update { it.copy(currentDestination = NavDestination.LANDING) }
            true
        } else {
            false
        }
    }

    fun toggleDarkMode() {
        _uiState.update { it.copy(isDarkMode = !it.isDarkMode) }
    }

    fun selectTimeframe(timeframe: ChartTimeframe) {
        _uiState.update { state ->
            val filteredSize = when (timeframe) {
                ChartTimeframe.FOUR_WEEKS -> state.progressPoints.takeLast(4).size
                ChartTimeframe.EIGHT_WEEKS -> state.progressPoints.size
                ChartTimeframe.SEMESTER -> state.progressPoints.size
            }
            state.copy(
                selectedTimeframe = timeframe,
                selectedChartPointIndex = (filteredSize - 1).coerceAtLeast(0)
            )
        }
    }

    fun selectChartPoint(index: Int) {
        _uiState.update { it.copy(selectedChartPointIndex = index) }
    }

    fun startQuizForTopic(topicKey: String = "all") {
        val openLobbyFirst = topicKey == "all"
        val resolvedTopic = if (openLobbyFirst) _uiState.value.quizSession.selectedTopicKey else topicKey
        val questions = QuizQuestionBank.questionsForSubject(resolvedTopic)
        val subjectTitle = QuizQuestionBank.subjectTitleFor(resolvedTopic)
        _uiState.update { state ->
            state.copy(
                currentDestination = NavDestination.QUIZ,
                navigationHistory = if (state.currentDestination == NavDestination.QUIZ) {
                    state.navigationHistory
                } else {
                    (state.navigationHistory + state.currentDestination).takeLast(12)
                },
                quizSession = QuizSessionState(
                    selectedTopicKey = resolvedTopic,
                    selectedSubjectTitle = subjectTitle,
                    isStarted = !openLobbyFirst,
                    isFinished = false,
                    isRetryMissedMode = false,
                    questions = questions,
                    currentIndex = 0,
                    selectedAnswers = emptyMap(),
                    startedAtMillis = if (!openLobbyFirst) System.currentTimeMillis() else 0L
                ),
                rootCauseState = RootCauseEngineState(isSamplePlaceholder = !aiRepository.isLiveAiEnabled)
            )
        }
    }

    fun selectQuizTopicChip(topicKey: String) {
        val questions = QuizQuestionBank.questionsForSubject(topicKey)
        val subjectTitle = QuizQuestionBank.subjectTitleFor(topicKey)
        _uiState.update { state ->
            state.copy(
                quizSession = QuizSessionState(
                    selectedTopicKey = topicKey,
                    selectedSubjectTitle = subjectTitle,
                    isStarted = false,
                    isFinished = false,
                    isRetryMissedMode = false,
                    questions = questions,
                    currentIndex = 0,
                    selectedAnswers = emptyMap()
                )
            )
        }
    }

    fun beginCurrentQuiz() {
        _uiState.update { state ->
            val freshQuestions = QuizQuestionBank.questionsForSubject(state.quizSession.selectedTopicKey)
            state.copy(
                quizSession = QuizSessionState(
                    selectedTopicKey = state.quizSession.selectedTopicKey,
                    selectedSubjectTitle = state.quizSession.selectedSubjectTitle,
                    isStarted = true,
                    isFinished = false,
                    isRetryMissedMode = false,
                    questions = freshQuestions,
                    currentIndex = 0,
                    selectedAnswers = emptyMap(),
                    startedAtMillis = System.currentTimeMillis()
                ),
                rootCauseState = RootCauseEngineState(isSamplePlaceholder = !aiRepository.isLiveAiEnabled)
            )
        }
    }

    fun retryMissedQuestions() {
        _uiState.update { state ->
            val missed = state.quizSession.attempts
                .filter { !it.isCorrect }
                .map { it.question }
            if (missed.isEmpty()) return@update state
            state.copy(
                quizSession = QuizSessionState(
                    selectedTopicKey = state.quizSession.selectedTopicKey,
                    selectedSubjectTitle = "${state.quizSession.selectedSubjectTitle} (Missed Review)",
                    isStarted = true,
                    isFinished = false,
                    isRetryMissedMode = true,
                    questions = missed,
                    currentIndex = 0,
                    selectedAnswers = emptyMap(),
                    startedAtMillis = System.currentTimeMillis()
                ),
                rootCauseState = RootCauseEngineState(isSamplePlaceholder = !aiRepository.isLiveAiEnabled)
            )
        }
    }

    fun returnToQuizLobby() {
        _uiState.update { state ->
            val topic = state.quizSession.selectedTopicKey
            state.copy(
                quizSession = QuizSessionState(
                    selectedTopicKey = topic,
                    selectedSubjectTitle = QuizQuestionBank.subjectTitleFor(topic),
                    isStarted = false,
                    isFinished = false,
                    questions = QuizQuestionBank.questionsForSubject(topic),
                    currentIndex = 0,
                    selectedAnswers = emptyMap()
                )
            )
        }
    }

    fun selectQuizOption(optionIndex: Int) {
        _uiState.update { state ->
            val session = state.quizSession
            if (session.isFinished) return@update state
            val currentQ = session.questions.getOrNull(session.currentIndex) ?: return@update state
            state.copy(
                quizSession = session.copy(
                    selectedAnswers = session.selectedAnswers + (currentQ.id to optionIndex)
                )
            )
        }
    }

    fun jumpToQuizQuestion(index: Int) {
        _uiState.update { state ->
            val session = state.quizSession
            val safeIndex = index.coerceIn(0, (session.questions.size - 1).coerceAtLeast(0))
            state.copy(quizSession = session.copy(currentIndex = safeIndex))
        }
    }

    fun previousQuizQuestion() {
        _uiState.update { state ->
            val session = state.quizSession
            val prev = (session.currentIndex - 1).coerceAtLeast(0)
            state.copy(quizSession = session.copy(currentIndex = prev))
        }
    }

    fun nextQuizQuestion() {
        _uiState.update { state ->
            val session = state.quizSession
            val next = (session.currentIndex + 1).coerceAtMost((session.questions.size - 1).coerceAtLeast(0))
            state.copy(quizSession = session.copy(currentIndex = next))
        }
    }

    fun requestSubmitQuiz() {
        val session = _uiState.value.quizSession
        val unanswered = session.questions.count { !session.selectedAnswers.containsKey(it.id) }
        if (unanswered > 0) {
            _uiState.update { it.copy(quizSession = it.quizSession.copy(showSubmitConfirmDialog = true)) }
        } else {
            submitQuiz()
        }
    }

    fun dismissSubmitDialog() {
        _uiState.update { it.copy(quizSession = it.quizSession.copy(showSubmitConfirmDialog = false)) }
    }

    fun setQuizReviewFilter(filter: QuizReviewFilter) {
        _uiState.update { it.copy(quizSession = it.quizSession.copy(reviewFilter = filter)) }
    }

    fun submitQuiz() {
        var learningPathChanged = false
        _uiState.update { state ->
            val session = state.quizSession
            if (session.questions.isEmpty() || session.isFinished) return@update state

            val attempts = session.questions.map { question ->
                val picked = session.selectedAnswers[question.id]
                val isCorrect = picked != null && picked == question.correctIndex
                QuizResultAttempt(
                    question = question,
                    selectedOptionIndex = picked,
                    isCorrect = isCorrect
                )
            }

            val total = attempts.size.coerceAtLeast(1)
            val correctCount = attempts.count { it.isCorrect }
            val unansweredCount = attempts.count { it.selectedOptionIndex == null }
            val incorrectCount = total - correctCount - unansweredCount
            val scorePercent = ((correctCount.toFloat() / total) * 100f).roundToInt()
            val elapsedSec = if (session.startedAtMillis > 0L) {
                ((System.currentTimeMillis() - session.startedAtMillis) / 1000L).toInt().coerceAtLeast(5)
            } else {
                0
            }
            val xpEarned = correctCount * 35 + if (scorePercent >= 80) 100 else 40

            // Aggregate prerequisite skills that appeared in incorrect or unanswered questions
            val prereqCounts = mutableMapOf<String, Int>()
            attempts.filter { !it.isCorrect }.forEach { attempt ->
                attempt.question.prerequisiteSkills.forEach { prereq ->
                    prereqCounts[prereq] = (prereqCounts[prereq] ?: 0) + 1
                }
            }
            val sortedPrereqGaps = prereqCounts.entries
                .sortedByDescending { it.value }
                .map { it.key to it.value }

            // Compute per-topic breakdown
            val topicBreakdown = attempts
                .groupBy { it.question.topicLabel }
                .map { (label, group) ->
                    Triple(label, group.count { it.isCorrect }, group.size)
                }
                .sortedBy { it.second.toFloat() / it.third.coerceAtLeast(1) }

            val evaluatedSession = session.copy(
                isFinished = true,
                showSubmitConfirmDialog = false,
                correctCount = correctCount,
                incorrectCount = incorrectCount,
                unansweredCount = unansweredCount,
                scorePercent = scorePercent,
                elapsedSeconds = elapsedSec,
                xpEarned = xpEarned,
                attempts = attempts,
                prerequisiteGaps = sortedPrereqGaps,
                topicBreakdown = topicBreakdown,
                reviewFilter = if (incorrectCount + unansweredCount > 0) {
                    QuizReviewFilter.INCORRECT
                } else {
                    QuizReviewFilter.ALL
                }
            )

            val previousPath = state.learningPath
            val updated = applyQuizResultsToDashboard(
                state.copy(
                    quizSession = evaluatedSession,
                    rootCauseState = RootCauseEngineState(isSamplePlaceholder = !aiRepository.isLiveAiEnabled)
                )
            )
            learningPathChanged = updated.learningPath != previousPath
            updated
        }

        // Persist submitted quiz result, per-topic progress, any auto-completed learning path steps, and profile
        val repo = firestoreRepository
        if (repo != null) {
            val savedState = _uiState.value
            val touchedTopics = savedState.quizSession.attempts.map { it.question.topicKey }.toSet()
            viewModelScope.launch {
                var hadError = false
                repo.saveQuizResult(savedState.quizSession).onFailure { e ->
                    hadError = true
                    _uiState.update { it.copy(cloudSyncError = formatFirestoreErrorMessage(e, "Failed to save quiz result.")) }
                }
                touchedTopics.forEach { topicKey ->
                    val rec = savedState.topicProgress[topicKey]
                    if (rec != null) {
                        repo.saveTopicProgress(rec).onFailure { e ->
                            hadError = true
                            _uiState.update { it.copy(cloudSyncError = formatFirestoreErrorMessage(e, "Failed to save topic progress.")) }
                        }
                    }
                }
                if (learningPathChanged && savedState.learningPath.isNotEmpty()) {
                    repo.saveLearningPathSteps(savedState.learningPath).onFailure { e ->
                        hadError = true
                        _uiState.update { it.copy(cloudSyncError = formatFirestoreErrorMessage(e, "Failed to save learning path progress.")) }
                    }
                }
                repo.upsertUserProfile(
                    displayName = userDisplayName ?: savedState.studentProfile.name,
                    email = userEmail,
                    profile = savedState.studentProfile
                ).onFailure { e ->
                    hadError = true
                    _uiState.update { it.copy(cloudSyncError = formatFirestoreErrorMessage(e, "Failed to update cloud profile.")) }
                }
                if (!hadError) {
                    _uiState.update { it.copy(cloudSyncError = null) }
                }
            }
        }
    }

    private fun applyQuizResultsToDashboard(state: SkillBridgeUiState): SkillBridgeUiState {
        val session = state.quizSession
        val total = session.questions.size.coerceAtLeast(1)
        val scorePercent = session.scorePercent

        val updatedSkills = state.skills.map { skill ->
            val topicAttempts = session.attempts.filter { it.question.topicKey == skill.topicKey }
            if (topicAttempts.isEmpty()) {
                skill
            } else {
                val topicCorrect = topicAttempts.count { it.isCorrect }
                val ratio = topicCorrect.toFloat() / topicAttempts.size.coerceAtLeast(1)
                val delta = when {
                    ratio >= 0.8f -> 6
                    ratio >= 0.6f -> 3
                    ratio >= 0.4f -> 0
                    else -> -2
                }
                val newMastery = (skill.masteryPercent + delta).coerceIn(20, 99)
                val newTier = when {
                    newMastery >= 82 -> SkillTier.STRONG
                    newMastery >= 68 -> SkillTier.DEVELOPING
                    else -> SkillTier.WEAK
                }
                skill.copy(
                    masteryPercent = newMastery,
                    tier = newTier,
                    quizzesCount = skill.quizzesCount + 1,
                    lastPracticed = "Just now"
                )
            }
        }

        val updatedQuizScores = if (session.isRetryMissedMode) {
            state.quizScores
        } else if (session.selectedTopicKey == "all") {
            listOf(
                QuizScoreCardData(
                    id = "q_live_${System.currentTimeMillis()}",
                    subject = "Mixed Diagnostic",
                    shortCode = "MIX",
                    scorePercent = scorePercent,
                    questionsCorrect = session.correctCount,
                    totalQuestions = total,
                    deltaPercent = scorePercent - state.studentProfile.avgQuizScore.roundToInt(),
                    dateLabel = "Just now",
                    statusLabel = when {
                        scorePercent >= 85 -> "Mastered"
                        scorePercent >= 70 -> "Strong"
                        else -> "Needs Focus"
                    },
                    topicKey = "all"
                )
            ) + state.quizScores.take(5)
        } else {
            state.quizScores.map { card ->
                if (card.topicKey == session.selectedTopicKey) {
                    val delta = scorePercent - card.scorePercent
                    card.copy(
                        scorePercent = scorePercent,
                        questionsCorrect = session.correctCount,
                        totalQuestions = total,
                        deltaPercent = delta,
                        dateLabel = "Just now",
                        statusLabel = when {
                            scorePercent >= 85 -> "Mastered"
                            scorePercent >= 70 -> "Improving"
                            else -> "Needs Focus"
                        }
                    )
                } else {
                    card
                }
            }
        }

        val newMasteryAvg = (updatedSkills.map { it.masteryPercent }.average().toFloat())
            .coerceIn(0f, 100f)
        val totalQuizzes = state.studentProfile.totalQuizzesTaken + if (session.isRetryMissedMode) 0 else 1
        val newQuizAvg = if (session.isRetryMissedMode) {
            state.studentProfile.avgQuizScore
        } else {
            ((state.studentProfile.avgQuizScore * state.studentProfile.totalQuizzesTaken + scorePercent) /
                totalQuizzes.coerceAtLeast(1)).coerceIn(0f, 100f)
        }

        val updatedProfile = state.studentProfile.copy(
            overallMasteryPercent = ((newMasteryAvg * 10f).roundToInt() / 10f),
            weeklyMasteryDelta = ((state.studentProfile.weeklyMasteryDelta + if (session.isRetryMissedMode) 0.2f else 0.6f) * 10f).roundToInt() / 10f,
            avgQuizScore = ((newQuizAvg * 10f).roundToInt() / 10f),
            totalQuizzesTaken = totalQuizzes,
            xpPoints = state.studentProfile.xpPoints + session.xpEarned
        )

        val updatedPoints = state.progressPoints.dropLast(1) + state.progressPoints.last().copy(
            masteryPercent = updatedProfile.overallMasteryPercent,
            quizAveragePercent = updatedProfile.avgQuizScore,
            milestoneNote = "${session.selectedSubjectTitle}: ${session.correctCount}/$total ($scorePercent%)"
        )

        val updatedTopicProgress = state.topicProgress.toMutableMap()
        session.attempts.groupBy { it.question.topicKey }.forEach { (topicKey, attempts) ->
            val existing = updatedTopicProgress[topicKey]
            val topicCorrect = attempts.count { it.isCorrect }.toLong()
            val topicTotal = attempts.size.toLong()
            val newAttempts = (existing?.attemptsCount ?: 0L) + topicTotal
            val newCorrect = (existing?.correctCount ?: 0L) + topicCorrect
            val accuracy = if (newAttempts > 0L) ((newCorrect.toFloat() / newAttempts) * 100f).roundToInt().toLong() else 0L
            val matchedSkill = updatedSkills.firstOrNull { it.topicKey == topicKey }
            val activeCount = state.practiceHubGaps.count { it.topicKey == topicKey && !it.isResolved }.toLong()
            val resolvedCount = state.practiceHubGaps.count { it.topicKey == topicKey && it.isResolved }.toLong()
            updatedTopicProgress[topicKey] = (existing ?: TopicProgressRecord(
                id = topicKey,
                topicKey = topicKey,
                topicLabel = matchedSkill?.domain ?: attempts.first().question.topicLabel
            )).copy(
                topicLabel = matchedSkill?.domain ?: attempts.first().question.topicLabel,
                attemptsCount = newAttempts,
                correctCount = newCorrect,
                accuracyPercent = accuracy.coerceIn(0L, 100L),
                activeGapCount = activeCount,
                resolvedGapCount = resolvedCount,
                masteryPercent = (matchedSkill?.masteryPercent ?: accuracy.toInt()).toLong().coerceIn(0L, 100L)
            )
        }

        val (updatedLearningPath, autoCompletedCount, completedTopicsSummary) =
            autoCompleteMasteredLearningPathSteps(
                steps = state.learningPath,
                session = session,
                updatedSkills = updatedSkills
            )
        val updatedStatusMessage = if (autoCompletedCount > 0) {
            "Automatically completed $autoCompletedCount learning step(s) after reaching $GAP_RESOLUTION_THRESHOLD_PERCENT%+ mastery in $completedTopicsSummary."
        } else {
            state.gapPlanStatusMessage
        }

        return state.copy(
            studentProfile = updatedProfile,
            skills = updatedSkills,
            quizScores = updatedQuizScores,
            progressPoints = updatedPoints,
            topicProgress = updatedTopicProgress,
            learningPath = updatedLearningPath,
            gapPlanStatusMessage = updatedStatusMessage,
            domainComparisons = recomputeDomainComparisons(updatedSkills)
        )
    }

    fun toggleLearningPathStep(stepId: String) {
        var updatedStepsSnapshot: List<LearningPathStep> = emptyList()
        var toggledStep: LearningPathStep? = null

        _uiState.update { state ->
            var deltaBoost = 0f
            val toggled = state.learningPath.map { step ->
                if (step.id == stepId) {
                    val nowCompleted = !step.isCompleted
                    deltaBoost = if (nowCompleted) step.masteryBoostPoints * 0.25f else -(step.masteryBoostPoints * 0.25f)
                    val updated = step.copy(isCompleted = nowCompleted)
                    toggledStep = updated
                    updated
                } else {
                    step
                }
            }
            val reindexed = reindexCurrentLearningPathStep(toggled)
            updatedStepsSnapshot = reindexed
            val newMastery = (state.studentProfile.overallMasteryPercent + deltaBoost).coerceIn(30f, 99f)
            val roundedMastery = (newMastery * 10f).roundToInt() / 10f
            state.copy(
                learningPath = reindexed,
                studentProfile = state.studentProfile.copy(
                    overallMasteryPercent = roundedMastery,
                    xpPoints = (state.studentProfile.xpPoints + if (deltaBoost > 0) 60 else -60).coerceAtLeast(0)
                )
            )
        }

        val repo = firestoreRepository
        if (repo != null && updatedStepsSnapshot.isNotEmpty()) {
            val savedState = _uiState.value
            viewModelScope.launch {
                var hadError = false
                // Atomic batch write avoids transient snapshot flicker between completed/current flags
                // and ensures default steps are created in Firestore on first toggle.
                repo.saveLearningPathSteps(updatedStepsSnapshot).onFailure { e ->
                    hadError = true
                    _uiState.update {
                        it.copy(cloudSyncError = formatFirestoreErrorMessage(e, "Failed to save learning path progress."))
                    }
                }
                if (toggledStep != null) {
                    repo.upsertUserProfile(
                        displayName = userDisplayName ?: savedState.studentProfile.name,
                        email = userEmail,
                        profile = savedState.studentProfile
                    ).onFailure { e ->
                        hadError = true
                        _uiState.update {
                            it.copy(cloudSyncError = formatFirestoreErrorMessage(e, "Failed to update cloud profile."))
                        }
                    }
                }
                if (!hadError) {
                    _uiState.update { it.copy(cloudSyncError = null) }
                }
            }
        }
    }

    fun runAiGapAnalysis() {
        if (_uiState.value.aiGapTaskState is AiTaskState.Loading) return
        viewModelScope.launch {
            _uiState.update { it.copy(aiGapTaskState = AiTaskState.Loading) }
            try {
                val current = _uiState.value
                val (summary, gaps) = aiRepository.analyzeLearningGaps(
                    skills = current.skills,
                    currentSummary = current.aiSummary
                )
                _uiState.update {
                    it.copy(
                        aiSummary = summary,
                        learningGaps = gaps,
                        aiGapTaskState = AiTaskState.Success(
                            if (aiRepository.isLiveAiEnabled) "Live Gemini gap analysis refreshed" else "Sample AI gap analysis refreshed"
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "AI gap analysis failed: ${GeminiErrorFormatter.formatCauseSummary(e)}", e)
                _uiState.update {
                    it.copy(aiGapTaskState = AiTaskState.Error(GeminiErrorFormatter.format(e, "gap analysis")))
                }
            }
        }
    }

    fun regenerateLearningPath() {
        if (_uiState.value.aiPathTaskState is AiTaskState.Loading) return
        viewModelScope.launch {
            _uiState.update { it.copy(aiPathTaskState = AiTaskState.Loading) }
            try {
                val current = _uiState.value
                val refreshed = aiRepository.regenerateLearningPath(
                    skills = current.skills,
                    gaps = current.learningGaps,
                    currentPath = current.learningPath
                )
                _uiState.update {
                    it.copy(
                        learningPath = refreshed,
                        gapPlanStatusMessage = if (aiRepository.isLiveAiEnabled) {
                            "Personalized learning plan refreshed and synced."
                        } else {
                            "Sample learning path refreshed."
                        },
                        aiPathTaskState = AiTaskState.Success(
                            if (aiRepository.isLiveAiEnabled) "Live Gemini learning path refreshed" else "Sample learning path refreshed"
                        )
                    )
                }
                firestoreRepository?.let { repo ->
                    repo.saveLearningPathSteps(refreshed).onFailure { e ->
                        _uiState.update {
                            it.copy(cloudSyncError = formatFirestoreErrorMessage(e, "Failed to save learning path steps."))
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Learning path generation failed: ${GeminiErrorFormatter.formatCauseSummary(e)}", e)
                _uiState.update {
                    it.copy(aiPathTaskState = AiTaskState.Error(GeminiErrorFormatter.format(e, "learning path generation")))
                }
            }
        }
    }

    fun generatePlanFromConfirmedGaps() {
        val current = _uiState.value
        if (current.isGeneratingGapPlan) return

        val allGaps = current.practiceHubGaps.ifEmpty { current.rootCauseState.confirmedGaps }
        val unresolvedFirst = allGaps.sortedBy { if (it.isResolved) 1 else 0 }
        val targetGaps = unresolvedFirst.take(3)
        if (targetGaps.isEmpty()) {
            _uiState.update {
                it.copy(
                    gapPlanErrorMessage = "No confirmed learning gaps found yet. Run Root Cause Analysis on a quiz first to confirm gaps."
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isGeneratingGapPlan = true,
                    gapPlanErrorMessage = null,
                    gapPlanStatusMessage = null
                )
            }
            try {
                val steps = aiRepository.generatePersonalizedPlanForConfirmedGaps(
                    confirmedGaps = targetGaps,
                    skills = current.skills
                )
                _uiState.update { state ->
                    state.copy(
                        learningPath = steps,
                        isGeneratingGapPlan = false,
                        gapPlanStatusMessage = "Generated personalized plan targeting ${targetGaps.size} confirmed gap(s): ${targetGaps.joinToString(", ") { it.missingSkillName }}.",
                        rootCauseState = state.rootCauseState.copy(
                            generatedPathSteps = steps,
                            isPathSynced = true
                        )
                    )
                }
                val repo = firestoreRepository
                if (repo != null) {
                    repo.saveLearningPathSteps(steps).onFailure { e ->
                        Log.w(VM_TAG, "Failed to save 3-gap learning plan to Firestore", e)
                        _uiState.update {
                            it.copy(cloudSyncError = formatFirestoreErrorMessage(e, "Failed to save personalized plan to Firestore."))
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "3-gap plan generation failed: ${GeminiErrorFormatter.formatCauseSummary(e)}", e)
                _uiState.update {
                    it.copy(
                        isGeneratingGapPlan = false,
                        gapPlanErrorMessage = GeminiErrorFormatter.format(e, "personalized 3-gap learning plan")
                    )
                }
            }
        }
    }

    fun generateProgressivePractice(gapId: String) {
        val current = _uiState.value
        if (current.generatingPracticeGapId != null) return
        val targetGap = current.rootCauseState.confirmedGaps.firstOrNull { it.id == gapId }
            ?: current.practiceHubGaps.firstOrNull { it.id == gapId }
            ?: return

        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    generatingPracticeGapId = gapId,
                    gapPlanErrorMessage = null,
                    gapPlanStatusMessage = null
                )
            }
            try {
                val questions = aiRepository.generateProgressivePracticeForGap(
                    gap = targetGap,
                    skills = current.skills
                )
                _uiState.update { state ->
                    val replaceQuestions: (ConfirmedGapReport) -> ConfirmedGapReport = { gap ->
                        if (gap.id == gapId) {
                            gap.copy(
                                progressiveQuestions = questions,
                                practiceAnswers = emptyMap(),
                                lastSubmittedPracticeSignature = null
                            )
                        } else {
                            gap
                        }
                    }
                    state.copy(
                        generatingPracticeGapId = null,
                        gapPlanStatusMessage = "Generated ${questions.size} progressive practice questions (Basic → Mastery) for ${targetGap.missingSkillName}.",
                        practiceHubGaps = state.practiceHubGaps.map(replaceQuestions),
                        rootCauseState = state.rootCauseState.copy(
                            confirmedGaps = state.rootCauseState.confirmedGaps.map(replaceQuestions),
                            expandedGapId = gapId
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Progressive practice generation failed: ${GeminiErrorFormatter.formatCauseSummary(e)}", e)
                val friendly = GeminiErrorFormatter.format(e, "progressive practice generation")
                _uiState.update { state ->
                    state.copy(
                        generatingPracticeGapId = null,
                        gapPlanErrorMessage = friendly,
                        rootCauseState = state.rootCauseState.copy(errorMessage = friendly)
                    )
                }
            }
        }
    }

    fun clearGapPlanMessages() {
        _uiState.update { it.copy(gapPlanErrorMessage = null, gapPlanStatusMessage = null) }
    }

    fun clearAiMessages() {
        _uiState.update {
            it.copy(
                aiGapTaskState = AiTaskState.Idle,
                aiPathTaskState = AiTaskState.Idle
            )
        }
    }

    fun startRootCauseAnalysisFromLatestQuiz() {
        val current = _uiState.value
        val stage = current.rootCauseState.stage
        if (stage == DiagnosticEngineStage.ANALYZING_MISTAKES || stage == DiagnosticEngineStage.EVALUATING_DIAGNOSTIC) {
            return
        }
        val incorrectAttempts = current.quizSession.attempts.filter { !it.isCorrect }
        val sourceLabel = if (current.quizSession.isFinished) {
            "${current.quizSession.selectedSubjectTitle} (${incorrectAttempts.size} missed/skipped)"
        } else {
            "No completed quiz submitted yet"
        }

        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    rootCauseState = RootCauseEngineState(
                        stage = DiagnosticEngineStage.ANALYZING_MISTAKES,
                        loadingMessage = "Analyzing ${incorrectAttempts.size} incorrect answer(s) and mapping prerequisite hypotheses...",
                        sourceLabel = sourceLabel,
                        isSamplePlaceholder = !aiRepository.isLiveAiEnabled
                    )
                )
            }
            try {
                val hypotheses = aiRepository.analyzeIncorrectAnswers(incorrectAttempts)
                _uiState.update { state ->
                    state.copy(
                        rootCauseState = state.rootCauseState.copy(
                            stage = DiagnosticEngineStage.VERIFICATION_QUIZ,
                            loadingMessage = "",
                            errorMessage = null,
                            hypotheses = hypotheses,
                            diagnosticAnswers = emptyMap()
                        )
                    )
                }
                // Persist initial AI root-cause analysis results to Cloud Firestore
                val repo = firestoreRepository
                if (repo != null) {
                    val savedState = _uiState.value
                    val suspectedSkills = hypotheses
                        .flatMap { it.suspectedPrerequisites }
                        .distinct()
                        .take(20)
                    repo.saveRootCauseAnalysis(
                        topicKey = savedState.quizSession.selectedTopicKey,
                        subjectTitle = savedState.quizSession.selectedSubjectTitle,
                        sourceLabel = sourceLabel,
                        analyzedQuestionCount = incorrectAttempts.size,
                        confirmedGapCount = 0,
                        ruledOutCount = 0,
                        summaryHeadline = "${hypotheses.size} root-cause hypothesis(es) ready for verification",
                        summaryBody = hypotheses.joinToString(" | ") { "${it.subTopic}: ${it.underlyingConcept}" }.take(2000),
                        missingSkills = suspectedSkills,
                        liveAi = aiRepository.isLiveAiEnabled
                    ).onSuccess {
                        _uiState.update { state ->
                            state.copy(
                                cloudSyncError = null,
                                rootCauseState = state.rootCauseState.copy(
                                    cloudSaveStatus = "Initial AI root-cause analysis saved to Cloud Firestore."
                                )
                            )
                        }
                    }.onFailure { e ->
                        Log.w(VM_TAG, "Failed to save initial root-cause analysis to Firestore", e)
                        _uiState.update {
                            it.copy(cloudSyncError = formatFirestoreErrorMessage(e, "Failed to save AI analysis result."))
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Root cause analysis failed: ${GeminiErrorFormatter.formatCauseSummary(e)}", e)
                val friendlyMessage = GeminiErrorFormatter.format(e, "root cause analysis")
                _uiState.update { state ->
                    state.copy(
                        rootCauseState = state.rootCauseState.copy(
                            stage = DiagnosticEngineStage.ERROR,
                            loadingMessage = "",
                            errorMessage = friendlyMessage,
                            lastFailedStage = DiagnosticEngineStage.ANALYZING_MISTAKES
                        )
                    )
                }
            }
        }
    }

    fun retryRootCauseAnalysis() {
        val rc = _uiState.value.rootCauseState
        if (rc.lastFailedStage == DiagnosticEngineStage.EVALUATING_DIAGNOSTIC && rc.hypotheses.isNotEmpty()) {
            submitDiagnosticChecks()
        } else {
            startRootCauseAnalysisFromLatestQuiz()
        }
    }

    fun selectDiagnosticAnswer(questionId: String, optionIndex: Int) {
        _uiState.update { state ->
            val rc = state.rootCauseState
            if (rc.stage != DiagnosticEngineStage.VERIFICATION_QUIZ) return@update state
            state.copy(
                rootCauseState = rc.copy(
                    diagnosticAnswers = rc.diagnosticAnswers + (questionId to optionIndex)
                )
            )
        }
    }

    fun submitDiagnosticChecks() {
        val current = _uiState.value
        val rc = current.rootCauseState
        if (rc.stage == DiagnosticEngineStage.EVALUATING_DIAGNOSTIC) return
        if (rc.hypotheses.isEmpty()) {
            _uiState.update { state ->
                state.copy(
                    rootCauseState = state.rootCauseState.copy(
                        stage = DiagnosticEngineStage.ERROR,
                        errorMessage = "No diagnostic checks are ready to evaluate. Run root cause analysis first."
                    )
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    rootCauseState = state.rootCauseState.copy(
                        stage = DiagnosticEngineStage.EVALUATING_DIAGNOSTIC,
                        loadingMessage = "Evaluating prerequisite verification checks to separate true gaps from slips...",
                        errorMessage = null
                    )
                )
            }
            try {
                val output = aiRepository.evaluateDiagnosticChecks(
                    hypotheses = rc.hypotheses,
                    diagnosticAnswers = rc.diagnosticAnswers,
                    skills = current.skills
                )
                _uiState.update { state ->
                    val mergedPracticeHub = mergeConfirmedGaps(
                        existing = state.practiceHubGaps,
                        sessionGaps = output.confirmedGaps,
                        cloudRecords = state.cloudConfirmedGaps
                    )
                    val updatedTopicProgress = recomputeGapCountsInTopicProgress(
                        current = state.topicProgress,
                        allGaps = mergedPracticeHub,
                        skills = state.skills
                    )
                    state.copy(
                        practiceHubGaps = mergedPracticeHub,
                        topicProgress = updatedTopicProgress,
                        rootCauseState = state.rootCauseState.copy(
                            stage = DiagnosticEngineStage.CONFIRMED_GAPS_REPORT,
                            loadingMessage = "",
                            errorMessage = null,
                            lastFailedStage = null,
                            confirmedGaps = output.confirmedGaps,
                            ruledOutHypotheses = output.ruledOutHypotheses,
                            generatedPathSteps = output.generatedPathSteps,
                            summaryHeadline = output.summaryHeadline,
                            summaryBody = output.summaryBody,
                            isPathSynced = false,
                            expandedGapId = output.confirmedGaps.firstOrNull()?.id,
                            lastReassessmentFeedback = null
                        )
                    )
                }
                // Persist AI root-cause analysis summary and each confirmed gap to Firestore
                val repo = firestoreRepository
                if (repo != null) {
                    val savedState = _uiState.value
                    var hadSaveError = false
                    repo.saveRootCauseAnalysis(
                        topicKey = savedState.quizSession.selectedTopicKey,
                        subjectTitle = savedState.quizSession.selectedSubjectTitle,
                        sourceLabel = savedState.rootCauseState.sourceLabel.ifBlank { savedState.quizSession.selectedSubjectTitle },
                        analyzedQuestionCount = rc.hypotheses.size,
                        confirmedGapCount = output.confirmedGaps.size,
                        ruledOutCount = output.ruledOutHypotheses.size,
                        summaryHeadline = output.summaryHeadline,
                        summaryBody = output.summaryBody,
                        missingSkills = output.confirmedGaps.map { it.missingSkillName },
                        liveAi = aiRepository.isLiveAiEnabled
                    ).onFailure { e ->
                        hadSaveError = true
                        Log.w(VM_TAG, "Failed to save evaluated root-cause analysis to Firestore", e)
                        _uiState.update {
                            it.copy(cloudSyncError = formatFirestoreErrorMessage(e, "Failed to save AI analysis result."))
                        }
                    }
                    output.confirmedGaps.forEach { gap ->
                        val gapToPersist = savedState.practiceHubGaps.firstOrNull { it.id == gap.id } ?: gap
                        repo.saveConfirmedGap(gapToPersist).onFailure { e ->
                            hadSaveError = true
                            Log.w(VM_TAG, "Failed to save confirmed gap ${gapToPersist.id} to Firestore", e)
                            _uiState.update {
                                it.copy(cloudSyncError = formatFirestoreErrorMessage(e, "Failed to save confirmed gap."))
                            }
                        }
                    }
                    output.confirmedGaps.map { it.topicKey }.distinct().forEach { topicKey ->
                        val tp = savedState.topicProgress[topicKey]
                        if (tp != null) {
                            repo.saveTopicProgress(tp).onFailure { e ->
                                hadSaveError = true
                                Log.w(VM_TAG, "Failed to save topic progress for $topicKey", e)
                                _uiState.update {
                                    it.copy(cloudSyncError = formatFirestoreErrorMessage(e, "Failed to save topic progress."))
                                }
                            }
                        }
                    }
                    if (!hadSaveError) {
                        _uiState.update { state ->
                            state.copy(
                                cloudSyncError = null,
                                rootCauseState = state.rootCauseState.copy(
                                    cloudSaveStatus = if (output.confirmedGaps.isNotEmpty()) {
                                        "AI analysis & ${output.confirmedGaps.size} confirmed gap(s) saved to Cloud Firestore."
                                    } else {
                                        "AI analysis saved to Cloud Firestore (no missing prerequisite gaps confirmed)."
                                    }
                                )
                            )
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Diagnostic evaluation failed: ${GeminiErrorFormatter.formatCauseSummary(e)}", e)
                val friendlyMessage = GeminiErrorFormatter.format(e, "diagnostic evaluation")
                _uiState.update { state ->
                    state.copy(
                        rootCauseState = state.rootCauseState.copy(
                            stage = DiagnosticEngineStage.ERROR,
                            loadingMessage = "",
                            errorMessage = friendlyMessage,
                            lastFailedStage = DiagnosticEngineStage.EVALUATING_DIAGNOSTIC
                        )
                    )
                }
            }
        }
    }

    fun toggleExpandedConfirmedGap(gapId: String) {
        _uiState.update { state ->
            val rc = state.rootCauseState
            state.copy(
                rootCauseState = rc.copy(
                    expandedGapId = if (rc.expandedGapId == gapId) null else gapId
                )
            )
        }
    }

    fun selectProgressivePracticeOption(gapId: String, questionId: String, optionIndex: Int) {
        _uiState.update { state ->
            val rc = state.rootCauseState
            val updater: (ConfirmedGapReport) -> ConfirmedGapReport = { gap ->
                if (gap.id == gapId) {
                    val changed = gap.practiceAnswers[questionId] != optionIndex
                    gap.copy(
                        practiceAnswers = gap.practiceAnswers + (questionId to optionIndex),
                        lastSubmittedPracticeSignature = if (changed) null else gap.lastSubmittedPracticeSignature
                    )
                } else {
                    gap
                }
            }
            state.copy(
                practiceHubGaps = state.practiceHubGaps.map(updater),
                rootCauseState = rc.copy(confirmedGaps = rc.confirmedGaps.map(updater))
            )
        }
    }

    fun submitGapReassessment(gapId: String) {
        val current = _uiState.value
        val rc = current.rootCauseState
        if (rc.isReassessingGapId != null) return
        val targetGap = rc.confirmedGaps.firstOrNull { it.id == gapId }
            ?: current.practiceHubGaps.firstOrNull { it.id == gapId }
            ?: return
        if (targetGap.progressiveQuestions.isEmpty()) return
        val submissionSignature = targetGap.progressiveQuestions
            .joinToString("|") { "${it.id}=${targetGap.practiceAnswers[it.id] ?: -1}" }
        if (targetGap.lastSubmittedPracticeSignature == submissionSignature) return

        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    rootCauseState = state.rootCauseState.copy(
                        isReassessingGapId = gapId,
                        errorMessage = null
                    ),
                    gapPlanErrorMessage = null
                )
            }
            try {
                val outcome = aiRepository.evaluateReassessment(
                    gap = targetGap,
                    answers = targetGap.practiceAnswers
                )
                _uiState.update { state ->
                    val applyOutcome: (ConfirmedGapReport) -> ConfirmedGapReport = { gap ->
                        if (gap.id == gapId) {
                            gap.copy(
                                isReassessed = true,
                                reassessmentCorrectCount = outcome.correctCount,
                                reassessmentScorePercent = outcome.scorePercent,
                                masteryAfterPercent = outcome.newMasteryPercent,
                                status = outcome.recommendedStatus,
                                isResolved = outcome.isResolved,
                                practiceAttemptsCount = gap.practiceAttemptsCount + 1,
                                lastFeedbackMessage = outcome.feedbackMessage,
                                nextFocusAdvice = outcome.nextFocusAdvice,
                                lastSubmittedPracticeSignature = submissionSignature
                            )
                        } else {
                            gap
                        }
                    }

                    val updatedSessionGaps = state.rootCauseState.confirmedGaps.map(applyOutcome)
                    val updatedHubGaps = state.practiceHubGaps.map(applyOutcome)

                    val updatedSkills = state.skills.map { skill ->
                        if (skill.topicKey == targetGap.topicKey) {
                            val newMastery = (skill.masteryPercent + outcome.masteryDelta).coerceIn(20, 99)
                            val newTier = when {
                                newMastery >= 82 -> SkillTier.STRONG
                                newMastery >= 68 -> SkillTier.DEVELOPING
                                else -> SkillTier.WEAK
                            }
                            skill.copy(
                                masteryPercent = newMastery,
                                tier = newTier,
                                lastPracticed = if (outcome.isResolved) "Gap resolved just now" else "Practiced just now"
                            )
                        } else {
                            skill
                        }
                    }

                    val updatedTopicProgress = state.topicProgress.toMutableMap()
                    val existingTp = updatedTopicProgress[targetGap.topicKey]
                    val matchedSkill = updatedSkills.firstOrNull { it.topicKey == targetGap.topicKey }
                    val newPracticeAnswered = (existingTp?.practiceAnsweredCount ?: 0L) + outcome.totalCount.toLong()
                    val newPracticeCorrect = (existingTp?.practiceCorrectCount ?: 0L) + outcome.correctCount.toLong()
                    val allTrackedGaps = (updatedHubGaps + updatedSessionGaps).distinctBy { it.id }
                    val topicGaps = allTrackedGaps.filter { it.topicKey == targetGap.topicKey }
                    val activeCount = topicGaps.count { !it.isResolved }.toLong()
                    val resolvedCount = topicGaps.count { it.isResolved }.toLong()
                    updatedTopicProgress[targetGap.topicKey] = (existingTp ?: TopicProgressRecord(
                        id = targetGap.topicKey,
                        topicKey = targetGap.topicKey,
                        topicLabel = matchedSkill?.domain ?: targetGap.domain
                    )).copy(
                        topicLabel = matchedSkill?.domain ?: targetGap.domain,
                        practiceAnsweredCount = newPracticeAnswered,
                        practiceCorrectCount = newPracticeCorrect,
                        activeGapCount = activeCount,
                        resolvedGapCount = resolvedCount,
                        masteryPercent = (matchedSkill?.masteryPercent ?: outcome.newMasteryPercent).toLong().coerceIn(0L, 100L)
                    )

                    val newMasteryAvg = updatedSkills.map { it.masteryPercent }.average().toFloat().coerceIn(0f, 100f)
                    val roundedMastery = (newMasteryAvg * 10f).roundToInt() / 10f
                    val xpBonus = outcome.correctCount * 40 + if (outcome.isResolved) 80 else 0
                    val updatedProfile = state.studentProfile.copy(
                        overallMasteryPercent = roundedMastery,
                        weeklyMasteryDelta = ((state.studentProfile.weeklyMasteryDelta + (outcome.masteryDelta * 0.1f)) * 10f).roundToInt() / 10f,
                        xpPoints = state.studentProfile.xpPoints + xpBonus
                    )
                    val updatedPoints = if (state.progressPoints.isNotEmpty()) {
                        state.progressPoints.dropLast(1) + state.progressPoints.last().copy(
                            masteryPercent = roundedMastery,
                            milestoneNote = if (outcome.isResolved) {
                                "Resolved ${targetGap.missingSkillName}: ${outcome.correctCount}/${outcome.totalCount}"
                            } else {
                                "Practiced ${targetGap.missingSkillName}: ${outcome.correctCount}/${outcome.totalCount}"
                            }
                        )
                    } else {
                        state.progressPoints
                    }

                    state.copy(
                        studentProfile = updatedProfile,
                        skills = updatedSkills,
                        progressPoints = updatedPoints,
                        topicProgress = updatedTopicProgress,
                        practiceHubGaps = updatedHubGaps,
                        domainComparisons = recomputeDomainComparisons(updatedSkills),
                        gapPlanStatusMessage = outcome.feedbackMessage,
                        rootCauseState = state.rootCauseState.copy(
                            confirmedGaps = updatedSessionGaps,
                            isReassessingGapId = null,
                            lastReassessmentFeedback = outcome.feedbackMessage
                        )
                    )
                }
                // Persist reassessed gap, topic progress, and updated mastery profile to Firestore
                val repo = firestoreRepository
                if (repo != null) {
                    val savedState = _uiState.value
                    var hadSaveError = false
                    val updatedGap = savedState.practiceHubGaps.firstOrNull { it.id == gapId }
                        ?: savedState.rootCauseState.confirmedGaps.firstOrNull { it.id == gapId }
                    if (updatedGap != null) {
                        repo.saveConfirmedGap(updatedGap).onFailure { e ->
                            hadSaveError = true
                            Log.w(VM_TAG, "Failed to update reassessed gap ${updatedGap.id}", e)
                            _uiState.update {
                                it.copy(cloudSyncError = formatFirestoreErrorMessage(e, "Failed to update reassessed gap."))
                            }
                        }
                    }
                    val updatedTp = savedState.topicProgress[targetGap.topicKey]
                    if (updatedTp != null) {
                        repo.saveTopicProgress(updatedTp).onFailure { e ->
                            hadSaveError = true
                            Log.w(VM_TAG, "Failed to update topic progress for ${targetGap.topicKey}", e)
                            _uiState.update {
                                it.copy(cloudSyncError = formatFirestoreErrorMessage(e, "Failed to update topic progress."))
                            }
                        }
                    }
                    repo.upsertUserProfile(
                        displayName = userDisplayName ?: savedState.studentProfile.name,
                        email = userEmail,
                        profile = savedState.studentProfile
                    ).onFailure { e ->
                        hadSaveError = true
                        Log.w(VM_TAG, "Failed to update cloud profile after reassessment", e)
                        _uiState.update {
                            it.copy(cloudSyncError = formatFirestoreErrorMessage(e, "Failed to update cloud profile."))
                        }
                    }
                    if (!hadSaveError) {
                        _uiState.update { state ->
                            state.copy(
                                cloudSyncError = null,
                                rootCauseState = state.rootCauseState.copy(
                                    cloudSaveStatus = if (outcome.isResolved) {
                                        "Gap marked Resolved & saved to Cloud Firestore."
                                    } else {
                                        "Practice progress saved to Cloud Firestore (score 80%+ to resolve)."
                                    }
                                )
                            )
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Gap reassessment failed: ${GeminiErrorFormatter.formatCauseSummary(e)}", e)
                val friendly = GeminiErrorFormatter.format(e, "reassessment evaluation")
                _uiState.update { state ->
                    state.copy(
                        gapPlanErrorMessage = friendly,
                        rootCauseState = state.rootCauseState.copy(
                            isReassessingGapId = null,
                            errorMessage = friendly
                        )
                    )
                }
            }
        }
    }

    fun syncConfirmedGapsToLearningPath() {
        var syncedSteps: List<LearningPathStep> = emptyList()
        _uiState.update { state ->
            val steps = state.rootCauseState.generatedPathSteps
            if (steps.isEmpty()) return@update state
            syncedSteps = steps
            state.copy(
                learningPath = steps,
                gapPlanStatusMessage = "Learning path synced from confirmed gaps.",
                rootCauseState = state.rootCauseState.copy(isPathSynced = true)
            )
        }
        val repo = firestoreRepository
        if (repo != null && syncedSteps.isNotEmpty()) {
            viewModelScope.launch {
                repo.saveLearningPathSteps(syncedSteps).onFailure { e ->
                    _uiState.update {
                        it.copy(cloudSyncError = formatFirestoreErrorMessage(e, "Failed to sync learning path to Firestore."))
                    }
                }
            }
        }
    }

    fun resetRootCauseEngine() {
        _uiState.update { state ->
            state.copy(
                rootCauseState = RootCauseEngineState(
                    isSamplePlaceholder = !aiRepository.isLiveAiEnabled
                )
            )
        }
    }

    fun resetPrototypeData() {
        _uiState.update {
            SkillBridgeUiState(
                currentDestination = it.currentDestination,
                isDarkMode = it.isDarkMode,
                studentProfile = initialProfile,
                aiSummary = SampleData.initialAiSummary.copy(
                    isSamplePlaceholder = !aiRepository.isLiveAiEnabled
                ),
                rootCauseState = RootCauseEngineState(
                    isSamplePlaceholder = !aiRepository.isLiveAiEnabled
                ),
                isAiLiveEnabled = aiRepository.isLiveAiEnabled
            )
        }
    }

    private fun mergeConfirmedGaps(
        existing: List<ConfirmedGapReport>,
        sessionGaps: List<ConfirmedGapReport>,
        cloudRecords: List<ConfirmedGapRecord>
    ): List<ConfirmedGapReport> {
        val byId = linkedMapOf<String, ConfirmedGapReport>()
        // Keep session gaps first so rich in-memory resources/questions/answers stay intact.
        sessionGaps.forEach { byId[it.id] = it }
        existing.forEach { gap ->
            if (!byId.containsKey(gap.id)) byId[gap.id] = gap
        }
        cloudRecords.forEach { rec ->
            val id = rec.id.ifBlank { "cloud_${rec.topicKey}_${rec.missingSkillName.hashCode()}" }
            val current = byId[id]
            val parsedStatus = enumValues<GapStatus>().firstOrNull { it.name == rec.status }
                ?: if (rec.resolved) GapStatus.RESOLVED
                else if (rec.reassessed && rec.reassessmentCorrectCount > 0L) GapStatus.IN_PROGRESS
                else GapStatus.ACTIVE
            if (current == null) {
                byId[id] = rec.toGapReport(id, parsedStatus)
            } else {
                // Only lift cloud resolution metadata if cloud has a newer attempt count.
                val cloudAttempts = rec.practiceAttemptsCount.toInt()
                if (cloudAttempts > current.practiceAttemptsCount) {
                    byId[id] = current.copy(
                        isReassessed = rec.reassessed,
                        reassessmentCorrectCount = rec.reassessmentCorrectCount.toInt(),
                        reassessmentScorePercent = rec.reassessmentScorePercent?.toInt(),
                        masteryAfterPercent = rec.masteryAfterPercent?.toInt(),
                        isResolved = rec.resolved,
                        status = parsedStatus,
                        practiceAttemptsCount = cloudAttempts
                    )
                }
            }
        }
        return byId.values.toList()
    }

    private fun recomputeGapCountsInTopicProgress(
        current: Map<String, TopicProgressRecord>,
        allGaps: List<ConfirmedGapReport>,
        skills: List<SkillMetric>
    ): Map<String, TopicProgressRecord> {
        val updated = current.toMutableMap()
        allGaps.groupBy { it.topicKey }.forEach { (topicKey, gaps) ->
            val existing = updated[topicKey]
            val skill = skills.firstOrNull { it.topicKey == topicKey }
            updated[topicKey] = (existing ?: TopicProgressRecord(
                id = topicKey,
                topicKey = topicKey,
                topicLabel = skill?.domain ?: gaps.first().domain
            )).copy(
                topicLabel = skill?.domain ?: gaps.first().domain,
                activeGapCount = gaps.count { !it.isResolved }.toLong(),
                resolvedGapCount = gaps.count { it.isResolved }.toLong(),
                masteryPercent = (skill?.masteryPercent ?: existing?.masteryPercent?.toInt() ?: 50).toLong().coerceIn(0L, 100L)
            )
        }
        return updated
    }

    private fun ConfirmedGapRecord.toGapReport(safeId: String, parsedStatus: GapStatus): ConfirmedGapReport =
        ConfirmedGapReport(
            id = safeId,
            missingSkillName = missingSkillName.ifBlank { "Learning Gap" },
            domain = domain.ifBlank { "Computer Science" },
            topicKey = topicKey,
            conceptExplanation = conceptExplanation,
            whyStudentStruggled = whyStudentStruggled,
            evidenceSummary = evidenceSummary,
            recommendedResources = emptyList(),
            progressiveQuestions = emptyList(),
            isReassessed = reassessed,
            reassessmentCorrectCount = reassessmentCorrectCount.toInt(),
            reassessmentScorePercent = reassessmentScorePercent?.toInt(),
            masteryBeforePercent = masteryBeforePercent.toInt(),
            masteryAfterPercent = masteryAfterPercent?.toInt(),
            status = parsedStatus,
            isResolved = resolved || parsedStatus == GapStatus.RESOLVED,
            practiceAttemptsCount = practiceAttemptsCount.toInt()
        )

    private fun LearningPathStepRecord.toLearningPathStep(): LearningPathStep {
        val rType = enumValues<ResourceType>().firstOrNull { it.name == resourceType }
            ?: ResourceType.CONCEPT_LAB
        return LearningPathStep(
            id = id.ifBlank { "lp_cloud_$stepNumber" },
            stepNumber = stepNumber.toInt(),
            title = title,
            domain = domain,
            description = description,
            durationMinutes = durationMinutes.toInt(),
            resourceType = rType,
            masteryBoostPoints = masteryBoostPoints.toInt(),
            isCompleted = completed,
            isCurrent = current,
            keyConcepts = keyConcepts,
            topicKey = topicKey
        )
    }

    private fun recomputeDomainComparisons(skills: List<SkillMetric>): List<DomainComparison> {
        fun avgFor(predicate: (SkillMetric) -> Boolean, fallback: Float): Float {
            val matched = skills.filter(predicate)
            return if (matched.isEmpty()) fallback else matched.map { it.masteryPercent }.average().toFloat()
        }
        return listOf(
            DomainComparison("DSA", "Data Structures", avgFor({ it.topicKey == "dsa" }, 82f), 90f),
            DomainComparison("DB", "Databases", avgFor({ it.topicKey == "dbms" }, 88f), 88f),
            DomainComparison("AI/ML", "Machine Learning", avgFor({ it.topicKey == "ml" }, 71f), 85f),
            DomainComparison("OS", "Operating Systems", avgFor({ it.topicKey == "os" }, 58f), 80f),
            DomainComparison("CN", "Computer Networks", avgFor({ it.topicKey == "cn" }, 79f), 82f),
            DomainComparison("DP", "Dynamic Prog.", avgFor({ it.topicKey == "dp" }, 46f), 85f)
        )
    }
}

internal fun reindexCurrentLearningPathStep(steps: List<LearningPathStep>): List<LearningPathStep> {
    var assignedCurrent = false
    return steps.map { step ->
        if (!step.isCompleted && !assignedCurrent) {
            assignedCurrent = true
            step.copy(isCurrent = true)
        } else {
            step.copy(isCurrent = false)
        }
    }
}

internal data class AutoCompleteLearningPathResult(
    val updatedSteps: List<LearningPathStep>,
    val autoCompletedCount: Int,
    val completedTopicsSummary: String
)

internal fun autoCompleteMasteredLearningPathSteps(
    steps: List<LearningPathStep>,
    session: QuizSessionState,
    updatedSkills: List<SkillMetric>
): AutoCompleteLearningPathResult {
    if (steps.isEmpty()) {
        return AutoCompleteLearningPathResult(steps, 0, "")
    }

    val qualifiedTopics = mutableSetOf<String>()
    session.attempts.groupBy { it.question.topicKey }.forEach { (topicKey, topicAttempts) ->
        val topicCorrect = topicAttempts.count { it.isCorrect }
        val topicScorePercent = ((topicCorrect.toFloat() / topicAttempts.size.coerceAtLeast(1)) * 100f).roundToInt()
        val matchedSkills = updatedSkills.filter { it.topicKey == topicKey }
        val skillMasteryReached = matchedSkills.isNotEmpty() &&
            matchedSkills.map { it.masteryPercent }.average() >= GAP_RESOLUTION_THRESHOLD_PERCENT
        val quizMasteryReached = !session.isRetryMissedMode &&
            topicScorePercent >= GAP_RESOLUTION_THRESHOLD_PERCENT &&
            (session.selectedTopicKey == topicKey || topicAttempts.size >= 2)
        if (skillMasteryReached || quizMasteryReached) {
            qualifiedTopics += topicKey
        }
    }

    if (!session.isRetryMissedMode &&
        session.selectedTopicKey == "all" &&
        session.scorePercent >= GAP_RESOLUTION_THRESHOLD_PERCENT
    ) {
        qualifiedTopics += "all"
    }

    if (qualifiedTopics.isEmpty()) {
        return AutoCompleteLearningPathResult(steps, 0, "")
    }

    var completedCount = 0
    val completedDomains = linkedSetOf<String>()
    val updated = steps.map { step ->
        if (!step.isCompleted && step.topicKey in qualifiedTopics) {
            completedCount += 1
            completedDomains += step.domain.ifBlank { step.topicKey.uppercase() }
            step.copy(isCompleted = true)
        } else {
            step
        }
    }

    if (completedCount == 0) {
        return AutoCompleteLearningPathResult(steps, 0, "")
    }

    return AutoCompleteLearningPathResult(
        updatedSteps = reindexCurrentLearningPathStep(updated),
        autoCompletedCount = completedCount,
        completedTopicsSummary = completedDomains.joinToString(", ")
    )
}

