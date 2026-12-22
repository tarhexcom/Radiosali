package com.radiosali.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.radiosali.app.domain.model.AppTab
import com.radiosali.app.domain.model.PlayableKind
import com.radiosali.app.playback.PlayerUiState
import com.radiosali.app.ui.theme.RadiosaliColors
import com.radiosali.app.ui.theme.radiosali

@Composable
fun PersistentMiniPlayer(
    state: PlayerUiState,
    isLiked: Boolean = false,
    onOpenSheet: () -> Unit,
    onTogglePlay: () -> Unit,
    onToggleLike: () -> Unit = {},
    onNext: () -> Unit,
    onArtistClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val item = state.currentItem ?: return
    val isLive = item.kind == PlayableKind.LIVE
    val isAd = item.kind == PlayableKind.AD
    val progress = if (state.durationSeconds > 0.0) {
        (state.currentTimeSeconds / state.durationSeconds).toFloat().coerceIn(0f, 1f)
    } else 0f

    val palette = MaterialTheme.radiosali

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .shadow(
                elevation = if (palette.isDark) 14.dp else 10.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = palette.cardShadow,
                spotColor = palette.cardShadow
            )
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, palette.cardBorder, RoundedCornerShape(16.dp))
            .clickable { onOpenSheet() },
        color = palette.miniPlayerBg.copy(alpha = 0.97f),
        shadowElevation = 0.dp
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column {
                // Top progress hairline (strictly LTR, matching PlayerBar.tsx mobile mini player)
                if (!isLive) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp),
                        color = if (state.isAdLocked || isAd) RadiosaliColors.PurpleAccent else RadiosaliColors.MintPrimary,
                        trackColor = MaterialTheme.colorScheme.outlineVariant
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ArtworkImage(item.coverUrl, item.title, Modifier.size(40.dp), RoundedCornerShape(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (isLive && state.isPlaying) {
                                LiveEqualizerBars(color = RadiosaliColors.MintPrimary, barHeight = 12.dp)
                            }
                            Text(
                                text = item.title,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = if (isAd) palette.purpleText else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = when {
                                isAd -> if (item.adKind == "voleh") "وله معرفی رادیو سالی" else "پیام بازرگانی"
                                isLive -> "پخش زنده · ${item.channelName ?: item.artist}"
                                else -> item.artist
                            },
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = if (item.kind == PlayableKind.TRACK) Modifier.clickable { onArtistClick() } else Modifier
                        )
                    }

                    if (!isAd) {
                        IconButton(onClick = onToggleLike, modifier = Modifier.size(36.dp)) {
                            Icon(
                                imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "علاقه‌مندی",
                                tint = if (isLiked) RadiosaliColors.MintPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onTogglePlay,
                        modifier = Modifier
                            .size(40.dp)
                            .shadow(4.dp, CircleShape, ambientColor = RadiosaliColors.MintPrimary.copy(0.35f))
                            .clip(CircleShape)
                            .background(RadiosaliColors.MintPrimary)
                    ) {
                        if (state.isBuffering) {
                            CircularProgressIndicator(modifier = Modifier.size(17.dp), strokeWidth = 2.dp, color = Color.White)
                        } else {
                            Icon(
                                imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = "پخش / توقف",
                                tint = Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }

                    if (!isLive && !state.isAdLocked && !isAd) {
                        IconButton(onClick = onNext, modifier = Modifier.size(34.dp)) {
                            Icon(
                                Icons.Rounded.SkipNext,
                                contentDescription = "قطعه بعدی",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class NavTabItem(
    val tab: AppTab,
    val label: String,
    val icon: ImageVector
)

private val NAV_ITEMS = listOf(
    NavTabItem(AppTab.HOME, "خانه", Icons.Rounded.Home),
    NavTabItem(AppTab.EXPLORE, "کشف", Icons.Rounded.Explore),
    NavTabItem(AppTab.LIVE, "رادیو", Icons.Rounded.Radio),
    NavTabItem(AppTab.LIBRARY, "کتابخانه", Icons.Rounded.LibraryMusic),
    NavTabItem(AppTab.PROFILE, "پروفایل", Icons.Rounded.Person)
)

@Composable
fun FloatingBottomNav(
    activeTab: AppTab,
    onSelect: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = MaterialTheme.radiosali

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .shadow(
                elevation = if (palette.isDark) 14.dp else 10.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = palette.cardShadow,
                spotColor = palette.cardShadow
            )
            .border(1.dp, palette.cardBorder, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        color = palette.navBarBg.copy(alpha = 0.97f),
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NAV_ITEMS.forEach { entry ->
                val active = activeTab == entry.tab
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(vertical = 4.dp, horizontal = 2.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) palette.mintSoftBg else Color.Transparent)
                        .clickable { onSelect(entry.tab) }
                ) {
                    Icon(
                        imageVector = entry.icon,
                        contentDescription = entry.label,
                        tint = if (active) RadiosaliColors.MintPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = entry.label,
                        fontSize = 10.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) palette.mintText else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
