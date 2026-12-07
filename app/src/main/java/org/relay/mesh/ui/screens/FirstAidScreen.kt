package org.relay.mesh.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.PersonalInjury
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.relay.mesh.ui.theme.EmergencyRed
import org.relay.mesh.ui.theme.RelayNavyDark

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FirstAidScreen(
    onNavigateBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Preloaded First Aid & Survival", fontSize = 18.sp, fontWeight = FontWeight.Bold) },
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Offline Emergency Guidelines",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "These instructions are permanently cached offline and accessible without any network connection.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Severe Bleeding
            item {
                FirstAidGuideCard(
                    title = "Severe Bleeding & Hemorrhage",
                    icon = Icons.Default.PersonalInjury,
                    steps = listOf(
                        "1. Apply direct firm pressure on wound using a clean cloth or bandage.",
                        "2. Keep pressure continuous for at least 5 minutes. Do not remove cloth.",
                        "3. If bleeding does not stop and limbs are affected, apply a tourniquet 2-3 inches above the wound (never over a joint).",
                        "4. Elevate the injured area above the heart if bones are not fractured."
                    )
                )
            }

            // CPR & Breathing
            item {
                FirstAidGuideCard(
                    title = "Unconscious Person & CPR",
                    icon = Icons.Default.MedicalServices,
                    steps = listOf(
                        "1. Check for response: tap shoulder and call loudly.",
                        "2. Check breathing for 10 seconds. If absent or gasping, begin CPR.",
                        "3. Place hands in center of chest. Push hard and fast (100–120 compressions/min, at least 2 inches deep).",
                        "4. Ratio: 30 chest compressions followed by 2 gentle rescue breaths.",
                        "5. If breathing resumes, place in Recovery Position on side to keep airway open."
                    )
                )
            }

            // Safe Drinking Water
            item {
                FirstAidGuideCard(
                    title = "Drinking Water Purification",
                    icon = Icons.Default.LocalDrink,
                    steps = listOf(
                        "1. Boiling: Bring clear water to a rolling boil for at least 1 full minute (3 minutes at high altitude).",
                        "2. Disinfection: If boiling is impossible, add 2 drops of unscented household bleach (6-8.25%) per liter of clear water. Stir and let sit 30 minutes.",
                        "3. Turbid/Cloudy water: Filter through clean cloth/sand first before boiling or chlorine treatment."
                    )
                )
            }

            // Helplines & Radio
            item {
                FirstAidGuideCard(
                    title = "Emergency Helplines & Frequencies",
                    icon = Icons.Default.PhoneInTalk,
                    steps = listOf(
                        "• Emergency Services: 112 / 911 / 999 (works on any active mobile tower even without a SIM card)",
                        "• Disaster Management Authority: Listen to battery-operated FM/AM radios for official updates.",
                        "• Broadcast SOS alerts on Relay: Anyone with the Relay app in radio range will receive and forward your location."
                    )
                )
            }
        }
    }
}

@Composable
private fun FirstAidGuideCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    steps: List<String>
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = icon, contentDescription = null, tint = EmergencyRed, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            Spacer(modifier = Modifier.height(8.dp))
            steps.forEach { step ->
                Text(
                    text = step,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }
        }
    }
}
