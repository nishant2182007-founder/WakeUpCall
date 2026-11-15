package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class ChallengeOutcome {
    COMPLETED,
    MISSED
}

@Entity(tableName = "challenge_history")
data class ChallengeHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val scheduledAlarmTimeMillis: Long,
    val triggeredAtMillis: Long,
    val qrScanTimeMillis: Long?,
    val durationSeconds: Int,
    val elapsedToScanSeconds: Int?,
    val status: String, // "COMPLETED" or "MISSED"
    val strictModeUsed: Boolean
)
