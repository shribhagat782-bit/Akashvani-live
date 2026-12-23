package com.example.audio

import android.content.Context
import android.util.Log
import com.example.data.RadioStation
import com.example.data.RecordingItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.net.URI
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Captures live HLS (.m3u8) transport/audio segments or direct audio streams into
 * app-specific internal storage without requiring microphone or broad storage permissions.
 *
 * Key real-world fixes for All India Radio streams:
 * - Resolves relative segment URLs against the FINAL HTTP-redirected playlist URL
 *   (e.g., radio.wavespb.com -> d1cvqgmbcpg5yn.cloudfront.net).
 * - Rejects non-media responses (e.g., #EXTM3U playlist text or HTML error pages).
 * - Strips per-segment ID3v2 timestamp headers on ADTS AAC segments so concatenated
 *   CloudFront recordings play cleanly and gaplessly in ExoPlayer and external players.
 */
class StreamRecorder(private val context: Context) {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    @Volatile
    private var activeCall: Call? = null

    @Volatile
    private var stopRequested = false

    @Volatile
    private var detectedEncryptedStream = false

    @Volatile
    private var resolvedOutputFile: File? = null

    @Volatile
    private var totalAudioBytesWritten = 0L

    private var recordJob: Job? = null
    private var startedAtMillis: Long = 0L
    private var activeStation: RadioStation? = null

    fun start(scope: CoroutineScope, station: RadioStation) {
        stopAndDiscard()
        stopRequested = false
        detectedEncryptedStream = false
        totalAudioBytesWritten = 0L

        val dir = File(context.filesDir, "recordings").apply { mkdirs() }
        val safeName = station.name
            .replace(Regex("[^A-Za-z0-9]+"), "_")
            .trim('_')
            .ifEmpty { "radio" }
        val timestamp = System.currentTimeMillis()
        val isHls = station.streamUrl.contains(".m3u8", ignoreCase = true)
        val initialExt = if (isHls) "bin" else guessDirectExtension(station.streamUrl)
        val tempFile = File(dir, "${safeName}_${timestamp}.$initialExt")

        resolvedOutputFile = tempFile
        activeStation = station
        startedAtMillis = timestamp

        recordJob = scope.launch(Dispatchers.IO) {
            runCatching {
                if (isHls) {
                    recordHlsStream(station.streamUrl, dir, "${safeName}_${timestamp}")
                } else {
                    FileOutputStream(tempFile, true).use { fos ->
                        recordDirectStream(station.streamUrl, fos)
                    }
                }
            }.onFailure { err ->
                if (!stopRequested) {
                    Log.e(TAG, "Recording failed for ${station.name}", err)
                }
            }
        }
    }

    suspend fun stopAndSave(): RecordingResult = withContext(Dispatchers.IO) {
        stopRequested = true
        runCatching { activeCall?.cancel() }
        val job = recordJob
        recordJob = null
        job?.cancel()
        runCatching { job?.join() }
        activeCall = null

        val file = resolvedOutputFile
        val station = activeStation
        val durationSec = ((System.currentTimeMillis() - startedAtMillis) / 1000L).coerceAtLeast(1L)
        val wasEncrypted = detectedEncryptedStream
        val bytesWritten = totalAudioBytesWritten
        resolvedOutputFile = null
        activeStation = null

        if (wasEncrypted) {
            file?.delete()
            return@withContext RecordingResult.Error("This stream is encrypted and cannot be recorded")
        }

        if (file == null || station == null || !file.exists() || bytesWritten < 1024L || file.length() < 1024L) {
            file?.delete()
            return@withContext RecordingResult.Error("Recording empty or stream interrupted")
        }

        // Rename temp .bin to the sniffed container extension so ExoPlayer and file managers handle it cleanly.
        val finalFile = if (file.extension == "bin") {
            val ext = sniffExtension(file)
            val target = File(file.parentFile, "${file.nameWithoutExtension}.$ext")
            if (file.renameTo(target)) target else file
        } else {
            file
        }

        RecordingResult.Saved(
            RecordingItem(
                id = UUID.randomUUID().toString(),
                stationName = station.name,
                state = station.state,
                durationSeconds = durationSec,
                filePath = finalFile.absolutePath,
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    fun stopAndDiscard() {
        stopRequested = true
        runCatching { activeCall?.cancel() }
        recordJob?.cancel()
        recordJob = null
        activeCall = null
        resolvedOutputFile?.delete()
        resolvedOutputFile = null
        activeStation = null
        totalAudioBytesWritten = 0L
    }

    fun deleteFile(path: String) {
        runCatching { File(path).delete() }
    }

    private data class PlaylistFetchResult(
        val body: String,
        val finalUrl: String
    )

    private suspend fun recordHlsStream(
        initialUrl: String,
        dir: File,
        baseName: String
    ) {
        val seenSegments = LinkedHashSet<String>()
        var playlistUrl = initialUrl
        var resolvedMaster = false
        var initSegmentWritten = false
        var fos: FileOutputStream? = null

        try {
            while (currentCoroutineContext().isActive && !stopRequested) {
                val playlistRes = fetchPlaylist(playlistUrl)
                if (playlistRes == null || playlistRes.body.isBlank()) {
                    delay(1200)
                    continue
                }

                // Always resolve relative URIs against the FINAL redirected URL!
                val baseUrl = playlistRes.finalUrl
                playlistUrl = baseUrl

                val lines = playlistRes.body.lineSequence()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .toList()

                if (lines.any { it.startsWith("#EXT-X-KEY", ignoreCase = true) && !it.contains("METHOD=NONE", ignoreCase = true) }) {
                    detectedEncryptedStream = true
                    return
                }

                // Resolve master playlist to the actual media variant playlist immediately following #EXT-X-STREAM-INF
                if (!resolvedMaster && lines.any { it.startsWith("#EXT-X-STREAM-INF") }) {
                    val streamInfIdx = lines.indexOfFirst { it.startsWith("#EXT-X-STREAM-INF") }
                    val variantLine = lines.drop(streamInfIdx + 1).firstOrNull { !it.startsWith("#") }
                    if (variantLine != null) {
                        playlistUrl = resolveUrl(baseUrl, variantLine)
                        resolvedMaster = true
                        continue
                    }
                }
                resolvedMaster = true

                // Handle optional fMP4 initialization segment (#EXT-X-MAP:URI="...")
                if (!initSegmentWritten) {
                    val mapLine = lines.firstOrNull { it.startsWith("#EXT-X-MAP:", ignoreCase = true) }
                    if (mapLine != null) {
                        val mapUriMatch = Regex("URI=\"([^\"]+)\"").find(mapLine)
                        val mapRel = mapUriMatch?.groupValues?.getOrNull(1)
                        if (!mapRel.isNullOrBlank()) {
                            val initBytes = fetchMediaSegment(resolveUrl(baseUrl, mapRel))
                            if (initBytes != null && initBytes.isNotEmpty()) {
                                if (fos == null) {
                                    val target = File(dir, "$baseName.mp4")
                                    resolvedOutputFile?.delete()
                                    resolvedOutputFile = target
                                    fos = FileOutputStream(target, true)
                                }
                                fos.write(initBytes)
                                fos.flush()
                                totalAudioBytesWritten += initBytes.size
                                initSegmentWritten = true
                            }
                        }
                    }
                }

                val segmentUrls = lines
                    .filter { !it.startsWith("#") }
                    .map { resolveUrl(baseUrl, it) }

                val newSegments = segmentUrls.filter { it !in seenSegments }
                val targets = if (seenSegments.isEmpty() && newSegments.size > 2) {
                    newSegments.takeLast(2)
                } else {
                    newSegments
                }

                for (segUrl in targets) {
                    if (!currentCoroutineContext().isActive || stopRequested) return
                    val rawBytes = fetchMediaSegment(segUrl)
                    if (rawBytes != null && rawBytes.isNotEmpty()) {
                        // Strip Apple HLS per-segment ID3v2 timestamp header on ADTS AAC / MP3 chunks
                        val cleanBytes = stripLeadingId3v2IfAdts(rawBytes)
                        if (cleanBytes.isEmpty()) continue

                        if (fos == null) {
                            val ext = sniffExtensionFromBytes(cleanBytes, segUrl)
                            val target = File(dir, "$baseName.$ext")
                            resolvedOutputFile?.delete()
                            resolvedOutputFile = target
                            fos = FileOutputStream(target, true)
                        }
                        fos.write(cleanBytes)
                        fos.flush()
                        totalAudioBytesWritten += cleanBytes.size
                        seenSegments.add(segUrl)
                        if (seenSegments.size > 120) {
                            seenSegments.remove(seenSegments.first())
                        }
                    }
                }

                if (lines.any { it.startsWith("#EXT-X-ENDLIST", ignoreCase = true) }) {
                    return
                }
                delay(1800)
            }
        } finally {
            runCatching { fos?.flush() }
            runCatching { fos?.close() }
        }
    }

    private suspend fun recordDirectStream(url: String, fos: FileOutputStream) {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "AkashvaniLive/1.0 (Android)")
            .build()
        val call = httpClient.newCall(request)
        activeCall = call
        try {
            call.execute().use { response ->
                if (!response.isSuccessful) return
                val ct = response.header("Content-Type").orEmpty().lowercase()
                if (ct.contains("mpegurl") || ct.contains("text/html")) return
                val stream = response.body?.byteStream() ?: return
                val buffer = ByteArray(8192)
                while (currentCoroutineContext().isActive && !stopRequested) {
                    val read = stream.read(buffer)
                    if (read == -1) break
                    fos.write(buffer, 0, read)
                    totalAudioBytesWritten += read
                }
                fos.flush()
            }
        } finally {
            if (activeCall === call) activeCall = null
        }
    }

    private fun fetchPlaylist(url: String): PlaylistFetchResult? {
        if (stopRequested) return null
        val call = httpClient.newCall(
            Request.Builder()
                .url(url)
                .header("User-Agent", "AkashvaniLive/1.0 (Android)")
                .build()
        )
        activeCall = call
        return try {
            runCatching {
                call.execute().use { res ->
                    if (!res.isSuccessful) return@use null
                    val body = res.body?.string() ?: return@use null
                    val finalUrl = res.request.url.toString()
                    PlaylistFetchResult(body = body, finalUrl = finalUrl)
                }
            }.getOrNull()
        } finally {
            if (activeCall === call) activeCall = null
        }
    }

    private fun fetchMediaSegment(url: String): ByteArray? {
        if (stopRequested) return null
        val call = httpClient.newCall(
            Request.Builder()
                .url(url)
                .header("User-Agent", "AkashvaniLive/1.0 (Android)")
                .build()
        )
        activeCall = call
        return try {
            runCatching {
                call.execute().use { res ->
                    if (!res.isSuccessful) return@use null
                    val ct = res.header("Content-Type").orEmpty().lowercase()
                    if (ct.contains("mpegurl") || ct.contains("text/plain") || ct.contains("text/html") || ct.contains("json")) {
                        Log.w(TAG, "Skipping non-media segment ($ct): $url")
                        return@use null
                    }
                    val bytes = res.body?.bytes() ?: return@use null
                    if (looksLikeTextPlaylistOrHtml(bytes)) {
                        Log.w(TAG, "Skipping text/playlist payload returned as segment: $url")
                        return@use null
                    }
                    bytes
                }
            }.getOrNull()
        } finally {
            if (activeCall === call) activeCall = null
        }
    }

    private fun looksLikeTextPlaylistOrHtml(bytes: ByteArray): Boolean {
        if (bytes.size < 4) return true
        val prefix = String(bytes, 0, minOf(bytes.size, 32), Charsets.ISO_8859_1).trimStart()
        return prefix.startsWith("#EXTM3U", ignoreCase = true) ||
            prefix.startsWith("<!DOC", ignoreCase = true) ||
            prefix.startsWith("<html", ignoreCase = true) ||
            prefix.startsWith("<?xml", ignoreCase = true)
    }

    /**
     * Strips leading ID3v2 header when the immediately following bytes are ADTS AAC frames
     * (e.g., CloudFront Akashvani streams carrying com.apple.streaming.transportStreamTimestamp).
     */
    private fun stripLeadingId3v2IfAdts(bytes: ByteArray): ByteArray {
        if (bytes.size <= 12) return bytes
        if (bytes[0] != 'I'.code.toByte() || bytes[1] != 'D'.code.toByte() || bytes[2] != '3'.code.toByte()) {
            return bytes
        }
        val tagSize = ((bytes[6].toInt() and 0x7F) shl 21) or
            ((bytes[7].toInt() and 0x7F) shl 14) or
            ((bytes[8].toInt() and 0x7F) shl 7) or
            (bytes[9].toInt() and 0x7F)
        val headerTotal = 10 + tagSize
        if (headerTotal >= bytes.size) return bytes
        val b0 = bytes[headerTotal].toInt() and 0xFF
        val b1 = bytes[headerTotal + 1].toInt() and 0xFF
        val isAdtsSync = b0 == 0xFF && (b1 and 0xF6) == 0xF0
        return if (isAdtsSync) bytes.copyOfRange(headerTotal, bytes.size) else bytes
    }

    private fun guessDirectExtension(url: String): String {
        val clean = url.substringBefore('?').lowercase()
        return when {
            clean.endsWith(".mp3") -> "mp3"
            clean.endsWith(".m4a") || clean.endsWith(".mp4") -> "m4a"
            clean.endsWith(".ogg") || clean.endsWith(".opus") -> "ogg"
            clean.endsWith(".ts") -> "ts"
            else -> "aac"
        }
    }

    private fun sniffExtension(file: File): String {
        val header = ByteArray(16)
        val read = runCatching {
            file.inputStream().use { it.read(header) }
        }.getOrDefault(0)
        return sniffExtensionFromBytes(header.copyOf(read.coerceAtLeast(0)), "")
    }

    private fun sniffExtensionFromBytes(bytes: ByteArray, urlHint: String): String {
        if (bytes.isNotEmpty() && bytes[0] == 0x47.toByte()) return "ts"
        if (bytes.size >= 12 &&
            bytes[4] == 'f'.code.toByte() &&
            bytes[5] == 't'.code.toByte() &&
            bytes[6] == 'y'.code.toByte() &&
            bytes[7] == 'p'.code.toByte()
        ) return "mp4"
        if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && (bytes[1].toInt() and 0xF6) == 0xF0) {
            return "aac"
        }
        if (bytes.size >= 3 &&
            bytes[0] == 'I'.code.toByte() &&
            bytes[1] == 'D'.code.toByte() &&
            bytes[2] == '3'.code.toByte()
        ) {
            return if (urlHint.contains(".aac", ignoreCase = true)) "aac" else "mp3"
        }
        val clean = urlHint.substringBefore('?').lowercase()
        return when {
            clean.endsWith(".aac") -> "aac"
            clean.endsWith(".mp3") -> "mp3"
            clean.endsWith(".m4s") || clean.endsWith(".mp4") -> "mp4"
            clean.endsWith(".ts") -> "ts"
            else -> "ts"
        }
    }

    private fun resolveUrl(baseUrl: String, relative: String): String {
        return runCatching {
            URI(baseUrl).resolve(relative).toString()
        }.getOrDefault(relative)
    }

    sealed class RecordingResult {
        data class Saved(val item: RecordingItem) : RecordingResult()
        data class Error(val message: String) : RecordingResult()
    }

    companion object {
        private const val TAG = "StreamRecorder"
    }
}
