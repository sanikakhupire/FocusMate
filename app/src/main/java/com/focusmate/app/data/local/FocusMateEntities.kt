package com.focusmate.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.focusmate.app.domain.model.FocusSession
import com.focusmate.app.domain.model.StudyGoal
import com.focusmate.app.domain.model.SyllabusSubject

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val durationMinutes: Int,
    val modeLabel: String,
    val completedAtMillis: Long
) {
    fun toDomain(): FocusSession = FocusSession(
        id = id,
        durationMinutes = durationMinutes,
        modeLabel = modeLabel,
        completedAtMillis = completedAtMillis
    )
}

@Entity(tableName = "study_goals")
data class StudyGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val subject: String,
    val isCompleted: Boolean,
    val createdAtMillis: Long
) {
    fun toDomain(): StudyGoal = StudyGoal(
        id = id,
        title = title,
        subject = subject,
        isCompleted = isCompleted,
        createdAtMillis = createdAtMillis
    )
}

@Entity(tableName = "syllabus_subjects")
data class SyllabusSubjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val completedTopics: Int,
    val totalTopics: Int
) {
    fun toDomain(): SyllabusSubject = SyllabusSubject(
        id = id,
        name = name,
        completedTopics = completedTopics,
        totalTopics = totalTopics
    )
}
