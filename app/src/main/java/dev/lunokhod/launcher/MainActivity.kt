package dev.lunokhod.launcher

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.lunokhod.launcher.data.ThemeMode
import dev.lunokhod.launcher.ui.haptics.HapticEngine
import dev.lunokhod.launcher.ui.haptics.LocalHapticEngine
import dev.lunokhod.launcher.ui.home.LauncherHomeScreen
import dev.lunokhod.launcher.ui.home.LauncherViewModel
import dev.lunokhod.launcher.ui.theme.LunokhodTheme

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        val hapticEngine = HapticEngine(this)

        setContent {
            val config by viewModel.configFlow.collectAsStateWithLifecycle()

            LaunchedEffect(config.feel.hapticIntensity) {
                hapticEngine.intensity = config.feel.hapticIntensity
            }

            // Honor status bar visibility & light/dark system bar icons
            LaunchedEffect(config.feel.showStatusBar, config.theme.mode) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                if (config.feel.showStatusBar) {
                    controller.show(WindowInsetsCompat.Type.statusBars())
                } else {
                    controller.hide(WindowInsetsCompat.Type.statusBars())
                }
                val lightBars = config.theme.mode == ThemeMode.LIGHT
                controller.isAppearanceLightStatusBars = lightBars
                controller.isAppearanceLightNavigationBars = lightBars
            }

            val uiFontFamily = remember(config.font.uiFontId, config.font.customFonts) {
                viewModel.fontManager.getUiFontFamily(config.font.uiFontId, config.font.customFonts)
            }

            CompositionLocalProvider(LocalHapticEngine provides hapticEngine) {
                LunokhodTheme(
                    themeConfig = config.theme,
                    uiFontFamily = uiFontFamily
                ) {
                    LauncherHomeScreen(viewModel = viewModel)
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        (application as LunokhodApp).widgetHostManager.startListening()
    }

    override fun onStop() {
        super.onStop()
        (application as LunokhodApp).widgetHostManager.stopListening()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (Intent.ACTION_MAIN == intent.action && intent.hasCategory(Intent.CATEGORY_HOME)) {
            viewModel.onHomeButtonPressed()
        }
    }
}
