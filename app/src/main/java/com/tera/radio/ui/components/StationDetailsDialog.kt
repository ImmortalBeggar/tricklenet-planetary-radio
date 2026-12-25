package com.tera.radio.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tera.radio.data.RadioRepository
import com.tera.radio.data.Station
import com.tera.radio.ui.theme.Accent
import com.tera.radio.ui.theme.Border
import com.tera.radio.ui.theme.Favorite
import com.tera.radio.ui.theme.InkDim
import com.tera.radio.ui.theme.InkMuted
import com.tera.radio.ui.theme.OnAccent
import com.tera.radio.ui.theme.Surface2
import kotlinx.coroutines.launch

@Composable
fun StationDetailsDialog(
    station: Station,
    repo: RadioRepository,
    isFavorite: Boolean,
    onDismiss: () -> Unit,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var detailed by remember(station.stationuuid) { mutableStateOf(station) }
    var refreshing by remember(station.stationuuid) { mutableStateOf(true) }
    var voting by remember(station.stationuuid) { mutableStateOf(false) }

    LaunchedEffect(station.stationuuid) {
        repo.stationDetails(station)
            .onSuccess { detailed = it }
            .onFailure { /* keep the cached station details */ }
        refreshing = false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Surface2,
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Station details",
                        style = MaterialTheme.typography.labelMedium,
                        color = Accent,
                        modifier = Modifier.weight(1f)
                    )
                    if (refreshing) {
                        CircularProgressIndicator(
                            color = Accent,
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = InkMuted)
                    }
                }

                Spacer(Modifier.height(4.dp))
                Text(
                    detailed.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(detailed.subtitle(), style = MaterialTheme.typography.bodyMedium, color = InkDim)

                Spacer(Modifier.height(16.dp))
                HorizontalDivider(color = Border)
                Spacer(Modifier.height(12.dp))

                DetailRow("Country", detailed.country.ifBlank { "—" })
                if (detailed.state.isNotBlank()) DetailRow("State / region", detailed.state)
                DetailRow("Language", detailed.language.ifBlank { "—" })
                DetailRow("Codec / bitrate", detailed.qualityLabel())
                DetailRow("Votes", detailed.votes.toString())
                DetailRow("Plays", detailed.clickCount.toString())
                DetailRow("Status", if (detailed.lastCheckOk) "Online (last checked)" else "May be offline")
                if (detailed.tagsList().isNotEmpty()) {
                    DetailRow("Tags", detailed.tagsList().joinToString(", "))
                }
                DetailRow("Station ID", detailed.stationuuid)
                DetailRow("Stream URL", detailed.streamUrl(), singleLine = false)

                Spacer(Modifier.height(16.dp))
                HorizontalDivider(color = Border)
                Spacer(Modifier.height(14.dp))

                Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = {
                            onPlay()
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Accent,
                            contentColor = OnAccent
                        )
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.size(6.dp))
                        Text("Play")
                    }
                    OutlinedButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = if (isFavorite) Favorite else InkDim)
                    ) {
                        Icon(
                            if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = null
                        )
                        Spacer(Modifier.size(6.dp))
                        Text(if (isFavorite) "Saved" else "Favorite")
                    }
                }

                Spacer(Modifier.height(6.dp))
                @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)
                ) {
                    TextButton(
                        onClick = {
                            voting = true
                            scope.launch {
                                repo.vote(detailed).fold(
                                    onSuccess = { msg ->
                                        voting = false
                                        onMessage(msg)
                                        repo.stationDetails(detailed).onSuccess { detailed = it }
                                    },
                                    onFailure = { err ->
                                        voting = false
                                        onMessage(err.message ?: "Couldn't record your vote.")
                                    }
                                )
                            }
                        },
                        enabled = !voting
                    ) {
                        Icon(Icons.Rounded.HowToVote, contentDescription = null, tint = Accent)
                        Spacer(Modifier.size(4.dp))
                        Text(if (voting) "Voting…" else "Vote", color = Accent)
                    }
                    TextButton(onClick = {
                        copyToClipboard(context, detailed.streamUrl())
                        onMessage("Stream URL copied")
                    }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = InkDim)
                        Spacer(Modifier.size(4.dp))
                        Text("Copy URL", color = InkDim)
                    }
                    TextButton(onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, detailed.name)
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Listen to ${detailed.name} on Tricklenet Planetary Radio:\n${detailed.streamUrl()}"
                            )
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share station"))
                    }) {
                        Icon(Icons.Rounded.Share, contentDescription = null, tint = InkDim)
                        Spacer(Modifier.size(4.dp))
                        Text("Share", color = InkDim)
                    }
                    if (detailed.homepage.isNotBlank()) {
                        TextButton(onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(detailed.homepage)))
                            }.onFailure { onMessage("Couldn't open the homepage.") }
                        }) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = InkDim)
                            Spacer(Modifier.size(4.dp))
                            Text("Website", color = InkDim)
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))
                TextButton(onClick = {
                    scope.launch {
                        repo.blockStation(detailed)
                        onMessage("Hidden ${detailed.name} from searches")
                        onDismiss()
                    }
                }) {
                    Icon(Icons.Rounded.Block, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.size(4.dp))
                    Text("Hide this station", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String, singleLine: Boolean = true) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = InkMuted,
            modifier = Modifier.fillMaxWidth(0.34f)
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            color = InkDim,
            maxLines = if (singleLine) 1 else 4,
            overflow = if (singleLine) TextOverflow.Ellipsis else TextOverflow.Clip
        )
    }
}

private fun copyToClipboard(context: Context, value: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText("Tricklenet Planetary Radio stream URL", value))
}
