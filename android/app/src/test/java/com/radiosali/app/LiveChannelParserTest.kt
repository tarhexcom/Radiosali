package com.radiosali.app

import com.google.gson.JsonParseException
import com.google.gson.JsonSyntaxException
import com.radiosali.app.data.remote.LiveChannelParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveChannelParserTest {

    @Test
    fun parseResponse_parsesRealSevenChannelPayload() {
        val json = """
            {
              "data": [
                {"id": 1, "name": "کانال رنگارنگ", "slug": "pop", "mode": "live", "parent_id": null, "parent_slug": null, "has_children": false, "children_count": 0, "style": "pop", "description": "پاپ", "banner_url": null, "banner_covers": [], "play_count": 100, "hub": false},
                {"id": 163, "name": "کانال آونگ", "slug": "avang", "mode": "live", "parent_id": null, "parent_slug": null, "has_children": false, "children_count": 0, "style": null, "description": null, "banner_url": null, "banner_covers": [], "play_count": 80, "hub": false},
                {"id": 5, "name": "کانال هارمونی", "slug": "classic", "mode": "live", "banner_covers": [], "hub": false},
                {"id": 4, "name": "کانال آرامش", "slug": "aramesh", "mode": "live", "banner_covers": [], "hub": false},
                {"id": 3, "name": "کانال اوج", "slug": "owj", "mode": "live", "banner_covers": [], "hub": false},
                {"id": 7, "name": "کانال سرخوشان مست", "slug": "sarkhoshane-mast", "mode": "live", "banner_covers": [], "hub": false},
                {"id": 6, "name": "کانال سرزمین", "slug": "sarzamin", "mode": "live", "banner_covers": [], "hub": false}
              ]
            }
        """.trimIndent()

        val channels = LiveChannelParser.parseResponse(json)
        assertEquals(7, channels.size)
        assertEquals(1, channels[0].id)
        assertEquals("pop", channels[0].slug)
        assertEquals("کانال رنگارنگ", channels[0].name)
        assertEquals(163, channels[1].id)
        assertNull(channels[1].style)
        assertNull(channels[1].bannerUrl)
        assertNotNull(channels[2].children)
        assertTrue(channels[2].children.isEmpty())
    }

    @Test
    fun parseResponse_returnsEmptyListForValidEmptyDataArray() {
        val channels = LiveChannelParser.parseResponse("""{"data": []}""")
        assertTrue(channels.isEmpty())
    }

    @Test(expected = JsonSyntaxException::class)
    fun parseResponse_throwsOnMalformedJson() {
        LiveChannelParser.parseResponse("""{"data": [not valid json""")
    }

    @Test(expected = JsonParseException::class)
    fun parseResponse_throwsOnEmptyBody() {
        LiveChannelParser.parseResponse("   ")
    }

    @Test(expected = JsonParseException::class)
    fun parseResponse_throwsWhenDataFieldMissing() {
        LiveChannelParser.parseResponse("""{"channels": []}""")
    }

    @Test(expected = JsonParseException::class)
    fun parseResponse_throwsWhenDataFieldIsNull() {
        LiveChannelParser.parseResponse("""{"data": null}""")
    }

    @Test(expected = JsonParseException::class)
    fun parseResponse_throwsWhenDataFieldIsNotArray() {
        LiveChannelParser.parseResponse("""{"data": {"id": 1}}""")
    }

    @Test
    fun parseResponse_skipsEntriesMissingSlugOrNameAndSanitizesNulls() {
        val json = """
            {
              "data": [
                {"id": 10, "name": "", "slug": "empty-name"},
                {"id": 11, "name": "Valid", "slug": ""},
                {"id": 12, "name": "Valid Live", "slug": "valid-live", "banner_covers": null, "children": null, "banner_url": "   "}
              ]
            }
        """.trimIndent()

        val channels = LiveChannelParser.parseResponse(json)
        assertEquals(1, channels.size)
        assertEquals("valid-live", channels[0].slug)
        assertNull(channels[0].bannerUrl)
        assertTrue(channels[0].bannerCovers.isEmpty())
        assertTrue(channels[0].children.isEmpty())
    }

    @Test
    fun formatDiagnosticLog_includesContextWithoutSecrets() {
        val msg = LiveChannelParser.formatDiagnosticLog(
            operation = "fetch_live_channels",
            screen = "LiveRadioScreen",
            httpCode = 502,
            contentType = "text/html",
            extra = "non_2xx"
        )
        assertTrue(msg.contains("op=fetch_live_channels"))
        assertTrue(msg.contains("screen=LiveRadioScreen"))
        assertTrue(msg.contains("httpCode=502"))
        assertTrue(msg.contains("contentType=text/html"))
    }

    @Test
    fun parseChannelDetailResponse_unwrapsDataObjectAndChildren() {
        val json = """
            {
              "data": {
                "id": 350,
                "name": "قدیمی",
                "slug": "kdymy",
                "mode": "playlist",
                "parent_id": null,
                "parent_slug": null,
                "has_children": true,
                "children_count": 2,
                "children": [
                  {"id": 361, "name": "دهه ۵۰", "slug": "aparat-pl-o5x0k5", "mode": "playlist", "parent_id": 350, "parent_slug": "kdymy"},
                  {"id": 362, "name": "دهه ۶۰", "slug": "aparat-pl-y7n43b", "mode": "playlist", "parent_id": 350, "parent_slug": "kdymy"}
                ]
              }
            }
        """.trimIndent()

        val channel = LiveChannelParser.parseChannelDetailResponse(json)
        assertEquals(350, channel.id)
        assertEquals("kdymy", channel.slug)
        assertEquals(2, channel.children.size)
        assertEquals("دهه ۵۰", channel.children[0].name)
        assertEquals("aparat-pl-y7n43b", channel.children[1].slug)
    }

    @Test
    fun mergeChildPlaylists_combinesApiAndCatalogWithoutDuplicates() {
        val json = """
            {
              "data": {
                "id": 350,
                "name": "قدیمی",
                "slug": "kdymy",
                "children": [
                  {"id": 361, "name": "دهه ۵۰", "slug": "aparat-pl-o5x0k5", "parent_id": 350, "parent_slug": "kdymy"}
                ]
              }
            }
        """.trimIndent()
        val detail = LiveChannelParser.parseChannelDetailResponse(json)
        val extra = LiveChannelParser.parseResponse(
            """
            {"data": [
              {"id": 361, "name": "دهه ۵۰", "slug": "aparat-pl-o5x0k5", "parent_id": 350, "parent_slug": "kdymy"},
              {"id": 362, "name": "دهه ۶۰", "slug": "aparat-pl-y7n43b", "parent_id": 350, "parent_slug": "kdymy"},
              {"id": 363, "name": "دهه ۷۰", "slug": "aparat-pl-70s", "parent_id": null, "parent_slug": "kdymy"},
              {"id": 999, "name": "Other", "slug": "other", "parent_id": 111, "parent_slug": "other-parent"}
            ]}
            """.trimIndent()
        )

        val merged = LiveChannelParser.mergeChildPlaylists(
            parentId = detail.id,
            parentSlug = detail.slug,
            apiChildren = detail.children,
            allPlaylists = extra
        )
        assertEquals(3, merged.size)
        assertEquals(listOf(361, 362, 363), merged.map { it.id })
    }
}
