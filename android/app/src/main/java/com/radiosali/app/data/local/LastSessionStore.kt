package com.radiosali.app.data.local

import android.content.Context
import android.util.Log
import com.google.gson.Gson
import com.radiosali.app.domain.model.PlayableItem
import com.radiosali.app.domain.model.PlayableKind
import java.io.File

data class SavedPlaybackSession(
    val currentItem: PlayableItem,
    val queue: List<PlayableItem> = emptyList(),
    val currentIndex: Int = 0
)

class LastSessionStore(context: Context) {
    private val file = File(context.applicationContext.filesDir, FILE_NAME)
    private val gson = Gson()

    fun load(): SavedPlaybackSession? {
        return try {
            if (!file.exists()) return null
            val raw = file.readText(Charsets.UTF_8)
            if (raw.isBlank()) return null
            val parsed = gson.fromJson(raw, SavedPlaybackSession::class.java) ?: return null
            if (parsed.currentItem.uid.isBlank() || parsed.currentItem.kind == PlayableKind.AD) return null
            val safeQueue = parsed.queue
                .filter { it.uid.isNotBlank() && it.kind != PlayableKind.AD }
                .take(60)
                .ifEmpty { listOf(parsed.currentItem) }
            val idx = safeQueue.indexOfFirst { it.uid == parsed.currentItem.uid }.takeIf { it >= 0 } ?: 0
            SavedPlaybackSession(
                currentItem = parsed.currentItem,
                queue = safeQueue,
                currentIndex = idx
            )
        } catch (e: Exception) {
            Log.w("RadiosaliSession", "op=last_session_load ex=${e.javaClass.name} msg=${e.message.orEmpty()}")
            null
        }
    }

    fun save(currentItem: PlayableItem, queue: List<PlayableItem>, currentIndex: Int) {
        if (currentItem.uid.isBlank() || currentItem.kind == PlayableKind.AD) return
        try {
            val trimmedQueue = queue.filter { it.uid.isNotBlank() && it.kind != PlayableKind.AD }.take(60)
            val safeQueue = trimmedQueue.ifEmpty { listOf(currentItem) }
            val safeIdx = currentIndex.coerceIn(0, safeQueue.lastIndex)
            val payload = SavedPlaybackSession(
                currentItem = currentItem,
                queue = safeQueue,
                currentIndex = safeIdx
            )
            file.writeText(gson.toJson(payload), Charsets.UTF_8)
        } catch (e: Exception) {
            Log.w("RadiosaliSession", "op=last_session_save ex=${e.javaClass.name} msg=${e.message.orEmpty()}")
        }
    }

    companion object {
        private const val FILE_NAME = "last_session_v1.json"
    }
}
