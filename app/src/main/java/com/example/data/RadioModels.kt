package com.example.data

enum class AppTab {
    STATIONS,
    FAVORITES,
    SEARCH,
    RECORDINGS
}

enum class PlaybackStatusKind {
    READY,
    CONNECTING,
    LIVE,
    PAUSED,
    OFFLINE
}

data class RadioStation(
    val id: String,
    val name: String,
    val state: String,
    val streamUrl: String
)

data class RecordingItem(
    val id: String,
    val stationName: String,
    val state: String,
    val durationSeconds: Long,
    val filePath: String,
    val createdAtMillis: Long
)

data class RadioUiState(
    val showSplash: Boolean = true,
    val selectedTab: AppTab = AppTab.STATIONS,
    val isFullPlayerOpen: Boolean = false,
    val stations: List<RadioStation> = DefaultStations.list,
    val favorites: List<RadioStation> = emptyList(),
    val recordings: List<RecordingItem> = emptyList(),
    val searchQuery: String = "",
    val selectedStateFilter: String? = null,
    val isRefreshing: Boolean = false,
    val currentStation: RadioStation? = null,
    val isPlaying: Boolean = false,
    val isConnecting: Boolean = false,
    val statusText: String = "Ready",
    val statusKind: PlaybackStatusKind = PlaybackStatusKind.READY,
    val liveElapsedSeconds: Long = 0L,
    val isRecording: Boolean = false,
    val recordingElapsedSeconds: Long = 0L,
    val playingRecordingId: String? = null,
    val recordingPlaybackPositionMs: Long = 0L,
    val recordingPlaybackDurationMs: Long = 0L,
    val isOnline: Boolean = true,
    val transientMessage: String? = null
)
