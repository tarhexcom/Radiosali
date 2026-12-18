package com.radiosali.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.radiosali.app.domain.model.AppTab
import com.radiosali.app.domain.model.DetailRoute
import com.radiosali.app.playback.DownloadManager
import com.radiosali.app.playback.PlayerController
import com.radiosali.app.ui.components.FloatingBottomNav
import com.radiosali.app.ui.components.PersistentMiniPlayer
import com.radiosali.app.ui.components.TopSearchHeader
import com.radiosali.app.ui.screens.*
import com.radiosali.app.ui.theme.RadiosaliColors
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
    val bannerEndpoint by viewModel.bannerEndpoint.collectAsStateWithLifecycle()

    val headerQuery by viewModel.headerQuery.collectAsStateWithLifecycle()
    val headerResults by viewModel.headerSearchResults.collectAsStateWithLifecycle()
    val headerLoading by viewModel.headerSearchLoading.collectAsStateWithLifecycle()

    val likedItems by viewModel.likedItems.collectAsStateWithLifecycle()
    val recentItems by viewModel.recentItems.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val userPlaylists by viewModel.userPlaylists.collectAsStateWithLifecycle()
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
    val pickerItem by viewModel.playlistPickerItem.collectAsStateWithLifecycle()

    val playerState by playerController.state.collectAsStateWithLifecycle()

    val likedIds = remember(likedItems) { likedItems.map { it.uid }.toSet() }
    val downloadedIds = remember(downloads) { downloads.filter { it.status == "completed" }.map { it.uid }.toSet() }
    val downloadingIds = remember(downloads) { downloads.filter { it.status == "downloading" }.map { it.uid }.toSet() }
    val currentDetail = detailStack.lastOrNull()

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
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                CircularProgressIndicator(color = RadiosaliColors.MintPrimary)
                                Text("در حال اتصال به radiosali...", fontWeight = FontWeight.Bold)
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
                            onPlayItem = { item, q -> playerController.playItem(item, q) },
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
                            likedIds = likedIds,
                            downloadedIds = downloadedIds,
                            downloadingIds = downloadingIds,
                            onPlayItem = { item, q -> playerController.playItem(item, q) },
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
                            audiobooks = catalog.audiobooks,
                            hasPlayer = playerState.currentItem != null,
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
                            bannerEndpoint = bannerEndpoint,
                            downloadsCount = downloadedIds.size,
                            onToggleTheme = viewModel::toggleTheme,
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
                onToggleLike = { viewModel.toggleLike(cur) },
                onDownload = { downloadManager.download(cur) },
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
                title = { Text("افزودن به پلی‌لیست", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        userPlaylists.forEach { pl ->
                            TextButton(
                                onClick = {
                                    viewModel.addTrackToUserPlaylist(pl.id, pickerItem!!)
                                    viewModel.setPlaylistPickerItem(null)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(pl.name) }
                        }
                        OutlinedTextField(
                            value = newName,
                            onValueChange = { newName = it },
                            placeholder = { Text("ساخت پلی‌لیست جدید") },
                            singleLine = true
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        if (newName.isNotBlank()) {
                            viewModel.createUserPlaylist(newName, pickerItem)
                            viewModel.setPlaylistPickerItem(null)
                        }
                    }) { Text("ساخت و افزودن") }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.setPlaylistPickerItem(null) }) { Text("بستن") }
                }
            )
        }
    }
}
