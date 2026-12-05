package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AutoReplyDao {
    @Query("SELECT * FROM keyword_rules ORDER BY createdAt DESC")
    fun getAllRules(): Flow<List<KeywordRule>>

    @Query("SELECT * FROM keyword_rules WHERE isEnabled = 1 ORDER BY createdAt DESC")
    suspend fun getEnabledRulesSync(): List<KeywordRule>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRule(rule: KeywordRule)

    @Update
    suspend fun updateRule(rule: KeywordRule)

    @Query("DELETE FROM keyword_rules WHERE id = :id")
    suspend fun deleteRuleById(id: Int)

    @Query("SELECT * FROM reply_logs ORDER BY timestamp DESC LIMIT 100")
    fun getRecentLogs(): Flow<List<ReplyLog>>

    @Query("SELECT COUNT(*) FROM reply_logs WHERE status IN ('SENT', 'SIMULATED_SENT')")
    fun getTotalSentCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM reply_logs WHERE status IN ('SENT', 'SIMULATED_SENT') AND timestamp >= :startOfDayMillis")
    fun getTodaySentCount(startOfDayMillis: Long): Flow<Int>

    @Query(
        "SELECT MAX(timestamp) FROM reply_logs " +
            "WHERE senderName = :senderName AND packageName = :packageName " +
            "AND status IN ('SENT', 'SIMULATED_SENT')"
    )
    suspend fun getLastSentTimestamp(senderName: String, packageName: String): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: ReplyLog)

    @Query("DELETE FROM reply_logs")
    suspend fun clearAllLogs()

    @Query("SELECT EXISTS(SELECT 1 FROM processed_graph_messages WHERE messageId = :messageId)")
    suspend fun isGraphMessageProcessed(messageId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun markGraphMessageProcessed(message: ProcessedGraphMessage)
}
