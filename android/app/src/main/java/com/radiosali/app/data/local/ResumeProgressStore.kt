package com.radiosali.app.data.local

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.radiosali.app.domain.model.PlayableItem
import com.radiosali.app.domain.model.PlayableKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

data class ResumeEntry(
    val uid: String,
    val item: PlayableItem,
    val positionSeconds: Double,
    val durationSeconds: Double,
    val updatedAt: Long
)

/**
 * Pure-JVM helpers for deciding when a podcast/audiobook position should be persisted or cleared.
 */
object ResumeRules {
    const val MIN_SAVE_SECONDS = 5.0
    const val END_CLEAR_MARGIN_SECONDS = 12.0
    const val MAX_ENTRIES = 16

    fun isTrackable(kind: PlayableKind): Boolean =
        kind == PlayableKind.PODCAST || kind == PlayableKind.AUDIOBOOK

    fun shouldKeepPosition(positionSeconds: Double, durationSeconds: Double): Boolean {
        if (!positionSeconds.isFinite() || positionSeconds < MIN_SAVE_SECONDS) return false
        if (durationSeconds.isFinite() && durationSeconds > 30.0 && positionSeconds >= durationSeconds - END_CLEAR_MARGIN_SECONDS) {
            return false
        }
        return true
    }

    fun formatRemainingLabel(positionSeconds: Double, durationSeconds: Double): String {
        val remSec = (durationSeconds - positionSeconds).coerceAtLeast(0.0).toInt()
        if (durationSeconds <= 0.0 || remSec <= 0) {
            return "ادامه از ${formatShortClock(positionSeconds.toInt())}"
        }
        val remMin = (remSec + 59) / 60
        return if (remMin >= 60) {
            val hrs = remMin / 60
            val mins = remMin % 60
            if (mins > 0) "$hrs ساعت و $mins دقیقه مانده" else "$hrs ساعت مانده"
        } else {
            "$remMin دقیقه مانده"
        }
    }

    private fun formatShortClock(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val hrs = safe / 3600
        val mins = (safe % 3600) / 60
        val secs = safe % 60
        return if (hrs > 0) {
            "%d:%02d:%02d".format(hrs, mins, secs)
        } else {
            "%02d:%02d".format(mins, secs)
        }
    }
}

/**
 * Disk-backed store for podcast & audiobook resume positions.
 */
class ResumeProgressStore(
    context: Context,
    private val gson: Gson = Gson()
) {
    private val storeFile = File(context.filesDir, "resume_progress_v1.json")
    private val map = LinkedHashMap<String, ResumeEntry>()
    private val _entries = MutableStateFlow<List<ResumeEntry>>(emptyList())
    val entries: StateFlow<List<ResumeEntry>> = _entries.asStateFlow()

    init {
        loadFromDisk()
    }

    @Synchronized
    private fun loadFromDisk() {
        runCatching {
            if (!storeFile.exists() || storeFile.length() == 0L) return
            val raw = storeFile.readText(Charsets.UTF_8)
            val arr = gson.fromJson(raw, Array<ResumeEntry>::class.java) ?: return
            map.clear()
            arr.sortedByDescending { it.updatedAt }
                .take(ResumeRules.MAX_ENTRIES)
                .forEach { entry ->
                    if (entry.uid.isNotBlank() && ResumeRules.isTrackable(entry.item.kind)) {
                        map[entry.uid] = entry
                    }
                }
            _entries.value = map.values.sortedByDescending { it.updatedAt }
        }
    }

    @Synchronized
    private fun flushToDisk() {
        runCatching {
            val sorted = map.values.sortedByDescending { it.updatedAt }.take(ResumeRules.MAX_ENTRIES)
            _entries.value = sorted
            val tmpFile = File(storeFile.parentFile, "${storeFile.name}.tmp")
            tmpFile.writeText(gson.toJson(sorted), Charsets.UTF_8)
            if (!tmpFile.renameTo(storeFile)) {
                storeFile.writeText(gson.toJson(sorted), Charsets.UTF_8)
                tmpFile.delete()
            }
        }
    }

    @Synchronized
    fun getPosition(uid: String): Double {
        return map[uid]?.positionSeconds ?: 0.0
    }

    @Synchronized
    fun saveProgress(item: PlayableItem, positionSeconds: Double, durationSeconds: Double) {
        if (!ResumeRules.isTrackable(item.kind)) return
        if (!ResumeRules.shouldKeepPosition(positionSeconds, durationSeconds)) {
            if (durationSeconds > 30.0 && positionSeconds >= durationSeconds - ResumeRules.END_CLEAR_MARGIN_SECONDS) {
                if (map.remove(item.uid) != null) {
                    flushToDisk()
                }
            }
            return
        }
        map[item.uid] = ResumeEntry(
            uid = item.uid,
            item = item,
            positionSeconds = positionSeconds,
            durationSeconds = if (durationSeconds > 0.0) durationSeconds else (item.durationSeconds?.toDouble() ?: 0.0),
            updatedAt = System.currentTimeMillis()
        )
        // Evict oldest entries beyond cap
        if (map.size > ResumeRules.MAX_ENTRIES) {
            val oldestKeys = map.values
                .sortedByDescending { it.updatedAt }
                .drop(ResumeRules.MAX_ENTRIES)
                .map { it.uid }
            oldestKeys.forEach { map.remove(it) }
        }
        flushToDisk()
    }

    @Synchronized
    fun remove(uid: String) {
        if (map.remove(uid) != null) {
            flushToDisk()
        }
    }
}
