package com.tera.radio.player

import android.app.PendingIntent
import android.content.Intent
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.tera.radio.data.RadioLog
import com.tera.radio.widget.RadioWidgetProvider

object PlaybackSettings {
    @Volatile var autoReconnect: Boolean = true
    @Volatile var reconnectDelayMs: Long = 8_000L
    @Volatile var bufferMb: Int = 150
    @Volatile var volume: Float = 1f
    @Volatile var muted: Boolean = false
    @Volatile var fastStartBuffer: Boolean = false
    @Volatile var monoAudio: Boolean = false

    fun configure(
        autoReconnect: Boolean,
        reconnectDelaySeconds: Int,
        bufferMb: Int,
        volume: Float,
        muted: Boolean,
        fastStartBuffer: Boolean = this.fastStartBuffer,
        monoAudio: Boolean = this.monoAudio,
    ) {
        this.autoReconnect = autoReconnect
        this.reconnectDelayMs = reconnectDelaySeconds.coerceIn(1, 30) * 1_000L
        this.bufferMb = bufferMb.coerceIn(10, 200)
        this.volume = volume.coerceIn(0f, 1f)
        this.muted = muted
        this.fastStartBuffer = fastStartBuffer
        this.monoAudio = monoAudio
    }
}

/**
 * Foreground media playback service. Uses ExoPlayer (Media3), handling
 * ICY/Shoutcast streams, HLS, adaptive buffering, reconnects, and widget intents.
 */
class PlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null
    private var player: ExoPlayer? = null
    private val handler = Handler(Looper.getMainLooper())
    private var retryRunnable: Runnable? = null
    private var retryAttempts = 0

    override fun onCreate() {
        super.onCreate()
        RadioLog.init(this)

        val minBuf = if (PlaybackSettings.fastStartBuffer) 1_500 else 3_000
        val maxBuf = if (PlaybackSettings.fastStartBuffer) 15_000 else 30_000
        val startBuf = if (PlaybackSettings.fastStartBuffer) 750 else 1_500
        val rebuf = if (PlaybackSettings.fastStartBuffer) 1_500 else 3_000

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(minBuf, maxBuf, startBuf, rebuf)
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

        if (PlaybackSettings.monoAudio) {
            exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                .buildUpon()
                .setMaxAudioChannelCount(1)
                .build()
        }

        exoPlayer.volume = if (PlaybackSettings.muted) 0f else PlaybackSettings.volume
        exoPlayer.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) retryAttempts = 0
                val title = exoPlayer.currentMediaItem?.mediaMetadata?.title?.toString()
                RadioWidgetProvider.updateState(this@PlaybackService, title, isPlaying)
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                RadioLog.e("player", "ExoPlayer error: ${error.errorCodeName} (${error.message})")
                if (!PlaybackSettings.autoReconnect) return
                val current = exoPlayer.currentMediaItem ?: return
                if (retryAttempts >= 10) {
                    RadioLog.w("player", "Max reconnect attempts (10) reached")
                    return
                }
                retryAttempts++
                RadioLog.i("player", "Scheduling reconnect #$retryAttempts in ${PlaybackSettings.reconnectDelayMs / 1000}s")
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

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE -> {
                val p = player
                if (p != null) {
                    if (p.isPlaying) p.pause() else p.play()
                }
            }
            ACTION_STOP -> {
                player?.stop()
                player?.clearMediaItems()
                RadioWidgetProvider.updateState(this, null, false)
                stopSelf()
            }
        }
        return super.onStartCommand(intent, flags, startId)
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

    companion object {
        const val ACTION_TOGGLE = "com.tricklenet.radio.ACTION_TOGGLE"
        const val ACTION_STOP = "com.tricklenet.radio.ACTION_STOP"
    }
}
