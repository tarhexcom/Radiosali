package com.radiosali.app.playback

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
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
import kotlinx.coroutines.CancellationException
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
 * - Android Auto browsing (Live Radio, Playlists, Podcasts, Library), Voice Search,
 *   Playback Resumption, Recent/Suggested roots, and Favorite/Like button on Now Playing.
 */
class RadiosaliMediaService : MediaLibraryService() {
    companion object {
        private const val TAG = "RadiosaliAuto"
        const val SESSION_ID = "radiosali_media_session"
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
        runCatching { createPlaybackNotificationChannel() }

        runCatching {
            val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
                .setChannelId(PLAYBACK_CHANNEL_ID)
                .setNotificationId(PLAYBACK_NOTIFICATION_ID)
                .build()
                .apply {
                    setSmallIcon(R.drawable.ic_notification_radio)
                }
            setMediaNotificationProvider(notificationProvider)
        }.onFailure { t ->
            Log.w(TAG, "op=notification_provider_init ex=${t.javaClass.simpleName} msg=${t.message.orEmpty()}")
        }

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
                runCatching { app.playerController.nextTrack() }
            }

            override fun seekToNextMediaItem() {
                runCatching { app.playerController.nextTrack() }
            }

            override fun seekToPrevious() {
                runCatching { app.playerController.prevTrack() }
            }

            override fun seekToPreviousMediaItem() {
                runCatching { app.playerController.prevTrack() }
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
                Log.i(TAG, "op=on_connect pkg=${controller.packageName}")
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
                            try {
                                val likedNow = autoLibrary.toggleLike(cur)
                                runCatching {
                                    session.setCustomLayout(ImmutableList.of(buildLikeButton(isLiked = likedNow)))
                                }
                                SessionResult(SessionResult.RESULT_SUCCESS)
                            } catch (ce: CancellationException) {
                                throw ce
                            } catch (t: Throwable) {
                                Log.w(TAG, "op=toggle_like ex=${t.javaClass.simpleName} msg=${t.message.orEmpty()}")
                                SessionResult(SessionError.ERROR_UNKNOWN)
                            }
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
                val rootId = when {
                    params?.isRecent == true -> AndroidAutoLibrary.ID_RECENT_ROOT
                    params?.isSuggested == true -> AndroidAutoLibrary.ID_SUGGESTED_ROOT
                    else -> AndroidAutoLibrary.ID_ROOT
                }
                Log.i(TAG, "op=get_root pkg=${browser.packageName} root=$rootId recent=${params?.isRecent} suggested=${params?.isSuggested}")
                val rootParams = LibraryParams.Builder()
                    .setRecent(params?.isRecent == true)
                    .setSuggested(params?.isSuggested == true)
                    .setExtras(autoLibrary.getRootExtras())
                    .build()
                return Futures.immediateFuture(
                    LibraryResult.ofItem(autoLibrary.buildRootItem(rootId), rootParams)
                )
            }

            override fun onGetItem(
                session: MediaLibrarySession,
                browser: MediaSession.ControllerInfo,
                mediaId: String
            ): ListenableFuture<LibraryResult<MediaItem>> = serviceScope.future {
                try {
                    val item = autoLibrary.getItem(mediaId)
                    if (item != null) {
                        LibraryResult.ofItem(item, null)
                    } else {
                        LibraryResult.ofError(SessionError.ERROR_BAD_VALUE)
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (t: Throwable) {
                    Log.w(TAG, "op=get_item id=$mediaId ex=${t.javaClass.simpleName} msg=${t.message.orEmpty()}")
                    LibraryResult.ofError(SessionError.ERROR_UNKNOWN)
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
                try {
                    val allChildren = autoLibrary.getChildren(parentId)
                    val safePage = page.coerceAtLeast(0)
                    val safeSize = if (pageSize <= 0) allChildren.size.coerceAtLeast(1) else pageSize
                    val fromIndex = (safePage * safeSize).coerceAtMost(allChildren.size)
                    val toIndex = (fromIndex + safeSize).coerceAtMost(allChildren.size)
                    val slice = if (fromIndex < toIndex) allChildren.subList(fromIndex, toIndex) else emptyList()
                    Log.i(TAG, "op=get_children parent=$parentId count=${slice.size}/${allChildren.size}")
                    LibraryResult.ofItemList(ImmutableList.copyOf(slice), params)
                } catch (ce: CancellationException) {
                    throw ce
                } catch (t: Throwable) {
                    Log.w(TAG, "op=get_children_err parent=$parentId ex=${t.javaClass.simpleName} msg=${t.message.orEmpty()}")
                    LibraryResult.ofItemList(ImmutableList.of(), params)
                }
            }

            override fun onSearch(
                session: MediaLibrarySession,
                browser: MediaSession.ControllerInfo,
                query: String,
                params: LibraryParams?
            ): ListenableFuture<LibraryResult<Void>> = serviceScope.future {
                try {
                    val found = autoLibrary.search(query)
                    runCatching {
                        session.notifySearchResultChanged(browser, query, found.size, params)
                    }
                    LibraryResult.ofVoid()
                } catch (ce: CancellationException) {
                    throw ce
                } catch (t: Throwable) {
                    Log.w(TAG, "op=search ex=${t.javaClass.simpleName} msg=${t.message.orEmpty()}")
                    LibraryResult.ofVoid()
                }
            }

            override fun onGetSearchResult(
                session: MediaLibrarySession,
                browser: MediaSession.ControllerInfo,
                query: String,
                page: Int,
                pageSize: Int,
                params: LibraryParams?
            ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> = serviceScope.future {
                try {
                    val cached = autoLibrary.getCachedSearchResults(query).ifEmpty {
                        autoLibrary.search(query)
                    }
                    val safePage = page.coerceAtLeast(0)
                    val safeSize = if (pageSize <= 0) cached.size.coerceAtLeast(1) else pageSize
                    val fromIndex = (safePage * safeSize).coerceAtMost(cached.size)
                    val toIndex = (fromIndex + safeSize).coerceAtMost(cached.size)
                    val slice = if (fromIndex < toIndex) cached.subList(fromIndex, toIndex) else emptyList()
                    LibraryResult.ofItemList(ImmutableList.copyOf(slice), params)
                } catch (ce: CancellationException) {
                    throw ce
                } catch (t: Throwable) {
                    Log.w(TAG, "op=get_search_result ex=${t.javaClass.simpleName} msg=${t.message.orEmpty()}")
                    LibraryResult.ofItemList(ImmutableList.of(), params)
                }
            }

            override fun onAddMediaItems(
                mediaSession: MediaSession,
                controller: MediaSession.ControllerInfo,
                mediaItems: MutableList<MediaItem>
            ): ListenableFuture<MutableList<MediaItem>> = serviceScope.future {
                try {
                    val resolved = autoLibrary.resolveMediaItems(mediaItems)
                    val selected = resolved.selected
                    if (resolved.mediaItems.isNotEmpty() && selected != null) {
                        val queue = resolved.queue.ifEmpty { listOf(selected) }
                        app.playerController.syncExternalSelection(selected, queue)
                        val isLikedNow = autoLibrary.isLiked(selected.uid)
                        runCatching {
                            mediaSession.setCustomLayout(ImmutableList.of(buildLikeButton(isLiked = isLikedNow)))
                        }
                    }
                    Log.i(TAG, "op=add_media_items req=${mediaItems.size} resolved=${resolved.mediaItems.size}")
                    resolved.mediaItems.toMutableList()
                } catch (ce: CancellationException) {
                    throw ce
                } catch (t: Throwable) {
                    Log.w(TAG, "op=add_media_items_err ex=${t.javaClass.simpleName} msg=${t.message.orEmpty()}")
                    mutableListOf()
                }
            }

            override fun onPlaybackResumption(
                mediaSession: MediaSession,
                controller: MediaSession.ControllerInfo
            ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> = serviceScope.future {
                val last = autoLibrary.getLastResumableMediaItem()
                    ?: throw UnsupportedOperationException("No previous session to resume")
                val (mediaItem, playable) = last
                app.playerController.syncExternalSelection(playable, listOf(playable))
                MediaSession.MediaItemsWithStartPosition(
                    ImmutableList.of(mediaItem),
                    0,
                    C.TIME_UNSET
                )
            }
        }

        mediaLibrarySession = MediaLibrarySession.Builder(this, forwardingPlayer, libraryCallback)
            .setId(SESSION_ID)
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
                    runCatching {
                        session.setCustomLayout(ImmutableList.of(buildLikeButton(isLiked = liked)))
                    }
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
