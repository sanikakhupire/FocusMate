package com.focusmate.app.presentation.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.focusmate.app.core.utils.DateTimeUtils
import com.focusmate.app.domain.repository.FocusRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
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
    val weeklyBars: List<DailyFocusBar> = emptyList()
)

class ProgressViewModel(
    focusRepository: FocusRepository
) : ViewModel() {

    private val thirtyDaysAgoMillis = DateTimeUtils.startOfDaysAgoMillis(30)

    val uiState: StateFlow<ProgressUiState> = focusRepository
        .observeSessionsSince(thirtyDaysAgoMillis)
        .map { sessions ->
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
            val activeDates = minutesByDate.keys

            ProgressUiState(
                totalMinutesThisWeek = totalWeekMinutes,
                dailyAverageMinutes = totalWeekMinutes / 7,
                currentStreakDays = calculateStreak(today, activeDates),
                weeklyBars = last7Days
            )
        }
        .stateIn(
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
