package com.iamvitaljt.bancosteno

import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.iamvitaljt.bancosteno.R
import com.iamvitaljt.bancosteno.data.local.preferences.AppPreferences
import com.iamvitaljt.bancosteno.data.local.saf.StorageManager
import com.iamvitaljt.bancosteno.data.model.Transaction
import com.iamvitaljt.bancosteno.data.repository.HomeBankRepository
import com.iamvitaljt.bancosteno.domain.usecase.RataDieConverter
import com.iamvitaljt.bancosteno.domain.util.LocaleHelper
import com.iamvitaljt.bancosteno.ui.dashboard.DashboardScreen
import com.iamvitaljt.bancosteno.ui.dashboard.tabs.AccountsTab
import com.iamvitaljt.bancosteno.ui.dashboard.transaction.AddEditTransactionModal
import com.iamvitaljt.bancosteno.ui.modals.*
import com.iamvitaljt.bancosteno.ui.navigation.*
import com.iamvitaljt.bancosteno.ui.preferences.PreferencesModal
import com.iamvitaljt.bancosteno.worker.NotificationScheduler
import com.iamvitaljt.bancosteno.ui.theme.BancostenoTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

class MainActivity : AppCompatActivity() {

    private val repository = HomeBankRepository()
    private lateinit var appPreferences: AppPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        appPreferences = AppPreferences(applicationContext)

        setContent {
            val scope = rememberCoroutineScope()

            val language by appPreferences.language.collectAsState(initial = "system")
            val theme by appPreferences.theme.collectAsState(initial = "system")
            val showWelcomeState by appPreferences.showWelcome.collectAsState(initial = null)
            val showWelcome = showWelcomeState ?: true
            val lastFileUri by appPreferences.lastFileUri.collectAsState(initial = null)
            val tabOrder by appPreferences.tabOrder.collectAsState(initial = AppPreferences.DEFAULT_TAB_ORDER)
            val chartInterval by appPreferences.chartInterval.collectAsState(initial = "all")
            val autoSaveEnabled by appPreferences.autoSaveEnabled.collectAsState(initial = false)
            val autoSaveMode by appPreferences.autoSaveMode.collectAsState(initial = AppPreferences.AUTO_SAVE_MODE_ON_TRANSACTION)
            val allowEditReconciled by appPreferences.allowEditReconciled.collectAsState(initial = false)
            val filterShowCleared by appPreferences.filterShowCleared.collectAsState(initial = true)
            val filterShowReconciled by appPreferences.filterShowReconciled.collectAsState(initial = true)
            val filterShowToday by appPreferences.filterShowToday.collectAsState(initial = true)
            val filterGroupByMode by appPreferences.filterGroupByMode.collectAsState(initial = "type")
            val filterIncludeReminders by appPreferences.filterIncludeReminders.collectAsState(initial = false)

            val notificationsEnabled by appPreferences.notificationsEnabled.collectAsState(initial = false)
            val notifyDayBefore by appPreferences.notifyDayBefore.collectAsState(initial = false)
            val notificationFrequency by appPreferences.notificationFrequency.collectAsState(initial = 1)

            LaunchedEffect(notificationsEnabled, notificationFrequency) {
                NotificationScheduler.scheduleNotifications(applicationContext, notificationsEnabled, notificationFrequency)
            }

            val homeBankData by repository.data.collectAsState()
            val activeUri by repository.activeUri.collectAsState()
            val isDirty by repository.isDirty.collectAsState()

            var isJustSaved by remember { mutableStateOf(false) }
            var isLoadingFile by remember { mutableStateOf(false) }
            var welcomeError by remember { mutableStateOf<String?>(null) }

            fun performSave() {
                if (activeUri != null) {
                    StorageManager.writeHomeBankFile(this@MainActivity, activeUri!!, homeBankData)
                    repository.loadData(homeBankData, activeUri)
                    isJustSaved = true
                    scope.launch {
                        delay(1500)
                        isJustSaved = false
                    }
                }
            }

            fun loadFileAsync(uri: Uri?, onComplete: (() -> Unit)? = null) {
                scope.launch {
                    isLoadingFile = true
                    delay(300)
                    if (uri != null) {
                        try {
                            val parsed = StorageManager.readHomeBankFile(this@MainActivity, uri)
                            if (parsed != null) {
                                repository.loadData(parsed, uri)
                                appPreferences.setLastFileUri(uri.toString())
                            } else {
                                welcomeError = getString(R.string.welcome_error_uri)
                                repository.newFile()
                            }
                        } catch (e: Exception) {
                            welcomeError = getString(R.string.welcome_error_uri)
                            repository.newFile()
                        }
                    } else {
                        repository.newFile()
                    }
                    onComplete?.invoke()
                    delay(600)
                    isLoadingFile = false
                }
            }

            // Dynamic Locale initialization
            LaunchedEffect(language) {
                LocaleHelper.setLocale(language)
            }

            // Periodic Auto-Save Timer
            LaunchedEffect(autoSaveEnabled, autoSaveMode, activeUri) {
                if (autoSaveEnabled && (autoSaveMode == AppPreferences.AUTO_SAVE_MODE_EVERY_1_MIN || autoSaveMode == AppPreferences.AUTO_SAVE_MODE_EVERY_5_MIN)) {
                    val intervalMs = if (autoSaveMode == AppPreferences.AUTO_SAVE_MODE_EVERY_1_MIN) 60_000L else 300_000L
                    while (true) {
                        delay(intervalMs)
                        if (isDirty && activeUri != null) {
                            performSave()
                        }
                    }
                }
            }

            val darkTheme = when (theme) {
                "light" -> false
                "dark" -> true
                else -> isSystemInDarkTheme()
            }

            // SAF Launchers
            val openDocumentLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri: Uri? ->
                if (uri != null) {
                    loadFileAsync(uri)
                }
            }

            val createDocumentLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("application/xml")
            ) { uri: Uri? ->
                if (uri != null) {
                    StorageManager.writeHomeBankFile(this@MainActivity, uri, homeBankData)
                    repository.loadData(homeBankData, uri)
                    scope.launch { appPreferences.setLastFileUri(uri.toString()) }
                    isJustSaved = true
                    scope.launch {
                        delay(1500)
                        isJustSaved = false
                    }
                }
            }

            // Load initial file or fallback to new file
            LaunchedEffect(Unit) {
                if (lastFileUri != null) {
                    loadFileAsync(Uri.parse(lastFileUri))
                } else {
                    repository.newFile()
                }
            }

            // Modals Visibility State
            var showWelcomeModal by remember { mutableStateOf(true) }
            val showWelcomeVisible = (showWelcomeState == true) && showWelcomeModal

            var showPreferencesModal by remember { mutableStateOf(false) }
            var showInfoModal by remember { mutableStateOf(false) }
            var showExitConfirmationModal by remember { mutableStateOf(false) }
            var showAccountModal by remember { mutableStateOf(false) }
            var showPayeeModal by remember { mutableStateOf(false) }
            var showCategoryModal by remember { mutableStateOf(false) }
            var showScheduledModal by remember { mutableStateOf(false) }
            var showTransactionModal by remember { mutableStateOf(false) }
            var editingTransaction by remember { mutableStateOf<Transaction?>(null) }

            val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

            // Intercept system Back button / swipe gesture
            BackHandler(enabled = true) {
                if (drawerState.isOpen) {
                    scope.launch { drawerState.close() }
                } else if (showTransactionModal) {
                    showTransactionModal = false
                } else if (showAccountModal) {
                    showAccountModal = false
                } else if (showCategoryModal) {
                    showCategoryModal = false
                } else if (showPayeeModal) {
                    showPayeeModal = false
                } else if (showScheduledModal) {
                    showScheduledModal = false
                } else if (showPreferencesModal) {
                    showPreferencesModal = false
                } else if (showInfoModal) {
                    showInfoModal = false
                } else if (showWelcomeVisible) {
                    showWelcomeModal = false
                } else {
                    showExitConfirmationModal = true
                }
            }

            BancostenoTheme(darkTheme = darkTheme) {
                ModalNavigationDrawer(
                    drawerState = drawerState,
                    drawerContent = {
                        NavDrawerContent(
                            activeFileName = activeUri?.lastPathSegment ?: stringResource(R.string.no_file_loaded),
                            onOpenPreferences = { showPreferencesModal = true },
                            onOpen = { openDocumentLauncher.launch(arrayOf("*/*")) },
                            onRefresh = {
                                if (activeUri != null) {
                                    loadFileAsync(activeUri!!)
                                } else {
                                    scope.launch {
                                        isLoadingFile = true
                                        delay(600)
                                        isLoadingFile = false
                                    }
                                }
                            },
                            onSave = {
                                if (activeUri != null) {
                                    performSave()
                                } else {
                                    createDocumentLauncher.launch(getString(R.string.new_file_default_name))
                                }
                            },
                            onSaveAs = {
                                createDocumentLauncher.launch(activeUri?.lastPathSegment ?: getString(R.string.new_file_default_name))
                            },
                            onOpenInfo = { showInfoModal = true },
                            onExit = { showExitConfirmationModal = true },
                            onOpenAccounts = { showAccountModal = true },
                            onOpenPayees = { showPayeeModal = true },
                            onOpenCategories = { showCategoryModal = true },
                            onOpenScheduled = { showScheduledModal = true },
                            onCloseDrawer = { scope.launch { drawerState.close() } }
                        )
                    }
                ) {
                    Scaffold(
                        topBar = {
                            TopMenuBar(
                                activeFileName = activeUri?.lastPathSegment ?: stringResource(R.string.no_file_loaded),
                                isDirty = isDirty,
                                isAutoSaveEnabled = autoSaveEnabled,
                                isJustSaved = isJustSaved,
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                onSave = {
                                    if (activeUri != null) {
                                        performSave()
                                    } else {
                                        createDocumentLauncher.launch(getString(R.string.new_file_default_name))
                                    }
                                }
                            )
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            DashboardScreen(
                                data = homeBankData,
                                tabOrder = tabOrder,
                                chartInterval = chartInterval,
                                filterShowCleared = filterShowCleared,
                                filterShowReconciled = filterShowReconciled,
                                filterShowToday = filterShowToday,
                                filterGroupByMode = filterGroupByMode,
                                filterIncludeReminders = filterIncludeReminders,
                                allowEditReconciled = allowEditReconciled,
                                onRefreshData = { repository.reloadCurrentFile(this@MainActivity) },
                                onChartIntervalChange = { scope.launch { appPreferences.setChartInterval(it) } },
                                onFilterShowClearedChange = { scope.launch { appPreferences.setFilterShowCleared(it) } },
                                onFilterShowReconciledChange = { scope.launch { appPreferences.setFilterShowReconciled(it) } },
                                onFilterShowTodayChange = { scope.launch { appPreferences.setFilterShowToday(it) } },
                                onFilterGroupByModeChange = { scope.launch { appPreferences.setFilterGroupByMode(it) } },
                                onFilterIncludeRemindersChange = { scope.launch { appPreferences.setFilterIncludeReminders(it) } },
                                onAddTransaction = { defaultAccKey ->
                                    editingTransaction = if (defaultAccKey != 0) Transaction(key = 0, account = defaultAccKey) else null
                                    showTransactionModal = true
                                },
                                onEditTransaction = { ope ->
                                    if (ope.st != Transaction.STATUS_RECONCILED || allowEditReconciled) {
                                        editingTransaction = ope
                                        showTransactionModal = true
                                    }
                                },
                                onInheritTransaction = { ope ->
                                    editingTransaction = ope.copy(key = 0, date = RataDieConverter.toRataDie(LocalDate.now()))
                                    showTransactionModal = true
                                },
                                onDeleteTransaction = { key ->
                                    repository.deleteTransaction(key)
                                },
                                onSkipScheduled = { repository.skipScheduled(it) },
                                onPostScheduled = { repository.postScheduledTransaction(it) },
                                onPostCustomScheduled = { sch, tx -> repository.postScheduledTransaction(sch, tx) }
                            )
                        }
                    }
                }

                // Loading Overlay
                if (isLoadingFile) {
                    LoadingDialog()
                }

                // Modals
                if (showInfoModal) {
                    InfoDialog(
                        onDismiss = { showInfoModal = false }
                    )
                }

                if (showExitConfirmationModal) {
                    ExitConfirmationDialog(
                        hasUnsavedChanges = isDirty,
                        onSaveAndExit = {
                            if (activeUri != null) {
                                StorageManager.writeHomeBankFile(this@MainActivity, activeUri!!, homeBankData)
                                repository.loadData(homeBankData, activeUri)
                            } else {
                                createDocumentLauncher.launch(getString(R.string.new_file_default_name))
                            }
                            finish()
                        },
                        onExitWithoutSaving = { finish() },
                        onDismiss = { showExitConfirmationModal = false }
                    )
                }

                if (showWelcomeVisible) {
                    WelcomeDialog(
                        hasLastFile = lastFileUri != null,
                        showNextTime = showWelcome,
                        errorMessage = welcomeError,
                        onOpenLastFile = {
                            showWelcomeModal = false
                            if (lastFileUri != null) {
                                loadFileAsync(Uri.parse(lastFileUri))
                            }
                        },
                        onCreateNewFile = {
                            showWelcomeModal = false
                            loadFileAsync(null)
                        },
                        onOpenFilePicker = {
                            showWelcomeModal = false
                            openDocumentLauncher.launch(arrayOf("*/*"))
                        },
                        onToggleShowNextTime = { show ->
                            scope.launch { appPreferences.setShowWelcome(show) }
                        },
                        onDismiss = { showWelcomeModal = false }
                    )
                }

                if (showPreferencesModal) {
                    PreferencesModal(
                        currentLanguage = language,
                        currentTheme = theme,
                        showWelcome = showWelcome,
                        tabOrder = tabOrder,
                        autoSaveEnabled = autoSaveEnabled,
                        autoSaveMode = autoSaveMode,
                        allowEditReconciled = allowEditReconciled,
                        onLanguageChange = { newLang ->
                            scope.launch { appPreferences.setLanguage(newLang) }
                        },
                        onThemeChange = { newTheme ->
                            scope.launch { appPreferences.setTheme(newTheme) }
                        },
                        onShowWelcomeChange = { show ->
                            scope.launch { appPreferences.setShowWelcome(show) }
                        },
                        onTabOrderChange = { newOrder ->
                            scope.launch { appPreferences.setTabOrder(newOrder) }
                        },
                        onAutoSaveEnabledChange = { enabled ->
                            scope.launch { appPreferences.setAutoSaveEnabled(enabled) }
                        },
                        onAutoSaveModeChange = { mode ->
                            scope.launch { appPreferences.setAutoSaveMode(mode) }
                        },
                        onAllowEditReconciledChange = { allow ->
                            scope.launch { appPreferences.setAllowEditReconciled(allow) }
                        },
                        notificationsEnabled = notificationsEnabled,
                        notifyDayBefore = notifyDayBefore,
                        notificationFrequency = notificationFrequency,
                        onNotificationsEnabledChange = { enabled ->
                            scope.launch { appPreferences.setNotificationsEnabled(enabled) }
                        },
                        onNotifyDayBeforeChange = { notify ->
                            scope.launch { appPreferences.setNotifyDayBefore(notify) }
                        },
                        onNotificationFrequencyChange = { freq ->
                            scope.launch { appPreferences.setNotificationFrequency(freq) }
                        },
                        onDismiss = { showPreferencesModal = false }
                    )
                }

                if (showAccountModal) {
                    AccountModal(
                        accounts = homeBankData.accounts,
                        onSaveAccount = { repository.saveAccount(it) },
                        onDeleteAccount = { repository.deleteAccount(it) },
                        onDismiss = { showAccountModal = false }
                    )
                }

                if (showCategoryModal) {
                    CategoryModal(
                        categories = homeBankData.categories,
                        onSaveCategory = { repository.saveCategory(it) },
                        onDeleteCategory = { repository.deleteCategory(it) },
                        onMergeCategories = { src, dst, includeSub -> repository.mergeCategories(src, dst, includeSub) },
                        onDismiss = { showCategoryModal = false }
                    )
                }

                if (showPayeeModal) {
                    PayeeModal(
                        payees = homeBankData.payees,
                        categories = homeBankData.categories,
                        onSavePayee = { repository.savePayee(it) },
                        onSaveCategory = { repository.saveCategory(it) },
                        onDeletePayee = { repository.deletePayee(it) },
                        onDismiss = { showPayeeModal = false }
                    )
                }

                if (showScheduledModal) {
                    ScheduledModal(
                        scheduledItems = homeBankData.scheduled,
                        accounts = homeBankData.accounts,
                        categories = homeBankData.categories,
                        payees = homeBankData.payees,
                        onSaveScheduled = { repository.saveScheduled(it) },
                        onDeleteScheduled = { repository.deleteScheduled(it) },
                        onToggleScheduledTemplate = { repository.toggleScheduledTemplate(it) },
                        onOpenTransactionFormForNewTemplate = {
                            editingTransaction = null
                            showTransactionModal = true
                        },
                        onDismiss = { showScheduledModal = false }
                    )
                }

                if (showTransactionModal) {
                    AddEditTransactionModal(
                        editingTransaction = editingTransaction,
                        accounts = homeBankData.accounts,
                        categories = homeBankData.categories,
                        payees = homeBankData.payees,
                        scheduledItems = homeBankData.scheduled,
                        allowEditReconciled = allowEditReconciled,
                        onSaveTransaction = { transaction ->
                            repository.saveTransaction(transaction)
                            if (autoSaveEnabled && autoSaveMode == AppPreferences.AUTO_SAVE_MODE_ON_TRANSACTION && activeUri != null) {
                                performSave()
                            }
                        },
                        onSavePayee = { repository.savePayee(it) },
                        onSaveCategory = { repository.saveCategory(it) },
                        onDismiss = { showTransactionModal = false }
                    )
                }
            }
        }
    }
}