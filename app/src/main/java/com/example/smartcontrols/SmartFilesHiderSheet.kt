package com.example.smartcontrols

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.MediaStore
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddToHomeScreen
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.ScreenshotMonitor
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.claw.PinShortcutResult
import com.example.claw.SMART_CONTROLS_ICON_URL
import com.example.claw.SmileClawShortcutHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private enum class VaultTab(val label: String) {
    MEDIA("Gallery"),
    FILES("Files"),
    APPS("Apps"),
}

private enum class VaultMediaFilter(val label: String) {
    ALL("All"),
    PHOTOS("Photos"),
    VIDEOS("Videos"),
}

private data class VaultAppEntry(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartFilesHiderSheet(
    onDismiss: () -> Unit,
) {
    BackHandler { onDismiss() }

    val context = LocalContext.current
    val activity = context as? Activity
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val sheetBg = Color.White
    val inkPrimary = Color(0xFF0F0F0F)
    val inkSecondary = Color(0xFF606060)
    val dividerColor = Color(0xFFE5E5E5)
    val surfaceSubtle = Color(0xFFF3F3F3)

    val vaultConfig by SmartVaultPrefs.config.collectAsStateWithLifecycle()
    val appLockConfig by AppLockPrefs.config.collectAsStateWithLifecycle()

    var hasUsageAccess by remember { mutableStateOf(SmartControlsPermissions.hasUsageStatsAccess(context)) }
    var hasOverlayAccess by remember { mutableStateOf(SmartControlsPermissions.hasOverlayPermission(context)) }
    var vaultUnlocked by remember { mutableStateOf(false) }
    var isAppInBackground by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf(VaultTab.MEDIA) }
    var mediaFilter by remember { mutableStateOf(VaultMediaFilter.ALL) }
    var mediaSearchQuery by remember { mutableStateOf("") }
    var fileSearchQuery by remember { mutableStateOf("") }
    var working by remember { mutableStateOf(false) }
    var workingLabel by remember { mutableStateOf("") }

    var showSetupPasscodeDialog by remember { mutableStateOf(false) }
    var viewingItemId by remember { mutableStateOf<String?>(null) }

    var installedApps by remember { mutableStateOf<List<VaultAppEntry>>(emptyList()) }
    var loadingApps by remember { mutableStateOf(false) }
    var appSearchQuery by remember { mutableStateOf("") }

    // Apply FLAG_SECURE while Vault is open: blocks screenshots, screen recording & Recents thumbnail leak.
    // Restore original window flag state cleanly when leaving the Vault!
    DisposableEffect(context, lifecycleOwner, activity) {
        val window = activity?.window
        val hadSecureBefore = window != null &&
            (window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE) != 0
        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)

        SmartVaultPrefs.load(context)
        AppLockPrefs.load(context)
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    isAppInBackground = true
                }
                Lifecycle.Event.ON_RESUME -> {
                    isAppInBackground = false
                    hasUsageAccess = SmartControlsPermissions.hasUsageStatsAccess(context)
                    hasOverlayAccess = SmartControlsPermissions.hasOverlayPermission(context)
                    AppLockPrefs.load(context)
                    SmartVaultPrefs.load(context)
                    SmartControlsService.syncFromPrefs(context)
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (window != null && !hadSecureBefore) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
            SmartVaultPrefs.clearTempPreviews(context)
        }
    }

    // Reuse the EXACT AppLockActivity window to unlock the Vault!
    val vaultUnlockLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            vaultUnlocked = true
        }
    }

    fun requestUnlockVault() {
        if (!appLockConfig.hasSecret) {
            showSetupPasscodeDialog = true
            return
        }
        val intent = Intent(context, AppLockActivity::class.java).apply {
            putExtra(AppLockActivity.EXTRA_VAULT_MODE, true)
        }
        vaultUnlockLauncher.launch(intent)
    }

    val mediaDeleteLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            Toast.makeText(context, "Hidden in Vault and removed from Gallery!", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Encrypted copy is safe inside your Vault.", Toast.LENGTH_SHORT).show()
        }
    }

    fun promptDeleteOriginalMedia(uris: List<android.net.Uri>) {
        if (uris.isEmpty()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                val pending = MediaStore.createDeleteRequest(context.contentResolver, uris)
                mediaDeleteLauncher.launch(IntentSenderRequest.Builder(pending.intentSender).build())
            }.onFailure {
                Toast.makeText(context, "Saved to Vault! You can remove originals in Gallery.", Toast.LENGTH_LONG).show()
            }
        } else {
            Toast.makeText(context, "Encrypted & hidden inside your Vault!", Toast.LENGTH_SHORT).show()
        }
    }

    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 25),
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            working = true
            workingLabel = "Hiding ${uris.size} item(s)…"
            val res = SmartVaultPrefs.importUrisIntoVault(context, uris, deleteDocumentOriginals = false)
            working = false
            res.onSuccess { info ->
                if (info.importedCount > 0) {
                    Toast.makeText(context, "Encrypted ${info.importedCount} item(s) in Gallery Vault.", Toast.LENGTH_SHORT).show()
                    promptDeleteOriginalMedia(info.mediaUrisPendingDelete)
                } else {
                    Toast.makeText(context, "Could not import selected media.", Toast.LENGTH_SHORT).show()
                }
            }.onFailure {
                Toast.makeText(context, it.message ?: "Import failed.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            working = true
            workingLabel = "Hiding ${uris.size} file(s)…"
            val res = SmartVaultPrefs.importUrisIntoVault(context, uris, deleteDocumentOriginals = true)
            working = false
            res.onSuccess { info ->
                val removedNote = if (info.deletedDocumentsCount > 0) " Originals removed from device." else ""
                Toast.makeText(context, "Hidden ${info.importedCount} file(s).$removedNote", Toast.LENGTH_LONG).show()
            }.onFailure {
                Toast.makeText(context, it.message ?: "Could not hide selected files.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val backupFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { treeUri ->
        if (treeUri == null) return@rememberLauncherForActivityResult
        scope.launch {
            working = true
            workingLabel = "Linking & syncing Vault folder…"
            val res = SmartVaultPrefs.connectAndSyncBackupFolder(context, treeUri)
            working = false
            res.onSuccess { (restored, synced) ->
                val msg = when {
                    restored > 0 -> "Restored $restored item(s) from your survival folder!"
                    synced > 0 -> "Survival folder linked • Synced $synced file(s)!"
                    else -> "Survival folder linked! Future items auto-backup here."
                }
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }.onFailure {
                Toast.makeText(context, it.message ?: "Could not link folder.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(vaultUnlocked, activeTab) {
        if (vaultUnlocked && activeTab == VaultTab.APPS && installedApps.isEmpty()) {
            loadingApps = true
            installedApps = withContext(Dispatchers.IO) {
                val pm = context.packageManager
                val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                val resolved = pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)
                val seen = HashSet<String>()
                resolved.mapNotNull { ri ->
                    val pkg = ri.activityInfo?.packageName ?: return@mapNotNull null
                    if (pkg == context.packageName || !seen.add(pkg)) return@mapNotNull null
                    val label = runCatching { ri.loadLabel(pm).toString() }.getOrDefault(pkg)
                    val icon = runCatching { ri.loadIcon(pm).toBitmap(96, 96).asImageBitmap() }.getOrNull()
                    VaultAppEntry(pkg, label, icon)
                }.sortedBy { it.label.lowercase(Locale.US) }
            }
            loadingApps = false
        }
    }

    val allMediaItems = remember(vaultConfig.items) {
        vaultConfig.items.filter { it.type == VaultItemType.IMAGE || it.type == VaultItemType.VIDEO }
    }
    val filteredMediaItems = remember(allMediaItems, mediaFilter, mediaSearchQuery) {
        val q = mediaSearchQuery.trim().lowercase(Locale.US)
        allMediaItems.filter { item ->
            val matchType = when (mediaFilter) {
                VaultMediaFilter.ALL -> true
                VaultMediaFilter.PHOTOS -> item.type == VaultItemType.IMAGE
                VaultMediaFilter.VIDEOS -> item.type == VaultItemType.VIDEO
            }
            val matchQuery = q.isEmpty() ||
                item.displayName.lowercase(Locale.US).contains(q) ||
                item.type.label.lowercase(Locale.US).contains(q)
            matchType && matchQuery
        }
    }
    val mediaRows = remember(filteredMediaItems) {
        filteredMediaItems.chunked(3)
    }

    val allFileItems = remember(vaultConfig.items) {
        vaultConfig.items.filter { it.type == VaultItemType.FILE }
    }
    val filteredFileItems = remember(allFileItems, fileSearchQuery) {
        val q = fileSearchQuery.trim().lowercase(Locale.US)
        if (q.isEmpty()) allFileItems
        else allFileItems.filter { it.displayName.lowercase(Locale.US).contains(q) }
    }

    val filteredApps = remember(installedApps, appSearchQuery, vaultConfig.hiddenAppPackages) {
        val q = appSearchQuery.trim().lowercase(Locale.US)
        val base = if (q.isEmpty()) installedApps else installedApps.filter {
            it.label.lowercase(Locale.US).contains(q) || it.packageName.lowercase(Locale.US).contains(q)
        }
        base.sortedByDescending { it.packageName in vaultConfig.hiddenAppPackages }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = sheetBg,
            modifier = Modifier
                .fillMaxSize()
                .testTag("smart_files_hider_sheet"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                // Top bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("vault_close_button"),
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close Smart Files Hider", tint = inkPrimary)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Smart Files Hider",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 18.sp),
                            color = inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (vaultUnlocked) {
                                "Unlocked • Screenshots blocked"
                            } else {
                                "Encrypted vault • Screen capture blocked"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (vaultUnlocked) Color(0xFF0F7B3F) else inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = {
                            scope.launch {
                                val res = SmileClawShortcutHelper.pinAppPageShortcut(
                                    context = context,
                                    shortcutId = "shortcut_vault",
                                    shortLabel = "Files Hider",
                                    longLabel = "Smart Files Hider Vault",
                                    pageKey = "vault",
                                    iconUrl = SMART_CONTROLS_ICON_URL,
                                )
                                val msg = when (res) {
                                    PinShortcutResult.Requested -> "Shortcut request sent to Home Screen."
                                    PinShortcutResult.NotSupportedByLauncher -> "Home Screen shortcuts aren't supported on this launcher."
                                    is PinShortcutResult.Failed -> res.message
                                }
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.testTag("vault_add_shortcut_button"),
                    ) {
                        Icon(Icons.Outlined.AddToHomeScreen, contentDescription = "Add Smart Files Hider to Home Screen", tint = inkPrimary)
                    }
                    if (vaultUnlocked) {
                        IconButton(
                            onClick = {
                                vaultUnlocked = false
                                SmartVaultPrefs.clearTempPreviews(context)
                            },
                            modifier = Modifier.testTag("vault_lock_now_button"),
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = "Lock Vault", tint = inkPrimary)
                        }
                    }
                }
                HorizontalDivider(color = dividerColor)

                if (working) {
                    Surface(color = inkPrimary, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            Text(workingLabel, color = Color.White, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Balanced hero card (no awkward gap under the video!)
                    if (!vaultUnlocked) {
                        item(key = "vault_hero") {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = surfaceSubtle,
                                border = BorderStroke(1.dp, dividerColor),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        PortraitFitLoopingVideoPlayer(
                                            videoUrl = remember(context) {
                                                ExploreModuleManager.resolveVideoSource(context, "smart_files_hider", SMART_FILES_HIDER_VIDEO_URL)
                                            },
                                            playPauseTestTag = "vault_video_play_pause",
                                            fixedAspectRatio = 16f / 10f,
                                            modifier = Modifier
                                                .width(142.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .testTag("vault_preview_video"),
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = inkPrimary,
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                                    Text(
                                                        text = "AES-256 Vault",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 10.sp,
                                                        ),
                                                        color = Color.White,
                                                        maxLines = 1,
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "Private photos, videos, files & apps",
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 15.5.sp,
                                                    lineHeight = 20.sp,
                                                ),
                                                color = inkPrimary,
                                            )
                                        }
                                    }

                                    Text(
                                        text = "Keep private photos, videos, and files encrypted and hidden from Gallery with full zoomable Gallery browsing, anti-screenshot protection, and an uninstall-safe Survival Folder. Uses your exact App Lock passcode and Face ID.",
                                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                                        color = inkSecondary,
                                    )

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        VaultFeatureChip(Icons.Rounded.ScreenshotMonitor, "No Screenshots")
                                        VaultFeatureChip(Icons.Rounded.VisibilityOff, "Blank in Recents")
                                        VaultFeatureChip(Icons.Rounded.CloudDone, "Uninstall-Safe")
                                    }
                                }
                            }
                        }
                    }

                    // Uninstall-Safe Survival Folder Card
                    item(key = "vault_survival_card") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = surfaceSubtle,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = if (vaultConfig.hasBackupFolder) Icons.Rounded.CloudDone else Icons.Rounded.CreateNewFolder,
                                        contentDescription = null,
                                        tint = if (vaultConfig.hasBackupFolder) Color(0xFF0F7B3F) else inkPrimary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (vaultConfig.hasBackupFolder) "Uninstall-Safe Folder Active" else "Protect Vault From Uninstall",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = inkPrimary,
                                        )
                                        Text(
                                            text = if (vaultConfig.hasBackupFolder) {
                                                "Auto-mirroring encrypted items to ${vaultConfig.backupFolderLabel} (hidden with .nomedia)."
                                            } else {
                                                "Pick a folder (like Documents/SmilesleepVault) so deleting & reinstalling restores everything."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = inkSecondary,
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = { backupFolderLauncher.launch(null) },
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, dividerColor),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("vault_survival_folder_button"),
                                ) {
                                    Icon(Icons.Rounded.Folder, contentDescription = null, tint = inkPrimary, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (vaultConfig.hasBackupFolder) "Change or Restore Folder" else "Select Vault Folder",
                                        color = inkPrimary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }

                    // Locked Gate OR Unlocked Vault Contents
                    if (!vaultUnlocked) {
                        item(key = "vault_locked_gate") {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = inkPrimary,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.12f),
                                        modifier = Modifier.size(62.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                                        }
                                    }
                                    Text(
                                        text = if (appLockConfig.hasSecret) "Vault is Locked" else "Set Your Vault Passcode",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                    )
                                    Text(
                                        text = if (appLockConfig.hasSecret) {
                                            "Unlock with your App Lock ${appLockConfig.lockType.label}${if (appLockConfig.faceUnlockEnabled && appLockConfig.hasFaceTemplate) " or Face ID" else ""} to view your private gallery & hidden items."
                                        } else {
                                            "Create a PIN, Pattern, or Password shared with App Lock to keep your vault safe."
                                        },
                                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                                        color = Color.White.copy(alpha = 0.78f),
                                        textAlign = TextAlign.Center,
                                    )
                                    Button(
                                        onClick = { requestUnlockVault() },
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color.White,
                                            contentColor = inkPrimary,
                                        ),
                                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 50.dp)
                                            .testTag("vault_unlock_button"),
                                    ) {
                                        Icon(
                                            if (appLockConfig.hasSecret) Icons.Rounded.LockOpen else Icons.Rounded.Security,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = if (appLockConfig.hasSecret) "Unlock Vault" else "Set Vault Passcode",
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // Segmented Tabs: Gallery | Files | Apps
                        item(key = "vault_tabs") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                VaultTab.entries.forEach { tab ->
                                    val selected = activeTab == tab
                                    val count = when (tab) {
                                        VaultTab.MEDIA -> allMediaItems.size
                                        VaultTab.FILES -> allFileItems.size
                                        VaultTab.APPS -> vaultConfig.hiddenAppPackages.size
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (selected) inkPrimary else surfaceSubtle,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(50))
                                            .clickable { activeTab = tab }
                                            .testTag("vault_tab_${tab.name.lowercase(Locale.US)}"),
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                            Text(
                                                text = "${tab.label} ($count)",
                                                color = if (selected) Color.White else inkPrimary,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        when (activeTab) {
                            VaultTab.MEDIA -> {
                                item(key = "vault_gallery_controls") {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Button(
                                            onClick = {
                                                mediaPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
                                                )
                                            },
                                            shape = RoundedCornerShape(50),
                                            colors = ButtonDefaults.buttonColors(containerColor = inkPrimary, contentColor = Color.White),
                                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 50.dp)
                                                .testTag("vault_add_media_button"),
                                        ) {
                                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text("Hide Photos & Videos", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                        }

                                        if (allMediaItems.isNotEmpty()) {
                                            OutlinedTextField(
                                                value = mediaSearchQuery,
                                                onValueChange = { mediaSearchQuery = it },
                                                placeholder = { Text("Search hidden photos & videos…") },
                                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                                trailingIcon = {
                                                    if (mediaSearchQuery.isNotEmpty()) {
                                                        IconButton(onClick = { mediaSearchQuery = "" }) {
                                                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                                        }
                                                    }
                                                },
                                                singleLine = true,
                                                shape = RoundedCornerShape(50),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("vault_gallery_search_input"),
                                            )

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                VaultMediaFilter.entries.forEach { filter ->
                                                    val selected = mediaFilter == filter
                                                    Surface(
                                                        shape = RoundedCornerShape(50),
                                                        color = if (selected) inkPrimary else surfaceSubtle,
                                                        modifier = Modifier
                                                            .heightIn(min = 40.dp)
                                                            .clip(RoundedCornerShape(50))
                                                            .clickable { mediaFilter = filter },
                                                    ) {
                                                        Box(
                                                            contentAlignment = Alignment.Center,
                                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                                        ) {
                                                            Text(
                                                                text = filter.label,
                                                                color = if (selected) Color.White else inkPrimary,
                                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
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

                                if (filteredMediaItems.isEmpty()) {
                                    item(key = "vault_media_empty") {
                                        VaultEmptyCard(
                                            icon = Icons.Rounded.Image,
                                            title = if (allMediaItems.isEmpty()) "Your Private Gallery is Empty" else "No matching photos or videos",
                                            subtitle = if (allMediaItems.isEmpty()) {
                                                "Tap Hide Photos & Videos to encrypt media and browse it right here with zoom, swipe, and full privacy."
                                            } else {
                                                "Try clearing your search or switching filters."
                                            },
                                        )
                                    }
                                } else {
                                    items(
                                        items = mediaRows,
                                        key = { row -> row.joinToString("_") { it.id } },
                                    ) { rowItems ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            for (i in 0 until 3) {
                                                val item = rowItems.getOrNull(i)
                                                if (item != null) {
                                                    VaultGalleryTile(
                                                        item = item,
                                                        onOpen = { viewingItemId = item.id },
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                } else {
                                                    Spacer(Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            VaultTab.FILES -> {
                                item(key = "vault_add_files") {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Button(
                                            onClick = { filePickerLauncher.launch(arrayOf("*/*")) },
                                            shape = RoundedCornerShape(50),
                                            colors = ButtonDefaults.buttonColors(containerColor = inkPrimary, contentColor = Color.White),
                                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 50.dp)
                                                .testTag("vault_add_files_button"),
                                        ) {
                                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text("Hide Documents & Files", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                        }
                                        if (allFileItems.isNotEmpty()) {
                                            OutlinedTextField(
                                                value = fileSearchQuery,
                                                onValueChange = { fileSearchQuery = it },
                                                placeholder = { Text("Search hidden files…") },
                                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                                singleLine = true,
                                                shape = RoundedCornerShape(50),
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        }
                                    }
                                }
                                if (filteredFileItems.isEmpty()) {
                                    item(key = "vault_files_empty") {
                                        VaultEmptyCard(
                                            icon = Icons.Rounded.InsertDriveFile,
                                            title = "No Hidden Files Yet",
                                            subtitle = "Encrypt PDFs, audio notes, archives, and private documents away from file managers.",
                                        )
                                    }
                                } else {
                                    items(filteredFileItems, key = { it.id }) { item ->
                                        VaultFileRow(
                                            item = item,
                                            onOpen = { viewingItemId = item.id },
                                        )
                                    }
                                }
                            }

                            VaultTab.APPS -> {
                                item(key = "vault_apps_controls") {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Surface(shape = RoundedCornerShape(14.dp), color = surfaceSubtle, modifier = Modifier.fillMaxWidth()) {
                                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Text(
                                                    text = "True Launcher Hiding (System Limit)",
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = inkPrimary,
                                                )
                                                Text(
                                                    text = "Android blocks regular apps from deleting another app's icon from the Home Screen drawer. To make an icon completely vanish from your phone, toggle it inside your phone's built-in Hide Apps / Private Space below — Smilesleep also silently blocks & conceals it using the Stealth Mode you choose.",
                                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                                                    color = inkSecondary,
                                                )
                                                if (!hasUsageAccess || !hasOverlayAccess) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            if (!hasUsageAccess) SmartControlsPermissions.openUsageAccessSettings(context)
                                                            else SmartControlsPermissions.openOverlaySettings(context)
                                                        },
                                                        shape = RoundedCornerShape(50),
                                                        border = BorderStroke(1.dp, dividerColor),
                                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                                    ) {
                                                        Text(
                                                            text = if (!hasUsageAccess) "Allow Usage Access" else "Allow Overlay Access",
                                                            color = inkPrimary,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1,
                                                            softWrap = false,
                                                        )
                                                    }
                                                }
                                                Button(
                                                    onClick = {
                                                        if (!SmartControlsPermissions.openSystemPrivacySettings(context)) {
                                                            Toast.makeText(context, "Open Phone Settings → Privacy → Hide Apps.", Toast.LENGTH_SHORT).show()
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(50),
                                                    colors = ButtonDefaults.buttonColors(containerColor = inkPrimary, contentColor = Color.White),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 48.dp)
                                                        .testTag("vault_oem_hide_apps_button"),
                                                ) {
                                                    Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(8.dp))
                                                    Text(
                                                        text = "Open Phone Hide Apps Settings",
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                    )
                                                }
                                            }
                                        }

                                        // Stealth Cover Mode (never mentions Smilesleep!)
                                        Surface(shape = RoundedCornerShape(14.dp), color = Color.White, border = BorderStroke(1.dp, dividerColor), modifier = Modifier.fillMaxWidth()) {
                                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text(
                                                    text = "When Someone Opens a Vaulted App",
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = inkPrimary,
                                                )
                                                Text(
                                                    text = vaultConfig.hiddenAppCoverMode.description,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = inkSecondary,
                                                )
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    HiddenAppCoverMode.entries.forEach { mode ->
                                                        val selected = vaultConfig.hiddenAppCoverMode == mode
                                                        Surface(
                                                            shape = RoundedCornerShape(50),
                                                            color = if (selected) inkPrimary else surfaceSubtle,
                                                            modifier = Modifier
                                                                .heightIn(min = 44.dp)
                                                                .clip(RoundedCornerShape(50))
                                                                .clickable {
                                                                    SmartVaultPrefs.updateSettings(context) {
                                                                        it.copy(hiddenAppCoverMode = mode)
                                                                    }
                                                                }
                                                                .testTag("vault_cover_mode_${mode.id}"),
                                                        ) {
                                                            Box(
                                                                contentAlignment = Alignment.Center,
                                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                                            ) {
                                                                Text(
                                                                    text = mode.label,
                                                                    color = if (selected) Color.White else inkPrimary,
                                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                                    maxLines = 1,
                                                                    softWrap = false,
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("Hide from app search", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = inkPrimary)
                                                Text("Removes vaulted apps from App Lock & Focus search lists", style = MaterialTheme.typography.labelSmall, color = inkSecondary)
                                            }
                                            Switch(
                                                checked = vaultConfig.hideAppsFromSearch,
                                                onCheckedChange = { checked ->
                                                    SmartVaultPrefs.updateSettings(context) { it.copy(hideAppsFromSearch = checked) }
                                                },
                                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = inkPrimary),
                                            )
                                        }

                                        OutlinedTextField(
                                            value = appSearchQuery,
                                            onValueChange = { appSearchQuery = it },
                                            placeholder = { Text("Search apps to hide in Vault…") },
                                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                            trailingIcon = {
                                                if (appSearchQuery.isNotEmpty()) {
                                                    IconButton(onClick = { appSearchQuery = "" }) {
                                                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                                    }
                                                }
                                            },
                                            singleLine = true,
                                            shape = RoundedCornerShape(50),
                                            modifier = Modifier.fillMaxWidth().testTag("vault_apps_search_input"),
                                        )
                                    }
                                }

                                if (loadingApps) {
                                    item(key = "vault_apps_loading") {
                                        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                                            CircularProgressIndicator(color = inkPrimary)
                                        }
                                    }
                                } else {
                                    items(filteredApps, key = { it.packageName }) { app ->
                                        val hidden = app.packageName in vaultConfig.hiddenAppPackages
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (hidden) surfaceSubtle else Color.White,
                                            border = BorderStroke(1.dp, if (hidden) inkPrimary.copy(alpha = 0.25f) else dividerColor),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            ) {
                                                if (app.icon != null) {
                                                    Image(
                                                        bitmap = app.icon,
                                                        contentDescription = "${app.label} icon",
                                                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)),
                                                    )
                                                } else {
                                                    Box(
                                                        modifier = Modifier.size(40.dp).clip(CircleShape).background(surfaceSubtle),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        Icon(Icons.Rounded.Apps, contentDescription = null, tint = inkPrimary)
                                                    }
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = app.label,
                                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                        color = inkPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Text(
                                                        text = if (hidden) "Stealth protected in Vault" else app.packageName,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (hidden) Color(0xFF0F7B3F) else inkSecondary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                                if (hidden) {
                                                    TextButton(
                                                        onClick = {
                                                            SmartControlsService.markAppUnlocked(app.packageName)
                                                            val launch = context.packageManager.getLaunchIntentForPackage(app.packageName)
                                                            if (launch != null) {
                                                                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                                runCatching { context.startActivity(launch) }
                                                            } else {
                                                                Toast.makeText(context, "Could not launch ${app.label}.", Toast.LENGTH_SHORT).show()
                                                            }
                                                        },
                                                        modifier = Modifier.heightIn(min = 48.dp),
                                                    ) {
                                                        Icon(Icons.Rounded.OpenInNew, contentDescription = "Open ${app.label}", tint = inkPrimary, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("Open", color = inkPrimary, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                                    }
                                                }
                                                Switch(
                                                    checked = hidden,
                                                    onCheckedChange = { hide ->
                                                        SmartVaultPrefs.toggleHiddenApp(context, app.packageName, hide)
                                                    },
                                                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = inkPrimary),
                                                    modifier = Modifier.testTag("vault_app_switch_${app.packageName}"),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }

        // Solid black App Switcher / Recents Privacy Curtain overlay
        if (isAppInBackground) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Protected Vault",
                    tint = Color.White.copy(alpha = 0.25f),
                    modifier = Modifier.size(44.dp),
                )
            }
        }
    }

    if (showSetupPasscodeDialog) {
        AppLockSecretSetupDialog(
            lockType = appLockConfig.lockType,
            showInput = appLockConfig.visibilityEnabled,
            hapticSoundEnabled = appLockConfig.hapticSoundEnabled,
            onDismiss = { showSetupPasscodeDialog = false },
            onSave = { secret ->
                AppLockPrefs.saveSecret(context, appLockConfig.lockType, secret)
                showSetupPasscodeDialog = false
                vaultUnlocked = true
                Toast.makeText(context, "Vault & App Lock passcode saved!", Toast.LENGTH_SHORT).show()
            },
        )
    }

    viewingItemId?.let { targetId ->
        val viewerPool = if (activeTab == VaultTab.FILES) filteredFileItems else filteredMediaItems
        SmartVaultViewerDialog(
            items = viewerPool,
            initialItemId = targetId,
            onDismiss = { viewingItemId = null },
            onUnhide = { target ->
                viewingItemId = null
                scope.launch {
                    working = true
                    workingLabel = "Unhiding ${target.displayName}…"
                    val res = SmartVaultPrefs.restoreItemToDevice(context, target)
                    working = false
                    res.onSuccess { where ->
                        Toast.makeText(context, "Unhidden back to $where!", Toast.LENGTH_LONG).show()
                    }.onFailure { err ->
                        Toast.makeText(context, err.message ?: "Unhide failed.", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onDelete = { target ->
                viewingItemId = null
                scope.launch {
                    SmartVaultPrefs.deleteVaultItem(context, target)
                    Toast.makeText(context, "Deleted permanently from Vault.", Toast.LENGTH_SHORT).show()
                }
            },
        )
    }
}

@Composable
private fun VaultFeatureChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE5E5E5)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = null, tint = Color(0xFF0F0F0F), modifier = Modifier.size(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold),
                color = Color(0xFF0F0F0F),
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun VaultGalleryTile(
    item: VaultMediaItem,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var thumbBitmap by remember(item.id) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(item.id, item.thumbFileName) {
        if (item.thumbFileName.isNotBlank()) {
            thumbBitmap = SmartVaultPrefs.loadDecryptedThumbnail(context, item)?.asImageBitmap()
        }
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFFECECEC))
            .clickable(onClick = onOpen)
            .testTag("vault_gallery_tile_${item.id}"),
    ) {
        if (thumbBitmap != null) {
            Image(
                bitmap = thumbBitmap!!,
                contentDescription = item.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (item.type == VaultItemType.VIDEO) Icons.Rounded.PlayCircle else Icons.Rounded.Image,
                    contentDescription = null,
                    tint = Color(0xFF606060),
                    modifier = Modifier.size(28.dp),
                )
            }
        }

        // Subtle bottom scrim + VIDEO badge for real gallery look
        if (item.type == VaultItemType.VIDEO) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))),
                    )
                    .padding(horizontal = 6.dp, vertical = 5.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Video",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "VIDEO",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                }
            }
        }

        if (item.backedUpToFolder) {
            Surface(
                shape = CircleShape,
                color = Color(0xFF0F7B3F),
                border = BorderStroke(1.dp, Color.White),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .size(10.dp),
            ) {}
        }
    }
}

@Composable
private fun VaultFileRow(
    item: VaultMediaItem,
    onOpen: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE5E5E5)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onOpen)
            .testTag("vault_item_row_${item.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFF2F2F2)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Description, contentDescription = null, tint = Color(0xFF0F0F0F), modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.displayName,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color(0xFF0F0F0F),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "${item.type.label} • ${SmartVaultPrefs.formatSize(item.sizeBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF606060),
                    )
                    if (item.backedUpToFolder) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Backed up to survival folder",
                            tint = Color(0xFF0F7B3F),
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultEmptyCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFF6F6F6),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(icon, contentDescription = null, tint = Color(0xFF606060), modifier = Modifier.size(32.dp))
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = Color(0xFF0F0F0F))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF606060),
                textAlign = TextAlign.Center,
            )
        }
    }
}
