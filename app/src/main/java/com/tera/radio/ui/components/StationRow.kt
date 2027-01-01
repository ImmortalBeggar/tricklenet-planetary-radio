package com.tera.radio.ui.components

import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tera.radio.data.Station
import com.tera.radio.ui.theme.Accent
import com.tera.radio.ui.theme.Border
import com.tera.radio.ui.theme.Favorite
import com.tera.radio.ui.theme.InkDim
import com.tera.radio.ui.theme.InkMuted
import com.tera.radio.ui.theme.Surface
import com.tera.radio.ui.theme.Surface2

@Composable
fun SectionHeader(title: String, count: String?) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = InkDim, fontWeight = FontWeight.SemiBold)
        if (count != null) {
            Spacer(Modifier.size(8.dp))
            Text(count, style = MaterialTheme.typography.labelMedium, color = InkMuted)
        }
    }
}

@Composable
fun StationRow(
    station: Station,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    playCount: Int = 0,
    loadArtwork: Boolean = true,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenDetails: () -> Unit,
    onRemove: (() -> Unit)? = null,
) {
    Surface(
        onClick = onPlay,
        modifier = Modifier.fillMaxWidth(),
        color = if (isCurrent) Surface2 else Surface,
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isCurrent) Accent.copy(alpha = 0.5f) else Border
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = if (isCurrent) Accent.copy(alpha = 0.18f) else Surface2,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Play",
                        tint = if (isCurrent) Accent else InkDim,
                        modifier = Modifier.size(22.dp)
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
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                }
            }
            Spacer(Modifier.size(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    station.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val extra = buildList {
                    station.subtitle().takeIf { it.isNotBlank() }?.let { add(it) }
                    if (station.votes > 0) add("${station.votes} votes")
                    if (playCount > 0) add("played $playCount×")
                }.joinToString(" • ")
                if (extra.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        extra,
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onOpenDetails) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = "Station details",
                    tint = InkMuted
                )
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (isFavorite) "Remove favorite" else "Add favorite",
                    tint = if (isFavorite) Favorite else InkMuted
                )
            }
            if (onRemove != null) {
                IconButton(onClick = onRemove) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Remove from list",
                        tint = InkMuted
                    )
                }
            }
        }
    }
}
