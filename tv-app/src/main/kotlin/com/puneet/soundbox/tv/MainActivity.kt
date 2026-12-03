package com.puneet.soundbox.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.puneet.soundbox.tv.ui.PuneetTvTheme
import com.puneet.soundbox.tv.ui.TvDashboardScreen
import com.puneet.soundbox.tv.ui.TvPairingScreen
import com.puneet.soundbox.tv.ui.TvSettingsScreen
import com.puneet.soundbox.tv.ui.TvUpdateCenterScreen

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            PuneetTvTheme {
                val navController = rememberNavController()

                NavHost(navController = navController, startDestination = "tv_dashboard") {
                    composable("tv_dashboard") {
                        TvDashboardScreen(
                            onNavigateToPairing = { navController.navigate("tv_pairing") },
                            onNavigateToSettings = { navController.navigate("tv_settings") }
                        )
                    }
                    composable("tv_pairing") {
                        TvPairingScreen(
                            onBackClick = { navController.popBackStack() }
                        )
                    }
                    composable("tv_settings") {
                        TvSettingsScreen(
                            onBackClick = { navController.popBackStack() },
                            onNavigateToUpdateCenter = { navController.navigate("tv_update_center") }
                        )
                    }
                    composable("tv_update_center") {
                        TvUpdateCenterScreen(
                            onBackClick = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}

