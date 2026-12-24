package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.data.AppTab
import com.example.device.SaathiAccessibilityService
import com.example.device.ensureReminderChannel
import com.example.ui.SaathiViewModel
import com.example.ui.components.AccessibilityGuideScreen
import com.example.ui.components.AppPreviewDialog
import com.example.ui.components.OnboardingGuide
import com.example.ui.components.SafetyConfirmationDialog
import com.example.ui.screens.ControlsScreen
import com.example.ui.screens.HomeVoiceScreen
import com.example.ui.screens.MemoryTasksScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.CardNavy
import com.example.ui.theme.HoloBlueDim
import com.example.ui.theme.SaathiTheme
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.VoidNavy

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE setContent, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        ensureReminderChannel(this)
        enableEdgeToEdge()

        setContent {
            SaathiTheme {
                SaathiAppRoot(activity = this)
            }
        }
    }
}

@Composable
private fun SaathiAppRoot(
    activity: ComponentActivity,
    viewModel: SaathiViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(activity) {
        viewModel.attachActivity(activity)
    }

    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val generatedApps by viewModel.generatedApps.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val orbState by viewModel.orbState.collectAsStateWithLifecycle()
    val streamingText by viewModel.streamingText.collectAsStateWithLifecycle()
    val isProcessing by viewModel.isProcessing.collectAsStateWithLifecycle()
    val pendingConfirmation by viewModel.pendingConfirmation.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val previewApp by viewModel.previewApp.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val torchOn by viewModel.torchOn.collectAsStateWithLifecycle()
    val volumePercent by viewModel.volumePercent.collectAsStateWithLifecycle()
    val brightnessPercent by viewModel.brightnessPercent.collectAsStateWithLifecycle()
    val showAccessibilityGuide by viewModel.showAccessibilityGuide.collectAsStateWithLifecycle()
    val showOnboardingOverride by viewModel.showOnboardingOverride.collectAsStateWithLifecycle()
    val notesFolderPath by viewModel.notesFolderPath.collectAsStateWithLifecycle()
    val permissionNeededEvent by viewModel.permissionNeededEvent.collectAsStateWithLifecycle()

    val partialSpeechText by viewModel.speechController.partialText.collectAsStateWithLifecycle()
    val rmsLevel by viewModel.speechController.rmsLevel.collectAsStateWithLifecycle()
    val a11yConnected by SaathiAccessibilityService.isConnected.collectAsStateWithLifecycle()

    var refreshTick by remember { mutableIntStateOf(0) }
    var lastRequestedPerm by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        refreshTick += 1
        if (granted && lastRequestedPerm == Manifest.permission.RECORD_AUDIO) {
            viewModel.startListeningInternal()
        }
        lastRequestedPerm = null
    }

    val requestPermission: (String) -> Unit = { perm ->
        lastRequestedPerm = perm
        permissionLauncher.launch(perm)
    }

    LaunchedEffect(permissionNeededEvent) {
        val perm = permissionNeededEvent ?: return@LaunchedEffect
        viewModel.clearPermissionNeededEvent()
        requestPermission(perm)
    }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusBanner()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    viewModel.onForegroundChanged(true)
                    viewModel.refreshInstalledApps()
                    refreshTick += 1
                }
                Lifecycle.Event.ON_PAUSE -> {
                    viewModel.onForegroundChanged(false)
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val grantedPermissions = remember(refreshTick) {
        val candidates = buildList {
            add(Manifest.permission.RECORD_AUDIO)
            add(Manifest.permission.CALL_PHONE)
            add(Manifest.permission.SEND_SMS)
            add(Manifest.permission.READ_CONTACTS)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        candidates.filter {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }.toSet()
    }

    val accessibilityEnabled = remember(refreshTick, a11yConnected) {
        a11yConnected || SaathiAccessibilityService.isEnabledInSettings(context)
    }

    val hasMicPermission = Manifest.permission.RECORD_AUDIO in grantedPermissions

    // Show Accessibility explanation screen above everything when requested
    if (showAccessibilityGuide) {
        AccessibilityGuideScreen(
            isEnabled = accessibilityEnabled,
            onOpenSettings = { viewModel.openAccessibilitySettings() },
            onBack = { viewModel.closeAccessibilityGuide() }
        )
        return
    }

    // Show First-time Welcome & Permission Guide
    if (!userProfile.onboardingCompleted || showOnboardingOverride) {
        OnboardingGuide(
            initialName = userProfile.name,
            initialLanguage = userProfile.preferredLanguage,
            grantedPermissions = grantedPermissions,
            accessibilityEnabled = accessibilityEnabled,
            onRequestPermission = requestPermission,
            onOpenAccessibility = { viewModel.openAccessibilityGuide() },
            onSaveProfile = { name, lang ->
                viewModel.updateUserProfile(name, lang, userProfile.interests)
            },
            onFinish = { viewModel.completeOnboarding() }
        )
        return
    }

    // Back button returns to HomeVoice tab from secondary tabs
    BackHandler(enabled = selectedTab != AppTab.HOME) {
        viewModel.selectTab(AppTab.HOME)
    }

    val tabs = AppTab.entries

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidNavy)
    ) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            containerColor = VoidNavy,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    androidx.compose.foundation.layout.Column {
                        com.example.ui.components.HudHairlineDivider(color = ArcCyan.copy(alpha = 0.35f))
                        NavigationBar(
                            containerColor = VoidNavy,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            tabs.forEach { tab ->
                                val selected = selectedTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = tab.englishHint
                                        )
                                    },
                                    label = { Text(tab.hindiLabel, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = ArcCyan,
                                        selectedTextColor = ArcCyan,
                                        indicatorColor = HoloBlueDim,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                )
                            }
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
                if (useRail) {
                    NavigationRail(
                        containerColor = SurfaceNavy,
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                    ) {
                        tabs.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.englishHint
                                    )
                                },
                                label = { Text(tab.hindiLabel) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ArcCyan,
                                    selectedTextColor = ArcCyan,
                                    indicatorColor = HoloBlueDim
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (selectedTab) {
                        AppTab.HOME -> HomeVoiceScreen(
                            userProfile = userProfile,
                            messages = messages,
                            orbState = orbState,
                            rmsLevel = rmsLevel,
                            partialSpeechText = partialSpeechText,
                            streamingText = streamingText,
                            isProcessing = isProcessing,
                            onOrbClick = {
                                viewModel.onOrbTapped(
                                    hasMicPermission = hasMicPermission,
                                    requestMicPermission = { requestPermission(Manifest.permission.RECORD_AUDIO) }
                                )
                            },
                            onLanguageSelected = { viewModel.setLanguageMode(it) },
                            onToggleHandsFree = { enabled ->
                                viewModel.setHandsFree(
                                    enabled = enabled,
                                    hasMicPermission = hasMicPermission,
                                    requestMicPermission = { requestPermission(Manifest.permission.RECORD_AUDIO) }
                                )
                            },
                            onToggleTts = { viewModel.setTtsEnabled(it) },
                            onSendPrompt = { viewModel.sendUserPrompt(it) },
                            onSpeakMessage = { viewModel.speakMessage(it) },
                            onOpenAppPreview = { title, code ->
                                viewModel.openAppPreview(title, code, fullScreen = false)
                            }
                        )

                        AppTab.CONTROLS -> ControlsScreen(
                            torchOn = torchOn,
                            volumePercent = volumePercent,
                            brightnessPercent = brightnessPercent,
                            accessibilityEnabled = accessibilityEnabled,
                            installedApps = installedApps,
                            onToggleTorch = { viewModel.toggleTorch() },
                            onVolumeAdjust = { viewModel.adjustVolume(it) },
                            onVolumeSlider = { viewModel.updateVolumeSlider(it) },
                            onBrightnessSlider = { viewModel.updateBrightnessSlider(it) },
                            onToggleDnd = { viewModel.toggleDnd() },
                            onOpenSettings = { viewModel.openSettings(it) },
                            onQuickAlarm = { h, m, label -> viewModel.quickAlarm(h, m, label) },
                            onQuickTimer = { s, label -> viewModel.quickTimer(s, label) },
                            onQuickSearch = { viewModel.quickSearch(it) },
                            onQuickMaps = { viewModel.quickMaps(it) },
                            onQuickMedia = { viewModel.quickMedia(it) },
                            onRequestConfirmedAction = { viewModel.requestConfirmedAction(it) },
                            onLaunchApp = { viewModel.launchApp(it) },
                            onOpenAccessibilityGuide = { viewModel.openAccessibilityGuide() }
                        )

                        AppTab.MEMORY -> MemoryTasksScreen(
                            notes = notes,
                            tasks = tasks,
                            reminders = reminders,
                            generatedApps = generatedApps,
                            notesFolderPath = notesFolderPath,
                            onSaveNote = { title, content, id -> viewModel.saveNote(title, content, id) },
                            onRequestDeleteNote = { viewModel.requestDeleteNote(it) },
                            onAddTask = { viewModel.addTask(it) },
                            onToggleTask = { viewModel.toggleTask(it) },
                            onDeleteTask = { viewModel.deleteTask(it) },
                            onAddReminder = { title, millis -> viewModel.addReminder(title, millis) },
                            onToggleReminder = { viewModel.toggleReminder(it) },
                            onDeleteReminder = { viewModel.deleteReminder(it) },
                            onOpenAppPreview = { title, code ->
                                viewModel.openAppPreview(title, code, fullScreen = false)
                            },
                            onDeleteGeneratedApp = { viewModel.deleteGeneratedApp(it) }
                        )

                        AppTab.PROFILE -> ProfileScreen(
                            userProfile = userProfile,
                            grantedPermissions = grantedPermissions,
                            accessibilityEnabled = accessibilityEnabled,
                            onSaveProfile = { name, lang, interests ->
                                viewModel.updateUserProfile(name, lang, interests)
                            },
                            onToggleHandsFree = { enabled ->
                                viewModel.setHandsFree(
                                    enabled = enabled,
                                    hasMicPermission = hasMicPermission,
                                    requestMicPermission = { requestPermission(Manifest.permission.RECORD_AUDIO) }
                                )
                            },
                            onToggleTts = { viewModel.setTtsEnabled(it) },
                            onRequestPermission = requestPermission,
                            onOpenAccessibilityGuide = { viewModel.openAccessibilityGuide() },
                            onClearHistory = { viewModel.clearHistoryConfirmed() },
                            onReplayGuide = { viewModel.replayOnboarding() }
                        )
                    }
                }
            }
        }
    }

    // Safety Confirmation Modal (Calls, SMS, WhatsApp, Delete, Accessibility actions)
    pendingConfirmation?.let { action ->
        SafetyConfirmationDialog(
            action = action,
            onConfirm = { viewModel.confirmPendingAction() },
            onCancel = { viewModel.cancelPendingAction() }
        )
    }

    // Live HTML App Builder Preview Dialog
    previewApp?.let { app ->
        AppPreviewDialog(
            state = app,
            onToggleFullScreen = { viewModel.togglePreviewFullScreen() },
            onDismiss = { viewModel.closeAppPreview() },
            onCopied = {}
        )
    }
}

private fun tabIcon(tab: AppTab, selected: Boolean) = when (tab) {
    AppTab.HOME -> if (selected) Icons.Rounded.GraphicEq else Icons.Outlined.GraphicEq
    AppTab.CONTROLS -> if (selected) Icons.Rounded.Dashboard else Icons.Outlined.Dashboard
    AppTab.MEMORY -> if (selected) Icons.AutoMirrored.Rounded.ListAlt else Icons.AutoMirrored.Outlined.ListAlt
    AppTab.PROFILE -> if (selected) Icons.Rounded.Person else Icons.Outlined.Person
}
