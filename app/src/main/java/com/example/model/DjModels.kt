package com.example.model

import androidx.annotation.DrawableRes

enum class DeckId { A, B }

enum class DjScreen {
    CONSOLE,
    LIBRARY,
    FILE_IMPORT,
    VOCAL_REMOVER,
    STEM_SEPARATION,
    AI_AUTO_DJ,
    TEN_BAND_EQ,
    AUDIO_EFFECTS,
    RECORDING_STUDIO,
    SETTINGS
}

enum class CrossfaderCurve(val label: String) {
    CONSTANT_POWER("Smooth Power"),
    LINEAR("Linear Blend"),
    SCRATCH_CUT("Sharp Cut")
}

enum class FxTarget(val label: String) {
    DECK_A("Deck A"),
    DECK_B("Deck B"),
    MASTER("Master")
}

enum class FxType(val label: String, val xLabel: String, val yLabel: String) {
    FILTER("Resonant Filter", "Cutoff", "Resonance"),
    ECHO("Beat Echo", "Beat Div", "Feedback"),
    REVERB("Club Reverb", "Room Size", "Wet Mix"),
    FLANGER("Jet Flanger", "LFO Rate", "Depth"),
    BITCRUSH("Bitcrusher", "Downsample", "Bit Crush"),
    GATE("Beat Gate", "Gate Rate", "Gate Depth")
}

data class DjTrack(
    val id: String,
    val title: String,
    val artist: String,
    val genre: String,
    val bpm: Float,
    val musicalKey: String,
    val durationMs: Long,
    val energy: Float,
    @DrawableRes val artworkRes: Int,
    val waveformPeaks: List<Float>,
    val isBuiltIn: Boolean = true,
    val sourceUri: String? = null,
    val presetIndex: Int = 0
)

data class VocalRemoverConfig(
    val enabled: Boolean = false,
    val isolateVocals: Boolean = false, // false = remove vocals (karaoke), true = acapella solo
    val strength: Float = 0.85f,        // 0..1
    val lowCutHz: Float = 260f,         // Preserve bass below this frequency
    val highCutHz: Float = 4200f,       // Preserve hats/air above this frequency
    val bassPreserve: Float = 0.9f
)

data class StemConfig(
    val vocalsGain: Float = 1.0f,       // 0..1.5
    val drumsGain: Float = 1.0f,
    val bassGain: Float = 1.0f,
    val melodicGain: Float = 1.0f,
    val vocalsMuted: Boolean = false,
    val drumsMuted: Boolean = false,
    val bassMuted: Boolean = false,
    val melodicMuted: Boolean = false,
    val soloStem: String? = null        // null, "VOCALS", "DRUMS", "BASS", "MELODIC"
)

data class DeckState(
    val deckId: DeckId,
    val track: DjTrack? = null,
    val isPlaying: Boolean = false,
    val isLoading: Boolean = false,
    val positionFraction: Float = 0f,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val baseBpm: Float = 126.0f,
    val tempoOffsetPercent: Float = 0f, // e.g., -16..+16
    val pitchBendPercent: Float = 0f,   // momentary beat-match nudge (-4..+4%)
    val channelVolume: Float = 0.85f,   // 0..1
    val eqHighDb: Float = 0f,           // -12..+12 dB
    val eqMidDb: Float = 0f,            // -12..+12 dB
    val eqLowDb: Float = 0f,            // -12..+12 dB
    val headphoneCue: Boolean = false,
    val isSynced: Boolean = false,
    val tapCount: Int = 0,
    val isTapActive: Boolean = false,
    val loopInFraction: Float? = null,
    val loopOutFraction: Float? = null,
    val isLoopActive: Boolean = false,
    val vinylAngleDeg: Float = 0f,
    val peakLevel: Float = 0f,
    val beatPhase: Float = 0f,
    val vocalRemover: VocalRemoverConfig = VocalRemoverConfig(),
    val stems: StemConfig = StemConfig()
) {
    val effectiveBpm: Float
        get() = baseBpm * (1f + (tempoOffsetPercent + pitchBendPercent) / 100f)
}

data class FxState(
    val target: FxTarget = FxTarget.MASTER,
    val selectedFx: FxType = FxType.FILTER,
    val enabled: Boolean = false,
    val paramX: Float = 0.5f,           // 0..1
    val paramY: Float = 0.5f,           // 0..1
    val wetMix: Float = 0.65f           // 0..1
)

data class TenBandEqState(
    val enabled: Boolean = true,
    val presetName: String = "Club Flat",
    val gainsDb: List<Float> = List(10) { 0f } // 31, 62, 125, 250, 500, 1k, 2k, 4k, 8k, 16k
)

data class AutoDjTransitionStep(
    val fromTrackId: String,
    val toTrackId: String,
    val targetBpm: Float,
    val transitionStyle: String,
    val transitionBeats: Int,
    val djCueNote: String
)

data class AutoDjPlan(
    val mixTitle: String,
    val vibeSummary: String,
    val orderedTrackIds: List<String>,
    val transitions: List<AutoDjTransitionStep>
)

sealed interface AiTaskState<out T> {
    data object Idle : AiTaskState<Nothing>
    data object Loading : AiTaskState<Nothing>
    data class Success<T>(val data: T) : AiTaskState<T>
    data class Error(val message: String) : AiTaskState<Nothing>
}

data class AiStemRecommendation(
    val presetTitle: String,
    val rationale: String,
    val vocalsGain: Float,
    val drumsGain: Float,
    val bassGain: Float,
    val melodicGain: Float,
    val vocalLowCutHz: Float,
    val vocalHighCutHz: Float,
    val vocalStrength: Float
)

data class RecordingItem(
    val fileName: String,
    val filePath: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val createdAtMs: Long
)

data class DjSettings(
    val crossfaderCurve: CrossfaderCurve = CrossfaderCurve.CONSTANT_POWER,
    val tempoRangePercent: Float = 16f, // 8f, 16f, or 50f
    val bufferFrames: Int = 1024,       // 512, 1024, 2048
    val autoBpmOnImport: Boolean = true,
    val jogSensitivity: Float = 1.0f,   // 0.6f, 1.0f, 1.5f
    val pureAmoledBlack: Boolean = true,
    val hapticFeedback: Boolean = true,
    val splitHeadphoneCue: Boolean = false
)

data class DjConsoleUiState(
    val currentScreen: DjScreen = DjScreen.CONSOLE,
    val deckA: DeckState = DeckState(DeckId.A),
    val deckB: DeckState = DeckState(DeckId.B),
    val crossfader: Float = 0.0f,       // -1.0 (Full A) .. 0.0 (Center) .. +1.0 (Full B)
    val masterVolume: Float = 0.88f,
    val masterLevelLeft: Float = 0f,
    val masterLevelRight: Float = 0f,
    val masterPeakLeft: Float = 0f,
    val masterPeakRight: Float = 0f,
    val isRecording: Boolean = false,
    val recordingElapsedMs: Long = 0L,
    val micOverdubEnabled: Boolean = false,
    val micPermissionGranted: Boolean = false,
    val libraryTracks: List<DjTrack> = emptyList(),
    val isImportingFile: Boolean = false,
    val importStatusMessage: String? = null,
    val fxState: FxState = FxState(),
    val tenBandEq: TenBandEqState = TenBandEqState(),
    val recordings: List<RecordingItem> = emptyList(),
    val playingRecordingPath: String? = null,
    val settings: DjSettings = DjSettings(),
    val autoDjPlanState: AiTaskState<AutoDjPlan> = AiTaskState.Idle,
    val isAutoDjRunning: Boolean = false,
    val autoDjStatusText: String = "Ready to generate an AI harmonic setlist",
    val autoDjStyle: String = "Club Seamless",
    val autoDjBeats: Int = 16,
    val aiStemState: AiTaskState<AiStemRecommendation> = AiTaskState.Idle,
    val selectedToolDeck: DeckId = DeckId.A,
    val statusBanner: String? = null
)
