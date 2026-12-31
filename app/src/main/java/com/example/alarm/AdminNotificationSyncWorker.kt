package com.example.alarm

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.SmilesleepApplication
import com.example.arena.RoboModerator
import com.example.data.AdminTargetedNotification
import com.example.data.AppNotificationEntity
import com.example.data.NotificationTarget
import com.example.data.RoboBroadcast
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit

/**
 * Periodic WorkManager sync worker that checks Firestore for unseen `admin_notifications`
 * and `robo_broadcasts` while the app is backgrounded or not actively open.
 *
 * NOTE: Because Firebase Cloud Messaging (FCM) and Cloud Functions are not configured
 * in this project, background delivery runs on Android's WorkManager schedule (15-min min interval)
 * rather than instant push when the app is force-killed or dozed.
 */
class AdminNotificationSyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val app = applicationContext as? SmilesleepApplication ?: return@withContext Result.success()
        val repo = app.repository
        val uid = Firebase.auth.currentUser?.uid
        val prefs = repo.preferencesFlow.first()
        val countryCode = prefs.preferredCountryCode.ifBlank { prefs.homeServerCode }.uppercase()

        runCatching {
            // 1. Sync unseen targeted Admin Notifications
            val notifsRes = repo.cloudAdminExtras.fetchMatchingAdminNotifications(uid, countryCode)
            notifsRes.getOrNull().orEmpty().forEach { notif ->
                if (notif.id !in prefs.seenAdminNotificationIds && notif.matchesUser(uid, countryCode)) {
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
                    postAdminOsNotification(applicationContext, notif)
                }
            }

            // 2. Sync unseen Robo Broadcasts into local Robo channel
            val roboRes = repo.cloudAdminExtras.fetchLatestRoboBroadcasts(25)
            val matchingBroadcasts = roboRes.getOrNull().orEmpty()
                .filter { it.matchesUser(countryCode) && it.id !in prefs.seenRoboBroadcastIds }
                .sortedBy { it.createdAtMs }
            if (matchingBroadcasts.isNotEmpty()) {
                val existing = RoboModerator.parsePrivateMessages(prefs.roboPrivateMessagesJson).toMutableList()
                var changed = false
                matchingBroadcasts.forEach { bc ->
                    val stableId = "robo_bc_${bc.id}"
                    if (existing.none { it.id == stableId }) {
                        val header = if (bc.tag.isNotBlank()) "[${bc.tag.uppercase()}]\n" else ""
                        existing += RoboModerator.buildRoboMessage(
                            chatId = RoboModerator.ROBO_CHAT_ID,
                            text = "$header${bc.message}",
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
                    repo.preferencesStore.setRoboPrivateMessagesJson(RoboModerator.encodePrivateMessages(existing))
                }
            }
        }

        Result.success()
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "smilesleep_admin_notif_sync"
        const val CHANNEL_ID = "smilesleep_admin_announcements"

        fun schedulePeriodic(context: Context) {
            runCatching {
                val constraints = Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
                val req = PeriodicWorkRequestBuilder<AdminNotificationSyncWorker>(15, TimeUnit.MINUTES)
                    .setConstraints(constraints)
                    .build()
                WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                    UNIQUE_WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    req,
                )
            }
        }

        private fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
                val ch = NotificationChannel(
                    CHANNEL_ID,
                    "Smilesleep Announcements",
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = "Official updates and notices from the Smilesleep team."
                }
                nm.createNotificationChannel(ch)
            }
        }

        private fun loadBitmapSafely(urlString: String): Bitmap? {
            if (!urlString.startsWith("https://")) return null
            return runCatching {
                val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 7000
                    instanceFollowRedirects = true
                    doInput = true
                }
                conn.connect()
                if (conn.responseCode in 200..299) {
                    conn.inputStream.use { BitmapFactory.decodeStream(it) }
                } else {
                    null
                }
            }.getOrNull()
        }

        suspend fun postAdminOsNotification(
            context: Context,
            notif: AdminTargetedNotification,
        ) = withContext(Dispatchers.IO) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return@withContext
            }
            ensureChannel(context)
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pi = PendingIntent.getActivity(
                context,
                notif.id.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val bitmap = if (notif.imageUrl.startsWith("https://")) loadBitmapSafely(notif.imageUrl) else null
            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(notif.title)
                .setContentText(notif.message)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pi)
            if (bitmap != null) {
                builder.setLargeIcon(bitmap)
                builder.setStyle(
                    NotificationCompat.BigPictureStyle()
                        .bigPicture(bitmap)
                        .bigLargeIcon(null as Bitmap?)
                        .setSummaryText(notif.message),
                )
            } else {
                builder.setStyle(NotificationCompat.BigTextStyle().bigText(notif.message))
            }
            runCatching {
                NotificationManagerCompat.from(context).notify(
                    (notif.id.hashCode() and 0x7FFFFFFF).coerceAtLeast(1000),
                    builder.build(),
                )
            }
        }
    }
}
