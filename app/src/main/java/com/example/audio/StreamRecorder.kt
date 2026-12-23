package com.example.audio

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.net.URI
import java.util.UUID
import java.util.concurrent.TimeUnit
import com.example.data.RadioStation
import com.example.data.RecordingItem

/**
 * Captures live HLS (.m3u8) transport segments or direct audio streams into
 * app-specific internal storage without requiring microphone or broad storage permissions.
 */
class StreamRecorder(private val context: Context) {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private var recordJob: Job? = null
    private var outputFile: File? = null
    private var startedAtMillis: Long = 0L
    private var activeStation: RadioStation? = null

    fun start(scope: CoroutineScope, station: RadioStation) {
        stopAndDiscard()
        val dir = File(context.filesDir, "recordings").apply { mkdirs() }
        val safeName = station.name.replace(Regex("[^A-Za-z0-9]+"), "_").trim('_').ifEmpty { "radio" }
        val isHls = station.streamUrl.contains(".m3u8", ignoreCase = true)
        val ext = if (isHls) "ts" else "aac"
        val file = File(dir, "${safeName}_${System.currentTimeMillis()}.$ext")
        outputFile = file
        activeStation = station
        startedAtMillis = System.currentTimeMillis()

        recordJob = scope.launch(Dispatchers.IO) {
            runCatching {
                FileOutputStream(file, true).use { fos ->
                    if (isHls) {
                        recordHlsStream(station.streamUrl, fos)
                    } else {
                        recordDirectStream(station.streamUrl, fos)
                    }
                }
            }
        }
    }

    suspend fun stopAndSave(): RecordingItem? = withContext(Dispatchers.IO) {
        val job = recordJob
        recordJob = null
        job?.cancel()
        runCatching { job?.join() }

        val file = outputFile
        val station = activeStation
        val durationSec = ((System.currentTimeMillis() - startedAtMillis) / 1000L).coerceAtLeast(1L)
        outputFile = null
        activeStation = null

        if (file == null || station == null || !file.exists() || file.length() < 512L) {
            file?.delete()
            return@withContext null
        }

        RecordingItem(
            id = UUID.randomUUID().toString(),
            stationName = station.name,
            state = station.state,
            durationSeconds = durationSec,
            filePath = file.absolutePath,
            createdAtMillis = System.currentTimeMillis()
        )
    }

    fun stopAndDiscard() {
        recordJob?.cancel()
        recordJob = null
        outputFile?.delete()
        outputFile = null
        activeStation = null
    }

    fun deleteFile(path: String) {
        runCatching { File(path).delete() }
    }

    private suspend fun recordHlsStream(initialUrl: String, fos: FileOutputStream) {
        val seenSegments = LinkedHashSet<String>()
        var playlistUrl = initialUrl
        var resolvedMaster = false

        while (kotlinx.coroutines.currentCoroutineContext().isActive) {
            val playlistText = fetchText(playlistUrl) ?: run {
                delay(1500)
                continue
            }
            val lines = playlistText.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()

            if (!resolvedMaster && lines.any { it.startsWith("#EXT-X-STREAM-INF") }) {
                val variantLine = lines.firstOrNull { !it.startsWith("#") }
                if (variantLine != null) {
                    playlistUrl = resolveUrl(playlistUrl, variantLine)
                    resolvedMaster = true
                    continue
                }
            }
            resolvedMaster = true

            val segmentUrls = lines.filter { !it.startsWith("#") }.map { resolveUrl(playlistUrl, it) }
            val newSegments = segmentUrls.filter { it !in seenSegments }
            val targets = if (seenSegments.isEmpty() && newSegments.size > 2) {
                newSegments.takeLast(2)
            } else {
                newSegments
            }

            for (segUrl in targets) {
                if (!kotlinx.coroutines.currentCoroutineContext().isActive) return
                val bytes = fetchBytes(segUrl)
                if (bytes != null && bytes.isNotEmpty()) {
                    fos.write(bytes)
                    fos.flush()
                    seenSegments.add(segUrl)
                    if (seenSegments.size > 120) {
                        val first = seenSegments.first()
                        seenSegments.remove(first)
                    }
                }
            }
            delay(2000)
        }
    }

    private suspend fun recordDirectStream(url: String, fos: FileOutputStream) {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "AkashvaniLive/1.0")
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return
            val stream = response.body?.byteStream() ?: return
            val buffer = ByteArray(8192)
            while (kotlinx.coroutines.currentCoroutineContext().isActive) {
                val read = stream.read(buffer)
                if (read == -1) break
                fos.write(buffer, 0, read)
            }
            fos.flush()
        }
    }

    private fun fetchText(url: String): String? = runCatching {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "AkashvaniLive/1.0")
            .build()
        httpClient.newCall(request).execute().use { res ->
            if (res.isSuccessful) res.body?.string() else null
        }
    }.getOrNull()

    private fun fetchBytes(url: String): ByteArray? = runCatching {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "AkashvaniLive/1.0")
            .build()
        httpClient.newCall(request).execute().use { res ->
            if (res.isSuccessful) res.body?.bytes() else null
        }
    }.getOrNull()

    private fun resolveUrl(baseUrl: String, relative: String): String {
        return runCatching {
            URI(baseUrl).resolve(relative).toString()
        }.getOrDefault(relative)
    }
}
