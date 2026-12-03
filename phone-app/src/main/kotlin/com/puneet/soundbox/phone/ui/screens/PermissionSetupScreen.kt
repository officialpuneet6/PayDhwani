package com.puneet.soundbox.phone.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.puneet.soundbox.phone.detection.SourceManager
import com.puneet.soundbox.phone.ui.components.PermissionItemCard
import com.puneet.soundbox.phone.ui.theme.AccentBlue
import com.puneet.soundbox.phone.ui.theme.AccentGreen
import com.puneet.soundbox.phone.ui.theme.DarkBgPrimary
import com.puneet.soundbox.phone.ui.theme.DarkBorder
import com.puneet.soundbox.phone.ui.theme.TextPrimary
import com.puneet.soundbox.phone.ui.theme.TextSecondary

@Composable
fun PermissionSetupScreen(
    onPermissionsConfigured: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val sourceManager = remember { SourceManager(context) }

    fun checkNotification(): Boolean = sourceManager.isNotificationServiceEnabled()

    fun checkBattery(): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            pm.isIgnoringBatteryOptimizations(context.packageName)
        } else true
    }

    fun checkSms(): Boolean {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED
    }

    fun checkCamera(): Boolean {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    }

    fun checkPostNotifications(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else true
    }

    var isNotificationGranted by remember { mutableStateOf(checkNotification()) }
    var isBatteryExempt by remember { mutableStateOf(checkBattery()) }
    var isSmsGranted by remember { mutableStateOf(checkSms()) }
    var isCameraGranted by remember { mutableStateOf(checkCamera()) }
    var isPostNotifGranted by remember { mutableStateOf(checkPostNotifications()) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isNotificationGranted = checkNotification()
                isBatteryExempt = checkBattery()
                isSmsGranted = checkSms()
                isCameraGranted = checkCamera()
                isPostNotifGranted = checkPostNotifications()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val allRuntimeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        isSmsGranted = permissions[Manifest.permission.RECEIVE_SMS] == true || checkSms()
        isCameraGranted = permissions[Manifest.permission.CAMERA] == true || checkCamera()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            isPostNotifGranted = permissions[Manifest.permission.POST_NOTIFICATIONS] == true || checkPostNotifications()
        }
    }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        isSmsGranted = permissions[Manifest.permission.RECEIVE_SMS] == true
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        isCameraGranted = granted
    }

    val allRuntimeGranted = isSmsGranted && isCameraGranted && isPostNotifGranted

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBgPrimary)
            .padding(20.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "One-Time Permission Setup",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Grant these permissions once so PayDhwani detects payments reliably in the background and stays connected to your TV",
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary
        )

        if (!allRuntimeGranted) {
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedButton(
                onClick = {
                    val perms = mutableListOf(
                        Manifest.permission.CAMERA,
                        Manifest.permission.RECEIVE_SMS,
                        Manifest.permission.READ_SMS
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        perms.add(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    allRuntimeLauncher.launch(perms.toTypedArray())
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, AccentBlue)
            ) {
                Text(
                    text = "Grant Camera, SMS & Notification Permissions",
                    color = AccentBlue,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        PermissionItemCard(
            title = "Notification Access",
            reason = "Detects incoming UPI payment receipts from PhonePe, Google Pay, Paytm, and BHIM",
            dataAccessed = "Inspects payment receipts only. Never reads personal chats or messages.",
            isGranted = isNotificationGranted,
            onEnableClick = {
                context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        PermissionItemCard(
            title = "Unrestricted Background Execution",
            reason = "Prevents Android from pausing the TV connection when your phone screen turns off",
            dataAccessed = "Keeps Supabase Cloud and local Wi-Fi link active continuously.",
            isGranted = isBatteryExempt,
            onEnableClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                        data = Uri.parse("package:${context.packageName}")
                    }
                    try {
                        context.startActivity(intent)
                    } catch (_: Exception) {
                        context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                    }
                }
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        PermissionItemCard(
            title = "Camera for QR Pairing",
            reason = "Scans the one-time pairing QR code displayed on your Android TV",
            dataAccessed = "Used only during QR pairing.",
            isGranted = isCameraGranted,
            onEnableClick = {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        PermissionItemCard(
            title = "Bank SMS Verification",
            reason = "Reads direct bank credit SMS alerts from SBI, HDFC, ICICI, Axis, and PNB",
            dataAccessed = "Filters banking credit alerts only. OTPs are automatically discarded.",
            isGranted = isSmsGranted,
            onEnableClick = {
                smsPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.RECEIVE_SMS,
                        Manifest.permission.READ_SMS
                    )
                )
            }
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = onPermissionsConfigured,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = "Continue to Dashboard",
                color = DarkBgPrimary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
