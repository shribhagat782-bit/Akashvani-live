package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.RadioPlayerManager
import com.example.audio.StreamRecorder
import com.example.data.AppTab
import com.example.data.DefaultStations
import com.example.data.PlaybackStatusKind
import com.example.data.RadioStation
import com.example.data.RadioUiState
import com.example.data.RecordingItem
import com.example.data.StationRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AkashvaniViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = StationRepository(application)
    private val recorder = StreamRecorder(application)

    private val _uiState = MutableStateFlow(
        RadioUiState(
            stations = DefaultStations.list,
            favorites = repository.loadFavorites(),
            recordings = repository.loadRecordings(),
            isOnline = checkIsOnline(application)
        )
    )
    val uiState: StateFlow<RadioUiState> = _uiState.asStateFlow()

    private var liveTimerJob: Job? = null
    private var recordingTimerJob: Job? = null
    private var recPlaybackProgressJob: Job? = null
    private var retryJob: Job? = null
    private var toastJob: Job? = null
    private var streamRetryCount = 0

    private val connectivityManager =
        application.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            val wasOffline = !_uiState.value.isOnline
            _uiState.update { it.copy(isOnline = true) }
            if (wasOffline) {
                showTransientMessage("Back online")
                val current = _uiState.value.currentStation
                if (current != null && _uiState.value.statusKind == PlaybackStatusKind.OFFLINE) {
                    viewModelScope.launch { startLiveStream(current, isRetry = false) }
                }
            }
        }

        override fun onLost(network: Network) {
            _uiState.update { it.copy(isOnline = false) }
            if (_uiState.value.currentStation != null && _uiState.value.playingRecordingId == null) {
                _uiState.update {
                    it.copy(
                        isPlaying = false,
                        isConnecting = false,
                        statusText = "Low Network Connection",
                        statusKind = PlaybackStatusKind.OFFLINE
                    )
                }
            }
        }
    }

    private val playerManager = RadioPlayerManager(
        context = application,
        onStateChanged = { isPlaying, isBuffering ->
            val currentRecId = _uiState.value.playingRecordingId
            if (currentRecId != null) {
                if (isPlaying) {
                    startRecordingProgressPolling()
                } else {
                    stopRecordingProgressPolling()
                }
                return@RadioPlayerManager
            }

            if (_uiState.value.currentStation == null) return@RadioPlayerManager

            when {
                isPlaying -> {
                    streamRetryCount = 0
                    retryJob?.cancel()
                    _uiState.update {
                        it.copy(
                            isPlaying = true,
                            isConnecting = false,
                            statusText = if (it.isRecording) {
                                "Recording: ${formatDuration(it.recordingElapsedSeconds)}"
                            } else {
                                "Live Playing"
                            },
                            statusKind = PlaybackStatusKind.LIVE
                        )
                    }
                    startLiveTimer()
                }
                isBuffering -> {
                    _uiState.update {
                        it.copy(
                            isPlaying = false,
                            isConnecting = true,
                            statusText = if (streamRetryCount > 0) {
                                "Weak Network • Retrying ($streamRetryCount/3)…"
                            } else {
                                "Connecting…"
                            },
                            statusKind = PlaybackStatusKind.CONNECTING
                        )
                    }
                }
            }
        },
        onPlaybackError = {
            if (_uiState.value.playingRecordingId != null) {
                stopRecordingPlayback()
                showTransientMessage("Could not play recording")
                return@RadioPlayerManager
            }
            val station = _uiState.value.currentStation ?: return@RadioPlayerManager
            if (_uiState.value.isOnline && streamRetryCount < 3) {
                streamRetryCount++
                retryJob?.cancel()
                _uiState.update {
                    it.copy(
                        isPlaying = false,
                        isConnecting = true,
                        statusText = "Weak Network • Retrying ($streamRetryCount/3)…",
                        statusKind = PlaybackStatusKind.CONNECTING
                    )
                }
                retryJob = viewModelScope.launch {
                    delay(2200L)
                    startLiveStream(station, isRetry = true)
                }
            } else {
                stopLiveTimer()
                _uiState.update {
                    it.copy(
                        isPlaying = false,
                        isConnecting = false,
                        statusText = if (it.isOnline) "Link Offline" else "Low Network Connection",
                        statusKind = PlaybackStatusKind.OFFLINE
                    )
                }
            }
        },
        onRecordingEnded = {
            stopRecordingPlayback()
        }
    )

    init {
        registerNetworkMonitor()
        viewModelScope.launch {
            delay(1800L)
            dismissSplash()
        }
        refreshStations(silent = true)
    }

    private fun registerNetworkMonitor() {
        runCatching {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            connectivityManager?.registerNetworkCallback(request, networkCallback)
        }
    }

    private fun checkIsOnline(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun dismissSplash() {
        _uiState.update { it.copy(showSplash = false) }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun openFullPlayer() {
        if (_uiState.value.currentStation != null) {
            _uiState.update { it.copy(isFullPlayerOpen = true) }
        }
    }

    fun minimizeFullPlayer() {
        _uiState.update { it.copy(isFullPlayerOpen = false) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectStateFilter(state: String?) {
        _uiState.update {
            it.copy(selectedStateFilter = if (it.selectedStateFilter == state) null else state)
        }
    }

    fun refreshStations(silent: Boolean = false) {
        if (_uiState.value.isRefreshing) return
        viewModelScope.launch {
            if (!silent) _uiState.update { it.copy(isRefreshing = true) }
            val merged = repository.fetchMergedStations(_uiState.value.stations)
            _uiState.update { it.copy(stations = merged, isRefreshing = false) }
            if (!silent) showTransientMessage("Stations updated (${merged.size})")
        }
    }

    fun playStation(station: RadioStation, openPlayer: Boolean = true) {
        if (_uiState.value.isRecording) {
            stopAndSaveRecording()
        }
        stopRecordingPlayback()
        streamRetryCount = 0
        retryJob?.cancel()
        stopLiveTimer()

        _uiState.update {
            it.copy(
                currentStation = station,
                isFullPlayerOpen = openPlayer || it.isFullPlayerOpen,
                liveElapsedSeconds = 0L,
                isPlaying = false,
                isConnecting = true,
                statusText = if (it.isOnline) "Connecting…" else "Low Network Connection",
                statusKind = if (it.isOnline) PlaybackStatusKind.CONNECTING else PlaybackStatusKind.OFFLINE
            )
        }

        if (_uiState.value.isOnline) {
            startLiveStream(station, isRetry = false)
        }
    }

    private fun startLiveStream(station: RadioStation, isRetry: Boolean) {
        if (!isRetry) streamRetryCount = 0
        _uiState.update {
            it.copy(
                isConnecting = true,
                isPlaying = false,
                statusText = if (isRetry) "Weak Network • Retrying ($streamRetryCount/3)…" else "Connecting…",
                statusKind = PlaybackStatusKind.CONNECTING
            )
        }
        playerManager.playLiveStream(station.streamUrl)
    }

    fun togglePlayPause() {
        val state = _uiState.value
        val station = state.currentStation ?: run {
            state.stations.firstOrNull()?.let { playStation(it, openPlayer = false) }
            return
        }

        if (state.playingRecordingId != null) {
            stopRecordingPlayback()
        }

        if (state.isPlaying || state.isConnecting) {
            retryJob?.cancel()
            stopLiveTimer()
            playerManager.pause()
            _uiState.update {
                it.copy(
                    isPlaying = false,
                    isConnecting = false,
                    statusText = "Paused",
                    statusKind = PlaybackStatusKind.PAUSED
                )
            }
        } else {
            startLiveStream(station, isRetry = false)
        }
    }

    fun playNextStation() {
        val ordered = orderedStations()
        if (ordered.isEmpty()) return
        val currentIdx = _uiState.value.currentStation?.let { cur ->
            ordered.indexOfFirst { it.id == cur.id }
        } ?: -1
        val next = ordered[(currentIdx + 1) % ordered.size]
        playStation(next, openPlayer = _uiState.value.isFullPlayerOpen)
    }

    fun playPreviousStation() {
        val ordered = orderedStations()
        if (ordered.isEmpty()) return
        val currentIdx = _uiState.value.currentStation?.let { cur ->
            ordered.indexOfFirst { it.id == cur.id }
        } ?: 0
        val prev = ordered[(currentIdx - 1 + ordered.size) % ordered.size]
        playStation(prev, openPlayer = _uiState.value.isFullPlayerOpen)
    }

    fun playRandomStation() {
        val ordered = orderedStations()
        if (ordered.isEmpty()) return
        val currentId = _uiState.value.currentStation?.id
        val pool = ordered.filter { it.id != currentId }.ifEmpty { ordered }
        playStation(pool.random(), openPlayer = _uiState.value.isFullPlayerOpen)
    }

    fun closePlayer() {
        if (_uiState.value.isRecording) {
            stopAndSaveRecording()
        }
        retryJob?.cancel()
        stopLiveTimer()
        playerManager.stop()
        _uiState.update {
            it.copy(
                currentStation = null,
                isFullPlayerOpen = false,
                isPlaying = false,
                isConnecting = false,
                liveElapsedSeconds = 0L,
                statusText = "Stopped",
                statusKind = PlaybackStatusKind.READY
            )
        }
    }

    fun toggleFavorite(station: RadioStation) {
        val currentFavs = _uiState.value.favorites.toMutableList()
        val existingIdx = currentFavs.indexOfFirst { it.id == station.id }
        if (existingIdx >= 0) {
            currentFavs.removeAt(existingIdx)
            showTransientMessage("Removed from Favorites")
        } else {
            currentFavs.add(0, station)
            showTransientMessage("Added to Favorites")
        }
        repository.saveFavorites(currentFavs)
        _uiState.update { it.copy(favorites = currentFavs) }
    }

    fun removeFavorite(stationId: String) {
        val updated = _uiState.value.favorites.filterNot { it.id == stationId }
        repository.saveFavorites(updated)
        _uiState.update { it.copy(favorites = updated) }
    }

    fun toggleRecording() {
        val state = _uiState.value
        val station = state.currentStation ?: return
        if (!state.isRecording) {
            if (!state.isOnline) {
                showTransientMessage("Cannot record offline")
                return
            }
            recorder.start(viewModelScope, station)
            _uiState.update {
                it.copy(
                    isRecording = true,
                    recordingElapsedSeconds = 0L,
                    statusText = "Recording: 00:00",
                    statusKind = PlaybackStatusKind.LIVE
                )
            }
            recordingTimerJob?.cancel()
            recordingTimerJob = viewModelScope.launch {
                while (isActive) {
                    delay(1000L)
                    _uiState.update { current ->
                        val nextSec = current.recordingElapsedSeconds + 1L
                        current.copy(
                            recordingElapsedSeconds = nextSec,
                            statusText = "Recording: ${formatDuration(nextSec)}"
                        )
                    }
                }
            }
        } else {
            stopAndSaveRecording()
        }
    }

    private fun stopAndSaveRecording() {
        recordingTimerJob?.cancel()
        recordingTimerJob = null
        _uiState.update {
            it.copy(
                isRecording = false,
                recordingElapsedSeconds = 0L,
                statusText = if (it.isPlaying) "Live Playing" else "Saving recording…"
            )
        }
        viewModelScope.launch {
            when (val result = recorder.stopAndSave()) {
                is StreamRecorder.RecordingResult.Saved -> {
                    val saved = result.item
                    val updated = listOf(saved) + _uiState.value.recordings
                    repository.saveRecordings(updated)
                    _uiState.update {
                        it.copy(
                            recordings = updated,
                            statusText = if (it.isPlaying) "Live Playing" else "Paused",
                            statusKind = if (it.isPlaying) PlaybackStatusKind.LIVE else PlaybackStatusKind.PAUSED
                        )
                    }
                    showTransientMessage("Recording saved (${formatDuration(saved.durationSeconds)})")
                }
                is StreamRecorder.RecordingResult.Error -> {
                    _uiState.update {
                        it.copy(
                            statusText = if (it.isPlaying) "Live Playing" else "Paused",
                            statusKind = if (it.isPlaying) PlaybackStatusKind.LIVE else PlaybackStatusKind.PAUSED
                        )
                    }
                    showTransientMessage(result.message)
                }
            }
        }
    }

    fun togglePlayRecording(item: RecordingItem) {
        if (_uiState.value.playingRecordingId == item.id) {
            stopRecordingPlayback()
            return
        }
        if (_uiState.value.isRecording) {
            stopAndSaveRecording()
        }
        stopLiveTimer()
        _uiState.update {
            it.copy(
                isPlaying = false,
                isConnecting = false,
                playingRecordingId = item.id,
                recordingPlaybackPositionMs = 0L,
                recordingPlaybackDurationMs = item.durationSeconds * 1000L,
                statusText = "Playing recording"
            )
        }
        playerManager.playLocalRecording(item.filePath)
        startRecordingProgressPolling()
    }

    fun seekRecording(positionMs: Long) {
        if (_uiState.value.playingRecordingId != null) {
            playerManager.seekTo(positionMs)
            _uiState.update { it.copy(recordingPlaybackPositionMs = positionMs) }
        }
    }

    fun deleteRecording(item: RecordingItem) {
        if (_uiState.value.playingRecordingId == item.id) {
            stopRecordingPlayback()
        }
        recorder.deleteFile(item.filePath)
        val updated = _uiState.value.recordings.filterNot { it.id == item.id }
        repository.saveRecordings(updated)
        _uiState.update { it.copy(recordings = updated) }
        showTransientMessage("Recording deleted")
    }

    private fun stopRecordingPlayback() {
        stopRecordingProgressPolling()
        if (_uiState.value.playingRecordingId != null) {
            playerManager.stop()
            _uiState.update {
                it.copy(
                    playingRecordingId = null,
                    recordingPlaybackPositionMs = 0L,
                    recordingPlaybackDurationMs = 0L,
                    statusText = "Paused",
                    statusKind = PlaybackStatusKind.PAUSED
                )
            }
        }
    }

    private fun startLiveTimer() {
        liveTimerJob?.cancel()
        liveTimerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                _uiState.update { it.copy(liveElapsedSeconds = it.liveElapsedSeconds + 1L) }
            }
        }
    }

    private fun stopLiveTimer() {
        liveTimerJob?.cancel()
        liveTimerJob = null
    }

    private fun startRecordingProgressPolling() {
        recPlaybackProgressJob?.cancel()
        recPlaybackProgressJob = viewModelScope.launch {
            while (isActive) {
                val pos = playerManager.currentPositionMs()
                val dur = playerManager.durationMs()
                _uiState.update {
                    it.copy(
                        recordingPlaybackPositionMs = pos,
                        recordingPlaybackDurationMs = if (dur > 0L) dur else it.recordingPlaybackDurationMs
                    )
                }
                delay(300L)
            }
        }
    }

    private fun stopRecordingProgressPolling() {
        recPlaybackProgressJob?.cancel()
        recPlaybackProgressJob = null
    }

    private fun orderedStations(): List<RadioStation> {
        return DefaultStations.groupByState(_uiState.value.stations).flatMap { it.second }
    }

    private fun showTransientMessage(message: String) {
        toastJob?.cancel()
        _uiState.update { it.copy(transientMessage = message) }
        toastJob = viewModelScope.launch {
            delay(2200L)
            _uiState.update { it.copy(transientMessage = null) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        runCatching { connectivityManager?.unregisterNetworkCallback(networkCallback) }
        recorder.stopAndDiscard()
        playerManager.release()
    }

    companion object {
        fun formatDuration(totalSeconds: Long): String {
            val s = totalSeconds.coerceAtLeast(0L)
            val h = s / 3600L
            val m = (s % 3600L) / 60L
            val r = s % 60L
            return if (h > 0L) {
                "%02d:%02d:%02d".format(h, m, r)
            } else {
                "%02d:%02d".format(m, r)
            }
        }
    }
}
