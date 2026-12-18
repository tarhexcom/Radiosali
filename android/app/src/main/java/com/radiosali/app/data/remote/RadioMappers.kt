package com.radiosali.app.data.remote

import com.radiosali.app.domain.model.*

fun String?.preferHttps(): String =
    this?.replace(Regex("^http://", RegexOption.IGNORE_CASE), "https://") ?: ""

fun RadioTrack.toPlayable(): PlayableItem {
    val cleanArtists = artists?.filter { it.name.isNotBlank() && it.slug.isNotBlank() }.orEmpty()
    return PlayableItem(
        uid = "track:$id",
        id = id.toString(),
        kind = PlayableKind.TRACK,
        title = title.ifBlank { "بدون عنوان" },
        artist = artist.ifBlank { "هنرمند ناشناس" },
        artistSlug = artistSlug ?: cleanArtists.firstOrNull()?.slug,
        artists = cleanArtists,
        subtitle = album,
        coverUrl = coverUrl?.preferHttps()?.takeIf { it.isNotBlank() },
        url = url.preferHttps(),
        directUrl = directUrl?.preferHttps()?.takeIf { it.isNotBlank() },
        mirrors = mirrors?.map { it.preferHttps() }?.filter { it.isNotBlank() }.orEmpty(),
        durationSeconds = durationSeconds,
        lyrics = lyrics
    )
}

fun RadioPodcastEpisode.toPlayable(show: RadioPodcast? = null): PlayableItem {
    return PlayableItem(
        uid = "podcast:$id",
        id = id.toString(),
        kind = PlayableKind.PODCAST,
        title = title.ifBlank { "اپیزود پادکست" },
        artist = showTitle ?: artist ?: show?.title ?: "پادکست رادیوسالی",
        subtitle = show?.authorName,
        coverUrl = (coverUrl ?: image ?: show?.coverUrl ?: show?.image).preferHttps().takeIf { it.isNotBlank() },
        url = url.preferHttps(),
        directUrl = directUrl?.preferHttps()?.takeIf { it.isNotBlank() },
        durationSeconds = durationSeconds,
        description = description
    )
}

fun RadioAudiobookChapter.toPlayable(book: RadioAudiobook? = null): PlayableItem {
    return PlayableItem(
        uid = "audiobook:$id",
        id = id.toString(),
        kind = PlayableKind.AUDIOBOOK,
        title = title.replace(Regex("\\.mp3$", RegexOption.IGNORE_CASE), "").ifBlank { "فصل کتاب صوتی" },
        artist = bookTitle ?: book?.title ?: "کتاب صوتی",
        subtitle = book?.authorName ?: artist,
        coverUrl = (coverUrl ?: image ?: book?.coverUrl ?: book?.image).preferHttps().takeIf { it.isNotBlank() },
        url = url.preferHttps(),
        directUrl = directUrl?.preferHttps()?.takeIf { it.isNotBlank() },
        durationSeconds = durationSeconds,
        description = description
    )
}

fun RawAdItem.toPlayable(channelSlug: String?): PlayableItem {
    val label = if (adKind == "voleh") "وله معرفی رادیو" else "پیام بازرگانی"
    return PlayableItem(
        uid = "ad:${id ?: "x"}:${System.currentTimeMillis()}",
        id = id ?: "0",
        kind = PlayableKind.AD,
        title = title?.takeIf { it.isNotBlank() } ?: label,
        artist = artist?.takeIf { it.isNotBlank() } ?: label,
        subtitle = ctaText ?: "radiosali",
        coverUrl = coverUrl?.preferHttps()?.takeIf { it.isNotBlank() },
        url = (url ?: directUrl).preferHttps(),
        directUrl = directUrl?.preferHttps()?.takeIf { it.isNotBlank() },
        mirrors = mirrors?.map { it.preferHttps() }?.filter { it.isNotBlank() }.orEmpty(),
        durationSeconds = durationSeconds,
        channelSlug = channelSlug,
        adKind = adKind ?: "voleh",
        adPlacement = adPlacement ?: "mid_roll",
        telemetryToken = telemetryToken,
        ctaText = ctaText,
        ctaUrl = ctaUrl?.preferHttps()?.takeIf { it.isNotBlank() }
    )
}

fun ChannelNowResponse.toLivePlayable(fallbackChannel: RadioChannel): PlayableItem? {
    val item = this.item ?: return null
    val resolvedDirect = item.directUrl ?: item.meta?.streamUrl
    val resolvedUrl = item.url ?: resolvedDirect ?: return null
    val slug = channel?.slug ?: fallbackChannel.slug
    return PlayableItem(
        uid = "live:$slug",
        id = item.id ?: slug,
        kind = PlayableKind.LIVE,
        title = item.meta?.nowPlayingTitle ?: item.title ?: channel?.name ?: fallbackChannel.name,
        artist = item.meta?.nowPlayingArtist ?: item.artist ?: channel?.name ?: "radiosali",
        artistSlug = item.artistSlug,
        subtitle = channel?.name ?: fallbackChannel.name,
        coverUrl = (item.coverUrl ?: item.meta?.coverUrl ?: fallbackChannel.bannerUrl)
            .preferHttps().takeIf { it.isNotBlank() },
        url = resolvedUrl.preferHttps(),
        directUrl = resolvedDirect?.preferHttps()?.takeIf { it.isNotBlank() },
        mirrors = item.mirrors?.map { it.preferHttps() }?.filter { it.isNotBlank() }.orEmpty(),
        channelSlug = slug,
        channelName = channel?.name ?: fallbackChannel.name,
        style = channel?.style ?: fallbackChannel.style,
        description = item.meta?.description ?: fallbackChannel.description
    )
}
