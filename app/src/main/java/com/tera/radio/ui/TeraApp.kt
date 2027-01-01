package com.tera.radio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tera.radio.BuildConfig
import com.tera.radio.data.ArtworkMode
import com.tera.radio.data.DataMode
import com.tera.radio.data.PlaybackMode
import com.tera.radio.data.RadioLog
import com.tera.radio.data.RadioRepository
import com.tera.radio.data.Station
import com.tera.radio.player.RadioPlayer
import com.tera.radio.ui.components.StationDetailsDialog
import com.tera.radio.ui.screens.DoctorScreen
import com.tera.radio.ui.screens.HomeScreen
import com.tera.radio.ui.screens.NowScreen
import com.tera.radio.ui.screens.SearchScreen
import com.tera.radio.ui.screens.SettingsScreen
import com.tera.radio.ui.theme.Accent
import com.tera.radio.ui.theme.AccentDim
import com.tera.radio.ui.theme.Bg
import com.tera.radio.ui.theme.InkMuted
import com.tera.radio.ui.theme.Surface2
import com.tera.radio.ui.theme.ThemeMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class Tab(val label: String) {
    Home("Home"), Search("Search"), Now("Now"), Doctor("Doctor"), Settings("Settings")
}

@Composable
fun TeraApp(
    repo: RadioRepository,
    player: RadioPlayer,
    initialStreamUrl: String? = null,
) {
    var tab by rememberSaveable { mutableStateOf(Tab.Home) }
    val playerState by player.state.collectAsState()

    val favorites by repo.favorites.collectAsState(initial = emptyList())
    val recents by repo.recents.collectAsState(initial = emptyList())
    val playCounts by repo.playCounts.collectAsState(initial = emptyMap())
    val lowData by repo.lowData.collectAsState(initial = true)
    val preferLowBitrate by repo.preferLowBitrate.collectAsState(initial = true)
    val sleepMinutes by repo.sleepMinutes.collectAsState(initial = 0)
    val autoReconnect by repo.autoReconnect.collectAsState(initial = true)
    val reconnectDelay by repo.reconnectDelay.collectAsState(initial = 8)
    val bufferMb by repo.bufferMb.collectAsState(initial = 150)
    val savedVolume by repo.volume.collectAsState(initial = 1f)
    val savedMuted by repo.muted.collectAsState(initial = false)
    val shuffleAutoAdvance by repo.shuffleAutoAdvance.collectAsState(initial = false)
    val shuffleInterval by repo.shuffleInterval.collectAsState(initial = 5)
    val shuffleRememberHistory by repo.shuffleRememberHistory.collectAsState(initial = true)
    val shuffleHistorySize by repo.shuffleHistorySize.collectAsState(initial = 5)
    val maxHistory by repo.maxHistory.collectAsState(initial = 10)
    val searchHistory by repo.searchHistory.collectAsState(initial = emptyList())
    val blockedStations by repo.blockedStations.collectAsState(initial = emptyList())
    val themeModeName by repo.themeMode.collectAsState(initial = "DARK")
    val themeMode = runCatching { ThemeMode.valueOf(themeModeName) }.getOrDefault(ThemeMode.DARK)
    val dataMode by repo.dataMode.collectAsState(initial = DataMode.AUTO)
    val artworkMode by repo.artworkMode.collectAsState(initial = ArtworkMode.WIFI_ONLY)
    val monoAudio by repo.monoAudio.collectAsState(initial = false)
    val fastStartBuffer by repo.fastStartBuffer.collectAsState(initial = false)
    val playbackMode by repo.playbackMode.collectAsState(initial = PlaybackMode.SERIAL)
    val loadArtwork = remember(artworkMode, dataMode) { repo.shouldLoadArtwork(artworkMode, dataMode) }
    val effectiveLowData = lowData || dataMode == DataMode.NANO ||
        (dataMode == DataMode.AUTO && repo.networkProfile() == com.tera.radio.data.NetProfile.CONSTRAINED_2G)
    val updateUrl by repo.updateUrl.collectAsState(initial = "https://github.com/ImmortalBeggar/tricklenet-planetary-radio/releases")

    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val clipboard = LocalClipboardManager.current
    val context = androidx.compose.ui.platform.LocalContext.current

    var detailsStation by remember { mutableStateOf<Station?>(null) }
    var availableUpdate by remember { mutableStateOf<com.tera.radio.data.AppUpdater.UpdateInfo?>(null) }
    var broadcast by remember { mutableStateOf<com.tera.radio.data.AppUpdater.BroadcastMessage?>(null) }
    val updater = remember { com.tera.radio.data.AppUpdater(context.applicationContext) }
    var shuffleQueue by remember { mutableStateOf<List<Station>>(emptyList()) }
    var shuffleIndex by remember { mutableStateOf(-1) }
    val shufflePlayed = remember { linkedSetOf<String>() }
    var shufflePlayedVersion by remember { mutableStateOf(0) }

    LaunchedEffect(initialStreamUrl) {
        if (!initialStreamUrl.isNullOrBlank()) {
            val externalStation = Station(
                name = initialStreamUrl.substringAfterLast('/').ifBlank { "External Stream" },
                url = initialStreamUrl,
                urlResolved = initialStreamUrl,
                tags = "external"
            )
            player.play(externalStation)
        }
    }

    LaunchedEffect(Unit) {
        updater.checkForUpdate().onSuccess { info ->
            if (info != null) availableUpdate = info
        }
        updater.fetchBroadcast().onSuccess { msg ->
            if (msg != null) broadcast = msg
        }
    }

    LaunchedEffect(playerState.current?.stationuuid, playerState.isPlaying) {
        com.tera.radio.widget.RadioWidgetProvider.updateState(
            context.applicationContext,
            playerState.current?.name,
            playerState.isPlaying
        )
    }

    availableUpdate?.let { info ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { availableUpdate = null },
            title = { Text("Update v${info.versionName} available") },
            text = {
                Text(
                    info.notes.ifBlank {
                        "A new version of Tricklenet Planetary Radio is ready to download to your Downloads folder and install."
                    }
                )
            },
            confirmButton = {
                androidx.compose.material3.Button(
                    onClick = {
                        if (info.apkUrl != null) {
                            updater.downloadAndInstall(info)
                            scope.launch { snackbar.showSnackbar("Downloading v${info.versionName} to Downloads…") }
                        } else {
                            context.startActivity(
                                android.content.Intent(
                                    android.content.Intent.ACTION_VIEW,
                                    android.net.Uri.parse(info.htmlUrl)
                                )
                            )
                        }
                        availableUpdate = null
                    }
                ) { Text(if (info.apkUrl != null) "Download & Install" else "Open Release") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { availableUpdate = null }) {
                    Text("Later")
                }
            }
        )
    }

    fun notify(text: String) {
        scope.launch { snackbar.showSnackbar(text) }
    }

    fun checkForUpdates() {
        scope.launch {
            notify("Checking for updates…")
            val result = repo.checkLatestRelease(updateUrl)
            result.onSuccess { latest ->
                if (latest == null) {
                    notify("No published release found at that URL.")
                } else if (repo.isNewerVersion(latest.versionName, BuildConfig.VERSION_NAME)) {
                    notify("Update ${latest.versionName} available — opening release page")
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(latest.htmlUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }.onFailure { notify("Could not open browser.") }
                } else {
                    notify("You are up to date (v${BuildConfig.VERSION_NAME}).")
                }
            }.onFailure { err ->
                notify(err.message ?: "Update check failed.")
            }
        }
    }

    LaunchedEffect(autoReconnect, reconnectDelay, bufferMb, savedVolume, savedMuted, fastStartBuffer, monoAudio) {
        player.configure(autoReconnect, reconnectDelay, bufferMb, savedVolume, savedMuted, fastStartBuffer, monoAudio)
    }

    // Sleep timer: counts down only while audio is actually playing.
    var sleepRemainingSec by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(sleepMinutes) {
        sleepRemainingSec = if (sleepMinutes > 0) sleepMinutes * 60 else null
    }
    LaunchedEffect(playerState.isPlaying, sleepRemainingSec) {
        if (!playerState.isPlaying || sleepRemainingSec == null || sleepRemainingSec!! <= 0) return@LaunchedEffect
        while ((sleepRemainingSec ?: 0) > 0 && playerState.isPlaying) {
            delay(1000)
            sleepRemainingSec = (sleepRemainingSec ?: 0) - 1
        }
        if ((sleepRemainingSec ?: 0) <= 0) {
            player.stop()
            repo.setSleepMinutes(0)
            sleepRemainingSec = null
        }
    }

    fun markShufflePlayed(station: Station) {
        if (!shuffleRememberHistory) return
        shufflePlayed.remove(station.stationuuid)
        shufflePlayed.add(station.stationuuid)
        while (shufflePlayed.size > shuffleHistorySize) {
            shufflePlayed.remove(shufflePlayed.iterator().next())
        }
        shufflePlayedVersion++
    }

    fun nextShuffleIndex(): Int? {
        if (shuffleQueue.isEmpty()) return null
        var candidate = if (shuffleIndex < 0) 0 else shuffleIndex + 1
        if (candidate >= shuffleQueue.size) return null
        if (shuffleRememberHistory) {
            while (candidate < shuffleQueue.size && shufflePlayed.contains(shuffleQueue[candidate].stationuuid)) {
                candidate++
            }
            if (candidate >= shuffleQueue.size) return null
        }
        return candidate
    }

    fun playStation(station: Station) {
        player.play(station)
        val index = shuffleQueue.indexOfFirst { it.stationuuid == station.stationuuid }
        if (index >= 0) {
            shuffleIndex = index
            markShufflePlayed(station)
        }
        scope.launch { repo.markPlayed(station) }
    }

    fun playShuffleNext() {
        val index = nextShuffleIndex()
        if (index == null) {
            notify("No more unplayed stations in this shuffle list.")
            return
        }
        val station = shuffleQueue[index]
        shuffleIndex = index
        playStation(station)
    }

    fun playShufflePrevious() {
        if (shuffleQueue.isEmpty()) return
        val index = (shuffleIndex - 1).coerceAtLeast(0)
        shuffleIndex = index
        playStation(shuffleQueue[index])
    }

    // TUI-like auto-advance for shuffle discovery.
    LaunchedEffect(
        shuffleAutoAdvance,
        shuffleInterval,
        shuffleQueue,
        shuffleIndex,
        shufflePlayedVersion,
        playerState.isPlaying,
        playerState.current?.stationuuid,
    ) {
        if (!shuffleAutoAdvance || shuffleQueue.isEmpty() || !playerState.isPlaying) return@LaunchedEffect
        delay(shuffleInterval * 60_000L)
        playShuffleNext()
    }

    Scaffold(
        containerColor = Bg,
        snackbarHost = { SnackbarHost(hostState = snackbar) },
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "TRICKLENET",
                        style = MaterialTheme.typography.titleLarge,
                        color = Accent,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                    Text("Planetary Radio 💦🌍📻", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                }
                if (effectiveLowData) {
                    DataBadge()
                }
            }
        },
        bottomBar = {
            Column {
                NowPlayingBar(
                    state = playerState,
                    loadArtwork = loadArtwork,
                    sleepRemainingSec = sleepRemainingSec,
                    canGoNext = nextShuffleIndex() != null,
                    onOpenNow = { tab = Tab.Now },
                    onTogglePlay = { player.togglePause() },
                    onNext = { playShuffleNext() },
                    onStop = { player.stop(); scope.launch { repo.setSleepMinutes(0) } },
                )
                NavigationBar(containerColor = Surface2, tonalElevation = 0.dp) {
                    val items = listOf(
                        Tab.Home to Icons.Rounded.Home,
                        Tab.Search to Icons.Rounded.Search,
                        Tab.Now to Icons.Rounded.GraphicEq,
                        Tab.Doctor to Icons.Rounded.MonitorHeart,
                        Tab.Settings to Icons.Rounded.Settings
                    )
                    items.forEach { (t, icon) ->
                        NavigationBarItem(
                            selected = tab == t,
                            onClick = { tab = t },
                            icon = { Icon(icon, contentDescription = t.label) },
                            label = { Text(t.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Accent,
                                selectedTextColor = Accent,
                                indicatorColor = AccentDim.copy(alpha = 0.35f),
                                unselectedIconColor = InkMuted,
                                unselectedTextColor = InkMuted,
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            Column(Modifier.fillMaxSize()) {
                broadcast?.let { msg ->
                    androidx.compose.material3.Surface(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                        color = Surface2,
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Accent.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                if (msg.title.isNotBlank()) {
                                    Text(msg.title, style = MaterialTheme.typography.labelLarge, color = Accent, fontWeight = FontWeight.SemiBold)
                                }
                                if (msg.message.isNotBlank()) {
                                    Text(msg.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (msg.ctaUrl.isNotBlank()) {
                                androidx.compose.material3.TextButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                android.content.Intent(
                                                    android.content.Intent.ACTION_VIEW,
                                                    android.net.Uri.parse(msg.ctaUrl)
                                                )
                                            )
                                        }
                                    }
                                ) { Text(msg.ctaLabel.ifBlank { "Open" }, color = Accent) }
                            }
                            androidx.compose.material3.IconButton(onClick = { broadcast = null }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = InkMuted)
                            }
                        }
                    }
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when (tab) {
                Tab.Home -> HomeScreen(
                    favorites = favorites,
                    recents = recents,
                    playCounts = playCounts,
                    currentId = playerState.current?.stationuuid,
                    isPlaying = playerState.isPlaying,
                    loadArtwork = loadArtwork,
                    onPlay = ::playStation,
                    onToggleFavorite = { s -> scope.launch { repo.toggleFavorite(s) } },
                    onOpenDetails = { detailsStation = it },
                    onGoSearch = { tab = Tab.Search },
                    onAddCustomStation = { name, url, country, tags ->
                        scope.launch {
                            val station = repo.addCustomStation(name, url, country, tags)
                            playStation(station)
                            notify("Added ${station.name}")
                        }
                    },
                    onRemoveRecent = { s -> scope.launch { repo.removeRecent(s.stationuuid) } },
                    onClearRecents = { scope.launch { repo.clearRecents(); notify("Cleared recently played") } },
                    onClearFavorites = { scope.launch { repo.clearFavorites(); notify("Cleared favorites") } },
                    onPreloadLanguages = { langs, tags, custom ->
                        scope.launch {
                            notify("Loading starter stations…")
                            val count = repo.preloadLibrary(langs, tags, custom)
                            notify(if (count > 0) "Loaded $count starter stations" else "Starter stations already loaded")
                        }
                    }
                )
                Tab.Search -> SearchScreen(
                    repo = repo,
                    lowData = effectiveLowData,
                    favorites = favorites,
                    currentId = playerState.current?.stationuuid,
                    isPlaying = playerState.isPlaying,
                    loadArtwork = loadArtwork,
                    searchHistory = searchHistory,
                    onPlay = ::playStation,
                    onToggleFavorite = { s -> scope.launch { repo.toggleFavorite(s) } },
                    onOpenDetails = { detailsStation = it },
                    onShuffle = { picks ->
                        shuffleQueue = picks
                        shuffleIndex = -1
                        shufflePlayed.clear()
                        shufflePlayedVersion++
                        notify("Shuffle ready: ${picks.size} stations")
                    }
                )
                Tab.Now -> NowScreen(
                    state = playerState,
                    loadArtwork = loadArtwork,
                    isFavorite = playerState.current?.let { c -> favorites.any { it.stationuuid == c.stationuuid } } ?: false,
                    playbackMode = playbackMode,
                    sleepRemainingSec = sleepRemainingSec,
                    canGoPrevious = shuffleIndex > 0,
                    canGoNext = nextShuffleIndex() != null,
                    onTogglePlay = { player.togglePause() },
                    onStop = { player.stop(); scope.launch { repo.setSleepMinutes(0) } },
                    onPrevious = { playShufflePrevious() },
                    onNext = { playShuffleNext() },
                    onCycleMode = {
                        val nextMode = playbackMode.next()
                        scope.launch { repo.setPlaybackMode(nextMode) }
                        notify("Mode: ${nextMode.label}")
                    },
                    onToggleFavorite = { s -> scope.launch { repo.toggleFavorite(s) } },
                    onOpenDetails = { detailsStation = it },
                    onShare = { st ->
                        val send = Intent(Intent.ACTION_SEND).setType("text/plain")
                            .putExtra(Intent.EXTRA_SUBJECT, st.name)
                            .putExtra(Intent.EXTRA_TEXT, "Listen to ${st.name} on Tricklenet Planetary Radio:\n${st.streamUrl()}")
                        runCatching { context.startActivity(Intent.createChooser(send, "Share station")) }
                    },
                    onToggleMute = { scope.launch { repo.setMuted(!savedMuted) } },
                    onVolumeChange = { value -> scope.launch { repo.setVolume(value) } },
                    onGoHome = { tab = Tab.Home }
                )
                Tab.Doctor -> DoctorScreen(
                    repo = repo,
                    dataMode = dataMode,
                    artworkMode = artworkMode,
                    favoritesCount = favorites.size,
                    recentsCount = recents.size,
                    blockedCount = blockedStations.size,
                    playerState = playerState,
                    onRefreshBroadcast = {
                        scope.launch {
                            updater.fetchBroadcast().onSuccess { msg ->
                                broadcast = msg
                                notify(if (msg != null) "Broadcast refreshed" else "No active broadcast")
                            }.onFailure { err ->
                                RadioLog.e("broadcast", err.message ?: "fetch failed")
                                notify("Broadcast refresh failed")
                            }
                        }
                    },
                    onNotify = ::notify
                )
                Tab.Settings -> SettingsScreen(
                    lowData = lowData,
                    preferLowBitrate = preferLowBitrate,
                    sleepMinutes = sleepMinutes,
                    autoReconnect = autoReconnect,
                    reconnectDelay = reconnectDelay,
                    bufferMb = bufferMb,
                    volume = savedVolume,
                    muted = savedMuted,
                    shuffleAutoAdvance = shuffleAutoAdvance,
                    shuffleInterval = shuffleInterval,
                    shuffleRememberHistory = shuffleRememberHistory,
                    shuffleHistorySize = shuffleHistorySize,
                    maxHistory = maxHistory,
                    searchHistory = searchHistory,
                    blockedStations = blockedStations,
                    themeMode = themeMode,
                    dataMode = dataMode,
                    artworkMode = artworkMode,
                    monoAudio = monoAudio,
                    fastStartBuffer = fastStartBuffer,
                    updateUrl = updateUrl,
                    onLowDataChange = { scope.launch { repo.setLowData(it) } },
                    onPreferLowBitrateChange = { scope.launch { repo.setPreferLowBitrate(it) } },
                    onDataModeChange = { scope.launch { repo.setDataMode(it) } },
                    onArtworkModeChange = { scope.launch { repo.setArtworkMode(it) } },
                    onMonoAudioChange = { scope.launch { repo.setMonoAudio(it) } },
                    onFastStartBufferChange = { scope.launch { repo.setFastStartBuffer(it) } },
                    onSleepChange = { scope.launch { repo.setSleepMinutes(it) } },
                    onAutoReconnectChange = { scope.launch { repo.setAutoReconnect(it) } },
                    onReconnectDelayChange = { scope.launch { repo.setReconnectDelay(it) } },
                    onBufferMbChange = { scope.launch { repo.setBufferMb(it) } },
                    onVolumeChange = { value -> scope.launch { repo.setVolume(value) } },
                    onMutedChange = { value -> scope.launch { repo.setMuted(value) } },
                    onShuffleAutoAdvanceChange = { scope.launch { repo.setShuffleAutoAdvance(it) } },
                    onShuffleIntervalChange = { scope.launch { repo.setShuffleInterval(it) } },
                    onShuffleRememberChange = { scope.launch { repo.setShuffleRememberHistory(it) } },
                    onShuffleHistorySizeChange = { scope.launch { repo.setShuffleHistorySize(it) } },
                    onMaxHistoryChange = { scope.launch { repo.setMaxHistory(it) } },
                    onClearHistory = {
                        scope.launch {
                            repo.clearSearchHistory()
                            notify("Search history cleared")
                        }
                    },
                    onUnblock = { station ->
                        scope.launch {
                            repo.unblockStation(station)
                            notify("${station.name} unhidden")
                        }
                    },
                    onThemeModeChange = { mode -> scope.launch { repo.setThemeMode(mode.name) } },
                    onUpdateUrlChange = { url -> scope.launch { repo.setUpdateUrl(url) } },
                    onCheckForUpdates = ::checkForUpdates,
                    onExportFavorites = {
                        scope.launch {
                            val json = repo.exportFavoritesJson()
                            clipboard.setText(AnnotatedString(json))
                            notify("Favorites JSON copied to clipboard")
                        }
                    },
                    onImportFavorites = {
                        scope.launch {
                            val raw = clipboard.getText()?.text?.toString().orEmpty()
                            if (raw.isBlank()) {
                                notify("Copy favorites JSON to the clipboard first")
                            } else {
                                val result = repo.importFavoritesJson(raw)
                                result.onSuccess { count -> notify("$count favorites imported") }
                                    .onFailure { err -> notify(err.message ?: "Import failed") }
                            }
                        }
                    },
                )
            }
            }

            detailsStation?.let { station ->
                StationDetailsDialog(
                    station = station,
                    repo = repo,
                    isFavorite = favorites.any { it.stationuuid == station.stationuuid },
                    onDismiss = { detailsStation = null },
                    onPlay = { playStation(station) },
                    onToggleFavorite = { scope.launch { repo.toggleFavorite(station) } },
                    onMessage = { message -> notify(message) },
                )
            }
            }
        }
    }
}

@Composable
private fun DataBadge() {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(AccentDim.copy(alpha = 0.35f))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Wifi, contentDescription = null, tint = Accent, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text("Low data", color = Accent, style = MaterialTheme.typography.labelMedium)
    }
}
