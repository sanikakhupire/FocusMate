package com.focusmate.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FocusSessionDao {
    @Query("SELECT * FROM focus_sessions WHERE completedAtMillis >= :startMillis ORDER BY completedAtMillis DESC")
    fun observeSessionsSince(startMillis: Long): Flow<List<FocusSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: FocusSessionEntity)
}

@Dao
interface StudyGoalDao {
    @Query("SELECT * FROM study_goals ORDER BY isCompleted ASC, createdAtMillis DESC")
    fun observeGoals(): Flow<List<StudyGoalEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: StudyGoalEntity)

    @Query("UPDATE study_goals SET isCompleted = :isCompleted WHERE id = :id")
    suspend fun updateCompletion(id: Long, isCompleted: Boolean)

    @Query("DELETE FROM study_goals WHERE id = :id")
    suspend fun deleteGoalById(id: Long)
}

@Dao
interface SyllabusSubjectDao {
    @Query("SELECT * FROM syllabus_subjects ORDER BY id ASC")
    fun observeSubjects(): Flow<List<SyllabusSubjectEntity>>

    @Query("SELECT COUNT(*) FROM syllabus_subjects")
    suspend fun countSubjects(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(subjects: List<SyllabusSubjectEntity>)

    @Query("UPDATE syllabus_subjects SET completedTopics = :completedTopics WHERE id = :id")
    suspend fun updateCompletedTopics(id: Long, completedTopics: Int)
}
