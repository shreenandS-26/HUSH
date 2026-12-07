package org.relay.mesh.ui.screens

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PinDrop
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.relay.mesh.core.permissions.PermissionManager
import org.relay.mesh.core.permissions.RadioStateManager
import org.relay.mesh.ui.theme.RelayNavyBlue
import org.relay.mesh.ui.theme.VerifiedGreen
import org.relay.mesh.ui.theme.WarningAmber
import org.relay.mesh.ui.viewmodel.MainViewModel

@Composable
fun PermissionsScreen(
    viewModel: MainViewModel,
    onComplete: () -> Unit
) {
    val context = LocalContext.current
    val arePermissionsGranted by viewModel.arePermissionsGranted.collectAsState()
    val isBluetoothOn by viewModel.isBluetoothOn.collectAsState()
    val isWifiOn by viewModel.isWifiOn.collectAsState()

    val isLocationOn by viewModel.isLocationOn.collectAsState()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshHardwareState()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
                text = "Radio & Permissions Setup",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "In disasters, networks go dark without warning. Granting Location, Bluetooth, and Wi-Fi permissions now ensures your device can automatically discover and communicate in the offline mesh.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 16.sp
            )

            // Permissions Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(text = "Required Runtime Permissions", fontWeight = FontWeight.Bold, fontSize = 14.sp)

                    PermissionItem(
                        icon = Icons.Default.PinDrop,
                        title = "Mandatory Location Access",
                        desc = "Required by Android OS for BLE peer discovery, Wi-Fi scanning, and emergency coordinates."
                    )
                    PermissionItem(
                        icon = Icons.Default.Bluetooth,
                        title = "Nearby Devices & Bluetooth",
                        desc = "Discovers and communicates with adjacent Relay nodes without pairing."
                    )
                    PermissionItem(
                        icon = Icons.Default.Wifi,
                        title = "Local Wi-Fi Direct",
                        desc = "Transfers high-speed message packets between phones without an access point."
                    )
                    PermissionItem(
                        icon = Icons.Default.Notifications,
                        title = "Ongoing Notifications",
                        desc = "Displays real-time mesh service status and alerts for incoming rescue calls."
                    )

                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = {
                            val perms = PermissionManager.getRequiredPermissions().toTypedArray()
                            permissionLauncher.launch(perms)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RelayNavyBlue),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = if (arePermissionsGranted) "All Permissions Granted" else "Grant All Permissions (Location, BT, Wi-Fi)")
                    }
                }
            }

            // Radios Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(text = "Radio & Location Hardware Status", fontWeight = FontWeight.Bold, fontSize = 14.sp)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Mandatory Location / GPS:", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        if (isLocationOn) {
                            Text(text = "Active", color = VerifiedGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        } else {
                            OutlinedButton(onClick = { context.startActivity(RadioStateManager.createLocationSettingsIntent()) }) {
                                Text(text = "Enable GPS", color = WarningAmber, fontSize = 11.sp)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Bluetooth Radio:", fontSize = 13.sp)
                        if (isBluetoothOn) {
                            Text(text = "Active", color = VerifiedGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        } else {
                            OutlinedButton(onClick = { context.startActivity(RadioStateManager.createBluetoothSettingsIntent()) }) {
                                Text(text = "Enable BT", color = WarningAmber, fontSize = 11.sp)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Wi-Fi Radio:", fontSize = 13.sp)
                        if (isWifiOn) {
                            Text(text = "Active", color = VerifiedGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        } else {
                            OutlinedButton(onClick = { context.startActivity(RadioStateManager.createWifiSettingsIntent()) }) {
                                Text(text = "Enable Wi-Fi", color = WarningAmber, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }

        Column(modifier = Modifier.padding(top = 24.dp)) {
            Button(
                onClick = onComplete,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RelayNavyBlue)
            ) {
                Text(text = "Enter Relay Mesh", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PermissionItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    desc: String
) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(imageVector = icon, contentDescription = null, tint = RelayNavyBlue, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(text = title, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            Text(text = desc, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
