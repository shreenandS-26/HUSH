package org.relay.mesh.sdk

data class RelayMessage(
    val id: String,
    val senderDeviceId: String,
    val recipientDeviceId: String,
    val body: String,
    val timestamp: Long,
    val category: RelayCategory,
    val urgency: Int,
    val hopCount: Int,
    val isVerified: Boolean = false,
    val isLocalSender: Boolean = false,
    val signature: String? = null
)

data class RelayPeer(
    val deviceId: String,
    val endpointName: String,
    val isConnected: Boolean,
    val lastSeen: Long
)

data class RelayBulletin(
    val id: String,
    val issuerId: String,
    val title: String,
    val body: String,
    val severity: String,
    val issuedAt: Long,
    val expiresAt: Long,
    val isVerified: Boolean
)

data class RelayDiagnosticStats(
    val totalMessagesStored: Int = 0,
    val totalMessagesForwarded: Int = 0,
    val syncRoundsCompleted: Int = 0,
    val duplicateMessagesDropped: Int = 0,
    val maxHopsDropped: Int = 0,
    val rejectedBulletinsCount: Int = 0,
    val lastSyncTimestamp: Long = 0L
)

data class RelayAlert(
    val title: String,
    val sender: String,
    val text: String,
    val isSos: Boolean,
    val senderLocation: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

fun interface RelayAlertListener {
    fun onAlertReceived(alert: RelayAlert)
}

data class RelayConfig(
    val deviceId: String? = null,
    val deviceDisplayName: String? = null,
    val serviceId: String = "org.relay.mesh.DISCOVERY",
    val authorityPublicKeyPem: String? = null,
    val enableForegroundService: Boolean = true,
    val notificationTitle: String = "Relay Mesh Network Active",
    val autoEnableRadios: Boolean = true
)
