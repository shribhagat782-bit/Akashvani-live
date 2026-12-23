package com.example.audio

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory
import java.io.File

@OptIn(UnstableApi::class)
class RadioPlayerManager(
    context: Context,
    private val onStateChanged: (isPlaying: Boolean, isBuffering: Boolean) -> Unit,
    private val onPlaybackError: (PlaybackException) -> Unit,
    private val onRecordingEnded: () -> Unit
) {
    private var isPlayingLocalFile = false

    private val httpDataSourceFactory = DefaultHttpDataSource.Factory()
        .setUserAgent("AkashvaniLive/1.0 (Android)")
        .setConnectTimeoutMs(12_000)
        .setReadTimeoutMs(18_000)
        .setAllowCrossProtocolRedirects(true)

    // Wrap HTTP factory in DefaultDataSource.Factory so BOTH https:// live streams
    // AND local file:// / content:// recordings play seamlessly.
    private val dataSourceFactory = DefaultDataSource.Factory(
        context.applicationContext,
        httpDataSourceFactory
    )

    private val extractorsFactory = DefaultExtractorsFactory()
        .setConstantBitrateSeekingEnabled(true)
        .setAdtsExtractorFlags(androidx.media3.extractor.ts.AdtsExtractor.FLAG_ENABLE_CONSTANT_BITRATE_SEEKING)
        .setMp3ExtractorFlags(androidx.media3.extractor.mp3.Mp3Extractor.FLAG_ENABLE_CONSTANT_BITRATE_SEEKING)

    val player: ExoPlayer = ExoPlayer.Builder(context.applicationContext)
        .setMediaSourceFactory(
            DefaultMediaSourceFactory(dataSourceFactory, extractorsFactory)
        )
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build(),
            true
        )
        .setHandleAudioBecomingNoisy(true)
        .build()

    private val listener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            when (playbackState) {
                Player.STATE_BUFFERING -> onStateChanged(false, true)
                Player.STATE_READY -> onStateChanged(player.isPlaying, false)
                Player.STATE_ENDED -> {
                    if (isPlayingLocalFile) {
                        isPlayingLocalFile = false
                        onRecordingEnded()
                    } else {
                        onStateChanged(false, false)
                    }
                }
                Player.STATE_IDLE -> onStateChanged(false, false)
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            val buffering = player.playbackState == Player.STATE_BUFFERING
            onStateChanged(isPlaying, buffering)
        }

        override fun onPlayerError(error: PlaybackException) {
            Log.e(TAG, "Playback error: ${error.errorCodeName} - ${error.message}", error)
            onPlaybackError(error)
        }
    }

    init {
        player.addListener(listener)
    }

    fun playLiveStream(url: String) {
        isPlayingLocalFile = false
        val mediaItem = MediaItem.fromUri(Uri.parse(url))
        player.stop()
        player.setMediaItem(mediaItem)
        player.prepare()
        player.playWhenReady = true
    }

    fun playLocalRecording(filePath: String) {
        val file = File(filePath)
        if (!file.exists() || file.length() == 0L) {
            onRecordingEnded()
            return
        }
        isPlayingLocalFile = true
        val mimeType = detectMimeType(file)
        val mediaItemBuilder = MediaItem.Builder()
            .setUri(Uri.fromFile(file))
        if (mimeType != null) {
            mediaItemBuilder.setMimeType(mimeType)
        }
        player.stop()
        player.setMediaItem(mediaItemBuilder.build())
        player.prepare()
        player.playWhenReady = true
    }

    private fun detectMimeType(file: File): String? {
        // Sniff actual file header bytes first so mislabeled recordings still play cleanly.
        val header = ByteArray(16)
        val read = runCatching {
            file.inputStream().use { it.read(header) }
        }.getOrDefault(0)

        if (read >= 1 && header[0] == 0x47.toByte()) {
            return MimeTypes.VIDEO_MP2T
        }
        if (read >= 12 &&
            header[4] == 'f'.code.toByte() &&
            header[5] == 't'.code.toByte() &&
            header[6] == 'y'.code.toByte() &&
            header[7] == 'p'.code.toByte()
        ) {
            return MimeTypes.AUDIO_MP4
        }
        if (read >= 3 &&
            header[0] == 'I'.code.toByte() &&
            header[1] == 'D'.code.toByte() &&
            header[2] == '3'.code.toByte()
        ) {
            return null // Let extractor distinguish ID3-wrapped AAC vs MP3
        }
        if (read >= 2 && header[0] == 0xFF.toByte()) {
            val second = header[1].toInt() and 0xF6
            if (second == 0xF0) return MimeTypes.AUDIO_AAC
        }
        if (read >= 4 &&
            header[0] == 'O'.code.toByte() &&
            header[1] == 'g'.code.toByte() &&
            header[2] == 'g'.code.toByte() &&
            header[3] == 'S'.code.toByte()
        ) {
            return MimeTypes.AUDIO_OGG
        }

        return when (file.extension.lowercase()) {
            "aac" -> MimeTypes.AUDIO_AAC
            "mp3" -> MimeTypes.AUDIO_MPEG
            "m4a", "mp4" -> MimeTypes.AUDIO_MP4
            "ts" -> MimeTypes.VIDEO_MP2T
            "ogg" -> MimeTypes.AUDIO_OGG
            "wav" -> MimeTypes.AUDIO_WAV
            else -> null
        }
    }

    fun pause() {
        player.playWhenReady = false
        player.pause()
    }

    fun stop() {
        isPlayingLocalFile = false
        player.stop()
        player.clearMediaItems()
    }

    fun seekTo(positionMs: Long) {
        if (isPlayingLocalFile) {
            player.seekTo(positionMs)
        }
    }

    fun currentPositionMs(): Long = player.currentPosition.coerceAtLeast(0L)

    fun durationMs(): Long = player.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L

    fun release() {
        player.removeListener(listener)
        player.release()
    }

    companion object {
        private const val TAG = "RadioPlayerManager"
    }
}
