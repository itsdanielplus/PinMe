package com.example.data

import com.example.notification.PinNotificationResult
import com.example.notification.PriorityNotificationManager
import kotlinx.coroutines.flow.Flow

class MessageRepository(
    private val messageDao: MessageDao,
    private val preferencesRepository: PreferencesRepository,
    val notificationManager: PriorityNotificationManager
) {
    val allMessages: Flow<List<CapturedMessage>> = messageDao.observeAllMessages()
    val pinnedMessages: Flow<List<CapturedMessage>> = messageDao.observePinnedMessages()
    val preferences: Flow<AppPreferences> = preferencesRepository.preferencesFlow

    suspend fun captureIncomingMessage(
        sender: String,
        body: String,
        appName: String,
        packageName: String,
        notificationKey: String,
        receivedAt: Long
    ): Long? {
        val cleanSender = sender.trim().ifBlank { appName }
        val cleanBody = body.trim()
        if (cleanBody.isBlank()) return null

        // Deduplicate identical message updates posted within 2 minutes
        val recentDup = messageDao.findRecentDuplicate(
            packageName = packageName,
            sender = cleanSender,
            body = cleanBody,
            sinceTimestamp = receivedAt - DEDUP_WINDOW_MS
        )
        if (recentDup != null) {
            return recentDup.id
        }

        val id = messageDao.insertMessage(
            CapturedMessage(
                sender = cleanSender,
                body = cleanBody,
                appName = appName,
                packageName = packageName,
                notificationKey = notificationKey,
                receivedAt = receivedAt,
                isPinned = false,
                pinnedAt = null,
                highPriorityAlert = true,
                isManual = false
            )
        )

        val prefs = preferencesRepository.getPreferencesOnce()
        if (prefs.maxUnpinnedMessages > 0) {
            messageDao.pruneOldUnpinned(prefs.maxUnpinnedMessages)
        }
        return id
    }

    suspend fun createManualMessage(
        sender: String,
        body: String,
        pinImmediately: Boolean,
        highPriorityAlert: Boolean
    ): Pair<Long, PinNotificationResult?> {
        val now = System.currentTimeMillis()
        val cleanSender = sender.trim().ifBlank { "Priority Note" }
        val cleanBody = body.trim()
        val id = messageDao.insertMessage(
            CapturedMessage(
                sender = cleanSender,
                body = cleanBody,
                appName = "Quick Note",
                packageName = MANUAL_PACKAGE,
                notificationKey = "manual_$now",
                receivedAt = now,
                isPinned = false,
                pinnedAt = null,
                highPriorityAlert = highPriorityAlert,
                isManual = true
            )
        )

        val pinResult = if (pinImmediately) {
            pinMessage(id, highPriorityAlert = highPriorityAlert)
        } else {
            null
        }
        return id to pinResult
    }

    suspend fun pinMessage(
        messageId: Long,
        highPriorityAlert: Boolean = true,
        reAlert: Boolean = true
    ): PinNotificationResult {
        val existing = messageDao.getMessageById(messageId)
            ?: return PinNotificationResult.NotificationsDisabled

        val pinnedTimestamp = System.currentTimeMillis()
        val updated = existing.copy(
            isPinned = true,
            pinnedAt = pinnedTimestamp,
            highPriorityAlert = highPriorityAlert
        )
        val result = notificationManager.pinMessage(updated, reAlert = reAlert)
        if (result == PinNotificationResult.Pinned) {
            messageDao.updatePinState(
                id = messageId,
                isPinned = true,
                pinnedAt = pinnedTimestamp,
                highPriorityAlert = highPriorityAlert
            )
        }
        return result
    }

    suspend fun pinMessages(messageIds: Collection<Long>): PinNotificationResult {
        var lastResult: PinNotificationResult = PinNotificationResult.Pinned
        messageIds.forEach { id ->
            val result = pinMessage(id, highPriorityAlert = true, reAlert = true)
            if (result != PinNotificationResult.Pinned) {
                return result
            }
            lastResult = result
        }
        return lastResult
    }

    suspend fun unpinMessage(messageId: Long) {
        notificationManager.unpinMessage(messageId)
        val existing = messageDao.getMessageById(messageId)
        messageDao.updatePinState(
            id = messageId,
            isPinned = false,
            pinnedAt = null,
            highPriorityAlert = existing?.highPriorityAlert ?: true
        )
    }

    suspend fun unpinAll() {
        val pinned = messageDao.getPinnedMessagesOnce()
        notificationManager.unpinAll(pinned.map { it.id })
        messageDao.clearAllPins()
    }

    suspend fun rebumpPinnedMessage(messageId: Long): PinNotificationResult {
        val existing = messageDao.getMessageById(messageId)
            ?: return PinNotificationResult.NotificationsDisabled
        return pinMessage(
            messageId = messageId,
            highPriorityAlert = existing.highPriorityAlert,
            reAlert = true
        )
    }

    suspend fun deleteMessage(messageId: Long) {
        notificationManager.unpinMessage(messageId)
        messageDao.deleteById(messageId)
    }

    suspend fun deleteMessages(messageIds: List<Long>) {
        messageIds.forEach { notificationManager.unpinMessage(it) }
        messageDao.deleteByIds(messageIds)
    }

    suspend fun clearUnpinnedHistory() {
        messageDao.deleteAllUnpinned()
    }

    /**
     * Re-posts any pinned messages that are missing from [NotificationManager] (for example
     * after device reboot or process restart). Never re-alerts noisily on restore.
     */
    suspend fun restoreMissingPinnedNotifications() {
        if (!notificationManager.hasPostNotificationPermission() ||
            !notificationManager.areNotificationsEnabled()
        ) {
            return
        }
        val activeIds = notificationManager.getActivePinnedNotificationIds()
        val pinnedMessages = messageDao.getPinnedMessagesOnce()
        pinnedMessages.forEach { msg ->
            val notifId = notificationManager.notificationIdFor(msg.id)
            if (notifId !in activeIds) {
                notificationManager.pinMessage(msg, reAlert = false)
            }
        }
    }

    /**
     * Called when the OS reports a pinned notification was swiped away on Android 14+.
     * If swipe-lock is enabled, silently re-posts the persistent notification so only an
     * explicit "Dismiss Pin" action removes it. Otherwise updates Room to unpinned.
     */
    suspend fun handleSystemSwipeDismiss(messageId: Long) {
        val existing = messageDao.getMessageById(messageId) ?: return
        if (!existing.isPinned) return

        val prefs = preferencesRepository.getPreferencesOnce()
        if (prefs.repinOnAccidentalSwipe) {
            notificationManager.pinMessage(existing, reAlert = false)
        } else {
            messageDao.updatePinState(
                id = messageId,
                isPinned = false,
                pinnedAt = null,
                highPriorityAlert = existing.highPriorityAlert
            )
        }
    }

    suspend fun updateMaxUnpinnedMessages(limit: Int) {
        preferencesRepository.setMaxUnpinnedMessages(limit)
        if (limit > 0) {
            messageDao.pruneOldUnpinned(limit)
        }
    }

    suspend fun updateSkipOngoingSystemAlerts(skip: Boolean) {
        preferencesRepository.setSkipOngoingSystemAlerts(skip)
    }

    suspend fun updateRepinOnAccidentalSwipe(repin: Boolean) {
        preferencesRepository.setRepinOnAccidentalSwipe(repin)
    }

    suspend fun updateThemeMode(mode: AppThemeMode) {
        preferencesRepository.setThemeMode(mode)
    }

    companion object {
        const val MANUAL_PACKAGE = "com.example.pinbox.manual"
        private const val DEDUP_WINDOW_MS = 2 * 60 * 1000L
    }
}
