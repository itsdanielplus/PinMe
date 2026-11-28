package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.PinBoxApplication
import com.example.data.AppPreferences
import com.example.data.CapturedMessage
import com.example.data.MessageRepository
import com.example.notification.PinNotificationResult
import com.example.service.MessageCaptureService
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PinBoxTab {
    INBOX,
    PINNED
}

data class SystemStatus(
    val notificationAccessGranted: Boolean = false,
    val listenerConnected: Boolean = false,
    val postPermissionGranted: Boolean = true,
    val notificationsEnabled: Boolean = true
)

sealed interface UiEvent {
    data class ShowMessage(val text: String) : UiEvent
    data object RequestPostNotificationPermission : UiEvent
    data object OpenNotificationSettings : UiEvent
}

data class PinBoxUiState(
    val activeTab: PinBoxTab = PinBoxTab.INBOX,
    val allMessages: List<CapturedMessage> = emptyList(),
    val filteredMessages: List<CapturedMessage> = emptyList(),
    val pinnedMessages: List<CapturedMessage> = emptyList(),
    val availableApps: List<String> = emptyList(),
    val searchQuery: String = "",
    val selectedAppFilter: String? = null,
    val showPinnedOnlyFilter: Boolean = false,
    val selectedIds: Set<Long> = emptySet(),
    val isSelectionMode: Boolean = false,
    val detailMessage: CapturedMessage? = null,
    val showComposeSheet: Boolean = false,
    val showSettingsSheet: Boolean = false,
    val preferences: AppPreferences = AppPreferences(),
    val systemStatus: SystemStatus = SystemStatus()
)

class PinBoxViewModel(
    application: Application,
    private val repository: MessageRepository
) : AndroidViewModel(application) {

    private val _activeTab = MutableStateFlow(PinBoxTab.INBOX)
    private val _searchQuery = MutableStateFlow("")
    private val _selectedAppFilter = MutableStateFlow<String?>(null)
    private val _showPinnedOnlyFilter = MutableStateFlow(false)
    private val _selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    private val _detailMessageId = MutableStateFlow<Long?>(null)
    private val _showComposeSheet = MutableStateFlow(false)
    private val _showSettingsSheet = MutableStateFlow(false)
    private val _systemStatus = MutableStateFlow(SystemStatus())

    private var pendingPinMessageIds: List<Long> = emptyList()
    private var pendingHighPriority: Boolean = true

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private val filterState = combine(
        _searchQuery,
        _selectedAppFilter,
        _showPinnedOnlyFilter,
        _selectedIds
    ) { query, appFilter, pinnedOnly, selectedIds ->
        FilterBundle(query, appFilter, pinnedOnly, selectedIds)
    }

    private val sheetState = combine(
        _activeTab,
        _detailMessageId,
        _showComposeSheet,
        _showSettingsSheet
    ) { tab, detailId, compose, settings ->
        SheetBundle(tab, detailId, compose, settings)
    }

    val uiState: StateFlow<PinBoxUiState> = combine(
        repository.allMessages,
        repository.pinnedMessages,
        repository.preferences,
        filterState,
        combine(sheetState, _systemStatus, MessageCaptureService.isConnected) { sheets, status, connected ->
            Triple(sheets, status.copy(listenerConnected = connected), connected)
        }
    ) { allMessages, pinnedMessages, prefs, filters, (sheets, status, _) ->
        val apps = allMessages.map { it.appName }.distinct().sorted()
        val query = filters.searchQuery.trim()

        val filtered = allMessages.filter { msg ->
            val matchesPinned = !filters.showPinnedOnlyFilter || msg.isPinned
            val matchesApp = filters.selectedAppFilter == null || msg.appName == filters.selectedAppFilter
            val matchesQuery = query.isEmpty() ||
                msg.sender.contains(query, ignoreCase = true) ||
                msg.body.contains(query, ignoreCase = true) ||
                msg.appName.contains(query, ignoreCase = true)
            matchesPinned && matchesApp && matchesQuery
        }

        val validSelectedIds = filters.selectedIds.filter { id ->
            allMessages.any { it.id == id }
        }.toSet()

        val detailMessage = sheets.detailMessageId?.let { id ->
            allMessages.firstOrNull { it.id == id }
        }

        PinBoxUiState(
            activeTab = sheets.activeTab,
            allMessages = allMessages,
            filteredMessages = filtered,
            pinnedMessages = pinnedMessages,
            availableApps = apps,
            searchQuery = filters.searchQuery,
            selectedAppFilter = filters.selectedAppFilter?.takeIf { it in apps },
            showPinnedOnlyFilter = filters.showPinnedOnlyFilter,
            selectedIds = validSelectedIds,
            isSelectionMode = validSelectedIds.isNotEmpty(),
            detailMessage = detailMessage,
            showComposeSheet = sheets.showComposeSheet,
            showSettingsSheet = sheets.showSettingsSheet,
            preferences = prefs,
            systemStatus = status
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = PinBoxUiState()
    )

    init {
        refreshSystemStatus()
    }

    fun refreshSystemStatus() {
        val context = getApplication<Application>()
        val accessGranted = MessageCaptureService.isNotificationAccessGranted(context)
        val postGranted = repository.notificationManager.hasPostNotificationPermission()
        val notificationsEnabled = repository.notificationManager.areNotificationsEnabled()

        _systemStatus.value = SystemStatus(
            notificationAccessGranted = accessGranted,
            listenerConnected = MessageCaptureService.isConnected.value,
            postPermissionGranted = postGranted,
            notificationsEnabled = notificationsEnabled
        )

        viewModelScope.launch {
            repository.restoreMissingPinnedNotifications()
        }
    }

    fun onPostNotificationPermissionResult(granted: Boolean) {
        refreshSystemStatus()
        if (granted && pendingPinMessageIds.isNotEmpty()) {
            val idsToPin = pendingPinMessageIds
            val highPriority = pendingHighPriority
            pendingPinMessageIds = emptyList()
            viewModelScope.launch {
                if (idsToPin.size == 1) {
                    val result = repository.pinMessage(idsToPin.first(), highPriorityAlert = highPriority)
                    emitPinResultFeedback(result, count = 1)
                } else {
                    val result = repository.pinMessages(idsToPin)
                    emitPinResultFeedback(result, count = idsToPin.size)
                }
            }
        } else if (!granted) {
            pendingPinMessageIds = emptyList()
            _events.tryEmit(
                UiEvent.ShowMessage("Notification permission is required to pin priority alerts.")
            )
        }
    }

    fun selectTab(tab: PinBoxTab) {
        _activeTab.value = tab
        clearSelection()
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectAppFilter(appName: String?) {
        _showPinnedOnlyFilter.value = false
        _selectedAppFilter.value = if (_selectedAppFilter.value == appName) null else appName
    }

    fun togglePinnedOnlyFilter() {
        val next = !_showPinnedOnlyFilter.value
        _showPinnedOnlyFilter.value = next
        if (next) _selectedAppFilter.value = null
    }

    fun clearAllFilters() {
        _selectedAppFilter.value = null
        _showPinnedOnlyFilter.value = false
    }

    fun toggleSelection(messageId: Long) {
        _selectedIds.update { current ->
            if (messageId in current) current - messageId else current + messageId
        }
    }

    fun clearSelection() {
        _selectedIds.value = emptySet()
    }

    fun openMessageDetail(messageId: Long) {
        _detailMessageId.value = messageId
    }

    fun closeMessageDetail() {
        _detailMessageId.value = null
    }

    fun openComposeSheet() {
        _showComposeSheet.value = true
    }

    fun closeComposeSheet() {
        _showComposeSheet.value = false
    }

    fun openSettingsSheet() {
        refreshSystemStatus()
        _showSettingsSheet.value = true
    }

    fun closeSettingsSheet() {
        _showSettingsSheet.value = false
    }

    fun togglePin(message: CapturedMessage) {
        viewModelScope.launch {
            if (message.isPinned) {
                repository.unpinMessage(message.id)
                _events.tryEmit(UiEvent.ShowMessage("Priority pin dismissed"))
            } else {
                pinMessageInternal(message.id, highPriorityAlert = message.highPriorityAlert)
            }
        }
    }

    fun pinMessageWithPriority(messageId: Long, highPriorityAlert: Boolean) {
        viewModelScope.launch {
            pinMessageInternal(messageId, highPriorityAlert = highPriorityAlert)
        }
    }

    fun pinSelectedMessages() {
        val ids = _selectedIds.value.toList()
        if (ids.isEmpty()) return
        clearSelection()
        viewModelScope.launch {
            val result = repository.pinMessages(ids)
            if (result == PinNotificationResult.PermissionMissing) {
                pendingPinMessageIds = ids
                pendingHighPriority = true
                _events.tryEmit(UiEvent.RequestPostNotificationPermission)
            } else {
                emitPinResultFeedback(result, count = ids.size)
            }
        }
    }

    fun unpinMessage(messageId: Long) {
        viewModelScope.launch {
            repository.unpinMessage(messageId)
            _events.tryEmit(UiEvent.ShowMessage("Priority pin dismissed"))
        }
    }

    fun unpinAllMessages() {
        viewModelScope.launch {
            repository.unpinAll()
            _events.tryEmit(UiEvent.ShowMessage("All priority pins dismissed"))
        }
    }

    fun rebumpPinnedMessage(messageId: Long) {
        viewModelScope.launch {
            val result = repository.rebumpPinnedMessage(messageId)
            if (result == PinNotificationResult.Pinned) {
                _events.tryEmit(UiEvent.ShowMessage("Priority notification re-alerted at top"))
            } else {
                handleMissingPermission(listOf(messageId), true, result)
            }
        }
    }

    fun deleteMessage(messageId: Long) {
        viewModelScope.launch {
            if (_detailMessageId.value == messageId) {
                _detailMessageId.value = null
            }
            repository.deleteMessage(messageId)
            _events.tryEmit(UiEvent.ShowMessage("Message removed"))
        }
    }

    fun deleteSelectedMessages() {
        val ids = _selectedIds.value.toList()
        if (ids.isEmpty()) return
        clearSelection()
        viewModelScope.launch {
            repository.deleteMessages(ids)
            _events.tryEmit(
                UiEvent.ShowMessage(
                    if (ids.size == 1) "1 message deleted" else "${ids.size} messages deleted"
                )
            )
        }
    }

    fun createManualMessage(
        sender: String,
        body: String,
        pinImmediately: Boolean,
        highPriorityAlert: Boolean
    ) {
        viewModelScope.launch {
            val (id, pinResult) = repository.createManualMessage(
                sender = sender,
                body = body,
                pinImmediately = pinImmediately,
                highPriorityAlert = highPriorityAlert
            )
            _showComposeSheet.value = false
            if (!pinImmediately) {
                _events.tryEmit(UiEvent.ShowMessage("Message saved to inbox"))
            } else if (pinResult != null) {
                handleMissingPermission(listOf(id), highPriorityAlert, pinResult)
            }
        }
    }

    fun syncActiveShadeNotifications() {
        val context = getApplication<Application>()
        val synced = MessageCaptureService.triggerActiveSync(context)
        if (synced) {
            _events.tryEmit(UiEvent.ShowMessage("Synced active notifications from phone"))
        } else if (MessageCaptureService.isNotificationAccessGranted(context)) {
            _events.tryEmit(UiEvent.ShowMessage("Reconnecting capture service…"))
        } else {
            _events.tryEmit(UiEvent.ShowMessage("Enable Notification Access first to capture messages"))
        }
    }

    fun updateMaxUnpinnedMessages(limit: Int) {
        viewModelScope.launch {
            repository.updateMaxUnpinnedMessages(limit)
        }
    }

    fun updateSkipOngoingSystemAlerts(skip: Boolean) {
        viewModelScope.launch {
            repository.updateSkipOngoingSystemAlerts(skip)
        }
    }

    fun updateRepinOnAccidentalSwipe(repin: Boolean) {
        viewModelScope.launch {
            repository.updateRepinOnAccidentalSwipe(repin)
        }
    }

    fun updateThemeMode(mode: com.example.data.AppThemeMode) {
        viewModelScope.launch {
            repository.updateThemeMode(mode)
        }
    }

    fun clearUnpinnedHistory() {
        viewModelScope.launch {
            repository.clearUnpinnedHistory()
            _events.tryEmit(UiEvent.ShowMessage("Unpinned message history cleared"))
        }
    }

    private suspend fun pinMessageInternal(messageId: Long, highPriorityAlert: Boolean) {
        val result = repository.pinMessage(
            messageId = messageId,
            highPriorityAlert = highPriorityAlert,
            reAlert = true
        )
        handleMissingPermission(listOf(messageId), highPriorityAlert, result)
    }

    private fun handleMissingPermission(
        messageIds: List<Long>,
        highPriorityAlert: Boolean,
        result: PinNotificationResult
    ) {
        when (result) {
            PinNotificationResult.Pinned -> emitPinResultFeedback(result, messageIds.size)
            PinNotificationResult.PermissionMissing -> {
                pendingPinMessageIds = messageIds
                pendingHighPriority = highPriorityAlert
                _events.tryEmit(UiEvent.RequestPostNotificationPermission)
            }
            PinNotificationResult.NotificationsDisabled -> {
                _events.tryEmit(UiEvent.OpenNotificationSettings)
                _events.tryEmit(
                    UiEvent.ShowMessage("Notifications are turned off for PinBox in system settings.")
                )
            }
        }
    }

    private fun emitPinResultFeedback(result: PinNotificationResult, count: Int) {
        when (result) {
            PinNotificationResult.Pinned -> {
                val msg = if (count == 1) {
                    "Pinned as priority notification"
                } else {
                    "$count messages pinned as priority notifications"
                }
                _events.tryEmit(UiEvent.ShowMessage(msg))
            }
            PinNotificationResult.PermissionMissing -> {
                _events.tryEmit(UiEvent.RequestPostNotificationPermission)
            }
            PinNotificationResult.NotificationsDisabled -> {
                _events.tryEmit(
                    UiEvent.ShowMessage("Enable notifications for PinBox in Android Settings.")
                )
            }
        }
    }

    private data class FilterBundle(
        val searchQuery: String,
        val selectedAppFilter: String?,
        val showPinnedOnlyFilter: Boolean,
        val selectedIds: Set<Long>
    )

    private data class SheetBundle(
        val activeTab: PinBoxTab,
        val detailMessageId: Long?,
        val showComposeSheet: Boolean,
        val showSettingsSheet: Boolean
    )

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val container = (application as PinBoxApplication).container
            return PinBoxViewModel(application, container.messageRepository) as T
        }
    }
}
