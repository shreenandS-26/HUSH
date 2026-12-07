package org.relay.mesh.sdk.internal.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "peers")
data class PeerEntity(
    @PrimaryKey
    val deviceId: String,
    val endpointId: String = "",
    val endpointName: String = "",
    val lastSeen: Long = System.currentTimeMillis(),
    val isConnected: Boolean = false,
    val isGateway: Boolean = false,
    val messagesExchanged: Int = 0,
    val rssi: Int = 0
)

@Entity(tableName = "diagnostic_stats")
data class DiagnosticStatsEntity(
    @PrimaryKey
    val id: Int = 1,
    val rejectedBulletinsCount: Int = 0,
    val totalMessagesStored: Int = 0,
    val totalMessagesForwarded: Int = 0,
    val syncRoundsCompleted: Int = 0,
    val duplicateMessagesDropped: Int = 0,
    val maxHopsDropped: Int = 0,
    val lastSyncTimestamp: Long = 0L
)

