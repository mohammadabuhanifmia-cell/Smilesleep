package com.example

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import com.example.ads.RewardedAdManager
import com.example.ui.SmilesleepViewModel
import com.example.ui.components.AddAudioSheet
import com.example.ui.components.AppDestination
import com.example.ui.components.BedsideClockScreen
import com.example.ui.components.BreathingCoachSheet
import com.example.ui.components.BugReportSheet
import com.example.ui.components.PermissionsSheet
import com.example.ui.components.PersistentMiniPlayer
import com.example.ui.components.SmilesleepBottomBar
import com.example.ui.components.SmilesleepNavRail
import com.example.ui.components.SmilesleepRightDrawer
import com.example.ui.components.SubscriptionSheet
import com.example.ui.components.TimerLoopSheet
import com.example.ui.components.TopNavSpotlightOverlay
import androidx.compose.ui.geometry.Rect
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.rememberCoroutineScope
import com.example.alarm.ReminderScheduler
import com.example.arena.ArenaNotificationHelper
import com.example.data.NotificationTarget
import com.example.data.SleepStory
import com.example.data.firebase.AuthAttemptResult
import com.example.data.firebase.GoogleAuthHelper
import com.example.ui.components.AppSurveySheet
import com.example.ui.components.AppUpdateFullScreenModal
import com.example.ui.components.AppUpdateTopBanner
import com.example.ui.components.CelebrationPopupDialog
import com.example.ui.components.FriendMemoryDuelOverlay
import com.example.ui.components.HomeServerCheckingSkeletonOverlay
import com.example.ui.components.HomeServerOnboardingModal
import com.example.ui.components.PaymentSuccessOverlay
import com.example.ui.components.ProGiftFlowOverlay
import com.example.ui.components.ProGiftRevealOverlay
import com.example.ui.components.SmilesleepNavButton
import com.example.ui.components.TopFloatingNoticeOverlay
import com.example.ui.components.WhatsNewUpdatedPill
import com.example.update.AppUpdateInstaller
import com.example.update.AppUpdateNotificationHelper
import com.example.update.UpdateDownloadState
import com.example.update.VersionHelper
import com.example.ui.screens.ActiveSleepModeOverlay
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AlarmsScreen
import com.example.ui.screens.AppIconScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatArenaScreen
import com.example.ui.screens.PaymentMethodsOverlay
import com.example.ui.screens.CreditsScreen
import com.example.ui.screens.DreamGuardScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NightlyFeedContent
import com.example.ui.screens.NightlyReaderScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.PrayerAdhanScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SkyLanternsScreen
import com.example.screentime.ScreenTimeTrackerScreen
import com.example.ui.screens.SleepAnalyticsScreen
import com.example.ui.screens.SleepModeScreen
import com.example.ui.screens.SmilesleepAiScreen
import com.example.ui.screens.SoundsScreen
import com.example.ui.screens.SplashLoadingScreen
import com.example.claw.ExploreHubLaunchAction
import com.example.claw.ExploreHubScreen
import com.example.claw.SmileClawInferenceService
import com.example.claw.SmileClawNotificationHelper
import com.example.claw.SmileClawScreen
import com.example.claw.SmileClawShortcutHelper
import com.example.claw.SmileClawViewModel
import com.example.knowledge.ShareKnowledgeScreen
import com.example.knowledge.ShareKnowledgeViewModel
import com.example.ui.theme.SmileTheme
import com.example.ui.theme.SmilesleepTheme
import com.example.util.AppIconManager
import com.example.util.LocalWeatherHelper
import com.example.util.PermissionHelper
import com.example.util.PrayerLocationHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
    private val pendingNavTarget = mutableStateOf<String?>(null)
    private val pendingArenaChatId = mutableStateOf<String?>(null)
    private val pendingFriendDuelId = mutableStateOf<String?>(null)
    private val pendingOpenUpdate = mutableStateOf(false)
    private val pendingOpenSmileClaw = mutableStateOf(false)
    private val pendingSmileClawSessionId = mutableStateOf(-1L)
    private val pendingSmileClawSchedule = mutableStateOf(false)
    private val pendingShortcutPage = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingNavTarget.value = intent?.getStringExtra(ReminderScheduler.EXTRA_OPEN_TARGET)
        pendingArenaChatId.value = intent?.getStringExtra(ArenaNotificationHelper.EXTRA_ARENA_CHAT_ID)
        pendingFriendDuelId.value = intent?.getStringExtra(ArenaNotificationHelper.EXTRA_FRIEND_DUEL_ID)
        pendingOpenUpdate.value = intent?.getBooleanExtra(AppUpdateNotificationHelper.EXTRA_OPEN_APP_UPDATE, false) == true
        pendingOpenSmileClaw.value = intent?.action == SmileClawShortcutHelper.ACTION_OPEN_SMILE_CLAW ||
            intent?.getBooleanExtra(SmileClawNotificationHelper.EXTRA_OPEN_SMILE_CLAW, false) == true
        pendingSmileClawSessionId.value = intent?.getLongExtra(SmileClawNotificationHelper.EXTRA_OPEN_SESSION_ID, -1L) ?: -1L
        pendingSmileClawSchedule.value = intent?.getBooleanExtra(SmileClawNotificationHelper.EXTRA_OPEN_SCHEDULE_TAB, false) == true
        pendingShortcutPage.value = if (intent?.action == SmileClawShortcutHelper.ACTION_OPEN_APP_PAGE) {
            intent.getStringExtra(SmileClawShortcutHelper.EXTRA_SHORTCUT_PAGE)
        } else {
            null
        }
        setContent {
            SmilesleepRootApp(
                pendingNavTarget = pendingNavTarget.value,
                pendingArenaChatId = pendingArenaChatId.value,
                pendingFriendDuelId = pendingFriendDuelId.value,
                pendingOpenUpdate = pendingOpenUpdate.value,
                pendingOpenSmileClaw = pendingOpenSmileClaw.value,
                pendingSmileClawSessionId = pendingSmileClawSessionId.value,
                pendingSmileClawSchedule = pendingSmileClawSchedule.value,
                pendingShortcutPage = pendingShortcutPage.value,
                onConsumedNavTarget = {
                    pendingNavTarget.value = null
                    pendingArenaChatId.value = null
                    pendingFriendDuelId.value = null
                    pendingOpenUpdate.value = false
                    pendingOpenSmileClaw.value = false
                    pendingSmileClawSessionId.value = -1L
                    pendingSmileClawSchedule.value = false
                    pendingShortcutPage.value = null
                },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingNavTarget.value = intent.getStringExtra(ReminderScheduler.EXTRA_OPEN_TARGET)
        pendingArenaChatId.value = intent.getStringExtra(ArenaNotificationHelper.EXTRA_ARENA_CHAT_ID)
        pendingFriendDuelId.value = intent.getStringExtra(ArenaNotificationHelper.EXTRA_FRIEND_DUEL_ID)
        if (intent.getBooleanExtra(AppUpdateNotificationHelper.EXTRA_OPEN_APP_UPDATE, false)) {
            pendingOpenUpdate.value = true
        }
        if (intent.action == SmileClawShortcutHelper.ACTION_OPEN_SMILE_CLAW ||
            intent.getBooleanExtra(SmileClawNotificationHelper.EXTRA_OPEN_SMILE_CLAW, false)
        ) {
            pendingOpenSmileClaw.value = true
            pendingSmileClawSessionId.value = intent.getLongExtra(SmileClawNotificationHelper.EXTRA_OPEN_SESSION_ID, -1L)
            pendingSmileClawSchedule.value = intent.getBooleanExtra(SmileClawNotificationHelper.EXTRA_OPEN_SCHEDULE_TAB, false)
        }
        if (intent.action == SmileClawShortcutHelper.ACTION_OPEN_APP_PAGE) {
            pendingShortcutPage.value = intent.getStringExtra(SmileClawShortcutHelper.EXTRA_SHORTCUT_PAGE)
        }
    }
}

@Composable
private fun SmilesleepRootApp(
    pendingNavTarget: String? = null,
    pendingArenaChatId: String? = null,
    pendingFriendDuelId: String? = null,
    pendingOpenUpdate: Boolean = false,
    pendingOpenSmileClaw: Boolean = false,
    pendingSmileClawSessionId: Long = -1L,
    pendingSmileClawSchedule: Boolean = false,
    pendingShortcutPage: String? = null,
    onConsumedNavTarget: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val vm: SmilesleepViewModel = viewModel()

    var currentUser by remember { mutableStateOf<FirebaseUser?>(runCatching { Firebase.auth.currentUser }.getOrNull()) }
    var enteredAsGuest by remember { mutableStateOf(false) }
    var authBusy by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var showSplash by remember { mutableStateOf(true) }

    DisposableEffect(Unit) {
        val auth = runCatching { Firebase.auth }.getOrNull()
        if (auth == null) {
            onDispose { }
        } else {
            val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                currentUser = firebaseAuth.currentUser
            }
            auth.addAuthStateListener(listener)
            onDispose { auth.removeAuthStateListener(listener) }
        }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            when (val res = GoogleAuthHelper.attemptAutoSignIn(context)) {
                is AuthAttemptResult.Success -> {
                    currentUser = res.user
                    authError = null
                }
                is AuthAttemptResult.Failure -> authError = res.message
                AuthAttemptResult.Cancelled,
                AuthAttemptResult.NoSavedCredential,
                -> Unit
            }
        }
    }

    LaunchedEffect(currentUser?.uid) {
        if (currentUser != null) {
            enteredAsGuest = true
            vm.attachCloudListenersIfSignedIn()
        } else {
            vm.detachCloudListeners()
        }
    }

    val triggerGoogleSignIn: () -> Unit = {
        scope.launch {
            authBusy = true
            authError = null
            when (val res = GoogleAuthHelper.signInInteractive(context)) {
                is AuthAttemptResult.Success -> {
                    currentUser = res.user
                    enteredAsGuest = true
                    authError = null
                    vm.showMessage("Signed in as ${res.user.displayName ?: res.user.email ?: "Google User"}")
                }
                AuthAttemptResult.Cancelled -> Unit
                AuthAttemptResult.NoSavedCredential -> {
                    val msg = "No saved Google account selected. Please try again."
                    authError = msg
                    if (enteredAsGuest) vm.showMessage(msg)
                }
                is AuthAttemptResult.Failure -> {
                    authError = res.message
                    if (enteredAsGuest) vm.showMessage(res.message)
                }
            }
            authBusy = false
        }
    }

    if (currentUser == null && !enteredAsGuest) {
        SmilesleepTheme(themeMode = com.example.ui.theme.ThemeMode.LIGHT) {
            Box(modifier = Modifier.fillMaxSize()) {
                AuthScreen(
                    isLoading = authBusy,
                    errorMessage = authError,
                    onGoogleSignInClick = triggerGoogleSignIn,
                    onContinueAsGuest = {
                        authError = null
                        enteredAsGuest = true
                    },
                )

                AnimatedVisibility(
                    visible = showSplash,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    SplashLoadingScreen(onFinished = { showSplash = false })
                }
            }
        }
    } else {
        SmilesleepMainApp(
            currentUser = currentUser,
            isSigningIn = authBusy,
            vm = vm,
            showSplashInitially = showSplash,
            onSplashFinished = { showSplash = false },
            onSignInClick = triggerGoogleSignIn,
            pendingNavTarget = pendingNavTarget,
            pendingArenaChatId = pendingArenaChatId,
            pendingFriendDuelId = pendingFriendDuelId,
            pendingOpenUpdate = pendingOpenUpdate,
            pendingOpenSmileClaw = pendingOpenSmileClaw,
            pendingSmileClawSessionId = pendingSmileClawSessionId,
            pendingSmileClawSchedule = pendingSmileClawSchedule,
            pendingShortcutPage = pendingShortcutPage,
            onConsumedNavTarget = onConsumedNavTarget,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SmilesleepMainApp(
    currentUser: FirebaseUser?,
    isSigningIn: Boolean = false,
    vm: SmilesleepViewModel,
    showSplashInitially: Boolean,
    onSplashFinished: () -> Unit,
    onSignInClick: () -> Unit,
    pendingNavTarget: String? = null,
    pendingArenaChatId: String? = null,
    pendingFriendDuelId: String? = null,
    pendingOpenUpdate: Boolean = false,
    pendingOpenSmileClaw: Boolean = false,
    pendingSmileClawSessionId: Long = -1L,
    pendingSmileClawSchedule: Boolean = false,
    pendingShortcutPage: String? = null,
    onConsumedNavTarget: () -> Unit = {},
) {
    val clawVm: SmileClawViewModel = viewModel()
    val shareKnowledgeVm: ShareKnowledgeViewModel = viewModel()
    val isSmileClawPinned by clawVm.isSmileClawPinned.collectAsStateWithLifecycle()
    val clawModelStatuses by clawVm.modelVariantsStatus.collectAsStateWithLifecycle()
    val clawActiveModelId by clawVm.activeModelId.collectAsStateWithLifecycle()
    val clawDownloadState by clawVm.downloadState.collectAsStateWithLifecycle()
    val clawEngineState by clawVm.engineState.collectAsStateWithLifecycle()
    val clawIsImporting by clawVm.isImportingModel.collectAsStateWithLifecycle()
    val clawProviderMode by clawVm.providerMode.collectAsStateWithLifecycle()
    val clawOpenRouterModelId by clawVm.openRouterModelId.collectAsStateWithLifecycle()
    val clawOpenRouterKeyInfo by clawVm.openRouterKeyInfo.collectAsStateWithLifecycle()
    val clawIsVerifyingKey by clawVm.isVerifyingOpenRouterKey.collectAsStateWithLifecycle()
    val clawKeyError by clawVm.openRouterKeyError.collectAsStateWithLifecycle()
    LaunchedEffect(currentUser?.uid) {
        clawVm.refreshOpenRouterAccountSync()
    }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val tracks by vm.tracks.collectAsStateWithLifecycle()
    val presets by vm.mixPresets.collectAsStateWithLifecycle()
    val alarms by vm.alarms.collectAsStateWithLifecycle()
    val callReminders by vm.callReminders.collectAsStateWithLifecycle()
    val sleepLogs by vm.sleepLogs.collectAsStateWithLifecycle()
    val notifications by vm.notifications.collectAsStateWithLifecycle()
    val unreadNotifCount by vm.unreadNotificationsCount.collectAsStateWithLifecycle()
    val prefs by vm.preferences.collectAsStateWithLifecycle()
    val playback by vm.playback.collectAsStateWithLifecycle()
    val downloadState by vm.downloadState.collectAsStateWithLifecycle()
    val permissions by vm.permissions.collectAsStateWithLifecycle()
    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
    val ytState by vm.ytState.collectAsStateWithLifecycle()
    val exploreState by vm.exploreState.collectAsStateWithLifecycle()
    val allStories by vm.allStories.collectAsStateWithLifecycle()
    val cloudStories by vm.cloudStories.collectAsStateWithLifecycle()
    val isAdminUser by vm.isAdminUser.collectAsStateWithLifecycle()
    val isPrimaryAdmin by vm.isPrimaryAdmin.collectAsStateWithLifecycle()
    val adminSecurityConfig by vm.adminSecurityConfig.collectAsStateWithLifecycle()
    val adminUnlockLoading by vm.adminUnlockLoading.collectAsStateWithLifecycle()
    val adminUnlockError by vm.adminUnlockError.collectAsStateWithLifecycle()
    val arenaWallpapers by vm.arenaWallpapers.collectAsStateWithLifecycle()
    val adminMessageSearchResults by vm.adminMessageSearchResults.collectAsStateWithLifecycle()
    val adminMessageSearchLoading by vm.adminMessageSearchLoading.collectAsStateWithLifecycle()
    val adminUploadState by vm.adminUploadState.collectAsStateWithLifecycle()
    val adminStoryState by vm.adminStoryState.collectAsStateWithLifecycle()
    val snackbarMsg by vm.snackbarMessage.collectAsStateWithLifecycle()
    val downloadedBytes by vm.downloadedBytes.collectAsStateWithLifecycle()
    val isScanning by vm.isScanningDevice.collectAsStateWithLifecycle()
    val isRefreshing by vm.isRefreshing.collectAsStateWithLifecycle()
    val myRecommendations by vm.myRecommendations.collectAsStateWithLifecycle()
    val allRecommendations by vm.allRecommendations.collectAsStateWithLifecycle()
    val myBugReports by vm.myBugReports.collectAsStateWithLifecycle()
    val allBugReports by vm.allBugReports.collectAsStateWithLifecycle()
    val allUtilityRecommendations by vm.allUtilityRecommendations.collectAsStateWithLifecycle()
    val myCreditOrders by vm.myCreditOrders.collectAsStateWithLifecycle()
    val allCreditOrders by vm.allCreditOrders.collectAsStateWithLifecycle()
    val entitlement by vm.entitlement.collectAsStateWithLifecycle()
    val entitlementLoading by vm.entitlementLoading.collectAsStateWithLifecycle()
    val showSubscriptionSheet by vm.showSubscriptionSheet.collectAsStateWithLifecycle()
    val openSubscriptionFocusCards by vm.openSubscriptionFocusCards.collectAsStateWithLifecycle()
    val subscriptionPromptReason by vm.subscriptionPromptReason.collectAsStateWithLifecycle()
    val celebrationEvent by vm.celebrationEvent.collectAsStateWithLifecycle()
    val receivedProGifts by vm.receivedProGifts.collectAsStateWithLifecycle()
    val sentProGifts by vm.sentProGifts.collectAsStateWithLifecycle()
    val giftSending by vm.giftSending.collectAsStateWithLifecycle()
    val showGiftFlow by vm.showGiftFlow.collectAsStateWithLifecycle()
    val activeGiftFlowRecipient by vm.activeGiftFlowRecipient.collectAsStateWithLifecycle()
    val activeRevealGift by vm.activeRevealGift.collectAsStateWithLifecycle()
    val paymentSuccessState by vm.paymentSuccessState.collectAsStateWithLifecycle()
    val walletCard by vm.walletCard.collectAsStateWithLifecycle()
    val walletTransactions by vm.walletTransactions.collectAsStateWithLifecycle()
    val savedPaymentCards by vm.savedPaymentCards.collectAsStateWithLifecycle()
    val walletBusy by vm.walletBusy.collectAsStateWithLifecycle()
    val showPaymentMethods by vm.showPaymentMethods.collectAsStateWithLifecycle()
    val cityCatalogLoadingCountry by vm.cityCatalogLoadingCountry.collectAsStateWithLifecycle()
    val cityCatalogError by vm.cityCatalogError.collectAsStateWithLifecycle()
    val cityTravelArrivalBanner by vm.cityTravelArrivalBanner.collectAsStateWithLifecycle()
    val travelBusy by vm.travelBusy.collectAsStateWithLifecycle()
    val aiTasks by vm.aiTasks.collectAsStateWithLifecycle()
    val aiMessages by vm.aiMessages.collectAsStateWithLifecycle()
    val aiBusy by vm.aiBusy.collectAsStateWithLifecycle()
    val mediaVolumePercent by vm.mediaVolumePercent.collectAsStateWithLifecycle()
    val todaySleepMinutes by vm.todaySleepMinutes.collectAsStateWithLifecycle()
    val avgSleepMinutes by vm.avgSleepMinutes.collectAsStateWithLifecycle()
    val arenaProfileLoaded by vm.arenaProfileLoaded.collectAsStateWithLifecycle()
    val arenaProfile by vm.arenaProfile.collectAsStateWithLifecycle()
    val arenaContacts by vm.arenaContacts.collectAsStateWithLifecycle()
    val arenaEvents by vm.arenaEvents.collectAsStateWithLifecycle()
    val arenaCosmetics by vm.arenaCosmetics.collectAsStateWithLifecycle()
    val arenaCosmeticsLoaded by vm.arenaCosmeticsLoaded.collectAsStateWithLifecycle()
    val ownedCosmeticIds by vm.ownedCosmeticIds.collectAsStateWithLifecycle()
    val arenaDirectory by vm.arenaDirectory.collectAsStateWithLifecycle()
    val arenaDirectoryLoaded by vm.arenaDirectoryLoaded.collectAsStateWithLifecycle()
    val peerProfilesCache by vm.peerProfilesCache.collectAsStateWithLifecycle()
    val homeBanners by vm.homeBanners.collectAsStateWithLifecycle()
    val homeBannersLoaded by vm.homeBannersLoaded.collectAsStateWithLifecycle()
    val advertisements by vm.advertisements.collectAsStateWithLifecycle()
    val roboBroadcasts by vm.roboBroadcasts.collectAsStateWithLifecycle()
    val adminTargetedNotifications by vm.adminTargetedNotifications.collectAsStateWithLifecycle()
    val paymentControls by vm.paymentControls.collectAsStateWithLifecycle()
    val xpHistory by vm.xpHistory.collectAsStateWithLifecycle()
    val joinedEventIds by vm.joinedEventIds.collectAsStateWithLifecycle()
    val countryMemberCounts by vm.countryMemberCounts.collectAsStateWithLifecycle()
    val effectiveHomeServerCode by vm.effectiveHomeServerCode.collectAsStateWithLifecycle()
    val activeLoungeCountryCode by vm.activeLoungeCountryCode.collectAsStateWithLifecycle()
    val activeLoungeChatId by vm.activeLoungeChatId.collectAsStateWithLifecycle()
    val activeLoungeTitle by vm.activeLoungeTitle.collectAsStateWithLifecycle()
    val arenaGlobalRoom by vm.arenaGlobalRoom.collectAsStateWithLifecycle()
    val arenaDmRooms by vm.arenaDmRooms.collectAsStateWithLifecycle()
    val activeArenaChatId by vm.activeArenaChatId.collectAsStateWithLifecycle()
    val activeArenaRoomTitle by vm.activeArenaRoomTitle.collectAsStateWithLifecycle()
    val activeArenaMemberUids by vm.activeArenaMemberUids.collectAsStateWithLifecycle()
    val activeArenaMessages by vm.activeArenaMessages.collectAsStateWithLifecycle()
    val arenaOutbox by vm.arenaOutbox.collectAsStateWithLifecycle()
    val isDeviceOnline by vm.isDeviceOnline.collectAsStateWithLifecycle()
    val arenaBusy by vm.arenaBusy.collectAsStateWithLifecycle()
    val dreamGuardStats by vm.dreamGuardStats.collectAsStateWithLifecycle()
    val followingUids by vm.followingUids.collectAsStateWithLifecycle()
    val followCountsByUid by vm.followCountsByUid.collectAsStateWithLifecycle()
    val activeEventRoom by vm.activeEventRoom.collectAsStateWithLifecycle()
    val activeArenaRoom by vm.activeArenaRoom.collectAsStateWithLifecycle()
    val isActiveChatLoading by vm.isActiveChatLoading.collectAsStateWithLifecycle()
    val arenaUnreadCountsByChat by vm.arenaUnreadCountsByChat.collectAsStateWithLifecycle()
    val totalArenaUnreadCount by vm.totalArenaUnreadCount.collectAsStateWithLifecycle()
    val allSafetyReports by vm.arenaSafetyReports.collectAsStateWithLifecycle()
    val suspendedProfiles by vm.suspendedProfiles.collectAsStateWithLifecycle()
    val friendDuels by vm.friendDuels.collectAsStateWithLifecycle()
    val activeFriendDuelId by vm.activeFriendDuelId.collectAsStateWithLifecycle()
    val arenaBlockedUsers by vm.arenaBlockedUsers.collectAsStateWithLifecycle()
    val activeAppUpdate by vm.activeAppUpdate.collectAsStateWithLifecycle()
    val appUpdateHistory by vm.appUpdateHistory.collectAsStateWithLifecycle()
    val githubReleases by vm.githubReleases.collectAsStateWithLifecycle()
    val githubReleasesLoading by vm.githubReleasesLoading.collectAsStateWithLifecycle()
    val githubReleasesError by vm.githubReleasesError.collectAsStateWithLifecycle()
    val updateDownloadState by vm.updateDownloadState.collectAsStateWithLifecycle()
    val showAppUpdateModal by vm.showAppUpdateModal.collectAsStateWithLifecycle()
    val whatsNewVersionLabel by vm.whatsNewVersionLabel.collectAsStateWithLifecycle()
    val userSurveys by vm.userSurveys.collectAsStateWithLifecycle()
    val showAppSurvey by vm.showAppSurvey.collectAsStateWithLifecycle()
    val activeRingingAlarm by com.example.alarm.AlarmRingingService.activeAlarmState.collectAsStateWithLifecycle()
    var canInstallPackages by remember {
        mutableStateOf(AppUpdateInstaller.canRequestPackageInstalls(context))
    }
    val hasUpdateAvailable = remember(activeAppUpdate) {
        val upd = activeAppUpdate
        upd != null && upd.isValidForDelivery() &&
            VersionHelper.isNewerThanInstalled(upd.versionCode, upd.versionName.ifBlank { upd.releaseTag })
    }

    LaunchedEffect(pendingOpenUpdate) {
        if (pendingOpenUpdate) {
            vm.openAppUpdateModal()
            onConsumedNavTarget()
        }
    }

    var currentTab by remember { mutableStateOf(AppDestination.HOME) }
    var exploreSection by remember { mutableIntStateOf(0) } // 0 = Audio Tracks, 1 = Library
    var librarySubTab by remember { mutableIntStateOf(0) } // 0 = My Music, 1 = Sleep Sounds
    var activeReaderStory by remember { mutableStateOf<SleepStory?>(null) }
    var showTimerSheet by remember { mutableStateOf(false) }
    var showPermissionsSheet by remember { mutableStateOf(false) }
    var showNotifications by remember { mutableStateOf(false) }
    var showAddAudioSheet by remember { mutableStateOf(false) }
    var showBugReportSheet by remember { mutableStateOf(false) }
    var showNowPlaying by remember { mutableStateOf(false) }
    var showBreathingSheet by remember { mutableStateOf(false) }
    var showBedsideClock by remember { mutableStateOf(false) }
    var showCredits by remember { mutableStateOf(false) }
    var showAdmin by remember { mutableStateOf(false) }
    var showAiAssistant by remember { mutableStateOf(false) }
    var showExploreHub by remember { mutableStateOf(false) }
    var showShareKnowledge by remember { mutableStateOf(false) }
    var showSmartControls by remember { mutableStateOf(false) }
    var showSmileClaw by remember { mutableStateOf(false) }
    var smileClawLaunchAction by remember { mutableStateOf(ExploreHubLaunchAction.SMILE_CLAW_CHAT) }
    var smileClawOpenSchedule by remember { mutableStateOf(false) }
    var openSettingsOfflineAi by remember { mutableStateOf(false) }
    var showPrayerAdhan by remember { mutableStateOf(false) }
    var showRightNavDrawer by remember { mutableStateOf(false) }
    var showDreamGuard by remember { mutableStateOf(false) }
    var showSleepAnalytics by remember { mutableStateOf(false) }
    var showScreenTime by remember { mutableStateOf(false) }
    var showSleepMode by remember { mutableStateOf(false) }
    var showSkyLanterns by remember { mutableStateOf(false) }
    var showServerSwitcher by remember { mutableStateOf(false) }
    var showCityTravel by remember { mutableStateOf(false) }
    var openCityTravelJourneyInitially by remember { mutableStateOf(false) }
    var showAppIcons by remember { mutableStateOf(false) }
    var activeAppIcon by remember { mutableStateOf(AppIconManager.getActiveIcon(context)) }
    var localWeather by remember { mutableStateOf(LocalWeatherHelper.readCached(context)) }
    var weatherLoading by remember { mutableStateOf(false) }
    var hasWeatherLocationPerm by remember {
        mutableStateOf(PrayerLocationHelper.hasLocationPermission(context))
    }

    fun triggerWeatherRefresh(force: Boolean) {
        if (weatherLoading) return
        scope.launch {
            weatherLoading = true
            try {
                LocalWeatherHelper.fetchLocalWeather(
                    context = context,
                    fallbackLat = prefs.prayerLatitude,
                    fallbackLon = prefs.prayerLongitude,
                    fallbackCity = prefs.prayerCityName,
                    forceRefresh = force,
                ).onSuccess { fetched ->
                    localWeather = fetched
                }.onFailure { err ->
                    if (force) {
                        vm.showMessage(err.message ?: "Could not refresh weather right now.")
                    }
                }
            } finally {
                weatherLoading = false
            }
        }
    }

    val weatherLocationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasWeatherLocationPerm = PrayerLocationHelper.hasLocationPermission(context)
        if (granted) {
            triggerWeatherRefresh(force = true)
        } else {
            vm.showMessage("Location permission denied — showing saved location weather if available.")
        }
    }

    val isDetectingPrayerLocation by vm.prayerDetectingLocation.collectAsStateWithLifecycle()
    val prayerPreviewReciterId by vm.prayerPreviewReciterId.collectAsStateWithLifecycle()
    val prayerCachingReciterId by vm.prayerCachingReciterId.collectAsStateWithLifecycle()
    val adhanCacheVersion by vm.adhanCacheVersion.collectAsStateWithLifecycle()
    var dismissLowVolBanner by remember { mutableStateOf(false) }
    var dismissOfflineBanner by remember { mutableStateOf(false) }
    var showSplash by remember { mutableStateOf(showSplashInitially) }
    var navButtonBounds by remember { mutableStateOf<Rect?>(null) }
    var openNavMenuTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(isDeviceOnline) {
        if (isDeviceOnline) dismissOfflineBanner = false
    }

    LaunchedEffect(Unit) {
        RewardedAdManager.ensureInitialized(context)
        triggerWeatherRefresh(force = false)
    }

    // Safely revert Pro launcher icon to Classic only when Pro status is fully settled & inactive.
    LaunchedEffect(
        currentUser?.uid,
        isDeviceOnline,
        entitlementLoading,
        entitlement.isProActive(),
    ) {
        val reverted = AppIconManager.revertIfProExpired(
            context = context,
            isSignedIn = currentUser != null,
            isOnline = isDeviceOnline,
            isEntitlementLoading = entitlementLoading,
            isProActive = entitlement.isProActive(),
        )
        if (reverted) {
            activeAppIcon = AppIconManager.getActiveIcon(context)
            vm.showMessage("Pro expired — app icon reset to Classic.")
        }
    }

    // Keep system media volume indicator accurate while playing
    LaunchedEffect(playback.isPlaying) {
        vm.refreshMediaVolume()
        if (playback.isPlaying) {
            while (true) {
                delay(1500L)
                vm.refreshMediaVolume()
            }
        }
    }
    LaunchedEffect(mediaVolumePercent) {
        if (mediaVolumePercent > 15) {
            dismissLowVolBanner = false
        }
    }

    LaunchedEffect(pendingNavTarget, pendingArenaChatId, pendingFriendDuelId) {
        if (!pendingNavTarget.isNullOrBlank() || !pendingFriendDuelId.isNullOrBlank()) {
            when (pendingNavTarget?.let { runCatching { NotificationTarget.valueOf(it) }.getOrNull() }) {
                NotificationTarget.SETTINGS -> currentTab = AppDestination.SETTINGS
                NotificationTarget.EXPLORE -> {
                    currentTab = AppDestination.EXPLORE
                    exploreSection = 0
                }
                NotificationTarget.NIGHTLY -> currentTab = AppDestination.NIGHTLY
                NotificationTarget.ALARMS -> currentTab = AppDestination.ALARMS
                NotificationTarget.AI_ASSISTANT -> showAiAssistant = true
                NotificationTarget.RECOMMENDATIONS -> {
                    currentTab = AppDestination.EXPLORE
                    exploreSection = 0
                }
                NotificationTarget.BUG_REPORT -> {
                    currentTab = AppDestination.SETTINGS
                    showBugReportSheet = true
                }
                NotificationTarget.SUBSCRIPTION -> vm.triggerSubscriptionPrompt(null)
                NotificationTarget.PRO_GIFT -> vm.openGiftRevealForLatestOrByNotification(null)
                NotificationTarget.CHAT_ARENA -> {
                    currentTab = AppDestination.ARENA
                    if (!pendingArenaChatId.isNullOrBlank()) {
                        vm.openArenaChatFromNotification(pendingArenaChatId)
                    }
                }
                NotificationTarget.PRAYER_ADHAN -> showPrayerAdhan = true
                NotificationTarget.SLEEP_ANALYTICS -> showSleepAnalytics = true
                NotificationTarget.SMART_CONTROLS -> {
                    showExploreHub = true
                    showSmartControls = true
                }
                NotificationTarget.SLEEP_MODE -> {
                    showSleepMode = false
                    vm.setSleepModeMinimized(false)
                }
                NotificationTarget.HOME -> currentTab = AppDestination.HOME
                null -> Unit
            }
            if (!pendingFriendDuelId.isNullOrBlank()) {
                currentTab = AppDestination.ARENA
                vm.openFriendDuel(pendingFriendDuelId)
                ArenaNotificationHelper.cancelDuelReminderNotification(context, pendingFriendDuelId)
            }
            onConsumedNavTarget()
        }
    }

    LaunchedEffect(pendingOpenSmileClaw, pendingSmileClawSessionId, pendingSmileClawSchedule) {
        if (pendingOpenSmileClaw) {
            if (pendingSmileClawSessionId > 0L) {
                clawVm.openSession(pendingSmileClawSessionId)
            }
            smileClawOpenSchedule = pendingSmileClawSchedule
            smileClawLaunchAction = if (pendingSmileClawSchedule) {
                ExploreHubLaunchAction.SMILE_CLAW_SCHEDULE_NOTES
            } else {
                ExploreHubLaunchAction.SMILE_CLAW_CHAT
            }
            showSmileClaw = true
            onConsumedNavTarget()
        }
    }

    LaunchedEffect(pendingShortcutPage) {
        when (pendingShortcutPage) {
            "explore_hub" -> {
                showExploreHub = true
                onConsumedNavTarget()
            }
            "smart_controls", "double_tap", "focus_mode", "app_lock", "vault" -> {
                showExploreHub = true
                showSmartControls = true
                onConsumedNavTarget()
            }
        }
    }

    val favoriteIds = remember(tracks, exploreState.tracks, exploreState.favoriteIds) {
        val localFavs = tracks.filter { it.isFavorite }.map { it.id }
        val exploreFavs = exploreState.tracks
            .filter { it.id in exploreState.favoriteIds }
            .map { it.toPlayableTrackEntity().id }
        (localFavs + exploreFavs).toSet()
    }

    var activeNoticeMessage by remember { mutableStateOf<String?>(null) }
    var activeNoticeKey by remember { mutableIntStateOf(0) }

    // Refresh permissions, volume & online/offline presence on foreground/background transitions
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    vm.refreshNetworkConnectivityState()
                    vm.setAppForegroundState(true)
                    SmileClawInferenceService.isAppInForeground = true
                }
                Lifecycle.Event.ON_RESUME -> {
                    vm.refreshNetworkConnectivityState()
                    vm.refreshPermissions()
                    vm.refreshMediaVolume()
                    vm.evaluateSleepActivityOnResume()
                    vm.setAppForegroundState(true)
                    SmileClawInferenceService.isAppInForeground = true
                    canInstallPackages = AppUpdateInstaller.canRequestPackageInstalls(context)
                    com.example.smartcontrols.SmartControlsService.syncFromPrefs(context)
                }
                Lifecycle.Event.ON_STOP -> {
                    vm.setAppForegroundState(false)
                    SmileClawInferenceService.isAppInForeground = false
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Floating top swipeable notice feedback (renders cleanly above all dialogs & popups)
    LaunchedEffect(snackbarMsg) {
        snackbarMsg?.let { msg ->
            activeNoticeMessage = msg
            activeNoticeKey++
            vm.clearSnackbar()
        }
    }
    LaunchedEffect(playback.errorMessage) {
        playback.errorMessage?.let { err ->
            activeNoticeMessage = err
            activeNoticeKey++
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
            vm.showMessage("Audio access denied. Open Settings to allow or use Pick Files.")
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
        if (!PermissionHelper.hasAudioPermission(context)) {
            audioPermLauncher.launch(PermissionHelper.audioPermissionName())
        } else {
            vm.scanDeviceMusic()
        }
    }
    val requestExactAlarm: () -> Unit = {
        PermissionHelper.openExactAlarmSettings(context)
    }
    val requestBattery: () -> Unit = {
        PermissionHelper.requestIgnoreBatteryOptimizations(context)
    }

    // Back handler returns cleanly from Arena chat -> Arena hub -> Home
    val inArenaConversation = currentTab == AppDestination.ARENA && activeArenaChatId != null
    if (currentTab != AppDestination.HOME && !inArenaConversation) {
        BackHandler { currentTab = AppDestination.HOME }
    }

    val nextAlarm = remember(alarms) { vm.nextEnabledAlarm() }
    val ringtones = remember(tracks) { vm.loadAvailableRingtones() }

    SmilesleepTheme(
        themeMode = prefs.themeMode,
        paletteId = prefs.proPaletteId,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = if (inArenaConversation) {
                    WindowInsets.safeDrawing.exclude(WindowInsets.ime)
                } else {
                    WindowInsets.safeDrawing
                },
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    if (!useRail && !inArenaConversation) {
                        Column {
                            AnimatedVisibility(
                                visible = playback.isPlaying && mediaVolumePercent <= 15 && !dismissLowVolBanner,
                                enter = slideInVertically { it } + fadeIn(),
                                exit = slideOutVertically { it } + fadeOut(),
                            ) {
                                LowVolumeNoticeBanner(
                                    volumePercent = mediaVolumePercent,
                                    onRaise = vm::raiseMediaVolumeToComfortable,
                                    onDismiss = { dismissLowVolBanner = true },
                                )
                            }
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
                                hasArenaAlert = arenaOutbox.isNotEmpty(),
                                arenaUnreadCount = totalArenaUnreadCount,
                                showPinnedSmileClaw = isSmileClawPinned,
                                isSmileClawSelected = showSmileClaw,
                                onOpenSmileClaw = {
                                    smileClawLaunchAction = ExploreHubLaunchAction.SMILE_CLAW_CHAT
                                    smileClawOpenSchedule = false
                                    showSmileClaw = true
                                },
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
                    if (useRail && !inArenaConversation) {
                        SmilesleepNavRail(
                            current = currentTab,
                            hasPermissionAlert = !permissions.allCriticalReady,
                            arenaUnreadCount = totalArenaUnreadCount,
                            showPinnedSmileClaw = isSmileClawPinned,
                            isSmileClawSelected = showSmileClaw,
                            onOpenSmileClaw = {
                                smileClawLaunchAction = ExploreHubLaunchAction.SMILE_CLAW_CHAT
                                smileClawOpenSchedule = false
                                showSmileClaw = true
                            },
                            onNavigate = { currentTab = it },
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        // Active Alarm / Vibration Recovery Banner so user can always see & stop a ringing alarm
                        AnimatedVisibility(
                            visible = activeRingingAlarm != null,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically(),
                        ) {
                            activeRingingAlarm?.let { ringing ->
                                Surface(
                                    color = Color(0xFFDC2626),
                                    contentColor = Color.White,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(context, com.example.alarm.AlarmRingingActivity::class.java).apply {
                                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                                                    },
                                                )
                                            }
                                        }
                                        .testTag("top_active_alarm_banner"),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Alarm,
                                            contentDescription = "Alarm ringing",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Alarm Ringing • ${ringing.label}",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = if (ringing.hasChallenge) "Tap Open to complete wake-up mission" else "Tap Stop to silence sound & vibration",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.85f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        TextButton(
                                            onClick = {
                                                runCatching {
                                                    context.startActivity(
                                                        Intent(context, com.example.alarm.AlarmRingingActivity::class.java).apply {
                                                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                                                        },
                                                    )
                                                }
                                            },
                                            modifier = Modifier.testTag("top_active_alarm_open_btn"),
                                        ) {
                                            Text(
                                                text = "Open",
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        }
                                        if (!ringing.hasChallenge) {
                                            Button(
                                                onClick = { com.example.alarm.AlarmRingingService.stopRinging(context) },
                                                shape = androidx.compose.foundation.shape.RoundedCornerShape(50),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = Color.White,
                                                    contentColor = Color(0xFFDC2626),
                                                ),
                                                modifier = Modifier.testTag("top_active_alarm_stop_btn"),
                                            ) {
                                                Text(
                                                    text = "Stop",
                                                    fontWeight = FontWeight.ExtraBold,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Tiny, non-intrusive dismissible red Wi-Fi offline banner at very top of app
                        AnimatedVisibility(
                            visible = !isDeviceOnline && !dismissOfflineBanner,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically(),
                        ) {
                            Surface(
                                color = Color(0xFFDC2626).copy(alpha = 0.12f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("top_offline_banner"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(34.dp)
                                        .padding(start = 12.dp, end = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WifiOff,
                                        contentDescription = "Offline",
                                        tint = Color(0xFFDC2626),
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "You're offline — check your connection",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color(0xFFDC2626),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(
                                        onClick = { dismissOfflineBanner = true },
                                        modifier = Modifier.testTag("dismiss_offline_banner"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Dismiss offline notice",
                                            tint = Color(0xFFDC2626),
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                }
                            }
                        }

                        // Persistent In-App Update progress / "Complete installing the update" banner
                        AppUpdateTopBanner(
                            downloadState = updateDownloadState,
                            onOpenSheet = vm::openAppUpdateModal,
                            onInstallNow = vm::installDownloadedAppUpdate,
                            onRetry = vm::retryAppUpdateDownload,
                        )

                        // Celebratory "What's New" banner right after upgrading
                        AnimatedVisibility(
                            visible = !whatsNewVersionLabel.isNullOrBlank() && updateDownloadState is UpdateDownloadState.Idle,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically(),
                        ) {
                            whatsNewVersionLabel?.let { lbl ->
                                WhatsNewUpdatedPill(
                                    versionLabel = lbl,
                                    onDismiss = vm::dismissWhatsNewBanner,
                                )
                            }
                        }

                        val visibleTickerAds = remember(advertisements, prefs.dismissedAdIds) {
                            advertisements.filter { it.active && it.id !in prefs.dismissedAdIds }
                        }
                        val openInAppRoute: (String) -> Unit = { rawRoute ->
                            val clean = rawRoute.trim()
                            when {
                                clean.startsWith("https://", ignoreCase = true) || clean.startsWith("http://", ignoreCase = true) -> {
                                    runCatching {
                                        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(clean))
                                        context.startActivity(intent)
                                    }
                                }
                                clean.equals("explore", ignoreCase = true) -> {
                                    currentTab = AppDestination.EXPLORE
                                    exploreSection = 0
                                }
                                clean.equals("arena", ignoreCase = true) -> currentTab = AppDestination.ARENA
                                clean.equals("library", ignoreCase = true) -> {
                                    librarySubTab = 0
                                    exploreSection = 1
                                    currentTab = AppDestination.EXPLORE
                                }
                                clean.equals("alarms", ignoreCase = true) || clean.equals("alarm", ignoreCase = true) -> currentTab = AppDestination.ALARMS
                                clean.equals("prayer", ignoreCase = true) -> showPrayerAdhan = true
                                clean.equals("sleep_mode", ignoreCase = true) -> showSleepMode = true
                                clean.equals("sky_lanterns", ignoreCase = true) -> showSkyLanterns = true
                                clean.equals("dream_guard", ignoreCase = true) -> showDreamGuard = true
                                clean.equals("ai", ignoreCase = true) -> showAiAssistant = true
                                clean.equals("analytics", ignoreCase = true) -> showSleepAnalytics = true
                                clean.equals("explore_hub", ignoreCase = true) -> showExploreHub = true
                                clean.equals("nightly", ignoreCase = true) -> currentTab = AppDestination.NIGHTLY
                                clean.equals("subscription", ignoreCase = true) -> vm.triggerSubscriptionPrompt(null)
                                clean.equals("settings", ignoreCase = true) -> currentTab = AppDestination.SETTINGS
                                clean.equals("travel", ignoreCase = true) -> showCityTravel = true
                                clean.equals("wallet", ignoreCase = true) -> vm.openPaymentMethods()
                                clean.equals("ARENA_EVENTS", ignoreCase = true) -> currentTab = AppDestination.ARENA
                                clean.equals("SETTINGS_UPDATE", ignoreCase = true) -> currentTab = AppDestination.SETTINGS
                                clean.equals("breathing", ignoreCase = true) -> showBreathingSheet = true
                                clean.equals("timer", ignoreCase = true) -> showTimerSheet = true
                                clean.equals("credits", ignoreCase = true) -> showCredits = true
                                else -> {
                                    currentTab = AppDestination.EXPLORE
                                    exploreSection = 0
                                }
                            }
                        }

                        // Persistent Minimized Sleep Mode Return Banner (when hidden via "Hide")
                        AnimatedVisibility(
                            visible = prefs.sleepModeActive && prefs.sleepModeMinimized,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically(),
                        ) {
                            Surface(
                                color = Color(0xFF09090B),
                                contentColor = Color.White,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showSleepMode = false
                                        vm.setSleepModeMinimized(false)
                                    }
                                    .testTag("top_minimized_sleep_banner"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bedtime,
                                        contentDescription = "Sleep Mode Active",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (prefs.sleepModeType == "NAP") "Nap Mode Active" else "Sleep Mode Active",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "Tap Return to view Sleep Status & wake alarms",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.72f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    TextButton(
                                        onClick = {
                                            showSleepMode = false
                                            vm.setSleepModeMinimized(false)
                                        },
                                        modifier = Modifier.testTag("sleep_banner_return_btn"),
                                    ) {
                                        Text(
                                            text = "Return",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                    TextButton(
                                        onClick = { vm.finishSleepModeSession() },
                                        modifier = Modifier.testTag("sleep_banner_wake_btn"),
                                    ) {
                                        Text(
                                            text = "Wake Up",
                                            color = Color.White.copy(alpha = 0.85f),
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            PullToRefreshBox(
                                isRefreshing = isRefreshing,
                                onRefresh = vm::refreshAllData,
                                modifier = Modifier.fillMaxSize(),
                            ) {
                            val resolvedCityName = remember(effectiveHomeServerCode, prefs.travelCurrentCityByCountryJson, prefs.travelCitiesCacheJson) {
                                vm.resolveCurrentCityName(effectiveHomeServerCode, prefs)
                            }
                            val activeCityJourney = remember(prefs.travelActiveJourneyJson) {
                                com.example.data.ActiveCityJourney.fromJsonString(prefs.travelActiveJourneyJson)
                            }
                            LaunchedEffect(effectiveHomeServerCode) {
                                vm.ensureCountryCitiesLoaded(effectiveHomeServerCode)
                                vm.checkAndFinalizeArrivedJourney()
                            }
                            when (currentTab) {
                            AppDestination.HOME -> HomeScreen(
                                playback = playback,
                                preferences = prefs,
                                permissions = permissions,
                                weather = localWeather,
                                onOpenSkyLanterns = { showSkyLanterns = true },
                                onOpenSleepMode = { showSleepMode = true },
                                onOpenExploreHub = { showExploreHub = true },
                                countryMemberCounts = countryMemberCounts,
                                effectiveHomeServerCode = effectiveHomeServerCode,
                                homeCityName = resolvedCityName,
                                activeCityJourney = activeCityJourney,
                                cityArrivalBanner = cityTravelArrivalBanner,
                                onOpenChangeHomeServer = { showServerSwitcher = true },
                                onOpenCityTravel = {
                                    openCityTravelJourneyInitially = false
                                    showCityTravel = true
                                },
                                onOpenActiveJourney = {
                                    openCityTravelJourneyInitially = true
                                    showCityTravel = true
                                },
                                onDismissCityArrivalBanner = vm::dismissCityTravelArrivalBanner,
                                onJourneyArrived = vm::checkAndFinalizeArrivedJourney,
                                onToggleAmbientAtmosphereMusic = vm::setAmbientAtmosphereMusicEnabled,
                                unreadNotificationCount = unreadNotifCount,
                                nextAlarm = nextAlarm,
                                alarms = alarms,
                                exploreTracks = exploreState.tracks,
                                stories = allStories,
                                homeBanners = homeBanners,
                                homeBannersLoaded = homeBannersLoaded,
                                isProActive = entitlement.isProActive(),
                                isSignedIn = currentUser != null,
                                tracks = tracks,
                                recentLogs = sleepLogs,
                                searchQuery = searchQuery,
                                onSearchQueryChange = vm::setSearchQuery,
                                onSelectTheme = vm::setThemeMode,
                                onOpenPermissions = { showNotifications = true },
                                onTogglePlayPause = vm::togglePlayPause,
                                onOpenTimerSheet = { showTimerSheet = true },
                                onGoToLibrary = {
                                    librarySubTab = 0
                                    exploreSection = 1
                                    currentTab = AppDestination.EXPLORE
                                },
                                onGoToSounds = {
                                    librarySubTab = 1
                                    exploreSection = 1
                                    currentTab = AppDestination.EXPLORE
                                },
                                onGoToAlarms = { currentTab = AppDestination.ALARMS },
                                onOpenBreathing = { showBreathingSheet = true },
                                onOpenBedsideClock = { showBedsideClock = true },
                                onOpenCredits = { showCredits = true },
                                onOpenAiAssistant = { showAiAssistant = true },
                                onOpenNightlyReads = {
                                    currentTab = AppDestination.NIGHTLY
                                },
                                onOpenExploreTab = {
                                    currentTab = AppDestination.EXPLORE
                                    exploreSection = 0
                                },
                                onHomeBannerAction = openInAppRoute,
                                advertisements = visibleTickerAds,
                                onDismissAd = vm::dismissAdvertisement,
                                onOpenAdRoute = openInAppRoute,
                                onPlayExploreTrack = { cloudTrack ->
                                    vm.playExploreTrack(cloudTrack)
                                    showNowPlaying = true
                                },
                                onOpenStory = { story ->
                                    activeReaderStory = story
                                    vm.recordStoryReadXp(story)
                                },
                                onOpenSubscription = { vm.triggerSubscriptionPrompt(null) },
                                onSignInClick = onSignInClick,
                                onOpenPrayerAdhan = { showPrayerAdhan = true },
                                openNavMenuTrigger = openNavMenuTrigger,
                                onNavButtonBoundsChanged = { navButtonBounds = it },
                                onOpenNavDrawer = { showRightNavDrawer = true },
                                onPlayTrack = { track ->
                                    vm.playTrack(track)
                                    showNowPlaying = true
                                },
                                onQuickStartAmbient = { id, level -> vm.toggleAmbientSound(id, level) },
                            )

                            AppDestination.EXPLORE -> ExploreScreen(
                                exploreState = exploreState,
                                myRecommendations = myRecommendations,
                                isSignedIn = currentUser != null,
                                activeSection = exploreSection,
                                onSelectSection = { exploreSection = it },
                                librarySubTab = librarySubTab,
                                onSelectLibrarySubTab = { librarySubTab = it },
                                playback = playback,
                                onSignInClick = onSignInClick,
                                onRefresh = { vm.refreshExploreTracks() },
                                onPlayTrack = { cloudTrack ->
                                    vm.playExploreTrack(cloudTrack)
                                    showNowPlaying = true
                                },
                                onDownloadOffline = vm::downloadExploreTrackOffline,
                                onToggleFavorite = vm::toggleExploreFavorite,
                                onSubmitRecommendation = vm::submitRecommendation,
                                isSigningIn = isSigningIn,
                                onOpenNavDrawer = { showRightNavDrawer = true },
                                libraryContent = {
                                    if (librarySubTab == 0) {
                                        LibraryScreen(
                                            tracks = tracks,
                                            playback = playback,
                                            downloadState = downloadState,
                                            audioPermissionGranted = permissions.audioLibraryGranted,
                                            isScanning = isScanning,
                                            searchQuery = searchQuery,
                                            onSearchQueryChange = vm::setSearchQuery,
                                            onRequestAudioPermission = requestAudio,
                                            onOpenAudioSettings = { PermissionHelper.openAppSettings(context) },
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
                                    } else {
                                        SoundsScreen(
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
                                    }
                                },
                            )

                            AppDestination.ARENA -> ChatArenaScreen(
                                isSignedIn = currentUser != null,
                                myUid = currentUser?.uid,
                                myDisplayName = currentUser?.displayName ?: prefs.userDisplayName,
                                isProActive = entitlement.isProActive(),
                                profileLoaded = arenaProfileLoaded,
                                myProfile = arenaProfile,
                                contacts = arenaContacts,
                                events = arenaEvents,
                                globalRoom = arenaGlobalRoom,
                                dmRooms = arenaDmRooms,
                                activeChatId = activeArenaChatId,
                                activeRoomTitle = activeArenaRoomTitle,
                                activeMemberUids = activeArenaMemberUids,
                                activeMessages = activeArenaMessages,
                                outbox = arenaOutbox,
                                wallpaperId = prefs.arenaWallpaperId,
                                isOnline = isDeviceOnline,
                                isBusy = arenaBusy,
                                cosmetics = arenaCosmetics,
                                cosmeticsLoaded = arenaCosmeticsLoaded,
                                ownedCosmeticIds = ownedCosmeticIds,
                                sperxBalance = walletCard?.sperxBalance ?: 0L,
                                onPurchaseCosmetic = vm::purchaseArenaCosmetic,
                                arenaDirectory = arenaDirectory,
                                arenaDirectoryLoaded = arenaDirectoryLoaded,
                                peerProfilesCache = peerProfilesCache,
                                countryMemberCounts = countryMemberCounts,
                                joinedEventIds = joinedEventIds,
                                userXp = prefs.userXp,
                                userLevel = com.example.data.sleepLevelForXp(prefs.userXp),
                                userStreakDays = prefs.userStreakDays,
                                xpHistory = xpHistory,
                                todaySleepMinutes = todaySleepMinutes,
                                avgSleepMinutes = avgSleepMinutes,
                                followCountsByUid = followCountsByUid,
                                onLoadFollowCounts = { uid -> vm.refreshFollowCounts(uid) },
                                isSigningIn = isSigningIn,
                                activeLoungeCountryCode = effectiveHomeServerCode.ifBlank { activeLoungeCountryCode },
                                activeLoungeChatId = com.example.data.arenaLoungeChatIdFor(effectiveHomeServerCode.ifBlank { activeLoungeCountryCode }),
                                activeLoungeTitle = run {
                                    val cc = effectiveHomeServerCode.ifBlank { activeLoungeCountryCode }.uppercase()
                                    if (cc.length == 2) "${com.example.util.CountryCatalog.nameForCode(cc, androidx.compose.ui.platform.LocalContext.current)} Lounge" else activeLoungeTitle
                                },
                                wisdomPromoDismissed = prefs.arenaWisdomPromoDismissed,
                                onDismissWisdomPromo = vm::dismissArenaWisdomPromo,
                                acknowledgedLoungeCountryCode = prefs.acknowledgedLoungeCountryCode,
                                onAcknowledgeLoungeRules = vm::acknowledgeLoungeRules,
                                onSwitchLoungeCountry = vm::switchLoungeCountry,
                                onJoinEvent = vm::joinArenaEvent,
                                activeEventRoom = activeEventRoom,
                                activeArenaRoom = activeArenaRoom,
                                isActiveChatLoading = isActiveChatLoading,
                                unreadCountsByChat = arenaUnreadCountsByChat,
                                isAdminUser = isAdminUser,
                                onEndEvent = vm::endArenaEventChat,
                                onDeleteEndedEvent = { evtId, cid -> vm.deleteEndedArenaEvent(evtId, cid) },
                                onDeleteConversation = { cid -> vm.deleteArenaConversation(cid) },
                                friendDuels = friendDuels,
                                onInviteFriendDuel = vm::inviteFriendToDuel,
                                onOpenFriendDuel = vm::openFriendDuel,
                                onCancelFriendDuel = vm::cancelFriendDuel,
                                onOpenNavDrawer = { showRightNavDrawer = true },
                                onOpenChangeHomeServer = { showServerSwitcher = true },
                                onOpenSendGift = { peer -> vm.openGiftFlow(peer) },
                                onSaveStatus = vm::saveMyArenaStatus,
                                onSignInClick = onSignInClick,
                                onOpenSubscription = { vm.triggerSubscriptionPrompt(null) },
                                onSaveProfile = vm::saveMyArenaProfile,
                                onSaveCosmetics = vm::saveMyArenaCosmetics,
                                onFindMember = vm::findArenaMember,
                                onLoadPeerProfile = vm::loadPeerArenaProfile,
                                onSaveContactNickname = vm::saveArenaContactNickname,
                                onDeleteContact = vm::deleteArenaContact,
                                onOpenChat = vm::openArenaChat,
                                onOpenDmWithProfile = vm::openDmWithProfile,
                                onCloseChat = vm::closeActiveArenaChat,
                                onSendText = { text, replyTo ->
                                    vm.sendArenaMessage(text = text, replyTo = replyTo)
                                },
                                onSendVoice = vm::sendArenaVoiceMessage,
                                onSendSticker = vm::sendArenaStickerMessage,
                                onTypingChanged = vm::updateArenaTyping,
                                blockedUsers = arenaBlockedUsers,
                                onBlockUser = vm::blockArenaUser,
                                onUnblockUser = vm::unblockArenaUser,
                                onReportTarget = { targetUid, targetName, chatId, messageId, messageExcerpt, reason, details ->
                                    vm.submitArenaSafetyReport(
                                        targetUid = targetUid,
                                        targetName = targetName,
                                        chatId = chatId,
                                        messageId = messageId,
                                        messageExcerpt = messageExcerpt,
                                        reason = reason,
                                        details = details,
                                    )
                                },
                                onSendChallenge = { title, reward ->
                                    vm.sendArenaMessage(
                                        text = "Sleep Challenge: $title ($reward)",
                                        challengeTitle = title,
                                        challengeReward = reward,
                                    )
                                },
                                onEditMessage = { msgId, newText, allowEmpty ->
                                    activeArenaChatId?.let { cid ->
                                        vm.editArenaMessage(cid, msgId, newText, allowEmpty = allowEmpty)
                                    }
                                },
                                onForwardMessage = { msg, targetRooms, targetUsers ->
                                    vm.forwardArenaMessageToTargets(msg, targetRooms, targetUsers)
                                },
                                onTrustContact = { profile ->
                                    vm.saveArenaContactNickname(profile, profile.displayName)
                                },
                                autoReplyEnabled = prefs.autoReplyEnabled,
                                autoReplyText = prefs.autoReplyText,
                                autoReplyImageUrl = prefs.autoReplyImageUrl,
                                onSaveAutoResponder = { enabled, message, imageUrl, done ->
                                    vm.saveAutoResponderSettings(enabled, message, imageUrl, done)
                                },
                                onToggleReaction = { msg, emoji ->
                                    activeArenaChatId?.let { cid -> vm.toggleArenaReaction(cid, msg, emoji) }
                                },
                                onDeleteForMe = { msgId ->
                                    activeArenaChatId?.let { cid -> vm.deleteArenaMessageForMe(cid, msgId) }
                                },
                                onDeleteForEveryone = { msgId ->
                                    activeArenaChatId?.let { cid -> vm.deleteArenaMessageForEveryone(cid, msgId) }
                                },
                                onAcceptChallenge = { msg ->
                                    activeArenaChatId?.let { cid -> vm.acceptArenaChallenge(cid, msg) }
                                },
                                onCompleteChallenge = { msg ->
                                    activeArenaChatId?.let { cid -> vm.completeArenaChallenge(cid, msg) }
                                },
                                onSelectWallpaper = { style -> vm.setArenaWallpaperId(style.id) },
                                customWallpaperPath = prefs.customArenaWallpaperPath,
                                cloudWallpapers = arenaWallpapers,
                                onSelectWallpaperId = { pickedId -> vm.setArenaWallpaperId(pickedId) },
                                onPickCustomGalleryUri = { uri -> vm.setCustomArenaWallpaperFromUri(uri) },
                                onShowMessage = vm::showMessage,
                                arenaModBlockUntilMs = prefs.arenaModBlockUntilMs,
                                arenaModPermBlocked = prefs.arenaModPermBlocked,
                                arenaModUnblockRequested = prefs.arenaModUnblockRequested,
                                onRequestUnblock = { vm.requestArenaUnblock() },
                                onOpenAiAssistant = { showAiAssistant = true },
                                onSendMedia = { type, b64, name, mime, size, caption, reply ->
                                    vm.sendArenaMediaMessage(
                                        messageType = type,
                                        mediaBase64 = b64,
                                        mediaName = name,
                                        mediaMime = mime,
                                        mediaSizeBytes = size,
                                        caption = caption,
                                        replyTo = reply,
                                    )
                                },
                                onClearRoboChat = vm::clearRoboPrivateChat,
                                onNavigateToUpdate = {
                                    vm.closeActiveArenaChat()
                                    currentTab = AppDestination.SETTINGS
                                    vm.openAppUpdateModal()
                                },
                                onOpenWisdomHub = {
                                    showShareKnowledge = true
                                },
                            )

                            AppDestination.NIGHTLY -> {
                                val isNight = SmileTheme.colors.isNight
                                val headerBg = if (isNight) Color(0xFF0B0B0D) else Color.White
                                val headerInk = if (isNight) Color.White else Color(0xFF0F0F12)
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(headerBg),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = "Nightly Reads",
                                            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                                            color = headerInk,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                        SmilesleepNavButton(
                                            onClick = { showRightNavDrawer = true },
                                        )
                                    }
                                    Box(modifier = Modifier.weight(1f)) {
                                        NightlyFeedContent(
                                            stories = allStories,
                                            bookmarkedIds = prefs.bookmarkedStoryIds,
                                            isSignedIn = currentUser != null,
                                            onSignInClick = onSignInClick,
                                            onOpenStory = { story ->
                                                activeReaderStory = story
                                                vm.recordStoryReadXp(story)
                                            },
                                            onToggleBookmark = vm::toggleStoryBookmark,
                                            currentUid = currentUser?.uid,
                                            authorsDirectory = arenaDirectory,
                                            isSigningIn = isSigningIn,
                                            followingAuthorUids = followingUids,
                                            followCountsByUid = followCountsByUid,
                                            onLoadAuthorFollowCounts = { uid -> vm.refreshFollowCounts(uid) },
                                            onToggleFollowAuthor = { uid ->
                                                val authorName = arenaDirectory.firstOrNull { it.userId == uid }?.displayName ?: "Author"
                                                vm.toggleFollowAuthor(uid, authorName)
                                            },
                                            onSubmitStory = vm::submitUserStoryWithSilentReview,
                                            onToggleLike = vm::toggleStoryLike,
                                        )
                                    }
                                }
                            }

                            AppDestination.ALARMS -> AlarmsScreen(
                                alarms = alarms,
                                callReminders = callReminders,
                                exactAlarmGranted = permissions.exactAlarmGranted,
                                notificationsGranted = permissions.notificationsGranted,
                                availableRingtones = ringtones,
                                isProActive = entitlement.isProActive(),
                                alarmChallengesJson = prefs.alarmChallengesJson,
                                hasForceClosePin = prefs.alarmForceClosePinHash.isNotBlank() && prefs.alarmForceClosePinSalt.isNotBlank(),
                                alarmVolumePercent = prefs.alarmVolumePercent,
                                onChangeAlarmVolumePercent = vm::setAlarmVolumePercent,
                                onOpenSubscription = {
                                    vm.triggerSubscriptionPrompt(
                                        "Free plan allows up to 2 wake-up alarms. Watch 5 ads to unlock Smilesleep Pro for multi-alarm support!",
                                    )
                                },
                                onOpenCallSubscription = {
                                    vm.triggerSubscriptionPrompt(
                                        "Free plan allows up to 2 Call Reminders. Unlock Smilesleep Pro for unlimited Call Reminders!",
                                    )
                                },
                                onRequestExactAlarm = requestExactAlarm,
                                onRequestNotifications = requestNotifications,
                                onSaveAlarm = vm::saveAlarm,
                                onSaveAlarmWithChallenge = vm::saveAlarmWithChallenge,
                                onToggleAlarm = vm::toggleAlarmEnabled,
                                onDeleteAlarm = vm::deleteAlarm,
                                onTestAlarm = vm::testAlarmRingNow,
                                onSaveCallReminder = vm::saveCallReminder,
                                onToggleCallReminder = vm::toggleCallReminderEnabled,
                                onDeleteCallReminder = vm::deleteCallReminder,
                                onTestCallReminder = vm::testCallReminderNow,
                                onOpenSleepTimerSheet = { showTimerSheet = true },
                                onOpenNavDrawer = { showRightNavDrawer = true },
                            )

                            AppDestination.SETTINGS -> {
                                var isSigningOut by remember { mutableStateOf(false) }
                                SettingsScreen(
                                    preferences = prefs,
                                    permissions = permissions,
                                    downloadedBytes = downloadedBytes,
                                    userDisplayName = currentUser?.displayName,
                                    userEmail = currentUser?.email,
                                    userAvatarBase64 = arenaProfile?.avatarBase64,
                                    userPhotoUrl = currentUser?.photoUrl?.toString(),
                                    isSignedIn = currentUser != null,
                                    isAdminUser = isAdminUser,
                                    isSigningIn = isSigningIn,
                                    isSigningOut = isSigningOut,
                                    entitlement = entitlement,
                                    entitlementLoading = entitlementLoading,
                                    onOpenSubscription = { vm.triggerSubscriptionPrompt(null) },
                                    onOpenPaymentMethods = vm::openPaymentMethods,
                                    onOpenBugReport = { showBugReportSheet = true },
                                    onSelectProPalette = vm::setProPaletteId,
                                    activeAppIcon = activeAppIcon,
                                    onOpenAppIcons = { showAppIcons = true },
                                    onSignInClick = onSignInClick,
                                    onSignOut = {
                                        if (isSigningOut) return@SettingsScreen
                                        isSigningOut = true
                                        scope.launch {
                                            try {
                                                GoogleAuthHelper.signOut(context) {
                                                    vm.signOutArenaCleanup()
                                                    vm.closePlayer()
                                                }
                                            } finally {
                                                isSigningOut = false
                                            }
                                        }
                                    },
                                onSetThemeMode = vm::setThemeMode,
                                onSetDefaultTimerMinutes = vm::setDefaultTimerMinutes,
                                onSetDefaultFadeOutSeconds = vm::setDefaultFadeOutSeconds,
                                onSetPauseOnCall = vm::setPauseOnCall,
                                onRequestNotifications = requestNotifications,
                                onRequestAudio = requestAudio,
                                onRequestExactAlarm = requestExactAlarm,
                                onRequestBattery = requestBattery,
                                onClearDownloads = vm::clearAllDownloads,
                                onSetBedtimeReminderEnabled = vm::setBedtimeReminderEnabled,
                                onSetBedtimeTime = vm::setBedtimeTime,
                                onSetFajrReminderEnabled = vm::setFajrReminderEnabled,
                                onSetAmbientAtmosphereMusicEnabled = vm::setAmbientAtmosphereMusicEnabled,
                                onOpenCredits = { showCredits = true },
                                onOpenAdmin = { showAdmin = true },
                                onVersionTapHint = vm::showMessage,
                                hasUpdateAvailable = hasUpdateAvailable,
                                updateDownloadState = updateDownloadState,
                                onCheckForUpdates = {
                                    if (updateDownloadState is UpdateDownloadState.ReadyToInstall ||
                                        updateDownloadState is UpdateDownloadState.Downloading ||
                                        hasUpdateAvailable
                                    ) {
                                        vm.openAppUpdateModal()
                                    } else {
                                        vm.checkForUpdatesManually()
                                    }
                                },
                                onOpenNavDrawer = { showRightNavDrawer = true },
                                onAddOrUpdatePreSleepTask = vm::addOrUpdatePreSleepTask,
                                onDeletePreSleepTask = vm::deletePreSleepTask,
                                clawModelStatuses = clawModelStatuses,
                                clawActiveModelId = clawActiveModelId,
                                clawDownloadState = clawDownloadState,
                                clawEngineState = clawEngineState,
                                clawIsImporting = clawIsImporting,
                                onClawSelectOrDownload = clawVm::selectOrDownloadModel,
                                onClawPauseDownload = clawVm::pauseDownload,
                                onClawResumeDownload = clawVm::resumeDownload,
                                onClawCancelDownload = clawVm::cancelDownload,
                                onClawDeleteModel = clawVm::deleteInstalledModel,
                                onClawImportLocalGguf = clawVm::importLocalGguf,
                                clawProviderMode = clawProviderMode,
                                clawOpenRouterModelId = clawOpenRouterModelId,
                                clawOpenRouterKeyInfo = clawOpenRouterKeyInfo,
                                clawIsVerifyingKey = clawIsVerifyingKey,
                                clawKeyError = clawKeyError,
                                onClawVerifyAndSaveKey = clawVm::verifyAndSaveOpenRouterKey,
                                onClawClearOpenRouterKey = clawVm::clearOpenRouterKey,
                                onClawSetProviderMode = clawVm::setProviderMode,
                                openOfflineAiInitially = openSettingsOfflineAi,
                                onConsumedOpenOfflineAi = { openSettingsOfflineAi = false },
                            )
                            }
                        }
                        }

                        if (useRail) {
                            Column(modifier = Modifier.align(Alignment.BottomCenter)) {
                                AnimatedVisibility(
                                    visible = playback.isPlaying && mediaVolumePercent <= 15 && !dismissLowVolBanner,
                                    enter = slideInVertically { it } + fadeIn(),
                                    exit = slideOutVertically { it } + fadeOut(),
                                ) {
                                    LowVolumeNoticeBanner(
                                        volumePercent = mediaVolumePercent,
                                        onRaise = vm::raiseMediaVolumeToComfortable,
                                        onDismiss = { dismissLowVolBanner = true },
                                    )
                                }
                                PersistentMiniPlayer(
                                    snapshot = playback,
                                    onTogglePlayPause = { vm.togglePlayPause() },
                                    onStop = { vm.closePlayer() },
                                    onOpenTimerSheet = { showNowPlaying = true },
                                )
                            }
                        }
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
                    onToggleFavorite = vm::toggleAnyFavorite,
                    onSetMusicVolume = vm::setMusicVolume,
                    onSetAmbientLevel = vm::setAmbientLevel,
                    onToggleAmbient = vm::toggleAmbientSound,
                    onPlayTrack = vm::playTrack,
                    onOpenTimerSheet = { showTimerSheet = true },
                    onOpenBreathing = { showBreathingSheet = true },
                    onOpenBedsideClock = { showBedsideClock = true },
                    onOpenSoundsTab = {
                        librarySubTab = 1
                        exploreSection = 1
                        currentTab = AppDestination.EXPLORE
                    },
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

            // Notifications Center Overlay (Bell Icon)
            AnimatedVisibility(
                visible = showNotifications,
                enter = slideInVertically(initialOffsetY = { -it / 4 }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { -it / 4 }) + fadeOut(),
            ) {
                NotificationsScreen(
                    notifications = notifications,
                    walletTransactions = walletTransactions,
                    sentGifts = sentProGifts,
                    receivedGifts = receivedProGifts,
                    onNotificationClick = { notif ->
                        vm.markNotificationRead(notif.id)
                        showNotifications = false
                        when (notif.parsedTarget) {
                            NotificationTarget.SETTINGS -> currentTab = AppDestination.SETTINGS
                            NotificationTarget.EXPLORE -> {
                                currentTab = AppDestination.EXPLORE
                                exploreSection = 0
                            }
                            NotificationTarget.NIGHTLY -> currentTab = AppDestination.NIGHTLY
                            NotificationTarget.ALARMS -> currentTab = AppDestination.ALARMS
                            NotificationTarget.AI_ASSISTANT -> showAiAssistant = true
                            NotificationTarget.RECOMMENDATIONS -> {
                                currentTab = AppDestination.EXPLORE
                                exploreSection = 0
                            }
                            NotificationTarget.BUG_REPORT -> {
                                currentTab = AppDestination.SETTINGS
                                showBugReportSheet = true
                            }
                            NotificationTarget.SUBSCRIPTION -> vm.triggerSubscriptionPrompt(null)
                            NotificationTarget.PRO_GIFT -> vm.openGiftRevealForLatestOrByNotification(notif)
                            NotificationTarget.CHAT_ARENA -> currentTab = AppDestination.ARENA
                            NotificationTarget.PRAYER_ADHAN -> showPrayerAdhan = true
                            NotificationTarget.SLEEP_ANALYTICS -> showSleepAnalytics = true
                            NotificationTarget.SMART_CONTROLS -> {
                                showExploreHub = true
                                showSmartControls = true
                            }
                            NotificationTarget.SLEEP_MODE -> {
                                showSleepMode = false
                                vm.setSleepModeMinimized(false)
                            }
                            NotificationTarget.HOME -> currentTab = AppDestination.HOME
                        }
                    },
                    onMarkAllRead = vm::markAllNotificationsRead,
                    onDeleteNotification = vm::deleteNotification,
                    onClearAll = vm::clearAllNotifications,
                    onDismiss = { showNotifications = false },
                )
            }

            // Full-screen Nightly Reads Article Overlay
            AnimatedVisibility(
                visible = activeReaderStory != null,
                enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
            ) {
                activeReaderStory?.let { rawStory ->
                    val story = allStories.firstOrNull { it.id == rawStory.id } ?: rawStory
                    NightlyReaderScreen(
                        story = story,
                        isBookmarked = story.id in prefs.bookmarkedStoryIds,
                        onToggleBookmark = { vm.toggleStoryBookmark(story) },
                        onStartBreathing = {
                            activeReaderStory = null
                            showBreathingSheet = true
                        },
                        onPlaySleepSounds = {
                            activeReaderStory = null
                            librarySubTab = 1
                            exploreSection = 1
                            currentTab = AppDestination.EXPLORE
                            if ((playback.activeAmbientLevels["rain"] ?: 0f) <= 0.01f) {
                                vm.toggleAmbientSound("rain", 0.55f)
                            }
                        },
                        onDismiss = { activeReaderStory = null },
                        currentUid = currentUser?.uid,
                        isAdmin = isAdminUser,
                        authorProfile = peerProfilesCache[story.authorUid],
                        authorFollowCounts = followCountsByUid[story.authorUid],
                        onLoadAuthorProfile = { uid ->
                            vm.loadPeerArenaProfile(uid) {}
                            vm.refreshFollowCounts(uid)
                        },
                        isFollowingAuthor = story.authorUid in followingUids,
                        onToggleFollow = { vm.toggleFollowAuthor(story.authorUid, story.authorName) },
                        onToggleLike = { vm.toggleStoryLike(story) },
                        onToggleDislike = { vm.toggleStoryDislike(story) },
                        onUpdateStory = { title, subtitle, body, category, tags, coverImageUrl, coverImageBase64, onDone ->
                            vm.updateUserStoryWithSilentReview(
                                story = story,
                                title = title,
                                subtitle = subtitle,
                                body = body,
                                category = category,
                                tags = tags,
                                coverImageUrl = coverImageUrl,
                                coverImageBase64 = coverImageBase64,
                                onDone = onDone,
                            )
                        },
                        onDeleteStory = {
                            vm.deleteStoryByOwner(story) { activeReaderStory = null }
                        },
                    )
                }
            }

            // Smilesleep AI Agent Overlay
            AnimatedVisibility(
                visible = showAiAssistant,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            ) {
                SmilesleepAiScreen(
                    messages = aiMessages,
                    tasks = aiTasks,
                    isBusy = aiBusy,
                    isConfigured = vm.isAiConfigured,
                    aiCredits = entitlement.aiCredits,
                    isProActive = entitlement.isProActive(),
                    onOpenSubscription = { vm.triggerSubscriptionPrompt(null) },
                    onSendMessage = vm::sendAiMessage,
                    onClearChat = vm::clearAiChat,
                    onCancelTask = vm::cancelAiTask,
                    onRunTaskNow = vm::runAiTaskNow,
                    onDeleteTask = vm::deleteAiTask,
                    onDismiss = { showAiAssistant = false },
                )
            }

            // Explore Hub (Standalone Smart Utilities Launcher)
            AnimatedVisibility(
                visible = showExploreHub,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            ) {
                ExploreHubScreen(
                    viewModel = clawVm,
                    isSignedIn = currentUser != null,
                    isSigningIn = isSigningIn,
                    onSignInClick = onSignInClick,
                    onBack = { showExploreHub = false },
                    onOpenSmileClaw = { action ->
                        when (action) {
                            ExploreHubLaunchAction.SHARE_KNOWLEDGE -> showShareKnowledge = true
                            ExploreHubLaunchAction.SMART_CONTROLS -> showSmartControls = true
                            else -> {
                                smileClawLaunchAction = action
                                smileClawOpenSchedule = action == ExploreHubLaunchAction.SMILE_CLAW_SCHEDULE_NOTES
                                showSmileClaw = true
                            }
                        }
                    },
                )
            }

            // Share Knowledge (Curated YouTube Videos & Shorts) Overlay
            AnimatedVisibility(
                visible = showShareKnowledge,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            ) {
                ShareKnowledgeScreen(
                    viewModel = shareKnowledgeVm,
                    currentUser = currentUser,
                    myProfile = arenaProfile,
                    isAdmin = isAdminUser,
                    arenaDirectory = arenaDirectory,
                    followingUids = followingUids,
                    followCountsByUid = followCountsByUid,
                    onLoadFollowCounts = { uid -> vm.refreshFollowCounts(uid) },
                    onToggleFollow = { targetUid, targetName -> vm.toggleFollowAuthor(targetUid, targetName) },
                    onSignInClick = onSignInClick,
                    onBack = { showShareKnowledge = false },
                )
            }

            // Smart Controls (System Customization & Smart Utilities) Overlay
            AnimatedVisibility(
                visible = showSmartControls,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            ) {
                com.example.smartcontrols.SmartControlsScreen(
                    isSignedIn = currentUser != null,
                    onSignInClick = onSignInClick,
                    onSubmitUtilityRecommendation = { title, desc, imgUrl, imgBase64, onDone ->
                        vm.submitUtilityRecommendation(title, desc, imgUrl, imgBase64, onDone)
                    },
                    onBack = { showSmartControls = false },
                )
            }

            // Smile Offline Assistant Overlay
            AnimatedVisibility(
                visible = showSmileClaw,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            ) {
                SmileClawScreen(
                    viewModel = clawVm,
                    initialAction = smileClawLaunchAction,
                    openScheduleImmediately = smileClawOpenSchedule,
                    onBack = {
                        smileClawOpenSchedule = false
                        showSmileClaw = false
                    },
                    onOpenModelSettings = {
                        smileClawOpenSchedule = false
                        showSmileClaw = false
                        showExploreHub = false
                        openSettingsOfflineAi = true
                        currentTab = AppDestination.SETTINGS
                    },
                )
            }

            // Prayer & Adhan Times + Reminder Overlay
            AnimatedVisibility(
                visible = showPrayerAdhan,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            ) {
                PrayerAdhanScreen(
                    preferences = prefs,
                    permissions = permissions,
                    isDetectingLocation = isDetectingPrayerLocation,
                    previewReciterId = prayerPreviewReciterId,
                    cachingReciterId = prayerCachingReciterId,
                    adhanCacheVersion = adhanCacheVersion,
                    onDetectLocation = vm::detectAndSavePrayerLocation,
                    onSelectCityPreset = vm::selectPrayerCityPreset,
                    onSetMasterEnabled = vm::setPrayerMasterEnabled,
                    onTogglePrayerReminder = vm::togglePrayerReminder,
                    onEnableAllFive = vm::enableAllFivePrayerAdhans,
                    onSetPersistentNotifEnabled = vm::setPrayerPersistentNotifEnabled,
                    onSetPreReminderEnabled = vm::setPrayerPreReminderEnabled,
                    onSetPreReminderMinutes = vm::setPrayerPreReminderMinutes,
                    onSetPreReminderLang = vm::setPrayerPreReminderLang,
                    onTestPreReminderVoice = vm::testPrePrayerVoiceAlert,
                    onSetCalcMethod = vm::setPrayerCalcMethod,
                    onSetAsrSchool = vm::setPrayerAsrSchool,
                    onSetVibrate = vm::setPrayerVibrate,
                    onSelectReciter = vm::selectAdhanReciter,
                    onImportCustomAudio = vm::importCustomAdhanAudio,
                    onTogglePreviewReciter = vm::toggleReciterPreview,
                    onTestAdhanAlarm = vm::testPrayerAdhanNow,
                    onRequestExactAlarm = requestExactAlarm,
                    onRequestNotifications = requestNotifications,
                    onDismiss = {
                        vm.stopReciterPreview()
                        showPrayerAdhan = false
                    },
                )
            }

            // Dream Guard Sanctuary Defense Game Overlay
            AnimatedVisibility(
                visible = showDreamGuard,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            ) {
                DreamGuardScreen(
                    displayName = currentUser?.displayName ?: prefs.userDisplayName,
                    myUid = currentUser?.uid,
                    myProfile = arenaProfile,
                    isProActive = entitlement.isProActive(),
                    isSignedIn = currentUser != null,
                    walletCard = walletCard,
                    cosmetics = arenaCosmetics,
                    arenaDirectory = arenaDirectory,
                    stats = dreamGuardStats,
                    onRecordSession = vm::recordDreamGuardSession,
                    onUpgradeDefense = vm::upgradeDreamGuardDefense,
                    onBuyPowerUp = vm::buyDreamGuardPowerUp,
                    onConsumePowerUp = vm::consumeDreamGuardPowerUp,
                    onLevelUpGuardian = vm::levelUpDreamGuardian,
                    onOpenWallet = {
                        showDreamGuard = false
                        vm.openPaymentMethods()
                    },
                    onWithdrawToSperx = vm::withdrawDreamGuardToSperx,
                    onLoadQuizSet = vm::loadOrGenerateDreamQuizSet,
                    onMarkQuizSetPlayed = vm::markDreamQuizSetPlayed,
                    onDismiss = { showDreamGuard = false },
                )
            }

            // Live Turn-Based Multiplayer Friend Memory Duel Overlay
            val activeDuelObj = activeFriendDuelId?.let { id -> friendDuels.firstOrNull { it.id == id } }
            val myUidForDuel = currentUser?.uid
            if (activeDuelObj != null && !myUidForDuel.isNullOrBlank()) {
                FriendMemoryDuelOverlay(
                    duel = activeDuelObj,
                    myUid = myUidForDuel,
                    onAcceptInvite = { vm.acceptFriendDuel(activeDuelObj) },
                    onDeclineInvite = { vm.declineFriendDuel(activeDuelObj) },
                    onCancelDuel = { vm.cancelFriendDuel(activeDuelObj) },
                    onPresenceHeartbeat = { active -> vm.setFriendDuelActive(activeDuelObj, active) },
                    onRemindOpponent = { vm.remindFriendDuelOpponent(activeDuelObj) },
                    onEndGameAsDraw = { vm.endFriendDuelAsDraw(activeDuelObj) },
                    onFlipCard = { idx -> vm.flipFriendDuelCard(activeDuelObj, idx) },
                    onResolvePair = { vm.resolveFriendDuelPair(activeDuelObj) },
                    onDismiss = { vm.closeFriendDuel() },
                )
            }

            // Enforced Account Suspension Notice + Auto Sign-Out
            var suspendedNoticeReason by remember { mutableStateOf<String?>(null) }
            val suspendedProfile = arenaProfile?.takeIf { it.suspended && currentUser != null }
            LaunchedEffect(suspendedProfile?.userId, suspendedProfile?.suspendReason) {
                if (suspendedProfile != null) {
                    suspendedNoticeReason = suspendedProfile.suspendReason
                    GoogleAuthHelper.signOut(context) {
                        vm.signOutArenaCleanup()
                        vm.closePlayer()
                    }
                }
            }
            if (suspendedNoticeReason != null) {
                AlertDialog(
                    onDismissRequest = {},
                    title = { Text("Account Suspended", fontWeight = FontWeight.Bold, color = Color(0xFFDC2626)) },
                    text = {
                        Text(
                            buildString {
                                append("Your Smilesleep community account has been suspended and signed out.")
                                if (!suspendedNoticeReason.isNullOrBlank()) {
                                    append("\n\nReason: $suspendedNoticeReason")
                                }
                            },
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = { suspendedNoticeReason = null },
                        ) {
                            Text("OK")
                        }
                    },
                )
            }

            // Right-Side Navigation Drawer Overlay
            var todayScreenTimeMillis by remember {
                mutableLongStateOf(
                    com.example.screentime.ScreenTimeRepository.loadLocalHistorySummaries(context)
                        .firstOrNull { it.dayKey == com.example.screentime.ScreenTimeRepository.todayKey() }
                        ?.totalMillis ?: 0L,
                )
            }
            LaunchedEffect(showRightNavDrawer, showScreenTime) {
                val today = com.example.screentime.ScreenTimeRepository.todayKey()
                val rec = com.example.screentime.ScreenTimeRepository.loadDayUsage(context, today)
                todayScreenTimeMillis = rec.totalMillis
            }
            SmilesleepRightDrawer(
                visible = showRightNavDrawer,
                displayName = currentUser?.displayName ?: prefs.userDisplayName,
                arenaProfile = arenaProfile,
                cosmetics = arenaCosmetics,
                dreamGuardStats = dreamGuardStats,
                isProActive = entitlement.isProActive(),
                todaySleepMinutes = todaySleepMinutes,
                todayScreenTimeMillis = todayScreenTimeMillis,
                sperxBalance = walletCard?.sperxBalance ?: 0L,
                avgSleepMinutes = avgSleepMinutes,
                themeMode = prefs.themeMode,
                weather = localWeather,
                weatherLoading = weatherLoading,
                hasLocationPermission = hasWeatherLocationPerm,
                homeWeatherAnimationEnabled = prefs.homeWeatherAnimationEnabled,
                onToggleHomeWeatherAnimation = vm::setHomeWeatherAnimationEnabled,
                onRequestLocationPermission = {
                    weatherLocationLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                            Manifest.permission.ACCESS_FINE_LOCATION,
                        ),
                    )
                },
                onRefreshWeather = { triggerWeatherRefresh(force = true) },
                onSelectTheme = vm::setThemeMode,
                onOpenSleepMode = { showSleepMode = true },
                onOpenDreamGuard = { showDreamGuard = true },
                onOpenSleepAnalytics = { showSleepAnalytics = true },
                onOpenScreenTime = { showScreenTime = true },
                onOpenSkyLanterns = { showSkyLanterns = true },
                onOpenExploreHub = { showExploreHub = true },
                onOpenAi = { showAiAssistant = true },
                onOpenNightlyReads = {
                    currentTab = AppDestination.NIGHTLY
                },
                onOpenPrayerAdhan = { showPrayerAdhan = true },
                onOpenCredits = { showCredits = true },
                onDismiss = { showRightNavDrawer = false },
            )

            // Guided Sleep Mode Setup Overlay
            AnimatedVisibility(
                visible = showSleepMode && !prefs.sleepModeActive,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            ) {
                SleepModeScreen(
                    preferences = prefs,
                    alarms = alarms,
                    exploreTracks = exploreState.tracks,
                    libraryTracks = tracks,
                    availableRingtones = ringtones,
                    playback = playback,
                    currentMusicVolume = prefs.masterMusicVolume,
                    hasForceClosePin = prefs.alarmForceClosePinHash.isNotBlank() && prefs.alarmForceClosePinSalt.isNotBlank(),
                    onSaveAlarmWithChallenge = vm::saveAlarmWithChallenge,
                    onDeleteAlarm = vm::deleteAlarm,
                    onTogglePreviewTrack = vm::togglePreviewTrack,
                    onSetMusicVolume = vm::setMusicVolume,
                    onTogglePreviewAmbient = vm::setAmbientLevel,
                    onSetAmbientVolume = vm::setAmbientVolume,
                    onStopPreview = vm::stopMusicPreview,
                    onRestoreTemplateAlarms = vm::restoreSleepTemplateAlarms,
                    onOpenSettingsRoutine = {
                        showSleepMode = false
                        currentTab = AppDestination.SETTINGS
                    },
                    onStartSleepSession = { sleepType, targetMinutes, alarmIds, selectedTrack, selectedAmbientLevels, musicVolume, wakeNote ->
                        vm.startSleepModeSession(
                            sleepType = sleepType,
                            targetMinutes = targetMinutes,
                            alarmIds = alarmIds,
                            selectedTrack = selectedTrack,
                            selectedAmbientLevels = selectedAmbientLevels,
                            musicVolume = musicVolume,
                            wakeNote = wakeNote,
                        )
                        showSleepMode = false
                    },
                    onSaveTemplate = vm::saveSleepTemplate,
                    onDeleteTemplate = vm::deleteSleepTemplate,
                    onDismiss = { showSleepMode = false },
                )
            }

            // Native Illustrated Sleep Analytics Overlay
            AnimatedVisibility(
                visible = showSleepAnalytics,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            ) {
                SleepAnalyticsScreen(
                    displayName = currentUser?.displayName ?: prefs.userDisplayName,
                    myUid = currentUser?.uid,
                    myProfile = arenaProfile,
                    isProActive = entitlement.isProActive(),
                    cosmetics = arenaCosmetics,
                    dreamGuardStats = dreamGuardStats,
                    dailySleepJson = prefs.dailySleepJson,
                    sleepMoodJson = prefs.sleepMoodJson,
                    onSetSleepMood = vm::setSleepMoodForDate,
                    todaySleepMinutes = todaySleepMinutes,
                    avgSleepMinutes = avgSleepMinutes,
                    streakDays = prefs.userStreakDays,
                    sleepLogs = sleepLogs,
                    arenaDirectory = arenaDirectory,
                    onOpenMemberProfile = {
                        showSleepAnalytics = false
                        currentTab = AppDestination.ARENA
                    },
                    onDismiss = { showSleepAnalytics = false },
                )
            }

            // Native Screen Time Tracker Overlay (cloud-synced daily usage + app limits)
            AnimatedVisibility(
                visible = showScreenTime,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            ) {
                ScreenTimeTrackerScreen(
                    displayName = currentUser?.displayName ?: prefs.userDisplayName,
                    myProfile = arenaProfile,
                    isProActive = entitlement.isProActive(),
                    isSignedIn = currentUser != null,
                    onDismiss = { showScreenTime = false },
                )
            }

            // Secret Admin Studio Overlay (10 taps on Version in Settings)
            AnimatedVisibility(
                visible = showAdmin,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            ) {
                AdminScreen(
                    currentUserEmail = currentUser?.email,
                    isAdminUser = isAdminUser,
                    exploreState = exploreState,
                    cloudStories = cloudStories,
                    allRecommendations = allRecommendations,
                    allBugReports = allBugReports,
                    allSafetyReports = allSafetyReports,
                    allCreditOrders = allCreditOrders,
                    arenaEvents = arenaEvents,
                    arenaCosmetics = arenaCosmetics,
                    homeBanners = homeBanners,
                    adminUploadState = adminUploadState,
                    adminStoryState = adminStoryState,
                    ytState = ytState,
                    onLookupYouTube = vm::lookupYouTubeUrl,
                    onClearYouTube = vm::clearYouTubePreview,
                    onPublishTrack = vm::adminPublishTrack,
                    onDeleteExploreTrack = vm::adminDeleteExploreTrack,
                    onPlayExploreTrack = { cloudTrack ->
                        vm.playExploreTrack(cloudTrack)
                        showNowPlaying = true
                    },
                    onPublishStory = vm::adminPublishStory,
                    onDeleteStory = vm::adminDeleteStory,
                    onClearStoryState = vm::clearAdminStoryState,
                    onAiDraftStory = vm::adminAiDraftStory,
                    onAiDraftEvent = vm::adminAiDraftEvent,
                    onApproveRecommendation = vm::adminApproveRecommendation,
                    onDeclineRecommendation = vm::adminDeclineRecommendation,
                    onDeleteRecommendation = vm::adminDeleteRecommendation,
                    onReviewBugReport = { report, status -> vm.adminReviewBugReport(report, status) },
                    onDeleteBugReport = vm::adminDeleteBugReport,
                    onDismissSafetyReport = { rpt -> vm.adminDeleteSafetyReport(rpt.id) },
                    onSuspendReportedUser = { uid, name, reason, rptId ->
                        vm.adminSuspendArenaUser(uid, name, reason, rptId)
                    },
                    suspendedProfiles = suspendedProfiles,
                    onReviveSuspendedUser = { uid, name ->
                        vm.adminReviveArenaUser(uid, name)
                    },
                    onApproveUnblockRequest = { rpt ->
                        vm.adminApproveUnblockRequest(rpt)
                    },
                    onApproveCreditOrder = { order -> vm.adminApproveCreditOrder(order) },
                    onDeclineCreditOrder = { order -> vm.adminDeclineCreditOrder(order) },
                    onDeleteCreditOrder = vm::adminDeleteCreditOrder,
                    onPublishArenaEvent = vm::adminPublishArenaEvent,
                    onDeleteArenaEvent = vm::adminDeleteArenaEvent,
                    onPublishArenaCosmetic = vm::adminPublishArenaCosmetic,
                    onUpdateArenaCosmetic = vm::adminUpdateArenaCosmetic,
                    onDeleteArenaCosmetic = vm::adminDeleteArenaCosmetic,
                    onPublishHomeBanner = vm::adminPublishHomeBanner,
                    onUpdateHomeBanner = vm::adminUpdateHomeBanner,
                    onDeleteHomeBanner = vm::adminDeleteHomeBanner,
                    onRefreshExplore = { vm.refreshExploreTracks() },
                    onClearUploadState = vm::clearAdminUploadState,
                    activeAppUpdate = activeAppUpdate,
                    appUpdateHistory = appUpdateHistory,
                    githubReleases = githubReleases,
                    githubReleasesLoading = githubReleasesLoading,
                    githubReleasesError = githubReleasesError,
                    onFetchGitHubReleases = vm::fetchGitHubReleasesForAdmin,
                    onSetUpdateMode = vm::adminSetUpdateMode,
                    onAiDraftUpdateNotes = vm::adminAiDraftUpdateNotes,
                    onPublishAppUpdate = vm::adminPublishAppUpdate,
                    onClearActiveAppUpdate = vm::adminClearActiveAppUpdate,
                    onDeleteAppUpdateHistoryItem = vm::adminDeleteAppUpdateHistoryItem,
                    isPrimaryAdmin = isPrimaryAdmin,
                    adminSecurityConfig = adminSecurityConfig,
                    adminUnlockLoading = adminUnlockLoading,
                    adminUnlockError = adminUnlockError,
                    onUnlockAdminWithPassword = { pw, cb ->
                        vm.unlockAdminWithPassword(pw) { ok ->
                            cb(ok, if (ok) "Unlocked!" else (adminUnlockError ?: "Incorrect password."))
                        }
                    },
                    onClearAdminUnlockError = vm::clearAdminUnlockError,
                    onSaveAdminUnlockPassword = vm::adminSaveUnlockPassword,
                    onClearAdminUnlockPassword = vm::adminClearUnlockPassword,
                    arenaWallpapers = arenaWallpapers,
                    onPublishWallpaper = vm::adminPublishWallpaper,
                    onToggleWallpaperPro = { wp, _, cb ->
                        vm.adminToggleWallpaperPro(wp)
                        cb(true, "Updated wallpaper tier.")
                    },
                    onDeleteWallpaper = { wp, cb ->
                        vm.adminDeleteWallpaper(wp)
                        cb(true, "Deleting wallpaper...")
                    },
                    adminMessageSearchResults = adminMessageSearchResults,
                    adminMessageSearchLoading = adminMessageSearchLoading,
                    onSearchAdminMessages = vm::adminSearchMessages,
                    onDeleteAnyAdminMessage = vm::adminDeleteAnyMessage,
                    userSurveys = userSurveys,
                    onToggleSurveyReviewed = { surveyId, _ ->
                        userSurveys.firstOrNull { it.id == surveyId }?.let { vm.adminToggleSurveyReviewed(it) }
                    },
                    onDeleteSurvey = { surveyId ->
                        userSurveys.firstOrNull { it.id == surveyId }?.let { vm.adminDeleteSurvey(it) }
                    },
                    allUtilityRecommendations = allUtilityRecommendations,
                    onReviewUtilityRecommendation = { rec, status, note ->
                        vm.adminReviewUtilityRecommendation(rec, status, note)
                    },
                    onDeleteUtilityRecommendation = { rec ->
                        vm.adminDeleteUtilityRecommendation(rec)
                    },
                    advertisements = advertisements,
                    onPublishAd = vm::adminPublishAdvertisement,
                    onUpdateAd = vm::adminUpdateAdvertisement,
                    onToggleAdActive = vm::adminToggleAdvertisementActive,
                    onDeleteAd = vm::adminDeleteAdvertisement,
                    roboBroadcasts = roboBroadcasts,
                    onPublishRoboBroadcast = vm::adminPublishRoboBroadcast,
                    onDeleteRoboBroadcast = vm::adminDeleteRoboBroadcast,
                    adminTargetedNotifications = adminTargetedNotifications,
                    arenaDirectory = arenaDirectory,
                    onPublishTargetedNotification = vm::adminPublishTargetedNotification,
                    onDeleteTargetedNotification = vm::adminDeleteTargetedNotification,
                    paymentControls = paymentControls,
                    onUpdatePaymentControls = { online, local ->
                        vm.adminUpdatePaymentControls(online, local)
                    },
                    onDismiss = { showAdmin = false },
                )
            }

            // Full-Screen Bottom-Up Illustrated In-App Update Modal
            AnimatedVisibility(
                visible = showAppUpdateModal && activeAppUpdate != null && activeAppUpdate!!.isValidForDelivery(),
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            ) {
                activeAppUpdate?.let { release ->
                    AppUpdateFullScreenModal(
                        release = release,
                        downloadState = updateDownloadState,
                        history = appUpdateHistory,
                        hasNotificationPermission = permissions.notificationsGranted,
                        hasInstallPermission = canInstallPackages,
                        onRequestNotifications = requestNotifications,
                        onRequestInstallPermission = {
                            AppUpdateInstaller.openUnknownAppsSettings(context)
                        },
                        onStartDownload = {
                            if (!permissions.notificationsGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            vm.startAppUpdateDownload()
                        },
                        onCancelDownload = vm::cancelAppUpdateDownload,
                        onRetryDownload = vm::retryAppUpdateDownload,
                        onInstallNow = vm::installDownloadedAppUpdate,
                        onLater = vm::dismissAppUpdateModalForLater,
                    )
                }
            }

            // Pure Illustrated Animated Launch Splash Screen
            AnimatedVisibility(
                visible = showSplash,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                SplashLoadingScreen(onFinished = {
                    showSplash = false
                    onSplashFinished()
                })
            }

            // Dynamic App Icon Switcher Overlay
            AnimatedVisibility(
                visible = showAppIcons,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            ) {
                AppIconScreen(
                    isProUser = entitlement.isProActive(),
                    onOpenSubscription = { vm.triggerSubscriptionPrompt(null) },
                    onStatusMessage = vm::showMessage,
                    onIconChanged = { activeAppIcon = it },
                    onDismiss = { showAppIcons = false },
                )
            }

            // Animated Sky Lanterns Ritual Overlay
            AnimatedVisibility(
                visible = showSkyLanterns,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            ) {
                SkyLanternsScreen(
                    savedLanternsJson = prefs.skyLanternsJson,
                    onSaveLanternsJson = vm::setSkyLanternsJson,
                    onStatusMessage = vm::showMessage,
                    onDismiss = { showSkyLanterns = false },
                )
            }

            // First-Time Pixel-Accurate Spotlight Guide for the Top-Right Nav Button
            val canShowNavGuide = !showSplash &&
                currentTab == AppDestination.HOME &&
                !prefs.hasSeenNavGuide &&
                navButtonBounds != null &&
                !showNotifications &&
                !showNowPlaying &&
                !showPrayerAdhan &&
                !showRightNavDrawer &&
                !showDreamGuard &&
                !showSleepAnalytics &&
                !showScreenTime &&
                !showSkyLanterns &&
                !showAppIcons &&
                !showAiAssistant &&
                !showExploreHub &&
                !showShareKnowledge &&
                !showSmartControls &&
                !showSmileClaw &&
                !showAdmin &&
                !showCredits &&
                !showBedsideClock &&
                !showSleepMode &&
                !prefs.sleepModeActive &&
                activeReaderStory == null &&
                !showTimerSheet &&
                !showPermissionsSheet &&
                !showAddAudioSheet &&
                !showBreathingSheet

            AnimatedVisibility(
                visible = canShowNavGuide,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                navButtonBounds?.let { bounds ->
                    TopNavSpotlightOverlay(
                        targetBounds = bounds,
                        onOpenNav = {
                            vm.markNavGuideSeen()
                            showRightNavDrawer = true
                        },
                        onDismiss = {
                            vm.markNavGuideSeen()
                        },
                    )
                }
            }

            // Verify one-time survey status from Firestore whenever the signed-in account changes
            LaunchedEffect(currentUser?.uid) {
                vm.checkSurveyCompletionForUser(currentUser?.uid)
            }

            val isSignedIn = currentUser != null
            val scopeMatchesSignedInUser = isSignedIn && prefs.activeAccountScope == currentUser?.uid
            val effectiveHomeServer = if (scopeMatchesSignedInUser) {
                prefs.homeServerCode.ifBlank { arenaProfile?.homeServerCode.orEmpty() }
            } else {
                arenaProfile?.homeServerCode.orEmpty()
            }
            val isCheckingServerSetup =
                !showSplash && isSignedIn && !arenaProfileLoaded && effectiveHomeServer.isBlank()
            val needsInitialHomeServer =
                !showSplash && isSignedIn && arenaProfileLoaded && effectiveHomeServer.isBlank()

            // Track visited pages for the one-time in-app feedback survey (after 4+ distinct pages)
            LaunchedEffect(currentTab, showSleepMode, showPrayerAdhan, showSkyLanterns, showDreamGuard, showAiAssistant, showSleepAnalytics, showScreenTime) {
                if (showSplash || needsInitialHomeServer || isCheckingServerSetup) return@LaunchedEffect
                when {
                    showSleepMode -> vm.recordAppPageVisit("sleep_mode")
                    showPrayerAdhan -> vm.recordAppPageVisit("prayer_adhan")
                    showSkyLanterns -> vm.recordAppPageVisit("sky_lanterns")
                    showDreamGuard -> vm.recordAppPageVisit("dream_guard")
                    showAiAssistant -> vm.recordAppPageVisit("smilesleep_ai")
                    showSleepAnalytics -> vm.recordAppPageVisit("sleep_analytics")
                    showScreenTime -> vm.recordAppPageVisit("screen_time")
                    currentTab != AppDestination.HOME -> vm.recordAppPageVisit(currentTab.route)
                }
            }

            // Mandatory Home Server Country Selection (signed-in accounts only) + Skeleton check + Switcher
            if (isCheckingServerSetup) {
                HomeServerCheckingSkeletonOverlay()
            } else if (needsInitialHomeServer || showServerSwitcher) {
                val weeklyUsed = remember(prefs.homeServerSwitchTimestampsJson, arenaProfile?.homeServerSwitchTimestamps) {
                    vm.recentWeeklyServerSwitches().size
                }
                val adsCount = remember(prefs.homeServerSwitchAdsWatched, arenaProfile?.homeServerSwitchAdsWatched) {
                    vm.serverSwitchAdsWatchedCount()
                }
                HomeServerOnboardingModal(
                    isMandatory = needsInitialHomeServer,
                    currentHomeCode = effectiveHomeServer,
                    preferredCountryCode = prefs.preferredCountryCode,
                    countryMemberCounts = countryMemberCounts,
                    isProActive = entitlement.isProActive(),
                    adsWatchedCount = adsCount,
                    weeklySwitchesUsed = weeklyUsed,
                    onWatchAdForSwitch = { onUpdated ->
                        vm.recordServerSwitchAdWatched(onUpdated)
                    },
                    onOpenProUpgrade = {
                        showServerSwitcher = false
                        vm.triggerSubscriptionPrompt("Upgrade to Pro for 5 server switches every week with no ads.")
                    },
                    onConfirmServer = { countryCode, onResult ->
                        vm.selectHomeServer(
                            countryCode = countryCode,
                            isInitialSetup = needsInitialHomeServer,
                            onDone = onResult,
                        )
                    },
                    onCompleted = {
                        showServerSwitcher = false
                    },
                    onDismiss = {
                        if (!needsInitialHomeServer) showServerSwitcher = false
                    },
                )
            }
        }

        val showSurveyGateClear = run {
            val signedIn = currentUser != null
            val scopeOk = signedIn && prefs.activeAccountScope == currentUser?.uid
            val effSrv = if (scopeOk) {
                prefs.homeServerCode.ifBlank { arenaProfile?.homeServerCode.orEmpty() }
            } else {
                arenaProfile?.homeServerCode.orEmpty()
            }
            val checking = !showSplash && signedIn && !arenaProfileLoaded && effSrv.isBlank()
            val needsInit = !showSplash && signedIn && arenaProfileLoaded && effSrv.isBlank()
            !showSplash && !checking && !needsInit && !showServerSwitcher
        }
        if (showAppSurvey && showSurveyGateClear) {
            AppSurveySheet(
                onSubmit = { rating, note -> vm.submitAppSurvey(rating, note) },
                onDismiss = { vm.dismissAppSurvey() },
            )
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

        if (showBugReportSheet) {
            BugReportSheet(
                isSignedIn = currentUser != null,
                isSigningIn = isSigningIn,
                myReports = myBugReports,
                onSignInClick = onSignInClick,
                onSubmitBugReport = vm::submitBugReport,
                onDismiss = { showBugReportSheet = false },
            )
        }

        val senderProfilesByUid = remember(arenaDirectory, peerProfilesCache) {
            buildMap<String, com.example.data.ArenaUserProfile> {
                arenaDirectory.forEach { member ->
                    put(
                        member.userId,
                        com.example.data.ArenaUserProfile(
                            userId = member.userId,
                            handle = member.handle,
                            displayName = member.displayName,
                            phoneNumber = "",
                            phoneNormalized = "",
                            birthDate = "",
                            bio = member.bio,
                            avatarBase64 = member.avatarBase64,
                            countryCode = member.countryCode,
                            isPro = member.isPro,
                            nameplateId = member.nameplateId,
                            nameplateUrl = member.nameplateUrl,
                            profileDesignId = member.profileDesignId,
                            profileDesignUrl = member.profileDesignUrl,
                            avatarDecorationId = member.avatarDecorationId,
                            avatarDecorationUrl = member.avatarDecorationUrl,
                            profileEffectId = member.profileEffectId,
                            profileEffectUrl = member.profileEffectUrl,
                        ),
                    )
                }
                putAll(peerProfilesCache)
            }
        }

        if (showSubscriptionSheet) {
            LaunchedEffect(receivedProGifts) {
                val uids = receivedProGifts.map { it.senderUid }.filter { it.isNotBlank() }
                if (uids.isNotEmpty()) vm.ensurePeerProfilesLoaded(uids)
            }
            SubscriptionSheet(
                entitlement = entitlement,
                isSignedIn = currentUser != null,
                isSigningIn = isSigningIn,
                myCreditOrders = myCreditOrders,
                receivedGifts = receivedProGifts,
                senderProfilesByUid = senderProfilesByUid,
                walletCard = walletCard,
                paymentControls = paymentControls,
                initialFocusCards = openSubscriptionFocusCards,
                promptReason = subscriptionPromptReason,
                onSelectCountry = vm::setPreferredCountry,
                onBeforeShowAd = { if (playback.isPlaying) vm.togglePlayPause() },
                onWatchRewardedAdSuccess = vm::recordRewardedAdWatched,
                onSubmitCreditTopUp = vm::submitCreditTopUpOrder,
                onPurchaseCreditsWithWallet = vm::purchaseAiCreditsWithWallet,
                onOpenWallet = {
                    vm.dismissSubscriptionSheet()
                    vm.openPaymentMethods()
                },
                onRedeemGiftCard = vm::redeemProGift,
                onOpenSendGiftFlow = { vm.openGiftFlow(null) },
                onDowngradeToFree = vm::downgradeToFreePlan,
                onOpenIssueReport = {
                    vm.dismissSubscriptionSheet()
                    showBugReportSheet = true
                },
                onSignInClick = onSignInClick,
                onStatusMessage = vm::showMessage,
                onDismiss = vm::dismissSubscriptionSheet,
            )
        }

        val giftSenderUser = currentUser
        if (showGiftFlow && giftSenderUser != null) {
            ProGiftFlowOverlay(
                initialRecipient = activeGiftFlowRecipient,
                myUid = giftSenderUser.uid,
                countryCode = entitlement.countryCode,
                contacts = arenaContacts,
                arenaDirectory = arenaDirectory,
                sentGifts = sentProGifts,
                walletCard = walletCard,
                savedCards = savedPaymentCards,
                paymentControls = paymentControls,
                isSending = giftSending,
                onFindMember = vm::findArenaMember,
                onOpenWallet = {
                    vm.dismissGiftFlow()
                    vm.openPaymentMethods()
                },
                onDeleteSavedCard = vm::deleteSavedPaymentCard,
                onPayAndSendGift = vm::payAndSendProGift,
                onDismiss = vm::dismissGiftFlow,
            )
        }

        if (showCityTravel) {
            com.example.ui.screens.CityTravelFlowOverlay(
                countryCode = effectiveHomeServerCode,
                preferences = prefs,
                walletCard = walletCard,
                isSignedIn = currentUser != null,
                isBusy = travelBusy,
                cityCatalogLoadingCountry = cityCatalogLoadingCountry,
                cityCatalogError = cityCatalogError,
                onEnsureCountryCitiesLoaded = { retry ->
                    vm.ensureCountryCitiesLoaded(effectiveHomeServerCode, forceRetry = retry)
                },
                onSelectOwnedCar = vm::selectTravelCar,
                onPurchaseCar = vm::purchaseTravelCar,
                onBuyFuel = vm::buyTravelFuel,
                onStartJourney = { dest, onStarted, onErr ->
                    vm.startCityJourney(effectiveHomeServerCode, dest, onStarted, onErr)
                },
                onPauseJourney = vm::pauseCityJourney,
                onResumeJourney = vm::resumeCityJourney,
                onReturnJourney = vm::returnCityJourney,
                onArrivalDetected = vm::checkAndFinalizeArrivedJourney,
                onSignInClick = onSignInClick,
                onOpenTopUp = { vm.openPaymentMethods() },
                onDismiss = { showCityTravel = false },
                openActiveJourneyInitially = openCityTravelJourneyInitially,
            )
        }

        if (showPaymentMethods) {
            val holderDefault = arenaProfile?.displayName?.ifBlank { currentUser?.displayName.orEmpty() }
                ?.ifBlank { "Smilesleep Member" } ?: (currentUser?.displayName ?: "Smilesleep Member")
            PaymentMethodsOverlay(
                isSignedIn = currentUser != null,
                holderNameDefault = holderDefault,
                countryCode = entitlement.countryCode,
                walletCard = walletCard,
                transactions = walletTransactions,
                paymentControls = paymentControls,
                isBusy = walletBusy,
                onCreateCard = vm::createWalletCard,
                onPerformTopUp = vm::performWalletTopUp,
                onSignInClick = onSignInClick,
                onDismiss = vm::dismissPaymentMethods,
            )
        }

        activeRevealGift?.let { gift ->
            LaunchedEffect(gift.senderUid) {
                if (gift.senderUid.isNotBlank()) {
                    vm.ensurePeerProfilesLoaded(listOf(gift.senderUid))
                }
            }
            ProGiftRevealOverlay(
                gift = gift,
                senderProfile = senderProfilesByUid[gift.senderUid],
                onAutoActivatePro = vm::autoActivateProGift,
                onOpenCardsInSubscription = vm::openCardsFromGiftReveal,
                onDismiss = vm::dismissGiftReveal,
            )
        }

        paymentSuccessState?.let { (headline, subtitle) ->
            PaymentSuccessOverlay(
                headline = headline,
                subtitle = subtitle,
                buttonLabel = "Back to Smilesleep",
                onDone = vm::dismissPaymentSuccess,
            )
        }

        celebrationEvent?.let { evt ->
            CelebrationPopupDialog(
                event = evt,
                onDismiss = vm::dismissCelebration,
            )
        }

        if (prefs.sleepModeActive && !prefs.sleepModeMinimized) {
            ActiveSleepModeOverlay(
                preferences = prefs,
                alarms = alarms,
                playback = playback,
                exploreTracks = exploreState.tracks,
                libraryTracks = tracks,
                onTogglePlayPause = vm::togglePlayPause,
                onSetMusicVolume = vm::setMusicVolume,
                onSetAmbientVolume = vm::setAmbientVolume,
                onSetAmbientLevel = vm::setAmbientLevel,
                onSwitchTrack = vm::switchActiveSleepTrack,
                onHide = { vm.setSleepModeMinimized(true) },
                onWakeUp = { vm.finishSleepModeSession() },
            )
        }

        com.example.ui.components.TopLiveAudioIndicator(
            visible = !showNowPlaying && !showSplash && activeNoticeMessage == null && !showRightNavDrawer && !showAdmin,
            title = playback.displayTitle,
            isPlaying = playback.isPlaying,
            onClick = { showNowPlaying = true },
        )

        TopFloatingNoticeOverlay(
            noticeKey = activeNoticeKey,
            message = activeNoticeMessage,
            onDismiss = { activeNoticeMessage = null },
        )
    }
}

@Composable
private fun LowVolumeNoticeBanner(
    volumePercent: Int,
    onRaise: () -> Unit,
    onDismiss: () -> Unit,
) {
    val smile = SmileTheme.colors
    val isMuted = volumePercent <= 0
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = smile.amberSoft,
        border = BorderStroke(1.dp, smile.amberIcon.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .testTag("low_volume_notice_banner"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                contentDescription = "Low media volume",
                tint = smile.amberIcon,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (isMuted) "Media volume is muted (0%)" else "Media volume is very low ($volumePercent%)",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onRaise) {
                Text(
                    text = "Raise",
                    color = smile.amberIcon,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss volume notice",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
