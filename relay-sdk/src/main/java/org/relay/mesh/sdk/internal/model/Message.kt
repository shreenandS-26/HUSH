package org.relay.mesh.sdk.internal.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "messages",
    indices = [
        Index(value = ["id"], unique = true),
        Index(value = ["conversationId"]),
        Index(value = ["timestamp"]),
        Index(value = ["urgency"]),
        Index(value = ["deliveryStatus"]),
        Index(value = ["syncPriority"])
    ]
)
data class MessageEntity(
    @PrimaryKey
    val id: String,
    val conversationId: String,
    val senderDeviceId: String,
    val recipientDeviceId: String, // "*" for broadcast, "REMOTE" for gateway, or specific deviceId
    val body: String,
    val timestamp: Long,
    val category: MessageCategory,
    val urgency: Int, // 0..3
    val hopCount: Int, // 0..12
    val expiryTime: Long = 0L,
    val isGatewayDestination: Boolean = (recipientDeviceId == "REMOTE"),
    val isBulletin: Boolean = false,
    val signature: String? = null,
    val isVerified: Boolean = false,
    val deliveryStatus: DeliveryStatus = DeliveryStatus.STORED,
    val syncPriority: Int = if (isBulletin) 8 else urgency * 3,
    val isLocalSender: Boolean = false
) {
    companion object {
        const val MAX_HOPS = 12
        const val MAX_BODY_LENGTH = 500
    }
}

