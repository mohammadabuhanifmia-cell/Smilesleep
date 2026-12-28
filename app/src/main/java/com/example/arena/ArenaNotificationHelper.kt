package com.example.arena

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.os.Build
import android.util.Base64
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.app.RemoteInput
import androidx.core.graphics.drawable.IconCompat
import com.example.MainActivity
import com.example.R
import com.example.alarm.ReminderScheduler
import com.example.data.GLOBAL_SLEEP_ARENA_CHAT_ID
import com.example.data.NotificationTarget
import com.example.util.PermissionHelper

object ArenaNotificationHelper {
    const val CHANNEL_ARENA_CHAT = "smilesleep_arena_chat"
    const val ACTION_ARENA_REPLY = "com.example.smilesleep.ACTION_ARENA_REPLY"
    const val ACTION_ARENA_MARK_READ = "com.example.smilesleep.ACTION_ARENA_MARK_READ"
    const val KEY_ARENA_REPLY_TEXT = "key_arena_reply_text"
    const val EXTRA_ARENA_CHAT_ID = "extra_arena_chat_id"
    const val EXTRA_ARENA_ROOM_TITLE = "extra_arena_room_title"
    const val EXTRA_NOTIFICATION_ID = "extra_arena_notif_id"
    const val EXTRA_FRIEND_DUEL_ID = "extra_friend_duel_id"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL_ARENA_CHAT) == null) {
                val ch = NotificationChannel(
                    CHANNEL_ARENA_CHAT,
                    "Chat Arena Messages",
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = "WhatsApp-style direct replies and unread badges from Chat Arena."
                    enableVibration(true)
                }
                nm.createNotificationChannel(ch)
            }
        }
    }

    fun notificationIdForChat(chatId: String): Int =
        9300 + ((chatId.hashCode() and 0x7FFFFFFF) % 600)

    fun notificationIdForDuel(duelId: String): Int =
        9950 + ((duelId.hashCode() and 0x7FFFFFFF) % 400)

    fun cancelForChat(context: Context, chatId: String) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(notificationIdForChat(chatId))
        }
    }

    fun cancelDuelReminderNotification(context: Context, duelId: String) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(notificationIdForDuel(duelId))
        }
    }

    fun showDuelReminderNotification(
        context: Context,
        duelId: String,
        chatId: String,
        fromName: String,
    ) {
        ensureChannel(context)
        if (!PermissionHelper.hasNotificationsPermission(context)) return

        val notifId = notificationIdForDuel(duelId)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(ReminderScheduler.EXTRA_OPEN_TARGET, NotificationTarget.CHAT_ARENA.name)
            putExtra(EXTRA_ARENA_CHAT_ID, chatId)
            putExtra(EXTRA_FRIEND_DUEL_ID, duelId)
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val soundUri = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION)
        val builder = NotificationCompat.Builder(context, CHANNEL_ARENA_CHAT)
            .setSmallIcon(R.drawable.ic_stat_smilesleep)
            .setContentTitle("$fromName is waiting in Memory Duel!")
            .setContentText("Tap to jump back into your live duel now.")
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSound(soundUri)
            .setAutoCancel(true)
            .setTimeoutAfter(8_000L)
            .setContentIntent(openPendingIntent)

        runCatching {
            NotificationManagerCompat.from(context).notify(notifId, builder.build())
        }
    }

    fun showIncomingMessageNotification(
        context: Context,
        chatId: String,
        roomTitle: String,
        senderName: String,
        senderAvatarBase64: String?,
        messageText: String,
        messageId: String,
        timestampMs: Long,
        myDisplayName: String,
    ) {
        ensureChannel(context)
        if (!PermissionHelper.hasNotificationsPermission(context)) return

        val notifId = notificationIdForChat(chatId)
        val avatarBitmap = buildCircularAvatarBitmap(senderAvatarBase64, senderName)
        val senderPerson = Person.Builder()
            .setName(senderName)
            .apply {
                if (avatarBitmap != null) {
                    setIcon(IconCompat.createWithBitmap(avatarBitmap))
                }
            }
            .build()
        val selfPerson = Person.Builder().setName(myDisplayName.ifBlank { "You" }).build()

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(ReminderScheduler.EXTRA_OPEN_TARGET, NotificationTarget.CHAT_ARENA.name)
            putExtra(EXTRA_ARENA_CHAT_ID, chatId)
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val markReadIntent = Intent(context, ArenaNotificationReceiver::class.java).apply {
            action = ACTION_ARENA_MARK_READ
            putExtra(EXTRA_ARENA_CHAT_ID, chatId)
            putExtra(EXTRA_NOTIFICATION_ID, notifId)
        }
        val markReadPendingIntent = PendingIntent.getBroadcast(
            context,
            notifId + 1000,
            markReadIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val remoteInput = RemoteInput.Builder(KEY_ARENA_REPLY_TEXT)
            .setLabel("Reply to $senderName...")
            .build()
        val replyIntent = Intent(context, ArenaNotificationReceiver::class.java).apply {
            action = ACTION_ARENA_REPLY
            putExtra(EXTRA_ARENA_CHAT_ID, chatId)
            putExtra(EXTRA_ARENA_ROOM_TITLE, roomTitle)
            putExtra(EXTRA_NOTIFICATION_ID, notifId)
        }
        val replyFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val replyPendingIntent = PendingIntent.getBroadcast(
            context,
            notifId + 2000,
            replyIntent,
            replyFlags,
        )

        val style = NotificationCompat.MessagingStyle(selfPerson)
        if (chatId == GLOBAL_SLEEP_ARENA_CHAT_ID) {
            style.setConversationTitle("Sleep Arena Lounge")
            style.setGroupConversation(true)
        }
        style.addMessage(messageText, timestampMs, senderPerson)

        val replyAction = NotificationCompat.Action.Builder(
            android.R.drawable.ic_menu_send,
            "Reply",
            replyPendingIntent,
        )
            .addRemoteInput(remoteInput)
            .setAllowGeneratedReplies(true)
            .build()

        val markReadAction = NotificationCompat.Action.Builder(
            android.R.drawable.checkbox_on_background,
            "Mark as read",
            markReadPendingIntent,
        ).build()

        val builder = NotificationCompat.Builder(context, CHANNEL_ARENA_CHAT)
            .setSmallIcon(R.drawable.ic_stat_smilesleep)
            .setStyle(style)
            .setContentTitle(senderName)
            .setContentText(messageText)
            .apply {
                if (avatarBitmap != null) setLargeIcon(avatarBitmap)
            }
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openPendingIntent)
            .addAction(replyAction)
            .addAction(markReadAction)

        runCatching {
            NotificationManagerCompat.from(context).notify(notifId, builder.build())
        }
    }

    private fun buildCircularAvatarBitmap(base64: String?, fallbackName: String): Bitmap? {
        val rawBitmap = if (!base64.isNullOrBlank()) {
            runCatching {
                val bytes = Base64.decode(base64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }.getOrNull()
        } else {
            null
        }

        val size = 128
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        if (rawBitmap != null) {
            val rect = Rect(0, 0, size, size)
            paint.color = Color.WHITE
            canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)
            paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
            canvas.drawBitmap(rawBitmap, null, rect, paint)
            return out
        }

        // Calm Smilesleep initials circle when no profile photo exists
        paint.color = Color.parseColor("#147CE5")
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)
        val letter = fallbackName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "S"
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 54f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        val yPos = (canvas.height / 2f) - ((textPaint.descent() + textPaint.ascent()) / 2f)
        canvas.drawText(letter, canvas.width / 2f, yPos, textPaint)
        return out
    }
}
