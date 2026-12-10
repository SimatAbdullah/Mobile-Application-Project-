package com.example.loopit.ui.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.example.loopit.MainActivity
import com.example.loopit.R

/** Only call from a real saved event or a scheduled reminder. */
object LoopitNotificationSender {
    private const val ACTIVITY_CHANNEL = "loopit_activity_v1"
    private const val REMINDERS_CHANNEL = "loopit_reminders_v1"

    fun pointsEarned(context: Context, recordId: Long, points: Int, device: String) {
        if (points <= 0) return
        post(
            context, ACTIVITY_CHANNEL,
            R.string.qn_channel_activity, R.string.qn_channel_activity_description,
            context.getString(R.string.qn_push_points_title),
            context.getString(R.string.qn_push_points_body, points, device),
            tag = "loopit_points",
            id = (recordId % Int.MAX_VALUE).toInt().coerceAtLeast(1)
        )
    }

    fun badgeEarned(context: Context, title: String, sequenceId: Int) {
        post(
            context, ACTIVITY_CHANNEL,
            R.string.qn_channel_activity, R.string.qn_channel_activity_description,
            context.getString(R.string.qn_push_badge_title),
            context.getString(R.string.qn_push_badge_body, title),
            tag = "loopit_badge",
            id = sequenceId
        )
    }

    fun newCollectionPoint(context: Context, name: String, pointId: Int) {
        post(
            context, ACTIVITY_CHANNEL,
            R.string.qn_channel_activity, R.string.qn_channel_activity_description,
            context.getString(R.string.qn_push_collection_title),
            context.getString(R.string.qn_push_collection_body, name),
            tag = "loopit_collection",
            id = pointId
        )
    }

    fun recyclingReminder(context: Context, userId: String) {
        post(
            context, REMINDERS_CHANNEL,
            R.string.qn_channel_reminders, R.string.qn_channel_reminders_description,
            context.getString(R.string.qn_push_reminder_title),
            context.getString(R.string.qn_push_reminder_body),
            tag = "loopit_reminder",
            id = userId.hashCode()
        )
    }

    /** Hide notifications from the previous account when signing out. */
    fun clearVisibleNotifications(context: Context) {
        context.getSystemService(NotificationManager::class.java).cancelAll()
    }

    private fun post(
        context: Context,
        channelId: String,
        channelName: Int,
        channelDescription: Int,
        title: String,
        message: String,
        tag: String,
        id: Int
    ) {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return

        val manager = context.getSystemService(NotificationManager::class.java)
        if (!manager.areNotificationsEnabled()) return
        manager.createNotificationChannel(
            NotificationChannel(
                channelId,
                context.getString(channelName),
                if (channelId == ACTIVITY_CHANNEL) NotificationManager.IMPORTANCE_HIGH
                else NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(channelDescription)
            }
        )
        if (manager.getNotificationChannel(channelId)?.importance == NotificationManager.IMPORTANCE_NONE) return

        val openApp = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = Notification.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setAutoCancel(true)
            .setContentIntent(openApp)
            .build()
        try {
            manager.notify(tag, id, notification)
        } catch (_: SecurityException) {
            // A denied OS permission never blocks saving a recycling record.
        }
    }
}
