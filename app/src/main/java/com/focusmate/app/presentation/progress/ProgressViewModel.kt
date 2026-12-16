package com.focusmate.app.presentation.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.focusmate.app.core.utils.DateTimeUtils
import com.focusmate.app.domain.model.AchievementBadge
import com.focusmate.app.domain.model.FocusSession
import com.focusmate.app.domain.repository.FocusRepository
import com.focusmate.app.domain.repository.PlannerRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

data class DailyFocusBar(
    val dayLabel: String,
    val minutes: Int
)

data class ProgressUiState(
    val totalMinutesThisWeek: Int = 0,
    val dailyAverageMinutes: Int = 0,
    val currentStreakDays: Int = 0,
    val weeklyBars: List<DailyFocusBar> = emptyList(),
    val recentSessions: List<FocusSession> = emptyList(),
    val totalMockTestsCount: Int = 0,
    val averageMockScorePercent: Int? = null,
    val achievements: List<AchievementBadge> = emptyList()
)

class ProgressViewModel(
    focusRepository: FocusRepository,
    plannerRepository: PlannerRepository
) : ViewModel() {

    private val thirtyDaysAgoMillis = DateTimeUtils.startOfDaysAgoMillis(30)

    val uiState: StateFlow<ProgressUiState> = combine(
        focusRepository.observeSessionsSince(thirtyDaysAgoMillis),
        plannerRepository.observeGoals(),
        plannerRepository.observeMockTests()
    ) { sessions, goals, mockTests ->
        val today = LocalDate.now()
        val minutesByDate = sessions
            .groupBy { DateTimeUtils.toLocalDate(it.completedAtMillis) }
            .mapValues { (_, list) -> list.sumOf { it.durationMinutes } }

        val last7Days = (6L downTo 0L).map { offset ->
            val date = today.minusDays(offset)
            DailyFocusBar(
                dayLabel = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                minutes = minutesByDate[date] ?: 0
            )
        }

        val totalWeekMinutes = last7Days.sumOf { it.minutes }
        val streak = calculateStreak(today, minutesByDate.keys)
        val completedGoals = goals.count { it.isCompleted }

        val achievements = listOf(
            AchievementBadge(
                id = "first_focus",
                title = "First Focus",
                description = "Complete your first focus session",
                isUnlocked = sessions.isNotEmpty()
            ),
            AchievementBadge(
                id = "deep_worker",
                title = "Deep Worker",
                description = "Focus for 120+ minutes in a week",
                isUnlocked = totalWeekMinutes >= 120
            ),
            AchievementBadge(
                id = "streak_3",
                title = "Consistency Builder",
                description = "Maintain a 3-day focus streak",
                isUnlocked = streak >= 3
            ),
            AchievementBadge(
                id = "goal_crusher",
                title = "Goal Crusher",
                description = "Complete 5 study goals",
                isUnlocked = completedGoals >= 5
            ),
            AchievementBadge(
                id = "test_ready",
                title = "Test Ready",
                description = "Log a mock test result",
                isUnlocked = mockTests.isNotEmpty()
            )
        )

        val averageMockPercent = if (mockTests.isNotEmpty()) {
            mockTests.map { it.percentage }.average().toInt()
        } else {
            null
        }

        ProgressUiState(
            totalMinutesThisWeek = totalWeekMinutes,
            dailyAverageMinutes = totalWeekMinutes / 7,
            currentStreakDays = streak,
            weeklyBars = last7Days,
            recentSessions = sessions.take(5),
            totalMockTestsCount = mockTests.size,
            averageMockScorePercent = averageMockPercent,
            achievements = achievements
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = ProgressUiState()
    )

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
