package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ChallengeHistoryDao {

    @Query("SELECT * FROM challenge_history ORDER BY triggeredAtMillis DESC")
    fun observeAllHistory(): Flow<List<ChallengeHistoryEntity>>

    @Query("SELECT * FROM challenge_history ORDER BY triggeredAtMillis DESC LIMIT :limit")
    suspend fun getRecentHistory(limit: Int): List<ChallengeHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: ChallengeHistoryEntity): Long

    @Query("DELETE FROM challenge_history")
    suspend fun clearAll()
}
