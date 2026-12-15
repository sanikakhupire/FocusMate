package com.focusmate.app.data.repository

import com.focusmate.app.data.local.StudyGoalDao
import com.focusmate.app.data.local.StudyGoalEntity
import com.focusmate.app.data.local.SyllabusSubjectDao
import com.focusmate.app.data.local.SyllabusSubjectEntity
import com.focusmate.app.domain.model.StudyGoal
import com.focusmate.app.domain.model.SyllabusSubject
import com.focusmate.app.domain.repository.PlannerRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PlannerRepositoryImpl(
    private val goalDao: StudyGoalDao,
    private val syllabusDao: SyllabusSubjectDao
) : PlannerRepository {

    override fun observeGoals(): Flow<List<StudyGoal>> {
        return goalDao.observeGoals().map { list -> list.map { it.toDomain() } }
    }

    override suspend fun addGoal(title: String, subject: String) {
        goalDao.insertGoal(
            StudyGoalEntity(
                title = title,
                subject = subject,
                isCompleted = false,
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    override suspend fun toggleGoal(id: Long, isCompleted: Boolean) {
        goalDao.updateCompletion(id = id, isCompleted = isCompleted)
    }

    override suspend fun deleteGoal(id: Long) {
        goalDao.deleteGoalById(id)
    }

    override fun observeSyllabusSubjects(): Flow<List<SyllabusSubject>> {
        return syllabusDao.observeSubjects().map { list -> list.map { it.toDomain() } }
    }

    override suspend fun ensureDefaultSyllabus() {
        if (syllabusDao.countSubjects() == 0) {
            syllabusDao.insertAll(
                listOf(
                    SyllabusSubjectEntity(name = "Operating Systems", completedTopics = 0, totalTopics = 12),
                    SyllabusSubjectEntity(name = "Database Management", completedTopics = 0, totalTopics = 10),
                    SyllabusSubjectEntity(name = "Algorithms & Data Structures", completedTopics = 0, totalTopics = 14)
                )
            )
        }
    }

    override suspend fun updateSyllabusCompletedTopics(id: Long, completedTopics: Int) {
        syllabusDao.updateCompletedTopics(id = id, completedTopics = completedTopics)
    }
}
