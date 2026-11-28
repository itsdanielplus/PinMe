package com.example.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import com.example.PinBoxApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Listens for incoming phone notifications and stores the newest messages into PinBox's
 * local Room database so the user can review and pin any message as a priority notification.
 */
class MessageCaptureService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onListenerConnected() {
        super.onListenerConnected()
        activeServiceInstance = this
        _isConnected.value = true
        syncCurrentlyActiveNotifications()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        if (activeServiceInstance === this) {
            activeServiceInstance = null
        }
        _isConnected.value = false
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return
        serviceScope.launch {
            processStatusBarNotification(sbn)
        }
    }

    override fun onDestroy() {
        if (activeServiceInstance === this) {
            activeServiceInstance = null
        }
        _isConnected.value = false
        serviceScope.cancel()
        super.onDestroy()
    }

    fun syncCurrentlyActiveNotifications() {
        serviceScope.launch {
            val current = try {
                activeNotifications ?: emptyArray()
            } catch (_: SecurityException) {
                emptyArray()
            }
            current.sortedBy { it.postTime }.forEach { sbn ->
                processStatusBarNotification(sbn)
            }
        }
    }

    private suspend fun processStatusBarNotification(sbn: StatusBarNotification) {
        // Never capture our own pinned priority notifications
        if (sbn.packageName == applicationContext.packageName) return

        val notification = sbn.notification ?: return
        val app = applicationContext as? PinBoxApplication ?: return
        val repository = app.container.messageRepository
        val prefs = app.container.preferencesRepository.getPreferencesOnce()

        // Skip group summary shells to avoid capturing "3 new messages" wrapper cards
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        if (prefs.skipOngoingSystemAlerts && isLikelySystemOrOngoingAlert(notification, sbn)) {
            return
        }

        val extracted = extractSenderAndBody(notification) ?: return
        val appName = resolveAppLabel(sbn.packageName)

        repository.captureIncomingMessage(
            sender = extracted.first,
            body = extracted.second,
            appName = appName,
            packageName = sbn.packageName,
            notificationKey = sbn.key,
            receivedAt = sbn.postTime
        )
    }

    private fun isLikelySystemOrOngoingAlert(
        notification: Notification,
        sbn: StatusBarNotification
    ): Boolean {
        if (sbn.isOngoing) return true
        if ((notification.flags and Notification.FLAG_ONGOING_EVENT) != 0) return true
        if ((notification.flags and Notification.FLAG_FOREGROUND_SERVICE) != 0) return true

        val category = notification.category
        if (category == Notification.CATEGORY_TRANSPORT ||
            category == Notification.CATEGORY_SERVICE ||
            category == Notification.CATEGORY_PROGRESS ||
            category == Notification.CATEGORY_SYSTEM ||
            category == Notification.CATEGORY_STATUS
        ) {
            return true
        }
        return false
    }

    private fun extractSenderAndBody(notification: Notification): Pair<String, String>? {
        val extras = notification.extras ?: return null

        // 1. Prefer rich MessagingStyle extraction to grab the newest incoming message text
        val messagingStyle = try {
            NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notification)
        } catch (_: Throwable) {
            null
        }
        if (messagingStyle != null && messagingStyle.messages.isNotEmpty()) {
            val newest = messagingStyle.messages.last()
            val messageText = newest.text?.toString()?.trim().orEmpty()
            if (messageText.isNotBlank()) {
                val conversationTitle = messagingStyle.conversationTitle?.toString()?.trim()
                val personName = newest.person?.name?.toString()?.trim()
                val sender = when {
                    !conversationTitle.isNullOrBlank() && !personName.isNullOrBlank() &&
                        conversationTitle != personName -> "$personName · $conversationTitle"
                    !personName.isNullOrBlank() -> personName
                    !conversationTitle.isNullOrBlank() -> conversationTitle
                    else -> extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
                }
                return sender to messageText
            }
        }

        // 2. Fallback to standard notification extras
        val title = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: extras.getCharSequence(Notification.EXTRA_TITLE_BIG)?.toString()?.trim()
                ?.takeIf { it.isNotBlank() }
            ?: extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()

        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim()
        val plainText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim()
        val textLines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            ?.mapNotNull { it?.toString()?.trim()?.takeIf { line -> line.isNotBlank() } }
            ?.takeIf { it.isNotEmpty() }
            ?.joinToString("\n")
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim()

        val body = when {
            !bigText.isNullOrBlank() -> bigText
            !textLines.isNullOrBlank() -> textLines
            !plainText.isNullOrBlank() -> plainText
            !subText.isNullOrBlank() -> subText
            else -> ""
        }

        if (title.isBlank() && body.isBlank()) return null
        if (body.isBlank()) return title to title
        return title to body
    }

    private fun resolveAppLabel(packageName: String): String {
        return try {
            val pm = applicationContext.packageManager
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(packageName, 0)
            }
            pm.getApplicationLabel(appInfo).toString().ifBlank { formatPackageFallback(packageName) }
        } catch (_: Exception) {
            formatPackageFallback(packageName)
        }
    }

    private fun formatPackageFallback(packageName: String): String {
        val lastSegment = packageName.substringAfterLast('.').ifBlank { packageName }
        return lastSegment.replaceFirstChar { it.uppercase() }
    }

    companion object {
        @Volatile
        private var activeServiceInstance: MessageCaptureService? = null

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        fun isNotificationAccessGranted(context: Context): Boolean {
            val flat = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false
            val target = ComponentName(context, MessageCaptureService::class.java)
            val flattenedFull = target.flattenToString()
            val flattenedShort = target.flattenToShortString()
            return flat.split(":").any { entry ->
                entry.equals(flattenedFull, ignoreCase = true) ||
                    entry.equals(flattenedShort, ignoreCase = true) ||
                    ComponentName.unflattenFromString(entry) == target
            }
        }

        fun createNotificationAccessIntent(): Intent {
            return Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        }

        fun triggerActiveSync(context: Context): Boolean {
            val service = activeServiceInstance
            if (service != null) {
                service.syncCurrentlyActiveNotifications()
                return true
            }
            if (isNotificationAccessGranted(context)) {
                requestRebind(ComponentName(context, MessageCaptureService::class.java))
            }
            return false
        }
    }
}
