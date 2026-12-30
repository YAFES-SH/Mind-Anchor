package com.example.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Immutable
data class AppPreferences(
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
    val biometricEnabled: Boolean = false,
    val biometricType: String = "",
    val seeded: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val userName: String = "",
    val userRole: String = "Student",
    val avatarPath: String = "",
    val themeMode: String = "system",
    val showQuickGuide: Boolean = true,
    val launchCount: Int = 0
)

class Prefs(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(load())
    val state: StateFlow<AppPreferences> = _state.asStateFlow()

    private fun load(): AppPreferences {
        return AppPreferences(
            reminderEnabled = prefs.getBoolean(KEY_REMINDER_ENABLED, false),
            reminderHour = prefs.getInt(KEY_REMINDER_HOUR, 20),
            reminderMinute = prefs.getInt(KEY_REMINDER_MINUTE, 0),
            biometricEnabled = prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false),
            biometricType = prefs.getString(KEY_BIOMETRIC_TYPE, "").orEmpty(),
            seeded = prefs.getBoolean(KEY_SEEDED, false),
            onboardingCompleted = prefs.getBoolean(KEY_ONBOARDING_DONE, false),
            userName = prefs.getString(KEY_USER_NAME, "").orEmpty(),
            userRole = prefs.getString(KEY_USER_ROLE, "Student").orEmpty().ifBlank { "Student" },
            avatarPath = prefs.getString(KEY_AVATAR_PATH, "").orEmpty(),
            themeMode = prefs.getString(KEY_THEME_MODE, "system").orEmpty().ifBlank { "system" },
            showQuickGuide = prefs.getBoolean(KEY_SHOW_QUICK_GUIDE, true),
            launchCount = prefs.getInt(KEY_LAUNCH_COUNT, 0)
        )
    }

    fun incrementLaunchCount(): Int {
        val next = _state.value.launchCount + 1
        prefs.edit { putInt(KEY_LAUNCH_COUNT, next) }
        _state.value = _state.value.copy(launchCount = next)
        return next
    }

    fun setBiometricEnabled(enabled: Boolean) {
        if (_state.value.biometricEnabled == enabled) return
        prefs.edit { putBoolean(KEY_BIOMETRIC_ENABLED, enabled) }
        _state.value = _state.value.copy(biometricEnabled = enabled)
    }

    fun setBiometricConfig(enabled: Boolean, type: String) {
        if (_state.value.biometricEnabled == enabled && _state.value.biometricType == type) return
        prefs.edit {
            putBoolean(KEY_BIOMETRIC_ENABLED, enabled)
            putString(KEY_BIOMETRIC_TYPE, type)
        }
        _state.value = _state.value.copy(biometricEnabled = enabled, biometricType = type)
    }

    fun markSeeded() {
        if (_state.value.seeded) return
        prefs.edit { putBoolean(KEY_SEEDED, true) }
        _state.value = _state.value.copy(seeded = true)
    }

    fun saveProfile(name: String, role: String, avatarPath: String? = null) {
        val cleanName = name.trim()
        val cleanRole = role.trim().ifBlank { "Student" }
        prefs.edit {
            putString(KEY_USER_NAME, cleanName)
            putString(KEY_USER_ROLE, cleanRole)
            if (avatarPath != null) {
                putString(KEY_AVATAR_PATH, avatarPath)
            }
        }
        _state.value = _state.value.copy(
            userName = cleanName,
            userRole = cleanRole,
            avatarPath = avatarPath ?: _state.value.avatarPath
        )
    }

    fun completeOnboarding(name: String, role: String, avatarPath: String?) {
        val cleanName = name.trim()
        val cleanRole = role.trim().ifBlank { "Student" }
        prefs.edit {
            putBoolean(KEY_ONBOARDING_DONE, true)
            putString(KEY_USER_NAME, cleanName)
            putString(KEY_USER_ROLE, cleanRole)
            if (avatarPath != null) {
                putString(KEY_AVATAR_PATH, avatarPath)
            }
        }
        _state.value = _state.value.copy(
            onboardingCompleted = true,
            userName = cleanName,
            userRole = cleanRole,
            avatarPath = avatarPath ?: _state.value.avatarPath
        )
    }

    fun setThemeMode(modeKey: String) {
        if (_state.value.themeMode == modeKey) return
        prefs.edit { putString(KEY_THEME_MODE, modeKey) }
        _state.value = _state.value.copy(themeMode = modeKey)
    }

    fun setShowQuickGuide(show: Boolean) {
        if (_state.value.showQuickGuide == show) return
        prefs.edit { putBoolean(KEY_SHOW_QUICK_GUIDE, show) }
        _state.value = _state.value.copy(showQuickGuide = show)
    }

    companion object {
        private const val PREFS_NAME = "mind_anchor_prefs"
        private const val KEY_REMINDER_ENABLED = "reminder_enabled"
        private const val KEY_REMINDER_HOUR = "reminder_hour"
        private const val KEY_REMINDER_MINUTE = "reminder_minute"
        private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"
        private const val KEY_BIOMETRIC_TYPE = "biometric_type"
        private const val KEY_SEEDED = "sample_seeded"
        private const val KEY_ONBOARDING_DONE = "onboarding_done"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_USER_ROLE = "user_role"
        private const val KEY_AVATAR_PATH = "avatar_path"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_SHOW_QUICK_GUIDE = "show_quick_guide"
        private const val KEY_LAUNCH_COUNT = "launch_count"
    }
}
