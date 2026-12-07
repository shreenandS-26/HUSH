package org.relay.mesh.data.repository

import kotlinx.coroutines.flow.Flow
import org.relay.mesh.core.database.PeerDao
import org.relay.mesh.core.model.PeerEntity
import org.relay.mesh.core.network.NearbyConnectionsManager

class PeerRepository(
    private val peerDao: PeerDao,
    private val nearbyManager: NearbyConnectionsManager?
) {
    fun getAllPeers(): Flow<List<PeerEntity>> = peerDao.getAllPeers()

    fun getConnectedPeers(): Flow<List<PeerEntity>> = peerDao.getConnectedPeers()

    fun getConnectedCount(): Flow<Int> = peerDao.getConnectedCount()

    suspend fun upsertPeer(peer: PeerEntity) = peerDao.upsert(peer)

    suspend fun updateConnection(deviceId: String, connected: Boolean, endpointId: String) =
        peerDao.updateConnection(deviceId, connected, endpointId)

    suspend fun clearAll() = peerDao.clearAllConnections()

    fun connectToEndpoint(endpointId: String, name: String) {
        nearbyManager?.requestConnection(endpointId, name)
    }

    fun disconnectEndpoint(endpointId: String) {
        nearbyManager?.disconnectPeer(endpointId)
    }
}
