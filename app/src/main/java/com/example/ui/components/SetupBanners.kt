package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.SystemStatus
import com.example.ui.theme.ColorOsBlue

/**
 * ColorOS 17 Master Toggle Card modeled directly on the top "Notification history [Switch]"
 * rounded card in ColorOS 17 Notification history.
 */
@Composable
fun ColorOsMasterCaptureCard(
    status: SystemStatus,
    onOpenNotificationAccess: () -> Unit,
    onRequestPostPermission: () -> Unit,
    onSyncActiveNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    ColorOsGroupedCard(modifier = modifier) {
        // Primary row: Message capture + ColorOS Blue capsule switch
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenNotificationAccess)
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .testTag("enable_notification_access_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Message capture",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!status.notificationAccessGranted) {
                    Text(
                        text = "Turn on Notification Access to store incoming messages",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            ColorOsSwitch(
                checked = status.notificationAccessGranted,
                onCheckedChange = { onOpenNotificationAccess() }
            )
        }

        // Secondary row if POST_NOTIFICATIONS permission is still needed
        AnimatedVisibility(
            visible = !status.postPermissionGranted || !status.notificationsEnabled,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column {
                ColorOsDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onRequestPostPermission)
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                        .testTag("enable_post_notifications_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Priority notification pins",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Allow notifications so pinned messages stay at top",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    ColorOsSwitch(
                        checked = false,
                        onCheckedChange = { onRequestPostPermission() }
                    )
                }
            }
        }

        // Subtle inline sync strip when capture is active
        AnimatedVisibility(
            visible = status.notificationAccessGranted &&
                status.postPermissionGranted &&
                status.notificationsEnabled,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column {
                ColorOsDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onSyncActiveNow)
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .testTag("sync_active_notifications_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (status.listenerConnected) {
                            "Listening for new messages"
                        } else {
                            "Capture access granted"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = null,
                            tint = ColorOsBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.action_sync_active),
                            style = MaterialTheme.typography.labelLarge,
                            color = ColorOsBlue
                        )
                    }
                }
            }
        }
    }
}
