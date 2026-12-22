package com.radiosali.app

import com.google.gson.JsonParseException
import com.radiosali.app.data.local.InternationalRadioCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InternationalRadioParserTest {

    @Test
    fun parseStationsJson_parsesValidStationsAndOptionalFields() {
        val json = """
            [
              {"id": "s1", "n": "Radio One", "u": "https://stream.example.com/1.mp3", "c": "US", "cn": "United States", "l": "en", "g": "pop", "b": 128, "k": "MP3", "v": 42, "f": "https://stream.example.com/logo.png"},
              {"id": "s2", "n": "Radio Two", "u": "https://stream.example.com/2.mp3", "c": "de", "cn": "Germany", "l": "DE", "g": "JAZZ", "b": 320, "k": "AAC", "v": 10}
            ]
        """.trimIndent()

        val result = InternationalRadioCatalog.parseStationsJson(json)
        assertEquals(2, result.stations.size)
        assertEquals(0, result.skippedCount)
        assertNull(result.error)

        assertEquals("s1", result.stations[0].id)
        assertEquals("https://stream.example.com/logo.png", result.stations[0].f)
        assertEquals("DE", result.stations[1].c)
        assertEquals("de", result.stations[1].l)
        assertEquals("jazz", result.stations[1].g)
        assertNull(result.stations[1].f)
    }

    @Test
    fun parseStationsJson_skipsMalformedAndDuplicateEntriesWithoutCrashing() {
        val json = """
            [
              {"id": "s1", "n": "Valid One", "u": "https://a.example/s.mp3"},
              {"id": "s1", "n": "Duplicate One", "u": "https://b.example/s.mp3"},
              {"id": "", "n": "No Id", "u": "https://c.example/s.mp3"},
              {"id": "s3", "n": "", "u": "https://d.example/s.mp3"},
              {"id": "s4", "n": "No Url", "u": ""},
              "not-an-object",
              {"id": "s5", "n": "Safe Defaults", "u": "https://e.example/s.mp3", "b": -5, "v": -10, "c": null, "l": null, "g": null, "k": null}
            ]
        """.trimIndent()

        val result = InternationalRadioCatalog.parseStationsJson(json)
        assertEquals(2, result.stations.size)
        assertEquals(5, result.skippedCount)
        val defaults = result.stations[1]
        assertEquals("s5", defaults.id)
        assertEquals("XX", defaults.c)
        assertEquals("other", defaults.l)
        assertEquals("pop", defaults.g)
        assertEquals(128, defaults.b)
        assertEquals("MP3", defaults.k)
        assertEquals(0, defaults.v)
    }

    @Test(expected = JsonParseException::class)
    fun parseStationsJson_throwsWhenRootIsNotArray() {
        InternationalRadioCatalog.parseStationsJson("""{"data": []}""")
    }

    @Test
    fun parseStationsJson_returnsEmptyForEmptyArray() {
        val result = InternationalRadioCatalog.parseStationsJson("[]")
        assertTrue(result.stations.isEmpty())
        assertEquals(0, result.skippedCount)
    }
}
