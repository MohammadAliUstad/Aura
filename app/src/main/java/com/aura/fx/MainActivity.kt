package com.aura.fx

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import com.aura.fx.cloud.viewmodel.CloudViewModel
import com.aura.fx.navigation.host.AppNavHost
import com.aura.fx.service.EffectsController
import com.aura.fx.settings.viewmodel.EffectsViewModel
import com.aura.fx.theme.AuraTheme
import com.aura.fx.theme.ThemeRevealHost
import com.aura.fx.theme.config.ThemeMode
import com.aura.fx.theme.viewmodel.ThemeViewModel
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel

class MainActivity : ComponentActivity() {

    private val effectsViewModel: EffectsViewModel by viewModel()
    private val cloudViewModel: CloudViewModel by viewModel()
    private val themeViewModel: ThemeViewModel by viewModel()
    private val effectsController: EffectsController by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        setContent {
            val navController = rememberNavController()
            val themeConfiguration by themeViewModel.themeConfiguration.collectAsStateWithLifecycle()

            val darkTheme = when (themeConfiguration.themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            enableEdgeToEdge(
                statusBarStyle = if (darkTheme) SystemBarStyle.dark(scrim = Color.TRANSPARENT)
                else SystemBarStyle.light(scrim = Color.TRANSPARENT, darkScrim = Color.TRANSPARENT),
                navigationBarStyle = if (darkTheme) SystemBarStyle.dark(scrim = Color.TRANSPARENT)
                else SystemBarStyle.light(scrim = Color.TRANSPARENT, darkScrim = Color.TRANSPARENT)
            )

            AuraTheme(
                themeConfiguration = themeConfiguration,
                hapticsEnabled = themeConfiguration.hapticsEnabled
            ) {
                ThemeRevealHost {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        AppNavHost(
                            navController = navController,
                            effectsViewModel = effectsViewModel,
                            cloudViewModel = cloudViewModel,
                            themeViewModel = themeViewModel,
                            onExit = { finish() },
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // In front, Android always allows starting the service, so restart it if it was killed
        effectsController.ensureRunning()
    }
}
