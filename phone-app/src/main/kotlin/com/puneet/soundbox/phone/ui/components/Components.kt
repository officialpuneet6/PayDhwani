package com.puneet.soundbox.phone.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.puneet.soundbox.phone.ui.theme.AccentAmber
import com.puneet.soundbox.phone.ui.theme.AccentBlue
import com.puneet.soundbox.phone.ui.theme.AccentGreen
import com.puneet.soundbox.phone.ui.theme.AccentRed
import com.puneet.soundbox.phone.ui.theme.AmberSurface
import com.puneet.soundbox.phone.ui.theme.BlueSurface
import com.puneet.soundbox.phone.ui.theme.DarkBgPrimary
import com.puneet.soundbox.phone.ui.theme.DarkBorder
import com.puneet.soundbox.phone.ui.theme.DarkSurface
import com.puneet.soundbox.phone.ui.theme.DarkSurfaceElevated
import com.puneet.soundbox.phone.ui.theme.GreenSurface
import com.puneet.soundbox.phone.ui.theme.RedSurface
import com.puneet.soundbox.phone.ui.theme.TextPrimary
import com.puneet.soundbox.phone.ui.theme.TextSecondary
import com.puneet.soundbox.phone.ui.theme.TextTertiary
import com.puneet.soundbox.shared.models.VerificationStatus
import com.puneet.soundbox.shared.utilities.CurrencyUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class StatusStyle(
    val bg: Color, val fg: Color, val label: String, val icon: ImageVector
)

private fun statusStyle(status: VerificationStatus): StatusStyle = when (status) {
    VerificationStatus.VERIFIED  -> StatusStyle(GreenSurface, AccentGreen, "Verified", Icons.Default.Check)
    VerificationStatus.UNVERIFIED -> StatusStyle(AmberSurface, AccentAmber, "Unverified Alert", Icons.Default.Warning)
    VerificationStatus.PENDING   -> StatusStyle(BlueSurface, AccentBlue, "Pending", Icons.Default.HourglassEmpty)
    VerificationStatus.DUPLICATE -> StatusStyle(DarkSurfaceElevated, TextSecondary, "Duplicate", Icons.Default.Close)
    VerificationStatus.REJECTED  -> StatusStyle(RedSurface, AccentRed, "Rejected", Icons.Default.Close)
}

@Composable
fun StatusChip(status: VerificationStatus, modifier: Modifier = Modifier) {
    val s = statusStyle(status)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(s.bg)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = s.icon, contentDescription = null, tint = s.fg, modifier = Modifier.size(12.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = s.label, color = s.fg, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun FinancialStatCard(
    title: String,
    amountOrCount: String,
    subtitle: String,
    accentColor: Color = AccentGreen,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = CardDefaults.outlinedCardBorder()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = amountOrCount, style = MaterialTheme.typography.headlineLarge, color = accentColor, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = TextTertiary)
        }
    }
}

@Composable
fun TransactionRowItem(
    sourceName: String,
    senderName: String?,
    amount: Double,
    timestamp: Long,
    status: VerificationStatus,
    isDemo: Boolean = false,
    onClick: () -> Unit = {}
) {
    val timeFormatted = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(timestamp))

    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = CardDefaults.outlinedCardBorder()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier.size(44.dp).clip(CircleShape)
                        .background(DarkSurfaceElevated).border(1.dp, DarkBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = sourceName.take(2).uppercase(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = AccentBlue)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = senderName ?: sourceName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                        if (isDemo) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(AmberSurface).padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text(text = "DEMO", color = AccentAmber, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(text = "$sourceName • $timeFormatted", style = MaterialTheme.typography.bodyMedium, color = TextTertiary)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(text = "+${CurrencyUtils.formatINR(amount)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = AccentGreen)
                Spacer(modifier = Modifier.height(4.dp))
                StatusChip(status = status)
            }
        }
    }
}

@Composable
fun QuickActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
        border = CardDefaults.outlinedCardBorder()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = AccentBlue, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = label, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
        }
    }
}

@Composable
fun PermissionItemCard(
    title: String,
    reason: String,
    dataAccessed: String,
    isGranted: Boolean,
    onEnableClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = CardDefaults.outlinedCardBorder()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                if (isGranted) {
                    Box(
                        modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(GreenSurface).padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("Active", color = AccentGreen, style = MaterialTheme.typography.labelSmall)
                    }
                } else {
                    Button(
                        onClick = onEnableClick,
                        colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Enable", color = TextPrimary, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = reason, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = "Data accessed: $dataAccessed", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
        }
    }
}
