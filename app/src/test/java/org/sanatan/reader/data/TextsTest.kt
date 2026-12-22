package org.sanatan.reader.data

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Checks every bundled text parses and is shaped the way the reader expects. */
class TextsTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val dir = File("../data")

    @Test fun allTextsParse() {
        val files = dir.listFiles { f -> f.extension == "json" }.orEmpty()
        assertTrue("no texts bundled", files.isNotEmpty())
        for (f in files) {
            val s = json.decodeFromString(Scripture.serializer(), f.readText())
            val flat = s.flatten()
            assertTrue("${f.name} has no verses", flat.isNotEmpty())
            assertEquals("${f.name} repeats a verse id", flat.size, flat.map { it.verse.id }.toSet().size)
            flat.forEach {
                assertTrue("${f.name} ${it.verse.id} empty", it.verse.sa.isNotBlank())
                // Only Devanagari, spaces, line breaks and the hyphen that joins two quarters.
                assertTrue("${f.name} ${it.verse.id} has a stray character", it.verse.sa.all { ch -> ch in '\u0900'..'\u097F' || ch in " \n-" })
                assertTrue("${f.name} ${it.verse.id} has leftover markup", it.verse.en.orEmpty().none { ch -> ch in "{}<>|[]\"" })
            }
        }
    }

    @Test fun gitaHas700Verses() {
        val s = json.decodeFromString(Scripture.serializer(), File(dir, "bhagavad-gita.json").readText())
        assertEquals(18, s.chapters.size)
        val flat = s.flatten()
        assertEquals(700, flat.size)
        assertEquals("कर्मण्येवाधिकारस्ते मा फलेषु कदाचन ।\nमा कर्मफलहेतुर्भूर्मा ते सङ्गोऽस्त्वकर्मणि ॥ ४७ ॥", flat.first { it.verse.id == "2.47" }.saMarked)
        assertTrue(s.translationLinks().isNotEmpty())
    }

    @Test fun upanishadsAreComplete() {
        for ((id, count) in mapOf("isha" to 18, "kena" to 35, "katha" to 120, "mundaka" to 64, "mandukya" to 12)) {
            val s = json.decodeFromString(Scripture.serializer(), File(dir, "$id-upanishad.json").readText())
            assertEquals(id, count, s.flatten().size)
            if (id != "mandukya") assertTrue(id, s.flatten().all { it.verse.en != null })
        }
    }
}
