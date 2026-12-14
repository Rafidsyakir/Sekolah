package com.example.trifhop

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import com.example.trifhop.data.local.UserPreferences
import com.example.trifhop.ui.components.TrifhopSplashOverlay
import com.example.trifhop.ui.navigation.MainScreen
import com.example.trifhop.ui.theme.TrifhopTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val deepLinkState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        deepLinkState.value = routeFromIntent(intent)

        setContent {
            val preferences = remember { UserPreferences(this@MainActivity) }
            var darkTheme by remember { mutableStateOf(preferences.isDarkMode()) }
            var splashVisible by rememberSaveable { mutableStateOf(true) }

            LaunchedEffect(Unit) {
                // Tunggu jendela splash bawaan Android benar-benar menampilkan frame
                // pertama, baru jalankan durasi animasi overlay agar tidak terpotong.
                withFrameNanos { }
                withFrameNanos { }
                delay(1550)
                splashVisible = false
            }

            TrifhopTheme(darkTheme = darkTheme) {
                LaunchedEffect(darkTheme, splashVisible) {
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        // The splash is always obsidian, so its system-bar icons stay light.
                        isAppearanceLightStatusBars = !splashVisible && !darkTheme
                        isAppearanceLightNavigationBars = !splashVisible && !darkTheme
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Box(Modifier.fillMaxSize()) {
                        MainScreen(
                            darkTheme = darkTheme,
                            onDarkThemeChange = { enabled ->
                                darkTheme = enabled
                                preferences.setDarkMode(enabled)
                            },
                            deepLinkRoute = deepLinkState.value,
                            onDeepLinkHandled = { deepLinkState.value = null }
                        )

                        AnimatedVisibility(
                            visible = splashVisible,
                            enter = fadeIn(animationSpec = tween(0)),
                            exit = fadeOut(animationSpec = tween(460))
                        ) {
                            TrifhopSplashOverlay(Modifier.fillMaxSize())
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        deepLinkState.value = routeFromIntent(intent)
    }

    /** trifhop://product/12, trifhop://order/34, trifhop://store/4, trifhop://chat/7 */
    private fun routeFromIntent(intent: Intent?): String? {
        val uri = intent?.data ?: return null
        val id = uri.lastPathSegment?.toIntOrNull() ?: return null
        return when (uri.host?.lowercase()) {
            "product" -> "detail/$id"
            "order" -> "order_tracking/$id"
            "store" -> "store/$id"
            "chat" -> "chat/$id"
            else -> null
        }
    }
}