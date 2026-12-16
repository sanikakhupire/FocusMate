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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubject(subject: SyllabusSubjectEntity)

    @Query("UPDATE syllabus_subjects SET completedTopics = :completedTopics WHERE id = :id")
    suspend fun updateCompletedTopics(id: Long, completedTopics: Int)

    @Query("DELETE FROM syllabus_subjects WHERE id = :id")
    suspend fun deleteSubjectById(id: Long)
}

@Dao
interface RevisionDao {
    @Query("SELECT * FROM revision_items ORDER BY lastReviewedMillis ASC")
    fun observeRevisions(): Flow<List<RevisionItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRevision(item: RevisionItemEntity)

    @Query("UPDATE revision_items SET revisionCount = revisionCount + 1, lastReviewedMillis = :timestamp WHERE id = :id")
    suspend fun markReviewed(id: Long, timestamp: Long)

    @Query("DELETE FROM revision_items WHERE id = :id")
    suspend fun deleteRevision(id: Long)
}

@Dao
interface MockTestDao {
    @Query("SELECT * FROM mock_tests ORDER BY takenAtMillis DESC")
    fun observeMockTests(): Flow<List<MockTestEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMockTest(test: MockTestEntity)

    @Query("DELETE FROM mock_tests WHERE id = :id")
    suspend fun deleteMockTest(id: Long)
}
