package com.tera.radio.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.tera.radio.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private val Context.radioDataStore by preferencesDataStore(name = "tera_radio")

data class SearchEntry(val query: String, val mode: SearchMode, val at: Long = System.currentTimeMillis())

enum class SearchMode(val label: String, val hint: String) {
    NAME("Name", "Station name"),
    TAG("Tag", "Genre or tag"),
    LANGUAGE("Language", "Language name"),
    COUNTRY("Country", "Country name or code"),
    STATE("State", "State or region"),
}

enum class BitrateFilter(val label: String) {
    ALL("Any"),
    LOW("Low ≤64"),
    MEDIUM("Medium 96–128"),
    HIGH("High ≥192");

    fun matches(bitrate: Int): Boolean = when (this) {
        ALL -> true
        LOW -> bitrate in 1..64
        MEDIUM -> bitrate in 65..192
        HIGH -> bitrate >= 192
    }
}

enum class DataMode(val label: String, val desc: String) {
    AUTO("Auto (Smart)", "Detects 2G/metered links and auto-switches to low bitrate"),
    NANO("Nano (2G)", "Smallest payloads, 32–64 kbps first, no artwork"),
    LEAN("Lean", "Balanced sync, cached artwork on Wi-Fi"),
    RICH("Wi-Fi Rich", "Full search limits and artwork"),
}

enum class ArtworkMode(val label: String) {
    OFF("Off"),
    WIFI_ONLY("Wi-Fi only"),
    ALWAYS("Always"),
}

enum class PlaybackMode(val label: String, val description: String) {
    SERIAL("Serial", "Plays through list in order"),
    REPEAT_ONE("Repeat one", "Keeps current station"),
    LOOP("Loop", "Wraps back to the top"),
    SHUFFLE("Shuffle", "Picks randomly");

    fun next(): PlaybackMode = entries[(ordinal + 1) % entries.size]
}

enum class NetProfile(val label: String) {
    OFFLINE("Offline"),
    CONSTRAINED_2G("Constrained / 2G"),
    CELLULAR("Cellular"),
    WIFI_FAST("Wi-Fi / Fast"),
}

class RadioRepository(private val context: Context) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .callTimeout(15, TimeUnit.SECONDS)
        .build()

    private val favoritesKey = stringPreferencesKey("favorites_json")
    private val recentsKey = stringPreferencesKey("recents_json")
    private val playCountsKey = stringPreferencesKey("play_counts_json")
    private val blockedKey = stringPreferencesKey("blocked_json")
    private val searchHistoryKey = stringPreferencesKey("search_history_json")

    private val sleepMinutesKey = intPreferencesKey("sleep_minutes")
    private val lowDataKey = booleanPreferencesKey("low_data")
    private val preferLowBitrateKey = booleanPreferencesKey("prefer_low_bitrate")
    private val maxHistoryKey = intPreferencesKey("max_search_history")
    private val autoReconnectKey = booleanPreferencesKey("auto_reconnect")
    private val reconnectDelayKey = intPreferencesKey("reconnect_delay")
    private val bufferMbKey = intPreferencesKey("buffer_mb")
    private val shuffleAutoAdvanceKey = booleanPreferencesKey("shuffle_auto_advance")
    private val shuffleIntervalKey = intPreferencesKey("shuffle_interval_minutes")
    private val shuffleRememberKey = booleanPreferencesKey("shuffle_remember_history")
    private val shuffleHistorySizeKey = intPreferencesKey("shuffle_history_size")
    private val volumeKey = floatPreferencesKey("volume")
    private val mutedKey = booleanPreferencesKey("muted")
    private val lastServerKey = stringPreferencesKey("last_server")
    private val updateUrlKey = stringPreferencesKey("update_url")
    val defaultUpdateUrl = "https://github.com/ImmortalBeggar/tricklenet-planetary-radio/releases"
    private val cachedTopKey = stringPreferencesKey("cached_top_json")
    private val themeKey = stringPreferencesKey("theme_mode")
    private val dataModeKey = stringPreferencesKey("data_mode")
    private val artworkModeKey = stringPreferencesKey("artwork_mode")
    private val monoAudioKey = booleanPreferencesKey("mono_audio")
    private val fastStartKey = booleanPreferencesKey("fast_start_buffer")
    private val playbackModeKey = stringPreferencesKey("playback_mode")

    private val servers = listOf(
        "https://de1.api.radio-browser.info",
        "https://nl1.api.radio-browser.info",
        "https://at1.api.radio-browser.info",
        "https://all.api.radio-browser.info",
    )

    val favorites: Flow<List<Station>> = context.radioDataStore.data.map { prefs ->
        Station.listFromJson(prefs[favoritesKey] ?: "[]")
    }
    val recents: Flow<List<Station>> = context.radioDataStore.data.map { prefs ->
        Station.listFromJson(prefs[recentsKey] ?: "[]")
    }
    val playCounts: Flow<Map<String, Int>> = context.radioDataStore.data.map { prefs ->
        parseCounts(prefs[playCountsKey] ?: "{}")
    }
    val blockedStations: Flow<List<Station>> = context.radioDataStore.data.map { prefs ->
        Station.listFromJson(prefs[blockedKey] ?: "[]")
    }
    val searchHistory: Flow<List<SearchEntry>> = context.radioDataStore.data.map { prefs ->
        parseSearchHistory(prefs[searchHistoryKey] ?: "[]")
    }

    val sleepMinutes: Flow<Int> = context.radioDataStore.data.map { it[sleepMinutesKey] ?: 0 }
    val lowData: Flow<Boolean> = context.radioDataStore.data.map { it[lowDataKey] ?: true }
    val preferLowBitrate: Flow<Boolean> = context.radioDataStore.data.map { it[preferLowBitrateKey] ?: true }
    val maxHistory: Flow<Int> = context.radioDataStore.data.map { it[maxHistoryKey] ?: 10 }
    val autoReconnect: Flow<Boolean> = context.radioDataStore.data.map { it[autoReconnectKey] ?: true }
    val reconnectDelay: Flow<Int> = context.radioDataStore.data.map { it[reconnectDelayKey] ?: 8 }
    val bufferMb: Flow<Int> = context.radioDataStore.data.map { it[bufferMbKey] ?: 150 }
    val shuffleAutoAdvance: Flow<Boolean> = context.radioDataStore.data.map { it[shuffleAutoAdvanceKey] ?: false }
    val shuffleInterval: Flow<Int> = context.radioDataStore.data.map { it[shuffleIntervalKey] ?: 5 }
    val shuffleRememberHistory: Flow<Boolean> = context.radioDataStore.data.map { it[shuffleRememberKey] ?: true }
    val shuffleHistorySize: Flow<Int> = context.radioDataStore.data.map { it[shuffleHistorySizeKey] ?: 5 }
    val volume: Flow<Float> = context.radioDataStore.data.map { (it[volumeKey] ?: 1f).coerceIn(0f, 1f) }
    val muted: Flow<Boolean> = context.radioDataStore.data.map { it[mutedKey] ?: false }
    val themeMode: Flow<String> = context.radioDataStore.data.map { it[themeKey] ?: "dark" }
    val updateUrl: Flow<String> = context.radioDataStore.data.map { it[updateUrlKey] ?: defaultUpdateUrl }
    val dataMode: Flow<DataMode> = context.radioDataStore.data.map { prefs ->
        runCatching { DataMode.valueOf(prefs[dataModeKey] ?: "AUTO") }.getOrDefault(DataMode.AUTO)
    }
    val artworkMode: Flow<ArtworkMode> = context.radioDataStore.data.map { prefs ->
        runCatching { ArtworkMode.valueOf(prefs[artworkModeKey] ?: "WIFI_ONLY") }.getOrDefault(ArtworkMode.WIFI_ONLY)
    }
    val monoAudio: Flow<Boolean> = context.radioDataStore.data.map { it[monoAudioKey] ?: false }
    val fastStartBuffer: Flow<Boolean> = context.radioDataStore.data.map { it[fastStartKey] ?: false }
    val playbackMode: Flow<PlaybackMode> = context.radioDataStore.data.map { prefs ->
        runCatching { PlaybackMode.valueOf(prefs[playbackModeKey] ?: "SERIAL") }.getOrDefault(PlaybackMode.SERIAL)
    }

    suspend fun setSleepMinutes(min: Int) = edit { it[sleepMinutesKey] = min.coerceAtLeast(0) }
    suspend fun setLowData(enabled: Boolean) = edit { it[lowDataKey] = enabled }
    suspend fun setPreferLowBitrate(enabled: Boolean) = edit { it[preferLowBitrateKey] = enabled }
    suspend fun setAutoReconnect(enabled: Boolean) = edit { it[autoReconnectKey] = enabled }
    suspend fun setReconnectDelay(seconds: Int) = edit { it[reconnectDelayKey] = seconds.coerceIn(1, 30) }
    suspend fun setBufferMb(mb: Int) = edit { it[bufferMbKey] = mb.coerceIn(10, 200) }
    suspend fun setShuffleAutoAdvance(enabled: Boolean) = edit { it[shuffleAutoAdvanceKey] = enabled }
    suspend fun setShuffleInterval(minutes: Int) = edit { it[shuffleIntervalKey] = minutes.coerceIn(1, 15) }
    suspend fun setShuffleRememberHistory(enabled: Boolean) = edit { it[shuffleRememberKey] = enabled }
    suspend fun setShuffleHistorySize(size: Int) = edit { it[shuffleHistorySizeKey] = size.coerceIn(3, 10) }
    suspend fun setVolume(value: Float) = edit { it[volumeKey] = value.coerceIn(0f, 1f) }
    suspend fun setMuted(value: Boolean) = edit { it[mutedKey] = value }
    suspend fun setMaxHistory(size: Int) = edit { it[maxHistoryKey] = size.coerceIn(0, 50) }
    suspend fun setThemeMode(mode: String) = edit { it[themeKey] = mode }
    suspend fun setUpdateUrl(url: String) = edit { it[updateUrlKey] = url.trim() }
    suspend fun setDataMode(mode: DataMode) = edit {
        it[dataModeKey] = mode.name
        it[lowDataKey] = mode == DataMode.NANO || (mode == DataMode.AUTO && networkProfile() == NetProfile.CONSTRAINED_2G)
    }
    suspend fun setArtworkMode(mode: ArtworkMode) = edit { it[artworkModeKey] = mode.name }
    suspend fun setMonoAudio(enabled: Boolean) = edit { it[monoAudioKey] = enabled }
    suspend fun setFastStartBuffer(enabled: Boolean) = edit { it[fastStartKey] = enabled }
    suspend fun setPlaybackMode(mode: PlaybackMode) = edit { it[playbackModeKey] = mode.name }

    fun networkProfile(): NetProfile {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return NetProfile.OFFLINE
        val net = cm.activeNetwork ?: return NetProfile.OFFLINE
        val caps = cm.getNetworkCapabilities(net) ?: return NetProfile.OFFLINE
        if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) return NetProfile.OFFLINE
        val downKbps = caps.linkDownstreamBandwidthKbps
        val isWifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        return when {
            downKbps in 1..400 -> NetProfile.CONSTRAINED_2G
            isWifi -> NetProfile.WIFI_FAST
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetProfile.CELLULAR
            else -> NetProfile.WIFI_FAST
        }
    }

    fun shouldLoadArtwork(artworkMode: ArtworkMode, dataMode: DataMode): Boolean {
        if (dataMode == DataMode.NANO) return false
        val profile = networkProfile()
        if (dataMode == DataMode.AUTO && profile == NetProfile.CONSTRAINED_2G) return false
        return when (artworkMode) {
            ArtworkMode.OFF -> false
            ArtworkMode.WIFI_ONLY -> profile == NetProfile.WIFI_FAST
            ArtworkMode.ALWAYS -> true
        }
    }

    suspend fun runDiagnosticsProbe(): String = withContext(Dispatchers.IO) {
        val profile = networkProfile()
        val rbStart = System.currentTimeMillis()
        val rbStatus = runCatching {
            val srv = pickServer()
            val req = Request.Builder()
                .url("$srv/json/stats")
                .header("User-Agent", "TricklenetRadio/${BuildConfig.VERSION_NAME} (Android)")
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) "OK (${System.currentTimeMillis() - rbStart} ms, $srv)"
                else "HTTP ${resp.code} ($srv)"
            }
        }.getOrElse { "FAIL: ${it.message}" }

        val ghStart = System.currentTimeMillis()
        val ghStatus = runCatching {
            val req = Request.Builder()
                .url("https://raw.githubusercontent.com/ImmortalBeggar/tricklenet-planetary-radio/master/broadcast.json")
                .header("User-Agent", "TricklenetRadio/${BuildConfig.VERSION_NAME} (Android)")
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) "OK (${System.currentTimeMillis() - ghStart} ms)"
                else "HTTP ${resp.code}"
            }
        }.getOrElse { "FAIL: ${it.message}" }

        val summary = "Net=${profile.label} | RadioBrowser=$rbStatus | GitHub=$ghStatus"
        RadioLog.i("diag", summary)
        summary
    }

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.radioDataStore.edit(block)
    }

    suspend fun toggleFavorite(station: Station) {
        edit { prefs ->
            val list = Station.listFromJson(prefs[favoritesKey] ?: "[]").toMutableList()
            val idx = list.indexOfFirst { it.stationuuid == station.stationuuid }
            if (idx >= 0) list.removeAt(idx) else list.add(0, station)
            prefs[favoritesKey] = Station.listToJson(list)
        }
    }

    suspend fun addCustomStation(
        name: String,
        url: String,
        country: String = "",
        tags: String = "custom",
    ): Station {
        val cleanUrl = url.trim()
        val station = Station(
            name = name.trim().ifBlank { cleanUrl },
            url = cleanUrl,
            urlResolved = cleanUrl,
            country = country.trim(),
            tags = tags.trim().ifBlank { "custom" },
        )
        edit { prefs ->
            val list = Station.listFromJson(prefs[favoritesKey] ?: "[]").toMutableList()
            list.add(0, station)
            prefs[favoritesKey] = Station.listToJson(list)
        }
        return station
    }

    suspend fun removeRecent(stationUuid: String) {
        edit { prefs ->
            val list = Station.listFromJson(prefs[recentsKey] ?: "[]")
                .filterNot { it.stationuuid == stationUuid }
            prefs[recentsKey] = Station.listToJson(list)
        }
    }

    suspend fun clearRecents() = edit { it.remove(recentsKey) }

    suspend fun clearFavorites() = edit { it.remove(favoritesKey) }

    /**
     * Loads curated global stations from `stations_preload.json` (or GitHub live copy)
     * matching [languages], [tags], and [customFilter], plus fetches top-voted working
     * low-bitrate stations live from Radio Browser when online.
     */
    suspend fun preloadLibrary(
        languages: Set<String>,
        tags: Set<String> = emptySet(),
        customFilter: String = "",
    ): Int = withContext(Dispatchers.IO) {
        val raw = runCatching {
            val req = Request.Builder()
                .url("https://raw.githubusercontent.com/ImmortalBeggar/tricklenet-planetary-radio/master/stations_preload.json")
                .header("User-Agent", "TricklenetRadio/${BuildConfig.VERSION_NAME} (Android)")
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string() else null
            }
        }.getOrNull() ?: context.assets.open("stations_preload.json").bufferedReader().use { it.readText() }

        val customTerms = customFilter.trim().lowercase().split(Regex("[,\\s]+")).filter { it.isNotBlank() }
        val allLangs = (languages + customTerms).map { it.lowercase() }.toSet()
        val allTags = tags.map { it.lowercase() }.toSet()

        val all = Station.listFromJson(raw).toMutableList()

        // Also query Radio Browser live for requested languages/tags so any world language works.
        if (allLangs.isNotEmpty() || allTags.isNotEmpty()) {
            allLangs.take(4).forEach { lang ->
                val live = search(lang, SearchMode.LANGUAGE, limit = 6, lowData = true, bitrate = BitrateFilter.LOW)
                    .getOrDefault(emptyList())
                all.addAll(live)
            }
            allTags.take(3).forEach { tag ->
                val live = search(tag, SearchMode.TAG, limit = 5, lowData = true, bitrate = BitrateFilter.LOW)
                    .getOrDefault(emptyList())
                all.addAll(live)
            }
        }

        val wanted = if (allLangs.isEmpty() && allTags.isEmpty()) {
            all
        } else {
            all.filter { st ->
                val lang = st.language.lowercase()
                val stTags = st.tags.lowercase()
                val country = st.country.lowercase()
                val langOk = allLangs.isEmpty() || allLangs.any { l ->
                    lang.contains(l) || stTags.contains(l) || country.contains(l)
                }
                val tagOk = allTags.isEmpty() || allTags.any { t -> stTags.contains(t) }
                langOk && tagOk
            }.ifEmpty { all.filter { st ->
                val haystack = "${st.language} ${st.tags} ${st.country}".lowercase()
                (allLangs + allTags).any { haystack.contains(it) }
            } }
        }.distinctBy { it.stationuuid }

        var added = 0
        edit { prefs ->
            val current = Station.listFromJson(prefs[favoritesKey] ?: "[]").toMutableList()
            val existing = current.map { it.stationuuid }.toMutableSet()
            wanted.forEach { st ->
                if (existing.add(st.stationuuid)) {
                    current.add(st)
                    added++
                }
            }
            prefs[favoritesKey] = Station.listToJson(current)
        }
        RadioLog.i("preload", "Loaded $added starter stations (langs=$allLangs tags=$allTags)")
        added
    }

    /**
     * Multi-keyword, fuzzy-capable search across name, tags, language, and country,
     * with pagination ([offset]) and low-bitrate priority when [maxBitrateKbps] or [lowData] is active.
     */
    suspend fun smartSearch(
        query: String,
        maxBitrateKbps: Int,
        lowData: Boolean,
        limit: Int = 25,
        offset: Int = 0,
    ): Result<List<Station>> = withContext(Dispatchers.IO) {
        runCatching {
            val terms = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
            if (terms.isEmpty()) return@runCatching topVoted(limit, lowData, offset).getOrThrow()

            val primary = terms.first()
            val byName = search(primary, SearchMode.NAME, limit = limit, lowData = lowData, offset = offset).getOrDefault(emptyList())
            val byTag = if (byName.size < 8) {
                search(primary, SearchMode.TAG, limit = limit, lowData = lowData, offset = offset).getOrDefault(emptyList())
            } else emptyList()
            val byLang = if (byName.size + byTag.size < 8) {
                search(primary, SearchMode.LANGUAGE, limit = limit, lowData = lowData, offset = offset).getOrDefault(emptyList())
            } else emptyList()

            val merged = (byName + byTag + byLang).distinctBy { it.stationuuid }
            val filtered = merged.filter { st ->
                val haystack = "${st.name} ${st.tags} ${st.language} ${st.country}".lowercase()
                terms.all { t -> haystack.contains(t) }
            }.ifEmpty { merged }

            val bitrateFiltered = if (maxBitrateKbps in 1..319) {
                filtered.filter { it.bitrate == 0 || it.bitrate <= maxBitrateKbps }.ifEmpty { filtered }
            } else filtered

            if (lowData || maxBitrateKbps in 1..128) {
                bitrateFiltered.sortedWith(compareBy<Station> { if (it.bitrate <= 0) 999 else it.bitrate }.thenByDescending { it.votes })
            } else {
                bitrateFiltered.sortedByDescending { it.votes }
            }
        }
    }

    suspend fun isFavorite(stationId: String): Boolean {
        val list = Station.listFromJson(context.radioDataStore.data.first()[favoritesKey] ?: "[]")
        return list.any { it.stationuuid == stationId }
    }

    suspend fun blockStation(station: Station) {
        edit { prefs ->
            val list = Station.listFromJson(prefs[blockedKey] ?: "[]").toMutableList()
            if (list.none { it.stationuuid == station.stationuuid }) list.add(0, station)
            prefs[blockedKey] = Station.listToJson(list)

            val favs = Station.listFromJson(prefs[favoritesKey] ?: "[]")
                .filterNot { it.stationuuid == station.stationuuid }
            prefs[favoritesKey] = Station.listToJson(favs)
        }
    }

    suspend fun unblockStation(station: Station) {
        edit { prefs ->
            val list = Station.listFromJson(prefs[blockedKey] ?: "[]")
                .filterNot { it.stationuuid == station.stationuuid }
            prefs[blockedKey] = Station.listToJson(list)
        }
    }

    suspend fun addSearchHistory(query: String, mode: SearchMode) {
        val q = query.trim()
        if (q.isBlank()) return
        val max = maxHistory.first()
        if (max <= 0) {
            edit { it.remove(searchHistoryKey) }
            return
        }
        edit { prefs ->
            val list = parseSearchHistory(prefs[searchHistoryKey] ?: "[]").toMutableList()
            list.removeAll { it.query.equals(q, true) && it.mode == mode }
            list.add(0, SearchEntry(q, mode))
            while (list.size > max) list.removeAt(list.lastIndex)
            prefs[searchHistoryKey] = encodeSearchHistory(list)
        }
    }

    suspend fun clearSearchHistory() = edit { it.remove(searchHistoryKey) }

    suspend fun exportFavoritesJson(): String {
        val list = Station.listFromJson(context.radioDataStore.data.first()[favoritesKey] ?: "[]")
        return Station.listToJson(list)
    }

    suspend fun importFavoritesJson(raw: String): Result<Int> = runCatching {
        val imported = Station.listFromJson(raw)
        if (imported.isEmpty()) error("No stations found in JSON.")
        var added = 0
        edit { prefs ->
            val list = Station.listFromJson(prefs[favoritesKey] ?: "[]").toMutableList()
            val existing = list.map { it.stationuuid }.toMutableSet()
            imported.forEach { station ->
                if (station.stationuuid.isNotBlank() && existing.add(station.stationuuid)) {
                    list.add(station)
                    added++
                }
            }
            prefs[favoritesKey] = Station.listToJson(list)
        }
        added
    }

    suspend fun cachedTopStations(): List<Station> {
        val raw = context.radioDataStore.data.first()[cachedTopKey] ?: "[]"
        return Station.listFromJson(raw)
    }

    suspend fun markPlayed(station: Station) {
        edit { prefs ->
            val recents = Station.listFromJson(prefs[recentsKey] ?: "[]").toMutableList()
            recents.removeAll { it.stationuuid == station.stationuuid }
            recents.add(0, station)
            while (recents.size > 20) recents.removeAt(recents.lastIndex)
            prefs[recentsKey] = Station.listToJson(recents)

            val counts = parseCounts(prefs[playCountsKey] ?: "{}").toMutableMap()
            counts[station.stationuuid] = (counts[station.stationuuid] ?: 0) + 1
            prefs[playCountsKey] = encodeCounts(counts)
        }
    }

    suspend fun search(
        query: String,
        mode: SearchMode,
        country: String = "",
        limit: Int = 30,
        lowData: Boolean = true,
        bitrate: BitrateFilter = BitrateFilter.ALL,
        offset: Int = 0,
    ): Result<List<Station>> = withContext(Dispatchers.IO) {
        runCatching {
            val effectiveLimit = if (lowData) minOf(limit, 25) else limit
            val base = pickServer()
            val url = "$base/json/stations/search".toHttpUrlOrNull()!!.newBuilder()
                .addQueryParameter("limit", effectiveLimit.toString())
                .addQueryParameter("offset", offset.coerceAtLeast(0).toString())
                .addQueryParameter("hidebroken", "true")
                .addQueryParameter("order", "votes")
                .addQueryParameter("reverse", "true")
                .apply {
                    when (mode) {
                        SearchMode.NAME -> addQueryParameter("name", query)
                        SearchMode.TAG -> addQueryParameter("tag", query)
                        SearchMode.LANGUAGE -> addQueryParameter("language", query.lowercase())
                        SearchMode.COUNTRY -> addQueryParameter("countrycode", query.uppercase())
                        SearchMode.STATE -> addQueryParameter("state", query)
                    }
                    if (country.isNotBlank() && mode != SearchMode.COUNTRY) {
                        addQueryParameter("countrycode", country.uppercase())
                    }
                    if (bitrate != BitrateFilter.ALL) {
                        when (bitrate) {
                            BitrateFilter.LOW -> addQueryParameter("bitrate_max", "64")
                            BitrateFilter.MEDIUM -> {
                                addQueryParameter("bitrate_min", "65")
                                addQueryParameter("bitrate_max", "192")
                            }
                            BitrateFilter.HIGH -> addQueryParameter("bitrate_min", "192")
                            BitrateFilter.ALL -> Unit
                        }
                    }
                }
                .build()

            val stations = fetchStations(url)
            val blocked = blockedStations.first().map { it.stationuuid }.toSet()
            stations.filter { it.streamUrl().isNotBlank() && it.stationuuid !in blocked }
                .let { applyBitratePreference(it, bitrate) }
        }
    }

    suspend fun topVoted(limit: Int = 30, lowData: Boolean = true, offset: Int = 0): Result<List<Station>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val effectiveLimit = if (lowData) minOf(limit, 25) else limit
                val base = pickServer()
                val url = "$base/json/stations/search".toHttpUrlOrNull()!!.newBuilder()
                    .addQueryParameter("limit", effectiveLimit.toString())
                    .addQueryParameter("offset", offset.coerceAtLeast(0).toString())
                    .addQueryParameter("hidebroken", "true")
                    .addQueryParameter("order", "votes")
                    .addQueryParameter("reverse", "true")
                    .build()
                val stations = fetchStations(url)
                val blocked = blockedStations.first().map { it.stationuuid }.toSet()
                val filtered = stations.filter { it.streamUrl().isNotBlank() && it.stationuuid !in blocked }
                    .let { applyBitratePreference(it, BitrateFilter.ALL) }
                if (offset == 0) edit { it[cachedTopKey] = Station.listToJson(filtered.take(25)) }
                filtered
            }.recoverCatching { err ->
                if (offset == 0) {
                    val cached = cachedTopStations()
                    if (cached.isNotEmpty()) cached else throw err
                } else throw err
            }
        }

    suspend fun randomStations(query: String, limit: Int = 12, lowData: Boolean = true): Result<List<Station>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val q = query.trim()
                if (q.isBlank()) error("Enter a keyword first.")
                var found = search(q, SearchMode.TAG, limit = if (lowData) 25 else 40, lowData = lowData)
                    .getOrDefault(emptyList())
                if (found.size < 3) {
                    val byName = search(q, SearchMode.NAME, limit = if (lowData) 25 else 40, lowData = lowData)
                        .getOrDefault(emptyList())
                    found = (found + byName).distinctBy { it.stationuuid }
                }
                if (found.isEmpty()) error("No stations matched \"$q\". Try a broader word.")
                found.shuffled().take(limit.coerceIn(1, 25))
            }
        }

    suspend fun stationDetails(station: Station): Result<Station> = withContext(Dispatchers.IO) {
        runCatching {
            val base = pickServer()
            val url = "$base/json/stations/byuuid".toHttpUrlOrNull()!!.newBuilder()
                .addPathSegment(station.stationuuid)
                .build()
            val body = get(url)
            val arr = JSONArray(body)
            if (arr.length() == 0) error("Station details are unavailable right now.")
            Station.fromJson(arr.getJSONObject(0))
        }
    }

    suspend fun vote(station: Station): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val base = pickServer()
            val url = "$base/json/vote".toHttpUrlOrNull()!!.newBuilder()
                .addPathSegment(station.stationuuid)
                .build()
            val body = get(url)
            val obj = runCatching { JSONObject(body) }.getOrDefault(JSONObject())
            val ok = obj.optString("ok").equals("true", true) || obj.optBoolean("ok") ||
                body.contains("true", true)
            if (!ok) error("Vote was not accepted. Try again later.")
            "Thanks! Your vote for ${station.name} was recorded."
        }
    }

    private suspend fun fetchStations(url: okhttp3.HttpUrl): List<Station> {
        val body = get(url)
        val arr = JSONArray(body)
        return (0 until arr.length()).map { Station.fromJson(arr.getJSONObject(it)) }
    }

    private fun get(url: okhttp3.HttpUrl): String {
        val req = Request.Builder().url(url)
            .header("User-Agent", "TricklenetRadio/${BuildConfig.VERSION_NAME} (Android)")
            .build()
        return client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            resp.body?.string() ?: "[]"
        }
    }

    private suspend fun applyBitratePreference(list: List<Station>, filter: BitrateFilter): List<Station> {
        var result = if (filter == BitrateFilter.ALL) list else {
            val filtered = list.filter { filter.matches(it.bitrate) }
            filtered.ifEmpty { list }
        }
        if (preferLowBitrate.first()) {
            result = result.sortedWith(compareBy { if (it.bitrate <= 0) Int.MAX_VALUE else it.bitrate })
        }
        return result
    }

    private suspend fun pickServer(): String {
        val last = context.radioDataStore.data.first()[lastServerKey]
        if (last != null && last in servers) return last
        for (s in servers) {
            val ok = runCatching {
                val req = Request.Builder().url("$s/json/stats")
                    .header("User-Agent", "TricklenetRadio/${BuildConfig.VERSION_NAME} (Android)")
                    .build()
                client.newCall(req).execute().use { it.isSuccessful }
            }.getOrDefault(false)
            if (ok) {
                edit { it[lastServerKey] = s }
                return s
            }
        }
        return servers.first()
    }

    private fun parseCounts(raw: String): Map<String, Int> = runCatching {
        val o = JSONObject(raw)
        o.keys().asSequence().associateWith { o.optInt(it, 0) }
    }.getOrDefault(emptyMap())

    private fun encodeCounts(counts: Map<String, Int>): String {
        val o = JSONObject()
        counts.forEach { (k, v) -> o.put(k, v) }
        return o.toString()
    }

    private fun encodeSearchHistory(list: List<SearchEntry>): String {
        val arr = JSONArray()
        list.forEach { entry ->
            arr.put(JSONObject().put("q", entry.query).put("m", entry.mode.name).put("t", entry.at))
        }
        return arr.toString()
    }

    private fun parseSearchHistory(raw: String): List<SearchEntry> = runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val q = o.optString("q").trim()
            val mode = runCatching { SearchMode.valueOf(o.optString("m")) }.getOrNull() ?: return@mapNotNull null
            if (q.isBlank()) null else SearchEntry(q, mode, o.optLong("t"))
        }
    }.getOrDefault(emptyList())

    data class LatestRelease(val versionName: String, val htmlUrl: String, val notes: String = "")

    suspend fun checkLatestRelease(repoUrl: String): Result<LatestRelease?> = withContext(Dispatchers.IO) {
        runCatching {
            val normalized = repoUrl.trim().removeSuffix("/")
            val repoPath = when {
                normalized.contains("github.com/") -> normalized.substringAfter("github.com/").trim('/').split('/').take(2).joinToString("/")
                normalized.count { it == '/' } == 1 -> normalized.trim('/')
                else -> error("Use a GitHub repo URL like https://github.com/owner/repo")
            }
            val api = "https://api.github.com/repos/$repoPath/releases/latest"
            val req = Request.Builder().url(api)
                .header("User-Agent", "TricklenetRadio/${BuildConfig.VERSION_NAME} (Android)")
                .header("Accept", "application/vnd.github+json")
                .build()
            val body = client.newCall(req).execute().use { resp ->
                if (resp.code == 404) return@runCatching null
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                resp.body?.string() ?: "{}"
            }
            val obj = JSONObject(body)
            val tag = obj.optString("tag_name").ifBlank { obj.optString("name") }.trim()
            if (tag.isBlank()) return@runCatching null
            LatestRelease(
                versionName = tag.removePrefix("v").removePrefix("V"),
                htmlUrl = obj.optString("html_url").ifBlank { normalized },
                notes = obj.optString("body").take(280)
            )
        }
    }

    fun isNewerVersion(latest: String, current: String): Boolean {
        fun parse(v: String): List<Int> = v.trim().removePrefix("v").removePrefix("V")
            .split('.', '-', '_').mapNotNull { part -> part.filter { it.isDigit() }.toIntOrNull() }
        val a = parse(latest)
        val b = parse(current)
        val n = maxOf(a.size, b.size)
        for (i in 0 until n) {
            val av = a.getOrElse(i) { 0 }
            val bv = b.getOrElse(i) { 0 }
            if (av != bv) return av > bv
        }
        return false
    }
}
