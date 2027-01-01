package com.tera.radio.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import com.tera.radio.data.RadioLog
import com.tera.radio.data.Station
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PlayerUiState(
    val current: Station? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val icyTitle: String? = null,
    val error: String? = null,
    val volume: Float = 1f,
    val muted: Boolean = false,
)

class RadioPlayer(private val context: Context) {
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null

    private val _state = MutableStateFlow(
        PlayerUiState(volume = PlaybackSettings.volume, muted = PlaybackSettings.muted)
    )
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    fun configure(
        autoReconnect: Boolean,
        reconnectDelaySeconds: Int,
        bufferMb: Int,
        volume: Float,
        muted: Boolean,
        fastStartBuffer: Boolean = PlaybackSettings.fastStartBuffer,
        monoAudio: Boolean = PlaybackSettings.monoAudio,
    ) {
        PlaybackSettings.configure(
            autoReconnect,
            reconnectDelaySeconds,
            bufferMb,
            volume,
            muted,
            fastStartBuffer,
            monoAudio,
        )
        applyOutput()
        controller?.let { c ->
            c.trackSelectionParameters = c.trackSelectionParameters.buildUpon()
                .setMaxAudioChannelCount(if (monoAudio) 1 else Int.MAX_VALUE)
                .build()
        }
        _state.value = _state.value.copy(volume = volume, muted = muted)
    }

    /** Media3 has no player-level mute flag; mute is implemented as volume 0. */
    private fun applyOutput(target: MediaController? = controller) {
        target?.let { it.volume = if (PlaybackSettings.muted) 0f else PlaybackSettings.volume }
    }

    fun connect() {
        if (controllerFuture != null) return
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener({
            val c = runCatching { future.get() }.getOrNull() ?: return@addListener
            controller = c
            applyOutput(c)
            c.addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) { publish() }
                override fun onPlaybackStateChanged(playbackState: Int) { publish() }
                override fun onVolumeChanged(volume: Float) { publish() }
                override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
                    val liveTitle = mediaMetadata.title?.toString()?.trim()
                    val artist = mediaMetadata.artist?.toString()?.trim()
                    val stationName = _state.value.current?.name
                    val combined = listOfNotNull(
                        artist?.takeIf { it.isNotBlank() && it != _state.value.current?.subtitle() && it != _state.value.current?.country },
                        liveTitle?.takeIf { it.isNotBlank() && it != stationName }
                    ).joinToString(" — ").ifBlank { null }
                    if (combined != null && combined != _state.value.icyTitle) {
                        RadioLog.i("icy", combined)
                        _state.value = _state.value.copy(icyTitle = combined)
                    }
                }
                override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                    val msg = friendlyError(error)
                    RadioLog.e("play", "${_state.value.current?.name ?: "?"}: $msg")
                    _state.value = _state.value.copy(
                        isPlaying = false,
                        isBuffering = false,
                        error = msg
                    )
                }
            })
            publish()
        }, MoreExecutors.directExecutor())
    }

    private fun friendlyError(e: androidx.media3.common.PlaybackException): String {
        val cause = e.cause?.message ?: e.message ?: "Playback error"
        return when {
            cause.contains("Source error", true) || cause.contains("Unable to connect", true) ->
                "Can't connect to this station. It may be offline."
            cause.contains("timeout", true) -> "Connection timed out. Check your network."
            cause.contains("404", true) -> "This stream is no longer available."
            else -> "Playback failed: ${cause.take(80)}"
        }
    }

    private fun publish() {
        val c = controller ?: return
        val playing = c.isPlaying
        _state.value = _state.value.copy(
            current = _state.value.current,
            isPlaying = playing,
            isBuffering = c.playbackState == Player.STATE_BUFFERING,
            error = if (playing) null else _state.value.error,
            volume = PlaybackSettings.volume,
            muted = PlaybackSettings.muted,
        )
    }

    fun play(station: Station) {
        connect()
        RadioLog.i("play", "Tuning ${station.name} (${station.qualityLabel()})")
        val metaBuilder = MediaMetadata.Builder()
            .setTitle(station.name)
            .setArtist(station.subtitle().ifBlank { station.country })
        if (station.favicon.startsWith("http", ignoreCase = true)) {
            runCatching { Uri.parse(station.favicon) }.getOrNull()?.let { metaBuilder.setArtworkUri(it) }
        }
        val item = MediaItem.Builder()
            .setUri(station.streamUrl())
            .setMediaId(station.stationuuid)
            .setMediaMetadata(metaBuilder.build())
            .build()

        _state.value = _state.value.copy(
            current = station,
            isBuffering = true,
            icyTitle = null,
            error = null,
            volume = PlaybackSettings.volume,
            muted = PlaybackSettings.muted,
        )

        val c = controller
        if (c != null) {
            applyOutput(c)
            c.setMediaItem(item)
            c.prepare()
            c.play()
        } else {
            controllerFuture?.addListener({
                val ready = runCatching { controllerFuture?.get() }.getOrNull() ?: return@addListener
                applyOutput(ready)
                ready.setMediaItem(item)
                ready.prepare()
                ready.play()
            }, MoreExecutors.directExecutor())
        }
    }

    fun togglePause() {
        val c = controller ?: return
        if (c.isPlaying) c.pause() else c.play()
    }

    fun setVolume(value: Float) {
        val v = value.coerceIn(0f, 1f)
        PlaybackSettings.volume = v
        applyOutput()
        _state.value = _state.value.copy(volume = v, muted = PlaybackSettings.muted)
    }

    fun setMuted(value: Boolean) {
        PlaybackSettings.muted = value
        applyOutput()
        _state.value = _state.value.copy(muted = value, volume = PlaybackSettings.volume)
    }

    fun stop() {
        controller?.stop()
        controller?.clearMediaItems()
        _state.value = PlayerUiState(volume = PlaybackSettings.volume, muted = PlaybackSettings.muted)
    }

    fun release() {
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        controller = null
    }
}
