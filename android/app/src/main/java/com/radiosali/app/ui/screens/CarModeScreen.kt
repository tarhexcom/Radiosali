package com.radiosali.app.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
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
import com.radiosali.app.domain.model.RadioChannel
import com.radiosali.app.domain.util.LyricsParser
import com.radiosali.app.playback.PlayerUiState
import com.radiosali.app.ui.components.ArtworkImage
import com.radiosali.app.ui.components.LiveEqualizerBars
import com.radiosali.app.ui.theme.RadiosaliColors

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Full-screen high-contrast in-app Driving / Car Mode («حالت خودرو»).
 * Works on any mounted phone (portrait or landscape) even without Android Auto:
 * - Keeps the screen awake while open
 * - Large glare-free touch targets for safe driving control
 * - One-tap quick switch across live radio channels and recent stations
 * - Built-in help dialog explaining Android Auto setup for sideloaded APKs
 */
@Composable
fun CarModeScreen(
    state: PlayerUiState,
    liveChannels: List<RadioChannel>,
    likedItems: List<PlayableItem>,
    recentItems: List<PlayableItem>,
    likedIds: Set<String>,
    onDismiss: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSkipBy: (Double) -> Unit,
    onToggleLike: (PlayableItem) -> Unit,
    onPlayLive: (RadioChannel) -> Unit,
    onPlayItem: (PlayableItem, List<PlayableItem>?) -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    var showAutoHelp by remember { mutableStateOf(false) }

    val carBg = Color(0xFF090C12)
    val carCard = Color(0xFF141923)
    val carBorder = Color(0xFF263042)
    val carTextPrimary = Color(0xFFF8FAFC)
    val carTextSecondary = Color(0xFF94A3B8)

    BackHandler(enabled = true) { onDismiss() }

    // Keep phone screen awake while driving mode is open
    DisposableEffect(context) {
        val window = context.findActivity()?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val currentItem = state.currentItem
    val isLive = currentItem?.kind == PlayableKind.LIVE
    val isAd = currentItem?.kind == PlayableKind.AD
    val isSpoken = currentItem?.kind == PlayableKind.PODCAST || currentItem?.kind == PlayableKind.AUDIOBOOK
    val isLiked = currentItem != null && currentItem.uid in likedIds
    val quickItems = remember(recentItems, likedItems) {
        (recentItems + likedItems).distinctBy { it.uid }.take(10)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0E1622),
                        carBg,
                        Color(0xFF070A0F)
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Bar: Mode Title + Android Auto Help + Exit
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(RadiosaliColors.MintPrimary.copy(alpha = 0.18f))
                            .border(1.dp, RadiosaliColors.MintPrimary.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DirectionsCar,
                            contentDescription = null,
                            tint = RadiosaliColors.MintPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "حالت خودرو",
                            color = carTextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "کنترل آسان و ایمن در مسیر",
                            color = carTextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = carCard,
                        border = BorderStroke(1.dp, carBorder),
                        modifier = Modifier
                            .height(44.dp)
                            .clickable { showAutoHelp = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.HelpOutline,
                                contentDescription = "راهنمای Android Auto",
                                tint = RadiosaliColors.MintPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Android Auto",
                                color = carTextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(carCard)
                            .border(1.dp, carBorder, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "خروج از حالت خودرو",
                            tint = carTextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Center Playback Section (Responsive Portrait & Landscape)
            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CarArtworkBlock(
                        currentItem = currentItem,
                        isPlaying = state.isPlaying,
                        isLive = isLive,
                        carCard = carCard,
                        carBorder = carBorder,
                        modifier = Modifier.size(168.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        CarTrackInfo(
                            currentItem = currentItem,
                            isLive = isLive,
                            isPlaying = state.isPlaying,
                            textPrimary = carTextPrimary,
                            textSecondary = carTextSecondary
                        )
                        CarTransportControls(
                            state = state,
                            currentItem = currentItem,
                            isLive = isLive,
                            isSpoken = isSpoken,
                            isAd = isAd,
                            isLiked = isLiked,
                            carCard = carCard,
                            carBorder = carBorder,
                            textPrimary = carTextPrimary,
                            onTogglePlay = onTogglePlay,
                            onPrev = onPrev,
                            onNext = onNext,
                            onSkipBy = onSkipBy,
                            onToggleLike = onToggleLike
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    CarArtworkBlock(
                        currentItem = currentItem,
                        isPlaying = state.isPlaying,
                        isLive = isLive,
                        carCard = carCard,
                        carBorder = carBorder,
                        modifier = Modifier.size(204.dp)
                    )

                    CarTrackInfo(
                        currentItem = currentItem,
                        isLive = isLive,
                        isPlaying = state.isPlaying,
                        textPrimary = carTextPrimary,
                        textSecondary = carTextSecondary
                    )

                    if (!isLive && currentItem != null && state.durationSeconds > 0.0) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val pct = (state.currentTimeSeconds / state.durationSeconds)
                                    .toFloat()
                                    .coerceIn(0f, 1f)
                                LinearProgressIndicator(
                                    progress = { pct },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape),
                                    color = RadiosaliColors.MintPrimary,
                                    trackColor = carBorder
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = LyricsParser.formatDuration(state.currentTimeSeconds.toInt()),
                                        color = carTextSecondary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = LyricsParser.formatDuration(state.durationSeconds.toInt()),
                                        color = carTextSecondary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    CarTransportControls(
                        state = state,
                        currentItem = currentItem,
                        isLive = isLive,
                        isSpoken = isSpoken,
                        isAd = isAd,
                        isLiked = isLiked,
                        carCard = carCard,
                        carBorder = carBorder,
                        textPrimary = carTextPrimary,
                        onTogglePlay = onTogglePlay,
                        onPrev = onPrev,
                        onNext = onNext,
                        onSkipBy = onSkipBy,
                        onToggleLike = onToggleLike
                    )
                }
            }

            // Bottom Quick-Switch Rail (Live Radio Channels or Recent/Favorites)
            if (liveChannels.isNotEmpty() || quickItems.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (liveChannels.isNotEmpty()) "تعویض سریع کانال زنده" else "پخش سریع اخیر و علاقه‌مندی",
                        color = carTextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 4.dp)
                    ) {
                        if (liveChannels.isNotEmpty()) {
                            items(liveChannels, key = { it.slug }) { ch ->
                                val active = currentItem?.channelSlug == ch.slug && isLive
                                Row(
                                    modifier = Modifier
                                        .widthIn(min = 164.dp, max = 220.dp)
                                        .height(68.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(
                                            if (active) RadiosaliColors.MintPrimary.copy(alpha = 0.22f) else carCard
                                        )
                                        .border(
                                            width = if (active) 2.dp else 1.dp,
                                            color = if (active) RadiosaliColors.MintPrimary else carBorder,
                                            shape = RoundedCornerShape(18.dp)
                                        )
                                        .clickable { onPlayLive(ch) }
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ArtworkImage(
                                        url = ch.bannerUrl,
                                        contentDescription = ch.name,
                                        modifier = Modifier.size(46.dp),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = ch.name.ifBlank { ch.slug },
                                            color = carTextPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (active && state.isPlaying) "در حال پخش" else (ch.style ?: "پخش زنده"),
                                            color = if (active) RadiosaliColors.MintPrimary else carTextSecondary,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        } else {
                            items(quickItems, key = { it.uid }) { item ->
                                val active = currentItem?.uid == item.uid
                                Row(
                                    modifier = Modifier
                                        .widthIn(min = 176.dp, max = 240.dp)
                                        .height(68.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(
                                            if (active) RadiosaliColors.MintPrimary.copy(alpha = 0.22f) else carCard
                                        )
                                        .border(
                                            width = if (active) 2.dp else 1.dp,
                                            color = if (active) RadiosaliColors.MintPrimary else carBorder,
                                            shape = RoundedCornerShape(18.dp)
                                        )
                                        .clickable { onPlayItem(item, quickItems) }
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ArtworkImage(
                                        url = item.coverUrl,
                                        contentDescription = item.title,
                                        modifier = Modifier.size(46.dp),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            color = carTextPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = item.artist,
                                            color = if (active) RadiosaliColors.MintPrimary else carTextSecondary,
                                            fontSize = 11.sp,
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
    }

    if (showAutoHelp) {
        AlertDialog(
            onDismissRequest = { showAutoHelp = false },
            containerColor = carCard,
            titleContentColor = carTextPrimary,
            textContentColor = carTextSecondary,
            title = {
                Text(
                    text = "اتصال به Android Auto",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "اگر اپلیکیشن را به‌صورت فایل APK (خارج از گوگل‌پلی) نصب کرده‌اید، اندروید اتو به صورت پیش‌فرض آیکون آن را مخفی می‌کند.",
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                        color = carTextPrimary
                    )
                    Text(
                        text = "۱. وارد تنظیمات Android Auto روی گوشی شوید.\n۲. به بخش Version بروید و ۱۰ بار پشت سر هم لمس کنید تا Developer Mode فعال شود.\n۳. از منوی سه‌نقطه بالا Developer settings را باز کنید.\n۴. گزینه Unknown sources (منابع ناشناس) را فعال کنید و گوشی را دوباره به خودرو وصل کنید.",
                        fontSize = 13.sp,
                        lineHeight = 21.sp,
                        color = carTextSecondary
                    )
                    Text(
                        text = "همچنین در این صفحه «حالت خودرو» می‌توانید بدون نیاز به Android Auto با دکمه‌های بزرگ و صفحه روشن از برنامه استفاده کنید.",
                        fontSize = 12.sp,
                        lineHeight = 19.sp,
                        color = RadiosaliColors.MintPrimary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showAutoHelp = false },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = RadiosaliColors.MintPrimary)
                ) {
                    Text("متوجه شدم", fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        )
    }
}

@Composable
private fun CarArtworkBlock(
    currentItem: PlayableItem?,
    isPlaying: Boolean,
    isLive: Boolean,
    carCard: Color,
    carBorder: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .shadow(22.dp, RoundedCornerShape(30.dp), ambientColor = RadiosaliColors.MintPrimary.copy(alpha = 0.28f))
            .clip(RoundedCornerShape(30.dp))
            .background(carCard)
            .border(1.5.dp, carBorder, RoundedCornerShape(30.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (currentItem != null) {
            ArtworkImage(
                url = currentItem.coverUrl,
                contentDescription = currentItem.title,
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(30.dp)
            )
            if (isLive && isPlaying) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(12.dp)
                        .clip(CircleShape)
                        .background(Color(0xD9090C12))
                        .border(1.dp, RadiosaliColors.MintPrimary.copy(alpha = 0.5f), CircleShape)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LiveEqualizerBars(color = RadiosaliColors.MintPrimary, barHeight = 14.dp)
                        Text(
                            text = "پخش زنده",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        } else {
            Icon(
                imageVector = Icons.Rounded.Radio,
                contentDescription = null,
                tint = RadiosaliColors.MintPrimary.copy(alpha = 0.7f),
                modifier = Modifier.size(64.dp)
            )
        }
    }
}

@Composable
private fun CarTrackInfo(
    currentItem: PlayableItem?,
    isLive: Boolean,
    isPlaying: Boolean,
    textPrimary: Color,
    textSecondary: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = currentItem?.title ?: "یک کانال یا آهنگ انتخاب کنید",
            color = textPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = when {
                currentItem == null -> "از لیست زیر می‌توانید با یک لمس پخش را شروع کنید"
                isLive -> "${currentItem.channelName ?: currentItem.artist} · ${if (isPlaying) "در حال پخش زنده" else "متوقف شده"}"
                else -> currentItem.artist
            },
            color = textSecondary,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CarTransportControls(
    state: PlayerUiState,
    currentItem: PlayableItem?,
    isLive: Boolean,
    isSpoken: Boolean,
    isAd: Boolean,
    isLiked: Boolean,
    carCard: Color,
    carBorder: Color,
    textPrimary: Color,
    onTogglePlay: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSkipBy: (Double) -> Unit,
    onToggleLike: (PlayableItem) -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Prev or -15s
            IconButton(
                onClick = { if (isSpoken) onSkipBy(-15.0) else onPrev() },
                enabled = currentItem != null && !state.isAdLocked,
                modifier = Modifier
                    .size(66.dp)
                    .clip(CircleShape)
                    .background(carCard)
                    .border(1.5.dp, carBorder, CircleShape)
            ) {
                Icon(
                    imageVector = if (isSpoken) Icons.Rounded.FastRewind else Icons.Rounded.SkipPrevious,
                    contentDescription = if (isSpoken) "۱۵ ثانیه عقب" else "قبلی",
                    tint = if (currentItem != null && !state.isAdLocked) textPrimary else textPrimary.copy(alpha = 0.35f),
                    modifier = Modifier.size(34.dp)
                )
            }

            // Huge Primary Play / Pause button
            IconButton(
                onClick = onTogglePlay,
                enabled = currentItem != null,
                modifier = Modifier
                    .size(88.dp)
                    .shadow(16.dp, CircleShape, ambientColor = RadiosaliColors.MintPrimary.copy(alpha = 0.55f))
                    .clip(CircleShape)
                    .background(if (currentItem != null) RadiosaliColors.MintPrimary else carBorder)
            ) {
                if (state.isBuffering && currentItem != null) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 3.5.dp,
                        modifier = Modifier.size(36.dp)
                    )
                } else {
                    Icon(
                        imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "پخش یا توقف",
                        tint = Color.White,
                        modifier = Modifier.size(48.dp)
                    )
                }
            }

            // Next or +15s
            IconButton(
                onClick = { if (isSpoken) onSkipBy(15.0) else onNext() },
                enabled = currentItem != null && !state.isAdLocked,
                modifier = Modifier
                    .size(66.dp)
                    .clip(CircleShape)
                    .background(carCard)
                    .border(1.5.dp, carBorder, CircleShape)
            ) {
                Icon(
                    imageVector = if (isSpoken) Icons.Rounded.FastForward else Icons.Rounded.SkipNext,
                    contentDescription = if (isSpoken) "۱۵ ثانیه جلو" else "بعدی",
                    tint = if (currentItem != null && !state.isAdLocked) textPrimary else textPrimary.copy(alpha = 0.35f),
                    modifier = Modifier.size(34.dp)
                )
            }

            // Large Like button
            if (currentItem != null && !isAd) {
                IconButton(
                    onClick = { onToggleLike(currentItem) },
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(if (isLiked) RadiosaliColors.PurpleAccent.copy(alpha = 0.22f) else carCard)
                        .border(
                            width = 1.5.dp,
                            color = if (isLiked) RadiosaliColors.PurpleAccent else carBorder,
                            shape = CircleShape
                        )
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "علاقه‌مندی",
                        tint = if (isLiked) RadiosaliColors.PurpleAccent else textPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}
