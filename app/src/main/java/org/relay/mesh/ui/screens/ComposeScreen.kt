package org.relay.mesh.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import org.relay.mesh.core.model.MessageCategory
import org.relay.mesh.core.triage.KeywordTriageEngine
import org.relay.mesh.ui.components.CategoryBadge
import org.relay.mesh.ui.components.UrgencyBadge
import org.relay.mesh.ui.theme.RelayNavyBlue
import org.relay.mesh.ui.theme.RelayNavyDark
import org.relay.mesh.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComposeScreen(
    viewModel: MainViewModel,
    onNavigateBack: () -> Unit
) {
    var recipientType by remember { mutableStateOf("REMOTE") } // "REMOTE", "*", "NAMED"
    var specificRecipient by remember { mutableStateOf("") }
    var messageText by remember { mutableStateOf("") }

    // Live keyword triage suggestion
    val triage = remember(messageText) { KeywordTriageEngine.triage(messageText) }

    var userCategoryOverride by remember { mutableStateOf<MessageCategory?>(null) }
    var userUrgencyOverride by remember { mutableStateOf<Int?>(null) }

    val effectiveCategory = userCategoryOverride ?: triage.category
    val effectiveUrgency = userUrgencyOverride ?: triage.urgency

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Compose Message", fontSize = 18.sp, fontWeight = FontWeight.Bold) },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Recipient Target Selector
            Text(text = "Send To", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RecipientChip(
                    label = "Remote Helper",
                    subtitle = "via Gateway",
                    isSelected = recipientType == "REMOTE",
                    onClick = { recipientType = "REMOTE" },
                    modifier = Modifier.weight(1f)
                )
                RecipientChip(
                    label = "Everyone",
                    subtitle = "Nearby Broadcast",
                    isSelected = recipientType == "*",
                    onClick = { recipientType = "*" },
                    modifier = Modifier.weight(1f)
                )
                RecipientChip(
                    label = "Named Peer",
                    subtitle = "Specific Device",
                    isSelected = recipientType == "NAMED",
                    onClick = { recipientType = "NAMED" },
                    modifier = Modifier.weight(1f)
                )
            }

            if (recipientType == "NAMED") {
                OutlinedTextField(
                    value = specificRecipient,
                    onValueChange = { specificRecipient = it },
                    label = { Text("Target Device ID") },
                    placeholder = { Text("e.g. Relay-Alpha") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }

            // 2. Message Body TextField with Character Counter
            Text(text = "Message Body", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            OutlinedTextField(
                value = messageText,
                onValueChange = { if (it.length <= 500) messageText = it },
                placeholder = { Text("Describe what you need, safety status, or location details...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                maxLines = 6
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Text(
                    text = "${messageText.length} / 500 characters",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 3. Automated Keyword Triage Section with Manual Override
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Automated Keyword Triage",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CategoryBadge(category = effectiveCategory)
                            Spacer(modifier = Modifier.width(6.dp))
                            UrgencyBadge(urgency = effectiveUrgency)
                        }
                    }

                    if (triage.matchedKeywords.isNotEmpty()) {
                        Text(
                            text = "Matched keywords: ${triage.matchedKeywords.joinToString(", ")}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Text(
                        text = "Classification suggestion is automated. You can tap below to override category and urgency before sending. Classification never blocks or delays your message.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 15.sp
                    )

                    // Category Overrides
                    Text(text = "Select Category:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MessageCategory.entries.forEach { cat ->
                            val isSelected = effectiveCategory == cat
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isSelected) RelayNavyBlue else Color(0xFFF1F5F9))
                                    .clickable { userCategoryOverride = cat }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = cat.displayName,
                                    fontSize = 10.sp,
                                    color = if (isSelected) Color.White else Color(0xFF334155),
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }

                    // Urgency Overrides
                    Text(text = "Select Urgency:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(0 to "Low", 1 to "Med", 2 to "Urgent", 3 to "Critical").forEach { (lvl, lbl) ->
                            val isSelected = effectiveUrgency == lvl
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isSelected) RelayNavyBlue else Color(0xFFF1F5F9))
                                    .clickable { userUrgencyOverride = lvl }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "$lvl: $lbl",
                                    fontSize = 10.sp,
                                    color = if (isSelected) Color.White else Color(0xFF334155),
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 4. Send Message Button
            val recipientId = if (recipientType == "NAMED") specificRecipient.trim() else recipientType
            val canSend = messageText.isNotBlank() && (recipientType != "NAMED" || specificRecipient.isNotBlank())

            Button(
                onClick = {
                    viewModel.sendMessage(
                        to = recipientId,
                        text = messageText.trim(),
                        overrideCategory = effectiveCategory,
                        overrideUrgency = effectiveUrgency
                    )
                    onNavigateBack()
                },
                enabled = canSend,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RelayNavyBlue)
            ) {
                Icon(imageVector = Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "Store & Broadcast Message", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun RecipientChip(
    label: String,
    subtitle: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) RelayNavyBlue else MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                fontSize = 9.sp,
                color = if (isSelected) Color(0xFFE2E8F0) else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
