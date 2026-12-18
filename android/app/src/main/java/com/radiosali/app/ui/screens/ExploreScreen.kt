package com.radiosali.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import com.radiosali.app.ui.components.ChannelBannerCard
import com.radiosali.app.ui.components.TrackRow
import com.radiosali.app.ui.theme.RadiosaliColors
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
    var section by remember(initialSection) { mutableStateOf(initialSection) }
    var searchQuery by remember(initialQuery) { mutableStateOf(initialQuery) }
    var searchResults by remember { mutableStateOf<SearchResults?>(null) }
    var searching by remember { mutableStateOf(false) }

    var playlistFilter by remember { mutableStateOf("all") } // all | parents | children
    var playlistQuery by remember { mutableStateOf("") }

    var artistsList by remember { mutableStateOf(catalog.artists) }
    var artistsPage by remember { mutableIntStateOf(1) }
    var artistsHasMore by remember { mutableStateOf(true) }
    var artistsLoading by remember { mutableStateOf(false) }

    LaunchedEffect(section, searchQuery) {
        if (section != ExploreSection.SEARCH) return@LaunchedEffect
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            searchResults = null
            searching = false
            return@LaunchedEffect
        }
        searching = true
        delay(280L)
        try {
            searchResults = NetworkModule.api.search(q).data
            onSaveSearch(q)
        } catch (_: Exception) {
            searchResults = null
        } finally {
            searching = false
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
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
                    FilterChip(
                        selected = section == tab,
                        onClick = { section = tab },
                        label = { Text(label, fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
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
                            val bgColor = if (idx % 2 == 0) RadiosaliColors.MintPrimary else RadiosaliColors.PurpleAccent
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onOpenDetail(DetailRoute.Genre(genre.slug, genre.name)) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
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
                                    Text(genre.name, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${LyricsParser.formatPersianCount(genre.tracksCount)} قطعه", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                        placeholder = { Text("جستجوی خواننده، پادکست یا کتاب صوتی", fontSize = 13.sp) },
                        leadingIcon = { Icon(Icons.Rounded.Search, null) },
                        singleLine = true,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (searching) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = RadiosaliColors.MintPrimary)
                        }
                    }
                } else if (searchResults != null) {
                    val res = searchResults!!
                    // Priority 1: Artists FIRST
                    if (res.artists.isNotEmpty()) {
                        item { Text("خوانندگان مرتبط", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp) }
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(res.artists, key = { it.id }) { artist ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .width(86.dp)
                                            .clickable { onOpenDetail(DetailRoute.Artist(artist.slug, artist.name)) }
                                    ) {
                                        ArtworkImage(artist.imageUrl, artist.name, Modifier.size(80.dp), CircleShape)
                                        Spacer(Modifier.height(6.dp))
                                        Text(artist.name, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                    // Priority 2: Tracks
                    if (res.tracks.isNotEmpty()) {
                        val playables = res.tracks.map { it.toPlayable() }
                        item { Text("موزیک‌های مرتبط", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp) }
                        items(playables, key = { it.uid }) { item ->
                            TrackRow(
                                item = item,
                                isCurrent = playerState.currentItem?.uid == item.uid,
                                isPlaying = playerState.currentItem?.uid == item.uid && playerState.isPlaying,
                                isLiked = item.uid in likedIds,
                                isDownloaded = item.uid in downloadedIds,
                                isDownloading = item.uid in downloadingIds,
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
                        item { Text("پادکست‌ها", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp) }
                        items(res.podcasts, key = { "sp-${it.id}" }) { pod ->
                            ListItem(
                                headlineContent = { Text(pod.title, fontWeight = FontWeight.Bold) },
                                leadingContent = { ArtworkImage(pod.coverUrl ?: pod.image, pod.title, Modifier.size(48.dp)) },
                                modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable { onOpenDetail(DetailRoute.Podcast(pod.slug, pod.title)) }
                            )
                        }
                    }
                    if (res.audiobooks.isNotEmpty()) {
                        item { Text("کتاب‌های صوتی", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp) }
                        items(res.audiobooks, key = { "sb-${it.id}" }) { book ->
                            ListItem(
                                headlineContent = { Text(book.title, fontWeight = FontWeight.Bold) },
                                leadingContent = { ArtworkImage(book.coverUrl ?: book.image, book.title, Modifier.size(48.dp)) },
                                modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable { onOpenDetail(DetailRoute.Audiobook(book.slug, book.title)) }
                            )
                        }
                    }
                } else if (searchHistory.isNotEmpty()) {
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("جستجوهای اخیر", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            TextButton(onClick = onClearSearchHistory) { Text("پاک کردن", fontSize = 12.sp) }
                        }
                    }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(searchHistory) { term ->
                                AssistChip(onClick = { searchQuery = term }, label = { Text(term) })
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
                            placeholder = { Text("جستجو در پلی‌لیست‌ها", fontSize = 13.sp) },
                            singleLine = true,
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("all" to "همه", "parents" to "مادر", "children" to "زیرمجموعه‌ها").forEach { (key, label) ->
                                FilterChip(
                                    selected = playlistFilter == key,
                                    onClick = { playlistFilter = key },
                                    label = { Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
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
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        pair.forEach { alb ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .clickable { onOpenDetail(DetailRoute.Album(alb.slug, alb.title)) }
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ArtworkImage(alb.imageUrl, alb.title, Modifier.fillMaxWidth().aspectRatio(1f))
                                Text(alb.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(alb.artists?.firstOrNull()?.name ?: "آلبوم", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            ExploreSection.ARTISTS -> {
                items(artistsList.chunked(3)) { rowItems ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        rowItems.forEach { art ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .clickable { onOpenDetail(DetailRoute.Artist(art.slug, art.name)) }
                                    .padding(10.dp)
                            ) {
                                ArtworkImage(art.imageUrl, art.name, Modifier.fillMaxWidth().aspectRatio(1f), CircleShape)
                                Spacer(Modifier.height(6.dp))
                                Text(art.name, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                if (artistsHasMore) {
                    item {
                        val scope = rememberCoroutineScope()
                        Button(
                            onClick = {
                                if (!artistsLoading) {
                                    artistsLoading = true
                                    scope.launch {
                                        val res = runCatching {
                                            NetworkModule.api.getArtistsPage(page = artistsPage + 1, perPage = 36)
                                        }.getOrNull()
                                        if (res != null) {
                                            artistsList = (artistsList + res.data).distinctBy { it.id }
                                            artistsPage++
                                            artistsHasMore = res.meta?.hasMore ?: false
                                        } else {
                                            artistsHasMore = false
                                        }
                                        artistsLoading = false
                                    }
                                }
                            },
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (artistsLoading) "در حال بارگذاری..." else "بارگذاری هنرمندان بیشتر")
                        }
                    }
                }
            }

            ExploreSection.TRACKS -> {
                val playables = catalog.popularTracks.map { it.toPlayable() }
                items(playables, key = { it.uid }) { item ->
                    TrackRow(
                        item = item,
                        isCurrent = playerState.currentItem?.uid == item.uid,
                        isPlaying = playerState.currentItem?.uid == item.uid && playerState.isPlaying,
                        isLiked = item.uid in likedIds,
                        isDownloaded = item.uid in downloadedIds,
                        isDownloading = item.uid in downloadingIds,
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
