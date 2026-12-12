package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.rentaFacilDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "rentafacil_prefs"
)

data class AppPreferences(
    val darkModeEnabled: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val notifyDaysBefore: Int = 3,
    val notifyOnDueDay: Boolean = true,
    val overdueIntervalDays: Int = 1,
    val reminderHour: Int = 9,
    val cachedOverdueCount: Int = 0,
    val cachedDueSoonCount: Int = 0,
    val cachedAlertHeadline: String = "",
    val cachedAlertBody: String = ""
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val DARK_MODE = booleanPreferencesKey("organic_dark_mode_enabled")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val NOTIFY_DAYS_BEFORE = intPreferencesKey("notify_days_before")
        val NOTIFY_ON_DUE_DAY = booleanPreferencesKey("notify_on_due_day")
        val OVERDUE_INTERVAL_DAYS = intPreferencesKey("overdue_interval_days")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val CACHED_OVERDUE_COUNT = intPreferencesKey("cached_overdue_count")
        val CACHED_DUE_SOON_COUNT = intPreferencesKey("cached_due_soon_count")
        val CACHED_ALERT_HEADLINE = stringPreferencesKey("cached_alert_headline")
        val CACHED_ALERT_BODY = stringPreferencesKey("cached_alert_body")
    }

    val preferencesFlow: Flow<AppPreferences> = context.rentaFacilDataStore.data
        .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
        .map { prefs ->
            AppPreferences(
                darkModeEnabled = prefs[Keys.DARK_MODE] ?: false,
                notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
                notifyDaysBefore = prefs[Keys.NOTIFY_DAYS_BEFORE] ?: 3,
                notifyOnDueDay = prefs[Keys.NOTIFY_ON_DUE_DAY] ?: true,
                overdueIntervalDays = prefs[Keys.OVERDUE_INTERVAL_DAYS] ?: 1,
                reminderHour = prefs[Keys.REMINDER_HOUR] ?: 9,
                cachedOverdueCount = prefs[Keys.CACHED_OVERDUE_COUNT] ?: 0,
                cachedDueSoonCount = prefs[Keys.CACHED_DUE_SOON_COUNT] ?: 0,
                cachedAlertHeadline = prefs[Keys.CACHED_ALERT_HEADLINE] ?: "",
                cachedAlertBody = prefs[Keys.CACHED_ALERT_BODY] ?: ""
            )
        }

    suspend fun getSnapshot(): AppPreferences = preferencesFlow.first()

    suspend fun setDarkMode(enabled: Boolean) {
        context.rentaFacilDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun updateNotificationSettings(
        enabled: Boolean,
        daysBefore: Int,
        onDueDay: Boolean,
        overdueIntervalDays: Int,
        reminderHour: Int
    ) {
        context.rentaFacilDataStore.edit { prefs ->
            prefs[Keys.NOTIFICATIONS_ENABLED] = enabled
            prefs[Keys.NOTIFY_DAYS_BEFORE] = daysBefore.coerceIn(1, 10)
            prefs[Keys.NOTIFY_ON_DUE_DAY] = onDueDay
            prefs[Keys.OVERDUE_INTERVAL_DAYS] = overdueIntervalDays.coerceIn(1, 7)
            prefs[Keys.REMINDER_HOUR] = reminderHour.coerceIn(6, 21)
        }
    }

    suspend fun updateCachedAlerts(
        overdueCount: Int,
        dueSoonCount: Int,
        headline: String,
        body: String
    ) {
        context.rentaFacilDataStore.edit { prefs ->
            prefs[Keys.CACHED_OVERDUE_COUNT] = overdueCount
            prefs[Keys.CACHED_DUE_SOON_COUNT] = dueSoonCount
            prefs[Keys.CACHED_ALERT_HEADLINE] = headline
            prefs[Keys.CACHED_ALERT_BODY] = body
        }
    }
}
