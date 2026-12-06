package com.yuramusic.app.playback

import android.content.Context
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.yuramusic.app.data.model.Track
import java.util.concurrent.Executor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class PlayerState(
    val isConnected: Boolean = false,
    val currentTrack: Track? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val queue: List<Track> = emptyList(),
    val queueIndex: Int = -1,
    val error: String? = null,
)

/**
 * App-scoped wrapper around the global [MediaController].
 *
 * Exposes a single [PlayerState] flow that every screen observes, so the
 * mini player and the full player always stay in sync.
 */
class PlayerController(context: Context) {

    private val appContext = context.applicationContext
    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            sync(player)
        }

        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
            _state.update { it.copy(error = error.errorCodeName ?: "Playback failed") }
        }
    }

    fun connect() {
        if (controller != null || controllerFuture != null) return
        val token = SessionToken(appContext, playbackServiceComponent(appContext))
        val future = MediaController.Builder(appContext, token).buildAsync()
        controllerFuture = future
        future.addListener({
            val c = runCatching { future.get() }.getOrNull()
            if (c != null) {
                controller = c
                c.addListener(listener)
                sync(c)
            }
        }, Executor { it.run() })
    }

    fun release() {
        controller?.removeListener(listener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controller = null
        controllerFuture = null
        _state.update { PlayerState() }
    }

    private fun sync(player: Player) {
        val items = (0 until player.mediaItemCount).mapNotNull { index ->
            player.getMediaItemAt(index).toTrackOrNull()
        }
        _state.update {
            it.copy(
                isConnected = true,
                currentTrack = player.currentMediaItem?.toTrackOrNull(),
                isPlaying = player.isPlaying,
                isBuffering = player.playbackState == Player.STATE_BUFFERING,
                positionMs = player.currentPosition.coerceAtLeast(0L),
                durationMs = player.duration.takeIf { d -> d != C_TIME_UNSET && d > 0 } ?: 0L,
                shuffleEnabled = player.shuffleModeEnabled,
                repeatMode = player.repeatMode,
                queue = items,
                queueIndex = player.currentMediaItemIndex,
                error = null,
            )
        }
    }

    // ---- Commands ----

    fun playTracks(tracks: List<Track>, startIndex: Int = 0, shuffle: Boolean = false) {
        val playable = tracks.filter { !it.previewUrl.isNullOrBlank() }
        if (playable.isEmpty()) {
            _state.update { it.copy(error = "No playable tracks") }
            return
        }
        val c = connectOrReturn() ?: return
        val items = playable.map { it.toMediaItem() }
        val index = startIndex.coerceIn(0, items.lastIndex)
        c.setMediaItems(items, index, 0L)
        c.shuffleModeEnabled = shuffle
        c.prepare()
        c.play()
        clearError()
    }

    fun togglePlayPause() {
        val c = connectOrReturn() ?: return
        if (c.isPlaying) c.pause() else {
            if (c.playbackState == Player.STATE_IDLE && c.mediaItemCount > 0) c.prepare()
            c.play()
        }
        clearError()
    }

    fun next() {
        connectOrReturn()?.seekToNextMediaItem()
        clearError()
    }

    fun previous() {
        val c = connectOrReturn() ?: return
        if (c.currentPosition > 3_000L || !c.hasPreviousMediaItem()) {
            c.seekTo(0L)
        } else {
            c.seekToPreviousMediaItem()
        }
        clearError()
    }

    fun seekTo(positionMs: Long) {
        connectOrReturn()?.seekTo(positionMs)
        clearError()
    }

    fun seekToQueueIndex(index: Int) {
        val c = connectOrReturn() ?: return
        if (index in 0 until c.mediaItemCount) {
            c.seekTo(index, 0L)
            c.play()
            clearError()
        }
    }

    fun toggleShuffle() {
        connectOrReturn()?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled }
    }

    fun cycleRepeat() {
        val c = connectOrReturn() ?: return
        c.repeatMode = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun playNext(track: Track) {
        if (track.previewUrl.isNullOrBlank()) return
        val c = connectOrReturn() ?: return
        if (c.mediaItemCount == 0) {
            playTracks(listOf(track))
            return
        }
        val insertAt = (c.currentMediaItemIndex + 1).coerceIn(0, c.mediaItemCount)
        c.addMediaItem(insertAt, track.toMediaItem())
    }

    fun addToQueue(track: Track) {
        if (track.previewUrl.isNullOrBlank()) return
        val c = connectOrReturn() ?: return
        if (c.mediaItemCount == 0) {
            playTracks(listOf(track))
            return
        }
        c.addMediaItem(track.toMediaItem())
    }

    fun removeFromQueue(index: Int) {
        val c = connectOrReturn() ?: return
        if (index in 0 until c.mediaItemCount) c.removeMediaItem(index)
    }

    fun clearQueue() {
        val c = connectOrReturn() ?: return
        c.stop()
        c.clearMediaItems()
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    private fun connectOrReturn(): MediaController? {
        val existing = controller
        if (existing != null) return existing
        connect()
        return null
    }

    private companion object {
        const val C_TIME_UNSET = Long.MIN_VALUE + 1
    }
}
