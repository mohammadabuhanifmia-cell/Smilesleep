package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Switch
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.window.Dialog
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.ui.text.input.PasswordVisualTransformation
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.data.ARENA_EVENT_CATEGORIES
import com.example.data.AdminMessageSearchHit
import com.example.data.AdminSecurityConfig
import com.example.data.AiEventDraft
import com.example.data.AiStoryDraft
import com.example.data.ArenaCloudWallpaper
import com.example.data.ArenaCosmeticCategory
import com.example.data.ArenaCosmeticItem
import com.example.data.ArenaEventBanner
import com.example.data.ArenaSafetyReport
import com.example.data.ArenaUserProfile
import com.example.data.BugReport
import com.example.data.CloudExploreTrack
import com.example.data.CreditTopUpOrder
import com.example.data.HomeBanner
import com.example.data.MusicRecommendation
import com.example.data.SleepStory
import com.example.data.firebase.FirestoreExploreRepository
import com.example.data.firebase.GoogleAuthHelper
import com.example.ui.AdminStoryUiState
import com.example.ui.AdminUploadUiState
import com.example.ui.ExploreUiState
import com.example.ui.YouTubeFetchUiState
import com.example.ui.components.AnimatedCosmeticImage
import com.example.ui.components.ArenaLayeredProfileHeader
import com.example.ui.components.CosmeticMediaSupport
import com.example.ui.components.PaymentProviderLogoBadge
import com.example.ui.components.ShimmerSkeletonBox
import com.example.ui.components.TrackArtworkThumb
import com.example.ui.components.decodeBase64Image
import com.example.ui.theme.SmileTheme
import kotlinx.coroutines.launch
import com.example.util.FormatUtils
import com.example.util.PaymentBadgeSpec
import com.example.util.SubscriptionPricingHelper
import com.example.update.AppUpdateDraft
import com.example.update.AppUpdateRelease
import com.example.update.GitHubReleaseInfo

private val PUBLISH_CATEGORIES = FirestoreExploreRepository.ALLOWED_CATEGORIES
private val STORY_CATEGORIES = FirestoreExploreRepository.ALLOWED_STORY_CATEGORIES

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminScreen(
    currentUserEmail: String?,
    isAdminUser: Boolean,
    exploreState: ExploreUiState,
    cloudStories: List<SleepStory>,
    allRecommendations: List<MusicRecommendation> = emptyList(),
    allBugReports: List<BugReport> = emptyList(),
    allSafetyReports: List<ArenaSafetyReport> = emptyList(),
    allCreditOrders: List<CreditTopUpOrder> = emptyList(),
    arenaEvents: List<ArenaEventBanner> = emptyList(),
    arenaCosmetics: List<ArenaCosmeticItem> = emptyList(),
    homeBanners: List<HomeBanner> = emptyList(),
    adminUploadState: AdminUploadUiState,
    adminStoryState: AdminStoryUiState,
    ytState: YouTubeFetchUiState,
    onLookupYouTube: (String) -> Unit,
    onClearYouTube: () -> Unit,
    onPublishTrack: (title: String, artist: String, category: String, audioUrl: String, thumbnailUrl: String?, durationMinutes: Int) -> Unit,
    onDeleteExploreTrack: (CloudExploreTrack) -> Unit,
    onPlayExploreTrack: (CloudExploreTrack) -> Unit,
    onPublishStory: (title: String, subtitle: String, body: String, category: String, authorName: String, coverImageUrl: String?, readMinutes: Int) -> Unit,
    onDeleteStory: (SleepStory) -> Unit,
    onClearStoryState: () -> Unit,
    onAiDraftStory: (topic: String, onDone: (Result<AiStoryDraft>) -> Unit) -> Unit = { _, cb -> cb(Result.failure(Exception("AI drafting unavailable."))) },
    onAiDraftEvent: (topic: String, onDone: (Result<AiEventDraft>) -> Unit) -> Unit = { _, cb -> cb(Result.failure(Exception("AI drafting unavailable."))) },
    onApproveRecommendation: (MusicRecommendation) -> Unit = {},
    onDeclineRecommendation: (MusicRecommendation) -> Unit = {},
    onDeleteRecommendation: (MusicRecommendation) -> Unit = {},
    onReviewBugReport: (BugReport, String) -> Unit = { _, _ -> },
    onDeleteBugReport: (BugReport) -> Unit = {},
    onDismissSafetyReport: (ArenaSafetyReport) -> Unit = {},
    onSuspendReportedUser: (targetUid: String, targetName: String, reason: String, reportId: String) -> Unit = { _, _, _, _ -> },
    suspendedProfiles: List<ArenaUserProfile> = emptyList(),
    onReviveSuspendedUser: (targetUid: String, targetName: String) -> Unit = { _, _ -> },
    onApproveUnblockRequest: (ArenaSafetyReport) -> Unit = {},
    onApproveCreditOrder: (CreditTopUpOrder) -> Unit = {},
    onDeclineCreditOrder: (CreditTopUpOrder) -> Unit = {},
    onDeleteCreditOrder: (CreditTopUpOrder) -> Unit = {},
    onPublishArenaEvent: (title: String, subtitle: String, category: String, rewardLabel: String, coverImageUrl: String?, onDone: (Boolean, String) -> Unit) -> Unit = { _, _, _, _, _, cb -> cb(false, "Unavailable") },
    onDeleteArenaEvent: (ArenaEventBanner) -> Unit = {},
    onPublishArenaCosmetic: (title: String, categoryId: String, imageUrl: String, sperxPrice: Int, onDone: (Boolean, String) -> Unit) -> Unit = { _, _, _, _, cb -> cb(false, "Unavailable") },
    onUpdateArenaCosmetic: (itemId: String, title: String, categoryId: String, imageUrl: String, sperxPrice: Int, onDone: (Boolean, String) -> Unit) -> Unit = { _, _, _, _, _, cb -> cb(false, "Unavailable") },
    onDeleteArenaCosmetic: (ArenaCosmeticItem) -> Unit = {},
    onPublishHomeBanner: (title: String, content: String, imageUrl: String, buttonText: String, actionRoute: String, onDone: (Boolean, String) -> Unit) -> Unit = { _, _, _, _, _, cb -> cb(false, "Unavailable") },
    onUpdateHomeBanner: (bannerId: String, title: String, content: String, imageUrl: String, buttonText: String, actionRoute: String, onDone: (Boolean, String) -> Unit) -> Unit = { _, _, _, _, _, _, cb -> cb(false, "Unavailable") },
    onDeleteHomeBanner: (HomeBanner) -> Unit = {},
    onRefreshExplore: () -> Unit,
    onClearUploadState: () -> Unit,
    activeAppUpdate: AppUpdateRelease? = null,
    appUpdateHistory: List<AppUpdateRelease> = emptyList(),
    githubReleases: List<GitHubReleaseInfo> = emptyList(),
    githubReleasesLoading: Boolean = false,
    githubReleasesError: String? = null,
    onFetchGitHubReleases: () -> Unit = {},
    onSetUpdateMode: (String) -> Unit = {},
    onAiDraftUpdateNotes: (tag: String, rawBody: String, onDone: (AppUpdateDraft) -> Unit) -> Unit = { _, _, _ -> },
    onPublishAppUpdate: (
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
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, cb -> cb(false, "Unavailable") },
    onClearActiveAppUpdate: () -> Unit = {},
    onDeleteAppUpdateHistoryItem: (String) -> Unit = {},
    isPrimaryAdmin: Boolean = false,
    adminSecurityConfig: AdminSecurityConfig = AdminSecurityConfig(),
    adminUnlockLoading: Boolean = false,
    adminUnlockError: String? = null,
    onUnlockAdminWithPassword: (password: String, onDone: (Boolean, String) -> Unit) -> Unit = { _, cb -> cb(false, "Unavailable") },
    onClearAdminUnlockError: () -> Unit = {},
    onSaveAdminUnlockPassword: (password: String, onDone: (Boolean, String) -> Unit) -> Unit = { _, cb -> cb(false, "Unavailable") },
    onClearAdminUnlockPassword: (onDone: (Boolean, String) -> Unit) -> Unit = { cb -> cb(false, "Unavailable") },
    arenaWallpapers: List<ArenaCloudWallpaper> = emptyList(),
    onPublishWallpaper: (title: String, imageUrl: String, isProOnly: Boolean, onDone: (Boolean, String) -> Unit) -> Unit = { _, _, _, cb -> cb(false, "Unavailable") },
    onToggleWallpaperPro: (wallpaper: ArenaCloudWallpaper, isProOnly: Boolean, onDone: (Boolean, String) -> Unit) -> Unit = { _, _, cb -> cb(false, "Unavailable") },
    onDeleteWallpaper: (wallpaper: ArenaCloudWallpaper, onDone: (Boolean, String) -> Unit) -> Unit = { _, cb -> cb(false, "Unavailable") },
    adminMessageSearchResults: List<AdminMessageSearchHit> = emptyList(),
    adminMessageSearchLoading: Boolean = false,
    onSearchAdminMessages: (String) -> Unit = {},
    onDeleteAnyAdminMessage: (AdminMessageSearchHit) -> Unit = {},
    userSurveys: List<com.example.data.UserSurveySubmission> = emptyList(),
    onToggleSurveyReviewed: (surveyId: String, reviewed: Boolean) -> Unit = { _, _ -> },
    onDeleteSurvey: (surveyId: String) -> Unit = {},
    allUtilityRecommendations: List<com.example.smartcontrols.UtilityRecommendation> = emptyList(),
    onReviewUtilityRecommendation: (com.example.smartcontrols.UtilityRecommendation, String, String?) -> Unit = { _, _, _ -> },
    onDeleteUtilityRecommendation: (com.example.smartcontrols.UtilityRecommendation) -> Unit = {},
    advertisements: List<com.example.ads.AppAdvertisement> = emptyList(),
    onPublishAd: (String, String, String, String, String, Boolean, String, String, (Boolean, String) -> Unit) -> Unit = { _, _, _, _, _, _, _, _, cb -> cb(false, "Unavailable") },
    onUpdateAd: (String, String, String, String, String, String, Boolean, String, String, (Boolean, String) -> Unit) -> Unit = { _, _, _, _, _, _, _, _, _, cb -> cb(false, "Unavailable") },
    onToggleAdActive: (com.example.ads.AppAdvertisement, Boolean) -> Unit = { _, _ -> },
    onDeleteAd: (com.example.ads.AppAdvertisement) -> Unit = {},
    roboBroadcasts: List<com.example.data.RoboBroadcast> = emptyList(),
    onPublishRoboBroadcast: (
        message: String,
        imageUrl: String,
        tag: String,
        buttons: List<com.example.data.RoboActionButton>,
        audienceType: String,
        targetCountryCode: String,
        onDone: (Boolean, String) -> Unit,
    ) -> Unit = { _, _, _, _, _, _, cb -> cb(false, "Unavailable") },
    onDeleteRoboBroadcast: (com.example.data.RoboBroadcast) -> Unit = {},
    adminTargetedNotifications: List<com.example.data.AdminTargetedNotification> = emptyList(),
    arenaDirectory: List<com.example.data.ArenaDirectoryMember> = emptyList(),
    onPublishTargetedNotification: (
        title: String,
        message: String,
        imageUrl: String,
        audienceType: String,
        targetUid: String,
        targetDisplayName: String,
        targetCountryCode: String,
        onDone: (Boolean, String) -> Unit,
    ) -> Unit = { _, _, _, _, _, _, _, cb -> cb(false, "Unavailable") },
    onDeleteTargetedNotification: (com.example.data.AdminTargetedNotification) -> Unit = {},
    paymentControls: com.example.data.PaymentControlFlags = com.example.data.PaymentControlFlags(),
    onUpdatePaymentControls: (onlineEnabled: Boolean, localEnabled: Boolean) -> Unit = { _, _ -> },
    onDismiss: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary

    var activeSection by remember { mutableIntStateOf(0) } // 0=Account, 1=Overview, 2=Home, ..., 11=Wallpapers, 12=Messages, 13=Updates, 14=Surveys, 15=Manage
    val pendingReqCount = remember(allRecommendations) { allRecommendations.count { it.status == "pending" } }
    val pendingBugCount = remember(allBugReports) { allBugReports.count { it.status == "pending" } }
    val pendingOrderCount = remember(allCreditOrders) { allCreditOrders.count { it.status == "pending" } }
    val safetyReportCount = allSafetyReports.size
    val unreviewedSurveyCount = remember(userSurveys) { userSurveys.count { !it.reviewed } }
    val pendingUtilityCount = remember(allUtilityRecommendations) {
        allUtilityRecommendations.count { it.status == "pending" }
    }
    var trackToDelete by remember { mutableStateOf<CloudExploreTrack?>(null) }
    var storyToDelete by remember { mutableStateOf<SleepStory?>(null) }

    BackHandler { onDismiss() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (!isAdminUser) {
            var passwordInput by remember { mutableStateOf("") }
            var unlockSuccessHint by remember { mutableStateOf<String?>(null) }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 460.dp)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = smile.cardSurface,
                    border = BorderStroke(1.dp, smile.divider),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(smile.blueSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(34.dp),
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "Admin Access",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Sign in as the primary admin (${GoogleAuthHelper.PRIMARY_ADMIN_EMAIL}) or unlock this account using your Admin Access Password.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = smile.mutedPill,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Signed in as: ${currentUserEmail ?: "Not signed in"}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                        if (!currentUserEmail.isNullOrBlank()) {
                            Spacer(Modifier.height(14.dp))
                            OutlinedTextField(
                                value = passwordInput,
                                onValueChange = {
                                    passwordInput = it
                                    if (adminUnlockError != null) onClearAdminUnlockError()
                                    if (unlockSuccessHint != null) unlockSuccessHint = null
                                },
                                label = { Text("Admin Access Password") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_unlock_password_input"),
                            )
                            if (!adminUnlockError.isNullOrBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = adminUnlockError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    textAlign = TextAlign.Center,
                                )
                            }
                            if (!unlockSuccessHint.isNullOrBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = unlockSuccessHint.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = smile.successIcon,
                                    textAlign = TextAlign.Center,
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    if (passwordInput.isNotBlank()) {
                                        onUnlockAdminWithPassword(passwordInput) { ok, msg ->
                                            if (ok) {
                                                passwordInput = ""
                                                unlockSuccessHint = msg
                                            }
                                        }
                                    }
                                },
                                enabled = !adminUnlockLoading && passwordInput.isNotBlank(),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("admin_unlock_submit_button"),
                            ) {
                                if (adminUnlockLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                    )
                                } else {
                                    Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Unlock Admin Studio", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Text("Back to Settings", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = smile.mutedPill,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { onDismiss() }
                            .testTag("admin_back_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Close Admin Studio",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Admin Studio",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = smile.successIcon,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Firebase Cloud Secured",
                                style = MaterialTheme.typography.bodySmall,
                                color = smile.successIcon,
                            )
                        }
                    }
                    IconButton(onClick = onRefreshExplore) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh cloud list", tint = primary)
                    }
                }

                // Horizontally scrollable section bar (zero wrapping/truncation)
                val tabs = listOf(
                    "Account",
                    "Overview",
                    "Home",
                    "Audio",
                    "Nightly",
                    if (pendingReqCount > 0) "Requests ($pendingReqCount)" else "Requests",
                    if (pendingBugCount > 0) "Bugs ($pendingBugCount)" else "Bugs",
                    if (pendingOrderCount > 0) "Orders ($pendingOrderCount)" else "Orders",
                    if (safetyReportCount > 0) "Reports ($safetyReportCount)" else "Reports",
                    "Arena",
                    "Cosmetics",
                    "Wallpapers",
                    "Messages",
                    "Updates",
                    if (unreviewedSurveyCount > 0) "Surveys ($unreviewedSurveyCount)" else "Surveys",
                    "Manage",
                    if (pendingUtilityCount > 0) "Utilities ($pendingUtilityCount)" else "Utilities",
                    if (advertisements.isNotEmpty()) "Ads (${advertisements.count { it.active }})" else "Ads",
                    "Robo",
                    "Push",
                )
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(tabs) { idx, label ->
                        val selected = activeSection == idx
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) primary else smile.mutedPill,
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { activeSection = idx }
                                .testTag("admin_tab_$idx"),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                when (activeSection) {
                    0 -> AdminAccountSection(
                        currentUserEmail = currentUserEmail,
                        isPrimaryAdmin = isPrimaryAdmin,
                        config = adminSecurityConfig,
                        onSavePassword = onSaveAdminUnlockPassword,
                        onClearPassword = onClearAdminUnlockPassword,
                    )

                    1 -> AdminOverviewSection(
                        currentUserEmail = currentUserEmail,
                        exploreState = exploreState,
                        storyCount = cloudStories.size,
                        paymentControls = paymentControls,
                        onUpdatePaymentControls = onUpdatePaymentControls,
                        onGoAdd = { activeSection = 3 },
                        onGoNightly = { activeSection = 4 },
                        onGoManage = { activeSection = 15 },
                    )

                    2 -> AdminHomeBannersSection(
                        banners = homeBanners,
                        onPublish = onPublishHomeBanner,
                        onUpdate = onUpdateHomeBanner,
                        onDelete = onDeleteHomeBanner,
                    )

                    3 -> AdminPublishSection(
                        adminUploadState = adminUploadState,
                        ytState = ytState,
                        onLookupYouTube = onLookupYouTube,
                        onClearYouTube = onClearYouTube,
                        onPublishTrack = onPublishTrack,
                        onClearUploadState = onClearUploadState,
                    )

                    4 -> AdminNightlySection(
                        cloudStories = cloudStories,
                        adminStoryState = adminStoryState,
                        onPublishStory = onPublishStory,
                        onAiDraftStory = onAiDraftStory,
                        onDeleteRequest = { storyToDelete = it },
                        onClearStoryState = onClearStoryState,
                    )

                    5 -> AdminRequestsSection(
                        recommendations = allRecommendations,
                        onApprove = onApproveRecommendation,
                        onDecline = onDeclineRecommendation,
                        onDelete = onDeleteRecommendation,
                    )

                    6 -> AdminBugsSection(
                        reports = allBugReports,
                        onReview = onReviewBugReport,
                        onDelete = onDeleteBugReport,
                    )

                    7 -> AdminOrdersSection(
                        orders = allCreditOrders,
                        onApprove = onApproveCreditOrder,
                        onDecline = onDeclineCreditOrder,
                        onDelete = onDeleteCreditOrder,
                    )

                    8 -> AdminSafetyReportsSection(
                        reports = allSafetyReports,
                        suspendedProfiles = suspendedProfiles,
                        onDismissReport = onDismissSafetyReport,
                        onSuspendUser = onSuspendReportedUser,
                        onReviveUser = onReviveSuspendedUser,
                        onApproveUnblockRequest = onApproveUnblockRequest,
                    )

                    9 -> AdminArenaEventsSection(
                        events = arenaEvents,
                        onPublish = onPublishArenaEvent,
                        onAiDraftEvent = onAiDraftEvent,
                        onDelete = onDeleteArenaEvent,
                    )

                    10 -> AdminArenaCosmeticsSection(
                        cosmetics = arenaCosmetics,
                        onPublish = onPublishArenaCosmetic,
                        onUpdate = onUpdateArenaCosmetic,
                        onDelete = onDeleteArenaCosmetic,
                    )

                    11 -> AdminWallpapersSection(
                        wallpapers = arenaWallpapers,
                        onPublish = onPublishWallpaper,
                        onTogglePro = onToggleWallpaperPro,
                        onDelete = onDeleteWallpaper,
                    )

                    12 -> AdminMessagesSearchSection(
                        results = adminMessageSearchResults,
                        loading = adminMessageSearchLoading,
                        onSearch = onSearchAdminMessages,
                        onDeleteMessage = onDeleteAnyAdminMessage,
                    )

                    13 -> AdminUpdatesSection(
                        activeUpdate = activeAppUpdate,
                        updateHistory = appUpdateHistory,
                        githubReleases = githubReleases,
                        githubLoading = githubReleasesLoading,
                        githubError = githubReleasesError,
                        onFetchGitHubReleases = onFetchGitHubReleases,
                        onSetMode = onSetUpdateMode,
                        onAiDraftNotes = onAiDraftUpdateNotes,
                        onPublishUpdate = onPublishAppUpdate,
                        onClearActiveUpdate = onClearActiveAppUpdate,
                        onDeleteHistoryItem = onDeleteAppUpdateHistoryItem,
                    )

                    14 -> AdminSurveysSection(
                        surveys = userSurveys,
                        onToggleReviewed = onToggleSurveyReviewed,
                        onDelete = onDeleteSurvey,
                    )

                    15 -> AdminManageSection(
                        exploreState = exploreState,
                        onPlay = onPlayExploreTrack,
                        onDeleteRequest = { trackToDelete = it },
                        onGoAdd = { activeSection = 3 },
                    )

                    16 -> AdminUtilityRequestsSection(
                        requests = allUtilityRecommendations,
                        onReview = onReviewUtilityRecommendation,
                        onDelete = onDeleteUtilityRecommendation,
                    )

                    17 -> AdminAdvertisementsSection(
                        advertisements = advertisements,
                        onPublishAd = onPublishAd,
                        onUpdateAd = onUpdateAd,
                        onToggleAdActive = onToggleAdActive,
                        onDeleteAd = onDeleteAd,
                    )

                    18 -> AdminRoboSection(
                        broadcasts = roboBroadcasts,
                        onPublish = onPublishRoboBroadcast,
                        onDelete = onDeleteRoboBroadcast,
                    )

                    19 -> AdminPushNotificationsSection(
                        notifications = adminTargetedNotifications,
                        directoryMembers = arenaDirectory,
                        onPublish = onPublishTargetedNotification,
                        onDelete = onDeleteTargetedNotification,
                    )
                }
            }
        }
    }

    trackToDelete?.let { track ->
        AlertDialog(
            onDismissRequest = { trackToDelete = null },
            title = { Text("Remove Track from Explore?") },
            text = { Text("Delete \"${track.title}\" from the cloud catalog? Users won't see it in Explore anymore.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteExploreTrack(track)
                        trackToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { trackToDelete = null }) { Text("Cancel") }
            },
        )
    }

    storyToDelete?.let { story ->
        AlertDialog(
            onDismissRequest = { storyToDelete = null },
            title = { Text("Remove Nightly Read?") },
            text = { Text("Delete \"${story.title}\" from Nightly Reads? Listeners won't see this post anymore.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteStory(story)
                        storyToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { storyToDelete = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun AdminOverviewSection(
    currentUserEmail: String?,
    exploreState: ExploreUiState,
    storyCount: Int,
    paymentControls: com.example.data.PaymentControlFlags,
    onUpdatePaymentControls: (onlineEnabled: Boolean, localEnabled: Boolean) -> Unit,
    onGoAdd: () -> Unit,
    onGoNightly: () -> Unit,
    onGoManage: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val mono = com.example.ui.components.rememberMonoPalette()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AdminStatTile(
                    icon = Icons.Rounded.MusicNote,
                    label = "Audio Tracks",
                    value = "${exploreState.stats.trackCount}",
                    bg = mono.pill,
                    fg = mono.ink,
                    modifier = Modifier.weight(1f),
                )
                AdminStatTile(
                    icon = Icons.Rounded.AutoStories,
                    label = "Nightly Reads",
                    value = "$storyCount",
                    bg = smile.successSoft,
                    fg = smile.successIcon,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = smile.cardSurface,
                border = BorderStroke(1.dp, smile.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Cloud Studio Status",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Backend: Firebase Firestore (Zero APK secrets)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Admin: ${currentUserEmail ?: GoogleAuthHelper.PRIMARY_ADMIN_EMAIL}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Status: ${if (exploreState.stats.isConnected) "Connected & live" else "Check connection"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (exploreState.stats.isConnected) smile.successIcon else smile.coralIcon,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onGoAdd,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add Song", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = onGoNightly,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = smile.successIcon),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.AutoStories, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("New Post", fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onGoManage,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Manage Audio Library (${exploreState.tracks.size})", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Text(
                text = "Payment Controls",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = mono.muted,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp),
            )
        }
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = mono.card,
                border = BorderStroke(1.dp, mono.divider),
                modifier = Modifier.fillMaxWidth().testTag("admin_payment_controls_card"),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Control which checkout methods appear active across the entire app. Changes sync live via Firestore.",
                        style = MaterialTheme.typography.bodySmall,
                        color = mono.muted,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Online Payment",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = mono.ink,
                            )
                            Text(
                                text = if (paymentControls.onlinePaymentEnabled) "Active for Visa, Mastercard & online cards" else "Disabled across all payment screens",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (paymentControls.onlinePaymentEnabled) Color(0xFF16A34A) else Color(0xFFDC2626),
                            )
                        }
                        Switch(
                            checked = paymentControls.onlinePaymentEnabled,
                            onCheckedChange = { enabled ->
                                onUpdatePaymentControls(enabled, paymentControls.localPaymentEnabled)
                            },
                            colors = com.example.ui.components.monoSwitchColors(mono),
                            modifier = Modifier.testTag("admin_toggle_online_payment"),
                        )
                    }
                    HorizontalDivider(color = mono.divider)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Local Payment",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = mono.ink,
                            )
                            Text(
                                text = if (paymentControls.localPaymentEnabled) "Active for bKash, Nagad, Rocket & regional rails" else "Disabled across all payment screens",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (paymentControls.localPaymentEnabled) Color(0xFF16A34A) else Color(0xFFDC2626),
                            )
                        }
                        Switch(
                            checked = paymentControls.localPaymentEnabled,
                            onCheckedChange = { enabled ->
                                onUpdatePaymentControls(paymentControls.onlinePaymentEnabled, enabled)
                            },
                            colors = com.example.ui.components.monoSwitchColors(mono),
                            modifier = Modifier.testTag("admin_toggle_local_payment"),
                        )
                    }
                    HorizontalDivider(color = mono.divider)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = mono.pill,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = mono.ink,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Smilesleep Credit Card",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = mono.ink,
                                )
                                Text(
                                    text = "Always enabled and cannot be turned off",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mono.muted,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFF16A34A).copy(alpha = 0.14f),
                            ) {
                                Text(
                                    text = "ALWAYS ON",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
                                    color = Color(0xFF16A34A),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
        item {
            Text(
                text = "Studio Modules",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp),
            )
        }
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = smile.cardSurface,
                border = BorderStroke(1.dp, smile.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ModuleStatusRow("Realtime Explore Sync", "Active", smile.successSoft, smile.successIcon)
                    HorizontalDivider(color = smile.divider)
                    ModuleStatusRow("Nightly Reads & Notifications", "Active", smile.successSoft, smile.successIcon)
                    HorizontalDivider(color = smile.divider)
                    ModuleStatusRow("YouTube Metadata Lookup", "Active", smile.successSoft, smile.successIcon)
                    HorizontalDivider(color = smile.divider)
                    ModuleStatusRow("Google Admin Protection", "Enforced", smile.successSoft, smile.successIcon)
                    HorizontalDivider(color = smile.divider)
                    ModuleStatusRow("Zero Private Keys in APK", "Safe to share", mono.pill, mono.ink)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminPublishSection(
    adminUploadState: AdminUploadUiState,
    ytState: YouTubeFetchUiState,
    onLookupYouTube: (String) -> Unit,
    onClearYouTube: () -> Unit,
    onPublishTrack: (title: String, artist: String, category: String, audioUrl: String, thumbnailUrl: String?, durationMinutes: Int) -> Unit,
    onClearUploadState: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary

    var title by remember { mutableStateOf("") }
    var artist by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(PUBLISH_CATEGORIES.first()) }
    var ytUrlInput by remember { mutableStateOf("") }
    var audioUrl by remember { mutableStateOf("") }
    var thumbnailUrl by remember { mutableStateOf("") }
    var durationMinutesInput by remember { mutableStateOf("") }

    val canPublish = !adminUploadState.isPublishing &&
        title.trim().isNotEmpty() &&
        FirestoreExploreRepository.isValidHttpsUrl(audioUrl) &&
        (thumbnailUrl.isBlank() || FirestoreExploreRepository.isValidHttpsUrl(thumbnailUrl))

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (adminUploadState.isPublishing || adminUploadState.error != null || adminUploadState.publishedTrack != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = when {
                        adminUploadState.error != null -> smile.alertBg
                        adminUploadState.publishedTrack != null -> smile.successSoft
                        else -> smile.blueSoft
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (adminUploadState.isPublishing) {
                            CircularProgressIndicator(strokeWidth = 2.5.dp, modifier = Modifier.size(20.dp))
                        } else {
                            Icon(
                                imageVector = if (adminUploadState.error != null) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = if (adminUploadState.error != null) smile.coralIcon else smile.successIcon,
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = adminUploadState.error
                                ?: adminUploadState.publishedTrack?.let { "Published \"${it.title}\" to Explore!" }
                                ?: adminUploadState.statusText,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        if (!adminUploadState.isPublishing) {
                            TextButton(onClick = onClearUploadState) { Text("Dismiss") }
                        }
                    }
                }
            }
        }

        // Optional YouTube metadata autofill
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = smile.cardSurface,
                border = BorderStroke(1.dp, smile.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "1. Optional: Auto-Fill from YouTube Link",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    OutlinedTextField(
                        value = ytUrlInput,
                        onValueChange = { ytUrlInput = it },
                        label = { Text("YouTube Video URL") },
                        placeholder = { Text("https://youtu.be/...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = { onLookupYouTube(ytUrlInput) },
                        enabled = !ytState.isLoading && ytUrlInput.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (ytState.isLoading) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        } else {
                            Text("Fetch Title & Thumbnail")
                        }
                    }
                    ytState.error?.let { err ->
                        Text(err, style = MaterialTheme.typography.bodySmall, color = smile.coralIcon)
                    }
                    ytState.preview?.let { meta ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = smile.blueSoft,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AsyncImage(
                                    model = meta.thumbnailUrl,
                                    contentDescription = meta.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(meta.title, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(meta.authorName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                TextButton(onClick = {
                                    title = meta.title
                                    artist = meta.authorName
                                    thumbnailUrl = meta.thumbnailUrl
                                }) { Text("Use") }
                            }
                        }
                    }
                }
            }
        }

        // Song Details Form
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = smile.cardSurface,
                border = BorderStroke(1.dp, smile.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "2. Track Link & Details",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = smile.infoBg,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.Top) {
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = smile.infoBadge, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Upload your MP3/M4A file on UploadThing's dashboard (or Archive.org / Cloudflare R2), then paste its public https:// file link below. No secret API keys are stored in the APK.",
                                style = MaterialTheme.typography.labelSmall,
                                color = smile.infoText,
                            )
                        }
                    }
                    OutlinedTextField(
                        value = audioUrl,
                        onValueChange = { audioUrl = it },
                        label = { Text("Public Audio URL (https://...)") },
                        placeholder = { Text("https://...ufs.sh/f/...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_audio_url_input"),
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Song Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_title_input"),
                    )
                    OutlinedTextField(
                        value = artist,
                        onValueChange = { artist = it },
                        label = { Text("Artist / Creator") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = thumbnailUrl,
                            onValueChange = { thumbnailUrl = it },
                            label = { Text("Cover URL (optional)") },
                            placeholder = { Text("https://...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = durationMinutesInput,
                            onValueChange = { s -> durationMinutesInput = s.filter { it.isDigit() }.take(4) },
                            label = { Text("Min") },
                            placeholder = { Text("15") },
                            singleLine = true,
                            modifier = Modifier.width(80.dp),
                        )
                    }
                    Text("Category", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        PUBLISH_CATEGORIES.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat) },
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    Button(
                        onClick = {
                            onPublishTrack(
                                title.trim(),
                                artist.trim().ifBlank { "Smilesleep" },
                                category,
                                audioUrl.trim(),
                                thumbnailUrl.trim().takeIf { it.isNotBlank() },
                                durationMinutesInput.toIntOrNull() ?: 0,
                            )
                            onClearYouTube()
                            title = ""
                            artist = ""
                            audioUrl = ""
                            thumbnailUrl = ""
                            durationMinutesInput = ""
                            ytUrlInput = ""
                        },
                        enabled = canPublish,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("admin_publish_button"),
                    ) {
                        Icon(Icons.Rounded.CloudDone, contentDescription = null, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (adminUploadState.isPublishing) "Publishing…" else "Publish to Explore",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminNightlySection(
    cloudStories: List<SleepStory>,
    adminStoryState: AdminStoryUiState,
    onPublishStory: (title: String, subtitle: String, body: String, category: String, authorName: String, coverImageUrl: String?, readMinutes: Int) -> Unit,
    onAiDraftStory: (topic: String, onDone: (Result<AiStoryDraft>) -> Unit) -> Unit,
    onDeleteRequest: (SleepStory) -> Unit,
    onClearStoryState: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary

    var title by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var authorName by remember { mutableStateOf("Ismail Mohammed") }
    var readMinutesInput by remember { mutableStateOf("3") }
    var coverImageUrl by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(STORY_CATEGORIES.first()) }
    var body by remember { mutableStateOf("") }
    var aiTopic by remember { mutableStateOf("") }
    var aiGenerating by remember { mutableStateOf(false) }
    var aiFeedback by remember { mutableStateOf<String?>(null) }

    val hasValidCoverUrl = coverImageUrl.isNotBlank() && FirestoreExploreRepository.isValidHttpsUrl(coverImageUrl)
    val canPublish = !adminStoryState.isPublishing &&
        title.trim().isNotEmpty() &&
        subtitle.trim().isNotEmpty() &&
        body.trim().length >= 20 &&
        (coverImageUrl.isBlank() || hasValidCoverUrl)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (adminStoryState.isPublishing || adminStoryState.error != null || adminStoryState.publishedStory != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = when {
                        adminStoryState.error != null -> smile.alertBg
                        adminStoryState.publishedStory != null -> smile.successSoft
                        else -> smile.blueSoft
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (adminStoryState.isPublishing) {
                            CircularProgressIndicator(strokeWidth = 2.5.dp, modifier = Modifier.size(20.dp))
                        } else {
                            Icon(
                                imageVector = if (adminStoryState.error != null) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = if (adminStoryState.error != null) smile.coralIcon else smile.successIcon,
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = adminStoryState.error
                                ?: adminStoryState.publishedStory?.let { "Published \"${it.title}\" & notified listeners!" }
                                ?: adminStoryState.statusText,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        if (!adminStoryState.isPublishing) {
                            TextButton(onClick = onClearStoryState) { Text("Dismiss") }
                        }
                    }
                }
            }
        }

        // Composer Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = smile.cardSurface,
                border = BorderStroke(1.dp, smile.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AutoStories,
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Publish a Nightly Read",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = smile.infoBg,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.Top) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = smile.infoBadge, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "When you publish a guide, story, or tip, signed-in Smilesleep listeners automatically get a gentle notification that opens it in Nightly Reads.",
                                style = MaterialTheme.typography.labelSmall,
                                color = smile.infoText,
                            )
                        }
                    }

                    // AI Auto-Fill Helper
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = smile.blueSoft.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, primary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = primary, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Auto-Fill with AI",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = primary,
                                )
                            }
                            OutlinedTextField(
                                value = aiTopic,
                                onValueChange = { aiTopic = it; aiFeedback = null },
                                placeholder = { Text("Topic idea (e.g. Gratitude before sleep)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("admin_story_ai_topic"),
                            )
                            Button(
                                onClick = {
                                    aiGenerating = true
                                    aiFeedback = null
                                    onAiDraftStory(aiTopic) { res ->
                                        aiGenerating = false
                                        res.onSuccess { draft ->
                                            if (draft.title.isNotBlank()) title = draft.title
                                            if (draft.subtitle.isNotBlank()) subtitle = draft.subtitle
                                            if (draft.body.isNotBlank()) body = draft.body
                                            category = draft.category
                                            readMinutesInput = draft.readMinutes.toString()
                                            aiFeedback = "Draft ready! Review and tap Publish below."
                                        }.onFailure { err ->
                                            aiFeedback = err.message ?: "Could not generate draft."
                                        }
                                    }
                                },
                                enabled = !aiGenerating,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_story_ai_fill_button"),
                            ) {
                                if (aiGenerating) {
                                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Writing draft…", maxLines = 1, softWrap = false)
                                } else {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Fill Story Fields with AI", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                }
                            }
                            aiFeedback?.let { msg ->
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (msg.startsWith("Draft ready")) smile.successIcon else smile.coralIcon,
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Headline Title") },
                        placeholder = { Text("e.g., 5-Minute Rain Wind-Down Ritual") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_story_title_input"),
                    )
                    OutlinedTextField(
                        value = subtitle,
                        onValueChange = { subtitle = it },
                        label = { Text("Short Hook / Summary") },
                        placeholder = { Text("One calm sentence that invites people to read") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("admin_story_subtitle_input"),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = authorName,
                            onValueChange = { authorName = it },
                            label = { Text("Author") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = readMinutesInput,
                            onValueChange = { s -> readMinutesInput = s.filter { it.isDigit() }.take(2) },
                            label = { Text("Min") },
                            placeholder = { Text("3") },
                            singleLine = true,
                            modifier = Modifier.width(80.dp),
                        )
                    }
                    OutlinedTextField(
                        value = coverImageUrl,
                        onValueChange = { coverImageUrl = it },
                        label = { Text("Cover Image URL (optional https://)") },
                        placeholder = { Text("https://images.unsplash.com/...") },
                        singleLine = true,
                        isError = coverImageUrl.isNotBlank() && !hasValidCoverUrl,
                        supportingText = if (coverImageUrl.isNotBlank() && !hasValidCoverUrl) {
                            { Text("Enter a valid https:// image link or leave blank for built-in art.") }
                        } else null,
                        modifier = Modifier.fillMaxWidth().testTag("admin_story_image_url_input"),
                    )

                    if (hasValidCoverUrl) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(148.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(smile.mutedPill),
                        ) {
                            AsyncImage(
                                model = coverImageUrl.trim(),
                                contentDescription = "Cover image preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.Black.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp),
                            ) {
                                Text(
                                    text = "Live Preview",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }

                    Text("Category", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        STORY_CATEGORIES.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat) },
                            )
                        }
                    }

                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("Full Story / Guide Body") },
                        placeholder = { Text("Write calm paragraphs separated by blank lines…") },
                        minLines = 5,
                        maxLines = 12,
                        modifier = Modifier.fillMaxWidth().testTag("admin_story_body_input"),
                    )

                    Spacer(Modifier.height(2.dp))

                    Button(
                        onClick = {
                            onPublishStory(
                                title.trim(),
                                subtitle.trim(),
                                body.trim(),
                                category,
                                authorName.trim().ifBlank { "Ismail Mohammed" },
                                coverImageUrl.trim().takeIf { it.isNotBlank() },
                                (readMinutesInput.toIntOrNull() ?: 3).coerceIn(1, 30),
                            )
                            title = ""
                            subtitle = ""
                            coverImageUrl = ""
                            body = ""
                            readMinutesInput = "3"
                        },
                        enabled = canPublish,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("admin_publish_story_button"),
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (adminStoryState.isPublishing) "Publishing…" else "Publish & Notify Listeners",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        // Published cloud stories list
        item {
            Text(
                text = "Published Nightly Reads (${cloudStories.size})",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp),
            )
        }

        if (cloudStories.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = smile.cardSurface,
                    border = BorderStroke(1.dp, smile.divider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "No Nightly posts yet",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Publish your first real story or sleep guide above to share it live and notify signed-in listeners.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        } else {
            items(cloudStories, key = { it.id }) { story ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = smile.cardSurface,
                    border = BorderStroke(1.dp, smile.divider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (!story.coverImageUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = story.coverImageUrl,
                                contentDescription = story.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(smile.mutedPill),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(smile.blueSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoStories,
                                    contentDescription = null,
                                    tint = primary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = story.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${story.category} • ${story.readMinutes} min • ${story.authorName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(onClick = { onDeleteRequest(story) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete Nightly post",
                                tint = smile.coralIcon,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminManageSection(
    exploreState: ExploreUiState,
    onPlay: (CloudExploreTrack) -> Unit,
    onDeleteRequest: (CloudExploreTrack) -> Unit,
    onGoAdd: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary

    if (exploreState.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    if (exploreState.tracks.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("No Explore tracks yet", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                Spacer(Modifier.height(6.dp))
                Text("Add your first track to share it live with all Smilesleep listeners.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                Spacer(Modifier.height(14.dp))
                Button(onClick = onGoAdd, shape = RoundedCornerShape(50)) {
                    Text("Add First Song", fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(exploreState.tracks, key = { it.id }) { track ->
            val entity = remember(track) { track.toPlayableTrackEntity() }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = smile.cardSurface,
                border = BorderStroke(1.dp, smile.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TrackArtworkThumb(track = entity, size = 48.dp, cornerRadius = 12.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(track.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = "${track.artist} • ${track.category}${if (track.durationMs > 0) " • ${FormatUtils.formatDurationMs(track.durationMs)}" else ""}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = { onPlay(track) }) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Preview track", tint = primary)
                    }
                    IconButton(onClick = { onDeleteRequest(track) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete track", tint = smile.coralIcon)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminStatTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier,
) {
    val smile = SmileTheme.colors
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = smile.cardSurface,
        border = BorderStroke(1.dp, smile.divider),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(bg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ModuleStatusRow(title: String, badge: String, bg: Color, fg: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Surface(shape = RoundedCornerShape(50), color = bg) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = fg,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminRequestsSection(
    recommendations: List<MusicRecommendation>,
    onApprove: (MusicRecommendation) -> Unit,
    onDecline: (MusicRecommendation) -> Unit,
    onDelete: (MusicRecommendation) -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val context = LocalContext.current

    if (recommendations.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(smile.blueSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LibraryMusic,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(30.dp),
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "No Music Recommendations Yet",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "When listeners submit songs, sleep sounds, ringtones, or YouTube links from Explore, they will appear here for approval.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(recommendations, key = { it.id }) { rec ->
            val (badgeText, badgeBg, badgeFg) = when (rec.status.lowercase()) {
                "approved" -> Triple("Approved", smile.successSoft, smile.successIcon)
                "declined" -> Triple("Declined", smile.mutedPill, MaterialTheme.colorScheme.onSurfaceVariant)
                else -> Triple("Pending", smile.amberSoft, smile.amberIcon)
            }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = smile.cardSurface,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (rec.status == "pending") primary.copy(alpha = 0.3f) else smile.divider,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = rec.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Surface(shape = RoundedCornerShape(50), color = badgeBg) {
                                    Text(
                                        text = badgeText,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = badgeFg,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${rec.kind} • Suggested by ${rec.submittedByName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onDelete(rec) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete recommendation",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    if (!rec.note.isNullOrBlank()) {
                        Text(
                            text = rec.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    if (!rec.mediaUrl.isNullOrBlank() && FirestoreExploreRepository.isValidHttpsUrl(rec.mediaUrl)) {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(rec.mediaUrl)).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(intent)
                                }
                            },
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.height(40.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Open Link",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }

                    if (rec.status == "pending") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = { onApprove(rec) },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = smile.successIcon),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                            ) {
                                Icon(Icons.Rounded.ThumbUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Approve & Thank",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                            OutlinedButton(
                                onClick = { onDecline(rec) },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.height(44.dp),
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = null, tint = smile.coralIcon, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Decline",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = smile.coralIcon,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminBugsSection(
    reports: List<BugReport>,
    onReview: (BugReport, String) -> Unit,
    onDelete: (BugReport) -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    var previewBitmap by remember { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column {
                Text(
                    text = "User Bug Reports",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Review issues submitted from Settings, approve or mark them fixed, and automatically notify reporters.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (reports.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = smile.cardSurface,
                    border = BorderStroke(1.dp, smile.divider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(smile.coralSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BugReport,
                                contentDescription = null,
                                tint = smile.coralIcon,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "No bug reports yet",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "When users report a technical issue or suggestion from Settings → Found a Bug?, it will appear here with their name and screenshot.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }

        items(reports, key = { it.id }) { report ->
            val importanceColors = when (report.importance) {
                "Very Important" -> smile.coralSoft to smile.coralIcon
                "High" -> smile.amberSoft to smile.amberIcon
                "Normal" -> smile.blueSoft to primary
                else -> smile.mutedPill to MaterialTheme.colorScheme.onSurfaceVariant
            }
            val statusColors = when (report.status) {
                "approved" -> Triple(smile.blueSoft, primary, "Approved")
                "fixed" -> Triple(smile.successSoft, smile.successIcon, "Fixed")
                "declined" -> Triple(smile.coralSoft, smile.coralIcon, "Declined")
                else -> Triple(smile.amberSoft, smile.amberIcon, "Pending")
            }
            val screenshotBitmap = remember(report.screenshotBase64) {
                report.screenshotBase64?.takeIf { it.isNotBlank() }?.let { decodeBase64Image(it) }
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = smile.cardSurface,
                border = BorderStroke(
                    1.dp,
                    if (report.status == "pending" && report.importance == "Very Important") {
                        smile.coralIcon.copy(alpha = 0.45f)
                    } else {
                        smile.divider
                    },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_bug_card_${report.id}"),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = report.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Surface(shape = RoundedCornerShape(50), color = importanceColors.first) {
                                    Text(
                                        text = report.importance,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = importanceColors.second,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                                Surface(shape = RoundedCornerShape(50), color = statusColors.first) {
                                    Text(
                                        text = statusColors.third,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = statusColors.second,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "${report.category} • By ${report.submittedByName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onDelete(report) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete bug report",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Text(
                        text = report.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    if (!report.recommendedSolution.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = smile.blueSoft.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "Suggested Solution",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = primary,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = report.recommendedSolution,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    if (screenshotBitmap != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Attached Screenshot (tap to zoom)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, smile.divider),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { previewBitmap = screenshotBitmap },
                            ) {
                                Image(
                                    bitmap = screenshotBitmap,
                                    contentDescription = "User bug screenshot",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }

                    when (report.status) {
                        "pending" -> {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = { onReview(report, "approved") },
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(containerColor = primary),
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Icon(Icons.Rounded.ThumbUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Approve & Notify",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                                Button(
                                    onClick = { onReview(report, "fixed") },
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(containerColor = smile.successIcon),
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Mark Fixed",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onReview(report, "declined") },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = null, tint = smile.coralIcon, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "Decline",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = smile.coralIcon,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }

                        "approved" -> {
                            Button(
                                onClick = { onReview(report, "fixed") },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = smile.successIcon),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                            ) {
                                Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Mark Fixed & Notify Reporter",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    previewBitmap?.let { bmp ->
        Dialog(onDismissRequest = { previewBitmap = null }) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = smile.cardSurface,
                border = BorderStroke(1.dp, smile.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Bug Screenshot Preview",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { previewBitmap = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close preview")
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Image(
                        bitmap = bmp,
                        contentDescription = "Zoomed bug screenshot",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(380.dp)
                            .clip(RoundedCornerShape(14.dp)),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminOrdersSection(
    orders: List<CreditTopUpOrder>,
    onApprove: (CreditTopUpOrder) -> Unit,
    onDecline: (CreditTopUpOrder) -> Unit,
    onDelete: (CreditTopUpOrder) -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column {
                Text(
                    text = "AI Credit Pack Orders (+100)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Verify payment TrxID before approving. Approving atomically credits +100 AI credits to the user's account.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (orders.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = smile.cardSurface,
                    border = BorderStroke(1.dp, smile.divider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(smile.blueSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ShoppingBag,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "No credit top-up orders yet",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "When Pro members buy +100 AI credits and submit their payment TrxID, orders appear here for verification.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }

        items(orders, key = { it.id }) { order ->
            val (badgeBg, badgeFg, badgeLabel) = when (order.status.lowercase()) {
                "approved" -> Triple(smile.successSoft, smile.successIcon, "Credited")
                "declined" -> Triple(smile.coralSoft, smile.coralIcon, "Declined")
                else -> Triple(smile.amberSoft, smile.amberIcon, "Pending")
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = smile.cardSurface,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (order.status == "pending") primary.copy(alpha = 0.35f) else smile.divider,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_order_card_${order.id}"),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "+${order.creditsRequested} AI Credits • ${order.amountLabel}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Surface(shape = RoundedCornerShape(50), color = badgeBg) {
                                    Text(
                                        text = badgeLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = badgeFg,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "By ${order.submittedByName} • Country: ${order.countryCode}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onDelete(order) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete order",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val methodLower = order.paymentMethod.lowercase()
                        val badgeSpec = SubscriptionPricingHelper
                            .pricingFor(order.countryCode)
                            .acceptedBadges
                            .firstOrNull {
                                methodLower.contains(it.label.lowercase()) || methodLower.contains(it.id.lowercase())
                            } ?: PaymentBadgeSpec(
                            id = when {
                                "bkash" in methodLower -> "bkash"
                                "nagad" in methodLower -> "nagad"
                                "rocket" in methodLower -> "rocket"
                                "upi" in methodLower -> "upi"
                                "easypaisa" in methodLower -> "easypaisa"
                                "google" in methodLower || "g pay" in methodLower -> "gpay"
                                else -> "visa"
                            },
                            label = order.paymentMethod,
                            bgHex = 0xFF147CE5,
                            fgHex = 0xFFFFFFFF,
                        )
                        PaymentProviderLogoBadge(badge = badgeSpec)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = smile.mutedPill,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = "TrxID: ${order.transactionRef}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            )
                        }
                    }

                    if (order.status == "pending") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = { onApprove(order) },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = smile.successIcon),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("admin_approve_order_${order.id}"),
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Approve +100 Credits",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                            OutlinedButton(
                                onClick = { onDecline(order) },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.height(48.dp),
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = null, tint = smile.coralIcon, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Decline",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = smile.coralIcon,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminArenaEventsSection(
    events: List<ArenaEventBanner>,
    onPublish: (title: String, subtitle: String, category: String, rewardLabel: String, coverImageUrl: String?, onDone: (Boolean, String) -> Unit) -> Unit,
    onAiDraftEvent: (topic: String, onDone: (Result<AiEventDraft>) -> Unit) -> Unit,
    onDelete: (ArenaEventBanner) -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary

    var title by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(ARENA_EVENT_CATEGORIES.first()) }
    var rewardLabel by remember { mutableStateOf("+50 XP") }
    var coverImageUrl by remember { mutableStateOf("") }
    var aiTopic by remember { mutableStateOf("") }
    var aiGenerating by remember { mutableStateOf(false) }
    var isPublishing by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var statusIsError by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, smile.divider),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = primary.copy(alpha = 0.14f),
                            modifier = Modifier.size(38.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Publish Arena Event Banner",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Shown in the Chat Arena carousel for all users",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // AI Auto-Fill Event Helper
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = smile.blueSoft.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, primary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = primary, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Auto-Fill Event with AI",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = primary,
                                )
                            }
                            OutlinedTextField(
                                value = aiTopic,
                                onValueChange = { aiTopic = it; statusMessage = null },
                                placeholder = { Text("Event idea (e.g. 7-night phone-free sleep)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("admin_event_ai_topic"),
                            )
                            Button(
                                onClick = {
                                    aiGenerating = true
                                    statusMessage = null
                                    onAiDraftEvent(aiTopic) { res ->
                                        aiGenerating = false
                                        res.onSuccess { draft ->
                                            if (draft.title.isNotBlank()) title = draft.title
                                            if (draft.subtitle.isNotBlank()) subtitle = draft.subtitle
                                            selectedCategory = draft.category
                                            rewardLabel = draft.rewardLabel
                                            statusIsError = false
                                            statusMessage = "AI filled event fields! Review and tap Publish."
                                        }.onFailure { err ->
                                            statusIsError = true
                                            statusMessage = err.message ?: "Could not generate event draft."
                                        }
                                    }
                                },
                                enabled = !aiGenerating,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_event_ai_fill_button"),
                            ) {
                                if (aiGenerating) {
                                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Drafting event…", maxLines = 1, softWrap = false)
                                } else {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Fill Event Fields with AI", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it; statusMessage = null },
                        label = { Text("Event Title (e.g. 7-Day Sleep Wind-Down)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_arena_title_input"),
                    )
                    Spacer(Modifier.height(10.dp))

                    OutlinedTextField(
                        value = subtitle,
                        onValueChange = { subtitle = it; statusMessage = null },
                        label = { Text("Short Description / Goal") },
                        maxLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_arena_subtitle_input"),
                    )
                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = rewardLabel,
                            onValueChange = { rewardLabel = it },
                            label = { Text("Reward Badge") },
                            placeholder = { Text("+50 XP") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_arena_reward_input"),
                        )
                        OutlinedTextField(
                            value = coverImageUrl,
                            onValueChange = { coverImageUrl = it },
                            label = { Text("Cover URL (optional)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1.4f)
                                .testTag("admin_arena_cover_input"),
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Category",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ARENA_EVENT_CATEGORIES.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = {
                                    Text(
                                        text = cat,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                },
                                modifier = Modifier.height(48.dp),
                            )
                        }
                    }

                    statusMessage?.let { msg ->
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = (if (statusIsError) smile.coralIcon else smile.successIcon).copy(alpha = 0.12f),
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = if (statusIsError) smile.coralIcon else smile.successIcon,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = {
                            if (title.isBlank()) {
                                statusIsError = true
                                statusMessage = "Please enter an event title."
                                return@Button
                            }
                            isPublishing = true
                            statusMessage = null
                            onPublish(
                                title.trim(),
                                subtitle.trim().ifEmpty { "Join friends in the Sleep Arena!" },
                                selectedCategory,
                                rewardLabel.trim().ifEmpty { "+50 XP" },
                                coverImageUrl.trim().takeIf { it.isNotEmpty() },
                            ) { ok, msg ->
                                isPublishing = false
                                statusIsError = !ok
                                statusMessage = msg
                                if (ok) {
                                    title = ""
                                    subtitle = ""
                                    coverImageUrl = ""
                                }
                            }
                        },
                        enabled = !isPublishing,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_publish_arena_event_button"),
                    ) {
                        if (isPublishing) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                        } else {
                            Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            text = if (isPublishing) "Publishing…" else "Publish Arena Event",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Live Arena Events (${events.size})",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        if (events.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, smile.divider),
                ) {
                    Text(
                        text = "No Arena events published yet. Add one above and it appears live in the Chat Arena carousel.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        } else {
            items(events, key = { it.id }) { event ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, smile.divider),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (!event.coverImageUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = event.coverImageUrl,
                                contentDescription = event.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                            )
                        } else {
                            Image(
                                painter = painterResource(R.drawable.img_arena_challenge),
                                contentDescription = event.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = primary.copy(alpha = 0.14f),
                                ) {
                                    Text(
                                        text = event.category,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = smile.successIcon.copy(alpha = 0.14f),
                                ) {
                                    Text(
                                        text = event.rewardLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = smile.successIcon,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = event.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = event.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = { onDelete(event) },
                            modifier = Modifier.testTag("admin_delete_arena_event_${event.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete event",
                                tint = smile.coralIcon,
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminArenaCosmeticsSection(
    cosmetics: List<ArenaCosmeticItem>,
    onPublish: (title: String, categoryId: String, imageUrl: String, sperxPrice: Int, onDone: (Boolean, String) -> Unit) -> Unit,
    onUpdate: (itemId: String, title: String, categoryId: String, imageUrl: String, sperxPrice: Int, onDone: (Boolean, String) -> Unit) -> Unit,
    onDelete: (ArenaCosmeticItem) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary

    var editingItem by remember { mutableStateOf<ArenaCosmeticItem?>(null) }
    var title by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(ArenaCosmeticCategory.AVATAR_DECORATION) }
    var imageUrl by remember { mutableStateOf("") }
    var uploadedDataUri by remember { mutableStateOf<String?>(null) }
    var uploadedSummary by remember { mutableStateOf<String?>(null) }
    var isReadingFile by remember { mutableStateOf(false) }
    var sperxPriceText by remember { mutableStateOf("0") }
    var isPublishing by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var statusIsError by remember { mutableStateOf(false) }

    // Mix & Match Sandbox Preview Studio (combine all 4 cosmetic slots together)
    var showMixStudio by remember { mutableStateOf(false) }
    var mixNameplateId by remember { mutableStateOf<String?>(null) }
    var mixDesignId by remember { mutableStateOf<String?>(null) }
    var mixDecorationId by remember { mutableStateOf<String?>(null) }
    var mixEffectId by remember { mutableStateOf<String?>(null) }

    // Zero-permission raw file picker — preserves APNG (acTL), Animated WebP, and GIF frames untouched
    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        isReadingFile = true
        statusMessage = null
        scope.launch {
            val res = CosmeticMediaSupport.readRawCosmeticAsDataUri(context, uri)
            isReadingFile = false
            res.onSuccess { (dataUri, summary) ->
                uploadedDataUri = dataUri
                uploadedSummary = summary
                imageUrl = ""
                statusIsError = false
                statusMessage = "Ready: $summary"
            }.onFailure { err ->
                statusIsError = true
                statusMessage = err.message ?: "Could not read selected file."
            }
        }
    }

    val activeSource = uploadedDataUri ?: imageUrl.trim()
    val cleanPreviewUrl = activeSource.takeIf { CosmeticMediaSupport.isValidCosmeticSource(it) }
    val categoryHint = when (selectedCategory) {
        ArenaCosmeticCategory.NAMEPLATE -> "Previewing as a Nameplate banner behind the member name"
        ArenaCosmeticCategory.PROFILE_DESIGN -> "Previewing as the Profile Card background artwork"
        ArenaCosmeticCategory.AVATAR_DECORATION -> "Previewing as an animated frame around the avatar circle"
        ArenaCosmeticCategory.PROFILE_EFFECT -> "Previewing as a full-card animated overlay effect"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Collapsible Mix & Match Preview Studio
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = smile.blueSoft.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, primary.copy(alpha = 0.28f)),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showMixStudio = !showMixStudio }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = primary)
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Mix & Match Preview Studio",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            )
                            Text(
                                text = "Test any combination of published Nameplate + Design + Decoration + Effect",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = if (showMixStudio) "Hide" else "Open",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = primary,
                        )
                    }
                    if (showMixStudio) {
                        val npUrl = cosmetics.firstOrNull { it.id == mixNameplateId }?.imageUrl
                        val pdUrl = cosmetics.firstOrNull { it.id == mixDesignId }?.imageUrl
                        val adUrl = cosmetics.firstOrNull { it.id == mixDecorationId }?.imageUrl
                        val peUrl = cosmetics.firstOrNull { it.id == mixEffectId }?.imageUrl
                        ArenaLayeredProfileHeader(
                            displayName = "Showcase Member",
                            handle = "preview_studio",
                            avatarBase64 = null,
                            isPro = true,
                            ringStyleId = "classic",
                            animStyleId = "none",
                            nameplateUrl = npUrl,
                            profileDesignUrl = pdUrl,
                            avatarDecorationUrl = adUrl,
                            profileEffectUrl = peUrl,
                            avatarSize = 76.dp,
                            badgeNote = "Combined Studio Preview",
                        )
                        ArenaCosmeticCategory.entries.forEach { cat ->
                            val itemsInCat = cosmetics.filter { it.parsedCategory == cat }
                            val selectedId = when (cat) {
                                ArenaCosmeticCategory.NAMEPLATE -> mixNameplateId
                                ArenaCosmeticCategory.PROFILE_DESIGN -> mixDesignId
                                ArenaCosmeticCategory.AVATAR_DECORATION -> mixDecorationId
                                ArenaCosmeticCategory.PROFILE_EFFECT -> mixEffectId
                            }
                            Text(
                                text = cat.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                item {
                                    FilterChip(
                                        selected = selectedId == null,
                                        onClick = {
                                            when (cat) {
                                                ArenaCosmeticCategory.NAMEPLATE -> mixNameplateId = null
                                                ArenaCosmeticCategory.PROFILE_DESIGN -> mixDesignId = null
                                                ArenaCosmeticCategory.AVATAR_DECORATION -> mixDecorationId = null
                                                ArenaCosmeticCategory.PROFILE_EFFECT -> mixEffectId = null
                                            }
                                        },
                                        label = { Text("None", maxLines = 1, softWrap = false) },
                                    )
                                }
                                items(itemsInCat, key = { "mix_${it.id}" }) { c ->
                                    FilterChip(
                                        selected = selectedId == c.id,
                                        onClick = {
                                            when (cat) {
                                                ArenaCosmeticCategory.NAMEPLATE -> mixNameplateId = c.id
                                                ArenaCosmeticCategory.PROFILE_DESIGN -> mixDesignId = c.id
                                                ArenaCosmeticCategory.AVATAR_DECORATION -> mixDecorationId = c.id
                                                ArenaCosmeticCategory.PROFILE_EFFECT -> mixEffectId = c.id
                                            }
                                        },
                                        label = {
                                            Text(
                                                text = if (c.isProOnly) "${c.title} • PRO" else c.title,
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, if (editingItem != null) primary else smile.divider),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = primary.copy(alpha = 0.14f),
                            modifier = Modifier.size(38.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (editingItem != null) Icons.Rounded.Edit else Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (editingItem != null) "Edit Collectible" else "Add Profile Collectible",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = categoryHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = primary,
                            )
                        }
                        if (editingItem != null) {
                            TextButton(
                                onClick = {
                                    editingItem = null
                                    title = ""
                                    imageUrl = ""
                                    uploadedDataUri = null
                                    uploadedSummary = null
                                    sperxPriceText = "0"
                                    statusMessage = null
                                },
                            ) { Text("Cancel") }
                        }
                    }

                    // Live layered preview focused strictly on the selected tab
                    val previewPrice = sperxPriceText.toIntOrNull()?.coerceIn(0, 100_000) ?: 0
                    ArenaLayeredProfileHeader(
                        displayName = title.ifBlank { "Preview Member" },
                        handle = "smilesleep",
                        avatarBase64 = null,
                        isPro = false,
                        ringStyleId = "classic",
                        animStyleId = "none",
                        nameplateUrl = if (selectedCategory == ArenaCosmeticCategory.NAMEPLATE) cleanPreviewUrl else null,
                        profileDesignUrl = if (selectedCategory == ArenaCosmeticCategory.PROFILE_DESIGN) cleanPreviewUrl else null,
                        avatarDecorationUrl = if (selectedCategory == ArenaCosmeticCategory.AVATAR_DECORATION) cleanPreviewUrl else null,
                        profileEffectUrl = if (selectedCategory == ArenaCosmeticCategory.PROFILE_EFFECT) cleanPreviewUrl else null,
                        avatarSize = 72.dp,
                        badgeNote = "${selectedCategory.label} • ${if (previewPrice > 0) "$previewPrice SPERX" else "FREE"}",
                    )

                    Text(
                        text = "Category",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ArenaCosmeticCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = {
                                    Text(
                                        text = cat.label,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                },
                                modifier = Modifier.height(48.dp),
                            )
                        }
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(60); statusMessage = null },
                        label = { Text("Collectible Name (e.g. Celestial Halo)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_cosmetic_title_input"),
                    )

                    OutlinedTextField(
                        value = imageUrl,
                        onValueChange = {
                            imageUrl = it
                            if (it.isNotBlank()) {
                                uploadedDataUri = null
                                uploadedSummary = null
                            }
                            statusMessage = null
                        },
                        label = { Text("Option 1: HTTPS Image / Animation URL") },
                        placeholder = { Text("https://elwey.fr/assets/collectibles/avatar_decorations/a_xxx.png") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_cosmetic_url_input"),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = smile.divider)
                        Text(
                            text = "OR",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f), color = smile.divider)
                    }

                    OutlinedButton(
                        onClick = {
                            filePicker.launch(arrayOf("image/png", "image/webp", "image/gif", "image/jpeg"))
                        },
                        enabled = !isReadingFile && !isPublishing,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, primary.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("admin_cosmetic_upload_file_button"),
                    ) {
                        if (isReadingFile) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Reading raw animation…", maxLines = 1, softWrap = false)
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.CloudUpload,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Option 2: Upload from Phone (APNG / WebP / GIF)",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    uploadedSummary?.let { summary ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = smile.successSoft,
                            border = BorderStroke(1.dp, smile.successIcon.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = smile.successIcon,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = summary,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = smile.successIcon,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                IconButton(
                                    onClick = {
                                        uploadedDataUri = null
                                        uploadedSummary = null
                                        statusMessage = null
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear uploaded file",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "Raw frames are preserved untouched with alpha transparency (no resizing). Direct phone upload supports up to ${CosmeticMediaSupport.MAX_UPLOAD_BYTES / 1024} KB.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = smile.mutedPill.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        val parsedPrice = sperxPriceText.toIntOrNull()?.coerceIn(0, 100_000) ?: 0
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_sperx_coin),
                                    contentDescription = "Sperx coin",
                                    modifier = Modifier.size(22.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (parsedPrice == 0) "Free Collectible (0 Sperx)" else "$parsedPrice Sperx",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                    Text(
                                        text = if (parsedPrice == 0) {
                                            "Enter 0 for free, or 1–1000+ to price in Sperx."
                                        } else {
                                            "Members preview first, then unlock with Sperx."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = sperxPriceText,
                                onValueChange = { raw ->
                                    val digitsOnly = raw.filter { it.isDigit() }.take(6)
                                    sperxPriceText = digitsOnly
                                },
                                label = { Text("Sperx Price (0 = Free)") },
                                leadingIcon = {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_sperx_coin),
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_cosmetic_sperx_price_input"),
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                listOf(0, 50, 150, 300, 500, 1000).forEach { preset ->
                                    val selected = parsedPrice == preset
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (selected) primary else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, if (selected) primary else smile.divider),
                                        modifier = Modifier
                                            .height(34.dp)
                                            .clip(RoundedCornerShape(50))
                                            .clickable { sperxPriceText = preset.toString() },
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 12.dp),
                                        ) {
                                            Text(
                                                text = if (preset == 0) "Free" else "$preset",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    statusMessage?.let { msg ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = (if (statusIsError) smile.coralIcon else smile.successIcon).copy(alpha = 0.12f),
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = if (statusIsError) smile.coralIcon else smile.successIcon,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }

                    Button(
                        onClick = {
                            val cleanSource = activeSource
                            val finalPrice = sperxPriceText.toIntOrNull()?.coerceIn(0, 100_000) ?: 0
                            when {
                                title.isBlank() -> {
                                    statusIsError = true
                                    statusMessage = "Please enter a name for this collectible."
                                }
                                !CosmeticMediaSupport.isValidCosmeticSource(cleanSource) -> {
                                    statusIsError = true
                                    statusMessage = "Paste a valid https:// animation link or upload an APNG/WebP/GIF file."
                                }
                                else -> {
                                    isPublishing = true
                                    statusMessage = null
                                    val targetEdit = editingItem
                                    val callback: (Boolean, String) -> Unit = { ok, msg ->
                                        isPublishing = false
                                        statusIsError = !ok
                                        statusMessage = msg
                                        if (ok) {
                                            editingItem = null
                                            title = ""
                                            imageUrl = ""
                                            uploadedDataUri = null
                                            uploadedSummary = null
                                            sperxPriceText = "0"
                                        }
                                    }
                                    if (targetEdit != null) {
                                        onUpdate(
                                            targetEdit.id,
                                            title.trim(),
                                            selectedCategory.id,
                                            cleanSource,
                                            finalPrice,
                                            callback,
                                        )
                                    } else {
                                        onPublish(
                                            title.trim(),
                                            selectedCategory.id,
                                            cleanSource,
                                            finalPrice,
                                            callback,
                                        )
                                    }
                                }
                            }
                        },
                        enabled = !isPublishing && !isReadingFile,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_publish_cosmetic_button"),
                    ) {
                        if (isPublishing) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                        } else {
                            Icon(
                                imageVector = if (editingItem != null) Icons.Rounded.CheckCircle else Icons.Rounded.CloudUpload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            text = when {
                                isPublishing && editingItem != null -> "Saving…"
                                isPublishing -> "Publishing…"
                                editingItem != null -> "Save Changes"
                                else -> "Publish Collectible"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Published Collectibles (${cosmetics.size})",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        if (cosmetics.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, smile.divider),
                ) {
                    Text(
                        text = "No profile collectibles published yet. Paste an animated PNG/WebP URL above to share it with your members.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        } else {
            items(cosmetics, key = { it.id }) { item ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, smile.divider),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AnimatedCosmeticImage(
                            source = item.imageUrl,
                            contentDescription = item.title,
                            contentScale = if (item.parsedCategory == ArenaCosmeticCategory.AVATAR_DECORATION) {
                                ContentScale.Fit
                            } else {
                                ContentScale.Crop
                            },
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF101B2E)),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = primary.copy(alpha = 0.14f),
                                ) {
                                    Text(
                                        text = item.parsedCategory.shortLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (item.sperxPrice > 0) Color(0xFFFEF3C7) else smile.successIcon.copy(alpha = 0.16f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        if (item.sperxPrice > 0) {
                                            Image(
                                                painter = painterResource(id = R.drawable.ic_sperx_coin),
                                                contentDescription = null,
                                                modifier = Modifier.size(12.dp),
                                            )
                                        }
                                        Text(
                                            text = if (item.sperxPrice > 0) "${item.sperxPrice}" else "FREE",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (item.sperxPrice > 0) Color(0xFF92400E) else smile.successIcon,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (CosmeticMediaSupport.isDataUri(item.imageUrl)) {
                                    val mimeHint = item.imageUrl.substringAfter("data:image/", "").substringBefore(";").uppercase()
                                    "Uploaded from phone ($mimeHint • animated)"
                                } else {
                                    item.imageUrl
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = {
                                editingItem = item
                                title = item.title
                                selectedCategory = item.parsedCategory
                                sperxPriceText = item.sperxPrice.toString()
                                if (CosmeticMediaSupport.isDataUri(item.imageUrl)) {
                                    uploadedDataUri = item.imageUrl
                                    uploadedSummary = "Existing uploaded animation"
                                    imageUrl = ""
                                } else {
                                    imageUrl = item.imageUrl
                                    uploadedDataUri = null
                                    uploadedSummary = null
                                }
                                statusMessage = "Editing \"${item.title}\""
                                statusIsError = false
                            },
                            modifier = Modifier.testTag("admin_edit_cosmetic_${item.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit collectible",
                                tint = primary,
                            )
                        }
                        IconButton(
                            onClick = { onDelete(item) },
                            modifier = Modifier.testTag("admin_delete_cosmetic_${item.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete collectible",
                                tint = smile.coralIcon,
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

private val HOME_BANNER_ROUTES = listOf(
    "explore" to "Explore",
    "arena" to "Chat Arena",
    "alarms" to "Alarms",
    "prayer" to "Prayer Adhan",
    "breathing" to "Breathing",
    "nightly" to "Nightly Reads",
    "subscription" to "Pro Plan",
    "timer" to "Sleep Timer",
    "credits" to "Credits",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminHomeBannersSection(
    banners: List<HomeBanner>,
    onPublish: (title: String, content: String, imageUrl: String, buttonText: String, actionRoute: String, onDone: (Boolean, String) -> Unit) -> Unit,
    onUpdate: (bannerId: String, title: String, content: String, imageUrl: String, buttonText: String, actionRoute: String, onDone: (Boolean, String) -> Unit) -> Unit,
    onDelete: (HomeBanner) -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary

    var editingBanner by remember { mutableStateOf<HomeBanner?>(null) }
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var imageUrl by remember { mutableStateOf("") }
    var buttonText by remember { mutableStateOf("Explore") }
    var actionRoute by remember { mutableStateOf("explore") }
    var isBusy by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var statusErr by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, if (editingBanner != null) primary else smile.divider),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = primary.copy(alpha = 0.14f),
                            modifier = Modifier.size(38.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Home, contentDescription = null, tint = primary, modifier = Modifier.size(20.dp))
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (editingBanner != null) "Edit Home Banner" else "Add Home Hero Banner",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                            Text(
                                text = "Replaces default slides on the Home page live for everyone.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (editingBanner != null) {
                            TextButton(
                                onClick = {
                                    editingBanner = null
                                    title = ""
                                    content = ""
                                    imageUrl = ""
                                    buttonText = "Explore"
                                    actionRoute = "explore"
                                    statusMsg = null
                                },
                            ) { Text("Cancel") }
                        }
                    }

                    // Live Hero Banner Preview
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(152.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF0E1B33)),
                    ) {
                        if (FirestoreExploreRepository.isValidHttpsUrl(imageUrl)) {
                            AsyncImage(
                                model = imageUrl.trim(),
                                contentDescription = title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0x20091A2E), Color(0xC0091A2E)),
                                    ),
                                ),
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = title.ifBlank { "Banner Headline" },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = content.ifBlank { "Short calm message shown to users" },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(3.dp))
                            Surface(shape = RoundedCornerShape(50), color = Color.White) {
                                Text(
                                    text = buttonText.ifBlank { "Explore" },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color(0xFF0E4A8A),
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(60); statusMsg = null },
                        label = { Text("Banner Title *") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("admin_home_banner_title"),
                    )
                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it.take(180); statusMsg = null },
                        label = { Text("Short Content / Subtitle *") },
                        maxLines = 2,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = imageUrl,
                        onValueChange = { imageUrl = it; statusMsg = null },
                        label = { Text("Image URL (https://...) *") },
                        placeholder = { Text("https://images.unsplash.com/...") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = buttonText,
                        onValueChange = { buttonText = it.take(24) },
                        label = { Text("Button Label (e.g. Open Arena)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = "Button Action",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        HOME_BANNER_ROUTES.forEach { (route, label) ->
                            FilterChip(
                                selected = actionRoute == route,
                                onClick = { actionRoute = route },
                                label = { Text(label, maxLines = 1, softWrap = false) },
                            )
                        }
                    }

                    statusMsg?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (statusErr) smile.coralIcon else smile.successIcon,
                        )
                    }

                    Button(
                        onClick = {
                            when {
                                title.isBlank() -> {
                                    statusErr = true
                                    statusMsg = "Please enter a title."
                                }
                                content.isBlank() -> {
                                    statusErr = true
                                    statusMsg = "Please enter banner content."
                                }
                                !FirestoreExploreRepository.isValidHttpsUrl(imageUrl) -> {
                                    statusErr = true
                                    statusMsg = "Paste a valid https:// image URL."
                                }
                                else -> {
                                    isBusy = true
                                    val done: (Boolean, String) -> Unit = { ok, msg ->
                                        isBusy = false
                                        statusErr = !ok
                                        statusMsg = msg
                                        if (ok) {
                                            editingBanner = null
                                            title = ""
                                            content = ""
                                            imageUrl = ""
                                            buttonText = "Explore"
                                            actionRoute = "explore"
                                        }
                                    }
                                    val edit = editingBanner
                                    if (edit != null) {
                                        onUpdate(edit.id, title.trim(), content.trim(), imageUrl.trim(), buttonText.trim().ifBlank { "Explore" }, actionRoute, done)
                                    } else {
                                        onPublish(title.trim(), content.trim(), imageUrl.trim(), buttonText.trim().ifBlank { "Explore" }, actionRoute, done)
                                    }
                                }
                            }
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_publish_home_banner_button"),
                    ) {
                        Text(
                            text = when {
                                isBusy -> "Saving…"
                                editingBanner != null -> "Save Banner Changes"
                                else -> "Publish Home Banner"
                            },
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Published Home Banners (${banners.size})",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            )
        }

        if (banners.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, smile.divider),
                ) {
                    Text(
                        text = "No custom Home banners published yet. Home shows one peaceful fallback banner until you publish here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        } else {
            items(banners, key = { it.id }) { b ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, smile.divider),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AsyncImage(
                            model = b.imageUrl,
                            contentDescription = b.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(58.dp).clip(RoundedCornerShape(12.dp)),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = b.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = b.content,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Button: ${b.buttonText} → ${b.actionRoute}",
                                style = MaterialTheme.typography.labelSmall,
                                color = primary,
                                maxLines = 1,
                            )
                        }
                        IconButton(
                            onClick = {
                                editingBanner = b
                                title = b.title
                                content = b.content
                                imageUrl = b.imageUrl
                                buttonText = b.buttonText
                                actionRoute = b.actionRoute
                                statusMsg = "Editing \"${b.title}\""
                                statusErr = false
                            },
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit banner", tint = primary)
                        }
                        IconButton(onClick = { onDelete(b) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete banner", tint = smile.coralIcon)
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun AdminSafetyReportsSection(
    reports: List<ArenaSafetyReport>,
    suspendedProfiles: List<ArenaUserProfile> = emptyList(),
    onDismissReport: (ArenaSafetyReport) -> Unit,
    onSuspendUser: (targetUid: String, targetName: String, reason: String, reportId: String) -> Unit,
    onReviveUser: (targetUid: String, targetName: String) -> Unit = { _, _ -> },
    onApproveUnblockRequest: (ArenaSafetyReport) -> Unit = {},
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    var reportToSuspend by remember { mutableStateOf<ArenaSafetyReport?>(null) }
    var suspendReasonText by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (suspendedProfiles.isNotEmpty()) {
            item(key = "suspended_header") {
                Column {
                    Text(
                        text = "Suspended Accounts (${suspendedProfiles.size})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFFDC2626),
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Revive a suspended member to cancel their suspension and restore them to Chat Arena immediately.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(suspendedProfiles, key = { "susp_${it.userId}" }) { user ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = smile.cardSurface,
                    border = BorderStroke(1.dp, Color(0xFFDC2626).copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_suspended_user_${user.userId}"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = user.displayName.ifBlank { "@${user.handle}" },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                )
                                Text(
                                    text = "@${user.handle}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFFDC2626).copy(alpha = 0.14f),
                            ) {
                                Text(
                                    text = "SUSPENDED",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFFDC2626),
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                )
                            }
                        }
                        if (user.suspendReason.isNotBlank()) {
                            Text(
                                text = "Reason: ${user.suspendReason}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Button(
                            onClick = { onReviveUser(user.userId, user.displayName.ifBlank { "@${user.handle}" }) },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = smile.successIcon),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("admin_revive_user_${user.userId}"),
                        ) {
                            Text(
                                text = "Revive & Restore Account",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }

        item {
            Column {
                Text(
                    text = "Community Safety Reports",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Review user reports from Chat Arena and suspend accounts violating guidelines.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (reports.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = smile.cardSurface,
                    border = BorderStroke(1.dp, smile.divider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "No safety reports right now",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = "When users report inappropriate behavior or messages in Chat Arena, they will appear here for review.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        } else {
            items(reports, key = { it.id }) { report ->
                val isUnblockReq = report.reason == com.example.arena.RoboModerator.UNBLOCK_REQUEST_REASON
                val accentColor = if (isUnblockReq) primary else Color(0xFFDC2626)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = smile.cardSurface,
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.30f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_safety_report_${report.id}"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = accentColor.copy(alpha = 0.14f),
                            ) {
                                Text(
                                    text = if (isUnblockReq) "UNBLOCK REQUEST" else report.reason,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = accentColor,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                            Text(
                                text = java.text.SimpleDateFormat("MMM d, h:mm a", java.util.Locale.getDefault())
                                    .format(java.util.Date(report.createdAtMs)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = if (isUnblockReq) "User: ${report.targetName}" else "Reported User: ${report.targetName}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        if (!isUnblockReq) {
                            Text(
                                text = "Reported by: ${report.reporterName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (report.messageExcerpt.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = smile.mutedPill.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = if (isUnblockReq) report.messageExcerpt else "\"${report.messageExcerpt}\"",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }
                        if (report.details.isNotBlank()) {
                            Text(
                                text = if (isUnblockReq) "Note: ${report.details}" else "Details: ${report.details}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = { onDismissReport(report) },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Text(if (isUnblockReq) "Decline" else "Dismiss", maxLines = 1, softWrap = false)
                            }
                            Button(
                                onClick = {
                                    if (isUnblockReq) {
                                        onApproveUnblockRequest(report)
                                    } else {
                                        suspendReasonText = "${report.reason}: ${report.details}".trim().trimEnd(':')
                                        reportToSuspend = report
                                    }
                                },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = if (isUnblockReq) smile.successIcon else Color(0xFFDC2626)),
                                modifier = Modifier.weight(1.25f).height(48.dp),
                            ) {
                                Text(
                                    text = if (isUnblockReq) "Approve & Unblock" else "Suspend User",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    reportToSuspend?.let { rpt ->
        AlertDialog(
            onDismissRequest = { reportToSuspend = null },
            title = { Text("Suspend ${rpt.targetName}?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("This will remove ${rpt.targetName} from the community directory and immediately sign them out with a suspension notice.")
                    OutlinedTextField(
                        value = suspendReasonText,
                        onValueChange = { suspendReasonText = it.take(280) },
                        label = { Text("Reason shown to user") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSuspendUser(rpt.targetUid, rpt.targetName, suspendReasonText, rpt.id)
                        reportToSuspend = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                ) {
                    Text("Suspend Account", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { reportToSuspend = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun AdminAccountSection(
    currentUserEmail: String?,
    isPrimaryAdmin: Boolean,
    config: AdminSecurityConfig,
    onSavePassword: (String, (Boolean, String) -> Unit) -> Unit,
    onClearPassword: ((Boolean, String) -> Unit) -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = smile.cardSurface,
                border = BorderStroke(1.dp, smile.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(smile.blueSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isPrimaryAdmin) Icons.Rounded.VerifiedUser else Icons.Rounded.AdminPanelSettings,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isPrimaryAdmin) "Primary Administrator" else "Unlocked Secondary Admin",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = currentUserEmail ?: "Signed in",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (config.hasPassword) smile.successSoft else smile.mutedPill,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = if (config.hasPassword) {
                                "Cross-account unlock password is ENABLED."
                            } else {
                                "No unlock password set yet. Only ${GoogleAuthHelper.PRIMARY_ADMIN_EMAIL} can access Admin Studio."
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (config.hasPassword) smile.successIcon else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }
        }

        if (isPrimaryAdmin) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = smile.cardSurface,
                    border = BorderStroke(1.dp, smile.divider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Admin Access Password",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Stored securely as a salted SHA-256 hash in Firestore (never hardcoded in the app). Any signed-in Google account can unlock Admin Studio by entering this password.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedTextField(
                            value = newPassword,
                            onValueChange = { newPassword = it; feedback = null },
                            label = { Text(if (config.hasPassword) "New Access Password (min 6 chars)" else "Set Access Password (min 6 chars)") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("admin_account_new_password"),
                        )
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it; feedback = null },
                            label = { Text("Confirm Password") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("admin_account_confirm_password"),
                        )
                        feedback?.let { (ok, msg) ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (ok) smile.successIcon else MaterialTheme.colorScheme.error,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = {
                                    when {
                                        newPassword.length < 6 -> feedback = false to "Password must be at least 6 characters."
                                        newPassword != confirmPassword -> feedback = false to "Passwords do not match."
                                        else -> {
                                            isSaving = true
                                            onSavePassword(newPassword) { ok, msg ->
                                                isSaving = false
                                                feedback = ok to msg
                                                if (ok) {
                                                    newPassword = ""
                                                    confirmPassword = ""
                                                }
                                            }
                                        }
                                    }
                                },
                                enabled = !isSaving && newPassword.isNotBlank(),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("admin_account_save_password_btn"),
                            ) {
                                if (isSaving) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                                } else {
                                    Text("Save Password", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                }
                            }
                            if (config.hasPassword) {
                                OutlinedButton(
                                    onClick = {
                                        isSaving = true
                                        onClearPassword { ok, msg ->
                                            isSaving = false
                                            feedback = ok to msg
                                        }
                                    },
                                    enabled = !isSaving,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Text("Disable", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminWallpapersSection(
    wallpapers: List<ArenaCloudWallpaper>,
    onPublish: (title: String, imageUrl: String, isProOnly: Boolean, onDone: (Boolean, String) -> Unit) -> Unit,
    onTogglePro: (ArenaCloudWallpaper, Boolean, (Boolean, String) -> Unit) -> Unit,
    onDelete: (ArenaCloudWallpaper, (Boolean, String) -> Unit) -> Unit,
) {
    val smile = SmileTheme.colors
    var title by remember { mutableStateOf("") }
    var imageUrl by remember { mutableStateOf("") }
    var isProOnly by remember { mutableStateOf(false) }
    var publishing by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = smile.cardSurface,
                border = BorderStroke(1.dp, smile.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Publish Chat Wallpaper",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    OutlinedTextField(
                        value = imageUrl,
                        onValueChange = { imageUrl = it; feedback = null },
                        label = { Text("Portrait Image URL (https://...)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("admin_wallpaper_url_input"),
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(60) },
                        label = { Text("Title (optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Pro Exclusive",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (isProOnly) "Only Smilesleep Pro members can apply" else "Free for all users",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(checked = isProOnly, onCheckedChange = { isProOnly = it })
                    }
                    if (imageUrl.trim().startsWith("https://")) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, smile.divider),
                            modifier = Modifier
                                .width(140.dp)
                                .height(220.dp)
                                .align(Alignment.CenterHorizontally),
                        ) {
                            SubcomposeAsyncImage(
                                model = imageUrl.trim(),
                                contentDescription = "Wallpaper preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                                loading = {
                                    ShimmerSkeletonBox(modifier = Modifier.fillMaxSize(), shape = RoundedCornerShape(16.dp))
                                },
                            )
                        }
                    }
                    feedback?.let { (ok, msg) ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (ok) smile.successIcon else MaterialTheme.colorScheme.error,
                        )
                    }
                    Button(
                        onClick = {
                            publishing = true
                            onPublish(title.trim(), imageUrl.trim(), isProOnly) { ok, msg ->
                                publishing = false
                                feedback = ok to msg
                                if (ok) {
                                    title = ""
                                    imageUrl = ""
                                    isProOnly = false
                                }
                            }
                        },
                        enabled = !publishing && imageUrl.trim().startsWith("https://"),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_wallpaper_publish_btn"),
                    ) {
                        if (publishing) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Wallpaper, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Publish Wallpaper", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Published Wallpapers (${wallpapers.size})",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }

        if (wallpapers.isEmpty()) {
            item {
                Text(
                    text = "No cloud wallpapers published yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        } else {
            items(wallpapers, key = { it.id }) { item ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = smile.cardSurface,
                    border = BorderStroke(1.dp, smile.divider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SubcomposeAsyncImage(
                            model = item.imageUrl,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .width(54.dp)
                                .height(82.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            loading = {
                                ShimmerSkeletonBox(modifier = Modifier.fillMaxSize(), shape = RoundedCornerShape(12.dp))
                            },
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title.ifBlank { "Untitled Wallpaper" },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (item.isProOnly) "Pro Exclusive" else "Free",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (item.isProOnly) MaterialTheme.colorScheme.primary else smile.successIcon,
                            )
                        }
                        Switch(
                            checked = item.isProOnly,
                            onCheckedChange = { checked -> onTogglePro(item, checked) { _, msg -> feedback = true to msg } },
                        )
                        IconButton(onClick = { onDelete(item) { ok, msg -> feedback = ok to msg } }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete wallpaper",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminMessagesSearchSection(
    results: List<AdminMessageSearchHit>,
    loading: Boolean,
    onSearch: (String) -> Unit,
    onDeleteMessage: (AdminMessageSearchHit) -> Unit,
) {
    val smile = SmileTheme.colors
    var query by remember { mutableStateOf("") }
    var targetToDelete by remember { mutableStateOf<AdminMessageSearchHit?>(null) }
    var feedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = smile.cardSurface,
                border = BorderStroke(1.dp, smile.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Global Message Search & Delete",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Search across regional lounges, event rooms, and private chats (scans top 40 recent rooms × last 50 messages).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            label = { Text("Search text, sender, or room") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).testTag("admin_messages_search_input"),
                        )
                        Button(
                            onClick = { feedback = null; onSearch(query) },
                            enabled = !loading,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(52.dp).testTag("admin_messages_search_btn"),
                        ) {
                            if (loading) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.Search, contentDescription = "Search messages")
                            }
                        }
                    }
                    feedback?.let { (ok, msg) ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (ok) smile.successIcon else MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }

        if (results.isEmpty() && !loading) {
            item {
                Text(
                    text = "Tap search to scan recent messages across all rooms.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        } else {
            items(results, key = { "${it.chatId}_${it.message.id}" }) { hit ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = smile.cardSurface,
                    border = BorderStroke(1.dp, smile.divider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Surface(shape = RoundedCornerShape(50), color = smile.blueSoft) {
                                Text(
                                    text = hit.roomTitle.ifBlank { hit.chatId },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                            Text(
                                text = "${hit.message.senderName.ifBlank { "Member" }} • ${hit.message.messageType}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = hit.message.text.ifBlank { "(media / attachment)" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(onClick = { targetToDelete = hit }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete message",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }
    }

    targetToDelete?.let { hit ->
        AlertDialog(
            onDismissRequest = { targetToDelete = null },
            title = { Text("Delete Message?") },
            text = { Text("Permanently remove this message from \"${hit.roomTitle}\" by ${hit.message.senderName}?") },
            confirmButton = {
                Button(
                    onClick = {
                        val del = hit
                        targetToDelete = null
                        onDeleteMessage(del)
                        feedback = true to "Removing message from ${del.roomTitle}..."
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { targetToDelete = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun AdminSurveysSection(
    surveys: List<com.example.data.UserSurveySubmission>,
    onToggleReviewed: (surveyId: String, reviewed: Boolean) -> Unit,
    onDelete: (surveyId: String) -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val fmt = remember { java.text.SimpleDateFormat("dd MMM yyyy, h:mm a", java.util.Locale.getDefault()) }
    val distribution = remember(surveys) {
        com.example.data.APP_SURVEY_OPTIONS.associateWith { opt ->
            surveys.count { it.rating == opt }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_surveys_section"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "survey_summary_card") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = smile.cardSurface,
                border = BorderStroke(1.dp, smile.divider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "User Feedback Surveys (${surveys.size})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = "${surveys.count { !it.reviewed }} new • ${surveys.count { it.reviewed }} reviewed",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (surveys.isNotEmpty()) {
                        HorizontalDivider(color = smile.divider, modifier = Modifier.padding(vertical = 4.dp))
                        distribution.forEach { (label, count) ->
                            val ratio = if (surveys.isEmpty()) 0f else count.toFloat() / surveys.size.toFloat()
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(text = label, style = MaterialTheme.typography.labelMedium)
                                    Text(
                                        text = "$count (${(ratio * 100).toInt()}%)",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = primary,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(smile.mutedPill),
                                ) {
                                    if (ratio > 0f) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(ratio.coerceIn(0.02f, 1f))
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(primary),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (surveys.isEmpty()) {
            item(key = "surveys_empty") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = smile.mutedPill.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "No survey responses submitted yet. Once users visit 4+ pages, their feedback will appear here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }
        } else {
            items(surveys, key = { it.id }) { s ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = smile.cardSurface,
                    border = BorderStroke(1.dp, if (s.reviewed) smile.divider else primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = s.userName.ifBlank { "Member" },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = buildList {
                                        if (s.countryCode.isNotBlank()) add(s.countryCode)
                                        if (s.createdAtMs > 0L) add(fmt.format(java.util.Date(s.createdAtMs)))
                                    }.joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (s.reviewed) smile.successSoft else smile.blueSoft,
                            ) {
                                Text(
                                    text = s.rating,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (s.reviewed) smile.successIcon else primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }

                        if (s.note.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = smile.mutedPill.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = s.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextButton(
                                onClick = { onToggleReviewed(s.id, !s.reviewed) },
                            ) {
                                Text(if (s.reviewed) "Mark Unreviewed" else "Mark Reviewed", fontWeight = FontWeight.Bold)
                            }
                            TextButton(
                                onClick = { onDelete(s.id) },
                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            ) {
                                Text("Delete", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
