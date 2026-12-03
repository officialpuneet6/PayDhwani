package com.puneet.soundbox.phone.ui.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

// Screen 8: Automation Settings
@Composable
fun AutomationSettingsScreen(
    onBackClick: () -> Unit,
    onNavigateToSoundVoice: () -> Unit = {},
    onNavigateToPrivacy: () -> Unit = {},
    onNavigateToUpdateCenter: () -> Unit = {},
    onNavigateToAbout: () -> Unit = {}
) {
    var autoDetectionEnabled by remember { mutableStateOf(true) }
    var autoTvAnnouncement by remember { mutableStateOf(true) }
    var autoReconnect by remember { mutableStateOf(true) }
    var duplicateDetectionEnabled by remember { mutableStateOf(true) }
    var notificationMonitoring by remember { mutableStateOf(true) }
    var smsMonitoring by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBgPrimary)
            .padding(horizontal = 20.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(modifier = Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBackClick) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text("Settings & Automation", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = TextPrimary)
        }

        Spacer(modifier = Modifier.height(20.dp))

        SettingToggleCard("Automatic Detection Engine", "Listens for payment notifications in real time", autoDetectionEnabled) { autoDetectionEnabled = it }
        Spacer(modifier = Modifier.height(10.dp))
        SettingToggleCard("Broadcast to Android TV", "Automatically dispatch verified events to paired TV overlay", autoTvAnnouncement) { autoTvAnnouncement = it }
        Spacer(modifier = Modifier.height(10.dp))
        SettingToggleCard("Auto Reconnect", "Automatically recover WebSocket & Cloud links", autoReconnect) { autoReconnect = it }
        Spacer(modifier = Modifier.height(10.dp))
        SettingToggleCard("Duplicate Prevention", "5-minute sliding window filter preventing duplicate announcements", duplicateDetectionEnabled) { duplicateDetectionEnabled = it }
        Spacer(modifier = Modifier.height(10.dp))
        SettingToggleCard("UPI Notification Listener", "Monitor PhonePe, Google Pay, Paytm, and BHIM", notificationMonitoring) { notificationMonitoring = it }
        Spacer(modifier = Modifier.height(10.dp))
        SettingToggleCard("Bank SMS Credit Reader", "Parse official bank credit SMS alerts", smsMonitoring) { smsMonitoring = it }

        Spacer(modifier = Modifier.height(24.dp))
        Text("Navigation & Preferences", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
        Spacer(modifier = Modifier.height(12.dp))

        // Sound & Voice Card
        Card(
            modifier = Modifier.fillMaxWidth().clickable { onNavigateToSoundVoice() },
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Sound & Voice Announcements", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Text("Hindi TTS, pitch, speed, and sound effects", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
                Text("→", color = AccentGreen, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Check for Updates Card
        Card(
            modifier = Modifier.fillMaxWidth().clickable { onNavigateToUpdateCenter() },
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Check for Updates", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Text("GitHub Releases automatic APK updater", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
                Text("UPDATE →", color = AccentBlue, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Privacy & Security Card
        Card(
            modifier = Modifier.fillMaxWidth().clickable { onNavigateToPrivacy() },
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Privacy & Security", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Text("Zero-credential isolation, clear local data", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
                Text("→", color = AccentGreen, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // About Card
        Card(
            modifier = Modifier.fillMaxWidth().clickable { onNavigateToAbout() },
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("About PayDhwani", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Text("Version, architecture, creator attribution", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
                Text("→", color = AccentGreen, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

// Screen 9: Sound and Voice Settings
@Composable
fun SoundVoiceSettingsScreen(
    onTestVoice: (language: String, speed: Float, pitch: Float) -> Unit,
    onBackClick: () -> Unit
) {
    var selectedLanguage by remember { mutableStateOf("hi") } // "hi" or "en"
    var speechSpeed by remember { mutableFloatStateOf(1.0f) }
    var speechPitch by remember { mutableFloatStateOf(1.0f) }
    var masterVolume by remember { mutableFloatStateOf(1.0f) }
    var soundEffectsEnabled by remember { mutableStateOf(true) }
    var voiceAnnouncementEnabled by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBgPrimary)
            .padding(horizontal = 20.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(modifier = Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBackClick) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text("Sound & Voice Announcements", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = TextPrimary)
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Language Selection
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Announcement Language", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf("hi" to "Hindi (हिन्दी)", "en" to "English (India)").forEach { (code, name) ->
                        val isSelected = selectedLanguage == code
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) AccentGreen else DarkSurfaceElevated)
                                .clickable { selectedLanguage = code }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(name, color = if (isSelected) DarkBgPrimary else TextPrimary, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Speech Sliders
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Voice Pitch & Speed", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                Spacer(modifier = Modifier.height(16.dp))

                Text("Speech Rate: ${String.format("%.1fx", speechSpeed)}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                Slider(
                    value = speechSpeed,
                    onValueChange = { speechSpeed = it },
                    valueRange = 0.7f..1.5f,
                    colors = SliderDefaults.colors(thumbColor = AccentGreen, activeTrackColor = AccentGreen)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text("Speech Pitch: ${String.format("%.1fx", speechPitch)}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                Slider(
                    value = speechPitch,
                    onValueChange = { speechPitch = it },
                    valueRange = 0.8f..1.4f,
                    colors = SliderDefaults.colors(thumbColor = AccentGreen, activeTrackColor = AccentGreen)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text("Announcement Volume: ${(masterVolume * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                Slider(
                    value = masterVolume,
                    onValueChange = { masterVolume = it },
                    valueRange = 0.1f..1.0f,
                    colors = SliderDefaults.colors(thumbColor = AccentGreen, activeTrackColor = AccentGreen)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        SettingToggleCard("Sound Effects (Chime)", "Play audio chime before voice announcement", soundEffectsEnabled) { soundEffectsEnabled = it }
        Spacer(modifier = Modifier.height(10.dp))
        SettingToggleCard("Voice Announcement", "Speak payment amount aloud in selected language", voiceAnnouncementEnabled) { voiceAnnouncementEnabled = it }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = { onTestVoice(selectedLanguage, speechSpeed, speechPitch) },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = DarkBgPrimary)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Test Announcement Now", color = DarkBgPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

// Screen 10: Privacy and Security
@Composable
fun PrivacySecurityScreen(
    onClearData: () -> Unit,
    onBackClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBgPrimary)
            .padding(horizontal = 20.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(modifier = Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBackClick) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text("Privacy & Security", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = TextPrimary)
        }

        Spacer(modifier = Modifier.height(20.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = AccentGreen)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Zero-Knowledge Security Architecture", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "• Never collects or asks for UPI PIN, bank passwords, or debit/credit card CVV.\n" +
                           "• Never uploads personal chat messages or financial records to external cloud servers.\n" +
                           "• Communication between Phone and Android TV occurs strictly over your private local Wi-Fi.\n" +
                           "• All transaction entries can be permanently erased by the user at any time.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    lineHeight = 22.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Local Storage Controls", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Permanently delete all stored local payment events, logs, and pairing tokens from this device.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onClearData,
                    colors = ButtonDefaults.buttonColors(containerColor = AccentRed),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = TextPrimary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Clear Local History & Logs", color = TextPrimary)
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

// Screen 11: About Screen
@Composable
fun AboutScreen(
    onBackClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBgPrimary)
            .padding(horizontal = 20.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackClick) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text("About PayDhwani", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = TextPrimary)
        }

        Spacer(modifier = Modifier.height(36.dp))

        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(DarkSurfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(44.dp))
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text("PAYDHVANI", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, color = TextPrimary)
        Spacer(modifier = Modifier.height(6.dp))
        Text("Every Payment. One Smart Dhwani.", style = MaterialTheme.typography.titleMedium, color = AccentGreen)

        Spacer(modifier = Modifier.height(24.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Product Architecture Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                Text("Product Creator: Puneet Rajput", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                Text("Version: 1.0.0 (Production Architecture)", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                Text("Ecosystem: Android Phone Companion APK + Android TV APK + Supabase Cloud", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                Text("Cloud Backend: Supabase Realtime & PostgreSQL (cross-network 4G/5G/Wi-Fi)", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                Text("In-App Updater: GitHub Releases direct package installer", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                Text("Protocols: Supabase Realtime Phoenix Channels + Local WebSocket, sliding-window duplicate detection, Hindi TTS synthesis", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
        }

        Spacer(modifier = Modifier.height(48.dp))

        Text("Created and Designed by Puneet Rajput", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
private fun SettingToggleCard(title: String, subtitle: String, isChecked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Switch(
                checked = isChecked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = TextPrimary,
                    checkedTrackColor = AccentGreen,
                    uncheckedTrackColor = DarkSurfaceElevated
                )
            )
        }
    }
}

