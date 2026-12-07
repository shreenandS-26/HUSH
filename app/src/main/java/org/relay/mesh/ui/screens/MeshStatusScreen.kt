package org.relay.mesh.ui.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.relay.mesh.core.permissions.RadioStateManager
import org.relay.mesh.ui.theme.RelayBlueLight
import org.relay.mesh.ui.theme.RelayNavyBlue
import org.relay.mesh.ui.theme.VerifiedGreen
import org.relay.mesh.ui.theme.WarningAmber
import org.relay.mesh.ui.viewmodel.MainViewModel

@Composable
fun MeshStatusScreen(
    viewModel: MainViewModel
) {
    val context = LocalContext.current
    val peers by viewModel.peers.collectAsState()
    val isMeshActive by viewModel.isMeshActive.collectAsState()
    val isBluetoothOn by viewModel.isBluetoothOn.collectAsState()
    val isWifiOn by viewModel.isWifiOn.collectAsState()
    val isLocationOn by viewModel.isLocationOn.collectAsState()
    val connectedEndpoints by viewModel.connectedEndpoints.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Title & Refresh
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Nearby Mesh Status",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Real peer discovery over Nearby Connections",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(onClick = { viewModel.refreshHardwareState() }) {
                    Icon(imageVector = Icons.Default.Refresh, contentDescription = "Refresh")
                }
            }
        }

        // Radios Checklist Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(text = "Radio Readiness", fontWeight = FontWeight.Bold, fontSize = 14.sp)

                    RadioStatusRow(
                        icon = Icons.Default.Bluetooth,
                        title = "Bluetooth Radio",
                        isEnabled = isBluetoothOn,
                        onFix = { context.startActivity(RadioStateManager.createBluetoothSettingsIntent()) }
                    )

                    RadioStatusRow(
                        icon = Icons.Default.Wifi,
                        title = "Wi-Fi Direct / Local Radio",
                        isEnabled = isWifiOn,
                        onFix = { context.startActivity(RadioStateManager.createWifiSettingsIntent()) }
                    )

                    RadioStatusRow(
                        icon = Icons.Default.LocationOn,
                        title = "Device Location (GPS)",
                        isEnabled = isLocationOn,
                        onFix = { context.startActivity(RadioStateManager.createLocationSettingsIntent()) }
                    )
                }
            }
        }

        // Mesh Engine Controls
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Mesh Store-and-Forward Service",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = if (isMeshActive) "Running in foreground" else "Service stopped",
                                fontSize = 12.sp,
                                color = if (isMeshActive) VerifiedGreen else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Button(
                            onClick = { viewModel.toggleMeshService() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isMeshActive) Color(0xFF475569) else RelayNavyBlue
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(text = if (isMeshActive) "Stop Mesh" else "Start Mesh")
                        }
                    }
                }
            }
        }

        // Discovered & Connected Peers Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Discovered Relay Peers (${peers.size})",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${connectedEndpoints.size} active connection(s)",
                    fontSize = 12.sp,
                    color = RelayBlueLight
                )
            }
        }

        if (peers.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Sensors,
                            contentDescription = null,
                            tint = Color.Gray,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No Relay peers detected nearby yet.",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "A device cannot forward to a peer it has never encountered unless physical carriers or a gateway bridge the gap. Relay will synchronize automatically when other phones come within radio range.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 15.sp
                        )
                    }
                }
            }
        } else {
            items(peers) { peer ->
                val isConnected = connectedEndpoints.contains(peer.endpointId) || peer.isConnected
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(if (isConnected) VerifiedGreen else Color.LightGray)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = peer.endpointName.ifEmpty { peer.deviceId },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = if (isConnected) "Connected • Syncing every 2s" else "Discovered in range",
                                    fontSize = 11.sp,
                                    color = if (isConnected) VerifiedGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isConnected) Color(0xFFD1FAE5) else Color(0xFFE0F2FE))
                                .clickable(enabled = !isConnected) {
                                    if (peer.endpointId.isNotEmpty()) {
                                        viewModel.connectToPeer(peer.endpointId, peer.endpointName)
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (isConnected) "CONNECTED" else "CONNECT",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isConnected) VerifiedGreen else RelayNavyBlue
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RadioStatusRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    isEnabled: Boolean,
    onFix: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isEnabled) VerifiedGreen else WarningAmber,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = title, fontSize = 13.sp)
        }

        if (isEnabled) {
            Text(text = "ON", color = VerifiedGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        } else {
            OutlinedButton(
                onClick = onFix,
                shape = RoundedCornerShape(6.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 2.dp)
            ) {
                Text(text = "Turn On", fontSize = 11.sp, color = WarningAmber)
            }
        }
    }
}
