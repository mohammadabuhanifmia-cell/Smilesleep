package com.example.arena

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import com.example.R
import com.example.SmilesleepApplication
import com.example.util.AppIconManager
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ArenaNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val chatId = intent.getStringExtra(ArenaNotificationHelper.EXTRA_ARENA_CHAT_ID) ?: return
        val notifId = intent.getIntExtra(
            ArenaNotificationHelper.EXTRA_NOTIFICATION_ID,
            ArenaNotificationHelper.notificationIdForChat(chatId),
        )
        val pending = goAsync()
        val app = context.applicationContext as? SmilesleepApplication
        val repo = app?.repository

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
                if (repo != null && !uid.isNullOrBlank()) {
                    when (action) {
                        ArenaNotificationHelper.ACTION_ARENA_MARK_READ -> {
                            repo.cloudArena.markAllUnreadInChatAsRead(chatId, uid)
                            NotificationManagerCompat.from(context).cancel(notifId)
                        }
                        ArenaNotificationHelper.ACTION_ARENA_REPLY -> {
                            val results = RemoteInput.getResultsFromIntent(intent)
                            val replyText = results
                                ?.getCharSequence(ArenaNotificationHelper.KEY_ARENA_REPLY_TEXT)
                                ?.toString()
                                ?.trim()
                                .orEmpty()
                            if (replyText.isNotEmpty()) {
                                repo.cloudArena.markAllUnreadInChatAsRead(chatId, uid)
                                val sendRes = repo.cloudArena.sendQuickReplyFromNotification(chatId, replyText)
                                if (sendRes.isSuccess) {
                                    NotificationManagerCompat.from(context).cancel(notifId)
                                } else {
                                    val updated = NotificationCompat.Builder(
                                        context,
                                        ArenaNotificationHelper.CHANNEL_ARENA_CHAT,
                                    )
                                        .setSmallIcon(R.drawable.ic_stat_smilesleep)
                                        .setLargeIcon(AppIconManager.getActiveIconBitmap(context))
                                        .setContentTitle("Reply could not send")
                                        .setContentText(sendRes.exceptionOrNull()?.localizedMessage ?: "Open Chat Arena to retry.")
                                        .setAutoCancel(true)
                                        .build()
                                    runCatching { NotificationManagerCompat.from(context).notify(notifId, updated) }
                                }
                            }
                        }
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }
}
