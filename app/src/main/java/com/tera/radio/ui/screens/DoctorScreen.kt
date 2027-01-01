package com.tera.radio.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.tera.radio.BuildConfig
import com.tera.radio.data.ArtworkMode
import com.tera.radio.data.DataMode
import com.tera.radio.data.RadioLog
import com.tera.radio.data.RadioRepository
import com.tera.radio.player.PlayerUiState
import com.tera.radio.ui.theme.Accent
import com.tera.radio.ui.theme.Border
import com.tera.radio.ui.theme.InkDim
import com.tera.radio.ui.theme.InkMuted
import com.tera.radio.ui.theme.Surface
import kotlinx.coroutines.launch

/**
 * Diagnostics & live logs tab (modeled on Tricklenet Planetary Press's DoctorTab & TARDIS diagnose).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DoctorScreen(
    repo: RadioRepository,
    dataMode: DataMode,
    artworkMode: ArtworkMode,
    favoritesCount: Int,
    recentsCount: Int,
    blockedCount: Int,
    playerState: PlayerUiState,
    onRefreshBroadcast: () -> Unit,
    onNotify: (String) -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val logs by RadioLog.entries.collectAsState()
    var errorsOnly by remember { mutableStateOf(false) }
    var probeResult by remember { mutableStateOf<String?>(null) }
    var probing by remember { mutableStateOf(false) }

    val netProfile = remember { repo.networkProfile() }
    val notifyGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    } else true

    val summary = buildString {
        appendLine("App: Tricklenet Planetary Radio v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})")
        appendLine("Package: ${ctx.packageName}")
        appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE}, API ${Build.VERSION.SDK_INT})")
        appendLine("Network: ${netProfile.label} | Data mode: ${dataMode.label} | Artwork: ${artworkMode.label}")
        appendLine("Library: $favoritesCount favorites • $recentsCount recents • $blockedCount hidden")
        appendLine("Player: ${playerState.current?.name ?: "Idle"} | playing=${playerState.isPlaying} | error=${playerState.error ?: "none"}")
        appendLine("Notifications permission: ${if (notifyGranted) "Granted" else "Denied"}")
        if (probeResult != null) appendLine("Last probe: $probeResult")
    }

    val shownLogs = remember(logs, errorsOnly) {
        val filtered = if (errorsOnly) logs.filter { it.level == RadioLog.Level.ERROR } else logs
        filtered.asReversed()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(Modifier.height(4.dp)) }
        item {
            Column {
                Text("DOCTOR", style = MaterialTheme.typography.labelSmall, color = Accent, letterSpacing = 2.sp)
                Spacer(Modifier.height(4.dp))
                Text("Health & live diagnostics", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            }
        }
        item {
            Surface(
                color = Surface,
                shape = RoundedCornerShape(18.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SelectionContainer {
                        Text(summary.trim(), style = MaterialTheme.typography.bodySmall, color = InkDim)
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            enabled = !probing,
                            onClick = {
                                probing = true
                                scope.launch {
                                    val res = repo.runDiagnosticsProbe()
                                    probeResult = res
                                    probing = false
                                    onNotify("Probe finished")
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = MaterialTheme.colorScheme.onPrimary),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text(if (probing) "Probing…" else "Run diagnostics") }

                        OutlinedButton(onClick = onRefreshBroadcast, shape = RoundedCornerShape(12.dp)) {
                            Text("Refresh broadcast")
                        }
                        OutlinedButton(
                            onClick = {
                                val cm = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                val full = summary + "\n--- Recent Logs ---\n" + shownLogs.take(40).joinToString("\n") { RadioLog.formatLine(it) }
                                cm.setPrimaryClip(android.content.ClipData.newPlainText("Tricklenet Radio Diagnostics", full))
                                onNotify("Diagnostics report copied")
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("Copy report") }
                        OutlinedButton(
                            onClick = {
                                val full = summary + "\n--- Recent Logs ---\n" + shownLogs.take(40).joinToString("\n") { RadioLog.formatLine(it) }
                                val send = Intent(Intent.ACTION_SEND).setType("text/plain")
                                    .putExtra(Intent.EXTRA_SUBJECT, "Tricklenet Radio Diagnostics")
                                    .putExtra(Intent.EXTRA_TEXT, full)
                                runCatching { ctx.startActivity(Intent.createChooser(send, "Share diagnostics")) }
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("Share") }
                    }
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !errorsOnly,
                        onClick = { errorsOnly = false },
                        label = { Text("All (${logs.size})") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Accent.copy(alpha = 0.2f), selectedLabelColor = Accent)
                    )
                    FilterChip(
                        selected = errorsOnly,
                        onClick = { errorsOnly = true },
                        label = { Text("Errors (${logs.count { it.level == RadioLog.Level.ERROR }})") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Accent.copy(alpha = 0.2f), selectedLabelColor = Accent)
                    )
                }
                TextButton(onClick = { RadioLog.clear(); onNotify("Logs cleared") }) {
                    Text("Clear", color = InkMuted)
                }
            }
        }
        if (shownLogs.isEmpty()) {
            item {
                Text("No logs recorded yet.", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
            }
        } else {
            items(shownLogs) { entry ->
                Text(
                    RadioLog.formatLine(entry),
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp),
                    color = if (entry.level == RadioLog.Level.ERROR) MaterialTheme.colorScheme.error else InkDim
                )
            }
        }
        item { Spacer(Modifier.height(80.dp)) }
    }
}
