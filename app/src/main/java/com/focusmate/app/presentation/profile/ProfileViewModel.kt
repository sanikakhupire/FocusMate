package com.focusmate.app.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.focusmate.app.domain.model.AuthUser
import com.focusmate.app.domain.repository.AuthRepository
import com.focusmate.app.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthFormState(
    val isSignUpMode: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

data class ProfileUiState(
    val currentUser: AuthUser? = null,
    val authForm: AuthFormState = AuthFormState(),
    val selectedExamTarget: String = "GATE CS 2027",
    val availableTargets: List<String> = listOf(
        "GATE CS 2027",
        "TCS NQT 2027",
        "JEE 2028",
        "Other"
    ),
    val dailyTargetMinutes: Int = 180,
    val availableDailyTargets: List<Int> = listOf(60, 120, 180, 240, 300),
    val appBlockerEnabled: Boolean = false,
    val strictModeEnabled: Boolean = false,
    val focusRemindersEnabled: Boolean = true,
    val blockedPackages: Set<String> = emptySet()
)

class ProfileViewModel(
    private val preferencesRepository: UserPreferencesRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val authFormState = MutableStateFlow(AuthFormState())

    val uiState: StateFlow<ProfileUiState> = combine(
        authRepository.observeAuthState(),
        authFormState,
        preferencesRepository.observePreferences()
    ) { user, form, prefs ->
        ProfileUiState(
            currentUser = user,
            authForm = form,
            selectedExamTarget = prefs.examTarget,
            dailyTargetMinutes = prefs.dailyTargetMinutes,
            appBlockerEnabled = prefs.appBlockerEnabled,
            strictModeEnabled = prefs.strictModeEnabled,
            focusRemindersEnabled = prefs.focusRemindersEnabled,
            blockedPackages = prefs.blockedPackages
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = ProfileUiState()
    )

    fun toggleAuthMode() {
        authFormState.update {
            it.copy(isSignUpMode = !it.isSignUpMode, errorMessage = null)
        }
    }

    fun signIn(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            authFormState.update { it.copy(errorMessage = "Email and password are required") }
            return
        }
        viewModelScope.launch {
            authFormState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = authRepository.signIn(email, password)
            authFormState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = result.exceptionOrNull()?.localizedMessage
                )
            }
        }
    }

    fun signUp(displayName: String, email: String, password: String) {
        if (email.isBlank() || password.length < 6) {
            authFormState.update {
                it.copy(errorMessage = "Enter a valid email and a password of at least 6 characters")
            }
            return
        }
        viewModelScope.launch {
            authFormState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = authRepository.signUp(
                displayName = displayName,
                email = email,
                password = password,
                examTarget = uiState.value.selectedExamTarget
            )
            authFormState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = result.exceptionOrNull()?.localizedMessage
                )
            }
        }
    }

    fun signOut() {
        authRepository.signOut()
    }

    fun selectExamTarget(target: String) {
        preferencesRepository.setExamTarget(target)
    }

    fun selectDailyTargetMinutes(minutes: Int) {
        preferencesRepository.setDailyTargetMinutes(minutes)
    }

    fun toggleAppBlocker(enabled: Boolean) {
        preferencesRepository.setAppBlockerEnabled(enabled)
    }

    fun toggleStrictMode(enabled: Boolean) {
        preferencesRepository.setStrictModeEnabled(enabled)
    }

    fun toggleFocusReminders(enabled: Boolean) {
        preferencesRepository.setFocusRemindersEnabled(enabled)
    }

    fun toggleBlockedPackage(packageName: String) {
        val current = uiState.value.blockedPackages
        val updated = if (packageName in current) {
            current - packageName
        } else {
            current + packageName
        }
        preferencesRepository.setBlockedPackages(updated)
    }
}
