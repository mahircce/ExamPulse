package com.example

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.alarm.ExamAlarmScheduler
import com.example.alarm.NotificationChannels
import com.example.ui.AppTab
import com.example.ui.ExamRoutineViewModel
import com.example.ui.components.ExamEditorSheet
import com.example.ui.components.FullNotificationPopupDialog
import com.example.ui.components.NotificationInboxSheet
import com.example.ui.screens.AlarmSettingsScreen
import com.example.ui.screens.RoutineHomeScreen
import com.example.ui.screens.UploadRoutineScreen
import com.example.ui.theme.ExamRoutineTheme
import com.example.util.AppStrings
import com.example.util.LocalAppStrings

class MainActivity : ComponentActivity() {

    private var pendingNotificationIdState = mutableLongStateOf(-1L)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        captureNotificationExtra(intent)

        setContent {
            ExamRoutineTheme {
                ExamRoutineRoot(
                    pendingNotificationId = pendingNotificationIdState.longValue,
                    onConsumedPendingNotificationId = { pendingNotificationIdState.longValue = -1L }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureNotificationExtra(intent)
    }

    private fun captureNotificationExtra(intent: Intent?) {
        val id = intent?.getLongExtra(NotificationChannels.EXTRA_OPEN_NOTIFICATION_ID, -1L) ?: -1L
        if (id > 0L) {
            pendingNotificationIdState.longValue = id
        }
    }
}

@Composable
private fun ExamRoutineRoot(
    pendingNotificationId: Long,
    onConsumedPendingNotificationId: () -> Unit,
    viewModel: ExamRoutineViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val alarmScheduler = remember { ExamAlarmScheduler(context) }

    val appStrings = remember(uiState.alarmSettings.language) {
        AppStrings.forLanguage(uiState.alarmSettings.language)
    }

    LaunchedEffect(pendingNotificationId) {
        if (pendingNotificationId > 0L) {
            viewModel.openNotificationPopupById(pendingNotificationId)
            onConsumedPendingNotificationId()
        }
    }

    var hasNotifPermission by remember {
        mutableStateOf(NotificationChannels.hasNotificationPermission(context))
    }
    var hasExactAlarmPermission by remember {
        mutableStateOf(alarmScheduler.canScheduleExactAlarms())
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotifPermission = NotificationChannels.hasNotificationPermission(context)
                hasExactAlarmPermission = alarmScheduler.canScheduleExactAlarms()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    val requestNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            hasNotifPermission = true
        }
    }

    val requestExactAlarmPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
            }
            try {
                context.startActivity(intent)
            } catch (_: Exception) {
                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                })
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    BackHandler(enabled = uiState.selectedTab != AppTab.ROUTINE) {
        viewModel.selectTab(AppTab.ROUTINE)
    }

    CompositionLocalProvider(LocalAppStrings provides appStrings) {
        val navItems = listOf(
            Triple(AppTab.ROUTINE, appStrings.navRoutine, Pair(Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth)),
            Triple(AppTab.UPLOAD, appStrings.navUpload, Pair(Icons.Filled.UploadFile, Icons.Outlined.UploadFile)),
            Triple(AppTab.SETTINGS, appStrings.navSettings, Pair(Icons.Filled.Settings, Icons.Outlined.Settings))
        )

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                floatingActionButton = {
                    if (uiState.selectedTab == AppTab.ROUTINE) {
                        ExtendedFloatingActionButton(
                            onClick = { viewModel.openAddExam() },
                            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                            text = { Text(appStrings.addExamFab) },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.testTag("add_exam_fab")
                        )
                    }
                },
                bottomBar = {
                    if (!useNavigationRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 4.dp
                        ) {
                            navItems.forEach { (tab, label, icons) ->
                                val selected = uiState.selectedTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) icons.first else icons.second,
                                            contentDescription = label
                                        )
                                    },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavigationRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            navItems.forEach { (tab, label, icons) ->
                                val selected = uiState.selectedTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) icons.first else icons.second,
                                            contentDescription = label
                                        )
                                    },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when (uiState.selectedTab) {
                            AppTab.ROUTINE -> RoutineHomeScreen(
                                uiState = uiState,
                                hasNotificationPermission = hasNotifPermission,
                                hasExactAlarmPermission = hasExactAlarmPermission,
                                onRequestNotificationPermission = requestNotificationPermission,
                                onRequestExactAlarmPermission = requestExactAlarmPermission,
                                onSelectFilter = viewModel::selectFilter,
                                onOpenUpload = { viewModel.selectTab(AppTab.UPLOAD) },
                                onOpenInbox = viewModel::openInbox,
                                onAddExam = { viewModel.openAddExam() },
                                onEditExam = viewModel::openEditExam,
                                onDeleteExam = viewModel::deleteExam,
                                onToggleCompleted = viewModel::toggleCompleted,
                                onToggleNightReminder = viewModel::toggleNightReminder,
                                onToggleMorningAlarm = viewModel::toggleMorningAlarm
                            )

                            AppTab.UPLOAD -> UploadRoutineScreen(
                                uiState = uiState,
                                onImportDocumentUri = viewModel::importRoutineDocument,
                                onPasteTextChange = viewModel::updatePasteText,
                                onLoadSample = viewModel::loadSampleRoutine,
                                onParsePastedText = viewModel::parsePastedRoutine,
                                onScanRoutinePhotoUri = viewModel::scanRoutinePhotoUri,
                                onScanSavedPhotoFile = viewModel::scanSavedPhotoFile,
                                onSaveRoutinePhoto = viewModel::saveRoutinePhoto,
                                onDeleteAttachment = viewModel::deleteAttachment,
                                onAddExamFromPhoto = { path -> viewModel.openAddExam(referencePhotoPath = path) },
                                onToggleDraftSelection = viewModel::toggleDraftSelection,
                                onUpdateDraftSubject = viewModel::updateDraftSubject,
                                onEditLastScannedText = viewModel::editLastScannedText,
                                onDismissImportPreview = viewModel::dismissImportPreview,
                                onConfirmImportSelected = viewModel::confirmImportSelected
                            )

                            AppTab.SETTINGS -> AlarmSettingsScreen(
                                settings = uiState.alarmSettings,
                                hasNotificationPermission = hasNotifPermission,
                                hasExactAlarmPermission = hasExactAlarmPermission,
                                onSelectLanguage = viewModel::setLanguage,
                                onRequestNotificationPermission = requestNotificationPermission,
                                onRequestExactAlarmPermission = requestExactAlarmPermission,
                                onUpdateDefaultNightTime = viewModel::updateDefaultNightTime,
                                onUpdateDefaultMorningTime = viewModel::updateDefaultMorningTime,
                                onApplyDefaultsToAllUpcoming = viewModel::applyDefaultsToAllUpcoming,
                                onSelectSystemRingtone = viewModel::selectSystemRingtone,
                                onImportCustomAudio = viewModel::importCustomAlarmAudio,
                                onResetDefaultTone = viewModel::resetAlarmSoundToDefault,
                                onSetSoundEnabled = viewModel::setAlarmSoundEnabled,
                                onSetVibrationEnabled = viewModel::setAlarmVibrationEnabled,
                                onSetSnoozeMinutes = viewModel::setSnoozeMinutes,
                                onTestNightNotification = viewModel::testNightNotification,
                                onTestMorningAlarm = viewModel::testMorningAlarm
                            )
                        }
                    }
                }
            }
        }

        if (uiState.showExamEditor) {
            ExamEditorSheet(
                editingExam = uiState.editingExam,
                defaultSettings = uiState.alarmSettings,
                referencePhotoPath = uiState.referencePhotoPath,
                onDismiss = viewModel::closeExamEditor,
                onSave = viewModel::saveExam
            )
        }

        if (uiState.showInboxSheet) {
            NotificationInboxSheet(
                notifications = uiState.notifications,
                unreadCount = uiState.unreadCount,
                onDismiss = viewModel::closeInbox,
                onOpenNotification = { log -> viewModel.openNotificationPopup(log, markRead = true) },
                onMarkAllRead = viewModel::markAllNotificationsRead,
                onDeleteNotification = viewModel::deleteNotification,
                onClearAll = viewModel::clearAllNotifications
            )
        }

        uiState.activePopupNotification?.let { popup ->
            FullNotificationPopupDialog(
                notification = popup,
                onDismiss = viewModel::dismissNotificationPopup,
                onOpenInbox = if (!uiState.showInboxSheet) {
                    {
                        viewModel.dismissNotificationPopup()
                        viewModel.openInbox()
                    }
                } else null
            )
        }
    }
}
