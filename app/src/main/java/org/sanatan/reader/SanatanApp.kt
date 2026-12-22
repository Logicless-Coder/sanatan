package org.sanatan.reader

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.sanatan.reader.data.Prefs
import org.sanatan.reader.data.ReaderSettings
import org.sanatan.reader.data.ScriptureRepository

class SanatanApp : Application() {
    val deps by lazy { AppDeps(ScriptureRepository(this), Prefs(this)) }
}

class AppDeps(val repo: ScriptureRepository, val prefs: Prefs) {
    /** Outlives screens, so a last progress save still lands when the reader closes. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val current = MutableStateFlow<ReaderSettings?>(null)

    /** Null only until the saved settings have been read. */
    val settings: StateFlow<ReaderSettings?> = current

    init {
        scope.launch {
            val saved = prefs.settings.first()
            current.compareAndSet(null, saved)
            // Changes show at once and are written shortly after, so dragging a slider stays smooth.
            current.drop(1).collectLatest { s -> delay(150); if (s != null) prefs.update(s) }
        }
    }

    fun update(change: (ReaderSettings) -> ReaderSettings) {
        current.value = change(current.value ?: return)
    }
}
