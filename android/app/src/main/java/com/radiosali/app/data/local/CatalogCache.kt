package com.radiosali.app.data.local

import android.content.Context
import com.google.gson.Gson
import com.radiosali.app.domain.model.*
import java.io.File

data class CatalogSnapshot(
    val version: Int = 1,
    val savedAt: Long = System.currentTimeMillis(),
    val liveChannels: List<RadioChannel> = emptyList(),
    val playlists: List<RadioChannel> = emptyList(),
    val featuredTracks: List<RadioTrack> = emptyList(),
    val recentTracks: List<RadioTrack> = emptyList(),
    val popularTracks: List<RadioTrack> = emptyList(),
    val albums: List<RadioAlbum> = emptyList(),
    val artists: List<RadioArtist> = emptyList(),
    val artistsTotal: Int = 0,
    val genres: List<RadioGenre> = emptyList(),
    val podcasts: List<RadioPodcast> = emptyList(),
    val podcastsTotal: Int = 0,
    val audiobooks: List<RadioAudiobook> = emptyList(),
    val audiobooksTotal: Int = 0,
    val bannerSlots: Map<String, CentralBannerSlot> = emptyMap()
) {
    fun hasCoreData(): Boolean =
        playlists.isNotEmpty() || liveChannels.isNotEmpty() || popularTracks.isNotEmpty()
}

/**
 * Lightweight disk snapshot cache enabling instant Stale-While-Revalidate startup
 * on poor or offline connections without delaying the Home screen.
 */
class CatalogCache(
    context: Context,
    private val gson: Gson = Gson()
) {
    private val cacheFile = File(context.filesDir, "catalog_cache_v1.json")

    fun load(): CatalogSnapshot? {
        return runCatching {
            if (!cacheFile.exists() || cacheFile.length() == 0L) return null
            val raw = cacheFile.readText(Charsets.UTF_8)
            val parsed = gson.fromJson(raw, CatalogSnapshot::class.java) ?: return null
            if (parsed.version != 1 || !parsed.hasCoreData()) null else parsed
        }.getOrNull()
    }

    fun save(snapshot: CatalogSnapshot) {
        runCatching {
            if (!snapshot.hasCoreData()) return
            val trimmed = snapshot.copy(
                version = 1,
                savedAt = System.currentTimeMillis(),
                popularTracks = snapshot.popularTracks.take(40),
                albums = snapshot.albums.take(30),
                genres = snapshot.genres.take(60)
            )
            val tmpFile = File(cacheFile.parentFile, "${cacheFile.name}.tmp")
            tmpFile.writeText(gson.toJson(trimmed), Charsets.UTF_8)
            if (!tmpFile.renameTo(cacheFile)) {
                cacheFile.writeText(gson.toJson(trimmed), Charsets.UTF_8)
                tmpFile.delete()
            }
        }
    }
}
