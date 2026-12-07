package org.relay.mesh.sdk.internal.routing

import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.relay.mesh.sdk.internal.crypto.Ed25519Manager
import org.relay.mesh.sdk.internal.database.BulletinDao
import org.relay.mesh.sdk.internal.database.DiagnosticDao
import org.relay.mesh.sdk.internal.database.MessageDao
import org.relay.mesh.sdk.internal.model.BulletinEntity
import org.relay.mesh.sdk.internal.model.DeliveryStatus
import org.relay.mesh.sdk.internal.model.MessageEntity

class StoreAndForwardEngine(
    private val localDeviceId: String,
    private val messageDao: MessageDao,
    private val bulletinDao: BulletinDao,
    private val diagnosticDao: DiagnosticDao,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.IO)
) {
    companion object {
        const val TAG = "RelayEngine"
        const val MAX_HOPS = 12
        const val BATCH_CAP = 5
        const val SYNC_INTERVAL_MS = 2000L
    }

    interface PacketSender {
        suspend fun sendPacketToPeer(endpointId: String, packet: MeshPacket)
    }

    var packetSender: PacketSender? = null
    var onMessageStored: ((WireMessage) -> Unit)? = null
    private val syncJobs = mutableMapOf<String, Job>() // endpointId -> Job

    /**
     * Start the 2-second periodic sync loop for a connected peer endpoint.
     */
    fun onPeerConnected(endpointId: String) {
        syncJobs[endpointId]?.cancel()
        syncJobs[endpointId] = scope.launch {
            Log.d(TAG, "Starting sync loop for peer endpoint: $endpointId")
            while (isActive) {
                try {
                    // Send manifest of local message IDs to initiate sync round
                    val localIds = messageDao.getAllIds()
                    val manifest = MeshPacket.Manifest(localDeviceId, localIds)
                    packetSender?.sendPacketToPeer(endpointId, manifest)
                    diagnosticDao.incrementSyncRounds()
                } catch (e: Exception) {
                    Log.w(TAG, "Sync error with $endpointId: ${e.message}")
                }
                delay(SYNC_INTERVAL_MS)
            }
        }
    }

    fun onPeerDisconnected(endpointId: String) {
        syncJobs[endpointId]?.cancel()
        syncJobs.remove(endpointId)
        Log.d(TAG, "Stopped sync loop for peer endpoint: $endpointId")
    }

    /**
     * Handle incoming packet from a connected peer.
     */
    suspend fun handleIncomingPacket(endpointId: String, packet: MeshPacket) {
        when (packet) {
            is MeshPacket.Manifest -> {
                // Peer has informed us of their message IDs.
                // 1. Send messages that peer does not have (up to BATCH_CAP = 5, highest priority first)
                val peerHasSet = packet.haveIds.toSet()
                val candidates = messageDao.getTopForSync(limit = 20)
                val missingForPeer = candidates.filter { it.id !in peerHasSet }
                    .sortedWith(compareByDescending<MessageEntity> { it.syncPriority }.thenBy { it.timestamp })
                    .take(BATCH_CAP)

                if (missingForPeer.isNotEmpty()) {
                    val wireList = missingForPeer.map { WireMessage.fromEntity(it) }
                    packetSender?.sendPacketToPeer(endpointId, MeshPacket.Push(localDeviceId, wireList))
                    diagnosticDao.incrementForwarded(wireList.size)
                }

                // 2. Identify messages peer has that we are missing, and request them via Pull
                val localIds = messageDao.getAllIds().toSet()
                val weNeed = packet.haveIds.filter { it !in localIds }.take(BATCH_CAP)
                if (weNeed.isNotEmpty()) {
                    packetSender?.sendPacketToPeer(endpointId, MeshPacket.Pull(localDeviceId, weNeed))
                }
            }

            is MeshPacket.Pull -> {
                // Peer is requesting specific message IDs
                val requestedSet = packet.requestedIds.toSet()
                val toSend = mutableListOf<WireMessage>()
                for (id in requestedSet) {
                    val entity = messageDao.getById(id)
                    if (entity != null && entity.hopCount < MAX_HOPS) {
                        toSend.add(WireMessage.fromEntity(entity))
                    }
                }
                if (toSend.isNotEmpty()) {
                    val batch = toSend.take(BATCH_CAP)
                    packetSender?.sendPacketToPeer(endpointId, MeshPacket.Push(localDeviceId, batch))
                    diagnosticDao.incrementForwarded(batch.size)
                }
            }

            is MeshPacket.Push -> {
                // Peer is pushing messages to us. Process each one.
                for (wireMsg in packet.messages) {
                    processIncomingMessage(wireMsg)
                }
            }
        }
    }

    /**
     * Process an incoming wire message adhering to duplicate detection, hop limits,
     * and cryptographic verification.
     */
    suspend fun processIncomingMessage(wireMsg: WireMessage): Boolean {
        // 1. Duplicate detection: check if already exists
        val existing = messageDao.getById(wireMsg.id)
        if (existing != null) {
            diagnosticDao.incrementDuplicates()
            Log.d(TAG, "Duplicate message rejected: ${wireMsg.id.take(8)}")
            return false
        }

        // 2. Hop limit check: increment hops by 1 on receive
        val nextHops = wireMsg.hops + 1
        if (nextHops > MAX_HOPS) {
            diagnosticDao.incrementMaxHops()
            Log.d(TAG, "Message exceeded max hops ($nextHops > $MAX_HOPS), dropped: ${wireMsg.id.take(8)}")
            return false
        }

        // 3. Cryptographic signature check for official bulletins
        if (wireMsg.kind == "bulletin") {
            val sig = wireMsg.sig
            if (sig == null || !Ed25519Manager.verifyBulletin(wireMsg.id, wireMsg.text, sig)) {
                diagnosticDao.incrementRejectedBulletins()
                Log.w(TAG, "REJECTED forged bulletin signature for ID: ${wireMsg.id.take(8)}")
                return false
            }

            // Valid signature confirmed
            val bulletin = BulletinEntity(
                id = wireMsg.id,
                issuerId = wireMsg.from,
                title = "Official Alert from ${wireMsg.from}",
                body = wireMsg.text,
                severity = if (wireMsg.urgency >= 3) "CRITICAL" else "WARNING",
                issuedAt = wireMsg.t,
                expiresAt = wireMsg.t + (24 * 3600 * 1000L),
                signature = sig,
                isVerified = true,
                isOfficial = true
            )
            bulletinDao.insert(bulletin)
        }

        // 4. Persist to Room database with incremented hop count
        val entity = wireMsg.copy(hops = nextHops).toEntity(isLocal = false).copy(
            isVerified = (wireMsg.kind == "bulletin"),
            deliveryStatus = if (wireMsg.to == localDeviceId) DeliveryStatus.DELIVERED_TO_DESTINATION else DeliveryStatus.FORWARDED
        )
        val insertedId = messageDao.insert(entity)
        if (insertedId > 0 && wireMsg.from != localDeviceId) {
            onMessageStored?.invoke(wireMsg)
        }
        Log.d(TAG, "Stored ${wireMsg.kind} ${wireMsg.id.take(8)} hops=$nextHops prio=${entity.syncPriority}")
        return insertedId > 0
    }
}

