package org.sanatan.reader.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "sanatan")

class Prefs(private val context: Context) {
    private object K {
        val theme = stringPreferencesKey("theme")
        val font = stringPreferencesKey("font")
        val fontSize = floatPreferencesKey("fontSize")
        val letterSpacing = floatPreferencesKey("letterSpacing")
        val lineHeight = floatPreferencesKey("lineHeight")
        val textWidth = floatPreferencesKey("textWidth")
        val mode = stringPreferencesKey("mode")
        val en = booleanPreferencesKey("showEnglish")
        val hi = booleanPreferencesKey("showHindi")
        val roman = booleanPreferencesKey("showRoman")
        val nums = booleanPreferencesKey("showVerseNumbers")
        val centered = booleanPreferencesKey("centered")
        val awake = booleanPreferencesKey("keepScreenOn")
        val lastRead = stringPreferencesKey("lastRead")
        fun progress(id: String) = stringPreferencesKey("progress:$id")
        fun bookmarks(id: String) = stringSetPreferencesKey("bookmarks:$id")
    }

    val settings: Flow<ReaderSettings> = context.dataStore.data.map { p ->
        val d = ReaderSettings()
        ReaderSettings(
            theme = enumOr(p[K.theme], d.theme),
            font = enumOr(p[K.font], d.font),
            fontSize = p[K.fontSize] ?: d.fontSize,
            letterSpacing = p[K.letterSpacing] ?: d.letterSpacing,
            lineHeight = p[K.lineHeight] ?: d.lineHeight,
            textWidth = p[K.textWidth] ?: d.textWidth,
            mode = enumOr(p[K.mode], d.mode),
            showEnglish = p[K.en] ?: d.showEnglish,
            showHindi = p[K.hi] ?: d.showHindi,
            showVerseNumbers = p[K.nums] ?: d.showVerseNumbers,
            showRoman = p[K.roman] ?: d.showRoman,
            centered = p[K.centered] ?: d.centered,
            keepScreenOn = p[K.awake] ?: d.keepScreenOn,
        )
    }

    suspend fun update(s: ReaderSettings) {
        context.dataStore.edit { p ->
            p[K.theme] = s.theme.name
            p[K.font] = s.font.name
            p[K.fontSize] = s.fontSize
            p[K.letterSpacing] = s.letterSpacing
            p[K.lineHeight] = s.lineHeight
            p[K.textWidth] = s.textWidth
            p[K.mode] = s.mode.name
            p[K.en] = s.showEnglish
            p[K.hi] = s.showHindi
            p[K.nums] = s.showVerseNumbers
            p[K.roman] = s.showRoman
            p[K.centered] = s.centered
            p[K.awake] = s.keepScreenOn
        }
    }

    /** All saved progress, keyed by scripture id. */
    val progress: Flow<Map<String, Progress>> = context.dataStore.data.map { p ->
        p.asMap().mapNotNull { (k, v) ->
            if (k.name.startsWith("progress:") && v is String) decode(v)?.let { k.name.removePrefix("progress:") to it } else null
        }.toMap()
    }

    val lastRead: Flow<String?> = context.dataStore.data.map { it[K.lastRead] }

    suspend fun saveProgress(id: String, pr: Progress) {
        context.dataStore.edit { p ->
            p[K.progress(id)] = "${pr.verseIndex}|${pr.totalVerses}|${pr.verseId}|${pr.updatedAt}"
            p[K.lastRead] = id
        }
    }

    /** Ids of the bookmarked verses, e.g. "2.47". */
    fun bookmarks(id: String): Flow<Set<String>> = context.dataStore.data.map { it[K.bookmarks(id)].orEmpty() }

    suspend fun toggleBookmark(id: String, verseId: String) {
        context.dataStore.edit { p ->
            val old = p[K.bookmarks(id)].orEmpty()
            p[K.bookmarks(id)] = if (verseId in old) old - verseId else old + verseId
        }
    }

    private fun decode(v: String): Progress? {
        val parts = v.split('|')
        if (parts.size < 4) return null
        return Progress(parts[0].toIntOrNull() ?: return null, parts[1].toIntOrNull() ?: 0, parts[2], parts[3].toLongOrNull() ?: 0)
    }

    private inline fun <reified E : Enum<E>> enumOr(name: String?, d: E): E =
        name?.let { n -> enumValues<E>().firstOrNull { it.name == n } } ?: d
}
