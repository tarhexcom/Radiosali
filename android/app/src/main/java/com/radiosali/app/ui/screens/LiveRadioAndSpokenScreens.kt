package com.radiosali.app.ui.screens

import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.radiosali.app.data.local.InternationalRadioCatalog
import com.radiosali.app.data.local.InternationalRadioStation
import com.radiosali.app.data.remote.LiveChannelErrorKind
import com.radiosali.app.data.remote.LiveChannelParser
import com.radiosali.app.domain.model.*
import com.radiosali.app.domain.util.LyricsParser
import com.radiosali.app.playback.PlayerUiState
import com.radiosali.app.ui.components.CardMetrics
import com.radiosali.app.ui.components.ChannelBannerCard
import com.radiosali.app.ui.components.MediaSquareCard
import com.radiosali.app.ui.theme.RadiosaliColors
import com.radiosali.app.ui.theme.radiosali

private const val INTL_PAGE_SIZE = 40

private data class IntlMoodPreset(
    val id: String,
    val label: String,
    val genres: Set<String>
)

private val INTL_MOOD_PRESETS = listOf(
    IntlMoodPreset("focus", "تمرکز و کار", setOf("ambient", "classical")),
    IntlMoodPreset("energy", "پرانرژی", setOf("electronic", "rock", "hiphop")),
    IntlMoodPreset("chill", "آرامش و شب", setOf("ambient", "jazz")),
    IntlMoodPreset("party", "شاد و مهمانی", setOf("pop", "electronic")),
    IntlMoodPreset("nostalgia", "نوستالژی", setOf("oldies")),
    IntlMoodPreset("traditional", "سنتی و اصیل", setOf("folk"))
)

private val INTL_SORT_OPTIONS = listOf(
    "default" to "پیش‌فرض",
    "popular" to "محبوب‌ترین",
    "quality" to "بالاترین کیفیت",
    "name" to "نام (A–Z)"
)

private fun buildBoundedIntlQueue(
    list: List<InternationalRadioStation>,
    startIndex: Int,
    maxSize: Int = 50
): List<PlayableItem> {
    if (list.isEmpty()) return emptyList()
    val count = minOf(list.size, maxSize)
    return List(count) { offset ->
        InternationalRadioCatalog.toPlayable(list[(startIndex + offset) % list.size])
    }
}

@Composable
fun LiveRadioScreen(
    channels: List<RadioChannel>,
    liveLoading: Boolean = false,
    liveError: String? = null,
    liveErrorKind: LiveChannelErrorKind? = null,
    playerState: PlayerUiState,
    recentItems: List<PlayableItem> = emptyList(),
    likedIds: Set<String> = emptySet(),
    pinnedIntlIds: List<String> = emptyList(),
    onRetryLive: () -> Unit = {},
    onPlayLive: (RadioChannel) -> Unit,
    onPlayItem: (PlayableItem, List<PlayableItem>?) -> Unit = { _, _ -> },
    onTogglePlay: () -> Unit = {},
    onToggleLike: (PlayableItem) -> Unit = {},
    onTogglePinIntl: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val palette = MaterialTheme.radiosali

    var intlStations by remember { mutableStateOf<List<InternationalRadioStation>>(emptyList()) }
    var intlLoading by remember { mutableStateOf(true) }
    var intlError by remember { mutableStateOf<String?>(null) }
    var intlRetryTick by remember { mutableIntStateOf(0) }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCountry by remember { mutableStateOf("all") }
    var selectedLanguage by remember { mutableStateOf("all") }
    var selectedGenre by remember { mutableStateOf("all") }
    var selectedMood by remember { mutableStateOf("all") }
    var selectedSort by remember { mutableStateOf("default") }
    var onlyHd by remember { mutableStateOf(false) }
    var onlyFavorites by remember { mutableStateOf(false) }
    var visibleCount by remember { mutableIntStateOf(INTL_PAGE_SIZE) }

    var countryMenuExpanded by remember { mutableStateOf(false) }
    var languageMenuExpanded by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        Log.i(
            "RadiosaliLive",
            LiveChannelParser.formatDiagnosticLog(
                operation = "screen_init",
                screen = "LiveRadioScreen",
                extra = "channels=${channels.size} liveLoading=$liveLoading hasError=${liveError != null}"
            )
        )
    }

    LaunchedEffect(intlRetryTick) {
        intlLoading = true
        intlError = null
        val loadResult = InternationalRadioCatalog.loadFromAssetsResult(context)
        intlStations = loadResult.stations
        intlError = loadResult.error
        intlLoading = false
        Log.i(
            "RadiosaliLive",
            LiveChannelParser.formatDiagnosticLog(
                operation = "intl_loaded",
                screen = "LiveRadioScreen",
                extra = "count=${loadResult.stations.size} skipped=${loadResult.skippedCount} hasError=${loadResult.error != null}"
            )
        )
    }

    val pinnedIdSet = remember(pinnedIntlIds) { pinnedIntlIds.toSet() }
    val pinnedRank = remember(pinnedIntlIds) {
        pinnedIntlIds.withIndex().associate { (idx, id) -> id to idx }
    }
    val intlLikedCount = remember(likedIds, pinnedIntlIds) {
        val likedRaw = likedIds.count { it.startsWith("intl:") }
        val extraPinned = pinnedIntlIds.count { "intl:$it" !in likedIds }
        likedRaw + extraPinned
    }

    val stationById = remember(intlStations) {
        intlStations.associateBy { it.id }
    }

    val recentIntlStations = remember(recentItems, stationById) {
        recentItems
            .asSequence()
            .filter { it.uid.startsWith("intl:") }
            .mapNotNull { stationById[it.uid.removePrefix("intl:")] }
            .distinctBy { it.id }
            .take(12)
            .toList()
    }

    val countryOptions = remember(intlStations) {
        intlStations
            .groupingBy { it.c }
            .eachCount()
            .entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.key == "IR" }.thenByDescending { it.value })
            .map { entry ->
                val fallback = intlStations.firstOrNull { it.c == entry.key }?.cn.orEmpty()
                Triple(entry.key, InternationalRadioCatalog.getCountryLabel(entry.key, fallback), entry.value)
            }
    }

    val languageOptions = remember(intlStations) {
        intlStations
            .groupingBy { it.l }
            .eachCount()
            .entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.key == "fa" }.thenByDescending { it.value })
            .map { entry ->
                Triple(entry.key, InternationalRadioCatalog.getLanguageLabel(entry.key), entry.value)
            }
    }

    val genreOptions = remember(intlStations) {
        val counts = intlStations.groupingBy { it.g }.eachCount()
        InternationalRadioCatalog.genreOrder
            .filter { (counts[it] ?: 0) > 0 }
            .map { it to InternationalRadioCatalog.getGenreLabel(it) }
    }

    val filteredStations = remember(
        intlStations,
        searchQuery,
        selectedCountry,
        selectedLanguage,
        selectedGenre,
        selectedMood,
        selectedSort,
        onlyHd,
        onlyFavorites,
        likedIds,
        pinnedIdSet,
        pinnedRank
    ) {
        val q = searchQuery.trim().lowercase()
        val moodGenres = if (selectedMood == "all") null else INTL_MOOD_PRESETS.firstOrNull { it.id == selectedMood }?.genres
        val base = intlStations.filter { st ->
            if (selectedCountry != "all" && st.c != selectedCountry) return@filter false
            if (selectedLanguage != "all" && st.l != selectedLanguage) return@filter false
            if (selectedGenre != "all" && st.g != selectedGenre) return@filter false
            if (moodGenres != null && st.g !in moodGenres) return@filter false
            if (onlyHd && st.b < 192) return@filter false
            if (onlyFavorites && "intl:${st.id}" !in likedIds && st.id !in pinnedIdSet) return@filter false
            if (q.isNotEmpty()) {
                val cLabel = InternationalRadioCatalog.getCountryLabel(st.c, st.cn).lowercase()
                val gLabel = InternationalRadioCatalog.getGenreLabel(st.g).lowercase()
                val lLabel = InternationalRadioCatalog.getLanguageLabel(st.l).lowercase()
                val match = st.n.lowercase().contains(q) ||
                    st.cn.lowercase().contains(q) ||
                    st.c.lowercase().contains(q) ||
                    cLabel.contains(q) ||
                    st.g.lowercase().contains(q) ||
                    gLabel.contains(q) ||
                    st.l.lowercase().contains(q) ||
                    lLabel.contains(q)
                if (!match) return@filter false
            }
            true
        }

        if (pinnedIdSet.isEmpty() && selectedSort == "default") return@remember base

        val comparator: Comparator<InternationalRadioStation> = when (selectedSort) {
            "popular" -> compareByDescending<InternationalRadioStation> { it.v }.thenByDescending { it.b }
            "quality" -> compareByDescending<InternationalRadioStation> { it.b }.thenByDescending { it.v }
            "name" -> compareBy { it.n.lowercase() }
            else -> Comparator { _, _ -> 0 }
        }
        base.sortedWith(
            compareByDescending<InternationalRadioStation> { it.id in pinnedIdSet }
                .thenBy { pinnedRank[it.id] ?: Int.MAX_VALUE }
                .then(comparator)
        )
    }

    LaunchedEffect(searchQuery, selectedCountry, selectedLanguage, selectedGenre, selectedMood, selectedSort, onlyHd, onlyFavorites) {
        visibleCount = INTL_PAGE_SIZE
    }

    val hasActiveFilters = searchQuery.isNotBlank() ||
        selectedCountry != "all" ||
        selectedLanguage != "all" ||
        selectedGenre != "all" ||
        selectedMood != "all" ||
        selectedSort != "default" ||
        onlyHd ||
        onlyFavorites

    val visibleStations = remember(filteredStations, visibleCount) {
        filteredStations.take(visibleCount)
    }
    val remainingCount = (filteredStations.size - visibleStations.size).coerceAtLeast(0)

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
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "live-header") {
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
        if (liveLoading && channels.isEmpty()) {
            item(key = "live-loading") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, palette.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 24.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = RadiosaliColors.MintPrimary,
                            strokeWidth = 2.5.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "در حال دریافت کانال‌های زنده رادیوسالی...",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else if (liveError != null) {
            item(key = "live-error") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, Color(0xFFF43F5E).copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = Color(0xFFF43F5E),
                            modifier = Modifier.size(26.dp)
                        )
                        Text(
                            text = liveError,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val hintText = when (liveErrorKind) {
                            LiveChannelErrorKind.NETWORK -> "اتصال اینترنت خود را بررسی کرده و دوباره تلاش کنید."
                            LiveChannelErrorKind.HTTP -> "پاسخ ناموفق از سرور دریافت شد. کمی بعد دوباره امتحان کنید."
                            LiveChannelErrorKind.PARSE -> "ساختار داده دریافتی از سرور معتبر نبود."
                            null -> "لطفاً دوباره تلاش کنید."
                        }
                        Text(
                            text = hintText,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onRetryLive,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = RadiosaliColors.MintPrimary)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("تلاش مجدد", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else if (channels.isEmpty()) {
            item(key = "live-empty") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, palette.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Radio,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "در حال حاضر کانال زنده‌ای در دسترس نیست.",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        OutlinedButton(
                            onClick = onRetryLive,
                            shape = CircleShape
                        ) {
                            Text("به‌روزرسانی", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        itemsIndexed(
            items = channels,
            key = { index, ch -> "ch-${ch.id}-${ch.slug.ifBlank { "s" }}-$index" }
        ) { _, ch ->
            val safeSlug = ch.slug.ifBlank { ch.id.toString() }
            val isCurrent = playerState.currentItem?.uid == "live:$safeSlug"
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

        // International Live Radio Section Divider & Header
        item(key = "intl-header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HorizontalDivider(color = palette.cardBorder, thickness = 1.dp)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            tint = palette.purpleText,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (intlLoading) {
                                "در حال بارگذاری ایستگاه‌ها..."
                            } else {
                                "${LyricsParser.formatPersianCount(intlStations.size)} ایستگاه سالم و تأییدشده"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.purpleText
                        )
                    }
                    if (!intlLoading) {
                        Text(
                            text = "${LyricsParser.formatPersianCount(filteredStations.size)} نتیجه",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = "رادیوهای زنده بین‌المللی",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "ایستگاه رادیویی بین‌المللی رادیو سالی. پخش زنده موزیک از تمام کشورهای دنیا.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Search Bar
        item(key = "intl-search") {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = {
                    Text(
                        "جستجوی نام رادیو، کشور، سبک یا زبان...",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "پاک کردن جستجو",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = RadiosaliColors.MintPrimary,
                    unfocusedBorderColor = palette.cardBorder,
                    focusedContainerColor = palette.inputBg,
                    unfocusedContainerColor = palette.inputBg
                )
            )
        }

        // Country, Language, HD, Favorites Filter Controls
        item(key = "intl-controls") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    val countrySelected = selectedCountry != "all"
                    val countryFlag = if (countrySelected) {
                        InternationalRadioCatalog.getCountryFlag(selectedCountry)
                    } else "🌐"
                    val countryText = if (countrySelected) {
                        countryOptions.firstOrNull { it.first == selectedCountry }?.second ?: selectedCountry
                    } else "همه کشورها"

                    Surface(
                        onClick = { countryMenuExpanded = true },
                        shape = CircleShape,
                        color = if (countrySelected) {
                            RadiosaliColors.MintPrimary.copy(alpha = 0.14f)
                        } else {
                            palette.inputBg
                        },
                        border = BorderStroke(
                            1.dp,
                            if (countrySelected) RadiosaliColors.MintPrimary.copy(alpha = 0.55f) else palette.cardBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(text = countryFlag, fontSize = 14.sp)
                            Text(
                                text = countryText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (countrySelected) palette.mintText else MaterialTheme.colorScheme.onSurface
                            )
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = countryMenuExpanded,
                        onDismissRequest = { countryMenuExpanded = false },
                        shape = RoundedCornerShape(18.dp),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        DropdownMenuItem(
                            text = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text("🌐", fontSize = 16.sp)
                                        Text(
                                            "همه کشورها",
                                            fontSize = 13.sp,
                                            fontWeight = if (!countrySelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (!countrySelected) palette.mintText else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    if (!countrySelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = palette.mintText,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            },
                            onClick = {
                                selectedCountry = "all"
                                countryMenuExpanded = false
                            }
                        )
                        countryOptions.forEach { (code, label, count) ->
                            val isSel = selectedCountry == code
                            val flag = InternationalRadioCatalog.getCountryFlag(code)
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(flag, fontSize = 16.sp)
                                            Text(
                                                label,
                                                fontSize = 13.sp,
                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSel) palette.mintText else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                LyricsParser.formatPersianCount(count),
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (isSel) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = palette.mintText,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                },
                                onClick = {
                                    selectedCountry = code
                                    countryMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                Box {
                    val langSelected = selectedLanguage != "all"
                    val langText = if (langSelected) {
                        languageOptions.firstOrNull { it.first == selectedLanguage }?.second ?: selectedLanguage
                    } else "همه زبان‌ها"

                    Surface(
                        onClick = { languageMenuExpanded = true },
                        shape = CircleShape,
                        color = if (langSelected) {
                            RadiosaliColors.MintPrimary.copy(alpha = 0.14f)
                        } else {
                            palette.inputBg
                        },
                        border = BorderStroke(
                            1.dp,
                            if (langSelected) RadiosaliColors.MintPrimary.copy(alpha = 0.55f) else palette.cardBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = langText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (langSelected) palette.mintText else MaterialTheme.colorScheme.onSurface
                            )
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = languageMenuExpanded,
                        onDismissRequest = { languageMenuExpanded = false },
                        shape = RoundedCornerShape(18.dp),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        DropdownMenuItem(
                            text = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "همه زبان‌ها",
                                        fontSize = 13.sp,
                                        fontWeight = if (!langSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (!langSelected) palette.mintText else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (!langSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = palette.mintText,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            },
                            onClick = {
                                selectedLanguage = "all"
                                languageMenuExpanded = false
                            }
                        )
                        languageOptions.forEach { (code, label, count) ->
                            val isSel = selectedLanguage == code
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            label,
                                            fontSize = 13.sp,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSel) palette.mintText else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                LyricsParser.formatPersianCount(count),
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (isSel) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = palette.mintText,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                },
                                onClick = {
                                    selectedLanguage = code
                                    languageMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                Box {
                    val sortActive = selectedSort != "default"
                    val sortText = INTL_SORT_OPTIONS.firstOrNull { it.first == selectedSort }?.second ?: "پیش‌فرض"
                    Surface(
                        onClick = { sortMenuExpanded = true },
                        shape = CircleShape,
                        color = if (sortActive) {
                            RadiosaliColors.MintPrimary.copy(alpha = 0.14f)
                        } else {
                            palette.inputBg
                        },
                        border = BorderStroke(
                            1.dp,
                            if (sortActive) RadiosaliColors.MintPrimary.copy(alpha = 0.55f) else palette.cardBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapVert,
                                contentDescription = null,
                                tint = if (sortActive) palette.mintText else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = sortText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (sortActive) palette.mintText else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false },
                        shape = RoundedCornerShape(18.dp),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        INTL_SORT_OPTIONS.forEach { (code, label) ->
                            val isSel = selectedSort == code
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 13.sp,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSel) palette.mintText else MaterialTheme.colorScheme.onSurface
                                        )
                                        if (isSel) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = palette.mintText,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    selectedSort = code
                                    sortMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                FilterChip(
                    selected = onlyHd,
                    onClick = { onlyHd = !onlyHd },
                    label = { Text("کیفیت بالا", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    shape = CircleShape,
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = onlyHd,
                        borderColor = palette.cardBorder,
                        selectedBorderColor = Color.Transparent
                    ),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = palette.inputBg,
                        labelColor = MaterialTheme.colorScheme.onSurface,
                        selectedContainerColor = RadiosaliColors.PurpleAccent,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color.White
                    )
                )

                FilterChip(
                    selected = onlyFavorites,
                    onClick = { onlyFavorites = !onlyFavorites },
                    label = {
                        Text(
                            "محبوب‌ها (${LyricsParser.formatPersianCount(intlLikedCount)})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (onlyFavorites) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    shape = CircleShape,
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = onlyFavorites,
                        borderColor = palette.cardBorder,
                        selectedBorderColor = Color.Transparent
                    ),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = palette.inputBg,
                        labelColor = MaterialTheme.colorScheme.onSurface,
                        selectedContainerColor = Color(0xFFF43F5E),
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color.White
                    )
                )
            }
        }

        // Quick Mood Picks Row
        item(key = "intl-moods") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "حال‌وهوا:",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.purpleText,
                    modifier = Modifier.padding(end = 2.dp)
                )
                INTL_MOOD_PRESETS.forEach { preset ->
                    val active = selectedMood == preset.id
                    FilterChip(
                        selected = active,
                        onClick = {
                            if (active) {
                                selectedMood = "all"
                            } else {
                                selectedMood = preset.id
                                selectedGenre = "all"
                            }
                        },
                        label = { Text(preset.label, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                        shape = CircleShape,
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = active,
                            borderColor = RadiosaliColors.PurpleAccent.copy(alpha = 0.25f),
                            selectedBorderColor = Color.Transparent
                        ),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = palette.purpleSoftBg,
                            labelColor = palette.purpleText,
                            selectedContainerColor = RadiosaliColors.PurpleAccent,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        // Genre Filter Row
        item(key = "intl-genres") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = selectedGenre == "all" && selectedMood == "all",
                    onClick = {
                        selectedGenre = "all"
                        selectedMood = "all"
                    },
                    label = { Text("همه سبک‌ها", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                    shape = CircleShape,
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selectedGenre == "all" && selectedMood == "all",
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
                genreOptions.forEach { (code, label) ->
                    FilterChip(
                        selected = selectedGenre == code,
                        onClick = {
                            selectedGenre = code
                            selectedMood = "all"
                        },
                        label = { Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                        shape = CircleShape,
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedGenre == code,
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
                if (hasActiveFilters) {
                    TextButton(
                        onClick = {
                            searchQuery = ""
                            selectedCountry = "all"
                            selectedLanguage = "all"
                            selectedGenre = "all"
                            selectedMood = "all"
                            selectedSort = "default"
                            onlyHd = false
                            onlyFavorites = false
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "پاک کردن",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Recently Played International Stations Strip
        if (!intlLoading && recentIntlStations.isNotEmpty()) {
            item(key = "intl-recent-rail") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = palette.purpleText,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "اخیراً شنیده‌شده",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        itemsIndexed(
                            items = recentIntlStations,
                            key = { idx, st -> "recent-intl-${st.id}-$idx" }
                        ) { rIdx, st ->
                            val uid = "intl:${st.id}"
                            val isCurrent = playerState.currentItem?.uid == uid
                            val isThisPlaying = isCurrent && playerState.isPlaying
                            val isThisBuffering = isCurrent && playerState.isBuffering
                            val (fg, bg) = remember(st.id) { InternationalRadioCatalog.getMonogramColors(st.id) }
                            val initials = remember(st.n) { InternationalRadioCatalog.getInitials(st.n) }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isCurrent) RadiosaliColors.MintPrimary.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, if (isCurrent) RadiosaliColors.MintPrimary else palette.cardBorder),
                                modifier = Modifier
                                    .width(204.dp)
                                    .clickable {
                                        if (isCurrent) onTogglePlay()
                                        else onPlayItem(
                                            InternationalRadioCatalog.toPlayable(st),
                                            buildBoundedIntlQueue(recentIntlStations, rIdx, 20)
                                        )
                                    }
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Row(
                                        modifier = Modifier.padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(bg),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (!st.f.isNullOrBlank()) {
                                                AsyncImage(
                                                    model = st.f,
                                                    contentDescription = st.n,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                Text(initials, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = fg, maxLines = 1)
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = st.n,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isCurrent) palette.mintText else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${InternationalRadioCatalog.getCountryFlag(st.c)} ${InternationalRadioCatalog.getGenreLabel(st.g)} · ${st.b}k",
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(if (isCurrent) RadiosaliColors.MintPrimary else palette.inputBg),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isThisBuffering) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(13.dp),
                                                    strokeWidth = 2.dp,
                                                    color = if (isCurrent) Color.White else RadiosaliColors.MintPrimary
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = if (isThisPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                    contentDescription = null,
                                                    tint = if (isCurrent) Color.White else MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.size(15.dp)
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

        if (intlLoading) {
            item(key = "intl-loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        color = RadiosaliColors.MintPrimary,
                        strokeWidth = 2.5.dp
                    )
                }
            }
        } else if (intlError != null && intlStations.isEmpty()) {
            item(key = "intl-error") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, palette.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = intlError ?: "خطا در بارگذاری ایستگاه‌های بین‌المللی.",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        OutlinedButton(
                            onClick = { intlRetryTick++ },
                            shape = CircleShape
                        ) {
                            Text("تلاش مجدد", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else if (filteredStations.isEmpty()) {
            item(key = "intl-empty") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, palette.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (onlyFavorites && intlLikedCount == 0) {
                                "هنوز رادیوی بین‌المللی را به علاقه‌مندی‌ها اضافه نکرده‌اید."
                            } else {
                                "ایستگاهی با این فیلترها پیدا نشد."
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (hasActiveFilters) {
                            OutlinedButton(
                                onClick = {
                                    searchQuery = ""
                                    selectedCountry = "all"
                                    selectedLanguage = "all"
                                    selectedGenre = "all"
                                    selectedMood = "all"
                                    selectedSort = "default"
                                    onlyHd = false
                                    onlyFavorites = false
                                },
                                shape = CircleShape
                            ) {
                                Text("نمایش همه ایستگاه‌ها", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        } else {
            itemsIndexed(
                items = visibleStations,
                key = { index, st -> "intl-${st.id.ifBlank { "x" }}-$index" }
            ) { idx, station ->
                val uid = "intl:${station.id}"
                val isCurrent = playerState.currentItem?.uid == uid
                val isThisPlaying = isCurrent && playerState.isPlaying
                val isThisBuffering = isCurrent && playerState.isBuffering
                val isLiked = uid in likedIds
                val isPinned = station.id in pinnedIdSet
                val isDead = uid in playerState.deadStreamIds

                InternationalRadioRow(
                    station = station,
                    isCurrent = isCurrent,
                    isPlaying = isThisPlaying,
                    isBuffering = isThisBuffering,
                    isLiked = isLiked,
                    isPinned = isPinned,
                    isDead = isDead,
                    onPlayClick = {
                        if (isCurrent) {
                            onTogglePlay()
                        } else {
                            onPlayItem(
                                InternationalRadioCatalog.toPlayable(station),
                                buildBoundedIntlQueue(filteredStations, idx, 50)
                            )
                        }
                    },
                    onToggleLike = {
                        onToggleLike(InternationalRadioCatalog.toPlayable(station))
                    },
                    onTogglePin = {
                        onTogglePinIntl(station.id)
                    }
                )
            }

            if (remainingCount > 0) {
                item(key = "intl-load-more") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        OutlinedButton(
                            onClick = { visibleCount += INTL_PAGE_SIZE },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, palette.cardBorder),
                            modifier = Modifier.heightIn(min = 44.dp)
                        ) {
                            val nextBatch = minOf(INTL_PAGE_SIZE, remainingCount)
                            Text(
                                text = "نمایش ${LyricsParser.formatPersianCount(nextBatch)} ایستگاه دیگر (${LyricsParser.formatPersianCount(remainingCount)} باقی‌مانده)",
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
}

@Composable
private fun InternationalRadioRow(
    station: InternationalRadioStation,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isBuffering: Boolean,
    isLiked: Boolean,
    isPinned: Boolean = false,
    isDead: Boolean = false,
    onPlayClick: () -> Unit,
    onToggleLike: () -> Unit,
    onTogglePin: () -> Unit = {}
) {
    val palette = MaterialTheme.radiosali
    val (fg, bg) = remember(station.id) { InternationalRadioCatalog.getMonogramColors(station.id) }
    val initials = remember(station.n) { InternationalRadioCatalog.getInitials(station.n) }
    var imageFailed by remember(station.f) { mutableStateOf(false) }

    val country = remember(station.c, station.cn) {
        InternationalRadioCatalog.getCountryLabel(station.c, station.cn)
    }
    val genre = remember(station.g) { InternationalRadioCatalog.getGenreLabel(station.g) }
    val lang = remember(station.l) { InternationalRadioCatalog.getLanguageLabel(station.l) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = when {
            isCurrent -> RadiosaliColors.MintPrimary.copy(alpha = 0.10f)
            isPinned -> RadiosaliColors.PurpleAccent.copy(alpha = 0.08f)
            else -> MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            1.dp,
            when {
                isCurrent -> RadiosaliColors.MintPrimary
                isPinned -> RadiosaliColors.PurpleAccent.copy(alpha = 0.45f)
                else -> palette.cardBorder
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onPlayClick)
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(bg)
                        .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (!station.f.isNullOrBlank() && !imageFailed) {
                        AsyncImage(
                            model = station.f,
                            contentDescription = station.n,
                            contentScale = ContentScale.Crop,
                            onError = { imageFailed = true },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = initials,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = fg,
                            maxLines = 1
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = station.n,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                isCurrent -> palette.mintText
                                isDead -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                                else -> MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isDead && !isCurrent) {
                            Text(
                                text = "قطع موقت",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFD97706),
                                maxLines = 1
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${station.b} kbps",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Text(
                            text = "· ${InternationalRadioCatalog.getCountryFlag(station.c)} $country · $genre · $lang",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                }

                IconButton(
                    onClick = onTogglePin,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = if (isPinned) "برداشتن سنجاق" else "سنجاق به بالا",
                        tint = if (isPinned) palette.purpleText else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }

                IconButton(
                    onClick = onToggleLike,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (isLiked) "حذف از علاقه‌مندی‌ها" else "افزودن به علاقه‌مندی‌ها",
                        tint = if (isLiked) Color(0xFFF43F5E) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (isCurrent) RadiosaliColors.MintPrimary else palette.inputBg)
                        .clickable(onClick = onPlayClick),
                    contentAlignment = Alignment.Center
                ) {
                    if (isBuffering) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = if (isCurrent) Color.White else RadiosaliColors.MintPrimary
                        )
                    } else {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "توقف" else "پخش",
                            tint = if (isCurrent) Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}


@Composable
fun SpokenScreen(
    podcasts: List<RadioPodcast>,
    podcastsTotal: Int = podcasts.size,
    podcastsHasMore: Boolean = false,
    podcastsLoadingMore: Boolean = false,
    audiobooks: List<RadioAudiobook>,
    audiobooksTotal: Int = audiobooks.size,
    audiobooksHasMore: Boolean = false,
    audiobooksLoadingMore: Boolean = false,
    hasPlayer: Boolean,
    onLoadMorePodcasts: () -> Unit = {},
    onLoadMoreAudiobooks: () -> Unit = {},
    onOpenDetail: (DetailRoute) -> Unit
) {
    val palette = MaterialTheme.radiosali
    var tab by remember { mutableIntStateOf(0) }
    val listState = rememberLazyListState()

    val activeHasMore = if (tab == 0) podcastsHasMore else audiobooksHasMore
    val activeLoading = if (tab == 0) podcastsLoadingMore else audiobooksLoadingMore

    val shouldLoadMore by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            totalItems > 0 && lastVisible >= totalItems - 3
        }
    }

    LaunchedEffect(shouldLoadMore, tab, activeHasMore, activeLoading) {
        if (shouldLoadMore && activeHasMore && !activeLoading) {
            if (tab == 0) onLoadMorePodcasts() else onLoadMoreAudiobooks()
        }
    }

    LazyColumn(
        state = listState,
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
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "پادکست‌ها و کتاب‌های صوتی",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "آرشیو ${LyricsParser.formatPersianCount(maxOf(podcastsTotal, podcasts.size))} پادکست و ${LyricsParser.formatPersianCount(maxOf(audiobooksTotal, audiobooks.size))} کتاب صوتی با بارگذاری تدریجی",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item(key = "tabs") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    label = {
                        Text(
                            "پادکست‌ها (${LyricsParser.formatPersianCount(maxOf(podcastsTotal, podcasts.size))})",
                            fontWeight = FontWeight.Bold
                        )
                    },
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
                    label = {
                        Text(
                            "کتاب‌های صوتی (${LyricsParser.formatPersianCount(maxOf(audiobooksTotal, audiobooks.size))})",
                            fontWeight = FontWeight.Bold
                        )
                    },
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
            items(
                items = podcasts.chunked(2),
                key = { pair -> "pod-${pair.firstOrNull()?.id ?: 0}" }
            ) { pair ->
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
            items(
                items = audiobooks.chunked(2),
                key = { pair -> "book-${pair.firstOrNull()?.id ?: 0}" }
            ) { pair ->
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
        if (activeLoading || activeHasMore) {
            item(key = "load-more-$tab") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (activeLoading) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = RadiosaliColors.MintPrimary
                            )
                            Text(
                                text = "در حال دریافت موارد بیشتر...",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = { if (tab == 0) onLoadMorePodcasts() else onLoadMoreAudiobooks() },
                            shape = CircleShape
                        ) {
                            Text("بارگذاری موارد بیشتر", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
