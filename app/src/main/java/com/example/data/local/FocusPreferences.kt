package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.focusDataStore: DataStore<Preferences> by preferencesDataStore(name = "focuslite_prefs")

enum class ThemeMode {
    LIGHT, DARK, SYSTEM;

    companion object {
        fun fromString(value: String?): ThemeMode =
            entries.firstOrNull { it.name == value } ?: LIGHT
    }
}

data class AppPreferences(
    val strictModeEnabled: Boolean = false,
    val sleepModeEnabled: Boolean = false,
    val defaultBedtimeMinutes: Int = 45,   // 12:45 AM
    val defaultWakeMinutes: Int = 480,     // 8:00 AM
    val sleepBufferMinutes: Int = 30,
    val sleepReminderEnabled: Boolean = true,
    val dailyGoalMinutes: Int = 60,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val linkBannerDismissed: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val userFocusGoal: String = "focus",
    val dailyScrollHoursEstimate: Float = 3.5f,
    val onboardingAgeRange: String = "18–22",
    val appLanguageCode: String = "en",
    val bonusUsedDateIso: String = "",
    val bonusUsedPlatforms: Set<String> = emptySet()
)

class FocusPreferences(private val context: Context) {

    private object Keys {
        val STRICT_MODE = booleanPreferencesKey("strict_mode_enabled")
        val SLEEP_MODE = booleanPreferencesKey("sleep_mode_enabled")
        val BEDTIME_MINS = intPreferencesKey("default_bedtime_minutes")
        val WAKE_MINS = intPreferencesKey("default_wake_minutes")
        val BUFFER_MINS = intPreferencesKey("sleep_buffer_minutes")
        val SLEEP_REMINDER = booleanPreferencesKey("sleep_reminder_enabled")
        val DAILY_GOAL_MINS = intPreferencesKey("daily_goal_minutes")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LINK_BANNER_DISMISSED = booleanPreferencesKey("link_banner_dismissed")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val USER_FOCUS_GOAL = stringPreferencesKey("user_focus_goal")
        val DAILY_SCROLL_HOURS = floatPreferencesKey("daily_scroll_hours_estimate")
        val ONBOARDING_AGE_RANGE = stringPreferencesKey("onboarding_age_range")
        val APP_LANGUAGE_CODE = stringPreferencesKey("app_language_code")
        val BONUS_USED_DATE = stringPreferencesKey("bonus_used_date_iso")
        val BONUS_USED_PLATFORMS = stringSetPreferencesKey("bonus_used_platforms")
    }

    val preferencesFlow: Flow<AppPreferences> = context.focusDataStore.data.map { prefs ->
        AppPreferences(
            strictModeEnabled = prefs[Keys.STRICT_MODE] ?: false,
            sleepModeEnabled = prefs[Keys.SLEEP_MODE] ?: false,
            defaultBedtimeMinutes = prefs[Keys.BEDTIME_MINS] ?: 45,
            defaultWakeMinutes = prefs[Keys.WAKE_MINS] ?: 480,
            sleepBufferMinutes = prefs[Keys.BUFFER_MINS] ?: 30,
            sleepReminderEnabled = prefs[Keys.SLEEP_REMINDER] ?: true,
            dailyGoalMinutes = prefs[Keys.DAILY_GOAL_MINS] ?: 60,
            themeMode = ThemeMode.fromString(prefs[Keys.THEME_MODE]),
            linkBannerDismissed = prefs[Keys.LINK_BANNER_DISMISSED] ?: false,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            userFocusGoal = prefs[Keys.USER_FOCUS_GOAL] ?: "focus",
            dailyScrollHoursEstimate = prefs[Keys.DAILY_SCROLL_HOURS] ?: 3.5f,
            onboardingAgeRange = prefs[Keys.ONBOARDING_AGE_RANGE] ?: "18–22",
            appLanguageCode = prefs[Keys.APP_LANGUAGE_CODE] ?: "en",
            bonusUsedDateIso = prefs[Keys.BONUS_USED_DATE] ?: "",
            bonusUsedPlatforms = prefs[Keys.BONUS_USED_PLATFORMS] ?: emptySet()
        )
    }

    suspend fun setStrictMode(enabled: Boolean) {
        context.focusDataStore.edit { it[Keys.STRICT_MODE] = enabled }
    }

    suspend fun setSleepMode(enabled: Boolean) {
        context.focusDataStore.edit { it[Keys.SLEEP_MODE] = enabled }
    }

    suspend fun setSleepTimes(bedtimeMinutes: Int, wakeMinutes: Int) {
        context.focusDataStore.edit {
            it[Keys.BEDTIME_MINS] = ((bedtimeMinutes % 1440) + 1440) % 1440
            it[Keys.WAKE_MINS] = ((wakeMinutes % 1440) + 1440) % 1440
        }
    }

    suspend fun setSleepBufferMinutes(minutes: Int) {
        context.focusDataStore.edit { it[Keys.BUFFER_MINS] = minutes.coerceIn(0, 120) }
    }

    suspend fun setSleepReminderEnabled(enabled: Boolean) {
        context.focusDataStore.edit { it[Keys.SLEEP_REMINDER] = enabled }
    }

    suspend fun setDailyGoalMinutes(minutes: Int) {
        context.focusDataStore.edit { it[Keys.DAILY_GOAL_MINS] = minutes.coerceIn(10, 300) }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.focusDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLinkBannerDismissed(dismissed: Boolean) {
        context.focusDataStore.edit { it[Keys.LINK_BANNER_DISMISSED] = dismissed }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.focusDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun saveOnboardingPreferences(
        dailyGoalMinutes: Int,
        sleepModeEnabled: Boolean,
        bedtimeMinutes: Int,
        wakeMinutes: Int,
        strictModeEnabled: Boolean,
        userFocusGoal: String,
        dailyScrollHoursEstimate: Float,
        onboardingAgeRange: String
    ) {
        context.focusDataStore.edit {
            it[Keys.DAILY_GOAL_MINS] = dailyGoalMinutes.coerceIn(10, 300)
            it[Keys.SLEEP_MODE] = sleepModeEnabled
            it[Keys.BEDTIME_MINS] = ((bedtimeMinutes % 1440) + 1440) % 1440
            it[Keys.WAKE_MINS] = ((wakeMinutes % 1440) + 1440) % 1440
            it[Keys.STRICT_MODE] = strictModeEnabled
            it[Keys.USER_FOCUS_GOAL] = userFocusGoal
            it[Keys.DAILY_SCROLL_HOURS] = dailyScrollHoursEstimate.coerceIn(0.5f, 10f)
            it[Keys.ONBOARDING_AGE_RANGE] = onboardingAgeRange
            it[Keys.ONBOARDING_COMPLETED] = true
        }
    }

    suspend fun setAppLanguageCode(code: String) {
        context.focusDataStore.edit { it[Keys.APP_LANGUAGE_CODE] = code }
    }

    suspend fun markDailyBonusUsed(platformId: String, dateIso: String) {
        context.focusDataStore.edit { prefs ->
            val currentDate = prefs[Keys.BONUS_USED_DATE] ?: ""
            val updatedSet = if (currentDate == dateIso) {
                (prefs[Keys.BONUS_USED_PLATFORMS] ?: emptySet()) + platformId
            } else {
                setOf(platformId)
            }
            prefs[Keys.BONUS_USED_DATE] = dateIso
            prefs[Keys.BONUS_USED_PLATFORMS] = updatedSet
        }
    }
}
