package org.relay.mesh.sdk.internal.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import org.relay.mesh.sdk.internal.model.PeerEntity

@Dao
interface PeerDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(peer: PeerEntity)

    @Query("SELECT * FROM peers WHERE deviceId = :deviceId LIMIT 1")
    suspend fun getPeerById(deviceId: String): PeerEntity?

    @Query("SELECT * FROM peers ORDER BY isConnected DESC, lastSeen DESC")
    fun getAllPeers(): Flow<List<PeerEntity>>

    @Query("SELECT * FROM peers WHERE isConnected = 1")
    fun getConnectedPeers(): Flow<List<PeerEntity>>

    @Query("SELECT COUNT(*) FROM peers WHERE isConnected = 1")
    fun getConnectedCount(): Flow<Int>

    @Query("UPDATE peers SET isConnected = :connected, endpointId = :endpointId, lastSeen = :time WHERE deviceId = :deviceId")
    suspend fun updateConnection(deviceId: String, connected: Boolean, endpointId: String, time: Long = System.currentTimeMillis())

    @Query("UPDATE peers SET isConnected = 0 WHERE endpointId = :endpointId")
    suspend fun markEndpointDisconnected(endpointId: String)

    @Query("UPDATE peers SET isConnected = 0")
    suspend fun clearAllConnections()
}

