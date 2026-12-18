package com.radiosali.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.radiosali.app.data.remote.toPlayable
import com.radiosali.app.domain.model.*
import com.radiosali.app.domain.util.LyricsParser
import com.radiosali.app.playback.PlayerUiState
import com.radiosali.app.ui.components.ArtworkImage
import com.radiosali.app.ui.components.BannerSlotCard
import com.radiosali.app.ui.components.ChannelBannerCard
import com.radiosali.app.ui.components.RsCard
import com.radiosali.app.ui.components.TrackRow
import com.radiosali.app.ui.theme.RadiosaliColors
import com.radiosali.app.ui.viewmodel.CatalogUiState

private data class CategoryShortcutItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val bg: Color,
    val tint: Color,
    val target: String,
    val isSpoken: Boolean = false
)

private val HOME_SHORTCUTS = listOf(
    CategoryShortcutItem("pop", "پاپ", Icons.Rounded.Whatshot, RadiosaliColors.SoftMint, RadiosaliColors.MintDark, "pop"),
    CategoryShortcutItem("rock", "راک", Icons.Rounded.GraphicEq, RadiosaliColors.LightPurple, RadiosaliColors.PurpleAccent, "rock"),
    CategoryShortcutItem("classical", "کلاسیک", Icons.Rounded.MusicNote, Color(0xFFFEF3C7), Color(0xFFD97706), "classical"),
    CategoryShortcutItem("traditional", "سنتی", Icons.Rounded.AutoAwesome, RadiosaliColors.SoftMint, RadiosaliColors.MintDark, "sonati"),
    CategoryShortcutItem("electronic", "الکترونیک", Icons.Rounded.Waves, Color(0xFFE0F2FE), Color(0xFF0284C7), "electronic"),
    CategoryShortcutItem("jazz", "جاز", Icons.Rounded.Album, RadiosaliColors.LightPurple, RadiosaliColors.PurpleAccent, "jazz"),
    CategoryShortcutItem("relax", "آرامش", Icons.Rounded.Headphones, RadiosaliColors.SoftMint, RadiosaliColors.MintDark, "relax"),
    CategoryShortcutItem("podcasts", "پادکست", Icons.Rounded.Mic, RadiosaliColors.LightPurple, RadiosaliColors.PurpleAccent, "spoken", isSpoken = true)
)

@Composable
fun HomeScreen(
    catalog: CatalogUiState,
    playerState: PlayerUiState,
    recentItems: List<PlayableItem>,
    likedIds: Set<String>,
    downloadedIds: Set<String>,
    downloadingIds: Set<String>,
    onPlayItem: (PlayableItem, List<PlayableItem>?) -> Unit,
    onPlayLive: (RadioChannel) -> Unit,
    onTogglePlay: () -> Unit,
    onToggleLike: (PlayableItem) -> Unit,
    onDownload: (PlayableItem) -> Unit,
    onAddPlaylist: (PlayableItem) -> Unit,
    onOpenArtist: (String, String?) -> Unit,
    onOpenDetail: (DetailRoute) -> Unit,
    onNavigateTab: (AppTab) -> Unit,
    onNavigateExplore: (ExploreSection) -> Unit
) {
    val heroTracks = remember(catalog.featuredTracks, catalog.recentTracks, catalog.popularTracks) {
        (catalog.featuredTracks + catalog.recentTracks + catalog.popularTracks)
            .distinctBy { it.id }
            .take(8)
            .map { it.toPlayable() }
    }
    var heroIdx by remember { mutableIntStateOf(0) }
    val activeHero = heroTracks.getOrNull(heroIdx) ?: heroTracks.firstOrNull()
    val popularPlayables = remember(catalog.popularTracks) { catalog.popularTracks.map { it.toPlayable() } }
    val parentPlaylists = remember(catalog.playlists) { catalog.playlists.filter { it.parentId == null } }
    val spotlightHubs = remember(parentPlaylists) {
        val hubs = parentPlaylists.filter { it.childrenCount > 0 || it.hub }
        (if (hubs.size >= 2) hubs else parentPlaylists).take(2)
    }
    val shelfPlaylists = remember(parentPlaylists, spotlightHubs) {
        val spotIds = spotlightHubs.map { it.id }.toSet()
        parentPlaylists.filter { it.id !in spotIds }.take(6)
    }
    val cleanGenres = remember(catalog.genres) {
        catalog.genres.filter { it.name.isNotBlank() && !it.name.startsWith("lang:", true) }.take(8)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 16.dp,
            bottom = if (playerState.currentItem != null) 168.dp else 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(28.dp)
    ) {
        // 1. Circular Category Shortcuts (4x2 grid matching HomeView.tsx mobile layout)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader("دسته‌بندی موسیقی", "همه دسته‌ها") {
                    onNavigateExplore(ExploreSection.CATEGORIES)
                }
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    HOME_SHORTCUTS.chunked(4).forEach { rowCats ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            rowCats.forEach { cat ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(7.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            if (cat.isSpoken) {
                                                onNavigateTab(AppTab.SPOKEN)
                                            } else {
                                                val matched = catalog.playlists.firstOrNull { it.slug.equals(cat.target, ignoreCase = true) }
                                                if (matched != null) onOpenDetail(DetailRoute.Playlist(matched.slug, matched.name, matched))
                                                else onOpenDetail(DetailRoute.Genre(cat.target, cat.label))
                                            }
                                        }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .shadow(4.dp, CircleShape, ambientColor = Color(0xFF22242B).copy(0.08f))
                                            .clip(CircleShape)
                                            .background(cat.bg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(cat.icon, contentDescription = cat.label, tint = cat.tint, modifier = Modifier.size(24.dp))
                                    }
                                    Text(cat.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Hero Showcase: Latest Featured / Selected Music (exact web gradient + dark selector queue)
        if (activeHero != null) {
            item {
                val isHeroPlaying = playerState.currentItem?.uid == activeHero.uid && playerState.isPlaying
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(14.dp, RoundedCornerShape(24.dp), ambientColor = RadiosaliColors.MintPrimary.copy(0.32f), spotColor = RadiosaliColors.MintPrimary.copy(0.32f))
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(RadiosaliColors.MintDark, RadiosaliColors.MintPrimary, RadiosaliColors.PurpleAccent)
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(144.dp)
                                    .shadow(16.dp, RoundedCornerShape(18.dp))
                                    .clip(RoundedCornerShape(18.dp))
                                    .border(2.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(18.dp))
                                    .clickable {
                                        if (isHeroPlaying) onTogglePlay() else onPlayItem(activeHero, heroTracks)
                                    }
                            ) {
                                ArtworkImage(activeHero.coverUrl, activeHero.title, Modifier.fillMaxSize(), RoundedCornerShape(18.dp))
                            }

                            Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.20f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(13.dp))
                                    Text("جدیدترین موزیک منتخب", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            Text(
                                text = activeHero.title,
                                color = Color.White,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 2
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Person, null, tint = Color.White.copy(0.9f), modifier = Modifier.size(15.dp))
                                Text(
                                    text = activeHero.artist,
                                    color = Color.White.copy(0.95f),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clickable { onOpenArtist(activeHero.artist, activeHero.artistSlug) }
                                )
                                activeHero.durationSeconds?.let { dur ->
                                    Text("· ${LyricsParser.formatDuration(dur)}", color = Color.White.copy(0.85f), fontSize = 12.sp)
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { if (isHeroPlaying) onTogglePlay() else onPlayItem(activeHero, heroTracks) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = RadiosaliColors.LightPrimaryText),
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                                ) {
                                    Icon(if (isHeroPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isHeroPlaying) "توقف پخش" else "پخش موزیک", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val shuffled = heroTracks.shuffled()
                                        if (shuffled.isNotEmpty()) onPlayItem(shuffled.first(), shuffled)
                                    },
                                    shape = CircleShape,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.30f)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = Color.White.copy(alpha = 0.16f),
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                                ) {
                                    Icon(Icons.Rounded.Shuffle, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("پخش منتخب‌ها", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // Dark frosted selector list (matches HomeView.tsx lines 418-473)
                        if (heroTracks.size > 1) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color.Black.copy(alpha = 0.18f))
                                    .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(18.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "تازه‌های منتخب دیگر",
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                                heroTracks.take(5).forEachIndexed { idx, tr ->
                                    val selected = idx == heroIdx
                                    val playingThis = playerState.currentItem?.uid == tr.uid && playerState.isPlaying
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (selected) Color.White else Color.Transparent)
                                            .clickable {
                                                heroIdx = idx
                                                onPlayItem(tr, heroTracks)
                                            }
                                            .padding(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        ArtworkImage(tr.coverUrl, tr.title, Modifier.size(36.dp), RoundedCornerShape(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = tr.title,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) RadiosaliColors.LightPrimaryText else Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = tr.artist,
                                                fontSize = 10.sp,
                                                color = if (selected) RadiosaliColors.LightSecondaryText else Color.White.copy(0.75f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(if (selected) RadiosaliColors.MintPrimary else Color.White.copy(0.18f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                if (playingThis) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                null,
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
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

        // 3. Recently Played Shelf (RsCard + bottom-left mint play circle)
        if (recentItems.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Schedule, null, tint = RadiosaliColors.PurpleAccent, modifier = Modifier.size(19.dp))
                            Text("اخیراً پخش شده", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        ActionLink("کتابخانه من") { onNavigateTab(AppTab.LIBRARY) }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(recentItems.take(10), key = { it.uid }) { item ->
                            val isActive = playerState.currentItem?.uid == item.uid
                            RsCard(
                                modifier = Modifier.width(144.dp),
                                shape = RoundedCornerShape(18.dp),
                                borderColor = if (isActive) RadiosaliColors.MintPrimary else MaterialTheme.colorScheme.outlineVariant,
                                onClick = { if (isActive) onTogglePlay() else onPlayItem(item, recentItems) }
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
                                        ArtworkImage(item.coverUrl, item.title, Modifier.fillMaxSize(), RoundedCornerShape(12.dp))
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(6.dp)
                                                .size(32.dp)
                                                .shadow(4.dp, CircleShape)
                                                .clip(CircleShape)
                                                .background(RadiosaliColors.MintPrimary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                if (isActive && playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                null,
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Text(item.title, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(item.artist, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Central Banner Slots (Pair 1 & Pair 2)
        val pair1 = catalog.bannerSlots["home_pair_1"]
        val pair2 = catalog.bannerSlots["home_pair_2"]
        if (pair1?.enabled == true || pair2?.enabled == true) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    BannerSlotCard(pair1, onNavigateTab)
                    BannerSlotCard(pair2, onNavigateTab)
                }
            }
        }

        // 5. Recommended Albums (2-Column RsCard grid matching HomeView.tsx)
        if (catalog.albums.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader("آلبوم‌های پیشنهادی", "همه آلبوم‌ها") { onNavigateExplore(ExploreSection.ALBUMS) }
                    catalog.albums.take(6).chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            pair.forEach { alb ->
                                RsCard(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(18.dp),
                                    onClick = { onOpenDetail(DetailRoute.Album(alb.slug, alb.title)) }
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        ArtworkImage(alb.imageUrl, alb.title, Modifier.fillMaxWidth().aspectRatio(1f), RoundedCornerShape(12.dp))
                                        Text(alb.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = alb.artists?.firstOrNull()?.name ?: "آلبوم",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(RadiosaliColors.MintPrimary),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                }
            }
        }

        // 6. Popular Tracks RsCard (Play All + Shuffle + TrackRow with index)
        if (popularPlayables.isNotEmpty()) {
            item {
                RsCard(shape = RoundedCornerShape(24.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionHeader("محبوب‌ترین آهنگ‌ها", "بیشتر") { onNavigateExplore(ExploreSection.TRACKS) }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onPlayItem(popularPlayables.first(), popularPlayables) },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = RadiosaliColors.MintPrimary),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("پخش همه", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                FilledTonalButton(
                                    onClick = {
                                        val sh = popularPlayables.shuffled()
                                        onPlayItem(sh.first(), sh)
                                    },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    ),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Icon(Icons.Rounded.Shuffle, null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("تصادفی", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        popularPlayables.take(8).forEachIndexed { idx, item ->
                            TrackRow(
                                item = item,
                                index = idx,
                                isCurrent = playerState.currentItem?.uid == item.uid,
                                isPlaying = playerState.currentItem?.uid == item.uid && playerState.isPlaying,
                                isLiked = item.uid in likedIds,
                                isDownloaded = item.uid in downloadedIds,
                                isDownloading = item.uid in downloadingIds,
                                onPlayClick = {
                                    if (playerState.currentItem?.uid == item.uid) onTogglePlay()
                                    else onPlayItem(item, popularPlayables)
                                },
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

        // 7. Featured Genres RsCard + Sidebar Banner Slot
        if (cleanGenres.isNotEmpty()) {
            item {
                RsCard(shape = RoundedCornerShape(24.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.secondaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Album, null, tint = RadiosaliColors.PurpleAccent, modifier = Modifier.size(16.dp))
                                }
                                Text("ژانرهای منتخب", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            ActionLink("همه دسته‌ها") { onNavigateExplore(ExploreSection.CATEGORIES) }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        cleanGenres.chunked(2).forEach { pair ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                pair.forEach { genre ->
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { onOpenDetail(DetailRoute.Genre(genre.slug, genre.name)) }
                                    ) {
                                        Text(
                                            text = genre.name,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                        )
                                    }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        val sidebarBanner = catalog.bannerSlots["home_sidebar"]
        if (sidebarBanner?.enabled == true) {
            item { BannerSlotCard(sidebarBanner, onNavigateTab) }
        }

        // 8. Live Radio Channels Strip
        if (catalog.liveChannels.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader("کانال‌های رادیو زنده", "نمای کامل") { onNavigateTab(AppTab.LIVE) }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(catalog.liveChannels, key = { it.id }) { ch ->
                            val isCurrent = playerState.currentItem?.uid == "live:${ch.slug}"
                            ChannelBannerCard(
                                channel = ch,
                                isLive = true,
                                isActive = isCurrent,
                                isPlaying = isCurrent && playerState.isPlaying,
                                isBuffering = isCurrent && playerState.isBuffering,
                                onClick = { if (isCurrent) onTogglePlay() else onPlayLive(ch) },
                                modifier = Modifier.width(262.dp)
                            )
                        }
                    }
                }
            }
        }

        // 9. Featured Playlists (Spotlight Hubs + 2-Column Compact Cards)
        if (parentPlaylists.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader("پلی‌لیست‌های برگزیده", "همه و زیرمجموعه‌ها") { onNavigateExplore(ExploreSection.PLAYLISTS) }
                    spotlightHubs.forEach { hub ->
                        ChannelBannerCard(
                            channel = hub,
                            layout = "spotlight",
                            onClick = { onOpenDetail(DetailRoute.Playlist(hub.slug, hub.name, hub)) }
                        )
                    }
                    shelfPlaylists.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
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
            }
        }

        // 10. Wide Central Banner Slot
        val midWide = catalog.bannerSlots["home_mid_wide"]
        if (midWide?.enabled == true) {
            item { BannerSlotCard(midWide, onNavigateTab, isWide = true) }
        }

        // 11. Trending Artists (Circular with subtle ring border matching HomeView.tsx)
        if (catalog.artists.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader("هنرمندان محبوب", "همه هنرمندان") { onNavigateExplore(ExploreSection.ARTISTS) }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        items(catalog.artists.take(14), key = { it.id }) { art ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .width(92.dp)
                                    .clickable { onOpenDetail(DetailRoute.Artist(art.slug, art.name)) }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(88.dp)
                                        .clip(CircleShape)
                                        .border(2.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                        .padding(2.dp)
                                ) {
                                    ArtworkImage(art.imageUrl, art.name, Modifier.fillMaxSize(), CircleShape)
                                }
                                Text(art.name, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        // 12. Podcasts & Audiobooks (2-Column RsCard grid)
        if (catalog.podcasts.isNotEmpty() || catalog.audiobooks.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Headphones, null, tint = RadiosaliColors.PurpleAccent, modifier = Modifier.size(19.dp))
                            Text("پادکست‌ها و کتاب‌های صوتی", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        ActionLink("مشاهده همه") { onNavigateTab(AppTab.SPOKEN) }
                    }
                    val mixed = buildList {
                        catalog.podcasts.take(4).forEach { add(Triple("p-${it.id}", it.title, Pair("پادکست", it.coverUrl ?: it.image)) to DetailRoute.Podcast(it.slug, it.title)) }
                        catalog.audiobooks.take(2).forEach { add(Triple("b-${it.id}", it.title, Pair("کتاب صوتی", it.coverUrl ?: it.image)) to DetailRoute.Audiobook(it.slug, it.title)) }
                    }
                    mixed.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            pair.forEach { (meta, route) ->
                                RsCard(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(18.dp),
                                    onClick = { onOpenDetail(route) }
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        ArtworkImage(meta.third.second, meta.second, Modifier.fillMaxWidth().aspectRatio(1f), RoundedCornerShape(12.dp))
                                        Text(meta.second, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(meta.third.first, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, actionLabel: String, onAction: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
        ActionLink(actionLabel, onAction)
    }
}

@Composable
private fun ActionLink(label: String, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.clickable { onClick() }
    ) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RadiosaliColors.MintPrimary)
        Icon(Icons.Rounded.ChevronLeft, null, tint = RadiosaliColors.MintPrimary, modifier = Modifier.size(16.dp))
    }
}
