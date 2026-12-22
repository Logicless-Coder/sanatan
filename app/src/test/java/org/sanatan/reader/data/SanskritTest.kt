package org.sanatan.reader.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SanskritTest {
    @Test fun roman() {
        assertEquals("dharmakṣetre kurukṣetre samavetā yuyutsavaḥ |", toIast("धर्मक्षेत्रे कुरुक्षेत्रे समवेता युयुत्सवः ।"))
        assertEquals("mā te saṅgo’stvakarmaṇi || 47 ||", toIast("मा ते सङ्गोऽस्त्वकर्मणि ॥ ४७ ॥"))
        assertEquals("oṃ pitṝn īśā jñānam", toIast("ॐ पितॄन् ईशा ज्ञानम्"))
    }

    @Test fun quartersOfAShloka() {
        assertEquals("धर्मक्षेत्रे कुरुक्षेत्रे" to "समवेता युयुत्सवः ।", splitQuarters("धर्मक्षेत्रे कुरुक्षेत्रे समवेता युयुत्सवः ।"))
        // A word that runs across the join is hyphenated at the syllable.
        assertEquals("पश्यैतां पाण्डुपुत्राणा-" to "माचार्य महतीं चमूम् ।", splitQuarters("पश्यैतां पाण्डुपुत्राणामाचार्य महतीं चमूम् ।"))
        // A closing consonant stays with its word.
        assertEquals("तस्मात्त्वमिन्द्रियाण्यादौ" to "नियम्य भरतर्षभ ।", splitQuarters("तस्मात्त्वमिन्द्रियाण्यादौ नियम्य भरतर्षभ ।"))
    }

    @Test fun quartersOfTrishtubh() {
        assertEquals("वासांसि जीर्णानि यथा विहाय" to "नवानि गृह्णाति नरोऽपराणि ।", splitQuarters("वासांसि जीर्णानि यथा विहाय नवानि गृह्णाति नरोऽपराणि ।"))
    }

    @Test fun proseIsLeftAlone() {
        assertNull(splitQuarters("तस्मै स होवाच ।"))
        assertNull(splitQuarters("ब्रह्म ह देवेभ्यो विजिग्ये तस्य ह ब्रह्मणो विजये देवा अमहीयन्त"))
    }

    @Test fun nothingIsLostInSplitting() {
        val dir = java.io.File("../data")
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
        dir.listFiles { f -> f.extension == "json" }!!.forEach { f ->
            json.decodeFromString(Scripture.serializer(), f.readText()).flatten().flatMap { it.verse.sa.split('\n') }.forEach { l ->
                splitQuarters(l)?.let { (a, b) -> assertEquals(l.filter { it != ' ' && it != '-' }, (a + b).filter { it != ' ' && it != '-' }) }
            }
        }
    }
}
