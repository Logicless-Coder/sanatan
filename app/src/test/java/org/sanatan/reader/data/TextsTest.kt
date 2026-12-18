package org.sanatan.reader.data

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Checks every bundled text parses and is shaped the way the reader expects. */
class TextsTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val dir = File("src/main/assets/texts")

    @Test fun allTextsParse() {
        val files = dir.listFiles { f -> f.extension == "json" }.orEmpty()
        assertTrue("no texts bundled", files.isNotEmpty())
        for (f in files) {
            val s = json.decodeFromString(Scripture.serializer(), f.readText())
            val flat = s.flatten()
            assertTrue("${f.name} has no verses", flat.isNotEmpty())
            flat.forEach { assertTrue("${it.verse.id} empty", it.verse.sa.isNotBlank()) }
        }
    }

    @Test fun gitaHas700Verses() {
        val s = json.decodeFromString(Scripture.serializer(), File(dir, "bhagavad-gita.json").readText())
        assertEquals(18, s.chapters.size)
        val flat = s.flatten()
        assertEquals(700, flat.size)
        assertEquals("कर्मण्येवाधिकारस्ते मा फलेषु कदाचन ।\nमा कर्मफलहेतुर्भूर्मा ते सङ्गोऽस्त्वकर्मणि ॥ ४७ ॥", flat.first { it.verse.id == "2.47" }.saMarked)
        assertTrue(s.translationSourceLines().isNotEmpty())
    }
}
