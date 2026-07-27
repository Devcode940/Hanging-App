package com.floatingbrowser.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history ORDER BY visitTime DESC LIMIT 100")
    fun getRecent(): Flow<List<HistoryEntity>>

    @Query("SELECT * FROM history WHERE url LIKE '%' || :query || '%' OR title LIKE '%' || :query || '%' ORDER BY visitTime DESC LIMIT 10")
    suspend fun search(query: String): List<HistoryEntity>

    @Insert
    suspend fun insert(history: HistoryEntity)

    @Query("DELETE FROM history WHERE visitTime < :before")
    suspend fun deleteOlderThan(before: Long)
}
