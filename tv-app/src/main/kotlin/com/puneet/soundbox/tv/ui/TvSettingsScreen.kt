package com.puneet.soundbox.tv.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.puneet.soundbox.shared.models.OverlayPosition
import com.puneet.soundbox.tv.networking.TvServerService

@Composable
fun TvSettingsScreen(
    onBackClick: () -> Unit,
    onNavigateToUpdateCenter: () -> Unit = {}
) {
    val context = LocalContext.current
    val config by TvServerService.currentConfigFlow.collectAsState()

    val canDrawOverlays = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        Settings.canDrawOverlays(context)
    } else true

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TvBg)
            .padding(32.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TvFocusableCard(onClick = onBackClick) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = TvTextPrimary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Dashboard", fontSize = 14.sp, color = TvTextPrimary)
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = "TV SoundBox Settings",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = TvTextPrimary
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Overlay Position
            item {
                TvFocusableCard(
                    onClick = {
                        val nextPos = when (config.overlayPosition) {
                            OverlayPosition.TOP_RIGHT -> OverlayPosition.TOP_LEFT
                            OverlayPosition.TOP_LEFT -> OverlayPosition.BOTTOM_RIGHT
                            OverlayPosition.BOTTOM_RIGHT -> OverlayPosition.BOTTOM_LEFT
                            OverlayPosition.BOTTOM_LEFT -> OverlayPosition.TOP_RIGHT
                        }
                        TvServerService.updateConfig(config.copy(overlayPosition = nextPos))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Floating Popup Screen Position", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TvTextPrimary)
                            Text("Where the payment alert card renders over other TV apps", fontSize = 13.sp, color = TvTextSecondary)
                        }
                        Text(config.overlayPosition.name.replace("_", " "), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TvGreen)
                    }
                }
            }

            // Overlay Duration
            item {
                TvFocusableCard(
                    onClick = {
                        val nextDuration = when (config.popupDurationSeconds) {
                            5 -> 7
                            7 -> 10
                            else -> 5
                        }
                        TvServerService.updateConfig(config.copy(popupDurationSeconds = nextDuration))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Popup Auto-Dismiss Duration", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TvTextPrimary)
                            Text("Seconds the payment card stays on screen before fading", fontSize = 13.sp, color = TvTextSecondary)
                        }
                        Text("${config.popupDurationSeconds} Seconds", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TvGreen)
                    }
                }
            }

            // Hindi Voice Announcement Toggle
            item {
                TvFocusableCard(
                    onClick = {
                        TvServerService.updateConfig(config.copy(voiceEnabled = !config.voiceEnabled))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Hindi Voice Announcement (TTS)", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TvTextPrimary)
                            Text("Speak 'Dhanyavaad! Aapko [amount] rupaye prapt hue hain'", fontSize = 13.sp, color = TvTextSecondary)
                        }
                        Text(if (config.voiceEnabled) "ENABLED" else "DISABLED", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = if (config.voiceEnabled) TvGreen else TvAmber)
                    }
                }
            }

            // Sound Effects Chime Toggle
            item {
                TvFocusableCard(
                    onClick = {
                        TvServerService.updateConfig(config.copy(soundEffectsEnabled = !config.soundEffectsEnabled))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Audio Chime Effects", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TvTextPrimary)
                            Text("Crisp pleasant sonification chime preceding voice alert", fontSize = 13.sp, color = TvTextSecondary)
                        }
                        Text(if (config.soundEffectsEnabled) "ENABLED" else "DISABLED", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = if (config.soundEffectsEnabled) TvGreen else TvAmber)
                    }
                }
            }

            // Overlay Permission Check
            item {
                TvFocusableCard(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !canDrawOverlays) {
                            try {
                                val intent = Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:${context.packageName}")
                                )
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                try {
                                    val appIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    }
                                    context.startActivity(appIntent)
                                } catch (ignored: Exception) {}
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Display Over Other Apps Permission", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TvTextPrimary)
                            Text("Required for floating popup cards while watching YouTube or TV channels", fontSize = 13.sp, color = TvTextSecondary)
                        }
                        Text(if (canDrawOverlays) "GRANTED" else "NEEDS PERMISSION", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = if (canDrawOverlays) TvGreen else TvAmber)
                    }
                }
            }

            // Check for Updates (GitHub Releases)
            item {
                TvFocusableCard(
                    onClick = onNavigateToUpdateCenter,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Check for Updates", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TvTextPrimary)
                            Text("Download and install latest PayDhwani TV APK directly from GitHub Releases", fontSize = 13.sp, color = TvTextSecondary)
                        }
                        Text("CHECK →", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TvBlue)
                    }
                }
            }

            // Creator Attribution
            item {
                TvFocusableCard(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Text("PayDhwani TV Ecosystem", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TvTextPrimary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Every Payment. One Smart Dhwani.", fontSize = 13.sp, color = TvTextSecondary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Created and Designed by Puneet Rajput", fontSize = 14.sp, color = TvGreen)
                        Text("Version 1.0.0 (Production Architecture - Supabase Cloud)", fontSize = 12.sp, color = TvTextSecondary)
                    }
                }
            }
        }
    }
}

