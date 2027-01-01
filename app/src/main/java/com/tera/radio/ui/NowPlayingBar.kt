package com.tera.radio.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.tera.radio.player.PlayerUiState
import com.tera.radio.ui.theme.Accent
import com.tera.radio.ui.theme.AccentDim
import com.tera.radio.ui.theme.Border
import com.tera.radio.ui.theme.InkMuted
import com.tera.radio.ui.theme.Surface2

/**
 * Compact mini-player docked above the bottom navigation bar (mirrors Tricklenet Planetary Press).
 * Tapping the bar opens the full Now Playing desk; heavy controls live inside Now Playing.
 */
@Composable
fun NowPlayingBar(
    state: PlayerUiState,
    loadArtwork: Boolean,
    sleepRemainingSec: Int?,
    canGoNext: Boolean,
    onOpenNow: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onStop: () -> Unit,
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
            border = androidx.compose.foundation.BorderStroke(1.dp, Border),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenNow)
        ) {
            Column {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(if (state.isPlaying) Accent else Border)
                )
                Row(
                    modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(AccentDim.copy(alpha = 0.35f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = Accent,
                            modifier = Modifier.size(20.dp)
                        )
                        if (loadArtwork && station.favicon.isNotBlank()) {
                            AsyncImage(
                                model = ImageRequest.Builder(LocalContext.current)
                                    .data(station.favicon)
                                    .crossfade(true)
                                    .size(128)
                                    .build(),
                                contentDescription = station.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            station.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val sleepTag = if (sleepRemainingSec != null && sleepRemainingSec > 0) {
                            " • ${sleepRemainingSec / 60}:${"%02d".format(sleepRemainingSec % 60)}"
                        } else ""
                        val statusText = when {
                            state.error != null -> state.error
                            state.isBuffering -> "Connecting…"
                            !state.icyTitle.isNullOrBlank() -> "${state.icyTitle}$sleepTag"
                            state.isPlaying -> "Live • ${station.qualityLabel()}$sleepTag"
                            else -> "Paused • ${station.qualityLabel()}"
                        }
                        Text(
                            statusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (state.error != null) MaterialTheme.colorScheme.error else InkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onTogglePlay) {
                        if (state.isBuffering) {
                            CircularProgressIndicator(
                                color = Accent,
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (state.isPlaying) "Pause" else "Play",
                                tint = Accent
                            )
                        }
                    }
                    if (canGoNext) {
                        IconButton(onClick = onNext, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Next station", tint = InkMuted)
                        }
                    }
                    IconButton(onClick = onStop, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Rounded.Stop,
                            contentDescription = "Stop",
                            tint = InkMuted,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}
