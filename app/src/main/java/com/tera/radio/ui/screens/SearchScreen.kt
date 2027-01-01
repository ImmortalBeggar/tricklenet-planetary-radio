package com.tera.radio.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.tera.radio.data.BitrateFilter
import com.tera.radio.data.RadioRepository
import com.tera.radio.data.SearchEntry
import com.tera.radio.data.SearchMode
import com.tera.radio.data.Station
import com.tera.radio.ui.components.SectionHeader
import com.tera.radio.ui.components.StationRow
import com.tera.radio.ui.theme.Accent
import com.tera.radio.ui.theme.Border
import com.tera.radio.ui.theme.InkDim
import com.tera.radio.ui.theme.InkMuted
import com.tera.radio.ui.theme.OnAccent
import com.tera.radio.ui.theme.Surface
import com.tera.radio.ui.theme.Surface2
import kotlinx.coroutines.launch

@Composable
fun SearchScreen(
    repo: RadioRepository,
    lowData: Boolean,
    favorites: List<Station>,
    currentId: String?,
    isPlaying: Boolean,
    loadArtwork: Boolean = true,
    searchHistory: List<SearchEntry>,
    onPlay: (Station) -> Unit,
    onToggleFavorite: (Station) -> Unit,
    onOpenDetails: (Station) -> Unit,
    onShuffle: (List<Station>) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var mode by rememberSaveable { mutableStateOf(SearchMode.NAME) }
    var preferredBitrate by rememberSaveable { mutableStateOf(if (lowData) 64f else 320f) }
    var results by remember { mutableStateOf<List<Station>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var loadingMore by remember { mutableStateOf(false) }
    var currentOffset by remember { mutableStateOf(0) }
    var canLoadMore by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var hasSearched by remember { mutableStateOf(false) }
    var shuffleResults by remember { mutableStateOf(false) }
    val pageSize = if (lowData) 25 else 35
    val scope = rememberCoroutineScope()

    fun runSearch() {
        val q = query.trim()
        if (q.isBlank()) return
        loading = true
        error = null
        hasSearched = true
        shuffleResults = false
        currentOffset = 0
        scope.launch {
            val res = repo.smartSearch(q, maxBitrateKbps = preferredBitrate.toInt(), lowData = lowData, limit = pageSize, offset = 0)
            loading = false
            res.onSuccess { list ->
                results = list
                canLoadMore = list.size >= 10
                if (list.isEmpty()) error = "No stations found. Try a different search." else repo.addSearchHistory(q, mode)
            }.onFailure { error = friendlyNetError(it) }
        }
    }

    fun loadNextPage() {
        if (loading || loadingMore || shuffleResults) return
        val nextOffset = currentOffset + pageSize
        loadingMore = true
        scope.launch {
            val q = query.trim()
            val res = if (hasSearched && q.isNotBlank()) {
                repo.smartSearch(q, maxBitrateKbps = preferredBitrate.toInt(), lowData = lowData, limit = pageSize, offset = nextOffset)
            } else {
                repo.topVoted(limit = pageSize, lowData = lowData, offset = nextOffset)
            }
            loadingMore = false
            res.onSuccess { more ->
                currentOffset = nextOffset
                val existingIds = results.map { it.stationuuid }.toSet()
                val fresh = more.filterNot { it.stationuuid in existingIds }
                results = results + fresh
                canLoadMore = more.isNotEmpty()
            }.onFailure {
                canLoadMore = false
            }
        }
    }

    fun runLucky() {
        val q = query.trim()
        loading = true
        error = null
        hasSearched = true
        shuffleResults = true
        scope.launch {
            val res = if (q.isBlank()) {
                repo.topVoted(limit = 25, lowData = lowData)
            } else {
                repo.randomStations(q, limit = 12, lowData = lowData)
            }
            loading = false
            res.onSuccess { list ->
                val picks = if (q.isBlank()) list.shuffled().take(12) else list
                if (picks.isEmpty()) {
                    error = "No stations available right now. Try again later."
                } else {
                    results = picks
                    onShuffle(picks)
                }
            }.onFailure { error = friendlyNetError(it) }
        }
    }

    // Load popular stations initially so the screen isn't empty.
    LaunchedEffect(Unit) {
        if (results.isEmpty() && !hasSearched) {
            loading = true
            val res = repo.topVoted(limit = pageSize, lowData = lowData, offset = 0)
            loading = false
            res.onSuccess {
                results = it
                canLoadMore = it.size >= 10
            }.onFailure { /* silent: user can search manually */ }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search name, language, genre, country…", color = InkMuted) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = InkMuted) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { runSearch() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Accent,
                    unfocusedBorderColor = Border,
                    focusedContainerColor = Surface,
                    unfocusedContainerColor = Surface,
                    cursorColor = Accent,
                )
            )
            Spacer(Modifier.height(8.dp))
            val bitrateLabel = if (preferredBitrate >= 320f) "Any (up to 320+ kbps)" else "Up to ${preferredBitrate.toInt()} kbps"
            Text("Preferred quality: $bitrateLabel", style = MaterialTheme.typography.labelMedium, color = InkMuted)
            androidx.compose.material3.Slider(
                value = preferredBitrate,
                onValueChange = { preferredBitrate = it },
                valueRange = 32f..320f,
                steps = 8,
                modifier = Modifier.fillMaxWidth()
            )
            if (searchHistory.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text("Recent searches", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                Spacer(Modifier.height(4.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(searchHistory, key = { "history_${it.at}_${it.query}" }) { entry ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                query = entry.query
                                mode = entry.mode
                                runSearch()
                            },
                            label = { Text("${entry.mode.label}: ${entry.query}") },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Surface2,
                                labelColor = InkDim,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = false,
                                borderColor = Border,
                            )
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { runSearch() },
                    enabled = query.isNotBlank() && !loading,
                    colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = OnAccent),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Search")
                }
                Button(
                    onClick = { runLucky() },
                    enabled = !loading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Surface2,
                        contentColor = Accent,
                        disabledContainerColor = Surface2,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("I Feel Lucky")
                }
            }
        }

        when {
            loading -> {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Accent, modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                }
            }
            error != null -> {
                Text(
                    error!!,
                    color = InkDim,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                )
            }
            results.isEmpty() && hasSearched -> {
                Text(
                    "No stations found.",
                    color = InkDim,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                )
            }
        }
        }

            if (results.isNotEmpty()) {
                item {
                    SectionHeader(
                        when {
                            shuffleResults -> "Shuffle picks"
                            hasSearched -> "Results"
                            else -> "Popular stations"
                        },
                        "${results.size}"
                    )
                }
            }
            items(results, key = { "search_${it.stationuuid}" }) { station ->
                val isFav = favorites.any { it.stationuuid == station.stationuuid }
                StationRow(
                    station = station,
                    isCurrent = station.stationuuid == currentId,
                    isPlaying = isPlaying && station.stationuuid == currentId,
                    isFavorite = isFav,
                    loadArtwork = loadArtwork,
                    onPlay = { onPlay(station) },
                    onToggleFavorite = { onToggleFavorite(station) },
                    onOpenDetails = { onOpenDetails(station) }
                )
            }
            if (results.isNotEmpty() && !shuffleResults) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "Showing ${results.size} stations",
                            style = MaterialTheme.typography.labelMedium,
                            color = InkMuted
                        )
                        if (canLoadMore) {
                            Spacer(Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = ::loadNextPage,
                                enabled = !loadingMore,
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(if (loadingMore) "Loading…" else "Load next page")
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(80.dp)) }
        }
}

private fun friendlyNetError(t: Throwable): String {
    val msg = t.message ?: ""
    return when {
        msg.contains("Unable to resolve host", true) || msg.contains("UnknownHost", true) ->
            "No internet connection. Check your network and try again."
        msg.contains("timeout", true) -> "The radio directory is slow to respond. Try again."
        msg.contains("HTTP 5") -> "The radio directory is having trouble. Try again in a moment."
        msg.isNotBlank() -> msg
        else -> "Couldn't load stations. Check your connection."
    }
}
