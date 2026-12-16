package com.focusmate.app

import com.focusmate.app.domain.model.FocusSession
import com.focusmate.app.domain.model.UserPreferences
import com.focusmate.app.domain.repository.FocusRepository
import com.focusmate.app.domain.repository.UserPreferencesRepository
import com.focusmate.app.presentation.focus.FocusMode
import com.focusmate.app.presentation.focus.FocusViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FocusViewModelTest {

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
    fun `selectMode updates timer duration and formatted time`() = runTest {
        val viewModel = FocusViewModel(
            focusRepository = FakeFocusRepository(),
            userPreferencesRepository = FakePrefsRepository()
        )
        advanceUntilIdle()

        viewModel.selectMode(FocusMode.EXTENDED)
        assertEquals(50 * 60, viewModel.uiState.value.remainingSeconds)
        assertEquals("50:00", viewModel.uiState.value.formattedTime)
        assertFalse(viewModel.uiState.value.isRunning)

        viewModel.selectMode(FocusMode.SHORT_BREAK)
        assertEquals("05:00", viewModel.uiState.value.formattedTime)

        viewModel.adjustDurationMinutes(10)
        assertEquals("15:00", viewModel.uiState.value.formattedTime)

        viewModel.adjustDurationMinutes(-20)
        assertEquals("05:00", viewModel.uiState.value.formattedTime)
    }

    @Test
    fun `strict mode locks pause and reset while focus timer is running`() = runTest {
        val prefsRepo = FakePrefsRepository(UserPreferences(strictModeEnabled = true))
        val viewModel = FocusViewModel(
            focusRepository = FakeFocusRepository(),
            userPreferencesRepository = prefsRepo
        )
        advanceUntilIdle()

        viewModel.toggleStartPause()
        assertEquals(true, viewModel.uiState.value.isRunning)
        assertEquals(true, viewModel.uiState.value.isStrictLocked)

        viewModel.toggleStartPause()
        viewModel.resetTimer()
        assertEquals(true, viewModel.uiState.value.isRunning)

        // Clean up running timer job
        prefsRepo.setStrictModeEnabled(false)
        advanceUntilIdle()
        viewModel.resetTimer()
        assertFalse(viewModel.uiState.value.isRunning)
    }

    private class FakeFocusRepository : FocusRepository {
        private val sessions = MutableStateFlow<List<FocusSession>>(emptyList())
        override fun observeSessionsSince(startMillis: Long): Flow<List<FocusSession>> = sessions
        override suspend fun recordSession(durationMinutes: Int, modeLabel: String) = Unit
    }

    private class FakePrefsRepository(
        initial: UserPreferences = UserPreferences()
    ) : UserPreferencesRepository {
        private val prefs = MutableStateFlow(initial)
        override fun observePreferences(): Flow<UserPreferences> = prefs
        override fun setExamTarget(target: String) = Unit
        override fun setDailyTargetMinutes(minutes: Int) = Unit
        override fun setAppBlockerEnabled(enabled: Boolean) = Unit
        override fun setStrictModeEnabled(enabled: Boolean) {
            prefs.value = prefs.value.copy(strictModeEnabled = enabled)
        }
        override fun setFocusRemindersEnabled(enabled: Boolean) = Unit
        override fun setBlockedPackages(packages: Set<String>) = Unit
    }
}
