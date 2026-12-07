package org.relay.mesh.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.relay.mesh.core.database.MessageDao
import org.relay.mesh.core.model.DeliveryStatus
import org.relay.mesh.core.model.MessageCategory
import org.relay.mesh.core.model.MessageEntity
import org.relay.mesh.core.network.NearbyConnectionsManager
import org.relay.mesh.core.routing.MeshPacket
import org.relay.mesh.core.routing.WireMessage
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.UUID

data class GatewaySummaryResult(
    val isAi: Boolean,
    val summaryText: String
)

class GatewayRepository(
    private val localDeviceId: String,
    private val messageDao: MessageDao,
    private val nearbyManager: NearbyConnectionsManager?
) {
    fun getGatewayReports(): Flow<List<MessageEntity>> = messageDao.getGatewayQueue()

    /**
     * Generate an aggregated summary of field reports.
     * Uses the external gateway backend if accessible, with automatic rule-based grouping fallback.
     */
    suspend fun generateSummary(reports: List<MessageEntity>, backendBaseUrl: String = "http://10.0.2.2:3000"): GatewaySummaryResult = withContext(Dispatchers.IO) {
        if (reports.isEmpty()) {
            return@withContext GatewaySummaryResult(isAi = false, summaryText = "No remote reports currently queued.")
        }

        // Try connecting to external Gateway backend if configured
        try {
            val url = URL("$backendBaseUrl/api/summary")
            val conn = url.openConnection() as HttpURLConnection
            conn.connectTimeout = 3000
            conn.readTimeout = 5000
            conn.requestMethod = "GET"
            if (conn.responseCode == 200) {
                val response = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(response)
                return@withContext GatewaySummaryResult(
                    isAi = json.optBoolean("ai", false),
                    summaryText = json.optString("text", "No summary available.")
                )
            }
        } catch (_: Exception) {
            // Fallback to local rule-based grouping
        }

        // Rule-based grouping fallback
        val grouped = reports.groupBy { it.category }
        val sb = StringBuilder()
        sb.append("Rule-Based Incident Summary (Offline Mode):\n")
        sb.append("Total remote reports: ${reports.size}\n\n")

        val sortedGroups = grouped.entries.sortedByDescending { (_, msgs) -> msgs.maxOfOrNull { it.urgency } ?: 0 }

        for ((category, list) in sortedGroups) {
            val highestUrgency = list.maxOfOrNull { it.urgency } ?: 0
            val sample = list.firstOrNull()?.body ?: ""
            sb.append("• ${category.displayName}: ${list.size} report(s). Peak Urgency: $highestUrgency/3\n")
            sb.append("  Sample: \"$sample\"\n\n")
        }

        GatewaySummaryResult(isAi = false, summaryText = sb.toString().trim())
    }

    /**
     * Dispatch an authorized reply from a remote helper back into the mesh network.
     * The reply enters the store-and-forward mesh with `from = REMOTE` and travels to the target device.
     */
    suspend fun sendRemoteReply(
        targetDeviceId: String,
        replyText: String,
        originalReportId: String? = null
    ): MessageEntity = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val rawId = "reply-$now-${UUID.randomUUID()}"
        val id = MessageDigest.getInstance("SHA-256")
            .digest(rawId.toByteArray(Charsets.UTF_8))
            .take(8)
            .joinToString("") { "%02x".format(it) }

        val replyEntity = MessageEntity(
            id = id,
            conversationId = targetDeviceId,
            senderDeviceId = "REMOTE-HELPER",
            recipientDeviceId = targetDeviceId,
            body = replyText.take(500),
            timestamp = now,
            category = MessageCategory.INFO,
            urgency = 2,
            hopCount = 0,
            isGatewayDestination = false,
            isBulletin = false,
            deliveryStatus = DeliveryStatus.STORED,
            syncPriority = 6,
            isLocalSender = true
        )

        messageDao.insert(replyEntity)

        // Update original report status to RECEIVED_BY_GATEWAY if provided
        if (originalReportId != null) {
            messageDao.updateDeliveryStatus(originalReportId, DeliveryStatus.RECEIVED_BY_GATEWAY)
        }

        // Broadcast reply to connected mesh peers so it gets carried to destination
        val wire = WireMessage.fromEntity(replyEntity)
        nearbyManager?.broadcastPacket(MeshPacket.Push(localDeviceId, listOf(wire)))

        replyEntity
    }
}
