package com.careerassistant.app

import com.careerassistant.app.reminders.OpenTarget

import androidx.compose.runtime.setValue

import androidx.compose.runtime.mutableStateOf

import android.content.Intent

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.careerassistant.app.ui.CareerAssistantApp
import com.careerassistant.core.designsystem.theme.CareerAssistantTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainActivityViewModel by viewModels()

    /** Set by a tapped reminder notification; cleared once the app has navigated there. */
    private var openTarget by mutableStateOf<OpenTarget?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) openTarget = OpenTarget.decode(intent?.getStringExtra(OpenTarget.EXTRA))
        splashScreen.setKeepOnScreenCondition { viewModel.uiState.value == MainActivityUiState.Loading }

        enableEdgeToEdge()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val darkTheme = uiState.shouldUseDarkTheme(isSystemDark = isSystemInDarkTheme())

            // Keep system bar icons legible when the user overrides the system theme.
            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(LightScrim, DarkScrim) { darkTheme },
                )
                onDispose {}
            }

            CareerAssistantTheme(darkTheme = darkTheme) {
                CareerAssistantApp(openTarget = openTarget, onOpenTargetHandled = { openTarget = null })
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        OpenTarget.decode(intent.getStringExtra(OpenTarget.EXTRA))?.let { openTarget = it }
    }

    private companion object {
        // Same scrims as the androidx default, used for 3-button navigation.
        val LightScrim = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
        val DarkScrim = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
    }
}
