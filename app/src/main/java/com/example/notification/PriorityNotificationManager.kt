package com.example.notification

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.CapturedMessage

sealed interface PinNotificationResult {
    data object Pinned : PinNotificationResult
    data object PermissionMissing : PinNotificationResult
    data object NotificationsDisabled : PinNotificationResult
}

/**
 * Interfaces directly with Android's [NotificationManager] to post, update,
 * inspect, and dismiss persistent, high-priority notifications for pinned messages.
 */
class PriorityNotificationManager(private val context: Context) {

    private val notificationManager: NotificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    init {
        ensureNotificationChannels()
    }

    /**
     * Creates both the High-Priority alerting channel and the Quiet persistent channel
     * on Android 8.0+ (API 26+).
     */
    fun ensureNotificationChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val priorityChannel = NotificationChannel(
            CHANNEL_ID_PRIORITY,
            context.getString(R.string.channel_priority_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_priority_description)
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 120L, 60L, 120L)
            setShowBadge(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val quietChannel = NotificationChannel(
            CHANNEL_ID_QUIET,
            context.getString(R.string.channel_silent_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.channel_silent_description)
            enableVibration(false)
            setSound(null, null)
            setShowBadge(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        notificationManager.createNotificationChannel(priorityChannel)
        notificationManager.createNotificationChannel(quietChannel)
    }

    fun hasPostNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun areNotificationsEnabled(): Boolean {
        return notificationManager.areNotificationsEnabled()
    }

    /**
     * Pins [message] in the Android notification shade as a persistent, high-priority
     * notification that stays pinned until manually dismissed via the "Dismiss Pin" action
     * or from within the app.
     */
    fun pinMessage(
        message: CapturedMessage,
        reAlert: Boolean = true
    ): PinNotificationResult {
        if (!hasPostNotificationPermission()) {
            return PinNotificationResult.PermissionMissing
        }
        if (!areNotificationsEnabled()) {
            return PinNotificationResult.NotificationsDisabled
        }

        ensureNotificationChannels()

        val channelId = if (message.highPriorityAlert) CHANNEL_ID_PRIORITY else CHANNEL_ID_QUIET
        val notificationId = notificationIdFor(message.id)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_MESSAGE_ID, message.id)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val unpinIntent = Intent(context, PinActionReceiver::class.java).apply {
            action = PinActionReceiver.ACTION_UNPIN
            putExtra(EXTRA_MESSAGE_ID, message.id)
        }
        val unpinPendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + REQUEST_CODE_UNPIN_OFFSET,
            unpinIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val copyIntent = Intent(context, PinActionReceiver::class.java).apply {
            action = PinActionReceiver.ACTION_COPY
            putExtra(EXTRA_MESSAGE_ID, message.id)
            putExtra(EXTRA_MESSAGE_BODY, message.body)
        }
        val copyPendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + REQUEST_CODE_COPY_OFFSET,
            copyIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissedIntent = Intent(context, PinActionReceiver::class.java).apply {
            action = PinActionReceiver.ACTION_DISMISSED
            putExtra(EXTRA_MESSAGE_ID, message.id)
        }
        val deletePendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + REQUEST_CODE_DISMISS_OFFSET,
            dismissedIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val sortTimestamp = Long.MAX_VALUE - (message.pinnedAt ?: System.currentTimeMillis())
        val sortKey = "00_%019d".format(sortTimestamp)
        val summaryLabel = context.getString(R.string.notification_summary_pinned, message.appName)

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_pin)
            .setColor(ACCENT_COLOR_CORAL)
            .setContentTitle(message.sender)
            .setContentText(message.body)
            .setSubText(message.appName)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(message.body)
                    .setBigContentTitle(message.sender)
                    .setSummaryText(summaryLabel)
            )
            .setPriority(
                if (message.highPriorityAlert) {
                    NotificationCompat.PRIORITY_MAX
                } else {
                    NotificationCompat.PRIORITY_DEFAULT
                }
            )
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(!reAlert)
            .setWhen(message.receivedAt)
            .setShowWhen(true)
            .setSortKey(sortKey)
            .setContentIntent(contentPendingIntent)
            .setDeleteIntent(deletePendingIntent)
            .addAction(
                R.drawable.ic_stat_unpin,
                context.getString(R.string.notification_action_unpin),
                unpinPendingIntent
            )
            .addAction(
                R.drawable.ic_stat_copy,
                context.getString(R.string.notification_action_copy),
                copyPendingIntent
            )
            .build()
            .apply {
                flags = flags or Notification.FLAG_ONGOING_EVENT or Notification.FLAG_NO_CLEAR
            }

        notificationManager.notify(NOTIFICATION_TAG, notificationId, notification)
        return PinNotificationResult.Pinned
    }

    /**
     * Dismisses a single pinned message notification from [NotificationManager].
     */
    fun unpinMessage(messageId: Long) {
        notificationManager.cancel(NOTIFICATION_TAG, notificationIdFor(messageId))
    }

    /**
     * Dismisses all pinned message notifications posted by PinBox.
     */
    fun unpinAll(messageIds: List<Long>) {
        messageIds.forEach { id ->
            notificationManager.cancel(NOTIFICATION_TAG, notificationIdFor(id))
        }
        // Also sweep any lingering tagged notifications from NotificationManager
        getActivePinnedNotificationIds().forEach { notifId ->
            notificationManager.cancel(NOTIFICATION_TAG, notifId)
        }
    }

    /**
     * Queries [NotificationManager.getActiveNotifications] to return the IDs of all
     * PinBox notifications currently active in the system shade.
     */
    fun getActivePinnedNotificationIds(): Set<Int> {
        return try {
            notificationManager.activeNotifications
                .filter { it.tag == NOTIFICATION_TAG }
                .map { it.id }
                .toSet()
        } catch (_: SecurityException) {
            emptySet()
        }
    }

    fun isMessageCurrentlyPosted(messageId: Long): Boolean {
        val targetId = notificationIdFor(messageId)
        return targetId in getActivePinnedNotificationIds()
    }

    fun notificationIdFor(messageId: Long): Int {
        return NOTIFICATION_ID_BASE + (messageId % 100_000L).toInt()
    }

    companion object {
        const val CHANNEL_ID_PRIORITY = "pinbox_priority_pinned_v1"
        const val CHANNEL_ID_QUIET = "pinbox_quiet_pinned_v1"
        const val NOTIFICATION_TAG = "pinbox_priority_pin"
        const val EXTRA_MESSAGE_ID = "extra_message_id"
        const val EXTRA_MESSAGE_BODY = "extra_message_body"

        private const val NOTIFICATION_ID_BASE = 41_000
        private const val REQUEST_CODE_UNPIN_OFFSET = 100_000
        private const val REQUEST_CODE_COPY_OFFSET = 200_000
        private const val REQUEST_CODE_DISMISS_OFFSET = 300_000
        private const val ACCENT_COLOR_CORAL = 0xFF1677FF.toInt()
    }
}
