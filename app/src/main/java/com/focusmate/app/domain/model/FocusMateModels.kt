package com.focusmate.app.domain.model

data class FocusSession(
    val id: Long = 0L,
    val durationMinutes: Int,
    val modeLabel: String,
    val completedAtMillis: Long
)

data class StudyGoal(
    val id: Long = 0L,
    val title: String,
    val subject: String,
    val isCompleted: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class SyllabusSubject(
    val id: Long = 0L,
    val name: String,
    val completedTopics: Int,
    val totalTopics: Int
) {
    val progress: Float
        get() = if (totalTopics > 0) {
            completedTopics.toFloat() / totalTopics.toFloat()
        } else {
            0f
        }
}

data class UserPreferences(
    val examTarget: String = "GATE CS 2027",
    val dailyTargetMinutes: Int = 180,
    val appBlockerEnabled: Boolean = false,
    val strictModeEnabled: Boolean = false,
    val focusRemindersEnabled: Boolean = true,
    val blockedPackages: Set<String> = emptySet()
)

data class AuthUser(
    val uid: String,
    val email: String,
    val displayName: String
)

data class FriendProfile(
    val uid: String,
    val displayName: String,
    val email: String,
    val examTarget: String
)

data class StudyRoom(
    val id: String,
    val name: String,
    val subject: String,
    val hostName: String,
    val participantCount: Int,
    val isJoined: Boolean = false
)

data class RevisionItem(
    val id: Long = 0L,
    val topic: String,
    val subject: String,
    val revisionCount: Int = 0,
    val lastReviewedMillis: Long = System.currentTimeMillis()
)

data class MockTestResult(
    val id: Long = 0L,
    val title: String,
    val score: Double,
    val maxScore: Double,
    val takenAtMillis: Long = System.currentTimeMillis()
) {
    val percentage: Int
        get() = if (maxScore > 0.0) ((score / maxScore) * 100.0).toInt().coerceIn(0, 100) else 0
}

data class AchievementBadge(
    val id: String,
    val title: String,
    val description: String,
    val isUnlocked: Boolean
)
