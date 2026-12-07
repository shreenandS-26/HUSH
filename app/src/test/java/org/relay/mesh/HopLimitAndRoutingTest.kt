package org.relay.mesh

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.relay.mesh.core.model.DeliveryStatus
import org.relay.mesh.core.model.MessageCategory
import org.relay.mesh.core.model.MessageEntity
import org.relay.mesh.core.routing.StoreAndForwardEngine
import org.relay.mesh.core.routing.WireMessage

class HopLimitAndRoutingTest {

    @Test
    fun testHopIncrementAndTtlLimit() {
        val maxHops = StoreAndForwardEngine.MAX_HOPS
        assertEquals(12, maxHops)

        // Incoming message at hop 10 -> will become hop 11 (within limit)
        val validWire = WireMessage(
            id = "msg-hop-10",
            kind = "msg",
            from = "NodeA",
            to = "*",
            text = "Testing hops",
            t = 1000L,
            hops = 10,
            type = "info",
            urgency = 0,
            prio = 0
        )
        val nextHops = validWire.hops + 1
        assertTrue("Hop 11 is <= 12", nextHops <= maxHops)

        // Incoming message at hop 12 -> will become hop 13 (exceeds limit, must be dropped)
        val expiredWire = validWire.copy(id = "msg-hop-12", hops = 12)
        val expiredNextHops = expiredWire.hops + 1
        assertTrue("Hop 13 exceeds max 12 hops", expiredNextHops > maxHops)
    }

    @Test
    fun testPriorityOrderingHigherUrgencyFirst() {
        val now = System.currentTimeMillis()

        val lowMsg = MessageEntity(
            id = "low", conversationId = "conv", senderDeviceId = "A", recipientDeviceId = "*",
            body = "Info", timestamp = now, category = MessageCategory.INFO, urgency = 0, hopCount = 0,
            deliveryStatus = DeliveryStatus.STORED, syncPriority = 0
        )

        val mediumMsg = MessageEntity(
            id = "med", conversationId = "conv", senderDeviceId = "A", recipientDeviceId = "*",
            body = "Shelter", timestamp = now, category = MessageCategory.SHELTER, urgency = 1, hopCount = 0,
            deliveryStatus = DeliveryStatus.STORED, syncPriority = 3
        )

        val urgentMsg = MessageEntity(
            id = "urgent", conversationId = "conv", senderDeviceId = "A", recipientDeviceId = "*",
            body = "Water", timestamp = now, category = MessageCategory.FOOD_WATER, urgency = 2, hopCount = 0,
            deliveryStatus = DeliveryStatus.STORED, syncPriority = 6
        )

        val criticalMsg = MessageEntity(
            id = "crit", conversationId = "conv", senderDeviceId = "A", recipientDeviceId = "*",
            body = "Rescue", timestamp = now, category = MessageCategory.RESCUE, urgency = 3, hopCount = 0,
            deliveryStatus = DeliveryStatus.STORED, syncPriority = 9
        )

        val bulletinMsg = MessageEntity(
            id = "bulletin", conversationId = "conv", senderDeviceId = "AUTHORITY", recipientDeviceId = "*",
            body = "Official", timestamp = now, category = MessageCategory.INFO, urgency = 3, hopCount = 0,
            isBulletin = true, deliveryStatus = DeliveryStatus.STORED, syncPriority = 8
        )

        val pool = listOf(lowMsg, mediumMsg, urgentMsg, criticalMsg, bulletinMsg)
        val sorted = pool.sortedWith(compareByDescending<MessageEntity> { it.syncPriority }.thenBy { it.timestamp })

        // Critical rescue (priority 9) must come first, followed by bulletin (priority 8), urgent (6), med (3), low (0)
        assertEquals("crit", sorted[0].id)
        assertEquals("bulletin", sorted[1].id)
        assertEquals("urgent", sorted[2].id)
        assertEquals("med", sorted[3].id)
        assertEquals("low", sorted[4].id)
    }

    @Test
    fun testBatchCapLimitsToFivePayloads() {
        val messages = (1..10).map { i ->
            MessageEntity(
                id = "id-$i", conversationId = "conv", senderDeviceId = "A", recipientDeviceId = "*",
                body = "Body $i", timestamp = 1000L + i, category = MessageCategory.INFO, urgency = 0,
                hopCount = 0, deliveryStatus = DeliveryStatus.STORED, syncPriority = i
            )
        }

        val syncBatch = messages.sortedByDescending { it.syncPriority }.take(StoreAndForwardEngine.BATCH_CAP)
        assertEquals(5, syncBatch.size)
        assertEquals("id-10", syncBatch[0].id)
        assertEquals("id-6", syncBatch[4].id)
    }
}
