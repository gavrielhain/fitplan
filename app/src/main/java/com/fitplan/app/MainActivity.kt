package com.fitplan.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitplan.app.ui.components.FPButton
import com.fitplan.app.ui.theme.FP
import com.fitplan.app.ui.theme.FitPlanTheme
import com.fitplan.app.update.UpdateDialogs
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val app = application as FitPlanApp
        setContent {
            FitPlanTheme {
                val updateState by app.updates.state.collectAsStateWithLifecycle()
                val scope = rememberCoroutineScope()
                LaunchedEffect(Unit) { app.updates.check(manual = false) }
                Column(
                    Modifier.fillMaxSize().background(FP.Bg).systemBarsPadding().padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("תוכנית כוח", style = MaterialTheme.typography.displayMedium, color = FP.Volt)
                    Text("גרסה ${BuildConfig.VERSION_NAME}", color = FP.TextDim)
                    FPButton("בדוק עדכונים", Modifier.fillMaxWidth()) { scope.launch { app.updates.check(manual = true) } }
                }
                UpdateDialogs(app.updates, updateState) { startActivity(app.updates.unknownSourcesIntent()) }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        (application as FitPlanApp).updates.recheckPermission()
    }
}
