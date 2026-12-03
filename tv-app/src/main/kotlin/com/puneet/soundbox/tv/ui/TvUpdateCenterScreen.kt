package com.puneet.soundbox.tv.ui

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.puneet.soundbox.shared.config.AppConfig
import com.puneet.soundbox.shared.updater.UpdateManager
import com.puneet.soundbox.shared.updater.UpdateStatus
import kotlinx.coroutines.launch

@Composable
fun TvUpdateCenterScreen(
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val updater = remember { UpdateManager(context, "TV") }
    val status by updater.updateStatus.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TvBg)
            .padding(32.dp)
    ) {
        // Header
        TvFocusableCard(onClick = onBackClick) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    tint = TvTextPrimary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Update Center",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TvTextPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Installed App Info
        TvFocusableCard(onClick = {}, modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(TvSurfaceFocused),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SystemUpdate,
                        contentDescription = null,
                        tint = TvBlue,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column {
                    Text(
                        text = "PayDhwani Android TV",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TvTextPrimary
                    )
                    Text(
                        text = "Version v${AppConfig.VERSION_NAME} (Build ${AppConfig.VERSION_CODE}) • Creator: ${AppConfig.CREATOR}",
                        fontSize = 13.sp,
                        color = TvTextSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        when (val s = status) {
            is UpdateStatus.Idle, is UpdateStatus.UpToDate -> {
                TvFocusableCard(
                    onClick = { scope.launch { updater.checkForUpdates() } },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = TvGreen, modifier = Modifier.size(36.dp))
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("System Up to Date", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TvTextPrimary)
                            Text("Click here to check GitHub Releases for new TV APK versions.", fontSize = 12.sp, color = TvTextSecondary)
                        }
                        Text("Check Now →", fontSize = 14.sp, color = TvBlue, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            is UpdateStatus.Checking -> {
                Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = TvBlue)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Checking GitHub Releases...", fontSize = 14.sp, color = TvTextSecondary)
                    }
                }
            }

            is UpdateStatus.UpdateAvailable -> {
                TvFocusableCard(
                    onClick = { scope.launch { updater.downloadAndInstallApk(s.downloadUrl, s.assetName) } },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CloudDownload, contentDescription = null, tint = TvGreen, modifier = Modifier.size(36.dp))
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("New Version Available: ${s.version}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TvGreen)
                            Text(s.releaseNotes, fontSize = 12.sp, color = TvTextSecondary, maxLines = 2)
                        }
                        Text("Click to Download & Install", fontSize = 14.sp, color = TvGreen, fontWeight = FontWeight.Bold)
                    }
                }
            }

            is UpdateStatus.Downloading -> {
                TvFocusableCard(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text("Downloading TV Update: ${s.progressPercent}%", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TvTextPrimary)
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(progress = { s.progressPercent / 100f }, modifier = Modifier.fillMaxWidth(), color = TvGreen)
                    }
                }
            }

            is UpdateStatus.ReadyToInstall -> {
                TvFocusableCard(
                    onClick = { updater.launchApkInstaller(s.apkFile) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("✓ APK Downloaded! Click here to launch TV Package Installer", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TvGreen)
                }
            }

            is UpdateStatus.Error -> {
                Text("Update Error: ${s.message}", fontSize = 14.sp, color = androidx.compose.ui.graphics.Color.Red)
            }
        }
    }
}
