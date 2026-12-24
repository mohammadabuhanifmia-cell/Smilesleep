package com.example.update

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import java.io.File

/**
 * Fires a gentle follow-up reminder notification if a downloaded APK has not been
 * installed yet after the user closed the app.
 */
class AppUpdateReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val apkPath = intent.getStringExtra(EXTRA_APK_PATH).orEmpty()
        val versionLabel = intent.getStringExtra(EXTRA_VERSION_LABEL).orEmpty().ifBlank { "Latest" }
        val versionCode = intent.getIntExtra(EXTRA_VERSION_CODE, 0)

        // Already updated? Clean up silently.
        if (versionCode > 0 && VersionHelper.currentInstalledCode() >= versionCode) {
            AppUpdateInstaller.cleanupOldApks(context)
            AppUpdateNotificationHelper.cancelInstallNotifications(context)
            return
        }

        val file = File(apkPath)
        if (!AppUpdateInstaller.isValidApkFile(file)) {
            return
        }

        AppUpdateNotificationHelper.postReadyToInstallNotification(
            context = context,
            versionLabel = versionLabel,
            apkPath = apkPath,
            isReminder = true,
        )
    }

    companion object {
        const val EXTRA_APK_PATH = "extra_apk_path"
        const val EXTRA_VERSION_LABEL = "extra_version_label"
        const val EXTRA_VERSION_CODE = "extra_version_code"
        private const val REQUEST_CODE = 9450
        private const val DEFAULT_DELAY_MS = 2L * 60L * 60L * 1000L // 2 hours

        fun schedule(
            context: Context,
            apkPath: String,
            versionLabel: String,
            versionCode: Int,
            delayMs: Long = DEFAULT_DELAY_MS,
        ) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val pending = buildPendingIntent(context, apkPath, versionLabel, versionCode)
            val triggerAt = System.currentTimeMillis() + delayMs
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                runCatching { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending) }
                    .onFailure { am.set(AlarmManager.RTC_WAKEUP, triggerAt, pending) }
            } else {
                am.set(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            }
        }

        fun cancel(context: Context) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val pending = buildPendingIntent(context, "", "", 0)
            am.cancel(pending)
        }

        private fun buildPendingIntent(
            context: Context,
            apkPath: String,
            versionLabel: String,
            versionCode: Int,
        ): PendingIntent {
            val intent = Intent(context, AppUpdateReminderReceiver::class.java).apply {
                putExtra(EXTRA_APK_PATH, apkPath)
                putExtra(EXTRA_VERSION_LABEL, versionLabel)
                putExtra(EXTRA_VERSION_CODE, versionCode)
            }
            return PendingIntent.getBroadcast(
                context,
                REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }
}
