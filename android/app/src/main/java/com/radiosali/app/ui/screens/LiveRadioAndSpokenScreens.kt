package com.radiosali.app.ui.screens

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
import com.radiosali.app.ui.components.ArtworkImage
import com.radiosali.app.ui.components.ChannelBannerCard
import com.radiosali.app.ui.components.RsCard
import com.radiosali.app.ui.theme.RadiosaliColors

@Composable
fun LiveRadioScreen(
    channels: List<RadioChannel>,
    playerState: PlayerUiState,
    onPlayLive: (RadioChannel) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 16.dp,
            bottom = if (playerState.currentItem != null) 168.dp else 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "کانال‌های رادیو زنده",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold
            )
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
    var tab by remember { mutableIntStateOf(0) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 16.dp,
            bottom = if (hasPlayer) 168.dp else 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("پادکست‌ها و کتاب‌های صوتی", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    label = { Text("پادکست‌ها", fontWeight = FontWeight.Bold) },
                    shape = CircleShape,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RadiosaliColors.MintPrimary,
                        selectedLabelColor = Color.White
                    )
                )
                FilterChip(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    label = { Text("کتاب‌های صوتی", fontWeight = FontWeight.Bold) },
                    shape = CircleShape,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RadiosaliColors.PurpleAccent,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }
        if (tab == 0) {
            items(podcasts.chunked(2)) { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { pod ->
                        RsCard(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(18.dp),
                            onClick = { onOpenDetail(DetailRoute.Podcast(pod.slug, pod.title)) }
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                ArtworkImage(pod.coverUrl ?: pod.image, pod.title, Modifier.fillMaxWidth().aspectRatio(1f), RoundedCornerShape(12.dp))
                                Text(pod.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(pod.authorName ?: "پادکست", fontSize = 11.sp, color = RadiosaliColors.PurpleAccent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        } else {
            items(audiobooks.chunked(2)) { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { book ->
                        RsCard(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(18.dp),
                            onClick = { onOpenDetail(DetailRoute.Audiobook(book.slug, book.title)) }
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                ArtworkImage(book.coverUrl ?: book.image, book.title, Modifier.fillMaxWidth().aspectRatio(1f), RoundedCornerShape(12.dp))
                                Text(book.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(book.authorName ?: "کتاب صوتی", fontSize = 11.sp, color = RadiosaliColors.MintDark, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
