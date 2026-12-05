package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "keyword_rules")
data class KeywordRule(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val keyword: String,
    val replyMessage: String,
    val exactMatch: Boolean = false,
    val isEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reply_logs")
data class ReplyLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val senderName: String,
    val incomingMessage: String,
    val replySent: String,
    val sourceAppName: String,
    val packageName: String,
    val status: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "processed_graph_messages")
data class ProcessedGraphMessage(
    @PrimaryKey val messageId: String,
    val processedAt: Long = System.currentTimeMillis()
)

object ReplyStatus {
    const val SENT = "SENT"
    const val SIMULATED_SENT = "SIMULATED_SENT"
    const val FAILED = "FAILED"
}

object SupportedPackages {
    const val MESSENGER = "com.facebook.orca"
    const val MESSENGER_LITE = "com.facebook.mlite"
    const val FACEBOOK = "com.facebook.katana"
    const val PAGE_API = "meta_page_api"

    fun displayNameFor(packageName: String, ownPackageName: String): String = when (packageName) {
        MESSENGER -> "Messenger"
        MESSENGER_LITE -> "Messenger Lite"
        FACEBOOK -> "Facebook"
        PAGE_API -> "Facebook Page API"
        ownPackageName -> "Test Simulator"
        else -> packageName
    }
}
