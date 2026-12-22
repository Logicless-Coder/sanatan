package org.sanatan.reader.data

import android.content.Context
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class ScriptureRepository(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }
    private val cache = ConcurrentHashMap<String, Scripture>()
    private var summaries: List<ScriptureSummary>? = null

    suspend fun library(): List<ScriptureSummary> = withContext(Dispatchers.IO) {
        summaries ?: run {
            val files = context.assets.list(TEXTS_DIR).orEmpty().filter { it.endsWith(".json") }.sorted()
            files.map { name ->
                val path = "$TEXTS_DIR/$name"
                val s = load(path)
                ScriptureSummary(
                    id = s.id,
                    assetPath = path,
                    title = s.title,
                    titleEn = s.titleEn,
                    category = s.category,
                    cover = s.cover,
                    order = s.order,
                    chapterCount = s.chapters.size,
                    verseCount = s.chapters.sumOf { it.verses.size },
                )
            }.sortedBy { it.order }.also { summaries = it }
        }
    }

    suspend fun scripture(id: String): Scripture? {
        cache[id]?.let { return it }
        val entry = library().firstOrNull { it.id == id } ?: return null
        return withContext(Dispatchers.IO) { load(entry.assetPath) }
    }

    private fun load(path: String): Scripture {
        val text = context.assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }
        return json.decodeFromString(Scripture.serializer(), text).also { cache[it.id] = it }
    }

    companion object {
        const val TEXTS_DIR = "texts"
    }
}
