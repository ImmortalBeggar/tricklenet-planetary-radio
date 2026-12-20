package com.tera.radio.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tera.radio.player.PlayerUiState
import com.tera.radio.ui.theme.Accent
import com.tera.radio.ui.theme.Border
import com.tera.radio.ui.theme.Favorite
import com.tera.radio.ui.theme.InkDim
import com.tera.radio.ui.theme.InkMuted
import com.tera.radio.ui.theme.Surface2

@Composable
fun NowPlayingBar(
    state: PlayerUiState,
    isFavorite: Boolean,
    sleepRemainingSec: Int?,
    canGoPrevious: Boolean,
    canGoNext: Boolean,
    onTogglePlay: () -> Unit,
    onStop: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenDetails: () -> Unit,
    onToggleMute: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    AnimatedVisibility(
        visible = state.current != null,
        enter = slideInVertically(initialOffsetY = { it }),
        exit = slideOutVertically(targetOffsetY = { it })
    ) {
        val station = state.current ?: return@AnimatedVisibility
        Surface(
            color = Surface2,
            tonalElevation = 0.dp,
            shadowElevation = 8.dp,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val status = when {
                        state.error != null -> state.error
                        state.isBuffering -> "Connecting…"
                        state.isPlaying -> "Playing live"
                        else -> "Paused"
                    }
                    val statusColor = when {
                        state.error != null -> MaterialTheme.colorScheme.error
                        state.isBuffering || state.isPlaying -> Accent
                        else -> InkMuted
                    }
                    Text(
                        status,
                        style = MaterialTheme.typography.labelMedium,
                        color = statusColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (sleepRemainingSec != null && sleepRemainingSec > 0) {
                        val m = sleepRemainingSec / 60
                        val s = sleepRemainingSec % 60
                        Text("Sleep ${m}:${"%02d".format(s)}", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            station.name,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val sub = station.subtitle()
                        if (sub.isNotBlank()) {
                            Text(sub, style = MaterialTheme.typography.bodyMedium, color = InkDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    IconButton(onClick = onOpenDetails) {
                        Icon(Icons.Rounded.Info, contentDescription = "Station details", tint = InkMuted)
                    }
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (isFavorite) Favorite else InkMuted
                        )
                    }
                    IconButton(onClick = onTogglePlay) {
                        if (state.isBuffering) {
                            CircularProgressIndicator(color = Accent, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (state.isPlaying) "Pause" else "Play",
                                tint = Accent,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    IconButton(onClick = onStop) {
                        Icon(Icons.Rounded.Close, contentDescription = "Stop", tint = InkMuted)
                    }
                }
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onToggleMute) {
                        Icon(
                            if (state.muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = if (state.muted) "Unmute" else "Mute",
                            tint = InkMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Slider(
                        value = if (state.muted) 0f else state.volume,
                        onValueChange = { value ->
                            onVolumeChange(value)
                            if (state.muted && value > 0f) onToggleMute()
                        },
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = Accent,
                            activeTrackColor = Accent,
                            inactiveTrackColor = Border
                        )
                    )
                    if (canGoPrevious) {
                        IconButton(onClick = onPrevious) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous station", tint = InkMuted)
                        }
                    }
                    if (canGoNext) {
                        IconButton(onClick = onNext) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Next station", tint = Accent)
                        }
                    }
                }
            }
        }
    }
}
