package com.focusmate.app.data.repository

import com.focusmate.app.data.local.MockTestDao
import com.focusmate.app.data.local.MockTestEntity
import com.focusmate.app.data.local.RevisionDao
import com.focusmate.app.data.local.RevisionItemEntity
import com.focusmate.app.data.local.StudyGoalDao
import com.focusmate.app.data.local.StudyGoalEntity
import com.focusmate.app.data.local.SyllabusSubjectDao
import com.focusmate.app.data.local.SyllabusSubjectEntity
import com.focusmate.app.domain.model.MockTestResult
import com.focusmate.app.domain.model.RevisionItem
import com.focusmate.app.domain.model.StudyGoal
import com.focusmate.app.domain.model.SyllabusSubject
import com.focusmate.app.domain.repository.PlannerRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PlannerRepositoryImpl(
    private val goalDao: StudyGoalDao,
    private val syllabusDao: SyllabusSubjectDao,
    private val revisionDao: RevisionDao,
    private val mockTestDao: MockTestDao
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

    override suspend fun addSyllabusSubject(name: String, totalTopics: Int) {
        syllabusDao.insertSubject(
            SyllabusSubjectEntity(
                name = name,
                completedTopics = 0,
                totalTopics = totalTopics.coerceAtLeast(1)
            )
        )
    }

    override suspend fun updateSyllabusCompletedTopics(id: Long, completedTopics: Int) {
        syllabusDao.updateCompletedTopics(id = id, completedTopics = completedTopics)
    }

    override suspend fun deleteSyllabusSubject(id: Long) {
        syllabusDao.deleteSubjectById(id)
    }

    override fun observeRevisions(): Flow<List<RevisionItem>> {
        return revisionDao.observeRevisions().map { list -> list.map { it.toDomain() } }
    }

    override suspend fun addRevision(topic: String, subject: String) {
        revisionDao.insertRevision(
            RevisionItemEntity(
                topic = topic,
                subject = subject,
                revisionCount = 0,
                lastReviewedMillis = System.currentTimeMillis()
            )
        )
    }

    override suspend fun markRevisionReviewed(id: Long) {
        revisionDao.markReviewed(id = id, timestamp = System.currentTimeMillis())
    }

    override suspend fun deleteRevision(id: Long) {
        revisionDao.deleteRevision(id)
    }

    override fun observeMockTests(): Flow<List<MockTestResult>> {
        return mockTestDao.observeMockTests().map { list -> list.map { it.toDomain() } }
    }

    override suspend fun addMockTest(title: String, score: Double, maxScore: Double) {
        mockTestDao.insertMockTest(
            MockTestEntity(
                title = title,
                score = score,
                maxScore = maxScore,
                takenAtMillis = System.currentTimeMillis()
            )
        )
    }

    override suspend fun deleteMockTest(id: Long) {
        mockTestDao.deleteMockTest(id)
    }
}
