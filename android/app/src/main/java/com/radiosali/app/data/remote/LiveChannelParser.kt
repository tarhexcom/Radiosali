package com.radiosali.app.data.remote

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParseException
import com.google.gson.JsonParser
import com.google.gson.JsonSyntaxException
import com.radiosali.app.domain.model.RadioChannel

enum class LiveChannelErrorKind {
    NETWORK,
    HTTP,
    PARSE
}

sealed class LiveChannelsResult {
    data class Success(val channels: List<RadioChannel>) : LiveChannelsResult()
    data class Error(
        val kind: LiveChannelErrorKind,
        val message: String,
        val httpCode: Int? = null,
        val contentType: String? = null,
        val cause: Throwable? = null
    ) : LiveChannelsResult()
}

/**
 * Pure-JVM parser for GET /channels?mode=live&sort=popular.
 *
 * Uses explicit JsonObject/JsonArray traversal + concrete RadioChannel::class.java deserialization
 * so it remains resilient against generic type erasure under aggressive R8 optimization and
 * safely sanitizes any null values injected by Gson into Kotlin non-null properties.
 */
object LiveChannelParser {
    private const val EXPECTED_ARRAY_KEY = "data"

    fun parseResponse(rawJson: String, gson: Gson = Gson()): List<RadioChannel> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) {
            throw JsonParseException("Empty response body for live channels")
        }

        val root = try {
            JsonParser.parseString(trimmed)
        } catch (e: Exception) {
            throw JsonSyntaxException("Malformed JSON for live channels: ${e.message}", e)
        }

        if (!root.isJsonObject) {
            throw JsonParseException("Expected JSON object at root for live channels")
        }

        val obj: JsonObject = root.asJsonObject
        if (!obj.has(EXPECTED_ARRAY_KEY) || obj.get(EXPECTED_ARRAY_KEY).isJsonNull) {
            throw JsonParseException("Missing or null 'data' field in live channels response")
        }

        val dataElement = obj.get(EXPECTED_ARRAY_KEY)
        if (!dataElement.isJsonArray) {
            throw JsonParseException("Expected 'data' to be a JSON array in live channels response")
        }

        val dataArray = dataElement.asJsonArray
        val result = ArrayList<RadioChannel>(dataArray.size())

        for (i in 0 until dataArray.size()) {
            val elem = dataArray.get(i)
            if (elem == null || !elem.isJsonObject) continue
            val parsed = gson.fromJson(elem, RadioChannel::class.java) ?: continue
            val sanitized = sanitizeChannel(parsed)
            if (sanitized.slug.isNotBlank() && sanitized.name.isNotBlank()) {
                result.add(sanitized)
            }
        }

        return result
    }

    @Suppress("UNCHECKED_CAST")
    fun sanitizeChannel(ch: RadioChannel): RadioChannel {
        val safeName = (ch.name as String?).orEmpty().trim()
        val safeSlug = (ch.slug as String?).orEmpty().trim()
        val safeMode = (ch.mode as String?).orEmpty().trim().ifBlank { "live" }
        val safeBannerCovers = (ch.bannerCovers as List<String?>?)
            ?.mapNotNull { it?.trim()?.takeIf(String::isNotEmpty) }
            .orEmpty()
        val safeChildren = (ch.children as List<RadioChannel?>?)
            ?.filterNotNull()
            ?.map(::sanitizeChannel)
            .orEmpty()
        val safeBannerUrl = ch.bannerUrl?.trim()?.takeIf { it.isNotEmpty() }
        val safeStyle = ch.style?.trim()?.takeIf { it.isNotEmpty() }
        val safeDescription = ch.description?.trim()?.takeIf { it.isNotEmpty() }
        val safeParentSlug = ch.parentSlug?.trim()?.takeIf { it.isNotEmpty() }

        return ch.copy(
            name = safeName,
            slug = safeSlug,
            mode = safeMode,
            style = safeStyle,
            description = safeDescription,
            bannerUrl = safeBannerUrl,
            bannerCovers = safeBannerCovers,
            parentSlug = safeParentSlug,
            children = safeChildren
        )
    }

    /**
     * Pure-JVM parser for GET /channels/{slug}.
     *
     * Handles both the real backend wrapper {"data": { ..., "children": [...] }} and
     * unwrapped channel objects, sanitizing all non-null fields and nested children.
     */
    fun parseChannelDetailResponse(rawJson: String, gson: Gson = Gson()): RadioChannel {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) {
            throw JsonParseException("Empty response body for channel detail")
        }

        val root = try {
            JsonParser.parseString(trimmed)
        } catch (e: Exception) {
            throw JsonSyntaxException("Malformed JSON for channel detail: ${e.message}", e)
        }

        if (!root.isJsonObject) {
            throw JsonParseException("Expected JSON object at root for channel detail")
        }

        val rootObj: JsonObject = root.asJsonObject
        val payloadObj = if (rootObj.has(EXPECTED_ARRAY_KEY) && rootObj.get(EXPECTED_ARRAY_KEY).isJsonObject) {
            rootObj.getAsJsonObject(EXPECTED_ARRAY_KEY)
        } else {
            rootObj
        }

        val nestedChannelObj = if (payloadObj.has("channel") && payloadObj.get("channel").isJsonObject) {
            payloadObj.getAsJsonObject("channel")
        } else {
            payloadObj
        }

        val parsed = gson.fromJson(nestedChannelObj, RadioChannel::class.java)
            ?: throw JsonParseException("Unable to deserialize channel detail")
        val sanitized = sanitizeChannel(parsed)

        val childrenFromPayload = if (
            sanitized.children.isEmpty() &&
            payloadObj.has("children") &&
            payloadObj.get("children").isJsonArray
        ) {
            val arr = payloadObj.getAsJsonArray("children")
            val list = ArrayList<RadioChannel>(arr.size())
            for (i in 0 until arr.size()) {
                val elem = arr.get(i)
                if (elem == null || !elem.isJsonObject) continue
                val child = gson.fromJson(elem, RadioChannel::class.java) ?: continue
                val clean = sanitizeChannel(child)
                if (clean.slug.isNotBlank() && clean.name.isNotBlank()) {
                    list.add(clean)
                }
            }
            list
        } else {
            sanitized.children
        }

        return sanitized.copy(children = childrenFromPayload)
    }

    /**
     * Combines sub-playlists returned by /channels/{slug} with any matching entries from
     * the already-loaded playlists catalog so parent hubs stay populated even on flaky networks.
     */
    fun mergeChildPlaylists(
        parentId: Int?,
        parentSlug: String?,
        apiChildren: List<RadioChannel>,
        allPlaylists: List<RadioChannel>
    ): List<RadioChannel> {
        val normSlug = parentSlug?.trim()?.lowercase().orEmpty()
        val seenKeys = LinkedHashSet<String>()
        val result = ArrayList<RadioChannel>()

        fun addIfNew(ch: RadioChannel) {
            if (ch.slug.isBlank() && ch.id == 0) return
            if (parentId != null && parentId > 0 && ch.id == parentId) return
            if (normSlug.isNotEmpty() && ch.slug.trim().lowercase() == normSlug) return
            val key = if (ch.id > 0) "id:${ch.id}" else "slug:${ch.slug.trim().lowercase()}"
            if (seenKeys.add(key)) {
                result.add(ch)
            }
        }

        apiChildren.forEach(::addIfNew)
        allPlaylists.forEach { candidate ->
            val matchesId = parentId != null && parentId > 0 && candidate.parentId == parentId
            val matchesSlug = normSlug.isNotEmpty() && candidate.parentSlug?.trim()?.lowercase() == normSlug
            if (matchesId || matchesSlug) {
                addIfNew(candidate)
            }
        }
        return result
    }

    fun formatDiagnosticLog(
        operation: String,
        screen: String,
        error: Throwable? = null,
        httpCode: Int? = null,
        contentType: String? = null,
        extra: String? = null
    ): String = buildString {
        append("op=").append(operation)
        append(" screen=").append(screen)
        if (httpCode != null) append(" httpCode=").append(httpCode)
        if (!contentType.isNullOrBlank()) append(" contentType=").append(contentType)
        if (!extra.isNullOrBlank()) append(" detail=").append(extra)
        if (error != null) {
            append(" ex=").append(error.javaClass.name)
            append(" msg=").append(error.message.orEmpty())
        }
    }
}
