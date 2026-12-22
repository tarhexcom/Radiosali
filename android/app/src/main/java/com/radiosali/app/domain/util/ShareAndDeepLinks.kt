package com.radiosali.app.domain.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.radiosali.app.domain.model.DetailRoute
import com.radiosali.app.domain.model.PlayableItem
import com.radiosali.app.domain.model.PlayableKind
import java.net.URLEncoder

data class DeepLinkTarget(
    val type: String,
    val slug: String,
    val title: String
)

object ShareAndDeepLinks {
    private const val WEB_ORIGIN = "https://radiosali.app"
    private val ALLOWED_TYPES = setOf(
        "playlist", "artist", "album", "podcast", "audiobook", "genre", "live"
    )

    fun buildDeepLinkUrl(type: String, slug: String, title: String? = null): String {
        val encType = encode(type.trim().lowercase())
        val encSlug = encode(slug.trim())
        val base = "$WEB_ORIGIN/?type=$encType&slug=$encSlug"
        val cleanTitle = title?.trim().orEmpty()
        return if (cleanTitle.isNotEmpty()) "$base&title=${encode(cleanTitle)}" else base
    }

    fun buildDetailShareText(route: DetailRoute): Pair<String, String> {
        val (type, slug, title) = when (route) {
            is DetailRoute.Playlist -> Triple("playlist", route.slug, route.title)
            is DetailRoute.Artist -> Triple("artist", route.slug, route.title)
            is DetailRoute.Album -> Triple("album", route.slug, route.title)
            is DetailRoute.Podcast -> Triple("podcast", route.slug, route.title)
            is DetailRoute.Audiobook -> Triple("audiobook", route.slug, route.title)
            is DetailRoute.Genre -> Triple("genre", route.slug, route.title)
        }
        val url = buildDeepLinkUrl(type, slug, title)
        return title to "در رادیوسالی بشنوید: $title\n$url"
    }

    fun buildPlayableShareText(item: PlayableItem): Pair<String, String> {
        val url = when {
            item.kind == PlayableKind.LIVE && !item.channelSlug.isNullOrBlank() ->
                buildDeepLinkUrl("live", item.channelSlug, item.channelName ?: item.title)
            !item.channelSlug.isNullOrBlank() ->
                buildDeepLinkUrl("playlist", item.channelSlug, item.channelName ?: item.title)
            !item.artistSlug.isNullOrBlank() ->
                buildDeepLinkUrl("artist", item.artistSlug, item.artist)
            else -> WEB_ORIGIN
        }
        val label = if (item.artist.isNotBlank()) "${item.title} — ${item.artist}" else item.title
        return item.title to "در رادیوسالی بشنوید: $label\n$url"
    }

    /**
     * Pure-JVM parser supporting:
     * - radiosali://detail?type=playlist&slug=kdymy&title=...
     * - https://radiosali.app/?type=playlist&slug=kdymy&title=...
     * - https://radiosali.app/playlist/kdymy
     */
    fun parseDeepLinkUriString(rawUri: String?): DeepLinkTarget? {
        if (rawUri.isNullOrBlank()) return null
        val trimmed = rawUri.trim()
        val lower = trimmed.lowercase()
        if (!lower.startsWith("radiosali://") && !lower.startsWith("https://radiosali.app") && !lower.startsWith("http://radiosali.app")) {
            return null
        }

        val queryPart = trimmed.substringAfter('?', "")
        val params = LinkedHashMap<String, String>()
        if (queryPart.isNotEmpty()) {
            queryPart.substringBefore('#').split('&').forEach { pair ->
                val idx = pair.indexOf('=')
                if (idx > 0) {
                    val k = pair.substring(0, idx).trim().lowercase()
                    val v = decode(pair.substring(idx + 1).trim())
                    if (k.isNotEmpty() && v.isNotEmpty()) params[k] = v
                }
            }
        }

        var type = params["type"]?.lowercase().orEmpty()
        var slug = params["slug"].orEmpty()
        val title = params["title"].orEmpty()

        // Also support path format like /playlist/kdymy or radiosali://playlist/kdymy
        if (type.isEmpty() || slug.isEmpty()) {
            val withoutScheme = trimmed.substringAfter("://").substringBefore('?').substringBefore('#')
            val segments = withoutScheme.split('/').filter { it.isNotBlank() && it != "radiosali.app" && it != "detail" }
            if (segments.size >= 2) {
                val candType = segments[0].lowercase()
                if (candType in ALLOWED_TYPES) {
                    type = candType
                    slug = decode(segments[1])
                }
            }
        }

        if (type !in ALLOWED_TYPES || slug.isBlank()) return null
        return DeepLinkTarget(
            type = type,
            slug = slug,
            title = title.ifBlank { slug }
        )
    }

    fun parseDeepLink(uri: Uri?): DeepLinkTarget? = parseDeepLinkUriString(uri?.toString())

    fun shareText(context: Context, subject: String, text: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(sendIntent, "اشتراک‌گذاری در...")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(chooser) }
    }

    private fun encode(value: String): String =
        runCatching { URLEncoder.encode(value, "UTF-8") }.getOrDefault(value)

    private fun decode(value: String): String =
        runCatching { java.net.URLDecoder.decode(value, "UTF-8") }.getOrDefault(value)
}
