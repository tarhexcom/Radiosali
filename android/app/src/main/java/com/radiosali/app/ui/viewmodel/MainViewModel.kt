package com.radiosali.app.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.google.gson.JsonParseException
import com.radiosali.app.RadiosaliApplication
import com.radiosali.app.data.local.CatalogSnapshot
import com.radiosali.app.data.local.LikedEntity
import com.radiosali.app.data.local.RecentEntity
import com.radiosali.app.data.local.SearchHistoryEntity
import com.radiosali.app.data.local.UserPlaylistEntity
import com.radiosali.app.data.remote.BannerEngine
import com.radiosali.app.data.remote.LiveChannelErrorKind
import com.radiosali.app.data.remote.LiveChannelParser
import com.radiosali.app.data.remote.LiveChannelsResult
import com.radiosali.app.data.remote.NetworkModule
import com.radiosali.app.domain.model.*
import com.radiosali.app.domain.util.BackupImportSummary
import com.radiosali.app.domain.util.DeepLinkTarget
import com.radiosali.app.domain.util.LibraryBackupCodec
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import java.io.IOException
import java.util.UUID

data class CatalogUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val liveLoading: Boolean = true,
    val liveError: String? = null,
    val liveErrorKind: LiveChannelErrorKind? = null,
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
    val podcastsPage: Int = 1,
    val podcastsTotal: Int = 0,
    val podcastsHasMore: Boolean = false,
    val podcastsLoadingMore: Boolean = false,
    val audiobooks: List<RadioAudiobook> = emptyList(),
    val audiobooksPage: Int = 1,
    val audiobooksTotal: Int = 0,
    val audiobooksHasMore: Boolean = false,
    val audiobooksLoadingMore: Boolean = false,
    val bannerSlots: Map<String, CentralBannerSlot> = emptyMap()
)

class MainViewModel(private val app: RadiosaliApplication) : ViewModel() {
    private val api = NetworkModule.api
    private val dao = app.database.libraryDao()
    private val prefs = app.preferences
    private val gson = Gson()

    val isDarkTheme: StateFlow<Boolean> = prefs.isDarkTheme
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val language: StateFlow<String> = prefs.language
        .stateIn(viewModelScope, SharingStarted.Eagerly, "fa")

    val bannerEndpoint: StateFlow<String> = prefs.bannerEndpoint
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    val recentPlaylistSlugs: StateFlow<List<String>> = prefs.recentPlaylistSlugs
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val pinnedIntlIds: StateFlow<List<String>> = prefs.pinnedIntlIds
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _catalog = MutableStateFlow(CatalogUiState())
    val catalog: StateFlow<CatalogUiState> = _catalog.asStateFlow()

    private val _activeTab = MutableStateFlow(AppTab.HOME)
    val activeTab: StateFlow<AppTab> = _activeTab.asStateFlow()

    private val _exploreSection = MutableStateFlow(ExploreSection.CATEGORIES)
    val exploreSection: StateFlow<ExploreSection> = _exploreSection.asStateFlow()

    private val _exploreQuery = MutableStateFlow("")
    val exploreQuery: StateFlow<String> = _exploreQuery.asStateFlow()

    private val _detailStack = MutableStateFlow<List<DetailRoute>>(emptyList())
    val detailStack: StateFlow<List<DetailRoute>> = _detailStack.asStateFlow()

    // Live AJAX Header Search
    private val _headerQuery = MutableStateFlow("")
    val headerQuery: StateFlow<String> = _headerQuery.asStateFlow()

    private val _headerSearchResults = MutableStateFlow<SearchResults?>(null)
    val headerSearchResults: StateFlow<SearchResults?> = _headerSearchResults.asStateFlow()

    private val _headerSearchLoading = MutableStateFlow(false)
    val headerSearchLoading: StateFlow<Boolean> = _headerSearchLoading.asStateFlow()

    private var headerSearchJob: Job? = null

    private val _playlistPickerItem = MutableStateFlow<PlayableItem?>(null)
    val playlistPickerItem: StateFlow<PlayableItem?> = _playlistPickerItem.asStateFlow()

    val likedItems: StateFlow<List<PlayableItem>> = dao.observeLiked().map { list ->
        list.mapNotNull {
            runCatching { gson.fromJson(it.payloadJson, PlayableItem::class.java).sanitizeOrNull() }.getOrNull()
        }.distinctBy { it.uid }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val recentItems: StateFlow<List<PlayableItem>> = dao.observeRecent().map { list ->
        list.mapNotNull {
            runCatching { gson.fromJson(it.payloadJson, PlayableItem::class.java).sanitizeOrNull() }.getOrNull()
        }.distinctBy { it.uid }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val downloads: StateFlow<List<OfflineDownloadUi>> = app.downloadManager.downloads
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val userPlaylists: StateFlow<List<UserPlaylistUi>> = dao.observeUserPlaylists().map { list ->
        list.map { entity ->
            val items: List<PlayableItem> = try {
                gson.fromJson(entity.itemsJson, Array<PlayableItem?>::class.java)
                    ?.mapNotNull { it.sanitizeOrNull() }
                    .orEmpty()
            } catch (e: Exception) {
                Log.w("RadiosaliLive", LiveChannelParser.formatDiagnosticLog("parse_user_playlist", "Library", error = e))
                emptyList()
            }
            UserPlaylistUi(entity.id, entity.name, entity.createdAt, items)
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val searchHistory: StateFlow<List<String>> = dao.observeSearchHistory()
        .map { list -> list.map { it.query } }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    init {
        val cached = runCatching { app.catalogCache.load() }.getOrNull()
        if (cached != null) {
            runCatching {
                _catalog.value = CatalogUiState(
                    loading = false,
                    liveLoading = false,
                    liveChannels = cached.liveChannels,
                    playlists = cached.playlists,
                    featuredTracks = cached.featuredTracks,
                    recentTracks = cached.recentTracks,
                    popularTracks = cached.popularTracks,
                    albums = cached.albums,
                    artists = cached.artists,
                    artistsTotal = cached.artistsTotal,
                    genres = cached.genres,
                    podcasts = cached.podcasts,
                    podcastsTotal = cached.podcastsTotal.coerceAtLeast(cached.podcasts.size),
                    audiobooks = cached.audiobooks,
                    audiobooksTotal = cached.audiobooksTotal.coerceAtLeast(cached.audiobooks.size),
                    bannerSlots = cached.bannerSlots
                )
                val cachedSlug = cached.playlists.firstOrNull { !it.hub }?.slug
                    ?: cached.playlists.firstOrNull()?.slug
                    ?: cached.liveChannels.firstOrNull()?.slug
                if (!cachedSlug.isNullOrBlank()) {
                    app.playerController.setDefaultPolicySlug(cachedSlug)
                }
            }
        }
        loadCatalog()
    }

    private suspend fun fetchLiveChannelsResult(): LiveChannelsResult {
        return try {
            val response = api.getChannelsRaw(mode = "live", sort = "popular")
            val contentType = response.headers()["Content-Type"]
            val httpCode = response.code()
            if (!response.isSuccessful) {
                val msg = "خطای سرور در دریافت کانال‌های زنده (کد $httpCode)"
                Log.e(
                    "RadiosaliLive",
                    LiveChannelParser.formatDiagnosticLog(
                        operation = "fetch_live_channels",
                        screen = "LiveRadioScreen",
                        httpCode = httpCode,
                        contentType = contentType,
                        extra = "non_2xx"
                    )
                )
                return LiveChannelsResult.Error(
                    kind = LiveChannelErrorKind.HTTP,
                    message = msg,
                    httpCode = httpCode,
                    contentType = contentType
                )
            }

            val rawBody = response.body()?.string()
            if (rawBody.isNullOrBlank()) {
                val parseEx = JsonParseException("Empty body returned with HTTP $httpCode")
                Log.e(
                    "RadiosaliLive",
                    LiveChannelParser.formatDiagnosticLog(
                        operation = "fetch_live_channels",
                        screen = "LiveRadioScreen",
                        error = parseEx,
                        httpCode = httpCode,
                        contentType = contentType
                    ),
                    parseEx
                )
                return LiveChannelsResult.Error(
                    kind = LiveChannelErrorKind.PARSE,
                    message = "پاسخ خالی از سرور کانال‌های زنده دریافت شد.",
                    httpCode = httpCode,
                    contentType = contentType,
                    cause = parseEx
                )
            }

            val parsed = LiveChannelParser.parseResponse(rawBody, gson)
            Log.i(
                "RadiosaliLive",
                LiveChannelParser.formatDiagnosticLog(
                    operation = "fetch_live_channels",
                    screen = "LiveRadioScreen",
                    httpCode = httpCode,
                    contentType = contentType,
                    extra = "channels=${parsed.size}"
                )
            )
            LiveChannelsResult.Success(parsed)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: IOException) {
            Log.e(
                "RadiosaliLive",
                LiveChannelParser.formatDiagnosticLog(
                    operation = "fetch_live_channels",
                    screen = "LiveRadioScreen",
                    error = e,
                    extra = "network_io"
                ),
                e
            )
            LiveChannelsResult.Error(
                kind = LiveChannelErrorKind.NETWORK,
                message = "خطا در اتصال به اینترنت یا سرور رادیوسالی.",
                cause = e
            )
        } catch (e: Exception) {
            Log.e(
                "RadiosaliLive",
                LiveChannelParser.formatDiagnosticLog(
                    operation = "fetch_live_channels",
                    screen = "LiveRadioScreen",
                    error = e,
                    extra = "parse_or_runtime"
                ),
                e
            )
            LiveChannelsResult.Error(
                kind = LiveChannelErrorKind.PARSE,
                message = "خطا در پردازش اطلاعات کانال‌های زنده.",
                cause = e
            )
        }
    }

    private suspend fun <T> safeCatalogCall(op: String, block: suspend () -> T): T? {
        return try {
            block()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.e(
                "RadiosaliCatalog",
                LiveChannelParser.formatDiagnosticLog(operation = op, screen = "Catalog", error = e),
                e
            )
            null
        }
    }

    fun retryLiveChannels() {
        viewModelScope.launch {
            _catalog.value = _catalog.value.copy(liveLoading = true, liveError = null, liveErrorKind = null)
            when (val res = fetchLiveChannelsResult()) {
                is LiveChannelsResult.Success -> {
                    _catalog.value = _catalog.value.copy(
                        liveLoading = false,
                        liveError = null,
                        liveErrorKind = null,
                        liveChannels = res.channels
                    )
                    if (_catalog.value.playlists.isEmpty() && res.channels.isNotEmpty()) {
                        app.playerController.setDefaultPolicySlug(res.channels.first().slug)
                    }
                }
                is LiveChannelsResult.Error -> {
                    // Preserve any previously loaded live channels on failed refresh
                    _catalog.value = _catalog.value.copy(
                        liveLoading = false,
                        liveError = res.message,
                        liveErrorKind = res.kind
                    )
                }
            }
        }
    }

    fun loadCatalog() {
        viewModelScope.launch {
            val prev = _catalog.value
            val hasWarmData = prev.playlists.isNotEmpty() || prev.liveChannels.isNotEmpty() || prev.popularTracks.isNotEmpty()
            _catalog.value = prev.copy(loading = !hasWarmData, error = null, liveLoading = prev.liveChannels.isEmpty(), liveError = null, liveErrorKind = null)
            try {
                supervisorScope {
                    val liveDef = async { fetchLiveChannelsResult() }
                    val plDef = async { safeCatalogCall("get_playlists") { api.getChannels("playlist").data } }
                    val featDef = async { safeCatalogCall("get_featured") { api.getFeaturedTracks(15).data } }
                    val recDef = async { safeCatalogCall("get_recent") { api.getRecentTracks(15).data } }
                    val popDef = async { safeCatalogCall("get_popular") { api.getPopularTracks(60).data } }
                    val albDef = async { safeCatalogCall("get_albums") { api.getAlbums(60).data } }
                    val artDef = async { safeCatalogCall("get_artists") { api.getArtistsPage(page = 1, perPage = 24) } }
                    val genDef = async {
                        safeCatalogCall("get_genres") {
                            api.getGenres(80).data.filter { !it.name.startsWith("lang:", true) }
                        }
                    }
                    val podDef = async { safeCatalogCall("get_podcasts") { api.getPodcastsPage(1, 16) } }
                    val bookDef = async { safeCatalogCall("get_audiobooks") { api.getAudiobooksPage(1, 16) } }
                    val bannersDef = async {
                        safeCatalogCall("get_banners") {
                            BannerEngine.loadBannerSlots(app, prefs.bannerEndpoint.first())
                        }
                    }

                    val liveResult = liveDef.await()
                    val pls = plDef.await()
                    val feat = featDef.await()
                    val rec = recDef.await()
                    val pop = popDef.await()
                    val alb = albDef.await()
                    val artPage = artDef.await()
                    val gen = genDef.await()
                    val podPage = podDef.await()
                    val bookPage = bookDef.await()
                    val banners = bannersDef.await()

                    val nextLiveChannels = when (liveResult) {
                        is LiveChannelsResult.Success -> liveResult.channels
                        is LiveChannelsResult.Error -> prev.liveChannels
                    }
                    val nextLiveError = (liveResult as? LiveChannelsResult.Error)?.message
                    val nextLiveErrorKind = (liveResult as? LiveChannelsResult.Error)?.kind

                    val nextPlaylists = pls ?: prev.playlists
                    val defaultSlug = nextPlaylists.firstOrNull { !it.hub }?.slug
                        ?: nextPlaylists.firstOrNull()?.slug
                        ?: nextLiveChannels.firstOrNull()?.slug
                    if (!defaultSlug.isNullOrBlank()) {
                        app.playerController.setDefaultPolicySlug(defaultSlug)
                    }

                    val podData = podPage?.data ?: prev.podcasts
                    val podTotal = podPage?.total ?: prev.podcastsTotal.coerceAtLeast(podData.size)
                    val bookData = bookPage?.data ?: prev.audiobooks
                    val bookTotal = bookPage?.total ?: prev.audiobooksTotal.coerceAtLeast(bookData.size)

                    val allPrimaryFailed = liveResult is LiveChannelsResult.Error &&
                        pls == null && feat == null && rec == null && pop == null &&
                        prev.playlists.isEmpty() && prev.featuredTracks.isEmpty() && prev.liveChannels.isEmpty()

                    val updatedState = prev.copy(
                        loading = false,
                        error = if (allPrimaryFailed) "خطا در اتصال به سرور رادیوسالی" else null,
                        liveLoading = false,
                        liveError = nextLiveError,
                        liveErrorKind = nextLiveErrorKind,
                        liveChannels = nextLiveChannels,
                        playlists = nextPlaylists,
                        featuredTracks = feat ?: prev.featuredTracks,
                        recentTracks = rec ?: prev.recentTracks,
                        popularTracks = pop ?: prev.popularTracks,
                        albums = alb ?: prev.albums,
                        artists = artPage?.data ?: prev.artists,
                        artistsTotal = artPage?.total ?: prev.artistsTotal,
                        genres = gen ?: prev.genres,
                        podcasts = podData,
                        podcastsPage = podPage?.page ?: prev.podcastsPage,
                        podcastsTotal = podTotal,
                        podcastsHasMore = if (podPage != null) (podPage.hasNextPage || podTotal > podData.size) else prev.podcastsHasMore,
                        audiobooks = bookData,
                        audiobooksPage = bookPage?.page ?: prev.audiobooksPage,
                        audiobooksTotal = bookTotal,
                        audiobooksHasMore = if (bookPage != null) (bookPage.hasNextPage || bookTotal > bookData.size) else prev.audiobooksHasMore,
                        bannerSlots = banners ?: prev.bannerSlots
                    )
                    _catalog.value = updatedState
                    if (!allPrimaryFailed) {
                        viewModelScope.launch(Dispatchers.IO) {
                            app.catalogCache.save(
                                CatalogSnapshot(
                                    liveChannels = updatedState.liveChannels,
                                    playlists = updatedState.playlists,
                                    featuredTracks = updatedState.featuredTracks,
                                    recentTracks = updatedState.recentTracks,
                                    popularTracks = updatedState.popularTracks,
                                    albums = updatedState.albums,
                                    artists = updatedState.artists,
                                    artistsTotal = updatedState.artistsTotal,
                                    genres = updatedState.genres,
                                    podcasts = updatedState.podcasts,
                                    podcastsTotal = updatedState.podcastsTotal,
                                    audiobooks = updatedState.audiobooks,
                                    audiobooksTotal = updatedState.audiobooksTotal,
                                    bannerSlots = updatedState.bannerSlots
                                )
                            )
                        }
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                Log.e(
                    "RadiosaliLive",
                    LiveChannelParser.formatDiagnosticLog("load_catalog", "App", error = e),
                    e
                )
                _catalog.value = prev.copy(
                    loading = false,
                    liveLoading = false,
                    error = if (prev.liveChannels.isEmpty() && prev.playlists.isEmpty() && prev.featuredTracks.isEmpty()) {
                        "خطا در اتصال به سرور رادیوسالی"
                    } else null,
                    liveError = if (prev.liveChannels.isEmpty()) "خطا در دریافت کانال‌های زنده رادیوسالی." else prev.liveError
                )
            }
        }
    }

    fun loadMorePodcasts() {
        val current = _catalog.value
        if (current.podcastsLoadingMore || !current.podcastsHasMore) return
        _catalog.value = current.copy(podcastsLoadingMore = true)
        viewModelScope.launch {
            val nextPage = current.podcastsPage + 1
            val res = runCatching { api.getPodcastsPage(nextPage, 24) }.getOrNull()
            if (res != null && res.data.isNotEmpty()) {
                val merged = (current.podcasts + res.data).distinctBy { it.id }
                val total = if (res.total > 0) res.total else current.podcastsTotal
                _catalog.value = _catalog.value.copy(
                    podcasts = merged,
                    podcastsPage = nextPage,
                    podcastsTotal = total,
                    podcastsHasMore = res.hasNextPage || (total > 0 && merged.size < total),
                    podcastsLoadingMore = false
                )
            } else {
                _catalog.value = _catalog.value.copy(
                    podcastsHasMore = false,
                    podcastsLoadingMore = false
                )
            }
        }
    }

    fun loadMoreAudiobooks() {
        val current = _catalog.value
        if (current.audiobooksLoadingMore || !current.audiobooksHasMore) return
        _catalog.value = current.copy(audiobooksLoadingMore = true)
        viewModelScope.launch {
            val nextPage = current.audiobooksPage + 1
            val res = runCatching { api.getAudiobooksPage(nextPage, 24) }.getOrNull()
            if (res != null && res.data.isNotEmpty()) {
                val merged = (current.audiobooks + res.data).distinctBy { it.id }
                val total = if (res.total > 0) res.total else current.audiobooksTotal
                _catalog.value = _catalog.value.copy(
                    audiobooks = merged,
                    audiobooksPage = nextPage,
                    audiobooksTotal = total,
                    audiobooksHasMore = res.hasNextPage || (total > 0 && merged.size < total),
                    audiobooksLoadingMore = false
                )
            } else {
                _catalog.value = _catalog.value.copy(
                    audiobooksHasMore = false,
                    audiobooksLoadingMore = false
                )
            }
        }
    }

    fun refreshBannerSlots(endpoint: String) {
        viewModelScope.launch {
            prefs.setBannerEndpoint(endpoint)
            val slots = BannerEngine.loadBannerSlots(app, endpoint)
            _catalog.value = _catalog.value.copy(bannerSlots = slots)
        }
    }

    fun selectTab(tab: AppTab) {
        _activeTab.value = tab
        _detailStack.value = emptyList()
    }

    fun navigateExplore(section: ExploreSection, query: String = "") {
        _exploreSection.value = section
        if (query.isNotBlank()) _exploreQuery.value = query
        _activeTab.value = AppTab.EXPLORE
        _detailStack.value = emptyList()
    }

    fun openDetail(route: DetailRoute) {
        _detailStack.value = _detailStack.value + route
    }

    fun navigateBack() {
        val stack = _detailStack.value
        if (stack.isNotEmpty()) {
            _detailStack.value = stack.dropLast(1)
        }
    }

    fun openArtistByNameOrSlug(name: String, slug: String?) {
        app.playerController.setNowPlayingOpen(false)
        val cleanSlug = slug?.takeIf { it.isNotBlank() && it != "رادیو-نشان" }
        if (cleanSlug != null) {
            openDetail(DetailRoute.Artist(cleanSlug, name))
            return
        }
        viewModelScope.launch {
            val found = runCatching { api.search(name).data.artists }.getOrNull().orEmpty()
            val exact = found.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: found.firstOrNull()
            if (exact != null) {
                openDetail(DetailRoute.Artist(exact.slug, exact.name))
            } else {
                navigateExplore(ExploreSection.SEARCH, name)
            }
        }
    }

    fun onHeaderQueryChange(q: String) {
        _headerQuery.value = q
        headerSearchJob?.cancel()
        val trimmed = q.trim()
        if (trimmed.isEmpty()) {
            _headerSearchResults.value = null
            _headerSearchLoading.value = false
            return
        }
        headerSearchJob = viewModelScope.launch {
            _headerSearchLoading.value = true
            delay(220L)
            try {
                val res = api.search(trimmed).data
                _headerSearchResults.value = res
            } catch (_: Exception) {
                _headerSearchResults.value = null
            } finally {
                _headerSearchLoading.value = false
            }
        }
    }

    fun clearHeaderSearch() {
        _headerQuery.value = ""
        _headerSearchResults.value = null
        _headerSearchLoading.value = false
        headerSearchJob?.cancel()
    }

    fun saveSearchTerm(term: String) {
        val clean = term.trim()
        if (clean.length < 2) return
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertSearchHistory(SearchHistoryEntity(clean))
        }
    }

    fun clearSearchHistory() {
        viewModelScope.launch(Dispatchers.IO) { dao.clearSearchHistory() }
    }

    fun toggleTheme() {
        viewModelScope.launch { prefs.setDarkTheme(!isDarkTheme.value) }
    }

    fun toggleLanguage() {
        viewModelScope.launch { prefs.setLanguage(if (language.value == "fa") "en" else "fa") }
    }

    fun toggleLike(item: PlayableItem) {
        viewModelScope.launch(Dispatchers.IO) {
            val exists = likedItems.value.any { it.uid == item.uid }
            if (exists) dao.deleteLiked(item.uid)
            else dao.insertLiked(LikedEntity(item.uid, gson.toJson(item)))
        }
    }

    fun clearRecent() {
        viewModelScope.launch(Dispatchers.IO) { dao.clearRecent() }
    }

    fun recordRecentPlaylist(slug: String) {
        if (slug.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) { prefs.recordRecentPlaylist(slug) }
    }

    fun togglePinIntl(stationId: String) {
        if (stationId.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) { prefs.togglePinnedIntl(stationId) }
    }

    fun setPlaylistPickerItem(item: PlayableItem?) {
        _playlistPickerItem.value = item
    }

    fun handleDeepLink(target: DeepLinkTarget) {
        val route: DetailRoute? = when (target.type.lowercase()) {
            "playlist" -> DetailRoute.Playlist(target.slug, target.title, _catalog.value.playlists.firstOrNull { it.slug == target.slug })
            "artist" -> DetailRoute.Artist(target.slug, target.title)
            "album" -> DetailRoute.Album(target.slug, target.title)
            "podcast" -> DetailRoute.Podcast(target.slug, target.title)
            "audiobook" -> DetailRoute.Audiobook(target.slug, target.title)
            "genre" -> DetailRoute.Genre(target.slug, target.title)
            "live" -> {
                _activeTab.value = AppTab.LIVE
                _detailStack.value = emptyList()
                null
            }
            else -> null
        }
        if (route != null) {
            _detailStack.value = listOf(route)
        }
    }

    fun createUserPlaylist(name: String, initialItem: PlayableItem? = null) {
        val trimmed = name.trim().ifEmpty { "پلی‌لیست جدید" }
        val items = if (initialItem != null) listOf(initialItem) else emptyList()
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertUserPlaylist(
                UserPlaylistEntity(
                    id = "pl-${UUID.randomUUID()}",
                    name = trimmed,
                    itemsJson = gson.toJson(items)
                )
            )
        }
    }

    fun addTrackToUserPlaylist(playlistId: String, item: PlayableItem) {
        val pl = userPlaylists.value.firstOrNull { it.id == playlistId } ?: return
        if (pl.items.any { it.uid == item.uid }) return
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertUserPlaylist(
                UserPlaylistEntity(
                    id = pl.id,
                    name = pl.name,
                    itemsJson = gson.toJson(pl.items + item),
                    createdAt = pl.createdAt
                )
            )
        }
    }

    fun renameUserPlaylist(playlistId: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        val pl = userPlaylists.value.firstOrNull { it.id == playlistId } ?: return
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertUserPlaylist(
                UserPlaylistEntity(
                    id = pl.id,
                    name = trimmed,
                    itemsJson = gson.toJson(pl.items),
                    createdAt = pl.createdAt
                )
            )
        }
    }

    fun removeTrackFromUserPlaylist(playlistId: String, uid: String) {
        val pl = userPlaylists.value.firstOrNull { it.id == playlistId } ?: return
        val next = pl.items.filterNot { it.uid == uid }
        if (next.size == pl.items.size) return
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertUserPlaylist(
                UserPlaylistEntity(
                    id = pl.id,
                    name = pl.name,
                    itemsJson = gson.toJson(next),
                    createdAt = pl.createdAt
                )
            )
        }
    }

    fun moveTrackInUserPlaylist(playlistId: String, fromIdx: Int, toIdx: Int) {
        val pl = userPlaylists.value.firstOrNull { it.id == playlistId } ?: return
        if (fromIdx !in pl.items.indices || toIdx !in pl.items.indices || fromIdx == toIdx) return
        val copy = pl.items.toMutableList()
        val moved = copy.removeAt(fromIdx)
        copy.add(toIdx, moved)
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertUserPlaylist(
                UserPlaylistEntity(
                    id = pl.id,
                    name = pl.name,
                    itemsJson = gson.toJson(copy),
                    createdAt = pl.createdAt
                )
            )
        }
    }

    fun deleteUserPlaylist(playlistId: String) {
        viewModelScope.launch(Dispatchers.IO) { dao.deleteUserPlaylist(playlistId) }
    }

    fun exportLibraryBackupJson(): String {
        return LibraryBackupCodec.encode(
            likedItems = likedItems.value,
            userPlaylists = userPlaylists.value,
            recentItems = recentItems.value,
            pinnedIntlIds = pinnedIntlIds.value,
            resumeItems = app.resumeStore.entries.value,
            gson = gson
        )
    }

    suspend fun importLibraryBackupJson(raw: String): BackupImportSummary {
        val parsed = LibraryBackupCodec.decode(raw, gson)
        val existingLiked = likedItems.value.map { it.uid }.toSet()
        val existingPlaylists = userPlaylists.value.map { it.id }.toSet()
        val existingRecent = recentItems.value.map { it.uid }.toSet()

        val newLiked = parsed.likedItems.filter { it.uid !in existingLiked }
        val newPlaylists = parsed.userPlaylists.filter { it.id !in existingPlaylists }
        val newRecent = parsed.recentItems.filter { it.uid !in existingRecent }

        kotlinx.coroutines.withContext(Dispatchers.IO) {
            newLiked.forEach { item ->
                dao.insertLiked(LikedEntity(item.uid, gson.toJson(item)))
            }
            newPlaylists.forEach { pl ->
                dao.upsertUserPlaylist(
                    UserPlaylistEntity(
                        id = pl.id,
                        name = pl.name,
                        itemsJson = gson.toJson(pl.items),
                        createdAt = pl.createdAt
                    )
                )
            }
            newRecent.forEach { item ->
                dao.insertRecent(RecentEntity(item.uid, gson.toJson(item)))
            }
            if (parsed.pinnedIntlIds.isNotEmpty()) {
                prefs.mergePinnedIntl(parsed.pinnedIntlIds)
            }
            parsed.resumeItems.forEach { entry ->
                app.resumeStore.saveProgress(entry.item, entry.positionSeconds, entry.durationSeconds)
            }
        }
        return BackupImportSummary(
            likedAdded = newLiked.size,
            playlistsAdded = newPlaylists.size,
            recentAdded = newRecent.size
        )
    }

    class Factory(private val app: RadiosaliApplication) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(app) as T
        }
    }
}
