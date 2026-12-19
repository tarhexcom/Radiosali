package com.radiosali.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.radiosali.app.RadiosaliApplication
import com.radiosali.app.data.local.LikedEntity
import com.radiosali.app.data.local.SearchHistoryEntity
import com.radiosali.app.data.local.UserPlaylistEntity
import com.radiosali.app.data.remote.BannerEngine
import com.radiosali.app.data.remote.NetworkModule
import com.radiosali.app.domain.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

data class CatalogUiState(
    val loading: Boolean = true,
    val error: String? = null,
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
        list.mapNotNull { runCatching { gson.fromJson(it.payloadJson, PlayableItem::class.java) }.getOrNull() }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val recentItems: StateFlow<List<PlayableItem>> = dao.observeRecent().map { list ->
        list.mapNotNull { runCatching { gson.fromJson(it.payloadJson, PlayableItem::class.java) }.getOrNull() }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val downloads: StateFlow<List<OfflineDownloadUi>> = app.downloadManager.downloads
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val userPlaylists: StateFlow<List<UserPlaylistUi>> = dao.observeUserPlaylists().map { list ->
        val type = object : TypeToken<List<PlayableItem>>() {}.type
        list.map { entity ->
            val items: List<PlayableItem> = runCatching { gson.fromJson<List<PlayableItem>>(entity.itemsJson, type) }
                .getOrNull().orEmpty()
            UserPlaylistUi(entity.id, entity.name, entity.createdAt, items)
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val searchHistory: StateFlow<List<String>> = dao.observeSearchHistory()
        .map { list -> list.map { it.query } }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    init {
        loadCatalog()
    }

    fun loadCatalog() {
        viewModelScope.launch {
            _catalog.value = _catalog.value.copy(loading = true, error = null)
            try {
                val liveDef = async { runCatching { api.getChannels("live").data }.getOrDefault(emptyList()) }
                val plDef = async { runCatching { api.getChannels("playlist").data }.getOrDefault(emptyList()) }
                val featDef = async { runCatching { api.getFeaturedTracks(15).data }.getOrDefault(emptyList()) }
                val recDef = async { runCatching { api.getRecentTracks(15).data }.getOrDefault(emptyList()) }
                val popDef = async { runCatching { api.getPopularTracks(60).data }.getOrDefault(emptyList()) }
                val albDef = async { runCatching { api.getAlbums(60).data }.getOrDefault(emptyList()) }
                val artDef = async { runCatching { api.getArtistsPage(page = 1, perPage = 24) }.getOrNull() }
                val genDef = async { runCatching { api.getGenres(80).data.filter { !it.name.startsWith("lang:", true) } }.getOrDefault(emptyList()) }
                val podDef = async { runCatching { api.getPodcastsPage(1, 16) }.getOrNull() }
                val bookDef = async { runCatching { api.getAudiobooksPage(1, 16) }.getOrNull() }
                val bannersDef = async { BannerEngine.loadBannerSlots(app, prefs.bannerEndpoint.first()) }

                val live = liveDef.await()
                val pls = plDef.await()
                val artPage = artDef.await()
                val podPage = podDef.await()
                val bookPage = bookDef.await()
                val banners = bannersDef.await()

                val defaultSlug = pls.firstOrNull { !it.hub }?.slug ?: pls.firstOrNull()?.slug ?: live.firstOrNull()?.slug
                if (!defaultSlug.isNullOrBlank()) {
                    app.playerController.setDefaultPolicySlug(defaultSlug)
                }

                val podData = podPage?.data.orEmpty()
                val podTotal = podPage?.total ?: podData.size
                val bookData = bookPage?.data.orEmpty()
                val bookTotal = bookPage?.total ?: bookData.size

                _catalog.value = CatalogUiState(
                    loading = false,
                    liveChannels = live,
                    playlists = pls,
                    featuredTracks = featDef.await(),
                    recentTracks = recDef.await(),
                    popularTracks = popDef.await(),
                    albums = albDef.await(),
                    artists = artPage?.data.orEmpty(),
                    artistsTotal = artPage?.total ?: 0,
                    genres = genDef.await(),
                    podcasts = podData,
                    podcastsPage = podPage?.page ?: 1,
                    podcastsTotal = podTotal,
                    podcastsHasMore = (podPage?.hasNextPage == true) || (podTotal > podData.size),
                    audiobooks = bookData,
                    audiobooksPage = bookPage?.page ?: 1,
                    audiobooksTotal = bookTotal,
                    audiobooksHasMore = (bookPage?.hasNextPage == true) || (bookTotal > bookData.size),
                    bannerSlots = banners
                )
            } catch (e: Exception) {
                _catalog.value = _catalog.value.copy(
                    loading = false,
                    error = "خطا در اتصال به سرور رادیوسالی"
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

    fun setPlaylistPickerItem(item: PlayableItem?) {
        _playlistPickerItem.value = item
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

    fun deleteUserPlaylist(playlistId: String) {
        viewModelScope.launch(Dispatchers.IO) { dao.deleteUserPlaylist(playlistId) }
    }

    class Factory(private val app: RadiosaliApplication) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(app) as T
        }
    }
}
