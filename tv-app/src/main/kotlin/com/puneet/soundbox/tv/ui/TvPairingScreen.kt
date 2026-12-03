package com.puneet.soundbox.tv.ui

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.puneet.soundbox.shared.protocol.PairingPayload
import com.puneet.soundbox.tv.networking.TvServerService
import com.puneet.soundbox.tv.pairing.QrCodeGenerator

@Composable
fun TvPairingScreen(
    onBackClick: () -> Unit
) {
    val serverIp by TvServerService.serverIpFlow.collectAsState()
    val serverPort by TvServerService.serverPortFlow.collectAsState()
    val connectedClients by TvServerService.connectedClientCountFlow.collectAsState()
    val phoneName by TvServerService.connectedPhoneNameFlow.collectAsState()
    val token = TvServerService.currentPairingToken

    val pairingPayload = remember(serverIp, serverPort, token) {
        PairingPayload(
            tvDeviceId = "tv_${android.os.Build.MODEL.replace(" ", "_")}",
            tvDeviceName = "${android.os.Build.MANUFACTURER} Android TV",
            ipAddress = serverIp,
            port = serverPort,
            pairingToken = token,
            expiresAt = System.currentTimeMillis() + 86400_000L
        )
    }

    val qrBitmap = remember(pairingPayload) {
        QrCodeGenerator.generateQrBitmap(pairingPayload.toQrString(), 420)
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(TvBg)
            .padding(32.dp),
        horizontalArrangement = Arrangement.spacedBy(40.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left Side: Large QR Code
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(androidx.compose.ui.graphics.Color.White)
                    .border(4.dp, TvGreen, RoundedCornerShape(20.dp))
                    .padding(16.dp)
            ) {
                if (qrBitmap != null) {
                    Image(
                        bitmap = qrBitmap.asImageBitmap(),
                        contentDescription = "Pairing QR Code",
                        modifier = Modifier.size(260.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Scan with PayDhwani Phone App",
                fontSize = 14.sp,
                color = TvTextSecondary
            )
        }

        // Right Side: Manual Credentials and Instructions
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Pair Android TV",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = TvTextPrimary
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Pair once to connect this TV globally to your phone. Open PayDhwani on your phone and scan this QR code or enter credentials manually. Works anywhere over Wi-Fi or Mobile Data via Supabase Cloud.",
                fontSize = 15.sp,
                color = TvTextSecondary,
                lineHeight = 22.sp
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Credentials Card
            TvFocusableCard(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("TV Local Address:", fontSize = 14.sp, color = TvTextSecondary)
                        Text("ws://$serverIp:$serverPort", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TvGreen)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Pairing Code:", fontSize = 14.sp, color = TvTextSecondary)
                        Text(token, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TvBlue, letterSpacing = 2.sp)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Connection State:", fontSize = 14.sp, color = TvTextSecondary)
                        Text(
                            text = if (connectedClients > 0) "Connected ($phoneName)" else "Awaiting Link...",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (connectedClients > 0) TvGreen else TvAmber
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            TvFocusableCard(
                onClick = onBackClick,
                modifier = Modifier.width(220.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = TvTextPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Back to Dashboard", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TvTextPrimary)
                }
            }
        }
    }
}

