package com.tera.radio.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class Station(
    val stationuuid: String = UUID.randomUUID().toString(),
    val name: String,
    val url: String,
    val urlResolved: String = url,
    val homepage: String = "",
    val favicon: String = "",
    val tags: String = "",
    val country: String = "",
    val countrycode: String = "",
    val state: String = "",
    val language: String = "",
    val codec: String = "",
    val bitrate: Int = 0,
    val votes: Int = 0,
    val clickCount: Int = 0,
    val lastCheckOk: Boolean = true,
    val lastCheckTime: String = "",
) {
    fun streamUrl(): String = urlResolved.ifBlank { url }

    fun subtitle(): String = listOfNotNull(
        country.takeIf { it.isNotBlank() },
        language.takeIf { it.isNotBlank() },
        qualityLabel().takeIf { it.isNotBlank() }
    ).joinToString(" • ")

    fun qualityLabel(): String = listOfNotNull(
        codec.takeIf { it.isNotBlank() },
        bitrate.takeIf { it > 0 }?.let { "${it} kbps" }
    ).joinToString(" ").ifBlank { "Unknown quality" }

    fun tagsList(): List<String> = tags.split(',')
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .take(8)

    fun toJson(): JSONObject = JSONObject().apply {
        put("stationuuid", stationuuid)
        put("name", name)
        put("url", url)
        put("url_resolved", urlResolved)
        put("homepage", homepage)
        put("favicon", favicon)
        put("tags", tags)
        put("country", country)
        put("countrycode", countrycode)
        put("state", state)
        put("language", language)
        put("codec", codec)
        put("bitrate", bitrate)
        put("votes", votes)
        put("clickcount", clickCount)
        put("lastcheckok", if (lastCheckOk) 1 else 0)
        put("lastchecktime", lastCheckTime)
    }

    companion object {
        fun fromJson(o: JSONObject): Station = Station(
            stationuuid = o.optString("stationuuid", UUID.randomUUID().toString()),
            name = o.optString("name", "Unknown").ifBlank { "Unknown" },
            url = o.optString("url", ""),
            urlResolved = o.optString("url_resolved", o.optString("url", "")),
            homepage = o.optString("homepage", ""),
            favicon = o.optString("favicon", ""),
            tags = o.optString("tags", ""),
            country = o.optString("country", ""),
            countrycode = o.optString("countrycode", ""),
            state = o.optString("state", ""),
            language = o.optString("language", ""),
            codec = o.optString("codec", ""),
            bitrate = o.optInt("bitrate", 0),
            votes = o.optInt("votes", 0),
            clickCount = o.optInt("clickcount", 0),
            lastCheckOk = runCatching { o.optInt("lastcheckok", 1) == 1 }.getOrDefault(true),
            lastCheckTime = o.optString("lastchecktime", ""),
        )

        fun listToJson(list: List<Station>): String {
            val arr = JSONArray()
            list.forEach { arr.put(it.toJson()) }
            return arr.toString()
        }

        fun listFromJson(raw: String): List<Station> {
            if (raw.isBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                (0 until arr.length()).map { fromJson(arr.getJSONObject(it)) }
            }.getOrDefault(emptyList())
        }
    }
}
