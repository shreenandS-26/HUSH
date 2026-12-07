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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeviceHub
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.relay.mesh.core.model.MessageEntity
import org.relay.mesh.ui.components.CategoryBadge
import org.relay.mesh.ui.components.DeliveryStatusBadge
import org.relay.mesh.ui.components.UrgencyBadge
import org.relay.mesh.ui.theme.RelayNavyBlue
import org.relay.mesh.ui.theme.RelayNavyDark
import org.relay.mesh.ui.theme.VerifiedGreen
import org.relay.mesh.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GatewayScreen(
    viewModel: MainViewModel,
    onNavigateBack: () -> Unit
) {
    val gatewayQueue by viewModel.gatewayQueue.collectAsState()
    val summaryResult by viewModel.gatewaySummary.collectAsState()
    val isSummarizing by viewModel.isSummarizing.collectAsState()

    var replyingToMessage by remember { mutableStateOf<MessageEntity?>(null) }
    var replyText by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Remote Gateway Desk", fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = RelayNavyDark,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Desk Overview
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.DeviceHub,
                                contentDescription = null,
                                tint = RelayNavyBlue,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Gateway Bridge: Local Mesh ↔ Remote Helpers",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                        Text(
                            text = "Reports addressed to 'REMOTE' are queued here. Remote helpers can respond; replies travel back into the mesh and physically reach the affected person.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 15.sp
                        )

                        Spacer(modifier = Modifier.height(4.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            Button(
                                onClick = { viewModel.generateGatewaySummary() },
                                colors = ButtonDefaults.buttonColors(containerColor = RelayNavyBlue),
                                shape = RoundedCornerShape(8.dp),
                                enabled = !isSummarizing && gatewayQueue.isNotEmpty()
                            ) {
                                if (isSummarizing) {
                                    CircularProgressIndicator(modifier = Modifier.size(14.dp), color = Color.White)
                                    Spacer(modifier = Modifier.width(6.dp))
                                } else {
                                    Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                Text(text = "Summarize Reports", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            // Summary Card (AI or Rule-based)
            if (summaryResult != null) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF0FDF4)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (summaryResult!!.isAi) "AI Emergency Summary" else "Rule-Based Report Grouping",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = VerifiedGreen
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = summaryResult!!.summaryText,
                                fontSize = 12.sp,
                                color = Color(0xFF1E293B),
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }

            // Incoming Remote Reports Queue
            item {
                Text(
                    text = "Reports Queued for Remote Helpers (${gatewayQueue.size})",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (gatewayQueue.isEmpty()) {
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
                                imageVector = Icons.Default.Inbox,
                                contentDescription = null,
                                tint = Color.LightGray,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(text = "No remote reports currently queued.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else {
                items(gatewayQueue) { report ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CategoryBadge(category = report.category)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    UrgencyBadge(urgency = report.urgency)
                                }
                                DeliveryStatusBadge(status = report.deliveryStatus)
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Text(text = report.body, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "From: ${report.senderDeviceId} • ${report.hopCount} hop(s)",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Button(
                                    onClick = { replyingToMessage = report },
                                    colors = ButtonDefaults.buttonColors(containerColor = RelayNavyBlue),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(imageVector = Icons.AutoMirrored.Filled.Reply, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(text = "Reply", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Remote Reply Dialog
    if (replyingToMessage != null) {
        val target = replyingToMessage!!
        AlertDialog(
            onDismissRequest = { replyingToMessage = null },
            title = { Text("Reply to ${target.senderDeviceId}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Original Report: \"${target.body}\"",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { if (it.length <= 500) replyText = it },
                        label = { Text("Helper Reply") },
                        placeholder = { Text("e.g. Help team dispatched to your area...") },
                        maxLines = 4
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (replyText.isNotBlank()) {
                            viewModel.sendRemoteReply(
                                targetDeviceId = target.senderDeviceId,
                                replyText = replyText.trim(),
                                reportId = target.id
                            )
                            replyText = ""
                            replyingToMessage = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RelayNavyBlue)
                ) {
                    Text("Send Reply via Mesh")
                }
            },
            dismissButton = {
                TextButton(onClick = { replyingToMessage = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
