package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.ConfirmedGapRecord
import com.example.model.ConfirmedGapReport
import com.example.model.FirestoreUserProfile
import com.example.model.LearningPathStep
import com.example.model.LearningPathStepRecord
import com.example.model.QuizResultRecord
import com.example.model.QuizSessionState
import com.example.model.RootCauseAnalysisRecord
import com.example.model.StudentProfile
import com.example.model.TopicProgressRecord
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private val VALID_TOPIC_KEYS = setOf("dsa", "dp", "os", "ml", "dbms", "cn", "all")

/**
 * Firestore repository scoped strictly to the provisioned named database
 * (`R.string.firestore_database_id`) and the authenticated Google user's UID.
 */
class SkillBridgeFirestoreRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun normalizeTopicKey(topicKey: String): String =
        if (topicKey in VALID_TOPIC_KEYS) topicKey else "all"

    suspend fun loadUserProfile(): Result<FirestoreUserProfile?> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val snap = docRef.get().await()
            if (!snap.exists()) {
                Result.success(null)
            } else {
                Result.success(
                    snap.toObject(
                        FirestoreUserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertUserProfile(
        displayName: String,
        email: String?,
        profile: StudentProfile
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val safeName = displayName.trim().ifBlank { profile.name }.take(120)
            val safeMastery = profile.overallMasteryPercent.toDouble().coerceIn(0.0, 100.0)
            val safeAvg = profile.avgQuizScore.toDouble().coerceIn(0.0, 100.0)
            val safeQuizzes = profile.totalQuizzesTaken.toLong().coerceAtLeast(0L)
            val safeXp = profile.xpPoints.toLong().coerceAtLeast(0L)

            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                val updatePayload = mapOf<String, Any?>(
                    "displayName" to safeName,
                    "email" to email?.take(200),
                    "overallMasteryPercent" to safeMastery,
                    "avgQuizScore" to safeAvg,
                    "totalQuizzesTaken" to safeQuizzes,
                    "xpPoints" to safeXp,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(updatePayload).await()
            } else {
                val createPayload = mapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to email?.take(200),
                    "overallMasteryPercent" to safeMastery,
                    "avgQuizScore" to safeAvg,
                    "totalQuizzesTaken" to safeQuizzes,
                    "xpPoints" to safeXp,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveQuizResult(session: QuizSessionState): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/quizResults"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("quizResults").document()
            docPath = docRef.path

            val safeTotal = session.attempts.size.coerceAtLeast(session.questions.size).coerceAtLeast(1)
            val prereqList = session.prerequisiteGaps.map { it.first.take(120) }.take(20)
            val payload = mapOf(
                "userId" to uid,
                "topicKey" to normalizeTopicKey(session.selectedTopicKey),
                "subjectTitle" to session.selectedSubjectTitle.trim().ifBlank { "Quiz" }.take(120),
                "correctCount" to session.correctCount.coerceIn(0, 200),
                "incorrectCount" to session.incorrectCount.coerceIn(0, 200),
                "unansweredCount" to session.unansweredCount.coerceIn(0, 200),
                "totalQuestions" to safeTotal.coerceIn(1, 200),
                "scorePercent" to session.scorePercent.coerceIn(0, 100),
                "elapsedSeconds" to session.elapsedSeconds.coerceIn(0, 86400),
                "xpEarned" to session.xpEarned.coerceIn(0, 100000),
                "retryMissedMode" to session.isRetryMissedMode,
                "prerequisiteGaps" to prereqList,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeQuizResults(): Flow<List<QuizResultRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/quizResults"
        emitAll(
            db.collection("users").document(uid).collection("quizResults")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        QuizResultRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveConfirmedGap(gap: ConfirmedGapReport): Result<Unit> {
        val safeDocId = sanitizeGapDocId(gap.id)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/confirmedGaps/$safeDocId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("confirmedGaps").document(safeDocId)
            docPath = docRef.path

            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                val existingAttempts = existingSnap.getLong("practiceAttemptsCount") ?: 0L
                val incomingAttempts = gap.practiceAttemptsCount.toLong().coerceIn(0L, 1000L)
                // Never overwrite previously saved reassessment/resolution history with a lower-attempt snapshot
                // (e.g., when re-diagnosing the same quiz question in a later session).
                if (incomingAttempts < existingAttempts) {
                    return Result.success(Unit)
                }
                val existingResolved = existingSnap.getBoolean("resolved") ?: false
                if (existingResolved && !gap.isResolved && incomingAttempts == existingAttempts) {
                    return Result.success(Unit)
                }
                val updatePayload = mapOf<String, Any?>(
                    "reassessed" to gap.isReassessed,
                    "reassessmentCorrectCount" to gap.reassessmentCorrectCount.coerceIn(0, 20),
                    "reassessmentScorePercent" to gap.reassessmentScorePercent?.coerceIn(0, 100),
                    "masteryAfterPercent" to gap.masteryAfterPercent?.coerceIn(0, 100),
                    "resolved" to gap.isResolved,
                    "status" to gap.status.name,
                    "practiceAttemptsCount" to incomingAttempts,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(updatePayload).await()
            } else {
                val createPayload = mapOf<String, Any?>(
                    "userId" to uid,
                    "missingSkillName" to gap.missingSkillName.trim().ifBlank { "Learning Gap" }.take(160),
                    "domain" to gap.domain.trim().ifBlank { "Computer Science" }.take(80),
                    "topicKey" to normalizeTopicKey(gap.topicKey),
                    "conceptExplanation" to gap.conceptExplanation.trim().ifBlank { "Core concept explanation." }.take(2000),
                    "whyStudentStruggled" to gap.whyStudentStruggled.trim().ifBlank { "Diagnosed from quiz and verification check." }.take(2000),
                    "evidenceSummary" to gap.evidenceSummary.trim().ifBlank { "Quiz mistake + diagnostic check" }.take(500),
                    "reassessed" to gap.isReassessed,
                    "reassessmentCorrectCount" to gap.reassessmentCorrectCount.coerceIn(0, 20),
                    "reassessmentScorePercent" to gap.reassessmentScorePercent?.coerceIn(0, 100),
                    "masteryBeforePercent" to gap.masteryBeforePercent.coerceIn(0, 100),
                    "masteryAfterPercent" to gap.masteryAfterPercent?.coerceIn(0, 100),
                    "resolved" to gap.isResolved,
                    "status" to gap.status.name,
                    "practiceAttemptsCount" to gap.practiceAttemptsCount.toLong().coerceIn(0L, 1000L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeConfirmedGaps(): Flow<List<ConfirmedGapRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/confirmedGaps"
        emitAll(
            db.collection("users").document(uid).collection("confirmedGaps")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ConfirmedGapRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveRootCauseAnalysis(
        topicKey: String,
        subjectTitle: String,
        sourceLabel: String,
        analyzedQuestionCount: Int,
        confirmedGapCount: Int,
        ruledOutCount: Int,
        summaryHeadline: String,
        summaryBody: String,
        missingSkills: List<String>,
        liveAi: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/rootCauseAnalyses"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("rootCauseAnalyses").document()
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "topicKey" to normalizeTopicKey(topicKey),
                "subjectTitle" to subjectTitle.trim().ifBlank { "Quiz" }.take(120),
                "sourceLabel" to sourceLabel.trim().ifBlank { "Quiz analysis" }.take(200),
                "analyzedQuestionCount" to analyzedQuestionCount.coerceIn(0, 200),
                "confirmedGapCount" to confirmedGapCount.coerceIn(0, 50),
                "ruledOutCount" to ruledOutCount.coerceIn(0, 50),
                "summaryHeadline" to summaryHeadline.trim().ifBlank { "Diagnostic complete" }.take(240),
                "summaryBody" to summaryBody.trim().take(2000),
                "missingSkills" to missingSkills.map { it.trim().take(120) }.filter { it.isNotEmpty() }.take(20),
                "liveAi" to liveAi,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeRootCauseAnalyses(): Flow<List<RootCauseAnalysisRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/rootCauseAnalyses"
        emitAll(
            db.collection("users").document(uid).collection("rootCauseAnalyses")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RootCauseAnalysisRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveTopicProgress(record: TopicProgressRecord): Result<Unit> {
        val safeTopicKey = normalizeTopicKey(record.topicKey)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/topicProgress/$safeTopicKey"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("topicProgress").document(safeTopicKey)
            docPath = docRef.path

            val safeLabel = record.topicLabel.trim().ifBlank { safeTopicKey.uppercase() }.take(80)
            val safeAttempts = record.attemptsCount.coerceIn(0L, 100000L)
            val safeCorrect = record.correctCount.coerceIn(0L, 100000L)
            val safeAccuracy = record.accuracyPercent.coerceIn(0L, 100L)
            val safePracticeAnswered = record.practiceAnsweredCount.coerceIn(0L, 100000L)
            val safePracticeCorrect = record.practiceCorrectCount.coerceIn(0L, 100000L)
            val safeActiveGaps = record.activeGapCount.coerceIn(0L, 200L)
            val safeResolvedGaps = record.resolvedGapCount.coerceIn(0L, 200L)
            val safeMastery = record.masteryPercent.coerceIn(0L, 100L)

            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                val updatePayload = mapOf(
                    "topicLabel" to safeLabel,
                    "attemptsCount" to safeAttempts,
                    "correctCount" to safeCorrect,
                    "accuracyPercent" to safeAccuracy,
                    "practiceAnsweredCount" to safePracticeAnswered,
                    "practiceCorrectCount" to safePracticeCorrect,
                    "activeGapCount" to safeActiveGaps,
                    "resolvedGapCount" to safeResolvedGaps,
                    "masteryPercent" to safeMastery,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            } else {
                val createPayload = mapOf(
                    "userId" to uid,
                    "topicKey" to safeTopicKey,
                    "topicLabel" to safeLabel,
                    "attemptsCount" to safeAttempts,
                    "correctCount" to safeCorrect,
                    "accuracyPercent" to safeAccuracy,
                    "practiceAnsweredCount" to safePracticeAnswered,
                    "practiceCorrectCount" to safePracticeCorrect,
                    "activeGapCount" to safeActiveGaps,
                    "resolvedGapCount" to safeResolvedGaps,
                    "masteryPercent" to safeMastery,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeTopicProgress(): Flow<List<TopicProgressRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/topicProgress"
        emitAll(
            db.collection("users").document(uid).collection("topicProgress")
                .limit(20)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TopicProgressRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveLearningPathSteps(steps: List<LearningPathStep>): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/learningPathSteps"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users").document(uid).collection("learningPathSteps")
            docPath = colRef.path

            val boundedSteps = steps.take(20)
            val newIds = boundedSteps.map { sanitizeGapDocId(it.id) }.toSet()

            val existingDocs = colRef.get().await().documents
            val existingIds = existingDocs.map { it.id }.toSet()

            val batch = db.batch()
            existingDocs.forEach { doc ->
                if (doc.id !in newIds) {
                    batch.delete(doc.reference)
                }
            }

            boundedSteps.forEachIndexed { idx, step ->
                val safeId = sanitizeGapDocId(step.id)
                val docRef = colRef.document(safeId)
                val safeConcepts = step.keyConcepts.map { it.trim().take(80) }.filter { it.isNotEmpty() }.take(12)
                val commonFields = mapOf(
                    "stepNumber" to (idx + 1).coerceIn(1, 50),
                    "title" to step.title.trim().ifBlank { "Learning Step ${idx + 1}" }.take(160),
                    "domain" to step.domain.trim().ifBlank { "Computer Science" }.take(80),
                    "description" to step.description.trim().take(2000),
                    "durationMinutes" to step.durationMinutes.coerceIn(5, 180),
                    "resourceType" to step.resourceType.name,
                    "masteryBoostPoints" to step.masteryBoostPoints.coerceIn(0, 40),
                    "completed" to step.isCompleted,
                    "current" to step.isCurrent,
                    "keyConcepts" to safeConcepts,
                    "topicKey" to normalizeTopicKey(step.topicKey),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safeId in existingIds) {
                    batch.update(docRef, commonFields)
                } else {
                    val createPayload = commonFields + mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                    batch.set(docRef, createPayload)
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateLearningPathStepState(
        stepId: String,
        completed: Boolean,
        current: Boolean
    ): Result<Boolean> {
        val safeId = sanitizeGapDocId(stepId)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/learningPathSteps/$safeId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("learningPathSteps").document(safeId)
            docPath = docRef.path
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "completed" to completed,
                        "current" to current,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(true)
            } else {
                Result.success(false)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeLearningPathSteps(): Flow<List<LearningPathStepRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/learningPathSteps"
        emitAll(
            db.collection("users").document(uid).collection("learningPathSteps")
                .orderBy("stepNumber", Query.Direction.ASCENDING)
                .limit(20)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LearningPathStepRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    private fun sanitizeGapDocId(rawId: String): String {
        val cleaned = rawId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        return cleaned.ifBlank { "gap_record" }
    }
}
