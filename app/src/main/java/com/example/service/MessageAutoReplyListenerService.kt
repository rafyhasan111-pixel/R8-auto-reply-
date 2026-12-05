package com.example.service

import android.app.Notification
import android.app.RemoteInput
import android.content.Intent
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import com.example.data.AppGraph
import com.example.data.AutoReplyRepository
import com.example.data.AutoReplySettings
import com.example.data.ReplyLog
import com.example.data.ReplyStatus
import com.example.data.SupportedPackages
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

class MessageAutoReplyListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val recentProcessedKeys = ConcurrentHashMap<String, Long>()

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        val notification = sbn.notification ?: return

        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return
        if ((notification.flags and Notification.FLAG_ONGOING_EVENT) != 0) return

        val extras = notification.extras ?: return
        val isTestSimulation = extras.getBoolean(NotificationHelper.EXTRA_IS_TEST_SIMULATION, false)
        val packageName = sbn.packageName ?: return

        if (packageName == applicationContext.packageName && !isTestSimulation) {
            return
        }

        val isKnownFacebookPackage = packageName == SupportedPackages.MESSENGER ||
            packageName == SupportedPackages.MESSENGER_LITE ||
            packageName == SupportedPackages.FACEBOOK

        if (!isKnownFacebookPackage && !isTestSimulation) {
            return
        }

        val replyAction = findReplyAction(notification) ?: return
        val remoteInputs = replyAction.remoteInputs ?: return
        if (remoteInputs.isEmpty()) return

        val messagingStyle = NotificationCompat.MessagingStyle
            .extractMessagingStyleFromNotification(notification)
        val latestStyleMessage = messagingStyle?.messages?.lastOrNull()

        val senderName = extractSenderName(extras, latestStyleMessage)
            .ifBlank { "Facebook Contact (${sbn.id})" }
        val rawIncomingMessage = extractMessageText(extras, latestStyleMessage)
        val incomingMessage = rawIncomingMessage.ifBlank { "(Message preview hidden)" }

        val isGroupChat = extras.getBoolean(Notification.EXTRA_IS_GROUP_CONVERSATION, false)
        val dedupeKey = "$packageName|${sbn.key}|$senderName|$incomingMessage|${notification.`when`}"
        val now = System.currentTimeMillis()
        val lastSeen = recentProcessedKeys[dedupeKey]
        if (lastSeen != null && (now - lastSeen) < 4_000L) {
            return
        }
        recentProcessedKeys[dedupeKey] = now
        cleanupOldCacheEntries(now)

        val repository = AppGraph.provideRepository(applicationContext)

        serviceScope.launch {
            val settings = repository.getSettingsSync()
            if (!settings.isAutoReplyEnabled) return@launch
            if (!isPackageEnabled(packageName, isTestSimulation, settings)) return@launch
            if (isGroupChat && settings.ignoreGroupChats && !isTestSimulation) return@launch

            if (!isTestSimulation && repository.isSenderInCooldown(
                    senderName = senderName,
                    packageName = packageName,
                    cooldownMinutes = settings.cooldownMinutes,
                    nowMillis = now
                )
            ) {
                return@launch
            }

            val enabledRules = repository.getEnabledRulesSync()
            val replyText = AutoReplyRepository.resolveReplyText(
                incomingMessage = rawIncomingMessage,
                enabledRules = enabledRules,
                defaultReplyMessage = settings.defaultReplyMessage
            ) ?: return@launch

            val sentOk = sendInlineReply(replyAction, remoteInputs, replyText)
            val status = when {
                !sentOk -> ReplyStatus.FAILED
                isTestSimulation -> ReplyStatus.SIMULATED_SENT
                else -> ReplyStatus.SENT
            }

            repository.insertLog(
                ReplyLog(
                    senderName = senderName,
                    incomingMessage = incomingMessage,
                    replySent = replyText,
                    sourceAppName = SupportedPackages.displayNameFor(packageName, applicationContext.packageName),
                    packageName = packageName,
                    status = status,
                    timestamp = System.currentTimeMillis()
                )
            )
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    private fun isPackageEnabled(
        packageName: String,
        isTestSimulation: Boolean,
        settings: AutoReplySettings
    ): Boolean {
        if (isTestSimulation) return true
        return when (packageName) {
            SupportedPackages.MESSENGER -> settings.monitorMessenger
            SupportedPackages.MESSENGER_LITE -> settings.monitorMessengerLite
            SupportedPackages.FACEBOOK -> settings.monitorFacebookApp
            else -> false
        }
    }

    private fun findReplyAction(notification: Notification): Notification.Action? {
        val actions = notification.actions ?: return null
        return actions.firstOrNull { action ->
            action.actionIntent != null && !action.remoteInputs.isNullOrEmpty()
        }
    }

    private fun extractSenderName(
        extras: Bundle,
        latestStyleMessage: NotificationCompat.MessagingStyle.Message?
    ): String {
        val styleSender = latestStyleMessage?.person?.name?.toString()?.trim()
        if (!styleSender.isNullOrEmpty()) return styleSender
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim()
        if (!title.isNullOrEmpty()) return title
        val convTitle = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()?.trim()
        return convTitle.orEmpty()
    }

    private fun extractMessageText(
        extras: Bundle,
        latestStyleMessage: NotificationCompat.MessagingStyle.Message?
    ): String {
        val styleText = latestStyleMessage?.text?.toString()?.trim()
        if (!styleText.isNullOrEmpty()) return styleText
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim()
        if (!text.isNullOrEmpty()) return text
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim()
        if (!bigText.isNullOrEmpty()) return bigText
        return ""
    }

    private fun sendInlineReply(
        action: Notification.Action,
        remoteInputs: Array<RemoteInput>,
        replyText: String
    ): Boolean {
        return try {
            val replyIntent = Intent()
            val resultsBundle = Bundle()
            for (input in remoteInputs) {
                resultsBundle.putCharSequence(input.resultKey, replyText)
            }
            RemoteInput.addResultsToIntent(remoteInputs, replyIntent, resultsBundle)
            action.actionIntent.send(this, 0, replyIntent)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun cleanupOldCacheEntries(now: Long) {
        if (recentProcessedKeys.size > 100) {
            val iterator = recentProcessedKeys.entries.iterator()
            while (iterator.hasNext()) {
                val entry = iterator.next()
                if (now - entry.value > 30_000L) {
                    iterator.remove()
                }
            }
        }
    }
}
