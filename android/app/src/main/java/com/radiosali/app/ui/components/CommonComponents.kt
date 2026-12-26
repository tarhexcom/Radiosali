package com.radiosali.app.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import com.radiosali.app.R
import com.radiosali.app.auth.UserAccountInfo
import com.radiosali.app.data.remote.toPlayable
import com.radiosali.app.domain.model.*
import com.radiosali.app.domain.util.LyricsParser
import com.radiosali.app.ui.theme.RadiosaliColors
import com.radiosali.app.ui.theme.radiosali
import kotlin.math.abs

/**
 * Single unified sizing & spacing rules for all cards across radiosali (Android Native):
 * - Playlist/Channel banner cards: 16:10 header + fixed 42dp footer, 12dp grid/rail gap
 * - Square media cards (Albums, Recently Played, Podcasts, Audiobooks): 12dp padding, 1:1 art, fixed 42dp two-line footer
 * - Track/Music rows: fixed 68dp height
 */
object CardMetrics {
    val GridGap = 12.dp
    val PlaylistRailWidth = 248.dp
    val MediaRailWidth = 148.dp
    val CardRadius = 18.dp
    val ArtRadius = 12.dp
    val CardPadding = 12.dp
    val CompactFooterHeight = 42.dp
    val MediaFooterHeight = 42.dp
    val SpotlightHeight = 176.dp
    val WideHeight = 160.dp
    val TrackRowHeight = 68.dp
}

/**
 * Unified square media card used for Albums, Recently Played, Podcasts, and Audiobooks everywhere.
 */
@Composable
fun MediaSquareCard(
    imageUrl: String?,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    isPlaying: Boolean = false,
    showPlayButton: Boolean = false,
    subtitleColor: Color? = null
) {
    val palette = MaterialTheme.radiosali
    RsCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CardMetrics.CardRadius),
        borderColor = if (isActive) RadiosaliColors.MintPrimary else palette.cardBorder,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CardMetrics.CardPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
            ) {
                ArtworkImage(
                    url = imageUrl,
                    contentDescription = title,
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(CardMetrics.ArtRadius)
                )
                if (showPlayButton) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                            .size(30.dp)
                            .shadow(4.dp, CircleShape)
                            .clip(CircleShape)
                            .background(RadiosaliColors.MintPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isActive && isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(CardMetrics.MediaFooterHeight),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = subtitleColor ?: MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (subtitleColor != null) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Matches `.rs-card` from the web app: floating white/dark surface, crisp 1dp border, soft shadow.
 */
@Composable
fun RsCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    borderColor: Color = MaterialTheme.radiosali.cardBorder,
    elevation: Dp = 4.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = MaterialTheme.radiosali
    val effectiveElevation = if (palette.isDark) elevation.coerceAtLeast(6.dp) else elevation
    val baseMod = modifier
        .shadow(
            elevation = effectiveElevation,
            shape = shape,
            ambientColor = palette.cardShadow,
            spotColor = palette.cardShadow
        )
        .clip(shape)
        .background(palette.cardBg)
        .border(1.dp, borderColor, shape)
        .let { if (onClick != null) it.clickable { onClick() } else it }

    Column(modifier = baseMod, content = content)
}

@Composable
fun LiveEqualizerBars(
    color: Color = RadiosaliColors.MintPrimary,
    barHeight: Dp = 14.dp,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "eq")
    val h1 by transition.animateFloat(
        initialValue = 0.35f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(450, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b1"
    )
    val h2 by transition.animateFloat(
        initialValue = 0.9f, targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(520, delayMillis = 120, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b2"
    )
    val h3 by transition.animateFloat(
        initialValue = 0.45f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(480, delayMillis = 240, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b3"
    )
    Row(
        modifier = modifier.height(barHeight),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Box(Modifier.width(2.5.dp).fillMaxHeight(h1).clip(CircleShape).background(color))
        Box(Modifier.width(2.5.dp).fillMaxHeight(h2).clip(CircleShape).background(color))
        Box(Modifier.width(2.5.dp).fillMaxHeight(h3).clip(CircleShape).background(color))
    }
}

@Composable
fun ArtworkImage(
    url: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp)
) {
    val palette = MaterialTheme.radiosali
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(palette.artworkStart, palette.artworkEnd)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = palette.mintText.copy(alpha = if (palette.isDark) 0.45f else 0.38f),
            modifier = Modifier.size(28.dp)
        )
        if (!url.isNullOrBlank()) {
            val context = LocalContext.current
            AsyncImage(
                model = remember(url) {
                    ImageRequest.Builder(context)
                        .data(url)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .precision(Precision.INEXACT)
                        .crossfade(true)
                        .build()
                },
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun TopSearchHeader(
    query: String,
    loading: Boolean,
    results: SearchResults?,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    onLogoClick: () -> Unit,
    onProfileClick: () -> Unit,
    onThemeToggle: () -> Unit,
    isDark: Boolean,
    onArtistClick: (RadioArtist) -> Unit,
    onTrackPlay: (PlayableItem, List<PlayableItem>) -> Unit,
    onPodcastClick: (RadioPodcast) -> Unit,
    onAudiobookClick: (RadioAudiobook) -> Unit,
    onSubmitFullSearch: (String) -> Unit,
    authUser: UserAccountInfo? = null,
    onCarModeClick: (() -> Unit)? = null
) {
    var dropdownOpen by remember { mutableStateOf(false) }
    var avatarFailed by remember(authUser?.photoUrl) { mutableStateOf(false) }
    val palette = MaterialTheme.radiosali

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.headerBg.copy(alpha = 0.96f))
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Row 1: Brand Logo + Theme Toggle + User Profile Icon (matches TopHeader.tsx mobile row)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.clickable { onLogoClick() }
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.radiosali_logo),
                        contentDescription = "radiosali",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Text(
                        text = "radiosali",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (onCarModeClick != null) {
                        IconButton(
                            onClick = onCarModeClick,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DirectionsCar,
                                contentDescription = "حالت خودرو",
                                tint = palette.mintText,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onThemeToggle,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Icon(
                            imageVector = if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = "تغییر تم",
                            tint = if (isDark) RadiosaliColors.MintPrimary else RadiosaliColors.PurpleAccent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onProfileClick,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(palette.mintSoftBg)
                            .border(1.dp, RadiosaliColors.MintPrimary.copy(alpha = 0.30f), CircleShape)
                    ) {
                        val photo = authUser?.photoUrl.orEmpty()
                        if (authUser != null && photo.isNotEmpty() && !avatarFailed) {
                            AsyncImage(
                                model = photo,
                                contentDescription = authUser.displayName,
                                contentScale = ContentScale.Crop,
                                onError = { avatarFailed = true },
                                modifier = Modifier.fillMaxSize().clip(CircleShape)
                            )
                        } else if (authUser != null) {
                            Text(
                                text = authUser.displayName.firstOrNull()?.uppercase() ?: "U",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                color = palette.mintText
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = "پروفایل کاربری",
                                tint = palette.mintText,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            // Row 2: Live AJAX Search Field (No examples in placeholder)
            OutlinedTextField(
                value = query,
                onValueChange = {
                    onQueryChange(it)
                    dropdownOpen = it.isNotBlank()
                },
                placeholder = {
                    Text(
                        text = "جستجوی خواننده، پادکست یا کتاب صوتی",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                },
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(17.dp),
                                strokeWidth = 2.dp,
                                color = RadiosaliColors.MintPrimary
                            )
                        }
                        if (query.isNotEmpty()) {
                            IconButton(onClick = {
                                onClear()
                                dropdownOpen = false
                            }) {
                                Icon(Icons.Rounded.Close, contentDescription = "پاک کردن", modifier = Modifier.size(18.dp))
                            }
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
                    cursorColor = RadiosaliColors.MintPrimary,
                    focusedTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unfocusedTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // Live AJAX Dropdown — Artists FIRST -> Tracks -> Podcasts & Audiobooks
            if (dropdownOpen && query.isNotBlank() && results != null) {
                val artists = results.artists
                val tracks = results.tracks
                val trackPlayables = tracks.map { it.toPlayable() }
                val podcasts = results.podcasts
                val audiobooks = results.audiobooks

                RsCard(
                    shape = RoundedCornerShape(18.dp),
                    elevation = 12.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (artists.isNotEmpty()) {
                            Text(
                                text = "خوانندگان مرتبط",
                                color = palette.mintText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            artists.take(5).forEach { artist ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            dropdownOpen = false
                                            onArtistClick(artist)
                                        }
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ArtworkImage(artist.imageUrl, artist.name, Modifier.size(40.dp), CircleShape)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(artist.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        artist.tracksCount?.let {
                                            Text("${LyricsParser.formatPersianCount(it)} اثر", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = "خواننده",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (tracks.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text(
                                text = "موزیک‌های مرتبط",
                                color = palette.purpleText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            tracks.take(5).forEachIndexed { i, _ ->
                                val playable = trackPlayables[i]
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            dropdownOpen = false
                                            onTrackPlay(playable, trackPlayables)
                                        }
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ArtworkImage(playable.coverUrl, playable.title, Modifier.size(38.dp), RoundedCornerShape(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(playable.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(playable.artist, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(RadiosaliColors.MintPrimary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = "پخش", tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }

                        if (podcasts.isNotEmpty() || audiobooks.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text(
                                text = "پادکست‌ها و کتاب‌های صوتی",
                                color = palette.mintText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            podcasts.take(2).forEach { pod ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            dropdownOpen = false
                                            onPodcastClick(pod)
                                        }
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ArtworkImage(pod.coverUrl ?: pod.image, pod.title, Modifier.size(36.dp), RoundedCornerShape(10.dp))
                                    Text(pod.title, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    Text("پادکست", fontSize = 11.sp, color = palette.purpleText, fontWeight = FontWeight.Bold)
                                }
                            }
                            audiobooks.take(2).forEach { book ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            dropdownOpen = false
                                            onAudiobookClick(book)
                                        }
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ArtworkImage(book.coverUrl ?: book.image, book.title, Modifier.size(36.dp), RoundedCornerShape(10.dp))
                                    Text(book.title, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    Text("کتاب صوتی", fontSize = 11.sp, color = RadiosaliColors.MintPrimary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    dropdownOpen = false
                                    onSubmitFullSearch(query.trim())
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Album, contentDescription = null, tint = RadiosaliColors.MintPrimary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "مشاهده تمام نتایج برای «${query.trim()}»",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
    }
}

@Composable
fun BannerSlotCard(
    slot: CentralBannerSlot?,
    onNavigateTab: (AppTab) -> Unit,
    isWide: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (slot == null || !slot.enabled) return
    val context = LocalContext.current

    val isMint = slot.variant != "purple"
    val gradient = if (!isMint) {
        Brush.linearGradient(listOf(RadiosaliColors.PurpleDark, RadiosaliColors.PurpleAccent, Color(0xFF9889E8)))
    } else {
        Brush.linearGradient(listOf(RadiosaliColors.MintDark, RadiosaliColors.MintPrimary, RadiosaliColors.TealSecondary))
    }

    val clickAction = {
        if (!slot.linkUrl.isNullOrBlank()) {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(slot.linkUrl)))
        } else {
            when (slot.targetTab?.lowercase()) {
                "live" -> onNavigateTab(AppTab.LIVE)
                "spoken" -> onNavigateTab(AppTab.SPOKEN)
                "explore" -> onNavigateTab(AppTab.EXPLORE)
                "library" -> onNavigateTab(AppTab.LIBRARY)
                else -> {}
            }
        }
    }

    if (slot.variant == "custom" && !slot.imageUrl.isNullOrBlank()) {
        AsyncImage(
            model = slot.imageUrl,
            contentDescription = slot.title,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .fillMaxWidth()
                .height(if (isWide) 136.dp else 150.dp)
                .shadow(6.dp, RoundedCornerShape(24.dp), ambientColor = Color.Black.copy(0.08f))
                .clip(RoundedCornerShape(24.dp))
                .clickable { clickAction() }
        )
        return
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = if (isWide) 124.dp else 148.dp)
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(24.dp),
                ambientColor = (if (isMint) RadiosaliColors.MintPrimary else RadiosaliColors.PurpleAccent).copy(alpha = 0.25f),
                spotColor = (if (isMint) RadiosaliColors.MintPrimary else RadiosaliColors.PurpleAccent).copy(alpha = 0.25f)
            )
            .clip(RoundedCornerShape(24.dp))
            .background(gradient)
            .clickable { clickAction() }
            .padding(20.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!slot.label.isNullOrBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(13.dp))
                        Text(
                            text = slot.label,
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text(
                    text = slot.title,
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2
                )
                if (!slot.subtitle.isNullOrBlank()) {
                    Text(
                        text = slot.subtitle,
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 12.sp,
                        maxLines = 2
                    )
                }
                if (!slot.ctaText.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Surface(shape = CircleShape, color = Color.White) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = slot.ctaText,
                                color = RadiosaliColors.LightPrimaryText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            if (!slot.linkUrl.isNullOrBlank()) {
                                Icon(Icons.Rounded.OpenInNew, null, tint = RadiosaliColors.LightPrimaryText, modifier = Modifier.size(13.dp))
                            }
                        }
                    }
                }
            }

            if (!slot.imageUrl.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.16f))
                        .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                ) {
                    ArtworkImage(slot.imageUrl, slot.title, Modifier.fillMaxSize(), RoundedCornerShape(16.dp))
                }
            }
        }
    }
}

private data class ChannelPalette(val c1: Color, val c2: Color, val c3: Color, val accent: Color, val tagline: String)

private val CHANNEL_PALETTES = mapOf(
    "pop" to ChannelPalette(Color(0xFF3A1629), Color(0xFF1C1427), Color(0xFF0B0D11), Color(0xFFFCD34D), "کانال رنگارنگ · پاپ ایرانی و قطعات پرشنونده"),
    "avang" to ChannelPalette(Color(0xFF112A2E), Color(0xFF121C24), Color(0xFF0B0D11), Color(0xFF5EEAD4), "کانال آونگ · تلفیقی، آلترناتیو و صداهای مدرن"),
    "classic" to ChannelPalette(Color(0xFF2A2118), Color(0xFF18161A), Color(0xFF0B0D11), Color(0xFFFDE047), "کانال هارمونی · آثار ماندگار و موسیقی کلاسیک"),
    "aramesh" to ChannelPalette(Color(0xFF122238), Color(0xFF101827), Color(0xFF0B0D11), Color(0xFF7DD3FC), "کانال آرامش · ملودی‌های بی‌کلام و لحظه‌های آرام"),
    "owj" to ChannelPalette(Color(0xFF3E1A11), Color(0xFF1F1314), Color(0xFF0B0D11), Color(0xFFFDBA74), "کانال اوج · ریتم‌های پرانرژی و ضرباهنگ بالا"),
    "sarkhoshane-mast" to ChannelPalette(Color(0xFF2B152B), Color(0xFF191221), Color(0xFF0B0D11), Color(0xFFFCD34D), "کانال سرخوشان مست · نغمه‌های اصیل و سنتی ایرانی"),
    "sarzamin" to ChannelPalette(Color(0xFF122B22), Color(0xFF121C1B), Color(0xFF0B0D11), Color(0xFF6EE7B7), "کانال سرزمین · موسیقی نواحی و اقوام ایران‌زمین"),
    "kdymy" to ChannelPalette(Color(0xFF342416), Color(0xFF1C1713), Color(0xFF0B0D11), Color(0xFFFCD34D), "خاطره‌انگیزهای دهه‌های طلایی موسیقی"),
    "foreign" to ChannelPalette(Color(0xFF161F3B), Color(0xFF121625), Color(0xFF0B0D11), Color(0xFF93C5FD), "گلچین آثار بین‌المللی و ژانرهای جهانی"),
    "rak" to ChannelPalette(Color(0xFF3A1216), Color(0xFF1D1115), Color(0xFF0B0D11), Color(0xFFFCA5A5), "انرژی گیتار الکتریک و راک ماندگار"),
    "aramsh" to ChannelPalette(Color(0xFF112735), Color(0xFF101822), Color(0xFF0B0D11), Color(0xFF7DD3FC), "فضاسازی صوتی برای آرامش و استراحت ذهن"),
    "tmrkz" to ChannelPalette(Color(0xFF13262E), Color(0xFF111920), Color(0xFF0B0D11), Color(0xFF5EEAD4), "مناسب مطالعه، کار عمیق و تمرکز روزانه"),
    "pap" to ChannelPalette(Color(0xFF33172D), Color(0xFF1A1322), Color(0xFF0B0D11), Color(0xFFF9A8D4), "پاپ فارسی، هیت‌های روز و آثار پرمخاطب"),
    "hiphop" to ChannelPalette(Color(0xFF1D1836), Color(0xFF141322), Color(0xFF0B0D11), Color(0xFFC4B5FD), "بیت، ریتم و مجموعه منتخب هیپ‌هاپ"),
    "snty-o-mhly" to ChannelPalette(Color(0xFF132C24), Color(0xFF121C1A), Color(0xFF0B0D11), Color(0xFF6EE7B7), "دستگاه‌های موسیقی اصیل و نواهای محلی")
)

private val FALLBACK_PALETTES = listOf(
    ChannelPalette(Color(0xFF2D1B2E), Color(0xFF171320), Color(0xFF0B0D11), Color(0xFFFCD34D), "پلی‌لیست اختصاصی radiosali"),
    ChannelPalette(Color(0xFF152836), Color(0xFF101822), Color(0xFF0B0D11), Color(0xFF7DD3FC), "پلی‌لیست اختصاصی radiosali"),
    ChannelPalette(Color(0xFF142B24), Color(0xFF111B19), Color(0xFF0B0D11), Color(0xFF6EE7B7), "پلی‌لیست اختصاصی radiosali"),
    ChannelPalette(Color(0xFF241B3A), Color(0xFF151322), Color(0xFF0B0D11), Color(0xFFC4B5FD), "پلی‌لیست اختصاصی radiosali"),
    ChannelPalette(Color(0xFF341620), Color(0xFF1B1217), Color(0xFF0B0D11), Color(0xFFFDA4AF), "پلی‌لیست اختصاصی radiosali")
)

private fun resolveChannelPalette(channel: RadioChannel): ChannelPalette {
    val slug = channel.slug.lowercase()
    CHANNEL_PALETTES[slug]?.let { return it }
    val hash = abs((slug + channel.name).hashCode())
    return FALLBACK_PALETTES[hash % FALLBACK_PALETTES.size]
}

@Composable
fun ChannelBannerCard(
    channel: RadioChannel,
    isLive: Boolean = false,
    isRecent: Boolean = false,
    isActive: Boolean = false,
    isPlaying: Boolean = false,
    isBuffering: Boolean = false,
    layout: String = "compact", // compact | wide | spotlight
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = remember(channel.slug, channel.name) { resolveChannelPalette(channel) }
    val bgBrush = Brush.linearGradient(listOf(palette.c1, palette.c2, palette.c3))
    val subCount = channel.childrenCount.takeIf { it > 0 } ?: (channel.children?.size ?: 0)
    val borderCol = if (isActive) RadiosaliColors.MintPrimary else MaterialTheme.radiosali.cardBorder

    if (layout == "spotlight") {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(CardMetrics.SpotlightHeight)
                .shadow(6.dp, RoundedCornerShape(24.dp), ambientColor = Color.Black.copy(0.10f))
                .clip(RoundedCornerShape(24.dp))
                .background(bgBrush)
                .border(if (isActive) 2.dp else 1.dp, if (isActive) RadiosaliColors.MintPrimary else Color.White.copy(0.10f), RoundedCornerShape(24.dp))
                .clickable { onClick() }
        ) {
            if (!channel.bannerUrl.isNullOrBlank()) {
                AsyncImage(
                    model = channel.bannerUrl,
                    contentDescription = channel.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF0B0D11).copy(0.28f), Color(0xFF0B0D11).copy(0.88f))
                            )
                        )
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomStart)
                    .padding(18.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ArtworkImage(
                    url = channel.bannerUrl,
                    contentDescription = channel.name,
                    modifier = Modifier
                        .size(78.dp)
                        .border(1.dp, Color.White.copy(0.18f), RoundedCornerShape(16.dp)),
                    shape = RoundedCornerShape(16.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (subCount > 0) "مجموعه مادر" else "پلی‌لیست ویژه",
                            color = palette.accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (subCount > 0) {
                            Text("· ${LyricsParser.formatPersianCount(subCount)} زیرمجموعه", color = Color.White.copy(0.85f), fontSize = 11.sp)
                        }
                    }
                    Text(channel.name, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(channel.description ?: palette.tagline, color = Color.White.copy(0.75f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        return
    }

    if (layout == "wide") {
        val useRetroWide = isLive || isParentPlaylist(channel)
        val retroWideSpec = if (useRetroWide) resolveRetroBannerSpec(channel, isLive = isLive) else null

        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(CardMetrics.WideHeight)
                .shadow(6.dp, RoundedCornerShape(24.dp), ambientColor = Color.Black.copy(0.10f))
                .clip(RoundedCornerShape(24.dp))
                .background(if (useRetroWide && retroWideSpec != null) retroWideSpec.paperColor else Color.Transparent)
                .then(if (useRetroWide) Modifier else Modifier.background(bgBrush))
                .border(
                    if (isActive) 2.dp else 1.dp,
                    if (isActive) RadiosaliColors.MintPrimary
                    else if (useRetroWide) Color(0xFFE0D6BF)
                    else Color.White.copy(0.10f),
                    RoundedCornerShape(24.dp)
                )
                .clickable { onClick() }
        ) {
            if (useRetroWide) {
                RetroBannerBackground(channel = channel, modifier = Modifier.matchParentSize(), isLive = isLive)
            } else if (!channel.bannerUrl.isNullOrBlank()) {
                AsyncImage(
                    model = channel.bannerUrl,
                    contentDescription = channel.name,
                    contentScale = ContentScale.Crop,
                    alpha = 0.35f,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    Modifier
                        .matchParentSize()
                        .background(Brush.horizontalGradient(listOf(Color(0xFF0B0D11).copy(0.45f), Color(0xFF0B0D11).copy(0.90f))))
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (!useRetroWide) {
                            ArtworkImage(
                                channel.bannerUrl,
                                channel.name,
                                Modifier
                                    .size(60.dp)
                                    .border(1.dp, Color.White.copy(0.15f), RoundedCornerShape(16.dp)),
                                RoundedCornerShape(16.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                if (isLive) {
                                    val liveTint = if (useRetroWide && retroWideSpec != null) retroWideSpec.accentColor else palette.accent
                                    Icon(Icons.Rounded.Radio, null, tint = liveTint, modifier = Modifier.size(14.dp))
                                    Text("پخش زنده", color = liveTint, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                }
                                channel.style?.let {
                                    Text(
                                        "· $it",
                                        color = if (useRetroWide) Color(0xFF4A3D31) else Color.White.copy(0.78f),
                                        fontSize = 11.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                            Text(
                                channel.name,
                                color = if (useRetroWide) RetroInkColor else Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(RadiosaliColors.MintPrimary)
                            .clickable { onClick() },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isBuffering) {
                            CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Icon(
                                if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = channel.name,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = if (useRetroWide) RetroInkColor.copy(0.14f) else Color.White.copy(0.12f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        if (isPlaying) LiveEqualizerBars(color = if (useRetroWide) RadiosaliColors.MintDark else RadiosaliColors.TealSecondary, barHeight = 13.dp)
                        Text(
                            text = channel.description ?: palette.tagline,
                            color = if (useRetroWide) Color(0xFF3B3027) else Color.White.copy(0.80f),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = if (isPlaying) "در حال پخش" else "شنیدن",
                        color = if (useRetroWide) RetroInkColor.copy(0.82f) else Color.White.copy(0.85f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        return
    }

    // Compact Banner Card (unified vintage retro poster for live radio channels & parent playlists)
    val useRetroPoster = isLive || isParentPlaylist(channel)
    val retroSpec = if (useRetroPoster) resolveRetroBannerSpec(channel, isLive = isLive) else null

    RsCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        borderColor = borderCol,
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.6f)
                .clipToBounds()
                .background(if (useRetroPoster && retroSpec != null) retroSpec.paperColor else Color.Transparent)
                .then(if (useRetroPoster) Modifier else Modifier.background(bgBrush))
        ) {
            if (useRetroPoster) {
                RetroBannerBackground(channel = channel, modifier = Modifier.fillMaxSize(), isLive = isLive)
            } else if (!channel.bannerUrl.isNullOrBlank()) {
                AsyncImage(
                    model = channel.bannerUrl,
                    contentDescription = channel.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(0.18f), Color.Black.copy(0.40f), Color.Black.copy(0.84f))
                            )
                        )
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.Start),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isLive) "رادیو زنده"
                        else if (subCount > 0) "${LyricsParser.formatPersianCount(subCount)} زیرمجموعه"
                        else channel.style ?: "پلی‌لیست",
                        color = if (useRetroPoster && retroSpec != null) retroSpec.accentColor else palette.accent,
                        fontSize = 10.sp,
                        fontWeight = if (useRetroPoster) FontWeight.ExtraBold else FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (isLive) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(RadiosaliColors.MintPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isBuffering) {
                                CircularProgressIndicator(Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                            } else {
                                Icon(
                                    if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    } else if (isRecent) {
                        Surface(
                            shape = CircleShape,
                            color = RadiosaliColors.MintPrimary
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Icon(Icons.Rounded.Schedule, null, tint = Color.White, modifier = Modifier.size(11.dp))
                                Text("اخیر", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else if (subCount > 0) {
                        Icon(
                            Icons.Rounded.FolderCopy,
                            null,
                            tint = if (useRetroPoster) RetroInkColor.copy(alpha = 0.6f) else Color.White.copy(0.82f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    text = channel.name,
                    color = if (useRetroPoster) RetroInkColor else Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(CardMetrics.CompactFooterHeight)
                .background(MaterialTheme.radiosali.cardBg)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (subCount > 0) "مجموعه ${LyricsParser.formatPersianCount(subCount)} پلی‌لیست"
                else channel.description ?: channel.style ?: palette.tagline,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (!isLive) {
                Icon(Icons.Rounded.ChevronLeft, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
fun TrackRow(
    item: PlayableItem,
    index: Int? = null,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isLiked: Boolean,
    isDownloaded: Boolean,
    isDownloading: Boolean,
    isLtr: Boolean = remember(item.title, item.artist) { LyricsParser.isLtrText("${item.title} ${item.artist}") },
    onPlayClick: () -> Unit,
    onArtistClick: () -> Unit,
    onLikeClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onAddPlaylistClick: () -> Unit
) {
    val uiPalette = MaterialTheme.radiosali
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val showIndex = index != null && screenWidthDp >= 520
    val showDuration = item.durationSeconds != null && item.durationSeconds > 0 && screenWidthDp >= 440
    var menuExpanded by remember { mutableStateOf(false) }

    CompositionLocalProvider(
        LocalLayoutDirection provides if (isLtr) LayoutDirection.Ltr else LayoutDirection.Rtl
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(CardMetrics.TrackRowHeight)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    if (isCurrent) uiPalette.mintSoftBg
                    else Color.Transparent
                )
                .clickable { onPlayClick() }
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (showIndex && index != null) {
                Text(
                    text = (index + 1).toString().padStart(2, '0'),
                    fontSize = 11.sp,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                    color = if (isCurrent) RadiosaliColors.MintPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(20.dp)
                )
            }

            Box(modifier = Modifier.size(48.dp)) {
                ArtworkImage(item.coverUrl, item.title, Modifier.fillMaxSize(), RoundedCornerShape(12.dp))
                if (isCurrent) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF22242B).copy(alpha = 0.50f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Start,
                    style = LocalTextStyle.current.copy(textDirection = TextDirection.Content),
                    color = if (isCurrent) uiPalette.mintText else MaterialTheme.colorScheme.onSurface
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = item.artist,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Start,
                        style = LocalTextStyle.current.copy(textDirection = TextDirection.Content),
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .let {
                                if (item.kind == PlayableKind.TRACK) it.clickable { onArtistClick() } else it
                            }
                    )
                    if (showDuration) {
                        item.durationSeconds?.takeIf { it > 0 }?.let { dur ->
                            Text(
                                text = "· ${LyricsParser.formatDuration(dur)}",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                maxLines = 1
                            )
                        }
                    }
                    if (isLiked) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = "علاقه‌مندی",
                            tint = RadiosaliColors.MintPrimary,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                    if (isDownloading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(11.dp),
                            strokeWidth = 1.6.dp,
                            color = RadiosaliColors.PurpleAccent
                        )
                    } else if (isDownloaded) {
                        Text(
                            text = "آفلاین",
                            fontSize = 10.sp,
                            color = uiPalette.mintText,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                // Approved circular mint Play/Pause button
                IconButton(
                    onClick = onPlayClick,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (isCurrent) RadiosaliColors.MintPrimary else uiPalette.mintSoftBg
                        )
                ) {
                    Icon(
                        imageVector = if (isCurrent && isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isCurrent && isPlaying) "توقف" else "پخش",
                        tint = if (isCurrent) Color.White else uiPalette.mintText,
                        modifier = Modifier.size(19.dp)
                    )
                }

                // Minimal overflow menu keeping secondary actions out of the row
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "گزینه‌های بیشتر",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = uiPalette.cardBg
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Column {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (isLiked) "حذف از علاقه‌مندی‌ها" else "افزودن به علاقه‌مندی‌ها",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                            contentDescription = null,
                                            tint = if (isLiked) RadiosaliColors.MintPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onLikeClick()
                                    }
                                )

                                if (item.kind != PlayableKind.LIVE) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = when {
                                                    isDownloaded -> "ذخیره شده آفلاین"
                                                    isDownloading -> "در حال دانلود..."
                                                    else -> "دانلود آفلاین"
                                                },
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        },
                                        leadingIcon = {
                                            if (isDownloading) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(16.dp),
                                                    strokeWidth = 2.dp,
                                                    color = RadiosaliColors.PurpleAccent
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = if (isDownloaded) Icons.Rounded.Check else Icons.Rounded.Download,
                                                    contentDescription = null,
                                                    tint = if (isDownloaded) RadiosaliColors.MintPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            onDownloadClick()
                                        }
                                    )

                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "افزودن به پلی‌لیست",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.CreateNewFolder,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            onAddPlaylistClick()
                                        }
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

