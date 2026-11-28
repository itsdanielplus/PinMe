package com.example.notification

import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.example.PinBoxApplication
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Handles notification shade actions:
 * - [ACTION_UNPIN]: explicit manual dismissal of a pinned priority notification.
 * - [ACTION_COPY]: copies pinned message body to system clipboard.
 * - [ACTION_DISMISSED]: triggered if Android 14+ user swipes away an ongoing notification;
 *   either re-pins silently (when swipe-lock is enabled) or syncs Room state to unpinned.
 */
class PinActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val messageId = intent.getLongExtra(PriorityNotificationManager.EXTRA_MESSAGE_ID, -1L)

        when (action) {
            ACTION_COPY -> {
                val body = intent.getStringExtra(PriorityNotificationManager.EXTRA_MESSAGE_BODY)
                    .orEmpty()
                if (body.isNotBlank()) {
                    val clipboard =
                        context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Pinned Message", body))
                    Handler(Looper.getMainLooper()).post {
                        Toast.makeText(
                            context.applicationContext,
                            R.string.toast_message_copied,
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }

            ACTION_UNPIN -> {
                if (messageId <= 0L) return
                val pendingResult = goAsync()
                val app = context.applicationContext as? PinBoxApplication
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        app?.container?.messageRepository?.unpinMessage(messageId)
                            ?: PriorityNotificationManager(context.applicationContext)
                                .unpinMessage(messageId)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            ACTION_DISMISSED -> {
                if (messageId <= 0L) return
                val pendingResult = goAsync()
                val app = context.applicationContext as? PinBoxApplication
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        app?.container?.messageRepository?.handleSystemSwipeDismiss(messageId)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_UNPIN = "com.example.pinbox.ACTION_UNPIN"
        const val ACTION_COPY = "com.example.pinbox.ACTION_COPY"
        const val ACTION_DISMISSED = "com.example.pinbox.ACTION_DISMISSED"
    }
}
