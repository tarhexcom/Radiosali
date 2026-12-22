package com.radiosali.app.playback

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.radiosali.app.MainActivity
import com.radiosali.app.R
import com.radiosali.app.RadiosaliApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.guava.future
import kotlinx.coroutines.launch

/**
 * Background Media3 MediaLibraryService giving radiosali:
 * - Uninterrupted playback with screen off / app minimized
 * - Lock screen media player (VISIBILITY_PUBLIC) with artwork and playback controls
 * - Bluetooth AVRCP / car stereo / headset controls and rich metadata
 * - Full Android Auto browsing (Live Radio, Playlists, Podcasts, Library), Voice Search,
 *   Playback Resumption, and Favorite/Like button on the car Now Playing screen.
 */
class RadiosaliMediaService : MediaLibraryService() {
    companion object {
        const val PLAYBACK_CHANNEL_ID = "radiosali_playback"
        const val PLAYBACK_NOTIFICATION_ID = 1001
        const val ACTION_TOGGLE_LIKE = "com.radiosali.app.action.TOGGLE_LIKE"
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaLibrarySession: MediaLibrarySession? = null
    private lateinit var autoLibrary: AndroidAutoLibrary
    private val toggleLikeCommand = SessionCommand(ACTION_TOGGLE_LIKE, Bundle.EMPTY)

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        createPlaybackNotificationChannel()

        val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
            .setChannelId(PLAYBACK_CHANNEL_ID)
            .setNotificationId(PLAYBACK_NOTIFICATION_ID)
            .build()
            .apply {
                setSmallIcon(R.drawable.ic_notification_radio)
            }
        setMediaNotificationProvider(notificationProvider)

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val exoPlayer = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        val app = application as RadiosaliApplication
        autoLibrary = AndroidAutoLibrary(app)

        val forwardingPlayer = object : ForwardingPlayer(exoPlayer) {
            override fun getAvailableCommands(): Player.Commands {
                return super.getAvailableCommands()
                    .buildUpon()
                    .addAll(
                        Player.COMMAND_PLAY_PAUSE,
                        Player.COMMAND_STOP,
                        Player.COMMAND_SEEK_TO_NEXT,
                        Player.COMMAND_SEEK_TO_PREVIOUS,
                        Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
                        Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM
                    )
                    .build()
            }

            override fun isCommandAvailable(command: Int): Boolean {
                return when (command) {
                    Player.COMMAND_SEEK_TO_NEXT,
                    Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM -> hasNextMediaItem()
                    Player.COMMAND_SEEK_TO_PREVIOUS,
                    Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM -> hasPreviousMediaItem()
                    else -> super.isCommandAvailable(command)
                }
            }

            override fun hasNextMediaItem(): Boolean {
                val st = app.playerController.state.value
                return !st.isAdLocked && st.queue.size > 1
            }

            override fun hasPreviousMediaItem(): Boolean {
                val st = app.playerController.state.value
                return !st.isAdLocked && st.queue.size > 1
            }

            override fun seekToNext() {
                app.playerController.nextTrack()
            }

            override fun seekToNextMediaItem() {
                app.playerController.nextTrack()
            }

            override fun seekToPrevious() {
                app.playerController.prevTrack()
            }

            override fun seekToPreviousMediaItem() {
                app.playerController.prevTrack()
            }
        }

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val libraryCallback = object : MediaLibrarySession.Callback {
            override fun onConnect(
                session: MediaSession,
                controller: MediaSession.ControllerInfo
            ): MediaSession.ConnectionResult {
                val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS
                    .buildUpon()
                    .add(toggleLikeCommand)
                    .build()

                val playerCommands = MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS
                    .buildUpon()
                    .addAll(
                        Player.COMMAND_PLAY_PAUSE,
                        Player.COMMAND_STOP,
                        Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM,
                        Player.COMMAND_SEEK_BACK,
                        Player.COMMAND_SEEK_FORWARD,
                        Player.COMMAND_SEEK_TO_NEXT,
                        Player.COMMAND_SEEK_TO_PREVIOUS,
                        Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
                        Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
                        Player.COMMAND_GET_CURRENT_MEDIA_ITEM,
                        Player.COMMAND_GET_METADATA,
                        Player.COMMAND_GET_TIMELINE
                    )
                    .build()

                return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                    .setAvailableSessionCommands(sessionCommands)
                    .setAvailablePlayerCommands(playerCommands)
                    .setCustomLayout(ImmutableList.of(buildLikeButton(isLiked = false)))
                    .build()
            }

            override fun onCustomCommand(
                session: MediaSession,
                controller: MediaSession.ControllerInfo,
                customCommand: SessionCommand,
                args: Bundle
            ): ListenableFuture<SessionResult> {
                if (customCommand.customAction == ACTION_TOGGLE_LIKE) {
                    val cur = app.playerController.state.value.currentItem
                    if (cur != null) {
                        return serviceScope.future {
                            val likedNow = autoLibrary.toggleLike(cur)
                            session.setCustomLayout(ImmutableList.of(buildLikeButton(isLiked = likedNow)))
                            SessionResult(SessionResult.RESULT_SUCCESS)
                        }
                    }
                    return Futures.immediateFuture(SessionResult(SessionError.ERROR_INVALID_STATE))
                }
                return super.onCustomCommand(session, controller, customCommand, args)
            }

            override fun onGetLibraryRoot(
                session: MediaLibrarySession,
                browser: MediaSession.ControllerInfo,
                params: LibraryParams?
            ): ListenableFuture<LibraryResult<MediaItem>> {
                val rootParams = LibraryParams.Builder()
                    .setExtras(autoLibrary.getRootExtras())
                    .build()
                return Futures.immediateFuture(LibraryResult.ofItem(autoLibrary.buildRootItem(), rootParams))
            }

            override fun onGetItem(
                session: MediaLibrarySession,
                browser: MediaSession.ControllerInfo,
                mediaId: String
            ): ListenableFuture<LibraryResult<MediaItem>> = serviceScope.future {
                val item = autoLibrary.getItem(mediaId)
                if (item != null) {
                    LibraryResult.ofItem(item, null)
                } else {
                    LibraryResult.ofError(SessionError.ERROR_BAD_VALUE)
                }
            }

            override fun onGetChildren(
                session: MediaLibrarySession,
                browser: MediaSession.ControllerInfo,
                parentId: String,
                page: Int,
                pageSize: Int,
                params: LibraryParams?
            ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> = serviceScope.future {
                val allChildren = autoLibrary.getChildren(parentId)
                val safePage = page.coerceAtLeast(0)
                val safeSize = if (pageSize <= 0) allChildren.size.coerceAtLeast(1) else pageSize
                val fromIndex = (safePage * safeSize).coerceAtMost(allChildren.size)
                val toIndex = (fromIndex + safeSize).coerceAtMost(allChildren.size)
                val slice = if (fromIndex < toIndex) allChildren.subList(fromIndex, toIndex) else emptyList()
                LibraryResult.ofItemList(ImmutableList.copyOf(slice), params)
            }

            override fun onSearch(
                session: MediaLibrarySession,
                browser: MediaSession.ControllerInfo,
                query: String,
                params: LibraryParams?
            ): ListenableFuture<LibraryResult<Void>> = serviceScope.future {
                val found = autoLibrary.search(query)
                session.notifySearchResultChanged(browser, query, found.size, params)
                LibraryResult.ofVoid()
            }

            override fun onGetSearchResult(
                session: MediaLibrarySession,
                browser: MediaSession.ControllerInfo,
                query: String,
                page: Int,
                pageSize: Int,
                params: LibraryParams?
            ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> = serviceScope.future {
                val cached = autoLibrary.getCachedSearchResults(query).ifEmpty {
                    autoLibrary.search(query)
                }
                val safePage = page.coerceAtLeast(0)
                val safeSize = if (pageSize <= 0) cached.size.coerceAtLeast(1) else pageSize
                val fromIndex = (safePage * safeSize).coerceAtMost(cached.size)
                val toIndex = (fromIndex + safeSize).coerceAtMost(cached.size)
                val slice = if (fromIndex < toIndex) cached.subList(fromIndex, toIndex) else emptyList()
                LibraryResult.ofItemList(ImmutableList.copyOf(slice), params)
            }

            override fun onAddMediaItems(
                mediaSession: MediaSession,
                controller: MediaSession.ControllerInfo,
                mediaItems: MutableList<MediaItem>
            ): ListenableFuture<MutableList<MediaItem>> = serviceScope.future {
                val (resolved, queue) = autoLibrary.resolveMediaItems(mediaItems)
                val firstQueueItem = queue.firstOrNull()
                if (resolved.isNotEmpty() && firstQueueItem != null) {
                    val selected = queue.firstOrNull { resolved.first().mediaId.endsWith(it.uid) || resolved.first().mediaId.endsWith(it.id) }
                        ?: firstQueueItem
                    app.playerController.syncExternalSelection(selected, queue)
                    val isLikedNow = autoLibrary.isLiked(selected.uid)
                    mediaSession.setCustomLayout(ImmutableList.of(buildLikeButton(isLiked = isLikedNow)))
                }
                resolved.toMutableList()
            }

            override fun onPlaybackResumption(
                mediaSession: MediaSession,
                controller: MediaSession.ControllerInfo
            ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> = serviceScope.future {
                val last = autoLibrary.getLastResumableMediaItem()
                if (last != null) {
                    val (mediaItem, playable) = last
                    app.playerController.syncExternalSelection(playable, listOf(playable))
                    MediaSession.MediaItemsWithStartPosition(
                        ImmutableList.of(mediaItem),
                        0,
                        C.TIME_UNSET
                    )
                } else {
                    throw UnsupportedOperationException("No previous session to resume")
                }
            }
        }

        mediaLibrarySession = MediaLibrarySession.Builder(this, forwardingPlayer, libraryCallback)
            .setSessionActivity(pendingIntent)
            .build()

        // Keep Android Auto Like button icon synced only when the active item changes
        serviceScope.launch {
            app.playerController.state
                .map { it.currentItem?.uid }
                .distinctUntilChanged()
                .collect { uid ->
                    val session = mediaLibrarySession ?: return@collect
                    if (uid.isNullOrBlank()) return@collect
                    val liked = autoLibrary.isLiked(uid)
                    session.setCustomLayout(ImmutableList.of(buildLikeButton(isLiked = liked)))
                }
        }
    }

    private fun buildLikeButton(isLiked: Boolean): CommandButton =
        CommandButton.Builder()
            .setDisplayName(if (isLiked) "حذف از علاقه‌مندی" else "افزودن به علاقه‌مندی")
            .setIconResId(if (isLiked) R.drawable.ic_aa_heart_filled else R.drawable.ic_aa_heart_outline)
            .setSessionCommand(toggleLikeCommand)
            .build()

    private fun createPlaybackNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                PLAYBACK_CHANNEL_ID,
                "پخش radiosali",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "کنترل پخش موسیقی و رادیو روی صفحه قفل، بلوتوث و Android Auto"
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(channel)
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? =
        mediaLibrarySession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaLibrarySession?.player
        if (player == null || !player.playWhenReady || player.playbackState == Player.STATE_ENDED) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        mediaLibrarySession?.run {
            player.release()
            release()
            mediaLibrarySession = null
        }
        super.onDestroy()
    }
}
