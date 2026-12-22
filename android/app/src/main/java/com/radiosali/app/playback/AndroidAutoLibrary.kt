package com.radiosali.app.playback

import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.google.gson.Gson
import com.radiosali.app.R
import com.radiosali.app.RadiosaliApplication
import com.radiosali.app.data.local.CatalogSnapshot
import com.radiosali.app.data.local.InternationalRadioCatalog
import com.radiosali.app.data.local.InternationalRadioStation
import com.radiosali.app.data.local.LikedEntity
import com.radiosali.app.data.remote.ApiResponseParser
import com.radiosali.app.data.remote.LiveChannelParser
import com.radiosali.app.data.remote.NetworkModule
import com.radiosali.app.data.remote.preferHttps
import com.radiosali.app.data.remote.toLivePlayable
import com.radiosali.app.data.remote.toPlayable
import com.radiosali.app.domain.model.PlayableItem
import com.radiosali.app.domain.model.PlayableKind
import com.radiosali.app.domain.model.RadioChannel
import com.radiosali.app.domain.model.RadioPodcast
import com.radiosali.app.domain.model.RadioPodcastDetail
import com.radiosali.app.domain.model.sanitizeOrNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Driver-safe Android Auto media browse tree, voice search, and playback resolver.
 *
 * Top-level tabs (4 items — optimal for car screens):
 *  1. رادیو زنده  (Radiosali live channels, Persian global stations, global music genres)
 *  2. پلی‌لیست‌ها (Curated playlists, popular tracks, recent tracks)
 *  3. پادکست‌ها   (Podcast shows and episodes using wrapped-or-raw API parser)
 *  4. کتابخانه من (Favorites, Offline downloads, Recently played, Pinned radio stations)
 */
class AndroidAutoLibrary(private val app: RadiosaliApplication) {

    companion object {
        private const val TAG = "RadiosaliAuto"

        const val ID_ROOT = "aa:root"
        const val ID_LIVE = "aa:live"
        const val ID_MUSIC = "aa:music"
        const val ID_PODCASTS = "aa:podcasts"
        const val ID_LIBRARY = "aa:library"

        const val ID_INTL_PERSIAN = "aa:intl_persian"
        const val ID_INTL_GENRES = "aa:intl_genres"
        const val ID_TRACKS_POPULAR = "aa:tracks_popular"
        const val ID_TRACKS_RECENT = "aa:tracks_recent"
        const val ID_LIKED = "aa:liked"
        const val ID_OFFLINE = "aa:offline"
        const val ID_RECENT = "aa:recent"
        const val ID_PINNED_INTL = "aa:pinned_intl"

        private const val PREFIX_INTL_GENRE = "aa:intl_genre:"
        private const val PREFIX_PLAYLIST = "aa:playlist:"
        private const val PREFIX_PODCAST = "aa:podcast:"

        private const val PREFIX_PLAY_LIVE = "aa:play_live:"
        private const val PREFIX_PLAY_INTL = "aa:play_intl:"
        private const val PREFIX_PLAY_OFFLINE = "aa:play_offline:"
        private const val PREFIX_PLAY_CACHED = "aa:play_item:"

        // Standard Android Auto content style contract keys
        const val EXTRA_CONTENT_STYLE_SUPPORTED = "android.media.browse.CONTENT_STYLE_SUPPORTED"
        const val EXTRA_CONTENT_STYLE_BROWSABLE = "android.media.browse.CONTENT_STYLE_BROWSABLE_HINT"
        const val EXTRA_CONTENT_STYLE_PLAYABLE = "android.media.browse.CONTENT_STYLE_PLAYABLE_HINT"
        const val CONTENT_STYLE_LIST = 1
        const val CONTENT_STYLE_GRID = 2

        private const val MAX_CAR_LIST_SIZE = 40
        private val CAR_MUSIC_GENRES = listOf(
            "pop", "rock", "jazz", "classical", "electronic",
            "ambient", "hiphop", "oldies", "folk"
        )
    }

    private val context: Context = app.applicationContext
    private val api = NetworkModule.api
    private val gson = Gson()
    private val dao = app.database.libraryDao()

    private val itemCache = ConcurrentHashMap<String, PlayableItem>()
    private val queueCache = ConcurrentHashMap<String, List<PlayableItem>>()
    private val channelCache = ConcurrentHashMap<String, RadioChannel>()
    private val searchCache = ConcurrentHashMap<String, List<MediaItem>>()

    private val defaultLogoUri: Uri = Uri.parse("android.resource://${context.packageName}/${R.drawable.radiosali_logo}")

    fun buildRootItem(): MediaItem {
        val extras = Bundle().apply {
            putBoolean(EXTRA_CONTENT_STYLE_SUPPORTED, true)
            putInt(EXTRA_CONTENT_STYLE_BROWSABLE, CONTENT_STYLE_LIST)
            putInt(EXTRA_CONTENT_STYLE_PLAYABLE, CONTENT_STYLE_LIST)
        }
        val metadata = MediaMetadata.Builder()
            .setTitle("radiosali")
            .setIsBrowsable(true)
            .setIsPlayable(false)
            .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED)
            .setExtras(extras)
            .build()
        return MediaItem.Builder()
            .setMediaId(ID_ROOT)
            .setMediaMetadata(metadata)
            .build()
    }

    fun getRootExtras(): Bundle = Bundle().apply {
        putBoolean(EXTRA_CONTENT_STYLE_SUPPORTED, true)
        putInt(EXTRA_CONTENT_STYLE_BROWSABLE, CONTENT_STYLE_LIST)
        putInt(EXTRA_CONTENT_STYLE_PLAYABLE, CONTENT_STYLE_LIST)
    }

    suspend fun getItem(mediaId: String): MediaItem? = withContext(Dispatchers.IO) {
        when (mediaId) {
            ID_ROOT -> buildRootItem()
            ID_LIVE -> folderItem(ID_LIVE, "رادیو زنده", "کانال‌های زنده و رادیوهای جهان", MediaMetadata.MEDIA_TYPE_FOLDER_RADIO_STATIONS, CONTENT_STYLE_LIST)
            ID_MUSIC -> folderItem(ID_MUSIC, "پلی‌لیست‌ها", "منتخب موسیقی و پرطرفدارها", MediaMetadata.MEDIA_TYPE_FOLDER_PLAYLISTS, CONTENT_STYLE_GRID)
            ID_PODCASTS -> folderItem(ID_PODCASTS, "پادکست‌ها", "پادکست‌های فارسی", MediaMetadata.MEDIA_TYPE_FOLDER_PODCASTS, CONTENT_STYLE_GRID)
            ID_LIBRARY -> folderItem(ID_LIBRARY, "کتابخانه من", "علاقه‌مندی، آفلاین و اخیر", MediaMetadata.MEDIA_TYPE_FOLDER_MIXED, CONTENT_STYLE_LIST)
            ID_INTL_PERSIAN -> folderItem(ID_INTL_PERSIAN, "رادیوهای فارسی جهان", "پخش زنده فارسی", MediaMetadata.MEDIA_TYPE_FOLDER_RADIO_STATIONS, CONTENT_STYLE_LIST)
            ID_INTL_GENRES -> folderItem(ID_INTL_GENRES, "رادیو موسیقی جهان", "بر اساس سبک موسیقی", MediaMetadata.MEDIA_TYPE_FOLDER_RADIO_STATIONS, CONTENT_STYLE_GRID)
            ID_TRACKS_POPULAR -> folderItem(ID_TRACKS_POPULAR, "آهنگ‌های پرطرفدار", "منتخب شنیده‌شده‌ها", MediaMetadata.MEDIA_TYPE_FOLDER_PLAYLISTS, CONTENT_STYLE_LIST)
            ID_TRACKS_RECENT -> folderItem(ID_TRACKS_RECENT, "تازه‌ترین آهنگ‌ها", "جدیدترین قطعات", MediaMetadata.MEDIA_TYPE_FOLDER_PLAYLISTS, CONTENT_STYLE_LIST)
            ID_LIKED -> folderItem(ID_LIKED, "علاقه‌مندی‌ها", "ذخیره‌شده‌های شما", MediaMetadata.MEDIA_TYPE_FOLDER_MIXED, CONTENT_STYLE_LIST)
            ID_OFFLINE -> folderItem(ID_OFFLINE, "پخش آفلاین", "بدون نیاز به اینترنت", MediaMetadata.MEDIA_TYPE_FOLDER_MIXED, CONTENT_STYLE_LIST)
            ID_RECENT -> folderItem(ID_RECENT, "پخش‌های اخیر", "آخرین شنیده‌ها", MediaMetadata.MEDIA_TYPE_FOLDER_MIXED, CONTENT_STYLE_LIST)
            ID_PINNED_INTL -> folderItem(ID_PINNED_INTL, "ایستگاه‌های نشان‌شده", "رادیوهای منتخب شما", MediaMetadata.MEDIA_TYPE_FOLDER_RADIO_STATIONS, CONTENT_STYLE_LIST)
            else -> itemCache[mediaId]?.let { playableToBrowseItem(mediaId, it) }
        }
    }

    suspend fun getChildren(parentId: String): List<MediaItem> = withContext(Dispatchers.IO) {
        try {
            when {
                parentId == ID_ROOT -> listOf(
                    folderItem(ID_LIVE, "رادیو زنده", "ایران و جهان", MediaMetadata.MEDIA_TYPE_FOLDER_RADIO_STATIONS, CONTENT_STYLE_LIST, R.drawable.ic_nav_radio),
                    folderItem(ID_MUSIC, "پلی‌لیست‌ها", "موسیقی و پرطرفدارها", MediaMetadata.MEDIA_TYPE_FOLDER_PLAYLISTS, CONTENT_STYLE_GRID, R.drawable.ic_nav_compass),
                    folderItem(ID_PODCASTS, "پادکست‌ها", "شنیدنی‌های فارسی", MediaMetadata.MEDIA_TYPE_FOLDER_PODCASTS, CONTENT_STYLE_GRID, R.drawable.ic_notification_radio),
                    folderItem(ID_LIBRARY, "کتابخانه من", "علاقه‌مندی و آفلاین", MediaMetadata.MEDIA_TYPE_FOLDER_MIXED, CONTENT_STYLE_LIST, R.drawable.ic_nav_library)
                )

                parentId == ID_LIVE -> loadLiveRootChildren()
                parentId == ID_INTL_PERSIAN -> loadIntlPersianStations()
                parentId == ID_INTL_GENRES -> loadIntlGenreFolders()
                parentId.startsWith(PREFIX_INTL_GENRE) -> loadIntlStationsByGenre(parentId.removePrefix(PREFIX_INTL_GENRE))

                parentId == ID_MUSIC -> loadMusicRootChildren()
                parentId == ID_TRACKS_POPULAR -> loadPopularTracks()
                parentId == ID_TRACKS_RECENT -> loadRecentTracks()
                parentId.startsWith(PREFIX_PLAYLIST) -> loadPlaylistTracks(parentId.removePrefix(PREFIX_PLAYLIST))

                parentId == ID_PODCASTS -> loadPodcastShows()
                parentId.startsWith(PREFIX_PODCAST) -> loadPodcastEpisodes(parentId.removePrefix(PREFIX_PODCAST))

                parentId == ID_LIBRARY -> listOf(
                    folderItem(ID_LIKED, "علاقه‌مندی‌ها", "ذخیره‌شده توسط شما", MediaMetadata.MEDIA_TYPE_FOLDER_MIXED, CONTENT_STYLE_LIST),
                    folderItem(ID_OFFLINE, "پخش آفلاین", "مناسب جاده و بدون اینترنت", MediaMetadata.MEDIA_TYPE_FOLDER_MIXED, CONTENT_STYLE_LIST),
                    folderItem(ID_RECENT, "پخش‌های اخیر", "ادامه شنیدن", MediaMetadata.MEDIA_TYPE_FOLDER_MIXED, CONTENT_STYLE_LIST),
                    folderItem(ID_PINNED_INTL, "ایستگاه‌های نشان‌شده", "رادیوهای بین‌المللی منتخب", MediaMetadata.MEDIA_TYPE_FOLDER_RADIO_STATIONS, CONTENT_STYLE_LIST)
                )
                parentId == ID_LIKED -> loadLikedItems()
                parentId == ID_OFFLINE -> loadOfflineItems()
                parentId == ID_RECENT -> loadRecentItems()
                parentId == ID_PINNED_INTL -> loadPinnedIntlStations()

                else -> emptyList()
            }
        } catch (t: Throwable) {
            Log.w(TAG, "op=get_children parent=$parentId ex=${t.javaClass.simpleName} msg=${t.message.orEmpty()}")
            emptyList()
        }
    }

    suspend fun search(query: String): List<MediaItem> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isEmpty()) return@withContext emptyList()
        val qLower = clean.lowercase()
        val results = mutableListOf<MediaItem>()

        // 1. Instant offline search across 19,915 international music stations
        runCatching {
            val stations = InternationalRadioCatalog.loadFromAssets(context)
            val matched = stations.asSequence()
                .filter {
                    it.n.lowercase().contains(qLower) ||
                        it.cn.lowercase().contains(qLower) ||
                        InternationalRadioCatalog.getGenreLabel(it.g).contains(clean) ||
                        InternationalRadioCatalog.getCountryLabel(it.c, it.cn).contains(clean)
                }
                .sortedByDescending { it.v }
                .take(15)
                .toList()
            val playables = matched.map { InternationalRadioCatalog.toPlayable(it) }
            matched.zip(playables).forEach { (station, playable) ->
                val mid = "$PREFIX_PLAY_INTL${station.id}"
                itemCache[mid] = playable
                queueCache[mid] = playables
                results.add(playableToBrowseItem(mid, playable))
            }
        }

        // 2. Live API search (radiosali channels, tracks, podcasts)
        runCatching {
            val remote = api.search(clean).data
            remote.channels.take(8).forEach { ch ->
                channelCache[ch.slug] = ch
                results.add(liveChannelToBrowseItem(ch))
            }
            val trackPlayables = remote.tracks.take(15).map { it.toPlayable() }
            trackPlayables.forEach { tr ->
                val mid = "$PREFIX_PLAY_CACHED${tr.uid}"
                itemCache[mid] = tr
                queueCache[mid] = trackPlayables
                results.add(playableToBrowseItem(mid, tr))
            }
            remote.podcasts.take(8).forEach { pod ->
                results.add(podcastShowToBrowseItem(pod))
            }
        }

        val finalItems = results.distinctBy { it.mediaId }.take(MAX_CAR_LIST_SIZE)
        searchCache[clean] = finalItems
        finalItems
    }

    fun getCachedSearchResults(query: String): List<MediaItem> =
        searchCache[query.trim()].orEmpty()

    suspend fun resolveMediaItems(requested: List<MediaItem>): Pair<List<MediaItem>, List<PlayableItem>> =
        withContext(Dispatchers.IO) {
            val resolvedMedia = mutableListOf<MediaItem>()
            var activeQueue: List<PlayableItem> = emptyList()

            for (req in requested) {
                val id = req.mediaId
                val playable = resolveSinglePlayable(id) ?: continue
                if (activeQueue.isEmpty()) {
                    activeQueue = queueCache[id] ?: listOf(playable)
                }
                val resolvedUri = resolvePlayableUri(playable) ?: continue
                resolvedMedia.add(buildPlayableMediaItem(id, playable, resolvedUri))
            }
            resolvedMedia to activeQueue
        }

    suspend fun getLastResumableMediaItem(): Pair<MediaItem, PlayableItem>? = withContext(Dispatchers.IO) {
        val saved = runCatching { app.lastSessionStore.load() }.getOrNull() ?: return@withContext null
        val item = saved.currentItem
        val uri = resolvePlayableUri(item) ?: return@withContext null
        val mid = when {
            item.uid.startsWith("intl:") -> "$PREFIX_PLAY_INTL${item.uid.removePrefix("intl:")}"
            item.kind == PlayableKind.LIVE && !item.channelSlug.isNullOrBlank() -> "$PREFIX_PLAY_LIVE${item.channelSlug}"
            else -> "$PREFIX_PLAY_CACHED${item.uid}"
        }
        itemCache[mid] = item
        queueCache[mid] = saved.queue.ifEmpty { listOf(item) }
        buildPlayableMediaItem(mid, item, uri) to item
    }

    suspend fun toggleLike(item: PlayableItem): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val existing = dao.getLikedByUid(item.uid)
            if (existing != null) {
                dao.deleteLiked(item.uid)
                false
            } else {
                dao.insertLiked(LikedEntity(uid = item.uid, payloadJson = gson.toJson(item)))
                true
            }
        }.getOrDefault(false)
    }

    suspend fun isLiked(uid: String): Boolean = withContext(Dispatchers.IO) {
        runCatching { dao.getLikedByUid(uid) != null }.getOrDefault(false)
    }

    private suspend fun resolveSinglePlayable(mediaId: String): PlayableItem? {
        return when {
            mediaId.startsWith(PREFIX_PLAY_LIVE) -> {
                val slug = mediaId.removePrefix(PREFIX_PLAY_LIVE)
                val cachedChannel = channelCache[slug]
                    ?: loadCatalogSnapshot()?.liveChannels?.firstOrNull { it.slug == slug }
                    ?: RadioChannel(slug = slug, name = slug, mode = "live")
                val liveNow = runCatching { api.getChannelNow(slug) }.getOrNull()
                liveNow?.toLivePlayable(cachedChannel)?.also { itemCache[mediaId] = it }
                    ?: itemCache[mediaId]
            }
            mediaId.startsWith(PREFIX_PLAY_INTL) -> {
                itemCache[mediaId]?.let { return it }
                val id = mediaId.removePrefix(PREFIX_PLAY_INTL)
                val station = runCatching {
                    InternationalRadioCatalog.loadFromAssets(context).firstOrNull { it.id == id }
                }.getOrNull() ?: return null
                InternationalRadioCatalog.toPlayable(station).also { itemCache[mediaId] = it }
            }
            mediaId.startsWith(PREFIX_PLAY_OFFLINE) -> {
                val uid = mediaId.removePrefix(PREFIX_PLAY_OFFLINE)
                val dl = runCatching { dao.getDownload(uid) }.getOrNull()
                val localPath = dl?.localPath
                val item = itemCache[mediaId]
                    ?: dl?.payloadJson?.let { runCatching { gson.fromJson(it, PlayableItem::class.java).sanitizeOrNull() }.getOrNull() }
                    ?: return null
                if (!localPath.isNullOrBlank() && File(localPath).exists()) {
                    item.copy(url = Uri.fromFile(File(localPath)).toString(), directUrl = Uri.fromFile(File(localPath)).toString())
                } else {
                    item
                }
            }
            else -> itemCache[mediaId]
        }
    }

    private suspend fun resolvePlayableUri(item: PlayableItem): Uri? {
        if (item.kind != PlayableKind.LIVE && item.kind != PlayableKind.AD) {
            val localPath = runCatching { dao.getDownload(item.uid)?.localPath }.getOrNull()
            if (!localPath.isNullOrBlank() && File(localPath).exists()) {
                return Uri.fromFile(File(localPath))
            }
        }
        val rawUrl = item.directUrl?.takeIf { it.isNotBlank() }
            ?: item.url.takeIf { it.isNotBlank() }
            ?: item.mirrors.firstOrNull { it.isNotBlank() }
            ?: return null
        val safeUrl = if (rawUrl.startsWith("file://")) rawUrl else rawUrl.preferHttps()
        return runCatching { Uri.parse(safeUrl) }.getOrNull()
    }

    private fun loadCatalogSnapshot(): CatalogSnapshot? =
        runCatching { app.catalogCache.load() }.getOrNull()

    private suspend fun loadLiveRootChildren(): List<MediaItem> {
        val items = mutableListOf<MediaItem>()
        val channels = runCatching {
            val resp = api.getChannelsRaw("live")
            if (resp.isSuccessful) {
                LiveChannelParser.parseChannelsResponse(resp.body()?.string().orEmpty())
            } else emptyList()
        }.getOrDefault(emptyList()).ifEmpty {
            loadCatalogSnapshot()?.liveChannels.orEmpty()
        }

        channels.take(MAX_CAR_LIST_SIZE).forEach { ch ->
            channelCache[ch.slug] = ch
            items.add(liveChannelToBrowseItem(ch))
        }

        items.add(folderItem(ID_INTL_PERSIAN, "رادیوهای فارسی جهان", "پخش زنده ۲۴ ساعته", MediaMetadata.MEDIA_TYPE_FOLDER_RADIO_STATIONS, CONTENT_STYLE_LIST))
        items.add(folderItem(ID_INTL_GENRES, "رادیو موسیقی جهان", "بر اساس سبک موسیقی", MediaMetadata.MEDIA_TYPE_FOLDER_RADIO_STATIONS, CONTENT_STYLE_GRID))
        return items
    }

    private suspend fun loadIntlPersianStations(): List<MediaItem> {
        val all = InternationalRadioCatalog.loadFromAssets(context)
        val persian = all.asSequence()
            .filter { it.l == "fa" || it.c == "IR" }
            .sortedByDescending { it.v }
            .take(MAX_CAR_LIST_SIZE)
            .toList()
        return stationsToBrowseItems(persian)
    }

    private fun loadIntlGenreFolders(): List<MediaItem> =
        CAR_MUSIC_GENRES.map { code ->
            folderItem(
                id = "$PREFIX_INTL_GENRE$code",
                title = InternationalRadioCatalog.getGenreLabel(code),
                subtitle = "رادیو زنده بین‌المللی",
                mediaType = MediaMetadata.MEDIA_TYPE_FOLDER_RADIO_STATIONS,
                style = CONTENT_STYLE_LIST
            )
        }

    private suspend fun loadIntlStationsByGenre(genre: String): List<MediaItem> {
        val all = InternationalRadioCatalog.loadFromAssets(context)
        val filtered = all.asSequence()
            .filter { it.g == genre }
            .sortedByDescending { it.v }
            .take(MAX_CAR_LIST_SIZE)
            .toList()
        return stationsToBrowseItems(filtered)
    }

    private suspend fun loadPinnedIntlStations(): List<MediaItem> {
        val pinned = runCatching { app.preferences.pinnedIntlIds.firstOrNull().orEmpty() }.getOrDefault(emptyList())
        if (pinned.isEmpty()) return emptyList()
        val pinnedSet = pinned.toSet()
        val all = InternationalRadioCatalog.loadFromAssets(context)
        val byId = all.associateBy { it.id }
        val ordered = pinned.mapNotNull { id -> if (id in pinnedSet) byId[id] else null }
        return stationsToBrowseItems(ordered.take(MAX_CAR_LIST_SIZE))
    }

    private fun stationsToBrowseItems(stations: List<InternationalRadioStation>): List<MediaItem> {
        val playables = stations.map { InternationalRadioCatalog.toPlayable(it) }
        return stations.zip(playables).map { (station, playable) ->
            val mid = "$PREFIX_PLAY_INTL${station.id}"
            itemCache[mid] = playable
            queueCache[mid] = playables
            playableToBrowseItem(mid, playable)
        }
    }

    private suspend fun loadMusicRootChildren(): List<MediaItem> {
        val items = mutableListOf(
            folderItem(ID_TRACKS_POPULAR, "آهنگ‌های پرطرفدار", "منتخب شنیده‌شده‌ها", MediaMetadata.MEDIA_TYPE_FOLDER_PLAYLISTS, CONTENT_STYLE_LIST),
            folderItem(ID_TRACKS_RECENT, "تازه‌ترین آهنگ‌ها", "جدیدترین قطعات", MediaMetadata.MEDIA_TYPE_FOLDER_PLAYLISTS, CONTENT_STYLE_LIST)
        )
        val playlists = loadCatalogSnapshot()?.playlists.orEmpty().ifEmpty {
            runCatching {
                val resp = api.getChannelsRaw("playlist", "popular", 1)
                if (resp.isSuccessful) {
                    LiveChannelParser.parseChannelsResponse(resp.body()?.string().orEmpty())
                } else emptyList()
            }.getOrDefault(emptyList())
        }
        playlists.take(24).forEach { pl ->
            channelCache[pl.slug] = pl
            items.add(
                folderItem(
                    id = "$PREFIX_PLAYLIST${pl.slug}",
                    title = pl.name.ifBlank { pl.slug },
                    subtitle = pl.style ?: "پلی‌لیست",
                    mediaType = MediaMetadata.MEDIA_TYPE_PLAYLIST,
                    style = CONTENT_STYLE_LIST,
                    artworkUrl = pl.bannerUrl
                )
            )
        }
        return items
    }

    private suspend fun loadPopularTracks(): List<MediaItem> {
        val tracks = runCatching { api.getPopularTracks(MAX_CAR_LIST_SIZE).data }.getOrDefault(emptyList())
            .ifEmpty { loadCatalogSnapshot()?.popularTracks.orEmpty() }
        val playables = tracks.take(MAX_CAR_LIST_SIZE).map { it.toPlayable() }
        return playablesToBrowseItems(playables)
    }

    private suspend fun loadRecentTracks(): List<MediaItem> {
        val tracks = runCatching { api.getRecentTracks(MAX_CAR_LIST_SIZE).data }.getOrDefault(emptyList())
            .ifEmpty { loadCatalogSnapshot()?.recentTracks.orEmpty() }
        val playables = tracks.take(MAX_CAR_LIST_SIZE).map { it.toPlayable() }
        return playablesToBrowseItems(playables)
    }

    private suspend fun loadPlaylistTracks(slug: String): List<MediaItem> {
        val body = runCatching { api.getChannelTracks(slug).data }.getOrNull() ?: return emptyList()
        val plName = body.channel?.name ?: channelCache[slug]?.name ?: slug
        val playables = body.tracks.take(MAX_CAR_LIST_SIZE).map {
            it.toPlayable().copy(channelSlug = slug, channelName = plName)
        }
        return playablesToBrowseItems(playables)
    }

    private suspend fun loadPodcastShows(): List<MediaItem> {
        val shows = loadCatalogSnapshot()?.podcasts.orEmpty().ifEmpty {
            runCatching { api.getPodcastsPage(1, 24).data }.getOrDefault(emptyList())
        }
        return shows.take(24).map { podcastShowToBrowseItem(it) }
    }

    private suspend fun loadPodcastEpisodes(slug: String): List<MediaItem> {
        val response = runCatching { api.getPodcastDetailRaw(slug) }.getOrNull() ?: return emptyList()
        if (!response.isSuccessful) return emptyList()
        val raw = response.body()?.string().orEmpty()
        val detail = runCatching {
            ApiResponseParser.parseWrappedOrRaw(raw, RadioPodcastDetail::class.java)
        }.getOrNull() ?: return emptyList()
        val summary = RadioPodcast(
            id = detail.id,
            slug = detail.slug.ifBlank { slug },
            title = detail.title,
            description = detail.description,
            coverUrl = detail.coverUrl,
            image = detail.image,
            authorName = detail.authorName,
            episodeCount = detail.episodeCount
        )
        val playables = detail.episodes.orEmpty()
            .filter { it.url.isNotBlank() || !it.directUrl.isNullOrBlank() }
            .take(MAX_CAR_LIST_SIZE)
            .map { it.toPlayable(summary) }
        return playablesToBrowseItems(playables)
    }

    private suspend fun loadLikedItems(): List<MediaItem> {
        val rows = runCatching { dao.observeLiked().firstOrNull().orEmpty() }.getOrDefault(emptyList())
        val playables = rows.mapNotNull { row ->
            runCatching { gson.fromJson(row.payloadJson, PlayableItem::class.java).sanitizeOrNull() }.getOrNull()
        }.distinctBy { it.uid }.take(MAX_CAR_LIST_SIZE)
        return playablesToBrowseItems(playables)
    }

    private suspend fun loadOfflineItems(): List<MediaItem> {
        val rows = runCatching { dao.observeDownloads().firstOrNull().orEmpty() }.getOrDefault(emptyList())
        val completed = rows.filter { row ->
            val path = row.localPath
            row.status == "completed" && !path.isNullOrBlank() && File(path).exists()
        }
        val playables = completed.mapNotNull { row ->
            runCatching { gson.fromJson(row.payloadJson, PlayableItem::class.java).sanitizeOrNull() }.getOrNull()
        }.distinctBy { it.uid }.take(MAX_CAR_LIST_SIZE)
        return playables.map { item ->
            val mid = "$PREFIX_PLAY_OFFLINE${item.uid}"
            itemCache[mid] = item
            queueCache[mid] = playables
            playableToBrowseItem(mid, item)
        }
    }

    private suspend fun loadRecentItems(): List<MediaItem> {
        val rows = runCatching { dao.observeRecent().firstOrNull().orEmpty() }.getOrDefault(emptyList())
        val playables = rows.mapNotNull { row ->
            runCatching { gson.fromJson(row.payloadJson, PlayableItem::class.java).sanitizeOrNull() }.getOrNull()
        }.distinctBy { it.uid }.take(MAX_CAR_LIST_SIZE)
        return playablesToBrowseItems(playables)
    }

    private fun playablesToBrowseItems(playables: List<PlayableItem>): List<MediaItem> =
        playables.map { item ->
            val mid = "$PREFIX_PLAY_CACHED${item.uid}"
            itemCache[mid] = item
            queueCache[mid] = playables
            playableToBrowseItem(mid, item)
        }

    private fun liveChannelToBrowseItem(ch: RadioChannel): MediaItem {
        val mid = "$PREFIX_PLAY_LIVE${ch.slug}"
        val art = ch.bannerUrl?.preferHttps()?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) } ?: defaultLogoUri
        val metadata = MediaMetadata.Builder()
            .setTitle(ch.name.ifBlank { ch.slug })
            .setArtist(ch.style?.takeIf { it.isNotBlank() } ?: "پخش زنده رادیوسالی")
            .setSubtitle("زنده")
            .setArtworkUri(art)
            .setIsBrowsable(false)
            .setIsPlayable(true)
            .setMediaType(MediaMetadata.MEDIA_TYPE_RADIO_STATION)
            .build()
        return MediaItem.Builder()
            .setMediaId(mid)
            .setMediaMetadata(metadata)
            .build()
    }

    private fun podcastShowToBrowseItem(pod: RadioPodcast): MediaItem =
        folderItem(
            id = "$PREFIX_PODCAST${pod.slug}",
            title = pod.title.ifBlank { pod.slug },
            subtitle = pod.authorName?.takeIf { it.isNotBlank() } ?: "پادکست فارسی",
            mediaType = MediaMetadata.MEDIA_TYPE_PODCAST,
            style = CONTENT_STYLE_LIST,
            artworkUrl = pod.coverUrl ?: pod.image
        )

    private fun playableToBrowseItem(mediaId: String, item: PlayableItem): MediaItem {
        val art = item.coverUrl?.preferHttps()?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) } ?: defaultLogoUri
        val mediaType = when (item.kind) {
            PlayableKind.LIVE -> MediaMetadata.MEDIA_TYPE_RADIO_STATION
            PlayableKind.PODCAST -> MediaMetadata.MEDIA_TYPE_PODCAST_EPISODE
            PlayableKind.AUDIOBOOK -> MediaMetadata.MEDIA_TYPE_AUDIO_BOOK_CHAPTER
            else -> MediaMetadata.MEDIA_TYPE_MUSIC
        }
        val subtitle = when (item.kind) {
            PlayableKind.LIVE -> item.subtitle ?: item.channelName ?: "پخش زنده"
            PlayableKind.PODCAST -> item.artist.ifBlank { "پادکست" }
            PlayableKind.AUDIOBOOK -> item.artist.ifBlank { "کتاب صوتی" }
            else -> item.artist.ifBlank { "radiosali" }
        }
        val metadata = MediaMetadata.Builder()
            .setTitle(item.title.ifBlank { "بدون عنوان" })
            .setArtist(subtitle)
            .setSubtitle(item.subtitle ?: item.channelName)
            .setArtworkUri(art)
            .setIsBrowsable(false)
            .setIsPlayable(true)
            .setMediaType(mediaType)
            .build()
        return MediaItem.Builder()
            .setMediaId(mediaId)
            .setMediaMetadata(metadata)
            .build()
    }

    private fun buildPlayableMediaItem(mediaId: String, item: PlayableItem, uri: Uri): MediaItem {
        val baseMeta = playableToBrowseItem(mediaId, item).mediaMetadata
        return MediaItem.Builder()
            .setMediaId(mediaId)
            .setUri(uri)
            .setMediaMetadata(baseMeta)
            .build()
    }

    private fun folderItem(
        id: String,
        title: String,
        subtitle: String,
        mediaType: Int,
        style: Int,
        iconRes: Int? = null,
        artworkUrl: String? = null
    ): MediaItem {
        val extras = Bundle().apply {
            putInt(EXTRA_CONTENT_STYLE_PLAYABLE, style)
            putInt(EXTRA_CONTENT_STYLE_BROWSABLE, style)
        }
        val artUri = when {
            !artworkUrl.isNullOrBlank() -> Uri.parse(artworkUrl.preferHttps())
            iconRes != null -> Uri.parse("android.resource://${context.packageName}/$iconRes")
            else -> defaultLogoUri
        }
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setArtworkUri(artUri)
            .setIsBrowsable(true)
            .setIsPlayable(false)
            .setMediaType(mediaType)
            .setExtras(extras)
            .build()
        return MediaItem.Builder()
            .setMediaId(id)
            .setMediaMetadata(metadata)
            .build()
    }
}
