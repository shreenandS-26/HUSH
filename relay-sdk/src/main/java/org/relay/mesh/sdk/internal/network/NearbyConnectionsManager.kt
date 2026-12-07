package org.relay.mesh.sdk.internal.network

import android.content.Context
import android.util.Log
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.AdvertisingOptions
import com.google.android.gms.nearby.connection.ConnectionInfo
import com.google.android.gms.nearby.connection.ConnectionLifecycleCallback
import com.google.android.gms.nearby.connection.ConnectionResolution
import com.google.android.gms.nearby.connection.ConnectionsClient
import com.google.android.gms.nearby.connection.ConnectionsStatusCodes
import com.google.android.gms.nearby.connection.DiscoveredEndpointInfo
import com.google.android.gms.nearby.connection.DiscoveryOptions
import com.google.android.gms.nearby.connection.EndpointDiscoveryCallback
import com.google.android.gms.nearby.connection.Payload
import com.google.android.gms.nearby.connection.PayloadCallback
import com.google.android.gms.nearby.connection.PayloadTransferUpdate
import com.google.android.gms.nearby.connection.Strategy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.isActive
import org.relay.mesh.sdk.internal.model.PeerEntity
import org.relay.mesh.sdk.internal.routing.MeshPacket
import org.relay.mesh.sdk.internal.routing.StoreAndForwardEngine
import org.relay.mesh.sdk.internal.routing.WireMessage
import org.relay.mesh.sdk.internal.model.MessageCategory

class NearbyConnectionsManager(
    private val context: Context,
    private val localDeviceId: String,
    initialDeviceName: String,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.IO),
    private val serviceId: String = SERVICE_ID
) : StoreAndForwardEngine.PacketSender {

    var localDeviceName: String = initialDeviceName
        private set

    companion object {
        const val TAG = "NearbyMesh"
        const val SERVICE_ID = "org.relay.mesh.DISCOVERY"
        val STRATEGY: Strategy = Strategy.P2P_CLUSTER
    }

    private val connectionsClient: ConnectionsClient by lazy {
        Nearby.getConnectionsClient(context.applicationContext)
    }

    var storeAndForwardEngine: StoreAndForwardEngine? = null
    var onPeerDiscovered: ((deviceId: String, endpointId: String, name: String) -> Unit)? = null
    var onPeerConnected: ((endpointId: String, name: String) -> Unit)? = null
    var onPeerDisconnected: ((endpointId: String) -> Unit)? = null
    var onSosReceived: ((sender: String, details: String) -> Unit)? = null
    var onMessageReceived: ((msg: org.relay.mesh.sdk.internal.routing.WireMessage) -> Unit)? = null

    fun updateLocalDeviceName(newName: String) {
        localDeviceName = newName
        if (_isAdvertising.value) {
            stopAdvertising()
            startAdvertising()
        }
    }

    private val _isAdvertising = MutableStateFlow(false)
    val isAdvertising: StateFlow<Boolean> = _isAdvertising.asStateFlow()

    private val _isDiscovering = MutableStateFlow(false)
    val isDiscovering: StateFlow<Boolean> = _isDiscovering.asStateFlow()

    private val _connectedEndpoints = MutableStateFlow<Set<String>>(emptySet())
    val connectedEndpoints: StateFlow<Set<String>> = _connectedEndpoints.asStateFlow()

    private val endpointNames = java.util.concurrent.ConcurrentHashMap<String, String>() // endpointId -> name
    private val discoveredEndpoints = java.util.concurrent.ConcurrentHashMap<String, String>() // endpointId -> name
    private val pendingConnections = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    private val _discoveredEndpointsFlow = MutableStateFlow<Map<String, String>>(emptyMap())
    val liveDiscoveredEndpoints: StateFlow<Map<String, String>> = _discoveredEndpointsFlow.asStateFlow()

    private var meshMaintenanceJob: kotlinx.coroutines.Job? = null

    // Connection lifecycle callback
    private val connectionLifecycleCallback = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, connectionInfo: ConnectionInfo) {
            Log.e(TAG, "[MESH] Connection initiated by ${connectionInfo.endpointName} ($endpointId)")
            endpointNames[endpointId] = connectionInfo.endpointName
            pendingConnections.add(endpointId)
            onPeerDiscovered?.invoke(connectionInfo.endpointName, endpointId, connectionInfo.endpointName)
            // Accept automatically for epidemic store-and-forward mesh
            connectionsClient.acceptConnection(endpointId, payloadCallback)
                .addOnSuccessListener { Log.e(TAG, "[MESH] Accepted connection handshake with $endpointId") }
                .addOnFailureListener { e ->
                    pendingConnections.remove(endpointId)
                    Log.e(TAG, "[MESH] Failed to accept connection with $endpointId: ${e.message}")
                }
        }

        override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
            pendingConnections.remove(endpointId)
            val name = endpointNames[endpointId] ?: "Peer ($endpointId)"
            when (result.status.statusCode) {
                ConnectionsStatusCodes.STATUS_OK,
                ConnectionsStatusCodes.STATUS_ALREADY_CONNECTED_TO_ENDPOINT -> {
                    Log.e(TAG, "[MESH] CONNECTED SUCCESSFULLY to $name ($endpointId)")
                    _connectedEndpoints.value = _connectedEndpoints.value + endpointId
                    storeAndForwardEngine?.onPeerConnected(endpointId)
                    onPeerConnected?.invoke(endpointId, name)
                }
                else -> {
                    val statusText = when (result.status.statusCode) {
                        ConnectionsStatusCodes.STATUS_RADIO_ERROR -> "STATUS_RADIO_ERROR (8007)"
                        ConnectionsStatusCodes.STATUS_ENDPOINT_UNKNOWN -> "STATUS_ENDPOINT_UNKNOWN (8011)"
                        ConnectionsStatusCodes.STATUS_ENDPOINT_IO_ERROR -> "STATUS_ENDPOINT_IO_ERROR (8012)"
                        ConnectionsStatusCodes.STATUS_CONNECTION_REJECTED -> "STATUS_CONNECTION_REJECTED (8004)"
                        ConnectionsStatusCodes.STATUS_OUT_OF_ORDER_API_CALL -> "STATUS_OUT_OF_ORDER (8009)"
                        else -> "STATUS_${result.status.statusCode}"
                    }
                    Log.e(TAG, "[MESH] Connection to $name ($endpointId) FAILED: $statusText")
                    // Endpoint ID is now invalid in Nearby stack; remove so it can be rediscovered fresh
                    discoveredEndpoints.remove(endpointId)
                    _discoveredEndpointsFlow.value = discoveredEndpoints.toMap()

                    if (result.status.statusCode == ConnectionsStatusCodes.STATUS_RADIO_ERROR) {
                        Log.e(TAG, "[MESH] STATUS_RADIO_ERROR in onConnectionResult. Resetting radios in 1.5s.")
                        scope.launch {
                            try {
                                connectionsClient.stopDiscovery()
                                connectionsClient.stopAdvertising()
                            } catch (_: Exception) {}
                            kotlinx.coroutines.delay(1500L)
                            startAdvertising()
                            startDiscovery()
                        }
                    }
                }
            }
        }

        override fun onDisconnected(endpointId: String) {
            Log.e(TAG, "[MESH] Disconnected from $endpointId")
            pendingConnections.remove(endpointId)
            _connectedEndpoints.value = _connectedEndpoints.value - endpointId
            discoveredEndpoints.remove(endpointId)
            _discoveredEndpointsFlow.value = discoveredEndpoints.toMap()
            storeAndForwardEngine?.onPeerDisconnected(endpointId)
            onPeerDisconnected?.invoke(endpointId)
        }
    }

    // Endpoint discovery callback
    private val endpointDiscoveryCallback = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
            Log.e(TAG, "[MESH] Discovered endpoint: ${info.endpointName} ($endpointId)")
            endpointNames[endpointId] = info.endpointName
            discoveredEndpoints[endpointId] = info.endpointName
            _discoveredEndpointsFlow.value = discoveredEndpoints.toMap()
            onPeerDiscovered?.invoke(info.endpointName, endpointId, info.endpointName)

            // Tie-breaker to prevent simultaneous connection collisions between peers
            val localFull = "$localDeviceName ($localDeviceId)"
            val remoteName = info.endpointName
            if (localFull > remoteName) {
                Log.e(TAG, "[MESH] Local node $localFull (higher ID) initiating connection to $remoteName ($endpointId)")
                requestConnection(endpointId, remoteName)
            } else {
                Log.e(TAG, "[MESH] Local node $localFull (lower ID) waiting for $remoteName ($endpointId)")
                // Fallback: If higher ID device has not initiated within 4.5 seconds, lower ID initiates
                scope.launch {
                    kotlinx.coroutines.delay(4500L)
                    if (!_connectedEndpoints.value.contains(endpointId) &&
                        !pendingConnections.contains(endpointId) &&
                        discoveredEndpoints.containsKey(endpointId)) {
                        Log.e(TAG, "[MESH] Fallback: Higher node did not initiate in 4.5s. Lower node $localFull initiating to $remoteName ($endpointId)")
                        requestConnection(endpointId, remoteName)
                    }
                }
            }
        }

        override fun onEndpointLost(endpointId: String) {
            Log.e(TAG, "[MESH] Lost endpoint: $endpointId")
            discoveredEndpoints.remove(endpointId)
            pendingConnections.remove(endpointId)
            _discoveredEndpointsFlow.value = discoveredEndpoints.toMap()
        }
    }

    // Payload callback
    private val payloadCallback = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            if (payload.type == Payload.Type.BYTES) {
                val bytes = payload.asBytes() ?: return
                scope.launch {
                    val packet = MeshPacket.parse(bytes)
                    if (packet != null) {
                        if (packet is MeshPacket.Push) {
                            val engine = storeAndForwardEngine
                            val acceptedMessages = if (engine != null) {
                                packet.messages.mapNotNull { msg ->
                                    if (engine.processIncomingMessage(msg)) {
                                        msg.copy(hops = msg.hops + 1)
                                    } else {
                                        null
                                    }
                                }
                            } else {
                                packet.messages
                            }

                            val sosToFlood = mutableListOf<WireMessage>()
                            acceptedMessages.forEach { msg ->
                                val isRescueSos = (msg.kind == "msg" && msg.type.equals("rescue", ignoreCase = true) && msg.urgency == 3) ||
                                        msg.text.contains("EMERGENCY SOS", ignoreCase = true) ||
                                        msg.text.contains("DISASTER", ignoreCase = true)
                                if (isRescueSos) {
                                    if (msg.from != localDeviceId) {
                                        onSosReceived?.invoke(msg.from, msg.text)
                                    }
                                    if (msg.hops < StoreAndForwardEngine.MAX_HOPS) {
                                        sosToFlood.add(msg)
                                    }
                                } else if (msg.from != localDeviceId) {
                                    onMessageReceived?.invoke(msg)
                                }
                            }

                            // Immediately forward/flood verified, non-duplicate SOS messages with incremented hop count
                            if (sosToFlood.isNotEmpty()) {
                                val otherEndpoints = _connectedEndpoints.value.filter { it != endpointId }
                                if (otherEndpoints.isNotEmpty()) {
                                    try {
                                        val forwardBytes = MeshPacket.Push(localDeviceId, sosToFlood).toJsonBytes()
                                        val forwardPayload = Payload.fromBytes(forwardBytes)
                                        connectionsClient.sendPayload(otherEndpoints, forwardPayload)
                                        Log.d(TAG, "Flooded ${sosToFlood.size} SOS message(s) to ${otherEndpoints.size} other mesh peers")
                                    } catch (e: Exception) {
                                        Log.w(TAG, "Re-broadcast to other peers failed: ${e.message}")
                                    }
                                }
                            }
                        } else {
                            storeAndForwardEngine?.handleIncomingPacket(endpointId, packet)
                        }
                    } else {
                        Log.w(TAG, "Received unparseable payload from $endpointId")
                    }
                }
            }
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {
            if (update.status == PayloadTransferUpdate.Status.SUCCESS) {
                Log.i(TAG, "Payload transfer succeeded with $endpointId")
            }
        }
    }

    fun startMesh() {
        Log.i(TAG, "Starting mesh: launching advertising, discovery and maintenance loop")
        startAdvertising()
        startDiscovery()
        startMaintenanceLoop()
    }

    private fun startMaintenanceLoop() {
        meshMaintenanceJob?.cancel()
        meshMaintenanceJob = scope.launch {
            var cycle = 0
            while (isActive) {
                kotlinx.coroutines.delay(6000L)
                cycle++

                // Reconnect loop for discovered but unconnected endpoints
                val current = _connectedEndpoints.value
                val localFull = "$localDeviceName ($localDeviceId)"
                for ((epId, name) in discoveredEndpoints.toMap()) {
                    if (!current.contains(epId) && !pendingConnections.contains(epId)) {
                        Log.i(TAG, "Maintenance loop reconnecting to $name ($epId)")
                        requestConnection(epId, name)
                    }
                }
            }
        }
    }

    fun stopMesh() {
        meshMaintenanceJob?.cancel()
        meshMaintenanceJob = null
        stopAdvertising()
        stopDiscovery()
        try {
            connectionsClient.stopAllEndpoints()
        } catch (_: Exception) {}
        _connectedEndpoints.value = emptySet()
        pendingConnections.clear()
        endpointNames.clear()
        discoveredEndpoints.clear()
        _discoveredEndpointsFlow.value = emptyMap()
    }

    fun startAdvertising() {
        val options = AdvertisingOptions.Builder()
            .setStrategy(STRATEGY)
            .build()

        connectionsClient.startAdvertising(
            "$localDeviceName ($localDeviceId)",
            serviceId,
            connectionLifecycleCallback,
            options
        )
            .addOnSuccessListener {
                _isAdvertising.value = true
                Log.e(TAG, "[MESH] Started advertising as $localDeviceName")
            }
            .addOnFailureListener { e ->
                if (e is com.google.android.gms.common.api.ApiException &&
                    e.statusCode == ConnectionsStatusCodes.STATUS_ALREADY_ADVERTISING) {
                    _isAdvertising.value = true
                    Log.e(TAG, "[MESH] Already advertising as $localDeviceName")
                } else {
                    _isAdvertising.value = false
                    Log.e(TAG, "[MESH] Failed to start advertising: ${e.message}")
                }
            }
    }

    fun stopAdvertising() {
        try {
            connectionsClient.stopAdvertising()
        } catch (_: Exception) {}
        _isAdvertising.value = false
    }

    fun startDiscovery() {
        val options = DiscoveryOptions.Builder()
            .setStrategy(STRATEGY)
            .build()

        connectionsClient.startDiscovery(
            serviceId,
            endpointDiscoveryCallback,
            options
        )
            .addOnSuccessListener {
                _isDiscovering.value = true
                Log.e(TAG, "[MESH] Started discovering nearby peers")
            }
            .addOnFailureListener { e ->
                if (e is com.google.android.gms.common.api.ApiException &&
                    e.statusCode == ConnectionsStatusCodes.STATUS_ALREADY_DISCOVERING) {
                    _isDiscovering.value = true
                    Log.e(TAG, "[MESH] Already discovering nearby peers")
                } else {
                    _isDiscovering.value = false
                    Log.e(TAG, "[MESH] Failed to start discovery: ${e.message}")
                }
            }
    }

    fun stopDiscovery() {
        try {
            connectionsClient.stopDiscovery()
        } catch (_: Exception) {}
        _isDiscovering.value = false
    }

    fun requestConnection(endpointId: String, endpointName: String) {
        if (_connectedEndpoints.value.contains(endpointId)) {
            Log.e(TAG, "[MESH] requestConnection ignored: already connected to $endpointId")
            return
        }
        if (pendingConnections.contains(endpointId)) {
            Log.e(TAG, "[MESH] requestConnection ignored: connection already pending for $endpointId")
            return
        }
        pendingConnections.add(endpointId)

        // Safety timeout: auto-clear pending status after 12s if handshake hangs
        scope.launch {
            kotlinx.coroutines.delay(12000L)
            if (pendingConnections.contains(endpointId) && !_connectedEndpoints.value.contains(endpointId)) {
                Log.e(TAG, "[MESH] Connection handshake timeout for $endpointId (12s). Clearing pending lock.")
                pendingConnections.remove(endpointId)
            }
        }

        connectionsClient.requestConnection(
            "$localDeviceName ($localDeviceId)",
            endpointId,
            connectionLifecycleCallback
        )
            .addOnSuccessListener { Log.e(TAG, "[MESH] Requested connection to $endpointName ($endpointId)") }
            .addOnFailureListener { e ->
                pendingConnections.remove(endpointId)
                if (e is com.google.android.gms.common.api.ApiException &&
                    (e.statusCode == ConnectionsStatusCodes.STATUS_ALREADY_CONNECTED_TO_ENDPOINT)) {
                    Log.e(TAG, "[MESH] Already connected to $endpointId")
                } else {
                    Log.e(TAG, "[MESH] Connection request to $endpointId failed: ${e.message}")
                    discoveredEndpoints.remove(endpointId)
                    _discoveredEndpointsFlow.value = discoveredEndpoints.toMap()

                    // Auto-reset radio stack on STATUS_RADIO_ERROR (8007)
                    if (e is com.google.android.gms.common.api.ApiException &&
                        e.statusCode == ConnectionsStatusCodes.STATUS_RADIO_ERROR) {
                        Log.e(TAG, "[MESH] STATUS_RADIO_ERROR detected. Resetting radio advertising and discovery in 1.5s.")
                        scope.launch {
                            try {
                                connectionsClient.stopDiscovery()
                                connectionsClient.stopAdvertising()
                            } catch (_: Exception) {}
                            kotlinx.coroutines.delay(1500L)
                            startAdvertising()
                            startDiscovery()
                        }
                    }
                }
            }
    }

    fun disconnectPeer(endpointId: String) {
        connectionsClient.disconnectFromEndpoint(endpointId)
        _connectedEndpoints.value = _connectedEndpoints.value - endpointId
    }

    override suspend fun sendPacketToPeer(endpointId: String, packet: MeshPacket) {
        try {
            val bytes = packet.toJsonBytes()
            val payload = Payload.fromBytes(bytes)
            connectionsClient.sendPayload(endpointId, payload)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to send packet to $endpointId: ${e.message}")
        }
    }

    suspend fun broadcastPacket(packet: MeshPacket) {
        val endpoints = _connectedEndpoints.value.toList()
        if (endpoints.isEmpty()) return
        try {
            val bytes = packet.toJsonBytes()
            val payload = Payload.fromBytes(bytes)
            connectionsClient.sendPayload(endpoints, payload)
        } catch (e: Exception) {
            Log.w(TAG, "Broadcast failed: ${e.message}")
        }
    }
}

