package com.example.audio

import com.example.data.LoopMode
import com.example.data.TrackEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PlaybackSnapshot(
    val activeTrack: TrackEntity? = null,
    val queueTracks: List<TrackEntity> = emptyList(),
    val isPlaying: Boolean = false,
    val isMusicPlaying: Boolean = false,
    val isAmbientPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val loopMode: LoopMode = LoopMode.ONE,
    val activeAmbientLevels: Map<String, Float> = emptyMap(),
    val musicVolume: Float = 0.85f,
    val ambientVolume: Float = 1.0f,
    val sleepTimerRemainingMs: Long = 0L,
    val sleepTimerTotalMs: Long = 0L,
    val fadeOutSeconds: Int = 60,
    val isFadingOut: Boolean = false,
    val autoWakeOnTimerEnd: Boolean = false,
    val errorMessage: String? = null,
) {
    val isTimerActive: Boolean get() = sleepTimerRemainingMs > 0L
    val hasActiveAudio: Boolean get() = activeTrack != null || activeAmbientLevels.isNotEmpty()
    val displayTitle: String
        get() = when {
            activeTrack != null && activeAmbientLevels.isNotEmpty() -> activeTrack.title
            activeTrack != null -> activeTrack.title
            activeAmbientLevels.isNotEmpty() -> activeAmbientLevels.keys.joinToString(" + ") { id ->
                com.example.data.AmbientTemplates.byId(id)?.title ?: id
            }
            else -> "Soft Rain + Brown"
        }
    val displaySubtitle: String
        get() = when {
            isFadingOut -> "Gently fading out…"
            activeTrack != null && activeAmbientLevels.isNotEmpty() ->
                "${activeTrack.artist} • +${activeAmbientLevels.size} ambient"
            activeTrack != null -> activeTrack.artist
            activeAmbientLevels.isNotEmpty() -> "Offline ambient mix"
            else -> "Tap Play to start sleep audio"
        }
}

object PlaybackBridge {
    private val _snapshot = MutableStateFlow(PlaybackSnapshot())
    val snapshot: StateFlow<PlaybackSnapshot> = _snapshot.asStateFlow()

    @Volatile
    var commandHandler: ((PlaybackCommand) -> Unit)? = null

    fun update(transform: (PlaybackSnapshot) -> PlaybackSnapshot) {
        _snapshot.value = transform(_snapshot.value)
    }

    fun dispatch(command: PlaybackCommand) {
        commandHandler?.invoke(command)
    }
}

sealed class PlaybackCommand {
    data class PlayTrack(val track: TrackEntity, val queue: List<TrackEntity> = listOf(track)) : PlaybackCommand()
    data object TogglePlayPause : PlaybackCommand()
    data object ClosePlayer : PlaybackCommand()
    data object CompleteSleep : PlaybackCommand()
    data object StopAll : PlaybackCommand()
    data object NextTrack : PlaybackCommand()
    data object PreviousTrack : PlaybackCommand()
    data class SeekTo(val positionMs: Long) : PlaybackCommand()
    data class SetLoopMode(val mode: LoopMode) : PlaybackCommand()
    data class SetAmbientLevels(val levels: Map<String, Float>, val autoStart: Boolean = true) : PlaybackCommand()
    data class SetMusicVolume(val volume: Float) : PlaybackCommand()
    data class SetAmbientVolume(val volume: Float) : PlaybackCommand()
    data class StartSleepTimer(val minutes: Int, val fadeOutSeconds: Int, val autoWake: Boolean) : PlaybackCommand()
    data object CancelSleepTimer : PlaybackCommand()
    data object ClearError : PlaybackCommand()
}
