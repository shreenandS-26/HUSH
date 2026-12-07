package org.relay.mesh.sdk

import android.content.Context
import android.os.Build
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.relay.mesh.sdk.internal.crypto.Ed25519Manager
import org.relay.mesh.sdk.internal.database.RelayDatabase
import org.relay.mesh.sdk.internal.model.BulletinEntity
import org.relay.mesh.sdk.internal.model.DeliveryStatus
import org.relay.mesh.sdk.internal.model.DiagnosticStatsEntity
import org.relay.mesh.sdk.internal.model.MessageCategory
import org.relay.mesh.sdk.internal.model.MessageEntity
import org.relay.mesh.sdk.internal.model.PeerEntity
import org.relay.mesh.sdk.internal.network.NearbyConnectionsManager
import org.relay.mesh.sdk.internal.permissions.RadioStateManager
import org.relay.mesh.sdk.internal.routing.MeshPacket
import org.relay.mesh.sdk.internal.routing.StoreAndForwardEngine
import org.relay.mesh.sdk.internal.routing.WireMessage
import org.relay.mesh.sdk.internal.service.RelayMeshService
import org.relay.mesh.sdk.internal.triage.KeywordTriageEngine
import java.util.UUID

object Relay {
    private const val TAG = "RelaySDK"

    private val sdkScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var isInitialized = false

    private lateinit var appContext: Context
    private lateinit var database: RelayDatabase
    private lateinit var engine: StoreAndForwardEngine
    private lateinit var nearbyManager: NearbyConnectionsManager

    var config: RelayConfig = RelayConfig()
        private set

    lateinit var deviceId: String
        private set

    private val _deviceDisplayName = MutableStateFlow("")
    val deviceDisplayName: StateFlow<String> = _deviceDisplayName.asStateFlow()

    private var alertListener: RelayAlertListener? = null

    // Mesh status StateFlow
    private val _isMeshActive = MutableStateFlow(false)
    val isMeshActive: StateFlow<Boolean> = _isMeshActive.asStateFlow()

    val connectedEndpoints: StateFlow<Set<String>>
        get() = if (isInitialized) nearbyManager.connectedEndpoints else MutableStateFlow(emptySet())

    private val _connectedPeerCount = MutableStateFlow(0)
    val connectedPeerCount: StateFlow<Int> = _connectedPeerCount.asStateFlow()

    private val _peers = MutableStateFlow<List<RelayPeer>>(emptyList())
    val peers: StateFlow<List<RelayPeer>> = _peers.asStateFlow()

    private val _messages = MutableStateFlow<List<RelayMessage>>(emptyList())
    val messages: StateFlow<List<RelayMessage>> = _messages.asStateFlow()

    private val _verifiedBulletins = MutableStateFlow<List<RelayBulletin>>(emptyList())
    val verifiedBulletins: StateFlow<List<RelayBulletin>> = _verifiedBulletins.asStateFlow()

    private val _diagnosticStats = MutableStateFlow<RelayDiagnosticStats?>(null)
    val diagnosticStats: StateFlow<RelayDiagnosticStats?> = _diagnosticStats.asStateFlow()

    fun initialize(context: Context, configuration: RelayConfig = RelayConfig()) {
        if (isInitialized) return
        appContext = context.applicationContext
        config = configuration

        val prefs = appContext.getSharedPreferences("relay_sdk_prefs", Context.MODE_PRIVATE)

        // 1. Device ID
        deviceId = config.deviceId ?: (prefs.getString("device_id", null) ?: run {
            val newId = UUID.randomUUID().toString().take(8)
            prefs.edit().putString("device_id", newId).apply()
            newId
        })

        // 2. Display Name
        val initialName = config.deviceDisplayName ?: (prefs.getString("display_name", null) ?: run {
            val modelName = Build.MODEL.take(12)
            val name = "Relay-$modelName"
            prefs.edit().putString("display_name", name).apply()
            name
        })
        _deviceDisplayName.value = initialName

        // 3. Room Database
        database = RelayDatabase.getInstance(appContext)

        // 4. Ed25519 Authority Key
        if (!config.authorityPublicKeyPem.isNullOrBlank()) {
            Ed25519Manager.initAuthorityKeyWithBytes(config.authorityPublicKeyPem!!.toByteArray(Charsets.UTF_8))
        } else {
            Ed25519Manager.initAuthorityKey(appContext)
        }

        // 5. Store and Forward Engine
        engine = StoreAndForwardEngine(
            localDeviceId = deviceId,
            messageDao = database.messageDao(),
            bulletinDao = database.bulletinDao(),
            diagnosticDao = database.diagnosticDao(),
            scope = sdkScope
        )

        // 6. Nearby Connections Manager
        nearbyManager = NearbyConnectionsManager(
            context = appContext,
            localDeviceId = deviceId,
            initialDeviceName = initialName,
            scope = sdkScope,
            serviceId = config.serviceId
        )

        engine.packetSender = nearbyManager
        nearbyManager.storeAndForwardEngine = engine

        // 7. Wire Callbacks
        fun extractDeviceId(name: String, fallback: String): String {
            val regex = Regex("""\(([a-zA-Z0-9_-]+)\)""")
            val match = regex.find(name)
            return match?.groupValues?.get(1) ?: fallback
        }

        nearbyManager.onPeerDiscovered = { rawDevId, epId, name ->
            val devId = extractDeviceId(name, rawDevId)
            sdkScope.launch {
                try {
                    val existing = database.peerDao().getPeerById(devId)
                    val isConn = (existing?.isConnected == true) || nearbyManager.connectedEndpoints.value.contains(epId)
                    database.peerDao().upsert(
                        PeerEntity(
                            deviceId = devId,
                            endpointId = epId,
                            endpointName = name,
                            isConnected = isConn,
                            lastSeen = System.currentTimeMillis()
                        )
                    )
                } catch (t: Throwable) {
                    Log.w(TAG, "Error upserting discovered peer: ${t.message}")
                }
            }
        }

        nearbyManager.onPeerConnected = { epId, name ->
            val devId = extractDeviceId(name, epId)
            sdkScope.launch {
                try {
                    database.peerDao().upsert(
                        PeerEntity(
                            deviceId = devId,
                            endpointId = epId,
                            endpointName = name,
                            isConnected = true,
                            lastSeen = System.currentTimeMillis()
                        )
                    )
                } catch (t: Throwable) {
                    Log.w(TAG, "Error upserting connected peer: ${t.message}")
                }
            }
        }

        nearbyManager.onPeerDisconnected = { epId ->
            sdkScope.launch {
                try {
                    database.peerDao().markEndpointDisconnected(epId)
                } catch (t: Throwable) {
                    Log.w(TAG, "Error marking disconnected peer: ${t.message}")
                }
            }
        }

        // SOS & Alert callbacks
        nearbyManager.onSosReceived = { sender, details ->
            val regex = Regex("""📍[^\n\r]+""")
            val loc = regex.find(details)?.value
            alertListener?.onAlertReceived(
                RelayAlert(
                    title = "🚨 EMERGENCY SOS DISASTER ALERT",
                    sender = sender,
                    text = details,
                    isSos = true,
                    senderLocation = loc
                )
            )
        }

        nearbyManager.onMessageReceived = { msg ->
            if (msg.from != deviceId) {
                val isSos = msg.type.equals("rescue", ignoreCase = true) || msg.urgency >= 3
                val regex = Regex("""📍[^\n\r]+""")
                val loc = regex.find(msg.text)?.value
                alertListener?.onAlertReceived(
                    RelayAlert(
                        title = if (isSos) "🚨 EMERGENCY ALERT" else "📩 NEW MESSAGE RECEIVED",
                        sender = msg.from,
                        text = msg.text,
                        isSos = isSos,
                        senderLocation = loc
                    )
                )
            }
        }

        // 8. Bind Flow mappings
        sdkScope.launch {
            combine(
                RelayMeshService.isRunning,
                nearbyManager.isAdvertising,
                nearbyManager.isDiscovering
            ) { running, adv, disc ->
                running || adv || disc
            }.collect { active ->
                _isMeshActive.value = active
            }
        }

        sdkScope.launch {
            combine(
                database.peerDao().getConnectedCount(),
                nearbyManager.connectedEndpoints
            ) { dbCount, endpoints ->
                maxOf(dbCount, endpoints.size)
            }.collect { count ->
                _connectedPeerCount.value = count
            }
        }

        sdkScope.launch {
            combine(
                database.peerDao().getAllPeers(),
                nearbyManager.connectedEndpoints
            ) { peerList, liveEndpoints ->
                peerList.map { peer ->
                    val isLive = peer.isConnected || liveEndpoints.contains(peer.endpointId)
                    RelayPeer(
                        deviceId = peer.deviceId,
                        endpointName = peer.endpointName.ifEmpty { peer.deviceId },
                        isConnected = isLive,
                        lastSeen = peer.lastSeen
                    )
                }
            }.collect { list ->
                _peers.value = list
            }
        }

        sdkScope.launch {
            database.messageDao().getAllMessages().map { list ->
                list.map { it.toPublicModel() }
            }.collect { list ->
                _messages.value = list
            }
        }

        sdkScope.launch {
            database.bulletinDao().getVerifiedBulletins().map { list ->
                list.map { it.toPublicModel() }
            }.collect { list ->
                _verifiedBulletins.value = list
            }
        }

        sdkScope.launch {
            database.diagnosticDao().getStats().map { stats ->
                stats?.toPublicModel()
            }.collect { statModel ->
                _diagnosticStats.value = statModel
            }
        }

        isInitialized = true
        Log.i(TAG, "Relay SDK successfully initialized (Node ID: $deviceId)")
    }

    fun start(context: Context) {
        if (!isInitialized) initialize(context)
        if (config.autoEnableRadios) {
            RadioStateManager.autoEnableRadios(context)
        }
        nearbyManager.startMesh()
        if (config.enableForegroundService) {
            RelayMeshService.start(context)
        }
    }

    fun stop(context: Context) {
        if (!isInitialized) return
        nearbyManager.stopMesh()
        if (config.enableForegroundService) {
            RelayMeshService.stop(context)
        }
    }

    internal fun startMeshFromService() {
        if (isInitialized) {
            nearbyManager.startMesh()
        }
    }

    internal fun stopMeshFromService() {
        if (isInitialized) {
            nearbyManager.stopMesh()
        }
    }

    fun setAlertListener(listener: RelayAlertListener?) {
        this.alertListener = listener
    }

    fun updateDeviceDisplayName(newName: String) {
        if (newName.isNotBlank() && isInitialized) {
            _deviceDisplayName.value = newName
            appContext.getSharedPreferences("relay_sdk_prefs", Context.MODE_PRIVATE)
                .edit()
                .putString("display_name", newName)
                .apply()
            nearbyManager.updateLocalDeviceName(newName)
        }
    }

    suspend fun sendMessage(
        recipientId: String,
        text: String,
        category: RelayCategory? = null,
        urgency: Int? = null
    ): Result<RelayMessage> {
        if (!isInitialized) return Result.failure(IllegalStateException("Relay SDK is not initialized"))

        return try {
            val (resolvedCategory, resolvedUrgency) = if (category != null && urgency != null) {
                category to urgency
            } else {
                val triageResult = KeywordTriageEngine.triage(text)
                val cat = category ?: when (triageResult.category) {
                    MessageCategory.MEDICAL -> RelayCategory.MEDICAL
                    MessageCategory.RESCUE -> RelayCategory.RESCUE
                    MessageCategory.FOOD_WATER -> RelayCategory.FOOD_WATER
                    MessageCategory.SHELTER -> RelayCategory.SHELTER
                    MessageCategory.INFO -> RelayCategory.INFO
                }
                val urg = urgency ?: triageResult.urgency
                cat to urg
            }

            val internalCat = when (resolvedCategory) {
                RelayCategory.MEDICAL -> MessageCategory.MEDICAL
                RelayCategory.RESCUE -> MessageCategory.RESCUE
                RelayCategory.FOOD_WATER -> MessageCategory.FOOD_WATER
                RelayCategory.SHELTER -> MessageCategory.SHELTER
                RelayCategory.INFO -> MessageCategory.INFO
            }

            val isGateway = (recipientId == "REMOTE")
            val entity = MessageEntity(
                id = UUID.randomUUID().toString().take(8),
                conversationId = if (isGateway) "gateway" else (if (recipientId == "*") "public" else recipientId),
                senderDeviceId = deviceId,
                recipientDeviceId = recipientId,
                body = text.take(500),
                timestamp = System.currentTimeMillis(),
                category = internalCat,
                urgency = resolvedUrgency.coerceIn(0, 3),
                hopCount = 0,
                isGatewayDestination = isGateway,
                isBulletin = false,
                signature = null,
                isVerified = false,
                deliveryStatus = DeliveryStatus.STORED,
                syncPriority = resolvedUrgency * 3,
                isLocalSender = true
            )

            database.messageDao().insert(entity)

            val wire = WireMessage.fromEntity(entity)
            nearbyManager.broadcastPacket(MeshPacket.Push(deviceId, listOf(wire)))

            Result.success(entity.toPublicModel())
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send message: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun sendEmergencySos(
        details: String,
        locationCoordinates: String? = null
    ): Result<RelayMessage> {
        val fullBody = if (!locationCoordinates.isNullOrBlank() && !details.contains("📍")) {
            "$details\n📍 Location: $locationCoordinates\n👤 Sender: ${_deviceDisplayName.value}"
        } else {
            "$details\n👤 Sender: ${_deviceDisplayName.value}"
        }
        return sendMessage(
            recipientId = "*",
            text = fullBody,
            category = RelayCategory.RESCUE,
            urgency = 3
        )
    }

    suspend fun sendSafeCheckIn(notes: String = ""): Result<RelayMessage> {
        val body = if (notes.isBlank()) {
            "I AM SAFE. Status check-in from ${_deviceDisplayName.value}."
        } else {
            "I AM SAFE (${_deviceDisplayName.value}): $notes"
        }
        return sendMessage(
            recipientId = "*",
            text = body,
            category = RelayCategory.INFO,
            urgency = 1
        )
    }

    suspend fun issueOfficialBulletin(title: String, body: String): Result<RelayBulletin> {
        if (!isInitialized) return Result.failure(IllegalStateException("Relay SDK not initialized"))
        return try {
            val bulletinId = UUID.randomUUID().toString().take(8)
            val now = System.currentTimeMillis()
            val sig = Ed25519Manager.signBulletin(bulletinId, body)

            val bulletin = BulletinEntity(
                id = bulletinId,
                issuerId = _deviceDisplayName.value,
                title = title,
                body = body,
                severity = "CRITICAL",
                issuedAt = now,
                expiresAt = now + (24 * 3600 * 1000L),
                signature = sig,
                isVerified = true,
                isOfficial = true
            )
            database.bulletinDao().insert(bulletin)

            val wire = WireMessage(
                id = bulletinId,
                kind = "bulletin",
                from = _deviceDisplayName.value,
                to = "*",
                text = body,
                t = now,
                hops = 0,
                type = "rescue",
                urgency = 3,
                prio = 8,
                sig = sig
            )
            nearbyManager.broadcastPacket(MeshPacket.Push(deviceId, listOf(wire)))

            Result.success(bulletin.toPublicModel())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun MessageEntity.toPublicModel(): RelayMessage {
        val pubCat = when (category) {
            MessageCategory.MEDICAL -> RelayCategory.MEDICAL
            MessageCategory.RESCUE -> RelayCategory.RESCUE
            MessageCategory.FOOD_WATER -> RelayCategory.FOOD_WATER
            MessageCategory.SHELTER -> RelayCategory.SHELTER
            MessageCategory.INFO -> RelayCategory.INFO
        }
        return RelayMessage(
            id = id,
            senderDeviceId = senderDeviceId,
            recipientDeviceId = recipientDeviceId,
            body = body,
            timestamp = timestamp,
            category = pubCat,
            urgency = urgency,
            hopCount = hopCount,
            isVerified = isVerified,
            isLocalSender = isLocalSender,
            signature = signature
        )
    }

    private fun BulletinEntity.toPublicModel(): RelayBulletin {
        return RelayBulletin(
            id = id,
            issuerId = issuerId,
            title = title,
            body = body,
            severity = severity,
            issuedAt = issuedAt,
            expiresAt = expiresAt,
            isVerified = isVerified
        )
    }

    private fun DiagnosticStatsEntity.toPublicModel(): RelayDiagnosticStats {
        return RelayDiagnosticStats(
            totalMessagesStored = totalMessagesStored,
            totalMessagesForwarded = totalMessagesForwarded,
            syncRoundsCompleted = syncRoundsCompleted,
            duplicateMessagesDropped = duplicateMessagesDropped,
            maxHopsDropped = maxHopsDropped,
            rejectedBulletinsCount = rejectedBulletinsCount,
            lastSyncTimestamp = lastSyncTimestamp
        )
    }
}
