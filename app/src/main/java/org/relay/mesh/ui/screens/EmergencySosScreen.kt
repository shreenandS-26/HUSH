package org.relay.mesh.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.relay.mesh.ui.theme.EmergencyRed
import org.relay.mesh.ui.theme.EmergencyRedContainer
import org.relay.mesh.ui.theme.EmergencyRedText
import org.relay.mesh.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmergencySosScreen(
    viewModel: MainViewModel,
    onNavigateBack: () -> Unit
) {
    var emergencyDetails by remember { mutableStateOf("") }
    var selectedTemplate by remember { mutableStateOf("Trapped and require immediate rescue") }
    var showConfirmationDialog by remember { mutableStateOf(false) }
    var sosSentSuccess by remember { mutableStateOf(false) }

    val templates = listOf(
        "Trapped and require immediate rescue",
        "Severe injury / unconscious person / medical crisis",
        "Flash flood / rising waters / life-safety threat",
        "Structure collapse / fire hazard"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Emergency SOS Rescue", fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = EmergencyRed,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(Color(0xFFFFF5F5))
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hackathon Disaster Simulation Trigger Card
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "⚡ Disaster Simulator & Auto-Trigger",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Vigorous phone shaking or tapping 'Simulate' automatically fires emergency SOS with accelerometer telemetry.",
                            fontSize = 11.sp,
                            color = Color(0xFF94A3B8)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = {
                                viewModel.simulateDisaster()
                                sosSentSuccess = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("SIMULATE", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { viewModel.testSirenSound() },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("🔊 TEST SIREN", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Header Warning
            Card(
                colors = CardDefaults.cardColors(containerColor = EmergencyRedContainer),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = EmergencyRed,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Use this only for genuine life-threatening emergencies. Messages are marked Priority 3 (Critical) and travel across nearby devices and gateways with highest priority.",
                        fontSize = 12.sp,
                        color = EmergencyRedText,
                        lineHeight = 16.sp
                    )
                }
            }

            // Quick Emergency Templates
            Text(text = "Select Situation Preset", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            templates.forEach { tmpl ->
                val isSelected = selectedTemplate == tmpl
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) EmergencyRed else Color.White
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tmpl,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else Color(0xFF1E293B),
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { selectedTemplate = tmpl }) {
                            Text(
                                text = if (isSelected) "SELECTED" else "CHOOSE",
                                color = if (isSelected) Color.White else EmergencyRed,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Additional details input
            Text(text = "Additional Details / Exact Location", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            OutlinedTextField(
                value = emergencyDetails,
                onValueChange = { emergencyDetails = it },
                placeholder = { Text("e.g. Floor 2, 3 adults, 1 child. Red roof near river bend.") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp),
                maxLines = 4
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Main SOS Trigger Button
            Button(
                onClick = { showConfirmationDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmergencyRed),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(imageVector = Icons.Default.Emergency, contentDescription = null, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text(text = "CONFIRM & BROADCAST SOS", fontSize = 16.sp, fontWeight = FontWeight.Black)
            }

            if (sosSentSuccess) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFD1FAE5)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "SOS BROADCAST STORED & ACTIVE",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF065F46),
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Your emergency message is persisted on this phone and being forwarded to every connected device and gateway in radio range.",
                            fontSize = 12.sp,
                            color = Color(0xFF047857)
                        )
                    }
                }
            }
        }
    }

    // Confirmation Modal to prevent accidental triggers
    if (showConfirmationDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmationDialog = false },
            title = {
                Text(text = "Confirm Emergency SOS Broadcast", fontWeight = FontWeight.Bold, color = EmergencyRed)
            },
            text = {
                Text(
                    text = "Are you sure you want to broadcast this critical emergency alert? It will immediately alert all devices in range and remote response teams.",
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmationDialog = false
                        val fullText = if (emergencyDetails.isBlank()) {
                            "CRITICAL SOS: $selectedTemplate"
                        } else {
                            "CRITICAL SOS: $selectedTemplate. Details: $emergencyDetails"
                        }
                        viewModel.sendSos(fullText)
                        sosSentSuccess = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmergencyRed)
                ) {
                    Text("YES, BROADCAST NOW", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmationDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
