package com.fitplan.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.fitplan.app.ui.AppRoot
import kotlinx.coroutines.flow.first
import com.fitplan.app.ui.theme.FitPlanTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val app = application as FitPlanApp
        // Keep the splash until stored data has been read (avoids a flash of the questionnaire).
        var ready = false
        splash.setKeepOnScreenCondition { !ready }
        setContent {
            FitPlanTheme {
                LaunchedEffect(Unit) {
                    app.repo.profile.first()
                    ready = true
                    // Silent, rate-limited update check (fails quietly when offline).
                    runCatching { app.updates.check(manual = false) }
                }
                AppRoot()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        (application as FitPlanApp).updates.recheckPermission()
    }
}
