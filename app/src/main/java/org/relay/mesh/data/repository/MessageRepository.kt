package org.relay.mesh.data.repository

import kotlinx.coroutines.flow.Flow
import org.relay.mesh.core.database.DiagnosticDao
import org.relay.mesh.core.database.MessageDao
import org.relay.mesh.core.model.DeliveryStatus
import org.relay.mesh.core.model.MessageCategory
import org.relay.mesh.core.model.MessageEntity
import org.relay.mesh.core.network.NearbyConnectionsManager
import org.relay.mesh.core.routing.MeshPacket
import org.relay.mesh.core.routing.WireMessage
import org.relay.mesh.core.triage.KeywordTriageEngine
import java.security.MessageDigest
import java.util.UUID

class MessageRepository(
    private val localDeviceId: String,
    private val messageDao: MessageDao,
    private val diagnosticDao: DiagnosticDao,
    private val nearbyManager: NearbyConnectionsManager?
) {
    fun getAllMessages(): Flow<List<MessageEntity>> = messageDao.getAllMessages()

    fun getChatMessages(): Flow<List<MessageEntity>> = messageDao.getChatMessages()

    fun getGatewayQueue(): Flow<List<MessageEntity>> = messageDao.getGatewayQueue()

    fun getConversation(convId: String): Flow<List<MessageEntity>> = messageDao.getByConversation(convId)

    /**
     * Create and store a new message before transmission.
     * Guaranteed to persist first.
     */
    suspend fun createAndSendMessage(
        recipientId: String, // "*", "REMOTE", or deviceId
        text: String,
        overrideCategory: MessageCategory? = null,
        overrideUrgency: Int? = null
    ): MessageEntity {
        val trimmed = text.take(500)
        val triageResult = KeywordTriageEngine.triage(trimmed)

        val finalCategory = overrideCategory ?: triageResult.category
        val finalUrgency = overrideUrgency ?: triageResult.urgency

        val now = System.currentTimeMillis()
        val rawId = "$localDeviceId-$now-${UUID.randomUUID()}"
        val id = MessageDigest.getInstance("SHA-256")
            .digest(rawId.toByteArray(Charsets.UTF_8))
            .take(8)
            .joinToString("") { "%02x".format(it) }

        val isGateway = (recipientId == "REMOTE")
        val entity = MessageEntity(
            id = id,
            conversationId = if (isGateway) "gateway" else (if (recipientId == "*") "public" else recipientId),
            senderDeviceId = localDeviceId,
            recipientDeviceId = recipientId,
            body = trimmed,
            timestamp = now,
            category = finalCategory,
            urgency = finalUrgency,
            hopCount = 0,
            isGatewayDestination = isGateway,
            isBulletin = false,
            deliveryStatus = DeliveryStatus.QUEUED,
            syncPriority = finalUrgency * 3,
            isLocalSender = true
        )

        // 1. Authoritative local persistence
        messageDao.insert(entity)

        // 2. Broadcast immediately to any currently connected peers
        val wire = WireMessage.fromEntity(entity)
        val pushPacket = MeshPacket.Push(localDeviceId, listOf(wire))
        nearbyManager?.broadcastPacket(pushPacket)

        return entity
    }

    /**
     * High priority emergency rescue request.
     */
    suspend fun sendEmergencySos(details: String = "EMERGENCY SOS: Rescue required immediately!"): MessageEntity {
        return createAndSendMessage(
            recipientId = "*",
            text = details,
            overrideCategory = MessageCategory.RESCUE,
            overrideUrgency = 3
        )
    }

    /**
     * One-tap "I am safe" check-in broadcast.
     */
    suspend fun sendSafeCheckIn(displayName: String, notes: String = ""): MessageEntity {
        val body = if (notes.isBlank()) {
            "I AM SAFE. Status check-in from $displayName."
        } else {
            "I AM SAFE ($displayName): $notes"
        }
        return createAndSendMessage(
            recipientId = "*",
            text = body,
            overrideCategory = MessageCategory.INFO,
            overrideUrgency = 1
        )
    }
}
