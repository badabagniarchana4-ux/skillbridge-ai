package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FirestoreUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val overallMasteryPercent: Double = 0.0,
    val avgQuizScore: Double = 0.0,
    val totalQuizzesTaken: Long = 0L,
    val xpPoints: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuizResultRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val topicKey: String = "dsa",
    val subjectTitle: String = "",
    val correctCount: Long = 0L,
    val incorrectCount: Long = 0L,
    val unansweredCount: Long = 0L,
    val totalQuestions: Long = 0L,
    val scorePercent: Long = 0L,
    val elapsedSeconds: Long = 0L,
    val xpEarned: Long = 0L,
    val retryMissedMode: Boolean = false,
    val prerequisiteGaps: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ConfirmedGapRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val missingSkillName: String = "",
    val domain: String = "",
    val topicKey: String = "dsa",
    val conceptExplanation: String = "",
    val whyStudentStruggled: String = "",
    val evidenceSummary: String = "",
    val reassessed: Boolean = false,
    val reassessmentCorrectCount: Long = 0L,
    val reassessmentScorePercent: Long? = null,
    val masteryBeforePercent: Long = 0L,
    val masteryAfterPercent: Long? = null,
    val resolved: Boolean = false,
    val status: String = "ACTIVE",
    val practiceAttemptsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RootCauseAnalysisRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val topicKey: String = "dsa",
    val subjectTitle: String = "",
    val sourceLabel: String = "",
    val analyzedQuestionCount: Long = 0L,
    val confirmedGapCount: Long = 0L,
    val ruledOutCount: Long = 0L,
    val summaryHeadline: String = "",
    val summaryBody: String = "",
    val missingSkills: List<String> = emptyList(),
    val liveAi: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TopicProgressRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val topicKey: String = "dsa",
    val topicLabel: String = "",
    val attemptsCount: Long = 0L,
    val correctCount: Long = 0L,
    val accuracyPercent: Long = 0L,
    val practiceAnsweredCount: Long = 0L,
    val practiceCorrectCount: Long = 0L,
    val activeGapCount: Long = 0L,
    val resolvedGapCount: Long = 0L,
    val masteryPercent: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LearningPathStepRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val stepNumber: Long = 1L,
    val title: String = "",
    val domain: String = "",
    val description: String = "",
    val durationMinutes: Long = 20L,
    val resourceType: String = "CONCEPT_LAB",
    val masteryBoostPoints: Long = 8L,
    val completed: Boolean = false,
    val current: Boolean = false,
    val keyConcepts: List<String> = emptyList(),
    val topicKey: String = "all",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
