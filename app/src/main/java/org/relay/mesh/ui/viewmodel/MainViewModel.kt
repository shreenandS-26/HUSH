package org.relay.mesh.ui.viewmodel

import android.app.Application
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.util.Log
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.relay.mesh.RelayApplication
import org.relay.mesh.core.model.BulletinEntity
import org.relay.mesh.core.model.DiagnosticStatsEntity
import org.relay.mesh.core.model.MessageCategory
import org.relay.mesh.core.model.MessageEntity
import org.relay.mesh.core.model.PeerEntity
import org.relay.mesh.core.permissions.PermissionManager
import org.relay.mesh.core.permissions.RadioStateManager
import org.relay.mesh.data.repository.GatewaySummaryResult
import org.relay.mesh.service.RelayMeshService
import android.location.LocationManager
import android.location.Location

data class IncomingAlert(
    val title: String,
    val sender: String,
    val text: String,
    val isSos: Boolean,
    val senderLocation: String = "Location unavailable",
    val timestamp: Long = System.currentTimeMillis()
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as RelayApplication

    val deviceId = app.deviceId

    fun getCurrentLocationString(): String {
        return try {
            val lm = getApplication<Application>().getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val providers = listOf(
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER
            )
            var bestLoc: Location? = null
            for (provider in providers) {
                try {
                    if (lm.isProviderEnabled(provider)) {
                        val loc = lm.getLastKnownLocation(provider)
                        if (loc != null) {
                            if (bestLoc == null || loc.accuracy < bestLoc.accuracy || loc.time > bestLoc.time) {
                                bestLoc = loc
                            }
                        }
                    }
                } catch (_: SecurityException) {}
            }
            if (bestLoc != null) {
                "📍 Lat: ${String.format(java.util.Locale.US, "%.5f", bestLoc.latitude)}, Lon: ${String.format(java.util.Locale.US, "%.5f", bestLoc.longitude)}"
            } else {
                "📍 GPS coordinates unavailable (Indoors/Searching)"
            }
        } catch (e: Exception) {
            "📍 Location unavailable"
        }
    }

    private val _deviceDisplayName = MutableStateFlow(app.deviceDisplayName)
    val deviceDisplayName = _deviceDisplayName.asStateFlow()

    fun updateDisplayName(newName: String) {
        if (newName.isNotBlank()) {
            app.setDeviceDisplayName(newName)
            _deviceDisplayName.value = newName
        }
    }

    // Radios and permissions state
    private val _isBluetoothOn = MutableStateFlow(RadioStateManager.isBluetoothEnabled(application))
    val isBluetoothOn = _isBluetoothOn.asStateFlow()

    private val _isWifiOn = MutableStateFlow(RadioStateManager.isWifiEnabled(application))
    val isWifiOn = _isWifiOn.asStateFlow()

    private val _isLocationOn = MutableStateFlow(RadioStateManager.isLocationEnabled(application))
    val isLocationOn = _isLocationOn.asStateFlow()

    private val _arePermissionsGranted = MutableStateFlow(PermissionManager.isAllPermissionsGranted(application))
    val arePermissionsGranted = _arePermissionsGranted.asStateFlow()

    // Mesh status - active if service is running OR nearby manager is actively advertising/discovering
    val isMeshActive: StateFlow<Boolean> = combine(
        RelayMeshService.isRunning,
        app.nearbyManager.isAdvertising,
        app.nearbyManager.isDiscovering
    ) { running, adv, disc ->
        running || adv || disc
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val isAdvertising = app.nearbyManager.isAdvertising
    val isDiscovering = app.nearbyManager.isDiscovering
    val connectedEndpoints = app.nearbyManager.connectedEndpoints

    val peers: StateFlow<List<PeerEntity>> = combine(
        app.peerRepository.getAllPeers(),
        app.nearbyManager.liveDiscoveredEndpoints,
        app.nearbyManager.connectedEndpoints
    ) { dbPeers, liveDiscovered, connectedSet ->
        val peerMap = dbPeers.associateBy { it.deviceId }.toMutableMap()
        for ((epId, name) in liveDiscovered) {
            val regex = Regex("""\(([a-zA-Z0-9_-]+)\)""")
            val devId = regex.find(name)?.groupValues?.get(1) ?: epId
            val isConn = connectedSet.contains(epId)
            if (!peerMap.containsKey(devId)) {
                peerMap[devId] = PeerEntity(
                    deviceId = devId,
                    endpointId = epId,
                    endpointName = name,
                    isConnected = isConn,
                    lastSeen = System.currentTimeMillis()
                )
            } else {
                val existing = peerMap[devId]!!
                peerMap[devId] = existing.copy(
                    endpointId = epId,
                    endpointName = name.ifEmpty { existing.endpointName },
                    isConnected = isConn || existing.isConnected,
                    lastSeen = System.currentTimeMillis()
                )
            }
        }
        peerMap.values.sortedWith(
            compareByDescending<PeerEntity> { it.isConnected }
                .thenByDescending { it.lastSeen }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val connectedPeerCount: StateFlow<Int> = combine(
        app.peerRepository.getConnectedCount(),
        app.nearbyManager.connectedEndpoints
    ) { dbCount, endpoints ->
        maxOf(dbCount, endpoints.size)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Messages
    val allMessages: StateFlow<List<MessageEntity>> = app.messageRepository.getAllMessages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val chatMessages: StateFlow<List<MessageEntity>> = app.messageRepository.getChatMessages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val gatewayQueue: StateFlow<List<MessageEntity>> = app.messageRepository.getGatewayQueue()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Bulletins & Diagnostics
    val verifiedBulletins: StateFlow<List<BulletinEntity>> = app.bulletinRepository.getVerifiedBulletins()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allBulletins: StateFlow<List<BulletinEntity>> = app.bulletinRepository.getAllBulletins()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val diagnosticStats: StateFlow<DiagnosticStatsEntity?> = app.bulletinRepository.getDiagnosticStats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Gateway summaries
    private val _gatewaySummary = MutableStateFlow<GatewaySummaryResult?>(null)
    val gatewaySummary = _gatewaySummary.asStateFlow()

    private val _isSummarizing = MutableStateFlow(false)
    val isSummarizing = _isSummarizing.asStateFlow()

    // Incoming Alert Pop-up & Siren State
    private val _activeAlert = MutableStateFlow<IncomingAlert?>(null)
    val activeAlert: StateFlow<IncomingAlert?> = _activeAlert.asStateFlow()

    private val disasterSensorManager = org.relay.mesh.core.sensor.DisasterSensorManager(application) { reason ->
        sendSos(reason)
    }

    // MediaPlayer & ToneGenerator for SOS siren
    private var mediaPlayer: MediaPlayer? = null
    private var toneGenerator: android.media.ToneGenerator? = null

    init {
        // Auto-enable Bluetooth & Wi-Fi radios
        RadioStateManager.autoEnableRadios(application)
        refreshHardwareState()
        disasterSensorManager.startListening()
        autoStartMeshIfReady()

        // Set up SOS and message reception callbacks to trigger high-volume siren & popup
        app.nearbyManager.onSosReceived = { sender, details ->
            triggerSirenAndPopup(
                title = "🚨 EMERGENCY SOS DISASTER ALERT",
                sender = sender,
                text = details,
                isSos = true
            )
        }

        app.nearbyManager.onMessageReceived = { msg ->
            if (msg.from != deviceId) {
                val isSos = msg.type.equals("rescue", ignoreCase = true) || msg.urgency >= 3
                triggerSirenAndPopup(
                    title = if (isSos) "🚨 EMERGENCY ALERT" else "📩 NEW MESSAGE RECEIVED",
                    sender = msg.from,
                    text = msg.text,
                    isSos = isSos
                )
            }
        }
    }

    fun testSirenSound() {
        val loc = getCurrentLocationString()
        triggerSirenAndPopup(
            title = "🔊 SIREN TEST ALERT",
            sender = deviceDisplayName.value,
            text = "Testing high-volume siren alarm audio and emergency pop-up notification.\n$loc",
            isSos = true
        )
    }

    fun triggerSirenAndPopup(title: String, sender: String, text: String, isSos: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.Main) {
            val regex = Regex("""📍[^\n\r]+""")
            val match = regex.find(text)
            val loc = match?.value ?: if (isSos) getCurrentLocationString() else "📍 Location unavailable"
            _activeAlert.value = IncomingAlert(
                title = title,
                sender = sender,
                text = text,
                isSos = isSos,
                senderLocation = loc
            )
        }

        // Start high-frequency synthesized siren audio wave
        org.relay.mesh.core.audio.SirenAudioPlayer.startSiren(getApplication(), viewModelScope)
    }

    fun dismissAlert() {
        _activeAlert.value = null
        org.relay.mesh.core.audio.SirenAudioPlayer.stopSiren()
    }

    fun autoStartMeshIfReady() {
        val context = getApplication<Application>()
        RadioStateManager.autoEnableRadios(context)
        if (arePermissionsGranted.value && !isMeshActive.value) {
            app.nearbyManager.startMesh()
            RelayMeshService.start(context)
        }
    }

    fun simulateDisaster() {
        RadioStateManager.autoEnableRadios(getApplication())
        val loc = getCurrentLocationString()
        val disasterText = "🚨 SIMULATED DISASTER: Seismic earthquake event triggered by hackathon simulator. Device shock threshold exceeded (>15.0 m/s²).\n$loc\n👤 Sender: ${deviceDisplayName.value}"
        sendSos(disasterText)
        triggerSirenAndPopup(
            title = "🚨 DISASTER SIMULATED",
            sender = "Local Emergency Sensor",
            text = disasterText,
            isSos = true
        )
    }

    override fun onCleared() {
        super.onCleared()
        disasterSensorManager.stopListening()
        dismissAlert()
    }

    fun refreshHardwareState() {
        _isBluetoothOn.value = RadioStateManager.isBluetoothEnabled(getApplication())
        _isWifiOn.value = RadioStateManager.isWifiEnabled(getApplication())
        _isLocationOn.value = RadioStateManager.isLocationEnabled(getApplication())
        val hasPerms = PermissionManager.isAllPermissionsGranted(getApplication())
        _arePermissionsGranted.value = hasPerms
        if (hasPerms && !isMeshActive.value) {
            autoStartMeshIfReady()
        }
    }

    fun toggleMeshService() {
        val context = getApplication<Application>()
        RadioStateManager.autoEnableRadios(context)
        if (isMeshActive.value) {
            RelayMeshService.stop(context)
            app.nearbyManager.stopMesh()
        } else {
            app.nearbyManager.startMesh()
            RelayMeshService.start(context)
        }
    }

    fun connectToPeer(endpointId: String, name: String) {
        RadioStateManager.autoEnableRadios(getApplication())
        app.peerRepository.connectToEndpoint(endpointId, name)
    }

    fun sendMessage(
        to: String,
        text: String,
        overrideCategory: MessageCategory? = null,
        overrideUrgency: Int? = null
    ) {
        RadioStateManager.autoEnableRadios(getApplication())
        viewModelScope.launch {
            app.messageRepository.createAndSendMessage(to, text, overrideCategory, overrideUrgency)
        }
    }

    fun sendSos(details: String) {
        RadioStateManager.autoEnableRadios(getApplication())
        viewModelScope.launch {
            val loc = getCurrentLocationString()
            val textWithMeta = if (details.contains("📍")) {
                details
            } else {
                "$details\n$loc\n👤 Sender: ${deviceDisplayName.value}"
            }
            app.messageRepository.sendEmergencySos(textWithMeta)
            triggerSirenAndPopup(
                title = "🚨 EMERGENCY SOS BROADCASTING",
                sender = deviceDisplayName.value,
                text = textWithMeta,
                isSos = true
            )
        }
    }

    fun sendSafeCheckIn(notes: String = "") {
        RadioStateManager.autoEnableRadios(getApplication())
        viewModelScope.launch {
            app.messageRepository.sendSafeCheckIn(deviceDisplayName.value, notes)
        }
    }

    fun issueOfficialBulletin(title: String, body: String) {
        viewModelScope.launch {
            app.bulletinRepository.issueOfficialBulletin(title, body)
        }
    }

    fun injectForgeryDemo() {
        viewModelScope.launch {
            app.bulletinRepository.injectForgedBulletinDemo()
        }
    }

    fun sendRemoteReply(targetDeviceId: String, replyText: String, reportId: String? = null) {
        viewModelScope.launch {
            app.gatewayRepository.sendRemoteReply(targetDeviceId, replyText, reportId)
        }
    }

    fun generateGatewaySummary() {
        viewModelScope.launch {
            _isSummarizing.value = true
            val reports = gatewayQueue.value
            val result = app.gatewayRepository.generateSummary(reports)
            _gatewaySummary.value = result
            _isSummarizing.value = false
        }
    }
}
