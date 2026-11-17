package com.iamvitaljt.bancosteno.ui.preferences

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import com.iamvitaljt.bancosteno.R
import com.iamvitaljt.bancosteno.data.local.images.TransactionImageManager
import com.iamvitaljt.bancosteno.data.local.preferences.AppPreferences
import com.iamvitaljt.bancosteno.data.model.Account
import com.iamvitaljt.bancosteno.data.model.Category
import com.iamvitaljt.bancosteno.data.model.Currency
import com.iamvitaljt.bancosteno.data.model.Payee
import com.iamvitaljt.bancosteno.data.model.Scheduled
import com.iamvitaljt.bancosteno.domain.util.LocaleHelper
import com.iamvitaljt.bancosteno.ui.modals.AccountManagementContent
import com.iamvitaljt.bancosteno.ui.modals.CategoryManagementContent
import com.iamvitaljt.bancosteno.ui.modals.PayeeManagementContent
import com.iamvitaljt.bancosteno.ui.modals.ScheduledManagementContent
import com.iamvitaljt.bancosteno.ui.theme.AvailableAppColors
import com.iamvitaljt.bancosteno.ui.theme.LucideIcons
import java.io.File

enum class SettingsSubSection {
    MAIN,
    TAB_ORDER,
    HIDDEN_FEATURES,
    CATEGORIES,
    ACCOUNTS,
    PAYEES,
    SCHEDULED
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    currentLanguage: String,
    currentTheme: String,
    currency: Currency,
    showWelcome: Boolean,
    tabOrder: String,
    hiddenTabs: String = "",
    autoSaveEnabled: Boolean,
    autoSaveMode: String,
    allowEditReconciled: Boolean = false,
    appPrimaryColor: Long = 0xFF0092A8L,
    colorblindMode: Boolean = false,
    notificationsEnabled: Boolean = false,
    notifyDayBefore: Boolean = false,
    notificationFrequency: Int = 1,
    hiddenFeaturesUnlocked: Boolean = false,
    transactionImagesEnabled: Boolean = false,
    isDirty: Boolean = false,
    imageFolder: File? = null,
    categories: List<Category> = emptyList(),
    accounts: List<Account> = emptyList(),
    payees: List<Payee> = emptyList(),
    scheduled: List<Scheduled> = emptyList(),
    onSaveCategory: (Category) -> Unit = {},
    onDeleteCategory: (Int) -> Unit = {},
    onMergeCategories: (Int, Int, Boolean) -> Unit = { _, _, _ -> },
    onSaveAccount: (Account) -> Unit = {},
    onDeleteAccount: (Int) -> Unit = {},
    onSavePayee: (Payee) -> Unit = {},
    onSaveCategoryForPayee: (Category) -> Category = { it },
    onDeletePayee: (Int) -> Unit = {},
    onSaveScheduled: (Scheduled) -> Unit = {},
    onDeleteScheduled: (Int) -> Unit = {},
    onToggleScheduledTemplate: (Int) -> Unit = {},
    onOpenTransactionFormForNewTemplate: () -> Unit = {},
    onEnableImagesAndRestart: (Boolean) -> Unit = {},
    onLanguageChange: (String) -> Unit,
    onThemeChange: (String) -> Unit,
    onAppPrimaryColorChange: (Long) -> Unit = {},
    onColorblindModeChange: (Boolean) -> Unit = {},
    onShowWelcomeChange: (Boolean) -> Unit,
    onTabOrderChange: (String) -> Unit,
    onHiddenTabsChange: (String) -> Unit = {},
    onAutoSaveEnabledChange: (Boolean) -> Unit,
    onAutoSaveModeChange: (String) -> Unit,
    onAllowEditReconciledChange: (Boolean) -> Unit = {},
    onNotificationsEnabledChange: (Boolean) -> Unit = {},
    onNotifyDayBeforeChange: (Boolean) -> Unit = {},
    onNotificationFrequencyChange: (Int) -> Unit = {},
    onTransactionImagesEnabledChange: (Boolean) -> Unit = {},
    // Actions from lateral menu
    onOpenAccounts: () -> Unit = {},
    onOpenCategories: () -> Unit = {},
    onOpenPayees: () -> Unit = {},
    onOpenScheduled: () -> Unit = {},
    onOpenFile: () -> Unit,
    onSaveFile: () -> Unit,
    onSaveAsFile: () -> Unit,
    onOpenInfo: () -> Unit,
    onRegisterBackAction: ((() -> Unit)?) -> Unit = {},
    onDismiss: () -> Unit
) {
    var currentSubSection by remember { mutableStateOf(SettingsSubSection.MAIN) }
    var isSubFormOpen by remember { mutableStateOf(false) }
    var closeSubFormTrigger by remember { mutableIntStateOf(0) }
    val mainScrollState = rememberScrollState()

    // Dialog states for options
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showColorDialog by remember { mutableStateOf(false) }

    LaunchedEffect(currentSubSection) {
        if (currentSubSection == SettingsSubSection.MAIN) {
            isSubFormOpen = false
        }
    }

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

    // Consolidated Back action (identical for top-left arrow and system gesture)
    val handleBackAction: () -> Unit = {
        if (isSubFormOpen) {
            closeSubFormTrigger++
        } else if (currentSubSection != SettingsSubSection.MAIN) {
            currentSubSection = SettingsSubSection.MAIN
        } else {
            onDismiss()
        }
    }

    val currentHandleBackAction by rememberUpdatedState(handleBackAction)

    DisposableEffect(Unit) {
        onRegisterBackAction { currentHandleBackAction() }
        onDispose {
            onRegisterBackAction(null)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = when (currentSubSection) {
                            SettingsSubSection.TAB_ORDER -> stringResource(R.string.pref_tab_order)
                            SettingsSubSection.HIDDEN_FEATURES -> stringResource(R.string.settings_hidden_features)
                            SettingsSubSection.CATEGORIES -> stringResource(R.string.categories_title)
                            SettingsSubSection.ACCOUNTS -> stringResource(R.string.nav_accounts)
                            SettingsSubSection.PAYEES -> stringResource(R.string.payees_title)
                            SettingsSubSection.SCHEDULED -> stringResource(R.string.scheduled_title)
                            else -> stringResource(R.string.settings_title)
                        },
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = handleBackAction) {
                        Icon(
                            painter = painterResource(id = LucideIcons.ChevronLeft),
                            contentDescription = stringResource(R.string.close)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentSubSection) {
                SettingsSubSection.TAB_ORDER -> {
                    TabOrderSubScreen(
                        currentTheme = currentTheme,
                        tabOrder = tabOrder,
                        hiddenTabs = hiddenTabs,
                        onTabOrderChange = onTabOrderChange,
                        onHiddenTabsChange = onHiddenTabsChange
                    )
                }
                SettingsSubSection.HIDDEN_FEATURES -> {
                    HiddenFeaturesSubScreen(
                        allowEditReconciled = allowEditReconciled,
                        onAllowEditReconciledChange = onAllowEditReconciledChange,
                        transactionImagesEnabled = transactionImagesEnabled,
                        onTransactionImagesEnabledChange = onTransactionImagesEnabledChange,
                        isDirty = isDirty,
                        imageFolder = imageFolder,
                        onEnableImagesAndRestart = onEnableImagesAndRestart
                    )
                }
                SettingsSubSection.CATEGORIES -> {
                    CategoryManagementContent(
                        categories = categories,
                        onSaveCategory = onSaveCategory,
                        onDeleteCategory = onDeleteCategory,
                        onMergeCategories = onMergeCategories,
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
                        closeFormTrigger = closeSubFormTrigger,
                        onFormOpenChanged = { isSubFormOpen = it }
                    )
                }
                SettingsSubSection.ACCOUNTS -> {
                    AccountManagementContent(
                        accounts = accounts,
                        onSaveAccount = onSaveAccount,
                        onDeleteAccount = onDeleteAccount,
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
                        closeFormTrigger = closeSubFormTrigger,
                        onFormOpenChanged = { isSubFormOpen = it }
                    )
                }
                SettingsSubSection.PAYEES -> {
                    PayeeManagementContent(
                        payees = payees,
                        categories = categories,
                        onSavePayee = onSavePayee,
                        onSaveCategory = onSaveCategoryForPayee,
                        onDeletePayee = onDeletePayee,
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
                        closeFormTrigger = closeSubFormTrigger,
                        onFormOpenChanged = { isSubFormOpen = it }
                    )
                }
                SettingsSubSection.SCHEDULED -> {
                    ScheduledManagementContent(
                        scheduledItems = scheduled,
                        accounts = accounts,
                        categories = categories,
                        payees = payees,
                        onSaveScheduled = onSaveScheduled,
                        onDeleteScheduled = onDeleteScheduled,
                        onToggleScheduledTemplate = onToggleScheduledTemplate,
                        onOpenTransactionFormForNewTemplate = onOpenTransactionFormForNewTemplate,
                        transactionImagesEnabled = transactionImagesEnabled,
                        imageFolder = imageFolder,
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
                        closeFormTrigger = closeSubFormTrigger,
                        onFormOpenChanged = { isSubFormOpen = it }
                    )
                }
                else -> {
                    Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(mainScrollState)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    // ==================== 1. GENERAL ====================
                    SettingsSectionHeader(title = stringResource(R.string.settings_section_general))

                    // Language
                    val langSubtitle = when (currentLanguage) {
                        "es" -> stringResource(R.string.lang_es)
                        "en" -> stringResource(R.string.lang_en)
                        else -> stringResource(R.string.lang_system)
                    }
                    SettingsRowItem(
                        icon = LucideIcons.Languages,
                        title = stringResource(R.string.pref_language),
                        subtitle = langSubtitle,
                        onClick = { showLanguageDialog = true }
                    )

                    // Theme
                    val themeSubtitle = when (currentTheme) {
                        "light" -> stringResource(R.string.theme_light)
                        "dark" -> stringResource(R.string.theme_dark)
                        "amoled" -> stringResource(R.string.theme_amoled)
                        else -> stringResource(R.string.theme_system)
                    }
                    SettingsRowItem(
                        icon = LucideIcons.Moon,
                        title = stringResource(R.string.pref_theme),
                        subtitle = themeSubtitle,
                        onClick = { showThemeDialog = true }
                    )

                    // App Color & Daltonic Mode (No chevron, Palette icon, directly under Theme)
                    SettingsRowItem(
                        icon = LucideIcons.Palette,
                        title = stringResource(R.string.app_color_title),
                        subtitle = stringResource(R.string.app_color_desc),
                        onClick = { showColorDialog = true }
                    )

                    // Currency
                    val currencySubtitle = if (currency.name.isNotEmpty()) {
                        "${currency.name} (${currency.symbol.ifEmpty { "$" }})"
                    } else if (currency.symbol.isNotEmpty()) {
                        currency.symbol
                    } else {
                        "$"
                    }
                    SettingsRowItem(
                        icon = LucideIcons.Banknote,
                        title = stringResource(R.string.settings_currency),
                        subtitle = currencySubtitle
                    )

                    // Home page / Tab Order (with >)
                    SettingsRowItem(
                        icon = LucideIcons.Layers,
                        title = stringResource(R.string.settings_home_page),
                        subtitle = stringResource(R.string.settings_home_page_desc),
                        trailing = {
                            Icon(
                                painter = painterResource(id = LucideIcons.ChevronRight),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        onClick = { currentSubSection = SettingsSubSection.TAB_ORDER }
                    )

                    // Funciones Ocultas (Only if unlocked via Easter Egg)
                    if (hiddenFeaturesUnlocked) {
                        SettingsRowItem(
                            icon = LucideIcons.EyeOff,
                            title = stringResource(R.string.settings_hidden_features),
                            subtitle = stringResource(R.string.settings_hidden_features_desc),
                            trailing = {
                                Icon(
                                    painter = painterResource(id = LucideIcons.ChevronRight),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            onClick = { currentSubSection = SettingsSubSection.HIDDEN_FEATURES }
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // ==================== 2. SECURITY & SYSTEM ====================
                    SettingsSectionHeader(title = stringResource(R.string.settings_section_security))

                    // Welcome dialog
                    SettingsRowItem(
                        icon = LucideIcons.Eye,
                        title = stringResource(R.string.settings_welcome),
                        subtitle = stringResource(R.string.settings_welcome_desc),
                        trailing = {
                            Switch(
                                checked = showWelcome,
                                onCheckedChange = onShowWelcomeChange
                            )
                        },
                        onClick = { onShowWelcomeChange(!showWelcome) }
                    )

                    // AutoSave
                    val autoSaveSubtitle = if (autoSaveEnabled) {
                        stringResource(R.string.auto_save_active_desc)
                    } else {
                        stringResource(R.string.settings_disabled)
                    }
                    SettingsRowItem(
                        icon = LucideIcons.Refresh,
                        title = stringResource(R.string.pref_auto_save_title),
                        subtitle = autoSaveSubtitle,
                        trailing = {
                            Switch(
                                checked = autoSaveEnabled,
                                onCheckedChange = onAutoSaveEnabledChange
                            )
                        },
                        onClick = { onAutoSaveEnabledChange(!autoSaveEnabled) }
                    )

                    // Notifications
                    val notifSubtitle = if (notificationsEnabled) {
                        stringResource(R.string.notifications_enabled_desc)
                    } else {
                        stringResource(R.string.settings_disabled)
                    }
                    SettingsRowItem(
                        icon = LucideIcons.Bell,
                        title = stringResource(R.string.pref_notifications_title),
                        subtitle = notifSubtitle,
                        trailing = {
                            Switch(
                                checked = notificationsEnabled,
                                onCheckedChange = { handleNotificationToggle(it) }
                            )
                        },
                        onClick = { handleNotificationToggle(!notificationsEnabled) }
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // ==================== 3. DATA (MENU LATERAL) ====================
                    SettingsSectionHeader(title = stringResource(R.string.settings_section_data))

                    // Accounts
                    SettingsRowItem(
                        icon = LucideIcons.Landmark,
                        title = stringResource(R.string.nav_accounts),
                        subtitle = stringResource(R.string.settings_accounts_desc),
                        trailing = {
                            Icon(
                                painter = painterResource(id = LucideIcons.ChevronRight),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        onClick = { currentSubSection = SettingsSubSection.ACCOUNTS }
                    )

                    // Categories
                    SettingsRowItem(
                        icon = LucideIcons.LayoutGrid,
                        title = stringResource(R.string.nav_categories),
                        subtitle = stringResource(R.string.settings_categories_desc),
                        trailing = {
                            Icon(
                                painter = painterResource(id = LucideIcons.ChevronRight),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        onClick = { currentSubSection = SettingsSubSection.CATEGORIES }
                    )

                    // Payees
                    SettingsRowItem(
                        icon = LucideIcons.ContactRound,
                        title = stringResource(R.string.nav_payees),
                        subtitle = stringResource(R.string.settings_payees_desc),
                        trailing = {
                            Icon(
                                painter = painterResource(id = LucideIcons.ChevronRight),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        onClick = { currentSubSection = SettingsSubSection.PAYEES }
                    )

                    // Scheduled
                    SettingsRowItem(
                        icon = LucideIcons.CalendarClock,
                        title = stringResource(R.string.nav_scheduled),
                        subtitle = stringResource(R.string.settings_scheduled_desc),
                        trailing = {
                            Icon(
                                painter = painterResource(id = LucideIcons.ChevronRight),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        onClick = { currentSubSection = SettingsSubSection.SCHEDULED }
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // ==================== 4. FILE (MENU LATERAL) ====================
                    SettingsSectionHeader(title = stringResource(R.string.settings_section_file))

                    // Open
                    SettingsRowItem(
                        icon = LucideIcons.FolderOpen,
                        title = stringResource(R.string.open),
                        subtitle = stringResource(R.string.settings_open_desc),
                        trailing = {
                            Icon(
                                painter = painterResource(id = LucideIcons.ChevronRight),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        onClick = onOpenFile
                    )

                    // Save
                    SettingsRowItem(
                        icon = LucideIcons.SavePen,
                        title = stringResource(R.string.save),
                        subtitle = stringResource(R.string.settings_save_desc),
                        onClick = onSaveFile
                    )

                    // Save As
                    SettingsRowItem(
                        icon = LucideIcons.ArrowDownToLine,
                        title = stringResource(R.string.save_as),
                        subtitle = stringResource(R.string.settings_save_as_desc),
                        trailing = {
                            Icon(
                                painter = painterResource(id = LucideIcons.ChevronRight),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        onClick = onSaveAsFile
                    )

                    // Info (No chevron, opens dialog)
                    SettingsRowItem(
                        icon = LucideIcons.Info,
                        title = stringResource(R.string.info),
                        subtitle = stringResource(R.string.settings_info_desc),
                        onClick = onOpenInfo
                    )

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

    // ==================== DIALOGS ====================

    // Language Selector Dialog
    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text(stringResource(R.string.pref_language), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                LocaleHelper.setLocale("system")
                                onLanguageChange("system")
                                showLanguageDialog = false
                            }
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = currentLanguage == "system",
                            onClick = null
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(stringResource(R.string.lang_system), style = MaterialTheme.typography.bodyLarge)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                LocaleHelper.setLocale("es")
                                onLanguageChange("es")
                                showLanguageDialog = false
                            }
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = currentLanguage == "es",
                            onClick = null
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(stringResource(R.string.lang_es), style = MaterialTheme.typography.bodyLarge)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                LocaleHelper.setLocale("en")
                                onLanguageChange("en")
                                showLanguageDialog = false
                            }
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = currentLanguage == "en",
                            onClick = null
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(stringResource(R.string.lang_en), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) {
                    Text(stringResource(R.string.close))
                }
            }
        )
    }

    // Theme Selector Dialog
    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text(stringResource(R.string.pref_theme), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onThemeChange("system")
                                showThemeDialog = false
                            }
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = currentTheme == "system",
                            onClick = null
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(stringResource(R.string.theme_system), style = MaterialTheme.typography.bodyLarge)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onThemeChange("light")
                                showThemeDialog = false
                            }
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = currentTheme == "light",
                            onClick = null
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(stringResource(R.string.theme_light), style = MaterialTheme.typography.bodyLarge)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onThemeChange("dark")
                                showThemeDialog = false
                            }
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = currentTheme == "dark",
                            onClick = null
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(stringResource(R.string.theme_dark), style = MaterialTheme.typography.bodyLarge)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onThemeChange("amoled")
                                showThemeDialog = false
                            }
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = currentTheme == "amoled",
                            onClick = null
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(stringResource(R.string.theme_amoled), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Text(stringResource(R.string.close))
                }
            }
        )
    }

    if (showColorDialog) {
        AlertDialog(
            onDismissRequest = { showColorDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.app_color_title),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.app_color_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // 12 Color Swatches Grid (4 columns x 3 rows)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val rows = AvailableAppColors.chunked(4)
                        rows.forEach { rowColors ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                rowColors.forEach { colLong ->
                                    val isSelected = appPrimaryColor == colLong
                                    val col = Color(colLong)
                                    Surface(
                                        shape = CircleShape,
                                        color = col,
                                        border = BorderStroke(
                                            width = if (isSelected) 3.dp else 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.LightGray.copy(alpha = 0.5f)
                                        ),
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clickable {
                                                onAppPrimaryColorChange(colLong)
                                            }
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            if (isSelected) {
                                                Icon(
                                                    painter = painterResource(id = LucideIcons.Check),
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider()

                    // Daltonic Mode Switch
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onColorblindModeChange(!colorblindMode) },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.colorblind_mode),
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = stringResource(R.string.colorblind_mode_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = colorblindMode,
                            onCheckedChange = { onColorblindModeChange(it) }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showColorDialog = false }) {
                    Text(stringResource(R.string.close))
                }
            }
        )
    }

}

@Composable
fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        color = MaterialTheme.colorScheme.primary,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
    )
}

@Composable
fun SettingsRowItem(
    @DrawableRes icon: Int,
    title: String,
    subtitle: String,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick)
                else Modifier
            )
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                painter = painterResource(id = icon),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun TabOrderSubScreen(
    currentTheme: String,
    tabOrder: String,
    hiddenTabs: String,
    onTabOrderChange: (String) -> Unit,
    onHiddenTabsChange: (String) -> Unit
) {
    val tabKeys = remember(tabOrder) {
        tabOrder.split(",").filter { it.isNotBlank() && it != "future" }.toMutableStateList()
    }

    var draggedKey by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var itemHeightPx by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(tabOrder) {
        if (draggedKey == null) {
            val newKeys = tabOrder.split(",").filter { it.isNotBlank() && it != "future" }
            if (newKeys != tabKeys.toList()) {
                tabKeys.clear()
                tabKeys.addAll(newKeys)
            }
        }
    }

    val tabLabels = mapOf(
        "accounts" to stringResource(R.string.tab_accounts),
        "budgets" to stringResource(R.string.tab_budgets),
        "total_chart" to stringResource(R.string.tab_total_chart),
        "report" to stringResource(R.string.tab_report),
        "report_advanced" to stringResource(R.string.tab_report_advanced),
        "scheduled" to stringResource(R.string.tab_scheduled),
        "reminders" to stringResource(R.string.tab_reminders)
    )

    var localHiddenTabs by remember(hiddenTabs) { mutableStateOf(hiddenTabs) }
    LaunchedEffect(hiddenTabs) {
        localHiddenTabs = hiddenTabs
    }
    val hiddenSet = remember(localHiddenTabs) {
        localHiddenTabs.split(",").filter { it.isNotBlank() }.toSet()
    }
    val visibleCount = tabKeys.size - hiddenSet.size

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        userScrollEnabled = draggedKey == null,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        item(key = "header") {
            Text(
                text = stringResource(R.string.settings_home_page_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 16.dp, bottom = 10.dp)
            )
        }

        items(
            items = tabKeys,
            key = { it }
        ) { key ->
            val label = tabLabels[key] ?: key
            val isHidden = hiddenSet.contains(key)
            val isLastVisible = !isHidden && visibleCount <= 1
            val isDragging = draggedKey == key

            val surfaceModifier = if (!isDragging) {
                Modifier
                    .fillMaxWidth()
                    .animateItem()
                    .zIndex(1f)
            } else {
                Modifier
                    .fillMaxWidth()
                    .zIndex(10f)
                    .graphicsLayer {
                        translationY = dragOffsetY
                        scaleX = 1.02f
                        scaleY = 1.02f
                    }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isDragging) {
                    MaterialTheme.colorScheme.surfaceVariant
                } else {
                    Color.Transparent
                },
                tonalElevation = if (isDragging) 8.dp else 0.dp,
                shadowElevation = if (isDragging) 8.dp else 0.dp,
                modifier = surfaceModifier
                    .onGloballyPositioned { coordinates ->
                        if (coordinates.size.height > 0) {
                            itemHeightPx = coordinates.size.height.toFloat()
                        }
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Drag Handle: Equal Icon on the left
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .pointerInput(key) {
                                detectVerticalDragGestures(
                                    onDragStart = {
                                        draggedKey = key
                                        dragOffsetY = 0f
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    },
                                    onVerticalDrag = { change, dragAmount ->
                                        change.consume()
                                        dragOffsetY += dragAmount
                                        val currentHeight = if (itemHeightPx > 0f) itemHeightPx else with(density) { 56.dp.toPx() }
                                        val threshold = currentHeight * 0.5f
                                        var currentIndex = tabKeys.indexOf(key)
                                        if (currentIndex != -1) {
                                            while (dragOffsetY > threshold && currentIndex < tabKeys.size - 1) {
                                                tabKeys.add(currentIndex + 1, tabKeys.removeAt(currentIndex))
                                                dragOffsetY -= currentHeight
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                currentIndex++
                                            }
                                            while (dragOffsetY < -threshold && currentIndex > 0) {
                                                tabKeys.add(currentIndex - 1, tabKeys.removeAt(currentIndex))
                                                dragOffsetY += currentHeight
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                currentIndex--
                                            }
                                        }
                                    },
                                    onDragEnd = {
                                        draggedKey = null
                                        dragOffsetY = 0f
                                        onTabOrderChange(tabKeys.joinToString(","))
                                    },
                                    onDragCancel = {
                                        draggedKey = null
                                        dragOffsetY = 0f
                                        onTabOrderChange(tabKeys.joinToString(","))
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = LucideIcons.Equal),
                            contentDescription = stringResource(R.string.reorder),
                            tint = if (isDragging) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                            },
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Tab Title
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (!isHidden) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isHidden) {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.weight(1f)
                    )

                    // Switch (Active / Inactive)
                    Switch(
                        checked = !isHidden,
                        enabled = !(isLastVisible && !isHidden),
                        onCheckedChange = { isChecked ->
                            val currentSet = localHiddenTabs.split(",").filter { it.isNotBlank() }.toMutableSet()
                            if (isChecked) {
                                currentSet.remove(key)
                            } else {
                                if (tabKeys.size - currentSet.size > 1) {
                                    currentSet.add(key)
                                }
                            }
                            val newHidden = currentSet.joinToString(",")
                            localHiddenTabs = newHidden
                            onHiddenTabsChange(newHidden)
                        }
                    )
                }
            }

            if (!isDragging) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
        }

        if (visibleCount <= 1) {
            item(key = "warning") {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(id = LucideIcons.TriangleAlert),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.pref_cannot_hide_all_tabs),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HiddenFeaturesSubScreen(
    allowEditReconciled: Boolean,
    onAllowEditReconciledChange: (Boolean) -> Unit,
    transactionImagesEnabled: Boolean,
    onTransactionImagesEnabledChange: (Boolean) -> Unit,
    onEnableImagesAndRestart: (Boolean) -> Unit = {},
    isDirty: Boolean = false,
    imageFolder: File? = null
) {
    val context = LocalContext.current
    var showUnsavedRestartDialog by remember { mutableStateOf(false) }
    var showDisableImagesDialog by remember { mutableStateOf(false) }

    val handleToggleImages = { enable: Boolean ->
        if (enable) {
            if (isDirty) {
                showUnsavedRestartDialog = true
            } else {
                onEnableImagesAndRestart(false)
            }
        } else {
            showDisableImagesDialog = true
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        SettingsSectionHeader(title = stringResource(R.string.settings_hidden_features))

        // 1. Reconciled transactions
        SettingsRowItem(
            icon = LucideIcons.LockOpen,
            title = stringResource(R.string.settings_reconciled),
            subtitle = stringResource(R.string.settings_reconciled_desc),
            trailing = {
                Switch(
                    checked = allowEditReconciled,
                    onCheckedChange = onAllowEditReconciledChange
                )
            },
            onClick = { onAllowEditReconciledChange(!allowEditReconciled) }
        )

        // 2. Transaction Images
        SettingsRowItem(
            icon = LucideIcons.Image,
            title = stringResource(R.string.pref_transaction_images),
            subtitle = stringResource(R.string.pref_transaction_images_desc),
            trailing = {
                Switch(
                    checked = transactionImagesEnabled,
                    onCheckedChange = { handleToggleImages(it) }
                )
            },
            onClick = { handleToggleImages(!transactionImagesEnabled) }
        )
    }

    if (showUnsavedRestartDialog) {
        AlertDialog(
            onDismissRequest = { showUnsavedRestartDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.dialog_unsaved_changes_restart_title),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(text = stringResource(R.string.dialog_unsaved_changes_restart_msg))
            },
            confirmButton = {
                Button(
                    onClick = {
                        showUnsavedRestartDialog = false
                        onEnableImagesAndRestart(true)
                    }
                ) {
                    Text(stringResource(R.string.btn_save_and_restart))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showUnsavedRestartDialog = false
                        onEnableImagesAndRestart(false)
                    }
                ) {
                    Text(stringResource(R.string.btn_restart_without_saving))
                }
            }
        )
    }

    if (showDisableImagesDialog) {
        AlertDialog(
            onDismissRequest = { showDisableImagesDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.dialog_disable_images_title),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(text = stringResource(R.string.dialog_disable_images_msg))
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDisableImagesDialog = false
                        TransactionImageManager.deleteAllImages(imageFolder)
                        onTransactionImagesEnabledChange(false)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.btn_delete_images))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDisableImagesDialog = false
                        onTransactionImagesEnabledChange(false)
                    }
                ) {
                    Text(stringResource(R.string.btn_keep_images))
                }
            }
        )
    }
}
