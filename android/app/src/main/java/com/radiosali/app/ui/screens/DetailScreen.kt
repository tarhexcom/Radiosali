package com.radiosali.app.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.radiosali.app.data.remote.ApiResponseParser
import com.radiosali.app.data.remote.LiveChannelParser
import com.radiosali.app.data.remote.NetworkModule
import com.radiosali.app.data.remote.toPlayable
import com.radiosali.app.domain.util.LyricsParser
import com.radiosali.app.domain.util.ShareAndDeepLinks
import com.radiosali.app.domain.model.*
import com.radiosali.app.playback.PlayerUiState
import com.radiosali.app.ui.components.ArtworkImage
import com.radiosali.app.ui.components.CardMetrics
import com.radiosali.app.ui.components.ChannelBannerCard
import com.radiosali.app.ui.components.MediaSquareCard
import com.radiosali.app.ui.components.RsCard
import com.radiosali.app.ui.components.TrackRow
import com.radiosali.app.ui.theme.RadiosaliColors
import com.radiosali.app.ui.theme.radiosali
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import androidx.compose.foundation.clickable

@Composable
fun DetailScreen(
    route: DetailRoute,
    playerState: PlayerUiState,
    likedIds: Set<String>,
    downloadedIds: Set<String>,
    downloadingIds: Set<String>,
    allPlaylists: List<RadioChannel> = emptyList(),
    onBack: () -> Unit,
    onPlayItem: (PlayableItem, List<PlayableItem>?) -> Unit,
    onPlaylistPlayed: (String) -> Unit = {},
    onTogglePlay: () -> Unit,
    onToggleLike: (PlayableItem) -> Unit,
    onDownload: (PlayableItem) -> Unit,
    onAddPlaylist: (PlayableItem) -> Unit,
    onOpenArtist: (String, String?) -> Unit,
    onOpenDetail: (DetailRoute) -> Unit
) {
    val palette = MaterialTheme.radiosali
    val context = LocalContext.current
    var loading by remember(route) { mutableStateOf(true) }
    var title by remember(route) { mutableStateOf("") }
    var description by remember(route) { mutableStateOf<String?>(null) }
    var coverUrl by remember(route) { mutableStateOf<String?>(null) }
    var childPlaylists by remember(route) { mutableStateOf<List<RadioChannel>>(emptyList()) }
    var items by remember(route) { mutableStateOf<List<PlayableItem>>(emptyList()) }
    var albums by remember(route) { mutableStateOf<List<RadioAlbum>>(emptyList()) }
    var similarArtists by remember(route) { mutableStateOf<List<RadioArtist>>(emptyList()) }
    var error by remember(route) { mutableStateOf<String?>(null) }
    var bioExpanded by remember(route) { mutableStateOf(false) }
    var bioHasOverflow by remember(route, description) { mutableStateOf(false) }

    LaunchedEffect(route) {
        loading = true
        error = null
        try {
            val api = NetworkModule.api
            when (route) {
                is DetailRoute.Playlist -> {
                    title = route.title
                    coverUrl = route.channel?.bannerUrl
                    description = route.channel?.description
                    childPlaylists = LiveChannelParser.mergeChildPlaylists(
                        parentId = route.channel?.id,
                        parentSlug = route.slug,
                        apiChildren = route.channel?.children.orEmpty(),
                        allPlaylists = allPlaylists
                    )
                    val detailDef = async {
                        runCatching {
                            val response = api.getChannelDetailRaw(route.slug)
                            if (response.isSuccessful) {
                                val raw = response.body()?.string().orEmpty()
                                if (raw.isNotBlank()) {
                                    LiveChannelParser.parseChannelDetailResponse(raw)
                                } else null
                            } else null
                        }.getOrNull()
                    }
                    val tracksDef = async {
                        runCatching { api.getChannelTracks(route.slug).data }.getOrNull()
                    }
                    val detail = detailDef.await()
                    val tracksData = tracksDef.await()
                    val mergedChannel = detail ?: tracksData?.channel ?: route.channel
                    title = mergedChannel?.name?.takeIf { it.isNotBlank() } ?: route.title
                    description = detail?.description ?: tracksData?.channel?.description ?: route.channel?.description
                    coverUrl = detail?.bannerUrl ?: tracksData?.channel?.bannerUrl ?: route.channel?.bannerUrl
                    childPlaylists = LiveChannelParser.mergeChildPlaylists(
                        parentId = mergedChannel?.id ?: route.channel?.id,
                        parentSlug = mergedChannel?.slug?.takeIf { it.isNotBlank() } ?: route.slug,
                        apiChildren = detail?.children.orEmpty(),
                        allPlaylists = allPlaylists
                    )
                    val playlistName = title
                    items = tracksData?.tracks.orEmpty().map {
                        it.toPlayable().copy(
                            channelSlug = route.slug,
                            channelName = playlistName
                        )
                    }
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
                    val response = api.getPodcastDetailRaw(route.slug)
                    if (!response.isSuccessful) {
                        throw IllegalStateException("خطا در دریافت پادکست (${response.code()})")
                    }
                    val raw = withContext(Dispatchers.IO) { response.body()?.string().orEmpty() }
                    val data = ApiResponseParser.parseWrappedOrRaw(raw, RadioPodcastDetail::class.java)
                    title = data.title.ifBlank { route.title }
                    description = data.description
                    coverUrl = data.coverUrl ?: data.image
                    val summary = RadioPodcast(
                        id = data.id,
                        slug = data.slug.ifBlank { route.slug },
                        title = title,
                        description = data.description,
                        coverUrl = data.coverUrl,
                        image = data.image,
                        authorName = data.authorName,
                        episodeCount = data.episodeCount
                    )
                    items = data.episodes.orEmpty()
                        .filter { it.url.isNotBlank() || !it.directUrl.isNullOrBlank() }
                        .map { it.toPlayable(summary) }
                }
                is DetailRoute.Audiobook -> {
                    val response = api.getAudiobookDetailRaw(route.slug)
                    if (!response.isSuccessful) {
                        throw IllegalStateException("خطا در دریافت کتاب صوتی (${response.code()})")
                    }
                    val raw = withContext(Dispatchers.IO) { response.body()?.string().orEmpty() }
                    val data = ApiResponseParser.parseWrappedOrRaw(raw, RadioAudiobookDetail::class.java)
                    title = data.title.ifBlank { route.title }
                    description = data.description
                    coverUrl = data.coverUrl ?: data.image
                    val summary = RadioAudiobook(
                        id = data.id,
                        slug = data.slug.ifBlank { route.slug },
                        title = title,
                        description = data.description,
                        coverUrl = data.coverUrl,
                        image = data.image,
                        authorName = data.authorName,
                        chapterCount = data.chapterCount
                    )
                    items = data.chapters.orEmpty()
                        .filter { it.url.isNotBlank() || !it.directUrl.isNullOrBlank() }
                        .map { it.toPlayable(summary) }
                }
                is DetailRoute.Genre -> {
                    val data = api.getGenreDetail(route.slug).data
                    title = data.name
                    coverUrl = data.tracks.firstOrNull()?.coverUrl
                    items = data.tracks.map { it.toPlayable() }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = "خطا در بارگذاری اطلاعات"
        } finally {
            loading = false
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = if (playerState.currentItem != null) 168.dp else 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "بازگشت",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "بازگشت",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                IconButton(
                    onClick = {
                        val (subj, text) = ShareAndDeepLinks.buildDetailShareText(route)
                        ShareAndDeepLinks.shareText(context, subj, text)
                    }
                ) {
                    Icon(
                        Icons.Rounded.Share,
                        contentDescription = "اشتراک‌گذاری",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        item {
            RsCard(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ArtworkImage(
                            url = coverUrl,
                            contentDescription = title,
                            modifier = Modifier
                                .size(96.dp)
                                .border(
                                    1.dp,
                                    palette.cardBorder,
                                    if (route is DetailRoute.Artist) CircleShape else RoundedCornerShape(20.dp)
                                ),
                            shape = if (route is DetailRoute.Artist) CircleShape else RoundedCornerShape(20.dp)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = when (route) {
                                    is DetailRoute.Playlist -> "پلی‌لیست radiosali"
                                    is DetailRoute.Artist -> "هنرمند"
                                    is DetailRoute.Album -> "آلبوم موسیقی"
                                    is DetailRoute.Podcast -> "پادکست"
                                    is DetailRoute.Audiobook -> "کتاب صوتی"
                                    is DetailRoute.Genre -> "سبک موسیقی"
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = RadiosaliColors.MintPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                title,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!description.isNullOrBlank() && description!!.length <= 90 && !bioExpanded) {
                                Text(
                                    description!!,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (!description.isNullOrBlank() && (description!!.length > 90 || bioExpanded)) {
                        val expandLabel = if (route is DetailRoute.Artist) "مشاهده کامل بیوگرافی" else "مشاهده کامل توضیحات"
                        val canToggle = bioHasOverflow || bioExpanded || description!!.length > 110
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateContentSize()
                                .then(
                                    if (canToggle) Modifier.clickable { bioExpanded = !bioExpanded }
                                    else Modifier
                                ),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = description!!,
                                fontSize = 13.sp,
                                lineHeight = 22.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = if (bioExpanded) Int.MAX_VALUE else 3,
                                overflow = if (bioExpanded) TextOverflow.Clip else TextOverflow.Ellipsis,
                                onTextLayout = { result ->
                                    if (!bioExpanded) {
                                        bioHasOverflow = result.hasVisualOverflow
                                    }
                                }
                            )
                            if (canToggle) {
                                Text(
                                    text = if (bioExpanded) "بستن" else expandLabel,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RadiosaliColors.MintPrimary
                                )
                            }
                        }
                    }

                    if (items.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    if (route is DetailRoute.Playlist) onPlaylistPlayed(route.slug)
                                    onPlayItem(items.first(), items)
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = RadiosaliColors.MintPrimary,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(19.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "پخش همه",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            FilledTonalButton(
                                onClick = {
                                    if (route is DetailRoute.Playlist) onPlaylistPlayed(route.slug)
                                    val shuffled = items.shuffled()
                                    onPlayItem(shuffled.first(), shuffled)
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = palette.purpleSoftBg,
                                    contentColor = palette.purpleText
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                Icon(Icons.Rounded.Shuffle, null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "پخش تصادفی",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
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
                RsCard(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        error!!,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            if (childPlaylists.isNotEmpty()) {
                item {
                    Text(
                        "پلی‌لیست‌های زیرمجموعه (${LyricsParser.formatPersianCount(childPlaylists.size)})",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                items(childPlaylists.chunked(2)) { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(CardMetrics.GridGap)) {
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
                val listIsLtr = LyricsParser.isLtrPlayables(items)
                itemsIndexed(
                    items = items,
                    key = { idx, it -> "${it.uid}-$idx" }
                ) { _, item ->
                    val shape = RoundedCornerShape(18.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.radiosali.cardBg, shape)
                            .border(1.dp, MaterialTheme.radiosali.cardBorder, shape)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        TrackRow(
                            item = item,
                            isCurrent = playerState.currentItem?.uid == item.uid,
                            isPlaying = playerState.currentItem?.uid == item.uid && playerState.isPlaying,
                            isLiked = item.uid in likedIds,
                            isDownloaded = item.uid in downloadedIds,
                            isDownloading = item.uid in downloadingIds,
                            isLtr = listIsLtr,
                            onPlayClick = {
                                if (playerState.currentItem?.uid == item.uid) {
                                    onTogglePlay()
                                } else {
                                    if (route is DetailRoute.Playlist) onPlaylistPlayed(route.slug)
                                    onPlayItem(item, items)
                                }
                            },
                            onArtistClick = { onOpenArtist(item.artist, item.artistSlug) },
                            onLikeClick = { onToggleLike(item) },
                            onDownloadClick = { onDownload(item) },
                            onAddPlaylistClick = { onAddPlaylist(item) }
                        )
                    }
                }
            }

            if (albums.isNotEmpty()) {
                item {
                    Text(
                        "آلبوم‌ها و تک‌آهنگ‌ها",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(CardMetrics.GridGap)) {
                        items(albums, key = { it.id }) { alb ->
                            MediaSquareCard(
                                imageUrl = alb.imageUrl,
                                title = alb.title,
                                subtitle = "آلبوم",
                                showPlayButton = true,
                                onClick = { onOpenDetail(DetailRoute.Album(alb.slug, alb.title)) },
                                modifier = Modifier.width(CardMetrics.MediaRailWidth)
                            )
                        }
                    }
                }
            }

            if (similarArtists.isNotEmpty()) {
                item {
                    Text(
                        "هنرمندان مشابه",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(similarArtists.take(8), key = { it.id }) { art ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(82.dp)
                                    .clickable { onOpenDetail(DetailRoute.Artist(art.slug, art.name)) }
                            ) {
                                ArtworkImage(
                                    art.imageUrl,
                                    art.name,
                                    Modifier
                                        .size(76.dp)
                                        .border(1.dp, palette.cardBorder, CircleShape),
                                    CircleShape
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    art.name,
                                    fontSize = 11.sp,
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
        }
    }
}
