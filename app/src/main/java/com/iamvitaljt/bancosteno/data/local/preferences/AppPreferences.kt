package com.iamvitaljt.bancosteno.data.local.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "homebank_prefs")

class AppPreferences(private val context: Context) {

    companion object {
        val KEY_LANGUAGE = stringPreferencesKey("app_language")
        val KEY_FIRST_TIME_DISMISSED = booleanPreferencesKey("first_time_dismissed")
        val KEY_SHOW_WELCOME = booleanPreferencesKey("show_welcome")
        val KEY_THEME = stringPreferencesKey("app_theme")
        val KEY_LAST_FILE_URI = stringPreferencesKey("last_file_uri")
        val KEY_TAB_ORDER = stringPreferencesKey("tab_order")
        val KEY_CHART_INTERVAL = stringPreferencesKey("chart_interval")
        val KEY_AUTO_SAVE_ENABLED = booleanPreferencesKey("auto_save_enabled")
        val KEY_AUTO_SAVE_MODE = stringPreferencesKey("auto_save_mode")
        val KEY_ALLOW_EDIT_RECONCILED = booleanPreferencesKey("allow_edit_reconciled")

        val KEY_FILTER_SHOW_CLEARED = booleanPreferencesKey("filter_show_cleared")
        val KEY_FILTER_SHOW_RECONCILED = booleanPreferencesKey("filter_show_reconciled")
        val KEY_FILTER_SHOW_TODAY = booleanPreferencesKey("filter_show_today")
        val KEY_FILTER_GROUP_BY_MODE = stringPreferencesKey("filter_group_by_mode")
        val KEY_FILTER_INCLUDE_REMINDERS = booleanPreferencesKey("filter_include_reminders")

        val KEY_NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val KEY_NOTIFY_DAY_BEFORE = booleanPreferencesKey("notify_day_before")
        val KEY_NOTIFICATION_FREQUENCY = intPreferencesKey("notification_frequency")

        const val DEFAULT_TAB_ORDER = "accounts,total_chart,report,report_advanced,scheduled,future,reminders"
        const val AUTO_SAVE_MODE_ON_TRANSACTION = "on_transaction"
        const val AUTO_SAVE_MODE_EVERY_1_MIN = "every_1_min"
        const val AUTO_SAVE_MODE_EVERY_5_MIN = "every_5_min"
    }

    val language: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_LANGUAGE] ?: "system"
    }

    val firstTimeDismissed: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_FIRST_TIME_DISMISSED] ?: false
    }

    val showWelcome: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_SHOW_WELCOME] ?: true
    }

    val theme: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_THEME] ?: "system"
    }

    val lastFileUri: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[KEY_LAST_FILE_URI]
    }

    val tabOrder: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_TAB_ORDER] ?: DEFAULT_TAB_ORDER
    }

    val chartInterval: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_CHART_INTERVAL] ?: "all"
    }

    val autoSaveEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_AUTO_SAVE_ENABLED] ?: false
    }

    val autoSaveMode: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_AUTO_SAVE_MODE] ?: AUTO_SAVE_MODE_ON_TRANSACTION
    }

    val allowEditReconciled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_ALLOW_EDIT_RECONCILED] ?: false
    }

    val filterShowCleared: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_FILTER_SHOW_CLEARED] ?: true
    }

    val filterShowReconciled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_FILTER_SHOW_RECONCILED] ?: true
    }

    val filterShowToday: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_FILTER_SHOW_TODAY] ?: true
    }

    val filterGroupByMode: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_FILTER_GROUP_BY_MODE] ?: "type"
    }

    val filterIncludeReminders: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_FILTER_INCLUDE_REMINDERS] ?: false
    }

    val notificationsEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_NOTIFICATIONS_ENABLED] ?: false
    }

    val notifyDayBefore: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_NOTIFY_DAY_BEFORE] ?: false
    }

    val notificationFrequency: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[KEY_NOTIFICATION_FREQUENCY] ?: 1
    }

    suspend fun setLanguage(lang: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LANGUAGE] = lang
        }
    }

    suspend fun setFirstTimeDismissed(dismissed: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_FIRST_TIME_DISMISSED] = dismissed
        }
    }

    suspend fun setShowWelcome(show: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SHOW_WELCOME] = show
        }
    }

    suspend fun setTheme(theme: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_THEME] = theme
        }
    }

    suspend fun setLastFileUri(uri: String?) {
        context.dataStore.edit { prefs ->
            if (uri == null) {
                prefs.remove(KEY_LAST_FILE_URI)
            } else {
                prefs[KEY_LAST_FILE_URI] = uri
            }
        }
    }

    suspend fun setTabOrder(order: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_TAB_ORDER] = order
        }
    }

    suspend fun setChartInterval(interval: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_CHART_INTERVAL] = interval
        }
    }

    suspend fun setAutoSaveEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_AUTO_SAVE_ENABLED] = enabled
        }
    }

    suspend fun setAutoSaveMode(mode: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_AUTO_SAVE_MODE] = mode
        }
    }

    suspend fun setAllowEditReconciled(allow: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ALLOW_EDIT_RECONCILED] = allow
        }
    }

    suspend fun setFilterShowCleared(show: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_FILTER_SHOW_CLEARED] = show
        }
    }

    suspend fun setFilterShowReconciled(show: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_FILTER_SHOW_RECONCILED] = show
        }
    }

    suspend fun setFilterShowToday(show: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_FILTER_SHOW_TODAY] = show
        }
    }

    suspend fun setFilterGroupByMode(mode: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_FILTER_GROUP_BY_MODE] = mode
        }
    }

    suspend fun setFilterIncludeReminders(include: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_FILTER_INCLUDE_REMINDERS] = include
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_NOTIFICATIONS_ENABLED] = enabled
        }
    }

    suspend fun setNotifyDayBefore(notify: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_NOTIFY_DAY_BEFORE] = notify
        }
    }

    suspend fun setNotificationFrequency(frequency: Int) {
        context.dataStore.edit { prefs ->
            prefs[KEY_NOTIFICATION_FREQUENCY] = frequency
        }
    }
}
