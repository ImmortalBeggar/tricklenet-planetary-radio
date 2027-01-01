package com.tera.radio.ui.screens

import com.tera.radio.BuildConfig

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tera.radio.data.SearchEntry
import com.tera.radio.data.Station
import com.tera.radio.ui.theme.Accent
import com.tera.radio.ui.theme.Border
import com.tera.radio.ui.theme.InkDim
import com.tera.radio.ui.theme.InkMuted
import com.tera.radio.ui.theme.Surface
import com.tera.radio.ui.theme.ThemeMode

@Composable
fun SettingsScreen(
    lowData: Boolean,
    preferLowBitrate: Boolean,
    sleepMinutes: Int,
    autoReconnect: Boolean,
    reconnectDelay: Int,
    bufferMb: Int,
    volume: Float,
    muted: Boolean,
    shuffleAutoAdvance: Boolean,
    shuffleInterval: Int,
    shuffleRememberHistory: Boolean,
    shuffleHistorySize: Int,
    maxHistory: Int,
    searchHistory: List<SearchEntry>,
    blockedStations: List<Station>,
    themeMode: ThemeMode,
    updateUrl: String,
    onLowDataChange: (Boolean) -> Unit,
    onPreferLowBitrateChange: (Boolean) -> Unit,
    onSleepChange: (Int) -> Unit,
    onAutoReconnectChange: (Boolean) -> Unit,
    onReconnectDelayChange: (Int) -> Unit,
    onBufferMbChange: (Int) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onMutedChange: (Boolean) -> Unit,
    onShuffleAutoAdvanceChange: (Boolean) -> Unit,
    onShuffleIntervalChange: (Int) -> Unit,
    onShuffleRememberChange: (Boolean) -> Unit,
    onShuffleHistorySizeChange: (Int) -> Unit,
    onMaxHistoryChange: (Int) -> Unit,
    onClearHistory: () -> Unit,
    onUnblock: (Station) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onUpdateUrlChange: (String) -> Unit,
    onCheckForUpdates: () -> Unit,
    onExportFavorites: () -> Unit,
    onImportFavorites: () -> Unit,
) {
    var urlDraft by rememberSaveable(updateUrl) { mutableStateOf(updateUrl) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Settings", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Text(
            "Tricklenet Planetary Radio keeps useful radio controls in a native interface. Low data mode is on by default for 2G and limited plans.",
            style = MaterialTheme.typography.bodyMedium,
            color = InkDim
        )

        SettingCard(title = "Appearance", subtitle = "Pick a theme that fits your device and lighting.") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = themeMode == mode,
                        onClick = { onThemeModeChange(mode) },
                        label = { Text(mode.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Accent.copy(alpha = 0.2f),
                            selectedLabelColor = Accent,
                            containerColor = Surface,
                            labelColor = InkDim,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = themeMode == mode,
                            selectedBorderColor = Accent.copy(alpha = 0.5f),
                            borderColor = Border,
                        )
                    )
                }
            }
        }

        SettingCard(title = "Data & quality", subtitle = "Choose how much data the app uses.") {
            SettingToggle(
                title = "Low data mode",
                subtitle = "Small results, no artwork downloads, shorter timeouts.",
                checked = lowData,
                onCheckedChange = onLowDataChange
            )
            Spacer(Modifier.height(10.dp))
            SettingToggle(
                title = "Prefer low bitrate",
                subtitle = "Put lighter streams first so playback starts faster.",
                checked = preferLowBitrate,
                onCheckedChange = onPreferLowBitrateChange
            )
            Spacer(Modifier.height(12.dp))
            ChoiceChips(
                title = "Search history size",
                options = listOf(0, 5, 10, 20, 50),
                selected = maxHistory,
                label = { if (it == 0) "Off" else it.toString() },
                onSelect = onMaxHistoryChange
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "${searchHistory.size} saved search${if (searchHistory.size == 1) "" else "es"}",
                style = MaterialTheme.typography.bodyMedium,
                color = InkDim
            )
            TextButton(onClick = onClearHistory, enabled = searchHistory.isNotEmpty()) {
                Text("Clear search history", color = Accent)
            }
        }

        SettingCard(title = "Playback", subtitle = "Connection, buffering and volume.") {
            SettingToggle(
                title = "Auto-reconnect",
                subtitle = "Retry the same station after a network drop.",
                checked = autoReconnect,
                onCheckedChange = onAutoReconnectChange
            )
            Spacer(Modifier.height(10.dp))
            ChoiceChips(
                title = "Retry after",
                options = listOf(2, 5, 8, 15),
                selected = reconnectDelay,
                label = { "${it}s" },
                onSelect = onReconnectDelayChange
            )
            Spacer(Modifier.height(10.dp))
            ChoiceChips(
                title = "Stream buffer",
                options = listOf(50, 100, 150, 200),
                selected = bufferMb,
                label = { "$it MB" },
                onSelect = onBufferMbChange
            )
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Volume ${(volume * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium, color = InkDim, modifier = Modifier.weight(1f))
                IconButton(onClick = { onMutedChange(!muted) }) {
                    Icon(
                        if (muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = if (muted) "Unmute" else "Mute",
                        tint = if (muted) MaterialTheme.colorScheme.error else Accent
                    )
                }
            }
            Slider(
                value = if (muted) 0f else volume,
                onValueChange = { value ->
                    onVolumeChange(value)
                    if (muted && value > 0f) onMutedChange(false)
                },
                modifier = Modifier.fillMaxWidth(),
                colors = SliderDefaults.colors(
                    thumbColor = Accent,
                    activeTrackColor = Accent,
                    inactiveTrackColor = Border
                )
            )
            Spacer(Modifier.height(6.dp))
            ChoiceChips(
                title = "Sleep timer",
                options = listOf(0, 15, 30, 45, 60),
                selected = sleepMinutes,
                label = { if (it == 0) "Off" else "${it}m" },
                onSelect = onSleepChange
            )
        }

        SettingCard(title = "Shuffle discovery", subtitle = "I Feel Lucky mode — random stations by keyword.") {
            SettingToggle(
                title = "Auto-advance",
                subtitle = "Move to the next shuffle pick automatically.",
                checked = shuffleAutoAdvance,
                onCheckedChange = onShuffleAutoAdvanceChange
            )
            Spacer(Modifier.height(10.dp))
            ChoiceChips(
                title = "Change every",
                options = listOf(3, 5, 10, 15),
                selected = shuffleInterval,
                label = { "${it} min" },
                onSelect = onShuffleIntervalChange
            )
            Spacer(Modifier.height(10.dp))
            SettingToggle(
                title = "Avoid repeats",
                subtitle = "Skip stations already played in this shuffle run.",
                checked = shuffleRememberHistory,
                onCheckedChange = onShuffleRememberChange
            )
            Spacer(Modifier.height(10.dp))
            ChoiceChips(
                title = "Remember last",
                options = listOf(3, 5, 10),
                selected = shuffleHistorySize,
                label = { "$it stations" },
                onSelect = onShuffleHistorySizeChange
            )
        }

        SettingCard(title = "Favorites backup", subtitle = "Export or import your favorites as JSON. No account needed.") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onExportFavorites,
                    colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = MaterialTheme.colorScheme.onPrimary),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("Export") }
                Button(
                    onClick = onImportFavorites,
                    colors = ButtonDefaults.buttonColors(containerColor = Surface, contentColor = Accent),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Border)
                ) { Text("Import") }
            }
        }

        SettingCard(title = "Station management", subtitle = "Hidden stations stay out of search results.") {
            if (blockedStations.isEmpty()) {
                Text("No hidden stations.", style = MaterialTheme.typography.bodyMedium, color = InkDim)
            } else {
                blockedStations.forEach { station ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            station.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkDim,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { onUnblock(station) }) {
                            Text("Unhide", color = Accent)
                        }
                    }
                }
            }
        }

        SettingCard(title = "Updates", subtitle = "Checks GitHub Releases and opens the release page. No silent install.") {
            OutlinedTextField(
                value = urlDraft,
                onValueChange = {
                    urlDraft = it
                    onUpdateUrlChange(it)
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("GitHub repo or releases URL") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Accent,
                    unfocusedBorderColor = Border,
                    cursorColor = Accent,
                )
            )
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onCheckForUpdates,
                colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = MaterialTheme.colorScheme.onPrimary),
                shape = RoundedCornerShape(12.dp)
            ) { Text("Check for updates") }
        }

        SettingCard(
            title = "Experimental (Low-Bandwidth)",
            subtitle = "Tips & controls for 2G / weak connections."
        ) {
            Text(
                "• Auto Low-Bitrate Priority: When Low Data mode is on, searches and smart discovery automatically sort lowest-bitrate working streams (32–64 kbps) first.\n" +
                    "• Smaller Stream Buffer: Set Stream Buffer to 50 MB above for faster startup on slow networks, or 150–200 MB on unstable mobile data.\n" +
                    "• Mono / Speech Legibility: AAC+ and 48–64 kbps streams preserve clear voice & music at ~20–30 MB/hour.",
                style = MaterialTheme.typography.bodyMedium,
                color = InkDim
            )
        }

        SettingCard(title = "Community & Ideology", subtitle = "Open, ad-free planetary radio.") {
            val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
            Text(
                "Tricklenet Planetary Radio is built to be lightweight, ad-free, and respectful of your data and battery — no accounts, no tracking, just direct streams from around the world.",
                style = MaterialTheme.typography.bodyMedium,
                color = InkDim
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { uriHandler.openUri("https://t.me/Fellow_cultivators_chat_group") },
                    colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = MaterialTheme.colorScheme.onPrimary),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("Join Telegram") }
                androidx.compose.material3.OutlinedButton(
                    onClick = { uriHandler.openUri("https://github.com/ImmortalBeggar/tricklenet-planetary-radio") },
                    shape = RoundedCornerShape(12.dp)
                ) { Text("Star on GitHub") }
            }
        }

        SettingCard(title = "Diagnostics (Doctor)", subtitle = "Device, network & permission snapshot.") {
            val ctx = androidx.compose.ui.platform.LocalContext.current
            val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
            val notifyOk = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                androidx.core.content.ContextCompat.checkSelfPermission(
                    ctx,
                    android.Manifest.permission.POST_NOTIFICATIONS
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            } else true
            val cm = ctx.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
            val caps = cm.getNetworkCapabilities(cm.activeNetwork)
            val netLabel = when {
                caps == null -> "Offline"
                caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
                else -> "Connected"
            }
            val report = buildString {
                appendLine("App: Tricklenet Planetary Radio v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})")
                appendLine("Package: ${ctx.packageName}")
                appendLine("Device: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL} (Android ${android.os.Build.VERSION.RELEASE})")
                appendLine("Network: $netLabel | Low-data: $lowData | Buffer: $bufferMb MB")
                append("Notifications permission: ${if (notifyOk) "Granted" else "Denied"}")
            }
            Text(report, style = MaterialTheme.typography.bodySmall, color = InkDim)
            Spacer(Modifier.height(8.dp))
            androidx.compose.material3.OutlinedButton(
                onClick = { clipboard.setText(androidx.compose.ui.text.AnnotatedString(report)) },
                shape = RoundedCornerShape(12.dp)
            ) { Text("Copy diagnostics") }
        }

        SettingCard(title = "About & credits", subtitle = null) {
            Text("Tricklenet Planetary Radio 💦🌍📻 v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(6.dp))
            Text(
                "Android app by Gorky Abrol (pen name: Immortal Beggar).",
                style = MaterialTheme.typography.bodyMedium,
                color = InkDim
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "An unofficial Android radio app inspired by TERA (terminal radio) by Shinichi Okada (shinokada).",
                style = MaterialTheme.typography.bodyMedium,
                color = InkDim
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Powered by the Radio Browser directory. Streams come directly from stations — no account, no tracking, no heavy backend.",
                style = MaterialTheme.typography.bodyMedium,
                color = InkDim
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Open source (MIT License). Original TERA: https://github.com/shinokada/tera",
                style = MaterialTheme.typography.bodyMedium,
                color = InkMuted
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Upgrades: Android apps cannot silently replace themselves. Publish a signed release APK/AAB, bump versionCode each build, " +
                    "and distribute through GitHub Releases, F-Droid or the Play Store. This app's update check opens the latest release page.",
                style = MaterialTheme.typography.bodyMedium,
                color = InkMuted
            )
        }

        Spacer(Modifier.height(80.dp))
    }
}

@Composable
private fun SettingToggle(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = InkMuted)
        }
        Spacer(Modifier.size(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Accent,
                checkedTrackColor = Accent.copy(alpha = 0.35f),
                uncheckedThumbColor = InkMuted,
            )
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChoiceChips(
    title: String,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
) {
    Text(title, style = MaterialTheme.typography.labelMedium, color = InkMuted)
    Spacer(Modifier.height(6.dp))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { option ->
            FilterChip(
                selected = selected == option,
                onClick = { onSelect(option) },
                label = { Text(label(option)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Accent.copy(alpha = 0.2f),
                    selectedLabelColor = Accent,
                    containerColor = Surface,
                    labelColor = InkDim,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected == option,
                    selectedBorderColor = Accent.copy(alpha = 0.5f),
                    borderColor = Border,
                )
            )
        }
    }
}

@Composable
private fun SettingCard(title: String, subtitle: String?, content: @Composable () -> Unit) {
    Surface(
        color = Surface,
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (subtitle != null) {
                Spacer(Modifier.height(4.dp))
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = InkDim)
            }
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, backgroundColor = 0xFF0B0F12)
@Composable
private fun SettingsScreenPreview() {
    com.tera.radio.ui.theme.TeraTheme {
        SettingsScreen(
            lowData = true,
            preferLowBitrate = false,
            sleepMinutes = 0,
            autoReconnect = true,
            reconnectDelay = 8,
            bufferMb = 200,
            volume = 0.74f,
            muted = false,
            shuffleAutoAdvance = true,
            shuffleInterval = 5,
            shuffleRememberHistory = true,
            shuffleHistorySize = 5,
            maxHistory = 10,
            searchHistory = emptyList(),
            blockedStations = emptyList(),
            themeMode = ThemeMode.DARK,
            updateUrl = "",
            onLowDataChange = {},
            onPreferLowBitrateChange = {},
            onSleepChange = {},
            onAutoReconnectChange = {},
            onReconnectDelayChange = {},
            onBufferMbChange = {},
            onVolumeChange = {},
            onMutedChange = {},
            onShuffleAutoAdvanceChange = {},
            onShuffleIntervalChange = {},
            onShuffleRememberChange = {},
            onShuffleHistorySizeChange = {},
            onMaxHistoryChange = {},
            onClearHistory = {},
            onUnblock = {},
            onThemeModeChange = {},
            onExportFavorites = {},
            onImportFavorites = {},
            onUpdateUrlChange = {},
            onCheckForUpdates = {},
        )
    }
}
