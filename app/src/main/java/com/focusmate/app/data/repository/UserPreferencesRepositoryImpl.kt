package com.focusmate.app.data.repository

import android.content.Context
import com.focusmate.app.domain.model.UserPreferences
import com.focusmate.app.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class UserPreferencesRepositoryImpl(context: Context) : UserPreferencesRepository {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(readPreferences())

    override fun observePreferences(): Flow<UserPreferences> = _state.asStateFlow()

    override fun setExamTarget(target: String) {
        prefs.edit().putString(KEY_EXAM_TARGET, target).apply()
        _state.value = readPreferences()
    }

    override fun setDailyTargetMinutes(minutes: Int) {
        prefs.edit().putInt(KEY_DAILY_TARGET_MINUTES, minutes.coerceAtLeast(30)).apply()
        _state.value = readPreferences()
    }

    override fun setAppBlockerEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_APP_BLOCKER, enabled).apply()
        _state.value = readPreferences()
    }

    override fun setStrictModeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_STRICT_MODE, enabled).apply()
        _state.value = readPreferences()
    }

    override fun setFocusRemindersEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_FOCUS_REMINDERS, enabled).apply()
        _state.value = readPreferences()
    }

    override fun setBlockedPackages(packages: Set<String>) {
        prefs.edit().putStringSet(KEY_BLOCKED_PACKAGES, packages).apply()
        _state.value = readPreferences()
    }

    private fun readPreferences(): UserPreferences {
        return UserPreferences(
            examTarget = prefs.getString(KEY_EXAM_TARGET, "GATE CS 2027") ?: "GATE CS 2027",
            dailyTargetMinutes = prefs.getInt(KEY_DAILY_TARGET_MINUTES, 180),
            appBlockerEnabled = prefs.getBoolean(KEY_APP_BLOCKER, false),
            strictModeEnabled = prefs.getBoolean(KEY_STRICT_MODE, false),
            focusRemindersEnabled = prefs.getBoolean(KEY_FOCUS_REMINDERS, true),
            blockedPackages = prefs.getStringSet(KEY_BLOCKED_PACKAGES, emptySet()).orEmpty().toSet()
        )
    }

    private companion object {
        const val PREFS_NAME = "focusmate_prefs"
        const val KEY_EXAM_TARGET = "exam_target"
        const val KEY_DAILY_TARGET_MINUTES = "daily_target_minutes"
        const val KEY_APP_BLOCKER = "app_blocker_enabled"
        const val KEY_STRICT_MODE = "strict_mode_enabled"
        const val KEY_FOCUS_REMINDERS = "focus_reminders_enabled"
        const val KEY_BLOCKED_PACKAGES = "blocked_packages"
    }
}
