package com.puneet.soundbox.phone.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.puneet.soundbox.phone.database.DetectionSourceEntity
import com.puneet.soundbox.phone.ui.theme.AccentAmber
import com.puneet.soundbox.phone.ui.theme.AccentBlue
import com.puneet.soundbox.phone.ui.theme.AccentGreen
import com.puneet.soundbox.phone.ui.theme.DarkBgPrimary
import com.puneet.soundbox.phone.ui.theme.DarkBorder
import com.puneet.soundbox.phone.ui.theme.DarkSurface
import com.puneet.soundbox.phone.ui.theme.DarkSurfaceElevated
import com.puneet.soundbox.phone.ui.theme.GreenSurface
import com.puneet.soundbox.phone.ui.theme.TextPrimary
import com.puneet.soundbox.phone.ui.theme.TextSecondary
import com.puneet.soundbox.phone.ui.theme.TextTertiary
import kotlinx.coroutines.flow.StateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PaymentSourcesScreen(
    sourcesFlow: StateFlow<List<DetectionSourceEntity>>,
    onToggleSource: (sourceId: String, isEnabled: Boolean) -> Unit,
    onBackClick: () -> Unit
) {
    val sources by sourcesFlow.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBgPrimary)
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(20.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = TextPrimary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Payment Sources",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Configure which applications and financial feeds PayDhwani monitors. Sources operate with strict zero-credential isolation.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )

        Spacer(modifier = Modifier.height(20.dp))

        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(sources) { source ->
                PaymentSourceDetailCard(
                    source = source,
                    onToggle = { isEnabled -> onToggleSource(source.sourceId, isEnabled) }
                )
            }
            item {
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
fun PaymentSourceDetailCard(
    source: DetectionSourceEntity,
    onToggle: (Boolean) -> Unit
) {
    val lastEventStr = if (source.lastEventTimestamp != null) {
        val dt = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(source.lastEventTimestamp))
        "Last detected: $dt"
    } else {
        "No payments detected yet"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(DarkSurfaceElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = source.displayName.take(2).uppercase(),
                            color = AccentBlue,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = source.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(if (source.isPermissionGranted) AccentGreen else AccentAmber)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (source.isPermissionGranted) "Active & Permitted" else "Requires Setup / Not Detected",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (source.isPermissionGranted) AccentGreen else AccentAmber
                            )
                        }
                    }
                }

                Switch(
                    checked = source.isEnabled,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = TextPrimary,
                        checkedTrackColor = AccentGreen,
                        uncheckedTrackColor = DarkSurfaceElevated
                    )
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "$lastEventStr • ${source.totalEventsDetected} total recorded",
                style = MaterialTheme.typography.bodyMedium,
                color = TextTertiary
            )
        }
    }
}

