package org.relay.mesh.data.repository

import kotlinx.coroutines.flow.Flow
import org.relay.mesh.core.crypto.Ed25519Manager
import org.relay.mesh.core.database.BulletinDao
import org.relay.mesh.core.database.DiagnosticDao
import org.relay.mesh.core.database.MessageDao
import org.relay.mesh.core.model.BulletinEntity
import org.relay.mesh.core.model.DeliveryStatus
import org.relay.mesh.core.model.MessageCategory
import org.relay.mesh.core.model.MessageEntity
import org.relay.mesh.core.network.NearbyConnectionsManager
import org.relay.mesh.core.routing.MeshPacket
import org.relay.mesh.core.routing.StoreAndForwardEngine
import org.relay.mesh.core.routing.WireMessage
import java.security.MessageDigest
import java.util.UUID

class BulletinRepository(
    private val localDeviceId: String,
    private val bulletinDao: BulletinDao,
    private val messageDao: MessageDao,
    private val diagnosticDao: DiagnosticDao,
    private val nearbyManager: NearbyConnectionsManager?,
    private val engine: StoreAndForwardEngine?
) {
    fun getAllBulletins(): Flow<List<BulletinEntity>> = bulletinDao.getAllBulletins()

    fun getVerifiedBulletins(): Flow<List<BulletinEntity>> = bulletinDao.getVerifiedBulletins()

    fun getDiagnosticStats() = diagnosticDao.getStats()

    /**
     * Issue an official signed bulletin using the authority key.
     */
    suspend fun issueOfficialBulletin(title: String, body: String): BulletinEntity? {
        val now = System.currentTimeMillis()
        val rawId = "bulletin-$now-${UUID.randomUUID()}"
        val id = MessageDigest.getInstance("SHA-256")
            .digest(rawId.toByteArray(Charsets.UTF_8))
            .take(8)
            .joinToString("") { "%02x".format(it) }

        val signature = Ed25519Manager.signWithDevAuthority(id, body) ?: return null

        val bulletin = BulletinEntity(
            id = id,
            issuerId = "OFFICIAL-RELAY-AUTHORITY",
            title = title,
            body = body,
            severity = "CRITICAL",
            issuedAt = now,
            expiresAt = now + (48 * 3600 * 1000L),
            signature = signature,
            isVerified = true,
            isOfficial = true
        )
        bulletinDao.insert(bulletin)

        // Also add to messages table with kind=bulletin and prio=8 so it syncs across the mesh
        val messageEntity = MessageEntity(
            id = id,
            conversationId = "bulletins",
            senderDeviceId = "OFFICIAL-AUTHORITY",
            recipientDeviceId = "*",
            body = body,
            timestamp = now,
            category = MessageCategory.INFO,
            urgency = 3,
            hopCount = 0,
            isGatewayDestination = false,
            isBulletin = true,
            signature = signature,
            isVerified = true,
            deliveryStatus = DeliveryStatus.STORED,
            syncPriority = 8,
            isLocalSender = true
        )
        messageDao.insert(messageEntity)

        // Broadcast to connected peers
        val wire = WireMessage.fromEntity(messageEntity)
        nearbyManager?.broadcastPacket(MeshPacket.Push(localDeviceId, listOf(wire)))

        return bulletin
    }

    /**
     * Demo tool: inject an unauthorized forgery attempt to demonstrate rejection and diagnostic counter increment.
     */
    suspend fun injectForgedBulletinDemo(fakeText: String = "Shelter moved. Send payment to claim spot."): Boolean {
        val now = System.currentTimeMillis()
        val fakeId = "forgery-${UUID.randomUUID().toString().take(8)}"
        val forgedSig = Ed25519Manager.forgeBulletinSignature(fakeId, fakeText)

        val wireMessage = WireMessage(
            id = fakeId,
            kind = "bulletin",
            from = "ROGUE-DEVICE",
            to = "*",
            text = fakeText,
            t = now,
            hops = 0,
            type = "info",
            urgency = 3,
            prio = 8,
            sig = forgedSig
        )

        // Process through engine which strictly verifies signatures
        return engine?.processIncomingMessage(wireMessage) ?: false
    }
}
