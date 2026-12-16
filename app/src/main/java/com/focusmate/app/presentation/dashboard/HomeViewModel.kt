package com.focusmate.app.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.focusmate.app.core.utils.DateTimeUtils
import com.focusmate.app.domain.model.StudyGoal
import com.focusmate.app.domain.repository.FocusRepository
import com.focusmate.app.domain.repository.PlannerRepository
import com.focusmate.app.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class HomeUiState(
    val examTarget: String = "GATE CS 2027",
    val focusedMinutesToday: Int = 0,
    val dailyTargetMinutes: Int = 180,
    val currentStreakDays: Int = 0,
    val completedSessionsToday: Int = 0,
    val pendingGoals: List<StudyGoal> = emptyList()
)

class HomeViewModel(
    focusRepository: FocusRepository,
    private val plannerRepository: PlannerRepository,
    userPreferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val thirtyDaysAgoMillis = DateTimeUtils.startOfDaysAgoMillis(30)

    val uiState: StateFlow<HomeUiState> = combine(
        userPreferencesRepository.observePreferences(),
        focusRepository.observeSessionsSince(thirtyDaysAgoMillis),
        plannerRepository.observeGoals()
    ) { prefs, sessions, goals ->
        val today = LocalDate.now()
        val todaySessions = sessions.filter {
            DateTimeUtils.toLocalDate(it.completedAtMillis) == today
        }
        val activeDates = sessions
            .map { DateTimeUtils.toLocalDate(it.completedAtMillis) }
            .toSet()

        HomeUiState(
            examTarget = prefs.examTarget,
            focusedMinutesToday = todaySessions.sumOf { it.durationMinutes },
            dailyTargetMinutes = prefs.dailyTargetMinutes,
            currentStreakDays = calculateStreak(today, activeDates),
            completedSessionsToday = todaySessions.size,
            pendingGoals = goals.filter { !it.isCompleted }.take(3)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HomeUiState()
    )

    fun toggleGoal(goal: StudyGoal) {
        viewModelScope.launch {
            plannerRepository.toggleGoal(goal.id, !goal.isCompleted)
        }
    }

    private fun calculateStreak(today: LocalDate, activeDates: Set<LocalDate>): Int {
        var streak = 0
        var cursor = if (today in activeDates) today else today.minusDays(1)
        while (cursor in activeDates) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }
}
