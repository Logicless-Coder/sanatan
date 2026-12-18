package org.sanatan.reader

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.toArgb
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import org.sanatan.reader.data.Prefs
import org.sanatan.reader.data.ReaderSettings
import org.sanatan.reader.data.ScriptureRepository
import org.sanatan.reader.ui.LibraryScreen
import org.sanatan.reader.ui.ReaderScreen
import org.sanatan.reader.ui.SanatanTheme
import org.sanatan.reader.ui.colors

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repo = ScriptureRepository(applicationContext)
        val prefs = Prefs(applicationContext)
        setContent {
            val settings by prefs.settings.collectAsState(initial = null)
            val s = settings ?: ReaderSettings()
            val c = s.theme.colors()
            LaunchedEffect(s.theme) {
                val style = if (c.isDark) SystemBarStyle.dark(c.background.toArgb())
                else SystemBarStyle.light(c.background.toArgb(), c.background.toArgb())
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            if (settings == null) return@setContent
            SanatanTheme(s.theme) {
                val nav = rememberNavController()
                val app = remember { AppDeps(repo, prefs) }
                NavHost(nav, startDestination = "library") {
                    composable("library") {
                        LibraryScreen(app) { id -> nav.navigate("reader/$id") }
                    }
                    composable("reader/{id}") { entry ->
                        val id = entry.arguments?.getString("id").orEmpty()
                        ReaderScreen(app, id, onBack = { nav.popBackStack() })
                    }
                }
            }
        }
    }
}

class AppDeps(val repo: ScriptureRepository, val prefs: Prefs) {
    /** Outlives screens, so a last progress save still lands when the reader closes. */
    val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO)
}
