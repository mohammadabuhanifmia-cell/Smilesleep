package com.example

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.SmilesleepViewModel
import com.example.ui.components.AddAudioSheet
import com.example.ui.components.AppDestination
import com.example.ui.components.BedsideClockScreen
import com.example.ui.components.BreathingCoachSheet
import com.example.ui.components.PermissionsSheet
import com.example.ui.components.PersistentMiniPlayer
import com.example.ui.components.SmilesleepBottomBar
import com.example.ui.components.SmilesleepNavRail
import com.example.ui.components.TimerLoopSheet
import com.example.ui.screens.AlarmsScreen
import com.example.ui.screens.CreditsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SoundsScreen
import com.example.ui.screens.SplashLoadingScreen
import com.example.ui.theme.SmilesleepTheme
import com.example.util.PermissionHelper

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SmilesleepRootApp()
        }
    }
}

@Composable
private fun SmilesleepRootApp(
    vm: SmilesleepViewModel = viewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val tracks by vm.tracks.collectAsStateWithLifecycle()
    val presets by vm.mixPresets.collectAsStateWithLifecycle()
    val alarms by vm.alarms.collectAsStateWithLifecycle()
    val sleepLogs by vm.sleepLogs.collectAsStateWithLifecycle()
    val prefs by vm.preferences.collectAsStateWithLifecycle()
    val playback by vm.playback.collectAsStateWithLifecycle()
    val downloadState by vm.downloadState.collectAsStateWithLifecycle()
    val permissions by vm.permissions.collectAsStateWithLifecycle()
    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
    val ytState by vm.ytState.collectAsStateWithLifecycle()
    val snackbarMsg by vm.snackbarMessage.collectAsStateWithLifecycle()
    val downloadedBytes by vm.downloadedBytes.collectAsStateWithLifecycle()
    val isScanning by vm.isScanningDevice.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(AppDestination.HOME) }
    var showTimerSheet by remember { mutableStateOf(false) }
    var showPermissionsSheet by remember { mutableStateOf(false) }
    var showAddAudioSheet by remember { mutableStateOf(false) }
    var showNowPlaying by remember { mutableStateOf(false) }
    var showBreathingSheet by remember { mutableStateOf(false) }
    var showBedsideClock by remember { mutableStateOf(false) }
    var showCredits by remember { mutableStateOf(false) }
    var showSplash by remember { mutableStateOf(true) }

    val favoriteIds = remember(tracks) { tracks.filter { it.isFavorite }.map { it.id }.toSet() }

    val snackbarHostState = remember { SnackbarHostState() }

    // Refresh permissions every time user returns from system settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Snackbar feedback
    LaunchedEffect(snackbarMsg) {
        snackbarMsg?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            vm.clearSnackbar()
        }
    }
    LaunchedEffect(playback.errorMessage) {
        playback.errorMessage?.let { err ->
            snackbarHostState.showSnackbar(err)
            vm.clearPlaybackError()
        }
    }

    // Runtime permission launchers
    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        vm.refreshPermissions()
        if (!granted) {
            vm.showMessage("You can enable notifications anytime in Settings.")
        }
    }

    val audioPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        vm.refreshPermissions()
        if (granted) {
            vm.scanDeviceMusic()
        } else {
            vm.showMessage("Use Pick Files to import individual songs anytime.")
        }
    }

    // Zero-permission SAF multi-audio picker
    val safAudioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        vm.importAudioUris(uris)
    }

    val requestNotifications: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (!PermissionHelper.hasNotificationsPermission(context)) {
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                PermissionHelper.openNotificationSettings(context)
            }
        }
    }
    val requestAudio: () -> Unit = {
        audioPermLauncher.launch(PermissionHelper.audioPermissionName())
    }
    val requestExactAlarm: () -> Unit = {
        PermissionHelper.openExactAlarmSettings(context)
    }
    val requestBattery: () -> Unit = {
        PermissionHelper.requestIgnoreBatteryOptimizations(context)
    }

    // Back handler returns secondary tabs cleanly to Home
    if (currentTab != AppDestination.HOME) {
        BackHandler { currentTab = AppDestination.HOME }
    }

    val nextAlarm = remember(alarms) { vm.nextEnabledAlarm() }
    val ringtones = remember(tracks) { vm.loadAvailableRingtones() }

    SmilesleepTheme(themeMode = prefs.themeMode) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        Column {
                            PersistentMiniPlayer(
                                snapshot = playback,
                                onTogglePlayPause = { vm.togglePlayPause() },
                                onStop = { vm.closePlayer() },
                                onOpenTimerSheet = { showNowPlaying = true },
                            )
                            SmilesleepBottomBar(
                                current = currentTab,
                                hasPermissionAlert = !permissions.allCriticalReady,
                                hasEnabledAlarm = nextAlarm != null,
                                onNavigate = { currentTab = it },
                            )
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useRail) {
                        SmilesleepNavRail(
                            current = currentTab,
                            hasPermissionAlert = !permissions.allCriticalReady,
                            onNavigate = { currentTab = it },
                        )
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        when (currentTab) {
                            AppDestination.HOME -> HomeScreen(
                                playback = playback,
                                preferences = prefs,
                                permissions = permissions,
                                nextAlarm = nextAlarm,
                                tracks = tracks,
                                recentLogs = sleepLogs,
                                searchQuery = searchQuery,
                                onSearchQueryChange = vm::setSearchQuery,
                                onSelectTheme = vm::setThemeMode,
                                onOpenPermissions = { showPermissionsSheet = true },
                                onTogglePlayPause = vm::togglePlayPause,
                                onOpenTimerSheet = { showTimerSheet = true },
                                onGoToLibrary = { currentTab = AppDestination.LIBRARY },
                                onGoToSounds = { currentTab = AppDestination.SOUNDS },
                                onGoToAlarms = { currentTab = AppDestination.ALARMS },
                                onOpenBreathing = { showBreathingSheet = true },
                                onOpenBedsideClock = { showBedsideClock = true },
                                onOpenCredits = { showCredits = true },
                                onPlayTrack = { track ->
                                    vm.playTrack(track)
                                    showNowPlaying = true
                                },
                                onQuickStartAmbient = { id, level -> vm.toggleAmbientSound(id, level) },
                            )

                            AppDestination.LIBRARY -> LibraryScreen(
                                tracks = tracks,
                                playback = playback,
                                downloadState = downloadState,
                                audioPermissionGranted = permissions.audioLibraryGranted,
                                isScanning = isScanning,
                                searchQuery = searchQuery,
                                onSearchQueryChange = vm::setSearchQuery,
                                onRequestAudioPermission = requestAudio,
                                onScanDeviceMusic = vm::scanDeviceMusic,
                                onPickSafFiles = { safAudioPicker.launch(arrayOf("audio/*")) },
                                onOpenAddSheet = { showAddAudioSheet = true },
                                onPlayTrack = { track ->
                                    vm.playTrack(track)
                                    if (track.isPlayableInApp) showNowPlaying = true
                                },
                                onOpenExternal = vm::openExternalUrl,
                                onToggleFavorite = vm::toggleFavorite,
                                onDeleteTrack = vm::deleteTrack,
                                onCancelDownload = vm::cancelDownload,
                                onClearDownloadError = vm::clearDownloadError,
                            )

                            AppDestination.SOUNDS -> SoundsScreen(
                                playback = playback,
                                presets = presets,
                                onToggleSound = vm::toggleAmbientSound,
                                onSetSoundLevel = vm::setAmbientLevel,
                                onSetMusicVolume = vm::setMusicVolume,
                                onApplyPreset = vm::applyMixPreset,
                                onSavePreset = vm::saveCurrentMixPreset,
                                onDeletePreset = vm::deleteMixPreset,
                                onClearAllAmbient = vm::clearAllAmbient,
                            )

                            AppDestination.ALARMS -> AlarmsScreen(
                                alarms = alarms,
                                exactAlarmGranted = permissions.exactAlarmGranted,
                                notificationsGranted = permissions.notificationsGranted,
                                availableRingtones = ringtones,
                                onRequestExactAlarm = requestExactAlarm,
                                onRequestNotifications = requestNotifications,
                                onSaveAlarm = vm::saveAlarm,
                                onToggleAlarm = vm::toggleAlarmEnabled,
                                onDeleteAlarm = vm::deleteAlarm,
                                onTestAlarm = vm::testAlarmRingNow,
                                onOpenSleepTimerSheet = { showTimerSheet = true },
                            )

                            AppDestination.SETTINGS -> SettingsScreen(
                                preferences = prefs,
                                permissions = permissions,
                                downloadedBytes = downloadedBytes,
                                onSetThemeMode = vm::setThemeMode,
                                onSetDefaultTimerMinutes = vm::setDefaultTimerMinutes,
                                onSetDefaultFadeOutSeconds = vm::setDefaultFadeOutSeconds,
                                onSetPauseOnCall = vm::setPauseOnCall,
                                onRequestNotifications = requestNotifications,
                                onRequestAudio = requestAudio,
                                onRequestExactAlarm = requestExactAlarm,
                                onRequestBattery = requestBattery,
                                onClearDownloads = vm::clearAllDownloads,
                                onOpenCredits = { showCredits = true },
                            )
                        }

                        if (useRail) {
                            PersistentMiniPlayer(
                                snapshot = playback,
                                onTogglePlayPause = { vm.togglePlayPause() },
                                onStop = { vm.closePlayer() },
                                onOpenTimerSheet = { showNowPlaying = true },
                                modifier = Modifier.align(Alignment.BottomCenter),
                            )
                        }
                    }
                }
            }

            // Full-screen Expandable Now Playing Player
            AnimatedVisibility(
                visible = showNowPlaying,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            ) {
                NowPlayingScreen(
                    snapshot = playback,
                    favoriteTrackIds = favoriteIds,
                    onDismiss = { showNowPlaying = false },
                    onTogglePlayPause = vm::togglePlayPause,
                    onPrevious = vm::previousTrack,
                    onNext = vm::nextTrack,
                    onSeekTo = vm::seekTo,
                    onCycleLoopMode = vm::cycleLoopMode,
                    onClosePlayer = vm::closePlayer,
                    onCompleteSleep = vm::completeSleepSession,
                    onToggleFavorite = vm::toggleFavorite,
                    onSetMusicVolume = vm::setMusicVolume,
                    onSetAmbientLevel = vm::setAmbientLevel,
                    onToggleAmbient = vm::toggleAmbientSound,
                    onPlayTrack = vm::playTrack,
                    onOpenTimerSheet = { showTimerSheet = true },
                    onOpenBreathing = { showBreathingSheet = true },
                    onOpenBedsideClock = { showBedsideClock = true },
                    onOpenSoundsTab = { currentTab = AppDestination.SOUNDS },
                    onOpenAlarmsTab = { currentTab = AppDestination.ALARMS },
                )
            }

            // Ultra-dim Bedside Nightstand Clock Overlay
            AnimatedVisibility(
                visible = showBedsideClock,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                BedsideClockScreen(
                    snapshot = playback,
                    onTogglePlayPause = vm::togglePlayPause,
                    onDismiss = { showBedsideClock = false },
                )
            }

            // Credits & Creator Overlay
            AnimatedVisibility(
                visible = showCredits,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            ) {
                CreditsScreen(
                    onOpenPortfolio = vm::openExternalUrl,
                    onEmailClick = { email ->
                        runCatching {
                            val intent = Intent(Intent.ACTION_SENDTO).apply {
                                data = Uri.parse("mailto:$email")
                                putExtra(Intent.EXTRA_SUBJECT, "Smilesleep App — Questions / Feedback")
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        }.onFailure {
                            vm.showMessage("No email app found. Copy $email instead.")
                        }
                    },
                    onCopyEmail = { email ->
                        vm.showMessage("Copied $email")
                    },
                    onDismiss = { showCredits = false },
                )
            }

            // Pure Illustrated Animated Launch Splash Screen
            AnimatedVisibility(
                visible = showSplash,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                SplashLoadingScreen(onFinished = { showSplash = false })
            }
        }

        if (showBreathingSheet) {
            BreathingCoachSheet(onDismiss = { showBreathingSheet = false })
        }

        if (showTimerSheet) {
            TimerLoopSheet(
                playback = playback,
                preferences = prefs,
                onDismiss = { showTimerSheet = false },
                onStartTimer = { min, fade, wake -> vm.startSleepTimer(min, fade, wake) },
                onCancelTimer = vm::cancelSleepTimer,
                onSelectLoopMode = vm::setLoopMode,
            )
        }

        if (showPermissionsSheet) {
            PermissionsSheet(
                permissions = permissions,
                onDismiss = { showPermissionsSheet = false },
                onRequestNotifications = requestNotifications,
                onRequestAudio = requestAudio,
                onRequestExactAlarm = requestExactAlarm,
                onRequestBattery = requestBattery,
            )
        }

        if (showAddAudioSheet) {
            AddAudioSheet(
                ytState = ytState,
                audioPermissionGranted = permissions.audioLibraryGranted,
                onDismiss = { showAddAudioSheet = false },
                onPickFiles = { safAudioPicker.launch(arrayOf("audio/*")) },
                onScanDevice = vm::scanDeviceMusic,
                onRequestAudioPermission = requestAudio,
                onLookupYouTube = vm::lookupYouTubeUrl,
                onSaveYouTube = vm::saveYouTubeBookmark,
                onClearYouTube = vm::clearYouTubePreview,
                onStreamDirectUrl = vm::addStreamAudio,
                onDownloadDirectUrl = { url, title, thumb -> vm.downloadDirectAudio(url, title, thumb) },
            )
        }
    }
}
