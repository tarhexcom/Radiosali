package com.radiosali.app.domain.model

import com.google.gson.annotations.SerializedName

enum class PlayableKind {
    TRACK, LIVE, PODCAST, AUDIOBOOK, AD
}

data class ArtistRef(
    val name: String,
    val slug: String
)

data class PlayableItem(
    val uid: String,
    val id: String,
    val kind: PlayableKind,
    val title: String,
    val artist: String,
    val artistSlug: String? = null,
    val artists: List<ArtistRef> = emptyList(),
    val subtitle: String? = null,
    val coverUrl: String? = null,
    val url: String,
    val directUrl: String? = null,
    val mirrors: List<String> = emptyList(),
    val durationSeconds: Int? = null,
    val lyrics: String? = null,
    val channelSlug: String? = null,
    val channelName: String? = null,
    val style: String? = null,
    val description: String? = null,
    val adKind: String? = null,
    val adPlacement: String? = null,
    val telemetryToken: String? = null,
    val ctaText: String? = null,
    val ctaUrl: String? = null
)

/**
 * Guards against Gson/R8 leaving non-null Kotlin fields null when deserializing persisted JSON.
 */
@Suppress("UNCHECKED_CAST")
fun PlayableItem?.sanitizeOrNull(): PlayableItem? {
    val raw = this ?: return null
    val safeUid = (raw.uid as String?)?.trim().orEmpty()
    val safeId = (raw.id as String?)?.trim().orEmpty()
    val safeKind = (raw.kind as PlayableKind?) ?: return null
    val safeUrl = (raw.url as String?)?.trim().orEmpty()
    if (safeUid.isEmpty() || safeUrl.isEmpty()) return null
    val safeTitle = (raw.title as String?)?.trim().orEmpty().ifEmpty { "رادیوسالی" }
    val safeArtist = (raw.artist as String?)?.trim().orEmpty()
    val safeArtists = ((raw.artists as List<ArtistRef>?) ?: emptyList()).filterNotNull().filter {
        (it.name as String?) != null && (it.slug as String?) != null
    }
    val safeMirrors = ((raw.mirrors as List<String>?) ?: emptyList()).filterNotNull().filter { it.isNotBlank() }
    return raw.copy(
        uid = safeUid,
        id = safeId.ifEmpty { safeUid },
        kind = safeKind,
        title = safeTitle,
        artist = safeArtist,
        artists = safeArtists,
        url = safeUrl,
        mirrors = safeMirrors
    )
}

data class AdScheduleRule(
    val kind: String = "voleh",
    @SerializedName("every_n_tracks") val everyNTracks: Int = 0,
    @SerializedName("ad_id") val adId: Int? = null,
    val enabled: Boolean = true,
    val placement: String? = null
)

data class CentralAdPolicy(
    val enabled: Boolean = false,
    @SerializedName("ads_disabled") val adsDisabled: Boolean = false,
    @SerializedName("every_n_tracks") val everyNTracks: Int = 0,
    @SerializedName("every_m_minutes") val everyMMinutes: Int = 0,
    @SerializedName("live_break_minutes") val liveBreakMinutes: Int = 0,
    @SerializedName("opening_ad") val openingAd: Boolean = false,
    @SerializedName("pre_roll") val preRoll: Boolean = false,
    @SerializedName("pre_roll_once_per_session") val preRollOncePerSession: Boolean = true,
    @SerializedName("mid_roll") val midRoll: Boolean = false,
    val schedules: List<AdScheduleRule> = emptyList()
)

data class CentralBannerSlot(
    val slotId: String = "",
    val enabled: Boolean = true,
    val label: String? = null,
    val title: String = "",
    val subtitle: String? = null,
    val ctaText: String? = null,
    val linkUrl: String? = null,
    val imageUrl: String? = null,
    val variant: String = "mint",
    val targetTab: String? = null,
    val dimensions: String? = null
)

data class RadioChannel(
    val id: Int = 0,
    val name: String = "",
    val slug: String = "",
    val mode: String = "playlist",
    val style: String? = null,
    val description: String? = null,
    @SerializedName("banner_url") val bannerUrl: String? = null,
    @SerializedName("banner_covers") val bannerCovers: List<String> = emptyList(),
    @SerializedName("play_count") val playCount: Int? = null,
    @SerializedName("parent_id") val parentId: Int? = null,
    @SerializedName("parent_slug") val parentSlug: String? = null,
    @SerializedName("has_children") val hasChildren: Boolean = false,
    @SerializedName("children_count") val childrenCount: Int = 0,
    val hub: Boolean = false,
    val children: List<RadioChannel> = emptyList()
)

data class RadioTrack(
    val id: Int = 0,
    val title: String = "",
    val artist: String = "",
    @SerializedName("artist_slug") val artistSlug: String? = null,
    val artists: List<ArtistRef>? = null,
    val album: String? = null,
    @SerializedName("cover_url") val coverUrl: String? = null,
    @SerializedName("duration_seconds") val durationSeconds: Int? = null,
    @SerializedName("play_count") val playCount: Int? = null,
    val url: String = "",
    @SerializedName("direct_url") val directUrl: String? = null,
    val mirrors: List<String>? = null,
    val lyrics: String? = null
)

data class RadioAlbum(
    val id: Int = 0,
    val title: String = "",
    val slug: String = "",
    @SerializedName("image_url") val imageUrl: String? = null,
    @SerializedName("tracks_count") val tracksCount: Int? = null,
    @SerializedName("is_single") val isSingle: Boolean = false,
    @SerializedName("released_at") val releasedAt: String? = null,
    val artists: List<ArtistRef>? = null
)

data class RadioAlbumDetail(
    val id: Int = 0,
    val title: String = "",
    val slug: String = "",
    @SerializedName("image_url") val imageUrl: String? = null,
    @SerializedName("tracks_count") val tracksCount: Int? = null,
    @SerializedName("released_at") val releasedAt: String? = null,
    val artists: List<ArtistRef>? = null,
    val tracks: List<RadioTrack> = emptyList()
)

data class RadioArtist(
    val id: Int = 0,
    val name: String = "",
    val slug: String = "",
    @SerializedName("image_url") val imageUrl: String? = null,
    @SerializedName("tracks_count") val tracksCount: Int? = null,
    @SerializedName("albums_count") val albumsCount: Int? = null,
    @SerializedName("singles_count") val singlesCount: Int? = null,
    val bio: String? = null
)

data class TracksMeta(
    val total: Int? = null,
    val page: Int? = null,
    @SerializedName("has_more") val hasMore: Boolean = false
)

data class RadioArtistDetail(
    val id: Int = 0,
    val name: String = "",
    val slug: String = "",
    @SerializedName("image_url") val imageUrl: String? = null,
    @SerializedName("tracks_count") val tracksCount: Int? = null,
    @SerializedName("albums_count") val albumsCount: Int? = null,
    @SerializedName("singles_count") val singlesCount: Int? = null,
    val bio: String? = null,
    val tracks: List<RadioTrack> = emptyList(),
    @SerializedName("tracks_meta") val tracksMeta: TracksMeta? = null,
    val albums: List<RadioAlbum>? = null,
    val singles: List<RadioAlbum>? = null,
    @SerializedName("similar_artists") val similarArtists: List<RadioArtist>? = null
)

data class RadioGenre(
    val name: String = "",
    val slug: String = "",
    @SerializedName("tracks_count") val tracksCount: Int = 0
)

data class RadioGenreDetail(
    val name: String = "",
    val slug: String = "",
    @SerializedName("tracks_count") val tracksCount: Int = 0,
    val tracks: List<RadioTrack> = emptyList()
)

data class RadioPodcast(
    val id: Int = 0,
    val slug: String = "",
    val title: String = "",
    val description: String? = null,
    @SerializedName("cover_url") val coverUrl: String? = null,
    val image: String? = null,
    @SerializedName("author_name") val authorName: String? = null,
    @SerializedName("episode_count") val episodeCount: Int? = null
)

data class RadioPodcastEpisode(
    val id: Int = 0,
    val slug: String = "",
    val title: String = "",
    val description: String? = null,
    @SerializedName("cover_url") val coverUrl: String? = null,
    val image: String? = null,
    @SerializedName("duration_seconds") val durationSeconds: Int? = null,
    @SerializedName("show_title") val showTitle: String? = null,
    val artist: String? = null,
    val url: String = "",
    @SerializedName("direct_url") val directUrl: String? = null
)

data class RadioPodcastDetail(
    val id: Int = 0,
    val slug: String = "",
    val title: String = "",
    val description: String? = null,
    @SerializedName("cover_url") val coverUrl: String? = null,
    val image: String? = null,
    @SerializedName("author_name") val authorName: String? = null,
    @SerializedName("episode_count") val episodeCount: Int? = null,
    val episodes: List<RadioPodcastEpisode> = emptyList()
)

data class RadioAudiobook(
    val id: Int = 0,
    val slug: String = "",
    val title: String = "",
    val description: String? = null,
    @SerializedName("cover_url") val coverUrl: String? = null,
    val image: String? = null,
    @SerializedName("author_name") val authorName: String? = null,
    @SerializedName("chapter_count") val chapterCount: Int? = null
)

data class RadioAudiobookChapter(
    val id: Int = 0,
    val slug: String = "",
    val title: String = "",
    val description: String? = null,
    @SerializedName("cover_url") val coverUrl: String? = null,
    val image: String? = null,
    @SerializedName("duration_seconds") val durationSeconds: Int? = null,
    @SerializedName("book_title") val bookTitle: String? = null,
    val artist: String? = null,
    val url: String = "",
    @SerializedName("direct_url") val directUrl: String? = null
)

data class RadioAudiobookDetail(
    val id: Int = 0,
    val slug: String = "",
    val title: String = "",
    val description: String? = null,
    @SerializedName("cover_url") val coverUrl: String? = null,
    val image: String? = null,
    @SerializedName("author_name") val authorName: String? = null,
    @SerializedName("chapter_count") val chapterCount: Int? = null,
    val chapters: List<RadioAudiobookChapter> = emptyList()
)

data class SearchResults(
    val q: String = "",
    val artists: List<RadioArtist> = emptyList(),
    val tracks: List<RadioTrack> = emptyList(),
    val channels: List<RadioChannel> = emptyList(),
    val podcasts: List<RadioPodcast> = emptyList(),
    val audiobooks: List<RadioAudiobook> = emptyList()
)

data class LyricLine(
    val timeSeconds: Double,
    val text: String
)

enum class AppTab { HOME, EXPLORE, LIVE, SPOKEN, LIBRARY, PROFILE }

enum class ExploreSection { CATEGORIES, SEARCH, PLAYLISTS, ALBUMS, ARTISTS, TRACKS }

sealed interface DetailRoute {
    data class Playlist(val slug: String, val title: String, val channel: RadioChannel? = null) : DetailRoute
    data class Artist(val slug: String, val title: String) : DetailRoute
    data class Album(val slug: String, val title: String) : DetailRoute
    data class Podcast(val slug: String, val title: String) : DetailRoute
    data class Audiobook(val slug: String, val title: String) : DetailRoute
    data class Genre(val slug: String, val title: String) : DetailRoute
}

data class UserPlaylistUi(
    val id: String,
    val name: String,
    val createdAt: Long,
    val items: List<PlayableItem>
)

data class OfflineDownloadUi(
    val uid: String,
    val item: PlayableItem,
    val status: String, // downloading | completed | failed
    val progress: Int,
    val localPath: String? = null,
    val bytes: Long = 0L,
    val error: String? = null
)
