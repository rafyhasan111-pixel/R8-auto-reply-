package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.Flow
import java.util.Calendar

class AutoReplyRepository(
    private val dao: AutoReplyDao,
    private val settingsRepository: SettingsPreferencesRepository
) {
    val settings: Flow<AutoReplySettings> = settingsRepository.settingsFlow
    val allRules: Flow<List<KeywordRule>> = dao.getAllRules()
    val recentLogs: Flow<List<ReplyLog>> = dao.getRecentLogs()
    val totalSentCount: Flow<Int> = dao.getTotalSentCount()

    fun todaySentCountFlow(): Flow<Int> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return dao.getTodaySentCount(cal.timeInMillis)
    }

    suspend fun getSettingsSync(): AutoReplySettings = settingsRepository.getSettingsSync()

    suspend fun getEnabledRulesSync(): List<KeywordRule> = dao.getEnabledRulesSync()

    suspend fun setAutoReplyEnabled(enabled: Boolean) = settingsRepository.setAutoReplyEnabled(enabled)

    suspend fun setDefaultReplyMessage(message: String) =
        settingsRepository.setDefaultReplyMessage(message)

    suspend fun setFacebookAccountLabel(label: String) =
        settingsRepository.setFacebookAccountLabel(label)

    suspend fun setMonitorMessenger(enabled: Boolean) =
        settingsRepository.setMonitorMessenger(enabled)

    suspend fun setMonitorMessengerLite(enabled: Boolean) =
        settingsRepository.setMonitorMessengerLite(enabled)

    suspend fun setMonitorFacebookApp(enabled: Boolean) =
        settingsRepository.setMonitorFacebookApp(enabled)

    suspend fun setIgnoreGroupChats(ignore: Boolean) =
        settingsRepository.setIgnoreGroupChats(ignore)

    suspend fun setCooldownMinutes(minutes: Int) =
        settingsRepository.setCooldownMinutes(minutes)

    suspend fun savePageCredentials(pageId: String, pageName: String, accessToken: String) =
        settingsRepository.savePageCredentials(pageId, pageName, accessToken)

    suspend fun clearPageCredentials() = settingsRepository.clearPageCredentials()

    suspend fun setPageApiEnabled(enabled: Boolean) = settingsRepository.setPageApiEnabled(enabled)

    suspend fun addRule(keyword: String, replyMessage: String, exactMatch: Boolean) {
        val trimmedKeyword = keyword.trim()
        val trimmedReply = replyMessage.trim()
        if (trimmedKeyword.isEmpty() || trimmedReply.isEmpty()) return
        dao.insertRule(
            KeywordRule(
                keyword = trimmedKeyword,
                replyMessage = trimmedReply,
                exactMatch = exactMatch,
                isEnabled = true
            )
        )
    }

    suspend fun toggleRule(rule: KeywordRule) {
        dao.updateRule(rule.copy(isEnabled = !rule.isEnabled))
    }

    suspend fun deleteRule(id: Int) = dao.deleteRuleById(id)

    suspend fun insertLog(log: ReplyLog) = dao.insertLog(log)

    suspend fun clearAllLogs() = dao.clearAllLogs()

    suspend fun isGraphMessageProcessed(messageId: String): Boolean =
        dao.isGraphMessageProcessed(messageId)

    suspend fun markGraphMessageProcessed(messageId: String) {
        dao.markGraphMessageProcessed(ProcessedGraphMessage(messageId = messageId))
    }

    suspend fun isSenderInCooldown(
        senderName: String,
        packageName: String,
        cooldownMinutes: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (cooldownMinutes <= 0) return false
        val lastSent = dao.getLastSentTimestamp(senderName, packageName) ?: return false
        val elapsedMillis = nowMillis - lastSent
        return elapsedMillis < cooldownMinutes * 60_000L
    }

    companion object {
        fun resolveReplyText(
            incomingMessage: String,
            enabledRules: List<KeywordRule>,
            defaultReplyMessage: String
        ): String? {
            val normalizedIncoming = incomingMessage.trim()
            for (rule in enabledRules) {
                if (!rule.isEnabled) continue
                val target = rule.keyword.trim()
                if (target.isEmpty()) continue
                val matched = if (rule.exactMatch) {
                    normalizedIncoming.equals(target, ignoreCase = true)
                } else {
                    normalizedIncoming.contains(target, ignoreCase = true)
                }
                if (matched && rule.replyMessage.isNotBlank()) {
                    return rule.replyMessage.trim()
                }
            }
            return defaultReplyMessage.trim().takeIf { it.isNotEmpty() }
        }
    }
}

object AppGraph {
    @Volatile
    private var repository: AutoReplyRepository? = null

    fun provideRepository(context: Context): AutoReplyRepository {
        return repository ?: synchronized(this) {
            repository ?: run {
                val appContext = context.applicationContext
                val db = AppDatabase.getInstance(appContext)
                val prefs = SettingsPreferencesRepository(appContext)
                AutoReplyRepository(db.autoReplyDao(), prefs)
            }.also { repository = it }
        }
    }
}
