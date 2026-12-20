package com.tera.radio.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tera.radio.data.Station
import com.tera.radio.ui.components.SectionHeader
import com.tera.radio.ui.components.StationRow
import com.tera.radio.ui.theme.Accent
import com.tera.radio.ui.theme.InkDim
import com.tera.radio.ui.theme.OnAccent
import com.tera.radio.ui.theme.Surface

@Composable
fun HomeScreen(
    favorites: List<Station>,
    recents: List<Station>,
    playCounts: Map<String, Int>,
    currentId: String?,
    isPlaying: Boolean,
    onPlay: (Station) -> Unit,
    onToggleFavorite: (Station) -> Unit,
    onOpenDetails: (Station) -> Unit,
    onGoSearch: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (favorites.isEmpty() && recents.isEmpty()) {
            item { EmptyHome(onGoSearch) }
        }

        if (favorites.isNotEmpty()) {
            item { SectionHeader("Favorites", "${favorites.size}") }
            items(favorites, key = { "fav_${it.stationuuid}" }) { station ->
                StationRow(
                    station = station,
                    isCurrent = station.stationuuid == currentId,
                    isPlaying = isPlaying && station.stationuuid == currentId,
                    isFavorite = true,
                    onPlay = { onPlay(station) },
                    onToggleFavorite = { onToggleFavorite(station) },
                    onOpenDetails = { onOpenDetails(station) }
                )
            }
        }

        if (recents.isNotEmpty()) {
            item { Spacer(Modifier.height(6.dp)) }
            item { SectionHeader("Recently played", null) }
            items(recents, key = { "recent_${it.stationuuid}" }) { station ->
                val isFav = favorites.any { it.stationuuid == station.stationuuid }
                val plays = playCounts[station.stationuuid] ?: 0
                StationRow(
                    station = station,
                    isCurrent = station.stationuuid == currentId,
                    isPlaying = isPlaying && station.stationuuid == currentId,
                    isFavorite = isFav,
                    playCount = plays,
                    onPlay = { onPlay(station) },
                    onToggleFavorite = { onToggleFavorite(station) },
                    onOpenDetails = { onOpenDetails(station) }
                )
            }
        }

        item { Spacer(Modifier.height(80.dp)) }
    }
}

@Composable
private fun EmptyHome(onGoSearch: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
        color = Surface,
        shape = RoundedCornerShape(20.dp),
        tonalElevation = 0.dp
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("📻", fontSize = MaterialTheme.typography.headlineMedium.fontSize)
            Spacer(Modifier.height(12.dp))
            Text("Find your first station", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Text(
                "Search thousands of internet radio stations from around the world. Works well on slow networks.",
                style = MaterialTheme.typography.bodyMedium,
                color = InkDim,
            )
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = onGoSearch,
                colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = OnAccent),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null)
                Spacer(Modifier.size(8.dp))
                Text("Search stations")
            }
        }
    }
}
