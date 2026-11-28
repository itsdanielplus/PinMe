package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppPreferences
import com.example.data.AppThemeMode
import com.example.data.CapturedMessage
import com.example.ui.SystemStatus
import com.example.ui.formatFullTimestamp
import com.example.ui.theme.ColorOsBlue

private enum class PinDeliveryMode {
    ALERT,
    QUIET,
    UNPINNED
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageDetailSheet(
    message: CapturedMessage,
    onDismiss: () -> Unit,
    onPinWithPriority: (Boolean) -> Unit,
    onUnpin: () -> Unit,
    onRebump: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val currentMode = when {
        !message.isPinned -> PinDeliveryMode.UNPINNED
        message.highPriorityAlert -> PinDeliveryMode.ALERT
        else -> PinDeliveryMode.QUIET
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Message content inside a ColorOS 17 grouped card
            ColorOsGroupedCard {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ColorOsAppMiniBadge(appName = message.appName, isPinned = message.isPinned)
                            Text(
                                text = message.appName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                            )
                        }
                        Text(
                            text = formatFullTimestamp(message.receivedAt),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Text(
                        text = message.sender,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = message.body,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // ColorOS 17 3-column segmented radio card for notification pin mode
            ColorOsSectionHeader(title = "Notification pin mode")

            ColorOsSegmentedRadioCard(
                options = listOf(
                    ColorOsRadioOption(
                        value = PinDeliveryMode.ALERT,
                        label = "Priority",
                        icon = Icons.Rounded.NotificationsActive,
                        testTag = "detail_mode_priority"
                    ),
                    ColorOsRadioOption(
                        value = PinDeliveryMode.QUIET,
                        label = "Quiet pin",
                        icon = Icons.Rounded.NotificationsOff,
                        testTag = "detail_mode_quiet"
                    ),
                    ColorOsRadioOption(
                        value = PinDeliveryMode.UNPINNED,
                        label = "Unpinned",
                        icon = Icons.Outlined.PushPin,
                        testTag = "detail_mode_unpinned"
                    )
                ),
                selectedValue = currentMode,
                onSelect = { selected ->
                    when (selected) {
                        PinDeliveryMode.ALERT -> onPinWithPriority(true)
                        PinDeliveryMode.QUIET -> onPinWithPriority(false)
                        PinDeliveryMode.UNPINNED -> onUnpin()
                    }
                }
            )

            // Grouped actions card
            ColorOsGroupedCard {
                if (message.isPinned) {
                    ColorOsActionListRow(
                        title = "Re-alert at top of shade",
                        subtitle = "Bump this pinned notification above recent alerts",
                        icon = Icons.Rounded.NotificationsActive,
                        iconTint = ColorOsBlue,
                        onClick = onRebump,
                        testTag = "detail_rebump_button"
                    )
                    ColorOsDivider()
                }

                ColorOsActionListRow(
                    title = "Copy message text",
                    subtitle = null,
                    icon = Icons.Rounded.ContentCopy,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    onClick = onCopy,
                    testTag = "detail_copy_button"
                )
                ColorOsDivider()
                ColorOsActionListRow(
                    title = "Delete message",
                    subtitle = null,
                    icon = Icons.Rounded.DeleteOutline,
                    iconTint = MaterialTheme.colorScheme.error,
                    titleColor = MaterialTheme.colorScheme.error,
                    onClick = onDelete,
                    testTag = "detail_delete_button"
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComposeQuickMessageSheet(
    onDismiss: () -> Unit,
    onSubmit: (sender: String, body: String, pinImmediately: Boolean, highPriority: Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var sender by rememberSaveable { mutableStateOf("") }
    var body by rememberSaveable { mutableStateOf("") }
    var highPriority by rememberSaveable { mutableStateOf(true) }
    var showError by rememberSaveable { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.compose_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 6.dp)
            )

            ColorOsGroupedCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = sender,
                        onValueChange = { sender = it },
                        label = { Text(stringResource(R.string.compose_sender_label)) },
                        placeholder = { Text(stringResource(R.string.compose_sender_placeholder)) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ColorOsBlue,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("compose_sender_input")
                    )

                    OutlinedTextField(
                        value = body,
                        onValueChange = {
                            body = it
                            if (showError && it.isNotBlank()) showError = false
                        },
                        label = { Text(stringResource(R.string.compose_body_label)) },
                        placeholder = { Text(stringResource(R.string.compose_body_placeholder)) },
                        minLines = 3,
                        maxLines = 5,
                        isError = showError,
                        supportingText = if (showError) {
                            { Text(stringResource(R.string.compose_error_empty)) }
                        } else {
                            null
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ColorOsBlue,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("compose_body_input")
                    )
                }

                ColorOsDivider()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { highPriority = !highPriority }
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "High-priority alert",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Heads-up banner & sound when pinned",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    ColorOsSwitch(
                        checked = highPriority,
                        onCheckedChange = { highPriority = it },
                        modifier = Modifier.testTag("compose_priority_switch")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = {
                        if (body.isBlank()) {
                            showError = true
                        } else {
                            onSubmit(sender, body, false, highPriority)
                        }
                    },
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("compose_save_only_button")
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.action_save),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Button(
                    onClick = {
                        if (body.isBlank()) {
                            showError = true
                        } else {
                            onSubmit(sender, body, true, highPriority)
                        }
                    },
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ColorOsBlue,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    modifier = Modifier
                        .weight(1.35f)
                        .height(50.dp)
                        .testTag("compose_save_and_pin_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_save_and_pin))
                }
            }
        }
    }
}

/**
 * Full-screen ColorOS 17 Settings screen modeled directly after the ColorOS 17
 * "Sound & vibration" reference screenshot: circular glass Back button, grouped
 * #141416 24dp cards, 3-column radio card, ColorOS blue toggles, chevron rows,
 * and thick rounded-pill blue slider.
 */
@Composable
fun ColorOsSettingsScreen(
    status: SystemStatus,
    preferences: AppPreferences,
    onBack: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onRequestPostPermission: () -> Unit,
    onUpdateThemeMode: (AppThemeMode) -> Unit,
    onUpdateRetentionLimit: (Int) -> Unit,
    onToggleSkipOngoing: (Boolean) -> Unit,
    onToggleRepinOnSwipe: (Boolean) -> Unit,
    onClearUnpinnedHistory: () -> Unit
) {
    val retentionSteps = listOf(50, 100, 250, 0)
    val currentStepIndex = retentionSteps.indexOf(preferences.maxUnpinnedMessages).coerceAtLeast(1)
    val retentionLabel = when (preferences.maxUnpinnedMessages) {
        0 -> "Unlimited"
        else -> "${preferences.maxUnpinnedMessages} messages"
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ColorOS 17 Top Bar: Circular glass Back button + crisp title
            Row(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ColorOsCircleButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                    modifier = Modifier.testTag("settings_back_button")
                )
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Card 1: Top chevron access card (like "Live Caption >")
                ColorOsGroupedCard {
                    ColorOsChevronRow(
                        title = "Notification access",
                        subtitle = "Automatically store incoming phone messages",
                        valueText = if (status.notificationAccessGranted) "On" else "Off",
                        onClick = onOpenNotificationAccess,
                        testTag = "settings_notification_access_button"
                    )
                    ColorOsDivider()
                    ColorOsChevronRow(
                        title = "Priority notifications",
                        subtitle = "Post pinned messages at top of shade",
                        valueText = if (status.postPermissionGranted && status.notificationsEnabled) {
                            "On"
                        } else {
                            "Allow"
                        },
                        onClick = onRequestPostPermission,
                        testTag = "settings_post_permission_button"
                    )
                }

                // Card 2: 3-Column ColorOS Radio Card for Theme (like Ring | Vibrate | Silent)
                ColorOsSegmentedRadioCard(
                    options = listOf(
                        ColorOsRadioOption(
                            value = AppThemeMode.DARK,
                            label = "Dark",
                            icon = Icons.Rounded.DarkMode,
                            testTag = "theme_mode_dark"
                        ),
                        ColorOsRadioOption(
                            value = AppThemeMode.LIGHT,
                            label = "Light",
                            icon = Icons.Rounded.LightMode,
                            testTag = "theme_mode_light"
                        ),
                        ColorOsRadioOption(
                            value = AppThemeMode.SYSTEM,
                            label = "Auto",
                            icon = Icons.Rounded.BrightnessAuto,
                            testTag = "theme_mode_system"
                        )
                    ),
                    selectedValue = preferences.themeMode,
                    onSelect = onUpdateThemeMode
                )

                // Card 3: Grouped Switches card (like Vibrate on ring / Turn off media sounds)
                ColorOsGroupedCard {
                    ColorOsSwitchRow(
                        title = stringResource(R.string.settings_filter_ongoing_title),
                        subtitle = stringResource(R.string.settings_filter_ongoing_subtitle),
                        checked = preferences.skipOngoingSystemAlerts,
                        onCheckedChange = onToggleSkipOngoing,
                        testTag = "settings_skip_ongoing_switch"
                    )
                    ColorOsDivider()
                    ColorOsSwitchRow(
                        title = stringResource(R.string.settings_repin_on_swipe_title),
                        subtitle = stringResource(R.string.settings_repin_on_swipe_subtitle),
                        checked = preferences.repinOnAccidentalSwipe,
                        onCheckedChange = onToggleRepinOnSwipe,
                        testTag = "settings_repin_swipe_switch"
                    )
                }

                // Section: History retention with ColorOS thick blue slider (like Volume card)
                ColorOsSectionHeader(title = "History & storage")

                ColorOsGroupedCard {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Unpinned retention",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = retentionLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = ColorOsBlue
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Storage,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(22.dp)
                            )
                            ColorOsSteppedSlider(
                                selectedIndex = currentStepIndex,
                                stepCount = retentionSteps.size,
                                onStepSelected = { index ->
                                    onUpdateRetentionLimit(retentionSteps[index])
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("retention_slider")
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 36.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            listOf("50", "100", "250", "All").forEach { label ->
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    ColorOsDivider()

                    ColorOsActionListRow(
                        title = stringResource(R.string.settings_clear_unpinned),
                        subtitle = "Pinned priority messages are never deleted",
                        icon = Icons.Rounded.DeleteOutline,
                        iconTint = MaterialTheme.colorScheme.error,
                        titleColor = MaterialTheme.colorScheme.error,
                        onClick = onClearUnpinnedHistory,
                        testTag = "settings_clear_unpinned_button"
                    )
                }
            }
        }
    }
}

@Composable
private fun ColorOsChevronRow(
    title: String,
    subtitle: String?,
    valueText: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = valueText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun ColorOsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(12.dp))
        ColorOsSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun ColorOsActionListRow(
    title: String,
    subtitle: String?,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    onClick: () -> Unit,
    testTag: String,
    titleColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(20.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = titleColor
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
