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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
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
import com.radiosali.app.playback.PlayerUiState
import com.radiosali.app.ui.components.ArtworkImage
import com.radiosali.app.ui.components.ChannelBannerCard
import com.radiosali.app.ui.components.TrackRow
import com.radiosali.app.ui.theme.RadiosaliColors
import kotlinx.coroutines.async

@Composable
fun DetailScreen(
    route: DetailRoute,
    playerState: PlayerUiState,
    likedIds: Set<String>,
    downloadedIds: Set<String>,
    downloadingIds: Set<String>,
    onBack: () -> Unit,
    onPlayItem: (PlayableItem, List<PlayableItem>?) -> Unit,
    onTogglePlay: () -> Unit,
    onToggleLike: (PlayableItem) -> Unit,
    onDownload: (PlayableItem) -> Unit,
    onAddPlaylist: (PlayableItem) -> Unit,
    onOpenArtist: (String, String?) -> Unit,
    onOpenDetail: (DetailRoute) -> Unit
) {
    var loading by remember(route) { mutableStateOf(true) }
    var title by remember(route) { mutableStateOf("") }
    var description by remember(route) { mutableStateOf<String?>(null) }
    var coverUrl by remember(route) { mutableStateOf<String?>(null) }
    var childPlaylists by remember(route) { mutableStateOf<List<RadioChannel>>(emptyList()) }
    var items by remember(route) { mutableStateOf<List<PlayableItem>>(emptyList()) }
    var albums by remember(route) { mutableStateOf<List<RadioAlbum>>(emptyList()) }
    var similarArtists by remember(route) { mutableStateOf<List<RadioArtist>>(emptyList()) }
    var error by remember(route) { mutableStateOf<String?>(null) }

    LaunchedEffect(route) {
        loading = true
        error = null
        try {
            val api = NetworkModule.api
            when (route) {
                is DetailRoute.Playlist -> {
                    title = route.title
                    val detailDef = async { runCatching { api.getChannelDetail(route.slug) }.getOrNull() }
                    val tracksDef = async { runCatching { api.getChannelTracks(route.slug).data.tracks }.getOrDefault(emptyList()) }
                    val detail = detailDef.await()
                    val tracks = tracksDef.await()
                    title = detail?.name ?: route.title
                    description = detail?.description
                    coverUrl = detail?.bannerUrl ?: route.channel?.bannerUrl
                    childPlaylists = detail?.children.orEmpty()
                    items = tracks.map { it.toPlayable() }
                }
                is DetailRoute.Artist -> {
                    val data = api.getArtistDetail(route.slug).data
                    title = data.name
                    description = data.bio
                    coverUrl = data.imageUrl
                    items = data.tracks.map { it.toPlayable() }
                    albums = data.albums.orEmpty() + data.singles.orEmpty()
                    similarArtists = data.similarArtists.orEmpty()
                }
                is DetailRoute.Album -> {
                    val data = api.getAlbumDetail(route.slug).data
                    title = data.title
                    coverUrl = data.imageUrl
                    items = data.tracks.map { it.toPlayable() }
                }
                is DetailRoute.Podcast -> {
                    val data = api.getPodcastDetail(route.slug).data
                    title = data.title
                    description = data.description
                    coverUrl = data.coverUrl ?: data.image
                    val summary = RadioPodcast(data.id, data.slug, data.title, data.description, data.coverUrl, data.image, data.authorName)
                    items = data.episodes.map { it.toPlayable(summary) }
                }
                is DetailRoute.Audiobook -> {
                    val data = api.getAudiobookDetail(route.slug).data
                    title = data.title
                    description = data.description
                    coverUrl = data.coverUrl ?: data.image
                    val summary = RadioAudiobook(data.id, data.slug, data.title, data.description, data.coverUrl, data.image, data.authorName)
                    items = data.chapters.map { it.toPlayable(summary) }
                }
                is DetailRoute.Genre -> {
                    val data = api.getGenreDetail(route.slug).data
                    title = data.name
                    coverUrl = data.tracks.firstOrNull()?.coverUrl
                    items = data.tracks.map { it.toPlayable() }
                }
            }
        } catch (e: Exception) {
            error = "خطا در بارگذاری اطلاعات"
        } finally {
            loading = false
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = if (playerState.currentItem != null) 168.dp else 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            TextButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "بازگشت")
                Spacer(Modifier.width(6.dp))
                Text("بازگشت", fontWeight = FontWeight.Bold)
            }
        }

        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ArtworkImage(
                    url = coverUrl,
                    contentDescription = title,
                    modifier = Modifier.size(108.dp),
                    shape = if (route is DetailRoute.Artist) CircleShape else RoundedCornerShape(22.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(title, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2)
                    if (!description.isNullOrBlank()) {
                        Text(description!!, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                    if (items.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onPlayItem(items.first(), items) },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = RadiosaliColors.MintPrimary)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("پخش همه", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            FilledTonalButton(
                                onClick = {
                                    val shuffled = items.shuffled()
                                    onPlayItem(shuffled.first(), shuffled)
                                },
                                shape = CircleShape
                            ) {
                                Icon(Icons.Rounded.Shuffle, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("تصادفی", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        if (loading) {
            item {
                Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = RadiosaliColors.MintPrimary)
                }
            }
        } else if (error != null) {
            item {
                Text(error!!, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
            }
        } else {
            if (childPlaylists.isNotEmpty()) {
                item { Text("پلی‌لیست‌های زیرمجموعه", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold) }
                items(childPlaylists.chunked(2)) { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { child ->
                            ChannelBannerCard(
                                channel = child,
                                onClick = { onOpenDetail(DetailRoute.Playlist(child.slug, child.name, child)) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            if (items.isNotEmpty()) {
                item {
                    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface) {
                        Column(Modifier.padding(10.dp)) {
                            items.forEach { item ->
                                TrackRow(
                                    item = item,
                                    isCurrent = playerState.currentItem?.uid == item.uid,
                                    isPlaying = playerState.currentItem?.uid == item.uid && playerState.isPlaying,
                                    isLiked = item.uid in likedIds,
                                    isDownloaded = item.uid in downloadedIds,
                                    isDownloading = item.uid in downloadingIds,
                                    onPlayClick = { if (playerState.currentItem?.uid == item.uid) onTogglePlay() else onPlayItem(item, items) },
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

            if (albums.isNotEmpty()) {
                item { Text("آلبوم‌ها و تک‌آهنگ‌ها", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold) }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(albums, key = { it.id }) { alb ->
                            Column(
                                modifier = Modifier
                                    .width(128.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .clickable { onOpenDetail(DetailRoute.Album(alb.slug, alb.title)) }
                                    .padding(8.dp)
                            ) {
                                ArtworkImage(alb.imageUrl, alb.title, Modifier.fillMaxWidth().aspectRatio(1f))
                                Spacer(Modifier.height(6.dp))
                                Text(alb.title, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            if (similarArtists.isNotEmpty()) {
                item { Text("هنرمندان مشابه", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold) }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(similarArtists.take(8), key = { it.id }) { art ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(82.dp)
                                    .clickable { onOpenDetail(DetailRoute.Artist(art.slug, art.name)) }
                            ) {
                                ArtworkImage(art.imageUrl, art.name, Modifier.size(76.dp), CircleShape)
                                Spacer(Modifier.height(4.dp))
                                Text(art.name, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}
