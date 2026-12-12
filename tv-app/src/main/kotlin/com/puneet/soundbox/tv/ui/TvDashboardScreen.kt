package com.puneet.soundbox.tv.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.puneet.soundbox.shared.models.EvidenceType
import com.puneet.soundbox.shared.models.PaymentEvent
import com.puneet.soundbox.shared.models.PaymentSource
import com.puneet.soundbox.shared.models.VerificationStatus
import com.puneet.soundbox.shared.utilities.CurrencyUtils
import com.puneet.soundbox.tv.networking.TvServerService
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@Composable
fun TvDashboardScreen(
    onNavigateToPairing: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val serverIp by TvServerService.serverIpFlow.collectAsState()
    val serverPort by TvServerService.serverPortFlow.collectAsState()
    val connectedClients by TvServerService.connectedClientCountFlow.collectAsState()
    val phoneName by TvServerService.connectedPhoneNameFlow.collectAsState()
    val isSupabaseOnline by TvServerService.isSupabaseOnlineFlow.collectAsState()
    val isCloudRelayOnline by TvServerService.isCloudRelayOnlineFlow.collectAsState()
    val recentEvents by TvServerService.recentEventsFlow.collectAsState()

    fun checkOverlay(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                Settings.canDrawOverlays(context)
            } catch (_: Exception) {
                false
            }
        } else true
    }

    var canDrawOverlays by remember { mutableStateOf(checkOverlay()) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canDrawOverlays = checkOverlay()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun safeOpenOverlaySettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val intents = listOf(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")),
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION),
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")),
                Intent(Settings.ACTION_SETTINGS)
            )
            for (intent in intents) {
                try {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                    return
                } catch (_: Exception) {}
            }
        }
    }

    val totalVerifiedAmount = recentEvents.filter { it.verificationStatus == VerificationStatus.VERIFIED && !it.isDemo }.sumOf { it.amount }
    val isConnected = connectedClients > 0

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(TvBg)
            .padding(28.dp),
        horizontalArrangement = Arrangement.spacedBy(28.dp)
    ) {
        // Left Column: Branding, Status Cards & Remote Control Actions
        Column(
            modifier = Modifier
                .weight(1.1f)
                .fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                // Header
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(TvSurfaceFocused),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tv,
                            contentDescription = null,
                            tint = TvGreen,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column {
                        Text(
                            text = "PayDhwani TV",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TvTextPrimary
                        )
                        Text(
                            text = "Every Payment. One Smart Dhwani",
                            fontSize = 13.sp,
                            color = TvGreen
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Overlay Status Card (Always safe to click, never crashes)
                TvFocusableCard(
                    onClick = { safeOpenOverlaySettings() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (canDrawOverlays) Icons.Default.CheckCircle else Icons.Default.Visibility,
                            contentDescription = null,
                            tint = if (canDrawOverlays) TvGreen else TvBlue,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (canDrawOverlays) "Floating Overlays Active" else "Floating Popups: Translucent Mode",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (canDrawOverlays) TvGreen else TvTextPrimary
                            )
                            Text(
                                text = "Payment alerts appear over YouTube, Netflix, Hotstar and TV apps",
                                fontSize = 11.sp,
                                color = TvTextSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Connection Status Card
                TvFocusableCard(onClick = onNavigateToPairing, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(if (isConnected || isSupabaseOnline || isCloudRelayOnline) TvGreen else TvAmber)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = when {
                                        isConnected && isSupabaseOnline -> "Connected (Wi-Fi + Supabase Cloud)"
                                        isConnected -> "Companion Connected (LAN)"
                                        isSupabaseOnline -> "Supabase Cloud Active (4G/5G Ready)"
                                        isCloudRelayOnline -> "Cloud Relay Active (4G/5G Ready)"
                                        else -> "Awaiting Companion Phone"
                                    },
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TvTextPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isConnected) phoneName else "Local IP: $serverIp:$serverPort  |  Code: ${TvServerService.currentPairingToken}",
                                fontSize = 12.sp,
                                color = TvTextSecondary
                            )
                        }

                        Text(
                            text = "Pairing QR",
                            fontSize = 13.sp,
                            color = TvBlue,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Statistics Card
                TvFocusableCard(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Text(
                            text = "Today's Verified Credits",
                            fontSize = 13.sp,
                            color = TvTextSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = CurrencyUtils.formatINR(totalVerifiedAmount),
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = TvGreen
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${recentEvents.size} payment alerts processed today",
                            fontSize = 12.sp,
                            color = TvTextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Sponsored Partner Strip
                TvFocusableCard(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "POWERED BY",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TvTextSecondary
                            )
                            Text(
                                text = "Jack To Jeans Garments",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TvTextPrimary
                            )
                        }
                        Text(
                            text = "Aap Ke Aapne Dukan",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = TvGreen
                        )
                    }
                }
            }

            // Quick D-Pad Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                TvFocusableCard(
                    onClick = onNavigateToPairing,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.QrCode, contentDescription = null, tint = TvBlue)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Pairing QR", color = TvTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                TvFocusableCard(
                    onClick = {
                        val demoEvent = PaymentEvent(
                            eventId = "tv_demo_${UUID.randomUUID().toString().take(6)}",
                            source = PaymentSource.PHONEPE,
                            amount = 500.0,
                            currency = "INR",
                            transactionReference = "DEMO${(100000..999999).random()}",
                            senderDisplayName = "Rohan Sharma (Demo)",
                            evidenceType = EvidenceType.MANUAL_TEST_EVENT,
                            verificationStatus = VerificationStatus.VERIFIED,
                            confidence = 1.0f,
                            rawEventHash = "tv_demo_hash",
                            isDemo = true
                        )
                        TvServerService.triggerTestPayment(demoEvent)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.PlayCircleOutline, contentDescription = null, tint = TvGreen)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Test Demo", color = TvTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                TvFocusableCard(
                    onClick = onNavigateToSettings,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Settings, contentDescription = null, tint = TvTextSecondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Settings", color = TvTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Right Column: Live Recent Transactions List
        Column(
            modifier = Modifier
                .weight(1.3f)
                .fillMaxSize()
        ) {
            Text(
                text = "Live Payment Feed",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TvTextPrimary
            )
            Spacer(modifier = Modifier.height(14.dp))

            if (recentEvents.isEmpty()) {
                TvFocusableCard(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No Payment Alerts Yet",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TvTextPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "When UPI payments are received on your phone, instant alerts with Hindi speech and floating popup cards will appear here.",
                            fontSize = 12.sp,
                            color = TvTextSecondary,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(recentEvents.take(15)) { event ->
                        TvFocusableCard(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(TvSurfaceFocused),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = event.source.displayName.take(1),
                                            color = TvGreen,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(14.dp))

                                    Column {
                                        Text(
                                            text = event.senderDisplayName ?: event.source.displayName,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TvTextPrimary
                                        )
                                        Text(
                                            text = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(event.timestamp)) +
                                                    " • " + event.source.displayName +
                                                    if (!event.transactionReference.isNullOrBlank()) " • Ref: ${event.transactionReference}" else "",
                                            fontSize = 11.sp,
                                            color = TvTextSecondary
                                        )
                                    }
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = CurrencyUtils.formatINR(event.amount),
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (event.verificationStatus == VerificationStatus.VERIFIED) TvGreen else TvAmber
                                    )
                                    if (event.isDemo) {
                                        Text(
                                            text = "DEMO",
                                            fontSize = 10.sp,
                                            color = TvAmber,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
