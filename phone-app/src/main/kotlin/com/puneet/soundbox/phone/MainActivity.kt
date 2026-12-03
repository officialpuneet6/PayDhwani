package com.puneet.soundbox.phone

import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.puneet.soundbox.phone.database.PairingEntity
import com.puneet.soundbox.phone.database.SoundBoxDatabase
import com.puneet.soundbox.phone.detection.PaymentDetector
import com.puneet.soundbox.phone.detection.SourceManager
import com.puneet.soundbox.phone.networking.ConnectionStatus
import com.puneet.soundbox.phone.services.PhoneConnectionService
import com.puneet.soundbox.phone.ui.screens.AboutScreen
import com.puneet.soundbox.phone.ui.screens.AutomationSettingsScreen
import com.puneet.soundbox.phone.ui.screens.MainDashboardScreen
import com.puneet.soundbox.phone.ui.screens.OnboardingScreen
import com.puneet.soundbox.phone.ui.screens.PaymentSourcesScreen
import com.puneet.soundbox.phone.ui.screens.PermissionSetupScreen
import com.puneet.soundbox.phone.ui.screens.PrivacySecurityScreen
import com.puneet.soundbox.phone.ui.screens.SoundVoiceSettingsScreen
import com.puneet.soundbox.phone.ui.screens.SplashScreen
import com.puneet.soundbox.phone.ui.screens.TransactionHistoryScreen
import com.puneet.soundbox.phone.ui.screens.TvPairingScreen
import com.puneet.soundbox.phone.ui.screens.UpdateCenterScreen
import com.puneet.soundbox.phone.ui.theme.DarkBgPrimary
import com.puneet.soundbox.phone.ui.theme.PuneetSoundBoxTheme
import com.puneet.soundbox.shared.models.EvidenceType
import com.puneet.soundbox.shared.models.PaymentEvent
import com.puneet.soundbox.shared.models.PaymentSource
import com.puneet.soundbox.shared.models.VerificationStatus
import com.puneet.soundbox.shared.utilities.HindiSpeechSynthesizerHelper
import com.puneet.soundbox.shared.validation.PaymentValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {

    private lateinit var database: SoundBoxDatabase
    private var textToSpeech: TextToSpeech? = null
    private var isTtsReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        database = SoundBoxDatabase.getDatabase(this)
        textToSpeech = TextToSpeech(this, this)

        // Pre-compute all StateFlows in lifecycleScope (NOT inside composable)
        val recentEventsFlow = database.paymentEventDao().getRecentEvents()
            .stateIn(lifecycleScope, SharingStarted.WhileSubscribed(5000), emptyList())

        val allEventsFlow = database.paymentEventDao().getAllEvents()
            .stateIn(lifecycleScope, SharingStarted.WhileSubscribed(5000), emptyList())

        val sourcesFlow = database.detectionSourceDao().getAllSources()
            .stateIn(lifecycleScope, SharingStarted.WhileSubscribed(5000), emptyList())

        val activePairingFlow = database.pairingDao().getActivePairing()
            .stateIn(lifecycleScope, SharingStarted.WhileSubscribed(5000), null)

        // Combine Local LAN WebSocket, Supabase Realtime, and Cloud Relay into true connectivity status
        val isTvConnectedFlow = combine(
            PhoneConnectionService.connectionStatusFlow,
            PhoneConnectionService.isSupabaseActiveFlow,
            PhoneConnectionService.isCloudRelayActiveFlow
        ) { ws, supabase, cloud ->
            ws == ConnectionStatus.AUTHENTICATED || supabase || cloud
        }.stateIn(lifecycleScope, SharingStarted.WhileSubscribed(5000), false)

        val pairedTvNameFlow = PhoneConnectionService.pairedTvNameFlow

        setContent {
            PuneetSoundBoxTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = DarkBgPrimary
                ) {
                    SoundBoxAppNavigation(
                        database = database,
                        recentEventsFlow = recentEventsFlow,
                        allEventsFlow = allEventsFlow,
                        sourcesFlow = sourcesFlow,
                        activePairingFlow = activePairingFlow,
                        isTvConnectedFlow = isTvConnectedFlow,
                        pairedTvNameFlow = pairedTvNameFlow,
                        onTestAnnouncement = { lang, rate, pitch ->
                            speakTestAnnouncement(lang, rate, pitch)
                        },
                        onTriggerDemo = { amount, source, isVerified ->
                            triggerDemoPayment(amount, source, isVerified)
                        }
                    )
                }
            }
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = textToSpeech?.setLanguage(Locale("hi", "IN"))
            isTtsReady = result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED
            if (!isTtsReady) {
                textToSpeech?.setLanguage(Locale.ENGLISH)
                isTtsReady = true
            }
        }
    }

    private fun speakTestAnnouncement(lang: String, speed: Float, pitch: Float) {
        if (!isTtsReady) return
        val targetLocale = if (lang == "hi") Locale("hi", "IN") else Locale.ENGLISH
        textToSpeech?.language = targetLocale
        textToSpeech?.setSpeechRate(speed)
        textToSpeech?.setPitch(pitch)

        val sampleEvent = PaymentEvent(
            eventId = "demo_${UUID.randomUUID()}",
            source = PaymentSource.PHONEPE,
            amount = 500.0,
            verificationStatus = VerificationStatus.VERIFIED,
            isDemo = true
        )
        val text = HindiSpeechSynthesizerHelper.generateAnnouncementText(sampleEvent, lang)
        textToSpeech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "TEST_ANNOUNCEMENT")
    }

    private fun triggerDemoPayment(amount: Double, source: PaymentSource, isVerified: Boolean) {
        val timestamp = System.currentTimeMillis()
        val ref = "DEMO${(100000..999999).random()}"
        val demoEvent = PaymentEvent(
            eventId = "demo_${UUID.randomUUID()}",
            source = source,
            amount = amount,
            currency = "INR",
            timestamp = timestamp,
            transactionReference = ref,
            senderDisplayName = "Rohan Sharma (Demo)",
            accountSuffix = "XX9812",
            evidenceType = EvidenceType.MANUAL_TEST_EVENT,
            verificationStatus = if (isVerified) VerificationStatus.VERIFIED else VerificationStatus.UNVERIFIED,
            confidence = 1.0f,
            deviceId = android.os.Build.MODEL ?: "Phone",
            rawEventHash = PaymentValidator.computeRawHash(source.name, amount, ref, timestamp),
            isDemo = true
        )
        PaymentDetector.getInstance(this).onNewIncomingEvent(demoEvent)
    }

    override fun onResume() {
        super.onResume()
        PhoneConnectionService.startService(this)
    }

    override fun onDestroy() {
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        super.onDestroy()
    }
}

@Composable
fun SoundBoxAppNavigation(
    database: SoundBoxDatabase,
    recentEventsFlow: kotlinx.coroutines.flow.StateFlow<List<com.puneet.soundbox.phone.database.PaymentEventEntity>>,
    allEventsFlow: kotlinx.coroutines.flow.StateFlow<List<com.puneet.soundbox.phone.database.PaymentEventEntity>>,
    sourcesFlow: kotlinx.coroutines.flow.StateFlow<List<com.puneet.soundbox.phone.database.DetectionSourceEntity>>,
    activePairingFlow: kotlinx.coroutines.flow.StateFlow<com.puneet.soundbox.phone.database.PairingEntity?>,
    isTvConnectedFlow: kotlinx.coroutines.flow.StateFlow<Boolean>,
    pairedTvNameFlow: kotlinx.coroutines.flow.StateFlow<String>,
    onTestAnnouncement: (lang: String, speed: Float, pitch: Float) -> Unit,
    onTriggerDemo: (amount: Double, source: PaymentSource, isVerified: Boolean) -> Unit
) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("paydhwani_prefs", android.content.Context.MODE_PRIVATE) }
    val sourceManager = remember { SourceManager(context) }

    NavHost(navController = navController, startDestination = "splash") {
        composable("splash") {
            SplashScreen(onSplashFinished = {
                val setupDone = prefs.getBoolean("permissions_setup_done", false)
                val notifGranted = sourceManager.isNotificationServiceEnabled()
                val nextRoute = if (!setupDone && !notifGranted) "permissions" else "dashboard"
                navController.navigate(nextRoute) { popUpTo("splash") { inclusive = true } }
            })
        }
        composable("onboarding") {
            OnboardingScreen(onFinishOnboarding = { navController.navigate("permissions") })
        }
        composable("permissions") {
            PermissionSetupScreen(onPermissionsConfigured = {
                prefs.edit().putBoolean("permissions_setup_done", true).apply()
                navController.navigate("dashboard") { popUpTo("permissions") { inclusive = true } }
            })
        }
        composable("dashboard") {
            MainDashboardScreen(
                recentEventsFlow = recentEventsFlow,
                isTvConnectedFlow = isTvConnectedFlow,
                pairedTvNameFlow = pairedTvNameFlow,
                onNavigateToPairing = { navController.navigate("pairing") },
                onNavigateToSources = { navController.navigate("sources") },
                onNavigateToHistory = { navController.navigate("history") },
                onNavigateToSettings = { navController.navigate("automation") },
                onNavigateToUpdateCenter = { navController.navigate("update_center") },
                onTestAnnouncement = { onTestAnnouncement("hi", 1.0f, 1.0f) },
                onTriggerDemoPayment = onTriggerDemo
            )
        }
        composable("sources") {
            PaymentSourcesScreen(
                sourcesFlow = sourcesFlow,
                onToggleSource = { id, enabled ->
                    scope.launch(Dispatchers.IO) { database.detectionSourceDao().setSourceEnabled(id, enabled) }
                },
                onBackClick = { navController.popBackStack() }
            )
        }
        composable("pairing") {
            TvPairingScreen(
                activePairingFlow = activePairingFlow,
                isTvConnectedFlow = isTvConnectedFlow,
                onSavePairing = { ip, port, token, name ->
                    scope.launch(Dispatchers.IO) {
                        database.pairingDao().deactivateAllPairings()
                        database.pairingDao().savePairing(
                            PairingEntity(
                                pairingId = UUID.randomUUID().toString(),
                                tvDeviceId = "tv_${UUID.randomUUID().toString().take(8)}",
                                tvDeviceName = name,
                                ipAddress = ip,
                                port = port,
                                pairingToken = token,
                                pairedAtTimestamp = System.currentTimeMillis(),
                                isActive = true
                            )
                        )
                    }
                },
                onDisconnect = {
                    scope.launch(Dispatchers.IO) {
                        database.pairingDao().deactivateAllPairings()
                    }
                },
                onBackClick = { navController.popBackStack() }
            )
        }
        composable("history") {
            TransactionHistoryScreen(
                allEventsFlow = allEventsFlow,
                onBackClick = { navController.popBackStack() }
            )
        }
        composable("automation") {
            AutomationSettingsScreen(
                onBackClick = { navController.popBackStack() },
                onNavigateToSoundVoice = { navController.navigate("sound_voice") },
                onNavigateToPrivacy = { navController.navigate("privacy") },
                onNavigateToUpdateCenter = { navController.navigate("update_center") },
                onNavigateToAbout = { navController.navigate("about") }
            )
        }
        composable("update_center") {
            UpdateCenterScreen(onBackClick = { navController.popBackStack() })
        }
        composable("sound_voice") {
            SoundVoiceSettingsScreen(
                onTestVoice = onTestAnnouncement,
                onBackClick = { navController.popBackStack() }
            )
        }
        composable("privacy") {
            PrivacySecurityScreen(
                onClearData = {
                    scope.launch(Dispatchers.IO) {
                        database.paymentEventDao().deleteAllEvents()
                    }
                },
                onBackClick = { navController.popBackStack() }
            )
        }
        composable("about") {
            AboutScreen(onBackClick = { navController.popBackStack() })
        }
    }
}
