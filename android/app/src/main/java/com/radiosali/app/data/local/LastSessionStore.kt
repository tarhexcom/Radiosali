package com.radiosali.app.data.local

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.google.gson.Gson
import com.radiosali.app.domain.model.PlayableItem
import com.radiosali.app.domain.model.PlayableKind
import com.radiosali.app.domain.model.sanitizeOrNull
import java.io.File

@Keep
data class SavedPlaybackSession(
    val currentItem: PlayableItem,
    val queue: List<PlayableItem> = emptyList(),
    val currentIndex: Int = 0
)

class LastSessionStore(context: Context) {
    private val file = File(context.applicationContext.filesDir, FILE_NAME)
    private val gson = Gson()

    @Suppress("UNCHECKED_CAST")
    fun load(): SavedPlaybackSession? {
        return try {
            if (!file.exists() || file.length() == 0L) return null
            val raw = file.readText(Charsets.UTF_8)
            if (raw.isBlank()) {
                file.delete()
                return null
            }
            val parsed = gson.fromJson(raw, SavedPlaybackSession::class.java) ?: run {
                file.delete()
                return null
            }
            val safeCurrent = (parsed.currentItem as PlayableItem?).sanitizeOrNull()
            if (safeCurrent == null || safeCurrent.kind == PlayableKind.AD) {
                file.delete()
                return null
            }
            val safeQueue = ((parsed.queue as List<PlayableItem?>?) ?: emptyList())
                .mapNotNull { it.sanitizeOrNull() }
                .filter { it.kind != PlayableKind.AD }
                .distinctBy { it.uid }
                .take(60)
                .ifEmpty { listOf(safeCurrent) }
            val idx = safeQueue.indexOfFirst { it.uid == safeCurrent.uid }.takeIf { it >= 0 } ?: 0
            SavedPlaybackSession(
                currentItem = safeCurrent,
                queue = safeQueue,
                currentIndex = idx
            )
        } catch (t: Throwable) {
            Log.w("RadiosaliSession", "op=last_session_load ex=${t.javaClass.name} msg=${t.message.orEmpty()}")
            runCatching { file.delete() }
            null
        }
    }

    fun save(currentItem: PlayableItem, queue: List<PlayableItem>, currentIndex: Int) {
        val safeCurrent = currentItem.sanitizeOrNull() ?: return
        if (safeCurrent.kind == PlayableKind.AD) return
        try {
            val trimmedQueue = queue
                .mapNotNull { it.sanitizeOrNull() }
                .filter { it.kind != PlayableKind.AD }
                .distinctBy { it.uid }
                .take(60)
            val safeQueue = trimmedQueue.ifEmpty { listOf(safeCurrent) }
            val safeIdx = currentIndex.coerceIn(0, safeQueue.lastIndex)
            val payload = SavedPlaybackSession(
                currentItem = safeCurrent,
                queue = safeQueue,
                currentIndex = safeIdx
            )
            val encoded = gson.toJson(payload)
            val tmpFile = File(file.parentFile, "${file.name}.tmp")
            tmpFile.writeText(encoded, Charsets.UTF_8)
            if (!tmpFile.renameTo(file)) {
                file.writeText(encoded, Charsets.UTF_8)
                tmpFile.delete()
            }
        } catch (t: Throwable) {
            Log.w("RadiosaliSession", "op=last_session_save ex=${t.javaClass.name} msg=${t.message.orEmpty()}")
        }
    }

    companion object {
        private const val FILE_NAME = "last_session_v1.json"
    }
}
