package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

class StationRepository(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    suspend fun fetchMergedStations(current: List<RadioStation>): List<RadioStation> =
        withContext(Dispatchers.IO) {
            runCatching {
                val request = Request.Builder()
                    .url(DefaultStations.REMOTE_JSON_URL)
                    .header("Cache-Control", "no-cache")
                    .build()
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext current
                    val body = response.body?.string() ?: return@withContext current
                    val remote = parseStationsJson(body)
                    if (remote.isEmpty()) return@withContext current
                    val seen = remote.map { "${it.name.lowercase()}|${it.state.lowercase()}" }.toSet()
                    val extras = current.filter { "${it.name.lowercase()}|${it.state.lowercase()}" !in seen }
                    remote + extras
                }
            }.getOrDefault(current)
        }

    private fun parseStationsJson(rawJson: String): List<RadioStation> {
        val array = JSONArray(rawJson)
        val result = mutableListOf<RadioStation>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val url = (obj.optString("stream_url").ifEmpty { obj.optString("u") }).trim()
            if (url.isEmpty()) continue
            val id = obj.optString("epg_id")
                .ifEmpty { obj.optString("id") }
                .ifEmpty { "remote_$i" }
            val rawName = obj.optString("name").ifEmpty { obj.optString("n") }
            val state = obj.optString("state").ifEmpty { obj.optString("st") }
                .ifEmpty { "NATIONAL" }
                .uppercase()
                .trim()
            result.add(
                RadioStation(
                    id = id,
                    name = DefaultStations.cleanStationName(rawName, i),
                    state = state,
                    streamUrl = url
                )
            )
        }
        return result
    }

    fun loadFavorites(): List<RadioStation> {
        val raw = prefs.getString(KEY_FAVORITES, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    val name = obj.optString("name")
                    val state = obj.optString("state")
                    val url = obj.optString("streamUrl")
                    if (id.isNotEmpty() && url.isNotEmpty()) {
                        add(RadioStation(id, name, state, url))
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveFavorites(favorites: List<RadioStation>) {
        val array = JSONArray()
        favorites.forEach { station ->
            array.put(
                JSONObject().apply {
                    put("id", station.id)
                    put("name", station.name)
                    put("state", station.state)
                    put("streamUrl", station.streamUrl)
                }
            )
        }
        prefs.edit().putString(KEY_FAVORITES, array.toString()).apply()
    }

    fun loadRecordings(): List<RecordingItem> {
        val raw = prefs.getString(KEY_RECORDINGS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val path = obj.optString("filePath")
                    if (path.isNotEmpty() && File(path).exists() && File(path).length() > 0L) {
                        add(
                            RecordingItem(
                                id = obj.optString("id"),
                                stationName = obj.optString("stationName"),
                                state = obj.optString("state"),
                                durationSeconds = obj.optLong("durationSeconds"),
                                filePath = path,
                                createdAtMillis = obj.optLong("createdAtMillis")
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveRecordings(recordings: List<RecordingItem>) {
        val array = JSONArray()
        recordings.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("stationName", item.stationName)
                    put("state", item.state)
                    put("durationSeconds", item.durationSeconds)
                    put("filePath", item.filePath)
                    put("createdAtMillis", item.createdAtMillis)
                }
            )
        }
        prefs.edit().putString(KEY_RECORDINGS, array.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "akashvani_live_prefs"
        private const val KEY_FAVORITES = "saved_favorites_v1"
        private const val KEY_RECORDINGS = "saved_recordings_v1"
    }
}
