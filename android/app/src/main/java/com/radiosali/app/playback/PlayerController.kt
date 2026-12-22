package com.radiosali.app.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.gson.Gson
import com.radiosali.app.data.local.LastSessionStore
import com.radiosali.app.data.local.LibraryDao
import com.radiosali.app.data.local.RecentEntity
import com.radiosali.app.data.local.ResumeEntry
import com.radiosali.app.data.local.ResumeProgressStore
import com.radiosali.app.data.local.ResumeRules
import com.radiosali.app.data.remote.NetworkModule
import com.radiosali.app.data.remote.toLivePlayable
import com.radiosali.app.data.remote.toPlayable
import com.radiosali.app.domain.model.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.guava.await
import java.io.File

enum class RepeatModeState { OFF, ALL, ONE }

data class PlayerUiState(
    val currentItem: PlayableItem? = null,
    val queue: List<PlayableItem> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isReconnecting: Boolean = false,
    val currentTimeSeconds: Double = 0.0,
    val durationSeconds: Double = 0.0,
    val shuffle: Boolean = false,
    val repeatMode: RepeatModeState = RepeatModeState.OFF,
    val playbackSpeed: Float = 1f,
    val sleepSecondsLeft: Int? = null,
    val sleepAtEndOfTrack: Boolean = false,
    val lyricsLoading: Boolean = false,
    val errorMessage: String? = null,
    val streamNotice: String? = null,
    val deadStreamIds: Set<String> = emptySet(),
    val isNowPlayingOpen: Boolean = false,
    val isAdFree: Boolean = false
) {
    val isAdLocked: Boolean get() = currentItem?.kind == PlayableKind.AD
}

class PlayerController(
    private val context: Context,
    private val dao: LibraryDao,
    private val downloadManager: DownloadManager,
    private val resumeStore: ResumeProgressStore = ResumeProgressStore(context),
    private val lastSessionStore: LastSessionStore = LastSessionStore(context),
    private val isAdFreeProvider: () -> Boolean = { false }
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val gson = Gson()
    private val api = NetworkModule.api

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()
    val resumeEntries: StateFlow<List<ResumeEntry>> = resumeStore.entries

    private var controller: MediaController? = null
    private var defaultPolicySlug: String = ""
    private var adPolicy: CentralAdPolicy? = null
    private var musicTracksCompleted = 0
    private var adBreakInFlight = false
    private var lastAdAtMs = 0L
    private val preRollDoneSlugs = mutableSetOf<String>()
    private val sentQuartiles = mutableSetOf<Int>()

    private var candidateUrls: List<String> = emptyList()
    private var candidateIdx = 0
    private var pendingAfterAd: PendingAfterAd? = null
    private var reconnectAttempt = 0
    private var autoSkipCount = 0
    private var playGeneration = 0L
    private var pendingResumeSeekSec: Double = 0.0
    private var lastResumeSaveMs: Long = 0L
    private val deadStreamTimestamps = mutableMapOf<String, Long>()

    private var tickerJob: Job? = null
    private var livePollJob: Job? = null
    private var liveBreakJob: Job? = null
    private var adWatchdogJob: Job? = null
    private var sleepJob: Job? = null
    private var reconnectJob: Job? = null
    private var noticeJob: Job? = null

    private companion object {
        const val DEAD_STREAM_TTL_MS = 30L * 60L * 1000L
        const val MAX_LIVE_RECONNECTS = 2
        const val MAX_INTL_AUTO_SKIPS = 5
    }

    private sealed interface PendingAfterAd {
        data class Direct(val item: PlayableItem) : PendingAfterAd
        data class QueueIndex(val index: Int) : PendingAfterAd
        data class Live(val item: PlayableItem) : PendingAfterAd
    }

    init {
        runCatching { lastSessionStore.load() }.getOrNull()?.let { saved ->
            _state.value = _state.value.copy(
                currentItem = saved.currentItem,
                queue = saved.queue,
                currentIndex = saved.currentIndex,
                durationSeconds = if (saved.currentItem.kind == PlayableKind.LIVE) 0.0 else (saved.currentItem.durationSeconds ?: 0).toDouble()
            )
        }
        connectService()
    }

    fun setAdFree(adFree: Boolean) {
        if (_state.value.isAdFree != adFree) {
            _state.value = _state.value.copy(isAdFree = adFree)
        }
        if (adFree) {
            liveBreakJob?.cancel()
            liveBreakJob = null
        }
    }

    private fun persistSessionSnapshot() {
        val snap = _state.value
        val cur = snap.currentItem ?: return
        if (cur.kind == PlayableKind.AD) return
        val q = snap.queue
        val idx = snap.currentIndex
        scope.launch(Dispatchers.IO) {
            lastSessionStore.save(cur, q, idx)
        }
    }

    private fun connectService() {
        scope.launch {
            try {
                val token = SessionToken(context, ComponentName(context, RadiosaliMediaService::class.java))
                val mc = MediaController.Builder(context, token).buildAsync().await()
                controller = mc
                mc.addListener(playerListener)
                startTicker()
            } catch (e: Exception) {
                Log.e("RadiosaliLive", "op=player_connect_service ex=${e.javaClass.name} msg=${e.message.orEmpty()}", e)
                // Retry automatically on next play call
            }
        }
    }

    private suspend fun ensureController(): MediaController? {
        controller?.let { return it }
        return try {
            val token = SessionToken(context, ComponentName(context, RadiosaliMediaService::class.java))
            MediaController.Builder(context, token).buildAsync().await().also {
                controller = it
                it.addListener(playerListener)
                startTicker()
            }
        } catch (e: Exception) {
            Log.e("RadiosaliLive", "op=player_ensure_controller ex=${e.javaClass.name} msg=${e.message.orEmpty()}", e)
            null
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (!isPlaying) {
                val cur = _state.value.currentItem
                val mc = controller
                if (cur != null && mc != null && ResumeRules.isTrackable(cur.kind)) {
                    val posSec = mc.currentPosition / 1000.0
                    val durSec = if (mc.duration > 0L) mc.duration / 1000.0 else _state.value.durationSeconds
                    scope.launch(Dispatchers.IO) {
                        resumeStore.saveProgress(cur, posSec, durSec)
                    }
                }
            }
            _state.value = _state.value.copy(isPlaying = isPlaying)
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            when (playbackState) {
                Player.STATE_BUFFERING -> _state.value = _state.value.copy(isBuffering = true)
                Player.STATE_READY -> {
                    val durMs = controller?.duration ?: 0L
                    val curItem = _state.value.currentItem
                    if (pendingResumeSeekSec >= ResumeRules.MIN_SAVE_SECONDS && curItem != null && ResumeRules.isTrackable(curItem.kind)) {
                        val targetSec = if (durMs > 15_000L) {
                            minOf(pendingResumeSeekSec, (durMs / 1000.0) - ResumeRules.END_CLEAR_MARGIN_SECONDS).coerceAtLeast(0.0)
                        } else {
                            pendingResumeSeekSec
                        }
                        pendingResumeSeekSec = 0.0
                        if (targetSec >= ResumeRules.MIN_SAVE_SECONDS) {
                            controller?.seekTo((targetSec * 1000.0).toLong())
                            _state.value = _state.value.copy(currentTimeSeconds = targetSec)
                        }
                    } else {
                        pendingResumeSeekSec = 0.0
                    }
                    reconnectAttempt = 0
                    autoSkipCount = 0
                    curItem?.uid?.let { markStreamHealthy(it) }
                    _state.value = _state.value.copy(
                        isBuffering = false,
                        isReconnecting = false,
                        durationSeconds = if (durMs > 0L && curItem?.kind != PlayableKind.LIVE) durMs / 1000.0 else _state.value.durationSeconds,
                        errorMessage = null
                    )
                }
                Player.STATE_ENDED -> onPlaybackEnded()
                else -> {}
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val curItem = _state.value.currentItem
            Log.e(
                "RadiosaliLive",
                "op=player_error code=${error.errorCodeName} candidate=${candidateIdx}/${candidateUrls.size} kind=${curItem?.kind} msg=${error.message.orEmpty()}",
                error
            )
            val nextIdx = candidateIdx + 1
            if (nextIdx < candidateUrls.size) {
                candidateIdx = nextIdx
                curItem?.let { playUrlDirect(it, candidateUrls[nextIdx]) }
            } else if (curItem?.kind == PlayableKind.AD) {
                resumePendingAfterAd()
            } else if (curItem != null) {
                handleStreamFailure(curItem, "امکان پخش این استریم در حال حاضر وجود ندارد.")
            } else {
                _state.value = _state.value.copy(
                    isBuffering = false,
                    isReconnecting = false,
                    isPlaying = false,
                    errorMessage = "امکان پخش این استریم در حال حاضر وجود ندارد."
                )
            }
        }
    }

    private fun pruneDeadStreams(nowMs: Long = System.currentTimeMillis()) {
        val it = deadStreamTimestamps.iterator()
        while (it.hasNext()) {
            if (nowMs - it.next().value >= DEAD_STREAM_TTL_MS) it.remove()
        }
    }

    private fun markStreamDead(uid: String) {
        if (!uid.startsWith("intl:")) return
        val now = System.currentTimeMillis()
        pruneDeadStreams(now)
        deadStreamTimestamps[uid] = now
        _state.value = _state.value.copy(deadStreamIds = deadStreamTimestamps.keys.toSet())
    }

    private fun markStreamHealthy(uid: String) {
        if (deadStreamTimestamps.remove(uid) != null) {
            _state.value = _state.value.copy(deadStreamIds = deadStreamTimestamps.keys.toSet())
        }
    }

    private fun showStreamNotice(message: String, durationMs: Long = 4500L) {
        noticeJob?.cancel()
        _state.value = _state.value.copy(streamNotice = message)
        if (durationMs > 0L) {
            noticeJob = scope.launch {
                delay(durationMs)
                _state.value = _state.value.copy(streamNotice = null)
            }
        }
    }

    private fun handleStreamFailure(item: PlayableItem, reason: String) {
        reconnectJob?.cancel()
        if (item.kind == PlayableKind.AD) {
            resumePendingAfterAd()
            return
        }

        if (item.uid.startsWith("intl:")) {
            markStreamDead(item.uid)
            val q = _state.value.queue
            val curIdx = _state.value.currentIndex
            if (q.size > 1 && autoSkipCount < MAX_INTL_AUTO_SKIPS) {
                val now = System.currentTimeMillis()
                pruneDeadStreams(now)
                var nextIdx = -1
                for (step in 1 until q.size) {
                    val idx = (curIdx + step) % q.size
                    val cand = q[idx]
                    if (!cand.uid.startsWith("intl:")) continue
                    if (deadStreamTimestamps.containsKey(cand.uid)) continue
                    nextIdx = idx
                    break
                }
                if (nextIdx >= 0) {
                    val nextStation = q[nextIdx]
                    autoSkipCount++
                    _state.value = _state.value.copy(
                        isReconnecting = true,
                        isBuffering = true,
                        errorMessage = null
                    )
                    showStreamNotice("استریم «${item.title}» در دسترس نبود؛ اتصال به ایستگاه بعدی...", 4500L)
                    val gen = playGeneration
                    reconnectJob = scope.launch {
                        delay(600L)
                        if (playGeneration != gen) return@launch
                        _state.value = _state.value.copy(currentIndex = nextIdx)
                        startItemPlayback(nextStation, keepAutoSkip = true)
                    }
                    return
                }
            }
            _state.value = _state.value.copy(
                isReconnecting = false,
                isBuffering = false,
                isPlaying = false,
                errorMessage = reason
            )
            return
        }

        if (item.kind == PlayableKind.LIVE && reconnectAttempt < MAX_LIVE_RECONNECTS) {
            reconnectAttempt++
            val attempt = reconnectAttempt
            val delayMs = if (attempt == 1) 1500L else 3000L
            _state.value = _state.value.copy(
                isReconnecting = true,
                isBuffering = true,
                errorMessage = null
            )
            showStreamNotice("ارتباط قطع شد؛ تلاش مجدد برای اتصال ($attempt از $MAX_LIVE_RECONNECTS)...", delayMs + 1500L)
            val gen = playGeneration
            reconnectJob = scope.launch {
                delay(delayMs)
                if (playGeneration != gen) return@launch
                startItemPlayback(item, isReconnect = true)
            }
            return
        }

        _state.value = _state.value.copy(
            isReconnecting = false,
            isBuffering = false,
            isPlaying = false,
            errorMessage = reason
        )
    }

    fun setDefaultPolicySlug(slug: String) {
        if (slug.isBlank() || defaultPolicySlug == slug) return
        defaultPolicySlug = slug
        scope.launch {
            runCatching { api.getChannelNow(slug).ads }.getOrNull()?.let { adPolicy = it }
        }
    }

    fun setNowPlayingOpen(open: Boolean) {
        _state.value = _state.value.copy(isNowPlayingOpen = open)
    }

    fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }

    fun clearStreamNotice() {
        noticeJob?.cancel()
        _state.value = _state.value.copy(streamNotice = null)
    }

    fun retryCurrent() {
        val item = _state.value.currentItem ?: return
        reconnectJob?.cancel()
        noticeJob?.cancel()
        reconnectAttempt = 0
        autoSkipCount = 0
        _state.value = _state.value.copy(errorMessage = null, streamNotice = null)
        startItemPlayback(item)
    }

    /**
     * Synchronizes UI state, queue, recent history, and resume snapshot when playback is
     * initiated externally (for example, directly from Android Auto).
     */
    fun syncExternalSelection(item: PlayableItem, newQueue: List<PlayableItem> = listOf(item)) {
        val cleanQueue = if (newQueue.isNotEmpty()) newQueue else listOf(item)
        val idx = cleanQueue.indexOfFirst { it.uid == item.uid }.takeIf { it >= 0 } ?: 0
        cancelAdTimers()
        reconnectJob?.cancel()
        reconnectAttempt = 0
        autoSkipCount = 0

        _state.value = _state.value.copy(
            currentItem = item,
            queue = cleanQueue,
            currentIndex = idx,
            isBuffering = true,
            isReconnecting = false,
            currentTimeSeconds = 0.0,
            durationSeconds = if (item.kind == PlayableKind.LIVE) 0.0 else (item.durationSeconds ?: 0).toDouble(),
            errorMessage = null
        )

        if (item.kind != PlayableKind.AD) {
            persistSessionSnapshot()
            scope.launch(Dispatchers.IO) {
                runCatching {
                    dao.insertRecent(RecentEntity(uid = item.uid, payloadJson = gson.toJson(item)))
                }
            }
        }
    }

    fun playShuffled(items: List<PlayableItem>) {
        val clean = items.filter { it.uid.isNotBlank() && it.kind != PlayableKind.AD }
        if (clean.isEmpty()) return
        val shuffled = clean.shuffled()
        _state.value = _state.value.copy(shuffle = true)
        playItem(shuffled.first(), shuffled)
    }

    fun playItem(item: PlayableItem, newQueue: List<PlayableItem>? = null) {
        if (_state.value.isAdLocked) return
        cancelAdTimers()

        val updatedQueue: List<PlayableItem>
        val targetIndex: Int
        if (!newQueue.isNullOrEmpty()) {
            val idx = newQueue.indexOfFirst { it.uid == item.uid }
            if (idx >= 0) {
                updatedQueue = newQueue
                targetIndex = idx
            } else {
                updatedQueue = listOf(item) + newQueue
                targetIndex = 0
            }
        } else {
            val existing = _state.value.queue.indexOfFirst { it.uid == item.uid }
            if (existing >= 0) {
                updatedQueue = _state.value.queue
                targetIndex = existing
            } else {
                updatedQueue = listOf(item)
                targetIndex = 0
            }
        }

        _state.value = _state.value.copy(queue = updatedQueue, currentIndex = targetIndex)

        if (item.kind == PlayableKind.AD) {
            startItemPlayback(item)
            return
        }

        if (item.kind == PlayableKind.LIVE) {
            val liveSlug = item.channelSlug?.takeIf { it.isNotBlank() } ?: defaultPolicySlug.ifBlank { "pop" }
            scope.launch {
                tryInsertAdBreakThen(
                    slug = liveSlug,
                    pending = PendingAfterAd.Live(item),
                    forcePreRoll = true,
                    alwaysLiveVoleh = true
                ) {
                    startItemPlayback(item)
                }
            }
            return
        }

        val slug = item.channelSlug ?: defaultPolicySlug
        val hadPrevious = _state.value.currentItem != null
        if (hadPrevious) bumpAdCounters()

        scope.launch {
            tryInsertAdBreakThen(
                slug = slug,
                pending = PendingAfterAd.Direct(item),
                forcePreRoll = !hadPrevious
            ) {
                startItemPlayback(item)
            }
        }
    }

    fun playLiveChannel(channel: RadioChannel) {
        cancelAdTimers()
        _state.value = _state.value.copy(isBuffering = true, errorMessage = null)

        scope.launch {
            try {
                val now = api.getChannelNow(channel.slug)
                now.ads?.let { adPolicy = it }
                val playable = now.toLivePlayable(channel)
                    ?: throw IllegalStateException("استریم زنده در دسترس نیست.")

                _state.value = _state.value.copy(queue = listOf(playable), currentIndex = 0)
                tryInsertAdBreakThen(
                    slug = channel.slug,
                    pending = PendingAfterAd.Live(playable),
                    forcePreRoll = true,
                    alwaysLiveVoleh = true
                ) {
                    startItemPlayback(playable)
                }
            } catch (e: Exception) {
                Log.e(
                    "RadiosaliLive",
                    "op=play_live_channel slug=${channel.slug} ex=${e.javaClass.name} msg=${e.message.orEmpty()}",
                    e
                )
                _state.value = _state.value.copy(
                    isBuffering = false,
                    isPlaying = false,
                    errorMessage = "امکان اتصال به کانال زنده وجود ندارد."
                )
            }
        }
    }

    private fun startItemPlayback(
        item: PlayableItem,
        isReconnect: Boolean = false,
        keepAutoSkip: Boolean = false
    ) {
        playGeneration++
        reconnectJob?.cancel()
        if (!isReconnect) {
            reconnectAttempt = 0
        }
        if (!keepAutoSkip) {
            autoSkipCount = 0
        }
        sentQuartiles.clear()
        cancelAdTimers()

        val savedResume = if (ResumeRules.isTrackable(item.kind)) resumeStore.getPosition(item.uid) else 0.0
        pendingResumeSeekSec = if (savedResume >= ResumeRules.MIN_SAVE_SECONDS) savedResume else 0.0
        lastResumeSaveMs = 0L

        _state.value = _state.value.copy(
            currentItem = item,
            isBuffering = true,
            isReconnecting = isReconnect,
            currentTimeSeconds = pendingResumeSeekSec,
            durationSeconds = if (item.kind == PlayableKind.LIVE) 0.0 else (item.durationSeconds ?: 0).toDouble(),
            errorMessage = null
        )

        if (item.kind != PlayableKind.AD) {
            persistSessionSnapshot()
            scope.launch(Dispatchers.IO) {
                dao.insertRecent(RecentEntity(uid = item.uid, payloadJson = gson.toJson(item)))
            }
        }

        if (item.kind == PlayableKind.TRACK && item.lyrics.isNullOrBlank()) {
            fetchMissingLyrics(item)
        }

        scope.launch {
            val remoteUrls = buildCandidateUrls(item)
            val localPath = if (item.kind != PlayableKind.LIVE && item.kind != PlayableKind.AD) {
                downloadManager.getCompletedLocalPath(item.uid)
            } else null

            candidateUrls = buildList {
                if (localPath != null) add(Uri.fromFile(File(localPath)).toString())
                addAll(remoteUrls)
            }
            candidateIdx = 0

            if (candidateUrls.isEmpty()) {
                handleStreamFailure(item, "لینک پخش صوتی یافت نشد.")
                return@launch
            }

            playUrlDirect(item, candidateUrls[0])
            scheduleLiveAndAdWatchdogs(item)
        }
    }

    private fun buildMediaMetadata(item: PlayableItem): MediaMetadata {
        val displayArtist = when (item.kind) {
            PlayableKind.PODCAST, PlayableKind.AUDIOBOOK ->
                item.channelName?.takeIf { it.isNotBlank() }
                    ?: item.subtitle?.takeIf { it.isNotBlank() }
                    ?: item.artist
            else -> item.artist
        }
        val albumLabel = item.channelName
            ?.takeIf { it.isNotBlank() }
            ?.let { "$it · radiosali" }
            ?: "radiosali"
        val mediaType = when (item.kind) {
            PlayableKind.PODCAST -> MediaMetadata.MEDIA_TYPE_PODCAST_EPISODE
            PlayableKind.AUDIOBOOK -> MediaMetadata.MEDIA_TYPE_AUDIO_BOOK_CHAPTER
            PlayableKind.LIVE -> MediaMetadata.MEDIA_TYPE_RADIO_STATION
            else -> MediaMetadata.MEDIA_TYPE_MUSIC
        }

        return MediaMetadata.Builder()
            .setTitle(item.title)
            .setDisplayTitle(item.title)
            .setArtist(displayArtist)
            .setSubtitle("$displayArtist · radiosali")
            .setAlbumTitle(albumLabel)
            .setAlbumArtist("radiosali")
            .setDescription("radiosali")
            .setArtworkUri(item.coverUrl?.takeIf { it.isNotBlank() }?.let(Uri::parse))
            .setMediaType(mediaType)
            .setIsPlayable(true)
            .setIsBrowsable(false)
            .build()
    }

    private fun playUrlDirect(item: PlayableItem, url: String) {
        scope.launch {
            val mc = ensureController() ?: return@launch
            val metadata = buildMediaMetadata(item)

            val mediaItem = MediaItem.Builder()
                .setMediaId(item.uid)
                .setUri(url)
                .setMediaMetadata(metadata)
                .build()

            mc.setMediaItem(mediaItem)
            mc.setPlaylistMetadata(metadata)
            mc.setPlaybackSpeed(if (item.kind == PlayableKind.LIVE) 1f else _state.value.playbackSpeed)
            mc.prepare()
            mc.play()
        }
    }

    private fun buildCandidateUrls(item: PlayableItem): List<String> = buildList {
        if (item.kind == PlayableKind.LIVE) {
            item.directUrl?.takeIf { it.isNotBlank() }?.let { add(it) }
            if (item.url.isNotBlank() && item.url !in this) add(item.url)
        } else {
            if (item.url.isNotBlank()) add(item.url)
            item.directUrl?.takeIf { it.isNotBlank() && it !in this }?.let { add(it) }
        }
        item.mirrors.forEach { if (it.isNotBlank() && it !in this) add(it) }
    }

    private fun scheduleLiveAndAdWatchdogs(item: PlayableItem) {
        livePollJob?.cancel()
        if (item.kind == PlayableKind.LIVE && !item.channelSlug.isNullOrBlank()) {
            val slug = item.channelSlug
            livePollJob = scope.launch {
                while (isActive) {
                    delay(25_000L)
                    runCatching { api.getChannelNow(slug) }.getOrNull()?.let { res ->
                        res.item?.meta?.let { meta ->
                            val cur = _state.value.currentItem ?: return@let
                            if (cur.channelSlug == slug) {
                                val updated = cur.copy(
                                    title = meta.nowPlayingTitle?.takeIf { it.isNotBlank() } ?: cur.title,
                                    artist = meta.nowPlayingArtist?.takeIf { it.isNotBlank() } ?: cur.artist,
                                    coverUrl = meta.coverUrl?.takeIf { it.isNotBlank() } ?: cur.coverUrl
                                )
                                val changed = updated.title != cur.title ||
                                    updated.artist != cur.artist ||
                                    updated.coverUrl != cur.coverUrl
                                _state.value = _state.value.copy(currentItem = updated)
                                if (changed) {
                                    controller?.setPlaylistMetadata(buildMediaMetadata(updated))
                                }
                            }
                        }
                    }
                }
            }
        }

        if (item.kind == PlayableKind.AD) {
            adWatchdogJob = scope.launch {
                delay(90_000L)
                if (_state.value.currentItem?.kind == PlayableKind.AD) {
                    resumePendingAfterAd()
                }
            }
        } else if (item.kind == PlayableKind.LIVE && !item.channelSlug.isNullOrBlank()) {
            val mins = adPolicy?.liveBreakMinutes ?: 0
            if (!isAdFreeProvider() && !_state.value.isAdFree && adPolicy?.enabled == true && adPolicy?.adsDisabled != true && mins > 0) {
                val slug = item.channelSlug
                liveBreakJob = scope.launch {
                    delay(mins * 60_000L)
                    tryInsertAdBreakThen(slug, PendingAfterAd.Live(item), forcePreRoll = false) {}
                }
            }
        }
    }

    private fun onPlaybackEnded() {
        val item = _state.value.currentItem ?: return
        if (item.kind == PlayableKind.AD) {
            reportAdComplete(item.telemetryToken)
            markAdPlayed()
            // Never chain a second ad (voleh + commercial) back-to-back; always resume pending content
            resumePendingAfterAd()
            return
        }

        if (item.kind == PlayableKind.LIVE) {
            startItemPlayback(item)
            return
        }

        if (ResumeRules.isTrackable(item.kind)) {
            scope.launch(Dispatchers.IO) { resumeStore.remove(item.uid) }
        }
        if (_state.value.sleepAtEndOfTrack) {
            _state.value = _state.value.copy(sleepAtEndOfTrack = false, isPlaying = false)
            showStreamNotice("تایمر خواب فعال شد و پخش متوقف گردید.", 3500L)
            return
        }
        if (_state.value.repeatMode == RepeatModeState.ONE) {
            controller?.seekTo(0L)
            controller?.play()
            return
        }
        nextTrack()
    }

    private suspend fun tryInsertAdBreakThen(
        slug: String,
        pending: PendingAfterAd,
        forcePreRoll: Boolean,
        alwaysLiveVoleh: Boolean = false,
        fallback: () -> Unit
    ) {
        // Paid ad-free subscribers never hear pre-roll, mid-roll, or live radio ads
        if (isAdFreeProvider() || _state.value.isAdFree) {
            fallback()
            return
        }
        // Never overlap two ads or trigger concurrent ad-break requests
        if (_state.value.isAdLocked || adBreakInFlight) {
            fallback()
            return
        }
        if (slug.isBlank()) {
            fallback()
            return
        }
        var policy = adPolicy
        if (policy == null) {
            policy = runCatching { api.getChannelNow(slug).ads }.getOrNull()
            if (policy != null) adPolicy = policy
        }
        if (policy?.adsDisabled == true) {
            fallback()
            return
        }

        val preferredKind: String = when {
            forcePreRoll -> {
                if (!alwaysLiveVoleh) {
                    if (policy == null || !policy.enabled || (!policy.openingAd && !policy.preRoll)) {
                        fallback()
                        return
                    }
                    if (policy.preRollOncePerSession && slug in preRollDoneSlugs) {
                        fallback()
                        return
                    }
                    preRollDoneSlugs.add(slug)
                }
                "voleh"
            }
            pending is PendingAfterAd.Live -> {
                if (policy == null || !policy.enabled) {
                    fallback()
                    return
                }
                "commercial"
            }
            else -> {
                getDueAdKind() ?: run {
                    fallback()
                    return
                }
            }
        }

        adBreakInFlight = true
        try {
            val res = api.getAdBreak(slug, continueBurst = null, kind = preferredKind)
            res.ads?.let { adPolicy = it }
            val adItem = res.item?.takeIf { !it.url.isNullOrBlank() || !it.directUrl.isNullOrBlank() }
            if (adItem != null && !_state.value.isAdLocked) {
                markAdPlayed()
                val playable = adItem.toPlayable(slug).let {
                    if (it.adKind.isNullOrBlank()) it.copy(adKind = preferredKind) else it
                }
                pendingAfterAd = pending
                startItemPlayback(playable)
                return
            }
        } catch (_: Exception) {
            // Fall through safely to music/podcast
        } finally {
            adBreakInFlight = false
        }
        fallback()
    }

    private fun getDueAdKind(): String? {
        val count = musicTracksCompleted
        if (count <= 0) return null
        // Commercial strictly overrides voleh on every 6th track so they never overlap or run back-to-back
        if (count % 6 == 0) return "commercial"
        if (count % 3 == 0) return "voleh"
        return null
    }

    private fun bumpAdCounters() {
        musicTracksCompleted++
    }

    private fun markAdPlayed() {
        lastAdAtMs = System.currentTimeMillis()
    }

    private fun resumePendingAfterAd() {
        cancelAdTimers()
        val pending = pendingAfterAd
        pendingAfterAd = null
        when (pending) {
            is PendingAfterAd.QueueIndex -> {
                val target = _state.value.queue.getOrNull(pending.index)
                if (target != null) {
                    _state.value = _state.value.copy(currentIndex = pending.index)
                    startItemPlayback(target)
                }
            }
            is PendingAfterAd.Direct -> startItemPlayback(pending.item)
            is PendingAfterAd.Live -> startItemPlayback(pending.item)
            null -> _state.value = _state.value.copy(isPlaying = false, isBuffering = false)
        }
    }

    private fun cancelAdTimers() {
        adWatchdogJob?.cancel()
        liveBreakJob?.cancel()
    }

    fun togglePlay() {
        val item = _state.value.currentItem ?: return
        val mc = controller
        if (mc == null) {
            startItemPlayback(item)
            return
        }
        if (mc.isPlaying) {
            mc.pause()
        } else if (item.kind == PlayableKind.LIVE || mc.currentMediaItem == null) {
            startItemPlayback(item)
        } else {
            mc.play()
        }
    }

    fun nextTrack() {
        if (_state.value.isAdLocked) return
        val q = _state.value.queue
        val idx = _state.value.currentIndex
        if (q.size <= 1) {
            if (_state.value.repeatMode == RepeatModeState.ONE) {
                _state.value.currentItem?.let { startItemPlayback(it) }
            }
            return
        }

        val nextIdx = if (_state.value.shuffle) {
            q.indices.filter { it != idx }.randomOrNull() ?: 0
        } else if (idx + 1 < q.size) {
            idx + 1
        } else if (_state.value.repeatMode == RepeatModeState.ALL) {
            0
        } else {
            controller?.pause()
            return
        }

        val candidate = q[nextIdx]
        val slug = candidate.channelSlug ?: _state.value.currentItem?.channelSlug ?: defaultPolicySlug
        bumpAdCounters()
        scope.launch {
            tryInsertAdBreakThen(slug, PendingAfterAd.QueueIndex(nextIdx), forcePreRoll = false) {
                _state.value = _state.value.copy(currentIndex = nextIdx)
                startItemPlayback(candidate)
            }
        }
    }

    fun prevTrack() {
        if (_state.value.isAdLocked) return
        val cur = _state.value.currentItem ?: return
        if (cur.kind != PlayableKind.LIVE && _state.value.currentTimeSeconds > 4.0) {
            seekTo(0.0)
            return
        }
        val q = _state.value.queue
        if (q.size <= 1) return
        val prevIdx = if (_state.value.currentIndex - 1 < 0) q.lastIndex else _state.value.currentIndex - 1
        _state.value = _state.value.copy(currentIndex = prevIdx)
        startItemPlayback(q[prevIdx])
    }

    fun seekTo(seconds: Double) {
        val cur = _state.value.currentItem ?: return
        if (cur.kind == PlayableKind.LIVE || cur.kind == PlayableKind.AD) return
        val clamped = seconds.coerceAtLeast(0.0)
        controller?.seekTo((clamped * 1000).toLong())
        _state.value = _state.value.copy(currentTimeSeconds = clamped)
    }

    fun skipBy(deltaSeconds: Double) {
        val cur = _state.value.currentItem ?: return
        if (cur.kind == PlayableKind.LIVE || cur.kind == PlayableKind.AD) return
        val maxDur = _state.value.durationSeconds
        val target = (_state.value.currentTimeSeconds + deltaSeconds).let {
            if (maxDur > 0.0) it.coerceIn(0.0, maxDur) else it.coerceAtLeast(0.0)
        }
        seekTo(target)
    }

    fun toggleShuffle() {
        _state.value = _state.value.copy(shuffle = !_state.value.shuffle)
    }

    fun cycleRepeatMode() {
        val next = when (_state.value.repeatMode) {
            RepeatModeState.OFF -> RepeatModeState.ALL
            RepeatModeState.ALL -> RepeatModeState.ONE
            RepeatModeState.ONE -> RepeatModeState.OFF
        }
        _state.value = _state.value.copy(repeatMode = next)
    }

    fun setPlaybackSpeed(speed: Float) {
        _state.value = _state.value.copy(playbackSpeed = speed)
        if (_state.value.currentItem?.kind != PlayableKind.LIVE) {
            controller?.setPlaybackSpeed(speed)
        }
    }

    fun setSleepTimer(minutes: Int?) {
        sleepJob?.cancel()
        if (minutes == null) {
            _state.value = _state.value.copy(sleepSecondsLeft = null, sleepAtEndOfTrack = false)
            return
        }
        _state.value = _state.value.copy(sleepSecondsLeft = minutes * 60, sleepAtEndOfTrack = false)
        sleepJob = scope.launch {
            var left = minutes * 60
            while (left > 0) {
                delay(1000L)
                left--
                _state.value = _state.value.copy(sleepSecondsLeft = left)
            }
            controller?.pause()
            _state.value = _state.value.copy(sleepSecondsLeft = null)
        }
    }

    fun setSleepAtEndOfTrack(enabled: Boolean) {
        if (enabled) {
            sleepJob?.cancel()
            _state.value = _state.value.copy(sleepSecondsLeft = null, sleepAtEndOfTrack = true)
        } else {
            _state.value = _state.value.copy(sleepAtEndOfTrack = false)
        }
    }

    fun addToQueue(item: PlayableItem) {
        if (item.kind == PlayableKind.AD) return
        val q = _state.value.queue
        if (q.any { it.uid == item.uid }) {
            showStreamNotice("این قطعه در صف پخش وجود دارد.", 2200L)
            return
        }
        val nextIdx = if (q.isEmpty()) 0 else _state.value.currentIndex
        _state.value = _state.value.copy(queue = q + item, currentIndex = nextIdx)
        persistSessionSnapshot()
        showStreamNotice("«${item.title}» به صف پخش اضافه شد.", 2200L)
    }

    fun playNext(item: PlayableItem) {
        if (item.kind == PlayableKind.AD) return
        val q = _state.value.queue
        if (q.isEmpty()) {
            _state.value = _state.value.copy(queue = listOf(item), currentIndex = 0)
            persistSessionSnapshot()
            showStreamNotice("«${item.title}» به‌عنوان قطعه بعدی پخش می‌شود.", 2400L)
            return
        }
        val curIdx = _state.value.currentIndex.coerceIn(0, q.lastIndex)
        val existingIdx = q.indexOfFirst { it.uid == item.uid }
        if (existingIdx == curIdx) return
        val copy = q.filterNot { it.uid == item.uid }.toMutableList()
        val adjustedCurIdx = if (existingIdx in 0 until curIdx) curIdx - 1 else curIdx
        copy.add((adjustedCurIdx + 1).coerceIn(0, copy.size), item)
        _state.value = _state.value.copy(queue = copy, currentIndex = adjustedCurIdx)
        persistSessionSnapshot()
        showStreamNotice("«${item.title}» به‌عنوان قطعه بعدی پخش می‌شود.", 2400L)
    }

    fun moveQueueItem(fromIdx: Int, toIdx: Int) {
        val q = _state.value.queue
        if (fromIdx !in q.indices || toIdx !in q.indices || fromIdx == toIdx) return
        val copy = q.toMutableList()
        val moved = copy.removeAt(fromIdx)
        copy.add(toIdx, moved)
        val cur = _state.value.currentIndex
        val nextCur = when {
            cur == fromIdx -> toIdx
            fromIdx < cur && toIdx >= cur -> cur - 1
            fromIdx > cur && toIdx <= cur -> cur + 1
            else -> cur
        }
        _state.value = _state.value.copy(queue = copy, currentIndex = nextCur)
        persistSessionSnapshot()
    }

    fun clearQueue() {
        val cur = _state.value.currentItem
        if (cur != null && cur.kind != PlayableKind.AD) {
            _state.value = _state.value.copy(queue = listOf(cur), currentIndex = 0)
        } else {
            _state.value = _state.value.copy(queue = emptyList(), currentIndex = -1)
        }
        persistSessionSnapshot()
        showStreamNotice("صف پخش پاک‌سازی شد.", 2200L)
    }

    fun removeFromQueue(index: Int) {
        val q = _state.value.queue
        if (index !in q.indices || index == _state.value.currentIndex) return
        val next = q.toMutableList().apply { removeAt(index) }
        val nextIdx = if (index < _state.value.currentIndex) maxOf(0, _state.value.currentIndex - 1) else _state.value.currentIndex
        _state.value = _state.value.copy(queue = next, currentIndex = nextIdx)
        persistSessionSnapshot()
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive) {
                val mc = controller
                val cur = _state.value.currentItem
                if (mc != null && cur != null && cur.kind != PlayableKind.LIVE) {
                    val posSec = mc.currentPosition / 1000.0
                    val durMs = mc.duration
                    val durSec = if (durMs > 0L) durMs / 1000.0 else _state.value.durationSeconds
                    _state.value = _state.value.copy(
                        currentTimeSeconds = posSec,
                        durationSeconds = durSec
                    )
                    if (ResumeRules.isTrackable(cur.kind) && mc.isPlaying) {
                        val nowMs = System.currentTimeMillis()
                        if (nowMs - lastResumeSaveMs >= 4000L) {
                            lastResumeSaveMs = nowMs
                            scope.launch(Dispatchers.IO) {
                                resumeStore.saveProgress(cur, posSec, durSec)
                            }
                        }
                    }
                    if (cur.kind == PlayableKind.AD && !cur.telemetryToken.isNullOrBlank() && durSec > 0.0) {
                        val pct = (posSec / durSec) * 100.0
                        listOf(25, 50, 75, 100).forEach { mark ->
                            if (pct >= mark - 0.5 && mark !in sentQuartiles) {
                                sentQuartiles.add(mark)
                                reportAdQuartile(cur.telemetryToken, mark)
                            }
                        }
                    }
                }
                delay(150L)
            }
        }
    }

    private fun fetchMissingLyrics(item: PlayableItem) {
        _state.value = _state.value.copy(lyricsLoading = true)
        scope.launch {
            try {
                val res = api.search(item.title).data
                val matched = res.tracks.firstOrNull { it.id.toString() == item.id }
                    ?: res.tracks.firstOrNull {
                        it.title.equals(item.title, ignoreCase = true) &&
                            it.artist.equals(item.artist, ignoreCase = true)
                    }
                val cur = _state.value.currentItem
                if (matched != null && cur != null && cur.uid == item.uid) {
                    val enriched = matched.toPlayable()
                    _state.value = _state.value.copy(
                        currentItem = cur.copy(
                            lyrics = enriched.lyrics ?: cur.lyrics,
                            artistSlug = cur.artistSlug ?: enriched.artistSlug,
                            artists = cur.artists.ifEmpty { enriched.artists }
                        )
                    )
                }
            } catch (_: Exception) {
                // ignore
            } finally {
                _state.value = _state.value.copy(lyricsLoading = false)
            }
        }
    }

    fun reportAdClick(token: String?) {
        if (token.isNullOrBlank()) return
        scope.launch(Dispatchers.IO) {
            runCatching { api.reportAdClick(mapOf("token" to token)) }
        }
    }

    private fun reportAdQuartile(token: String?, quartile: Int) {
        if (token.isNullOrBlank()) return
        scope.launch(Dispatchers.IO) {
            runCatching { api.reportAdQuartile(mapOf("token" to token, "quartile" to quartile)) }
        }
    }

    private fun reportAdComplete(token: String?) {
        if (token.isNullOrBlank()) return
        scope.launch(Dispatchers.IO) {
            runCatching { api.reportAdComplete(mapOf("token" to token, "ltr_pct" to 100)) }
        }
    }
}
