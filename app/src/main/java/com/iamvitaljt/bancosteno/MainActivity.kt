package com.iamvitaljt.bancosteno

import android.content.Intent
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
import com.iamvitaljt.bancosteno.data.local.images.TransactionImageManager
import com.iamvitaljt.bancosteno.data.local.preferences.AppPreferences
import com.iamvitaljt.bancosteno.data.local.preferences.UserPreferencesState
import com.iamvitaljt.bancosteno.ui.components.PreparingDataDialog
import com.iamvitaljt.bancosteno.ui.components.PreparingEverythingScreen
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
import com.iamvitaljt.bancosteno.ui.preferences.SettingsScreen
import com.iamvitaljt.bancosteno.worker.NotificationScheduler
import com.iamvitaljt.bancosteno.ui.theme.BancostenoTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

class MainActivity : AppCompatActivity() {

    private val repository = HomeBankRepository()
    private lateinit var appPreferences: AppPreferences
    private val pendingIntentUri = mutableStateOf<Uri?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.data?.let { uri ->
            pendingIntentUri.value = uri
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        appPreferences = AppPreferences(applicationContext)

        if (savedInstanceState == null) {
            intent?.data?.let { uri ->
                pendingIntentUri.value = uri
            }
        }

        setContent {
            val scope = rememberCoroutineScope()

            val prefsState by appPreferences.userPreferencesState.collectAsState(initial = UserPreferencesState(isReady = false))

            val language = prefsState.language
            val theme = prefsState.theme
            val showWelcome = prefsState.showWelcome
            val lastFileUri = prefsState.lastFileUri
            val tabOrder = prefsState.tabOrder
            val hiddenTabs = prefsState.hiddenTabs
            val chartInterval = prefsState.chartInterval
            val autoSaveEnabled = prefsState.autoSaveEnabled
            val autoSaveMode = prefsState.autoSaveMode
            val allowEditReconciled = prefsState.allowEditReconciled
            val filterShowCleared = prefsState.filterShowCleared
            val filterShowReconciled = prefsState.filterShowReconciled
            val filterShowToday = prefsState.filterShowToday
            val filterGroupByMode = prefsState.filterGroupByMode
            val filterIncludeReminders = prefsState.filterIncludeReminders

            val notificationsEnabled = prefsState.notificationsEnabled
            val notifyDayBefore = prefsState.notifyDayBefore
            val notificationFrequency = prefsState.notificationFrequency

            val hiddenFeaturesUnlocked = prefsState.hiddenFeaturesUnlocked
            val transactionImagesEnabled = prefsState.transactionImagesEnabled
            val appPrimaryColor = prefsState.appPrimaryColor
            val colorblindMode = prefsState.colorblindMode

            LaunchedEffect(notificationsEnabled, notificationFrequency) {
                NotificationScheduler.scheduleNotifications(applicationContext, notificationsEnabled, notificationFrequency)
            }

            val homeBankData by repository.data.collectAsState()
            val activeUri by repository.activeUri.collectAsState()
            val isDirty by repository.isDirty.collectAsState()

            val transactionImagesFolder = remember(homeBankData.accounts, homeBankData.payees) {
                TransactionImageManager.getImagesFolder(this@MainActivity, homeBankData.accounts, homeBankData.payees)
            }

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

            val isAmoled = theme == "amoled"
            val darkTheme = when (theme) {
                "light" -> false
                "dark", "amoled" -> true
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

            var isAppReady by remember { mutableStateOf(false) }
            val incomingIntentUri by pendingIntentUri

            // Handle incoming file Uri when already running
            LaunchedEffect(incomingIntentUri) {
                val uri = incomingIntentUri
                if (uri != null && isAppReady) {
                    loadFileAsync(uri) {
                        pendingIntentUri.value = null
                    }
                }
            }

            // Load initial file and prepare data once preferences are ready
            LaunchedEffect(prefsState.isReady) {
                if (prefsState.isReady && !isAppReady) {
                    val uriToLoad = incomingIntentUri ?: lastFileUri?.let { Uri.parse(it) }
                    if (uriToLoad != null) {
                        try {
                            val parsed = StorageManager.readHomeBankFile(this@MainActivity, uriToLoad)
                            if (parsed != null) {
                                repository.loadData(parsed, uriToLoad)
                                if (incomingIntentUri != null) {
                                    appPreferences.setLastFileUri(uriToLoad.toString())
                                    pendingIntentUri.value = null
                                }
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
                    delay(500)
                    isAppReady = true
                }
            }

            // Modals Visibility State
            var showWelcomeModal by remember(isAppReady) { mutableStateOf(showWelcome) }
            val showWelcomeVisible = isAppReady && showWelcomeModal

            var showSettingsScreen by remember { mutableStateOf(false) }
            var onSettingsBack by remember { mutableStateOf<(() -> Unit)?>(null) }
            var showInfoModal by remember { mutableStateOf(false) }
            var showExitConfirmationModal by remember { mutableStateOf(false) }
            var showTransactionModal by remember { mutableStateOf(false) }
            var editingTransaction by remember { mutableStateOf<Transaction?>(null) }

            // Intercept system Back button / swipe gesture
            BackHandler(enabled = true) {
                this@MainActivity.window.decorView.post {
                    if (showSettingsScreen) {
                        onSettingsBack?.invoke() ?: run { showSettingsScreen = false }
                    } else if (!isAppReady) {
                        finish()
                    } else if (showTransactionModal) {
                        showTransactionModal = false
                    } else if (showInfoModal) {
                        showInfoModal = false
                    } else if (showWelcomeVisible) {
                        showWelcomeModal = false
                    } else {
                        showExitConfirmationModal = true
                    }
                    this@MainActivity.window.decorView.invalidate()
                    this@MainActivity.window.decorView.requestLayout()
                }
            }

            BancostenoTheme(
                darkTheme = darkTheme,
                isAmoled = isAmoled,
                appPrimaryColor = appPrimaryColor,
                colorblindMode = colorblindMode
            ) {
                if (!isAppReady) {
                    PreparingEverythingScreen()
                } else {
                    Scaffold(
                        topBar = {
                            TopMenuBar(
                                activeFileName = activeUri?.lastPathSegment ?: stringResource(R.string.no_file_loaded),
                                isDirty = isDirty,
                                isAutoSaveEnabled = autoSaveEnabled,
                                isJustSaved = isJustSaved,
                                onOpenSettings = { showSettingsScreen = true },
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
                                hiddenTabs = hiddenTabs,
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
                                    TransactionImageManager.deleteImage(transactionImagesFolder, key)
                                    repository.deleteTransaction(key)
                                },
                                onSaveCategory = { cat ->
                                    repository.saveCategory(cat)
                                },
                                budgetMetadata = prefsState.budgetMetadata,
                                onUpdateBudgetVisual = { key, icon, color ->
                                    scope.launch { appPreferences.updateBudgetVisual(key, icon, color) }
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
                        onDismiss = { showInfoModal = false },
                        onUnlockHiddenFeatures = {
                            scope.launch { appPreferences.setHiddenFeaturesUnlocked(true) }
                        },
                        isAlreadyUnlocked = hiddenFeaturesUnlocked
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

                if (showSettingsScreen) {
                    SettingsScreen(
                        currentLanguage = language,
                        currentTheme = theme,
                        currency = homeBankData.currency,
                        showWelcome = showWelcome,
                        tabOrder = tabOrder,
                        hiddenTabs = hiddenTabs,
                        autoSaveEnabled = autoSaveEnabled,
                        autoSaveMode = autoSaveMode,
                        allowEditReconciled = allowEditReconciled,
                        appPrimaryColor = appPrimaryColor,
                        colorblindMode = colorblindMode,
                        onAppPrimaryColorChange = { col ->
                            scope.launch { appPreferences.setAppPrimaryColor(col) }
                        },
                        onColorblindModeChange = { enabled ->
                            scope.launch { appPreferences.setColorblindMode(enabled) }
                        },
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
                        onHiddenTabsChange = { hidden ->
                            scope.launch { appPreferences.setHiddenTabs(hidden) }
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
                        hiddenFeaturesUnlocked = hiddenFeaturesUnlocked,
                        transactionImagesEnabled = transactionImagesEnabled,
                        isDirty = isDirty,
                        imageFolder = transactionImagesFolder,
                        onEnableImagesAndRestart = { saveFirst ->
                            scope.launch {
                                if (saveFirst && activeUri != null) {
                                    performSave()
                                }
                                appPreferences.setTransactionImagesEnabled(true)
                                val intent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                                }
                                if (intent != null) {
                                    startActivity(intent)
                                    finishAffinity()
                                    Runtime.getRuntime().exit(0)
                                }
                            }
                        },
                        onNotificationsEnabledChange = { enabled ->
                            scope.launch { appPreferences.setNotificationsEnabled(enabled) }
                        },
                        onNotifyDayBeforeChange = { notify ->
                            scope.launch { appPreferences.setNotifyDayBefore(notify) }
                        },
                        onNotificationFrequencyChange = { freq ->
                            scope.launch { appPreferences.setNotificationFrequency(freq) }
                        },
                        onTransactionImagesEnabledChange = { enabled ->
                            scope.launch { appPreferences.setTransactionImagesEnabled(enabled) }
                        },
                        categories = homeBankData.categories,
                        accounts = homeBankData.accounts,
                        payees = homeBankData.payees,
                        scheduled = homeBankData.scheduled,
                        onSaveCategory = { repository.saveCategory(it) },
                        onDeleteCategory = { repository.deleteCategory(it) },
                        onMergeCategories = { src, dst, includeSub -> repository.mergeCategories(src, dst, includeSub) },
                        onSaveAccount = { repository.saveAccount(it) },
                        onDeleteAccount = { repository.deleteAccount(it) },
                        onSavePayee = { repository.savePayee(it) },
                        onSaveCategoryForPayee = { repository.saveCategory(it) },
                        onDeletePayee = { repository.deletePayee(it) },
                        onSaveScheduled = { repository.saveScheduled(it) },
                        onDeleteScheduled = { repository.deleteScheduled(it) },
                        onToggleScheduledTemplate = { repository.toggleScheduledTemplate(it) },
                        onOpenTransactionFormForNewTemplate = {
                            editingTransaction = null
                            showTransactionModal = true
                        },
                        onOpenFile = { openDocumentLauncher.launch(arrayOf("*/*")) },
                        onSaveFile = {
                            if (activeUri != null) {
                                performSave()
                            } else {
                                createDocumentLauncher.launch(getString(R.string.new_file_default_name))
                            }
                        },
                        onSaveAsFile = {
                            createDocumentLauncher.launch(activeUri?.lastPathSegment ?: getString(R.string.new_file_default_name))
                        },
                        onOpenInfo = { showInfoModal = true },
                        onRegisterBackAction = { onSettingsBack = it },
                        onDismiss = { showSettingsScreen = false }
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
                        transactionImagesEnabled = transactionImagesEnabled,
                        imageFolder = transactionImagesFolder,
                        onSaveTransaction = { transaction, pendingUri ->
                            val savedTx = repository.saveTransaction(transaction)
                            if (pendingUri != null) {
                                TransactionImageManager.saveImage(this@MainActivity, transactionImagesFolder, savedTx.key, pendingUri)
                            }
                            if (autoSaveEnabled && autoSaveMode == AppPreferences.AUTO_SAVE_MODE_ON_TRANSACTION && activeUri != null) {
                                performSave()
                            }
                        },
                        onSavePayee = { repository.savePayee(it) },
                        onSaveCategory = { repository.saveCategory(it) },
                        onSaveScheduled = { repository.saveScheduled(it) },
                        onDismiss = { showTransactionModal = false }
                    )
                }
            }
        }
    }
}