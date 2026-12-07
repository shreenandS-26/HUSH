package org.relay.mesh.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeviceHub
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.relay.mesh.core.permissions.PermissionManager
import org.relay.mesh.ui.components.CategoryBadge
import org.relay.mesh.ui.components.DeliveryStatusBadge
import org.relay.mesh.ui.components.RelayLogo
import org.relay.mesh.ui.components.UrgencyBadge
import org.relay.mesh.ui.components.VerifiedBadge
import org.relay.mesh.ui.theme.EmergencyRed
import org.relay.mesh.ui.theme.EmergencyRedContainer
import org.relay.mesh.ui.theme.RelayBlueAccent
import org.relay.mesh.ui.theme.RelayBlueLight
import org.relay.mesh.ui.theme.RelayNavyBlue
import org.relay.mesh.ui.theme.VerifiedGreen
import org.relay.mesh.ui.theme.WarningAmber
import org.relay.mesh.ui.theme.WarningAmberContainer
import org.relay.mesh.ui.theme.WarningAmberText
import org.relay.mesh.ui.viewmodel.MainViewModel

@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    onNavigateToSos: () -> Unit,
    onNavigateToMesh: () -> Unit,
    onNavigateToBulletins: () -> Unit,
    onNavigateToCompose: () -> Unit,
    onNavigateToFirstAid: () -> Unit,
    onNavigateToGateway: () -> Unit,
    onNavigateToMessage: (String) -> Unit,
    onNavigateToLogin: () -> Unit = {}
) {
    val deviceDisplayName by viewModel.deviceDisplayName.collectAsState()
    val isMeshActive by viewModel.isMeshActive.collectAsState()
    val connectedPeerCount by viewModel.connectedPeerCount.collectAsState()
    val peers by viewModel.peers.collectAsState()
    val verifiedBulletins by viewModel.verifiedBulletins.collectAsState()
    val chatMessages by viewModel.chatMessages.collectAsState()
    val isBluetoothOn by viewModel.isBluetoothOn.collectAsState()
    val isWifiOn by viewModel.isWifiOn.collectAsState()
    val isLocationOn by viewModel.isLocationOn.collectAsState()
    val arePermissionsGranted by viewModel.arePermissionsGranted.collectAsState()
    val connectedEndpoints by viewModel.connectedEndpoints.collectAsState()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshHardwareState()
    }

    // Modern Sleek Dark Gradient Background matching reference design
    val bgGradient = Brush.verticalGradient(
        listOf(
            Color(0xFF0B132B),
            Color(0xFF1C2541),
            Color(0xFF0B111E)
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgGradient)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Top Header with Circular Glass Action Buttons (Matching reference UI top bar)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Top Left Circular Glass Menu Button
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color(0x22FFFFFF))
                            .border(1.dp, Color(0x33FFFFFF), CircleShape)
                            .clickable { onNavigateToMesh() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.GridView,
                            contentDescription = "Menu",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // App Title & Tagline Center
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RelayLogo(size = 24)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "RELAY MESH",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                letterSpacing = 1.sp
                            )
                        }
                        Text(
                            text = "Offline Emergency Network",
                            fontSize = 10.sp,
                            color = Color(0xFF94A3B8)
                        )
                    }

                    // Top Right Glass Node ID Badge Button (Click to Login / Change ID)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0x22FFFFFF))
                            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(20.dp))
                            .clickable { onNavigateToLogin() }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (isMeshActive) VerifiedGreen else Color.Gray)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = deviceDisplayName,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            // 2. Hero Status Display (Matching reference design large metric header like "$40,500.80")
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF1E3A8A), Color(0xFF1E293B))
                                )
                            )
                            .border(1.dp, Color(0x3360A5FA), RoundedCornerShape(24.dp))
                            .padding(20.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "NETWORK STATUS",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RelayBlueAccent,
                                    letterSpacing = 1.sp
                                )

                                // Mesh Start/Stop Pill Button
                                Button(
                                    onClick = { viewModel.toggleMeshService() },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isMeshActive) Color(0xFF334155) else RelayBlueAccent
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isMeshActive) Icons.Default.Stop else Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        tint = if (isMeshActive) Color.White else Color(0xFF0F172A),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isMeshActive) "Stop Mesh" else "Start Mesh",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isMeshActive) Color.White else Color(0xFF0F172A)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Large Hero Metric
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "$connectedPeerCount",
                                    fontSize = 38.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Peers Connected Nearby",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFFCBD5E1),
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Hardware indicators mini status pills
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatusPill(label = "Bluetooth", isOk = isBluetoothOn)
                                StatusPill(label = "Wi-Fi Direct", isOk = isWifiOn)
                                StatusPill(label = "Location", isOk = isLocationOn)
                            }
                        }
                    }
                }
            }

            // 3. Horizontal "Quick Send / Nearby Peers" Row (Matching reference design avatar row)
            item {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Quick Peer Send",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Compose Custom",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = RelayBlueAccent,
                            modifier = Modifier.clickable { onNavigateToCompose() }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // 1. Broadcast Avatar ("Everyone")
                        item {
                            PeerAvatarItem(
                                name = "Broadcast",
                                subText = "Everyone",
                                isConnected = true,
                                iconVector = Icons.Default.Sensors,
                                onClick = { onNavigateToCompose() }
                            )
                        }

                        // 2. Connected/Discovered Peers from DB + Live Radios
                        items(peers) { peer ->
                            val isLiveConnected = peer.isConnected || connectedEndpoints.contains(peer.endpointId)
                            PeerAvatarItem(
                                name = peer.endpointName.ifEmpty { peer.deviceId },
                                subText = if (isLiveConnected) "Online" else "Nearby",
                                isConnected = isLiveConnected,
                                onClick = {
                                    if (!isLiveConnected && peer.endpointId.isNotEmpty()) {
                                        viewModel.connectToPeer(peer.endpointId, peer.endpointName)
                                    }
                                    onNavigateToMessage(peer.deviceId)
                                }
                            )
                        }

                        // 3. Add / Discover Peer button
                        item {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(Color(0x1A60A5FA))
                                    .border(1.dp, Color(0x3360A5FA), CircleShape)
                                    .clickable { onNavigateToMesh() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Find Peers",
                                    tint = RelayBlueAccent
                                )
                            }
                        }
                    }
                }
            }

            // 4. Permission and Radio Readiness Warnings (If ungranted or toggled off)
            if (!arePermissionsGranted) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = WarningAmberContainer),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = WarningAmberText,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Mesh Permissions Required",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = WarningAmberText
                                )
                                Text(
                                    text = "Bluetooth & Location permissions are required for offline phone discovery.",
                                    fontSize = 11.sp,
                                    color = WarningAmberText
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { permissionLauncher.launch(PermissionManager.getRequiredPermissions().toTypedArray()) },
                                colors = ButtonDefaults.buttonColors(containerColor = WarningAmberText),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(text = "Grant", fontSize = 11.sp)
                            }
                        }
                    }
                }
            } else if (!isBluetoothOn || !isWifiOn || !isLocationOn) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = WarningAmberContainer),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = WarningAmberText,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Radios / Location Disabled",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = WarningAmberText
                                )
                                val missing = mutableListOf<String>()
                                if (!isBluetoothOn) missing.add("Bluetooth")
                                if (!isWifiOn) missing.add("Wi-Fi")
                                if (!isLocationOn) missing.add("Location (GPS)")
                                Text(
                                    text = "Turn ON: ${missing.joinToString(", ")}. Android requires active radios & GPS for peer discovery.",
                                    fontSize = 11.sp,
                                    color = WarningAmberText
                                )
                            }
                        }
                    }
                }
            }

            // 5. Urgent Emergency SOS Action Banner
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateToSos() },
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF881337), Color(0xFFBE123C))
                                )
                            )
                            .border(1.dp, Color(0xFFFB7185), RoundedCornerShape(20.dp))
                            .padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(EmergencyRed),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Emergency,
                                    contentDescription = "SOS",
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "EMERGENCY SOS",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White
                                )
                                Text(
                                    text = "Broadcast high-priority rescue beacon to all nearby mesh nodes.",
                                    fontSize = 11.sp,
                                    color = Color(0xFFFECDD3)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Button(
                                    onClick = { viewModel.simulateDisaster() },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE11D48)),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Text("⚡ SIMULATE", fontSize = 10.sp, fontWeight = FontWeight.Black, color = Color.White)
                                }
                                Button(
                                    onClick = { viewModel.testSirenSound() },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Text("🔊 TEST SIREN", fontSize = 9.sp, fontWeight = FontWeight.Black, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }

            // 6. Quick Action Cards: Safe Check-in, First Aid, Gateway
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Safe Check-in Card
                    ActionCardItem(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.Check,
                        iconTint = VerifiedGreen,
                        title = "\"I am safe\"",
                        subtitle = "One-tap check-in",
                        onClick = { viewModel.sendSafeCheckIn() }
                    )

                    // First Aid Card
                    ActionCardItem(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.MedicalServices,
                        iconTint = RelayBlueAccent,
                        title = "First Aid",
                        subtitle = "Offline survival",
                        onClick = { onNavigateToFirstAid() }
                    )

                    // Gateway Card
                    ActionCardItem(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.DeviceHub,
                        iconTint = WarningAmber,
                        title = "Gateway",
                        subtitle = "Remote helper",
                        onClick = { onNavigateToGateway() }
                    )
                }
            }

            // 7. Official Verified Bulletins Section
            if (verifiedBulletins.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Verified Official Alerts",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "View all",
                            fontSize = 12.sp,
                            color = RelayBlueAccent,
                            modifier = Modifier.clickable { onNavigateToBulletins() }
                        )
                    }
                }

                items(verifiedBulletins.take(2)) { bulletin ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                        shape = RoundedCornerShape(16.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x2260A5FA))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                VerifiedBadge(isVerified = true)
                                Text(
                                    text = bulletin.issuerId,
                                    fontSize = 11.sp,
                                    color = Color(0xFF94A3B8)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(text = bulletin.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(text = bulletin.body, fontSize = 12.sp, color = Color(0xFFCBD5E1))
                        }
                    }
                }
            }

            // 8. Recent Messages Section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Mesh Messages",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Button(
                        onClick = { onNavigateToCompose() },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RelayNavyBlue),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Text(text = "Compose", fontSize = 11.sp, color = Color.White)
                    }
                }
            }

            if (chatMessages.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                        shape = RoundedCornerShape(16.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x1A60A5FA))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No messages stored on this device yet.",
                                fontSize = 13.sp,
                                color = Color(0xFF94A3B8)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Tap 'Compose' to send a message to everyone nearby or to remote helpers through a gateway.",
                                fontSize = 11.sp,
                                color = Color(0xFF64748B)
                            )
                        }
                    }
                }
            } else {
                items(chatMessages.take(4)) { msg ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToMessage(msg.conversationId) },
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                        shape = RoundedCornerShape(16.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x1A60A5FA))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CategoryBadge(category = msg.category)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    UrgencyBadge(urgency = msg.urgency)
                                }
                                DeliveryStatusBadge(status = msg.deliveryStatus)
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = msg.body,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "From: ${msg.senderDeviceId} • To: ${if (msg.recipientDeviceId == "*") "Everyone" else msg.recipientDeviceId}",
                                    fontSize = 10.sp,
                                    color = Color(0xFF94A3B8)
                                )
                                Text(
                                    text = "${msg.hopCount} hop(s)",
                                    fontSize = 10.sp,
                                    color = Color(0xFF94A3B8)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// Sub-components for sleek UI

@Composable
private fun StatusPill(label: String, isOk: Boolean) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isOk) Color(0x2210B981) else Color(0x22F59E0B))
            .border(1.dp, if (isOk) Color(0x4410B981) else Color(0x44F59E0B), RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (isOk) VerifiedGreen else WarningAmber)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isOk) Color(0xFFA7F3D0) else Color(0xFFFDE68A)
            )
        }
    }
}

@Composable
private fun PeerAvatarItem(
    name: String,
    subText: String,
    isConnected: Boolean,
    iconVector: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }
    ) {
        Box(
            modifier = Modifier.size(56.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF2563EB), Color(0xFF1D4ED8))
                        )
                    )
                    .border(1.5.dp, Color(0x4460A5FA), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (iconVector != null) {
                    Icon(
                        imageVector = iconVector,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Text(
                        text = name.take(2).uppercase(),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            // Online status indicator dot
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(if (isConnected) VerifiedGreen else Color.Gray)
                    .border(2.dp, Color(0xFF0B132B), CircleShape)
                    .align(Alignment.BottomEnd)
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = name,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subText,
            fontSize = 9.sp,
            color = Color(0xFF94A3B8)
        )
    }
}

@Composable
private fun ActionCardItem(
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x1A60A5FA))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = subtitle,
                fontSize = 9.sp,
                color = Color(0xFF94A3B8),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
