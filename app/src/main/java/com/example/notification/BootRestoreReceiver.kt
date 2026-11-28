package com.example.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.PinBoxApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Restores active pinned priority notifications after device reboot or app update.
 */
class BootRestoreReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }
        val pendingResult = goAsync()
        val app = context.applicationContext as? PinBoxApplication
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                app?.container?.messageRepository?.restoreMissingPinnedNotifications()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
