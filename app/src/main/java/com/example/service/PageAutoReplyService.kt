package com.example.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.data.AppGraph
import com.example.data.AutoReplyRepository
import com.example.data.ReplyLog
import com.example.data.ReplyStatus
import com.example.data.SupportedPackages
import com.example.network.FacebookGraphClient
import com.example.network.GraphApiResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class PageAutoReplyService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var pollingJob: Job? = null
    private val graphClient = FacebookGraphClient()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        startForegroundWithNotification()
        _isRunning.value = true

        if (pollingJob?.isActive != true) {
            pollingJob = serviceScope.launch {
                runPollingLoop()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        _isRunning.value = false
        pollingJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private suspend fun runPollingLoop() {
        val repository = AppGraph.provideRepository(applicationContext)
        var isBaselineSync = true

        while (serviceScope.isActive) {
            val settings = repository.getSettingsSync()
            if (!settings.isAutoReplyEnabled || !settings.pageApiEnabled || !settings.hasPageCredentials) {
                delay(5_000L)
                continue
            }

            when (val result = graphClient.fetchLatestIncomingMessages(settings.pageId, settings.pageAccessToken)) {
                is GraphApiResult.Success -> {
                    val rules = repository.getEnabledRulesSync()
                    for (msg in result.data) {
                        val alreadyProcessed = repository.isGraphMessageProcessed(msg.messageId)
                        if (alreadyProcessed) continue

                        if (isBaselineSync) {
                            repository.markGraphMessageProcessed(msg.messageId)
                            continue
                        }

                        repository.markGraphMessageProcessed(msg.messageId)

                        val inCooldown = repository.isSenderInCooldown(
                            senderName = msg.senderName,
                            packageName = SupportedPackages.PAGE_API,
                            cooldownMinutes = settings.cooldownMinutes
                        )
                        if (inCooldown) continue

                        val replyText = AutoReplyRepository.resolveReplyText(
                            incomingMessage = msg.text,
                            enabledRules = rules,
                            defaultReplyMessage = settings.defaultReplyMessage
                        ) ?: continue

                        val sendResult = graphClient.sendPageReply(
                            recipientPsid = msg.senderId,
                            replyText = replyText,
                            accessToken = settings.pageAccessToken
                        )

                        val status = if (sendResult is GraphApiResult.Success) {
                            ReplyStatus.SENT
                        } else {
                            ReplyStatus.FAILED
                        }

                        repository.insertLog(
                            ReplyLog(
                                senderName = msg.senderName,
                                incomingMessage = msg.text,
                                replySent = replyText,
                                sourceAppName = settings.pageName.ifBlank { "Facebook Page API" },
                                packageName = SupportedPackages.PAGE_API,
                                status = status,
                                timestamp = System.currentTimeMillis()
                            )
                        )
                    }
                    isBaselineSync = false
                }
                is GraphApiResult.Error -> {
                    // Retry cleanly on next interval
                }
            }
            delay(POLL_INTERVAL_MS)
        }
    }

    private fun startForegroundWithNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Facebook Page Auto-Reply",
                NotificationManager.IMPORTANCE_LOW
            )
            manager.createNotificationChannel(channel)
        }

        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_chat)
            .setContentTitle("MsgAutoReply Active")
            .setContentText("Monitoring Facebook Page messages directly inside app")
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    companion object {
        private const val CHANNEL_ID = "page_auto_reply_service"
        private const val NOTIFICATION_ID = 2001
        private const val POLL_INTERVAL_MS = 12_000L
        private const val ACTION_STOP = "com.example.action.STOP_PAGE_SERVICE"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun start(context: Context) {
            val intent = Intent(context, PageAutoReplyService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, PageAutoReplyService::class.java)
            context.stopService(intent)
        }
    }
}
