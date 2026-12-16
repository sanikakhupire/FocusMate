package com.focusmate.app

import com.focusmate.app.domain.model.FocusSession
import com.focusmate.app.domain.model.MockTestResult
import com.focusmate.app.domain.model.RevisionItem
import com.focusmate.app.domain.model.StudyGoal
import com.focusmate.app.domain.model.SyllabusSubject
import com.focusmate.app.domain.repository.FocusRepository
import com.focusmate.app.domain.repository.PlannerRepository
import com.focusmate.app.presentation.progress.ProgressViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProgressViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `achievements unlock based on sessions and mock tests`() = runTest {
        val now = System.currentTimeMillis()
        val focusRepo = FakeFocusRepository(
            listOf(
                FocusSession(1L, 125, "Extended", now)
            )
        )
        val plannerRepo = FakePlannerRepository(
            mockTests = listOf(MockTestResult(1L, "Test 1", 75.0, 100.0, now))
        )

        val viewModel = ProgressViewModel(focusRepo, plannerRepo)
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(125, state.totalMinutesThisWeek)
        assertEquals(1, state.currentStreakDays)
        assertEquals(1, state.recentSessions.size)
        assertEquals(75, state.averageMockScorePercent)
        assertTrue(state.achievements.first { it.id == "first_focus" }.isUnlocked)
        assertTrue(state.achievements.first { it.id == "deep_worker" }.isUnlocked)
        assertTrue(state.achievements.first { it.id == "test_ready" }.isUnlocked)

        collectJob.cancel()
    }

    private class FakeFocusRepository(initial: List<FocusSession>) : FocusRepository {
        private val flow = MutableStateFlow(initial)
        override fun observeSessionsSince(startMillis: Long): Flow<List<FocusSession>> = flow
        override suspend fun recordSession(durationMinutes: Int, modeLabel: String) = Unit
    }

    private class FakePlannerRepository(
        goals: List<StudyGoal> = emptyList(),
        mockTests: List<MockTestResult> = emptyList()
    ) : PlannerRepository {
        private val goalsFlow = MutableStateFlow(goals)
        private val syllabusFlow = MutableStateFlow<List<SyllabusSubject>>(emptyList())
        private val revisionsFlow = MutableStateFlow<List<RevisionItem>>(emptyList())
        private val mockTestsFlow = MutableStateFlow(mockTests)

        override fun observeGoals(): Flow<List<StudyGoal>> = goalsFlow
        override suspend fun addGoal(title: String, subject: String) = Unit
        override suspend fun toggleGoal(id: Long, isCompleted: Boolean) = Unit
        override suspend fun deleteGoal(id: Long) = Unit
        override fun observeSyllabusSubjects(): Flow<List<SyllabusSubject>> = syllabusFlow
        override suspend fun ensureDefaultSyllabus() = Unit
        override suspend fun addSyllabusSubject(name: String, totalTopics: Int) = Unit
        override suspend fun updateSyllabusCompletedTopics(id: Long, completedTopics: Int) = Unit
        override suspend fun deleteSyllabusSubject(id: Long) = Unit
        override fun observeRevisions(): Flow<List<RevisionItem>> = revisionsFlow
        override suspend fun addRevision(topic: String, subject: String) = Unit
        override suspend fun markRevisionReviewed(id: Long) = Unit
        override suspend fun deleteRevision(id: Long) = Unit
        override fun observeMockTests(): Flow<List<MockTestResult>> = mockTestsFlow
        override suspend fun addMockTest(title: String, score: Double, maxScore: Double) = Unit
        override suspend fun deleteMockTest(id: Long) = Unit
    }
}
