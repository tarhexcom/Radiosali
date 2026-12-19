package com.radiosali.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.radiosali.app.R
import com.radiosali.app.domain.model.AppTab
import com.radiosali.app.domain.model.DetailRoute
import com.radiosali.app.playback.DownloadManager
import com.radiosali.app.playback.PlayerController
import com.radiosali.app.ui.components.FloatingBottomNav
import com.radiosali.app.ui.components.PersistentMiniPlayer
import com.radiosali.app.ui.components.TopSearchHeader
import com.radiosali.app.ui.screens.*
import com.radiosali.app.ui.theme.RadiosaliColors
import com.radiosali.app.ui.theme.radiosali
import com.radiosali.app.ui.viewmodel.MainViewModel

@Composable
fun RadiosaliApp(
    viewModel: MainViewModel,
    playerController: PlayerController,
    downloadManager: DownloadManager
) {
    val catalog by viewModel.catalog.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val exploreSection by viewModel.exploreSection.collectAsStateWithLifecycle()
    val exploreQuery by viewModel.exploreQuery.collectAsStateWithLifecycle()
    val detailStack by viewModel.detailStack.collectAsStateWithLifecycle()
    val isDark by viewModel.isDarkTheme.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val bannerEndpoint by viewModel.bannerEndpoint.collectAsStateWithLifecycle()

    val headerQuery by viewModel.headerQuery.collectAsStateWithLifecycle()
    val headerResults by viewModel.headerSearchResults.collectAsStateWithLifecycle()
    val headerLoading by viewModel.headerSearchLoading.collectAsStateWithLifecycle()

    val likedItems by viewModel.likedItems.collectAsStateWithLifecycle()
    val recentItems by viewModel.recentItems.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val userPlaylists by viewModel.userPlaylists.collectAsStateWithLifecycle()
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
    val recentPlaylistSlugs by viewModel.recentPlaylistSlugs.collectAsStateWithLifecycle()
    val pickerItem by viewModel.playlistPickerItem.collectAsStateWithLifecycle()

    val playerState by playerController.state.collectAsStateWithLifecycle()

    val likedIds = remember(likedItems) { likedItems.map { it.uid }.toSet() }
    val downloadedIds = remember(downloads) { downloads.filter { it.status == "completed" }.map { it.uid }.toSet() }
    val downloadingIds = remember(downloads) { downloads.filter { it.status == "downloading" }.map { it.uid }.toSet() }
    val currentDetail = detailStack.lastOrNull()

    // Android Back button navigation stack priority:
    // 1) Close NowPlayingSheet -> 2) Close playlist picker dialog -> 3) Pop detailStack -> 4) Clear search -> 5) Return to Home tab
    val canHandleBack = playerState.isNowPlayingOpen ||
        pickerItem != null ||
        detailStack.isNotEmpty() ||
        headerQuery.isNotBlank() ||
        activeTab != AppTab.HOME

    BackHandler(enabled = canHandleBack) {
        when {
            playerState.isNowPlayingOpen -> playerController.setNowPlayingOpen(false)
            pickerItem != null -> viewModel.setPlaylistPickerItem(null)
            detailStack.isNotEmpty() -> viewModel.navigateBack()
            headerQuery.isNotBlank() -> viewModel.clearHeaderSearch()
            activeTab != AppTab.HOME -> viewModel.selectTab(AppTab.HOME)
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Persistent Top Header (Logo + Profile + Theme + Artist-First AJAX Search)
            TopSearchHeader(
                query = headerQuery,
                loading = headerLoading,
                results = headerResults,
                onQueryChange = viewModel::onHeaderQueryChange,
                onClear = viewModel::clearHeaderSearch,
                onLogoClick = { viewModel.selectTab(AppTab.HOME) },
                onProfileClick = { viewModel.selectTab(AppTab.PROFILE) },
                onThemeToggle = viewModel::toggleTheme,
                isDark = isDark,
                onArtistClick = { artist -> viewModel.openDetail(DetailRoute.Artist(artist.slug, artist.name)) },
                onTrackPlay = { item, queue -> playerController.playItem(item, queue) },
                onPodcastClick = { pod -> viewModel.openDetail(DetailRoute.Podcast(pod.slug, pod.title)) },
                onAudiobookClick = { book -> viewModel.openDetail(DetailRoute.Audiobook(book.slug, book.title)) },
                onSubmitFullSearch = { q ->
                    viewModel.navigateExplore(com.radiosali.app.domain.model.ExploreSection.SEARCH, q)
                }
            )

            // Main Content
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when {
                    catalog.loading -> {
                        val pulseTransition = rememberInfiniteTransition(label = "splashPulse")
                        val pulseAlpha by pulseTransition.animateFloat(
                            initialValue = 0.55f,
                            targetValue = 1f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(900),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "pulseAlpha"
                        )
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.radiosali_logo),
                                    contentDescription = "radiosali",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .size(80.dp)
                                        .alpha(pulseAlpha)
                                )
                                Text(
                                    "در حال اتصال به radiosali...",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    catalog.error != null -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(catalog.error!!, fontWeight = FontWeight.Bold)
                                Button(onClick = viewModel::loadCatalog) { Text("تلاش مجدد") }
                            }
                        }
                    }
                    currentDetail != null -> {
                        DetailScreen(
                            route = currentDetail,
                            playerState = playerState,
                            likedIds = likedIds,
                            downloadedIds = downloadedIds,
                            downloadingIds = downloadingIds,
                            onBack = viewModel::navigateBack,
                            onPlayItem = { item, q ->
                                item.channelSlug?.takeIf { it.isNotBlank() }?.let { viewModel.recordRecentPlaylist(it) }
                                playerController.playItem(item, q)
                            },
                            onPlaylistPlayed = viewModel::recordRecentPlaylist,
                            onTogglePlay = playerController::togglePlay,
                            onToggleLike = viewModel::toggleLike,
                            onDownload = downloadManager::download,
                            onAddPlaylist = viewModel::setPlaylistPickerItem,
                            onOpenArtist = viewModel::openArtistByNameOrSlug,
                            onOpenDetail = viewModel::openDetail
                        )
                    }
                    activeTab == AppTab.HOME -> {
                        HomeScreen(
                            catalog = catalog,
                            playerState = playerState,
                            recentItems = recentItems,
                            recentPlaylistSlugs = recentPlaylistSlugs,
                            likedIds = likedIds,
                            downloadedIds = downloadedIds,
                            downloadingIds = downloadingIds,
                            onPlayItem = { item, q ->
                                item.channelSlug?.takeIf { it.isNotBlank() }?.let { viewModel.recordRecentPlaylist(it) }
                                playerController.playItem(item, q)
                            },
                            onPlayLive = playerController::playLiveChannel,
                            onTogglePlay = playerController::togglePlay,
                            onToggleLike = viewModel::toggleLike,
                            onDownload = downloadManager::download,
                            onAddPlaylist = viewModel::setPlaylistPickerItem,
                            onOpenArtist = viewModel::openArtistByNameOrSlug,
                            onOpenDetail = viewModel::openDetail,
                            onNavigateTab = viewModel::selectTab,
                            onNavigateExplore = { sec -> viewModel.navigateExplore(sec) }
                        )
                    }
                    activeTab == AppTab.EXPLORE -> {
                        ExploreScreen(
                            catalog = catalog,
                            initialSection = exploreSection,
                            initialQuery = exploreQuery,
                            searchHistory = searchHistory,
                            playerState = playerState,
                            likedIds = likedIds,
                            downloadedIds = downloadedIds,
                            downloadingIds = downloadingIds,
                            onSaveSearch = viewModel::saveSearchTerm,
                            onClearSearchHistory = viewModel::clearSearchHistory,
                            onPlayItem = { item, q -> playerController.playItem(item, q) },
                            onTogglePlay = playerController::togglePlay,
                            onToggleLike = viewModel::toggleLike,
                            onDownload = downloadManager::download,
                            onAddPlaylist = viewModel::setPlaylistPickerItem,
                            onOpenArtist = viewModel::openArtistByNameOrSlug,
                            onOpenDetail = viewModel::openDetail
                        )
                    }
                    activeTab == AppTab.LIVE -> {
                        LiveRadioScreen(
                            channels = catalog.liveChannels,
                            playerState = playerState,
                            onPlayLive = playerController::playLiveChannel
                        )
                    }
                    activeTab == AppTab.SPOKEN -> {
                        SpokenScreen(
                            podcasts = catalog.podcasts,
                            podcastsTotal = catalog.podcastsTotal,
                            podcastsHasMore = catalog.podcastsHasMore,
                            podcastsLoadingMore = catalog.podcastsLoadingMore,
                            audiobooks = catalog.audiobooks,
                            audiobooksTotal = catalog.audiobooksTotal,
                            audiobooksHasMore = catalog.audiobooksHasMore,
                            audiobooksLoadingMore = catalog.audiobooksLoadingMore,
                            hasPlayer = playerState.currentItem != null,
                            onLoadMorePodcasts = viewModel::loadMorePodcasts,
                            onLoadMoreAudiobooks = viewModel::loadMoreAudiobooks,
                            onOpenDetail = viewModel::openDetail
                        )
                    }
                    activeTab == AppTab.LIBRARY -> {
                        LibraryScreen(
                            likedItems = likedItems,
                            recentItems = recentItems,
                            downloads = downloads,
                            userPlaylists = userPlaylists,
                            playerState = playerState,
                            onPlayItem = { item, q -> playerController.playItem(item, q) },
                            onTogglePlay = playerController::togglePlay,
                            onToggleLike = viewModel::toggleLike,
                            onDownload = downloadManager::download,
                            onRemoveDownload = downloadManager::remove,
                            onAddPlaylist = viewModel::setPlaylistPickerItem,
                            onCreatePlaylist = { name -> viewModel.createUserPlaylist(name) },
                            onDeletePlaylist = viewModel::deleteUserPlaylist,
                            onOpenArtist = viewModel::openArtistByNameOrSlug
                        )
                    }
                    activeTab == AppTab.PROFILE -> {
                        ProfileScreen(
                            isDark = isDark,
                            language = language,
                            bannerEndpoint = bannerEndpoint,
                            likedCount = likedItems.size,
                            playlistsCount = userPlaylists.size,
                            downloadsCount = downloadedIds.size,
                            sleepSecondsLeft = playerState.sleepSecondsLeft,
                            onToggleTheme = viewModel::toggleTheme,
                            onToggleLanguage = viewModel::toggleLanguage,
                            onSetSleepTimer = playerController::setSleepTimer,
                            onSaveBannerEndpoint = viewModel::refreshBannerSlots,
                            onClearDownloads = downloadManager::clearAll
                        )
                    }
                }
            }
        }

        // Bottom Floating Area: Persistent MiniPlayer + Floating Bottom Navigation
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            if (playerState.currentItem != null) {
                val cur = playerState.currentItem!!
                PersistentMiniPlayer(
                    state = playerState,
                    isLiked = cur.uid in likedIds,
                    onOpenSheet = { playerController.setNowPlayingOpen(true) },
                    onTogglePlay = playerController::togglePlay,
                    onToggleLike = { viewModel.toggleLike(cur) },
                    onNext = playerController::nextTrack,
                    onArtistClick = {
                        viewModel.openArtistByNameOrSlug(cur.artist, cur.artistSlug)
                    }
                )
            }
            FloatingBottomNav(
                activeTab = activeTab,
                onSelect = viewModel::selectTab
            )
        }

        // Full-Screen Now Playing Sheet
        if (playerState.isNowPlayingOpen && playerState.currentItem != null) {
            val cur = playerState.currentItem!!
            FullPlayerSheet(
                state = playerState,
                isLiked = cur.uid in likedIds,
                isDownloaded = cur.uid in downloadedIds,
                onDismiss = { playerController.setNowPlayingOpen(false) },
                onTogglePlay = playerController::togglePlay,
                onNext = playerController::nextTrack,
                onPrev = playerController::prevTrack,
                onSeek = playerController::seekTo,
                onToggleShuffle = playerController::toggleShuffle,
                onCycleRepeat = playerController::cycleRepeatMode,
                onSetPlaybackSpeed = playerController::setPlaybackSpeed,
                onSetSleepTimer = playerController::setSleepTimer,
                onToggleLike = { viewModel.toggleLike(cur) },
                onDownload = { downloadManager.download(cur) },
                onAddPlaylist = { viewModel.setPlaylistPickerItem(cur) },
                onPlayQueueItem = { item -> playerController.playItem(item, playerState.queue) },
                onArtistClick = viewModel::openArtistByNameOrSlug,
                onAdCtaClick = playerController::reportAdClick
            )
        }

        // Simple Playlist Picker Dialog
        if (pickerItem != null) {
            var newName by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { viewModel.setPlaylistPickerItem(null) },
                containerColor = MaterialTheme.radiosali.cardBg,
                titleContentColor = MaterialTheme.colorScheme.onSurface,
                textContentColor = MaterialTheme.colorScheme.onSurface,
                title = { Text("افزودن به پلی‌لیست", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        userPlaylists.forEach { pl ->
                            Surface(
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                TextButton(
                                    onClick = {
                                        viewModel.addTrackToUserPlaylist(pl.id, pickerItem!!)
                                        viewModel.setPlaylistPickerItem(null)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text(pl.name, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold) }
                            }
                        }
                        OutlinedTextField(
                            value = newName,
                            onValueChange = { newName = it },
                            placeholder = { Text("ساخت پلی‌لیست جدید") },
                            singleLine = true,
                            shape = androidx.compose.foundation.shape.CircleShape,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.radiosali.inputBg,
                                focusedBorderColor = RadiosaliColors.MintPrimary,
                                unfocusedBorderColor = MaterialTheme.radiosali.cardBorder,
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                cursorColor = RadiosaliColors.MintPrimary
                            )
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (newName.isNotBlank()) {
                                viewModel.createUserPlaylist(newName, pickerItem)
                                viewModel.setPlaylistPickerItem(null)
                            }
                        },
                        shape = androidx.compose.foundation.shape.CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = RadiosaliColors.MintPrimary)
                    ) { Text("ساخت و افزودن", fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.setPlaylistPickerItem(null) }) {
                        Text("بستن", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            )
        }
    }
    }
}
