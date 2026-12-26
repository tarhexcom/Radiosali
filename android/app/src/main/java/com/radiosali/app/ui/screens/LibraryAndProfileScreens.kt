package com.radiosali.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import coil.compose.AsyncImage
import com.radiosali.app.R
import com.radiosali.app.auth.AuthUiState
import com.radiosali.app.billing.BillingUiState
import com.radiosali.app.domain.model.*
import com.radiosali.app.domain.util.BackupImportSummary
import com.radiosali.app.domain.util.GmailUtils
import com.radiosali.app.domain.util.LyricsParser
import com.radiosali.app.playback.PlayerUiState
import com.radiosali.app.ui.components.ArtworkImage
import com.radiosali.app.ui.components.RsCard
import com.radiosali.app.ui.components.TrackRow
import com.radiosali.app.ui.theme.RadiosaliColors
import com.radiosali.app.ui.theme.radiosali
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun LibraryScreen(
    likedItems: List<PlayableItem>,
    recentItems: List<PlayableItem>,
    downloads: List<OfflineDownloadUi>,
    userPlaylists: List<UserPlaylistUi>,
    playerState: PlayerUiState,
    onPlayItem: (PlayableItem, List<PlayableItem>?) -> Unit,
    onPlayShuffled: (List<PlayableItem>) -> Unit = { items -> if (items.isNotEmpty()) onPlayItem(items.first(), items) },
    onTogglePlay: () -> Unit,
    onToggleLike: (PlayableItem) -> Unit,
    onDownload: (PlayableItem) -> Unit,
    onRemoveDownload: (String) -> Unit,
    onClearDownloads: () -> Unit = {},
    onClearRecent: () -> Unit = {},
    onAddPlaylist: (PlayableItem) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onRenamePlaylist: (String, String) -> Unit = { _, _ -> },
    onDeletePlaylist: (String) -> Unit,
    onRemoveTrackFromPlaylist: (String, String) -> Unit = { _, _ -> },
    onMoveTrackInPlaylist: (String, Int, Int) -> Unit = { _, _, _ -> },
    onOpenArtist: (String, String?) -> Unit
) {
    val palette = MaterialTheme.radiosali
    var tab by remember { mutableIntStateOf(0) }
    var newPlaylistName by remember { mutableStateOf("") }
    var selectedPlaylistId by remember { mutableStateOf<String?>(null) }
    var renamingPlaylistId by remember { mutableStateOf<String?>(null) }
    var renameText by remember { mutableStateOf("") }
    var offlineQuery by remember { mutableStateOf("") }
    var likedQuery by remember { mutableStateOf("") }
    var recentQuery by remember { mutableStateOf("") }
    var confirmDeletePlId by remember { mutableStateOf<String?>(null) }
    var confirmClearDownloads by remember { mutableStateOf(false) }
    var confirmClearRecent by remember { mutableStateOf(false) }

    val likedIds = remember(likedItems) { likedItems.map { it.uid }.toSet() }
    val downloadedIds = remember(downloads) { downloads.filter { it.status == "completed" }.map { it.uid }.toSet() }
    val downloadingIds = remember(downloads) { downloads.filter { it.status == "downloading" }.map { it.uid }.toSet() }
    val failedDownloadsCount = remember(downloads) { downloads.count { it.status == "failed" } }

    val filteredDownloads = remember(downloads, offlineQuery) {
        val q = offlineQuery.trim().lowercase()
        if (q.isEmpty()) downloads
        else downloads.filter { "${it.item.title} ${it.item.artist} ${it.item.subtitle.orEmpty()}".lowercase().contains(q) }
    }
    val completedFiltered = remember(filteredDownloads) {
        filteredDownloads.filter { it.status == "completed" }.map { it.item }
    }
    val filteredLiked = remember(likedItems, likedQuery) {
        val q = likedQuery.trim().lowercase()
        if (q.isEmpty()) likedItems
        else likedItems.filter { "${it.title} ${it.artist} ${it.subtitle.orEmpty()}".lowercase().contains(q) }
    }
    val filteredRecent = remember(recentItems, recentQuery) {
        val q = recentQuery.trim().lowercase()
        if (q.isEmpty()) recentItems
        else recentItems.filter { "${it.title} ${it.artist} ${it.subtitle.orEmpty()}".lowercase().contains(q) }
    }
    val activePlaylist = remember(userPlaylists, selectedPlaylistId) {
        selectedPlaylistId?.let { id -> userPlaylists.firstOrNull { it.id == id } }
    }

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
                    item {
                        RsCard(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = buildString {
                                        append("${LyricsParser.formatPersianCount(downloadedIds.size)} آماده پخش")
                                        if (downloadingIds.isNotEmpty()) append(" · ${LyricsParser.formatPersianCount(downloadingIds.size)} در حال دریافت")
                                        if (failedDownloadsCount > 0) append(" · ${LyricsParser.formatPersianCount(failedDownloadsCount)} ناموفق")
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedTextField(
                                    value = offlineQuery,
                                    onValueChange = { offlineQuery = it },
                                    placeholder = { Text("جستجو در دانلودها...", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp)) },
                                    trailingIcon = {
                                        if (offlineQuery.isNotEmpty()) {
                                            IconButton(onClick = { offlineQuery = "" }) {
                                                Icon(Icons.Rounded.Close, contentDescription = "پاک کردن", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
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
                                        cursorColor = RadiosaliColors.MintPrimary
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (completedFiltered.isNotEmpty()) {
                                        Button(
                                            onClick = { onPlayItem(completedFiltered.first(), completedFiltered) },
                                            shape = CircleShape,
                                            colors = ButtonDefaults.buttonColors(containerColor = RadiosaliColors.MintPrimary, contentColor = Color.White),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                            modifier = Modifier.height(38.dp)
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("پخش همه", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(
                                            onClick = { onPlayShuffled(completedFiltered) },
                                            shape = CircleShape,
                                            border = BorderStroke(1.dp, palette.cardBorder),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                            modifier = Modifier.height(38.dp)
                                        ) {
                                            Icon(Icons.Rounded.Shuffle, null, tint = palette.purpleText, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("تصادفی", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                        }
                                    }
                                    Spacer(Modifier.weight(1f))
                                    Surface(
                                        shape = CircleShape,
                                        color = if (confirmClearDownloads) MaterialTheme.colorScheme.error else palette.inputBg,
                                        modifier = Modifier
                                            .height(38.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                if (confirmClearDownloads) {
                                                    onClearDownloads()
                                                    confirmClearDownloads = false
                                                } else {
                                                    confirmClearDownloads = true
                                                }
                                            }
                                    ) {
                                        Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                                            Text(
                                                text = if (confirmClearDownloads) "تأیید پاک‌سازی" else "پاک‌سازی همه",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (confirmClearDownloads) Color.White else MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (filteredDownloads.isEmpty()) {
                        item {
                            Text(
                                "موردی در دانلودها با عبارت «$offlineQuery» پیدا نشد.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 20.dp)
                            )
                        }
                    } else {
                        val items = filteredDownloads.map { it.item }
                        val listIsLtr = LyricsParser.isLtrPlayables(items)
                        itemsIndexed(
                            items = filteredDownloads,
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
                                if (dl.status == "failed") {
                                    IconButton(onClick = { onDownload(dl.item) }) {
                                        Icon(
                                            Icons.Rounded.Refresh,
                                            contentDescription = "تلاش مجدد",
                                            tint = RadiosaliColors.MintPrimary
                                        )
                                    }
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
                    item {
                        RsCard(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = likedQuery,
                                    onValueChange = { likedQuery = it },
                                    placeholder = { Text("جستجو در علاقه‌مندی‌ها...", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp)) },
                                    trailingIcon = {
                                        if (likedQuery.isNotEmpty()) {
                                            IconButton(onClick = { likedQuery = "" }) {
                                                Icon(Icons.Rounded.Close, contentDescription = "پاک کردن", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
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
                                        cursorColor = RadiosaliColors.MintPrimary
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (filteredLiked.isNotEmpty()) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { onPlayItem(filteredLiked.first(), filteredLiked) },
                                            shape = CircleShape,
                                            colors = ButtonDefaults.buttonColors(containerColor = RadiosaliColors.MintPrimary, contentColor = Color.White),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                            modifier = Modifier.height(38.dp)
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("پخش همه", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(
                                            onClick = { onPlayShuffled(filteredLiked) },
                                            shape = CircleShape,
                                            border = BorderStroke(1.dp, palette.cardBorder),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                            modifier = Modifier.height(38.dp)
                                        ) {
                                            Icon(Icons.Rounded.Shuffle, null, tint = palette.purpleText, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("تصادفی", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (filteredLiked.isEmpty()) {
                        item {
                            Text(
                                "موردی در علاقه‌مندی‌ها با عبارت «$likedQuery» پیدا نشد.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 20.dp)
                            )
                        }
                    } else {
                        val listIsLtr = LyricsParser.isLtrPlayables(filteredLiked)
                        itemsIndexed(
                            items = filteredLiked,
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
                                    onPlayClick = { if (playerState.currentItem?.uid == item.uid) onTogglePlay() else onPlayItem(item, filteredLiked) },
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
            2 -> {
                if (activePlaylist != null) {
                    item {
                        RsCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            selectedPlaylistId = null
                                            renamingPlaylistId = null
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "بازگشت", tint = MaterialTheme.colorScheme.onSurface)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            activePlaylist.name,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 16.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            "${LyricsParser.formatPersianCount(activePlaylist.items.size)} قطعه",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            renamingPlaylistId = activePlaylist.id
                                            renameText = activePlaylist.name
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "تغییر نام", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                    }
                                }
                                if (renamingPlaylistId == activePlaylist.id) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        OutlinedTextField(
                                            value = renameText,
                                            onValueChange = { renameText = it },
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
                                                if (renameText.isNotBlank()) {
                                                    onRenamePlaylist(activePlaylist.id, renameText)
                                                }
                                                renamingPlaylistId = null
                                            },
                                            shape = CircleShape,
                                            colors = ButtonDefaults.buttonColors(containerColor = RadiosaliColors.MintPrimary, contentColor = Color.White)
                                        ) { Text("ثبت", fontWeight = FontWeight.Bold) }
                                    }
                                }
                                if (activePlaylist.items.isNotEmpty()) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { onPlayItem(activePlaylist.items.first(), activePlaylist.items) },
                                            shape = CircleShape,
                                            colors = ButtonDefaults.buttonColors(containerColor = RadiosaliColors.MintPrimary, contentColor = Color.White),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                            modifier = Modifier.height(38.dp)
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("پخش همه", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(
                                            onClick = { onPlayShuffled(activePlaylist.items) },
                                            shape = CircleShape,
                                            border = BorderStroke(1.dp, palette.cardBorder),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                            modifier = Modifier.height(38.dp)
                                        ) {
                                            Icon(Icons.Rounded.Shuffle, null, tint = palette.purpleText, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("تصادفی", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (activePlaylist.items.isEmpty()) {
                        item {
                            RsCard(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                                Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        "این پلی‌لیست خالی است. از کنار هر آهنگ آن را اضافه کنید.",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = activePlaylist.items,
                            key = { idx, item -> "pl-${activePlaylist.id}-${item.uid}-$idx" }
                        ) { idx, item ->
                            val shape = RoundedCornerShape(16.dp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(palette.cardBg, shape)
                                    .border(1.dp, palette.cardBorder, shape)
                                    .clickable { onPlayItem(item, activePlaylist.items) }
                                    .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ArtworkImage(item.coverUrl, item.title, Modifier.size(44.dp), RoundedCornerShape(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        item.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = if (playerState.currentItem?.uid == item.uid) palette.mintText else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        item.artist,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (idx > 0) {
                                        IconButton(
                                            onClick = { onMoveTrackInPlaylist(activePlaylist.id, idx, idx - 1) },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "بالا", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    if (idx < activePlaylist.items.lastIndex) {
                                        IconButton(
                                            onClick = { onMoveTrackInPlaylist(activePlaylist.id, idx, idx + 1) },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "پایین", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    IconButton(
                                        onClick = { onRemoveTrackFromPlaylist(activePlaylist.id, item.uid) },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f), modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                } else {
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
                                onClick = { selectedPlaylistId = pl.id },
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
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (pl.items.isNotEmpty()) {
                                            IconButton(onClick = { onPlayItem(pl.items.first(), pl.items) }) {
                                                Icon(Icons.Rounded.PlayArrow, contentDescription = "پخش", tint = RadiosaliColors.MintPrimary)
                                            }
                                        }
                                        if (confirmDeletePlId == pl.id) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.error,
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .clickable {
                                                        onDeletePlaylist(pl.id)
                                                        confirmDeletePlId = null
                                                    }
                                            ) {
                                                Text(
                                                    "تأیید حذف",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                )
                                            }
                                        } else {
                                            IconButton(onClick = { confirmDeletePlId = pl.id }) {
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
                    item {
                        RsCard(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = recentQuery,
                                    onValueChange = { recentQuery = it },
                                    placeholder = { Text("جستجو در پخش‌های اخیر...", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp)) },
                                    trailingIcon = {
                                        if (recentQuery.isNotEmpty()) {
                                            IconButton(onClick = { recentQuery = "" }) {
                                                Icon(Icons.Rounded.Close, contentDescription = "پاک کردن", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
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
                                        cursorColor = RadiosaliColors.MintPrimary
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    if (filteredRecent.isNotEmpty()) {
                                        Button(
                                            onClick = { onPlayItem(filteredRecent.first(), filteredRecent) },
                                            shape = CircleShape,
                                            colors = ButtonDefaults.buttonColors(containerColor = RadiosaliColors.MintPrimary, contentColor = Color.White),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                            modifier = Modifier.height(38.dp)
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("پخش همه", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(
                                            onClick = { onPlayShuffled(filteredRecent) },
                                            shape = CircleShape,
                                            border = BorderStroke(1.dp, palette.cardBorder),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                            modifier = Modifier.height(38.dp)
                                        ) {
                                            Icon(Icons.Rounded.Shuffle, null, tint = palette.purpleText, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("تصادفی", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                        }
                                    }
                                    Spacer(Modifier.weight(1f))
                                    Surface(
                                        shape = CircleShape,
                                        color = if (confirmClearRecent) MaterialTheme.colorScheme.error else palette.inputBg,
                                        modifier = Modifier
                                            .height(38.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                if (confirmClearRecent) {
                                                    onClearRecent()
                                                    confirmClearRecent = false
                                                } else {
                                                    confirmClearRecent = true
                                                }
                                            }
                                    ) {
                                        Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                                            Text(
                                                text = if (confirmClearRecent) "تأیید پاک‌سازی" else "پاک‌سازی تاریخچه",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (confirmClearRecent) Color.White else MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (filteredRecent.isEmpty()) {
                        item {
                            Text(
                                "موردی در تاریخچه با عبارت «$recentQuery» پیدا نشد.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 20.dp)
                            )
                        }
                    } else {
                        val listIsLtr = LyricsParser.isLtrPlayables(filteredRecent)
                        itemsIndexed(
                            items = filteredRecent,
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
                                    onPlayClick = { if (playerState.currentItem?.uid == item.uid) onTogglePlay() else onPlayItem(item, filteredRecent) },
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
}

@Composable
fun ProfileScreen(
    isDark: Boolean,
    language: String = "fa",
    likedCount: Int = 0,
    playlistsCount: Int = 0,
    downloadsCount: Int,
    sleepSecondsLeft: Int? = null,
    sleepAtEndOfTrack: Boolean = false,
    onToggleTheme: () -> Unit,
    onToggleLanguage: () -> Unit = {},
    onSetSleepTimer: (Int?) -> Unit = {},
    onSetSleepAtEndOfTrack: (Boolean) -> Unit = {},
    onClearDownloads: () -> Unit,
    onExportBackupJson: () -> String = { "" },
    onImportBackupJson: suspend (String) -> BackupImportSummary = { BackupImportSummary(0, 0, 0) },
    billingState: BillingUiState = BillingUiState(),
    onPurchaseSubscription: (String) -> Unit = {},
    onRefreshSubscription: () -> Unit = {},
    authState: AuthUiState = AuthUiState(),
    onRequestEmailOtp: (String) -> Unit = {},
    onVerifyEmailOtp: (String) -> Unit = {},
    onResetOtpFlow: () -> Unit = {},
    onSignInWithGoogle: (String?) -> Unit = {},
    onUpdateDisplayName: (String, (Boolean) -> Unit) -> Unit = { _, _ -> },
    onSignOut: () -> Unit = {},
    onClearAuthError: () -> Unit = {}
) {
    val palette = MaterialTheme.radiosali
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isFa = language == "fa"
    var backupStatus by remember { mutableStateOf<String?>(null) }
    var backupIsError by remember { mutableStateOf(false) }
    var backupBusy by remember { mutableStateOf(false) }
    var confirmClearOffline by remember { mutableStateOf(false) }
    var emailInput by remember(authState.rememberedEmail) { mutableStateOf(authState.rememberedEmail) }
    var otpInput by remember(authState.otpSent) { mutableStateOf("") }
    var avatarFailed by remember(authState.user?.photoUrl) { mutableStateOf(false) }
    var editingName by remember { mutableStateOf(false) }
    var nameDraft by remember { mutableStateOf("") }

    val normalizedEmailInput = remember(emailInput) { GmailUtils.normalizeEmail(emailInput) }
    val inputIsValidEmail = remember(normalizedEmailInput) { GmailUtils.isValidEmail(normalizedEmailInput) }
    val inputIsGmail = remember(normalizedEmailInput) { GmailUtils.isGmailAddress(normalizedEmailInput) }

    LaunchedEffect(downloadsCount) {
        if (downloadsCount == 0) confirmClearOffline = false
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            backupBusy = true
            backupStatus = null
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val payload = onExportBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(payload.toByteArray(Charsets.UTF_8))
                    } ?: error("دسترسی به مسیر انتخاب‌شده ممکن نیست.")
                }
            }
            result.onSuccess {
                backupIsError = false
                backupStatus = if (isFa) "فایل پشتیبان کتابخانه با موفقیت ذخیره شد." else "Library backup saved successfully."
            }.onFailure { err ->
                backupIsError = true
                backupStatus = err.message ?: if (isFa) "خطا در ذخیره فایل پشتیبان." else "Failed to save backup file."
            }
            backupBusy = false
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            backupBusy = true
            backupStatus = null
            val result = runCatching {
                val raw = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        stream.bufferedReader(Charsets.UTF_8).readText()
                    } ?: error("امکان خواندن فایل انتخاب‌شده وجود ندارد.")
                }
                onImportBackupJson(raw)
            }
            result.onSuccess { summary ->
                backupIsError = false
                backupStatus = if (isFa) {
                    "بازیابی انجام شد: ${LyricsParser.formatPersianCount(summary.likedAdded)} علاقه‌مندی، ${LyricsParser.formatPersianCount(summary.playlistsAdded)} پلی‌لیست و ${LyricsParser.formatPersianCount(summary.recentAdded)} مورد اخیر اضافه شد."
                } else {
                    "Restored: ${summary.likedAdded} likes, ${summary.playlistsAdded} playlists, ${summary.recentAdded} recent items."
                }
            }.onFailure { err ->
                backupIsError = true
                backupStatus = err.message ?: if (isFa) "فایل پشتیبان نامعتبر است." else "Invalid backup file."
            }
            backupBusy = false
        }
    }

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
        // 1. Profile & Simple Google/Gmail Account Card
        item {
            val activeUser = authState.user
            RsCard(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(palette.mintSoftBg)
                                .border(1.dp, RadiosaliColors.MintPrimary.copy(alpha = 0.25f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (activeUser != null && activeUser.photoUrl.isNotEmpty() && !avatarFailed) {
                                AsyncImage(
                                    model = activeUser.photoUrl,
                                    contentDescription = activeUser.displayName,
                                    contentScale = ContentScale.Crop,
                                    onError = { avatarFailed = true },
                                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                                )
                            } else if (activeUser != null) {
                                Text(
                                    text = activeUser.displayName.firstOrNull()?.uppercase() ?: "U",
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = palette.mintText
                                )
                            } else {
                                Icon(
                                    Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = palette.mintText,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (activeUser != null) {
                                if (editingName) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = nameDraft,
                                            onValueChange = {
                                                if (it.length <= GmailUtils.DISPLAY_NAME_MAX_LENGTH) nameDraft = it
                                            },
                                            singleLine = true,
                                            shape = CircleShape,
                                            placeholder = { Text(if (isFa) "نام نمایشی" else "Display name", fontSize = 12.sp) },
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
                                        IconButton(
                                            onClick = {
                                                val clean = nameDraft.trim()
                                                if (clean.isNotEmpty()) {
                                                    onUpdateDisplayName(clean) { ok ->
                                                        if (ok) editingName = false
                                                    }
                                                }
                                            },
                                            enabled = !authState.savingName,
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(RadiosaliColors.MintPrimary)
                                        ) {
                                            if (authState.savingName) {
                                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                                            } else {
                                                Icon(Icons.Rounded.Check, contentDescription = "ذخیره", tint = Color.White, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        IconButton(
                                            onClick = { editingName = false },
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(palette.inputBg)
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = "انصراف", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(17.dp))
                                        }
                                    }
                                } else {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = activeUser.displayName,
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        IconButton(
                                            onClick = {
                                                nameDraft = activeUser.displayName
                                                editingName = true
                                            },
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(palette.inputBg)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Edit,
                                                contentDescription = "ویرایش نام",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = activeUser.email,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr)
                                )
                                if (activeUser.emailVerified) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = palette.mintText,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = if (activeUser.isGmail) {
                                                if (isFa) "جیمیل شناسایی و تأیید شد" else "Gmail verified"
                                            } else {
                                                if (isFa) "ایمیل تأیید شد" else "Email verified"
                                            },
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.mintText
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = if (isFa) "حساب کاربری و تنظیمات" else "Account & Settings",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isFa) {
                                        "${LyricsParser.formatPersianCount(likedCount)} علاقه‌مندی · ${LyricsParser.formatPersianCount(playlistsCount)} پلی‌لیست · ${LyricsParser.formatPersianCount(downloadsCount)} آفلاین"
                                    } else {
                                        "$likedCount favorites · $playlistsCount playlists · $downloadsCount offline"
                                    },
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (activeUser != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isFa) {
                                    "${LyricsParser.formatPersianCount(likedCount)} علاقه‌مندی · ${LyricsParser.formatPersianCount(playlistsCount)} پلی‌لیست · ${LyricsParser.formatPersianCount(downloadsCount)} آفلاین"
                                } else {
                                    "$likedCount favorites · $playlistsCount playlists · $downloadsCount offline"
                                },
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = onSignOut,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, palette.cardBorder),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (isFa) "خروج" else "Sign out",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    } else if (authState.otpSent) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isFa) {
                                        "کد ۶ رقمی ارسال‌شده به ${authState.otpEmail} را وارد کنید."
                                    } else {
                                        "Enter the 6-digit code sent to ${authState.otpEmail}."
                                    },
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = {
                                        otpInput = ""
                                        onResetOtpFlow()
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (isFa) "تغییر ایمیل" else "Change email",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.purpleText
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = otpInput,
                                onValueChange = { raw ->
                                    otpInput = raw.filter { it.isDigit() }.take(6)
                                    if (authState.errorMessage != null) onClearAuthError()
                                },
                                placeholder = {
                                    Text(
                                        text = "123456",
                                        fontSize = 15.sp,
                                        textAlign = TextAlign.Center,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                textStyle = LocalTextStyle.current.copy(
                                    textDirection = TextDirection.Ltr,
                                    textAlign = TextAlign.Center,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp,
                                    letterSpacing = 6.sp
                                ),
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
                                onClick = {
                                    avatarFailed = false
                                    onVerifyEmailOtp(otpInput)
                                },
                                enabled = !authState.signingIn && otpInput.length == 6,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = RadiosaliColors.MintPrimary,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                if (authState.signingIn) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )
                                    Spacer(Modifier.width(8.dp))
                                } else {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text(
                                    text = if (isFa) "تأیید کد و ورود" else "Verify & Sign in",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            TextButton(
                                onClick = { onRequestEmailOtp(authState.otpEmail) },
                                enabled = !authState.signingIn && authState.otpCooldownSeconds <= 0,
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (authState.otpCooldownSeconds > 0) {
                                        if (isFa) {
                                            "ارسال مجدد کد (${LyricsParser.formatPersianCount(authState.otpCooldownSeconds)} ثانیه)"
                                        } else {
                                            "Resend code (${authState.otpCooldownSeconds}s)"
                                        }
                                    } else {
                                        if (isFa) "ارسال مجدد کد تأیید" else "Resend verification code"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (authState.otpCooldownSeconds > 0) MaterialTheme.colorScheme.onSurfaceVariant else palette.mintText
                                )
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = if (isFa) {
                                    "ورود سریع با کد ۶ رقمی جیمیل یا حساب گوگل — بدون نیاز به فایربیس و رمز عبور."
                                } else {
                                    "Fast sign in with a 6-digit Gmail code or Google ID — no Firebase required."
                                },
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            OutlinedTextField(
                                value = emailInput,
                                onValueChange = {
                                    emailInput = it
                                    if (authState.errorMessage != null) onClearAuthError()
                                },
                                placeholder = {
                                    Text(
                                        text = "you@gmail.com",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.Email,
                                        contentDescription = null,
                                        tint = if (inputIsGmail) palette.mintText else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                trailingIcon = {
                                    if (emailInput.isNotEmpty()) {
                                        IconButton(onClick = { emailInput = "" }) {
                                            Icon(
                                                Icons.Rounded.Close,
                                                contentDescription = "پاک کردن",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                                shape = CircleShape,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = palette.cardBg,
                                    unfocusedContainerColor = palette.inputBg,
                                    focusedBorderColor = RadiosaliColors.MintPrimary,
                                    unfocusedBorderColor = if (inputIsGmail) RadiosaliColors.MintPrimary.copy(alpha = 0.55f) else palette.cardBorder,
                                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                    cursorColor = RadiosaliColors.MintPrimary
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (normalizedEmailInput.isNotEmpty()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    if (inputIsGmail) {
                                        Icon(Icons.Rounded.CheckCircle, null, tint = palette.mintText, modifier = Modifier.size(14.dp))
                                        Text(
                                            text = if (isFa) "جیمیل شناسایی شد — کد ۶ رقمی به صندوق شما ارسال می‌شود." else "Gmail detected — we'll send a 6-digit code.",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.mintText
                                        )
                                    } else if (inputIsValidEmail) {
                                        Text(
                                            text = if (isFa) "ایمیل معتبر است؛ می‌توانید با کد تأیید ۶ رقمی وارد شوید." else "Valid email — sign in with a 6-digit code.",
                                            fontSize = 11.sp,
                                            color = palette.purpleText
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    avatarFailed = false
                                    onRequestEmailOtp(normalizedEmailInput)
                                },
                                enabled = !authState.signingIn && inputIsValidEmail,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = RadiosaliColors.MintPrimary,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                if (authState.signingIn) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (isFa) "در حال ارسال..." else "Sending...",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                } else {
                                    Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (isFa) "دریافت کد تأیید جیمیل" else "Send Gmail Code",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    avatarFailed = false
                                    onSignInWithGoogle(normalizedEmailInput.takeIf { it.isNotEmpty() && inputIsValidEmail })
                                },
                                enabled = !authState.signingIn,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, palette.cardBorder),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = palette.cardBg,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_google_g),
                                    contentDescription = "Google",
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (isFa) "ورود مستقیم با حساب گوگل" else "Continue with Google ID",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    authState.noticeMessage?.let { note ->
                        Text(
                            text = note,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.mintText
                        )
                    }

                    authState.errorMessage?.let { errMsg ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.30f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = errMsg,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = onClearAuthError,
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "بستن",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 1.5. Ad-Free Subscription Card (Cafe Bazaar Poolakey)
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
                                    .background(if (billingState.isAdFree) palette.mintSoftBg else palette.purpleSoftBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    if (billingState.isAdFree) Icons.Rounded.Verified else Icons.Rounded.WorkspacePremium,
                                    contentDescription = null,
                                    tint = if (billingState.isAdFree) palette.mintText else palette.purpleText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = if (isFa) "اشتراک بدون آگهی رادیوسالی" else "Ad-Free Subscription",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = when {
                                        billingState.isAdFree -> if (isFa) "فعال — پخش رادیو و موسیقی بدون تبلیغات صوتی و بنری" else "Active — ad-free radio & banner-free browsing"
                                        isFa -> "پرداخت امن از طریق کافه بازار · قیمت‌ها مستقیماً از پنل بازار خوانده می‌شوند"
                                        else -> "Secured via Cafe Bazaar · dynamic pricing from Bazaar panel"
                                    },
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (billingState.isAdFree) {
                            Surface(
                                shape = CircleShape,
                                color = palette.mintSoftBg
                            ) {
                                Text(
                                    text = if (isFa) "فعال" else "Active",
                                    color = palette.mintText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    if (!billingState.isAdFree) {
                        if (!billingState.configured) {
                            Text(
                                text = if (isFa) {
                                    "پرداخت درون‌برنامه‌ای کافه بازار آماده است؛ برای فعال‌سازی خرید، کلید عمومی RSA برنامه را از پیشخان کافه بازار در تنظیمات بیلد (CAFE_BAZAAR_RSA_PUBLIC_KEY) قرار دهید."
                                } else {
                                    "Cafe Bazaar billing is integrated. Add your app's RSA public key (CAFE_BAZAAR_RSA_PUBLIC_KEY) in build secrets to enable checkout."
                                },
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else if (billingState.plans.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                billingState.plans.forEach { plan ->
                                    val isBuyingThis = billingState.purchasingSku == plan.sku
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = palette.inputBg,
                                        border = BorderStroke(1.dp, palette.cardBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${plan.title} (${if (isFa) plan.periodLabelFa else plan.periodLabelEn})",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = plan.price,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.mintText
                                                )
                                            }
                                            Button(
                                                onClick = { onPurchaseSubscription(plan.sku) },
                                                enabled = billingState.purchasingSku == null,
                                                shape = CircleShape,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = RadiosaliColors.MintPrimary,
                                                    contentColor = Color.White
                                                ),
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = if (isBuyingThis) {
                                                        if (isFa) "در حال اتصال..." else "Opening..."
                                                    } else {
                                                        if (isFa) "خرید اشتراک" else "Subscribe"
                                                    },
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else if (billingState.loading) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = RadiosaliColors.MintPrimary
                                )
                                Text(
                                    text = if (isFa) "در حال دریافت تعرفه‌ها از کافه بازار..." else "Loading plans from Cafe Bazaar...",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            Text(
                                text = if (isFa) {
                                    "تعرفه اشتراک پس از تعریف شناسه‌های radiosali_adfree_monthly یا radiosali_adfree_yearly در پیشخان کافه بازار اینجا نمایش داده می‌شود."
                                } else {
                                    "Define radiosali_adfree_monthly or radiosali_adfree_yearly in your Cafe Bazaar panel to show live pricing here."
                                },
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onRefreshSubscription,
                        enabled = billingState.configured && !billingState.loading && billingState.purchasingSku == null,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, palette.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isFa) "بررسی و بازیابی اشتراک" else "Restore Subscription",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    billingState.statusMessage?.let { msg ->
                        Text(
                            text = msg,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (billingState.isError) MaterialTheme.colorScheme.error else palette.mintText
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
                        if (sleepAtEndOfTrack) {
                            Text(
                                text = if (isFa) "پایان قطعه" else "End of track",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.purpleText
                            )
                        } else if (sleepSecondsLeft != null) {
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
                            val isActive = (minutes == null && sleepSecondsLeft == null && !sleepAtEndOfTrack)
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
                    Surface(
                        shape = CircleShape,
                        color = if (sleepAtEndOfTrack) palette.purpleSoftBg else palette.inputBg,
                        border = BorderStroke(
                            1.dp,
                            if (sleepAtEndOfTrack) palette.purpleText.copy(alpha = 0.45f) else palette.cardBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .clip(CircleShape)
                            .clickable { onSetSleepAtEndOfTrack(!sleepAtEndOfTrack) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (isFa) "توقف پس از پایان این قطعه" else "Stop at end of current track",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (sleepAtEndOfTrack) palette.purpleText else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // 5. Offline Storage Card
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
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (confirmClearOffline && downloadsCount > 0) MaterialTheme.colorScheme.error else palette.inputBg,
                            border = BorderStroke(
                                1.dp,
                                if (confirmClearOffline && downloadsCount > 0) MaterialTheme.colorScheme.error else palette.cardBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(CircleShape)
                                .clickable(enabled = downloadsCount > 0) {
                                    if (confirmClearOffline) {
                                        onClearDownloads()
                                        confirmClearOffline = false
                                    } else {
                                        confirmClearOffline = true
                                    }
                                }
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                val activeTint = if (downloadsCount > 0) {
                                    if (confirmClearOffline) Color.White else MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                }
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    tint = activeTint,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (confirmClearOffline && downloadsCount > 0) {
                                        if (isFa) "تأیید پاک‌سازی همه فایل‌ها" else "Confirm Clear All"
                                    } else {
                                        if (isFa) "پاک‌سازی حافظه آفلاین" else "Clear Offline Cache"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = activeTint
                                )
                            }
                        }
                        if (confirmClearOffline && downloadsCount > 0) {
                            Surface(
                                shape = CircleShape,
                                color = palette.inputBg,
                                border = BorderStroke(1.dp, palette.cardBorder),
                                modifier = Modifier
                                    .height(44.dp)
                                    .clip(CircleShape)
                                    .clickable { confirmClearOffline = false }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                ) {
                                    Text(
                                        text = if (isFa) "انصراف" else "Cancel",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6.5. Portable Library Backup & Restore Card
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
                                .background(palette.mintSoftBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Download,
                                contentDescription = null,
                                tint = palette.mintText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isFa) "پشتیبان‌گیری و بازیابی کتابخانه" else "Library Backup & Restore",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isFa) {
                                    "خروجی و ورودی فایل JSON برای جابه‌جایی علاقه‌مندی‌ها و پلی‌لیست‌ها بین وب و اندروید."
                                } else {
                                    "Export or import a JSON file to move favorites and playlists between web and Android."
                                },
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { exportBackupLauncher.launch("radiosali-library-backup.json") },
                            enabled = !backupBusy,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RadiosaliColors.MintPrimary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.weight(1f).height(42.dp)
                        ) {
                            Text(
                                text = if (isFa) "ذخیره پشتیبان" else "Export JSON",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        OutlinedButton(
                            onClick = { importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                            enabled = !backupBusy,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, palette.cardBorder),
                            modifier = Modifier.weight(1f).height(42.dp)
                        ) {
                            Text(
                                text = if (isFa) "بازیابی فایل" else "Import JSON",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                    if (!backupStatus.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (backupIsError) MaterialTheme.colorScheme.error.copy(alpha = 0.12f) else palette.mintSoftBg,
                            border = BorderStroke(
                                1.dp,
                                if (backupIsError) MaterialTheme.colorScheme.error.copy(alpha = 0.35f) else RadiosaliColors.MintPrimary.copy(alpha = 0.30f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = backupStatus!!,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (backupIsError) MaterialTheme.colorScheme.error else palette.mintText,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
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
