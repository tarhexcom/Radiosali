package com.radiosali.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.radiosali.app.data.remote.NetworkModule
import com.radiosali.app.data.remote.toPlayable
import com.radiosali.app.domain.model.*
import com.radiosali.app.domain.util.LyricsParser
import com.radiosali.app.playback.PlayerUiState
import com.radiosali.app.ui.components.ArtworkImage
import com.radiosali.app.ui.components.CardMetrics
import com.radiosali.app.ui.components.ChannelBannerCard
import com.radiosali.app.ui.components.MediaSquareCard
import com.radiosali.app.ui.components.RsCard
import com.radiosali.app.ui.components.TrackRow
import com.radiosali.app.ui.theme.RadiosaliColors
import com.radiosali.app.ui.theme.radiosali
import com.radiosali.app.ui.viewmodel.CatalogUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ExploreScreen(
    catalog: CatalogUiState,
    initialSection: ExploreSection,
    initialQuery: String,
    searchHistory: List<String>,
    playerState: PlayerUiState,
    likedIds: Set<String>,
    downloadedIds: Set<String>,
    downloadingIds: Set<String>,
    likedItems: List<PlayableItem> = emptyList(),
    offlineItems: List<PlayableItem> = emptyList(),
    onSaveSearch: (String) -> Unit,
    onClearSearchHistory: () -> Unit,
    onPlayItem: (PlayableItem, List<PlayableItem>?) -> Unit,
    onTogglePlay: () -> Unit,
    onToggleLike: (PlayableItem) -> Unit,
    onDownload: (PlayableItem) -> Unit,
    onAddPlaylist: (PlayableItem) -> Unit,
    onOpenArtist: (String, String?) -> Unit,
    onOpenDetail: (DetailRoute) -> Unit
) {
    val palette = MaterialTheme.radiosali
    var section by remember(initialSection) { mutableStateOf(initialSection) }
    var searchQuery by remember(initialQuery) { mutableStateOf(initialQuery) }
    var searchResults by remember { mutableStateOf<SearchResults?>(null) }
    var searchError by remember { mutableStateOf<String?>(null) }
    var searchRetryNonce by remember { mutableIntStateOf(0) }
    var searching by remember { mutableStateOf(false) }

    var playlistFilter by remember { mutableStateOf("all") } // all | parents | children
    var playlistQuery by remember { mutableStateOf("") }

    var artistsList by remember { mutableStateOf(catalog.artists) }
    var artistsPage by remember { mutableIntStateOf(1) }
    var artistsHasMore by remember { mutableStateOf(true) }
    var artistsLoading by remember { mutableStateOf(false) }

    val offlineMatches = remember(searchQuery, offlineItems, likedItems) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) emptyList()
        else (offlineItems + likedItems)
            .distinctBy { it.uid }
            .filter { "${it.title} ${it.artist} ${it.subtitle.orEmpty()}".lowercase().contains(q) }
    }

    LaunchedEffect(section, searchQuery, searchRetryNonce) {
        if (section != ExploreSection.SEARCH) return@LaunchedEffect
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            searchResults = null
            searchError = null
            searching = false
            return@LaunchedEffect
        }
        searching = true
        searchError = null
        delay(280L)
        try {
            searchResults = NetworkModule.api.search(q).data
            onSaveSearch(q)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            searchResults = null
            searchError = "خطا در ارتباط با سرور جستجو. اتصال اینترنت خود را بررسی کنید."
        } finally {
            searching = false
        }
    }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val loadMoreArtists: () -> Unit = {
        if (!artistsLoading && artistsHasMore) {
            artistsLoading = true
            scope.launch {
                val res = runCatching {
                    NetworkModule.api.getArtistsPage(page = artistsPage + 1, perPage = 36)
                }.getOrNull()
                if (res != null && res.data.isNotEmpty()) {
                    artistsList = (artistsList + res.data).distinctBy { it.id }
                    artistsPage++
                    artistsHasMore = res.meta?.hasMore ?: res.hasNextPage
                } else {
                    artistsHasMore = false
                }
                artistsLoading = false
            }
        }
    }

    val shouldLoadMoreArtists by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val total = info.totalItemsCount
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible >= total - 3
        }
    }

    LaunchedEffect(shouldLoadMoreArtists, section, artistsHasMore, artistsLoading) {
        if (section == ExploreSection.ARTISTS && shouldLoadMoreArtists && artistsHasMore && !artistsLoading) {
            loadMoreArtists()
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = if (playerState.currentItem != null) 168.dp else 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Section Tabs
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val tabs = listOf(
                    ExploreSection.CATEGORIES to "دسته‌بندی‌ها",
                    ExploreSection.SEARCH to "جستجو",
                    ExploreSection.PLAYLISTS to "پلی‌لیست‌ها",
                    ExploreSection.ALBUMS to "آلبوم‌ها",
                    ExploreSection.ARTISTS to "هنرمندان",
                    ExploreSection.TRACKS to "موزیک‌ها"
                )
                items(tabs) { (tab, label) ->
                    val isSelected = section == tab
                    FilterChip(
                        selected = isSelected,
                        onClick = { section = tab },
                        label = { Text(label, fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                        shape = CircleShape,
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = palette.cardBorder,
                            selectedBorderColor = Color.Transparent
                        ),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = palette.inputBg,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            selectedContainerColor = RadiosaliColors.MintPrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        when (section) {
            ExploreSection.CATEGORIES -> {
                items(catalog.genres.chunked(2)) { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        pair.forEachIndexed { idx, genre ->
                            val isMint = idx % 2 == 0
                            val bgColor = if (isMint) RadiosaliColors.MintPrimary else RadiosaliColors.PurpleAccent
                            RsCard(
                                shape = RoundedCornerShape(20.dp),
                                onClick = { onOpenDetail(DetailRoute.Genre(genre.slug, genre.name)) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(CircleShape)
                                            .background(bgColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.MusicNote, null, tint = Color.White)
                                    }
                                    Text(
                                        genre.name,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${LyricsParser.formatPersianCount(genre.tracksCount)} قطعه",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            ExploreSection.SEARCH -> {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                "جستجوی خواننده، پادکست یا کتاب صوتی",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "پاک کردن",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = CircleShape,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = palette.cardBg,
                            unfocusedContainerColor = palette.inputBg,
                            focusedBorderColor = RadiosaliColors.MintPrimary,
                            unfocusedBorderColor = palette.cardBorder,
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            cursorColor = RadiosaliColors.MintPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (searching) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = RadiosaliColors.MintPrimary)
                        }
                    }
                } else if (searchQuery.trim().isNotEmpty() && (searchError != null || searchResults != null || offlineMatches.isNotEmpty())) {
                    if (offlineMatches.isNotEmpty()) {
                        val listIsLtr = LyricsParser.isLtrPlayables(offlineMatches)
                        item {
                            Text(
                                "در کتابخانه و دانلودهای شما (${LyricsParser.formatPersianCount(offlineMatches.size)})",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                color = palette.mintText
                            )
                        }
                        items(offlineMatches, key = { "off-${it.uid}" }) { item ->
                            TrackRow(
                                item = item,
                                isCurrent = playerState.currentItem?.uid == item.uid,
                                isPlaying = playerState.currentItem?.uid == item.uid && playerState.isPlaying,
                                isLiked = item.uid in likedIds,
                                isDownloaded = item.uid in downloadedIds,
                                isDownloading = item.uid in downloadingIds,
                                isLtr = listIsLtr,
                                onPlayClick = { if (playerState.currentItem?.uid == item.uid) onTogglePlay() else onPlayItem(item, offlineMatches) },
                                onArtistClick = { onOpenArtist(item.artist, item.artistSlug) },
                                onLikeClick = { onToggleLike(item) },
                                onDownloadClick = { onDownload(item) },
                                onAddPlaylistClick = { onAddPlaylist(item) }
                            )
                        }
                    }
                    if (searchError != null) {
                        item {
                            RsCard(
                                shape = RoundedCornerShape(18.dp),
                                borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.35f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = searchError!!,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(
                                        onClick = { searchRetryNonce++ },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = RadiosaliColors.MintPrimary,
                                            contentColor = Color.White
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.height(36.dp)
                                    ) {
                                        Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("تلاش مجدد", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                    val res = searchResults ?: SearchResults()
                    val hasAnyRemote = res.artists.isNotEmpty() || res.tracks.isNotEmpty() || res.podcasts.isNotEmpty() || res.audiobooks.isNotEmpty()
                    if (searchError == null && !hasAnyRemote && offlineMatches.isEmpty()) {
                        item {
                            RsCard(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        "نتیجه‌ای برای «${searchQuery.trim()}» پیدا نشد.",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        "عبارت دیگری را امتحان کنید یا از دسته‌بندی‌ها مرور کنید.",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    // Priority 1: Artists FIRST
                    if (res.artists.isNotEmpty()) {
                        item {
                            Text(
                                "خوانندگان مرتبط",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(res.artists, key = { it.id }) { artist ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .width(86.dp)
                                            .clickable { onOpenDetail(DetailRoute.Artist(artist.slug, artist.name)) }
                                    ) {
                                        ArtworkImage(
                                            artist.imageUrl,
                                            artist.name,
                                            Modifier
                                                .size(80.dp)
                                                .border(1.dp, palette.cardBorder, CircleShape),
                                            CircleShape
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            artist.name,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                    // Priority 2: Tracks
                    if (res.tracks.isNotEmpty()) {
                        val playables = res.tracks.map { it.toPlayable() }
                        val listIsLtr = LyricsParser.isLtrPlayables(playables)
                        item {
                            Text(
                                "موزیک‌های مرتبط",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        items(playables, key = { it.uid }) { item ->
                            TrackRow(
                                item = item,
                                isCurrent = playerState.currentItem?.uid == item.uid,
                                isPlaying = playerState.currentItem?.uid == item.uid && playerState.isPlaying,
                                isLiked = item.uid in likedIds,
                                isDownloaded = item.uid in downloadedIds,
                                isDownloading = item.uid in downloadingIds,
                                isLtr = listIsLtr,
                                onPlayClick = { if (playerState.currentItem?.uid == item.uid) onTogglePlay() else onPlayItem(item, playables) },
                                onArtistClick = { onOpenArtist(item.artist, item.artistSlug) },
                                onLikeClick = { onToggleLike(item) },
                                onDownloadClick = { onDownload(item) },
                                onAddPlaylistClick = { onAddPlaylist(item) }
                            )
                        }
                    }
                    // Priority 3: Podcasts & Audiobooks
                    if (res.podcasts.isNotEmpty()) {
                        item {
                            Text(
                                "پادکست‌ها",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        items(res.podcasts, key = { "sp-${it.id}" }) { pod ->
                            RsCard(
                                shape = RoundedCornerShape(16.dp),
                                elevation = 2.dp,
                                onClick = { onOpenDetail(DetailRoute.Podcast(pod.slug, pod.title)) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    ArtworkImage(pod.coverUrl ?: pod.image, pod.title, Modifier.size(48.dp), RoundedCornerShape(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            pod.title,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            pod.authorName ?: "پادکست",
                                            fontSize = 11.sp,
                                            color = palette.purpleText,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                    Icon(Icons.Rounded.ChevronLeft, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    if (res.audiobooks.isNotEmpty()) {
                        item {
                            Text(
                                "کتاب‌های صوتی",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        items(res.audiobooks, key = { "sb-${it.id}" }) { book ->
                            RsCard(
                                shape = RoundedCornerShape(16.dp),
                                elevation = 2.dp,
                                onClick = { onOpenDetail(DetailRoute.Audiobook(book.slug, book.title)) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    ArtworkImage(book.coverUrl ?: book.image, book.title, Modifier.size(48.dp), RoundedCornerShape(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            book.title,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            book.authorName ?: "کتاب صوتی",
                                            fontSize = 11.sp,
                                            color = palette.mintText,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                    Icon(Icons.Rounded.ChevronLeft, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                } else if (searchHistory.isNotEmpty()) {
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "جستجوهای اخیر",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            TextButton(onClick = onClearSearchHistory) {
                                Text("پاک کردن", fontSize = 12.sp, color = palette.mintText, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(searchHistory) { term ->
                                AssistChip(
                                    onClick = { searchQuery = term },
                                    label = { Text(term, fontSize = 12.sp) },
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, palette.cardBorder),
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = palette.inputBg,
                                        labelColor = MaterialTheme.colorScheme.onSurface
                                    )
                                )
                            }
                        }
                    }
                }
            }

            ExploreSection.PLAYLISTS -> {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = playlistQuery,
                            onValueChange = { playlistQuery = it },
                            placeholder = {
                                Text(
                                    "جستجو در پلی‌لیست‌ها",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            },
                            singleLine = true,
                            shape = CircleShape,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = palette.cardBg,
                                unfocusedContainerColor = palette.inputBg,
                                focusedBorderColor = RadiosaliColors.MintPrimary,
                                unfocusedBorderColor = palette.cardBorder,
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                cursorColor = RadiosaliColors.MintPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("all" to "همه", "parents" to "مادر", "children" to "زیرمجموعه‌ها").forEach { (key, label) ->
                                val isSelected = playlistFilter == key
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { playlistFilter = key },
                                    label = { Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                                    shape = CircleShape,
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = isSelected,
                                        borderColor = palette.cardBorder,
                                        selectedBorderColor = Color.Transparent
                                    ),
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = palette.inputBg,
                                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        selectedContainerColor = RadiosaliColors.MintPrimary,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    }
                }
                val filtered = catalog.playlists.filter { pl ->
                    val okHier = when (playlistFilter) {
                        "parents" -> pl.parentId == null
                        "children" -> pl.parentId != null
                        else -> true
                    }
                    val okQ = playlistQuery.isBlank() || pl.name.contains(playlistQuery, ignoreCase = true)
                    okHier && okQ
                }
                items(filtered.chunked(2)) { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(CardMetrics.GridGap)) {
                        pair.forEach { pl ->
                            ChannelBannerCard(
                                channel = pl,
                                onClick = { onOpenDetail(DetailRoute.Playlist(pl.slug, pl.name, pl)) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            ExploreSection.ALBUMS -> {
                items(catalog.albums.chunked(2)) { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(CardMetrics.GridGap)) {
                        pair.forEach { alb ->
                            MediaSquareCard(
                                imageUrl = alb.imageUrl,
                                title = alb.title,
                                subtitle = alb.artists?.firstOrNull()?.name ?: "آلبوم",
                                showPlayButton = true,
                                onClick = { onOpenDetail(DetailRoute.Album(alb.slug, alb.title)) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            ExploreSection.ARTISTS -> {
                items(
                    items = artistsList.chunked(3),
                    key = { row -> "art-${row.firstOrNull()?.id ?: 0}" }
                ) { rowItems ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(CardMetrics.GridGap)) {
                        rowItems.forEach { art ->
                            RsCard(
                                shape = RoundedCornerShape(16.dp),
                                elevation = 2.dp,
                                onClick = { onOpenDetail(DetailRoute.Artist(art.slug, art.name)) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp)
                                ) {
                                    ArtworkImage(
                                        art.imageUrl,
                                        art.name,
                                        Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f)
                                            .border(1.dp, palette.cardBorder, CircleShape),
                                        CircleShape
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        art.name,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                if (artistsHasMore || artistsLoading) {
                    item(key = "artists-load-more") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (artistsLoading) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = RadiosaliColors.MintPrimary
                                    )
                                    Text(
                                        "در حال بارگذاری هنرمندان بیشتر...",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                Button(
                                    onClick = loadMoreArtists,
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = RadiosaliColors.MintPrimary,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(46.dp)
                                ) {
                                    Text("بارگذاری هنرمندان بیشتر", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            ExploreSection.TRACKS -> {
                val playables = catalog.popularTracks.map { it.toPlayable() }
                val listIsLtr = LyricsParser.isLtrPlayables(playables)
                items(playables, key = { it.uid }) { item ->
                    TrackRow(
                        item = item,
                        isCurrent = playerState.currentItem?.uid == item.uid,
                        isPlaying = playerState.currentItem?.uid == item.uid && playerState.isPlaying,
                        isLiked = item.uid in likedIds,
                        isDownloaded = item.uid in downloadedIds,
                        isDownloading = item.uid in downloadingIds,
                        isLtr = listIsLtr,
                        onPlayClick = { if (playerState.currentItem?.uid == item.uid) onTogglePlay() else onPlayItem(item, playables) },
                        onArtistClick = { onOpenArtist(item.artist, item.artistSlug) },
                        onLikeClick = { onToggleLike(item) },
                        onDownloadClick = { onDownload(item) },
                        onAddPlaylistClick = { onAddPlaylist(item) }
                    )
                }
            }
        }
    }
}
