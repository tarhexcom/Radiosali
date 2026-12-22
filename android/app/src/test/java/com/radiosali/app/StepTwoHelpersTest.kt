package com.radiosali.app

import com.radiosali.app.domain.model.PlayableItem
import com.radiosali.app.domain.model.PlayableKind
import com.radiosali.app.domain.model.UserPlaylistUi
import com.radiosali.app.domain.util.LibraryBackupCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StepTwoHelpersTest {

    private fun sampleItem(uid: String, title: String) = PlayableItem(
        uid = uid,
        id = uid,
        kind = PlayableKind.TRACK,
        title = title,
        artist = "Test Artist",
        url = "https://radio.salehbazar.com/audio/$uid.mp3"
    )

    @Test
    fun backupCodec_roundTripsLibraryData() {
        val liked = listOf(sampleItem("t1", "آهنگ یک"))
        val playlists = listOf(
            UserPlaylistUi(
                id = "pl-1",
                name = "سفر",
                createdAt = 1_700_000_000_000L,
                items = listOf(sampleItem("t2", "آهنگ دو"))
            )
        )
        val recent = listOf(sampleItem("t3", "آهنگ سه"))
        val pinned = listOf("intl-1", "intl-2", "intl-1")

        val json = LibraryBackupCodec.encode(
            likedItems = liked,
            userPlaylists = playlists,
            recentItems = recent,
            pinnedIntlIds = pinned
        )
        val decoded = LibraryBackupCodec.decode(json)

        assertEquals(LibraryBackupCodec.BACKUP_TYPE_TAG, decoded.type)
        assertEquals(LibraryBackupCodec.BACKUP_FORMAT_VERSION, decoded.version)
        assertEquals(1, decoded.likedItems.size)
        assertEquals("t1", decoded.likedItems.first().uid)
        assertEquals(1, decoded.userPlaylists.size)
        assertEquals("سفر", decoded.userPlaylists.first().name)
        assertEquals(1, decoded.recentItems.size)
        assertEquals(listOf("intl-1", "intl-2"), decoded.pinnedIntlIds)
    }

    @Test(expected = IllegalArgumentException::class)
    fun backupCodec_rejectsBlankInput() {
        LibraryBackupCodec.decode("   ")
    }

    @Test(expected = IllegalArgumentException::class)
    fun backupCodec_rejectsWrongBackupType() {
        LibraryBackupCodec.decode("""{"type":"other_app","version":1}""")
    }

    @Test(expected = IllegalArgumentException::class)
    fun backupCodec_rejectsEmptyLibraryPayload() {
        LibraryBackupCodec.decode("""{"type":"radiosali_library_backup","version":1,"likedItems":[]}""")
    }

    @Test
    fun backupCodec_filtersInvalidItems() {
        val raw = """
            {
              "type": "radiosali_library_backup",
              "version": 1,
              "likedItems": [
                {"uid": "ok1", "kind": "TRACK", "title": "Valid", "artist": "A", "url": "https://example.com/a.mp3"},
                {"uid": "", "kind": "TRACK", "title": "MissingUid", "artist": "A", "url": "https://example.com/b.mp3"},
                {"uid": "noUrl", "kind": "TRACK", "title": "MissingUrl", "artist": "A", "url": ""}
              ]
            }
        """.trimIndent()
        val decoded = LibraryBackupCodec.decode(raw)
        assertEquals(1, decoded.likedItems.size)
        assertTrue(decoded.likedItems.first().uid == "ok1")
    }
}
