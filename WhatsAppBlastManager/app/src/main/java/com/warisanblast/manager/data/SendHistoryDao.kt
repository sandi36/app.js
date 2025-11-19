package com.warisanblast.manager.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SendHistoryDao {
    @Query("SELECT * FROM send_history ORDER BY timestamp DESC LIMIT 100")
    fun getRecentHistory(): Flow<List<SendHistory>>

    @Query("SELECT * FROM send_history WHERE timestamp >= :startTime")
    fun getHistorySince(startTime: Long): Flow<List<SendHistory>>

    @Query("SELECT COUNT(*) FROM send_history WHERE status = 'SENT' AND timestamp >= :startTime")
    fun getSentCountSince(startTime: Long): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(history: SendHistory): Long

    @Query("DELETE FROM send_history WHERE timestamp < :beforeTime")
    suspend fun deleteOldHistory(beforeTime: Long)

    @Query("SELECT * FROM send_history WHERE status = 'FAILED' ORDER BY timestamp DESC")
    fun getFailedHistory(): Flow<List<SendHistory>>
}
