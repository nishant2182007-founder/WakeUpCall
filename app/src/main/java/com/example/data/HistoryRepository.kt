package com.example.data

import com.example.data.db.ChallengeHistoryDao
import com.example.data.db.ChallengeHistoryEntity
import com.example.data.db.ChallengeOutcome
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class HistorySummary(
    val totalCompleted: Int = 0,
    val totalMissed: Int = 0,
    val currentStreak: Int = 0,
    val averageScanSeconds: Int? = null
)

class HistoryRepository(
    private val dao: ChallengeHistoryDao
) {
    val allHistory: Flow<List<ChallengeHistoryEntity>> = dao.observeAllHistory()

    val summary: Flow<HistorySummary> = allHistory.map { list ->
        val completed = list.filter { it.status == ChallengeOutcome.COMPLETED.name }
        val missed = list.count { it.status == ChallengeOutcome.MISSED.name }
        var streak = 0
        for (item in list) {
            if (item.status == ChallengeOutcome.COMPLETED.name) {
                streak++
            } else {
                break
            }
        }
        val avgScan = completed.mapNotNull { it.elapsedToScanSeconds }
            .takeIf { it.isNotEmpty() }
            ?.average()
            ?.toInt()
        HistorySummary(
            totalCompleted = completed.size,
            totalMissed = missed,
            currentStreak = streak,
            averageScanSeconds = avgScan
        )
    }

    suspend fun recordCompleted(
        scheduledAlarmTimeMillis: Long,
        triggeredAtMillis: Long,
        qrScanTimeMillis: Long,
        durationSeconds: Int,
        strictModeUsed: Boolean
    ) {
        val elapsedSeconds = ((qrScanTimeMillis - triggeredAtMillis) / 1000L)
            .toInt()
            .coerceIn(0, durationSeconds)
        dao.insertRecord(
            ChallengeHistoryEntity(
                scheduledAlarmTimeMillis = scheduledAlarmTimeMillis,
                triggeredAtMillis = triggeredAtMillis,
                qrScanTimeMillis = qrScanTimeMillis,
                durationSeconds = durationSeconds,
                elapsedToScanSeconds = elapsedSeconds,
                status = ChallengeOutcome.COMPLETED.name,
                strictModeUsed = strictModeUsed
            )
        )
    }

    suspend fun recordMissed(
        scheduledAlarmTimeMillis: Long,
        triggeredAtMillis: Long,
        durationSeconds: Int,
        strictModeUsed: Boolean
    ) {
        dao.insertRecord(
            ChallengeHistoryEntity(
                scheduledAlarmTimeMillis = scheduledAlarmTimeMillis,
                triggeredAtMillis = triggeredAtMillis,
                qrScanTimeMillis = null,
                durationSeconds = durationSeconds,
                elapsedToScanSeconds = null,
                status = ChallengeOutcome.MISSED.name,
                strictModeUsed = strictModeUsed
            )
        )
    }

    suspend fun clearAll() {
        dao.clearAll()
    }
}
