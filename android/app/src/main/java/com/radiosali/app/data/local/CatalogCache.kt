package com.radiosali.app.data.local

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.google.gson.Gson
import com.radiosali.app.domain.model.*
import java.io.File

@Keep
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

    @Suppress("UNCHECKED_CAST")
    fun sanitized(): CatalogSnapshot {
        val safeLive = ((liveChannels as List<RadioChannel?>?) ?: emptyList()).filterNotNull().filter {
            !(it.slug as String?).isNullOrBlank()
        }
        val safePlaylists = ((playlists as List<RadioChannel?>?) ?: emptyList()).filterNotNull().filter {
            !(it.slug as String?).isNullOrBlank()
        }
        val safeFeatured = ((featuredTracks as List<RadioTrack?>?) ?: emptyList()).filterNotNull().filter {
            !(it.title as String?).isNullOrBlank() && !(it.url as String?).isNullOrBlank()
        }
        val safeRecent = ((recentTracks as List<RadioTrack?>?) ?: emptyList()).filterNotNull().filter {
            !(it.title as String?).isNullOrBlank() && !(it.url as String?).isNullOrBlank()
        }
        val safePopular = ((popularTracks as List<RadioTrack?>?) ?: emptyList()).filterNotNull().filter {
            !(it.title as String?).isNullOrBlank() && !(it.url as String?).isNullOrBlank()
        }
        val safeAlbums = ((albums as List<RadioAlbum?>?) ?: emptyList()).filterNotNull().filter {
            !(it.slug as String?).isNullOrBlank()
        }
        val safeArtists = ((artists as List<RadioArtist?>?) ?: emptyList()).filterNotNull().filter {
            !(it.slug as String?).isNullOrBlank()
        }
        val safeGenres = ((genres as List<RadioGenre?>?) ?: emptyList()).filterNotNull().filter {
            !(it.name as String?).isNullOrBlank()
        }
        val safePodcasts = ((podcasts as List<RadioPodcast?>?) ?: emptyList()).filterNotNull().filter {
            !(it.slug as String?).isNullOrBlank()
        }
        val safeAudiobooks = ((audiobooks as List<RadioAudiobook?>?) ?: emptyList()).filterNotNull().filter {
            !(it.slug as String?).isNullOrBlank()
        }
        val safeBanners = buildMap<String, CentralBannerSlot> {
            ((bannerSlots as Map<String, CentralBannerSlot?>?) ?: emptyMap()).forEach { (k, v) ->
                val cleanKey = (k as String?)?.trim()
                if (!cleanKey.isNullOrBlank() && v != null) {
                    put(cleanKey, v)
                }
            }
        }
        return CatalogSnapshot(
            version = version,
            savedAt = savedAt,
            liveChannels = safeLive,
            playlists = safePlaylists,
            featuredTracks = safeFeatured,
            recentTracks = safeRecent,
            popularTracks = safePopular,
            albums = safeAlbums,
            artists = safeArtists,
            artistsTotal = artistsTotal.coerceAtLeast(safeArtists.size),
            genres = safeGenres,
            podcasts = safePodcasts,
            podcastsTotal = podcastsTotal.coerceAtLeast(safePodcasts.size),
            audiobooks = safeAudiobooks,
            audiobooksTotal = audiobooksTotal.coerceAtLeast(safeAudiobooks.size),
            bannerSlots = safeBanners
        )
    }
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
        return try {
            if (!cacheFile.exists() || cacheFile.length() == 0L) return null
            val raw = cacheFile.readText(Charsets.UTF_8)
            if (raw.isBlank()) {
                cacheFile.delete()
                return null
            }
            val parsed = gson.fromJson(raw, CatalogSnapshot::class.java)
            if (parsed == null || parsed.version != 1) {
                cacheFile.delete()
                return null
            }
            val clean = parsed.sanitized()
            if (!clean.hasCoreData()) {
                cacheFile.delete()
                null
            } else {
                clean
            }
        } catch (t: Throwable) {
            Log.w("RadiosaliCache", "op=catalog_cache_load ex=${t.javaClass.name} msg=${t.message.orEmpty()}")
            runCatching { cacheFile.delete() }
            null
        }
    }

    fun save(snapshot: CatalogSnapshot) {
        try {
            val clean = snapshot.sanitized()
            if (!clean.hasCoreData()) return
            val trimmed = clean.copy(
                version = 1,
                savedAt = System.currentTimeMillis(),
                popularTracks = clean.popularTracks.take(40),
                albums = clean.albums.take(30),
                genres = clean.genres.take(60)
            )
            val encoded = gson.toJson(trimmed)
            val tmpFile = File(cacheFile.parentFile, "${cacheFile.name}.tmp")
            tmpFile.writeText(encoded, Charsets.UTF_8)
            if (!tmpFile.renameTo(cacheFile)) {
                cacheFile.writeText(encoded, Charsets.UTF_8)
                tmpFile.delete()
            }
        } catch (t: Throwable) {
            Log.w("RadiosaliCache", "op=catalog_cache_save ex=${t.javaClass.name} msg=${t.message.orEmpty()}")
        }
    }
}
