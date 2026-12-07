package org.relay.mesh.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.relay.mesh.core.model.DeliveryStatus
import org.relay.mesh.core.model.MessageCategory
import org.relay.mesh.ui.theme.EmergencyRed
import org.relay.mesh.ui.theme.EmergencyRedContainer
import org.relay.mesh.ui.theme.EmergencyRedText
import org.relay.mesh.ui.theme.RelayBlueLight
import org.relay.mesh.ui.theme.RelayNavyBlue
import org.relay.mesh.ui.theme.RelayNavyDark
import org.relay.mesh.ui.theme.VerifiedGreen
import org.relay.mesh.ui.theme.VerifiedGreenContainer
import org.relay.mesh.ui.theme.VerifiedGreenText
import org.relay.mesh.ui.theme.WarningAmber
import org.relay.mesh.ui.theme.WarningAmberContainer
import org.relay.mesh.ui.theme.WarningAmberText

@Composable
fun RelayLogo(modifier: Modifier = Modifier, size: Int = 40) {
    Box(
        modifier = modifier
            .size(size.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(RelayNavyDark),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size((size * 0.22).dp).clip(CircleShape).background(EmergencyRed))
            Spacer(modifier = Modifier.width((size * 0.08).dp))
            Box(modifier = Modifier.size((size * 0.35).dp).clip(CircleShape).background(RelayBlueLight))
            Spacer(modifier = Modifier.width((size * 0.08).dp))
            Box(modifier = Modifier.size((size * 0.22).dp).clip(CircleShape).background(VerifiedGreen))
        }
    }
}

@Composable
fun UrgencyBadge(urgency: Int, modifier: Modifier = Modifier) {
    val (bgColor, textColor, label) = when (urgency) {
        3 -> Triple(EmergencyRedContainer, EmergencyRedText, "CRITICAL")
        2 -> Triple(WarningAmberContainer, WarningAmberText, "URGENT")
        1 -> Triple(Color(0xFFE0F2FE), Color(0xFF0369A1), "MEDIUM")
        else -> Triple(Color(0xFFF1F5F9), Color(0xFF475569), "LOW")
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun CategoryBadge(category: MessageCategory, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFFEEF2F6))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(
            text = category.displayName,
            color = RelayNavyBlue,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun VerifiedBadge(isVerified: Boolean, modifier: Modifier = Modifier) {
    val (bgColor, textColor, icon, label) = if (isVerified) {
        Quad(VerifiedGreenContainer, VerifiedGreenText, Icons.Default.CheckCircle, "Verified Official Alert")
    } else {
        Quad(EmergencyRedContainer, EmergencyRedText, Icons.Default.Warning, "Unverified")
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = textColor,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun DeliveryStatusBadge(status: DeliveryStatus, modifier: Modifier = Modifier) {
    val (bgColor, textColor) = when (status) {
        DeliveryStatus.DELIVERED_TO_DESTINATION -> Pair(VerifiedGreenContainer, VerifiedGreenText)
        DeliveryStatus.RECEIVED_BY_GATEWAY -> Pair(Color(0xFFE0E7FF), Color(0xFF3730A3))
        DeliveryStatus.FORWARDED -> Pair(Color(0xFFE0F2FE), Color(0xFF0369A1))
        DeliveryStatus.STORED, DeliveryStatus.QUEUED -> Pair(Color(0xFFF1F5F9), Color(0xFF475569))
        DeliveryStatus.FAILED_OR_EXPIRED -> Pair(EmergencyRedContainer, EmergencyRedText)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = status.label,
            color = textColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
