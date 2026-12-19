package com.radiosali.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.radiosali.app.R
import com.radiosali.app.domain.model.*
import com.radiosali.app.domain.util.LyricsParser
import com.radiosali.app.playback.PlayerUiState
import com.radiosali.app.ui.components.RsCard
import com.radiosali.app.ui.components.TrackRow
import com.radiosali.app.ui.theme.RadiosaliColors
import com.radiosali.app.ui.theme.radiosali

@Composable
fun LibraryScreen(
    likedItems: List<PlayableItem>,
    recentItems: List<PlayableItem>,
    downloads: List<OfflineDownloadUi>,
    userPlaylists: List<UserPlaylistUi>,
    playerState: PlayerUiState,
    onPlayItem: (PlayableItem, List<PlayableItem>?) -> Unit,
    onTogglePlay: () -> Unit,
    onToggleLike: (PlayableItem) -> Unit,
    onDownload: (PlayableItem) -> Unit,
    onRemoveDownload: (String) -> Unit,
    onAddPlaylist: (PlayableItem) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onOpenArtist: (String, String?) -> Unit
) {
    val palette = MaterialTheme.radiosali
    var tab by remember { mutableIntStateOf(0) }
    var newPlaylistName by remember { mutableStateOf("") }
    val likedIds = remember(likedItems) { likedItems.map { it.uid }.toSet() }
    val downloadedIds = remember(downloads) { downloads.filter { it.status == "completed" }.map { it.uid }.toSet() }
    val downloadingIds = remember(downloads) { downloads.filter { it.status == "downloading" }.map { it.uid }.toSet() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = if (playerState.currentItem != null) 168.dp else 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                "کتابخانه من",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        item {
            val tabs = listOf(
                0 to "آفلاین (${LyricsParser.formatPersianCount(downloadedIds.size)})",
                1 to "علاقه‌مندی (${LyricsParser.formatPersianCount(likedItems.size)})",
                2 to "پلی‌لیست‌ها (${LyricsParser.formatPersianCount(userPlaylists.size)})",
                3 to "اخیر"
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tabs) { (idx, label) ->
                    val isSelected = tab == idx
                    FilterChip(
                        selected = isSelected,
                        onClick = { tab = idx },
                        label = { Text(label, fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                        shape = CircleShape,
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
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
                }
            }
        }

        when (tab) {
            0 -> {
                if (downloads.isEmpty()) {
                    item {
                        RsCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(palette.mintSoftBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.DownloadDone, null, tint = palette.mintText)
                                }
                                Text(
                                    "هنوز فایلی برای پخش آفلاین دانلود نشده است.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                } else {
                    val items = downloads.map { it.item }
                    val listIsLtr = LyricsParser.isLtrPlayables(items)
                    itemsIndexed(
                        items = downloads,
                        key = { _, dl -> "dl-${dl.uid}" }
                    ) { _, dl ->
                        val shape = RoundedCornerShape(18.dp)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(palette.cardBg, shape)
                                .border(1.dp, palette.cardBorder, shape)
                                .padding(start = 6.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                TrackRow(
                                    item = dl.item,
                                    isCurrent = playerState.currentItem?.uid == dl.uid,
                                    isPlaying = playerState.currentItem?.uid == dl.uid && playerState.isPlaying,
                                    isLiked = dl.uid in likedIds,
                                    isDownloaded = dl.status == "completed",
                                    isDownloading = dl.status == "downloading",
                                    isLtr = listIsLtr,
                                    onPlayClick = { if (playerState.currentItem?.uid == dl.uid) onTogglePlay() else onPlayItem(dl.item, items) },
                                    onArtistClick = { onOpenArtist(dl.item.artist, dl.item.artistSlug) },
                                    onLikeClick = { onToggleLike(dl.item) },
                                    onDownloadClick = { if (dl.status == "failed") onDownload(dl.item) },
                                    onAddPlaylistClick = { onAddPlaylist(dl.item) }
                                )
                            }
                            IconButton(onClick = { onRemoveDownload(dl.uid) }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "حذف",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
            1 -> {
                if (likedItems.isEmpty()) {
                    item {
                        RsCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(palette.purpleSoftBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.FavoriteBorder, null, tint = palette.purpleText)
                                }
                                Text(
                                    "هنوز قطعه‌ای را به علاقه‌مندی‌ها اضافه نکرده‌اید.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                } else {
                    val listIsLtr = LyricsParser.isLtrPlayables(likedItems)
                    itemsIndexed(
                        items = likedItems,
                        key = { _, it -> "liked-${it.uid}" }
                    ) { _, item ->
                        val shape = RoundedCornerShape(18.dp)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(palette.cardBg, shape)
                                .border(1.dp, palette.cardBorder, shape)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            TrackRow(
                                item = item,
                                isCurrent = playerState.currentItem?.uid == item.uid,
                                isPlaying = playerState.currentItem?.uid == item.uid && playerState.isPlaying,
                                isLiked = true,
                                isDownloaded = item.uid in downloadedIds,
                                isDownloading = item.uid in downloadingIds,
                                isLtr = listIsLtr,
                                onPlayClick = { if (playerState.currentItem?.uid == item.uid) onTogglePlay() else onPlayItem(item, likedItems) },
                                onArtistClick = { onOpenArtist(item.artist, item.artistSlug) },
                                onLikeClick = { onToggleLike(item) },
                                onDownloadClick = { onDownload(item) },
                                onAddPlaylistClick = { onAddPlaylist(item) }
                            )
                        }
                    }
                }
            }
            2 -> {
                item {
                    RsCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = newPlaylistName,
                                onValueChange = { newPlaylistName = it },
                                placeholder = {
                                    Text(
                                        "نام پلی‌لیست جدید",
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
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
                                    cursorColor = RadiosaliColors.MintPrimary
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    if (newPlaylistName.isNotBlank()) {
                                        onCreatePlaylist(newPlaylistName)
                                        newPlaylistName = ""
                                    }
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = RadiosaliColors.MintPrimary,
                                    contentColor = Color.White
                                )
                            ) { Text("ساخت", fontWeight = FontWeight.Bold) }
                        }
                    }
                }
                if (userPlaylists.isEmpty()) {
                    item {
                        RsCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "هنوز پلی‌لیست شخصی نساخته‌اید.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                } else {
                    items(userPlaylists, key = { it.id }) { pl ->
                        RsCard(
                            shape = RoundedCornerShape(18.dp),
                            onClick = { if (pl.items.isNotEmpty()) onPlayItem(pl.items.first(), pl.items) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(palette.mintSoftBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.QueueMusic, null, tint = palette.mintText)
                                    }
                                    Column {
                                        Text(
                                            pl.name,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            "${LyricsParser.formatPersianCount(pl.items.size)} قطعه",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(onClick = { onDeletePlaylist(pl.id) }) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "حذف پلی‌لیست",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
            3 -> {
                if (recentItems.isEmpty()) {
                    item {
                        RsCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "هنوز قطعه‌ای پخش نشده است.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                } else {
                    val listIsLtr = LyricsParser.isLtrPlayables(recentItems)
                    itemsIndexed(
                        items = recentItems,
                        key = { idx, it -> "recent-${it.uid}-$idx" }
                    ) { _, item ->
                        val shape = RoundedCornerShape(18.dp)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(palette.cardBg, shape)
                                .border(1.dp, palette.cardBorder, shape)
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
                                onPlayClick = { if (playerState.currentItem?.uid == item.uid) onTogglePlay() else onPlayItem(item, recentItems) },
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
    }
}

@Composable
fun ProfileScreen(
    isDark: Boolean,
    language: String = "fa",
    bannerEndpoint: String,
    likedCount: Int = 0,
    playlistsCount: Int = 0,
    downloadsCount: Int,
    sleepSecondsLeft: Int? = null,
    onToggleTheme: () -> Unit,
    onToggleLanguage: () -> Unit = {},
    onSetSleepTimer: (Int?) -> Unit = {},
    onSaveBannerEndpoint: (String) -> Unit,
    onClearDownloads: () -> Unit
) {
    val palette = MaterialTheme.radiosali
    val context = LocalContext.current
    val isFa = language == "fa"
    var endpointInput by remember(bannerEndpoint) { mutableStateOf(bannerEndpoint) }

    val sleepOptions = listOf(
        null to if (isFa) "خاموش" else "Off",
        15 to if (isFa) "۱۵د" else "15m",
        30 to if (isFa) "۳۰د" else "30m",
        45 to if (isFa) "۴۵د" else "45m",
        60 to if (isFa) "۶۰د" else "60m"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Profile Hero Card
        item {
            RsCard(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(CircleShape)
                            .background(palette.mintSoftBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Person,
                            contentDescription = null,
                            tint = palette.mintText,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (isFa) "پروفایل و تنظیمات radiosali" else "radiosali Profile & Settings",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isFa) {
                                "${LyricsParser.formatPersianCount(likedCount)} علاقه‌مندی · ${LyricsParser.formatPersianCount(playlistsCount)} پلی‌لیست شخصی · ${LyricsParser.formatPersianCount(downloadsCount)} فایل آفلاین"
                            } else {
                                "$likedCount favorites · $playlistsCount playlists · $downloadsCount offline"
                            },
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 2. Appearance Theme Card
        item {
            RsCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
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
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.mintSoftBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    if (isDark) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                                    contentDescription = null,
                                    tint = palette.mintText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = if (isFa) "تم ظاهری اپلیکیشن" else "Appearance Theme",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isFa) "حالت روشن (سفید و نعنایی) یا حالت تاریک." else "Light theme or Dark mode.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = isDark,
                            onCheckedChange = { onToggleTheme() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = RadiosaliColors.MintPrimary,
                                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                uncheckedTrackColor = palette.inputBg,
                                uncheckedBorderColor = palette.cardBorder
                            )
                        )
                    }
                }
            }
        }

        // 3. Language Card
        item {
            RsCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.purpleSoftBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Language,
                                contentDescription = null,
                                tint = palette.purpleText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isFa) "زبان رابط کاربری" else "Application Language",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isFa) "پشتیبانی از فارسی (راست‌به‌چپ) و انگلیسی." else "Switch between Persian (RTL) and English (LTR).",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = palette.inputBg,
                        border = BorderStroke(1.dp, palette.cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(CircleShape)
                            .clickable { onToggleLanguage() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (isFa) "تغییر به English (LTR)" else "تغییر به فارسی (RTL)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // 4. Sleep Timer Card
        item {
            RsCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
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
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.mintSoftBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = palette.mintText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = if (isFa) "تایمر خواب و پخش" else "Sleep Timer",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isFa) "توقف خودکار پخش موسیقی یا رادیو پس از زمان انتخابی." else "Pause playback automatically.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (sleepSecondsLeft != null) {
                            Text(
                                text = LyricsParser.formatDuration(sleepSecondsLeft),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.mintText
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        sleepOptions.forEach { (minutes, label) ->
                            val isActive = (minutes == null && sleepSecondsLeft == null)
                            Surface(
                                shape = CircleShape,
                                color = if (isActive) palette.mintSoftBg else palette.inputBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (isActive) RadiosaliColors.MintPrimary.copy(alpha = 0.4f) else palette.cardBorder
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(CircleShape)
                                    .clickable { onSetSleepTimer(minutes) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isActive) palette.mintText else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Central Banner Engine URL Card
        item {
            RsCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.amberSoftBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Campaign,
                                contentDescription = null,
                                tint = palette.amberText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            "آدرس موتور مرکزی بنرهای صفحه نخست",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    OutlinedTextField(
                        value = endpointInput,
                        onValueChange = { endpointInput = it },
                        placeholder = {
                            Text(
                                "https://example.com/central-banners.json",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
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
                            cursorColor = RadiosaliColors.MintPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onSaveBannerEndpoint(endpointInput) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RadiosaliColors.MintPrimary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth().height(44.dp)
                    ) { Text("ذخیره و به‌روزرسانی بنرها", fontWeight = FontWeight.Bold) }
                }
            }
        }

        // 6. Offline Storage Card
        item {
            RsCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.purpleSoftBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Folder,
                                contentDescription = null,
                                tint = palette.purpleText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isFa) "حافظه دانلودها و کش آفلاین" else "Offline Storage",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isFa) "${LyricsParser.formatPersianCount(downloadsCount)} فایل ذخیره شده" else "$downloadsCount cached files",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = palette.inputBg,
                        border = BorderStroke(1.dp, palette.cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(CircleShape)
                            .clickable(enabled = downloadsCount > 0) { onClearDownloads() }
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = if (downloadsCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isFa) "پاک‌سازی حافظه آفلاین" else "Clear Offline Cache",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (downloadsCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            )
                        }
                    }
                }
            }
        }

        // 7. About radiosali Card
        item {
            RsCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.inputBg)
                                .padding(6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.radiosali_logo),
                                contentDescription = "radiosali",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (isFa) "درباره radiosali" else "About radiosali",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isFa) {
                                    "پلتفرم پخش زنده رادیو آنلاین، آرشیو موسیقی، آلبوم‌ها، پادکست و کتاب صوتی متصل به radio.salehbazar.com."
                                } else {
                                    "Live online radio, music catalog, playlists, podcasts, and audiobooks connected to radio.salehbazar.com."
                                },
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 18.sp
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = palette.mintSoftBg,
                        border = BorderStroke(1.dp, RadiosaliColors.MintPrimary.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://radio.salehbazar.com/public")))
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Radio, null, tint = palette.mintText, modifier = Modifier.size(16.dp))
                            Text(
                                "radio.salehbazar.com",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.mintText
                            )
                            Icon(Icons.Rounded.OpenInNew, null, tint = palette.mintText, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }
    }
}
