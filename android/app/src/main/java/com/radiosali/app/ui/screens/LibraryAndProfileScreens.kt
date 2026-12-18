package com.radiosali.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.radiosali.app.domain.model.*
import com.radiosali.app.playback.PlayerUiState
import com.radiosali.app.ui.components.TrackRow
import com.radiosali.app.ui.theme.RadiosaliColors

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
    var tab by remember { mutableIntStateOf(0) }
    var newPlaylistName by remember { mutableStateOf("") }
    val likedIds = remember(likedItems) { likedItems.map { it.uid }.toSet() }
    val downloadedIds = remember(downloads) { downloads.filter { it.status == "completed" }.map { it.uid }.toSet() }
    val downloadingIds = remember(downloads) { downloads.filter { it.status == "downloading" }.map { it.uid }.toSet() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = if (playerState.currentItem != null) 168.dp else 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Text("کتابخانه من", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = tab == 0, onClick = { tab = 0 }, label = { Text("آفلاین") })
                FilterChip(selected = tab == 1, onClick = { tab = 1 }, label = { Text("علاقه‌مندی") })
                FilterChip(selected = tab == 2, onClick = { tab = 2 }, label = { Text("پلی‌لیست‌ها") })
                FilterChip(selected = tab == 3, onClick = { tab = 3 }, label = { Text("اخیر") })
            }
        }

        when (tab) {
            0 -> {
                if (downloads.isEmpty()) {
                    item { Text("هنوز فایلی برای پخش آفلاین دانلود نشده است.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                } else {
                    val items = downloads.map { it.item }
                    items(downloads, key = { it.uid }) { dl ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.weight(1f)) {
                                TrackRow(
                                    item = dl.item,
                                    isCurrent = playerState.currentItem?.uid == dl.uid,
                                    isPlaying = playerState.currentItem?.uid == dl.uid && playerState.isPlaying,
                                    isLiked = dl.uid in likedIds,
                                    isDownloaded = dl.status == "completed",
                                    isDownloading = dl.status == "downloading",
                                    onPlayClick = { if (playerState.currentItem?.uid == dl.uid) onTogglePlay() else onPlayItem(dl.item, items) },
                                    onArtistClick = { onOpenArtist(dl.item.artist, dl.item.artistSlug) },
                                    onLikeClick = { onToggleLike(dl.item) },
                                    onDownloadClick = { if (dl.status == "failed") onDownload(dl.item) },
                                    onAddPlaylistClick = { onAddPlaylist(dl.item) }
                                )
                            }
                            IconButton(onClick = { onRemoveDownload(dl.uid) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف")
                            }
                        }
                    }
                }
            }
            1 -> {
                items(likedItems, key = { it.uid }) { item ->
                    TrackRow(
                        item = item,
                        isCurrent = playerState.currentItem?.uid == item.uid,
                        isPlaying = playerState.currentItem?.uid == item.uid && playerState.isPlaying,
                        isLiked = true,
                        isDownloaded = item.uid in downloadedIds,
                        isDownloading = item.uid in downloadingIds,
                        onPlayClick = { if (playerState.currentItem?.uid == item.uid) onTogglePlay() else onPlayItem(item, likedItems) },
                        onArtistClick = { onOpenArtist(item.artist, item.artistSlug) },
                        onLikeClick = { onToggleLike(item) },
                        onDownloadClick = { onDownload(item) },
                        onAddPlaylistClick = { onAddPlaylist(item) }
                    )
                }
            }
            2 -> {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newPlaylistName,
                            onValueChange = { newPlaylistName = it },
                            placeholder = { Text("نام پلی‌لیست جدید") },
                            singleLine = true,
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                if (newPlaylistName.isNotBlank()) {
                                    onCreatePlaylist(newPlaylistName)
                                    newPlaylistName = ""
                                }
                            },
                            shape = CircleShape
                        ) { Text("ساخت") }
                    }
                }
                items(userPlaylists, key = { it.id }) { pl ->
                    Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { if (pl.items.isNotEmpty()) onPlayItem(pl.items.first(), pl.items) }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(pl.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text("${pl.items.size} قطعه", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onDeletePlaylist(pl.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف پلی‌لیست")
                            }
                        }
                    }
                }
            }
            3 -> {
                items(recentItems, key = { it.uid }) { item ->
                    TrackRow(
                        item = item,
                        isCurrent = playerState.currentItem?.uid == item.uid,
                        isPlaying = playerState.currentItem?.uid == item.uid && playerState.isPlaying,
                        isLiked = item.uid in likedIds,
                        isDownloaded = item.uid in downloadedIds,
                        isDownloading = item.uid in downloadingIds,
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

@Composable
fun ProfileScreen(
    isDark: Boolean,
    bannerEndpoint: String,
    downloadsCount: Int,
    onToggleTheme: () -> Unit,
    onSaveBannerEndpoint: (String) -> Unit,
    onClearDownloads: () -> Unit
) {
    var endpointInput by remember(bannerEndpoint) { mutableStateOf(bannerEndpoint) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("پروفایل و تنظیمات", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        }
        item {
            Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("حالت تاریک", fontWeight = FontWeight.Bold)
                    Switch(checked = isDark, onCheckedChange = { onToggleTheme() })
                }
            }
        }
        item {
            Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("آدرس موتور مرکزی بنرهای صفحه نخست", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    OutlinedTextField(
                        value = endpointInput,
                        onValueChange = { endpointInput = it },
                        placeholder = { Text("https://example.com/central-banners.json", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onSaveBannerEndpoint(endpointInput) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = RadiosaliColors.MintPrimary)
                    ) { Text("ذخیره و به‌روزرسانی بنرها") }
                }
            }
        }
        item {
            Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("حافظه آفلاین", fontWeight = FontWeight.Bold)
                        Text("$downloadsCount فایل ذخیره شده", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = onClearDownloads) {
                        Text("پاکسازی", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
