package com.tera.radio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.tera.radio.data.PlaybackMode
import com.tera.radio.data.Station
import com.tera.radio.player.PlayerUiState
import com.tera.radio.ui.theme.Accent
import com.tera.radio.ui.theme.AccentDim
import com.tera.radio.ui.theme.Border
import com.tera.radio.ui.theme.Favorite
import com.tera.radio.ui.theme.InkDim
import com.tera.radio.ui.theme.InkMuted
import com.tera.radio.ui.theme.Surface
import com.tera.radio.ui.theme.Surface2

/**
 * Dedicated full-screen Now Playing desk (modeled on Tricklenet Planetary Press's NowTab).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NowScreen(
    state: PlayerUiState,
    loadArtwork: Boolean,
    isFavorite: Boolean,
    playbackMode: PlaybackMode,
    sleepRemainingSec: Int?,
    canGoPrevious: Boolean,
    canGoNext: Boolean,
    onTogglePlay: () -> Unit,
    onStop: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onCycleMode: () -> Unit,
    onToggleFavorite: (Station) -> Unit,
    onOpenDetails: (Station) -> Unit,
    onShare: (Station) -> Unit,
    onToggleMute: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onGoHome: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("NOW PLAYING", style = MaterialTheme.typography.labelSmall, color = Accent, letterSpacing = 2.sp)
        Text("The listening desk", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)

        val station = state.current
        if (station == null) {
            Surface(
                color = Surface,
                shape = RoundedCornerShape(24.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Rounded.Radio, contentDescription = null, tint = Accent, modifier = Modifier.size(36.dp))
                    Spacer(Modifier.height(10.dp))
                    Text("Nothing playing", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Pick a station from Home or Search to tune in live.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkDim
                    )
                    Spacer(Modifier.height(14.dp))
                    OutlinedButton(onClick = onGoHome, shape = RoundedCornerShape(12.dp)) {
                        Text("Browse stations")
                    }
                }
            }
            return@Column
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Surface2),
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(AccentDim.copy(alpha = 0.35f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = Accent, modifier = Modifier.size(28.dp))
                        if (loadArtwork && station.favicon.isNotBlank()) {
                            AsyncImage(
                                model = ImageRequest.Builder(LocalContext.current)
                                    .data(station.favicon)
                                    .crossfade(true)
                                    .size(256)
                                    .build(),
                                contentDescription = station.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            station.country.ifBlank { "WORLD RADIO" }.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = Accent,
                            letterSpacing = 1.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            station.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            station.subtitle().ifBlank { station.qualityLabel() },
                            style = MaterialTheme.typography.bodySmall,
                            color = InkDim,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                val statusLabel = when {
                    state.error != null -> state.error
                    state.isBuffering -> "Connecting to stream…"
                    state.isPlaying -> "Playing live"
                    else -> "Paused"
                }
                Text(
                    statusLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (state.error != null) MaterialTheme.colorScheme.error else Accent
                )
                if (!state.icyTitle.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "On air: ${state.icyTitle}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkDim,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (sleepRemainingSec != null && sleepRemainingSec > 0) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Sleep timer: ${sleepRemainingSec / 60}:${"%02d".format(sleepRemainingSec % 60)} remaining",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkMuted
                    )
                }

                Spacer(Modifier.height(18.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onPrevious, enabled = canGoPrevious) {
                        Icon(
                            Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous",
                            tint = if (canGoPrevious) InkDim else InkMuted.copy(alpha = 0.4f),
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(if (state.isPlaying) Accent else AccentDim.copy(alpha = 0.45f))
                            .clickable(onClick = onTogglePlay),
                        contentAlignment = Alignment.Center
                    ) {
                        if (state.isBuffering) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(26.dp),
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            Icon(
                                if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (state.isPlaying) "Pause" else "Play",
                                tint = if (state.isPlaying) MaterialTheme.colorScheme.onPrimary else Accent,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                    IconButton(onClick = onNext, enabled = canGoNext) {
                        Icon(
                            Icons.Rounded.SkipNext,
                            contentDescription = "Next",
                            tint = if (canGoNext) InkDim else InkMuted.copy(alpha = 0.4f),
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onToggleMute) {
                        Icon(
                            if (state.muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = if (state.muted) "Unmute" else "Mute",
                            tint = InkMuted
                        )
                    }
                    Slider(
                        value = if (state.muted) 0f else state.volume,
                        onValueChange = { v ->
                            onVolumeChange(v)
                            if (state.muted && v > 0f) onToggleMute()
                        },
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = Accent,
                            activeTrackColor = Accent,
                            inactiveTrackColor = Border
                        )
                    )
                    Text(
                        "${((if (state.muted) 0f else state.volume) * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkMuted,
                        modifier = Modifier.width(38.dp)
                    )
                }

                Spacer(Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TextButton(onClick = onStop) {
                        Icon(Icons.Rounded.Stop, null, tint = InkMuted, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Stop", color = InkMuted)
                    }
                    TextButton(onClick = onCycleMode) {
                        val modeIcon = when (playbackMode) {
                            PlaybackMode.REPEAT_ONE -> Icons.Rounded.RepeatOne
                            PlaybackMode.LOOP -> Icons.Rounded.Repeat
                            PlaybackMode.SHUFFLE -> Icons.Rounded.Shuffle
                            PlaybackMode.SERIAL -> Icons.Rounded.GraphicEq
                        }
                        Icon(modeIcon, null, tint = Accent, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(playbackMode.label, color = Accent)
                    }
                    TextButton(onClick = { onToggleFavorite(station) }) {
                        Icon(
                            if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            null,
                            tint = if (isFavorite) Favorite else InkDim,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (isFavorite) "Saved" else "Favorite", color = if (isFavorite) Favorite else InkDim)
                    }
                    TextButton(onClick = { onShare(station) }) {
                        Icon(Icons.Rounded.Share, null, tint = InkDim, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Share", color = InkDim)
                    }
                    TextButton(onClick = { onOpenDetails(station) }) {
                        Icon(Icons.Rounded.Info, null, tint = InkDim, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Details", color = InkDim)
                    }
                }
            }
        }
        Spacer(Modifier.height(80.dp))
    }
}
