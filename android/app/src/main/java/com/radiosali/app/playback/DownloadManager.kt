package com.radiosali.app.playback

import android.content.Context
import com.google.gson.Gson
import com.radiosali.app.data.local.DownloadEntity
import com.radiosali.app.data.local.LibraryDao
import com.radiosali.app.data.remote.NetworkModule
import com.radiosali.app.domain.model.OfflineDownloadUi
import com.radiosali.app.domain.model.PlayableItem
import com.radiosali.app.domain.model.PlayableKind
import com.radiosali.app.domain.model.sanitizeOrNull
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import okhttp3.Request
import java.io.File
import java.util.concurrent.ConcurrentHashMap

class DownloadManager(
    context: Context,
    private val dao: LibraryDao
) {
    private val gson = Gson()
    private val offlineDir = File(context.filesDir, "offline_audio").apply { mkdirs() }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()

    val downloads: Flow<List<OfflineDownloadUi>> = dao.observeDownloads().map { list ->
        list.mapNotNull { entity ->
            runCatching {
                val item = gson.fromJson(entity.payloadJson, PlayableItem::class.java).sanitizeOrNull()
                    ?: return@runCatching null
                OfflineDownloadUi(
                    uid = entity.uid,
                    item = item,
                    status = entity.status,
                    progress = entity.progress,
                    localPath = entity.localPath,
                    bytes = entity.bytes,
                    error = entity.error
                )
            }.getOrNull()
        }
    }

    fun getLocalFile(uid: String): File {
        val safeName = uid.replace(Regex("[^a-zA-Z0-9_-]"), "_") + ".mp3"
        return File(offlineDir, safeName)
    }

    suspend fun getCompletedLocalPath(uid: String): String? {
        val entity = dao.getDownload(uid) ?: return null
        if (entity.status != "completed" || entity.localPath.isNullOrBlank()) return null
        val file = File(entity.localPath)
        return if (file.exists() && file.length() > 0L) file.absolutePath else null
    }

    fun download(item: PlayableItem) {
        if (item.kind == PlayableKind.LIVE || item.kind == PlayableKind.AD) return
        if (activeJobs.containsKey(item.uid)) return

        val job = scope.launch {
            val payload = gson.toJson(item)
            val targetFile = getLocalFile(item.uid)
            val urls = buildList {
                if (item.url.isNotBlank()) add(item.url)
                item.directUrl?.takeIf { it.isNotBlank() && it !in this }?.let { add(it) }
                item.mirrors.forEach { if (it.isNotBlank() && it !in this) add(it) }
            }

            dao.upsertDownload(
                DownloadEntity(
                    uid = item.uid,
                    payloadJson = payload,
                    status = "downloading",
                    progress = 5,
                    localPath = null,
                    bytes = 0L,
                    error = null
                )
            )

            var lastError = "خطا در دانلود فایل صوتی"
            for (url in urls) {
                try {
                    val req = Request.Builder().url(url).build()
                    NetworkModule.okHttpClient.newCall(req).execute().use { res ->
                        if (!res.isSuccessful) {
                            lastError = "خطای سرور (${res.code})"
                            return@use
                        }
                        val body = res.body ?: return@use
                        val total = body.contentLength()
                        var copied = 0L
                        var lastPct = 5

                        targetFile.outputStream().use { out ->
                            body.byteStream().use { input ->
                                val buffer = ByteArray(8 * 1024)
                                while (true) {
                                    val read = input.read(buffer)
                                    if (read == -1) break
                                    out.write(buffer, 0, read)
                                    copied += read
                                    val pct = if (total > 0L) {
                                        ((copied * 98) / total).toInt().coerceIn(5, 98)
                                    } else {
                                        (15 + (copied / 80_000L).toInt()).coerceAtMost(90)
                                    }
                                    if (pct - lastPct >= 4) {
                                        lastPct = pct
                                        dao.upsertDownload(
                                            DownloadEntity(
                                                uid = item.uid,
                                                payloadJson = payload,
                                                status = "downloading",
                                                progress = pct,
                                                localPath = null,
                                                bytes = copied,
                                                error = null
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        dao.upsertDownload(
                            DownloadEntity(
                                uid = item.uid,
                                payloadJson = payload,
                                status = "completed",
                                progress = 100,
                                localPath = targetFile.absolutePath,
                                bytes = targetFile.length(),
                                error = null
                            )
                        )
                        activeJobs.remove(item.uid)
                        return@launch
                    }
                } catch (e: Exception) {
                    if (targetFile.exists()) targetFile.delete()
                    lastError = "عدم دسترسی یا قطع شبکه"
                }
            }

            dao.upsertDownload(
                DownloadEntity(
                    uid = item.uid,
                    payloadJson = payload,
                    status = "failed",
                    progress = 0,
                    localPath = null,
                    bytes = 0L,
                    error = lastError
                )
            )
            activeJobs.remove(item.uid)
        }
        activeJobs[item.uid] = job
    }

    fun cancel(uid: String) {
        activeJobs.remove(uid)?.cancel()
        scope.launch {
            getLocalFile(uid).takeIf { it.exists() }?.delete()
            dao.deleteDownload(uid)
        }
    }

    fun remove(uid: String) {
        activeJobs.remove(uid)?.cancel()
        scope.launch {
            getLocalFile(uid).takeIf { it.exists() }?.delete()
            dao.deleteDownload(uid)
        }
    }

    fun clearAll() {
        activeJobs.values.forEach { it.cancel() }
        activeJobs.clear()
        scope.launch {
            offlineDir.listFiles()?.forEach { it.delete() }
            dao.clearDownloads()
        }
    }
}
