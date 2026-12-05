package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppGraph
import com.example.data.AutoReplySettings
import com.example.data.KeywordRule
import com.example.data.ReplyLog
import com.example.data.SupportedPackages
import com.example.network.FacebookGraphClient
import com.example.network.GraphApiResult
import com.example.service.NotificationHelper
import com.example.service.PageAutoReplyService
import com.example.ui.screens.FacebookWebSessionHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class InstalledFacebookApps(
    val messengerInstalled: Boolean = false,
    val messengerLiteInstalled: Boolean = false,
    val facebookInstalled: Boolean = false
) {
    val anyInstalled: Boolean
        get() = messengerInstalled || messengerLiteInstalled || facebookInstalled
}

data class SystemPermissionState(
    val isNotificationAccessGranted: Boolean = false,
    val hasPostNotificationPermission: Boolean = true,
    val isInAppFbLoggedIn: Boolean = false,
    val isPageServiceRunning: Boolean = false,
    val installedApps: InstalledFacebookApps = InstalledFacebookApps()
)

data class MainUiState(
    val settings: AutoReplySettings = AutoReplySettings(),
    val rules: List<KeywordRule> = emptyList(),
    val logs: List<ReplyLog> = emptyList(),
    val totalSentCount: Int = 0,
    val todaySentCount: Int = 0,
    val systemState: SystemPermissionState = SystemPermissionState(),
    val isVerifyingPage: Boolean = false,
    val snackbarMessage: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AppGraph.provideRepository(application)
    private val graphClient = FacebookGraphClient()
    private val systemStateFlow = MutableStateFlow(readSystemState(application))
    private val isVerifyingPageFlow = MutableStateFlow(false)
    private val snackbarFlow = MutableStateFlow<String?>(null)

    private val coreDataFlow = combine(
        repository.settings,
        repository.allRules,
        repository.recentLogs,
        repository.totalSentCount,
        repository.todaySentCountFlow()
    ) { settings, rules, logs, total, today ->
        MainUiState(
            settings = settings,
            rules = rules,
            logs = logs,
            totalSentCount = total,
            todaySentCount = today
        )
    }

    val uiState: StateFlow<MainUiState> = combine(
        coreDataFlow,
        systemStateFlow,
        PageAutoReplyService.isRunning,
        isVerifyingPageFlow,
        snackbarFlow
    ) { base, systemState, pageRunning, verifying, snackbar ->
        base.copy(
            systemState = systemState.copy(isPageServiceRunning = pageRunning),
            isVerifyingPage = verifying,
            snackbarMessage = snackbar
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = MainUiState(systemState = systemStateFlow.value)
    )

    fun refreshSystemStatus() {
        systemStateFlow.value = readSystemState(getApplication())
    }

    fun setAutoReplyEnabled(enabled: Boolean) {
        val context = getApplication<Application>()
        viewModelScope.launch {
            repository.setAutoReplyEnabled(enabled)
            val current = repository.getSettingsSync()
            if (enabled && current.pageApiEnabled && current.hasPageCredentials) {
                PageAutoReplyService.start(context)
            } else if (!enabled) {
                PageAutoReplyService.stop(context)
            }
        }
    }

    fun connectFacebookPage(pageId: String, accessToken: String) {
        val cleanId = pageId.trim()
        val cleanToken = accessToken.trim()
        if (cleanId.isEmpty() || cleanToken.isEmpty()) {
            snackbarFlow.value = "Enter both Page ID and Page Access Token"
            return
        }
        val context = getApplication<Application>()
        viewModelScope.launch {
            isVerifyingPageFlow.value = true
            when (val res = graphClient.verifyPageToken(cleanId, cleanToken)) {
                is GraphApiResult.Success -> {
                    repository.savePageCredentials(
                        pageId = res.data.id,
                        pageName = res.data.name,
                        accessToken = cleanToken
                    )
                    repository.setPageApiEnabled(true)
                    repository.setAutoReplyEnabled(true)
                    PageAutoReplyService.start(context)
                    snackbarFlow.value = "Connected ${res.data.name} — standalone auto-reply active!"
                }
                is GraphApiResult.Error -> {
                    snackbarFlow.value = "Connection failed: ${res.message}"
                }
            }
            isVerifyingPageFlow.value = false
        }
    }

    fun togglePageApiMode(enabled: Boolean) {
        val context = getApplication<Application>()
        viewModelScope.launch {
            val current = repository.getSettingsSync()
            if (enabled && !current.hasPageCredentials) {
                snackbarFlow.value = "Connect a Facebook Page ID & Token first"
                return@launch
            }
            repository.setPageApiEnabled(enabled)
            if (enabled && current.isAutoReplyEnabled) {
                PageAutoReplyService.start(context)
            } else {
                PageAutoReplyService.stop(context)
            }
        }
    }

    fun disconnectFacebookPage() {
        val context = getApplication<Application>()
        viewModelScope.launch {
            PageAutoReplyService.stop(context)
            repository.clearPageCredentials()
            snackbarFlow.value = "Facebook Page disconnected"
        }
    }

    fun saveDefaultReplyMessage(message: String) {
        val trimmed = message.trim()
        if (trimmed.isEmpty()) {
            snackbarFlow.value = "Default reply cannot be empty"
            return
        }
        viewModelScope.launch {
            repository.setDefaultReplyMessage(trimmed)
            snackbarFlow.value = "Default auto-reply saved"
        }
    }

    fun saveFacebookAccountLabel(label: String) {
        viewModelScope.launch {
            repository.setFacebookAccountLabel(label.trim())
            snackbarFlow.value = "Account label updated"
        }
    }

    fun setMonitorMessenger(enabled: Boolean) {
        viewModelScope.launch { repository.setMonitorMessenger(enabled) }
    }

    fun setMonitorMessengerLite(enabled: Boolean) {
        viewModelScope.launch { repository.setMonitorMessengerLite(enabled) }
    }

    fun setMonitorFacebookApp(enabled: Boolean) {
        viewModelScope.launch { repository.setMonitorFacebookApp(enabled) }
    }

    fun setIgnoreGroupChats(ignore: Boolean) {
        viewModelScope.launch { repository.setIgnoreGroupChats(ignore) }
    }

    fun setCooldownMinutes(minutes: Int) {
        viewModelScope.launch { repository.setCooldownMinutes(minutes) }
    }

    fun addKeywordRule(keyword: String, replyMessage: String, exactMatch: Boolean) {
        if (keyword.isBlank() || replyMessage.isBlank()) {
            snackbarFlow.value = "Enter both keyword and reply text"
            return
        }
        viewModelScope.launch {
            repository.addRule(keyword, replyMessage, exactMatch)
            snackbarFlow.value = "Keyword rule added"
        }
    }

    fun toggleRuleEnabled(rule: KeywordRule) {
        viewModelScope.launch { repository.toggleRule(rule) }
    }

    fun deleteRule(id: Int) {
        viewModelScope.launch {
            repository.deleteRule(id)
            snackbarFlow.value = "Rule removed"
        }
    }

    fun clearAllLogs() {
        viewModelScope.launch {
            repository.clearAllLogs()
            snackbarFlow.value = "Activity logs cleared"
        }
    }

    fun triggerTestSimulation(senderName: String, messageText: String) {
        val context = getApplication<Application>()
        refreshSystemStatus()
        val sys = systemStateFlow.value
        if (!sys.hasPostNotificationPermission) {
            snackbarFlow.value = "Please allow Notifications permission first"
            return
        }
        if (!sys.isNotificationAccessGranted) {
            snackbarFlow.value = "Enable Notification Access in Setup to test local reply simulation"
            return
        }
        if (!uiState.value.settings.isAutoReplyEnabled) {
            snackbarFlow.value = "Turn ON Auto-Reply switch first to test"
            return
        }
        val posted = NotificationHelper.postSimulatedIncomingNotification(
            context = context,
            senderName = senderName,
            messageText = messageText
        )
        snackbarFlow.value = if (posted) {
            "Test message posted — check Logs tab for auto-reply!"
        } else {
            "Unable to post test notification"
        }
    }

    fun openInstalledFacebookApp() {
        val context = getApplication<Application>()
        val installed = systemStateFlow.value.installedApps
        val target = when {
            installed.messengerInstalled -> SupportedPackages.MESSENGER
            installed.messengerLiteInstalled -> SupportedPackages.MESSENGER_LITE
            installed.facebookInstalled -> SupportedPackages.FACEBOOK
            else -> null
        }
        if (target == null || !NotificationHelper.launchApp(context, target)) {
            snackbarFlow.value = "Messenger or Facebook app is not installed on this device"
        }
    }

    fun openSpecificApp(packageName: String) {
        val context = getApplication<Application>()
        if (!NotificationHelper.launchApp(context, packageName)) {
            snackbarFlow.value = "App is not installed on this device"
        }
    }

    fun consumeSnackbar() {
        snackbarFlow.value = null
    }

    private fun readSystemState(context: Context): SystemPermissionState {
        return SystemPermissionState(
            isNotificationAccessGranted = NotificationHelper.isNotificationServiceEnabled(context),
            hasPostNotificationPermission = NotificationHelper.hasPostNotificationPermission(context),
            isInAppFbLoggedIn = runCatching {
                FacebookWebSessionHelper.hasActiveFacebookCookie()
            }.getOrDefault(false),
            isPageServiceRunning = PageAutoReplyService.isRunning.value,
            installedApps = InstalledFacebookApps(
                messengerInstalled = NotificationHelper.isAppInstalled(context, SupportedPackages.MESSENGER),
                messengerLiteInstalled = NotificationHelper.isAppInstalled(context, SupportedPackages.MESSENGER_LITE),
                facebookInstalled = NotificationHelper.isAppInstalled(context, SupportedPackages.FACEBOOK)
            )
        )
    }
}
