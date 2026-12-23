package com.example.audio

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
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

    val player: ExoPlayer = ExoPlayer.Builder(context.applicationContext)
        .setMediaSourceFactory(DefaultMediaSourceFactory(context.applicationContext).setDataSourceFactory(httpDataSourceFactory))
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
        if (!file.exists()) {
            onRecordingEnded()
            return
        }
        isPlayingLocalFile = true
        val mediaItem = MediaItem.fromUri(Uri.fromFile(file))
        player.stop()
        player.setMediaItem(mediaItem)
        player.prepare()
        player.playWhenReady = true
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
}
