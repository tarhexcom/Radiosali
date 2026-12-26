package com.radiosali.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.radiosali.app.R
import com.radiosali.app.domain.model.AppTab
import com.radiosali.app.domain.model.DetailRoute
import androidx.activity.result.ActivityResultRegistry
import com.radiosali.app.auth.RadiosaliAuthManager
import com.radiosali.app.billing.BazaarBillingManager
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
    downloadManager: DownloadManager,
    billingManager: BazaarBillingManager,
    authManager: RadiosaliAuthManager,
    activityResultRegistry: ActivityResultRegistry
) {
    val catalog by viewModel.catalog.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val exploreSection by viewModel.exploreSection.collectAsStateWithLifecycle()
    val exploreQuery by viewModel.exploreQuery.collectAsStateWithLifecycle()
    val detailStack by viewModel.detailStack.collectAsStateWithLifecycle()
    val isDark by viewModel.isDarkTheme.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()

    val headerQuery by viewModel.headerQuery.collectAsStateWithLifecycle()
    val headerResults by viewModel.headerSearchResults.collectAsStateWithLifecycle()
    val headerLoading by viewModel.headerSearchLoading.collectAsStateWithLifecycle()

    val likedItems by viewModel.likedItems.collectAsStateWithLifecycle()
    val recentItems by viewModel.recentItems.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val userPlaylists by viewModel.userPlaylists.collectAsStateWithLifecycle()
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
    val recentPlaylistSlugs by viewModel.recentPlaylistSlugs.collectAsStateWithLifecycle()
    val pinnedIntlIds by viewModel.pinnedIntlIds.collectAsStateWithLifecycle()
    val pickerItem by viewModel.playlistPickerItem.collectAsStateWithLifecycle()

    val playerState by playerController.state.collectAsStateWithLifecycle()
    val resumeEntries by playerController.resumeEntries.collectAsStateWithLifecycle()
    val billingState by billingManager.state.collectAsStateWithLifecycle()
    val authState by authManager.state.collectAsStateWithLifecycle()
    val activityContext = androidx.compose.ui.platform.LocalContext.current

    LaunchedEffect(billingState.isAdFree) {
        playerController.setAdFree(billingState.isAdFree)
    }

    val likedIds = remember(likedItems) { likedItems.map { it.uid }.toSet() }
    val downloadedIds = remember(downloads) { downloads.filter { it.status == "completed" }.map { it.uid }.toSet() }
    val downloadingIds = remember(downloads) { downloads.filter { it.status == "downloading" }.map { it.uid }.toSet() }
    val currentDetail = detailStack.lastOrNull()
    val hasWarmCache = catalog.playlists.isNotEmpty() || catalog.liveChannels.isNotEmpty() || catalog.popularTracks.isNotEmpty()
    var minSplashDone by remember { mutableStateOf(hasWarmCache) }
    var isCarModeOpen by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!minSplashDone) {
            delay(850L)
            minSplashDone = true
        }
    }
    val showSplash = catalog.loading || !minSplashDone

    // Android Back button navigation stack priority:
    // 1) Close CarMode -> 2) Close NowPlayingSheet -> 3) Close playlist picker dialog -> 4) Pop detailStack -> 5) Clear search -> 6) Return to Home tab
    val canHandleBack = isCarModeOpen ||
        playerState.isNowPlayingOpen ||
        pickerItem != null ||
        detailStack.isNotEmpty() ||
        headerQuery.isNotBlank() ||
        activeTab != AppTab.HOME

    BackHandler(enabled = canHandleBack) {
        when {
            isCarModeOpen -> isCarModeOpen = false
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
                },
                authUser = authState.user,
                onCarModeClick = { isCarModeOpen = true }
            )

            // Main Content
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when {
                    catalog.loading -> {
                        Box(Modifier.fillMaxSize())
                    }
                    catalog.error != null -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(catalog.error.orEmpty(), fontWeight = FontWeight.Bold)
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
                            allPlaylists = catalog.playlists,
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
                            resumeEntries = resumeEntries,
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
                            likedItems = likedItems,
                            offlineItems = downloads.filter { it.status == "completed" }.map { it.item },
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
                            liveLoading = catalog.liveLoading,
                            liveError = catalog.liveError,
                            liveErrorKind = catalog.liveErrorKind,
                            playerState = playerState,
                            recentItems = recentItems,
                            likedIds = likedIds,
                            pinnedIntlIds = pinnedIntlIds,
                            onRetryLive = viewModel::retryLiveChannels,
                            onPlayLive = playerController::playLiveChannel,
                            onPlayItem = { item, queue -> playerController.playItem(item, queue) },
                            onTogglePlay = playerController::togglePlay,
                            onToggleLike = viewModel::toggleLike,
                            onTogglePinIntl = viewModel::togglePinIntl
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
                            onPlayShuffled = playerController::playShuffled,
                            onTogglePlay = playerController::togglePlay,
                            onToggleLike = viewModel::toggleLike,
                            onDownload = downloadManager::download,
                            onRemoveDownload = downloadManager::remove,
                            onClearDownloads = downloadManager::clearAll,
                            onClearRecent = viewModel::clearRecent,
                            onAddPlaylist = viewModel::setPlaylistPickerItem,
                            onCreatePlaylist = { name -> viewModel.createUserPlaylist(name) },
                            onRenamePlaylist = viewModel::renameUserPlaylist,
                            onDeletePlaylist = viewModel::deleteUserPlaylist,
                            onRemoveTrackFromPlaylist = viewModel::removeTrackFromUserPlaylist,
                            onMoveTrackInPlaylist = viewModel::moveTrackInUserPlaylist,
                            onOpenArtist = viewModel::openArtistByNameOrSlug
                        )
                    }
                    activeTab == AppTab.PROFILE -> {
                        ProfileScreen(
                            isDark = isDark,
                            language = language,
                            likedCount = likedItems.size,
                            playlistsCount = userPlaylists.size,
                            downloadsCount = downloadedIds.size,
                            sleepSecondsLeft = playerState.sleepSecondsLeft,
                            sleepAtEndOfTrack = playerState.sleepAtEndOfTrack,
                            onToggleTheme = viewModel::toggleTheme,
                            onToggleLanguage = viewModel::toggleLanguage,
                            onSetSleepTimer = playerController::setSleepTimer,
                            onSetSleepAtEndOfTrack = playerController::setSleepAtEndOfTrack,
                            onClearDownloads = downloadManager::clearAll,
                            onExportBackupJson = viewModel::exportLibraryBackupJson,
                            onImportBackupJson = viewModel::importLibraryBackupJson,
                            billingState = billingState,
                            onPurchaseSubscription = { sku ->
                                billingManager.startSubscriptionPurchase(activityResultRegistry, sku)
                            },
                            onRefreshSubscription = {
                                billingManager.refreshAll(showFeedback = true)
                            },
                            authState = authState,
                            onRequestEmailOtp = { email ->
                                authManager.requestEmailOtp(email)
                            },
                            onVerifyEmailOtp = { code ->
                                authManager.verifyEmailOtp(code)
                            },
                            onResetOtpFlow = {
                                authManager.resetOtpFlow()
                            },
                            onSignInWithGoogle = { hint ->
                                authManager.signInWithGoogle(activityContext, hint)
                            },
                            onUpdateDisplayName = { name, onDone ->
                                authManager.updateDisplayName(name, onDone)
                            },
                            onSignOut = {
                                authManager.signOut()
                            },
                            onClearAuthError = {
                                authManager.clearError()
                            }
                        )
                    }
                }
            }
        }

        // Bottom Floating Area: Stream Notice / Error Retry + Persistent MiniPlayer + Floating Bottom Navigation
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            val activeNotice = playerState.streamNotice
            val activeError = playerState.errorMessage
            if (activeNotice != null && activeError == null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF22242B).copy(alpha = 0.95f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, RadiosaliColors.MintPrimary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (playerState.isReconnecting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = RadiosaliColors.MintPrimary
                            )
                        }
                        Text(
                            text = activeNotice,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f),
                            maxLines = 1
                        )
                        IconButton(
                            onClick = playerController::clearStreamNotice,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "بستن",
                                tint = Color.White.copy(alpha = 0.8f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            } else if (activeError != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFDC2626),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = activeError,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                            maxLines = 2
                        )
                        TextButton(
                            onClick = playerController::retryCurrent,
                            colors = ButtonDefaults.textButtonColors(
                                containerColor = Color.White.copy(alpha = 0.2f),
                                contentColor = Color.White
                            ),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("تلاش مجدد", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        IconButton(
                            onClick = playerController::clearError,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "بستن",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            playerState.currentItem?.let { cur ->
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
        val fullPlayerItem = playerState.currentItem
        if (playerState.isNowPlayingOpen && fullPlayerItem != null) {
            val cur = fullPlayerItem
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
                onSkipBy = playerController::skipBy,
                onSetSleepAtEndOfTrack = playerController::setSleepAtEndOfTrack,
                onMoveQueueItem = playerController::moveQueueItem,
                onRemoveQueueItem = playerController::removeFromQueue,
                onClearQueue = playerController::clearQueue,
                onToggleLike = { viewModel.toggleLike(cur) },
                onDownload = { downloadManager.download(cur) },
                onAddPlaylist = { viewModel.setPlaylistPickerItem(cur) },
                onPlayQueueItem = { item -> playerController.playItem(item, playerState.queue) },
                onArtistClick = viewModel::openArtistByNameOrSlug,
                onAdCtaClick = playerController::reportAdClick,
                onOpenCarMode = {
                    playerController.setNowPlayingOpen(false)
                    isCarModeOpen = true
                }
            )
        }

        // Full-Screen High-Contrast In-App Car / Driving Mode
        if (isCarModeOpen) {
            CarModeScreen(
                state = playerState,
                liveChannels = catalog.liveChannels,
                likedItems = likedItems,
                recentItems = recentItems,
                likedIds = likedIds,
                onDismiss = { isCarModeOpen = false },
                onTogglePlay = playerController::togglePlay,
                onNext = playerController::nextTrack,
                onPrev = playerController::prevTrack,
                onSkipBy = playerController::skipBy,
                onToggleLike = viewModel::toggleLike,
                onPlayLive = playerController::playLiveChannel,
                onPlayItem = { item, q -> playerController.playItem(item, q) }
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
                                        pickerItem?.let { viewModel.addTrackToUserPlaylist(pl.id, it) }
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

        // Fullscreen animated splash screen shown before entering the app until initial load finishes
        AnimatedVisibility(
            visible = showSplash,
            exit = fadeOut(animationSpec = tween(500)) +
                scaleOut(targetScale = 1.03f, animationSpec = tween(500)),
            modifier = Modifier.fillMaxSize()
        ) {
            RadiosaliSplashOverlay(isDark = isDark)
        }
    }
    }
}

@Composable
private fun RadiosaliSplashOverlay(isDark: Boolean) {
    val transition = rememberInfiniteTransition(label = "radiosaliSplash")

    val logoScale by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logoScale"
    )
    val logoAlpha by transition.animateFloat(
        initialValue = 0.90f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logoAlpha"
    )
    val innerHaloScale by transition.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.16f,
        animationSpec = infiniteRepeatable(
            animation = tween(2100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "innerHaloScale"
    )
    val innerHaloAlpha by transition.animateFloat(
        initialValue = 0.18f,
        targetValue = 0.36f,
        animationSpec = infiniteRepeatable(
            animation = tween(2100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "innerHaloAlpha"
    )
    val outerHaloScale by transition.animateFloat(
        initialValue = 1.04f,
        targetValue = 1.28f,
        animationSpec = infiniteRepeatable(
            animation = tween(2700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "outerHaloScale"
    )
    val outerHaloAlpha by transition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.22f,
        animationSpec = infiniteRepeatable(
            animation = tween(2700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "outerHaloAlpha"
    )

    val bg = if (isDark) Color(0xFF0B0D11) else Color(0xFFFFFFFF)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        // Outer subtle breathing halo
        Box(
            modifier = Modifier
                .size(340.dp)
                .scale(outerHaloScale)
                .alpha(outerHaloAlpha)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            RadiosaliColors.PurpleAccent.copy(alpha = 0.38f),
                            RadiosaliColors.MintPrimary.copy(alpha = 0.14f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )

        // Inner subtle breathing halo
        Box(
            modifier = Modifier
                .size(220.dp)
                .scale(innerHaloScale)
                .alpha(innerHaloAlpha)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            RadiosaliColors.MintPrimary.copy(alpha = 0.45f),
                            RadiosaliColors.PurpleAccent.copy(alpha = 0.18f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )

        // Borderless transparent logo with slow gentle pulse, no text
        Image(
            painter = painterResource(id = R.drawable.radiosali_logo),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(116.dp)
                .scale(logoScale)
                .alpha(logoAlpha)
        )
    }
}

