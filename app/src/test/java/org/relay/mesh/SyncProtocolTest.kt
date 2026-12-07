package org.relay.mesh

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.relay.mesh.core.routing.MeshPacket
import org.relay.mesh.core.routing.WireMessage

class SyncProtocolTest {

    @Test
    fun testManifestPacketSerialization() {
        val manifest = MeshPacket.Manifest(
            senderId = "Node-1",
            haveIds = listOf("msg-1", "msg-2", "bulletin-1")
        )

        val bytes = manifest.toJsonBytes()
        val parsed = MeshPacket.parse(bytes) as? MeshPacket.Manifest

        assertNotNull(parsed)
        assertEquals("Node-1", parsed?.senderId)
        assertEquals(3, parsed?.haveIds?.size)
        assertTrue(parsed?.haveIds?.contains("bulletin-1") == true)
    }

    @Test
    fun testPushPacketSerialization() {
        val wireMsg = WireMessage(
            id = "test-123",
            kind = "msg",
            from = "Node-A",
            to = "REMOTE",
            text = "Need emergency medical supplies at shelter",
            t = 1600000000L,
            hops = 2,
            type = "medical",
            urgency = 3,
            prio = 9,
            sig = null
        )

        val push = MeshPacket.Push(
            senderId = "Node-A",
            messages = listOf(wireMsg)
        )

        val bytes = push.toJsonBytes()
        val parsed = MeshPacket.parse(bytes) as? MeshPacket.Push

        assertNotNull(parsed)
        assertEquals(1, parsed?.messages?.size)
        val deserializedMsg = parsed?.messages?.first()
        assertEquals("test-123", deserializedMsg?.id)
        assertEquals("REMOTE", deserializedMsg?.to)
        assertEquals(3, deserializedMsg?.urgency)
        assertEquals(2, deserializedMsg?.hops)
    }

    @Test
    fun testPullPacketSerialization() {
        val pull = MeshPacket.Pull(
            senderId = "Node-B",
            requestedIds = listOf("msg-A", "msg-B")
        )

        val bytes = pull.toJsonBytes()
        val parsed = MeshPacket.parse(bytes) as? MeshPacket.Pull

        assertNotNull(parsed)
        assertEquals(2, parsed?.requestedIds?.size)
    }

    @Test
    fun testMalformedPayloadDoesNotCrash() {
        val corruptBytes = "{\"type\": \"push\", \"messages\": [INVALID_JSON".toByteArray(Charsets.UTF_8)
        val result = MeshPacket.parse(corruptBytes)
        assertNull("Corrupt byte payload must be safely rejected as null", result)
    }

    @Test
    fun testMessageLengthLimitedTo500Chars() {
        val longBody = "A".repeat(600)
        val wire = WireMessage(
            id = "id", kind = "msg", from = "A", to = "*", text = longBody, t = 0L, hops = 0,
            type = "info", urgency = 0, prio = 0
        )
        val entity = wire.toEntity()
        assertEquals(500, entity.body.length)
    }
}
