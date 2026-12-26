package com.radiosali.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.radiosali.app.domain.model.PlayableItem
import com.radiosali.app.domain.model.PlayableKind
import com.radiosali.app.domain.util.LyricsParser
import com.radiosali.app.domain.util.ShareAndDeepLinks
import com.radiosali.app.playback.PlayerUiState
import com.radiosali.app.playback.RepeatModeState
import com.radiosali.app.ui.components.ArtworkImage
import com.radiosali.app.ui.components.LiveEqualizerBars
import com.radiosali.app.ui.components.RsCard
import com.radiosali.app.ui.theme.RadiosaliColors
import com.radiosali.app.ui.theme.radiosali

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullPlayerSheet(
    state: PlayerUiState,
    isLiked: Boolean,
    isDownloaded: Boolean,
    onDismiss: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSeek: (Double) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSetPlaybackSpeed: (Float) -> Unit = {},
    onSetSleepTimer: (Int?) -> Unit = {},
    onSkipBy: (Double) -> Unit = {},
    onSetSleepAtEndOfTrack: (Boolean) -> Unit = {},
    onMoveQueueItem: (Int, Int) -> Unit = { _, _ -> },
    onRemoveQueueItem: (Int) -> Unit = {},
    onClearQueue: () -> Unit = {},
    onToggleLike: () -> Unit,
    onDownload: () -> Unit,
    onAddPlaylist: () -> Unit = {},
    onPlayQueueItem: (PlayableItem) -> Unit,
    onArtistClick: (String, String?) -> Unit,
    onAdCtaClick: (String?) -> Unit,
    onOpenCarMode: (() -> Unit)? = null
) {
    val palette = MaterialTheme.radiosali
    var showUtilityPanel by remember { mutableStateOf(false) }
    val item = state.currentItem ?: return
    val context = LocalContext.current
    val isLive = item.kind == PlayableKind.LIVE
    val isAd = item.kind == PlayableKind.AD
    val isSpoken = item.kind == PlayableKind.PODCAST || item.kind == PlayableKind.AUDIOBOOK
    var activeTab by remember { mutableIntStateOf(0) } // 0: در حال پخش | 1: متن | 2: صف
    val lyricsLines = remember(item.lyrics) { LyricsParser.parseLrcLyrics(item.lyrics) }
    val isTimed = remember(lyricsLines) { LyricsParser.hasTimedLyrics(lyricsLines) }
    val activeLyricIdx = LyricsParser.activeLineIndex(lyricsLines, state.currentTimeSeconds)
    val lyricsListState = rememberLazyListState()

    LaunchedEffect(activeLyricIdx, activeTab) {
        if (activeTab == 1 && activeLyricIdx >= 0) {
            lyricsListState.animateScrollToItem((activeLyricIdx - 2).coerceAtLeast(0))
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        scrimColor = MaterialTheme.colorScheme.scrim,
        dragHandle = null,
        modifier = Modifier.fillMaxHeight(0.96f)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Subtle ambient top glow matching NowPlayingSheet.tsx
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                RadiosaliColors.MintPrimary.copy(alpha = if (palette.isDark) 0.16f else 0.20f),
                                RadiosaliColors.PurpleAccent.copy(alpha = if (palette.isDark) 0.12f else 0.08f),
                                Color.Transparent
                            )
                        )
                    )
            )

            Column(modifier = Modifier.fillMaxSize()) {
                // Top Bar with Close + Segmented Pill Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .background(palette.headerBg.copy(alpha = 0.88f))
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "بستن",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        listOf("در حال پخش", "متن", "صف").forEachIndexed { idx, label ->
                            val selected = activeTab == idx
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (selected) RadiosaliColors.MintPrimary else Color.Transparent)
                                    .clickable { activeTab = idx }
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = label,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (idx == 1 && isTimed && !selected) {
                                        Box(Modifier.size(6.dp).clip(CircleShape).background(RadiosaliColors.MintPrimary))
                                    }
                                }
                            }
                        }
                    }

                    if (item.kind != PlayableKind.AD) {
                        IconButton(
                            onClick = {
                                val (subj, text) = ShareAndDeepLinks.buildPlayableShareText(item)
                                ShareAndDeepLinks.shareText(context, subj, text)
                            }
                        ) {
                            Icon(
                                Icons.Rounded.Share,
                                contentDescription = "اشتراک‌گذاری",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    } else {
                        Box(modifier = Modifier.size(40.dp))
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                when (activeTab) {
                    0 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(horizontal = 24.dp, vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(248.dp)
                                    .shadow(18.dp, RoundedCornerShape(28.dp), ambientColor = Color(0xFF22242B).copy(0.20f))
                                    .clip(RoundedCornerShape(28.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(28.dp))
                            ) {
                                ArtworkImage(item.coverUrl, item.title, Modifier.fillMaxSize(), RoundedCornerShape(28.dp))
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = item.title,
                                        fontSize = 21.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 2,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = if (item.kind == PlayableKind.TRACK) {
                                            Modifier.clickable { onArtistClick(item.artist, item.artistSlug) }
                                        } else Modifier
                                    ) {
                                        if (item.kind == PlayableKind.TRACK) {
                                            Icon(Icons.Rounded.Person, null, tint = palette.mintText, modifier = Modifier.size(16.dp))
                                        }
                                        Text(
                                            text = item.artist,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (item.kind == PlayableKind.TRACK) palette.mintText else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                if (!state.isAdLocked && !isAd) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        if (!isLive) {
                                            IconButton(
                                                onClick = onAddPlaylist,
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                            ) {
                                                Icon(
                                                    Icons.Rounded.CreateNewFolder,
                                                    contentDescription = "افزودن به پلی‌لیست",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(
                                                onClick = onDownload,
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(if (isDownloaded) palette.mintSoftBg else Color.Transparent)
                                            ) {
                                                Icon(
                                                    if (isDownloaded) Icons.Rounded.CheckCircle else Icons.Rounded.Download,
                                                    contentDescription = "ذخیره آفلاین",
                                                    tint = if (isDownloaded) RadiosaliColors.MintPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = onToggleLike,
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (isLiked) palette.purpleSoftBg else Color.Transparent)
                                        ) {
                                            Icon(
                                                if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                                contentDescription = "علاقه‌مندی",
                                                tint = if (isLiked) palette.purpleText else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            // Ad / Voleh companion banner
                            if (isAd) {
                                RsCard(
                                    shape = RoundedCornerShape(18.dp),
                                    borderColor = RadiosaliColors.PurpleAccent.copy(alpha = 0.30f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(MaterialTheme.colorScheme.secondaryContainer)
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(Icons.Rounded.Campaign, null, tint = RadiosaliColors.PurpleAccent)
                                            Text(
                                                text = if (item.adKind == "voleh") "پخش وله معرفی رادیو تا پایان" else "پخش پیام بازرگانی",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = RadiosaliColors.PurpleAccent
                                            )
                                        }
                                        if (!item.ctaText.isNullOrBlank() && !item.ctaUrl.isNullOrBlank()) {
                                            Button(
                                                onClick = {
                                                    onAdCtaClick(item.telemetryToken)
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.ctaUrl)))
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = RadiosaliColors.MintPrimary),
                                                shape = CircleShape,
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                            ) {
                                                Text(item.ctaText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }

                            // Scrubber or Live card
                            if (isLive) {
                                RsCard(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(Icons.Rounded.Radio, null, tint = palette.mintText, modifier = Modifier.size(18.dp))
                                            Text("پخش زنده radiosali", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = palette.mintText)
                                        }
                                        if (state.isPlaying) LiveEqualizerBars(barHeight = 16.dp)
                                    }
                                }
                            } else {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Column(Modifier.fillMaxWidth()) {
                                        Slider(
                                            value = state.currentTimeSeconds.toFloat(),
                                            onValueChange = { if (!state.isAdLocked) onSeek(it.toDouble()) },
                                            valueRange = 0f..state.durationSeconds.coerceAtLeast(1.0).toFloat(),
                                            enabled = !state.isAdLocked,
                                            colors = SliderDefaults.colors(
                                                thumbColor = RadiosaliColors.MintPrimary,
                                                activeTrackColor = RadiosaliColors.MintPrimary,
                                                inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant
                                            )
                                        )
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(LyricsParser.formatDuration(state.currentTimeSeconds.toInt()), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(LyricsParser.formatDuration(state.durationSeconds.toInt()), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }

                            // Primary Transport Controls (strictly LTR)
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = onToggleShuffle,
                                        enabled = !state.isAdLocked && !isLive,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (state.shuffle) palette.mintSoftBg else Color.Transparent)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Shuffle,
                                            contentDescription = "تصادفی",
                                            tint = if (state.shuffle) RadiosaliColors.MintPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isSpoken) {
                                        IconButton(
                                            onClick = { onSkipBy(-15.0) },
                                            enabled = !state.isAdLocked,
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Icon(
                                                    Icons.Rounded.FastRewind,
                                                    contentDescription = "۱۵ ثانیه به عقب",
                                                    tint = if (!state.isAdLocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(0.4f),
                                                    modifier = Modifier.size(22.dp)
                                                )
                                                Text(
                                                    "۱۵ث",
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (!state.isAdLocked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(0.4f)
                                                )
                                            }
                                        }
                                    } else {
                                        IconButton(onClick = onPrev, enabled = !state.isAdLocked && !isLive) {
                                            Icon(
                                                Icons.Rounded.SkipPrevious,
                                                contentDescription = "قبلی",
                                                tint = if (!state.isAdLocked && !isLive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(0.4f),
                                                modifier = Modifier.size(30.dp)
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = onTogglePlay,
                                        modifier = Modifier
                                            .size(64.dp)
                                            .shadow(12.dp, CircleShape, ambientColor = RadiosaliColors.MintPrimary.copy(0.4f))
                                            .clip(CircleShape)
                                            .background(RadiosaliColors.MintPrimary)
                                    ) {
                                        if (state.isBuffering) {
                                            CircularProgressIndicator(Modifier.size(26.dp), color = Color.White, strokeWidth = 2.5.dp)
                                        } else {
                                            Icon(
                                                imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                contentDescription = "پخش / توقف",
                                                tint = Color.White,
                                                modifier = Modifier.size(34.dp)
                                            )
                                        }
                                    }
                                    if (isSpoken) {
                                        IconButton(
                                            onClick = { onSkipBy(15.0) },
                                            enabled = !state.isAdLocked,
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Icon(
                                                    Icons.Rounded.FastForward,
                                                    contentDescription = "۱۵ ثانیه به جلو",
                                                    tint = if (!state.isAdLocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(0.4f),
                                                    modifier = Modifier.size(22.dp)
                                                )
                                                Text(
                                                    "۱۵ث",
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (!state.isAdLocked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(0.4f)
                                                )
                                            }
                                        }
                                    } else {
                                        IconButton(onClick = onNext, enabled = !state.isAdLocked && !isLive) {
                                            Icon(
                                                Icons.Rounded.SkipNext,
                                                contentDescription = "بعدی",
                                                tint = if (!state.isAdLocked && !isLive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(0.4f),
                                                modifier = Modifier.size(30.dp)
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = onCycleRepeat,
                                        enabled = !state.isAdLocked && !isLive,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (state.repeatMode != RepeatModeState.OFF) palette.mintSoftBg else Color.Transparent)
                                    ) {
                                        Icon(
                                            imageVector = if (state.repeatMode == RepeatModeState.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                            contentDescription = "تکرار",
                                            tint = if (state.repeatMode != RepeatModeState.OFF) RadiosaliColors.MintPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            // Utility Row: Speed & Sleep Timer (matching NowPlayingSheet.tsx)
                            if (!isAd) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (!isLive) {
                                        Surface(
                                            shape = CircleShape,
                                            color = palette.inputBg,
                                            border = androidx.compose.foundation.BorderStroke(1.dp, palette.cardBorder),
                                            modifier = Modifier.clickable { showUtilityPanel = !showUtilityPanel }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(Icons.Rounded.Speed, null, tint = palette.mintText, modifier = Modifier.size(15.dp))
                                                Text("${state.playbackSpeed}x", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                            }
                                        }
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = if (state.sleepSecondsLeft != null || state.sleepAtEndOfTrack) palette.purpleSoftBg else palette.inputBg,
                                        border = androidx.compose.foundation.BorderStroke(1.dp, palette.cardBorder),
                                        modifier = Modifier.clickable { showUtilityPanel = !showUtilityPanel }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(Icons.Rounded.Bedtime, null, tint = palette.purpleText, modifier = Modifier.size(15.dp))
                                            Text(
                                                text = when {
                                                    state.sleepAtEndOfTrack -> "پایان قطعه"
                                                    state.sleepSecondsLeft != null -> LyricsParser.formatDuration(state.sleepSecondsLeft)
                                                    else -> "تایمر خواب"
                                                },
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                    if (onOpenCarMode != null) {
                                        Surface(
                                            shape = CircleShape,
                                            color = palette.mintSoftBg,
                                            border = androidx.compose.foundation.BorderStroke(
                                                1.dp,
                                                RadiosaliColors.MintPrimary.copy(alpha = 0.35f)
                                            ),
                                            modifier = Modifier.clickable { onOpenCarMode() }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(Icons.Rounded.DirectionsCar, null, tint = palette.mintText, modifier = Modifier.size(15.dp))
                                                Text("حالت خودرو", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.mintText)
                                            }
                                        }
                                    }
                                }
                                if (showUtilityPanel) {
                                    RsCard(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (!isLive) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    listOf(0.75f, 1f, 1.25f, 1.5f, 2f).forEach { spd ->
                                                        val sel = state.playbackSpeed == spd
                                                        Surface(
                                                            shape = CircleShape,
                                                            color = if (sel) RadiosaliColors.MintPrimary else palette.inputBg,
                                                            modifier = Modifier.clickable { onSetPlaybackSpeed(spd) }
                                                        ) {
                                                            Text(
                                                                "${spd}x",
                                                                fontSize = 11.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface,
                                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                listOf(null to "خاموش", 15 to "۱۵د", 30 to "۳۰د", 45 to "۴۵د", 60 to "۶۰د").forEach { (mins, lbl) ->
                                                    val isOffSelected = mins == null && state.sleepSecondsLeft == null && !state.sleepAtEndOfTrack
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = if (isOffSelected) palette.purpleSoftBg else palette.inputBg,
                                                        modifier = Modifier.clickable {
                                                            onSetSleepTimer(mins)
                                                            showUtilityPanel = false
                                                        }
                                                    ) {
                                                        Text(
                                                            lbl,
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (isOffSelected) palette.purpleText else MaterialTheme.colorScheme.onSurface,
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            if (!isLive && !isAd) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (state.sleepAtEndOfTrack) palette.purpleSoftBg else palette.inputBg,
                                                    border = androidx.compose.foundation.BorderStroke(
                                                        1.dp,
                                                        if (state.sleepAtEndOfTrack) palette.purpleText.copy(alpha = 0.45f) else palette.cardBorder
                                                    ),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable {
                                                            onSetSleepAtEndOfTrack(!state.sleepAtEndOfTrack)
                                                            showUtilityPanel = false
                                                        }
                                                ) {
                                                    Box(
                                                        modifier = Modifier.padding(vertical = 8.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            "توقف پس از پایان این قطعه",
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (state.sleepAtEndOfTrack) palette.purpleText else MaterialTheme.colorScheme.onSurface
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Synced 3-line lyrics preview card directly on player screen
                            if (!isLive && (state.lyricsLoading || lyricsLines.isNotEmpty())) {
                                RsCard(
                                    shape = RoundedCornerShape(18.dp),
                                    onClick = { activeTab = 1 },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                                Icon(Icons.Rounded.Mic, null, tint = palette.mintText, modifier = Modifier.size(14.dp))
                                                Text(
                                                    text = if (state.lyricsLoading) "در حال بررسی متن هماهنگ..." else if (isTimed) "متن هماهنگ با موزیک" else "متن آهنگ",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.mintText
                                                )
                                            }
                                            Text("نمای کامل", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        if (state.lyricsLoading) {
                                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = RadiosaliColors.MintPrimary)
                                        } else {
                                            val focus = activeLyricIdx.coerceAtLeast(0)
                                            val start = (focus - 1).coerceAtLeast(0)
                                            val end = (start + 3).coerceAtMost(lyricsLines.size)
                                            lyricsLines.subList(start, end).forEachIndexed { offset, line ->
                                                val isCur = start + offset == focus
                                                Text(
                                                    text = line.text,
                                                    fontSize = if (isCur) 13.sp else 11.sp,
                                                    fontWeight = if (isCur) FontWeight.ExtraBold else FontWeight.Medium,
                                                    color = if (isCur) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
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

                    1 -> {
                        if (state.lyricsLoading) {
                            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = RadiosaliColors.MintPrimary)
                            }
                        } else if (lyricsLines.isEmpty()) {
                            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                                Text("متن شعر برای این قطعه ثبت نشده است.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else {
                            LazyColumn(
                                state = lyricsListState,
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
                                modifier = Modifier.fillMaxWidth().weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                itemsIndexed(lyricsLines) { idx, line ->
                                    val active = idx == activeLyricIdx
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(if (active) palette.mintSoftBg else Color.Transparent)
                                            .clickable { if (line.timeSeconds >= 0.0) onSeek(line.timeSeconds) }
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = line.text,
                                            fontSize = if (active) 19.sp else 15.sp,
                                            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                                            color = if (active) palette.mintText else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (line.timeSeconds >= 0.0) {
                                            Text(
                                                text = LyricsParser.formatDuration(line.timeSeconds.toInt()),
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(start = 8.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        RsCard(
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(16.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "صف پخش (${LyricsParser.formatPersianCount(state.queue.size)})",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (state.queue.size > 1) {
                                        TextButton(
                                            onClick = onClearQueue,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                "پاک‌سازی صف",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                LazyColumn(
                                    contentPadding = PaddingValues(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    itemsIndexed(state.queue) { idx, qItem ->
                                        val current = idx == state.currentIndex
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (current) palette.mintSoftBg else Color.Transparent)
                                                .clickable { onPlayQueueItem(qItem) }
                                                .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            ArtworkImage(qItem.coverUrl, qItem.title, Modifier.size(44.dp), RoundedCornerShape(10.dp))
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    qItem.title,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    color = if (current) palette.mintText else MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    qItem.artist,
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                if (idx > 0) {
                                                    IconButton(
                                                        onClick = { onMoveQueueItem(idx, idx - 1) },
                                                        modifier = Modifier.size(30.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Rounded.KeyboardArrowUp,
                                                            contentDescription = "انتقال به بالا",
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                                if (idx < state.queue.lastIndex) {
                                                    IconButton(
                                                        onClick = { onMoveQueueItem(idx, idx + 1) },
                                                        modifier = Modifier.size(30.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Rounded.KeyboardArrowDown,
                                                            contentDescription = "انتقال به پایین",
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                                if (!current) {
                                                    IconButton(
                                                        onClick = { onRemoveQueueItem(idx) },
                                                        modifier = Modifier.size(30.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Rounded.DeleteOutline,
                                                            contentDescription = "حذف از صف",
                                                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
