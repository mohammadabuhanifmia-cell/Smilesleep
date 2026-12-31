package com.example.ui

import android.app.Application
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SmilesleepApplication
import com.example.alarm.AlarmRingingService
import com.example.alarm.AlarmScheduler
import com.example.audio.PlaybackBridge
import com.example.audio.PlaybackCommand
import com.example.audio.PlaybackSnapshot
import com.example.audio.SmilesleepPlaybackService
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import com.example.alarm.AiTaskScheduler
import com.example.alarm.JourneyArrivalScheduler
import com.example.alarm.PrayerAdhanScheduler
import com.example.alarm.ReminderScheduler
import com.example.data.ActiveCityJourney
import com.example.data.CitySpec
import com.example.data.CityTravelCatalog
import com.example.data.TravelCarSpec
import com.example.data.TravelFuelSpec
import com.example.data.firebase.FirestoreQuotaGuard
import com.example.data.ADS_REQUIRED_FOR_PRO_MONTH
import com.example.data.AdhanReciters
import com.example.data.AiChatMessageEntity
import com.example.data.AiEventDraft
import com.example.data.AiStoryDraft
import com.example.data.AlarmEntity
import com.example.data.AmbientTemplates
import com.example.data.AppColorPalette
import com.example.data.AppNotificationEntity
import com.example.data.AdminMessageSearchHit
import com.example.data.AdminSecurityConfig
import com.example.data.AdminTargetedNotification
import com.example.data.PaymentControlFlags
import com.example.data.RoboActionButton
import com.example.data.RoboBroadcast
import com.example.data.ArenaAnnouncement
import com.example.data.ArenaChatRoom
import com.example.data.ArenaCloudWallpaper
import com.example.data.ArenaContact
import com.example.data.ArenaCosmeticItem
import com.example.data.ArenaDirectoryMember
import com.example.data.ArenaEventBanner
import com.example.data.ArenaMessage
import com.example.data.ArenaOutboxEntity
import com.example.data.ArenaProAnimStyle
import com.example.data.ArenaProRingStyle
import com.example.data.ArenaSafetyReport
import com.example.data.ArenaStickerItem
import com.example.data.ArenaUserProfile
import com.example.data.ArenaWallpaperStyle
import com.example.data.BugReport
import com.example.data.CLOUD_WALLPAPER_PREFIX
import com.example.data.CUSTOM_GALLERY_WALLPAPER_ID
import com.example.data.CloudExploreTrack
import com.example.data.CREDIT_PACK_AMOUNT
import com.example.data.CreditTopUpOrder
import com.example.data.DownloadState
import com.example.data.DreamGuardStats
import com.example.data.DreamQuizSet
import com.example.data.FriendMemoryDuel
import com.example.data.FREE_AI_CREDITS
import com.example.data.FREE_MAX_ALARMS
import com.example.data.GLOBAL_SLEEP_ARENA_CHAT_ID
import com.example.data.HomeBanner
import com.example.ads.AppAdvertisement
import com.example.data.LoopMode
import com.example.data.PreSleepTask
import com.example.data.PreSleepTaskCodec
import com.example.data.XpHistoryEntry
import com.example.data.eventChatIdFor
import com.example.data.MONTH_MILLIS
import com.example.data.MixPresetEntity
import com.example.data.MusicRecommendation
import com.example.data.NotificationTarget
import com.example.data.PRO_MONTHLY_AI_CREDITS
import com.example.R
import com.example.arena.ArenaNotificationHelper
import com.example.data.ScheduledAiTaskEntity
import com.example.data.AUTO_REPLY_COOLDOWN_MS
import com.example.data.HOME_SERVER_SWITCH_COOLDOWN_MS
import com.example.data.SleepAlarmSpec
import com.example.data.SleepSessionLogEntity
import com.example.data.SleepStory
import com.example.data.SleepTemplate
import com.example.data.SleepTemplateCodec
import com.example.data.TrackEntity
import com.example.data.TrackSourceType
import com.example.data.encodeMixerLevels
import com.example.data.UserSurveySubmission
import com.example.data.UserEntitlement
import com.example.data.UserPreferences
import com.example.data.YouTubeMetadata
import com.example.data.arenaLoungeChatIdFor
import com.example.data.averageSleepMinutesFromJson
import com.example.data.dmChatIdFor
import com.example.data.isEventChatId
import com.example.data.isRegionalLoungeChatId
import com.example.data.normalizeLoungeCountryCode
import com.example.data.parseArenaLastReadMap
import com.example.data.sleepLevelForXp
import com.example.data.todaySleepMinutesFromJson
import com.example.data.ProGift
import com.example.data.SavedPaymentCard
import com.example.data.WalletCard
import com.example.data.WalletTransaction
import com.example.ui.components.GiftPaymentSelection
import com.example.util.SleepActivityMonitor
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import com.example.data.ai.AiToolAction
import com.example.data.ai.GroqAiAgentService
import com.example.data.decodeMixerLevels
import com.example.data.firebase.CloudCatalogStats
import com.example.data.firebase.FirestoreAppUpdateRepository
import com.example.data.firebase.FirestoreGiftRepository
import com.example.data.firebase.FirestoreWalletRepository
import com.example.data.firebase.GoogleAuthHelper
import com.example.update.AppUpdateAiDrafter
import com.example.update.AppUpdateDownloadService
import com.example.arena.RoboModerator
import com.example.update.AppUpdateInstaller
import com.example.update.AppUpdateNotificationHelper
import com.example.update.AppUpdateRelease
import com.example.update.AppUpdateReminderReceiver
import com.example.update.DEFAULT_UPDATE_COVER_IMAGE_URL
import com.example.update.GitHubReleaseInfo
import com.example.update.InstallLaunchResult
import com.example.update.UPDATE_MODE_AUTO
import com.example.update.UPDATE_MODE_MANUAL
import com.example.update.UpdateDownloadState
import com.example.update.VersionHelper
import com.example.update.GitHubReleasesClient
import com.example.update.AppUpdateDraft
import com.example.ui.components.CelebrationEvent
import com.example.util.AsrSchool
import com.example.util.CountryCatalog
import com.example.util.FormatUtils
import com.example.util.SubscriptionPricingHelper
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.delay
import com.example.ui.theme.ThemeMode
import com.example.util.PermissionHelper
import com.example.util.PermissionStatusSummary
import com.example.util.PrayerCalcMethod
import com.example.util.PrayerCityPreset
import com.example.util.PrayerLocationHelper
import com.example.util.PrayerName
import com.example.util.PrayerTimeCalculator
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.example.widget.WidgetSyncHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await

data class RingtoneOption(
    val uri: String,
    val title: String,
    val category: String,
)

data class YouTubeFetchUiState(
    val isLoading: Boolean = false,
    val preview: YouTubeMetadata? = null,
    val error: String? = null,
)

data class ExploreUiState(
    val isLoading: Boolean = true,
    val tracks: List<CloudExploreTrack> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    val stats: CloudCatalogStats = CloudCatalogStats(),
    val error: String? = null,
)

data class AdminUploadUiState(
    val isPublishing: Boolean = false,
    val statusText: String = "",
    val error: String? = null,
    val publishedTrack: CloudExploreTrack? = null,
)

data class AdminStoryUiState(
    val isPublishing: Boolean = false,
    val statusText: String = "",
    val error: String? = null,
    val publishedStory: SleepStory? = null,
)

class SmilesleepViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as SmilesleepApplication
    private val repo = app.repository

    val tracks: StateFlow<List<TrackEntity>> = repo.tracksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mixPresets: StateFlow<List<MixPresetEntity>> = repo.mixPresetsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val alarms: StateFlow<List<AlarmEntity>> = repo.alarmsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val callReminders: StateFlow<List<com.example.data.CallReminderEntity>> = repo.callRemindersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sleepLogs: StateFlow<List<SleepSessionLogEntity>> = repo.sleepLogsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<AppNotificationEntity>> = repo.notificationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadNotificationsCount: StateFlow<Int> = repo.unreadNotificationsCountFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val preferences: StateFlow<UserPreferences> = repo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val playback: StateFlow<PlaybackSnapshot> = PlaybackBridge.snapshot
    val downloadState: StateFlow<DownloadState> = repo.downloadStateFlow

    private val _permissions = MutableStateFlow(PermissionHelper.checkSummary(app))
    val permissions: StateFlow<PermissionStatusSummary> = _permissions.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _ytState = MutableStateFlow(YouTubeFetchUiState())
    val ytState: StateFlow<YouTubeFetchUiState> = _ytState.asStateFlow()

    private val _exploreState = MutableStateFlow(
        ExploreUiState(
            isLoading = false,
            stats = CloudCatalogStats(databaseId = repo.cloudExplore.databaseId),
        ),
    )
    val exploreState: StateFlow<ExploreUiState> = _exploreState.asStateFlow()

    private val _cloudStories = MutableStateFlow<List<SleepStory>>(emptyList())
    val cloudStories: StateFlow<List<SleepStory>> = _cloudStories.asStateFlow()

    private val _allStories = MutableStateFlow<List<SleepStory>>(emptyList())
    val allStories: StateFlow<List<SleepStory>> = _allStories.asStateFlow()

    private val _isAdminUser = MutableStateFlow(false)
    val isAdminUser: StateFlow<Boolean> = _isAdminUser.asStateFlow()

    private val _isPrimaryAdmin = MutableStateFlow(false)
    val isPrimaryAdmin: StateFlow<Boolean> = _isPrimaryAdmin.asStateFlow()

    private val _adminSecurityConfig = MutableStateFlow(AdminSecurityConfig())
    val adminSecurityConfig: StateFlow<AdminSecurityConfig> = _adminSecurityConfig.asStateFlow()

    private val _adminUnlockLoading = MutableStateFlow(false)
    val adminUnlockLoading: StateFlow<Boolean> = _adminUnlockLoading.asStateFlow()

    private val _adminUnlockError = MutableStateFlow<String?>(null)
    val adminUnlockError: StateFlow<String?> = _adminUnlockError.asStateFlow()

    private val _arenaWallpapers = MutableStateFlow<List<ArenaCloudWallpaper>>(emptyList())
    val arenaWallpapers: StateFlow<List<ArenaCloudWallpaper>> = _arenaWallpapers.asStateFlow()

    private val _adminMessageSearchResults = MutableStateFlow<List<AdminMessageSearchHit>>(emptyList())
    val adminMessageSearchResults: StateFlow<List<AdminMessageSearchHit>> = _adminMessageSearchResults.asStateFlow()

    private val _adminMessageSearchLoading = MutableStateFlow(false)
    val adminMessageSearchLoading: StateFlow<Boolean> = _adminMessageSearchLoading.asStateFlow()

    private val _userSurveys = MutableStateFlow<List<UserSurveySubmission>>(emptyList())
    val userSurveys: StateFlow<List<UserSurveySubmission>> = _userSurveys.asStateFlow()

    private val _showAppSurvey = MutableStateFlow(false)
    val showAppSurvey: StateFlow<Boolean> = _showAppSurvey.asStateFlow()

    private val _surveyTriggerContext = MutableStateFlow("")
    val surveyTriggerContext: StateFlow<String> = _surveyTriggerContext.asStateFlow()

    private val _adminUploadState = MutableStateFlow(AdminUploadUiState())
    val adminUploadState: StateFlow<AdminUploadUiState> = _adminUploadState.asStateFlow()

    private val _adminStoryState = MutableStateFlow(AdminStoryUiState())
    val adminStoryState: StateFlow<AdminStoryUiState> = _adminStoryState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _downloadedBytes = MutableStateFlow(repo.getDownloadStorageBytes())
    val downloadedBytes: StateFlow<Long> = _downloadedBytes.asStateFlow()

    private val _isScanningDevice = MutableStateFlow(false)
    val isScanningDevice: StateFlow<Boolean> = _isScanningDevice.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _myRecommendations = MutableStateFlow<List<MusicRecommendation>>(emptyList())
    val myRecommendations: StateFlow<List<MusicRecommendation>> = _myRecommendations.asStateFlow()

    private val _allRecommendations = MutableStateFlow<List<MusicRecommendation>>(emptyList())
    val allRecommendations: StateFlow<List<MusicRecommendation>> = _allRecommendations.asStateFlow()

    private val _myBugReports = MutableStateFlow<List<BugReport>>(emptyList())
    val myBugReports: StateFlow<List<BugReport>> = _myBugReports.asStateFlow()

    private val _allBugReports = MutableStateFlow<List<BugReport>>(emptyList())
    val allBugReports: StateFlow<List<BugReport>> = _allBugReports.asStateFlow()

    private val smartControlsRepo = com.example.smartcontrols.SmartControlsRepository()
    private val _allUtilityRecommendations = MutableStateFlow<List<com.example.smartcontrols.UtilityRecommendation>>(emptyList())
    val allUtilityRecommendations: StateFlow<List<com.example.smartcontrols.UtilityRecommendation>> = _allUtilityRecommendations.asStateFlow()

    private val _myCreditOrders = MutableStateFlow<List<CreditTopUpOrder>>(emptyList())
    val myCreditOrders: StateFlow<List<CreditTopUpOrder>> = _myCreditOrders.asStateFlow()

    private val _allCreditOrders = MutableStateFlow<List<CreditTopUpOrder>>(emptyList())
    val allCreditOrders: StateFlow<List<CreditTopUpOrder>> = _allCreditOrders.asStateFlow()

    private val _isAuthSignedIn = MutableStateFlow(runCatching { Firebase.auth.currentUser != null }.getOrDefault(false))
    val isAuthSignedIn: StateFlow<Boolean> = _isAuthSignedIn.asStateFlow()

    private val _entitlementLoading = MutableStateFlow(false)
    val entitlementLoading: StateFlow<Boolean> = _entitlementLoading.asStateFlow()

    /**
     * Strictly account-bound entitlement: signed-out guests ALWAYS see Free/Guest state
     * (planType = "free", aiCredits = 0) so another account's Pro perks never linger after logout.
     */
    val entitlement: StateFlow<UserEntitlement> = combine(
        repo.preferencesFlow,
        _isAuthSignedIn,
    ) { prefs, signedIn ->
        if (!signedIn) {
            UserEntitlement(
                planType = "free",
                aiCredits = 0,
                proExpiresAtMs = 0L,
                creditsResetAtMs = 0L,
                adsWatched = 0,
                paymentMethod = "",
                countryCode = prefs.preferredCountryCode,
            )
        } else {
            prefs.toEntitlement()
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserEntitlement(planType = "free", aiCredits = 0))

    private val _showSubscriptionSheet = MutableStateFlow(false)
    val showSubscriptionSheet: StateFlow<Boolean> = _showSubscriptionSheet.asStateFlow()

    private val _openSubscriptionFocusCards = MutableStateFlow(false)
    val openSubscriptionFocusCards: StateFlow<Boolean> = _openSubscriptionFocusCards.asStateFlow()

    private val _subscriptionPromptReason = MutableStateFlow<String?>(null)
    val subscriptionPromptReason: StateFlow<String?> = _subscriptionPromptReason.asStateFlow()

    private val _celebrationEvent = MutableStateFlow<CelebrationEvent?>(null)
    val celebrationEvent: StateFlow<CelebrationEvent?> = _celebrationEvent.asStateFlow()

    private val giftRepo = FirestoreGiftRepository(app)
    private val _receivedProGifts = MutableStateFlow<List<ProGift>>(emptyList())
    val receivedProGifts: StateFlow<List<ProGift>> = _receivedProGifts.asStateFlow()

    private val _sentProGifts = MutableStateFlow<List<ProGift>>(emptyList())
    val sentProGifts: StateFlow<List<ProGift>> = _sentProGifts.asStateFlow()

    private val _giftSending = MutableStateFlow(false)
    val giftSending: StateFlow<Boolean> = _giftSending.asStateFlow()

    private val _showGiftFlow = MutableStateFlow(false)
    val showGiftFlow: StateFlow<Boolean> = _showGiftFlow.asStateFlow()

    private val _activeGiftFlowRecipient = MutableStateFlow<ArenaUserProfile?>(null)
    val activeGiftFlowRecipient: StateFlow<ArenaUserProfile?> = _activeGiftFlowRecipient.asStateFlow()

    private val _activeRevealGift = MutableStateFlow<ProGift?>(null)
    val activeRevealGift: StateFlow<ProGift?> = _activeRevealGift.asStateFlow()

    private val _paymentSuccessState = MutableStateFlow<Pair<String, String>?>(null)
    val paymentSuccessState: StateFlow<Pair<String, String>?> = _paymentSuccessState.asStateFlow()

    private var receivedGiftsListenerJob: Job? = null
    private var sentGiftsListenerJob: Job? = null

    private val walletRepo = FirestoreWalletRepository(app)
    private val _walletCard = MutableStateFlow<WalletCard?>(null)
    val walletCard: StateFlow<WalletCard?> = _walletCard.asStateFlow()

    private val _walletTransactions = MutableStateFlow<List<WalletTransaction>>(emptyList())
    val walletTransactions: StateFlow<List<WalletTransaction>> = _walletTransactions.asStateFlow()

    private val _savedPaymentCards = MutableStateFlow<List<SavedPaymentCard>>(emptyList())
    val savedPaymentCards: StateFlow<List<SavedPaymentCard>> = _savedPaymentCards.asStateFlow()

    private val _walletBusy = MutableStateFlow(false)
    val walletBusy: StateFlow<Boolean> = _walletBusy.asStateFlow()

    private val _showPaymentMethods = MutableStateFlow(false)
    val showPaymentMethods: StateFlow<Boolean> = _showPaymentMethods.asStateFlow()

    private var walletCardListenerJob: Job? = null
    private var walletTxListenerJob: Job? = null
    private var savedCardsListenerJob: Job? = null

    private val _cityCatalogLoadingCountry = MutableStateFlow<String?>(null)
    val cityCatalogLoadingCountry: StateFlow<String?> = _cityCatalogLoadingCountry.asStateFlow()

    private val _cityCatalogError = MutableStateFlow<String?>(null)
    val cityCatalogError: StateFlow<String?> = _cityCatalogError.asStateFlow()

    private val _cityTravelArrivalBanner = MutableStateFlow<ActiveCityJourney?>(null)
    val cityTravelArrivalBanner: StateFlow<ActiveCityJourney?> = _cityTravelArrivalBanner.asStateFlow()

    private val _travelBusy = MutableStateFlow(false)
    val travelBusy: StateFlow<Boolean> = _travelBusy.asStateFlow()

    val aiTasks: StateFlow<List<ScheduledAiTaskEntity>> = repo.aiTasksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val aiMessages: StateFlow<List<AiChatMessageEntity>> = repo.aiMessagesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val groqAgent = GroqAiAgentService()
    val isAiConfigured: Boolean get() = groqAgent.isConfigured

    private val appUpdateRepo = FirestoreAppUpdateRepository(app)
    private val _activeAppUpdate = MutableStateFlow<AppUpdateRelease?>(null)
    val activeAppUpdate: StateFlow<AppUpdateRelease?> = _activeAppUpdate.asStateFlow()

    private val _appUpdateHistory = MutableStateFlow<List<AppUpdateRelease>>(emptyList())
    val appUpdateHistory: StateFlow<List<AppUpdateRelease>> = _appUpdateHistory.asStateFlow()

    private val _githubReleases = MutableStateFlow<List<GitHubReleaseInfo>>(emptyList())
    val githubReleases: StateFlow<List<GitHubReleaseInfo>> = _githubReleases.asStateFlow()

    private val _githubReleasesLoading = MutableStateFlow(false)
    val githubReleasesLoading: StateFlow<Boolean> = _githubReleasesLoading.asStateFlow()

    private val _githubReleasesError = MutableStateFlow<String?>(null)
    val githubReleasesError: StateFlow<String?> = _githubReleasesError.asStateFlow()

    val updateDownloadState: StateFlow<UpdateDownloadState> = AppUpdateDownloadService.state

    private val _showAppUpdateModal = MutableStateFlow(false)
    val showAppUpdateModal: StateFlow<Boolean> = _showAppUpdateModal.asStateFlow()

    private val _whatsNewVersionLabel = MutableStateFlow<String?>(null)
    val whatsNewVersionLabel: StateFlow<String?> = _whatsNewVersionLabel.asStateFlow()

    private var appUpdateListenerJob: Job? = null
    private var appUpdateHistoryListenerJob: Job? = null
    private var autoUpdateCheckedThisSession = false

    private val _aiBusy = MutableStateFlow(false)
    val aiBusy: StateFlow<Boolean> = _aiBusy.asStateFlow()

    private val _aiError = MutableStateFlow<String?>(null)
    val aiError: StateFlow<String?> = _aiError.asStateFlow()

    private val audioManager = app.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val _mediaVolumePercent = MutableStateFlow(readMediaVolumePercent())
    val mediaVolumePercent: StateFlow<Int> = _mediaVolumePercent.asStateFlow()

    private var exploreListenerJob: Job? = null
    private var favoritesListenerJob: Job? = null
    private var storiesListenerJob: Job? = null
    private var myRecsListenerJob: Job? = null
    private var allRecsListenerJob: Job? = null
    private var myBugsListenerJob: Job? = null
    private var allBugsListenerJob: Job? = null
    private var myUtilityRecsListenerJob: Job? = null
    private var allUtilityRecsListenerJob: Job? = null
    private var myCreditOrdersListenerJob: Job? = null
    private var allCreditOrdersListenerJob: Job? = null
    private var subscriptionListenerJob: Job? = null
    private var arenaProfileListenerJob: Job? = null
    private var arenaContactsListenerJob: Job? = null
    private var arenaEventsListenerJob: Job? = null
    private var arenaCosmeticsListenerJob: Job? = null
    private var ownedCosmeticsListenerJob: Job? = null
    private var arenaDirectoryListenerJob: Job? = null
    private var homeBannersListenerJob: Job? = null
    private var arenaOutboxRetryJob: Job? = null
    private var arenaDmRoomsListenerJob: Job? = null
    private var arenaGlobalRoomListenerJob: Job? = null
    private var arenaMessagesListenerJob: Job? = null
    private var arenaAnnouncementsListenerJob: Job? = null
    private var arenaBlockedListenerJob: Job? = null
    private var arenaReportsListenerJob: Job? = null
    private var suspendedProfilesListenerJob: Job? = null
    private var arenaWallpapersListenerJob: Job? = null
    private var adminSecurityListenerJob: Job? = null
    private var userSurveysListenerJob: Job? = null
    private var arenaTypingClearJob: Job? = null
    private var activePeerProfileJob: Job? = null
    private var followingListenerJob: Job? = null
    private var activeEventRoomJob: Job? = null
    private var activeChatRoomJob: Job? = null
    private var presenceHeartbeatJob: Job? = null
    private val roomUnreadListenerJobs = mutableMapOf<String, Job>()
    private var isAppInForeground: Boolean = true
    private var friendDuelsListenerJob: Job? = null
    private var userAlarmsListenerJob: Job? = null
    private var initialCloudAlarmsPushed: Boolean = false
    private val pendingPlaybackCommands = mutableListOf<PlaybackCommand>()
    private var playbackBootJob: Job? = null
    private val rewardedDuelIds = mutableSetOf<String>()
    private var lastPresenceTouchMs: Long = 0L
    private var lastTypingPingMs: Long = 0L
    private var activeTypingSent: Boolean = false
    private var lastTypingChatId: String = ""
    private var typingWriteJob: Job? = null
    private var activeCloudUid: String? = null
    private var lastManualDowngradeMs: Long = 0L
    private var lastLocalCreditConsumeMs: Long = 0L
    private var notifSyncReady = false
    private var notifBaselineMs: Long = 0L
    private val notifSeenKeys = java.util.Collections.synchronizedSet(mutableSetOf<String>())
    private var notifSeedCompleted = false
    private var lastAutoReplySaveMs: Long = 0L
    private var lastHandledDuelRemindMs: Long = 0L

    private val arenaOutboxMutex = Mutex()
    private val connectivityManager = app.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private var networkCallbackRegistered = false
    private val arenaNetworkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            refreshNetworkConnectivityState()
        }

        override fun onLost(network: Network) {
            val online = checkCurrentOnlineState()
            _isDeviceOnline.value = online
            if (!online) stopAtmosphereMusic()
        }

        override fun onUnavailable() {
            _isDeviceOnline.value = false
            stopAtmosphereMusic()
        }

        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            val online = checkCurrentOnlineState()
            _isDeviceOnline.value = online
            if (online) {
                viewModelScope.launch { flushArenaOutbox() }
                evaluateAtmosphereMusic()
            } else {
                stopAtmosphereMusic()
            }
        }
    }

    private fun checkCurrentOnlineState(): Boolean {
        val cm = connectivityManager ?: return true
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
            !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        ) {
            return false
        }
        return true
    }

    fun refreshNetworkConnectivityState() {
        val online = checkCurrentOnlineState()
        _isDeviceOnline.value = online
        if (online) {
            viewModelScope.launch { flushArenaOutbox() }
            evaluateAtmosphereMusic()
        } else {
            stopAtmosphereMusic()
        }
    }

    private val _isDeviceOnline = MutableStateFlow(checkCurrentOnlineState())
    val isDeviceOnline: StateFlow<Boolean> = _isDeviceOnline.asStateFlow()

    private val _arenaProfileLoaded = MutableStateFlow(false)
    val arenaProfileLoaded: StateFlow<Boolean> = _arenaProfileLoaded.asStateFlow()

    private val _arenaProfile = MutableStateFlow<ArenaUserProfile?>(null)
    val arenaProfile: StateFlow<ArenaUserProfile?> = _arenaProfile.asStateFlow()

    private val _arenaContacts = MutableStateFlow<List<ArenaContact>>(emptyList())
    val arenaContacts: StateFlow<List<ArenaContact>> = _arenaContacts.asStateFlow()

    private val _arenaEvents = MutableStateFlow<List<ArenaEventBanner>>(emptyList())
    val arenaEvents: StateFlow<List<ArenaEventBanner>> = _arenaEvents.asStateFlow()

    private val _arenaCosmetics = MutableStateFlow<List<ArenaCosmeticItem>>(emptyList())
    val arenaCosmetics: StateFlow<List<ArenaCosmeticItem>> = _arenaCosmetics.asStateFlow()

    private val _arenaCosmeticsLoaded = MutableStateFlow(false)
    val arenaCosmeticsLoaded: StateFlow<Boolean> = _arenaCosmeticsLoaded.asStateFlow()

    private val _ownedCosmeticIds = MutableStateFlow<Set<String>>(emptySet())
    val ownedCosmeticIds: StateFlow<Set<String>> = _ownedCosmeticIds.asStateFlow()

    private val _arenaDirectory = MutableStateFlow<List<ArenaDirectoryMember>>(emptyList())
    val arenaDirectory: StateFlow<List<ArenaDirectoryMember>> = _arenaDirectory.asStateFlow()

    private val _arenaDirectoryLoaded = MutableStateFlow(false)
    val arenaDirectoryLoaded: StateFlow<Boolean> = _arenaDirectoryLoaded.asStateFlow()

    private val _peerProfilesCache = MutableStateFlow<Map<String, ArenaUserProfile>>(emptyMap())
    val peerProfilesCache: StateFlow<Map<String, ArenaUserProfile>> = _peerProfilesCache.asStateFlow()

    private val _arenaAnnouncements = MutableStateFlow<Map<String, ArenaAnnouncement>>(emptyMap())
    val arenaAnnouncements: StateFlow<Map<String, ArenaAnnouncement>> = _arenaAnnouncements.asStateFlow()

    private val _arenaBlockedUsers = MutableStateFlow<Map<String, String>>(emptyMap())
    val arenaBlockedUsers: StateFlow<Map<String, String>> = _arenaBlockedUsers.asStateFlow()

    private val _arenaSafetyReports = MutableStateFlow<List<ArenaSafetyReport>>(emptyList())
    val arenaSafetyReports: StateFlow<List<ArenaSafetyReport>> = _arenaSafetyReports.asStateFlow()

    private val _suspendedProfiles = MutableStateFlow<List<ArenaUserProfile>>(emptyList())
    val suspendedProfiles: StateFlow<List<ArenaUserProfile>> = _suspendedProfiles.asStateFlow()

    private val _followCountsByUid = MutableStateFlow<Map<String, Pair<Int, Int>>>(emptyMap())
    val followCountsByUid: StateFlow<Map<String, Pair<Int, Int>>> = _followCountsByUid.asStateFlow()

    private val peerProfilesInFlight = mutableSetOf<String>()
    private val peerProfilesAttempted = mutableSetOf<String>()
    private val deliveredAttemptedIds = java.util.Collections.synchronizedSet(mutableSetOf<String>())
    private val readAttemptedIds = java.util.Collections.synchronizedSet(mutableSetOf<String>())
    private var lastAutoSyncedDirectoryKey: String = ""
    private var lastMergedSleepSyncKey: String = ""

    private val _homeBanners = MutableStateFlow<List<HomeBanner>>(emptyList())
    val homeBanners: StateFlow<List<HomeBanner>> = _homeBanners.asStateFlow()

    private val _homeBannersLoaded = MutableStateFlow(false)
    val homeBannersLoaded: StateFlow<Boolean> = _homeBannersLoaded.asStateFlow()

    private val _advertisements = MutableStateFlow<List<AppAdvertisement>>(emptyList())
    val advertisements: StateFlow<List<AppAdvertisement>> = _advertisements.asStateFlow()
    private var advertisementsListenerJob: Job? = null

    private val _roboBroadcasts = MutableStateFlow<List<RoboBroadcast>>(emptyList())
    val roboBroadcasts: StateFlow<List<RoboBroadcast>> = _roboBroadcasts.asStateFlow()
    private var roboBroadcastsListenerJob: Job? = null

    private val _adminTargetedNotifications = MutableStateFlow<List<AdminTargetedNotification>>(emptyList())
    val adminTargetedNotifications: StateFlow<List<AdminTargetedNotification>> = _adminTargetedNotifications.asStateFlow()
    private var adminNotificationsListenerJob: Job? = null

    private val _paymentControls = MutableStateFlow(PaymentControlFlags())
    val paymentControls: StateFlow<PaymentControlFlags> = _paymentControls.asStateFlow()
    private var paymentControlsListenerJob: Job? = null

    val xpHistory: StateFlow<List<XpHistoryEntry>> = preferences
        .map { prefs -> decodeXpHistoryJson(prefs.xpHistoryJson) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todaySleepMinutes: StateFlow<Int> = combine(
        preferences,
        _arenaProfile,
    ) { prefs, profile ->
        maxOf(prefs.todaySleepMinutes(), profile?.todaySleepMinutes ?: 0)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val avgSleepMinutes: StateFlow<Int> = combine(
        preferences,
        _arenaProfile,
    ) { prefs, profile ->
        maxOf(prefs.averageSleepMinutes(), profile?.avgSleepMinutes ?: 0)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val dreamGuardStats: StateFlow<DreamGuardStats> = combine(
        _arenaProfile,
        preferences,
    ) { profile, prefs ->
        if (profile != null) {
            DreamGuardStats.fromProfile(profile)
        } else {
            decodeDreamGuardJson(prefs.dreamGuardJson)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DreamGuardStats())

    val joinedEventIds: StateFlow<Set<String>> = preferences
        .map { it.joinedEventIds }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val countryMemberCounts: StateFlow<Map<String, Int>> = _arenaDirectory
        .map { list ->
            list.mapNotNull { member ->
                val code = member.homeServerCode.ifBlank { member.countryCode }.trim().uppercase()
                code.takeIf { it.isNotBlank() }
            }
                .groupingBy { it }
                .eachCount()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private fun decodeXpHistoryJson(json: String): List<XpHistoryEntry> = runCatching {
        val arr = org.json.JSONArray(json)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                add(
                    XpHistoryEntry(
                        id = obj.optString("id", "xp_$i"),
                        sourceTitle = obj.optString("sourceTitle", "Sleep Activity"),
                        xpDelta = obj.optInt("xpDelta", 0),
                        category = obj.optString("category", "Sleep"),
                        timestampMs = obj.optLong("timestampMs", 0L),
                    ),
                )
            }
        }.take(40)
    }.getOrDefault(emptyList())

    private fun friendlyXpSourceLabel(reason: String): Pair<String, String> = when (reason.lowercase()) {
        "sleep_timer" -> "Sleep Timer Session" to "Sleep"
        "breathing" -> "Calm Breathing Session" to "Wellness"
        "daily_checkin" -> "Daily Check-In Bonus" to "Streak"
        "story" -> "Read Nightly Journal" to "Read"
        "cheer" -> "Sent Kind Cheer" to "Community"
        "arena challenge" -> "Completed Arena Challenge" to "Arena"
        "event_join" -> "Joined Arena Event" to "Event"
        "dream_guard" -> "Dream Guard Session" to "Game"
        "dream_guard_dawn" -> "Dream Guard Dawn Victory" to "Game"
        else -> reason.replace("_", " ").replaceFirstChar { it.uppercase() } to "Sleep"
    }

    private val _detectedCountryCode = MutableStateFlow(SubscriptionPricingHelper.detectCountryCode(app).uppercase())
    private val _activeLoungeCountryCode = MutableStateFlow(_detectedCountryCode.value)
    val activeLoungeCountryCode: StateFlow<String> = _activeLoungeCountryCode.asStateFlow()

    val effectiveHomeServerCode: StateFlow<String> = combine(
        _arenaProfile,
        preferences,
        _detectedCountryCode,
    ) { profile, prefs, detected ->
        val raw = profile?.homeServerCode?.trim().takeIf { !it.isNullOrBlank() && it.length == 2 }
            ?: prefs.homeServerCode.trim().takeIf { it.length == 2 }
            ?: profile?.countryCode?.trim().takeIf { !it.isNullOrBlank() && it.length == 2 }
            ?: prefs.preferredCountryCode.trim().takeIf { it.length == 2 }
            ?: detected.trim().takeIf { it.length == 2 }
            ?: java.util.Locale.getDefault().country.trim().takeIf { it.length == 2 }
            ?: "US"
        raw.uppercase()
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        _detectedCountryCode.value.ifBlank { "US" }.uppercase(),
    )

    val activeLoungeChatId: StateFlow<String> = _activeLoungeCountryCode
        .map { arenaLoungeChatIdFor(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), arenaLoungeChatIdFor(_detectedCountryCode.value))

    val activeLoungeTitle: StateFlow<String> = _activeLoungeCountryCode
        .map { code -> loungeTitleForCountry(code) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), loungeTitleForCountry(_detectedCountryCode.value))

    private val _arenaDmRooms = MutableStateFlow<List<ArenaChatRoom>>(emptyList())
    val arenaDmRooms: StateFlow<List<ArenaChatRoom>> = _arenaDmRooms.asStateFlow()

    private val _arenaGlobalRoom = MutableStateFlow<ArenaChatRoom?>(null)
    val arenaGlobalRoom: StateFlow<ArenaChatRoom?> = _arenaGlobalRoom.asStateFlow()

    private val _activeArenaChatId = MutableStateFlow<String?>(null)
    val activeArenaChatId: StateFlow<String?> = _activeArenaChatId.asStateFlow()

    private val _activeArenaRoomTitle = MutableStateFlow(loungeTitleForCountry(_detectedCountryCode.value))
    val activeArenaRoomTitle: StateFlow<String> = _activeArenaRoomTitle.asStateFlow()

    private val _activeArenaMemberUids = MutableStateFlow<List<String>>(emptyList())
    val activeArenaMemberUids: StateFlow<List<String>> = _activeArenaMemberUids.asStateFlow()

    private val _activeEventRoom = MutableStateFlow<ArenaChatRoom?>(null)
    val activeEventRoom: StateFlow<ArenaChatRoom?> = _activeEventRoom.asStateFlow()

    private val _activeArenaRoom = MutableStateFlow<ArenaChatRoom?>(null)
    val activeArenaRoom: StateFlow<ArenaChatRoom?> = _activeArenaRoom.asStateFlow()

    private val _roomMessagesByChatId = MutableStateFlow<Map<String, List<ArenaMessage>>>(emptyMap())
    private val _loadedChatIds = MutableStateFlow<Set<String>>(emptySet())

    private val _isActiveChatLoading = MutableStateFlow(false)
    val isActiveChatLoading: StateFlow<Boolean> = _isActiveChatLoading.asStateFlow()

    private val _followingUids = MutableStateFlow<Set<String>>(emptySet())
    val followingUids: StateFlow<Set<String>> = _followingUids.asStateFlow()

    private val _friendDuels = MutableStateFlow<List<FriendMemoryDuel>>(emptyList())
    val friendDuels: StateFlow<List<FriendMemoryDuel>> = _friendDuels.asStateFlow()

    private val _activeFriendDuelId = MutableStateFlow<String?>(null)
    val activeFriendDuelId: StateFlow<String?> = _activeFriendDuelId.asStateFlow()

    private val _cloudArenaMessages = MutableStateFlow<List<ArenaMessage>>(emptyList())

    val arenaOutbox: StateFlow<List<ArenaOutboxEntity>> = repo.arenaOutboxFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeArenaMessages: StateFlow<List<ArenaMessage>> = combine(
        _cloudArenaMessages,
        arenaOutbox,
        _activeArenaChatId,
    ) { cloudList, outboxList, activeChatId ->
        val uid = activeCloudUid ?: Firebase.auth.currentUser?.uid
        val outboxIds = outboxList.mapTo(HashSet()) { it.id }
        val visibleCloud = if (uid.isNullOrBlank()) {
            cloudList
        } else {
            cloudList.filter { uid !in it.deletedForUids }
        }.map { msg ->
            if (!msg.isPendingLocal && msg.id in outboxIds) msg.copy(isPendingLocal = true) else msg
        }
        val cloudIds = visibleCloud.mapTo(HashSet()) { it.id }
        val pendingForChat = if (activeChatId.isNullOrBlank()) {
            emptyList()
        } else {
            outboxList
                .filter { it.chatId == activeChatId && it.id !in cloudIds }
                .map { it.toPendingArenaMessage() }
        }
        (visibleCloud + pendingForChat).sortedBy { it.createdAt }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val arenaUnreadCountsByChat: StateFlow<Map<String, Int>> = combine(
        _arenaDmRooms,
        _arenaGlobalRoom,
        _roomMessagesByChatId,
        preferences,
        _activeArenaChatId,
    ) { dmRooms, globalRoom, roomMessagesMap, prefs, openChatId ->
        val myUid = activeCloudUid ?: Firebase.auth.currentUser?.uid
        if (myUid.isNullOrBlank()) return@combine emptyMap()
        val blockedKeys = _arenaBlockedUsers.value.keys
        val lastReadMap = parseArenaLastReadMap(prefs.arenaLastReadJson)
        val allRooms = (dmRooms + listOfNotNull(globalRoom)).distinctBy { it.id }
        buildMap {
            for (room in allRooms) {
                if (room.id == openChatId) {
                    put(room.id, 0)
                    continue
                }
                val lastReadMs = lastReadMap[room.id] ?: 0L
                val cachedMsgs = roomMessagesMap[room.id]
                val count = if (cachedMsgs != null) {
                    cachedMsgs.count { msg ->
                        msg.senderUid != myUid &&
                            msg.senderUid !in blockedKeys &&
                            myUid !in msg.readByUids &&
                            myUid !in msg.deletedForUids &&
                            msg.createdAt > lastReadMs
                    }
                } else {
                    if (
                        room.lastMessageAtMs > lastReadMs &&
                        room.lastMessageSenderUid.isNotBlank() &&
                        room.lastMessageSenderUid != myUid &&
                        room.lastMessageSenderUid !in blockedKeys &&
                        !room.lastMessageId.startsWith("init_")
                    ) {
                        1
                    } else {
                        0
                    }
                }
                if (count > 0) put(room.id, count)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val totalArenaUnreadCount: StateFlow<Int> = arenaUnreadCountsByChat
        .map { counts -> counts.values.sum() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _arenaBusy = MutableStateFlow(false)
    val arenaBusy: StateFlow<Boolean> = _arenaBusy.asStateFlow()

    private val _arenaError = MutableStateFlow<String?>(null)
    val arenaError: StateFlow<String?> = _arenaError.asStateFlow()

    private val _prayerDetectingLocation = MutableStateFlow(false)
    val prayerDetectingLocation: StateFlow<Boolean> = _prayerDetectingLocation.asStateFlow()

    private val _prayerPreviewReciterId = MutableStateFlow<String?>(null)
    val prayerPreviewReciterId: StateFlow<String?> = _prayerPreviewReciterId.asStateFlow()

    private val _prayerCachingReciterId = MutableStateFlow<String?>(null)
    val prayerCachingReciterId: StateFlow<String?> = _prayerCachingReciterId.asStateFlow()

    private val _adhanCacheVersion = MutableStateFlow(0)
    val adhanCacheVersion: StateFlow<Int> = _adhanCacheVersion.asStateFlow()

    private var previewPlayer: MediaPlayer? = null
    private var atmospherePlayer: MediaPlayer? = null
    private var atmosphereUrl: String? = null
    private var atmospherePreparing: Boolean = false
    private var atmosphereMonitorJob: Job? = null

    init {
        viewModelScope.launch {
            CountryCatalog.ensureLoaded(app)
            ReminderScheduler.ensureChannel(app)
            ArenaNotificationHelper.ensureChannel(app)
            registerArenaNetworkMonitor()
            val initialPrefs = repo.preferencesFlow.first()

            // Seed the welcoming notification on first app launch
            if (!initialPrefs.welcomeNotificationSeeded) {
                val welcomeTitle = "Welcome to Smilesleep"
                val welcomeBody = "Enable permissions in Settings to enjoy uninterrupted screen-off sleep audio, full phone music search, and exact wake-up alarms."
                repo.insertNotification(
                    AppNotificationEntity(
                        title = welcomeTitle,
                        body = welcomeBody,
                        type = "WELCOME",
                        targetScreen = NotificationTarget.SETTINGS.name,
                        isRead = false,
                    ),
                )
                repo.setWelcomeNotificationSeeded(true)
                ReminderScheduler.postSystemNotification(
                    context = app,
                    notificationId = ReminderScheduler.NOTIF_ID_WELCOME,
                    title = welcomeTitle,
                    body = welcomeBody,
                    target = NotificationTarget.SETTINGS,
                )
            }

            // Ensure daily Bedtime (10 PM) and local Fajr reminders stay scheduled
            ReminderScheduler.scheduleBedtimeReminder(
                app,
                enabled = initialPrefs.bedtimeReminderEnabled,
                hour = initialPrefs.bedtimeHour,
                minute = initialPrefs.bedtimeMinute,
            )
            ReminderScheduler.scheduleFajrReminder(
                app,
                enabled = initialPrefs.fajrReminderEnabled,
            )
            PrayerAdhanScheduler.syncAll(app, initialPrefs)
            val homeCc = initialPrefs.homeServerCode.trim().uppercase()
            val savedLoungeCc = initialPrefs.selectedLoungeCountryCode.trim().uppercase()
            val startupCc = when {
                homeCc.length == 2 -> homeCc
                savedLoungeCc.length == 2 -> savedLoungeCc
                else -> ""
            }
            if (startupCc.length == 2) {
                _activeLoungeCountryCode.value = startupCc
            }
            if (Firebase.auth.currentUser != null) {
                normalizeAndPersistEntitlement(initialPrefs.toEntitlement(), syncCloud = false)
            } else {
                _isAuthSignedIn.value = false
                repo.clearEntitlementForLogout()
            }
        }

        // Soft Morning (4-11 AM) & Night (8 PM-4 AM) ambient background music while idle
        viewModelScope.launch {
            combine(
                preferences.map { it.ambientAtmosphereMusicEnabled }.distinctUntilChanged(),
                playback.map { it.isPlaying || it.isAmbientPlaying }.distinctUntilChanged(),
                _prayerPreviewReciterId.map { it != null }.distinctUntilChanged(),
                _isDeviceOnline,
            ) { _, _, _, _ -> Unit }.collect {
                evaluateAtmosphereMusic()
            }
        }
        atmosphereMonitorJob = viewModelScope.launch {
            while (true) {
                delay(30_000L)
                evaluateAtmosphereMusic()
            }
        }

        // Load public dynamic Home Banners immediately (works for guests & signed-in users)
        homeBannersListenerJob = viewModelScope.launch {
            repo.observeHomeBanners().collect { res ->
                res.onSuccess { list ->
                    _homeBanners.value = list
                    _homeBannersLoaded.value = true
                }.onFailure {
                    _homeBannersLoaded.value = true
                }
            }
        }

        // Load active top ticker Advertisements publicly (works immediately on app open)
        advertisementsListenerJob = viewModelScope.launch {
            repo.observeAllAdvertisements().collect { res ->
                res.onSuccess { list ->
                    _advertisements.value = list
                }
            }
        }

        // Load cached & live global Payment Control flags (Card always remains enabled)
        viewModelScope.launch {
            val cached = repo.preferencesFlow.first().paymentControlsJson
            if (cached.isNotBlank()) {
                _paymentControls.value = PaymentControlFlags.fromJson(cached)
            }
        }
        paymentControlsListenerJob = viewModelScope.launch {
            repo.cloudAdminExtras.observePaymentControls().collect { flags ->
                _paymentControls.value = flags
                repo.preferencesStore.setPaymentControlsJson(flags.toJson())
            }
        }

        // Start real-time In-App Update listener & restore downloaded APK state (if still newer than installed)
        viewModelScope.launch {
            val prefs = repo.preferencesFlow.first()
            val installedCode = VersionHelper.currentInstalledCode()

            // Post-upgrade cleanup & celebratory "What's New" banner
            if (prefs.updateLastSeenInstalledCode in 1 until installedCode) {
                _whatsNewVersionLabel.value = VersionHelper.currentInstalledDisplay()
                AppUpdateInstaller.cleanupOldApks(app)
                AppUpdateReminderReceiver.cancel(app)
                AppUpdateNotificationHelper.cancelInstallNotifications(app)
                repo.preferencesStore.clearDownloadedUpdate()
                repo.preferencesStore.setUpdateLastSeenInstalledCode(installedCode)
            } else if (prefs.updateLastSeenInstalledCode == 0) {
                repo.preferencesStore.setUpdateLastSeenInstalledCode(installedCode)
            }

            if (prefs.updateDownloadedVersionCode > 0 && prefs.updateDownloadedApkPath.isNotBlank()) {
                if (installedCode >= prefs.updateDownloadedVersionCode) {
                    AppUpdateInstaller.cleanupOldApks(app)
                    AppUpdateReminderReceiver.cancel(app)
                    AppUpdateNotificationHelper.cancelInstallNotifications(app)
                    repo.preferencesStore.clearDownloadedUpdate()
                } else {
                    AppUpdateDownloadService.restorePersistedReadyState(
                        apkPath = prefs.updateDownloadedApkPath,
                        versionName = prefs.updateDownloadedVersionName,
                        versionCode = prefs.updateDownloadedVersionCode,
                        releaseTag = prefs.updateDownloadedReleaseTag,
                        sizeBytes = prefs.updateDownloadedSizeBytes,
                    )
                }
            }
        }

        appUpdateListenerJob = viewModelScope.launch {
            appUpdateRepo.observeActiveUpdate().collect { res ->
                res.onSuccess { release ->
                    _activeAppUpdate.value = release
                    if (release != null && release.isValidForDelivery()) {
                        val isNewer = VersionHelper.isNewerThanInstalled(
                            remoteVersionCode = release.versionCode,
                            remoteVersionName = release.versionName.ifBlank { release.releaseTag },
                        )
                        if (isNewer) {
                            val prefs = repo.preferencesFlow.first()
                            val tagKey = release.releaseTag.ifBlank { release.displayVersion() }
                            if (prefs.updateLastNotifiedTag != tagKey) {
                                repo.preferencesStore.setUpdateLastNotifiedTag(tagKey)
                                AppUpdateNotificationHelper.postNewUpdateNotification(app, release)
                            }
                            // Per user instruction: do NOT send app update version announcements into Robo chat.
                            if (release.forceUpdate || prefs.updateDismissedTag != tagKey) {
                                _showAppUpdateModal.value = true
                            }
                        } else if (_showAppUpdateModal.value) {
                            _showAppUpdateModal.value = false
                        }
                    }
                    if (release?.mode == UPDATE_MODE_AUTO && !autoUpdateCheckedThisSession) {
                        maybeAutoPublishFromGitHub(release)
                    }
                }
            }
        }

        appUpdateHistoryListenerJob = viewModelScope.launch {
            appUpdateRepo.observeUpdateHistory().collect { res ->
                res.onSuccess { _appUpdateHistory.value = it }
            }
        }

        // Silent background retry loop guarantees queued messages flush as soon as internet & quota stabilize
        arenaOutboxRetryJob = viewModelScope.launch {
            while (true) {
                val waitMs = if (FirestoreQuotaGuard.isBackedOff()) {
                    FirestoreQuotaGuard.remainingCooldownMs().coerceIn(10_000L, 120_000L)
                } else {
                    12_000L
                }
                delay(waitMs)
                if (_isDeviceOnline.value &&
                    arenaOutbox.value.isNotEmpty() &&
                    Firebase.auth.currentUser != null &&
                    !FirestoreQuotaGuard.isBackedOff()
                ) {
                    flushArenaOutbox()
                }
            }
        }

        viewModelScope.launch {
            preferences.collect { prefs ->
                val snap = PlaybackBridge.snapshot.value
                if (!snap.isPlaying && snap.activeAmbientLevels.isEmpty()) {
                    val decoded = decodeMixerLevels(prefs.lastMixerJson)
                    if (decoded.isNotEmpty()) {
                        PlaybackBridge.update { it.copy(activeAmbientLevels = decoded, loopMode = prefs.loopMode, musicVolume = prefs.masterMusicVolume, fadeOutSeconds = prefs.defaultFadeOutSeconds) }
                    }
                }
            }
        }

        viewModelScope.launch {
            combine(preferences, alarms) { prefs, alarmList -> prefs to alarmList }
                .collect { (prefs, alarmList) ->
                    WidgetSyncHelper.saveState(app, prefs, alarmList)
                }
        }

        attachCloudListenersIfSignedIn()
    }

    fun refreshPermissions() {
        val prevAudioGranted = _permissions.value.audioLibraryGranted
        val next = PermissionHelper.checkSummary(app)
        _permissions.value = next
        _downloadedBytes.value = repo.getDownloadStorageBytes()
        if (!prevAudioGranted && next.audioLibraryGranted) {
            scanDeviceMusic()
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    private fun ensureServiceAndRun(command: PlaybackCommand) {
        val handler = PlaybackBridge.commandHandler
        if (handler != null) {
            PlaybackBridge.dispatch(command)
            return
        }
        synchronized(pendingPlaybackCommands) {
            pendingPlaybackCommands.add(command)
        }
        SmilesleepPlaybackService.startServiceIfNeeded(app)
        if (playbackBootJob?.isActive == true) return
        playbackBootJob = viewModelScope.launch {
            repeat(30) {
                val ready = PlaybackBridge.commandHandler
                if (ready != null) {
                    val toRun = synchronized(pendingPlaybackCommands) {
                        val copy = pendingPlaybackCommands.toList()
                        pendingPlaybackCommands.clear()
                        copy
                    }
                    toRun.forEach { ready.invoke(it) }
                    return@launch
                }
                kotlinx.coroutines.delay(70L)
            }
            val fallback = synchronized(pendingPlaybackCommands) {
                val copy = pendingPlaybackCommands.toList()
                pendingPlaybackCommands.clear()
                copy
            }
            fallback.forEach { PlaybackBridge.dispatch(it) }
        }
    }

    fun playTrack(track: TrackEntity) {
        if (!track.isPlayableInApp && track.externalUrl != null) {
            openExternalUrl(track.externalUrl)
            return
        }
        val baseQueue = tracks.value.filter { it.isPlayableInApp }
        val queue = if (baseQueue.any { it.id == track.id && it.uri == track.uri }) {
            baseQueue
        } else {
            listOf(track) + baseQueue
        }
        ensureServiceAndRun(PlaybackCommand.PlayTrack(track, queue))
    }

    fun togglePreviewTrack(track: TrackEntity) {
        val snap = playback.value
        val isSamePlaying = snap.isMusicPlaying && snap.activeTrack?.uri == track.uri && snap.activeTrack.id == track.id
        if (isSamePlaying) {
            ensureServiceAndRun(PlaybackCommand.TogglePlayPause)
        } else {
            playTrack(track)
        }
    }

    fun stopMusicPreview() {
        ensureServiceAndRun(PlaybackCommand.ClosePlayer)
    }

    fun togglePlayPause() {
        val snap = playback.value
        if (!snap.isPlaying && snap.activeTrack == null && snap.activeAmbientLevels.isEmpty()) {
            val savedMix = decodeMixerLevels(preferences.value.lastMixerJson)
                .ifEmpty { mapOf("rain" to 0.65f, "brown" to 0.25f) }
            ensureServiceAndRun(PlaybackCommand.SetAmbientLevels(savedMix, autoStart = true))
        } else {
            ensureServiceAndRun(PlaybackCommand.TogglePlayPause)
        }
    }

    fun stopAllPlayback() {
        ensureServiceAndRun(PlaybackCommand.ClosePlayer)
    }

    fun closePlayer() {
        ensureServiceAndRun(PlaybackCommand.ClosePlayer)
    }

    fun evaluateSleepActivityOnResume() {
        SleepActivityMonitor.onForegroundResume(app, repo)
    }

    fun completeSleepSession() {
        val snap = playback.value
        val wasActive = snap.isPlaying || snap.activeTrack != null || snap.activeAmbientLevels.isNotEmpty()
        val elapsedMinutes = when {
            snap.sleepTimerTotalMs > snap.sleepTimerRemainingMs && snap.sleepTimerTotalMs > 0L ->
                ((snap.sleepTimerTotalMs - snap.sleepTimerRemainingMs) / 60_000L).coerceIn(1L, 720L)
            snap.positionMs > 0L -> (snap.positionMs / 60_000L).coerceIn(1L, 720L)
            else -> 1L
        }
        ensureServiceAndRun(PlaybackCommand.CompleteSleep)
        if (wasActive) {
            showMessage("Sleep completed & saved (+25 XP)")
            awardSleepXp(xpDelta = 25L, minutesDelta = elapsedMinutes, countSession = true, reason = "sleep session")
        } else {
            showMessage("Start sleep audio first to record a session")
        }
    }

    fun seekTo(positionMs: Long) {
        ensureServiceAndRun(PlaybackCommand.SeekTo(positionMs))
    }

    fun nextTrack() {
        ensureServiceAndRun(PlaybackCommand.NextTrack)
    }

    fun previousTrack() {
        ensureServiceAndRun(PlaybackCommand.PreviousTrack)
    }

    fun cycleLoopMode() {
        val next = when (playback.value.loopMode) {
            LoopMode.ONE -> LoopMode.ALL
            LoopMode.ALL -> LoopMode.OFF
            LoopMode.OFF -> LoopMode.ONE
        }
        setLoopMode(next)
    }

    fun setLoopMode(mode: LoopMode) {
        ensureServiceAndRun(PlaybackCommand.SetLoopMode(mode))
        viewModelScope.launch { repo.setLoopMode(mode) }
    }

    fun setAmbientLevel(soundId: String, level: Float) {
        val current = playback.value.activeAmbientLevels.toMutableMap()
        if (level <= 0.01f) {
            current.remove(soundId)
        } else {
            current[soundId] = level.coerceIn(0f, 1f)
        }
        ensureServiceAndRun(PlaybackCommand.SetAmbientLevels(current, autoStart = level > 0.01f))
    }

    fun toggleAmbientSound(soundId: String, defaultLevel: Float) {
        val current = playback.value.activeAmbientLevels.toMutableMap()
        if (current.containsKey(soundId)) {
            current.remove(soundId)
            ensureServiceAndRun(PlaybackCommand.SetAmbientLevels(current, autoStart = current.isNotEmpty() && playback.value.isAmbientPlaying))
        } else {
            current[soundId] = defaultLevel
            ensureServiceAndRun(PlaybackCommand.SetAmbientLevels(current, autoStart = true))
        }
    }

    fun applyMixPreset(preset: MixPresetEntity) {
        val levels = decodeMixerLevels(preset.channelLevelsJson)
        ensureServiceAndRun(PlaybackCommand.SetAmbientLevels(levels, autoStart = true))
        showMessage("Playing ${preset.name}")
    }

    fun saveCurrentMixPreset(name: String) {
        val levels = playback.value.activeAmbientLevels
        if (levels.isEmpty()) {
            showMessage("Turn on at least one sleep sound first.")
            return
        }
        viewModelScope.launch {
            repo.saveMixPreset(name, levels)
            showMessage("Saved preset \"$name\"")
        }
    }

    fun deleteMixPreset(preset: MixPresetEntity) {
        viewModelScope.launch { repo.deleteMixPreset(preset) }
    }

    fun clearAllAmbient() {
        ensureServiceAndRun(PlaybackCommand.SetAmbientLevels(emptyMap(), autoStart = false))
    }

    fun setMusicVolume(volume: Float) {
        ensureServiceAndRun(PlaybackCommand.SetMusicVolume(volume))
        viewModelScope.launch { repo.setMasterMusicVolume(volume) }
    }

    fun setAmbientVolume(volume: Float) {
        ensureServiceAndRun(PlaybackCommand.SetAmbientVolume(volume))
    }

    fun applySleepAmbientLevels(levels: Map<String, Float>) {
        ensureServiceAndRun(PlaybackCommand.SetAmbientLevels(levels, autoStart = levels.isNotEmpty()))
    }

    fun startSleepTimer(minutes: Int, fadeOutSeconds: Int, autoWakeAfterEnd: Boolean) {
        ensureServiceAndRun(PlaybackCommand.StartSleepTimer(minutes, fadeOutSeconds, autoWakeAfterEnd))
        viewModelScope.launch {
            repo.setDefaultTimerMinutes(if (minutes > 0) minutes else preferences.value.defaultTimerMinutes)
            repo.setDefaultFadeOutSeconds(fadeOutSeconds)
            repo.setAutoWakeAfterTimer(autoWakeAfterEnd)
            if (minutes > 0 && autoWakeAfterEnd) {
                val wakeCal = Calendar.getInstance().apply {
                    add(Calendar.MINUTE, minutes)
                }
                val alarm = AlarmEntity(
                    label = "Sleep Timer Wake-Up",
                    hour = wakeCal.get(Calendar.HOUR_OF_DAY),
                    minute = wakeCal.get(Calendar.MINUTE),
                    repeatDaysMask = 0,
                    enabled = true,
                    ringtoneUri = "chime:sunrise",
                    ringtoneTitle = "Gentle Sunrise Chime",
                    fadeInSeconds = 30,
                    snoozeMinutes = 9,
                    vibrate = true,
                    isOneShotSleepWake = true,
                )
                val id = repo.replaceSleepWakeAlarm(alarm)
                AlarmScheduler.scheduleAlarm(app, alarm.copy(id = id))
                showMessage("Timer set for $minutes min • Wake alarm armed")
            } else if (minutes > 0) {
                showMessage("Sleep timer started ($minutes min)")
            } else {
                showMessage("Sleep timer off (looping)")
            }
        }
    }

    fun cancelSleepTimer() {
        ensureServiceAndRun(PlaybackCommand.CancelSleepTimer)
        showMessage("Sleep timer canceled")
    }

    fun scanDeviceMusic() {
        if (!PermissionHelper.hasAudioPermission(app)) {
            _permissions.value = PermissionHelper.checkSummary(app)
            showMessage("Grant audio access to scan songs on your phone.")
            return
        }
        if (_isScanningDevice.value) return
        viewModelScope.launch {
            _isScanningDevice.value = true
            try {
                val summary = repo.scanAndImportDeviceMusicDetailed()
                when {
                    summary.errorMessage != null -> showMessage("Scan failed: ${summary.errorMessage}")
                    summary.scannedCount == 0 -> showMessage("No audio files found in device storage")
                    summary.newlyAddedCount > 0 -> showMessage(
                        "Found ${summary.scannedCount} track${if (summary.scannedCount == 1) "" else "s"} (${summary.newlyAddedCount} new added)",
                    )
                    else -> showMessage("Synced ${summary.scannedCount} audio track${if (summary.scannedCount == 1) "" else "s"} on device")
                }
            } finally {
                _isScanningDevice.value = false
            }
        }
    }

    fun importAudioUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            uris.forEach { uri ->
                runCatching {
                    app.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                }
            }
            val added = repo.importSafUris(uris)
            showMessage(if (added > 0) "Imported $added audio file(s)" else "Selected file(s) already in library")
        }
    }

    fun lookupYouTubeUrl(url: String) {
        viewModelScope.launch {
            _ytState.value = YouTubeFetchUiState(isLoading = true)
            val result = repo.fetchYouTubeMetadata(url)
            result.onSuccess { meta ->
                _ytState.value = YouTubeFetchUiState(preview = meta)
            }.onFailure { err ->
                _ytState.value = YouTubeFetchUiState(error = err.message ?: "Failed to load YouTube link")
            }
        }
    }

    fun clearYouTubePreview() {
        _ytState.value = YouTubeFetchUiState()
    }

    fun saveYouTubeBookmark(metadata: YouTubeMetadata, optionalDirectAudioUrl: String?) {
        viewModelScope.launch {
            repo.saveYouTubeLink(metadata, optionalDirectAudioUrl)
            _ytState.value = YouTubeFetchUiState()
            showMessage("Saved \"${metadata.title}\"")
        }
    }

    fun addStreamAudio(url: String, title: String) {
        val clean = url.trim()
        if (!clean.startsWith("https://") && !clean.startsWith("http://")) {
            showMessage("Enter a valid https:// audio URL")
            return
        }
        viewModelScope.launch {
            repo.addStreamUrlTrack(clean, title)
            showMessage("Added stream link to library")
        }
    }

    fun downloadDirectAudio(url: String, title: String, thumbnailUrl: String? = null) {
        viewModelScope.launch {
            val result = repo.downloadAndSaveDirectAudio(url, title, thumbnailUrl)
            _downloadedBytes.value = repo.getDownloadStorageBytes()
            result.onSuccess { saved ->
                showMessage("Downloaded \"${saved.title}\" for offline sleep")
            }.onFailure { err ->
                showMessage(err.message ?: "Download failed")
            }
        }
    }

    fun cancelDownload() {
        repo.cancelDownload()
    }

    fun clearDownloadError() {
        repo.clearDownloadError()
    }

    fun clearAllDownloads() {
        viewModelScope.launch {
            val freed = repo.clearDownloadedTracks()
            _downloadedBytes.value = repo.getDownloadStorageBytes()
            showMessage("Cleared ${com.example.util.FormatUtils.formatBytes(freed)} of offline downloads")
        }
    }

    fun toggleFavorite(track: TrackEntity) {
        viewModelScope.launch {
            val nowFav = repo.toggleFavorite(track)
            if (PlaybackBridge.snapshot.value.activeTrack?.id == track.id) {
                PlaybackBridge.update { snap ->
                    snap.copy(activeTrack = snap.activeTrack?.copy(isFavorite = nowFav))
                }
            }
            showMessage(
                if (nowFav) "Saved \"${track.title}\" to favorites"
                else "Removed \"${track.title}\" from favorites",
            )
        }
    }

    fun toggleAnyFavorite(track: TrackEntity) {
        val localMatch = tracks.value.firstOrNull { it.id == track.id }
            ?: tracks.value.firstOrNull { track.uri.isNotBlank() && it.uri == track.uri }
        if (localMatch != null) {
            toggleFavorite(localMatch)
            return
        }
        val exploreMatch = _exploreState.value.tracks.firstOrNull {
            it.toPlayableTrackEntity().id == track.id ||
                (track.uri.isNotBlank() && it.audioUrl == track.uri)
        }
        if (exploreMatch != null) {
            toggleExploreFavorite(exploreMatch)
            return
        }
        if (track.id in 1L..999_999L) {
            toggleFavorite(track)
        } else {
            showMessage("Sign in with Google to save Explore songs to favorites.")
        }
    }

    fun deleteTrack(track: TrackEntity) {
        viewModelScope.launch {
            if (playback.value.activeTrack?.id == track.id) {
                stopAllPlayback()
            }
            repo.deleteTrack(track)
            _downloadedBytes.value = repo.getDownloadStorageBytes()
            showMessage("Removed \"${track.title}\"")
        }
    }

    fun openExternalUrl(url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            app.startActivity(intent)
        }.onFailure {
            showMessage("Could not open link on this device")
        }
    }

    // --- Alarms ---
    fun canCreateAnotherAlarm(): Boolean {
        val regularCount = alarms.value.count { !it.isOneShotSleepWake }
        return regularCount < FREE_MAX_ALARMS || entitlement.value.isProActive()
    }

    private suspend fun nextUniqueAlarmCreatedAt(): Long {
        val maxExisting = repo.getAllAlarmsOnce().maxOfOrNull { it.createdAt } ?: 0L
        return maxOf(System.currentTimeMillis(), maxExisting + 1L)
    }

    private suspend fun syncAlarmRecordToCloud(alarm: AlarmEntity) {
        val uid = activeCloudUid ?: runCatching { Firebase.auth.currentUser?.uid }.getOrNull() ?: return
        if (uid.isBlank()) return
        val prefsNow = repo.preferencesFlow.first()
        val cfg = com.example.alarm.AlarmChallengeCodec.configForAlarm(prefsNow.alarmChallengesJson, alarm.id)
        val cfgJson = if (cfg.hasActiveMission) cfg.toJson().toString() else ""
        repo.syncAlarmToCloud(alarm, cfgJson)
    }

    fun saveAlarm(alarm: AlarmEntity) {
        viewModelScope.launch {
            if (alarm.id == 0L && !alarm.isOneShotSleepWake && !canCreateAnotherAlarm()) {
                triggerSubscriptionPrompt(
                    "Free plan allows up to $FREE_MAX_ALARMS wake-up alarms. Watch 5 ads for Pro access and multi-alarm support!",
                )
                return@launch
            }
            val preparedAlarm = if (alarm.id == 0L) {
                alarm.copy(createdAt = nextUniqueAlarmCreatedAt())
            } else {
                alarm
            }
            val savedId = if (preparedAlarm.id == 0L) {
                repo.upsertAlarm(preparedAlarm)
            } else {
                repo.updateAlarm(preparedAlarm)
                preparedAlarm.id
            }
            val finalAlarm = preparedAlarm.copy(id = savedId)
            val triggerAt = AlarmScheduler.scheduleAlarm(app, finalAlarm)
            syncAlarmRecordToCloud(finalAlarm)
            if (finalAlarm.enabled && triggerAt != null) {
                val until = com.example.util.FormatUtils.timeUntilMillisText(triggerAt)
                showMessage("Alarm set • $until")
            } else {
                showMessage("Alarm saved")
            }
        }
    }

    fun toggleAlarmEnabled(alarm: AlarmEntity, enabled: Boolean) {
        viewModelScope.launch {
            repo.setAlarmEnabled(alarm.id, enabled)
            val updatedAlarm = alarm.copy(enabled = enabled)
            if (enabled) {
                val triggerAt = AlarmScheduler.scheduleAlarm(app, updatedAlarm)
                val until = triggerAt?.let { com.example.util.FormatUtils.timeUntilMillisText(it) } ?: ""
                showMessage("Alarm enabled $until".trim())
            } else {
                AlarmScheduler.cancelAlarm(app, alarm.id)
                showMessage("Alarm turned off")
            }
            syncAlarmRecordToCloud(updatedAlarm)
        }
    }

    fun saveAlarmWithChallenge(
        alarm: AlarmEntity,
        challengeConfig: com.example.alarm.AlarmChallengeConfig,
        newForceClosePin: String?,
        allowBypassFreeLimit: Boolean = false,
        onSavedId: (Long) -> Unit = {},
    ) {
        viewModelScope.launch {
            if (alarm.id == 0L && !alarm.isOneShotSleepWake && !allowBypassFreeLimit && !canCreateAnotherAlarm()) {
                triggerSubscriptionPrompt(
                    "Free plan allows up to $FREE_MAX_ALARMS wake-up alarms. Watch 5 ads for Pro access and multi-alarm support!",
                )
                return@launch
            }
            val preparedAlarm = if (alarm.id == 0L) {
                alarm.copy(createdAt = nextUniqueAlarmCreatedAt())
            } else {
                val existing = repo.getAlarmById(alarm.id)
                alarm.copy(createdAt = existing?.createdAt ?: alarm.createdAt)
            }
            val savedId = if (preparedAlarm.id == 0L) {
                repo.upsertAlarm(preparedAlarm)
            } else {
                repo.updateAlarm(preparedAlarm)
                preparedAlarm.id
            }
            val prefsNow = repo.preferencesFlow.first()
            val updatedJson = com.example.alarm.AlarmChallengeCodec.updateAlarmConfig(
                prefsNow.alarmChallengesJson,
                savedId,
                challengeConfig,
            )
            repo.setAlarmChallengesJson(updatedJson)
            if (!newForceClosePin.isNullOrBlank()) {
                val salt = com.example.alarm.EmergencyPinHelper.generateSaltHex()
                val hash = com.example.alarm.EmergencyPinHelper.hashPin(newForceClosePin, salt)
                repo.setAlarmForceClosePin(hash, salt)
            }
            val finalAlarm = preparedAlarm.copy(id = savedId)
            val triggerAt = AlarmScheduler.scheduleAlarm(app, finalAlarm)
            syncAlarmRecordToCloud(finalAlarm)
            val missionNote = if (challengeConfig.hasActiveMission) " • ${challengeConfig.summaryLabel()}" else ""
            if (finalAlarm.enabled && triggerAt != null) {
                val until = com.example.util.FormatUtils.timeUntilMillisText(triggerAt)
                showMessage("Alarm set • $until$missionNote")
            } else {
                showMessage("Alarm saved$missionNote")
            }
            onSavedId(savedId)
        }
    }

    fun deleteAlarm(alarm: AlarmEntity) {
        viewModelScope.launch {
            AlarmScheduler.cancelAlarm(app, alarm.id)
            repo.deleteAlarm(alarm)
            val prefsNow = repo.preferencesFlow.first()
            val updatedJson = com.example.alarm.AlarmChallengeCodec.removeAlarmConfig(
                prefsNow.alarmChallengesJson,
                alarm.id,
            )
            if (updatedJson != prefsNow.alarmChallengesJson) {
                repo.setAlarmChallengesJson(updatedJson)
            }
            repo.deleteCloudAlarm(alarm)
            showMessage("Alarm deleted")
        }
    }

    fun testAlarmRingNow(alarm: AlarmEntity) {
        val intent = Intent(app, AlarmRingingService::class.java).apply {
            action = AlarmRingingService.ACTION_START_RINGING
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, -1L)
            putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, alarm.label.ifBlank { "Test Alarm" })
            putExtra(AlarmScheduler.EXTRA_RINGTONE_URI, alarm.ringtoneUri)
            putExtra(AlarmScheduler.EXTRA_FADE_IN_SEC, 5)
            putExtra(AlarmScheduler.EXTRA_SNOOZE_MIN, alarm.snoozeMinutes)
            putExtra(AlarmScheduler.EXTRA_VIBRATE, alarm.vibrate)
        }
        androidx.core.content.ContextCompat.startForegroundService(app, intent)
    }

    // --- Call Reminders ---
    fun canCreateAnotherCallReminder(): Boolean =
        callReminders.value.size < com.example.data.FREE_MAX_CALL_REMINDERS || entitlement.value.isProActive()

    fun saveCallReminder(reminder: com.example.data.CallReminderEntity) {
        viewModelScope.launch {
            if (reminder.id == 0L && !canCreateAnotherCallReminder()) {
                triggerSubscriptionPrompt(
                    "Free plan allows up to ${com.example.data.FREE_MAX_CALL_REMINDERS} Call Reminders. Unlock Smilesleep Pro for unlimited scheduled calls!",
                )
                return@launch
            }
            val savedId = if (reminder.id == 0L) {
                repo.upsertCallReminder(reminder)
            } else {
                repo.updateCallReminder(reminder)
                reminder.id
            }
            val finalReminder = reminder.copy(id = savedId)
            val triggerAt = AlarmScheduler.scheduleCallReminder(app, finalReminder)
            if (finalReminder.enabled && triggerAt != null) {
                val until = com.example.util.FormatUtils.timeUntilMillisText(triggerAt)
                showMessage("Call Reminder set • $until")
            } else {
                showMessage("Call Reminder saved")
            }
        }
    }

    fun toggleCallReminderEnabled(reminder: com.example.data.CallReminderEntity, enabled: Boolean) {
        viewModelScope.launch {
            repo.setCallReminderEnabled(reminder.id, enabled)
            if (enabled) {
                val triggerAt = AlarmScheduler.scheduleCallReminder(app, reminder.copy(enabled = true))
                val until = triggerAt?.let { com.example.util.FormatUtils.timeUntilMillisText(it) } ?: ""
                showMessage("Call Reminder enabled $until".trim())
            } else {
                AlarmScheduler.cancelCallReminder(app, reminder.id)
                showMessage("Call Reminder paused")
            }
        }
    }

    fun deleteCallReminder(reminder: com.example.data.CallReminderEntity) {
        viewModelScope.launch {
            AlarmScheduler.cancelCallReminder(app, reminder.id)
            repo.deleteCallReminder(reminder)
            showMessage("Call Reminder deleted")
        }
    }

    fun testCallReminderNow(reminder: com.example.data.CallReminderEntity) {
        val ringtoneUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)?.toString() ?: "chime:marimba"
        val intent = Intent(app, AlarmRingingService::class.java).apply {
            action = AlarmRingingService.ACTION_START_RINGING
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, -(4000L + reminder.id.coerceAtLeast(1L)))
            putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, reminder.callerName.ifBlank { "Sleep Call Reminder" })
            putExtra(AlarmScheduler.EXTRA_RINGTONE_URI, ringtoneUri)
            putExtra(AlarmScheduler.EXTRA_FADE_IN_SEC, 2)
            putExtra(AlarmScheduler.EXTRA_SNOOZE_MIN, 5)
            putExtra(AlarmScheduler.EXTRA_VIBRATE, true)
            putExtra(AlarmScheduler.EXTRA_IS_CALL_REMINDER, true)
            putExtra(AlarmScheduler.EXTRA_CALL_REMINDER_ID, reminder.id)
            putExtra(AlarmScheduler.EXTRA_CALL_CONTENT_TYPE, reminder.contentType)
            putExtra(AlarmScheduler.EXTRA_CALL_MESSAGE_TEXT, reminder.messageText)
            putExtra(AlarmScheduler.EXTRA_CALL_VOICE_PATH, reminder.voiceFilePath)
            putExtra(AlarmScheduler.EXTRA_CALL_VOICE_SEC, reminder.voiceDurationSec)
        }
        val started = runCatching {
            androidx.core.content.ContextCompat.startForegroundService(app, intent)
            true
        }.getOrDefault(false)
        if (!started) {
            runCatching {
                app.startActivity(
                    Intent(app, com.example.alarm.AlarmRingingActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, reminder.callerName.ifBlank { "Sleep Call Reminder" })
                        putExtra(AlarmScheduler.EXTRA_IS_CALL_REMINDER, true)
                        putExtra(AlarmScheduler.EXTRA_CALL_REMINDER_ID, reminder.id)
                        putExtra(AlarmScheduler.EXTRA_CALL_CONTENT_TYPE, reminder.contentType)
                        putExtra(AlarmScheduler.EXTRA_CALL_MESSAGE_TEXT, reminder.messageText)
                        putExtra(AlarmScheduler.EXTRA_CALL_VOICE_PATH, reminder.voiceFilePath)
                        putExtra(AlarmScheduler.EXTRA_CALL_VOICE_SEC, reminder.voiceDurationSec)
                    },
                )
            }
        }
    }

    fun loadAvailableRingtones(): List<RingtoneOption> {
        val options = mutableListOf(
            RingtoneOption("chime:sunrise", "Gentle Sunrise Chime", "Built-in"),
            RingtoneOption("chime:bell", "Crystal Bell Arpeggio", "Built-in"),
            RingtoneOption("chime:marimba", "Soft Warm Marimba", "Built-in"),
        )
        runCatching {
            val mgr = RingtoneManager(app).apply {
                setType(RingtoneManager.TYPE_ALARM or RingtoneManager.TYPE_RINGTONE)
            }
            val cursor = mgr.cursor
            var count = 0
            while (cursor.moveToNext() && count < 18) {
                val title = cursor.getString(RingtoneManager.TITLE_COLUMN_INDEX) ?: continue
                val uri = mgr.getRingtoneUri(cursor.position)?.toString() ?: continue
                options.add(RingtoneOption(uri, title, "System"))
                count++
            }
        }
        tracks.value.filter {
            it.parsedSource == TrackSourceType.LOCAL_MEDIASTORE ||
                it.parsedSource == TrackSourceType.IMPORTED_SAF ||
                it.parsedSource == TrackSourceType.DOWNLOADED_URL
        }.take(10).forEach { track ->
            val uriStr = if (track.uri.startsWith("/")) Uri.fromFile(java.io.File(track.uri)).toString() else track.uri
            options.add(RingtoneOption(uriStr, track.title, "Your Music"))
        }
        return options
    }

    // --- Settings ---
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repo.setThemeMode(mode) }
    }

    fun setSkyLanternsJson(json: String) {
        viewModelScope.launch { repo.setSkyLanternsJson(json) }
    }

    fun setSleepMoodForDate(dateKey: String, moodId: String) {
        viewModelScope.launch { repo.setSleepMoodForDate(dateKey, moodId) }
    }

    fun setDefaultTimerMinutes(min: Int) {
        viewModelScope.launch { repo.setDefaultTimerMinutes(min) }
    }

    fun setDefaultFadeOutSeconds(sec: Int) {
        viewModelScope.launch { repo.setDefaultFadeOutSeconds(sec) }
    }

    fun setPauseOnCall(pause: Boolean) {
        viewModelScope.launch { repo.setPauseOnCall(pause) }
    }

    fun setAutoWakeAfterTimer(enabled: Boolean) {
        viewModelScope.launch { repo.setAutoWakeAfterTimer(enabled) }
    }

    fun setDisplayName(name: String) {
        viewModelScope.launch { repo.setDisplayName(name) }
    }

    fun setBedtimeReminderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.setBedtimeReminderEnabled(enabled)
            val prefs = preferences.value
            ReminderScheduler.scheduleBedtimeReminder(app, enabled, prefs.bedtimeHour, prefs.bedtimeMinute)
            showMessage(
                if (enabled) "Bedtime reminder set for ${com.example.util.FormatUtils.formatAlarmTime(prefs.bedtimeHour, prefs.bedtimeMinute)}"
                else "Bedtime reminder turned off",
            )
        }
    }

    fun setBedtimeTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            repo.setBedtimeTime(hour, minute)
            if (preferences.value.bedtimeReminderEnabled) {
                ReminderScheduler.scheduleBedtimeReminder(app, true, hour, minute)
            }
            showMessage("Bedtime reminder updated to ${com.example.util.FormatUtils.formatAlarmTime(hour, minute)}")
        }
    }

    fun setFajrReminderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.setFajrReminderEnabled(enabled)
            ReminderScheduler.scheduleFajrReminder(app, enabled)
            if (enabled) {
                val next = PrayerTimeCalculator.computeNextFajr()
                showMessage("Fajr reminder set for ${com.example.util.FormatUtils.formatAlarmTime(next.hour, next.minute)}")
            } else {
                showMessage("Fajr reminder turned off")
            }
        }
    }

    fun markNavGuideSeen() {
        viewModelScope.launch { repo.setHasSeenNavGuide(true) }
    }

    // --- Notifications Center ---
    fun markNotificationRead(id: Long) {
        viewModelScope.launch { repo.markNotificationRead(id) }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch { repo.markAllNotificationsRead() }
    }

    fun deleteNotification(notification: AppNotificationEntity) {
        viewModelScope.launch { repo.deleteNotification(notification) }
    }

    fun clearAllNotifications() {
        viewModelScope.launch {
            repo.clearAllNotifications()
            showMessage("Notifications cleared")
        }
    }

    // --- Firebase Firestore Cloud Sync (Explore, Favorites & Admin Studio) ---
    fun attachCloudListenersIfSignedIn() {
        val user = runCatching { Firebase.auth.currentUser }.getOrNull()
        if (user == null) {
            detachCloudListeners()
            return
        }
        if (activeCloudUid == user.uid && exploreListenerJob?.isActive == true) {
            return
        }
        detachCloudListeners()
        activeCloudUid = user.uid
        _isAuthSignedIn.value = true
        _entitlementLoading.value = true

        viewModelScope.launch {
            repo.setActiveAccountScope(user.uid)
            val initPrefs = repo.preferencesFlow.first()
            val homeCc = initPrefs.homeServerCode.trim().uppercase()
            val savedLoungeCc = initPrefs.selectedLoungeCountryCode.trim().uppercase()
            val resolvedCc = when {
                homeCc.length == 2 -> homeCc
                savedLoungeCc.length == 2 -> savedLoungeCc
                else -> _detectedCountryCode.value
            }
            _activeLoungeCountryCode.value = resolvedCc
            startObservingRegionalLounge(resolvedCc, user.uid)
        }

        viewModelScope.launch {
            repo.ensureCloudUserProfile(user)
            val isPrimary = GoogleAuthHelper.isPrimaryAdmin(user)
            _isPrimaryAdmin.value = isPrimary
            val adminFlag = isPrimary || repo.checkIsCloudAdmin(user)
            _isAdminUser.value = adminFlag
            if (adminFlag) {
                attachAdminListeners()
            }
        }

        adminSecurityListenerJob?.cancel()
        adminSecurityListenerJob = viewModelScope.launch {
            repo.observeAdminSecurityConfig().collect { res ->
                res.onSuccess { _adminSecurityConfig.value = it }
            }
        }

        arenaWallpapersListenerJob?.cancel()
        arenaWallpapersListenerJob = viewModelScope.launch {
            repo.observeArenaWallpapers().collect { res ->
                res.onSuccess { _arenaWallpapers.value = it }
            }
        }

        // Load cloud-synced notification baseline & seen keys FIRST so reinstalls never flood old alerts
        notifSyncReady = false
        notifSeedCompleted = false
        viewModelScope.launch {
            val localPrefs = repo.preferencesFlow.first()
            val cloudMeta = repo.fetchNotificationMeta(user.uid).getOrNull()
            val resolvedBaseline = when {
                cloudMeta != null && cloudMeta.baselineMs > 0L -> cloudMeta.baselineMs
                localPrefs.notificationsBaselineMs > 0L -> localPrefs.notificationsBaselineMs
                else -> System.currentTimeMillis()
            }
            val mergedSeen = mutableSetOf<String>().apply {
                addAll(localPrefs.seenNotifKeys)
                addAll(localPrefs.notifiedApprovedCreditOrderIds.map { "cred_$it" })
                addAll(localPrefs.notifiedApprovedBugIds.map { "bug_$it" })
                addAll(localPrefs.notifiedApprovedRecIds.map { "rec_$it" })
                addAll(localPrefs.notifiedArenaMsgIds.map { "amsg_$it" })
                cloudMeta?.seenKeys?.let { addAll(it) }
            }
            notifBaselineMs = resolvedBaseline
            notifSeenKeys.clear()
            notifSeenKeys.addAll(mergedSeen)
            notifSeedCompleted = cloudMeta != null || localPrefs.notificationsBaselineMs > 0L
            notifSyncReady = true
            repo.saveNotificationSyncState(resolvedBaseline, mergedSeen)
            if (cloudMeta == null) {
                repo.saveNotificationMeta(user.uid, resolvedBaseline, mergedSeen)
            }
        }

        followingListenerJob = viewModelScope.launch {
            repo.observeFollowingUids(user.uid).collect { res ->
                res.onSuccess { _followingUids.value = it }
            }
        }

        initialCloudAlarmsPushed = false
        userAlarmsListenerJob?.cancel()
        userAlarmsListenerJob = viewModelScope.launch {
            repo.observeCloudUserAlarms(user.uid).collect { res ->
                res.onSuccess { cloudAlarms ->
                    val localAlarms = repo.getAllAlarmsOnce()
                    val localByCreatedAt = localAlarms.associateBy { it.createdAt }
                    val cloudCreatedSet = cloudAlarms.map { it.localCreatedAt }.toSet()

                    cloudAlarms.forEach { cloud ->
                        val existing = localByCreatedAt[cloud.localCreatedAt]
                        if (existing == null) {
                            val insertedId = repo.upsertAlarm(cloud.toLocalEntity())
                            val inserted = cloud.toLocalEntity(existingId = insertedId)
                            if (inserted.enabled) {
                                AlarmScheduler.scheduleAlarm(app, inserted)
                            }
                            if (cloud.challengeJson.isNotBlank()) {
                                val cfg = com.example.alarm.AlarmChallengeConfig.fromJsonString(cloud.challengeJson)
                                if (cfg.hasActiveMission) {
                                    val prefsNow = repo.preferencesFlow.first()
                                    val nextJson = com.example.alarm.AlarmChallengeCodec.updateAlarmConfig(
                                        prefsNow.alarmChallengesJson,
                                        insertedId,
                                        cfg,
                                    )
                                    repo.setAlarmChallengesJson(nextJson)
                                }
                            }
                        } else {
                            val target = cloud.toLocalEntity(existingId = existing.id)
                            if (target.hour != existing.hour ||
                                target.minute != existing.minute ||
                                target.label != existing.label ||
                                target.enabled != existing.enabled ||
                                target.repeatDaysMask != existing.repeatDaysMask ||
                                target.ringtoneUri != existing.ringtoneUri ||
                                target.snoozeMinutes != existing.snoozeMinutes ||
                                target.fadeInSeconds != existing.fadeInSeconds ||
                                target.vibrate != existing.vibrate
                            ) {
                                repo.updateAlarm(target)
                                if (target.enabled) {
                                    AlarmScheduler.scheduleAlarm(app, target)
                                } else {
                                    AlarmScheduler.cancelAlarm(app, target.id)
                                }
                            }
                        }
                    }

                    if (!initialCloudAlarmsPushed) {
                        initialCloudAlarmsPushed = true
                        localAlarms.forEach { local ->
                            if (local.createdAt !in cloudCreatedSet) {
                                syncAlarmRecordToCloud(local)
                            }
                        }
                    }
                }
            }
        }

        friendDuelsListenerJob?.cancel()
        friendDuelsListenerJob = viewModelScope.launch {
            repo.observeMyFriendDuels(user.uid).collect { res ->
                res.onSuccess { list ->
                    _friendDuels.value = list
                    list.forEach { duel ->
                        if (duel.status == "invited" && duel.guestUid == user.uid) {
                            val key = "duel_invite_${duel.id}"
                            if (shouldNotifyItem(key, duel.createdAtMs)) {
                                markNotifItemSeen(user.uid, key)
                                repo.insertNotification(
                                    AppNotificationEntity(
                                        title = "Game Challenge from ${duel.hostName}",
                                        body = "Invited you to a live turn-based Memory Duel! Open chat to confirm and play.",
                                        type = "ARENA",
                                        targetScreen = NotificationTarget.CHAT_ARENA.name,
                                        isRead = false,
                                    ),
                                )
                                ReminderScheduler.postSystemNotification(
                                    context = app,
                                    notificationId = duel.id.hashCode(),
                                    title = "Game Challenge from ${duel.hostName}",
                                    body = "Tap to open chat and play live Memory Duel!",
                                    target = NotificationTarget.CHAT_ARENA,
                                )
                            }
                        }
                        if (duel.remindedUid == user.uid && duel.remindedAtMs > lastHandledDuelRemindMs) {
                            val ageMs = System.currentTimeMillis() - duel.remindedAtMs
                            if (ageMs in -30_000L..60_000L) {
                                lastHandledDuelRemindMs = duel.remindedAtMs
                                val fromName = if (duel.hostUid == user.uid) duel.guestName else duel.hostName
                                runCatching {
                                    val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                                    RingtoneManager.getRingtone(app, uri)?.play()
                                }
                                if (_activeFriendDuelId.value != duel.id || !isAppInForeground) {
                                    ArenaNotificationHelper.showDuelReminderNotification(
                                        context = app,
                                        duelId = duel.id,
                                        chatId = duel.chatId,
                                        fromName = fromName,
                                    )
                                }
                                if (isAppInForeground) {
                                    showMessage("$fromName reminded you to join the Memory Duel!")
                                }
                            }
                        }
                        if (duel.status == "finished" && duel.id !in rewardedDuelIds && _activeFriendDuelId.value == duel.id) {
                            rewardedDuelIds += duel.id
                            when {
                                duel.winnerUid == user.uid -> recordDreamGuardSession(4, 45, true)
                                duel.winnerUid == "draw" -> Unit
                                duel.winnerUid.isNotBlank() -> recordDreamGuardSession(-2, 0, false)
                            }
                        }
                    }
                }
            }
        }

        subscriptionListenerJob = viewModelScope.launch {
            repo.observeSubscription(user.uid).collect { res ->
                res.onSuccess { cloudEnt ->
                    val localEnt = repo.preferencesFlow.first().toEntitlement()
                    if (cloudEnt != null) {
                        val downgradedRecently = System.currentTimeMillis() - lastManualDowngradeMs < 8_000L
                        val merged = if (downgradedRecently && !localEnt.isProActive()) {
                            localEnt
                        } else {
                            mergeLocalAndCloudEntitlement(localEnt, cloudEnt)
                        }
                        normalizeAndPersistEntitlement(
                            ent = merged,
                            syncCloud = merged != cloudEnt,
                            forceSaveLocal = merged != localEnt,
                        )
                    } else {
                        // Brand-new account gets clean free plan with 50 AI credits
                        val freshFree = UserEntitlement(
                            planType = "free",
                            aiCredits = FREE_AI_CREDITS,
                            countryCode = SubscriptionPricingHelper.detectCountryCode(app),
                        )
                        normalizeAndPersistEntitlement(freshFree, syncCloud = true, forceSaveLocal = true)
                    }
                    _entitlementLoading.value = false
                }.onFailure {
                    _entitlementLoading.value = false
                }
            }
        }

        myCreditOrdersListenerJob = viewModelScope.launch {
            repo.observeMyCreditOrders(user.uid).collect { res ->
                res.onSuccess { orders ->
                    _myCreditOrders.value = orders
                    val approved = orders.filter { it.status == "approved" }
                    val newlyApproved = approved.filter { ord ->
                        shouldNotifyItem("cred_${ord.id}", ord.updatedAt)
                    }
                    // Silently mark all historical approved orders seen
                    approved.forEach { ord -> markNotifItemSeen(user.uid, "cred_${ord.id}") }
                    if (newlyApproved.isNotEmpty()) {
                        val freshCloud = repo.fetchSubscriptionOnce(user.uid).getOrNull()
                        val localNow = repo.preferencesFlow.first().toEntitlement()
                        val resolvedEnt = if (freshCloud != null) {
                            val merged = mergeLocalAndCloudEntitlement(localNow, freshCloud)
                            normalizeAndPersistEntitlement(
                                ent = merged,
                                syncCloud = merged != freshCloud,
                                forceSaveLocal = merged != localNow,
                            )
                        } else {
                            localNow
                        }

                        newlyApproved.forEach { ord ->
                            repo.markCreditOrderNotified(ord.id)
                            val title = "+${ord.creditsRequested} AI Credits Added!"
                            val body = ord.adminMessage?.takeIf { it.isNotBlank() }
                                ?: "Your ${ord.paymentMethod} (${ord.amountLabel}) credit top-up was verified."
                            repo.insertNotification(
                                AppNotificationEntity(
                                    title = title,
                                    body = body,
                                    type = "PRO_UNLOCKED",
                                    targetScreen = NotificationTarget.SUBSCRIPTION.name,
                                ),
                            )
                            ReminderScheduler.postSystemNotification(
                                context = app,
                                notificationId = 8790 + (ord.id.hashCode() and 0xFF),
                                title = title,
                                body = body,
                                target = NotificationTarget.SUBSCRIPTION,
                            )
                        }
                        val latestOrd = newlyApproved.first()
                        _celebrationEvent.value = CelebrationEvent.CreditsPurchased(
                            creditsAdded = latestOrd.creditsRequested,
                            newBalance = resolvedEnt.aiCredits,
                            paymentMethod = latestOrd.paymentMethod,
                            amountLabel = latestOrd.amountLabel,
                        )
                    }
                }
            }
        }

        receivedGiftsListenerJob = viewModelScope.launch {
            giftRepo.observeReceivedGifts(user.uid).collect { res ->
                res.onSuccess { gifts ->
                    _receivedProGifts.value = gifts
                    ensurePeerProfilesLoaded(gifts.map { it.senderUid })
                    val notifiedIds = runCatching { repo.preferencesFlow.first().notifiedProGiftIds }.getOrDefault(emptySet())
                    gifts.filter { it.status == "sent" && it.id !in notifiedIds }.forEach { gift ->
                        repo.preferencesStore.markProGiftNotified(gift.id)
                        val title = "A gift from ${gift.senderName}"
                        val body = gift.message.ifBlank { "Tap to open your ${gift.planLabel} gift card!" }
                        repo.insertNotification(
                            AppNotificationEntity(
                                title = title,
                                body = body,
                                type = "PRO_GIFT",
                                targetScreen = NotificationTarget.PRO_GIFT.name,
                            ),
                        )
                        // Automatically open the recipient gift prompt window when a new gift arrives
                        if (_activeRevealGift.value == null) {
                            _activeRevealGift.value = gift
                        }
                        ReminderScheduler.postSystemNotification(
                            context = app,
                            notificationId = 8890 + (gift.id.hashCode() and 0xFF),
                            title = title,
                            body = body,
                            target = NotificationTarget.PRO_GIFT,
                        )
                    }
                }
            }
        }

        sentGiftsListenerJob = viewModelScope.launch {
            giftRepo.observeSentGifts(user.uid).collect { res ->
                res.onSuccess { gifts ->
                    _sentProGifts.value = gifts
                }
            }
        }

        walletCardListenerJob = viewModelScope.launch {
            walletRepo.observeWalletCard(user.uid).collect { res ->
                res.onSuccess { card ->
                    _walletCard.value = card
                }
            }
        }

        walletTxListenerJob = viewModelScope.launch {
            walletRepo.observeTransactions(user.uid).collect { res ->
                res.onSuccess { txs ->
                    _walletTransactions.value = txs
                }
            }
        }

        savedCardsListenerJob = viewModelScope.launch {
            walletRepo.observeSavedCards(user.uid).collect { res ->
                res.onSuccess { cards ->
                    _savedPaymentCards.value = cards
                }
            }
        }

        myBugsListenerJob = viewModelScope.launch {
            repo.observeMyBugReports(user.uid).collect { res ->
                res.onSuccess { list ->
                    _myBugReports.value = list
                    val relevant = list.filter { it.status == "approved" || it.status == "fixed" }
                    relevant.forEach { bug ->
                        val key = "bug_${bug.id}_${bug.status}"
                        val notifyNow = shouldNotifyItem(key, bug.updatedAt)
                        markNotifItemSeen(user.uid, key)
                        if (notifyNow) {
                            repo.markBugReportNotified(bug.id)
                            val title = if (bug.status == "fixed") "Bug Fixed: ${bug.title}" else "Bug Report Approved!"
                            val body = bug.adminMessage?.takeIf { it.isNotBlank() }
                                ?: "Thank you for reporting \"${bug.title}\"! Your feedback helps make Smilesleep better."
                            repo.insertNotification(
                                AppNotificationEntity(
                                    title = title,
                                    body = body,
                                    type = "BUG_APPROVED",
                                    targetScreen = NotificationTarget.BUG_REPORT.name,
                                ),
                            )
                            ReminderScheduler.postSystemNotification(
                                context = app,
                                notificationId = 8750 + (bug.id.hashCode() and 0xFF),
                                title = title,
                                body = body,
                                target = NotificationTarget.BUG_REPORT,
                            )
                        }
                    }
                }
            }
        }

        myUtilityRecsListenerJob?.cancel()
        myUtilityRecsListenerJob = viewModelScope.launch {
            smartControlsRepo.observeMyRecommendations(user.uid).collect { res ->
                res.onSuccess { list ->
                    val relevant = list.filter { it.status == "done" || it.status == "declined" }
                    relevant.forEach { rec ->
                        val key = "utilrec_${rec.id}_${rec.status}"
                        val notifyNow = shouldNotifyItem(key, rec.updatedAt)
                        markNotifItemSeen(user.uid, key)
                        if (notifyNow) {
                            val title = if (rec.status == "done") {
                                "Utility Request Done: ${rec.title}"
                            } else {
                                "Utility Request Update: ${rec.title}"
                            }
                            val body = rec.adminMessage?.takeIf { it.isNotBlank() }
                                ?: if (rec.status == "done") {
                                    "Your suggested Smart Controls utility \"${rec.title}\" has been completed!"
                                } else {
                                    "Your suggested utility \"${rec.title}\" was reviewed by the team."
                                }
                            repo.insertNotification(
                                AppNotificationEntity(
                                    title = title,
                                    body = body,
                                    type = if (rec.status == "done") "UTILITY_DONE" else "UTILITY_UPDATE",
                                    targetScreen = NotificationTarget.SMART_CONTROLS.name,
                                ),
                            )
                            ReminderScheduler.postSystemNotification(
                                context = app,
                                notificationId = 8850 + (rec.id.hashCode() and 0xFF),
                                title = title,
                                body = body,
                                target = NotificationTarget.SMART_CONTROLS,
                            )
                        }
                    }
                }
            }
        }

        myRecsListenerJob = viewModelScope.launch {
            repo.observeMyRecommendations(user.uid).collect { res ->
                res.onSuccess { list ->
                    _myRecommendations.value = list
                    val approved = list.filter { it.status == "approved" }
                    approved.forEach { rec ->
                        val key = "rec_${rec.id}"
                        val notifyNow = shouldNotifyItem(key, rec.updatedAt)
                        markNotifItemSeen(user.uid, key)
                        if (notifyNow) {
                            repo.markRecommendationNotified(rec.id)
                            val title = "Recommendation Approved! 🎉"
                            val body = rec.adminMessage?.takeIf { it.isNotBlank() }
                                ?: "Thank you for suggesting \"${rec.title}\"! We loved it and plan to add it soon."
                            repo.insertNotification(
                                AppNotificationEntity(
                                    title = title,
                                    body = body,
                                    type = "REC_APPROVED",
                                    targetScreen = NotificationTarget.RECOMMENDATIONS.name,
                                ),
                            )
                            ReminderScheduler.postSystemNotification(
                                context = app,
                                notificationId = 8700 + (rec.id.hashCode() and 0xFF),
                                title = title,
                                body = body,
                                target = NotificationTarget.RECOMMENDATIONS,
                            )
                        }
                    }
                }
            }
        }

        _exploreState.value = _exploreState.value.copy(
            isLoading = true,
            error = null,
            stats = CloudCatalogStats(
                trackCount = _exploreState.value.tracks.size,
                databaseId = repo.cloudExplore.databaseId,
            ),
        )

        exploreListenerJob = viewModelScope.launch {
            repo.observeExploreTracks().collect { result ->
                result.onSuccess { list ->
                    _exploreState.value = _exploreState.value.copy(
                        isLoading = false,
                        tracks = list,
                        stats = CloudCatalogStats(
                            trackCount = list.size,
                            databaseId = repo.cloudExplore.databaseId,
                            isConnected = true,
                        ),
                        error = null,
                    )
                }.onFailure { err ->
                    _exploreState.value = _exploreState.value.copy(
                        isLoading = false,
                        error = err.message ?: "Could not load Explore songs.",
                        stats = _exploreState.value.stats.copy(isConnected = false),
                    )
                }
            }
        }

        favoritesListenerJob = viewModelScope.launch {
            repo.observeFavoriteExploreIds(user.uid).collect { favIds ->
                _exploreState.value = _exploreState.value.copy(favoriteIds = favIds)
            }
        }

        storiesListenerJob = viewModelScope.launch {
            repo.observeSleepStories().collect { result ->
                result.onSuccess { remoteList ->
                    _cloudStories.value = remoteList
                    _allStories.value = remoteList
                    _exploreState.value = _exploreState.value.copy(
                        stats = _exploreState.value.stats.copy(storyCount = remoteList.size),
                    )
                    // Notify listeners ONLY for brand-new approved Nightly stories after notification baseline
                    val approvedList = remoteList.filter { it.isApproved }
                    val latest = approvedList.maxByOrNull { it.createdAt }
                    if (latest != null) {
                        val key = "story_${latest.id}"
                        val notifyNow = shouldNotifyItem(key, latest.createdAt)
                        approvedList.forEach { markNotifItemSeen(user.uid, "story_${it.id}") }
                        val lastSeen = repo.preferencesFlow.first().lastSeenStoryMs
                        if (latest.createdAt > lastSeen) {
                            repo.setLastSeenStoryMs(latest.createdAt)
                        }
                        if (notifyNow && latest.authorUid != user.uid) {
                            val nTitle = "New Nightly Read: ${latest.title}"
                            val nBody = latest.subtitle.ifBlank { "${latest.category} • Tap to read now." }
                            repo.insertNotification(
                                AppNotificationEntity(
                                    title = nTitle,
                                    body = nBody,
                                    type = "NIGHTLY_NEW",
                                    targetScreen = NotificationTarget.NIGHTLY.name,
                                ),
                            )
                            ReminderScheduler.postSystemNotification(
                                context = app,
                                notificationId = 8300 + (latest.id.hashCode() and 0xFF),
                                title = nTitle,
                                body = nBody,
                                target = NotificationTarget.NIGHTLY,
                                imageRes = R.drawable.img_journal_hero,
                            )
                        }
                    }
                }
            }
        }

        // --- Chat Arena Listeners (Profile, Contacts, Events, Lounge & DMs) ---
        _arenaProfileLoaded.value = false
        arenaProfileListenerJob = viewModelScope.launch {
            repo.observeMyArenaProfile(user.uid).collect { res ->
                res.onSuccess { profile ->
                    _arenaProfile.value = profile
                    _arenaProfileLoaded.value = true
                    if (profile != null) {
                        _peerProfilesCache.value = _peerProfilesCache.value + (profile.userId to profile)
                        refreshFollowCounts(profile.userId)
                        val prefsSnap = repo.preferencesFlow.first()
                        val scopeMatchesUser = prefsSnap.activeAccountScope == user.uid
                        val profileHomeCc = profile.homeServerCode.trim().uppercase()
                        if (scopeMatchesUser && profileHomeCc.length == 2) {
                            if (prefsSnap.homeServerCode.trim().uppercase() != profileHomeCc) {
                                repo.preferencesStore.setHomeServerSelection(
                                    profileHomeCc,
                                    profile.homeServerJoinedAtMs.takeIf { it > 0L } ?: System.currentTimeMillis(),
                                )
                            }
                            if (prefsSnap.selectedLoungeCountryCode.trim().uppercase() != profileHomeCc) {
                                repo.setSelectedLoungeCountryCode(profileHomeCc)
                            }
                            if (_activeLoungeCountryCode.value.trim().uppercase() != profileHomeCc) {
                                _activeLoungeCountryCode.value = profileHomeCc
                                startObservingRegionalLounge(profileHomeCc, user.uid)
                            }
                        }
                        if (scopeMatchesUser &&
                            System.currentTimeMillis() - lastAutoReplySaveMs > 5_000L &&
                            (prefsSnap.autoReplyEnabled != profile.autoReplyEnabled ||
                                prefsSnap.autoReplyText != profile.autoReplyText ||
                                prefsSnap.autoReplyImageUrl != profile.autoReplyImageUrl)
                        ) {
                            repo.preferencesStore.setAutoReplyConfig(
                                enabled = profile.autoReplyEnabled,
                                message = profile.autoReplyText,
                                imageUrl = profile.autoReplyImageUrl,
                            )
                        }
                        if (scopeMatchesUser &&
                            profile.arenaUnblockApprovedAtMs > 0L &&
                            profile.arenaUnblockApprovedAtMs > prefsSnap.arenaModLastBlockedAtMs &&
                            (prefsSnap.arenaModPermBlocked || prefsSnap.arenaModBlockUntilMs > 0L || prefsSnap.arenaModUnblockRequested)
                        ) {
                            repo.preferencesStore.updateArenaModerationState(
                                warnings = 0,
                                strikes = 0,
                                blockUntilMs = 0L,
                                permBlocked = false,
                                unblockRequested = false,
                                lastBlockedAtMs = 0L,
                            )
                            appendRoboPrivateBroadcast("Your unblock request was approved by Admin. You can now join Global Lounges and Event chats again. Please continue following community guidelines.")
                            showMessage("Your Arena chat access has been restored!")
                        }
                        if (scopeMatchesUser && !FirestoreQuotaGuard.isBackedOff()) {
                            val sleepSig = "${profile.dailySleepJson.hashCode()}_${prefsSnap.dailySleepJson.hashCode()}_${profile.sleepMoodJson.hashCode()}_${prefsSnap.sleepMoodJson.hashCode()}"
                            if (sleepSig != lastMergedSleepSyncKey &&
                                (profile.dailySleepJson != prefsSnap.dailySleepJson ||
                                    profile.sleepMoodJson != prefsSnap.sleepMoodJson)
                            ) {
                                lastMergedSleepSyncKey = sleepSig
                                val (mergedDaily, mergedMood) = repo.mergeCloudSleepData(
                                    cloudDailyJson = profile.dailySleepJson,
                                    cloudMoodJson = profile.sleepMoodJson,
                                )
                                val mergedToday = todaySleepMinutesFromJson(mergedDaily)
                                val mergedAvg = averageSleepMinutesFromJson(mergedDaily)
                                if (mergedDaily != profile.dailySleepJson ||
                                    mergedMood != profile.sleepMoodJson ||
                                    mergedToday != profile.todaySleepMinutes ||
                                    mergedAvg != profile.avgSleepMinutes
                                ) {
                                    viewModelScope.launch {
                                        repo.syncSleepActivityStatsToCloud(
                                            todaySleepMinutes = mergedToday,
                                            avgSleepMinutes = mergedAvg,
                                            dailySleepJson = mergedDaily,
                                            sleepMoodJson = mergedMood,
                                        )
                                    }
                                }
                            }
                        }
                        val localToday = if (scopeMatchesUser) prefsSnap.todaySleepMinutes() else 0
                        val localAvg = if (scopeMatchesUser) prefsSnap.averageSleepMinutes() else 0
                        val todaySleep = maxOf(profile.todaySleepMinutes, localToday)
                        val avgSleep = maxOf(profile.avgSleepMinutes, localAvg)
                        val syncKey = "${profile.userId}_${profile.displayName}_${profile.avatarBase64?.length ?: 0}_${profile.isPro}_${profile.countryCode}_${profile.avatarDecorationId}_${profile.nameplateId}_${profile.statusText}_${todaySleep}_${avgSleep}"
                        if (scopeMatchesUser && syncKey != lastAutoSyncedDirectoryKey && !FirestoreQuotaGuard.isBackedOff()) {
                            lastAutoSyncedDirectoryKey = syncKey
                            viewModelScope.launch {
                                val enrichedProfile = profile.copy(
                                    todaySleepMinutes = todaySleep,
                                    avgSleepMinutes = avgSleep,
                                )
                                repo.upsertArenaDirectory(
                                    profile = enrichedProfile,
                                    xp = prefsSnap.userXp.toInt(),
                                    level = sleepLevelForXp(prefsSnap.userXp),
                                    streakDays = prefsSnap.userStreakDays,
                                )
                                if (todaySleep != profile.todaySleepMinutes || avgSleep != profile.avgSleepMinutes) {
                                    repo.syncSleepActivityStatsToCloud(
                                        todaySleepMinutes = todaySleep,
                                        avgSleepMinutes = avgSleep,
                                        dailySleepJson = prefsSnap.dailySleepJson,
                                        sleepMoodJson = prefsSnap.sleepMoodJson,
                                    )
                                }
                            }
                        }
                    }
                }.onFailure {
                    _arenaProfileLoaded.value = true
                }
            }
        }

        arenaContactsListenerJob = viewModelScope.launch {
            repo.observeMyArenaContacts(user.uid).collect { res ->
                res.onSuccess { list ->
                    _arenaContacts.value = list
                    ensurePeerProfilesLoaded(list.map { it.contactUid })
                }.onFailure { err ->
                    android.util.Log.w("ArenaContacts", "Contacts listener error: ${err.message}")
                }
            }
        }

        arenaEventsListenerJob = viewModelScope.launch {
            repo.observeArenaEvents().collect { res ->
                res.onSuccess { list ->
                    _arenaEvents.value = list
                    val newest = list.maxByOrNull { it.createdAt }
                    if (newest != null && newest.id.isNotBlank()) {
                        val prefsSnap = repo.preferencesFlow.first()
                        if (newest.id !in prefsSnap.roboNotifiedEventIds) {
                            repo.preferencesStore.markRoboEventNotified(newest.id)
                            appendRoboPrivateBroadcast(
                                text = RoboModerator.newEventAnnouncement(
                                    eventTitle = newest.title,
                                    rewardLabel = newest.rewardLabel,
                                    subtitle = newest.subtitle,
                                    coverImageUrl = newest.coverImageUrl,
                                ),
                                mediaUrl = newest.coverImageUrl?.takeIf { it.startsWith("https://") },
                                actionRoute = "ARENA_EVENTS",
                            )
                        }
                    }
                }
            }
        }

        _arenaCosmeticsLoaded.value = false
        arenaCosmeticsListenerJob = viewModelScope.launch {
            repo.observeArenaCosmetics().collect { res ->
                res.onSuccess {
                    _arenaCosmetics.value = it
                    _arenaCosmeticsLoaded.value = true
                }.onFailure {
                    _arenaCosmeticsLoaded.value = true
                }
            }
        }

        ownedCosmeticsListenerJob = viewModelScope.launch {
            repo.observeOwnedCosmeticIds(user.uid).collect { res ->
                res.onSuccess { _ownedCosmeticIds.value = it }
            }
        }

        _arenaDirectoryLoaded.value = false
        arenaDirectoryListenerJob = viewModelScope.launch {
            repo.observeArenaDirectory().collect { res ->
                res.onSuccess {
                    _arenaDirectory.value = it
                    _arenaDirectoryLoaded.value = true
                }.onFailure {
                    _arenaDirectoryLoaded.value = true
                }
            }
        }

        roboBroadcastsListenerJob?.cancel()
        roboBroadcastsListenerJob = viewModelScope.launch {
            repo.cloudAdminExtras.observeRoboBroadcasts().collect { list ->
                _roboBroadcasts.value = list
                val prefsSnap = repo.preferencesFlow.first()
                val countryCc = _activeLoungeCountryCode.value
                    .ifBlank { _detectedCountryCode.value }
                    .ifBlank { prefsSnap.preferredCountryCode }
                    .uppercase()
                val unseen = list
                    .filter { it.matchesUser(countryCc) && it.id !in prefsSnap.seenRoboBroadcastIds }
                    .sortedBy { it.createdAtMs }
                if (unseen.isNotEmpty()) {
                    val existing = RoboModerator.parsePrivateMessages(prefsSnap.roboPrivateMessagesJson).toMutableList()
                    var changed = false
                    unseen.forEach { bc ->
                        val stableId = "robo_bc_${bc.id}"
                        if (existing.none { it.id == stableId }) {
                            existing += RoboModerator.buildRoboMessage(
                                chatId = RoboModerator.ROBO_CHAT_ID,
                                text = bc.message,
                                mediaUrl = bc.imageUrl.ifBlank { null },
                                actionButtonsJson = RoboBroadcast.encodeButtonsJson(bc.buttons),
                                broadcastTag = bc.tag.ifBlank { null },
                                createdAt = bc.createdAtMs.takeIf { it > 0L } ?: System.currentTimeMillis(),
                                explicitId = stableId,
                            )
                            changed = true
                        }
                        repo.preferencesStore.markRoboBroadcastSeen(bc.id)
                    }
                    if (changed) {
                        val updated = existing.takeLast(80)
                        repo.preferencesStore.setRoboPrivateMessagesJson(RoboModerator.encodePrivateMessages(updated))
                        _roomMessagesByChatId.value = _roomMessagesByChatId.value + (RoboModerator.ROBO_CHAT_ID to updated)
                        if (_activeArenaChatId.value == RoboModerator.ROBO_CHAT_ID) {
                            _cloudArenaMessages.value = updated
                        }
                    }
                }
            }
        }

        adminNotificationsListenerJob?.cancel()
        adminNotificationsListenerJob = viewModelScope.launch {
            val isAdmin = _isAdminUser.value
            repo.cloudAdminExtras.observeAdminNotificationsForUser(user.uid, isAdmin).collect { list ->
                _adminTargetedNotifications.value = list
                val prefsSnap = repo.preferencesFlow.first()
                val countryCc = _activeLoungeCountryCode.value
                    .ifBlank { _detectedCountryCode.value }
                    .ifBlank { prefsSnap.preferredCountryCode }
                    .uppercase()
                list.filter { it.matchesUser(user.uid, countryCc) && it.id !in prefsSnap.seenAdminNotificationIds }
                    .sortedBy { it.createdAtMs }
                    .forEach { notif ->
                        repo.preferencesStore.markAdminNotificationSeen(notif.id)
                        repo.insertNotification(
                            AppNotificationEntity(
                                title = notif.title,
                                body = notif.message,
                                type = "ADMIN_NOTICE",
                                targetScreen = NotificationTarget.HOME.name,
                                createdAt = notif.createdAtMs.takeIf { it > 0L } ?: System.currentTimeMillis(),
                            ),
                        )
                        com.example.alarm.AdminNotificationSyncWorker.postAdminOsNotification(app, notif)
                    }
            }
        }

        arenaDmRoomsListenerJob = viewModelScope.launch {
            repo.observeMyArenaDmRooms(user.uid).collect { res ->
                res.onSuccess { rooms ->
                    _arenaDmRooms.value = rooms
                    val peerUids = rooms.mapNotNull { room ->
                        room.memberUids.firstOrNull { it != user.uid }
                            ?: room.id.takeIf { it.startsWith("dm_") }?.removePrefix("dm_")?.let { body ->
                                val parts = body.split("_")
                                parts.firstOrNull { it != user.uid }
                            }
                    }.distinct()
                    ensurePeerProfilesLoaded(peerUids)
                    syncUnreadListenersForRooms(user.uid, rooms.map { it.id })
                    rooms.forEach { room ->
                        maybeNotifyIncomingArenaRoom(user.uid, room)
                    }
                }
            }
        }

        arenaAnnouncementsListenerJob = viewModelScope.launch {
            repo.observeArenaAnnouncements().collect { res ->
                res.onSuccess { _arenaAnnouncements.value = it }
            }
        }

        arenaBlockedListenerJob = viewModelScope.launch {
            repo.observeArenaBlockedUsers(user.uid).collect { res ->
                res.onSuccess { _arenaBlockedUsers.value = it }
            }
        }

        viewModelScope.launch { flushArenaOutbox() }
        if (isAppInForeground) {
            setAppForegroundState(true)
        }
    }

    fun detachCloudListeners() {
        exploreListenerJob?.cancel()
        favoritesListenerJob?.cancel()
        storiesListenerJob?.cancel()
        myRecsListenerJob?.cancel()
        allRecsListenerJob?.cancel()
        myBugsListenerJob?.cancel()
        allBugsListenerJob?.cancel()
        myUtilityRecsListenerJob?.cancel()
        allUtilityRecsListenerJob?.cancel()
        myCreditOrdersListenerJob?.cancel()
        allCreditOrdersListenerJob?.cancel()
        subscriptionListenerJob?.cancel()
        arenaProfileListenerJob?.cancel()
        arenaContactsListenerJob?.cancel()
        arenaEventsListenerJob?.cancel()
        arenaCosmeticsListenerJob?.cancel()
        ownedCosmeticsListenerJob?.cancel()
        arenaDirectoryListenerJob?.cancel()
        roboBroadcastsListenerJob?.cancel()
        adminNotificationsListenerJob?.cancel()
        arenaDmRoomsListenerJob?.cancel()
        arenaGlobalRoomListenerJob?.cancel()
        arenaMessagesListenerJob?.cancel()
        arenaAnnouncementsListenerJob?.cancel()
        arenaBlockedListenerJob?.cancel()
        arenaReportsListenerJob?.cancel()
        suspendedProfilesListenerJob?.cancel()
        arenaWallpapersListenerJob?.cancel()
        adminSecurityListenerJob?.cancel()
        userSurveysListenerJob?.cancel()
        arenaTypingClearJob?.cancel()
        activePeerProfileJob?.cancel()
        followingListenerJob?.cancel()
        activeEventRoomJob?.cancel()
        activeChatRoomJob?.cancel()
        presenceHeartbeatJob?.cancel()
        roomUnreadListenerJobs.values.forEach { it.cancel() }
        roomUnreadListenerJobs.clear()
        friendDuelsListenerJob?.cancel()
        userAlarmsListenerJob?.cancel()
        receivedGiftsListenerJob?.cancel()
        sentGiftsListenerJob?.cancel()
        walletCardListenerJob?.cancel()
        walletTxListenerJob?.cancel()
        savedCardsListenerJob?.cancel()
        activePeerProfileJob = null
        followingListenerJob = null
        activeEventRoomJob = null
        activeChatRoomJob = null
        presenceHeartbeatJob = null
        friendDuelsListenerJob = null
        userAlarmsListenerJob = null
        receivedGiftsListenerJob = null
        sentGiftsListenerJob = null
        walletCardListenerJob = null
        walletTxListenerJob = null
        savedCardsListenerJob = null
        initialCloudAlarmsPushed = false
        notifSyncReady = false
        _followingUids.value = emptySet()
        _activeEventRoom.value = null
        _activeArenaRoom.value = null
        _isActiveChatLoading.value = false
        _roomMessagesByChatId.value = emptyMap()
        _loadedChatIds.value = emptySet()
        _friendDuels.value = emptyList()
        _activeFriendDuelId.value = null
        _receivedProGifts.value = emptyList()
        _sentProGifts.value = emptyList()
        _activeRevealGift.value = null
        _showGiftFlow.value = false
        _activeGiftFlowRecipient.value = null
        _openSubscriptionFocusCards.value = false
        _walletCard.value = null
        _walletTransactions.value = emptyList()
        _savedPaymentCards.value = emptyList()
        _showPaymentMethods.value = false
        exploreListenerJob = null
        favoritesListenerJob = null
        storiesListenerJob = null
        myRecsListenerJob = null
        allRecsListenerJob = null
        myBugsListenerJob = null
        allBugsListenerJob = null
        myUtilityRecsListenerJob = null
        allUtilityRecsListenerJob = null
        myCreditOrdersListenerJob = null
        allCreditOrdersListenerJob = null
        subscriptionListenerJob = null
        arenaProfileListenerJob = null
        arenaContactsListenerJob = null
        arenaEventsListenerJob = null
        arenaCosmeticsListenerJob = null
        ownedCosmeticsListenerJob = null
        arenaDirectoryListenerJob = null
        arenaDmRoomsListenerJob = null
        arenaGlobalRoomListenerJob = null
        arenaMessagesListenerJob = null
        arenaAnnouncementsListenerJob = null
        arenaBlockedListenerJob = null
        arenaReportsListenerJob = null
        suspendedProfilesListenerJob = null
        arenaWallpapersListenerJob = null
        adminSecurityListenerJob = null
        userSurveysListenerJob = null
        arenaTypingClearJob = null
        activeCloudUid = null
        _isAuthSignedIn.value = false
        _entitlementLoading.value = false
        _isAdminUser.value = false
        _isPrimaryAdmin.value = false
        _adminSecurityConfig.value = AdminSecurityConfig()
        _adminUnlockError.value = null
        _adminMessageSearchResults.value = emptyList()
        _arenaWallpapers.value = emptyList()
        _userSurveys.value = emptyList()
        _cloudStories.value = emptyList()
        _allStories.value = emptyList()
        _myRecommendations.value = emptyList()
        _allRecommendations.value = emptyList()
        _myBugReports.value = emptyList()
        _allBugReports.value = emptyList()
        _allUtilityRecommendations.value = emptyList()
        _myCreditOrders.value = emptyList()
        _allCreditOrders.value = emptyList()
        _arenaProfile.value = null
        _arenaProfileLoaded.value = false
        _arenaContacts.value = emptyList()
        _arenaEvents.value = emptyList()
        _arenaCosmetics.value = emptyList()
        _arenaCosmeticsLoaded.value = false
        _ownedCosmeticIds.value = emptySet()
        _arenaDirectory.value = emptyList()
        _arenaDirectoryLoaded.value = false
        _peerProfilesCache.value = emptyMap()
        _arenaAnnouncements.value = emptyMap()
        _arenaBlockedUsers.value = emptyMap()
        _arenaSafetyReports.value = emptyList()
        _suspendedProfiles.value = emptyList()
        _followCountsByUid.value = emptyMap()
        peerProfilesInFlight.clear()
        peerProfilesAttempted.clear()
        lastAutoSyncedDirectoryKey = ""
        viewModelScope.launch {
            val currentUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
            if (currentUid == null) {
                repo.setActiveAccountScope(null)
            }
        }
        _arenaDmRooms.value = emptyList()
        _arenaGlobalRoom.value = null
        _activeArenaChatId.value = null
        _cloudArenaMessages.value = emptyList()
        _exploreState.value = ExploreUiState(
            isLoading = false,
            stats = CloudCatalogStats(databaseId = repo.cloudExplore.databaseId),
        )
        // Clear cached Pro plan, credits, and Pro palette so logged-out Guest never inherits Pro perks
        viewModelScope.launch {
            if (Firebase.auth.currentUser == null) {
                repo.clearEntitlementForLogout()
            }
        }
    }

    private fun currentEpochDay(): Long {
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
        return year.toLong() * 1000L + dayOfYear.toLong()
    }

    private fun computeNextStreak(currentStreak: Int, lastStreakDay: Long, today: Long): Int {
        if (lastStreakDay == today) return currentStreak.coerceAtLeast(1)
        val calYesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        val yesterdayKey = calYesterday.get(Calendar.YEAR).toLong() * 1000L + calYesterday.get(Calendar.DAY_OF_YEAR).toLong()
        return if (lastStreakDay == yesterdayKey) (currentStreak + 1).coerceAtLeast(1) else 1
    }

    fun recordStoryReadXp(story: SleepStory) {
        viewModelScope.launch {
            val prefsSnap = repo.preferencesFlow.first()
            if (story.id in prefsSnap.xpReadStoryIds) return@launch
            repo.markStoryXpEarned(story.id)
            awardSleepXp(xpDelta = 10L, minutesDelta = story.readMinutes.toLong(), countSession = false, reason = "story")
        }
    }

    private fun awardSleepXp(
        xpDelta: Long,
        minutesDelta: Long,
        countSession: Boolean,
        reason: String,
    ) {
        viewModelScope.launch {
            val today = currentEpochDay()
            val prefsSnap = repo.preferencesFlow.first()
            val newStreak = if (countSession) {
                computeNextStreak(prefsSnap.userStreakDays, prefsSnap.lastStreakDay, today)
            } else {
                prefsSnap.userStreakDays
            }
            val (newXp, newLevel) = repo.addUserXpAndStreak(
                xpDelta = xpDelta,
                streakDays = if (countSession) newStreak else null,
            )
            if (countSession) {
                repo.setLastStreakDay(today)
            }
            if (xpDelta != 0L) {
                val (label, cat) = friendlyXpSourceLabel(reason)
                repo.appendXpHistory(
                    XpHistoryEntry(
                        id = "xp_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}",
                        sourceTitle = label,
                        xpDelta = xpDelta.toInt(),
                        category = cat,
                        timestampMs = System.currentTimeMillis(),
                    ),
                )
            }
            if (Firebase.auth.currentUser != null) {
                _arenaProfile.value?.let { prof ->
                    repo.upsertArenaDirectory(
                        profile = prof.copy(
                            isPro = prof.isPro || entitlement.value.isProActive(),
                            todaySleepMinutes = prefsSnap.todaySleepMinutes(),
                            avgSleepMinutes = prefsSnap.averageSleepMinutes(),
                        ),
                        xp = newXp.toInt(),
                        level = newLevel,
                        streakDays = newStreak,
                    )
                }
            }
        }
    }

    private fun shouldNotifyItem(key: String, itemTimestampMs: Long): Boolean {
        if (!notifSyncReady || !notifSeedCompleted) return false
        if (key in notifSeenKeys) return false
        if (notifBaselineMs <= 0L) return false
        return itemTimestampMs > notifBaselineMs
    }

    private fun markNotifItemSeen(userId: String, key: String) {
        if (key.isBlank() || !notifSeenKeys.add(key)) return
        val snapshot = notifSeenKeys.toSet()
        val baseline = notifBaselineMs.takeIf { it > 0L } ?: System.currentTimeMillis()
        viewModelScope.launch {
            repo.saveNotificationSyncState(baseline, snapshot)
            repo.saveNotificationMeta(userId, baseline, snapshot)
        }
    }

    fun joinArenaEvent(event: ArenaEventBanner, onOpenedRoom: ((ArenaChatRoom) -> Unit)? = null) {
        val uid = activeCloudUid ?: Firebase.auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            showMessage("Sign in with Google to join events.")
            return
        }
        viewModelScope.launch {
            val prefsSnap = repo.preferencesFlow.first()
            val modNow = System.currentTimeMillis()
            if (prefsSnap.arenaModPermBlocked) {
                showMessage("You are permanently blocked from Event & Global chats. Request an unblock from Admin.")
                return@launch
            }
            if (prefsSnap.arenaModBlockUntilMs > modNow) {
                val left = RoboModerator.formatDurationRemaining(prefsSnap.arenaModBlockUntilMs - modNow)
                showMessage("You are temporarily blocked from Event & Global chats for $left.")
                return@launch
            }
            val alreadyJoined = event.id in joinedEventIds.value
            repo.markEventJoined(event.id)
            if (!alreadyJoined) {
                val rewardNum = Regex("\\d+").find(event.rewardLabel)?.value?.toLongOrNull() ?: 25L
                awardSleepXp(xpDelta = rewardNum.coerceIn(10L, 150L), minutesDelta = 0L, countSession = false, reason = "event_join")
            }
            repo.joinOrCreateEventChatRoom(event).onSuccess { room ->
                _activeEventRoom.value = room
                openArenaChat(
                    chatId = room.id,
                    title = room.title,
                    memberUids = room.memberUids,
                )
                onOpenedRoom?.invoke(room)
            }.onFailure { err ->
                showMessage(err.message ?: "Joined event, but room could not open yet.")
            }
        }
    }

    fun endArenaEventChat(chatId: String) {
        viewModelScope.launch {
            repo.endEventChatRoom(chatId).onSuccess {
                _activeEventRoom.value = _activeEventRoom.value?.copy(eventEnded = true)
                showMessage("Event marked as ended.")
            }.onFailure { err ->
                showMessage(err.message ?: "Could not end event.")
            }
        }
    }

    fun toggleStoryBookmark(story: SleepStory) {
        viewModelScope.launch {
            repo.toggleBookmarkedStoryId(story.id)
        }
    }

    fun clearAdminStoryState() {
        _adminStoryState.value = AdminStoryUiState()
    }

    fun adminPublishStory(
        title: String,
        subtitle: String,
        body: String,
        category: String,
        authorName: String,
        coverImageUrl: String?,
        readMinutes: Int,
    ) {
        viewModelScope.launch {
            _adminStoryState.value = AdminStoryUiState(
                isPublishing = true,
                statusText = "Publishing Nightly read…",
            )
            val result = try {
                repo.publishSleepStory(
                    title = title,
                    subtitle = subtitle,
                    body = body,
                    category = category,
                    authorName = authorName,
                    coverImageUrl = coverImageUrl,
                    readMinutes = readMinutes,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }

            result.onSuccess { published ->
                _adminStoryState.value = AdminStoryUiState(
                    isPublishing = false,
                    statusText = "Published & notified listeners!",
                    publishedStory = published,
                )
                showMessage("Published \"${published.title}\" to Nightly")
            }.onFailure { err ->
                _adminStoryState.value = AdminStoryUiState(
                    isPublishing = false,
                    error = err.message ?: "Could not publish story.",
                )
            }
        }
    }

    fun adminDeleteStory(story: SleepStory) {
        if (story.isBundledStarter) {
            showMessage("Starter guides are built into the app.")
            return
        }
        viewModelScope.launch {
            val res = repo.deleteSleepStory(story.id)
            res.onSuccess {
                showMessage("Removed \"${story.title}\" from Nightly")
            }.onFailure { err ->
                showMessage(err.message ?: "Could not delete story")
            }
        }
    }

    fun submitUserStoryWithSilentReview(
        title: String,
        subtitle: String,
        body: String,
        category: String,
        tags: List<String>,
        coverImageUrl: String?,
        coverImageBase64: String?,
        onDone: (Boolean, String) -> Unit,
    ) {
        val user = Firebase.auth.currentUser
        if (user == null) {
            onDone(false, "Please sign in with Google to publish a story.")
            return
        }
        val authorName = _arenaProfile.value?.displayName?.takeIf { it.isNotBlank() }
            ?: user.displayName?.takeIf { it.isNotBlank() }
            ?: "Smilesleep Member"

        viewModelScope.launch {
            // Review FIRST — unapproved stories are NEVER saved to Firestore or shown live
            val review = groqAgent.reviewUserStory(
                title = title,
                subtitle = subtitle,
                body = body,
                category = category,
                tags = tags,
            )
            review.onFailure { err ->
                onDone(false, "Could not review story right now: ${err.message ?: "please try again."}")
                return@launch
            }
            val verdict = review.getOrNull() ?: run {
                onDone(false, "Could not review story right now. Please try again.")
                return@launch
            }
            if (!verdict.approved) {
                val reason = verdict.reason.ifBlank { "Please keep stories calm, safe, and respectful." }
                onDone(false, "Not published: $reason")
                showMessage("Story not published: $reason")
                return@launch
            }

            // Only APPROVED stories are saved directly to live Nightly Reads
            val res = repo.submitUserSleepStory(
                title = title,
                subtitle = subtitle,
                body = body,
                category = category,
                authorName = authorName,
                tags = tags,
                coverImageUrl = coverImageUrl,
                coverImageBase64 = coverImageBase64,
                moderationStatus = "approved",
                moderationReason = verdict.reason,
            )
            res.onSuccess { savedStory ->
                markNotifItemSeen(user.uid, "story_${savedStory.id}")
                onDone(true, "Approved & published live to Nightly Reads!")
                showMessage("Your story is live!")
            }.onFailure { err ->
                onDone(false, err.message ?: "Could not publish your story.")
            }
        }
    }

    fun updateUserStoryWithSilentReview(
        story: SleepStory,
        title: String,
        subtitle: String,
        body: String,
        category: String,
        tags: List<String>,
        coverImageUrl: String?,
        coverImageBase64: String?,
        onDone: (Boolean, String) -> Unit,
    ) {
        val user = Firebase.auth.currentUser
        if (user == null) {
            onDone(false, "Please sign in with Google to update your story.")
            return
        }
        val authorName = _arenaProfile.value?.displayName?.takeIf { it.isNotBlank() }
            ?: user.displayName?.takeIf { it.isNotBlank() }
            ?: story.authorName

        viewModelScope.launch {
            val review = groqAgent.reviewUserStory(
                title = title,
                subtitle = subtitle,
                body = body,
                category = category,
                tags = tags,
            )
            review.onFailure { err ->
                onDone(false, "Could not review updated story: ${err.message ?: "please try again."}")
                return@launch
            }
            val verdict = review.getOrNull() ?: run {
                onDone(false, "Could not review updated story. Please try again.")
                return@launch
            }
            if (!verdict.approved) {
                val reason = verdict.reason.ifBlank { "Please keep stories calm, safe, and respectful." }
                onDone(false, "Update not saved: $reason")
                showMessage("Story update declined: $reason")
                return@launch
            }

            val res = repo.updateUserSleepStory(
                storyId = story.id,
                title = title,
                subtitle = subtitle,
                body = body,
                category = category,
                authorName = authorName,
                tags = tags,
                coverImageUrl = coverImageUrl,
                coverImageBase64 = coverImageBase64,
                moderationStatus = "approved",
                moderationReason = verdict.reason,
            )
            res.onSuccess {
                onDone(true, "Story updated live!")
                showMessage("Story updated!")
            }.onFailure { err ->
                onDone(false, err.message ?: "Could not update your story.")
            }
        }
    }

    fun toggleStoryLike(story: SleepStory) {
        val uid = activeCloudUid ?: Firebase.auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            showMessage("Sign in with Google to like stories.")
            return
        }
        val currentlyLiked = story.isLikedBy(uid)
        viewModelScope.launch {
            repo.toggleStoryLike(story.id, uid, currentlyLiked)
                .onFailure { err -> showMessage(err.message ?: "Could not update like.") }
        }
    }

    fun toggleStoryDislike(story: SleepStory) {
        val uid = activeCloudUid ?: Firebase.auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            showMessage("Sign in with Google to react to stories.")
            return
        }
        val currentlyDisliked = story.isDislikedBy(uid)
        viewModelScope.launch {
            repo.toggleStoryDislike(story.id, uid, currentlyDisliked)
                .onFailure { err -> showMessage(err.message ?: "Could not update reaction.") }
        }
    }

    fun refreshFollowCounts(userId: String) {
        if (userId.isBlank()) return
        viewModelScope.launch {
            repo.fetchFollowCounts(userId).onSuccess { counts ->
                _followCountsByUid.value = _followCountsByUid.value + (userId to counts)
            }
        }
    }

    fun toggleFollowAuthor(targetUid: String, targetName: String) {
        val uid = activeCloudUid ?: Firebase.auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            showMessage("Sign in with Google to follow authors.")
            return
        }
        if (targetUid.isBlank() || targetUid == uid) return
        val currentlyFollowing = targetUid in _followingUids.value
        viewModelScope.launch {
            repo.toggleFollowAuthor(targetUid, targetName, currentlyFollowing)
                .onSuccess { nowFollowing ->
                    val currentTarget = _followCountsByUid.value[targetUid]
                    if (currentTarget != null) {
                        val nextFollowers = (currentTarget.first + if (nowFollowing) 1 else -1).coerceAtLeast(0)
                        _followCountsByUid.value = _followCountsByUid.value + (targetUid to (nextFollowers to currentTarget.second))
                    }
                    refreshFollowCounts(targetUid)
                    refreshFollowCounts(uid)
                    showMessage(if (nowFollowing) "Following $targetName" else "Unfollowed $targetName")
                }
                .onFailure { err -> showMessage(err.message ?: "Could not update follow.") }
        }
    }

    fun deleteStoryByOwner(story: SleepStory, onDeleted: (() -> Unit)? = null) {
        if (story.isBundledStarter) {
            showMessage("Starter guides are built into the app.")
            return
        }
        viewModelScope.launch {
            repo.deleteSleepStory(story.id)
                .onSuccess {
                    showMessage("Story deleted")
                    onDeleted?.invoke()
                }
                .onFailure { err -> showMessage(err.message ?: "Could not delete story.") }
        }
    }

    fun refreshExploreTracks() {
        val user = runCatching { Firebase.auth.currentUser }.getOrNull()
        if (user == null) {
            _exploreState.value = _exploreState.value.copy(
                isLoading = false,
                error = "Please sign in with Google to view Explore songs.",
            )
            return
        }
        viewModelScope.launch {
            _exploreState.value = _exploreState.value.copy(isLoading = true, error = null)
            val result = repo.fetchExploreTracksOnce()
            result.onSuccess { list ->
                _exploreState.value = _exploreState.value.copy(
                    isLoading = false,
                    tracks = list,
                    stats = CloudCatalogStats(
                        trackCount = list.size,
                        databaseId = repo.cloudExplore.databaseId,
                        isConnected = true,
                    ),
                    error = null,
                )
            }.onFailure { err ->
                _exploreState.value = _exploreState.value.copy(
                    isLoading = false,
                    error = err.message ?: "Could not refresh Explore songs.",
                )
            }
        }
    }

    fun playExploreTrack(track: CloudExploreTrack) {
        val entity = track.toPlayableTrackEntity()
        val baseQueue = _exploreState.value.tracks.map { it.toPlayableTrackEntity() }
        val queue = if (baseQueue.any { it.uri == entity.uri && it.id == entity.id }) {
            baseQueue
        } else {
            listOf(entity) + baseQueue
        }
        ensureServiceAndRun(PlaybackCommand.PlayTrack(entity, queue))
    }

    fun downloadExploreTrackOffline(track: CloudExploreTrack) {
        downloadDirectAudio(
            url = track.audioUrl,
            title = track.title,
            thumbnailUrl = track.thumbnailUrl,
        )
    }

    fun toggleExploreFavorite(track: CloudExploreTrack) {
        val currentlyFav = track.id in _exploreState.value.favoriteIds
        val optimisticSet = _exploreState.value.favoriteIds.toMutableSet().apply {
            if (currentlyFav) remove(track.id) else add(track.id)
        }
        _exploreState.value = _exploreState.value.copy(favoriteIds = optimisticSet)
        viewModelScope.launch {
            val res = repo.toggleExploreFavorite(track, currentlyFav)
            res.onSuccess { nowFav ->
                showMessage(
                    if (nowFav) "Saved \"${track.title}\" to favorites"
                    else "Removed \"${track.title}\" from favorites",
                )
            }.onFailure { err ->
                val reverted = _exploreState.value.favoriteIds.toMutableSet().apply {
                    if (currentlyFav) add(track.id) else remove(track.id)
                }
                _exploreState.value = _exploreState.value.copy(favoriteIds = reverted)
                showMessage(err.message ?: "Could not update favorite")
            }
        }
    }

    // --- Admin Studio (Firestore Explore Catalog Management) ---
    fun clearAdminUploadState() {
        _adminUploadState.value = AdminUploadUiState()
    }

    fun adminPublishTrack(
        title: String,
        artist: String,
        category: String,
        audioUrl: String,
        thumbnailUrl: String?,
        durationMinutes: Int = 0,
    ) {
        viewModelScope.launch {
            _adminUploadState.value = AdminUploadUiState(
                isPublishing = true,
                statusText = "Publishing track to Smilesleep Cloud…",
            )
            val durationMs = durationMinutes.coerceAtLeast(0).toLong() * 60_000L
            val result = try {
                repo.publishExploreTrack(
                    title = title,
                    artist = artist,
                    category = category,
                    audioUrl = audioUrl,
                    thumbnailUrl = thumbnailUrl,
                    durationMs = durationMs,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }

            result.onSuccess { published ->
                _adminUploadState.value = AdminUploadUiState(
                    isPublishing = false,
                    statusText = "Published to Explore!",
                    publishedTrack = published,
                )
                repo.insertNotification(
                    AppNotificationEntity(
                        title = "New in Explore: ${published.title}",
                        body = "${published.artist} • Ready to play in ${published.category}.",
                        type = "EXPLORE_NEW",
                        targetScreen = NotificationTarget.EXPLORE.name,
                    ),
                )
                showMessage("Published \"${published.title}\" to Explore")
            }.onFailure { err ->
                _adminUploadState.value = AdminUploadUiState(
                    isPublishing = false,
                    error = err.message ?: "Could not publish track.",
                )
            }
        }
    }

    fun adminDeleteExploreTrack(track: CloudExploreTrack) {
        viewModelScope.launch {
            val res = repo.deleteExploreTrack(track.id)
            res.onSuccess {
                showMessage("Removed \"${track.title}\" from Explore")
            }.onFailure { err ->
                showMessage(err.message ?: "Delete failed")
            }
        }
    }

    fun nextEnabledAlarm(): AlarmEntity? {
        val enabled = alarms.value.filter { it.enabled }
        return enabled.minByOrNull { AlarmScheduler.computeNextTriggerMillis(it) }
    }

    fun clearPlaybackError() {
        ensureServiceAndRun(PlaybackCommand.ClearError)
    }

    // --- System Media Volume Check ---
    private fun readMediaVolumePercent(): Int {
        val am = audioManager ?: return 100
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val current = am.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, max)
        return ((current * 100f) / max).toInt()
    }

    fun refreshMediaVolume() {
        _mediaVolumePercent.value = readMediaVolumePercent()
    }

    fun raiseMediaVolumeToComfortable() {
        val am = audioManager ?: return
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = (max * 0.5f).toInt().coerceIn(1, max)
        runCatching {
            am.setStreamVolume(AudioManager.STREAM_MUSIC, target, AudioManager.FLAG_SHOW_UI)
        }
        refreshMediaVolume()
    }

    // --- Pull-to-Refresh Across Screens ---
    fun refreshAllData() {
        if (_isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                refreshPermissions()
                refreshMediaVolume()
                _downloadedBytes.value = repo.getDownloadStorageBytes()

                if (PermissionHelper.hasAudioPermission(app)) {
                    runCatching { repo.scanAndImportDeviceMusic() }
                }

                runCatching {
                    val prefs = repo.preferencesFlow.first()
                    PrayerAdhanScheduler.syncAll(app, prefs)
                }

                val user = runCatching { Firebase.auth.currentUser }.getOrNull()
                if (user != null) {
                    val res = repo.fetchExploreTracksOnce()
                    res.onSuccess { list ->
                        _exploreState.value = _exploreState.value.copy(
                            isLoading = false,
                            tracks = list,
                            stats = CloudCatalogStats(
                                trackCount = list.size,
                                databaseId = repo.cloudExplore.databaseId,
                                isConnected = true,
                            ),
                            error = null,
                        )
                    }.onFailure { err ->
                        _exploreState.value = _exploreState.value.copy(
                            isLoading = false,
                            error = err.message ?: "Could not refresh Explore songs.",
                        )
                    }
                    runCatching {
                        repo.fetchSubscriptionOnce(user.uid).onSuccess { ent ->
                            if (ent != null) {
                                repo.saveLocalEntitlement(ent)
                            }
                        }
                    }
                    runCatching { flushArenaOutbox() }
                    touchArenaPresence(force = true)
                    showMessage("Refreshed & synced")
                } else {
                    showMessage("Refreshed local library & alarms")
                }
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    // --- Music / Song / Ringtone Recommendations ---
    fun submitRecommendation(
        title: String,
        kind: String,
        mediaUrl: String?,
        note: String?,
        onDone: (Boolean, String) -> Unit,
    ) {
        val user = runCatching { Firebase.auth.currentUser }.getOrNull()
        if (user == null) {
            onDone(false, "Please sign in with Google to send recommendations.")
            return
        }
        viewModelScope.launch {
            val res = repo.submitRecommendation(
                title = title,
                kind = kind,
                mediaUrl = mediaUrl,
                note = note,
                submittedByName = user.displayName?.takeIf { it.isNotBlank() }
                    ?: user.email?.substringBefore("@")
                    ?: "Smilesleep Listener",
            )
            res.onSuccess {
                showMessage("Sent \"${it.title}\" to Smilesleep Admin! (+15 XP)")
                awardSleepXp(xpDelta = 15L, minutesDelta = 0L, countSession = false, reason = "recommendation")
                onDone(true, "Recommendation sent! You'll get a notification if it's approved.")
            }.onFailure { err ->
                onDone(false, err.message ?: "Could not submit recommendation.")
            }
        }
    }

    fun adminApproveRecommendation(rec: MusicRecommendation, thankYouMessage: String? = null) {
        viewModelScope.launch {
            val msg = thankYouMessage?.trim()?.takeIf { it.isNotBlank() }
                ?: "Thank you for suggesting \"${rec.title}\"! We love it and plan to add it soon."
            val res = repo.reviewRecommendation(rec.id, "approved", msg)
            res.onSuccess {
                showMessage("Approved \"${rec.title}\" & notified ${rec.submittedByName}!")
            }.onFailure { err ->
                showMessage(err.message ?: "Could not approve recommendation.")
            }
        }
    }

    fun adminDeclineRecommendation(rec: MusicRecommendation) {
        viewModelScope.launch {
            val res = repo.reviewRecommendation(rec.id, "declined", "Thanks for sharing! We'll keep this in mind for later.")
            res.onSuccess { showMessage("Updated \"${rec.title}\"") }
                .onFailure { showMessage(it.message ?: "Update failed.") }
        }
    }

    fun adminDeleteRecommendation(rec: MusicRecommendation) {
        viewModelScope.launch {
            val res = repo.deleteRecommendation(rec.id)
            res.onSuccess { showMessage("Removed request \"${rec.title}\"") }
                .onFailure { showMessage(it.message ?: "Delete failed.") }
        }
    }

    // --- Smilesleep AI Agent (Groq openai/gpt-oss-120b + Real Actions + Scheduled Tasks) ---
    fun clearAiError() {
        _aiError.value = null
    }

    fun clearAiChat() {
        viewModelScope.launch { repo.clearAiMessages() }
    }

    fun sendAiMessage(userPrompt: String) {
        val clean = userPrompt.trim()
        if (clean.isEmpty() || _aiBusy.value) return
        viewModelScope.launch {
            val currentEnt = normalizeAndPersistEntitlement(repo.preferencesFlow.first().toEntitlement(), syncCloud = false)
            if (currentEnt.aiCredits <= 0) {
                triggerSubscriptionPrompt(
                    "You used all your AI credits! Upgrade to Smilesleep Pro (100 credits/month) or watch 5 ads for 1 month free.",
                )
                return@launch
            }
            _aiBusy.value = true
            _aiError.value = null
            repo.insertAiMessage(AiChatMessageEntity(role = "user", content = clean))

            val history = aiMessages.value.takeLast(10).map { it.role to it.content }
            val appSummary = buildAiContextSummary()
            val result = groqAgent.sendAgentMessage(clean, history, appSummary)

            result.onSuccess { response ->
                val actionResults = mutableListOf<String>()
                for (action in response.toolActions) {
                    val outcome = executeAgentTool(action)
                    if (outcome.isNotBlank()) actionResults += outcome
                }
                val actionSummary = actionResults.takeIf { it.isNotEmpty() }?.joinToString("\n")
                repo.insertAiMessage(
                    AiChatMessageEntity(
                        role = "assistant",
                        content = response.content,
                        reasoning = response.reasoning,
                        actionSummary = actionSummary,
                    ),
                )
                lastLocalCreditConsumeMs = System.currentTimeMillis()
                val latestEnt = repo.preferencesFlow.first().toEntitlement()
                val updatedEnt = latestEnt.copy(aiCredits = (latestEnt.aiCredits - 1).coerceAtLeast(0))
                repo.saveLocalEntitlement(updatedEnt)
                if (Firebase.auth.currentUser != null) {
                    repo.syncEntitlementToCloud(updatedEnt)
                }
            }.onFailure { err ->
                val msg = err.message ?: "Something went wrong reaching Smilesleep AI."
                _aiError.value = msg
                repo.insertAiMessage(
                    AiChatMessageEntity(
                        role = "assistant",
                        content = msg,
                    ),
                )
            }
            _aiBusy.value = false
        }
    }

    private fun buildAiContextSummary(): String {
        val pb = playback.value
        val activeMix = pb.activeAmbientLevels.entries.joinToString(", ") { "${it.key}=${(it.value * 100).toInt()}%" }
            .ifBlank { "none" }
        val localTrackNames = tracks.value.take(12).joinToString(", ") { "\"${it.title}\"" }
            .ifBlank { "none" }
        val exploreNames = _exploreState.value.tracks.take(15).joinToString(", ") { "\"${it.title}\" (${it.category})" }
            .ifBlank { "none loaded (user may be in Guest Mode)" }
        val storyNames = _allStories.value.take(8).joinToString("; ") { "\"${it.title}\" — ${it.subtitle}" }
            .ifBlank { "none published yet" }
        val alarmNames = alarms.value.joinToString(", ") {
            "${FormatUtils.formatAlarmTime(it.hour, it.minute)} \"${it.label}\" (${if (it.enabled) "ON" else "OFF"})"
        }.ifBlank { "none" }
        val activeTasksSummary = aiTasks.value.filter { it.status == "ACTIVE" }.joinToString("; ") {
            val t = SimpleDateFormat("MMM d h:mm a", Locale.getDefault()).format(Date(it.scheduledAtMs))
            "\"${it.title}\" at $t${if (it.repeatDaily) " (daily)" else ""}"
        }.ifBlank { "none" }

        return """
            - Currently playing: ${if (pb.isPlaying) pb.displayTitle else "nothing"} (mix: $activeMix)
            - Sleep timer active: ${if (pb.isTimerActive) FormatUtils.formatTimerCountdown(pb.sleepTimerRemainingMs) else "no"}
            - Media volume: ${_mediaVolumePercent.value}%
            - Local songs: $localTrackNames
            - Explore catalog tracks: $exploreNames
            - Latest Nightly Reads stories: $storyNames
            - Alarms: $alarmNames
            - Active AI scheduled tasks: $activeTasksSummary
        """.trimIndent()
    }

    private suspend fun executeAgentTool(action: AiToolAction): String {
        val args = action.args
        return when (action.name) {
            "play_ambient_sound" -> {
                val id = args.optString("sound_id", "rain").lowercase().trim()
                val validId = if (AmbientTemplates.byId(id) != null) id else "rain"
                val level = args.optDouble("level", 0.65).toFloat().coerceIn(0.1f, 1.0f)
                toggleAmbientSound(validId, level)
                "Started ${AmbientTemplates.byId(validId)?.title ?: validId} at ${(level * 100).toInt()}%"
            }

            "play_track" -> {
                val q = args.optString("query", "").trim().lowercase()
                val localMatch = tracks.value.firstOrNull {
                    it.isPlayableInApp && (it.title.lowercase().contains(q) || it.artist.lowercase().contains(q))
                }
                if (localMatch != null) {
                    playTrack(localMatch)
                    "Playing \"${localMatch.title}\" from Library"
                } else {
                    val cloudMatch = _exploreState.value.tracks.firstOrNull {
                        it.title.lowercase().contains(q) || it.artist.lowercase().contains(q) || it.category.lowercase().contains(q)
                    }
                    if (cloudMatch != null) {
                        playExploreTrack(cloudMatch)
                        "Playing \"${cloudMatch.title}\" from Explore"
                    } else {
                        "No track matched \"$q\" — try adding it or playing rain/ocean sounds"
                    }
                }
            }

            "stop_or_pause_audio" -> {
                when (args.optString("command", "stop").lowercase()) {
                    "pause" -> {
                        if (playback.value.isPlaying) togglePlayPause()
                        "Paused audio"
                    }
                    "resume" -> {
                        if (!playback.value.isPlaying) togglePlayPause()
                        "Resumed audio"
                    }
                    else -> {
                        closePlayer()
                        "Stopped playback"
                    }
                }
            }

            "start_sleep_timer" -> {
                val mins = args.optInt("minutes", 30).coerceIn(1, 240)
                startSleepTimer(mins, preferences.value.defaultFadeOutSeconds, false)
                "Started ${mins}-minute sleep timer"
            }

            "set_alarm" -> {
                val h = args.optInt("hour", 7).coerceIn(0, 23)
                val m = args.optInt("minute", 0).coerceIn(0, 59)
                val label = args.optString("label", "Wake Up").ifBlank { "Wake Up" }
                saveAlarm(AlarmEntity(label = label, hour = h, minute = m, enabled = true))
                "Alarm set for ${FormatUtils.formatAlarmTime(h, m)} (\"$label\")"
            }

            "schedule_task" -> {
                val title = args.optString("title", "Scheduled Sleep Task").ifBlank { "Scheduled Sleep Task" }
                val desc = args.optString("description", title).ifBlank { title }
                val actionType = args.optString("action_type", "REMINDER").uppercase()
                val payload = args.optString("action_payload", "{}").ifBlank { "{}" }
                val repeatDaily = args.optBoolean("repeat_daily", false)

                val triggerMs = if (args.has("delay_minutes") && args.optInt("delay_minutes", 0) > 0) {
                    System.currentTimeMillis() + args.optInt("delay_minutes").coerceIn(1, 1440) * 60_000L
                } else if (args.has("target_hour")) {
                    val h = args.optInt("target_hour", 22).coerceIn(0, 23)
                    val m = args.optInt("target_minute", 0).coerceIn(0, 59)
                    Calendar.getInstance().apply {
                        set(Calendar.HOUR_OF_DAY, h)
                        set(Calendar.MINUTE, m)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                        if (timeInMillis <= System.currentTimeMillis() + 5_000L) {
                            add(Calendar.DAY_OF_YEAR, 1)
                        }
                    }.timeInMillis
                } else {
                    System.currentTimeMillis() + 15 * 60_000L
                }

                val entity = ScheduledAiTaskEntity(
                    title = title,
                    description = desc,
                    actionType = actionType,
                    actionPayloadJson = payload,
                    scheduledAtMs = triggerMs,
                    repeatDaily = repeatDaily,
                    status = "ACTIVE",
                )
                val id = repo.insertAiTask(entity)
                AiTaskScheduler.scheduleTask(app, entity.copy(id = id))
                val whenStr = SimpleDateFormat("EEE h:mm a", Locale.getDefault()).format(Date(triggerMs))
                "Scheduled \"$title\" for $whenStr${if (repeatDaily) " (daily)" else ""}"
            }

            else -> ""
        }
    }

    fun cancelAiTask(task: ScheduledAiTaskEntity) {
        viewModelScope.launch {
            AiTaskScheduler.cancelTask(app, task.id)
            repo.updateAiTaskStatus(task.id, "CANCELLED", System.currentTimeMillis())
            showMessage("Cancelled \"${task.title}\"")
        }
    }

    fun deleteAiTask(task: ScheduledAiTaskEntity) {
        viewModelScope.launch {
            AiTaskScheduler.cancelTask(app, task.id)
            repo.deleteAiTask(task)
            showMessage("Deleted \"${task.title}\"")
        }
    }

    fun runAiTaskNow(task: ScheduledAiTaskEntity) {
        viewModelScope.launch {
            val json = runCatching { JSONObject(task.actionPayloadJson) }.getOrNull() ?: JSONObject()
            when (task.actionType.uppercase()) {
                "PLAY_AMBIENT" -> {
                    val soundId = json.optString("sound_id", "rain").ifBlank { "rain" }
                    val level = json.optDouble("level", 0.65).toFloat().coerceIn(0.1f, 1f)
                    toggleAmbientSound(soundId, level)
                }
                "STOP_AUDIO" -> closePlayer()
                "START_TIMER" -> {
                    val mins = json.optInt("minutes", 30).coerceIn(1, 240)
                    startSleepTimer(mins, preferences.value.defaultFadeOutSeconds, false)
                }
                "SET_ALARM" -> {
                    val h = json.optInt("hour", 7).coerceIn(0, 23)
                    val m = json.optInt("minute", 0).coerceIn(0, 59)
                    val label = json.optString("label", "AI Wake-Up")
                    saveAlarm(AlarmEntity(label = label, hour = h, minute = m, enabled = true))
                }
                "REMINDER" -> {
                    val noticeMsg = json.optString("message", task.description)
                        .ifBlank { task.description }
                        .ifBlank { task.title }
                    val alarmIntent = Intent(app, AlarmRingingService::class.java).apply {
                        action = AlarmRingingService.ACTION_START_RINGING
                        putExtra(AlarmScheduler.EXTRA_ALARM_ID, -(2000L + task.id))
                        putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, task.title)
                        putExtra(AlarmScheduler.EXTRA_RINGTONE_URI, "chime:bell")
                        putExtra(AlarmScheduler.EXTRA_FADE_IN_SEC, 5)
                        putExtra(AlarmScheduler.EXTRA_SNOOZE_MIN, 10)
                        putExtra(AlarmScheduler.EXTRA_VIBRATE, true)
                        putExtra(AlarmScheduler.EXTRA_IS_AI_REMINDER, true)
                        putExtra(AlarmScheduler.EXTRA_REMINDER_BODY, noticeMsg)
                    }
                    runCatching {
                        androidx.core.content.ContextCompat.startForegroundService(app, alarmIntent)
                    }
                }
            }
            val now = System.currentTimeMillis()
            repo.updateAiTaskStatus(task.id, if (task.repeatDaily) "ACTIVE" else "COMPLETED", now)
            repo.insertNotification(
                AppNotificationEntity(
                    title = "Scheduled Task Done: ${task.title}",
                    body = task.description,
                    type = "AI_TASK",
                    targetScreen = NotificationTarget.AI_ASSISTANT.name,
                ),
            )
            showMessage("Ran \"${task.title}\"")
        }
    }

    // --- Prayer & Adhan Times + Reminder Control ---
    private suspend fun syncPrayerAdhanSchedulerFromPrefs() {
        val current = repo.preferencesFlow.first()
        PrayerAdhanScheduler.syncAll(app, current)
    }

    fun detectAndSavePrayerLocation(silent: Boolean = false) {
        if (_prayerDetectingLocation.value) return
        viewModelScope.launch {
            _prayerDetectingLocation.value = true
            try {
                val detected = PrayerLocationHelper.detectCurrentPlace(app)
                repo.setPrayerLocation(
                    lat = detected.latitude,
                    lon = detected.longitude,
                    cityName = detected.cityName,
                    useAutoLocation = true,
                )
                syncPrayerAdhanSchedulerFromPrefs()
                if (!silent) {
                    showMessage(
                        if (detected.fromGps) "Location detected: ${detected.cityName}"
                        else "Using local timezone: ${detected.cityName}",
                    )
                }
            } finally {
                _prayerDetectingLocation.value = false
            }
        }
    }

    fun selectPrayerCityPreset(preset: PrayerCityPreset) {
        viewModelScope.launch {
            repo.setPrayerLocation(
                lat = preset.latitude,
                lon = preset.longitude,
                cityName = preset.name,
                useAutoLocation = false,
            )
            syncPrayerAdhanSchedulerFromPrefs()
            showMessage("Prayer times updated for ${preset.name}")
        }
    }

    fun setPrayerMasterEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.setPrayerMasterEnabled(enabled)
            if (enabled) {
                // Default ON ongoing status notification & pre-prayer TTS reminder when enabling prayer reminders
                repo.setPrayerPersistentNotifEnabled(true)
                repo.setPrayerPreReminderEnabled(true)
            }
            syncPrayerAdhanSchedulerFromPrefs()
            if (enabled) {
                val count = repo.preferencesFlow.first().prayerAdhanEnabledSet.size
                if (count == 0) {
                    showMessage("Adhan & pre-prayer reminders ON — choose prayers below")
                } else {
                    showMessage("Adhan & pre-prayer reminders ON ($count prayer${if (count == 1) "" else "s"})")
                }
            } else {
                showMessage("Prayer Adhan reminders turned off")
            }
        }
    }

    fun togglePrayerReminder(prayer: PrayerName, enabled: Boolean) {
        if (!prayer.isFard) return
        viewModelScope.launch {
            val prefsNow = repo.preferencesFlow.first()
            val updated = prefsNow.prayerAdhanEnabledSet.toMutableSet()
            if (enabled) updated.add(prayer.key) else updated.remove(prayer.key)
            repo.setPrayerAdhanEnabledSet(updated)
            syncPrayerAdhanSchedulerFromPrefs()
            showMessage(
                if (enabled) "${prayer.englishName} Adhan reminder ON"
                else "${prayer.englishName} Adhan reminder OFF",
            )
        }
    }

    fun enableAllFivePrayerAdhans() {
        viewModelScope.launch {
            repo.setPrayerMasterEnabled(true)
            repo.setPrayerPersistentNotifEnabled(true)
            repo.setPrayerPreReminderEnabled(true)
            repo.setPrayerAdhanEnabledSet(PrayerName.fardPrayers.map { it.key }.toSet())
            syncPrayerAdhanSchedulerFromPrefs()
            showMessage("All 5 daily prayers, status bar & pre-prayer alerts ON")
        }
    }

    fun setPrayerPersistentNotifEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.setPrayerPersistentNotifEnabled(enabled)
            syncPrayerAdhanSchedulerFromPrefs()
            showMessage(
                if (enabled) "Ongoing prayer bar shown in notifications"
                else "Ongoing prayer bar hidden",
            )
        }
    }

    fun setPrayerPreReminderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.setPrayerPreReminderEnabled(enabled)
            syncPrayerAdhanSchedulerFromPrefs()
            showMessage(
                if (enabled) "Pre-prayer voice reminder enabled"
                else "Pre-prayer voice reminder turned off",
            )
        }
    }

    fun setPrayerPreReminderMinutes(minutes: Int) {
        viewModelScope.launch {
            repo.setPrayerPreReminderMinutes(minutes)
            syncPrayerAdhanSchedulerFromPrefs()
        }
    }

    fun setPrayerPreReminderLang(langCode: String) {
        viewModelScope.launch {
            repo.setPrayerPreReminderLang(langCode)
            syncPrayerAdhanSchedulerFromPrefs()
        }
    }

    fun testPrePrayerVoiceAlert(prayer: PrayerName) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val prefsNow = repo.preferencesFlow.first()
            val content = com.example.alarm.PrayerPreReminderHelper.buildContent(
                prayer = prayer,
                minutesBefore = prefsNow.prayerPreReminderMinutes,
                preferredLangCode = prefsNow.prayerPreReminderLang,
                locationLabel = prefsNow.prayerCityName,
            )
            withContext(kotlinx.coroutines.Dispatchers.Main) {
                showMessage("Playing ${prayer.englishName} pre-prayer alert…")
            }
            com.example.alarm.PrayerPreReminderReceiver.speakWithTts(app, content)
        }
    }

    fun setPrayerCalcMethod(method: PrayerCalcMethod) {
        viewModelScope.launch {
            repo.setPrayerCalcMethod(method.id)
            syncPrayerAdhanSchedulerFromPrefs()
            showMessage("Method: ${method.displayName}")
        }
    }

    fun setPrayerAsrSchool(school: AsrSchool) {
        viewModelScope.launch {
            repo.setPrayerAsrSchool(school.id)
            syncPrayerAdhanSchedulerFromPrefs()
            showMessage("Asr calculation: ${school.displayName}")
        }
    }

    fun setPrayerVibrate(vibrate: Boolean) {
        viewModelScope.launch {
            repo.setPrayerVibrate(vibrate)
            syncPrayerAdhanSchedulerFromPrefs()
        }
    }

    fun selectAdhanReciter(reciterId: String) {
        viewModelScope.launch {
            repo.setPrayerReciterId(reciterId)
            syncPrayerAdhanSchedulerFromPrefs()
            val reciterName = AdhanReciters.displayNameFor(reciterId, preferences.value.prayerCustomAudioTitle)
            if (reciterId != AdhanReciters.CHIME_RECITER_ID &&
                reciterId != AdhanReciters.CUSTOM_RECITER_ID &&
                !AdhanReciters.isCached(app, reciterId)
            ) {
                _prayerCachingReciterId.value = reciterId
                val res = AdhanReciters.ensureReciterCached(app, reciterId)
                _prayerCachingReciterId.value = null
                _adhanCacheVersion.value++
                syncPrayerAdhanSchedulerFromPrefs()
                res.onSuccess {
                    showMessage("Selected & saved $reciterName offline")
                }.onFailure {
                    showMessage("Selected $reciterName (will stream if online)")
                }
            } else {
                showMessage("Adhan reciter set to $reciterName")
            }
        }
    }

    fun importCustomAdhanAudio(uri: Uri) {
        viewModelScope.launch {
            _prayerCachingReciterId.value = AdhanReciters.CUSTOM_RECITER_ID
            val res = AdhanReciters.importCustomAdhanUri(app, uri)
            _prayerCachingReciterId.value = null
            res.onSuccess { (path, title) ->
                repo.setPrayerCustomAudio(path, title)
                _adhanCacheVersion.value++
                syncPrayerAdhanSchedulerFromPrefs()
                showMessage("Custom Adhan uploaded: $title")
            }.onFailure { err ->
                showMessage(err.message ?: "Could not import selected Adhan audio.")
            }
        }
    }

    fun stopReciterPreview() {
        previewPlayer?.let { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        }
        previewPlayer = null
        _prayerPreviewReciterId.value = null
    }

    fun toggleReciterPreview(reciterId: String) {
        if (_prayerPreviewReciterId.value == reciterId) {
            stopReciterPreview()
            return
        }
        stopReciterPreview()
        stopAtmosphereMusic()
        val prefsNow = preferences.value
        if (reciterId == AdhanReciters.CHIME_RECITER_ID) {
            testPrayerAdhanNow()
            return
        }
        viewModelScope.launch {
            _prayerPreviewReciterId.value = reciterId
            if (reciterId != AdhanReciters.CUSTOM_RECITER_ID && !AdhanReciters.isCached(app, reciterId)) {
                _prayerCachingReciterId.value = reciterId
                AdhanReciters.ensureReciterCached(app, reciterId)
                _prayerCachingReciterId.value = null
                _adhanCacheVersion.value++
            }
            val uriStr = AdhanReciters.resolvePlaybackUri(app, reciterId, prefsNow.prayerCustomAudioPath)
            if (uriStr == AdhanReciters.CHIME_RECITER_ID) {
                _prayerPreviewReciterId.value = null
                showMessage("Please upload an audio file or select an Adhan reciter.")
                return@launch
            }
            // Pause active sleep audio cleanly while auditioning Adhan
            if (playback.value.isPlaying) {
                ensureServiceAndRun(PlaybackCommand.TogglePlayPause)
            }
            runCatching {
                val mp = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build(),
                    )
                    setDataSource(app, Uri.parse(uriStr))
                    setOnPreparedListener { player ->
                        if (_prayerPreviewReciterId.value == reciterId) {
                            player.start()
                        } else {
                            runCatching { player.release() }
                        }
                    }
                    setOnCompletionListener {
                        stopReciterPreview()
                    }
                    setOnErrorListener { _, _, _ ->
                        stopReciterPreview()
                        showMessage("Could not play Adhan preview right now.")
                        true
                    }
                    prepareAsync()
                }
                previewPlayer = mp
            }.onFailure {
                stopReciterPreview()
                showMessage("Unable to preview Adhan audio.")
            }
        }
    }

    fun testPrayerAdhanNow(prayer: PrayerName? = null) {
        stopReciterPreview()
        val prefsNow = preferences.value
        val method = PrayerCalcMethod.fromId(prefsNow.prayerCalcMethodId)
        val asrSchool = AsrSchool.fromId(prefsNow.prayerAsrSchoolId)
        val schedule = PrayerTimeCalculator.computeSchedule(
            latitude = prefsNow.prayerLatitude,
            longitude = prefsNow.prayerLongitude,
            cityName = prefsNow.prayerCityName.takeIf { it.isNotBlank() },
            method = method,
            asrSchool = asrSchool,
        )
        val targetEntry = if (prayer != null) {
            schedule.entries.firstOrNull { it.prayer == prayer } ?: schedule.nextPrayer
        } else {
            val nextFard = schedule.entries.firstOrNull { it.prayer == schedule.nextPrayer.prayer && it.prayer.isFard }
            nextFard ?: schedule.entries.first { it.prayer == PrayerName.FAJR }
        }
        val targetPrayer = targetEntry.prayer
        val soundUri = AdhanReciters.resolvePlaybackUri(app, prefsNow.prayerReciterId, prefsNow.prayerCustomAudioPath)
        val reciterName = AdhanReciters.displayNameFor(prefsNow.prayerReciterId, prefsNow.prayerCustomAudioTitle)
        val timeText = FormatUtils.formatAlarmTime(targetEntry.hour, targetEntry.minute)

        val intent = Intent(app, AlarmRingingService::class.java).apply {
            action = AlarmRingingService.ACTION_START_RINGING
            putExtra(AlarmScheduler.EXTRA_IS_PRAYER_ADHAN, true)
            putExtra(AlarmScheduler.EXTRA_PRAYER_KEY, targetPrayer.key)
            putExtra(AlarmScheduler.EXTRA_PRAYER_TIME_TEXT, timeText)
            putExtra(AlarmScheduler.EXTRA_PRAYER_LOCATION, schedule.locationLabel)
            putExtra(AlarmScheduler.EXTRA_PRAYER_HIJRI, schedule.hijri.formattedEnglish)
            putExtra(AlarmScheduler.EXTRA_RECITER_NAME, reciterName)
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, -3900L)
            putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, "${targetPrayer.englishName} Adhan")
            putExtra(AlarmScheduler.EXTRA_RINGTONE_URI, soundUri)
            putExtra(AlarmScheduler.EXTRA_FADE_IN_SEC, 4)
            putExtra(AlarmScheduler.EXTRA_SNOOZE_MIN, 5)
            putExtra(AlarmScheduler.EXTRA_VIBRATE, prefsNow.prayerVibrate)
        }
        androidx.core.content.ContextCompat.startForegroundService(app, intent)
    }

    // --- Bug Reports ("Found a Bug?") ---
    fun submitBugReport(
        title: String,
        category: String,
        importance: String,
        description: String,
        recommendedSolution: String?,
        screenshotBase64: String?,
        onDone: (Boolean, String) -> Unit,
    ) {
        val user = runCatching { Firebase.auth.currentUser }.getOrNull()
        if (user == null) {
            onDone(false, "Please sign in with Google to submit a bug report.")
            return
        }
        viewModelScope.launch {
            val name = user.displayName?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore("@")
                ?: "Smilesleep Listener"
            val res = repo.submitBugReport(
                title = title,
                category = category,
                importance = importance,
                description = description,
                recommendedSolution = recommendedSolution,
                screenshotBase64 = screenshotBase64,
                submittedByName = name,
            )
            res.onSuccess {
                showMessage("Bug report sent! Thank you for helping improve Smilesleep.")
                onDone(true, "Report sent to Admin! You will be notified when it's approved.")
            }.onFailure { err ->
                onDone(false, err.message ?: "Could not submit bug report.")
            }
        }
    }

    fun adminReviewBugReport(report: BugReport, newStatus: String, adminNote: String? = null) {
        viewModelScope.launch {
            val msg = adminNote?.trim()?.takeIf { it.isNotBlank() } ?: when (newStatus) {
                "approved" -> "Thank you! We reviewed \"${report.title}\" and approved it for action."
                "fixed" -> "Good news! The issue \"${report.title}\" has been resolved."
                else -> "Thanks for your report. We've logged your feedback."
            }
            val res = repo.reviewBugReport(report.id, newStatus, msg)
            res.onSuccess {
                showMessage(
                    if (newStatus == "approved" || newStatus == "fixed") {
                        "Updated \"${report.title}\" & notified ${report.submittedByName}"
                    } else {
                        "Closed \"${report.title}\""
                    },
                )
            }.onFailure { err ->
                showMessage(err.message ?: "Could not update bug report.")
            }
        }
    }

    fun adminDeleteBugReport(report: BugReport) {
        viewModelScope.launch {
            val res = repo.deleteBugReport(report.id)
            res.onSuccess { showMessage("Deleted bug report \"${report.title}\"") }
                .onFailure { err -> showMessage(err.message ?: "Could not delete report.") }
        }
    }

    fun submitUtilityRecommendation(
        title: String,
        description: String,
        imageUrl: String?,
        imageBase64: String?,
        onDone: (Boolean, String) -> Unit,
    ) {
        val user = runCatching { Firebase.auth.currentUser }.getOrNull()
        if (user == null) {
            onDone(false, "Please sign in with Google to recommend a utility.")
            return
        }
        val profile = _arenaProfile.value
        val displayName = profile?.displayName?.takeIf { it.isNotBlank() }
            ?: user.displayName?.takeIf { it.isNotBlank() }
            ?: "Smilesleep User"
        viewModelScope.launch {
            val res = smartControlsRepo.submitRecommendation(
                uid = user.uid,
                displayName = displayName,
                email = user.email,
                handle = profile?.handle,
                avatarBase64 = profile?.avatarBase64,
                title = title,
                description = description,
                imageUrl = imageUrl,
                imageBase64 = imageBase64,
            )
            res.onSuccess {
                showMessage("Utility recommendation sent to Admin!")
                onDone(true, "Sent! You'll be notified when it's reviewed or added.")
            }.onFailure { err ->
                onDone(false, err.message ?: "Could not send recommendation.")
            }
        }
    }

    fun adminReviewUtilityRecommendation(
        rec: com.example.smartcontrols.UtilityRecommendation,
        newStatus: String,
        adminNote: String?,
    ) {
        viewModelScope.launch {
            val res = smartControlsRepo.reviewRecommendation(rec.id, newStatus, adminNote)
            res.onSuccess {
                val label = if (newStatus == "done") "Marked done & notified ${rec.submittedByName}" else "Updated \"${rec.title}\""
                showMessage(label)
            }.onFailure { err ->
                showMessage(err.message ?: "Could not update utility recommendation.")
            }
        }
    }

    fun adminDeleteUtilityRecommendation(rec: com.example.smartcontrols.UtilityRecommendation) {
        viewModelScope.launch {
            val res = smartControlsRepo.deleteRecommendation(rec.id)
            res.onSuccess { showMessage("Deleted \"${rec.title}\"") }
                .onFailure { err -> showMessage(err.message ?: "Could not delete recommendation.") }
        }
    }

    // --- Subscription, Monthly AI Credits & Rewarded Ad Unlock ---
    fun triggerSubscriptionPrompt(reason: String? = null) {
        _openSubscriptionFocusCards.value = false
        _subscriptionPromptReason.value = reason
        _showSubscriptionSheet.value = true
    }

    fun dismissSubscriptionSheet() {
        _showSubscriptionSheet.value = false
        _openSubscriptionFocusCards.value = false
        _subscriptionPromptReason.value = null
    }

    fun dismissCelebration() {
        _celebrationEvent.value = null
    }

    // --- Pro Gift Flow ---
    fun openGiftFlow(recipient: ArenaUserProfile? = null) {
        if (Firebase.auth.currentUser == null) {
            showMessage("Please sign in with Google to send a Pro gift.")
            return
        }
        _activeGiftFlowRecipient.value = recipient
        _showGiftFlow.value = true
    }

    fun dismissGiftFlow() {
        _showGiftFlow.value = false
        _activeGiftFlowRecipient.value = null
    }

    fun sendProGift(
        recipient: ArenaUserProfile,
        planType: String,
        message: String,
        onDone: (Boolean, String) -> Unit,
    ) {
        val user = Firebase.auth.currentUser
        if (user == null) {
            onDone(false, "Please sign in with Google first.")
            return
        }
        val myProf = _arenaProfile.value
        val senderName = myProf?.displayName?.ifBlank { user.displayName.orEmpty() }
            ?.ifBlank { "Smilesleep Friend" } ?: (user.displayName ?: "Smilesleep Friend")
        val senderHandle = myProf?.handle.orEmpty()
        val senderAvatar = myProf?.avatarBase64
        _giftSending.value = true
        viewModelScope.launch {
            val result = giftRepo.sendProGift(
                senderName = senderName,
                senderHandle = senderHandle,
                senderAvatarBase64 = senderAvatar,
                recipientUid = recipient.userId,
                recipientName = recipient.displayName.ifBlank { "Friend" },
                recipientHandle = recipient.handle,
                planType = planType,
                message = message,
            )
            _giftSending.value = false
            result.onSuccess {
                onDone(true, "Gift sent!")
            }.onFailure { err ->
                onDone(false, err.message ?: "Could not send gift. Please try again.")
            }
        }
    }

    fun openGiftRevealForLatestOrByNotification(notif: AppNotificationEntity? = null) {
        val gifts = _receivedProGifts.value
        val targetGift = if (notif != null) {
            val senderHint = notif.title.removePrefix("A gift from ").trim()
            gifts.firstOrNull { !it.isRedeemed && it.senderName.equals(senderHint, ignoreCase = true) }
                ?: gifts.firstOrNull { it.senderName.equals(senderHint, ignoreCase = true) }
                ?: gifts.firstOrNull { !it.isRedeemed }
                ?: gifts.firstOrNull()
        } else {
            gifts.firstOrNull { !it.isRedeemed } ?: gifts.firstOrNull()
        }
        if (targetGift == null) {
            _openSubscriptionFocusCards.value = true
            _subscriptionPromptReason.value = null
            _showSubscriptionSheet.value = true
            return
        }
        _activeRevealGift.value = targetGift
        if (targetGift.status == "sent") {
            viewModelScope.launch {
                giftRepo.markGiftOpened(targetGift.id)
            }
        }
    }

    fun dismissGiftReveal() {
        _activeRevealGift.value = null
    }

    fun openCardsFromGiftReveal() {
        _activeRevealGift.value = null
        _openSubscriptionFocusCards.value = true
        _subscriptionPromptReason.value = null
        _showSubscriptionSheet.value = true
    }

    fun redeemProGift(
        gift: ProGift,
        onDone: (Boolean, String) -> Unit,
    ) {
        val user = Firebase.auth.currentUser
        if (user == null) {
            onDone(false, "Please sign in with Google to redeem this gift card.")
            return
        }
        viewModelScope.launch {
            val res = giftRepo.markGiftRedeemed(gift.id)
            res.onFailure { err ->
                onDone(false, err.message ?: "Could not redeem gift card.")
                return@launch
            }
            val now = System.currentTimeMillis()
            val cur = normalizeAndPersistEntitlement(repo.preferencesFlow.first().toEntitlement(), syncCloud = false)
            val isLifetime = gift.planType == "lifetime"
            val upgraded = cur.copy(
                planType = if (isLifetime) "lifetime" else "monthly",
                aiCredits = maxOf(cur.aiCredits, PRO_MONTHLY_AI_CREDITS),
                proExpiresAtMs = if (isLifetime) 0L else maxOf(cur.proExpiresAtMs, now) + MONTH_MILLIS,
                creditsResetAtMs = now + MONTH_MILLIS,
                paymentMethod = "Gift Card from ${gift.senderName}",
            )
            repo.saveLocalEntitlement(upgraded)
            repo.syncEntitlementToCloud(upgraded)
            _showSubscriptionSheet.value = false
            _openSubscriptionFocusCards.value = false
            _subscriptionPromptReason.value = null
            _paymentSuccessState.value = "Payment successful" to "Your ${gift.planLabel} from ${gift.senderName} is now active!"
            onDone(true, "Pro activated!")
        }
    }

    fun openPaymentMethods() {
        _showPaymentMethods.value = true
    }

    fun dismissPaymentMethods() {
        _showPaymentMethods.value = false
    }

    fun createWalletCard(
        holderName: String,
        lockType: String,
        secret: String,
        faceEnabled: Boolean,
        fingerprintEnabled: Boolean,
        onDone: (Result<WalletCard>) -> Unit,
    ) {
        _walletBusy.value = true
        viewModelScope.launch {
            val res = walletRepo.createWalletCard(
                holderName = holderName,
                lockType = lockType,
                secret = secret,
                faceEnabled = faceEnabled,
                fingerprintEnabled = fingerprintEnabled,
            )
            res.onSuccess { _walletCard.value = it }
            _walletBusy.value = false
            onDone(res)
        }
    }

    fun performWalletTopUp(
        sperxAmount: Long,
        paymentMethodLabel: String,
        totalPaidLabel: String,
        currencyCode: String,
        onDone: (Result<WalletTransaction>) -> Unit,
    ) {
        _walletBusy.value = true
        viewModelScope.launch {
            val res = walletRepo.performTopUp(
                sperxAmount = sperxAmount,
                paymentMethodLabel = paymentMethodLabel,
                totalPaidLabel = totalPaidLabel,
                currencyCode = currencyCode,
            )
            _walletBusy.value = false
            onDone(res)
        }
    }

    fun deleteSavedPaymentCard(cardId: String) {
        viewModelScope.launch {
            walletRepo.deleteSavedCard(cardId)
        }
    }

    fun payAndSendProGift(
        recipient: ArenaUserProfile,
        planType: String,
        giftCategory: String = "pro",
        giftAmount: Long = 0L,
        message: String,
        paymentSelection: GiftPaymentSelection,
        sperxCost: Long,
        paidLabel: String,
        currencyCode: String,
        onDone: (Boolean, String) -> Unit,
    ) {
        val user = Firebase.auth.currentUser
        if (user == null) {
            onDone(false, "Please sign in with Google first.")
            return
        }
        val liveDirRecipient = _arenaDirectory.value.firstOrNull { it.userId == recipient.userId }
        val alreadyProSent = _sentProGifts.value.any {
            it.recipientUid == recipient.userId && it.giftCategory == "pro"
        }
        if (giftCategory == "pro" && (recipient.isPro || liveDirRecipient?.isPro == true || alreadyProSent)) {
            onDone(false, "${recipient.displayName} is already on a Pro plan.")
            return
        }
        val myProf = _arenaProfile.value
        val senderName = myProf?.displayName?.ifBlank { user.displayName.orEmpty() }
            ?.ifBlank { "Smilesleep Friend" } ?: (user.displayName ?: "Smilesleep Friend")
        val senderHandle = myProf?.handle.orEmpty()
        val senderAvatar = myProf?.avatarBase64
        _giftSending.value = true
        viewModelScope.launch {
            try {
                runCatching { user.getIdToken(false).await() }
                val safeGiftAmt = giftAmount.coerceIn(0L, 100_000L)
                // 1) Process payment according to selection
                when (paymentSelection) {
                    is GiftPaymentSelection.SmilesleepCard -> {
                        val giftLabel = when (giftCategory) {
                            "ai_credits" -> "$safeGiftAmt AI Credits Gift"
                            "sperx" -> "$safeGiftAmt Sperx Gift"
                            else -> if (planType == "lifetime") "Lifetime Pro Gift" else "Monthly Pro Gift"
                        }
                        val spendRes = kotlinx.coroutines.withTimeoutOrNull(45_000L) {
                            walletRepo.spendForGift(
                                sperxCost = sperxCost,
                                giftTitle = giftLabel,
                                recipientName = recipient.displayName.ifBlank { "Friend" },
                                relatedGiftId = null,
                                currencyCode = currencyCode,
                                paidLabel = paidLabel,
                            )
                        }
                        if (spendRes == null) {
                            onDone(false, "Payment verification timed out. Check your internet connection and try again.")
                            return@launch
                        }
                        spendRes.onFailure { err ->
                            onDone(false, err.message ?: "Insufficient Sperx balance.")
                            return@launch
                        }
                    }
                    is GiftPaymentSelection.NewExternalCard -> {
                        if (paymentSelection.saveForLater) {
                            kotlinx.coroutines.withTimeoutOrNull(12_000L) {
                                walletRepo.saveExternalCard(
                                    holderName = paymentSelection.holderName,
                                    cardNumberDigits = paymentSelection.numberDigits,
                                    expiry = paymentSelection.expiry,
                                    brand = paymentSelection.brand,
                                )
                            }
                        }
                    }
                    is GiftPaymentSelection.SavedExternalCard,
                    is GiftPaymentSelection.LocalMethod -> Unit
                }

                // 2) Create the ProGift document for the recipient
                val result = kotlinx.coroutines.withTimeoutOrNull(45_000L) {
                    giftRepo.sendProGift(
                        senderName = senderName,
                        senderHandle = senderHandle,
                        senderAvatarBase64 = senderAvatar,
                        recipientUid = recipient.userId,
                        recipientName = recipient.displayName.ifBlank { "Friend" },
                        recipientHandle = recipient.handle,
                        planType = planType,
                        message = message,
                        giftCategory = giftCategory,
                        giftAmount = safeGiftAmt,
                    )
                }
                if (result == null) {
                    onDone(false, "Could not reach server to finish sending gift. Please check your connection and try again.")
                    return@launch
                }
                result.onSuccess {
                    onDone(true, "Gift sent!")
                }.onFailure { err ->
                    onDone(false, err.message ?: "Could not send gift. Please try again.")
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                onDone(false, e.message ?: "Payment failed. Please try again.")
            } finally {
                _giftSending.value = false
            }
        }
    }

    fun purchaseAiCreditsWithWallet(
        credits: Long,
        sperxCost: Long,
        totalPaidLabel: String,
        currencyCode: String,
        onDone: (Boolean, String) -> Unit,
    ) {
        if (Firebase.auth.currentUser == null) {
            onDone(false, "Please sign in with Google first.")
            return
        }
        val safeCredits = credits.coerceIn(1L, 10_000L)
        viewModelScope.launch {
            try {
                val spendRes = kotlinx.coroutines.withTimeoutOrNull(20_000L) {
                    walletRepo.spendForGift(
                        sperxCost = sperxCost,
                        giftTitle = "$safeCredits AI Credits",
                        recipientName = "Your Account",
                        relatedGiftId = null,
                        currencyCode = currencyCode,
                        paidLabel = totalPaidLabel,
                    )
                }
                if (spendRes == null) {
                    onDone(false, "Verification timed out. Check your connection and try again.")
                    return@launch
                }
                spendRes.onFailure { err ->
                    onDone(false, err.message ?: "Could not complete purchase.")
                    return@launch
                }
                val cur = normalizeAndPersistEntitlement(repo.preferencesFlow.first().toEntitlement(), syncCloud = false)
                val updated = cur.copy(aiCredits = cur.aiCredits + safeCredits.toInt())
                repo.saveLocalEntitlement(updated)
                repo.syncEntitlementToCloud(updated)
                onDone(true, "Added +$safeCredits AI Credits to your account!")
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                onDone(false, e.message ?: "Could not complete purchase.")
            }
        }
    }

    fun autoActivateProGift(gift: ProGift) {
        if (gift.isRedeemed) return
        val user = Firebase.auth.currentUser ?: return
        viewModelScope.launch {
            when (gift.giftCategory) {
                "ai_credits" -> {
                    val addCredits = gift.giftAmount.coerceAtLeast(10L).toInt()
                    giftRepo.markGiftRedeemed(gift.id)
                    val cur = normalizeAndPersistEntitlement(repo.preferencesFlow.first().toEntitlement(), syncCloud = false)
                    val updated = cur.copy(aiCredits = cur.aiCredits + addCredits)
                    repo.saveLocalEntitlement(updated)
                    repo.syncEntitlementToCloud(updated)
                }
                "sperx" -> {
                    val addSperx = gift.giftAmount.coerceAtLeast(10L)
                    val topRes = walletRepo.performTopUp(
                        sperxAmount = addSperx,
                        paymentMethodLabel = "Gift from ${gift.senderName}",
                        totalPaidLabel = "$addSperx Sperx Gift",
                        currencyCode = "SPX",
                    )
                    if (topRes.isSuccess) {
                        giftRepo.markGiftRedeemed(gift.id)
                    } else {
                        showMessage("Create your Smilesleep Credit Card in Settings to claim your $addSperx Sperx gift.")
                    }
                }
                else -> {
                    giftRepo.markGiftRedeemed(gift.id)
                    val now = System.currentTimeMillis()
                    val cur = normalizeAndPersistEntitlement(repo.preferencesFlow.first().toEntitlement(), syncCloud = false)
                    val isLifetime = gift.planType == "lifetime"
                    val upgraded = cur.copy(
                        planType = if (isLifetime) "lifetime" else "monthly",
                        aiCredits = maxOf(cur.aiCredits, PRO_MONTHLY_AI_CREDITS),
                        proExpiresAtMs = if (isLifetime) 0L else maxOf(cur.proExpiresAtMs, now) + MONTH_MILLIS,
                        creditsResetAtMs = now + MONTH_MILLIS,
                        paymentMethod = "Gift Card from ${gift.senderName}",
                    )
                    repo.saveLocalEntitlement(upgraded)
                    repo.syncEntitlementToCloud(upgraded)
                }
            }
        }
    }

    fun dismissPaymentSuccess() {
        _paymentSuccessState.value = null
    }

    fun setPreferredCountry(countryCode: String) {
        viewModelScope.launch {
            val cur = repo.preferencesFlow.first().toEntitlement()
            val updated = cur.copy(countryCode = countryCode.trim().uppercase())
            repo.saveLocalEntitlement(updated)
            if (Firebase.auth.currentUser != null) {
                repo.syncEntitlementToCloud(updated)
            }
        }
    }

    fun setProPaletteId(paletteId: String) {
        viewModelScope.launch {
            if (!entitlement.value.isProActive() && paletteId != AppColorPalette.OCEAN_BLUE.id) {
                triggerSubscriptionPrompt("Custom app themes are part of Smilesleep Pro. Watch 5 ads to unlock Pro for 30 days!")
                return@launch
            }
            repo.setProPaletteId(paletteId)
            val title = AppColorPalette.byId(paletteId).title
            showMessage("Theme updated to $title")
        }
    }

    fun recordRewardedAdWatched() {
        viewModelScope.launch {
            val cur = normalizeAndPersistEntitlement(repo.preferencesFlow.first().toEntitlement(), syncCloud = false)
            val nextCount = cur.adsWatched + 1
            val now = System.currentTimeMillis()
            if (nextCount >= ADS_REQUIRED_FOR_PRO_MONTH) {
                val newExpiry = now + MONTH_MILLIS
                val nextReset = now + MONTH_MILLIS
                val upgraded = cur.copy(
                    planType = "ad_monthly",
                    aiCredits = maxOf(cur.aiCredits, PRO_MONTHLY_AI_CREDITS),
                    proExpiresAtMs = newExpiry,
                    creditsResetAtMs = nextReset,
                    adsWatched = 0,
                    paymentMethod = "5 Rewarded Ads (30 Days)",
                )
                repo.saveLocalEntitlement(upgraded)
                if (Firebase.auth.currentUser != null) {
                    repo.syncEntitlementToCloud(upgraded)
                }
                repo.insertNotification(
                    AppNotificationEntity(
                        title = "1 Month Pro Unlocked!",
                        body = "You watched 5 ads and unlocked Smilesleep Pro for 30 days: 100 AI credits, custom themes, Home widgets, and multi-alarm support.",
                        type = "PRO_UNLOCKED",
                        targetScreen = NotificationTarget.SUBSCRIPTION.name,
                    ),
                )
                _showSubscriptionSheet.value = false
                _subscriptionPromptReason.value = null
                _celebrationEvent.value = CelebrationEvent.ProSubscribed(
                    planLabel = "1 Month Pro (30 Days)",
                    aiCredits = upgraded.aiCredits,
                )
                showMessage("Unlocked 1 Month Pro! 100 AI credits, themes, and widgets are ready.")
            } else {
                val updated = cur.copy(adsWatched = nextCount)
                repo.saveLocalEntitlement(updated)
                if (Firebase.auth.currentUser != null) {
                    repo.syncEntitlementToCloud(updated)
                }
                showMessage("Ad $nextCount/$ADS_REQUIRED_FOR_PRO_MONTH watched! ${ADS_REQUIRED_FOR_PRO_MONTH - nextCount} left for 1 Month Pro.")
            }
        }
    }

    fun downgradeToFreePlan() {
        viewModelScope.launch {
            lastManualDowngradeMs = System.currentTimeMillis()
            val cur = repo.preferencesFlow.first().toEntitlement()
            val downgraded = cur.copy(
                planType = "free",
                proExpiresAtMs = 0L,
                aiCredits = cur.aiCredits.coerceAtMost(FREE_AI_CREDITS),
                adsWatched = 0,
                paymentMethod = "",
                creditsResetAtMs = System.currentTimeMillis() + MONTH_MILLIS,
            )
            repo.saveLocalEntitlement(downgraded)
            repo.setProPaletteId(AppColorPalette.OCEAN_BLUE.id)
            if (Firebase.auth.currentUser != null) {
                repo.syncEntitlementToCloud(downgraded)
            }
            showMessage("Downgraded to Free Plan.")
        }
    }

    fun submitCreditTopUpOrder(
        paymentMethod: String,
        amountLabel: String,
        countryCode: String,
        transactionRef: String,
        onDone: (Boolean, String) -> Unit,
    ) {
        val user = runCatching { Firebase.auth.currentUser }.getOrNull()
        if (user == null) {
            onDone(false, "Please sign in with Google to submit a verified credit order.")
            return
        }
        viewModelScope.launch {
            val name = user.displayName?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore("@")
                ?: "Smilesleep Listener"
            val res = repo.submitCreditTopUpOrder(
                submittedByName = name,
                countryCode = countryCode,
                paymentMethod = paymentMethod,
                amountLabel = amountLabel,
                transactionRef = transactionRef,
            )
            res.onSuccess {
                showMessage("Order submitted! +$CREDIT_PACK_AMOUNT AI credits will be added once verified.")
                onDone(true, "Order submitted for verification!")
            }.onFailure { err ->
                onDone(false, err.message ?: "Could not submit order.")
            }
        }
    }

    fun adminApproveCreditOrder(order: CreditTopUpOrder, adminNote: String? = null) {
        viewModelScope.launch {
            val res = repo.adminApproveCreditOrder(order, adminNote)
            res.onSuccess { newBalance ->
                if (order.submittedByUid == Firebase.auth.currentUser?.uid) {
                    val localNow = repo.preferencesFlow.first().toEntitlement()
                    if (newBalance > localNow.aiCredits) {
                        repo.saveLocalEntitlement(localNow.copy(aiCredits = newBalance))
                    }
                }
                showMessage("Approved ${order.submittedByName} (Balance: $newBalance AI credits)")
            }.onFailure { err ->
                showMessage(err.message ?: "Could not approve order.")
            }
        }
    }

    fun adminDeclineCreditOrder(order: CreditTopUpOrder, adminNote: String? = null) {
        viewModelScope.launch {
            val res = repo.adminDeclineCreditOrder(order.id, adminNote)
            res.onSuccess {
                showMessage("Declined order from ${order.submittedByName}")
            }.onFailure { err ->
                showMessage(err.message ?: "Could not decline order.")
            }
        }
    }

    fun adminDeleteCreditOrder(order: CreditTopUpOrder) {
        viewModelScope.launch {
            val res = repo.deleteCreditOrder(order.id)
            res.onSuccess { showMessage("Deleted credit order") }
                .onFailure { err -> showMessage(err.message ?: "Could not delete order.") }
        }
    }

    private fun mergeLocalAndCloudEntitlement(local: UserEntitlement, cloud: UserEntitlement): UserEntitlement {
        val now = System.currentTimeMillis()
        val chosen = when {
            cloud.isLifetime() -> cloud
            local.isLifetime() -> local
            cloud.isProActive(now) && !local.isProActive(now) -> cloud
            local.isProActive(now) && !cloud.isProActive(now) -> local
            cloud.proExpiresAtMs > local.proExpiresAtMs -> cloud
            local.proExpiresAtMs > cloud.proExpiresAtMs -> local
            cloud.adsWatched > local.adsWatched -> cloud
            else -> cloud.copy(
                countryCode = cloud.countryCode.ifBlank { local.countryCode },
            )
        }
        val debitInFlight = (System.currentTimeMillis() - lastLocalCreditConsumeMs) in 0..4_000L &&
            cloud.aiCredits == local.aiCredits + 1
        val mergedCredits = if (debitInFlight) {
            local.aiCredits
        } else {
            maxOf(cloud.aiCredits, chosen.aiCredits)
        }
        return chosen.copy(
            countryCode = chosen.countryCode.ifBlank { local.countryCode },
            aiCredits = mergedCredits,
        )
    }

    private suspend fun normalizeAndPersistEntitlement(
        ent: UserEntitlement,
        syncCloud: Boolean,
        forceSaveLocal: Boolean = false,
    ): UserEntitlement {
        val now = System.currentTimeMillis()
        var current = ent
        if (current.countryCode.isBlank()) {
            current = current.copy(countryCode = SubscriptionPricingHelper.detectCountryCode(app))
        }
        // Expire non-lifetime Pro plans cleanly when 30 days finish
        if ((current.planType == "monthly" || current.planType == "ad_monthly") &&
            current.proExpiresAtMs > 0L && current.proExpiresAtMs <= now
        ) {
            current = current.copy(
                planType = "free",
                proExpiresAtMs = 0L,
                aiCredits = current.aiCredits.coerceAtMost(FREE_AI_CREDITS),
                creditsResetAtMs = now + MONTH_MILLIS,
            )
        }
        // Renew 100 monthly AI credits automatically every 30 days for active Pro plans
        if (current.isProActive(now)) {
            if (current.creditsResetAtMs <= 0L) {
                current = current.copy(creditsResetAtMs = now + MONTH_MILLIS)
            } else if (now >= current.creditsResetAtMs) {
                current = current.copy(
                    aiCredits = maxOf(current.aiCredits, PRO_MONTHLY_AI_CREDITS),
                    creditsResetAtMs = now + MONTH_MILLIS,
                )
            }
        } else if (current.creditsResetAtMs <= 0L) {
            current = current.copy(creditsResetAtMs = now + MONTH_MILLIS)
        }
        if (current != ent || forceSaveLocal) {
            repo.saveLocalEntitlement(current)
            if (syncCloud && Firebase.auth.currentUser != null) {
                repo.syncEntitlementToCloud(current)
            }
        } else if (syncCloud && Firebase.auth.currentUser != null) {
            repo.syncEntitlementToCloud(current)
        }
        return current
    }

    // --- Chat Arena Actions, Offline Queue, Delivery/Read Receipts & Admin Events ---

    private fun registerArenaNetworkMonitor() {
        if (networkCallbackRegistered) return
        val cm = connectivityManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                cm.registerDefaultNetworkCallback(arenaNetworkCallback)
            } else {
                val req = NetworkRequest.Builder()
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .build()
                cm.registerNetworkCallback(req, arenaNetworkCallback)
            }
            networkCallbackRegistered = true
        }
        _isDeviceOnline.value = checkCurrentOnlineState()
    }

    private suspend fun maybeNotifyIncomingArenaRoom(myUid: String, room: ArenaChatRoom) {
        if (room.lastMessageId.isBlank() || room.lastMessageText.isBlank()) return
        if (room.lastMessageSenderUid == myUid || room.lastMessageSenderUid.isBlank()) return
        if (room.lastMessageSenderUid in _arenaBlockedUsers.value.keys) return
        if (_activeArenaChatId.value == room.id) return
        // Ignore stale pre-install messages older than 24h on initial load
        if (System.currentTimeMillis() - room.lastMessageAtMs > 86_400_000L) return

        val msgKey = "amsg_${room.lastMessageId}"
        if (!shouldNotifyItem(msgKey, room.lastMessageAtMs)) {
            markNotifItemSeen(myUid, msgKey)
            return
        }
        markNotifItemSeen(myUid, msgKey)
        val notified = repo.preferencesFlow.first().notifiedArenaMsgIds
        if (room.lastMessageId in notified) return
        repo.markArenaMsgNotified(room.lastMessageId)

        // Mark latest message delivered (double grey ticks ✓✓)
        repo.cloudArena.markMessagesDelivered(room.id, listOf(room.lastMessageId), myUid)

        val contact = _arenaContacts.value.firstOrNull { it.contactUid == room.lastMessageSenderUid }
        val peerProfile = if (contact == null) {
            repo.getArenaProfile(room.lastMessageSenderUid).getOrNull()
        } else null
        val senderLabel = contact?.preferredName
            ?: peerProfile?.displayName
            ?: room.lastMessageSenderName.ifBlank { "Smilesleep Friend" }
        val avatar = contact?.avatarBase64 ?: peerProfile?.avatarBase64
        val myProfileNow = _arenaProfile.value
        val myName = myProfileNow?.displayName ?: Firebase.auth.currentUser?.displayName ?: "You"
        val myHandleLower = myProfileNow?.handle?.lowercase().orEmpty()
        val msgLower = room.lastMessageText.lowercase()
        val isMentioned = room.isGlobal && (
            Regex("@all\\b").containsMatchIn(msgLower) ||
                (myHandleLower.isNotBlank() && msgLower.contains("@$myHandleLower")) ||
                (myName.isNotBlank() && msgLower.contains("@${myName.lowercase().substringBefore(' ')}"))
            )
        val notifRoomTitle = when {
            isMentioned -> "Mentioned in ${room.title.ifBlank { "Sleep Arena Lounge" }}"
            room.isGlobal -> room.title.ifBlank { "Sleep Arena Lounge" }
            else -> senderLabel
        }

        ArenaNotificationHelper.showIncomingMessageNotification(
            context = app,
            chatId = room.id,
            roomTitle = notifRoomTitle,
            senderName = senderLabel,
            senderAvatarBase64 = avatar,
            messageText = room.lastMessageText,
            messageId = room.lastMessageId,
            timestampMs = room.lastMessageAtMs,
            myDisplayName = myName,
        )
    }

    private fun loungeTitleForCountry(countryCode: String): String {
        val cc = normalizeLoungeCountryCode(countryCode).uppercase()
        val name = com.example.util.CountryCatalog.nameForCode(cc, app)
        return if (name.isNotBlank() && !name.equals(cc, ignoreCase = true)) {
            "$name Lounge"
        } else {
            "$cc Lounge"
        }
    }

    private fun startObservingRegionalLounge(countryCode: String, userId: String) {
        val cc = normalizeLoungeCountryCode(countryCode).uppercase()
        val chatId = arenaLoungeChatIdFor(cc)
        val title = loungeTitleForCountry(cc)
        arenaGlobalRoomListenerJob?.cancel()
        arenaGlobalRoomListenerJob = viewModelScope.launch {
            repo.observeGlobalArenaRoom(chatId, title).collect { res ->
                res.onSuccess { room ->
                    _arenaGlobalRoom.value = room
                    if (room != null) {
                        syncUnreadListenersForRooms(
                            userId,
                            _arenaDmRooms.value.map { it.id } + room.id,
                        )
                        maybeNotifyIncomingArenaRoom(userId, room)
                    }
                }
            }
        }
    }

    private fun syncUnreadListenersForRooms(myUid: String, candidateRoomIds: List<String>) {
        val loungeId = _arenaGlobalRoom.value?.id
        val bounded = (candidateRoomIds + listOfNotNull(loungeId))
            .filter { it.isNotBlank() }
            .distinct()
            .take(12)
        val keepSet = bounded.toSet()
        roomUnreadListenerJobs.keys.filter { it !in keepSet }.forEach { staleId ->
            roomUnreadListenerJobs.remove(staleId)?.cancel()
        }
        bounded.forEach { roomId ->
            if (!roomUnreadListenerJobs.containsKey(roomId)) {
                roomUnreadListenerJobs[roomId] = viewModelScope.launch {
                    repo.observeArenaMessages(roomId, myUid).collect { res ->
                        res.onSuccess { msgs ->
                            _roomMessagesByChatId.value = _roomMessagesByChatId.value + (roomId to msgs)
                            _loadedChatIds.value = _loadedChatIds.value + roomId
                            if (!isRegionalLoungeChatId(roomId) && !isEventChatId(roomId) && !FirestoreQuotaGuard.isBackedOff()) {
                                val undeliveredIds = msgs
                                    .filter { it.senderUid != myUid && myUid !in it.deliveredToUids && it.id !in deliveredAttemptedIds }
                                    .map { it.id }
                                if (undeliveredIds.isNotEmpty()) {
                                    deliveredAttemptedIds.addAll(undeliveredIds)
                                    repo.cloudArena.markMessagesDelivered(roomId, undeliveredIds, myUid)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    suspend fun signOutArenaCleanup() {
        withContext(NonCancellable) {
            presenceHeartbeatJob?.cancel()
            presenceHeartbeatJob = null
            val openChatId = _activeArenaChatId.value
            if (!openChatId.isNullOrBlank() && !isRegionalLoungeChatId(openChatId)) {
                kotlinx.coroutines.withTimeoutOrNull(1_200L) {
                    runCatching { repo.setArenaTypingState(openChatId, false) }
                }
            }
            if (activeCloudUid != null || Firebase.auth.currentUser != null) {
                kotlinx.coroutines.withTimeoutOrNull(1_200L) {
                    runCatching { repo.setArenaOfflinePresence() }
                }
            }
        }
        detachCloudListeners()
    }

    fun switchLoungeCountry(countryCode: String) {
        val cc = normalizeLoungeCountryCode(countryCode).uppercase()
        _activeLoungeCountryCode.value = cc
        viewModelScope.launch {
            repo.setSelectedLoungeCountryCode(cc)
        }
        val uid = activeCloudUid ?: Firebase.auth.currentUser?.uid
        if (uid != null) {
            startObservingRegionalLounge(cc, uid)
            if (_activeArenaChatId.value?.let { isRegionalLoungeChatId(it) } == true) {
                openArenaChat(arenaLoungeChatIdFor(cc), loungeTitleForCountry(cc), emptyList())
            }
        }
        showMessage("Switched to ${loungeTitleForCountry(cc)}")
    }

    fun saveMyArenaProfile(
        handle: String,
        displayName: String,
        phoneNumber: String,
        birthDate: String,
        bio: String,
        avatarBase64: String?,
        proRingStyle: String,
        proAnimStyle: String,
        nameplateId: String? = null,
        nameplateUrl: String? = null,
        profileDesignId: String? = null,
        profileDesignUrl: String? = null,
        avatarDecorationId: String? = null,
        avatarDecorationUrl: String? = null,
        profileEffectId: String? = null,
        profileEffectUrl: String? = null,
        onDone: (Boolean, String) -> Unit,
    ) {
        viewModelScope.launch {
            _arenaBusy.value = true
            _arenaError.value = null
            val isPro = entitlement.value.isProActive()
            val countryCc = _activeLoungeCountryCode.value.ifBlank { _detectedCountryCode.value }
            val res = repo.saveMyArenaProfile(
                handle = handle,
                displayName = displayName,
                phoneNumber = phoneNumber,
                birthDate = birthDate,
                bio = bio,
                avatarBase64 = avatarBase64,
                countryCode = countryCc,
                isPro = isPro,
                proRingStyle = proRingStyle,
                proAnimStyle = if (isPro) proAnimStyle else ArenaProAnimStyle.NONE.id,
                bubbleTintId = "sky",
                nameplateId = nameplateId,
                nameplateUrl = nameplateUrl,
                profileDesignId = profileDesignId,
                profileDesignUrl = profileDesignUrl,
                avatarDecorationId = avatarDecorationId,
                avatarDecorationUrl = avatarDecorationUrl,
                profileEffectId = profileEffectId,
                profileEffectUrl = profileEffectUrl,
            )
            _arenaBusy.value = false
            res.onSuccess {
                showMessage("Chat Arena profile saved!")
                onDone(true, "Saved")
            }.onFailure { err ->
                val msg = err.message ?: "Could not save profile."
                _arenaError.value = msg
                onDone(false, msg)
            }
        }
    }

    fun saveMyArenaCosmetics(
        equipped: com.example.ui.components.ArenaEquippedCosmetics,
        onDone: (Boolean, String) -> Unit,
    ) {
        viewModelScope.launch {
            _arenaBusy.value = true
            _arenaError.value = null
            val res = repo.updateMyArenaCosmetics(
                nameplateId = equipped.nameplateId,
                nameplateUrl = equipped.nameplateUrl,
                profileDesignId = equipped.profileDesignId,
                profileDesignUrl = equipped.profileDesignUrl,
                avatarDecorationId = equipped.avatarDecorationId,
                avatarDecorationUrl = equipped.avatarDecorationUrl,
                profileEffectId = equipped.profileEffectId,
                profileEffectUrl = equipped.profileEffectUrl,
            )
            _arenaBusy.value = false
            res.onSuccess {
                showMessage("Profile style updated!")
                onDone(true, "Saved")
            }.onFailure { err ->
                val msg = err.message ?: "Could not save your profile style."
                _arenaError.value = msg
                onDone(false, msg)
            }
        }
    }

    fun findArenaMember(query: String, onResult: (Result<ArenaUserProfile?>) -> Unit) {
        viewModelScope.launch {
            _arenaBusy.value = true
            val res = repo.findArenaMemberByPhoneOrHandle(query)
            _arenaBusy.value = false
            onResult(res)
        }
    }

    fun ensurePeerProfilesLoaded(uids: List<String>) {
        val needed = uids.map { it.trim() }
            .filter { it.isNotEmpty() && it !in peerProfilesInFlight && it !in peerProfilesAttempted }
            .distinct()
        if (needed.isEmpty()) return
        needed.forEach { uid ->
            peerProfilesInFlight += uid
            viewModelScope.launch {
                val res = repo.getArenaProfile(uid)
                peerProfilesInFlight -= uid
                peerProfilesAttempted += uid
                res.getOrNull()?.let { profile ->
                    _peerProfilesCache.value = _peerProfilesCache.value + (uid to profile)
                }
            }
        }
    }

    fun loadPeerArenaProfile(userId: String, onResult: (ArenaUserProfile?) -> Unit) {
        if (userId.isBlank()) {
            onResult(null)
            return
        }
        refreshFollowCounts(userId)
        viewModelScope.launch {
            val res = repo.getArenaProfile(userId)
            val loaded = res.getOrNull()
            if (loaded != null) {
                _peerProfilesCache.value = _peerProfilesCache.value + (userId to loaded)
            }
            onResult(loaded)
        }
    }

    fun saveMyArenaStatus(
        emoji: String,
        text: String,
        expiresAtMs: Long,
        visibility: String,
    ) {
        viewModelScope.launch {
            val res = repo.updateMyArenaStatus(emoji, text, expiresAtMs, visibility)
            res.onSuccess {
                _arenaProfile.value = _arenaProfile.value?.copy(
                    statusEmoji = if (text.isBlank()) "" else emoji,
                    statusText = text.trim(),
                    statusExpiresAtMs = if (text.isBlank()) 0L else expiresAtMs,
                    statusVisibility = visibility,
                )
                showMessage(if (text.isBlank()) "Status cleared" else "About status updated!")
            }.onFailure { err ->
                showMessage(err.message ?: "Could not update status.")
            }
        }
    }

    fun adminAiDraftStory(topic: String, onDone: (Result<AiStoryDraft>) -> Unit) {
        viewModelScope.launch {
            onDone(groqAgent.generateStoryDraft(topic))
        }
    }

    fun adminAiDraftEvent(topic: String, onDone: (Result<AiEventDraft>) -> Unit) {
        viewModelScope.launch {
            onDone(groqAgent.generateEventDraft(topic))
        }
    }

    fun saveArenaContactNickname(profile: ArenaUserProfile, nickname: String, onDone: (Boolean, String) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            val res = repo.saveArenaContactWithNickname(profile, nickname)
            res.onSuccess {
                val label = nickname.trim().ifBlank { profile.displayName }
                showMessage("Saved $label to your contacts")
                onDone(true, "Saved")
            }.onFailure { err ->
                val msg = err.message ?: "Could not save contact."
                showMessage(msg)
                onDone(false, msg)
            }
        }
    }

    fun deleteArenaContact(contactUid: String) {
        viewModelScope.launch {
            repo.deleteArenaContact(contactUid)
                .onSuccess { showMessage("Removed from contacts") }
                .onFailure { err -> showMessage(err.message ?: "Failed to remove contact") }
        }
    }

    fun setAlarmVolumePercent(percent: Int) {
        viewModelScope.launch {
            repo.preferencesStore.setAlarmVolumePercent(percent.coerceIn(15, 100))
        }
    }

    fun openArenaChat(chatId: String, title: String, memberUids: List<String>) {
        val uid = activeCloudUid ?: Firebase.auth.currentUser?.uid ?: return
        _activeArenaChatId.value = chatId
        _activeArenaRoomTitle.value = title
        _activeArenaMemberUids.value = memberUids

        if (RoboModerator.isRoboChatId(chatId)) {
            activePeerProfileJob?.cancel()
            activeEventRoomJob?.cancel()
            activeChatRoomJob?.cancel()
            arenaMessagesListenerJob?.cancel()
            _activeEventRoom.value = null
            _activeArenaRoomTitle.value = RoboModerator.ROBO_NAME
            _activeArenaMemberUids.value = listOf(uid, RoboModerator.ROBO_UID)
            _activeArenaRoom.value = ArenaChatRoom(
                id = RoboModerator.ROBO_CHAT_ID,
                isGlobal = false,
                isEvent = false,
                title = RoboModerator.ROBO_NAME,
                memberUids = listOf(uid, RoboModerator.ROBO_UID),
            )
            _isActiveChatLoading.value = false
            _arenaError.value = null
            viewModelScope.launch {
                val saved = RoboModerator.parsePrivateMessages(repo.preferencesFlow.first().roboPrivateMessagesJson)
                val initial = if (saved.isEmpty()) {
                    val intro = RoboModerator.buildRoboMessage(
                        chatId = RoboModerator.ROBO_CHAT_ID,
                        text = RoboModerator.privateChannelWelcomeMessage(),
                    )
                    val list = listOf(intro)
                    repo.preferencesStore.setRoboPrivateMessagesJson(RoboModerator.encodePrivateMessages(list))
                    list
                } else {
                    saved
                }
                _cloudArenaMessages.value = initial
                _roomMessagesByChatId.value = _roomMessagesByChatId.value + (chatId to initial)
                _loadedChatIds.value = _loadedChatIds.value + chatId
            }
            return
        }

        _activeArenaRoom.value = _arenaDmRooms.value.firstOrNull { it.id == chatId }
            ?: _arenaGlobalRoom.value?.takeIf { it.id == chatId }
        val cachedMessages = _roomMessagesByChatId.value[chatId]
        val isCachedReady = (chatId in _loadedChatIds.value) || cachedMessages != null
        if (isCachedReady) {
            _cloudArenaMessages.value = cachedMessages.orEmpty()
            _isActiveChatLoading.value = false
        } else {
            _cloudArenaMessages.value = emptyList()
            _isActiveChatLoading.value = true
        }
        viewModelScope.launch {
            val latestCachedTs = cachedMessages?.maxOfOrNull { it.createdAt } ?: 0L
            repo.markArenaChatRead(chatId, maxOf(System.currentTimeMillis(), latestCachedTs))
        }
        ArenaNotificationHelper.cancelForChat(app, chatId)
        touchArenaPresence(force = false)
        activePeerProfileJob?.cancel()
        activeEventRoomJob?.cancel()
        activeChatRoomJob?.cancel()
        activeChatRoomJob = viewModelScope.launch {
            repo.observeArenaChatRoom(chatId).collect { res ->
                res.onSuccess { liveRoom ->
                    if (liveRoom != null) {
                        _activeArenaRoom.value = liveRoom
                    }
                }
            }
        }
        if (isEventChatId(chatId)) {
            _activeEventRoom.value = _arenaDmRooms.value.firstOrNull { it.id == chatId }
            activeEventRoomJob = viewModelScope.launch {
                repo.observeEventChatRoom(chatId).collect { res ->
                    res.onSuccess { liveRoom ->
                        if (liveRoom != null) {
                            _activeEventRoom.value = liveRoom
                            _activeArenaRoom.value = liveRoom
                            _activeArenaMemberUids.value = liveRoom.memberUids
                            _activeArenaRoomTitle.value = liveRoom.title
                            ensurePeerProfilesLoaded(liveRoom.memberUids.filter { it != uid })
                        }
                    }
                }
            }
            ensurePeerProfilesLoaded(memberUids.filter { it != uid })
        } else if (!isRegionalLoungeChatId(chatId)) {
            _activeEventRoom.value = null
            val peerUid = memberUids.firstOrNull { it != uid }
            if (peerUid != null) {
                activePeerProfileJob = viewModelScope.launch {
                    repo.observeArenaProfile(peerUid).collect { res ->
                        res.onSuccess { liveProfile ->
                            if (liveProfile != null) {
                                _peerProfilesCache.value = _peerProfilesCache.value + (peerUid to liveProfile)
                            }
                        }
                    }
                }
            }
            ensurePeerProfilesLoaded(memberUids.filter { it != uid })
        } else {
            _activeEventRoom.value = null
        }

        // First-time per-room Robo welcome mentioning @handle (no AI call needed)
        if (isRegionalLoungeChatId(chatId) || isEventChatId(chatId)) {
            viewModelScope.launch {
                val prefs = repo.preferencesFlow.first()
                if (chatId !in prefs.roboWelcomedRooms) {
                    repo.preferencesStore.markRoboWelcomedRoom(chatId)
                    val myHandle = _arenaProfile.value?.handle?.ifBlank { "member" } ?: "member"
                    val welcome = RoboModerator.buildRoboMessage(
                        chatId = chatId,
                        text = RoboModerator.welcomeMessageForRoom(myHandle, title),
                    )
                    if (_activeArenaChatId.value == chatId) {
                        _cloudArenaMessages.value = _cloudArenaMessages.value + welcome
                    }
                }
            }
        }

        arenaMessagesListenerJob?.cancel()
        arenaMessagesListenerJob = viewModelScope.launch {
            repo.observeArenaMessages(chatId, uid).collect { res ->
                res.onSuccess { list ->
                    val existingLocalRobo = _cloudArenaMessages.value.filter {
                        RoboModerator.isRoboUid(it.senderUid) && list.none { real -> real.id == it.id }
                    }.map { roboMsg ->
                        // Always anchor Robo replies strictly AFTER the message they reply to
                        val anchor = roboMsg.replyToId?.let { rid -> list.firstOrNull { it.id == rid } }
                        if (anchor != null && roboMsg.createdAt <= anchor.createdAt) {
                            roboMsg.copy(createdAt = anchor.createdAt + 250L)
                        } else {
                            roboMsg
                        }
                    }
                    val merged = if (existingLocalRobo.isNotEmpty() && (isRegionalLoungeChatId(chatId) || isEventChatId(chatId))) {
                        (list + existingLocalRobo).sortedBy { it.createdAt }
                    } else {
                        list
                    }
                    _cloudArenaMessages.value = merged
                    _roomMessagesByChatId.value = _roomMessagesByChatId.value + (chatId to merged)
                    _loadedChatIds.value = _loadedChatIds.value + chatId
                    _isActiveChatLoading.value = false
                    _arenaError.value = null
                    val maxTs = maxOf(System.currentTimeMillis(), list.maxOfOrNull { it.createdAt } ?: 0L)
                    repo.markArenaChatRead(chatId, maxTs)
                    // Always hydrate every sender's latest profile/avatar/cosmetics in Lounges & Events & DMs
                    ensurePeerProfilesLoaded(list.map { it.senderUid }.distinct().filter { it != uid })
                    // Mark DM peer messages as read (triggers blue ✓✓ for sender without burning lounge quota)
                    if (!isRegionalLoungeChatId(chatId) && !isEventChatId(chatId) && !FirestoreQuotaGuard.isBackedOff()) {
                        val unreadIds = list
                            .filter { it.senderUid != uid && uid !in it.readByUids && it.id !in readAttemptedIds }
                            .map { it.id }
                        if (unreadIds.isNotEmpty() && _activeArenaChatId.value == chatId) {
                            readAttemptedIds.addAll(unreadIds)
                            repo.cloudArena.markMessagesRead(chatId, unreadIds, uid)
                        }
                    }
                }.onFailure { err ->
                    _isActiveChatLoading.value = false
                    _arenaError.value = err.message
                }
            }
        }
    }

    fun openDmWithProfile(profile: ArenaUserProfile) {
        val myUid = activeCloudUid ?: Firebase.auth.currentUser?.uid ?: return
        if (profile.userId == myUid) {
            showMessage("Open Saved Notes or add another friend to DM!")
            return
        }
        val contactNick = _arenaContacts.value.firstOrNull { it.contactUid == profile.userId }?.preferredName
        val dmId = dmChatIdFor(myUid, profile.userId)
        openArenaChat(
            chatId = dmId,
            title = contactNick ?: profile.displayName,
            memberUids = listOf(myUid, profile.userId).sorted(),
        )
    }

    fun openArenaChatFromNotification(chatId: String) {
        val myUid = activeCloudUid ?: Firebase.auth.currentUser?.uid
        if (isRegionalLoungeChatId(chatId)) {
            val cc = if (chatId.startsWith("lounge_")) chatId.removePrefix("lounge_").uppercase() else _activeLoungeCountryCode.value
            openArenaChat(chatId, loungeTitleForCountry(cc), emptyList())
            return
        }
        val room = _arenaDmRooms.value.firstOrNull { it.id == chatId }
        val members = room?.memberUids ?: if (chatId.startsWith("dm_") && myUid != null) {
            val rest = chatId.removePrefix("dm_")
            val other = rest.replace(myUid, "").trim('_')
            if (other.isNotBlank()) listOf(myUid, other).sorted() else listOf(myUid)
        } else {
            emptyList()
        }
        val peerUid = members.firstOrNull { it != myUid }
        val contactName = peerUid?.let { cid -> _arenaContacts.value.firstOrNull { it.contactUid == cid }?.preferredName }
        val cachedName = peerUid?.let { cid ->
            _peerProfilesCache.value[cid]?.displayName ?: _arenaDirectory.value.firstOrNull { it.userId == cid }?.displayName
        }
        openArenaChat(
            chatId = chatId,
            title = contactName ?: cachedName ?: "Direct Chat",
            memberUids = members,
        )
    }

    fun closeActiveArenaChat() {
        val closingId = _activeArenaChatId.value
        if (activeTypingSent && !closingId.isNullOrBlank() && !isRegionalLoungeChatId(closingId) && !isEventChatId(closingId) && !RoboModerator.isRoboChatId(closingId)) {
            activeTypingSent = false
            viewModelScope.launch { repo.setArenaTypingState(closingId, false) }
        }
        lastTypingPingMs = 0L
        typingWriteJob?.cancel()
        arenaTypingClearJob?.cancel()
        activePeerProfileJob?.cancel()
        activeEventRoomJob?.cancel()
        activeChatRoomJob?.cancel()
        activePeerProfileJob = null
        activeEventRoomJob = null
        activeChatRoomJob = null
        _activeEventRoom.value = null
        _activeArenaRoom.value = null
        _isActiveChatLoading.value = false
        _activeArenaChatId.value = null
        arenaMessagesListenerJob?.cancel()
        arenaMessagesListenerJob = null
        _cloudArenaMessages.value = emptyList()
    }

    fun setAppForegroundState(inForeground: Boolean) {
        isAppInForeground = inForeground
        val uid = activeCloudUid ?: Firebase.auth.currentUser?.uid
        if (inForeground) {
            refreshNetworkConnectivityState()
            evaluateAtmosphereMusic()
            if (uid != null) {
                touchArenaPresence(force = false)
                presenceHeartbeatJob?.cancel()
                presenceHeartbeatJob = viewModelScope.launch {
                    while (isAppInForeground && (activeCloudUid ?: Firebase.auth.currentUser?.uid) != null) {
                        kotlinx.coroutines.delay(120_000L)
                        if (isAppInForeground && checkCurrentOnlineState() && !FirestoreQuotaGuard.isBackedOff()) {
                            lastPresenceTouchMs = System.currentTimeMillis()
                            repo.touchArenaPresence()
                        }
                    }
                }
            }
        } else {
            stopAtmosphereMusic()
            presenceHeartbeatJob?.cancel()
            presenceHeartbeatJob = null
            val wasTyping = activeTypingSent
            activeTypingSent = false
            lastTypingPingMs = 0L
            typingWriteJob?.cancel()
            val openChatId = _activeArenaChatId.value
            viewModelScope.launch(NonCancellable) {
                if (wasTyping && !openChatId.isNullOrBlank() && !isRegionalLoungeChatId(openChatId) && !isEventChatId(openChatId)) {
                    repo.setArenaTypingState(openChatId, false)
                }
                if (uid != null && !FirestoreQuotaGuard.isBackedOff()) {
                    repo.setArenaOfflinePresence()
                }
            }
        }
    }

    fun touchArenaPresence(force: Boolean = false) {
        if (FirestoreQuotaGuard.isBackedOff()) return
        val uid = activeCloudUid ?: Firebase.auth.currentUser?.uid ?: return
        if (_arenaProfile.value == null && !force) return
        val now = System.currentTimeMillis()
        if (!force && now - lastPresenceTouchMs < 115_000L) return
        lastPresenceTouchMs = now
        viewModelScope.launch {
            if (uid.isNotBlank()) {
                repo.touchArenaPresence()
            }
        }
    }

    fun updateArenaTyping(isTyping: Boolean) {
        val chatId = _activeArenaChatId.value ?: return
        if (isRegionalLoungeChatId(chatId) || isEventChatId(chatId) || RoboModerator.isRoboChatId(chatId)) return
        val myUid = activeCloudUid ?: Firebase.auth.currentUser?.uid ?: return
        val members = resolveActiveDmMembers(chatId, myUid)
        val roomTitle = _activeArenaRoomTitle.value.ifBlank { "Direct Chat" }
        if (lastTypingChatId != chatId) {
            lastTypingChatId = chatId
            lastTypingPingMs = 0L
            activeTypingSent = false
        }
        arenaTypingClearJob?.cancel()
        val now = System.currentTimeMillis()
        if (isTyping) {
            if (!FirestoreQuotaGuard.isBackedOff() && (lastTypingPingMs == 0L || now - lastTypingPingMs >= 4_000L)) {
                lastTypingPingMs = now
                activeTypingSent = true
                typingWriteJob?.cancel()
                typingWriteJob = viewModelScope.launch {
                    repo.setArenaTypingState(chatId, true, members, roomTitle)
                }
            }
            arenaTypingClearJob = viewModelScope.launch {
                kotlinx.coroutines.delay(4_500L)
                lastTypingPingMs = 0L
                if (activeTypingSent) {
                    activeTypingSent = false
                    repo.setArenaTypingState(chatId, false, members, roomTitle)
                }
            }
        } else {
            lastTypingPingMs = 0L
            typingWriteJob?.cancel()
            if (activeTypingSent) {
                activeTypingSent = false
                typingWriteJob = viewModelScope.launch {
                    repo.setArenaTypingState(chatId, false, members, roomTitle)
                }
            }
        }
    }

    private fun resolveActiveDmMembers(chatId: String, myUid: String): List<String> {
        if (isRegionalLoungeChatId(chatId) || isEventChatId(chatId)) return emptyList()
        val existing = _activeArenaMemberUids.value.filter { it.isNotBlank() }.distinct()
        if (myUid in existing && existing.size == 2) return existing.sorted()
        if (chatId.startsWith("dm_")) {
            val rest = chatId.removePrefix("dm_")
            val bySplit = rest.split("_").filter { it.isNotBlank() && it != myUid }
            val other = when {
                bySplit.size == 1 -> bySplit.first()
                rest.startsWith("${myUid}_") -> rest.removePrefix("${myUid}_")
                rest.endsWith("_$myUid") -> rest.removeSuffix("_$myUid")
                else -> ""
            }
            if (other.isNotBlank() && other != myUid) return listOf(myUid, other).sorted()
        }
        return existing.take(2)
    }

    fun sendArenaVoiceMessage(
        voiceBase64: String,
        durationSec: Int,
        replyTo: ArenaMessage? = null,
    ) {
        val myProfile = _arenaProfile.value
        val chatId = _activeArenaChatId.value
        val myUid = activeCloudUid ?: Firebase.auth.currentUser?.uid
        if (myProfile == null || chatId.isNullOrBlank() || myUid.isNullOrBlank()) {
            showMessage("Complete your Chat Arena profile first.")
            return
        }
        if (RoboModerator.isRoboChatId(chatId)) {
            showMessage("Robo accepts text messages only.")
            return
        }
        if (isEventChatId(chatId) && _activeEventRoom.value?.eventEnded == true) {
            showMessage("This event has ended.")
            return
        }
        val msgId = "voice_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val members = resolveActiveDmMembers(chatId, myUid)
        if (!isRegionalLoungeChatId(chatId) && !isEventChatId(chatId)) {
            val peerUid = members.firstOrNull { it != myUid }
            if (peerUid != null && peerUid in _arenaBlockedUsers.value.keys) {
                showMessage("You blocked this user. Unblock them to send voice notes.")
                return
            }
        }
        val roomTitle = if (isRegionalLoungeChatId(chatId)) {
            val cc = if (chatId.startsWith("lounge_")) chatId.removePrefix("lounge_").uppercase() else _activeLoungeCountryCode.value
            loungeTitleForCountry(cc)
        } else {
            _activeArenaRoomTitle.value.ifBlank { myProfile.displayName }
        }
        val nowMs = System.currentTimeMillis()
        val safeDuration = durationSec.coerceIn(1, 35)
        val wasTyping = activeTypingSent
        activeTypingSent = false
        val outboxItem = ArenaOutboxEntity(
            id = msgId,
            chatId = chatId,
            memberUidsCsv = members.joinToString(","),
            senderUid = myProfile.userId,
            senderName = myProfile.displayName,
            senderHandle = myProfile.handle,
            senderAvatarBase64 = null,
            senderIsPro = myProfile.isPro || entitlement.value.isProActive(),
            text = "Voice note",
            messageType = "VOICE",
            replyToId = replyTo?.id,
            replyToText = replyTo?.text?.take(120),
            replyToSenderName = replyTo?.senderName,
            voiceBase64 = voiceBase64,
            voiceDurationSec = safeDuration,
            createdAt = nowMs,
        )
        viewModelScope.launch {
            repo.markArenaChatRead(chatId, nowMs)
            runCatching { repo.enqueueArenaOutbox(outboxItem) }
            val sentRes = if (checkCurrentOnlineState()) {
                repo.cloudArena.sendMessage(
                    messageId = msgId,
                    chatId = chatId,
                    memberUids = members,
                    roomTitle = roomTitle,
                    senderProfile = myProfile.copy(isPro = myProfile.isPro || entitlement.value.isProActive()),
                    text = "Voice note",
                    messageType = "VOICE",
                    replyToId = replyTo?.id,
                    replyToText = replyTo?.text?.take(120),
                    replyToSenderName = replyTo?.senderName,
                    voiceBase64 = voiceBase64,
                    voiceDurationSec = safeDuration,
                    clearActiveTyping = wasTyping,
                )
            } else {
                Result.failure(IllegalStateException("Offline"))
            }
            if (sentRes.isSuccess) {
                runCatching { repo.removeArenaOutbox(msgId) }
                maybeSendOfflinePeerAutoReply(chatId, members, roomTitle, myUid)
            } else if (!checkCurrentOnlineState()) {
                showMessage("Voice note saved offline — will send when reconnected")
            }
        }
    }

    fun sendArenaStickerMessage(
        sticker: ArenaStickerItem,
        replyTo: ArenaMessage? = null,
    ) {
        val myProfile = _arenaProfile.value
        val chatId = _activeArenaChatId.value
        val myUid = activeCloudUid ?: Firebase.auth.currentUser?.uid
        if (myProfile == null || chatId.isNullOrBlank() || myUid.isNullOrBlank()) {
            showMessage("Complete your Chat Arena profile first.")
            return
        }
        if (RoboModerator.isRoboChatId(chatId)) {
            showMessage("Robo accepts text messages only.")
            return
        }
        if (isEventChatId(chatId) && _activeEventRoom.value?.eventEnded == true) {
            showMessage("This event has ended.")
            return
        }
        val msgId = "stk_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val members = resolveActiveDmMembers(chatId, myUid)
        if (!isRegionalLoungeChatId(chatId) && !isEventChatId(chatId)) {
            val peerUid = members.firstOrNull { it != myUid }
            if (peerUid != null && peerUid in _arenaBlockedUsers.value.keys) {
                showMessage("You blocked this user. Unblock them to send stickers.")
                return
            }
        }
        val roomTitle = if (isRegionalLoungeChatId(chatId)) {
            val cc = if (chatId.startsWith("lounge_")) chatId.removePrefix("lounge_").uppercase() else _activeLoungeCountryCode.value
            loungeTitleForCountry(cc)
        } else {
            _activeArenaRoomTitle.value.ifBlank { myProfile.displayName }
        }
        val nowMs = System.currentTimeMillis()
        val wasTyping = activeTypingSent
        activeTypingSent = false
        val outboxItem = ArenaOutboxEntity(
            id = msgId,
            chatId = chatId,
            memberUidsCsv = members.joinToString(","),
            senderUid = myProfile.userId,
            senderName = myProfile.displayName,
            senderHandle = myProfile.handle,
            senderAvatarBase64 = null,
            senderIsPro = myProfile.isPro || entitlement.value.isProActive(),
            text = sticker.altEmoji,
            messageType = "STICKER",
            replyToId = replyTo?.id,
            replyToText = replyTo?.text?.take(120),
            replyToSenderName = replyTo?.senderName,
            stickerUrl = sticker.url,
            createdAt = nowMs,
        )
        viewModelScope.launch {
            repo.markArenaChatRead(chatId, nowMs)
            runCatching { repo.enqueueArenaOutbox(outboxItem) }
            val sentRes = if (checkCurrentOnlineState()) {
                repo.cloudArena.sendMessage(
                    messageId = msgId,
                    chatId = chatId,
                    memberUids = members,
                    roomTitle = roomTitle,
                    senderProfile = myProfile.copy(isPro = myProfile.isPro || entitlement.value.isProActive()),
                    text = sticker.altEmoji,
                    messageType = "STICKER",
                    replyToId = replyTo?.id,
                    replyToText = replyTo?.text?.take(120),
                    replyToSenderName = replyTo?.senderName,
                    stickerUrl = sticker.url,
                    clearActiveTyping = wasTyping,
                )
            } else {
                Result.failure(IllegalStateException("Offline"))
            }
            if (sentRes.isSuccess) {
                runCatching { repo.removeArenaOutbox(msgId) }
                maybeSendOfflinePeerAutoReply(chatId, members, roomTitle, myUid)
            }
        }
    }

    fun blockArenaUser(targetUid: String, targetName: String) {
        if (targetUid.isBlank()) return
        val previous = _arenaBlockedUsers.value
        val cleanName = targetName.trim().take(80).ifBlank { "Member" }
        _arenaBlockedUsers.value = previous + (targetUid to cleanName)
        viewModelScope.launch {
            repo.blockArenaUser(targetUid, cleanName)
                .onSuccess { showMessage("Blocked $cleanName") }
                .onFailure { err ->
                    _arenaBlockedUsers.value = previous
                    showMessage(err.message ?: "Could not block member")
                }
        }
    }

    fun unblockArenaUser(targetUid: String) {
        if (targetUid.isBlank()) return
        val previous = _arenaBlockedUsers.value
        _arenaBlockedUsers.value = previous - targetUid
        viewModelScope.launch {
            repo.unblockArenaUser(targetUid)
                .onSuccess { showMessage("Unblocked member") }
                .onFailure { err ->
                    _arenaBlockedUsers.value = previous
                    showMessage(err.message ?: "Could not unblock member")
                }
        }
    }

    fun submitArenaSafetyReport(
        targetUid: String,
        targetName: String,
        chatId: String = "",
        messageId: String = "",
        messageExcerpt: String = "",
        reason: String,
        details: String = "",
    ) {
        val reporterName = _arenaProfile.value?.displayName ?: Firebase.auth.currentUser?.displayName ?: "Member"
        viewModelScope.launch {
            repo.submitArenaSafetyReport(
                reporterName = reporterName,
                targetUid = targetUid,
                targetName = targetName,
                chatId = chatId,
                messageId = messageId,
                messageExcerpt = messageExcerpt,
                reason = reason,
                details = details,
            ).onSuccess {
                showMessage("Report sent to Smilesleep safety team")
            }.onFailure { err ->
                showMessage(err.message ?: "Could not send report")
            }
        }
    }

    fun adminSetLoungeAnnouncement(chatId: String, title: String, body: String) {
        val adminName = _arenaProfile.value?.displayName ?: "Smilesleep Admin"
        viewModelScope.launch {
            repo.setArenaLoungeAnnouncement(chatId, title, body, adminName)
                .onSuccess { showMessage("Pinned announcement updated") }
                .onFailure { err -> showMessage(err.message ?: "Could not pin announcement") }
        }
    }

    fun adminDeleteLoungeAnnouncement(chatId: String) {
        viewModelScope.launch {
            repo.deleteArenaLoungeAnnouncement(chatId)
                .onSuccess { showMessage("Announcement removed") }
                .onFailure { err -> showMessage(err.message ?: "Could not remove announcement") }
        }
    }

    fun adminDeleteSafetyReport(reportId: String) {
        viewModelScope.launch {
            repo.deleteArenaSafetyReport(reportId)
                .onSuccess { showMessage("Report dismissed") }
                .onFailure { err -> showMessage(err.message ?: "Could not dismiss report") }
        }
    }

    fun adminSuspendArenaUser(
        targetUid: String,
        targetName: String,
        reason: String,
        reportId: String? = null,
    ) {
        if (targetUid.isBlank()) return
        viewModelScope.launch {
            repo.suspendArenaUser(targetUid, reason)
                .onSuccess {
                    if (!reportId.isNullOrBlank()) {
                        repo.deleteArenaSafetyReport(reportId)
                    }
                    showMessage("Account suspended: $targetName")
                }
                .onFailure { err -> showMessage(err.message ?: "Could not suspend account") }
        }
    }

    fun requestArenaUnblock(details: String = "") {
        val profile = _arenaProfile.value
        val uid = activeCloudUid ?: Firebase.auth.currentUser?.uid ?: profile?.userId ?: return
        val name = profile?.displayName ?: Firebase.auth.currentUser?.displayName ?: "Member"
        viewModelScope.launch {
            repo.submitArenaSafetyReport(
                reporterName = name,
                targetUid = uid,
                targetName = name,
                chatId = GLOBAL_SLEEP_ARENA_CHAT_ID,
                messageId = "",
                messageExcerpt = "User requested unblock after permanent Global/Event chat block.",
                reason = RoboModerator.UNBLOCK_REQUEST_REASON,
                details = details.trim().ifBlank { "I agree to follow Smilesleep community rules respectfully." },
            ).onSuccess {
                repo.preferencesStore.setArenaModUnblockRequested(true)
                showMessage("Unblock request sent to Admin.")
            }.onFailure { err ->
                showMessage(err.message ?: "Could not send unblock request.")
            }
        }
    }

    fun adminApproveUnblockRequest(report: ArenaSafetyReport) {
        if (report.targetUid.isBlank()) return
        viewModelScope.launch {
            repo.cloudArena.unsuspendAndUnblockArenaUser(report.targetUid)
                .onSuccess {
                    repo.deleteArenaSafetyReport(report.id)
                    showMessage("Unblocked ${report.targetName} for Global & Event chats.")
                }
                .onFailure { err ->
                    showMessage(err.message ?: "Could not approve unblock request.")
                }
        }
    }

    fun adminReviveArenaUser(targetUid: String, targetName: String) {
        if (targetUid.isBlank()) return
        viewModelScope.launch {
            repo.cloudArena.unsuspendAndUnblockArenaUser(targetUid)
                .onSuccess {
                    _suspendedProfiles.value = _suspendedProfiles.value.filterNot { it.userId == targetUid }
                    showMessage("Account revived: $targetName is active again!")
                }
                .onFailure { err ->
                    showMessage(err.message ?: "Could not revive account.")
                }
        }
    }

    private suspend fun appendRoboPrivateBroadcast(
        text: String,
        mediaUrl: String? = null,
        actionRoute: String? = null,
    ) {
        val prefs = repo.preferencesFlow.first()
        val existing = RoboModerator.parsePrivateMessages(prefs.roboPrivateMessagesJson).toMutableList()
        if (existing.isEmpty()) {
            existing += RoboModerator.buildRoboMessage(
                chatId = RoboModerator.ROBO_CHAT_ID,
                text = RoboModerator.privateChannelWelcomeMessage(),
                createdAt = System.currentTimeMillis() - 1000L,
            )
        }
        val msg = RoboModerator.buildRoboMessage(
            chatId = RoboModerator.ROBO_CHAT_ID,
            text = text,
            createdAt = maxOf(System.currentTimeMillis(), (existing.maxOfOrNull { it.createdAt } ?: 0L) + 200L),
            mediaUrl = mediaUrl,
            actionRoute = actionRoute,
        )
        val updated = (existing + msg).takeLast(80)
        repo.preferencesStore.setRoboPrivateMessagesJson(RoboModerator.encodePrivateMessages(updated))
        _roomMessagesByChatId.value = _roomMessagesByChatId.value + (RoboModerator.ROBO_CHAT_ID to updated)
        if (_activeArenaChatId.value == RoboModerator.ROBO_CHAT_ID) {
            _cloudArenaMessages.value = updated
        }
    }

    fun clearRoboPrivateChat() {
        viewModelScope.launch {
            val freshWelcome = RoboModerator.buildRoboMessage(
                chatId = RoboModerator.ROBO_CHAT_ID,
                text = RoboModerator.privateChannelWelcomeMessage(),
                createdAt = System.currentTimeMillis(),
            )
            val freshList = listOf(freshWelcome)
            repo.preferencesStore.setRoboPrivateMessagesJson(RoboModerator.encodePrivateMessages(freshList))
            _roomMessagesByChatId.value = _roomMessagesByChatId.value + (RoboModerator.ROBO_CHAT_ID to freshList)
            if (_activeArenaChatId.value == RoboModerator.ROBO_CHAT_ID) {
                _cloudArenaMessages.value = freshList
            }
            showMessage("Started a fresh Robo channel")
        }
    }

    fun sendArenaMediaMessage(
        messageType: String,
        mediaBase64: String,
        mediaName: String?,
        mediaMime: String?,
        mediaSizeBytes: Long,
        caption: String,
        replyTo: ArenaMessage? = null,
    ) {
        val myProfile = _arenaProfile.value
        val chatId = _activeArenaChatId.value
        val myUid = activeCloudUid ?: Firebase.auth.currentUser?.uid
        if (myProfile == null || chatId.isNullOrBlank() || myUid.isNullOrBlank()) {
            showMessage("Complete your Chat Arena profile first.")
            return
        }
        if (RoboModerator.isRoboChatId(chatId)) {
            showMessage("Replies aren't supported in the official Robo channel.")
            return
        }
        if (isEventChatId(chatId) && _activeEventRoom.value?.eventEnded == true) {
            showMessage("This event has ended.")
            return
        }
        val cleanType = if (messageType.uppercase() == "FILE") "FILE" else "IMAGE"
        val cleanCaption = caption.trim().take(1000)
        val isGlobalLounge = isRegionalLoungeChatId(chatId)
        val isEventRoom = isEventChatId(chatId)
        if (!isGlobalLounge && !isEventRoom) {
            val peerUid = resolveActiveDmMembers(chatId, myUid).firstOrNull { it != myUid }
            if (peerUid != null && peerUid in _arenaBlockedUsers.value.keys) {
                showMessage("You blocked this user. Unblock them to send media.")
                return
            }
        }
        val members = resolveActiveDmMembers(chatId, myUid)
        val roomTitle = if (isRegionalLoungeChatId(chatId)) {
            val cc = if (chatId.startsWith("lounge_")) chatId.removePrefix("lounge_").uppercase() else _activeLoungeCountryCode.value
            loungeTitleForCountry(cc)
        } else {
            _activeArenaRoomTitle.value.ifBlank { myProfile.displayName }
        }
        val msgId = "${cleanType.lowercase()}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        viewModelScope.launch {
            val prefsSnap = repo.preferencesFlow.first()
            val modNow = System.currentTimeMillis()
            if (isGlobalLounge || isEventRoom) {
                if (prefsSnap.arenaModPermBlocked) {
                    showMessage("You are permanently blocked from Global & Event chats.")
                    return@launch
                }
                if (prefsSnap.arenaModBlockUntilMs > modNow) {
                    val left = RoboModerator.formatDurationRemaining(prefsSnap.arenaModBlockUntilMs - modNow)
                    showMessage("You are temporarily blocked for $left.")
                    return@launch
                }
                if (cleanCaption.isNotBlank() && RoboModerator.detectUnsafeLanguage(cleanCaption)) {
                    showMessage("Caption contains inappropriate language and wasn't sent.")
                    return@launch
                }
            }
            repo.markArenaChatRead(chatId, modNow)
            val wasTyping = activeTypingSent
            activeTypingSent = false
            val outboxItem = ArenaOutboxEntity(
                id = msgId,
                chatId = chatId,
                memberUidsCsv = members.joinToString(","),
                senderUid = myProfile.userId,
                senderName = myProfile.displayName,
                senderHandle = myProfile.handle,
                senderAvatarBase64 = null,
                senderIsPro = myProfile.isPro || entitlement.value.isProActive(),
                text = cleanCaption,
                messageType = cleanType,
                replyToId = replyTo?.id,
                replyToText = replyTo?.text?.take(120),
                replyToSenderName = replyTo?.senderName,
                mediaBase64 = mediaBase64,
                mediaName = mediaName,
                mediaMime = mediaMime,
                mediaSizeBytes = mediaSizeBytes,
                createdAt = modNow,
            )
            runCatching { repo.enqueueArenaOutbox(outboxItem) }
            val sentRes = if (checkCurrentOnlineState()) {
                repo.cloudArena.sendMessage(
                    messageId = msgId,
                    chatId = chatId,
                    memberUids = members,
                    roomTitle = roomTitle,
                    senderProfile = myProfile.copy(isPro = myProfile.isPro || entitlement.value.isProActive()),
                    text = cleanCaption,
                    messageType = cleanType,
                    replyToId = replyTo?.id,
                    replyToText = replyTo?.text?.take(120),
                    replyToSenderName = replyTo?.senderName,
                    mediaBase64 = mediaBase64,
                    mediaName = mediaName,
                    mediaMime = mediaMime,
                    mediaSizeBytes = mediaSizeBytes,
                    clearActiveTyping = wasTyping,
                )
            } else {
                Result.failure(IllegalStateException("Offline"))
            }
            if (sentRes.isSuccess) {
                runCatching { repo.removeArenaOutbox(msgId) }
                maybeSendOfflinePeerAutoReply(chatId, members, roomTitle, myUid)
            } else if (!checkCurrentOnlineState()) {
                showMessage("Attachment saved offline — will send when reconnected")
            }
        }
    }

    // --- Weather Animation, Ambient Atmosphere Audio, Pre-Sleep Routine Tasks & Sleep Mode ---
    fun setHomeWeatherAnimationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.setHomeWeatherAnimationEnabled(enabled)
        }
    }

    fun setAmbientAtmosphereMusicEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.setAmbientAtmosphereMusicEnabled(false)
            stopAtmosphereMusic()
        }
    }

    private fun desiredAtmosphereMusicUrl(): String? = null

    private fun stopAtmosphereMusic() {
        atmospherePreparing = false
        atmosphereUrl = null
        atmospherePlayer?.let { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
            }
            runCatching { mp.release() }
        }
        atmospherePlayer = null
    }

    private fun evaluateAtmosphereMusic() {
        val targetUrl = desiredAtmosphereMusicUrl()
        if (targetUrl == null) {
            if (atmospherePlayer != null || atmospherePreparing) {
                stopAtmosphereMusic()
            }
            return
        }
        if (atmosphereUrl == targetUrl && (atmospherePreparing || atmospherePlayer != null)) {
            val existing = atmospherePlayer
            if (existing != null && !atmospherePreparing) {
                runCatching {
                    if (!existing.isPlaying) existing.start()
                }
            }
            return
        }
        stopAtmosphereMusic()
        atmosphereUrl = targetUrl
        atmospherePreparing = true
        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                isLooping = true
                setVolume(0.15f, 0.15f)
                setDataSource(targetUrl)
                setOnPreparedListener { player ->
                    atmospherePreparing = false
                    if (desiredAtmosphereMusicUrl() == targetUrl && atmospherePlayer === player) {
                        runCatching { player.start() }
                    } else {
                        stopAtmosphereMusic()
                    }
                }
                setOnErrorListener { _, _, _ ->
                    stopAtmosphereMusic()
                    true
                }
                prepareAsync()
            }
            atmospherePlayer = mp
        }.onFailure {
            stopAtmosphereMusic()
        }
    }

    fun addOrUpdatePreSleepTask(task: PreSleepTask) {
        viewModelScope.launch {
            val current = PreSleepTaskCodec.parse(repo.preferencesFlow.first().preSleepTasksJson)
            val idx = current.indexOfFirst { it.id == task.id }
            val updated = if (idx >= 0) {
                current.toMutableList().apply { set(idx, task) }
            } else {
                current + task
            }
            repo.setPreSleepTasksJson(PreSleepTaskCodec.encode(updated))
            showMessage(if (idx >= 0) "Task updated" else "Pre-sleep task saved")
        }
    }

    fun deletePreSleepTask(taskId: String) {
        viewModelScope.launch {
            val current = PreSleepTaskCodec.parse(repo.preferencesFlow.first().preSleepTasksJson)
            val updated = current.filterNot { it.id == taskId }
            repo.setPreSleepTasksJson(PreSleepTaskCodec.encode(updated))
            showMessage("Task removed")
        }
    }

    fun startSleepModeSession(
        sleepType: String,
        targetMinutes: Int,
        alarmIds: List<Long>,
        selectedTrack: TrackEntity?,
        selectedAmbientLevels: Map<String, Float>,
        musicVolume: Float,
        wakeNote: String,
    ) {
        val cleanType = if (sleepType == "NAP") "NAP" else "MAIN"
        val startedMs = System.currentTimeMillis()
        val distinctIds = alarmIds.filter { it > 0L }.distinct()
        val primaryAlarmId = distinctIds.firstOrNull() ?: 0L
        val backupIds = distinctIds.drop(1)
        val cleanVol = musicVolume.coerceIn(0f, 1f)

        viewModelScope.launch {
            // Re-arm all alarms in the wake chain so every alarm in this session is scheduled
            val chainAlarms = distinctIds.mapNotNull { id -> repo.getAlarmById(id) }
            chainAlarms.forEach { al ->
                val armed = if (al.enabled) al else al.copy(enabled = true)
                if (!al.enabled) {
                    repo.setAlarmEnabled(al.id, true)
                }
                AlarmScheduler.scheduleAlarm(app, armed)
                syncAlarmRecordToCloud(armed)
            }

            repo.setMasterMusicVolume(cleanVol)
            repo.setSleepModeState(
                active = true,
                sleepType = cleanType,
                startedAtMs = startedMs,
                targetMinutes = targetMinutes.coerceIn(10, 840),
                alarmId = primaryAlarmId,
                wakeNote = wakeNote.trim().take(400),
                minimized = false,
                backupAlarmIdsCsv = backupIds.joinToString(","),
                musicVolume = cleanVol,
            )

            val alarmSummary = chainAlarms.joinToString(", ") { al ->
                com.example.util.FormatUtils.formatAlarmTime(al.hour, al.minute)
            }.takeIf { it.isNotBlank() }

            ReminderScheduler.showSleepModeOngoingNotification(
                context = app,
                sleepType = cleanType,
                targetMinutes = targetMinutes.coerceIn(10, 840),
                startedAtMs = startedMs,
                alarmSummary = alarmSummary,
            )

            // Apply chosen music + ambient mix cleanly
            if (selectedTrack == null && selectedAmbientLevels.isEmpty()) {
                if (playback.value.isPlaying || playback.value.hasActiveAudio) {
                    ensureServiceAndRun(PlaybackCommand.ClosePlayer)
                }
            } else {
                if (selectedTrack != null) {
                    playTrack(selectedTrack)
                    ensureServiceAndRun(PlaybackCommand.SetMusicVolume(cleanVol))
                } else if (playback.value.activeTrack != null) {
                    // Clear any leftover music track if only ambient sounds were selected
                    ensureServiceAndRun(PlaybackCommand.ClosePlayer)
                }
                ensureServiceAndRun(
                    PlaybackCommand.SetAmbientLevels(
                        levels = selectedAmbientLevels,
                        autoStart = selectedAmbientLevels.isNotEmpty(),
                    ),
                )
            }
        }
    }

    fun setSleepModeMinimized(minimized: Boolean) {
        viewModelScope.launch {
            repo.setSleepModeMinimized(minimized)
            val p = repo.preferencesFlow.first()
            if (p.sleepModeActive) {
                val allIds = (listOfNotNull(p.sleepModeAlarmId.takeIf { it > 0L }) +
                    p.sleepModeBackupAlarmIdsCsv.split(",").mapNotNull { it.trim().toLongOrNull() }).distinct()
                val alarmSummary = allIds.mapNotNull { repo.getAlarmById(it) }
                    .joinToString(", ") { com.example.util.FormatUtils.formatAlarmTime(it.hour, it.minute) }
                    .takeIf { it.isNotBlank() }
                ReminderScheduler.showSleepModeOngoingNotification(
                    context = app,
                    sleepType = p.sleepModeType,
                    targetMinutes = p.sleepModeTargetMinutes,
                    startedAtMs = p.sleepModeStartedAtMs,
                    alarmSummary = alarmSummary,
                )
            }
        }
    }

    fun switchActiveSleepTrack(track: TrackEntity?) {
        if (track == null) {
            val currentAmbients = playback.value.activeAmbientLevels
            ensureServiceAndRun(PlaybackCommand.ClosePlayer)
            if (currentAmbients.isNotEmpty()) {
                ensureServiceAndRun(PlaybackCommand.SetAmbientLevels(currentAmbients, autoStart = true))
            }
        } else {
            playTrack(track)
        }
    }

    fun finishSleepModeSession(onFinished: (() -> Unit)? = null) {
        viewModelScope.launch {
            val activeAlarm = com.example.alarm.AlarmRingingService.activeAlarmState.value
            if (activeAlarm != null && !activeAlarm.hasChallenge) {
                com.example.alarm.AlarmRingingService.stopRinging(app)
            }
            val snap = playback.value
            if (snap.isPlaying || snap.isAmbientPlaying) {
                ensureServiceAndRun(PlaybackCommand.ClosePlayer)
            }
            val summaryTitle = SleepActivityMonitor.finalizeSleepModeIfActive(
                context = app,
                repository = repo,
                endedByAlarm = false,
            )
            if (summaryTitle != null) {
                showMessage(summaryTitle)
            } else {
                showMessage("Good morning! Sleep session ended.")
            }
            onFinished?.invoke()
        }
    }

    fun deleteArenaConversation(chatId: String, onDone: (() -> Unit)? = null) {
        if (RoboModerator.isRoboChatId(chatId)) {
            clearRoboPrivateChat()
            onDone?.invoke()
            return
        }
        viewModelScope.launch {
            runCatching { repo.clearArenaOutboxForChat(chatId) }
            repo.deleteArenaConversation(chatId)
                .onSuccess {
                    if (_activeArenaChatId.value == chatId) {
                        closeActiveArenaChat()
                    }
                    showMessage("Conversation deleted")
                    onDone?.invoke()
                }
                .onFailure { err -> showMessage(err.message ?: "Could not delete conversation") }
        }
    }

    fun deleteEndedArenaEvent(eventId: String, chatId: String, onDone: (() -> Unit)? = null) {
        viewModelScope.launch {
            repo.deleteArenaEventAndRoom(eventId, chatId)
                .onSuccess {
                    if (_activeArenaChatId.value == chatId) {
                        closeActiveArenaChat()
                    }
                    showMessage("Event permanently deleted")
                    onDone?.invoke()
                }
                .onFailure { err -> showMessage(err.message ?: "Could not delete event") }
        }
    }

    fun sendArenaMessage(
        text: String,
        replyTo: ArenaMessage? = null,
        challengeTitle: String? = null,
        challengeReward: String? = null,
    ) {
        val myProfile = _arenaProfile.value
        val chatId = _activeArenaChatId.value
        if (myProfile == null || chatId.isNullOrBlank()) {
            showMessage("Complete your Chat Arena profile first.")
            return
        }
        if (isEventChatId(chatId) && _activeEventRoom.value?.eventEnded == true) {
            showMessage("This event has ended.")
            return
        }
        val isChallenge = !challengeTitle.isNullOrBlank()
        val cleanText = text.trim()
        if (cleanText.isEmpty() && !isChallenge) return

        // Dedicated Robo Official Updates Channel (NOT for chatting — redirect to Smilesleep AI)
        if (RoboModerator.isRoboChatId(chatId)) {
            val nowMs = System.currentTimeMillis()
            val maxExistingTs = _cloudArenaMessages.value.maxOfOrNull { it.createdAt } ?: 0L
            val userTs = maxOf(nowMs, maxExistingTs + 100L)
            val userMsg = ArenaMessage(
                id = "msg_${userTs}_${UUID.randomUUID().toString().take(6)}",
                chatId = RoboModerator.ROBO_CHAT_ID,
                senderUid = myProfile.userId,
                senderName = myProfile.displayName,
                senderHandle = myProfile.handle,
                senderIsPro = myProfile.isPro || entitlement.value.isProActive(),
                text = cleanText,
                messageType = "TEXT",
                createdAt = userTs,
            )
            val redirectReply = RoboModerator.buildRoboMessage(
                chatId = RoboModerator.ROBO_CHAT_ID,
                text = RoboModerator.privateChannelRedirectMessage(),
                messageType = RoboModerator.ROBO_AI_REDIRECT_TYPE,
                createdAt = userTs + 250L,
            )
            viewModelScope.launch {
                val finalList = _cloudArenaMessages.value + userMsg + redirectReply
                _cloudArenaMessages.value = finalList
                _roomMessagesByChatId.value = _roomMessagesByChatId.value + (chatId to finalList)
                repo.preferencesStore.setRoboPrivateMessagesJson(RoboModerator.encodePrivateMessages(finalList))
            }
            return
        }

        val isGlobalLounge = isRegionalLoungeChatId(chatId)
        val isEventRoom = isEventChatId(chatId)
        if (!isGlobalLounge && !isEventRoom) {
            val peerUid = _activeArenaMemberUids.value.firstOrNull { it != myProfile.userId }
            if (peerUid != null && peerUid in _arenaBlockedUsers.value.keys) {
                showMessage("You blocked this user. Unblock them to send messages.")
                return
            }
        }
        if (isGlobalLounge && Regex("@all\\b", RegexOption.IGNORE_CASE).containsMatchIn(cleanText)) {
            val todayKey = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                .format(java.util.Date())
            if (preferences.value.lastMentionAllDay == todayKey) {
                showMessage("You can only use @all once per day in lounges.")
                return
            }
            viewModelScope.launch { repo.setLastMentionAllDay(todayKey) }
        }

        val msgId = "msg_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val myUid = activeCloudUid ?: Firebase.auth.currentUser?.uid ?: myProfile.userId
        val members = resolveActiveDmMembers(chatId, myUid)
        val roomTitle = if (isRegionalLoungeChatId(chatId)) {
            val cc = if (chatId.startsWith("lounge_")) chatId.removePrefix("lounge_").uppercase() else _activeLoungeCountryCode.value
            loungeTitleForCountry(cc)
        } else {
            _activeArenaRoomTitle.value.ifBlank { myProfile.displayName }
        }
        val finalText = cleanText.ifBlank { "Sleep Challenge: $challengeTitle" }
        val finalType = if (isChallenge) "CHALLENGE" else "TEXT"
        val nowMs = System.currentTimeMillis()
        arenaTypingClearJob?.cancel()
        lastTypingPingMs = 0L
        viewModelScope.launch {
            // Global/Event room Robo pre-send guard: enforce blocks & DELETE unsafe messages BEFORE they ever reach Firestore
            if ((isGlobalLounge || isEventRoom) && !isChallenge) {
                val prefsSnap = repo.preferencesFlow.first()
                val modNow = System.currentTimeMillis()
                if (prefsSnap.arenaModPermBlocked) {
                    showMessage("You are permanently blocked from Global & Event chats. Request an unblock from Admin.")
                    return@launch
                }
                if (prefsSnap.arenaModBlockUntilMs > modNow) {
                    val left = RoboModerator.formatDurationRemaining(prefsSnap.arenaModBlockUntilMs - modNow)
                    showMessage("You are temporarily blocked from Global & Event chats for $left.")
                    return@launch
                }
                if (RoboModerator.detectUnsafeLanguage(finalText)) {
                    val nextTs = maxOf(modNow, (_cloudArenaMessages.value.maxOfOrNull { it.createdAt } ?: 0L) + 300L)
                    val nextWarnings = prefsSnap.arenaModWarnings + 1
                    val roboText = when {
                        nextWarnings <= RoboModerator.MAX_WARNINGS_BEFORE_BLOCK -> {
                            repo.preferencesStore.updateArenaModerationState(
                                warnings = nextWarnings,
                                strikes = prefsSnap.arenaModStrikes,
                                blockUntilMs = 0L,
                                permBlocked = false,
                                unblockRequested = false,
                                lastBlockedAtMs = prefsSnap.arenaModLastBlockedAtMs,
                            )
                            RoboModerator.safetyWarningMessage(myProfile.handle, nextWarnings)
                        }
                        prefsSnap.arenaModStrikes == 0 -> {
                            val until = modNow + RoboModerator.TEMP_BLOCK_DURATION_MS
                            repo.preferencesStore.updateArenaModerationState(
                                warnings = 0,
                                strikes = 1,
                                blockUntilMs = until,
                                permBlocked = false,
                                unblockRequested = false,
                                lastBlockedAtMs = modNow,
                            )
                            RoboModerator.tempBlockMessage(myProfile.handle)
                        }
                        else -> {
                            repo.preferencesStore.updateArenaModerationState(
                                warnings = 0,
                                strikes = 2,
                                blockUntilMs = 0L,
                                permBlocked = true,
                                unblockRequested = false,
                                lastBlockedAtMs = modNow,
                            )
                            RoboModerator.permBlockMessage(myProfile.handle)
                        }
                    }
                    val warning = RoboModerator.buildRoboMessage(
                        chatId = chatId,
                        text = roboText,
                        createdAt = nextTs,
                    )
                    if (_activeArenaChatId.value == chatId) {
                        val updated = (_cloudArenaMessages.value + warning).sortedBy { it.createdAt }
                        _cloudArenaMessages.value = updated
                        _roomMessagesByChatId.value = _roomMessagesByChatId.value + (chatId to updated)
                    }
                    showMessage("Message removed by Robo for inappropriate language.")
                    return@launch
                }
            }
            repo.markArenaChatRead(chatId, nowMs)
            val wasTyping = activeTypingSent
            activeTypingSent = false
            val outboxItem = ArenaOutboxEntity(
                id = msgId,
                chatId = chatId,
                memberUidsCsv = members.joinToString(","),
                senderUid = myProfile.userId,
                senderName = myProfile.displayName,
                senderHandle = myProfile.handle,
                senderAvatarBase64 = null,
                senderIsPro = myProfile.isPro || entitlement.value.isProActive(),
                text = finalText,
                messageType = finalType,
                replyToId = replyTo?.id,
                replyToText = replyTo?.text?.take(120),
                replyToSenderName = replyTo?.senderName,
                challengeTitle = challengeTitle,
                challengeReward = challengeReward ?: "+35 XP",
                challengeStatus = if (isChallenge) "INVITED" else null,
                createdAt = nowMs,
            )
            // Show pending clock icon immediately until Firestore server commit confirms delivery
            runCatching { repo.enqueueArenaOutbox(outboxItem) }
            if (checkCurrentOnlineState()) {
                val res = repo.cloudArena.sendMessage(
                    messageId = msgId,
                    chatId = chatId,
                    memberUids = members,
                    roomTitle = roomTitle,
                    senderProfile = myProfile.copy(isPro = myProfile.isPro || entitlement.value.isProActive()),
                    text = finalText,
                    messageType = finalType,
                    replyToId = replyTo?.id,
                    replyToText = replyTo?.text?.take(120),
                    replyToSenderName = replyTo?.senderName,
                    challengeTitle = challengeTitle,
                    challengeReward = challengeReward ?: "+35 XP",
                    challengeStatus = if (isChallenge) "INVITED" else null,
                    clearActiveTyping = wasTyping,
                )
                if (res.isSuccess) {
                    runCatching { repo.removeArenaOutbox(msgId) }
                    if (!isChallenge) {
                        maybeSendOfflinePeerAutoReply(chatId, members, roomTitle, myUid)
                    }
                }
            }

            // Only respond to explicit @robo mentions in Global/Event rooms (unsafe messages were already deleted above)
            if ((isGlobalLounge || isEventRoom) && !isChallenge && RoboModerator.isRoboMentioned(finalText)) {
                val replyText = RoboModerator.generateSeriousReply(
                    groq = groqAgent,
                    userMessage = finalText,
                    roomContext = roomTitle,
                )
                val afterTs = maxOf(System.currentTimeMillis(), (_cloudArenaMessages.value.maxOfOrNull { it.createdAt } ?: 0L) + 300L)
                val roboMsg = RoboModerator.buildRoboMessage(
                    chatId = chatId,
                    text = replyText,
                    createdAt = afterTs,
                    replyToId = msgId,
                    replyToText = finalText.take(120),
                    replyToSenderName = myProfile.displayName,
                )
                if (_activeArenaChatId.value == chatId) {
                    val updated = (_cloudArenaMessages.value + roboMsg).sortedBy { it.createdAt }
                    _cloudArenaMessages.value = updated
                    _roomMessagesByChatId.value = _roomMessagesByChatId.value + (chatId to updated)
                }
            }
        }
    }

    suspend fun flushArenaOutbox() {
        val uid = activeCloudUid ?: Firebase.auth.currentUser?.uid ?: return
        val myProfile = _arenaProfile.value ?: repo.getArenaProfile(uid).getOrNull() ?: return
        if (!checkCurrentOnlineState()) return

        arenaOutboxMutex.withLock {
            val queued = repo.getAllArenaOutbox()
            for (item in queued) {
                if (item.senderUid != uid) continue
                var members = item.memberUidsCsv.split(",").filter { it.isNotBlank() }
                // Derive DM memberUids cleanly if legacy queued item had an empty CSV
                if (!isRegionalLoungeChatId(item.chatId) && members.size < 2 && item.chatId.startsWith("dm_")) {
                    val rest = item.chatId.removePrefix("dm_")
                    val other = rest.replace(uid, "").trim('_')
                    if (other.isNotBlank()) members = listOf(uid, other).sorted()
                }
                val resolvedRoomTitle = if (isRegionalLoungeChatId(item.chatId)) {
                    val cc = if (item.chatId.startsWith("lounge_")) item.chatId.removePrefix("lounge_").uppercase() else _activeLoungeCountryCode.value
                    loungeTitleForCountry(cc)
                } else {
                    _arenaDmRooms.value.firstOrNull { it.id == item.chatId }?.title
                        ?: _activeArenaRoomTitle.value.ifBlank { myProfile.displayName }
                }
                val res = repo.cloudArena.sendMessage(
                    messageId = item.id,
                    chatId = item.chatId,
                    memberUids = members,
                    roomTitle = resolvedRoomTitle,
                    senderProfile = myProfile.copy(isPro = myProfile.isPro || entitlement.value.isProActive()),
                    text = item.text,
                    messageType = item.messageType,
                    replyToId = item.replyToId,
                    replyToText = item.replyToText,
                    replyToSenderName = item.replyToSenderName,
                    challengeTitle = item.challengeTitle,
                    challengeReward = item.challengeReward,
                    challengeStatus = item.challengeStatus,
                    voiceBase64 = item.voiceBase64,
                    voiceDurationSec = item.voiceDurationSec,
                    stickerUrl = item.stickerUrl,
                    mediaBase64 = item.mediaBase64,
                    mediaName = item.mediaName,
                    mediaMime = item.mediaMime,
                    mediaSizeBytes = item.mediaSizeBytes,
                )
                if (res.isSuccess) {
                    repo.removeArenaOutbox(item.id)
                    if (!isRegionalLoungeChatId(item.chatId) && !isEventChatId(item.chatId) && item.messageType != "CHALLENGE") {
                        maybeSendOfflinePeerAutoReply(item.chatId, members, resolvedRoomTitle, uid)
                    }
                }
                // Do NOT break on one bad/stale item — continue flushing all remaining messages!
            }
        }
    }

    fun editArenaMessage(
        chatId: String,
        messageId: String,
        newText: String,
        allowEmpty: Boolean = false,
    ) {
        if (RoboModerator.isRoboChatId(chatId) || messageId.startsWith("robo_")) {
            showMessage("Official Robo messages cannot be edited.")
            return
        }
        val clean = newText.trim()
        if ((isRegionalLoungeChatId(chatId) || isEventChatId(chatId)) && clean.isNotEmpty() && RoboModerator.detectUnsafeLanguage(clean)) {
            showMessage("Edit blocked by Robo: unsafe or explicit language is not allowed in Global & Event chats.")
            return
        }
        viewModelScope.launch {
            repo.cloudArena.editOwnMessage(chatId, messageId, clean, allowEmpty = allowEmpty)
                .onSuccess { showMessage("Updated message") }
                .onFailure { err -> showMessage(err.message ?: "Could not edit message") }
        }
    }

    fun forwardArenaMessageToTargets(
        source: ArenaMessage,
        targetChatRooms: List<ArenaChatRoom>,
        targetUserProfiles: List<ArenaUserProfile>,
        onDone: (Int) -> Unit = {},
    ) {
        val myProfile = _arenaProfile.value ?: run {
            showMessage("Set up your Chat Arena profile first.")
            onDone(0)
            return
        }
        val myUid = myProfile.userId
        val sentIds = mutableSetOf<String>()
        viewModelScope.launch {
            var count = 0
            targetChatRooms.forEach { room ->
                if (sentIds.add(room.id) && !RoboModerator.isRoboChatId(room.id)) {
                    val msgId = "fwd_${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().take(8)}"
                    val members = if (room.isGlobal || room.isEvent) emptyList() else room.memberUids
                    val res = repo.cloudArena.sendMessage(
                        messageId = msgId,
                        chatId = room.id,
                        memberUids = members,
                        roomTitle = room.title,
                        senderProfile = myProfile,
                        text = source.text,
                        messageType = source.messageType,
                        challengeTitle = source.challengeTitle,
                        challengeReward = source.challengeReward,
                        challengeStatus = source.challengeStatus,
                        voiceBase64 = source.voiceBase64,
                        voiceDurationSec = source.voiceDurationSec,
                        stickerUrl = source.stickerUrl,
                        mediaUrl = source.mediaUrl,
                        mediaBase64 = source.mediaBase64,
                        mediaName = source.mediaName,
                        mediaMime = source.mediaMime,
                        mediaSizeBytes = source.mediaSizeBytes,
                    )
                    if (res.isSuccess) count++
                }
            }
            targetUserProfiles.forEach { peer ->
                if (peer.userId != myUid) {
                    val dmId = dmChatIdFor(myUid, peer.userId)
                    if (sentIds.add(dmId)) {
                        val msgId = "fwd_${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().take(8)}"
                        val res = repo.cloudArena.sendMessage(
                            messageId = msgId,
                            chatId = dmId,
                            memberUids = listOf(myUid, peer.userId).sorted(),
                            roomTitle = "${myProfile.displayName} & ${peer.displayName}",
                            senderProfile = myProfile,
                            text = source.text,
                            messageType = source.messageType,
                            challengeTitle = source.challengeTitle,
                            challengeReward = source.challengeReward,
                            challengeStatus = source.challengeStatus,
                            voiceBase64 = source.voiceBase64,
                            voiceDurationSec = source.voiceDurationSec,
                            stickerUrl = source.stickerUrl,
                            mediaUrl = source.mediaUrl,
                            mediaBase64 = source.mediaBase64,
                            mediaName = source.mediaName,
                            mediaMime = source.mediaMime,
                            mediaSizeBytes = source.mediaSizeBytes,
                        )
                        if (res.isSuccess) count++
                    }
                }
            }
            if (count > 0) {
                showMessage("Forwarded to $count chat${if (count == 1) "" else "s"}")
            } else {
                showMessage("Could not forward message.")
            }
            onDone(count)
        }
    }

    fun toggleArenaReaction(chatId: String, message: ArenaMessage, emoji: String) {
        val myUid = activeCloudUid ?: Firebase.auth.currentUser?.uid ?: _arenaProfile.value?.userId ?: "me"
        // Handle local Robo messages in-memory (avoids Firestore permission denied!)
        if (RoboModerator.isRoboChatId(chatId) || RoboModerator.isRoboUid(message.senderUid) || message.id.startsWith("robo_")) {
            val nextReactions = message.reactions.toMutableMap()
            if (nextReactions[myUid] == emoji) nextReactions.remove(myUid) else nextReactions[myUid] = emoji
            val updatedList = _cloudArenaMessages.value.map {
                if (it.id == message.id) it.copy(reactions = nextReactions) else it
            }
            _cloudArenaMessages.value = updatedList
            _roomMessagesByChatId.value = _roomMessagesByChatId.value + (chatId to updatedList)
            if (RoboModerator.isRoboChatId(chatId)) {
                viewModelScope.launch {
                    repo.preferencesStore.setRoboPrivateMessagesJson(RoboModerator.encodePrivateMessages(updatedList))
                }
            }
            return
        }
        viewModelScope.launch {
            repo.cloudArena.toggleMessageReaction(chatId, message, emoji)
                .onFailure { err -> showMessage(err.message ?: "Could not react") }
        }
    }

    fun deleteArenaMessageForMe(chatId: String, messageId: String) {
        if (RoboModerator.isRoboChatId(chatId) || messageId.startsWith("robo_")) {
            val updatedList = _cloudArenaMessages.value.filterNot { it.id == messageId }
            _cloudArenaMessages.value = updatedList
            _roomMessagesByChatId.value = _roomMessagesByChatId.value + (chatId to updatedList)
            if (RoboModerator.isRoboChatId(chatId)) {
                viewModelScope.launch {
                    repo.preferencesStore.setRoboPrivateMessagesJson(RoboModerator.encodePrivateMessages(updatedList))
                }
            }
            showMessage("Removed")
            return
        }
        viewModelScope.launch {
            repo.cloudArena.deleteMessageForMe(chatId, messageId)
                .onSuccess { showMessage("Deleted for you") }
                .onFailure { err -> showMessage(err.message ?: "Delete failed") }
        }
    }

    fun deleteArenaMessageForEveryone(chatId: String, messageId: String) {
        if (RoboModerator.isRoboChatId(chatId) || messageId.startsWith("robo_")) {
            deleteArenaMessageForMe(chatId, messageId)
            return
        }
        viewModelScope.launch {
            repo.cloudArena.deleteMessageForEveryone(chatId, messageId)
                .onSuccess { showMessage("Deleted for everyone") }
                .onFailure { err -> showMessage(err.message ?: "Delete failed") }
        }
    }

    fun acceptArenaChallenge(chatId: String, message: ArenaMessage) {
        viewModelScope.launch {
            repo.cloudArena.updateChallengeStatus(chatId, message.id, "ACCEPTED")
                .onSuccess { showMessage("Challenge accepted! Tap Complete once done.") }
                .onFailure { err -> showMessage(err.message ?: "Could not accept challenge") }
        }
    }

    fun completeArenaChallenge(chatId: String, message: ArenaMessage) {
        viewModelScope.launch {
            repo.cloudArena.updateChallengeStatus(chatId, message.id, "COMPLETED")
                .onSuccess {
                    awardSleepXp(xpDelta = 35L, minutesDelta = 0L, countSession = false, reason = "Arena Challenge")
                    showMessage("Challenge completed! +35 XP earned!")
                }
                .onFailure { err -> showMessage(err.message ?: "Could not complete challenge") }
        }
    }

    fun setArenaWallpaperId(wallpaperId: String) {
        when {
            wallpaperId == CUSTOM_GALLERY_WALLPAPER_ID -> {
                if (preferences.value.customArenaWallpaperPath.isBlank()) {
                    showMessage("Upload a photo from your gallery first.")
                    return
                }
                viewModelScope.launch {
                    repo.setArenaWallpaperId(CUSTOM_GALLERY_WALLPAPER_ID)
                    showMessage("Custom gallery wallpaper applied!")
                }
            }
            wallpaperId.startsWith(CLOUD_WALLPAPER_PREFIX) -> {
                val cloudId = wallpaperId.removePrefix(CLOUD_WALLPAPER_PREFIX)
                val cloud = _arenaWallpapers.value.firstOrNull { it.id == cloudId }
                if (cloud == null) {
                    showMessage("Wallpaper is no longer available.")
                    return
                }
                if (cloud.isProOnly && !entitlement.value.isProActive()) {
                    triggerSubscriptionPrompt("${cloud.title.ifBlank { "This" }} wallpaper is a Smilesleep Pro benefit. Watch 5 ads to unlock 1 Month Pro!")
                    return
                }
                viewModelScope.launch {
                    repo.setArenaWallpaperId(wallpaperId)
                    showMessage("Wallpaper applied${if (cloud.title.isNotBlank()) ": ${cloud.title}" else "!"}")
                }
            }
            else -> {
                val style = ArenaWallpaperStyle.byId(wallpaperId)
                if (style.isProOnly && !entitlement.value.isProActive()) {
                    triggerSubscriptionPrompt("${style.label} wallpaper is a Smilesleep Pro benefit. Watch 5 ads to unlock 1 Month Pro!")
                    return
                }
                viewModelScope.launch {
                    repo.setArenaWallpaperId(style.id)
                    showMessage("Chat wallpaper set to ${style.label}")
                }
            }
        }
    }

    fun setCustomArenaWallpaperFromUri(uri: Uri) {
        viewModelScope.launch {
            val savedPath = withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    val outFile = java.io.File(app.filesDir, "arena_custom_wallpaper_${System.currentTimeMillis()}.jpg")
                    // Remove older custom wallpapers to keep app storage tiny
                    app.filesDir.listFiles()?.filter {
                        it.name.startsWith("arena_custom_wallpaper_") && it.name != outFile.name
                    }?.forEach { it.delete() }

                    val rawBytes = app.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: return@runCatching null
                    val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    android.graphics.BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
                    val maxDim = 1440
                    var sample = 1
                    while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                        sample *= 2
                    }
                    val decodeOpts = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
                    val bmp = android.graphics.BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
                        ?: return@runCatching null
                    outFile.outputStream().use { os ->
                        bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 86, os)
                    }
                    bmp.recycle()
                    outFile.absolutePath
                }.getOrNull()
            }
            if (savedPath.isNullOrBlank()) {
                showMessage("Could not load selected image. Please try another photo.")
                return@launch
            }
            repo.setCustomArenaWallpaperPath(savedPath)
            repo.setArenaWallpaperId(CUSTOM_GALLERY_WALLPAPER_ID)
            showMessage("Custom photo wallpaper applied!")
        }
    }

    private fun attachAdminListeners() {
        val active = _activeAppUpdate.value
        if (active?.mode == UPDATE_MODE_AUTO && !autoUpdateCheckedThisSession) {
            maybeAutoPublishFromGitHub(active)
        }
        allRecsListenerJob?.cancel()
        allRecsListenerJob = viewModelScope.launch {
            repo.observeAllRecommendations().collect { res ->
                res.onSuccess { _allRecommendations.value = it }
            }
        }
        allBugsListenerJob?.cancel()
        allBugsListenerJob = viewModelScope.launch {
            repo.observeAllBugReports().collect { res ->
                res.onSuccess { _allBugReports.value = it }
            }
        }
        allUtilityRecsListenerJob?.cancel()
        allUtilityRecsListenerJob = viewModelScope.launch {
            smartControlsRepo.observeAllRecommendationsForAdmin().collect { res ->
                res.onSuccess { _allUtilityRecommendations.value = it }
            }
        }
        allCreditOrdersListenerJob?.cancel()
        allCreditOrdersListenerJob = viewModelScope.launch {
            repo.observeAllCreditOrders().collect { res ->
                res.onSuccess { _allCreditOrders.value = it }
            }
        }
        arenaReportsListenerJob?.cancel()
        arenaReportsListenerJob = viewModelScope.launch {
            repo.observeArenaSafetyReports().collect { res ->
                res.onSuccess { _arenaSafetyReports.value = it }
            }
        }
        suspendedProfilesListenerJob?.cancel()
        suspendedProfilesListenerJob = viewModelScope.launch {
            repo.cloudArena.observeSuspendedProfiles().collect { res ->
                res.onSuccess { _suspendedProfiles.value = it }
            }
        }
        userSurveysListenerJob?.cancel()
        userSurveysListenerJob = viewModelScope.launch {
            repo.observeUserSurveys().collect { res ->
                res.onSuccess { _userSurveys.value = it }
            }
        }
    }

    fun clearAdminUnlockError() {
        _adminUnlockError.value = null
    }

    fun unlockAdminWithPassword(rawPassword: String, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            _adminUnlockLoading.value = true
            _adminUnlockError.value = null
            val res = repo.unlockAdminWithPassword(rawPassword)
            _adminUnlockLoading.value = false
            res.onSuccess {
                _isAdminUser.value = true
                attachAdminListeners()
                showMessage("Admin Studio unlocked for this account!")
                onDone(true)
            }.onFailure { err ->
                _adminUnlockError.value = err.message ?: "Incorrect Admin password."
                onDone(false)
            }
        }
    }

    fun adminSaveUnlockPassword(rawPassword: String, onDone: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val res = repo.saveAdminAccessPassword(rawPassword)
            res.onSuccess {
                showMessage("Admin access password saved securely.")
                onDone(true, "Password saved (salted SHA-256 hash).")
            }.onFailure { err ->
                onDone(false, err.message ?: "Could not save Admin password.")
            }
        }
    }

    fun adminClearUnlockPassword(onDone: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val res = repo.clearAdminAccessPassword()
            res.onSuccess {
                showMessage("Admin unlock password cleared.")
                onDone(true, "Access password cleared.")
            }.onFailure { err ->
                onDone(false, err.message ?: "Could not clear Admin password.")
            }
        }
    }

    fun adminPublishWallpaper(
        title: String,
        imageUrl: String,
        isProOnly: Boolean,
        onDone: (Boolean, String) -> Unit,
    ) {
        viewModelScope.launch {
            repo.publishArenaWallpaper(title, imageUrl, isProOnly)
                .onSuccess {
                    showMessage("Wallpaper published to store!")
                    onDone(true, "Published to Wallpaper Store!")
                }
                .onFailure { err ->
                    onDone(false, err.message ?: "Failed to publish wallpaper.")
                }
        }
    }

    fun adminToggleWallpaperPro(wallpaper: ArenaCloudWallpaper) {
        viewModelScope.launch {
            repo.updateArenaWallpaper(wallpaper.id, wallpaper.title, wallpaper.imageUrl, !wallpaper.isProOnly)
                .onSuccess {
                    showMessage(if (!wallpaper.isProOnly) "Marked as Pro wallpaper" else "Marked as Free wallpaper")
                }
                .onFailure { err ->
                    showMessage(err.message ?: "Could not update wallpaper tier.")
                }
        }
    }

    fun adminDeleteWallpaper(wallpaper: ArenaCloudWallpaper) {
        viewModelScope.launch {
            repo.deleteArenaWallpaper(wallpaper.id)
                .onSuccess { showMessage("Wallpaper deleted") }
                .onFailure { err -> showMessage(err.message ?: "Delete failed") }
        }
    }

    fun adminSearchMessages(query: String) {
        viewModelScope.launch {
            _adminMessageSearchLoading.value = true
            val res = repo.adminSearchAllMessages(query)
            _adminMessageSearchLoading.value = false
            res.onSuccess { list ->
                _adminMessageSearchResults.value = list
            }.onFailure { err ->
                showMessage(err.message ?: "Message search failed.")
            }
        }
    }

    fun adminDeleteAnyMessage(hit: AdminMessageSearchHit) {
        viewModelScope.launch {
            repo.adminDeleteAnyMessage(hit.chatId, hit.message.id)
                .onSuccess {
                    _adminMessageSearchResults.value = _adminMessageSearchResults.value.filterNot {
                        it.chatId == hit.chatId && it.message.id == hit.message.id
                    }
                    showMessage("Message removed from ${hit.roomTitle}")
                }
                .onFailure { err ->
                    showMessage(err.message ?: "Could not remove message.")
                }
        }
    }

    fun adminPublishArenaEvent(
        title: String,
        subtitle: String,
        category: String,
        rewardLabel: String,
        coverImageUrl: String?,
        onDone: (Boolean, String) -> Unit,
    ) {
        viewModelScope.launch {
            val res = repo.publishArenaEvent(title, subtitle, category, rewardLabel, coverImageUrl)
            res.onSuccess {
                showMessage("Published Arena event \"$title\"")
                onDone(true, "Published to Chat Arena!")
            }.onFailure { err ->
                onDone(false, err.message ?: "Failed to publish event.")
            }
        }
    }

    fun adminDeleteArenaEvent(event: ArenaEventBanner) {
        viewModelScope.launch {
            repo.deleteArenaEventAndRoom(event.id, eventChatIdFor(event.id))
                .onSuccess { showMessage("Deleted event \"${event.title}\" and its chat room") }
                .onFailure { err -> showMessage(err.message ?: "Delete failed") }
        }
    }

    fun adminPublishArenaCosmetic(
        title: String,
        categoryId: String,
        imageUrl: String,
        sperxPrice: Int,
        onDone: (Boolean, String) -> Unit,
    ) {
        val safePrice = sperxPrice.coerceIn(0, 100_000)
        viewModelScope.launch {
            val res = repo.publishArenaCosmetic(title, categoryId, imageUrl, isProOnly = false, sperxPrice = safePrice)
            res.onSuccess {
                showMessage("Published \"${it.title}\" to Profile Studio")
                onDone(true, "Published collectible!")
            }.onFailure { err ->
                onDone(false, err.message ?: "Failed to publish collectible.")
            }
        }
    }

    fun adminUpdateArenaCosmetic(
        itemId: String,
        title: String,
        categoryId: String,
        imageUrl: String,
        sperxPrice: Int,
        onDone: (Boolean, String) -> Unit,
    ) {
        val safePrice = sperxPrice.coerceIn(0, 100_000)
        viewModelScope.launch {
            val res = repo.updateArenaCosmetic(itemId, title, categoryId, imageUrl, isProOnly = false, sperxPrice = safePrice)
            res.onSuccess {
                showMessage("Updated \"$title\"")
                onDone(true, "Collectible updated!")
            }.onFailure { err ->
                onDone(false, err.message ?: "Failed to update collectible.")
            }
        }
    }

    fun purchaseArenaCosmetic(
        item: ArenaCosmeticItem,
        onDone: (Boolean, String) -> Unit,
    ) {
        val user = Firebase.auth.currentUser
        if (user == null) {
            onDone(false, "Please sign in with Google first.")
            return
        }
        val price = item.sperxPrice.coerceIn(0, 100_000)
        if (price == 0 || item.id in _ownedCosmeticIds.value) {
            onDone(true, "Unlocked and ready to equip!")
            return
        }
        viewModelScope.launch {
            try {
                val spendRes = kotlinx.coroutines.withTimeoutOrNull(20_000L) {
                    walletRepo.spendForGift(
                        sperxCost = price.toLong(),
                        giftTitle = item.title,
                        recipientName = "Profile Studio",
                        relatedGiftId = item.id,
                        currencyCode = "SPX",
                        paidLabel = "$price Sperx",
                    )
                }
                if (spendRes == null) {
                    onDone(false, "Verification timed out. Check your connection and try again.")
                    return@launch
                }
                spendRes.onFailure { err ->
                    onDone(false, err.message ?: "Could not complete purchase.")
                    return@launch
                }
                val ownRes = kotlinx.coroutines.withTimeoutOrNull(15_000L) {
                    repo.markCosmeticOwned(user.uid, item.id, item.title, price)
                }
                if (ownRes == null || ownRes.isFailure) {
                    _ownedCosmeticIds.value = _ownedCosmeticIds.value + item.id
                    onDone(true, "Purchased \"${item.title}\"!")
                    return@launch
                }
                _ownedCosmeticIds.value = _ownedCosmeticIds.value + item.id
                onDone(true, "Unlocked \"${item.title}\" for $price Sperx!")
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                onDone(false, e.message ?: "Could not complete purchase.")
            }
        }
    }

    fun adminDeleteArenaCosmetic(item: ArenaCosmeticItem) {
        viewModelScope.launch {
            repo.deleteArenaCosmetic(item.id)
                .onSuccess { showMessage("Removed \"${item.title}\"") }
                .onFailure { err -> showMessage(err.message ?: "Delete failed") }
        }
    }

    fun adminPublishHomeBanner(
        title: String,
        content: String,
        imageUrl: String,
        buttonText: String,
        actionRoute: String,
        onDone: (Boolean, String) -> Unit,
    ) {
        viewModelScope.launch {
            val res = repo.publishHomeBanner(title, content, imageUrl, buttonText, actionRoute)
            res.onSuccess {
                showMessage("Published Home banner \"${it.title}\"")
                onDone(true, "Banner published live to Home!")
            }.onFailure { err ->
                onDone(false, err.message ?: "Failed to publish banner.")
            }
        }
    }

    fun adminUpdateHomeBanner(
        bannerId: String,
        title: String,
        content: String,
        imageUrl: String,
        buttonText: String,
        actionRoute: String,
        onDone: (Boolean, String) -> Unit,
    ) {
        viewModelScope.launch {
            val res = repo.updateHomeBanner(bannerId, title, content, imageUrl, buttonText, actionRoute)
            res.onSuccess {
                showMessage("Updated banner \"$title\"")
                onDone(true, "Banner updated!")
            }.onFailure { err ->
                onDone(false, err.message ?: "Failed to update banner.")
            }
        }
    }

    fun adminDeleteHomeBanner(banner: HomeBanner) {
        viewModelScope.launch {
            repo.deleteHomeBanner(banner.id)
                .onSuccess { showMessage("Deleted banner \"${banner.title}\"") }
                .onFailure { err -> showMessage(err.message ?: "Delete failed") }
        }
    }

    fun dismissArenaWisdomPromo() {
        viewModelScope.launch {
            repo.preferencesStore.setArenaWisdomPromoDismissed(true)
        }
    }

    fun dismissAdvertisement(adId: String) {
        viewModelScope.launch {
            repo.preferencesStore.dismissAdId(adId)
        }
    }

    fun adminPublishAdvertisement(
        title: String,
        description: String,
        imageUrl: String,
        sourceLabel: String,
        colorHex: String,
        active: Boolean,
        actionRoute: String = "",
        actionLabel: String = "",
        onDone: (Boolean, String) -> Unit,
    ) {
        viewModelScope.launch {
            repo.publishAdvertisement(title, description, imageUrl, sourceLabel, colorHex, active, actionRoute, actionLabel)
                .onSuccess {
                    showMessage("Published advertisement \"${it.title}\"")
                    onDone(true, "Advertisement published live!")
                }
                .onFailure { err ->
                    onDone(false, err.message ?: "Failed to publish advertisement.")
                }
        }
    }

    fun adminUpdateAdvertisement(
        adId: String,
        title: String,
        description: String,
        imageUrl: String,
        sourceLabel: String,
        colorHex: String,
        active: Boolean,
        actionRoute: String = "",
        actionLabel: String = "",
        onDone: (Boolean, String) -> Unit,
    ) {
        viewModelScope.launch {
            repo.updateAdvertisement(adId, title, description, imageUrl, sourceLabel, colorHex, active, actionRoute, actionLabel)
                .onSuccess {
                    showMessage("Updated advertisement \"$title\"")
                    onDone(true, "Advertisement updated!")
                }
                .onFailure { err ->
                    onDone(false, err.message ?: "Failed to update advertisement.")
                }
        }
    }

    fun adminToggleAdvertisementActive(ad: AppAdvertisement, active: Boolean) {
        viewModelScope.launch {
            repo.updateAdvertisement(
                adId = ad.id,
                title = ad.title,
                description = ad.description,
                imageUrl = ad.imageUrl,
                sourceLabel = ad.sourceLabel,
                colorHex = ad.colorHex,
                active = active,
                actionRoute = ad.actionRoute,
                actionLabel = ad.actionLabel,
            ).onSuccess {
                showMessage(if (active) "Advertisement enabled" else "Advertisement paused")
            }.onFailure { err ->
                showMessage(err.message ?: "Update failed")
            }
        }
    }

    fun adminDeleteAdvertisement(ad: AppAdvertisement) {
        viewModelScope.launch {
            repo.deleteAdvertisement(ad.id)
                .onSuccess { showMessage("Deleted advertisement \"${ad.title}\"") }
                .onFailure { err -> showMessage(err.message ?: "Delete failed") }
        }
    }

    fun adminPublishRoboBroadcast(
        message: String,
        imageUrl: String,
        tag: String,
        buttons: List<RoboActionButton>,
        audienceType: String,
        targetCountryCode: String,
        onDone: (Boolean, String) -> Unit,
    ) {
        viewModelScope.launch {
            repo.cloudAdminExtras.publishRoboBroadcast(
                message = message,
                imageUrl = imageUrl,
                tag = tag,
                buttons = buttons,
                audienceType = audienceType,
                targetCountryCode = targetCountryCode,
            ).onSuccess {
                showMessage("Robo broadcast sent!")
                onDone(true, "Broadcast sent to Firestore.")
            }.onFailure { err ->
                onDone(false, err.message ?: "Could not send broadcast.")
            }
        }
    }

    fun adminDeleteRoboBroadcast(broadcast: RoboBroadcast) {
        viewModelScope.launch {
            repo.cloudAdminExtras.deleteRoboBroadcast(broadcast.id)
                .onSuccess { showMessage("Deleted Robo broadcast") }
                .onFailure { err -> showMessage(err.message ?: "Delete failed") }
        }
    }

    fun adminPublishTargetedNotification(
        title: String,
        message: String,
        imageUrl: String,
        audienceType: String,
        targetUid: String,
        targetDisplayName: String,
        targetCountryCode: String,
        onDone: (Boolean, String) -> Unit,
    ) {
        viewModelScope.launch {
            repo.cloudAdminExtras.publishAdminNotification(
                title = title,
                message = message,
                imageUrl = imageUrl,
                audienceType = audienceType,
                targetUid = targetUid,
                targetDisplayName = targetDisplayName,
                targetCountryCode = targetCountryCode,
            ).onSuccess {
                showMessage("Notification published!")
                onDone(true, "Published to Firestore. Active apps receive immediately; backgrounded apps sync via WorkManager.")
            }.onFailure { err ->
                onDone(false, err.message ?: "Could not send notification.")
            }
        }
    }

    fun adminDeleteTargetedNotification(notif: AdminTargetedNotification) {
        viewModelScope.launch {
            repo.cloudAdminExtras.deleteAdminNotification(notif.id)
                .onSuccess { showMessage("Deleted notification record") }
                .onFailure { err -> showMessage(err.message ?: "Delete failed") }
        }
    }

    fun adminUpdatePaymentControls(
        onlinePaymentEnabled: Boolean,
        localPaymentEnabled: Boolean,
        onDone: (Boolean, String) -> Unit = { _, _ -> },
    ) {
        viewModelScope.launch {
            val prev = _paymentControls.value
            val optimistic = prev.copy(
                onlinePaymentEnabled = onlinePaymentEnabled,
                localPaymentEnabled = localPaymentEnabled,
            )
            _paymentControls.value = optimistic
            repo.cloudAdminExtras.updatePaymentControls(
                onlinePaymentEnabled = onlinePaymentEnabled,
                localPaymentEnabled = localPaymentEnabled,
            ).onSuccess { saved ->
                _paymentControls.value = saved
                repo.preferencesStore.setPaymentControlsJson(saved.toJson())
                showMessage("Payment controls updated")
                onDone(true, "Saved")
            }.onFailure { err ->
                _paymentControls.value = prev
                val msg = err.message ?: "Could not update payment controls."
                showMessage(msg)
                onDone(false, msg)
            }
        }
    }

    private fun decodeDreamGuardJson(raw: String): DreamGuardStats {
        if (raw.isBlank()) return DreamGuardStats()
        return runCatching {
            val obj = org.json.JSONObject(raw)
            DreamGuardStats(
                pureSleepMinutes = obj.optInt("pureSleepMinutes", 0).coerceAtLeast(0),
                dreamCoins = obj.optInt("dreamCoins", 0).coerceAtLeast(0),
                bestNightMinutes = obj.optInt("bestNightMinutes", 0).coerceAtLeast(0),
                guardianLevel = obj.optInt("guardianLevel", 1).coerceIn(1, 100),
                moonLanternLv = obj.optInt("moonLanternLv", 1).coerceIn(1, 10),
                rainShieldLv = obj.optInt("rainShieldLv", 0).coerceIn(0, 10),
                lullabyChimeLv = obj.optInt("lullabyChimeLv", 0).coerceIn(0, 10),
                warmBlanketLv = obj.optInt("warmBlanketLv", 0).coerceIn(0, 10),
                burstCharges = obj.optInt("burstCharges", 1).coerceIn(0, 99),
                freezeCharges = obj.optInt("freezeCharges", 1).coerceIn(0, 99),
                hint5050Charges = obj.optInt("hint5050Charges", 2).coerceIn(0, 99),
                shieldCharges = obj.optInt("shieldCharges", 1).coerceIn(0, 99),
                peekCharges = obj.optInt("peekCharges", 1).coerceIn(0, 99),
                coinBoostCharges = obj.optInt("coinBoostCharges", 0).coerceIn(0, 99),
            )
        }.getOrDefault(DreamGuardStats())
    }

    private fun commitDreamGuardStats(next: DreamGuardStats, syncMessage: String? = null) {
        val currentProfile = _arenaProfile.value
        if (currentProfile != null) {
            _arenaProfile.value = currentProfile.copy(
                pureSleepMinutes = next.pureSleepMinutes,
                dreamCoins = next.dreamCoins,
                bestNightMinutes = next.bestNightMinutes,
                guardianLevel = next.guardianLevel,
                dreamGameUpgrades = next.toUpgradesMap(),
            )
        }
        viewModelScope.launch {
            repo.saveLocalDreamGuardStats(next)
            val signedInUid = Firebase.auth.currentUser?.uid
            if (signedInUid != null && currentProfile != null) {
                repo.updateDreamGuardStats(next).onFailure { err ->
                    showMessage(err.message ?: "Saved locally — cloud sync will retry.")
                }
            }
            if (!syncMessage.isNullOrBlank()) {
                showMessage(syncMessage)
            }
        }
    }

    fun recordDreamGuardSession(minutesSlept: Int, coinsEarned: Int, dawnVictory: Boolean) {
        if (minutesSlept == 0 && coinsEarned <= 0) return
        val cur = dreamGuardStats.value
        val safeCoins = coinsEarned.coerceAtLeast(0)
        val nextMinutes = (cur.pureSleepMinutes + minutesSlept).coerceAtLeast(0)
        val next = cur.copy(
            pureSleepMinutes = nextMinutes,
            dreamCoins = cur.dreamCoins + safeCoins,
            bestNightMinutes = if (minutesSlept > 0) maxOf(cur.bestNightMinutes, minutesSlept) else cur.bestNightMinutes,
        )
        val summary = when {
            minutesSlept < 0 -> "Lost ${-minutesSlept}m Pure Sleep — rematch to win it back!"
            dawnVictory -> "Victory! +${minutesSlept}m Pure Sleep • +$safeCoins Coins"
            else -> "Saved +${minutesSlept}m Pure Sleep • +$safeCoins Coins"
        }
        commitDreamGuardStats(next, summary)
        if (Firebase.auth.currentUser != null && minutesSlept > 0) {
            val xp = (minutesSlept * 8 + if (dawnVictory) 40 else 0).coerceAtLeast(5)
            awardSleepXp(
                xpDelta = xp.toLong(),
                minutesDelta = minutesSlept.toLong(),
                countSession = dawnVictory,
                reason = if (dawnVictory) "dream_guard_dawn" else "dream_guard",
            )
        }
    }

    fun upgradeDreamGuardDefense(defenseId: String, cost: Int): Boolean {
        val cur = dreamGuardStats.value
        if (cur.dreamCoins < cost) {
            showMessage("Need $cost Dream Coins for this upgrade.")
            return false
        }
        val next = when (defenseId) {
            "moonLantern" -> if (cur.moonLanternLv < 10) cur.copy(dreamCoins = cur.dreamCoins - cost, moonLanternLv = cur.moonLanternLv + 1) else return false
            "rainShield" -> if (cur.rainShieldLv < 10) cur.copy(dreamCoins = cur.dreamCoins - cost, rainShieldLv = cur.rainShieldLv + 1) else return false
            "lullabyChime" -> if (cur.lullabyChimeLv < 10) cur.copy(dreamCoins = cur.dreamCoins - cost, lullabyChimeLv = cur.lullabyChimeLv + 1) else return false
            "warmBlanket" -> if (cur.warmBlanketLv < 10) cur.copy(dreamCoins = cur.dreamCoins - cost, warmBlanketLv = cur.warmBlanketLv + 1) else return false
            else -> return false
        }
        commitDreamGuardStats(next, "Upgrade unlocked!")
        return true
    }

    fun buyDreamGuardPowerUp(kind: String, cost: Int): Boolean {
        val cur = dreamGuardStats.value
        if (cur.dreamCoins < cost) {
            showMessage("Need $cost Dream Coins for this item.")
            return false
        }
        val (next, notice) = when (kind) {
            "burst" -> if (cur.burstCharges < 99) cur.copy(dreamCoins = cur.dreamCoins - cost, burstCharges = cur.burstCharges + 1) to "Starlight Burst ready!" else return false
            "freeze" -> if (cur.freezeCharges < 99) cur.copy(dreamCoins = cur.dreamCoins - cost, freezeCharges = cur.freezeCharges + 1) to "Dream Freeze ready!" else return false
            "hint5050" -> if (cur.hint5050Charges < 99) cur.copy(dreamCoins = cur.dreamCoins - cost, hint5050Charges = cur.hint5050Charges + 1) to "50/50 Oracle Hint added to bag!" else return false
            "shield" -> if (cur.shieldCharges < 99) cur.copy(dreamCoins = cur.dreamCoins - cost, shieldCharges = cur.shieldCharges + 1) to "Sleep Shield Charm added to bag!" else return false
            "peek" -> if (cur.peekCharges < 99) cur.copy(dreamCoins = cur.dreamCoins - cost, peekCharges = cur.peekCharges + 1) to "Peek Crystal added to bag!" else return false
            "coinBoost" -> if (cur.coinBoostCharges < 99) cur.copy(dreamCoins = cur.dreamCoins - cost, coinBoostCharges = cur.coinBoostCharges + 1) to "Golden Coin Charm ready (+50% Coins)!" else return false
            else -> return false
        }
        commitDreamGuardStats(next, notice)
        return true
    }

    fun consumeDreamGuardPowerUp(kind: String): Boolean {
        val cur = dreamGuardStats.value
        val next = when (kind) {
            "burst" -> if (cur.burstCharges > 0) cur.copy(burstCharges = cur.burstCharges - 1) else return false
            "freeze" -> if (cur.freezeCharges > 0) cur.copy(freezeCharges = cur.freezeCharges - 1) else return false
            "hint5050" -> if (cur.hint5050Charges > 0) cur.copy(hint5050Charges = cur.hint5050Charges - 1) else return false
            "shield" -> if (cur.shieldCharges > 0) cur.copy(shieldCharges = cur.shieldCharges - 1) else return false
            "peek" -> if (cur.peekCharges > 0) cur.copy(peekCharges = cur.peekCharges - 1) else return false
            "coinBoost" -> if (cur.coinBoostCharges > 0) cur.copy(coinBoostCharges = cur.coinBoostCharges - 1) else return false
            else -> return false
        }
        commitDreamGuardStats(next)
        return true
    }

    fun levelUpDreamGuardian(cost: Int): Boolean {
        val cur = dreamGuardStats.value
        if (cur.guardianLevel >= 100) return false
        if (cur.dreamCoins < cost) {
            showMessage("Need $cost Dream Coins to level up.")
            return false
        }
        val next = cur.copy(
            dreamCoins = cur.dreamCoins - cost,
            guardianLevel = cur.guardianLevel + 1,
        )
        commitDreamGuardStats(next, "Guardian Level ${next.guardianLevel} reached!")
        return true
    }

    fun withdrawDreamGuardToSperx(
        mode: String,
        requestedUnits: Int,
        onResult: (Boolean, String) -> Unit,
    ) {
        val user = Firebase.auth.currentUser
        if (user == null) {
            onResult(false, "Please sign in with Google to withdraw rewards to your Smilesleep Card.")
            return
        }
        val card = _walletCard.value
        if (card == null) {
            onResult(false, "Create your Smilesleep Credit Card in Settings -> Payment Methods first.")
            return
        }
        if (requestedUnits <= 0) {
            onResult(false, "Choose a valid amount to withdraw.")
            return
        }
        val cur = dreamGuardStats.value
        val sperxEarned: Long
        val minutesNeeded: Int
        val coinsNeeded: Int
        val txTitle: String
        val txMethod: String
        val txPaidLabel: String
        when (mode) {
            "pure_sleep" -> {
                sperxEarned = requestedUnits.toLong()
                minutesNeeded = requestedUnits * 2
                coinsNeeded = 0
                if (cur.pureSleepMinutes < minutesNeeded) {
                    onResult(false, "Need ${minutesNeeded}m Pure Sleep (you have ${cur.pureSleepMinutes}m).")
                    return
                }
                txTitle = "Pure Sleep Withdraw (${minutesNeeded}m)"
                txMethod = "Dream Guard • Pure Sleep"
                txPaidLabel = "-${minutesNeeded}m Sleep"
            }

            "dream_coins" -> {
                sperxEarned = requestedUnits.toLong() * 10L
                minutesNeeded = 0
                coinsNeeded = requestedUnits * 300
                if (cur.dreamCoins < coinsNeeded) {
                    onResult(false, "Need $coinsNeeded Dream Coins (you have ${cur.dreamCoins}).")
                    return
                }
                txTitle = "Dream Coins Withdraw ($coinsNeeded)"
                txMethod = "Dream Guard • Coins"
                txPaidLabel = "-$coinsNeeded Coins"
            }

            else -> {
                onResult(false, "Unsupported withdrawal option.")
                return
            }
        }

        _walletBusy.value = true
        viewModelScope.launch {
            try {
                runCatching { user.getIdToken(false).await() }
                val res = kotlinx.coroutines.withTimeoutOrNull(30_000L) {
                    walletRepo.creditRewardToCard(
                        sperxAmount = sperxEarned,
                        title = txTitle,
                        paymentMethodLabel = txMethod,
                        totalPaidLabel = txPaidLabel,
                    )
                }
                if (res == null) {
                    _walletBusy.value = false
                    onResult(false, "Could not reach server. Please check your connection and try again.")
                    return@launch
                }
                res.fold(
                    onSuccess = {
                        val latest = dreamGuardStats.value
                        val next = latest.copy(
                            pureSleepMinutes = (latest.pureSleepMinutes - minutesNeeded).coerceAtLeast(0),
                            dreamCoins = (latest.dreamCoins - coinsNeeded).coerceAtLeast(0),
                        )
                        commitDreamGuardStats(next)
                        _walletBusy.value = false
                        onResult(true, "+$sperxEarned Sperx credited to Smilesleep Card •••• ${card.last4}.")
                    },
                    onFailure = { err ->
                        _walletBusy.value = false
                        onResult(false, err.message ?: "Withdrawal failed. Please try again.")
                    },
                )
            } catch (e: kotlinx.coroutines.CancellationException) {
                _walletBusy.value = false
                throw e
            } catch (e: Exception) {
                _walletBusy.value = false
                onResult(false, e.message ?: "Withdrawal failed. Please try again.")
            }
        }
    }

    fun loadOrGenerateDreamQuizSet(
        forceNew: Boolean = false,
        onResult: (Result<DreamQuizSet>) -> Unit,
    ) {
        val uid = activeCloudUid ?: Firebase.auth.currentUser?.uid.orEmpty()
        viewModelScope.launch {
            if (!forceNew && uid.isNotBlank()) {
                val cached = repo.fetchLatestUnplayedQuizSet(uid).getOrNull()
                if (cached != null && cached.questions.size >= 5) {
                    onResult(Result.success(cached))
                    return@launch
                }
            }
            val seed = "batch_${System.currentTimeMillis() % 100_000}"
            val generated = groqAgent.generateDreamQuizSet(seedHint = seed)
            generated.onSuccess { questions ->
                val title = "Calm Mind Quiz #${(System.currentTimeMillis() / 60_000L) % 999}"
                if (uid.isNotBlank()) {
                    repo.saveDreamQuizSet(title, questions)
                        .onSuccess { saved -> onResult(Result.success(saved)) }
                        .onFailure {
                            onResult(
                                Result.success(
                                    DreamQuizSet(
                                        id = "local_$seed",
                                        title = title,
                                        questions = questions,
                                    ),
                                ),
                            )
                        }
                } else {
                    onResult(
                        Result.success(
                            DreamQuizSet(
                                id = "local_$seed",
                                title = title,
                                questions = questions,
                            ),
                        ),
                    )
                }
            }.onFailure { err ->
                onResult(Result.failure(err))
            }
        }
    }

    fun markDreamQuizSetPlayed(setId: String) {
        val uid = activeCloudUid ?: Firebase.auth.currentUser?.uid ?: return
        if (setId.startsWith("local_")) return
        viewModelScope.launch {
            repo.markQuizSetPlayed(setId, uid)
        }
    }

    // --- Live Friend Memory Duel Actions ---

    fun inviteFriendToDuel(chatId: String, guestUid: String, guestName: String) {
        val myUid = activeCloudUid ?: Firebase.auth.currentUser?.uid ?: return
        if (guestUid.isBlank() || guestUid == myUid) return
        if (guestUid in _arenaBlockedUsers.value.keys) {
            showMessage("Unblock $guestName before inviting them to play.")
            return
        }
        val myName = _arenaProfile.value?.displayName ?: Firebase.auth.currentUser?.displayName ?: "Friend"
        viewModelScope.launch {
            repo.createFriendMemoryDuel(
                chatId = chatId,
                hostName = myName,
                guestUid = guestUid,
                guestName = guestName,
            ).onSuccess { duel ->
                _activeFriendDuelId.value = duel.id
                showMessage("Invite sent to $guestName! Waiting for them to accept.")
            }.onFailure { err ->
                showMessage(err.message ?: "Could not send game invite.")
            }
        }
    }

    fun openFriendDuel(duelId: String) {
        _activeFriendDuelId.value = duelId
        ArenaNotificationHelper.cancelDuelReminderNotification(app, duelId)
    }

    fun closeFriendDuel() {
        _activeFriendDuelId.value = null
    }

    fun acceptFriendDuel(duel: FriendMemoryDuel) {
        viewModelScope.launch {
            repo.acceptFriendMemoryDuel(duel.id, duel.hostUid).onFailure { err ->
                showMessage(err.message ?: "Unable to start duel.")
            }
        }
    }

    fun declineFriendDuel(duel: FriendMemoryDuel) {
        viewModelScope.launch {
            repo.declineFriendMemoryDuel(duel.id)
            if (_activeFriendDuelId.value == duel.id) _activeFriendDuelId.value = null
        }
    }

    fun cancelFriendDuel(duel: FriendMemoryDuel) {
        viewModelScope.launch {
            repo.cancelFriendMemoryDuel(duel.id)
                .onSuccess {
                    if (_activeFriendDuelId.value == duel.id) _activeFriendDuelId.value = null
                    showMessage("Duel canceled")
                }
                .onFailure { err -> showMessage(err.message ?: "Could not cancel duel") }
        }
    }

    fun flipFriendDuelCard(duel: FriendMemoryDuel, index: Int) {
        viewModelScope.launch {
            repo.flipFriendDuelCard(duel, index)
        }
    }

    fun resolveFriendDuelPair(duel: FriendMemoryDuel) {
        viewModelScope.launch {
            repo.resolveFriendDuelPair(duel)
        }
    }

    fun setFriendDuelActive(duel: FriendMemoryDuel, active: Boolean) {
        viewModelScope.launch {
            repo.setFriendDuelPresence(duel, active)
        }
    }

    fun remindFriendDuelOpponent(duel: FriendMemoryDuel) {
        val currentUid = activeCloudUid ?: Firebase.auth.currentUser?.uid
        val oppName = if (duel.hostUid == currentUid) duel.guestName else duel.hostName
        viewModelScope.launch {
            repo.remindFriendDuelOpponent(duel)
                .onSuccess { showMessage("Reminded $oppName!") }
                .onFailure { err -> showMessage(err.message ?: "Could not send reminder.") }
        }
    }

    fun endFriendDuelAsDraw(duel: FriendMemoryDuel) {
        viewModelScope.launch {
            repo.endFriendDuelAsDraw(duel)
                .onFailure { err -> showMessage(err.message ?: "Could not end duel.") }
        }
    }

    fun acknowledgeLoungeRules(countryCode: String) {
        val cc = normalizeLoungeCountryCode(countryCode).uppercase()
        if (cc.isBlank()) return
        viewModelScope.launch {
            repo.preferencesStore.setAcknowledgedLoungeCountryCode(cc)
        }
    }

    // --- In-App Update System ---

    fun openAppUpdateModal() {
        _showAppUpdateModal.value = true
    }

    fun dismissAppUpdateModalForLater() {
        val active = _activeAppUpdate.value
        _showAppUpdateModal.value = false
        if (active != null && active.isValidForDelivery() && !active.forceUpdate) {
            val tagKey = active.releaseTag.ifBlank { active.displayVersion() }
            viewModelScope.launch {
                repo.preferencesStore.setUpdateDismissedTag(tagKey)
            }
        }
    }

    fun dismissWhatsNewBanner() {
        _whatsNewVersionLabel.value = null
    }

    fun startAppUpdateDownload() {
        val release = _activeAppUpdate.value ?: return
        if (!release.isValidForDelivery()) {
            showMessage("No valid update package is available right now.")
            return
        }
        val currentState = updateDownloadState.value
        if (currentState is UpdateDownloadState.ReadyToInstall &&
            currentState.versionCode == release.versionCode
        ) {
            installDownloadedAppUpdate()
            return
        }
        AppUpdateDownloadService.startDownload(app, release)
    }

    fun cancelAppUpdateDownload() {
        AppUpdateDownloadService.cancelDownload(app)
    }

    fun retryAppUpdateDownload(failed: UpdateDownloadState.Failed) {
        AppUpdateDownloadService.retryDownload(app, failed)
    }

    fun installDownloadedAppUpdate() {
        val state = updateDownloadState.value
        if (state is UpdateDownloadState.ReadyToInstall) {
            when (AppUpdateInstaller.launchInstall(app, state.apkPath)) {
                InstallLaunchResult.Launched -> {
                    showMessage("Opening Android package installer…")
                }
                InstallLaunchResult.NeedsInstallPermission -> {
                    showMessage("Allow Smilesleep to install updates, then tap Install again.")
                    AppUpdateInstaller.openUnknownAppsSettings(app)
                }
                InstallLaunchResult.InvalidFile -> {
                    viewModelScope.launch {
                        repo.preferencesStore.clearDownloadedUpdate()
                    }
                    AppUpdateDownloadService.resetToIdle()
                    startAppUpdateDownload()
                }
                InstallLaunchResult.Failed -> {
                    val fallbackUrl = _activeAppUpdate.value?.apkUrl.orEmpty()
                    if (!AppUpdateInstaller.openDownloadUrlInBrowser(app, fallbackUrl)) {
                        showMessage("Could not start installer. Please retry.")
                    }
                }
            }
        } else {
            startAppUpdateDownload()
        }
    }

    fun checkForUpdatesManually() {
        viewModelScope.launch {
            val active = _activeAppUpdate.value
            if (active != null && active.isValidForDelivery() &&
                VersionHelper.isNewerThanInstalled(active.versionCode, active.versionName.ifBlank { active.releaseTag })
            ) {
                _showAppUpdateModal.value = true
                return@launch
            }
            val ghRes = GitHubReleasesClient.fetchReleases(app)
            ghRes.onSuccess { list ->
                _githubReleases.value = list
                val latest = list.firstOrNull()
                if (latest != null && VersionHelper.isNewerThanInstalled(latest.versionCode, latest.tagName)) {
                    // Offer direct latest release even if admin hasn't published a custom card yet
                    _activeAppUpdate.value = AppUpdateRelease(
                        id = "gh_${latest.versionCode}",
                        mode = UPDATE_MODE_AUTO,
                        releaseTag = latest.tagName,
                        versionName = latest.tagName,
                        versionCode = latest.versionCode,
                        apkUrl = latest.apkUrl,
                        apkSizeBytes = latest.apkSizeBytes,
                        title = "Smilesleep ${latest.displayVersion()} is available",
                        description = latest.body.ifBlank {
                            "A newer Smilesleep release is available on GitHub with the latest fixes and improvements."
                        },
                        isActive = true,
                    )
                    _showAppUpdateModal.value = true
                } else {
                    showMessage("You're up to date (${VersionHelper.currentInstalledDisplay()}).")
                }
            }.onFailure { err ->
                showMessage(GitHubReleasesClient.friendlyNetworkError(err, app))
            }
        }
    }

    fun fetchGitHubReleasesForAdmin() {
        if (_githubReleasesLoading.value) return
        viewModelScope.launch {
            _githubReleasesLoading.value = true
            _githubReleasesError.value = null
            GitHubReleasesClient.fetchReleases(app, forceRefresh = true)
                .onSuccess { list ->
                    _githubReleases.value = list
                    val active = _activeAppUpdate.value
                    if (active?.mode == UPDATE_MODE_AUTO && !autoUpdateCheckedThisSession) {
                        maybeAutoPublishFromGitHub(active)
                    }
                }
                .onFailure { err ->
                    _githubReleasesError.value = GitHubReleasesClient.friendlyNetworkError(err, app)
                }
            _githubReleasesLoading.value = false
        }
    }

    fun adminSetUpdateMode(mode: String) {
        viewModelScope.launch {
            appUpdateRepo.setUpdateMode(mode)
                .onSuccess { savedMode ->
                    showMessage(
                        if (savedMode == UPDATE_MODE_AUTO) "Auto Update Mode enabled (GitHub + AI)."
                        else "Manual Update Mode enabled.",
                    )
                    if (savedMode == UPDATE_MODE_AUTO) {
                        autoUpdateCheckedThisSession = false
                        maybeAutoPublishFromGitHub(_activeAppUpdate.value)
                    }
                }
                .onFailure { err ->
                    showMessage(err.message ?: "Could not switch update mode.")
                }
        }
    }

    fun adminAiDraftUpdateNotes(
        versionTag: String,
        rawNotes: String,
        onDone: (AppUpdateDraft) -> Unit,
    ) {
        viewModelScope.launch {
            val draft = AppUpdateAiDrafter.draftReleaseNotes(
                groq = groqAgent,
                releaseTag = versionTag,
                rawNotes = rawNotes,
            )
            onDone(draft)
        }
    }

    fun adminPublishAppUpdate(
        mode: String,
        releaseTag: String,
        versionName: String,
        versionCode: Int,
        apkUrl: String,
        apkSizeBytes: Long,
        title: String,
        description: String,
        coverImageUrl: String,
        notices: String,
        forceUpdate: Boolean,
        onDone: (Boolean, String) -> Unit,
    ) {
        viewModelScope.launch {
            appUpdateRepo.publishUpdate(
                mode = mode,
                releaseTag = releaseTag,
                versionName = versionName,
                versionCode = versionCode,
                apkUrl = apkUrl,
                apkSizeBytes = apkSizeBytes,
                title = title,
                description = description,
                coverImageUrl = coverImageUrl,
                notices = notices,
                forceUpdate = forceUpdate,
            ).onSuccess { published ->
                repo.preferencesStore.setUpdateLastAutoPublishedTag(published.releaseTag)
                onDone(true, "Published ${published.displayVersion()} to all users!")
            }.onFailure { err ->
                onDone(false, err.message ?: "Could not publish update.")
            }
        }
    }

    fun adminClearActiveAppUpdate() {
        viewModelScope.launch {
            appUpdateRepo.clearActiveUpdate()
                .onSuccess { showMessage("Active update prompt cleared.") }
                .onFailure { err -> showMessage(err.message ?: "Could not clear update.") }
        }
    }

    fun adminDeleteAppUpdateHistoryItem(updateId: String) {
        viewModelScope.launch {
            appUpdateRepo.deleteHistoryItem(updateId)
                .onSuccess { showMessage("Update record removed.") }
                .onFailure { err -> showMessage(err.message ?: "Could not delete update record.") }
        }
    }

    private fun maybeAutoPublishFromGitHub(currentActive: AppUpdateRelease?) {
        if (autoUpdateCheckedThisSession) return
        autoUpdateCheckedThisSession = true
        viewModelScope.launch {
            val releases = _githubReleases.value.ifEmpty {
                GitHubReleasesClient.fetchReleases(app).getOrNull().orEmpty().also {
                    if (it.isNotEmpty()) _githubReleases.value = it
                }
            }
            val latest = releases.firstOrNull() ?: return@launch
            val prefs = repo.preferencesFlow.first()

            val refCode = currentActive?.versionCode ?: 0
            val refTag = currentActive?.releaseTag.orEmpty()
            val isNewerThanPublished = VersionHelper.isNewerThan(
                candidateCode = latest.versionCode,
                candidateTag = latest.tagName,
                referenceCode = refCode,
                referenceTag = refTag,
            )
            if (!isNewerThanPublished) return@launch

            val draft = AppUpdateAiDrafter.draftReleaseNotes(
                groq = groqAgent,
                releaseTag = latest.tagName,
                rawNotes = latest.body,
            )

            if (_isAdminUser.value && prefs.updateLastAutoPublishedTag != latest.tagName) {
                appUpdateRepo.publishUpdate(
                    mode = UPDATE_MODE_AUTO,
                    releaseTag = latest.tagName,
                    versionName = latest.tagName,
                    versionCode = latest.versionCode,
                    apkUrl = latest.apkUrl,
                    apkSizeBytes = latest.apkSizeBytes,
                    title = draft.title,
                    description = draft.description,
                    coverImageUrl = DEFAULT_UPDATE_COVER_IMAGE_URL,
                    notices = draft.notices,
                    forceUpdate = false,
                ).onSuccess {
                    repo.preferencesStore.setUpdateLastAutoPublishedTag(latest.tagName)
                    showMessage("Auto-published ${latest.displayVersion()} with AI release notes.")
                }
            } else {
                // Non-admin clients still auto-receive the newer GitHub release even if admin hasn't opened the app
                val isNewerThanInstalled = VersionHelper.isNewerThanInstalled(
                    remoteVersionCode = latest.versionCode,
                    remoteVersionName = latest.tagName,
                )
                if (!isNewerThanInstalled) return@launch
                val autoRelease = AppUpdateRelease(
                    id = "auto_${latest.tagName}",
                    mode = UPDATE_MODE_AUTO,
                    releaseTag = latest.tagName,
                    versionName = latest.tagName,
                    versionCode = latest.versionCode,
                    apkUrl = latest.apkUrl,
                    apkSizeBytes = latest.apkSizeBytes,
                    title = draft.title,
                    description = draft.description,
                    coverImageUrl = DEFAULT_UPDATE_COVER_IMAGE_URL,
                    notices = draft.notices,
                    forceUpdate = false,
                )
                _activeAppUpdate.value = autoRelease
                val tagKey = autoRelease.releaseTag.ifBlank { autoRelease.displayVersion() }
                if (prefs.updateLastNotifiedTag != tagKey) {
                    repo.preferencesStore.setUpdateLastNotifiedTag(tagKey)
                    AppUpdateNotificationHelper.postNewUpdateNotification(app, autoRelease)
                }
                if (prefs.updateDismissedTag != tagKey) {
                    _showAppUpdateModal.value = true
                }
            }
        }
    }

    override fun onCleared() {
        stopReciterPreview()
        stopAtmosphereMusic()
        atmosphereMonitorJob?.cancel()
        homeBannersListenerJob?.cancel()
        appUpdateListenerJob?.cancel()
        appUpdateHistoryListenerJob?.cancel()
        arenaOutboxRetryJob?.cancel()
        if (networkCallbackRegistered) {
            runCatching { connectivityManager?.unregisterNetworkCallback(arenaNetworkCallback) }
            networkCallbackRegistered = false
        }
        super.onCleared()
    }

    // --- Sleep Templates (saves sleep type, duration, wake alarms, audio & wake note — excludes checklist tasks) ---
    fun saveSleepTemplate(
        name: String,
        description: String,
        sleepType: String,
        targetMinutes: Int,
        alarmIds: List<Long>,
        alarmLabel: String,
        selectedTrack: TrackEntity?,
        musicVolume: Float,
        ambientLevels: Map<String, Float>,
        wakeNote: String,
    ) {
        val cleanName = name.trim().take(60)
        if (cleanName.isEmpty()) {
            showMessage("Enter a template name.")
            return
        }
        viewModelScope.launch {
            val specs = alarmIds.filter { it > 0L }.distinct().mapNotNull { id ->
                repo.getAlarmById(id)?.let { a ->
                    SleepAlarmSpec(
                        alarmId = a.id,
                        hour = a.hour,
                        minute = a.minute,
                        label = a.label,
                        ringtoneUri = a.ringtoneUri,
                        ringtoneTitle = a.ringtoneTitle,
                        fadeInSeconds = a.fadeInSeconds,
                        snoozeMinutes = a.snoozeMinutes,
                        vibrate = a.vibrate,
                    )
                }
            }
            val current = SleepTemplateCodec.parse(preferences.value.sleepTemplatesJson)
            val entry = SleepTemplate(
                id = "tpl_${System.currentTimeMillis()}",
                name = cleanName,
                description = description.trim().take(180),
                sleepType = if (sleepType == "NAP") "NAP" else "MAIN",
                targetMinutes = targetMinutes.coerceIn(10, 960),
                alarmId = specs.firstOrNull()?.alarmId ?: alarmIds.firstOrNull() ?: 0L,
                alarmLabel = alarmLabel.trim().take(140),
                alarmSpecs = specs,
                trackId = selectedTrack?.id ?: 0L,
                trackUri = selectedTrack?.uri.orEmpty(),
                trackTitle = selectedTrack?.title.orEmpty(),
                trackArtist = selectedTrack?.artist.orEmpty(),
                trackThumbUrl = selectedTrack?.thumbnailUri.orEmpty(),
                trackSourceType = selectedTrack?.sourceType.orEmpty(),
                musicVolume = musicVolume.coerceIn(0f, 1f),
                ambientLevelsJson = encodeMixerLevels(ambientLevels),
                wakeNote = wakeNote.trim().take(300),
                createdAtMs = System.currentTimeMillis(),
            )
            val next = (listOf(entry) + current).take(20)
            repo.preferencesStore.setSleepTemplatesJson(SleepTemplateCodec.encode(next))
            showMessage("Saved setting \"$cleanName\"")
        }
    }

    fun restoreSleepTemplateAlarms(
        template: SleepTemplate,
        onRestoredIds: (List<Long>) -> Unit,
    ) {
        viewModelScope.launch {
            val specs = template.alarmSpecs.ifEmpty {
                val fallback = template.alarmId.takeIf { it > 0L }?.let { repo.getAlarmById(it) }
                if (fallback != null) {
                    listOf(
                        SleepAlarmSpec(
                            alarmId = fallback.id,
                            hour = fallback.hour,
                            minute = fallback.minute,
                            label = fallback.label,
                            ringtoneUri = fallback.ringtoneUri,
                            ringtoneTitle = fallback.ringtoneTitle,
                            fadeInSeconds = fallback.fadeInSeconds,
                            snoozeMinutes = fallback.snoozeMinutes,
                            vibrate = fallback.vibrate,
                        ),
                    )
                } else {
                    emptyList()
                }
            }
            val resolvedIds = mutableListOf<Long>()
            specs.forEach { spec ->
                val existing = if (spec.alarmId > 0L) repo.getAlarmById(spec.alarmId) else null
                if (existing != null) {
                    val updated = existing.copy(
                        hour = spec.hour,
                        minute = spec.minute,
                        label = spec.label,
                        ringtoneUri = spec.ringtoneUri,
                        ringtoneTitle = spec.ringtoneTitle,
                        fadeInSeconds = spec.fadeInSeconds,
                        snoozeMinutes = spec.snoozeMinutes,
                        vibrate = spec.vibrate,
                        isOneShotSleepWake = true,
                        enabled = true,
                    )
                    repo.updateAlarm(updated)
                    AlarmScheduler.scheduleAlarm(app, updated)
                    syncAlarmRecordToCloud(updated)
                    resolvedIds += updated.id
                } else {
                    val created = AlarmEntity(
                        hour = spec.hour,
                        minute = spec.minute,
                        label = spec.label,
                        repeatDaysMask = 0,
                        enabled = true,
                        ringtoneUri = spec.ringtoneUri,
                        ringtoneTitle = spec.ringtoneTitle,
                        fadeInSeconds = spec.fadeInSeconds,
                        snoozeMinutes = spec.snoozeMinutes,
                        vibrate = spec.vibrate,
                        isOneShotSleepWake = true,
                        createdAt = nextUniqueAlarmCreatedAt(),
                    )
                    val newId = repo.upsertAlarm(created)
                    val finalAlarm = created.copy(id = newId)
                    AlarmScheduler.scheduleAlarm(app, finalAlarm)
                    syncAlarmRecordToCloud(finalAlarm)
                    resolvedIds += newId
                }
            }
            onRestoredIds(resolvedIds)
        }
    }

    fun deleteSleepTemplate(templateId: String) {
        viewModelScope.launch {
            val current = SleepTemplateCodec.parse(preferences.value.sleepTemplatesJson)
            val next = current.filterNot { it.id == templateId }
            repo.preferencesStore.setSleepTemplatesJson(SleepTemplateCodec.encode(next))
            showMessage("Template deleted")
        }
    }

    // --- Arena Auto-Responder (4-hour per-sender cooldown) ---
    fun saveAutoResponderSettings(
        enabled: Boolean,
        message: String,
        imageUrl: String,
        onDone: (Boolean, String) -> Unit = { _, _ -> },
    ) {
        val cleanMsg = message.trim().take(500)
        val cleanImg = imageUrl.trim()
        if (enabled && cleanMsg.isEmpty() && cleanImg.isEmpty()) {
            onDone(false, "Add an auto-reply message or image URL.")
            return
        }
        if (cleanImg.isNotEmpty() && !cleanImg.startsWith("https://")) {
            onDone(false, "Image URL must start with https://")
            return
        }
        lastAutoReplySaveMs = System.currentTimeMillis()
        viewModelScope.launch {
            repo.preferencesStore.setAutoReplyConfig(enabled, cleanMsg, cleanImg)
            val currentProf = _arenaProfile.value
            if (currentProf != null) {
                // Optimistically update in-memory profile so UI switch never snaps back during cloud sync
                _arenaProfile.value = currentProf.copy(
                    autoReplyEnabled = enabled,
                    autoReplyText = cleanMsg,
                    autoReplyImageUrl = cleanImg,
                )
                repo.updateMyAutoResponder(enabled, cleanMsg, cleanImg)
                    .onSuccess {
                        lastAutoReplySaveMs = System.currentTimeMillis()
                        showMessage(if (enabled) "Auto-responder enabled" else "Auto-responder turned off")
                        onDone(true, "Saved!")
                    }
                    .onFailure { err ->
                        onDone(false, err.message ?: "Saved locally, cloud sync failed.")
                    }
            } else {
                onDone(true, "Saved locally!")
            }
        }
    }

    private suspend fun maybeSendOfflinePeerAutoReply(
        chatId: String,
        members: List<String>,
        roomTitle: String,
        myUid: String,
    ) {
        if (isRegionalLoungeChatId(chatId) || isEventChatId(chatId) || RoboModerator.isRoboChatId(chatId)) return
        if (!checkCurrentOnlineState()) return
        val peerUid = members.firstOrNull { it != myUid } ?: return
        if (peerUid.isBlank() || RoboModerator.isRoboUid(peerUid)) return
        runCatching {
            val peerProfile = repo.getArenaProfile(peerUid).getOrNull() ?: return@runCatching
            // Strictly only send auto-reply when the recipient is genuinely offline and not suspended
            if (peerProfile.suspended || peerProfile.isOnline() || !peerProfile.autoReplyEnabled) return@runCatching
            val hasContent = peerProfile.autoReplyText.isNotBlank() ||
                peerProfile.autoReplyImageUrl.startsWith("https://")
            if (!hasContent) return@runCatching

            val nowCheck = System.currentTimeMillis()
            val cooldownKey = "in_$peerUid"
            val prefsNow = repo.preferencesFlow.first()
            val cooldownMap = runCatching {
                val obj = org.json.JSONObject(prefsNow.autoReplyCooldownsJson)
                buildMap { obj.keys().forEach { k -> put(k, obj.optLong(k, 0L)) } }
            }.getOrDefault(emptyMap())
            val lastLocal = cooldownMap[cooldownKey] ?: 0L
            val roomMsgs = _roomMessagesByChatId.value[chatId] ?: _cloudArenaMessages.value
            val lastInRoom = roomMsgs
                .filter { it.senderUid == peerUid && it.isAutoReply }
                .maxOfOrNull { it.createdAt } ?: 0L
            val lastAutoAt = maxOf(lastLocal, lastInRoom)
            if (nowCheck - lastAutoAt < AUTO_REPLY_COOLDOWN_MS) return@runCatching

            val arRes = repo.sendPeerAutoReply(
                chatId = chatId,
                memberUids = members,
                roomTitle = roomTitle,
                peerProfile = peerProfile,
            )
            if (arRes.isSuccess) {
                repo.preferencesStore.recordAutoReplySent(cooldownKey, nowCheck)
            }
        }
    }

    // --- Home Server Country Selection & Switcher ---
    private fun parseSwitchTimestamps(json: String, profileList: List<Long>): List<Long> {
        val local = runCatching {
            val arr = org.json.JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val v = arr.optLong(i, 0L)
                    if (v > 0L) add(v)
                }
            }
        }.getOrDefault(emptyList())
        return (local + profileList).distinct().sorted().takeLast(20)
    }

    fun recentWeeklyServerSwitches(nowMs: Long = System.currentTimeMillis()): List<Long> {
        val weekAgo = nowMs - 7L * 24L * 60L * 60L * 1000L
        val all = parseSwitchTimestamps(
            preferences.value.homeServerSwitchTimestampsJson,
            _arenaProfile.value?.homeServerSwitchTimestamps.orEmpty(),
        )
        return all.filter { it >= weekAgo }
    }

    fun serverSwitchAdsWatchedCount(): Int =
        maxOf(
            preferences.value.homeServerSwitchAdsWatched,
            _arenaProfile.value?.homeServerSwitchAdsWatched ?: 0,
        ).coerceIn(0, 3)

    fun recordServerSwitchAdWatched(onUpdated: (Int) -> Unit = {}) {
        viewModelScope.launch {
            val next = (serverSwitchAdsWatchedCount() + 1).coerceIn(0, 3)
            repo.preferencesStore.setHomeServerSwitchAdsWatched(next)
            _arenaProfile.value = _arenaProfile.value?.copy(homeServerSwitchAdsWatched = next)
            if (Firebase.auth.currentUser != null) {
                repo.updateMyServerSwitchAdsWatched(next)
            }
            onUpdated(next)
        }
    }

    fun selectHomeServer(
        countryCode: String,
        isInitialSetup: Boolean,
        onDone: (Boolean, String) -> Unit = { _, _ -> },
    ) {
        val code = normalizeLoungeCountryCode(countryCode).uppercase()
        val prefs = preferences.value
        val profile = _arenaProfile.value
        val existingCode = prefs.homeServerCode.ifBlank { profile?.homeServerCode.orEmpty() }
        val isPro = entitlement.value.isProActive()
        val now = System.currentTimeMillis()
        val recentSwitches = recentWeeklyServerSwitches(now)
        val adsWatched = serverSwitchAdsWatchedCount()

        val normalizedExisting = normalizeLoungeCountryCode(existingCode).uppercase()
        if (!isInitialSetup && existingCode.isNotBlank() && normalizedExisting == code) {
            val countryName = CountryCatalog.nameForCode(code, app)
            _snackbarMessage.value = "Welcome back to your home, $countryName!"
            onDone(true, "SAME_SERVER")
            return
        }

        val proNeedsAds = isPro && recentSwitches.size >= 5
        if (!isInitialSetup && existingCode.isNotBlank() && normalizedExisting != code) {
            if (!isPro || proNeedsAds) {
                if (adsWatched < 3) {
                    val remaining = 3 - adsWatched
                    val prefix = if (proNeedsAds) "All 5 weekly Pro switches used. " else ""
                    onDone(false, "${prefix}Watch $remaining more ad${if (remaining == 1) "" else "s"} ($adsWatched/3) to switch servers.")
                    return
                }
            }
        }

        val updatedSwitches = if (!isInitialSetup && existingCode.isNotBlank() && existingCode != code && isPro && !proNeedsAds) {
            (recentSwitches + now).takeLast(20)
        } else {
            recentSwitches
        }
        val resetAds = if (!isInitialSetup && existingCode.isNotBlank() && existingCode != code && (!isPro || proNeedsAds)) 0 else adsWatched

        viewModelScope.launch {
            repo.preferencesStore.setHomeServerSelection(code, now)
            repo.preferencesStore.setHomeServerSwitchTimestamps(updatedSwitches)
            repo.preferencesStore.setHomeServerSwitchAdsWatched(resetAds)
            // Immediately move Lounge global chat & in-memory profile to the newly chosen server
            repo.setSelectedLoungeCountryCode(code)
            _activeLoungeCountryCode.value = code
            _arenaProfile.value = _arenaProfile.value?.copy(
                homeServerCode = code,
                countryCode = code,
                homeServerJoinedAtMs = now,
                homeServerSwitchTimestamps = updatedSwitches,
                homeServerSwitchAdsWatched = resetAds,
            )
            if (Firebase.auth.currentUser != null) {
                repo.updateMyHomeServer(
                    countryCode = code,
                    joinedAtMs = now,
                    switchTimestamps = updatedSwitches,
                    adsWatched = resetAds,
                )
            }
            // Immediately switch Lounge listener and active room to the newly selected server
            switchLoungeCountry(code)
            ensureCountryCitiesLoaded(code)
            onDone(true, code)
        }
    }

    // --- In-App User Feedback Survey (1 time per account, synced with Firestore) ---
    @Volatile
    private var verifiedSurveyUid: String? = null
    @Volatile
    private var verifiedAccountSurveyDone: Boolean = false

    fun checkSurveyCompletionForUser(uid: String?) {
        if (uid.isNullOrBlank()) {
            verifiedSurveyUid = null
            verifiedAccountSurveyDone = false
            return
        }
        if (verifiedSurveyUid == uid && verifiedAccountSurveyDone) return
        viewModelScope.launch {
            val done = repo.hasUserSubmittedSurvey(uid)
            verifiedSurveyUid = uid
            if (done) {
                verifiedAccountSurveyDone = true
                _showAppSurvey.value = false
                repo.preferencesStore.setSurveyCompleted(true)
            }
        }
    }

    fun recordAppPageVisit(pageKey: String) {
        if (pageKey.isBlank() || pageKey == "home") return
        val prefs = preferences.value
        if (prefs.surveyCompleted || prefs.surveyDismissed || _showAppSurvey.value) return
        if (pageKey in prefs.surveyVisitedPages) return
        val uid = Firebase.auth.currentUser?.uid
        if (uid != null && verifiedSurveyUid == uid && verifiedAccountSurveyDone) return
        viewModelScope.launch {
            if (!uid.isNullOrBlank() && verifiedSurveyUid != uid) {
                val alreadyDone = repo.hasUserSubmittedSurvey(uid)
                verifiedSurveyUid = uid
                if (alreadyDone) {
                    verifiedAccountSurveyDone = true
                    _showAppSurvey.value = false
                    repo.preferencesStore.setSurveyCompleted(true)
                    return@launch
                }
            }
            repo.preferencesStore.recordSurveyVisitedPage(pageKey)
            val total = prefs.surveyVisitedPages.size + 1
            if (total >= 4 && !_showAppSurvey.value && !verifiedAccountSurveyDone) {
                _surveyTriggerContext.value = "visited_${total}_pages"
                _showAppSurvey.value = true
            }
        }
    }

    fun submitAppSurvey(rating: String, note: String, onDone: (Boolean, String) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            val user = Firebase.auth.currentUser
            val prefs = preferences.value
            val ctx = _surveyTriggerContext.value.ifBlank { "in_app_experience" }
            repo.preferencesStore.setSurveyCompleted(true)
            verifiedSurveyUid = user?.uid
            verifiedAccountSurveyDone = true
            _showAppSurvey.value = false
            if (user != null) {
                repo.submitUserSurvey(
                    userName = user.displayName ?: prefs.userDisplayName,
                    userEmail = user.email.orEmpty(),
                    countryCode = prefs.homeServerCode.ifBlank { prefs.preferredCountryCode },
                    rating = rating,
                    note = note,
                    triggerContext = ctx,
                ).onSuccess {
                    showMessage("Thank you for your feedback!")
                    onDone(true, "Thank you for helping improve Smilesleep!")
                }.onFailure { err ->
                    onDone(false, err.message ?: "Saved thank you!")
                }
            } else {
                showMessage("Thank you for your feedback!")
                onDone(true, "Thank you!")
            }
        }
    }

    fun dismissAppSurvey() {
        _showAppSurvey.value = false
        viewModelScope.launch {
            repo.preferencesStore.setSurveyDismissed(true)
        }
    }

    fun adminToggleSurveyReviewed(survey: UserSurveySubmission) {
        viewModelScope.launch {
            repo.markSurveyReviewed(survey.id, !survey.reviewed)
                .onFailure { err -> showMessage(err.message ?: "Could not update survey.") }
        }
    }

    fun adminDeleteSurvey(survey: UserSurveySubmission) {
        viewModelScope.launch {
            repo.deleteUserSurvey(survey.id)
                .onSuccess { showMessage("Survey removed") }
                .onFailure { err -> showMessage(err.message ?: "Could not delete survey.") }
        }
    }

    // --- City Travel ---

    fun ensureCountryCitiesLoaded(countryCode: String, forceRetry: Boolean = false) {
        val code = normalizeLoungeCountryCode(countryCode).uppercase().ifBlank { "US" }
        if (CityTravelCatalog.hasPresetCountry(code)) {
            if (_cityCatalogLoadingCountry.value == code) _cityCatalogLoadingCountry.value = null
            _cityCatalogError.value = null
            return
        }
        val cached = CityTravelCatalog.parseCityCacheMap(preferences.value.travelCitiesCacheJson)[code]
        if (!cached.isNullOrEmpty() && !forceRetry) {
            if (_cityCatalogLoadingCountry.value == code) _cityCatalogLoadingCountry.value = null
            _cityCatalogError.value = null
            return
        }
        if (_cityCatalogLoadingCountry.value == code) return
        _cityCatalogLoadingCountry.value = code
        _cityCatalogError.value = null
        viewModelScope.launch {
            val countryName = CountryCatalog.nameForCode(code, app)
            val res = groqAgent.generateCountryCities(countryName, code)
            res.onSuccess { cities ->
                repo.preferencesStore.cacheCitiesForCountry(code, cities)
                val existingCityMap = CityTravelCatalog.parseCurrentCityByCountry(
                    preferences.value.travelCurrentCityByCountryJson,
                )
                if (existingCityMap[code].isNullOrBlank()) {
                    cities.firstOrNull()?.let { cap ->
                        repo.preferencesStore.setCurrentCityForCountry(code, cap.name)
                    }
                }
                _cityCatalogError.value = null
            }.onFailure { err ->
                _cityCatalogError.value = err.message ?: "Could not generate cities for $countryName."
            }
            if (_cityCatalogLoadingCountry.value == code) {
                _cityCatalogLoadingCountry.value = null
            }
        }
    }

    fun resolveCurrentCityName(countryCode: String, prefs: UserPreferences = preferences.value): String {
        val code = normalizeLoungeCountryCode(countryCode).uppercase().ifBlank { "US" }
        val saved = CityTravelCatalog.parseCurrentCityByCountry(prefs.travelCurrentCityByCountryJson)[code]
        if (!saved.isNullOrBlank()) return saved
        val list = CityTravelCatalog.resolveCitiesForCountry(code, prefs.travelCitiesCacheJson)
        return list.firstOrNull()?.name.orEmpty()
    }

    fun isCityJourneyInProgress(nowMs: Long = System.currentTimeMillis()): Boolean {
        val journey = ActiveCityJourney.fromJsonString(preferences.value.travelActiveJourneyJson) ?: return false
        return !journey.computeSnapshot(nowMs).hasArrived
    }

    fun selectTravelCar(carId: String) {
        if (carId !in preferences.value.travelOwnedCarIds) return
        if (isCityJourneyInProgress()) return
        viewModelScope.launch {
            repo.preferencesStore.setSelectedTravelCarId(carId)
        }
    }

    fun purchaseTravelCar(
        car: TravelCarSpec,
        payViaSmilesleepCard: Boolean,
        paidLabel: String,
        currencyCode: String,
        onDone: (Boolean, String) -> Unit,
    ) {
        if (_travelBusy.value) return
        val prefs = preferences.value
        val activeJourneyInProgress = isCityJourneyInProgress()
        if (car.id in prefs.travelOwnedCarIds) {
            if (!activeJourneyInProgress) {
                viewModelScope.launch { repo.preferencesStore.setSelectedTravelCarId(car.id) }
                onDone(true, "${car.name} is already in your garage!")
            } else {
                onDone(true, "${car.name} is already in your garage (active car locked during trip).")
            }
            return
        }
        val user = Firebase.auth.currentUser
        if (payViaSmilesleepCard && user == null) {
            onDone(false, "Please sign in with Google first.")
            return
        }
        _travelBusy.value = true
        viewModelScope.launch {
            try {
                if (payViaSmilesleepCard) {
                    runCatching { user?.getIdToken(false)?.await() }
                    val spendRes = kotlinx.coroutines.withTimeoutOrNull(35_000L) {
                        walletRepo.spendForTravelPurchase(
                            sperxCost = car.sperxPrice,
                            purchaseTitle = "Car: ${car.name}",
                            currencyCode = currencyCode,
                            paidLabel = paidLabel.ifBlank { "${car.sperxPrice} Sperx" },
                        )
                    }
                    if (spendRes == null) {
                        onDone(false, "Payment verification timed out. Please try again.")
                        return@launch
                    }
                    spendRes.onFailure { err ->
                        onDone(false, err.message ?: "Insufficient Sperx balance.")
                        return@launch
                    }
                }
                repo.preferencesStore.addOwnedTravelCar(car.id, initialFuelPercent = 100.0)
                if (activeJourneyInProgress) {
                    // Restore active journey car as selected while keeping newly bought car in ownedCars + 100% tank
                    ActiveCityJourney.fromJsonString(prefs.travelActiveJourneyJson)?.let { aj ->
                        repo.preferencesStore.setSelectedTravelCarId(aj.carId)
                    }
                }
                onDone(true, "${car.name} unlocked with a full 100% tank!")
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                onDone(false, e.message ?: "Could not complete purchase.")
            } finally {
                _travelBusy.value = false
            }
        }
    }

    fun buyTravelFuel(
        carId: String,
        fuel: TravelFuelSpec,
        percentToAdd: Double,
        onDone: (Boolean, String) -> Unit,
    ) {
        if (_travelBusy.value) return
        val prefs = preferences.value
        val car = CityTravelCatalog.carById(carId)
        if (car == null || carId !in prefs.travelOwnedCarIds) {
            onDone(false, "Select an owned car first.")
            return
        }
        val now = System.currentTimeMillis()
        val activeJourney = ActiveCityJourney.fromJsonString(prefs.travelActiveJourneyJson)
            ?.takeIf { it.carId == carId && !it.computeSnapshot(now).hasArrived }
        val fuelMap = CityTravelCatalog.parseCarFuelMap(prefs.travelCarFuelJson)
        val currentFuel = if (activeJourney != null) {
            activeJourney.computeSnapshot(now).fuelRemainingPct
        } else {
            (fuelMap[carId] ?: 0.0).coerceIn(0.0, 100.0)
        }
        val maxAdd = (100.0 - currentFuel).coerceAtLeast(0.0)
        val safeAdd = percentToAdd.coerceAtLeast(0.0)
        if (safeAdd <= 0.0 || maxAdd <= 0.05) {
            onDone(false, "Your tank is already full!")
            return
        }
        if (safeAdd > maxAdd + 0.05) {
            onDone(false, "Cannot exceed 100% tank capacity (max +${maxAdd.toInt()}%).")
            return
        }
        val user = Firebase.auth.currentUser
        if (user == null) {
            onDone(false, "Please sign in with Google first.")
            return
        }
        val cost = CityTravelCatalog.computeFuelCostSperx(fuel, safeAdd)
        _travelBusy.value = true
        viewModelScope.launch {
            try {
                runCatching { user.getIdToken(false)?.await() }
                val spendRes = kotlinx.coroutines.withTimeoutOrNull(35_000L) {
                    walletRepo.spendForTravelPurchase(
                        sperxCost = cost,
                        purchaseTitle = "${fuel.name} +${kotlin.math.round(safeAdd).toInt()}% (${car.name})",
                        currencyCode = "SPX",
                        paidLabel = "$cost Sperx",
                    )
                }
                if (spendRes == null) {
                    onDone(false, "Verification timed out. Check your internet connection.")
                    return@launch
                }
                spendRes.onFailure { err ->
                    onDone(false, err.message ?: "Insufficient Sperx balance.")
                    return@launch
                }
                val actionNow = System.currentTimeMillis()
                val baseAfterWait = activeJourney?.computeSnapshot(actionNow)?.fuelRemainingPct ?: currentFuel
                val newPct = (baseAfterWait + safeAdd).coerceIn(0.0, 100.0)
                repo.preferencesStore.setCarFuelPercent(carId, newPct)
                if (activeJourney != null) {
                    val updatedJourney = activeJourney.refuelInPlace(safeAdd, actionNow)
                    repo.preferencesStore.setActiveCityJourney(updatedJourney)
                    JourneyArrivalScheduler.syncJourneyAlarm(app, updatedJourney)
                }
                onDone(true, "Added +${kotlin.math.round(safeAdd).toInt()}% ${fuel.name} to ${car.name}!")
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                onDone(false, e.message ?: "Could not buy fuel.")
            } finally {
                _travelBusy.value = false
            }
        }
    }

    fun startCityJourney(
        countryCode: String,
        destination: CitySpec,
        onStarted: (ActiveCityJourney) -> Unit,
        onError: (String) -> Unit,
    ) {
        if (_travelBusy.value) return
        val code = normalizeLoungeCountryCode(countryCode).uppercase().ifBlank { "US" }
        val prefs = preferences.value
        val existingJourney = ActiveCityJourney.fromJsonString(prefs.travelActiveJourneyJson)
        val now = System.currentTimeMillis()
        if (existingJourney != null && !existingJourney.computeSnapshot(now).hasArrived) {
            onError("You already have an active trip to ${existingJourney.toCity}!")
            return
        }
        val cities = CityTravelCatalog.resolveCitiesForCountry(code, prefs.travelCitiesCacheJson)
        val currentCityName = resolveCurrentCityName(code, prefs)
        val fromCity = cities.firstOrNull { it.name.equals(currentCityName, ignoreCase = true) }
            ?: cities.firstOrNull()
        if (fromCity == null) {
            onError("Cities for this country are still loading.")
            return
        }
        if (fromCity.name.equals(destination.name, ignoreCase = true)) {
            onError("You are already in ${destination.name}.")
            return
        }
        val carId = prefs.travelSelectedCarId.takeIf { it in prefs.travelOwnedCarIds }
            ?: prefs.travelOwnedCarIds.firstOrNull()
        val car = carId?.let { CityTravelCatalog.carById(it) }
        if (car == null) {
            onError("Choose or buy a car first.")
            return
        }
        val distanceKm = CityTravelCatalog.roadDistanceKm(fromCity, destination)
        val requiredFuel = CityTravelCatalog.requiredFuelPercent(distanceKm)
        val fuelMap = CityTravelCatalog.parseCarFuelMap(prefs.travelCarFuelJson)
        val currentFuel = (fuelMap[car.id] ?: 0.0).coerceIn(0.0, 100.0)
        val durationMs = CityTravelCatalog.estimatedDurationMs(distanceKm, car.cruisingSpeedKmh)
        val startEmpty = currentFuel <= 0.05
        val journey = ActiveCityJourney(
            id = "trip_${now}_${car.id}",
            countryCode = code,
            fromCity = fromCity.name,
            toCity = destination.name,
            fromLat = fromCity.lat,
            fromLon = fromCity.lon,
            toLat = destination.lat,
            toLon = destination.lon,
            carId = car.id,
            carName = car.name,
            carImageUrl = car.imageUrl,
            cruisingSpeedKmh = car.cruisingSpeedKmh,
            totalDistanceKm = distanceKm,
            fuelUsedPct = requiredFuel,
            startTimeMs = now,
            durationMs = durationMs,
            arrivalNotified = false,
            outOfFuelNotified = false,
            originCityName = fromCity.name,
            originLat = fromCity.lat,
            originLon = fromCity.lon,
            isReturning = false,
            isStopped = startEmpty,
            distanceDoneBeforeSegmentKm = 0.0,
            fuelAtSegmentStartPct = currentFuel,
            fuelUsedBeforeSegmentPct = 0.0,
            segmentStartTimeMs = now,
            stoppedAtMs = if (startEmpty) now else 0L,
        )
        _travelBusy.value = true
        viewModelScope.launch {
            try {
                repo.preferencesStore.setActiveCityJourney(journey)
                JourneyArrivalScheduler.syncJourneyAlarm(app, journey)
                onStarted(journey)
            } finally {
                _travelBusy.value = false
            }
        }
    }

    fun pauseCityJourney() {
        val prefs = preferences.value
        val journey = ActiveCityJourney.fromJsonString(prefs.travelActiveJourneyJson) ?: return
        val now = System.currentTimeMillis()
        val snap = journey.computeSnapshot(now)
        if (snap.hasArrived || journey.isStopped) return
        val paused = journey.pauseAt(now)
        viewModelScope.launch {
            repo.preferencesStore.setCarFuelPercent(journey.carId, paused.fuelAtSegmentStartPct)
            repo.preferencesStore.setActiveCityJourney(paused)
            JourneyArrivalScheduler.cancelArrival(app)
        }
    }

    fun resumeCityJourney(onError: (String) -> Unit = {}) {
        val prefs = preferences.value
        val journey = ActiveCityJourney.fromJsonString(prefs.travelActiveJourneyJson) ?: return
        val now = System.currentTimeMillis()
        val snap = journey.computeSnapshot(now)
        if (snap.hasArrived) {
            checkAndFinalizeArrivedJourney()
            return
        }
        val fuelMap = CityTravelCatalog.parseCarFuelMap(prefs.travelCarFuelJson)
        val liveFuel = kotlin.math.max(snap.fuelRemainingPct, fuelMap[journey.carId] ?: 0.0)
        if (liveFuel <= 0.05) {
            onError("Your tank is empty! Refuel first to continue.")
            return
        }
        val resumed = journey.copy(fuelAtSegmentStartPct = liveFuel).resumeAt(now)
        viewModelScope.launch {
            repo.preferencesStore.setActiveCityJourney(resumed)
            JourneyArrivalScheduler.syncJourneyAlarm(app, resumed)
        }
    }

    fun returnCityJourney() {
        val prefs = preferences.value
        val journey = ActiveCityJourney.fromJsonString(prefs.travelActiveJourneyJson) ?: return
        if (journey.isReturning) return
        val now = System.currentTimeMillis()
        val snap = journey.computeSnapshot(now)
        if (snap.hasArrived) {
            checkAndFinalizeArrivedJourney()
            return
        }
        val reversed = journey.reverseToOriginAt(now)
        viewModelScope.launch {
            repo.preferencesStore.setCarFuelPercent(reversed.carId, reversed.fuelAtSegmentStartPct)
            repo.preferencesStore.setActiveCityJourney(reversed)
            JourneyArrivalScheduler.syncJourneyAlarm(app, reversed)
        }
    }

    fun checkAndFinalizeArrivedJourney() {
        val prefs = preferences.value
        val journey = ActiveCityJourney.fromJsonString(prefs.travelActiveJourneyJson) ?: return
        val now = System.currentTimeMillis()
        val snap = journey.computeSnapshot(now)
        if (snap.hasArrived) {
            viewModelScope.launch {
                repo.preferencesStore.setCurrentCityForCountry(journey.countryCode, journey.toCity)
                repo.preferencesStore.setCarFuelPercent(journey.carId, snap.fuelRemainingPct)
                if (!journey.arrivalNotified) {
                    JourneyArrivalScheduler.postArrivalNotification(app, journey)
                    repo.insertNotification(
                        AppNotificationEntity(
                            title = if (journey.isReturning) "Returned to ${journey.toCity}!" else "You arrived in ${journey.toCity}!",
                            body = "${journey.fromCity} → ${journey.toCity} in ${journey.carName} is complete.",
                            type = "CITY_TRAVEL",
                            targetScreen = NotificationTarget.HOME.name,
                        ),
                    )
                }
                _cityTravelArrivalBanner.value = journey
                repo.preferencesStore.setActiveCityJourney(null)
                JourneyArrivalScheduler.cancelArrival(app)
            }
        } else if (snap.hasRunOutOfFuel && !journey.isStopped) {
            viewModelScope.launch {
                val pausedOut = journey.pauseAt(now).copy(
                    fuelAtSegmentStartPct = 0.0,
                    outOfFuelNotified = true,
                )
                repo.preferencesStore.setCarFuelPercent(journey.carId, 0.0)
                repo.preferencesStore.setActiveCityJourney(pausedOut)
                if (!journey.outOfFuelNotified) {
                    JourneyArrivalScheduler.postOutOfFuelNotification(app, pausedOut)
                    repo.insertNotification(
                        AppNotificationEntity(
                            title = "${journey.carName} ran out of fuel",
                            body = "Your car stopped on the road to ${journey.toCity}. Open City Travel to refuel.",
                            type = "CITY_TRAVEL",
                            targetScreen = NotificationTarget.HOME.name,
                        ),
                    )
                }
                JourneyArrivalScheduler.cancelArrival(app)
            }
        }
    }

    fun dismissCityTravelArrivalBanner() {
        _cityTravelArrivalBanner.value = null
    }

    private companion object {
        const val URL_ATMOSPHERE_MORNING_MUSIC =
            "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqIALdZeSynNtYA69iCpvsOgex5GBwqaLl01uZ"
        const val URL_ATMOSPHERE_NIGHT_MUSIC =
            "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqNDwG6mAr4FwgSu2jPvp5IXYLyRmxBEH0KZ6U"
    }
}

