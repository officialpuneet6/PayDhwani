package com.puneet.soundbox.phone.ui.screens

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.puneet.soundbox.shared.networking.SupabaseClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.zxing.integration.android.IntentIntegrator
import com.puneet.soundbox.phone.database.PairingEntity
import com.puneet.soundbox.phone.networking.ConnectionStatus
import com.puneet.soundbox.phone.services.PhoneConnectionService
import com.puneet.soundbox.phone.ui.theme.AccentAmber
import com.puneet.soundbox.phone.ui.theme.AccentBlue
import com.puneet.soundbox.phone.ui.theme.AccentGreen
import com.puneet.soundbox.phone.ui.theme.AccentRed
import com.puneet.soundbox.phone.ui.theme.DarkBgPrimary
import com.puneet.soundbox.phone.ui.theme.DarkBorder
import com.puneet.soundbox.phone.ui.theme.DarkSurface
import com.puneet.soundbox.phone.ui.theme.DarkSurfaceElevated
import com.puneet.soundbox.phone.ui.theme.TextPrimary
import com.puneet.soundbox.phone.ui.theme.TextSecondary
import com.puneet.soundbox.phone.ui.theme.TextTertiary
import com.puneet.soundbox.shared.protocol.PairingPayload
import kotlinx.coroutines.flow.StateFlow

@Composable
fun TvPairingScreen(
    activePairingFlow: StateFlow<PairingEntity?>,
    isTvConnectedFlow: StateFlow<Boolean>,
    onSavePairing: (ip: String, port: Int, token: String, tvName: String) -> Unit,
    onDisconnect: () -> Unit,
    onBackClick: () -> Unit
) {
    val activePairing by activePairingFlow.collectAsState()
    val isConnected by isTvConnectedFlow.collectAsState()
    val connectionStatus by PhoneConnectionService.connectionStatusFlow.collectAsState()
    val isSupabaseActive by PhoneConnectionService.isSupabaseActiveFlow.collectAsState()
    val isCloudRelayActive by PhoneConnectionService.isCloudRelayActiveFlow.collectAsState()
    val scope = rememberCoroutineScope()

    var manualIp by remember { mutableStateOf("") }
    var manualPort by remember { mutableStateOf("8088") }
    var manualToken by remember { mutableStateOf("") }
    var manualTvName by remember { mutableStateOf("Android TV") }
    var isAutoPairing by remember { mutableStateOf(false) }
    var autoPairMessage by remember { mutableStateOf<String?>(null) }

    // Pre-fill from active pairing if available
    val currentPairing = activePairing
    if (currentPairing != null) {
        remember(currentPairing.pairingId) {
            manualIp = currentPairing.ipAddress
            manualPort = currentPairing.port.toString()
            manualToken = currentPairing.pairingToken
            manualTvName = currentPairing.tvDeviceName
            true
        }
    }

    val context = LocalContext.current

    // QR Code scanner launcher
    val qrScanLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val scanResult = IntentIntegrator.parseActivityResult(result.resultCode, result.data)
            val qrContent = scanResult?.contents
            if (!qrContent.isNullOrBlank()) {
                val payload = PairingPayload.fromQrString(qrContent)
                if (payload != null) {
                    // Auto-fill and auto-connect
                    manualIp = payload.ipAddress
                    manualPort = payload.port.toString()
                    manualToken = payload.pairingToken
                    manualTvName = payload.tvDeviceName
                    onSavePairing(payload.ipAddress, payload.port, payload.pairingToken, payload.tvDeviceName)
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBgPrimary)
            .padding(horizontal = 20.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(modifier = Modifier.height(20.dp))

        // Header
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBackClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = TextPrimary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "TV Pairing & Link",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Live Connection Status Card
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
                        // Status indicator dot
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(DarkSurfaceElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                connectionStatus == ConnectionStatus.AUTHENTICATED -> Icon(
                                    imageVector = Icons.Default.Wifi,
                                    contentDescription = null,
                                    tint = AccentGreen
                                )
                                isSupabaseActive || isCloudRelayActive -> Icon(
                                    imageVector = Icons.Default.CloudDone,
                                    contentDescription = null,
                                    tint = AccentGreen
                                )
                                connectionStatus == ConnectionStatus.CONNECTING || connectionStatus == ConnectionStatus.CONNECTED -> CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = AccentAmber,
                                    strokeWidth = 2.dp
                                )
                                connectionStatus == ConnectionStatus.FAILED && currentPairing != null -> Icon(
                                    imageVector = Icons.Default.WifiOff,
                                    contentDescription = null,
                                    tint = AccentAmber
                                )
                                else -> Icon(
                                    imageVector = Icons.Default.LinkOff,
                                    contentDescription = null,
                                    tint = TextTertiary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = currentPairing?.tvDeviceName ?: "No TV Paired",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary
                            )
                            Text(
                                text = when {
                                    connectionStatus == ConnectionStatus.AUTHENTICATED && isSupabaseActive -> "Connected (Local Wi-Fi + Supabase Cloud)"
                                    connectionStatus == ConnectionStatus.AUTHENTICATED -> "Connected via Local Wi-Fi"
                                    isSupabaseActive -> "Connected via Supabase Cloud (4G/5G)"
                                    isCloudRelayActive -> "Connected via Cloud Relay (4G/5G)"
                                    connectionStatus == ConnectionStatus.CONNECTING -> "Connecting..."
                                    connectionStatus == ConnectionStatus.CONNECTED -> "Authenticating..."
                                    currentPairing != null -> "Reconnecting..."
                                    else -> "Not Configured"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    isConnected -> AccentGreen
                                    currentPairing != null -> AccentAmber
                                    else -> TextTertiary
                                }
                            )
                        }
                    }

                    if (currentPairing != null) {
                        OutlinedButton(
                            onClick = onDisconnect,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Unpair", color = AccentRed, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                if (currentPairing != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Address: ws://${currentPairing?.ipAddress}:${currentPairing?.port}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Text(
                        text = "Token: ${currentPairing?.pairingToken?.take(4)}••••",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // 1-Tap Auto-Pair via Supabase Cloud
        Button(
            onClick = {
                isAutoPairing = true
                autoPairMessage = null
                scope.launch {
                    val session = withContext(Dispatchers.IO) {
                        SupabaseClient.getInstance().fetchLatestActivePairingSession()
                    }
                    isAutoPairing = false
                    if (session != null) {
                        manualIp = session.target_ip.orEmpty()
                        manualPort = session.target_port.toString()
                        manualToken = session.pairing_token
                        manualTvName = session.target_device_name
                        onSavePairing(
                            manualIp,
                            session.target_port,
                            session.pairing_token,
                            session.target_device_name
                        )
                        autoPairMessage = "Auto-paired with ${session.target_device_name}"
                    } else {
                        autoPairMessage = "No pending TV found. Open PayDhwani TV and scan QR or enter code."
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
            shape = RoundedCornerShape(12.dp),
            enabled = !isAutoPairing
        ) {
            if (isAutoPairing) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = DarkBgPrimary, strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Text("Searching for Active TV...", color = DarkBgPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            } else {
                Icon(imageVector = Icons.Default.AutoFixHigh, contentDescription = null, tint = DarkBgPrimary, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text("Auto-Pair Active TV", color = DarkBgPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
        }

        if (!autoPairMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = autoPairMessage.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // QR Scan Button
        Button(
            onClick = {
                val activity = context as? Activity
                if (activity != null) {
                    val integrator = IntentIntegrator(activity)
                    integrator.setDesiredBarcodeFormats(IntentIntegrator.QR_CODE)
                    integrator.setPrompt("Scan QR Code shown on TV")
                    integrator.setBeepEnabled(true)
                    integrator.setOrientationLocked(true)
                    qrScanLauncher.launch(integrator.createScanIntent())
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.QrCodeScanner,
                contentDescription = null,
                tint = TextPrimary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Scan TV QR Code",
                color = TextPrimary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Divider text
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f).height(1.dp).background(DarkBorder))
            Text(
                text = "  OR ENTER MANUALLY  ",
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary
            )
            Box(modifier = Modifier.weight(1f).height(1.dp).background(DarkBorder))
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Open PayDhwani on your Android TV to view its local IP, port and pairing code.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = manualTvName,
            onValueChange = { manualTvName = it },
            label = { Text("TV Device Label") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AccentGreen,
                unfocusedBorderColor = DarkBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            )
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = manualIp,
            onValueChange = { manualIp = it },
            label = { Text("Android TV Local IP Address") },
            placeholder = { Text("e.g. 192.168.1.100") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AccentGreen,
                unfocusedBorderColor = DarkBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            )
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = manualPort,
                onValueChange = { manualPort = it },
                label = { Text("Port") },
                modifier = Modifier.weight(1f),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AccentGreen,
                    unfocusedBorderColor = DarkBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )

            OutlinedTextField(
                value = manualToken,
                onValueChange = { manualToken = it },
                label = { Text("Pairing Token") },
                placeholder = { Text("e.g. A9B2X7") },
                modifier = Modifier.weight(1.5f),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AccentGreen,
                    unfocusedBorderColor = DarkBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                val cleanToken = manualToken.trim().uppercase()
                val portInt = manualPort.toIntOrNull() ?: 8088
                if (cleanToken.isNotBlank()) {
                    scope.launch {
                        val resolvedSession = if (manualIp.isBlank()) {
                            withContext(Dispatchers.IO) {
                                SupabaseClient.getInstance().fetchPairingSession(cleanToken)
                            }
                        } else null
                        val finalIp = resolvedSession?.target_ip ?: manualIp.trim()
                        val finalPort = resolvedSession?.target_port ?: portInt
                        val finalName = resolvedSession?.target_device_name ?: manualTvName.trim().ifBlank { "PayDhwani TV" }
                        manualIp = finalIp
                        manualTvName = finalName
                        onSavePairing(finalIp, finalPort, cleanToken, finalName)
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
            shape = RoundedCornerShape(12.dp),
            enabled = manualToken.isNotBlank()
        ) {
            Text(
                text = "Connect & Save Pairing",
                color = DarkBgPrimary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}
