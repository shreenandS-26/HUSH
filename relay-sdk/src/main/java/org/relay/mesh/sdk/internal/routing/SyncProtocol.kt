package org.relay.mesh.sdk.internal.routing

import org.json.JSONArray
import org.json.JSONObject
import org.relay.mesh.sdk.internal.model.DeliveryStatus
import org.relay.mesh.sdk.internal.model.MessageCategory
import org.relay.mesh.sdk.internal.model.MessageEntity
import org.relay.mesh.sdk.internal.model.MessageKind

data class WireMessage(
    val id: String,
    val kind: String, // "msg" or "bulletin"
    val from: String,
    val to: String,
    val text: String,
    val t: Long,
    val hops: Int,
    val type: String,
    val urgency: Int,
    val prio: Int,
    val sig: String? = null
) {
    fun toEntity(isLocal: Boolean = false): MessageEntity {
        val category = try {
            when (type.lowercase()) {
                "medical" -> MessageCategory.MEDICAL
                "rescue" -> MessageCategory.RESCUE
                "food_water" -> MessageCategory.FOOD_WATER
                "shelter" -> MessageCategory.SHELTER
                else -> MessageCategory.INFO
            }
        } catch (_: Exception) {
            MessageCategory.INFO
        }

        val isBulletinKind = kind == "bulletin"
        val isGateway = (to == "REMOTE")

        return MessageEntity(
            id = id,
            conversationId = if (isGateway) "gateway" else (if (to == "*") "public" else from),
            senderDeviceId = from,
            recipientDeviceId = to,
            body = text.take(500),
            timestamp = t,
            category = category,
            urgency = urgency.coerceIn(0, 3),
            hopCount = hops,
            isGatewayDestination = isGateway,
            isBulletin = isBulletinKind,
            signature = sig,
            isVerified = false, // Verification evaluated by engine
            deliveryStatus = if (isLocal) DeliveryStatus.QUEUED else DeliveryStatus.STORED,
            syncPriority = if (isBulletinKind) 8 else urgency * 3,
            isLocalSender = isLocal
        )
    }

    fun toJsonObject(): JSONObject {
        val obj = JSONObject()
        obj.put("id", id)
        obj.put("kind", kind)
        obj.put("from", from)
        obj.put("to", to)
        obj.put("text", text)
        obj.put("t", t)
        obj.put("hops", hops)
        obj.put("type", type)
        obj.put("urgency", urgency)
        obj.put("prio", prio)
        if (sig != null) obj.put("sig", sig)
        return obj
    }

    companion object {
        fun fromEntity(entity: MessageEntity): WireMessage {
            val typeStr = when (entity.category) {
                MessageCategory.MEDICAL -> "medical"
                MessageCategory.RESCUE -> "rescue"
                MessageCategory.FOOD_WATER -> "food_water"
                MessageCategory.SHELTER -> "shelter"
                MessageCategory.INFO -> "info"
            }
            return WireMessage(
                id = entity.id,
                kind = if (entity.isBulletin) "bulletin" else "msg",
                from = entity.senderDeviceId,
                to = entity.recipientDeviceId,
                text = entity.body,
                t = entity.timestamp,
                hops = entity.hopCount,
                type = typeStr,
                urgency = entity.urgency,
                prio = entity.syncPriority,
                sig = entity.signature
            )
        }

        fun fromJsonObject(obj: JSONObject): WireMessage {
            return WireMessage(
                id = obj.getString("id"),
                kind = obj.optString("kind", "msg"),
                from = obj.optString("from", "unknown"),
                to = obj.optString("to", "*"),
                text = obj.optString("text", ""),
                t = obj.optLong("t", System.currentTimeMillis()),
                hops = obj.optInt("hops", 0),
                type = obj.optString("type", "info"),
                urgency = obj.optInt("urgency", 0),
                prio = obj.optInt("prio", 0),
                sig = if (obj.has("sig")) obj.getString("sig") else null
            )
        }
    }
}

sealed class MeshPacket {
    data class Manifest(val senderId: String, val haveIds: List<String>) : MeshPacket()
    data class Push(val senderId: String, val messages: List<WireMessage>) : MeshPacket()
    data class Pull(val senderId: String, val requestedIds: List<String>) : MeshPacket()

    fun toJsonBytes(): ByteArray {
        val root = JSONObject()
        when (this) {
            is Manifest -> {
                root.put("type", "manifest")
                root.put("senderId", senderId)
                val arr = JSONArray()
                haveIds.forEach { arr.put(it) }
                root.put("haveIds", arr)
            }
            is Push -> {
                root.put("type", "push")
                root.put("senderId", senderId)
                val arr = JSONArray()
                messages.forEach { arr.put(it.toJsonObject()) }
                root.put("messages", arr)
            }
            is Pull -> {
                root.put("type", "pull")
                root.put("senderId", senderId)
                val arr = JSONArray()
                requestedIds.forEach { arr.put(it) }
                root.put("requestedIds", arr)
            }
        }
        return root.toString().toByteArray(Charsets.UTF_8)
    }

    companion object {
        fun parse(bytes: ByteArray): MeshPacket? {
            return try {
                val str = String(bytes, Charsets.UTF_8)
                val root = JSONObject(str)
                val senderId = root.optString("senderId", "unknown")
                when (root.optString("type")) {
                    "manifest" -> {
                        val arr = root.optJSONArray("haveIds") ?: JSONArray()
                        val list = mutableListOf<String>()
                        for (i in 0 until arr.length()) list.add(arr.getString(i))
                        Manifest(senderId, list)
                    }
                    "push" -> {
                        val arr = root.optJSONArray("messages") ?: JSONArray()
                        val list = mutableListOf<WireMessage>()
                        for (i in 0 until arr.length()) {
                            list.add(WireMessage.fromJsonObject(arr.getJSONObject(i)))
                        }
                        Push(senderId, list)
                    }
                    "pull" -> {
                        val arr = root.optJSONArray("requestedIds") ?: JSONArray()
                        val list = mutableListOf<String>()
                        for (i in 0 until arr.length()) list.add(arr.getString(i))
                        Pull(senderId, list)
                    }
                    else -> null
                }
            } catch (_: Exception) {
                null
            }
        }
    }
}

