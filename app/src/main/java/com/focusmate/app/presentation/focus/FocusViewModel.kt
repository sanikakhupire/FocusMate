package com.focusmate.app.presentation.focus

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.focusmate.app.core.utils.DateTimeUtils
import com.focusmate.app.domain.repository.FocusRepository
import com.focusmate.app.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class FocusMode(val label: String, val defaultMinutes: Int) {
    DEEP_FOCUS("Deep Focus", 25),
    EXTENDED("Extended", 50),
    SHORT_BREAK("Break", 5)
}

data class FocusUiState(
    val selectedMode: FocusMode = FocusMode.DEEP_FOCUS,
    val totalSeconds: Int = FocusMode.DEEP_FOCUS.defaultMinutes * 60,
    val remainingSeconds: Int = FocusMode.DEEP_FOCUS.defaultMinutes * 60,
    val isRunning: Boolean = false,
    val completedSessions: Int = 0,
    val appBlockerEnabled: Boolean = false,
    val strictModeEnabled: Boolean = false,
    val blockedAppsCount: Int = 0
) {
    val isStrictLocked: Boolean
        get() = isRunning && strictModeEnabled && selectedMode != FocusMode.SHORT_BREAK
    val progress: Float
        get() = if (totalSeconds > 0) {
            remainingSeconds.toFloat() / totalSeconds.toFloat()
        } else {
            0f
        }

    val formattedTime: String
        get() {
            val minutes = remainingSeconds / 60
            val seconds = remainingSeconds % 60
            return "%02d:%02d".format(minutes, seconds)
        }
}

class FocusViewModel(
    private val focusRepository: FocusRepository,
    userPreferencesRepository: UserPreferencesRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(FocusUiState())
    val uiState: StateFlow<FocusUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null

    init {
        focusRepository.observeSessionsSince(DateTimeUtils.startOfTodayMillis())
            .onEach { sessions ->
                _uiState.update { it.copy(completedSessions = sessions.size) }
            }
            .launchIn(viewModelScope)

        userPreferencesRepository.observePreferences()
            .onEach { prefs ->
                _uiState.update {
                    it.copy(
                        appBlockerEnabled = prefs.appBlockerEnabled,
                        strictModeEnabled = prefs.strictModeEnabled,
                        blockedAppsCount = prefs.blockedPackages.size
                    )
                }
            }
            .launchIn(viewModelScope)
    }

    fun selectMode(mode: FocusMode) {
        if (_uiState.value.isStrictLocked) return
        timerJob?.cancel()
        val durationSeconds = mode.defaultMinutes * 60
        _uiState.update {
            it.copy(
                selectedMode = mode,
                totalSeconds = durationSeconds,
                remainingSeconds = durationSeconds,
                isRunning = false
            )
        }
    }

    fun adjustDurationMinutes(deltaMinutes: Int) {
        if (_uiState.value.isRunning) return
        _uiState.update { state ->
            val currentMinutes = state.totalSeconds / 60
            val updatedMinutes = (currentMinutes + deltaMinutes).coerceIn(5, 180)
            val updatedSeconds = updatedMinutes * 60
            state.copy(
                totalSeconds = updatedSeconds,
                remainingSeconds = updatedSeconds
            )
        }
    }

    fun toggleStartPause() {
        if (_uiState.value.isRunning) {
            if (_uiState.value.isStrictLocked) return
            pauseTimer()
        } else {
            startTimer()
        }
    }

    fun resetTimer() {
        if (_uiState.value.isStrictLocked) return
        timerJob?.cancel()
        _uiState.update {
            it.copy(
                remainingSeconds = it.totalSeconds,
                isRunning = false
            )
        }
    }

    private fun startTimer() {
        if (_uiState.value.remainingSeconds <= 0) {
            resetTimer()
        }
        timerJob?.cancel()
        _uiState.update { it.copy(isRunning = true) }

        timerJob = viewModelScope.launch {
            while (_uiState.value.remainingSeconds > 0 && _uiState.value.isRunning) {
                delay(1000L)
                var completedMinutes = 0
                var completedFocusMode: FocusMode? = null
                _uiState.update { state ->
                    val next = (state.remainingSeconds - 1).coerceAtLeast(0)
                    if (next == 0) {
                        if (state.selectedMode != FocusMode.SHORT_BREAK) {
                            completedFocusMode = state.selectedMode
                            completedMinutes = (state.totalSeconds / 60).coerceAtLeast(1)
                        }
                        state.copy(remainingSeconds = 0, isRunning = false)
                    } else {
                        state.copy(remainingSeconds = next)
                    }
                }
                completedFocusMode?.let { mode ->
                    focusRepository.recordSession(
                        durationMinutes = completedMinutes,
                        modeLabel = mode.label
                    )
                }
            }
        }
    }

    private fun pauseTimer() {
        timerJob?.cancel()
        _uiState.update { it.copy(isRunning = false) }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }
}
