package com.tera.radio.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
    loadArtwork: Boolean = true,
    onPlay: (Station) -> Unit,
    onToggleFavorite: (Station) -> Unit,
    onOpenDetails: (Station) -> Unit,
    onGoSearch: () -> Unit,
    onAddCustomStation: (name: String, url: String, country: String, tags: String) -> Unit,
    onRemoveRecent: (Station) -> Unit,
    onClearRecents: () -> Unit,
    onClearFavorites: () -> Unit,
    onPreloadLanguages: (Set<String>, Set<String>, String) -> Unit,
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var showPreloadDialog by remember { mutableStateOf(false) }

    if (showAddDialog) {
        AddCustomStationDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { name, url, country, tags ->
                onAddCustomStation(name, url, country, tags)
                showAddDialog = false
            }
        )
    }

    if (showPreloadDialog) {
        PreloadLibraryDialog(
            onDismiss = { showPreloadDialog = false },
            onLoad = { langs, tags, custom ->
                onPreloadLanguages(langs, tags, custom)
                showPreloadDialog = false
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Custom URL")
                }
                OutlinedButton(
                    onClick = { showPreloadDialog = true },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Starter Library")
                }
            }
        }

        if (favorites.isEmpty() && recents.isEmpty()) {
            item { EmptyHome(onGoSearch) }
        }

        if (favorites.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    BoxOrHeader("Favorites", "${favorites.size}")
                    TextButton(onClick = onClearFavorites) { Text("Clear") }
                }
            }
            items(favorites, key = { "fav_${it.stationuuid}" }) { station ->
                StationRow(
                    station = station,
                    isCurrent = station.stationuuid == currentId,
                    isPlaying = isPlaying && station.stationuuid == currentId,
                    isFavorite = true,
                    loadArtwork = loadArtwork,
                    onPlay = { onPlay(station) },
                    onToggleFavorite = { onToggleFavorite(station) },
                    onOpenDetails = { onOpenDetails(station) }
                )
            }
        }

        if (recents.isNotEmpty()) {
            item { Spacer(Modifier.height(6.dp)) }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    BoxOrHeader("Recently played", null)
                    TextButton(onClick = onClearRecents) { Text("Clear") }
                }
            }
            items(recents, key = { "recent_${it.stationuuid}" }) { station ->
                val isFav = favorites.any { it.stationuuid == station.stationuuid }
                val plays = playCounts[station.stationuuid] ?: 0
                StationRow(
                    station = station,
                    isCurrent = station.stationuuid == currentId,
                    isPlaying = isPlaying && station.stationuuid == currentId,
                    isFavorite = isFav,
                    playCount = plays,
                    loadArtwork = loadArtwork,
                    onPlay = { onPlay(station) },
                    onToggleFavorite = { onToggleFavorite(station) },
                    onOpenDetails = { onOpenDetails(station) },
                    onRemove = { onRemoveRecent(station) }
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

@Composable
private fun androidx.compose.foundation.layout.RowScope.BoxOrHeader(title: String, count: String?) {
    androidx.compose.foundation.layout.Box(modifier = Modifier.weight(1f)) {
        SectionHeader(title, count)
    }
}

@Composable
private fun AddCustomStationDialog(
    onDismiss: () -> Unit,
    onAdd: (name: String, url: String, country: String, tags: String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf("") }

    val isUrlValid = url.trim().startsWith("http://", ignoreCase = true) ||
        url.trim().startsWith("https://", ignoreCase = true)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add custom stream") },
        text = {
            androidx.compose.foundation.layout.Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Station name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Stream URL (http/https)") },
                    placeholder = { Text("https://example.com/stream.mp3") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = country,
                    onValueChange = { country = it },
                    label = { Text("Country (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text("Genre / tags (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(name, url, country, tags) },
                enabled = isUrlValid
            ) {
                Text("Add & Play")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun PreloadLibraryDialog(
    onDismiss: () -> Unit,
    onLoad: (Set<String>, Set<String>, String) -> Unit,
) {
    val langOptions = listOf(
        "english" to "English",
        "hindi" to "Hindi",
        "bengali" to "Bangla",
        "punjabi" to "Punjabi",
        "spanish" to "Spanish",
        "french" to "French",
        "german" to "German",
        "arabic" to "Arabic",
        "portuguese" to "Portuguese",
        "italian" to "Italian",
        "japanese" to "Japanese",
        "korean" to "Korean",
        "chinese" to "Chinese",
        "russian" to "Russian",
        "turkish" to "Turkish",
        "indonesian" to "Indonesian",
    )
    val tagOptions = listOf("news", "music", "drama", "talk", "jazz", "lofi", "classical", "rock")
    var selectedLangs by remember { mutableStateOf(setOf("english")) }
    var selectedTags by remember { mutableStateOf(emptySet<String>()) }
    var customFilter by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("World starter library") },
        text = {
            androidx.compose.foundation.layout.Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Pick any world languages or genres to preload famous low-bitrate stations into Favorites (works offline & refreshes live when online):",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkDim
                )
                Text("Languages", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    langOptions.forEach { (key, label) ->
                        val active = key in selectedLangs
                        androidx.compose.material3.FilterChip(
                            selected = active,
                            onClick = {
                                selectedLangs = if (active) selectedLangs - key else selectedLangs + key
                            },
                            label = { Text(label) }
                        )
                    }
                }
                Text("Genres / Tags (optional)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    tagOptions.forEach { tag ->
                        val active = tag in selectedTags
                        androidx.compose.material3.FilterChip(
                            selected = active,
                            onClick = {
                                selectedTags = if (active) selectedTags - tag else selectedTags + tag
                            },
                            label = { Text(tag.replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
                OutlinedTextField(
                    value = customFilter,
                    onValueChange = { customFilter = it },
                    label = { Text("Any other language or country") },
                    placeholder = { Text("e.g. tamil, swahili, brazil") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onLoad(selectedLangs, selectedTags, customFilter) },
                enabled = selectedLangs.isNotEmpty() || selectedTags.isNotEmpty() || customFilter.isNotBlank()
            ) { Text("Load Selected") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { onLoad(emptySet(), emptySet(), "") }) { Text("Load World Mix") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}
