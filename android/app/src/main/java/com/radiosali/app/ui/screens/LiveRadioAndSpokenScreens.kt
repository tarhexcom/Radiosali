package com.radiosali.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.radiosali.app.domain.model.*
import com.radiosali.app.domain.util.LyricsParser
import com.radiosali.app.playback.PlayerUiState
import com.radiosali.app.ui.components.CardMetrics
import com.radiosali.app.ui.components.ChannelBannerCard
import com.radiosali.app.ui.components.MediaSquareCard
import com.radiosali.app.ui.theme.RadiosaliColors
import com.radiosali.app.ui.theme.radiosali

@Composable
fun LiveRadioScreen(
    channels: List<RadioChannel>,
    playerState: PlayerUiState,
    onPlayLive: (RadioChannel) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 16.dp,
            bottom = if (playerState.currentItem != null) 168.dp else 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "کانال‌های رادیو زنده",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "پخش زنده و ۲۴ ساعته کانال‌های اختصاصی radiosali با کیفیت بالا",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        items(channels, key = { it.id }) { ch ->
            val isCurrent = playerState.currentItem?.uid == "live:${ch.slug}"
            ChannelBannerCard(
                channel = ch,
                isLive = true,
                isActive = isCurrent,
                isPlaying = isCurrent && playerState.isPlaying,
                isBuffering = isCurrent && playerState.isBuffering,
                layout = "wide",
                onClick = { onPlayLive(ch) }
            )
        }
    }
}

@Composable
fun SpokenScreen(
    podcasts: List<RadioPodcast>,
    podcastsTotal: Int = podcasts.size,
    podcastsHasMore: Boolean = false,
    podcastsLoadingMore: Boolean = false,
    audiobooks: List<RadioAudiobook>,
    audiobooksTotal: Int = audiobooks.size,
    audiobooksHasMore: Boolean = false,
    audiobooksLoadingMore: Boolean = false,
    hasPlayer: Boolean,
    onLoadMorePodcasts: () -> Unit = {},
    onLoadMoreAudiobooks: () -> Unit = {},
    onOpenDetail: (DetailRoute) -> Unit
) {
    val palette = MaterialTheme.radiosali
    var tab by remember { mutableIntStateOf(0) }
    val listState = rememberLazyListState()

    val activeHasMore = if (tab == 0) podcastsHasMore else audiobooksHasMore
    val activeLoading = if (tab == 0) podcastsLoadingMore else audiobooksLoadingMore

    val shouldLoadMore by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            totalItems > 0 && lastVisible >= totalItems - 3
        }
    }

    LaunchedEffect(shouldLoadMore, tab, activeHasMore, activeLoading) {
        if (shouldLoadMore && activeHasMore && !activeLoading) {
            if (tab == 0) onLoadMorePodcasts() else onLoadMoreAudiobooks()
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
            top = 16.dp,
            bottom = if (hasPlayer) 168.dp else 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "پادکست‌ها و کتاب‌های صوتی",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "آرشیو ${LyricsParser.formatPersianCount(maxOf(podcastsTotal, podcasts.size))} پادکست و ${LyricsParser.formatPersianCount(maxOf(audiobooksTotal, audiobooks.size))} کتاب صوتی با بارگذاری تدریجی",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item(key = "tabs") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    label = {
                        Text(
                            "پادکست‌ها (${LyricsParser.formatPersianCount(maxOf(podcastsTotal, podcasts.size))})",
                            fontWeight = FontWeight.Bold
                        )
                    },
                    shape = CircleShape,
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = tab == 0,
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
                FilterChip(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    label = {
                        Text(
                            "کتاب‌های صوتی (${LyricsParser.formatPersianCount(maxOf(audiobooksTotal, audiobooks.size))})",
                            fontWeight = FontWeight.Bold
                        )
                    },
                    shape = CircleShape,
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = tab == 1,
                        borderColor = palette.cardBorder,
                        selectedBorderColor = Color.Transparent
                    ),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = palette.inputBg,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        selectedContainerColor = RadiosaliColors.PurpleAccent,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }
        if (tab == 0) {
            items(
                items = podcasts.chunked(2),
                key = { pair -> "pod-${pair.firstOrNull()?.id ?: 0}" }
            ) { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(CardMetrics.GridGap)) {
                    pair.forEach { pod ->
                        MediaSquareCard(
                            imageUrl = pod.coverUrl ?: pod.image,
                            title = pod.title,
                            subtitle = pod.authorName ?: "پادکست",
                            subtitleColor = palette.purpleText,
                            onClick = { onOpenDetail(DetailRoute.Podcast(pod.slug, pod.title)) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        } else {
            items(
                items = audiobooks.chunked(2),
                key = { pair -> "book-${pair.firstOrNull()?.id ?: 0}" }
            ) { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(CardMetrics.GridGap)) {
                    pair.forEach { book ->
                        MediaSquareCard(
                            imageUrl = book.coverUrl ?: book.image,
                            title = book.title,
                            subtitle = book.authorName ?: "کتاب صوتی",
                            subtitleColor = palette.mintText,
                            onClick = { onOpenDetail(DetailRoute.Audiobook(book.slug, book.title)) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        if (activeLoading || activeHasMore) {
            item(key = "load-more-$tab") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (activeLoading) {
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
                                text = "در حال دریافت موارد بیشتر...",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = { if (tab == 0) onLoadMorePodcasts() else onLoadMoreAudiobooks() },
                            shape = CircleShape
                        ) {
                            Text("بارگذاری موارد بیشتر", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
