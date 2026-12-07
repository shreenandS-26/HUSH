package org.relay.mesh.sdk.internal.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import org.relay.mesh.sdk.internal.model.DiagnosticStatsEntity

@Dao
interface DiagnosticDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(stats: DiagnosticStatsEntity)

    @Query("SELECT * FROM diagnostic_stats WHERE id = 1 LIMIT 1")
    fun getStats(): Flow<DiagnosticStatsEntity?>

    @Query("SELECT * FROM diagnostic_stats WHERE id = 1 LIMIT 1")
    suspend fun getStatsDirect(): DiagnosticStatsEntity?

    @Query("UPDATE diagnostic_stats SET rejectedBulletinsCount = rejectedBulletinsCount + 1 WHERE id = 1")
    suspend fun incrementRejectedBulletins()

    @Query("UPDATE diagnostic_stats SET totalMessagesForwarded = totalMessagesForwarded + :count WHERE id = 1")
    suspend fun incrementForwarded(count: Int = 1)

    @Query("UPDATE diagnostic_stats SET syncRoundsCompleted = syncRoundsCompleted + 1, lastSyncTimestamp = :now WHERE id = 1")
    suspend fun incrementSyncRounds(now: Long = System.currentTimeMillis())

    @Query("UPDATE diagnostic_stats SET duplicateMessagesDropped = duplicateMessagesDropped + 1 WHERE id = 1")
    suspend fun incrementDuplicates()

    @Query("UPDATE diagnostic_stats SET maxHopsDropped = maxHopsDropped + 1 WHERE id = 1")
    suspend fun incrementMaxHops()
}

