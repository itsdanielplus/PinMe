package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.CapturedMessage
import com.example.ui.components.ColorOsCircleButton
import com.example.ui.components.ColorOsDivider
import com.example.ui.components.ColorOsEmptyCard
import com.example.ui.components.ColorOsExpandableAppGroup
import com.example.ui.components.ColorOsGroupedCard
import com.example.ui.components.ColorOsMasterCaptureCard
import com.example.ui.components.ColorOsMessageRow
import com.example.ui.components.ColorOsPinnedRow
import com.example.ui.components.ColorOsSearchPill
import com.example.ui.components.ColorOsSectionHeader
import com.example.ui.components.ColorOsSettingsScreen
import com.example.ui.components.ComposeQuickMessageSheet
import com.example.ui.components.MessageDetailSheet
import com.example.ui.components.colorOsFlowFillBrush
import com.example.ui.components.colorOsFlowRimBrush
import com.example.ui.theme.ColorOsBlue

@Composable
fun PinBoxScreen(
    viewModel: PinBoxViewModel,
    onOpenNotificationAccess: () -> Unit,
    onRequestPostNotificationPermission: () -> Unit,
    onOpenAppNotificationSettings: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    var showSearchBar by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.text)
                UiEvent.RequestPostNotificationPermission -> onRequestPostNotificationPermission()
                UiEvent.OpenNotificationSettings -> onOpenAppNotificationSettings()
            }
        }
    }

    // Back button behavior for Settings, Search, Selection mode, and Pinned tab
    BackHandler(enabled = uiState.showSettingsSheet) {
        viewModel.closeSettingsSheet()
    }
    BackHandler(enabled = !uiState.showSettingsSheet && uiState.isSelectionMode) {
        viewModel.clearSelection()
    }
    BackHandler(enabled = !uiState.showSettingsSheet && !uiState.isSelectionMode && showSearchBar) {
        showSearchBar = false
        viewModel.updateSearchQuery("")
    }
    BackHandler(
        enabled = !uiState.showSettingsSheet &&
            !uiState.isSelectionMode &&
            !showSearchBar &&
            uiState.activeTab != PinBoxTab.INBOX
    ) {
        viewModel.selectTab(PinBoxTab.INBOX)
    }

    AnimatedContent(
        targetState = uiState.showSettingsSheet,
        transitionSpec = {
            if (targetState) {
                (slideInHorizontally { it / 4 } + fadeIn()) togetherWith
                    (slideOutHorizontally { -it / 6 } + fadeOut())
            } else {
                (slideInHorizontally { -it / 6 } + fadeIn()) togetherWith
                    (slideOutHorizontally { it / 4 } + fadeOut())
            }
        },
        label = "main_or_settings"
    ) { isSettingsOpen ->
        if (isSettingsOpen) {
            ColorOsSettingsScreen(
                status = uiState.systemStatus,
                preferences = uiState.preferences,
                onBack = viewModel::closeSettingsSheet,
                onOpenNotificationAccess = onOpenNotificationAccess,
                onRequestPostPermission = {
                    if (uiState.systemStatus.postPermissionGranted && uiState.systemStatus.notificationsEnabled) {
                        onOpenAppNotificationSettings()
                    } else {
                        onRequestPostNotificationPermission()
                    }
                },
                onUpdateThemeMode = viewModel::updateThemeMode,
                onUpdateRetentionLimit = viewModel::updateMaxUnpinnedMessages,
                onToggleSkipOngoing = viewModel::updateSkipOngoingSystemAlerts,
                onToggleRepinOnSwipe = viewModel::updateRepinOnAccidentalSwipe,
                onClearUnpinnedHistory = viewModel::clearUnpinnedHistory
            )
        } else {
            MainColorOsShell(
                uiState = uiState,
                snackbarHostState = snackbarHostState,
                showSearchBar = showSearchBar,
                onToggleSearchBar = {
                    val next = !showSearchBar
                    showSearchBar = next
                    if (!next) viewModel.updateSearchQuery("")
                },
                viewModel = viewModel,
                onOpenNotificationAccess = onOpenNotificationAccess,
                onRequestPostNotificationPermission = onRequestPostNotificationPermission
            )
        }
    }

    // Message Detail Bottom Sheet
    uiState.detailMessage?.let { message ->
        MessageDetailSheet(
            message = message,
            onDismiss = viewModel::closeMessageDetail,
            onPinWithPriority = { highPriority ->
                viewModel.pinMessageWithPriority(message.id, highPriority)
            },
            onUnpin = { viewModel.unpinMessage(message.id) },
            onRebump = { viewModel.rebumpPinnedMessage(message.id) },
            onCopy = {
                copyTextToClipboard(context, message.body)
                viewModel.closeMessageDetail()
            },
            onDelete = { viewModel.deleteMessage(message.id) }
        )
    }

    // Quick Message / Pin Composer Sheet
    if (uiState.showComposeSheet) {
        ComposeQuickMessageSheet(
            onDismiss = viewModel::closeComposeSheet,
            onSubmit = viewModel::createManualMessage
        )
    }
}

@Composable
private fun MainColorOsShell(
    uiState: PinBoxUiState,
    snackbarHostState: SnackbarHostState,
    showSearchBar: Boolean,
    onToggleSearchBar: () -> Unit,
    viewModel: PinBoxViewModel,
    onOpenNotificationAccess: () -> Unit,
    onRequestPostNotificationPermission: () -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isWideScreen = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (isWideScreen) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier
                        .fillMaxHeight()
                        .statusBarsPadding()
                ) {
                    Spacer(Modifier.height(16.dp))
                    NavigationRailItem(
                        selected = uiState.activeTab == PinBoxTab.INBOX,
                        onClick = { viewModel.selectTab(PinBoxTab.INBOX) },
                        icon = {
                            Icon(
                                imageVector = if (uiState.activeTab == PinBoxTab.INBOX) {
                                    Icons.Rounded.Inbox
                                } else {
                                    Icons.Outlined.Inbox
                                },
                                contentDescription = stringResource(R.string.nav_inbox)
                            )
                        },
                        label = { Text(stringResource(R.string.nav_inbox)) },
                        modifier = Modifier.testTag("nav_rail_inbox")
                    )
                    NavigationRailItem(
                        selected = uiState.activeTab == PinBoxTab.PINNED,
                        onClick = { viewModel.selectTab(PinBoxTab.PINNED) },
                        icon = {
                            PinnedTabIcon(
                                isSelected = uiState.activeTab == PinBoxTab.PINNED,
                                pinnedCount = uiState.pinnedMessages.size
                            )
                        },
                        label = { Text(stringResource(R.string.nav_pinned)) },
                        modifier = Modifier.testTag("nav_rail_pinned")
                    )
                }
            }

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    ColorOsTopHeader(
                        uiState = uiState,
                        showSearchBar = showSearchBar,
                        onToggleSearchBar = onToggleSearchBar,
                        onSearchQueryChange = viewModel::updateSearchQuery,
                        onClearSelection = viewModel::clearSelection,
                        onPinSelected = viewModel::pinSelectedMessages,
                        onDeleteSelected = viewModel::deleteSelectedMessages,
                        onOpenSettings = viewModel::openSettingsSheet,
                        onUnpinAll = viewModel::unpinAllMessages
                    )
                },
                bottomBar = {
                    if (!isWideScreen) {
                        ColorOsFloatingBottomBar(
                            activeTab = uiState.activeTab,
                            pinnedCount = uiState.pinnedMessages.size,
                            onSelectTab = viewModel::selectTab
                        )
                    }
                },
                floatingActionButton = {
                    AnimatedVisibility(
                        visible = !uiState.isSelectionMode,
                        enter = fadeIn() + slideInVertically { it / 2 },
                        exit = fadeOut() + slideOutVertically { it / 2 }
                    ) {
                        FloatingActionButton(
                            onClick = viewModel::openComposeSheet,
                            containerColor = ColorOsBlue,
                            contentColor = Color.White,
                            shape = CircleShape,
                            elevation = FloatingActionButtonDefaults.elevation(
                                defaultElevation = 4.dp
                            ),
                            modifier = Modifier
                                .border(
                                    width = 1.dp,
                                    brush = colorOsFlowRimBrush(isDark = true, isAccent = true),
                                    shape = CircleShape
                                )
                                .testTag("add_quick_message_fab")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.cd_add_message)
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    AnimatedContent(
                        targetState = uiState.activeTab,
                        transitionSpec = {
                            val movingRight = targetState.ordinal > initialState.ordinal
                            val slideIn = slideInHorizontally(
                                animationSpec = spring(
                                    dampingRatio = 0.86f,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            ) { fullWidth -> if (movingRight) fullWidth / 5 else -fullWidth / 5 }
                            val slideOut = slideOutHorizontally(
                                animationSpec = tween(durationMillis = 200)
                            ) { fullWidth -> if (movingRight) -fullWidth / 6 else fullWidth / 6 }

                            (slideIn + fadeIn(animationSpec = tween(220))) togetherWith
                                (slideOut + fadeOut(animationSpec = tween(160)))
                        },
                        label = "tab_content",
                        modifier = Modifier
                            .fillMaxHeight()
                            .widthIn(max = 720.dp)
                            .fillMaxWidth()
                    ) { tab ->
                        when (tab) {
                            PinBoxTab.INBOX -> ColorOsInboxTabContent(
                                uiState = uiState,
                                showSearchBar = showSearchBar,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onClearFilters = viewModel::clearAllFilters,
                                onTogglePinnedOnly = viewModel::togglePinnedOnlyFilter,
                                onSelectAppFilter = viewModel::selectAppFilter,
                                onOpenNotificationAccess = onOpenNotificationAccess,
                                onRequestPostPermission = onRequestPostNotificationPermission,
                                onSyncActiveNow = viewModel::syncActiveShadeNotifications,
                                onMessageClick = { msg ->
                                    if (uiState.isSelectionMode) {
                                        viewModel.toggleSelection(msg.id)
                                    } else {
                                        viewModel.openMessageDetail(msg.id)
                                    }
                                },
                                onMessageLongClick = { msg ->
                                    viewModel.toggleSelection(msg.id)
                                },
                                onTogglePin = viewModel::togglePin,
                                onOpenCompose = viewModel::openComposeSheet
                            )

                            PinBoxTab.PINNED -> ColorOsPinnedTabContent(
                                pinnedMessages = uiState.pinnedMessages,
                                systemStatus = uiState.systemStatus,
                                onOpenNotificationAccess = onOpenNotificationAccess,
                                onRequestPostPermission = onRequestPostNotificationPermission,
                                onSyncActiveNow = viewModel::syncActiveShadeNotifications,
                                onCardClick = { viewModel.openMessageDetail(it.id) },
                                onRebump = { viewModel.rebumpPinnedMessage(it.id) },
                                onUnpin = { viewModel.unpinMessage(it.id) },
                                onGoToInbox = { viewModel.selectTab(PinBoxTab.INBOX) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorOsTopHeader(
    uiState: PinBoxUiState,
    showSearchBar: Boolean,
    onToggleSearchBar: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onClearSelection: () -> Unit,
    onPinSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
    onOpenSettings: () -> Unit,
    onUnpinAll: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(top = 14.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (uiState.isSelectionMode) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ColorOsCircleButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_selection),
                        onClick = onClearSelection,
                        modifier = Modifier.testTag("close_selection_button")
                    )
                    Text(
                        text = "${uiState.selectedIds.size} selected",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = onPinSelected,
                        shape = RoundedCornerShape(22.dp),
                        color = ColorOsBlue,
                        modifier = Modifier.testTag("pin_selected_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Pin",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                        }
                    }

                    ColorOsCircleButton(
                        icon = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.action_delete_selected),
                        tint = MaterialTheme.colorScheme.error,
                        onClick = onDeleteSelected,
                        modifier = Modifier.testTag("delete_selected_button")
                    )
                }
            } else {
                AnimatedContent(
                    targetState = uiState.activeTab,
                    transitionSpec = {
                        (fadeIn(tween(200)) + slideInVertically(tween(200)) { it / 4 }) togetherWith
                            (fadeOut(tween(140)) + slideOutVertically(tween(140)) { -it / 4 })
                    },
                    label = "header_title"
                ) { tab ->
                    Text(
                        text = if (tab == PinBoxTab.INBOX) {
                            "Message history"
                        } else {
                            "Priority pins"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (uiState.activeTab == PinBoxTab.INBOX) {
                        ColorOsCircleButton(
                            icon = if (showSearchBar) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = stringResource(R.string.cd_search),
                            tint = if (showSearchBar) ColorOsBlue else MaterialTheme.colorScheme.onSurface,
                            onClick = onToggleSearchBar,
                            modifier = Modifier.testTag("toggle_search_button")
                        )
                    }

                    if (uiState.activeTab == PinBoxTab.PINNED && uiState.pinnedMessages.isNotEmpty()) {
                        TextButton(
                            onClick = onUnpinAll,
                            modifier = Modifier.testTag("dismiss_all_pins_button")
                        ) {
                            Text(
                                text = stringResource(R.string.action_unpin_all),
                                color = ColorOsBlue
                            )
                        }
                    }

                    ColorOsCircleButton(
                        icon = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.cd_settings),
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("open_settings_button")
                    )
                }
            }
        }

        // ColorOS 17 Search pill pops up directly under "Message history"
        AnimatedVisibility(
            visible = showSearchBar && !uiState.isSelectionMode && uiState.activeTab == PinBoxTab.INBOX,
            enter = expandVertically(
                animationSpec = spring(
                    dampingRatio = 0.82f,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) + fadeIn(tween(180)) + scaleIn(
                initialScale = 0.96f,
                animationSpec = spring(
                    dampingRatio = 0.82f,
                    stiffness = Spring.StiffnessMediumLow
                )
            ),
            exit = shrinkVertically(tween(160)) + fadeOut(tween(120)) + scaleOut(
                targetScale = 0.96f,
                animationSpec = tween(140)
            )
        ) {
            ColorOsSearchPill(
                query = uiState.searchQuery,
                onQueryChange = onSearchQueryChange,
                placeholder = "Search",
                autoFocus = true
            )
        }
    }
}

@Composable
private fun ColorOsFloatingBottomBar(
    activeTab: PinBoxTab,
    pinnedCount: Int,
    onSelectTab: (PinBoxTab) -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val fillBrush = colorOsFlowFillBrush(isDark = isDark)
    val rimBrush = colorOsFlowRimBrush(isDark = isDark)
    val activePillRim = Brush.verticalGradient(
        colors = if (isDark) {
            listOf(
                Color.White.copy(alpha = 0.26f),
                ColorOsBlue.copy(alpha = 0.14f),
                Color.White.copy(alpha = 0.10f)
            )
        } else {
            listOf(
                Color.White.copy(alpha = 0.92f),
                ColorOsBlue.copy(alpha = 0.22f)
            )
        }
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        // Exact 58dp outer capsule (29dp radius) with uniform 5dp padding ->
        // 48dp inner height and concentric 24dp inner pill radius for perfect symmetry.
        Box(
            modifier = Modifier
                .widthIn(max = 328.dp)
                .fillMaxWidth()
                .height(58.dp)
                .shadow(
                    elevation = if (isDark) 6.dp else 12.dp,
                    shape = RoundedCornerShape(29.dp),
                    ambientColor = if (isDark) Color.Black else Color(0x40000000),
                    spotColor = if (isDark) Color.Black else Color(0x4D000000)
                )
                .clip(RoundedCornerShape(29.dp))
                .background(brush = fillBrush, shape = RoundedCornerShape(29.dp))
                .border(
                    width = if (isDark) 1.15.dp else 1.6.dp,
                    brush = rimBrush,
                    shape = RoundedCornerShape(29.dp)
                )
                .then(
                    if (!isDark) {
                        Modifier.border(
                            width = 0.5.dp,
                            color = Color.Black.copy(alpha = 0.06f),
                            shape = RoundedCornerShape(29.dp)
                        )
                    } else {
                        Modifier
                    }
                )
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(5.dp)
            ) {
                val tabWidth = maxWidth / 2
                val targetOffset = if (activeTab == PinBoxTab.INBOX) 0.dp else tabWidth
                val indicatorOffset by animateDpAsState(
                    targetValue = targetOffset,
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "bottom_bar_sliding_pill"
                )

                // Sliding ColorOS Luminous Flow glass indicator pill
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(tabWidth)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            if (isDark) ColorOsBlue.copy(alpha = 0.20f) else ColorOsBlue.copy(alpha = 0.14f)
                        )
                        .border(
                            width = 1.dp,
                            brush = activePillRim,
                            shape = RoundedCornerShape(24.dp)
                        )
                )

                // Symmetrical foreground tab buttons (exact 50/50 split, 48dp touch height)
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ColorOsNavPillItem(
                        label = stringResource(R.string.nav_inbox),
                        selected = activeTab == PinBoxTab.INBOX,
                        onClick = { onSelectTab(PinBoxTab.INBOX) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("nav_bar_inbox")
                    ) { tint ->
                        Icon(
                            imageVector = if (activeTab == PinBoxTab.INBOX) {
                                Icons.Rounded.Inbox
                            } else {
                                Icons.Outlined.Inbox
                            },
                            contentDescription = stringResource(R.string.nav_inbox),
                            tint = tint,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    ColorOsNavPillItem(
                        label = stringResource(R.string.nav_pinned),
                        selected = activeTab == PinBoxTab.PINNED,
                        onClick = { onSelectTab(PinBoxTab.PINNED) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("nav_bar_pinned")
                    ) { tint ->
                        PinnedTabIcon(
                            isSelected = activeTab == PinBoxTab.PINNED,
                            pinnedCount = pinnedCount,
                            tint = tint
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorOsNavPillItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable (tint: Color) -> Unit
) {
    val contentColor by animateColorAsState(
        targetValue = if (selected) ColorOsBlue else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(durationMillis = 200),
        label = "nav_item_color"
    )
    val contentScale by animateFloatAsState(
        targetValue = if (selected) 1.03f else 1f,
        animationSpec = spring(
            dampingRatio = 0.7f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "nav_item_scale"
    )

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = ColorOsBlue),
                role = Role.Tab,
                onClick = onClick
            )
            .graphicsLayer {
                scaleX = contentScale
                scaleY = contentScale
            },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon(contentColor)
        Spacer(Modifier.width(7.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor
        )
    }
}

@Composable
private fun ColorOsInboxTabContent(
    uiState: PinBoxUiState,
    showSearchBar: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onClearFilters: () -> Unit,
    onTogglePinnedOnly: () -> Unit,
    onSelectAppFilter: (String) -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onRequestPostPermission: () -> Unit,
    onSyncActiveNow: () -> Unit,
    onMessageClick: (CapturedMessage) -> Unit,
    onMessageLongClick: (CapturedMessage) -> Unit,
    onTogglePin: (CapturedMessage) -> Unit,
    onOpenCompose: () -> Unit
) {
    var expandedApps by remember { mutableStateOf<Set<String>>(emptySet()) }

    val hasActiveFilter = uiState.searchQuery.isNotBlank() ||
        uiState.selectedAppFilter != null ||
        uiState.showPinnedOnlyFilter

    // Split unfiltered messages just like ColorOS 17 Notification history:
    // Top recent messages in "Recently captured", remaining grouped by app in "Last 24 hours & earlier"
    val recentMessages = remember(uiState.filteredMessages, hasActiveFilter) {
        if (hasActiveFilter) uiState.filteredMessages else uiState.filteredMessages.take(8)
    }
    val olderGroupedByApp = remember(uiState.filteredMessages, hasActiveFilter) {
        if (hasActiveFilter || uiState.filteredMessages.size <= 8) {
            emptyMap()
        } else {
            uiState.filteredMessages.drop(8).groupBy { it.appName }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 2.dp,
            bottom = 110.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Master ColorOS 17 Toggle Pill Card ("Message capture [Blue Switch]")
        item(key = "master_capture_card") {
            ColorOsMasterCaptureCard(
                status = uiState.systemStatus,
                onOpenNotificationAccess = onOpenNotificationAccess,
                onRequestPostPermission = onRequestPostPermission,
                onSyncActiveNow = onSyncActiveNow
            )
        }

        // Sleek ColorOS pill filter chips when messages exist
        if (uiState.allMessages.isNotEmpty()) {
            item(key = "filter_chips") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item(key = "chip_all") {
                        val isAll = uiState.selectedAppFilter == null && !uiState.showPinnedOnlyFilter
                        ColorOsFilterPill(
                            label = stringResource(R.string.filter_all),
                            selected = isAll,
                            onClick = onClearFilters,
                            testTag = "filter_chip_all"
                        )
                    }
                    item(key = "chip_pinned") {
                        ColorOsFilterPill(
                            label = if (uiState.pinnedMessages.isNotEmpty()) {
                                "Pinned (${uiState.pinnedMessages.size})"
                            } else {
                                stringResource(R.string.filter_pinned)
                            },
                            selected = uiState.showPinnedOnlyFilter,
                            onClick = onTogglePinnedOnly,
                            testTag = "filter_chip_pinned"
                        )
                    }
                    items(uiState.availableApps, key = { "app_$it" }) { appName ->
                        ColorOsFilterPill(
                            label = appName,
                            selected = uiState.selectedAppFilter == appName,
                            onClick = { onSelectAppFilter(appName) },
                            testTag = "filter_chip_$appName"
                        )
                    }
                }
            }
        }

        // Empty states vs ColorOS 17 Grouped Notification History Card
        if (uiState.filteredMessages.isEmpty()) {
            item(key = "empty_inbox") {
                if (uiState.allMessages.isEmpty()) {
                    ColorOsEmptyCard(
                        title = stringResource(R.string.empty_inbox_title),
                        body = stringResource(R.string.empty_inbox_body),
                        actionLabel = "Create quick pin",
                        onActionClick = onOpenCompose
                    )
                } else {
                    ColorOsEmptyCard(
                        title = "No matching messages",
                        body = "Try clearing your search or switching app filters.",
                        actionLabel = "Reset filters",
                        onActionClick = {
                            onSearchQueryChange("")
                            onClearFilters()
                        }
                    )
                }
            }
        } else {
            item(key = "recent_header") {
                ColorOsSectionHeader(
                    title = if (hasActiveFilter) {
                        "Matching messages (${uiState.filteredMessages.size})"
                    } else {
                        "Recently captured"
                    }
                )
            }

            // Unified ColorOS 17 Grouped Card (#141416, 24dp corners, hairline dividers)
            item(key = "recent_grouped_card") {
                ColorOsGroupedCard {
                    recentMessages.forEachIndexed { index, message ->
                        ColorOsMessageRow(
                            message = message,
                            isSelectionMode = uiState.isSelectionMode,
                            isSelected = message.id in uiState.selectedIds,
                            onClick = { onMessageClick(message) },
                            onLongClick = { onMessageLongClick(message) },
                            onTogglePin = { onTogglePin(message) }
                        )
                        if (index < recentMessages.lastIndex) {
                            ColorOsDivider()
                        }
                    }
                }
            }

            // Expandable per-app history card (modeled on "Last 24 hours -> YouTube Morphe · 17 notifications v")
            if (olderGroupedByApp.isNotEmpty()) {
                item(key = "earlier_header") {
                    ColorOsSectionHeader(title = "Last 24 hours & earlier")
                }

                item(key = "earlier_grouped_card") {
                    val entries = olderGroupedByApp.entries.toList()
                    ColorOsGroupedCard {
                        entries.forEachIndexed { index, (appName, msgs) ->
                            val isExpanded = appName in expandedApps
                            ColorOsExpandableAppGroup(
                                appName = appName,
                                messages = msgs,
                                expanded = isExpanded,
                                isSelectionMode = uiState.isSelectionMode,
                                selectedIds = uiState.selectedIds,
                                onToggleExpand = {
                                    expandedApps = if (isExpanded) {
                                        expandedApps - appName
                                    } else {
                                        expandedApps + appName
                                    }
                                },
                                onMessageClick = onMessageClick,
                                onMessageLongClick = onMessageLongClick,
                                onTogglePin = onTogglePin
                            )
                            if (index < entries.lastIndex) {
                                ColorOsDivider()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorOsFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Box(
        modifier = Modifier
            .shadow(
                elevation = if (isDark || selected) 2.dp else 4.dp,
                shape = RoundedCornerShape(18.dp),
                ambientColor = if (isDark) Color.Black else Color(0x30000000),
                spotColor = if (isDark) Color.Black else Color(0x38000000)
            )
            .clip(RoundedCornerShape(18.dp))
            .then(
                if (selected) {
                    Modifier.background(ColorOsBlue, RoundedCornerShape(18.dp))
                } else {
                    Modifier.background(colorOsFlowFillBrush(isDark), RoundedCornerShape(18.dp))
                }
            )
            .border(
                width = if (!isDark && !selected) 1.2.dp else 1.dp,
                brush = colorOsFlowRimBrush(isDark = isDark, isAccent = selected),
                shape = RoundedCornerShape(18.dp)
            )
            .then(
                if (!isDark && !selected) {
                    Modifier.border(
                        width = 0.5.dp,
                        color = Color.Black.copy(alpha = 0.06f),
                        shape = RoundedCornerShape(18.dp)
                    )
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun ColorOsPinnedTabContent(
    pinnedMessages: List<CapturedMessage>,
    systemStatus: SystemStatus,
    onOpenNotificationAccess: () -> Unit,
    onRequestPostPermission: () -> Unit,
    onSyncActiveNow: () -> Unit,
    onCardClick: (CapturedMessage) -> Unit,
    onRebump: (CapturedMessage) -> Unit,
    onUnpin: (CapturedMessage) -> Unit,
    onGoToInbox: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 2.dp,
            bottom = 110.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (!systemStatus.postPermissionGranted || !systemStatus.notificationsEnabled) {
            item(key = "pinned_status_banner") {
                ColorOsMasterCaptureCard(
                    status = systemStatus,
                    onOpenNotificationAccess = onOpenNotificationAccess,
                    onRequestPostPermission = onRequestPostPermission,
                    onSyncActiveNow = onSyncActiveNow
                )
            }
        }

        if (pinnedMessages.isEmpty()) {
            item(key = "empty_pinned") {
                ColorOsEmptyCard(
                    title = stringResource(R.string.empty_pinned_title),
                    body = stringResource(R.string.empty_pinned_body),
                    actionLabel = "Browse messages",
                    onActionClick = onGoToInbox
                )
            }
        } else {
            item(key = "pinned_section_header") {
                ColorOsSectionHeader(title = "Active in notification shade")
            }

            item(key = "pinned_grouped_card") {
                ColorOsGroupedCard {
                    pinnedMessages.forEachIndexed { index, message ->
                        ColorOsPinnedRow(
                            message = message,
                            onClick = { onCardClick(message) },
                            onRebump = { onRebump(message) },
                            onUnpin = { onUnpin(message) }
                        )
                        if (index < pinnedMessages.lastIndex) {
                            ColorOsDivider()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PinnedTabIcon(
    isSelected: Boolean,
    pinnedCount: Int,
    tint: Color = if (isSelected) ColorOsBlue else MaterialTheme.colorScheme.onSurfaceVariant
) {
    BadgedBox(
        badge = {
            if (pinnedCount > 0) {
                Badge(
                    containerColor = ColorOsBlue,
                    contentColor = Color.White
                ) {
                    Text(if (pinnedCount > 99) "99+" else pinnedCount.toString())
                }
            }
        }
    ) {
        Icon(
            imageVector = if (isSelected) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
            contentDescription = stringResource(R.string.nav_pinned),
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

private fun copyTextToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("PinBox Message", text))
}
