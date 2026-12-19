package com.radiosali.app.domain.util

import com.radiosali.app.domain.model.LyricLine
import kotlin.math.max

object LyricsParser {
    private val OFFSET_REGEX = Regex("^\\[offset:\\s*([+-]?\\d+)\\s*]$", RegexOption.IGNORE_CASE)
    private val META_REGEX = Regex("^\\[(ti|ar|al|au|by|length|re|ve|offset):", RegexOption.IGNORE_CASE)
    private val TIME_REGEX = Regex("\\[\\s*(?:(\\d{1,2}):)?(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?\\s*]")
    private val INLINE_WORD_TAG = Regex("<\\s*\\d{1,3}:\\d{2}(?:[.:]\\d{1,3})?\\s*>")

    fun parseLrcLyrics(raw: String?): List<LyricLine> {
        if (raw.isNullOrBlank()) return emptyList()
        val normalized = raw.replace("\\r\\n", "\n").replace("\\n", "\n")
        val lines = normalized.split(Regex("\\r?\\n"))

        var offsetSeconds = 0.0
        for (line in lines) {
            val m = OFFSET_REGEX.matchEntire(line.trim())
            if (m != null) {
                offsetSeconds = (m.groupValues[1].toIntOrNull() ?: 0) / 1000.0
                break
            }
        }

        val parsed = mutableListOf<LyricLine>()
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.isEmpty() || META_REGEX.containsMatchIn(trimmed)) continue

            val timestamps = mutableListOf<Double>()
            TIME_REGEX.findAll(line).forEach { match ->
                val hours = match.groupValues[1].toIntOrNull() ?: 0
                val minutes = match.groupValues[2].toIntOrNull() ?: 0
                val seconds = match.groupValues[3].toIntOrNull() ?: 0
                val msRaw = match.groupValues[4].ifEmpty { "0" }
                val ms = msRaw.padEnd(3, '0').take(3).toIntOrNull() ?: 0
                val t = max(0.0, hours * 3600.0 + minutes * 60.0 + seconds + ms / 1000.0 + offsetSeconds)
                timestamps.add(t)
            }

            val text = line
                .replace(TIME_REGEX, "")
                .replace(INLINE_WORD_TAG, "")
                .trim()

            if (text.isEmpty()) continue

            if (timestamps.isNotEmpty()) {
                timestamps.forEach { t -> parsed.add(LyricLine(t, text)) }
            } else {
                parsed.add(LyricLine(-1.0, text))
            }
        }

        return parsed.sortedBy { it.timeSeconds }
    }

    fun hasTimedLyrics(lines: List<LyricLine>): Boolean = lines.any { it.timeSeconds >= 0.0 }

    fun activeLineIndex(lines: List<LyricLine>, currentTimeSec: Double): Int {
        if (!hasTimedLyrics(lines)) return -1
        var idx = -1
        for (i in lines.indices) {
            if (lines[i].timeSeconds >= 0.0 && lines[i].timeSeconds <= currentTimeSec + 0.15) {
                idx = i
            } else if (lines[i].timeSeconds > currentTimeSec + 0.15) {
                break
            }
        }
        return idx
    }

    fun formatDuration(seconds: Int?): String {
        if (seconds == null || seconds < 0) return "00:00"
        val hrs = seconds / 3600
        val mins = (seconds % 3600) / 60
        val secs = seconds % 60
        return if (hrs > 0) {
            "%d:%02d:%02d".format(hrs, mins, secs)
        } else {
            "%02d:%02d".format(mins, secs)
        }
    }

    fun formatPersianCount(value: Int): String {
        val digits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
        val formatted = "%,d".format(value).replace(',', '٬')
        return buildString {
            for (ch in formatted) {
                append(if (ch in '0'..'9') digits[ch - '0'] else ch)
            }
        }
    }

    private val RTL_SCRIPT_REGEX = Regex("[\\u0600-\\u06FF\\u0750-\\u077F\\u08A0-\\u08FF\\uFB50-\\uFDFF\\uFE70-\\uFEFF]")
    private val LATIN_SCRIPT_REGEX = Regex("[A-Za-z\\u00C0-\\u024F\\u1E00-\\u1EFF]")

    fun isLtrText(text: String?): Boolean {
        if (text.isNullOrBlank()) return false
        val rtlCount = RTL_SCRIPT_REGEX.findAll(text).count()
        val latinCount = LATIN_SCRIPT_REGEX.findAll(text).count()
        return latinCount > 0 && latinCount >= rtlCount
    }

    fun isLtrPlayables(items: List<com.radiosali.app.domain.model.PlayableItem>): Boolean {
        if (items.isEmpty()) return false
        val sample = items.take(30)
        val ltrCount = sample.count { isLtrText("${it.title} ${it.artist}") }
        return ltrCount * 2 >= sample.size
    }
}

