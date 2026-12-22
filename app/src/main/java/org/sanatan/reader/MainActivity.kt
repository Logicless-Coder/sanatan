package org.sanatan.reader

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import org.sanatan.reader.ui.LibraryScreen
import org.sanatan.reader.ui.ReaderScreen
import org.sanatan.reader.ui.SanatanTheme
import org.sanatan.reader.ui.colors

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = (application as SanatanApp).deps
        setContent {
            val settings by app.settings.collectAsStateWithLifecycle()
            val s = settings ?: return@setContent
            val c = s.theme.colors()
            LaunchedEffect(c) {
                val clear = Color.Transparent.toArgb()
                val style = if (c.isDark) SystemBarStyle.dark(clear) else SystemBarStyle.light(clear, clear)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                window.decorView.setBackgroundColor(c.background.toArgb())
            }
            SanatanTheme(s.theme) {
                val nav = rememberNavController()
                NavHost(nav, startDestination = "library") {
                    composable("library") {
                        LibraryScreen(app, s) { id -> nav.navigate("reader/$id") { launchSingleTop = true } }
                    }
                    composable("reader/{id}") { entry ->
                        ReaderScreen(app, s, entry.arguments?.getString("id").orEmpty(), onBack = { nav.popBackStack() })
                    }
                }
            }
        }
    }
}
