package com.example.smartcontrols

import android.app.AppOpsManager
import android.app.NotificationManager
import android.app.admin.DevicePolicyManager
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings

/**
 * Centralized checks and Settings launchers for Play-Protect-safe permissions
 * powering App Lock, Focus Mode, and Double-Tap Screen Off & Turn On.
 */
object SmartControlsPermissions {

    fun hasUsageStatsAccess(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName,
                )
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName,
                )
            }
        }.getOrDefault(AppOpsManager.MODE_IGNORED)

        if (mode == AppOpsManager.MODE_ALLOWED) return true
        if (mode == AppOpsManager.MODE_DEFAULT) {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return false
            val now = System.currentTimeMillis()
            val stats = runCatching {
                usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 60_000L, now)
            }.getOrNull()
            return !stats.isNullOrEmpty()
        }
        return false
    }

    fun openUsageAccessSettings(context: Context): Boolean {
        val withPkg = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(withPkg)
            true
        }.getOrElse {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
                true
            }.getOrDefault(false)
        }
    }

    fun hasOverlayPermission(context: Context): Boolean =
        runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false)

    fun openOverlaySettings(context: Context): Boolean {
        val withPkg = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}"),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(withPkg)
            true
        }.getOrElse {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
                true
            }.getOrDefault(false)
        }
    }

    fun hasDndPolicyAccess(context: Context): Boolean {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
        return runCatching { nm.isNotificationPolicyAccessGranted }.getOrDefault(false)
    }

    fun openDndPolicySettings(context: Context): Boolean {
        val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrElse {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
                true
            }.getOrDefault(false)
        }
    }

    fun adminComponent(context: Context): ComponentName =
        ComponentName(context, SmartDeviceAdminReceiver::class.java)

    fun isDeviceAdminActive(context: Context): Boolean {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager ?: return false
        return runCatching { dpm.isAdminActive(adminComponent(context)) }.getOrDefault(false)
    }

    /**
     * Builds ACTION_ADD_DEVICE_ADMIN WITHOUT FLAG_ACTIVITY_NEW_TASK so ActivityResultLauncher /
     * startActivityForResult preserves calling identity on Oppo/Realme/ColorOS, Samsung, Xiaomi, etc.
     */
    fun buildDeviceAdminPromptIntent(context: Context): Intent =
        Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent(context))
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "Allows Smilesleep's Double-Tap Screen Off zone to turn off and lock your display instantly. Never reads, modifies, or erases your data.",
            )
        }

    fun openDeviceAdminPrompt(context: Context): Boolean {
        val baseIntent = buildDeviceAdminPromptIntent(context)
        if (context is android.app.Activity) {
            return runCatching {
                @Suppress("DEPRECATION")
                context.startActivityForResult(baseIntent, REQ_CODE_DEVICE_ADMIN)
                true
            }.getOrElse { openDeviceAdminSettings(context) }
        }
        return openDeviceAdminSettings(context)
    }

    /**
     * Fallback that opens Android's Device Admin Apps list directly so users on strict ROMs
     * can toggle "Smilesleep Quick Screen Lock" manually without the popup auto-closing.
     */
    fun openDeviceAdminSettings(context: Context): Boolean {
        val candidates = listOf(
            Intent("android.app.action.DEVICE_ADMIN_SETTINGS"),
            Intent(Settings.ACTION_SECURITY_SETTINGS),
            Intent(Settings.ACTION_SETTINGS),
        )
        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val opened = runCatching {
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (opened) return true
        }
        return false
    }

    /**
     * Best-effort launcher into OEM Privacy / Hide Apps / Private Space settings where Android allows
     * physically hiding an app icon from the home screen & system app drawer.
     */
    fun openSystemPrivacySettings(context: Context): Boolean {
        val componentTargets = listOf(
            // ColorOS / Realme / OnePlus Hide Apps & Privacy Safe
            "com.coloros.safecenter" to "com.coloros.privacypermissionsentry.PermissionTopActivity",
            "com.oplus.safecenter" to "com.oplus.safecenter.privacy.view.ExchangeActivity",
            // Samsung Secure Folder / Home Hide Apps
            "com.samsung.knox.securefolder" to "com.samsung.knox.securefolder.presentation.switcher.view.B2CStoreActivity",
            // Xiaomi / HyperOS Hidden Apps
            "com.miui.securitycenter" to "com.miui.appmanager.ApplicationsDetailsActivity",
        )
        for ((pkg, cls) in componentTargets) {
            val intent = Intent().apply {
                component = ComponentName(pkg, cls)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { context.startActivity(intent); true }.getOrDefault(false)) {
                return true
            }
        }
        val candidates = listOf(
            Intent("android.settings.PRIVATE_SPACE_SETTINGS"),
            Intent(Settings.ACTION_PRIVACY_SETTINGS),
            Intent(Settings.ACTION_SECURITY_SETTINGS),
            Intent(Settings.ACTION_SETTINGS),
        )
        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val opened = runCatching {
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (opened) return true
        }
        return false
    }

    private const val REQ_CODE_DEVICE_ADMIN = 9514
}
