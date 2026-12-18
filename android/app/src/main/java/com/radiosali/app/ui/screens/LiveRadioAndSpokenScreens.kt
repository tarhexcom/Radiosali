package com.radiosali.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.radiosali.app.domain.model.*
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
    audiobooks: List<RadioAudiobook>,
    hasPlayer: Boolean,
    onOpenDetail: (DetailRoute) -> Unit
) {
    val palette = MaterialTheme.radiosali
    var tab by remember { mutableIntStateOf(0) }

    LazyColumn(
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
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "پادکست‌ها و کتاب‌های صوتی",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "منتخب پادکست‌های فارسی و کتاب‌های صوتی شنیدنی",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    label = { Text("پادکست‌ها", fontWeight = FontWeight.Bold) },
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
                    label = { Text("کتاب‌های صوتی", fontWeight = FontWeight.Bold) },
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
            items(podcasts.chunked(2)) { pair ->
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
            items(audiobooks.chunked(2)) { pair ->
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
    }
}
