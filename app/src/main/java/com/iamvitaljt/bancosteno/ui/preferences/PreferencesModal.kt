package com.iamvitaljt.bancosteno.ui.preferences

import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.iamvitaljt.bancosteno.R
import com.iamvitaljt.bancosteno.data.local.preferences.AppPreferences
import com.iamvitaljt.bancosteno.domain.util.LocaleHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreferencesModal(
    currentLanguage: String,
    currentTheme: String,
    showWelcome: Boolean,
    tabOrder: String,
    autoSaveEnabled: Boolean,
    autoSaveMode: String,
    allowEditReconciled: Boolean = false,
    notificationsEnabled: Boolean = false,
    notifyDayBefore: Boolean = false,
    notificationFrequency: Int = 1,
    onLanguageChange: (String) -> Unit,
    onThemeChange: (String) -> Unit,
    onShowWelcomeChange: (Boolean) -> Unit,
    onTabOrderChange: (String) -> Unit,
    onAutoSaveEnabledChange: (Boolean) -> Unit,
    onAutoSaveModeChange: (String) -> Unit,
    onAllowEditReconciledChange: (Boolean) -> Unit = {},
    onNotificationsEnabledChange: (Boolean) -> Unit = {},
    onNotifyDayBeforeChange: (Boolean) -> Unit = {},
    onNotificationFrequencyChange: (Int) -> Unit = {},
    onDismiss: () -> Unit
) {
    var expandedLang by remember { mutableStateOf(false) }
    var expandedTheme by remember { mutableStateOf(false) }
    var expandedAutoSaveMode by remember { mutableStateOf(false) }
    var expandedFreq by remember { mutableStateOf(false) }

    val context = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            onNotificationsEnabledChange(true)
        } else {
            onNotificationsEnabledChange(false)
            Toast.makeText(context, context.getString(R.string.notification_permission_required), Toast.LENGTH_SHORT).show()
        }
    }

    fun handleNotificationToggle(enable: Boolean) {
        if (enable) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val hasPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED

                if (hasPermission) {
                    onNotificationsEnabledChange(true)
                } else {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            } else {
                onNotificationsEnabledChange(true)
            }
        } else {
            onNotificationsEnabledChange(false)
        }
    }

    val tabKeys = remember(tabOrder) {
        tabOrder.split(",").filter { it.isNotBlank() }.toMutableStateList()
    }

    val tabLabels = mapOf(
        "accounts" to stringResource(R.string.tab_accounts),
        "total_chart" to stringResource(R.string.tab_total_chart),
        "report" to stringResource(R.string.tab_report),
        "report_advanced" to stringResource(R.string.tab_report_advanced),
        "scheduled" to stringResource(R.string.tab_scheduled),
        "future" to stringResource(R.string.tab_future),
        "reminders" to stringResource(R.string.tab_reminders)
    )

    AlertDialog(
        properties = DialogProperties(dismissOnClickOutside = false, dismissOnBackPress = true),
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.preferences),
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Language Preference
                Text(
                    text = stringResource(R.string.pref_language),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                ExposedDropdownMenuBox(
                    expanded = expandedLang,
                    onExpandedChange = { expandedLang = !expandedLang }
                ) {
                    val langText = when (currentLanguage) {
                        "es" -> stringResource(R.string.lang_es)
                        "en" -> stringResource(R.string.lang_en)
                        else -> stringResource(R.string.lang_system)
                    }
                    OutlinedTextField(
                        value = langText,
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedLang) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = expandedLang,
                        onDismissRequest = { expandedLang = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.lang_system)) },
                            onClick = {
                                expandedLang = false
                                LocaleHelper.setLocale("system")
                                onLanguageChange("system")
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.lang_es)) },
                            onClick = {
                                expandedLang = false
                                LocaleHelper.setLocale("es")
                                onLanguageChange("es")
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.lang_en)) },
                            onClick = {
                                expandedLang = false
                                LocaleHelper.setLocale("en")
                                onLanguageChange("en")
                            }
                        )
                    }
                }

                HorizontalDivider()

                // Theme Preference
                Text(
                    text = stringResource(R.string.pref_theme),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                ExposedDropdownMenuBox(
                    expanded = expandedTheme,
                    onExpandedChange = { expandedTheme = !expandedTheme }
                ) {
                    val themeText = when (currentTheme) {
                        "light" -> stringResource(R.string.theme_light)
                        "dark" -> stringResource(R.string.theme_dark)
                        else -> stringResource(R.string.theme_system)
                    }
                    OutlinedTextField(
                        value = themeText,
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedTheme) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = expandedTheme,
                        onDismissRequest = { expandedTheme = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.theme_system)) },
                            onClick = {
                                expandedTheme = false
                                onThemeChange("system")
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.theme_light)) },
                            onClick = {
                                expandedTheme = false
                                onThemeChange("light")
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.theme_dark)) },
                            onClick = {
                                expandedTheme = false
                                onThemeChange("dark")
                            }
                        )
                    }
                }

                HorizontalDivider()

                // Auto-Save Preference Section
                Text(
                    text = stringResource(R.string.pref_auto_save_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = autoSaveEnabled,
                        onCheckedChange = onAutoSaveEnabledChange
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.pref_auto_save_enable),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                if (autoSaveEnabled) {
                    Text(
                        text = stringResource(R.string.pref_auto_save_frequency),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                    ExposedDropdownMenuBox(
                        expanded = expandedAutoSaveMode,
                        onExpandedChange = { expandedAutoSaveMode = !expandedAutoSaveMode },
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        val modeText = when (autoSaveMode) {
                            AppPreferences.AUTO_SAVE_MODE_EVERY_1_MIN -> stringResource(R.string.auto_save_every_1_min)
                            AppPreferences.AUTO_SAVE_MODE_EVERY_5_MIN -> stringResource(R.string.auto_save_every_5_min)
                            else -> stringResource(R.string.auto_save_on_transaction)
                        }
                        OutlinedTextField(
                            value = modeText,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedAutoSaveMode) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = expandedAutoSaveMode,
                            onDismissRequest = { expandedAutoSaveMode = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.auto_save_on_transaction)) },
                                onClick = {
                                    expandedAutoSaveMode = false
                                    onAutoSaveModeChange(AppPreferences.AUTO_SAVE_MODE_ON_TRANSACTION)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.auto_save_every_1_min)) },
                                onClick = {
                                    expandedAutoSaveMode = false
                                    onAutoSaveModeChange(AppPreferences.AUTO_SAVE_MODE_EVERY_1_MIN)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.auto_save_every_5_min)) },
                                onClick = {
                                    expandedAutoSaveMode = false
                                    onAutoSaveModeChange(AppPreferences.AUTO_SAVE_MODE_EVERY_5_MIN)
                                }
                            )
                        }
                    }
                }

                HorizontalDivider()

                // Notifications Section
                Text(
                    text = stringResource(R.string.pref_notifications_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                // Notifications Toggle Checkbox
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = notificationsEnabled,
                        onCheckedChange = { handleNotificationToggle(it) }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.pref_notifications_enable),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                if (notificationsEnabled) {
                    // Checkbox: Recordar el día anterior
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp)
                    ) {
                        Checkbox(
                            checked = notifyDayBefore,
                            onCheckedChange = onNotifyDayBeforeChange
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.pref_notify_day_before),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = stringResource(R.string.pref_notify_day_before_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Dropdown: Frecuencia de aviso
                    Text(
                        text = stringResource(R.string.pref_notification_frequency),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                    ExposedDropdownMenuBox(
                        expanded = expandedFreq,
                        onExpandedChange = { expandedFreq = !expandedFreq },
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        val freqText = when (notificationFrequency) {
                            2 -> stringResource(R.string.notification_freq_2)
                            3 -> stringResource(R.string.notification_freq_3)
                            else -> stringResource(R.string.notification_freq_1)
                        }
                        OutlinedTextField(
                            value = freqText,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedFreq) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = expandedFreq,
                            onDismissRequest = { expandedFreq = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.notification_freq_1)) },
                                onClick = {
                                    expandedFreq = false
                                    onNotificationFrequencyChange(1)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.notification_freq_2)) },
                                onClick = {
                                    expandedFreq = false
                                    onNotificationFrequencyChange(2)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.notification_freq_3)) },
                                onClick = {
                                    expandedFreq = false
                                    onNotificationFrequencyChange(3)
                                }
                            )
                        }
                    }

                    // Dynamic Info Text
                    val freqInfoText = when (notificationFrequency) {
                        2 -> stringResource(R.string.notification_info_2)
                        3 -> stringResource(R.string.notification_info_3)
                        else -> stringResource(R.string.notification_info_1)
                    }
                    Text(
                        text = freqInfoText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(start = 12.dp, top = 2.dp)
                    )
                }

                HorizontalDivider()

                // System Preferences Section
                Text(
                    text = stringResource(R.string.pref_system_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                // Welcome Dialog Toggle
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = showWelcome,
                        onCheckedChange = onShowWelcomeChange
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.pref_welcome),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                // Allow Editing/Deleting Reconciled Transactions Toggle
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = allowEditReconciled,
                        onCheckedChange = onAllowEditReconciledChange
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.pref_allow_edit_reconciled),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                HorizontalDivider()

                // Dashboard Tab Reorderer
                Text(
                    text = stringResource(R.string.pref_tab_order),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    tabKeys.forEachIndexed { index, key ->
                        val label = tabLabels[key] ?: key
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = label, style = MaterialTheme.typography.bodyMedium)
                                Row {
                                    IconButton(
                                        enabled = index > 0,
                                        onClick = {
                                            val item = tabKeys.removeAt(index)
                                            tabKeys.add(index - 1, item)
                                            onTabOrderChange(tabKeys.joinToString(","))
                                        }
                                    ) {
                                        Icon(Icons.Default.ArrowUpward, contentDescription = "Move Up")
                                    }
                                    IconButton(
                                        enabled = index < tabKeys.size - 1,
                                        onClick = {
                                            val item = tabKeys.removeAt(index)
                                            tabKeys.add(index + 1, item)
                                            onTabOrderChange(tabKeys.joinToString(","))
                                        }
                                    ) {
                                        Icon(Icons.Default.ArrowDownward, contentDescription = "Move Down")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text(text = stringResource(R.string.close))
            }
        }
    )
}
