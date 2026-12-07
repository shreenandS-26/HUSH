package org.relay.mesh

import android.app.Application
import android.content.Context
import android.os.Build
import org.relay.mesh.core.crypto.Ed25519Manager
import org.relay.mesh.core.database.RelayDatabase
import org.relay.mesh.core.model.PeerEntity
import org.relay.mesh.core.network.NearbyConnectionsManager
import org.relay.mesh.core.routing.StoreAndForwardEngine
import org.relay.mesh.data.repository.BulletinRepository
import org.relay.mesh.data.repository.GatewayRepository
import org.relay.mesh.data.repository.MessageRepository
import org.relay.mesh.data.repository.PeerRepository
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class RelayApplication : Application() {

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: RelayDatabase
        private set

    lateinit var deviceId: String
        private set

    lateinit var deviceDisplayName: String
        private set

    lateinit var nearbyManager: NearbyConnectionsManager
        private set

    lateinit var engine: StoreAndForwardEngine
        private set

    lateinit var messageRepository: MessageRepository
        private set

    lateinit var bulletinRepository: BulletinRepository
        private set

    lateinit var peerRepository: PeerRepository
        private set

    lateinit var gatewayRepository: GatewayRepository
        private set

    override fun onCreate() {
        super.onCreate()

        // 1. SharedPreferences for device identity
        val prefs = getSharedPreferences("relay_prefs", Context.MODE_PRIVATE)
        deviceId = prefs.getString("device_id", null) ?: run {
            val newId = UUID.randomUUID().toString().take(8)
            prefs.edit().putString("device_id", newId).apply()
            newId
        }

        val modelName = Build.MODEL.take(12)
        deviceDisplayName = prefs.getString("display_name", null) ?: run {
            val name = "Relay-$modelName"
            prefs.edit().putString("display_name", name).apply()
            name
        }

        // 2. Initialize Room Database
        database = RelayDatabase.getInstance(this)

        // 3. Initialize Cryptographic Trust
        Ed25519Manager.initAuthorityKey(this)

        // 4. Initialize Store-and-Forward Engine & Nearby Connections Manager
        engine = StoreAndForwardEngine(
            localDeviceId = deviceId,
            messageDao = database.messageDao(),
            bulletinDao = database.bulletinDao(),
            diagnosticDao = database.diagnosticDao()
        )

        nearbyManager = NearbyConnectionsManager(
            context = this,
            localDeviceId = deviceId,
            initialDeviceName = deviceDisplayName
        )

        engine.packetSender = nearbyManager
        nearbyManager.storeAndForwardEngine = engine

        // Helper to extract node ID from formatted endpoint name e.g. "Relay-Pixel 7 (A8F2)"
        fun extractDeviceId(name: String, fallback: String): String {
            val regex = Regex("""\(([a-zA-Z0-9_-]+)\)""")
            val match = regex.find(name)
            return match?.groupValues?.get(1) ?: fallback
        }

        // Clear previous stale active connections on startup
        applicationScope.launch {
            try {
                database.peerDao().clearAllConnections()
            } catch (t: Throwable) {
                android.util.Log.e("RelayApp", "Error clearing connections: ${t.message}")
            }
        }

        // Hook peer discovery to Room PeerDao
        nearbyManager.onPeerDiscovered = { rawDevId, epId, name ->
            val devId = extractDeviceId(name, rawDevId)
            applicationScope.launch {
                try {
                    val existing = database.peerDao().getPeerById(devId)
                    val isAlreadyConnected = (existing?.isConnected == true) || nearbyManager.connectedEndpoints.value.contains(epId)
                    database.peerDao().upsert(
                        PeerEntity(
                            deviceId = devId,
                            endpointId = epId,
                            endpointName = name,
                            isConnected = isAlreadyConnected,
                            lastSeen = System.currentTimeMillis()
                        )
                    )
                } catch (t: Throwable) {
                    android.util.Log.e("RelayApp", "Error upserting discovered peer: ${t.message}")
                }
            }
        }

        nearbyManager.onPeerConnected = { epId, name ->
            val devId = extractDeviceId(name, epId)
            applicationScope.launch {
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
                    android.util.Log.e("RelayApp", "Error upserting connected peer: ${t.message}")
                }
            }
        }

        nearbyManager.onPeerDisconnected = { epId ->
            applicationScope.launch {
                try {
                    database.peerDao().markEndpointDisconnected(epId)
                } catch (t: Throwable) {
                    android.util.Log.e("RelayApp", "Error marking disconnected: ${t.message}")
                }
            }
        }

        // 5. Initialize Repositories
        messageRepository = MessageRepository(
            localDeviceId = deviceId,
            messageDao = database.messageDao(),
            diagnosticDao = database.diagnosticDao(),
            nearbyManager = nearbyManager
        )

        bulletinRepository = BulletinRepository(
            localDeviceId = deviceId,
            bulletinDao = database.bulletinDao(),
            messageDao = database.messageDao(),
            diagnosticDao = database.diagnosticDao(),
            nearbyManager = nearbyManager,
            engine = engine
        )

        peerRepository = PeerRepository(
            peerDao = database.peerDao(),
            nearbyManager = nearbyManager
        )

        gatewayRepository = GatewayRepository(
            localDeviceId = deviceId,
            messageDao = database.messageDao(),
            nearbyManager = nearbyManager
        )
    }

    fun setDeviceDisplayName(newName: String) {
        deviceDisplayName = newName
        getSharedPreferences("relay_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("display_name", newName)
            .apply()
        nearbyManager.updateLocalDeviceName(newName)
    }
}
