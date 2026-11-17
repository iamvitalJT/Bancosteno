package com.iamvitaljt.bancosteno.data.local.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class UserPreferencesState(
    val isReady: Boolean = false,
    val language: String = "system",
    val firstTimeDismissed: Boolean = false,
    val showWelcome: Boolean = true,
    val theme: String = "system",
    val lastFileUri: String? = null,
    val tabOrder: String = AppPreferences.DEFAULT_TAB_ORDER,
    val hiddenTabs: String = "",
    val chartInterval: String = "all",
    val autoSaveEnabled: Boolean = false,
    val autoSaveMode: String = AppPreferences.AUTO_SAVE_MODE_ON_TRANSACTION,
    val allowEditReconciled: Boolean = false,
    val filterShowCleared: Boolean = true,
    val filterShowReconciled: Boolean = true,
    val filterShowToday: Boolean = true,
    val filterGroupByMode: String = "type",
    val filterIncludeReminders: Boolean = false,
    val notificationsEnabled: Boolean = false,
    val notifyDayBefore: Boolean = false,
    val notificationFrequency: Int = 1,
    val hiddenFeaturesUnlocked: Boolean = false,
    val transactionImagesEnabled: Boolean = false,
    val appPrimaryColor: Long = AppPreferences.DEFAULT_APP_PRIMARY_COLOR,
    val colorblindMode: Boolean = false,
    val budgetMetadata: String = ""
)

private val Context.dataStore by preferencesDataStore(name = "homebank_prefs")

class AppPreferences(private val context: Context) {

    companion object {
        val KEY_LANGUAGE = stringPreferencesKey("app_language")
        val KEY_FIRST_TIME_DISMISSED = booleanPreferencesKey("first_time_dismissed")
        val KEY_SHOW_WELCOME = booleanPreferencesKey("show_welcome")
        val KEY_THEME = stringPreferencesKey("app_theme")
        val KEY_LAST_FILE_URI = stringPreferencesKey("last_file_uri")
        val KEY_TAB_ORDER = stringPreferencesKey("tab_order")
        val KEY_HIDDEN_TABS = stringPreferencesKey("hidden_tabs")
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

        val KEY_HIDDEN_FEATURES_UNLOCKED = booleanPreferencesKey("hidden_features_unlocked")
        val KEY_TRANSACTION_IMAGES_ENABLED = booleanPreferencesKey("transaction_images_enabled")
        val KEY_APP_PRIMARY_COLOR = longPreferencesKey("app_primary_color")
        val KEY_COLORBLIND_MODE = booleanPreferencesKey("colorblind_mode")
        val KEY_BUDGET_METADATA = stringPreferencesKey("budget_metadata")

        const val DEFAULT_APP_PRIMARY_COLOR = 0xFF0092A8L
        const val DEFAULT_TAB_ORDER = "accounts,budgets,total_chart,report,report_advanced,scheduled,reminders"
        const val AUTO_SAVE_MODE_ON_TRANSACTION = "on_transaction"
        const val AUTO_SAVE_MODE_EVERY_1_MIN = "every_1_min"
        const val AUTO_SAVE_MODE_EVERY_5_MIN = "every_5_min"
    }

    val userPreferencesState: Flow<UserPreferencesState> = context.dataStore.data.map { prefs ->
        UserPreferencesState(
            isReady = true,
            language = prefs[KEY_LANGUAGE] ?: "system",
            firstTimeDismissed = prefs[KEY_FIRST_TIME_DISMISSED] ?: false,
            showWelcome = prefs[KEY_SHOW_WELCOME] ?: true,
            theme = prefs[KEY_THEME] ?: "system",
            lastFileUri = prefs[KEY_LAST_FILE_URI],
            tabOrder = run {
                var raw = prefs[KEY_TAB_ORDER] ?: DEFAULT_TAB_ORDER
                raw = raw.split(",").filter { it.isNotBlank() && it != "future" }.joinToString(",")
                if (!raw.split(",").contains("budgets")) {
                    if (raw.contains("accounts")) raw.replace("accounts", "accounts,budgets") else "$raw,budgets"
                } else raw
            },
            hiddenTabs = prefs[KEY_HIDDEN_TABS] ?: "",
            chartInterval = prefs[KEY_CHART_INTERVAL] ?: "all",
            autoSaveEnabled = prefs[KEY_AUTO_SAVE_ENABLED] ?: false,
            autoSaveMode = prefs[KEY_AUTO_SAVE_MODE] ?: AUTO_SAVE_MODE_ON_TRANSACTION,
            allowEditReconciled = prefs[KEY_ALLOW_EDIT_RECONCILED] ?: false,
            filterShowCleared = prefs[KEY_FILTER_SHOW_CLEARED] ?: true,
            filterShowReconciled = prefs[KEY_FILTER_SHOW_RECONCILED] ?: true,
            filterShowToday = prefs[KEY_FILTER_SHOW_TODAY] ?: true,
            filterGroupByMode = prefs[KEY_FILTER_GROUP_BY_MODE] ?: "type",
            filterIncludeReminders = prefs[KEY_FILTER_INCLUDE_REMINDERS] ?: false,
            notificationsEnabled = prefs[KEY_NOTIFICATIONS_ENABLED] ?: false,
            notifyDayBefore = prefs[KEY_NOTIFY_DAY_BEFORE] ?: false,
            notificationFrequency = prefs[KEY_NOTIFICATION_FREQUENCY] ?: 1,
            hiddenFeaturesUnlocked = prefs[KEY_HIDDEN_FEATURES_UNLOCKED] ?: false,
            transactionImagesEnabled = prefs[KEY_TRANSACTION_IMAGES_ENABLED] ?: false,
            appPrimaryColor = prefs[KEY_APP_PRIMARY_COLOR] ?: DEFAULT_APP_PRIMARY_COLOR,
            colorblindMode = prefs[KEY_COLORBLIND_MODE] ?: false,
            budgetMetadata = prefs[KEY_BUDGET_METADATA] ?: ""
        )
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

    val hiddenTabs: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_HIDDEN_TABS] ?: ""
    }

    suspend fun setHiddenTabs(hidden: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_HIDDEN_TABS] = hidden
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

    suspend fun setHiddenFeaturesUnlocked(unlocked: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_HIDDEN_FEATURES_UNLOCKED] = unlocked
        }
    }

    suspend fun setTransactionImagesEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_TRANSACTION_IMAGES_ENABLED] = enabled
        }
    }

    val appPrimaryColor: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[KEY_APP_PRIMARY_COLOR] ?: DEFAULT_APP_PRIMARY_COLOR
    }

    suspend fun setAppPrimaryColor(colorLong: Long) {
        context.dataStore.edit { prefs ->
            prefs[KEY_APP_PRIMARY_COLOR] = colorLong
        }
    }

    val colorblindMode: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_COLORBLIND_MODE] ?: false
    }

    suspend fun setColorblindMode(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_COLORBLIND_MODE] = enabled
        }
    }

    val budgetMetadata: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_BUDGET_METADATA] ?: ""
    }

    suspend fun updateBudgetVisual(categoryKey: Int, iconName: String?, colorLong: Long?) {
        context.dataStore.edit { prefs ->
            val currentRaw = prefs[KEY_BUDGET_METADATA] ?: ""
            val map = currentRaw.split("|").filter { it.isNotBlank() }.associate { item ->
                val parts = item.split(";")
                val k = parts.getOrNull(0)?.toIntOrNull() ?: 0
                val icon = parts.getOrNull(1)?.ifEmpty { null }
                val col = parts.getOrNull(2)?.toLongOrNull()?.let { it and 0xFFFFFFFFL }
                k to (icon to col)
            }.toMutableMap()
            val safeCol = colorLong?.let { it and 0xFFFFFFFFL }
            map[categoryKey] = (iconName to safeCol)
            val newRaw = map.entries.joinToString("|") { (k, v) ->
                "$k;${v.first ?: ""};${v.second ?: ""}"
            }
            prefs[KEY_BUDGET_METADATA] = newRaw
        }
    }
}
