package com.tera.radio.player

import android.app.PendingIntent
import android.content.Intent
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

object PlaybackSettings {
    @Volatile var autoReconnect: Boolean = true
    @Volatile var reconnectDelayMs: Long = 8_000L
    @Volatile var bufferMb: Int = 150
    @Volatile var volume: Float = 1f
    @Volatile var muted: Boolean = false

    fun configure(
        autoReconnect: Boolean,
        reconnectDelaySeconds: Int,
        bufferMb: Int,
        volume: Float,
        muted: Boolean,
    ) {
        this.autoReconnect = autoReconnect
        this.reconnectDelayMs = reconnectDelaySeconds.coerceIn(1, 30) * 1_000L
        this.bufferMb = bufferMb.coerceIn(10, 200)
        this.volume = volume.coerceIn(0f, 1f)
        this.muted = muted
    }
}

/**
 * Foreground media playback service. Uses ExoPlayer (Media3), which handles
 * ICY/Shoutcast streams, HLS, AAC/MP3/OGG, buffering and reconnects.
 */
class PlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null
    private var player: ExoPlayer? = null
    private val handler = Handler(Looper.getMainLooper())
    private var retryRunnable: Runnable? = null
    private var retryAttempts = 0

    override fun onCreate() {
        super.onCreate()
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(3_000, 30_000, 1_500, 3_000)
            .setTargetBufferBytes(PlaybackSettings.bufferMb * 1024 * 1024)
            .setPrioritizeTimeOverSizeThresholds(false)
            .build()

        val exoPlayer = ExoPlayer.Builder(this)
            .setLoadControl(loadControl)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                /* handleAudioFocus = */ true
            )
            .setHandleAudioBecomingNoisy(true)
            .build()

        exoPlayer.volume = if (PlaybackSettings.muted) 0f else PlaybackSettings.volume
        exoPlayer.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) retryAttempts = 0
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                if (!PlaybackSettings.autoReconnect) return
                val current = exoPlayer.currentMediaItem ?: return
                if (retryAttempts >= 10) return
                retryAttempts++
                retryRunnable?.let { handler.removeCallbacks(it) }
                retryRunnable = Runnable {
                    if (exoPlayer.currentMediaItem?.mediaId == current.mediaId) {
                        exoPlayer.seekToDefaultPosition()
                        exoPlayer.prepare()
                        exoPlayer.play()
                    }
                }
                handler.postDelayed(retryRunnable!!, PlaybackSettings.reconnectDelayMs)
            }
        })
        player = exoPlayer

        val sessionActivityIntent = Intent(this, com.tera.radio.MainActivity::class.java)
        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this, 0, sessionActivityIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        mediaSession = MediaSession.Builder(this, exoPlayer)
            .setSessionActivity(sessionActivityPendingIntent)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onDestroy() {
        retryRunnable?.let { handler.removeCallbacks(it) }
        retryRunnable = null
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        player = null
        super.onDestroy()
    }
}
