package com.example.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.util.Log
import com.example.model.CrossfaderCurve
import com.example.model.DeckId
import com.example.model.FxState
import com.example.model.FxTarget
import com.example.model.FxType
import com.example.model.RecordingItem
import com.example.model.StemConfig
import com.example.model.TenBandEqState
import com.example.model.VocalRemoverConfig
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Flagship Real-Time 44.1kHz Stereo Dual-Deck DJ Audio & DSP Engine.
 * Drives live AudioTrack output with zero-allocation per-sample DSP:
 * - Dual simultaneous decks with tempo resampling & vinyl jog/scratch
 * - 3-Band EQ per deck (Low/Mid/High)
 * - Real-time Mid-Side Vocal Remover & Acapella Isolation per deck
 * - Real-time 4-Stem Separation (Vocals, Drums, Bass, Melodic) per deck
 * - Real-time FX Rack (Resonant Filter, Beat Echo, Club Reverb, Flanger, Bitcrusher, Beat Gate)
 * - 10-Band Master Graphic EQ
 * - Crossfader with selectable curve (Constant Power, Linear, Scratch Cut)
 * - Stereo RMS/Peak LED metering
 * - Live WAV Master Recording + optional AudioRecord Mic Overdub
 */
class DjAudioEngine(private val context: Context) {

    companion object {
        private const val TAG = "DjAudioEngine"
        const val SAMPLE_RATE = 44100
        val TEN_BAND_FREQS = floatArrayOf(
            31f, 62f, 125f, 250f, 500f, 1000f, 2000f, 4000f, 8000f, 16000f
        )
    }

    data class EngineTelemetry(
        val deckAIsPlaying: Boolean,
        val deckAPositionFraction: Float,
        val deckAPositionMs: Long,
        val deckADurationMs: Long,
        val deckAPeak: Float,
        val deckABeatPhase: Float,
        val deckAVinylDeltaDeg: Float,
        val deckBIsPlaying: Boolean,
        val deckBPositionFraction: Float,
        val deckBPositionMs: Long,
        val deckBDurationMs: Long,
        val deckBPeak: Float,
        val deckBBeatPhase: Float,
        val deckBVinylDeltaDeg: Float,
        val masterLevelLeft: Float,
        val masterLevelRight: Float,
        val masterPeakLeft: Float,
        val masterPeakRight: Float,
        val recordingElapsedMs: Long
    )

    private class DeckChannel {
        @Volatile var pcm: ShortArray = ShortArray(0)
        @Volatile var totalFrames: Int = 0
        @Volatile var isPlaying: Boolean = false
        @Volatile var playheadFrame: Double = 0.0
        @Volatile var baseBpm: Float = 126f
        @Volatile var playbackRate: Double = 1.0
        @Volatile var pitchBendOffset: Double = 0.0
        @Volatile var scratchVelocity: Double = 0.0
        @Volatile var channelVolume: Float = 0.85f
        @Volatile var headphoneCue: Boolean = false
        @Volatile var loopInFrame: Double = -1.0
        @Volatile var loopOutFrame: Double = -1.0
        @Volatile var loopEnabled: Boolean = false
        @Volatile var vocalRemover: VocalRemoverConfig = VocalRemoverConfig()
        @Volatile var stems: StemConfig = StemConfig()
        @Volatile var peakLevel: Float = 0f
        @Volatile var accumulatedVinylDeg: Float = 0f

        // 3-Band Deck EQ
        val eqLow = StereoBiquadFilter(SAMPLE_RATE.toFloat()).apply { setLowShelf(220f, 0f) }
        val eqMid = StereoBiquadFilter(SAMPLE_RATE.toFloat()).apply { setPeakingEq(1050f, 0.9f, 0f) }
        val eqHigh = StereoBiquadFilter(SAMPLE_RATE.toFloat()).apply { setHighShelf(4200f, 0f) }

        // Vocal Remover & 4-Stem Crossover Filters
        val vocalBandMid = MonoBiquadFilter(SAMPLE_RATE.toFloat()).apply { setBandPass(1350f, 0.72f) }
        val bassLp = StereoBiquadFilter(SAMPLE_RATE.toFloat()).apply { setLowPass(175f, 0.707f) }
        val highAirHp = StereoBiquadFilter(SAMPLE_RATE.toFloat()).apply { setHighPass(5200f, 0.707f) }
        var fastEnv = 0f
        var slowEnv = 0f

        fun update3BandEq(lowDb: Float, midDb: Float, highDb: Float) {
            eqLow.setLowShelf(220f, lowDb.coerceIn(-18f, 12f))
            eqMid.setPeakingEq(1050f, 0.9f, midDb.coerceIn(-18f, 12f))
            eqHigh.setHighShelf(4200f, highDb.coerceIn(-18f, 12f))
        }

        fun updateVocalFilter(lowCutHz: Float, highCutHz: Float) {
            val center = sqrt(lowCutHz.coerceIn(120f, 1200f) * highCutHz.coerceIn(1500f, 7000f))
            val bw = (highCutHz - lowCutHz).coerceAtLeast(400f)
            val q = (center / bw).coerceIn(0.4f, 3.0f)
            vocalBandMid.setBandPass(center, q)
        }
    }

    private val deckA = DeckChannel()
    private val deckB = DeckChannel()

    // Master & Mixing controls
    @Volatile private var crossfader: Float = 0.0f // -1..+1
    @Volatile private var crossfaderCurve: CrossfaderCurve = CrossfaderCurve.CONSTANT_POWER
    @Volatile private var masterVolume: Float = 0.88f
    @Volatile private var splitHeadphoneCue: Boolean = false
    @Volatile private var fxState: FxState = FxState()
    @Volatile private var tenBandEnabled: Boolean = true
    @Volatile private var bufferFrames: Int = 1024

    // 10-Band Master Graphic EQ Filters
    private val tenBandFilters = Array(10) { idx ->
        StereoBiquadFilter(SAMPLE_RATE.toFloat()).apply {
            setPeakingEq(TEN_BAND_FREQS[idx], 1.4f, 0f)
        }
    }

    // FX Rack DSP State
    private val fxFilter = StereoBiquadFilter(SAMPLE_RATE.toFloat()).apply { setLowPass(16000f, 0.8f) }
    private val echoBufL = FloatArray(SAMPLE_RATE * 2)
    private val echoBufR = FloatArray(SAMPLE_RATE * 2)
    private var echoWriteIdx = 0

    // Schroeder Reverb 4 Comb buffers + Allpass
    private val revComb1 = FloatArray(1557)
    private val revComb2 = FloatArray(1617)
    private val revComb3 = FloatArray(1491)
    private val revComb4 = FloatArray(1422)
    private var revIdx1 = 0; private var revIdx2 = 0; private var revIdx3 = 0; private var revIdx4 = 0

    // Flanger delay buffer
    private val flangerBufL = FloatArray(1024)
    private val flangerBufR = FloatArray(1024)
    private var flangerWriteIdx = 0
    private var flangerPhase = 0.0

    // Bitcrusher & Gate state
    private var crushCounter = 0
    private var crushHoldL = 0f
    private var crushHoldR = 0f
    private var gateSampleCounter = 0L

    // Metering
    @Volatile private var masterRmsL = 0f
    @Volatile private var masterRmsR = 0f
    @Volatile private var masterPeakHoldL = 0f
    @Volatile private var masterPeakHoldR = 0f

    // Recording Studio
    val wavRecorder = WavRecorder(context)
    @Volatile private var isRecording = false
    @Volatile private var recordingStartMs = 0L

    // Optional Recording Playback Preview
    @Volatile private var previewPcm: ShortArray? = null
    @Volatile private var previewPos: Int = 0
    @Volatile private var isPreviewingRecording = false

    // Optional Live Mic Overdub
    @Volatile private var micOverdubEnabled = false
    private var audioRecord: AudioRecord? = null
    private val micScratchBuf = ShortArray(2048)

    @Volatile private var isRunning = false
    private var audioThread: Thread? = null
    private var audioTrack: AudioTrack? = null

    fun start() {
        if (isRunning) return
        isRunning = true
        audioThread = thread(name = "EchoBeat-DSP-Thread", priority = Thread.MAX_PRIORITY) {
            runAudioLoop()
        }
    }

    fun release() {
        isRunning = false
        stopMicOverdub()
        if (isRecording) {
            isRecording = false
            wavRecorder.stopRecording()
        }
        try {
            audioThread?.join(500)
        } catch (_: Exception) {
        }
        try {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.release()
        } catch (_: Exception) {
        }
        audioTrack = null
    }

    private fun deck(id: DeckId): DeckChannel = if (id == DeckId.A) deckA else deckB

    fun loadTrackPcm(id: DeckId, pcm: ShortArray, bpm: Float) {
        val ch = deck(id)
        val wasPlaying = ch.isPlaying
        ch.isPlaying = false
        ch.pcm = pcm
        ch.totalFrames = pcm.size / 2
        ch.playheadFrame = 0.0
        ch.baseBpm = bpm.coerceIn(60f, 200f)
        ch.loopInFrame = -1.0
        ch.loopOutFrame = -1.0
        ch.loopEnabled = false
        ch.eqLow.resetState()
        ch.eqMid.resetState()
        ch.eqHigh.resetState()
        ch.isPlaying = wasPlaying && ch.totalFrames > 0
    }

    fun setPlaying(id: DeckId, playing: Boolean) {
        val ch = deck(id)
        if (ch.totalFrames > 0) {
            ch.isPlaying = playing
        }
    }

    fun stopDeck(id: DeckId) {
        val ch = deck(id)
        ch.isPlaying = false
        ch.playheadFrame = 0.0
        ch.scratchVelocity = 0.0
        ch.pitchBendOffset = 0.0
    }

    fun seekFraction(id: DeckId, fraction: Float) {
        val ch = deck(id)
        if (ch.totalFrames > 0) {
            ch.playheadFrame = (fraction.coerceIn(0f, 0.999f) * ch.totalFrames).toDouble()
        }
    }

    /**
     * Marks the seamless Loop In boundary at the current playhead frame.
     * Returns (loopInFraction, loopOutFractionOrNull, isLoopActive).
     */
    fun setLoopIn(id: DeckId): Triple<Float?, Float?, Boolean> {
        val ch = deck(id)
        if (ch.totalFrames <= 0) return Triple(null, null, false)
        ch.loopInFrame = ch.playheadFrame.coerceIn(0.0, (ch.totalFrames - 1).toDouble())
        if (ch.loopOutFrame >= 0.0 && ch.loopOutFrame <= ch.loopInFrame + 2205.0) {
            ch.loopOutFrame = -1.0
            ch.loopEnabled = false
        }
        val inFrac = (ch.loopInFrame / ch.totalFrames).toFloat().coerceIn(0f, 1f)
        val outFrac = if (ch.loopOutFrame >= 0.0) (ch.loopOutFrame / ch.totalFrames).toFloat().coerceIn(0f, 1f) else null
        return Triple(inFrac, outFrac, ch.loopEnabled)
    }

    /**
     * Marks the seamless Loop Out boundary at the current playhead frame and activates looping.
     * If Loop In wasn't set yet, automatically sets Loop In 4 beats earlier for instant looping.
     * Returns (loopInFraction, loopOutFraction, isLoopActive).
     */
    fun setLoopOut(id: DeckId): Triple<Float?, Float?, Boolean> {
        val ch = deck(id)
        if (ch.totalFrames <= 2205) return Triple(null, null, false)
        val framesPerBeat = SAMPLE_RATE * 60.0 / ch.baseBpm.coerceIn(60f, 200f)

        var inFrame = ch.loopInFrame
        var outFrame = ch.playheadFrame

        if (inFrame < 0.0) {
            // Convenience: if user taps OUT directly, create a 4-beat loop ending at current position
            inFrame = (outFrame - framesPerBeat * 4.0).coerceAtLeast(0.0)
            if (outFrame - inFrame < framesPerBeat) {
                inFrame = 0.0
                outFrame = (framesPerBeat * 4.0).coerceAtMost((ch.totalFrames - 1).toDouble())
            }
        } else if (outFrame <= inFrame + 2205.0) {
            // Ensure minimum musical loop length (1 beat) if OUT tapped too close to IN
            outFrame = (inFrame + framesPerBeat).coerceAtMost((ch.totalFrames - 1).toDouble())
        }

        ch.loopInFrame = inFrame.coerceIn(0.0, (ch.totalFrames - 2).toDouble())
        ch.loopOutFrame = outFrame.coerceIn(ch.loopInFrame + 1024.0, (ch.totalFrames - 1).toDouble())
        ch.loopEnabled = true
        // Snap cleanly into the loop so the loop repeats immediately
        if (ch.playheadFrame >= ch.loopOutFrame || ch.playheadFrame < ch.loopInFrame) {
            ch.playheadFrame = ch.loopInFrame
        }

        val inFrac = (ch.loopInFrame / ch.totalFrames).toFloat().coerceIn(0f, 1f)
        val outFrac = (ch.loopOutFrame / ch.totalFrames).toFloat().coerceIn(0f, 1f)
        return Triple(inFrac, outFrac, true)
    }

    /**
     * Reloop / Exit toggle:
     * - If loop is currently active: exits the loop seamlessly while preserving IN/OUT points.
     * - If loop is inactive and valid IN/OUT points exist: re-enters the loop from Loop In immediately.
     */
    fun toggleReloopOrExit(id: DeckId): Triple<Float?, Float?, Boolean> {
        val ch = deck(id)
        if (ch.totalFrames <= 0) return Triple(null, null, false)
        if (ch.loopEnabled) {
            ch.loopEnabled = false
        } else if (ch.loopInFrame >= 0.0 && ch.loopOutFrame > ch.loopInFrame + 1024.0) {
            ch.loopEnabled = true
            ch.playheadFrame = ch.loopInFrame
        }
        val inFrac = if (ch.loopInFrame >= 0.0) (ch.loopInFrame / ch.totalFrames).toFloat().coerceIn(0f, 1f) else null
        val outFrac = if (ch.loopOutFrame >= 0.0) (ch.loopOutFrame / ch.totalFrames).toFloat().coerceIn(0f, 1f) else null
        return Triple(inFrac, outFrac, ch.loopEnabled)
    }

    fun applyVinylScratchDelta(id: DeckId, deltaFrames: Double) {
        val ch = deck(id)
        if (ch.totalFrames <= 0) return
        var next = ch.playheadFrame + deltaFrames
        while (next < 0) next += ch.totalFrames
        while (next >= ch.totalFrames) next -= ch.totalFrames
        ch.playheadFrame = next
        ch.scratchVelocity = (deltaFrames / 420.0).coerceIn(-2.5, 2.5)
    }

    fun releaseVinylScratch(id: DeckId) {
        deck(id).scratchVelocity = 0.0
    }

    fun setTempoOffsetPercent(id: DeckId, offsetPercent: Float) {
        deck(id).playbackRate = (1.0 + offsetPercent / 100.0).coerceIn(0.5, 1.5)
    }

    /**
     * Momentary pitch bend (+/- nudge) layered temporarily on top of the deck's tempo rate
     * for precision manual beat-matching without altering the tempo slider position.
     */
    fun setPitchBendPercent(id: DeckId, bendPercent: Float) {
        deck(id).pitchBendOffset = (bendPercent / 100.0).coerceIn(-0.12, 0.12)
    }

    /**
     * Updates the deck's authoritative beat-grid base BPM (e.g. from manual TAP tempo)
     * so Beat Sync, Beat Echo, Beat Gate, and phase alignment immediately lock to the tapped BPM.
     */
    fun setDeckBaseBpm(id: DeckId, bpm: Float) {
        val ch = deck(id)
        ch.baseBpm = bpm.coerceIn(60f, 200f)
        ch.playbackRate = 1.0
    }

    /**
     * Real Beat Sync: locks target deck's tempo to master deck's effective BPM
     * AND aligns beat phase to the nearest downbeat fraction!
     */
    fun syncBeatToOtherDeck(targetId: DeckId): Float {
        val target = deck(targetId)
        val master = deck(if (targetId == DeckId.A) DeckId.B else DeckId.A)
        val masterEffectiveBpm = master.baseBpm * master.playbackRate.toFloat()
        val requiredRate = (masterEffectiveBpm / target.baseBpm).coerceIn(0.5f, 1.5f)
        target.playbackRate = requiredRate.toDouble()

        // Phase align target playhead to master's current beat phase
        if (master.totalFrames > 0 && target.totalFrames > 0) {
            val masterFramesPerBeat = SAMPLE_RATE * 60.0 / master.baseBpm
            val targetFramesPerBeat = SAMPLE_RATE * 60.0 / target.baseBpm
            val masterPhase = (master.playheadFrame % masterFramesPerBeat) / masterFramesPerBeat
            val currentTargetBeatIdx = kotlin.math.floor(target.playheadFrame / targetFramesPerBeat)
            var aligned = (currentTargetBeatIdx + masterPhase) * targetFramesPerBeat
            while (aligned >= target.totalFrames) aligned -= target.totalFrames
            while (aligned < 0) aligned += target.totalFrames
            target.playheadFrame = aligned
        }
        return (requiredRate - 1f) * 100f
    }

    fun setChannelVolume(id: DeckId, volume: Float) {
        deck(id).channelVolume = volume.coerceIn(0f, 1.2f)
    }

    fun setDeckEq(id: DeckId, lowDb: Float, midDb: Float, highDb: Float) {
        deck(id).update3BandEq(lowDb, midDb, highDb)
    }

    fun setHeadphoneCue(id: DeckId, enabled: Boolean) {
        deck(id).headphoneCue = enabled
    }

    fun setVocalRemover(id: DeckId, config: VocalRemoverConfig) {
        val ch = deck(id)
        ch.vocalRemover = config
        ch.updateVocalFilter(config.lowCutHz, config.highCutHz)
    }

    fun setStems(id: DeckId, stems: StemConfig) {
        deck(id).stems = stems
    }

    fun setCrossfader(value: Float) {
        crossfader = value.coerceIn(-1f, 1f)
    }

    fun setCrossfaderCurve(curve: CrossfaderCurve) {
        crossfaderCurve = curve
    }

    fun setMasterVolume(volume: Float) {
        masterVolume = volume.coerceIn(0f, 1.2f)
    }

    fun setSplitHeadphoneCue(enabled: Boolean) {
        splitHeadphoneCue = enabled
    }

    fun setBufferFrames(frames: Int) {
        bufferFrames = frames.coerceIn(512, 2048)
    }

    fun updateFxState(state: FxState) {
        fxState = state
        if (state.selectedFx == FxType.FILTER) {
            val q = 0.7f + state.paramY * 7.5f
            if (state.paramX < 0.48f) {
                val norm = state.paramX / 0.48f
                val cutoff = 85f * (14000f / 85f).pow(norm)
                fxFilter.setLowPass(cutoff, q)
            } else if (state.paramX > 0.52f) {
                val norm = (state.paramX - 0.52f) / 0.48f
                val cutoff = 120f * (9500f / 120f).pow(norm)
                fxFilter.setHighPass(cutoff, q)
            } else {
                fxFilter.setLowPass(18000f, 0.707f)
            }
        }
    }

    fun updateTenBandEq(eq: TenBandEqState) {
        tenBandEnabled = eq.enabled
        for (i in 0 until min(10, eq.gainsDb.size)) {
            tenBandFilters[i].setPeakingEq(TEN_BAND_FREQS[i], 1.4f, eq.gainsDb[i].coerceIn(-12f, 12f))
        }
    }

    fun startRecording(): Boolean {
        return try {
            wavRecorder.startRecording()
            recordingStartMs = System.currentTimeMillis()
            isRecording = true
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start WAV recording", e)
            false
        }
    }

    fun stopRecording(): RecordingItem? {
        isRecording = false
        return wavRecorder.stopRecording()
    }

    @SuppressLint("MissingPermission")
    fun setMicOverdubEnabled(enabled: Boolean): Boolean {
        if (enabled == micOverdubEnabled) return true
        if (!enabled) {
            stopMicOverdub()
            return true
        }
        return try {
            val minBuf = AudioRecord.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)
            val rec = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf * 2
            )
            if (rec.state == AudioRecord.STATE_INITIALIZED) {
                rec.startRecording()
                audioRecord = rec
                micOverdubEnabled = true
                true
            } else {
                rec.release()
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Mic overdub init failed", e)
            false
        }
    }

    private fun stopMicOverdub() {
        micOverdubEnabled = false
        try {
            audioRecord?.stop()
            audioRecord?.release()
        } catch (_: Exception) {
        }
        audioRecord = null
    }

    fun startRecordingPreview(filePath: String) {
        val pcm = wavRecorder.readWavAsStereoPcm(filePath)
        if (pcm.isNotEmpty()) {
            previewPcm = pcm
            previewPos = 0
            isPreviewingRecording = true
        }
    }

    fun stopRecordingPreview() {
        isPreviewingRecording = false
        previewPcm = null
        previewPos = 0
    }

    fun isPreviewing(): Boolean = isPreviewingRecording

    fun consumeTelemetry(): EngineTelemetry {
        val aFrames = deckA.totalFrames.coerceAtLeast(1)
        val bFrames = deckB.totalFrames.coerceAtLeast(1)
        val aPos = deckA.playheadFrame
        val bPos = deckB.playheadFrame

        val aFramesPerBeat = SAMPLE_RATE * 60.0 / deckA.baseBpm
        val bFramesPerBeat = SAMPLE_RATE * 60.0 / deckB.baseBpm

        val aVinyl = deckA.accumulatedVinylDeg
        deckA.accumulatedVinylDeg = 0f
        val bVinyl = deckB.accumulatedVinylDeg
        deckB.accumulatedVinylDeg = 0f

        // Smooth decay on peak holds
        val pkL = masterPeakHoldL
        val pkR = masterPeakHoldR
        masterPeakHoldL = (masterPeakHoldL - 0.018f).coerceAtLeast(0f)
        masterPeakHoldR = (masterPeakHoldR - 0.018f).coerceAtLeast(0f)

        return EngineTelemetry(
            deckAIsPlaying = deckA.isPlaying,
            deckAPositionFraction = (aPos / aFrames).toFloat().coerceIn(0f, 1f),
            deckAPositionMs = ((aPos * 1000.0) / SAMPLE_RATE).toLong(),
            deckADurationMs = (aFrames * 1000L) / SAMPLE_RATE,
            deckAPeak = deckA.peakLevel,
            deckABeatPhase = ((aPos % aFramesPerBeat) / aFramesPerBeat).toFloat(),
            deckAVinylDeltaDeg = aVinyl,
            deckBIsPlaying = deckB.isPlaying,
            deckBPositionFraction = (bPos / bFrames).toFloat().coerceIn(0f, 1f),
            deckBPositionMs = ((bPos * 1000.0) / SAMPLE_RATE).toLong(),
            deckBDurationMs = (bFrames * 1000L) / SAMPLE_RATE,
            deckBPeak = deckB.peakLevel,
            deckBBeatPhase = ((bPos % bFramesPerBeat) / bFramesPerBeat).toFloat(),
            deckBVinylDeltaDeg = bVinyl,
            masterLevelLeft = masterRmsL,
            masterLevelRight = masterRmsR,
            masterPeakLeft = pkL,
            masterPeakRight = pkR,
            recordingElapsedMs = if (isRecording) System.currentTimeMillis() - recordingStartMs else 0L
        )
    }

    private fun runAudioLoop() {
        val minBufBytes = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setBufferSizeInBytes(max(minBufBytes, 4096))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (e: Exception) {
            Log.e(TAG, "AudioTrack init failed", e)
            isRunning = false
            return
        }

        audioTrack = track
        try {
            track.play()
        } catch (e: Exception) {
            Log.e(TAG, "AudioTrack play failed", e)
            isRunning = false
            return
        }

        val outBuf = ShortArray(2048) // Up to 1024 stereo frames per write
        val sampleScratchA = FloatArray(2)
        val sampleScratchB = FloatArray(2)

        while (isRunning) {
            val framesToRender = min(1024, bufferFrames)

            // Compute crossfader gains A & B
            val xfNorm = (crossfader + 1f) * 0.5f // 0 = Full A, 0.5 = Center, 1 = Full B
            val xfGainA: Float
            val xfGainB: Float
            when (crossfaderCurve) {
                CrossfaderCurve.CONSTANT_POWER -> {
                    xfGainA = cos(xfNorm * PI * 0.5).toFloat()
                    xfGainB = sin(xfNorm * PI * 0.5).toFloat()
                }
                CrossfaderCurve.LINEAR -> {
                    xfGainA = (1f - xfNorm).coerceIn(0f, 1f)
                    xfGainB = xfNorm.coerceIn(0f, 1f)
                }
                CrossfaderCurve.SCRATCH_CUT -> {
                    xfGainA = if (xfNorm < 0.88f) 1f else ((1f - xfNorm) / 0.12f).coerceIn(0f, 1f)
                    xfGainB = if (xfNorm > 0.12f) 1f else (xfNorm / 0.12f).coerceIn(0f, 1f)
                }
            }

            // Optional Mic Overdub read
            val micSamplesRead = if (micOverdubEnabled) {
                try {
                    audioRecord?.read(micScratchBuf, 0, framesToRender) ?: 0
                } catch (_: Exception) {
                    0
                }
            } else 0

            val activeFx = fxState
            val fxActive = activeFx.enabled
            val masterVol = masterVolume
            val eq10Active = tenBandEnabled
            val splitCue = splitHeadphoneCue

            var sumSqL = 0f
            var sumSqR = 0f
            var peakA = 0f
            var peakB = 0f

            for (f in 0 until framesToRender) {
                renderDeckSample(deckA, sampleScratchA)
                renderDeckSample(deckB, sampleScratchB)

                var aL = sampleScratchA[0]
                var aR = sampleScratchA[1]
                var bL = sampleScratchB[0]
                var bR = sampleScratchB[1]

                // Per-deck FX target
                if (fxActive && activeFx.target == FxTarget.DECK_A) {
                    applyFx(activeFx, sampleScratchA, deckA.baseBpm * deckA.playbackRate.toFloat())
                    aL = sampleScratchA[0]; aR = sampleScratchA[1]
                } else if (fxActive && activeFx.target == FxTarget.DECK_B) {
                    applyFx(activeFx, sampleScratchB, deckB.baseBpm * deckB.playbackRate.toFloat())
                    bL = sampleScratchB[0]; bR = sampleScratchB[1]
                }

                peakA = max(peakA, max(abs(aL), abs(aR)))
                peakB = max(peakB, max(abs(bL), abs(bR)))

                var mixL = aL * xfGainA + bL * xfGainB
                var mixR = aR * xfGainA + bR * xfGainB

                // Headphone Cue boost or Split-Cue monitoring
                if (splitCue) {
                    val cueMono = (if (deckA.headphoneCue) (aL + aR) * 0.5f else 0f) +
                        (if (deckB.headphoneCue) (bL + bR) * 0.5f else 0f)
                    val masterMono = (mixL + mixR) * 0.5f
                    mixL = cueMono
                    mixR = masterMono
                } else {
                    if (deckA.headphoneCue && xfGainA < 0.25f) {
                        mixL += aL * 0.35f; mixR += aR * 0.35f
                    }
                    if (deckB.headphoneCue && xfGainB < 0.25f) {
                        mixL += bL * 0.35f; mixR += bR * 0.35f
                    }
                }

                // Master FX
                if (fxActive && activeFx.target == FxTarget.MASTER) {
                    sampleScratchA[0] = mixL
                    sampleScratchA[1] = mixR
                    val refBpm = if (deckA.isPlaying) deckA.baseBpm * deckA.playbackRate.toFloat()
                    else deckB.baseBpm * deckB.playbackRate.toFloat()
                    applyFx(activeFx, sampleScratchA, refBpm)
                    mixL = sampleScratchA[0]
                    mixR = sampleScratchA[1]
                }

                // 10-Band Master Graphic EQ
                if (eq10Active) {
                    for (band in 0 until 10) {
                        mixL = tenBandFilters[band].processLeft(mixL)
                        mixR = tenBandFilters[band].processRight(mixR)
                    }
                }

                // Mix optional live microphone overdub
                if (micSamplesRead > f) {
                    val micVal = (micScratchBuf[f] / 32768f) * 0.7f
                    mixL += micVal
                    mixR += micVal
                }

                // Recording Studio playback preview
                val prev = previewPcm
                if (isPreviewingRecording && prev != null) {
                    if (previewPos + 1 < prev.size) {
                        mixL += (prev[previewPos] / 32768f) * 0.85f
                        mixR += (prev[previewPos + 1] / 32768f) * 0.85f
                        previewPos += 2
                    } else {
                        isPreviewingRecording = false
                    }
                }

                // Master gain + soft-knee club limiter
                val outL = tanh((mixL * masterVol).toDouble()).toFloat()
                val outR = tanh((mixR * masterVol).toDouble()).toFloat()

                sumSqL += outL * outL
                sumSqR += outR * outR

                outBuf[f * 2] = (outL * 32767f).toInt().coerceIn(-32767, 32767).toShort()
                outBuf[f * 2 + 1] = (outR * 32767f).toInt().coerceIn(-32767, 32767).toShort()
            }

            // Update vinyl rotation deltas ONLY while playing (33.3 RPM = 200 deg/sec)
            val blockSec = framesToRender.toFloat() / SAMPLE_RATE
            if (deckA.isPlaying) {
                val effRateA = (deckA.playbackRate + deckA.pitchBendOffset).coerceIn(0.45, 1.55).toFloat()
                deckA.accumulatedVinylDeg += 200f * effRateA * blockSec
            }
            if (deckB.isPlaying) {
                val effRateB = (deckB.playbackRate + deckB.pitchBendOffset).coerceIn(0.45, 1.55).toFloat()
                deckB.accumulatedVinylDeg += 200f * effRateB * blockSec
            }

            deckA.peakLevel = peakA.coerceIn(0f, 1f)
            deckB.peakLevel = peakB.coerceIn(0f, 1f)

            val rmsL = (sqrt(sumSqL / framesToRender) * 1.45f).coerceIn(0f, 1f)
            val rmsR = (sqrt(sumSqR / framesToRender) * 1.45f).coerceIn(0f, 1f)
            masterRmsL = rmsL
            masterRmsR = rmsR
            if (rmsL > masterPeakHoldL) masterPeakHoldL = rmsL
            if (rmsR > masterPeakHoldR) masterPeakHoldR = rmsR

            if (isRecording) {
                wavRecorder.writePcmChunk(outBuf, framesToRender * 2)
            }

            track.write(outBuf, 0, framesToRender * 2)
        }
    }

    private fun renderDeckSample(ch: DeckChannel, out: FloatArray) {
        val pcm = ch.pcm
        val total = ch.totalFrames
        if (total <= 2 || (!ch.isPlaying && abs(ch.scratchVelocity) < 0.01)) {
            out[0] = 0f
            out[1] = 0f
            return
        }

        val pos = ch.playheadFrame
        val f0 = pos.toInt().coerceIn(0, total - 1)
        val f1 = if (f0 + 1 < total) f0 + 1 else 0
        val frac = (pos - f0).toFloat()

        var l = (pcm[f0 * 2] + (pcm[f1 * 2] - pcm[f0 * 2]) * frac) / 32768f
        var r = (pcm[f0 * 2 + 1] + (pcm[f1 * 2 + 1] - pcm[f0 * 2 + 1]) * frac) / 32768f

        // Click-free 128-frame micro-crossfade approaching Loop Out seam
        val loopActive = ch.loopEnabled && ch.loopInFrame >= 0.0 && ch.loopOutFrame > ch.loopInFrame + 1024.0
        if (loopActive) {
            val framesToEnd = ch.loopOutFrame - pos
            if (framesToEnd in 0.0..128.0) {
                val blend = (1.0 - framesToEnd / 128.0).toFloat().coerceIn(0f, 1f)
                val loopStartFrame = (ch.loopInFrame + (128.0 - framesToEnd)).toInt().coerceIn(0, total - 1)
                val inL = pcm[loopStartFrame * 2] / 32768f
                val inR = pcm[loopStartFrame * 2 + 1] / 32768f
                l = l * (1f - blend) + inL * blend
                r = r * (1f - blend) + inR * blend
            }
        }

        // Advance playhead (combining base tempo rate + momentary pitch bend + vinyl scratch)
        val effectiveRate = (ch.playbackRate + ch.pitchBendOffset).coerceIn(0.45, 1.55)
        val advance = if (ch.isPlaying) effectiveRate + ch.scratchVelocity else ch.scratchVelocity
        var nextPos = pos + advance
        if (loopActive && advance > 0.0 && nextPos >= ch.loopOutFrame) {
            val loopLen = ch.loopOutFrame - ch.loopInFrame
            nextPos = ch.loopInFrame + ((nextPos - ch.loopOutFrame) % loopLen)
        } else if (loopActive && advance < 0.0 && nextPos < ch.loopInFrame) {
            val loopLen = ch.loopOutFrame - ch.loopInFrame
            nextPos = ch.loopOutFrame - ((ch.loopInFrame - nextPos) % loopLen)
        } else {
            if (nextPos >= total) nextPos -= total
            if (nextPos < 0) nextPos += total
        }
        ch.playheadFrame = nextPos
        if (abs(ch.scratchVelocity) > 0.001) {
            ch.scratchVelocity *= 0.996
        }

        // 1. Real-Time 4-Stem Separation & AI Vocal Remover DSP
        val stems = ch.stems
        val vr = ch.vocalRemover
        val stemsModified = stems.soloStem != null ||
            stems.vocalsMuted || stems.drumsMuted || stems.bassMuted || stems.melodicMuted ||
            abs(stems.vocalsGain - 1f) > 0.02f || abs(stems.drumsGain - 1f) > 0.02f ||
            abs(stems.bassGain - 1f) > 0.02f || abs(stems.melodicGain - 1f) > 0.02f

        if (stemsModified || vr.enabled) {
            // Decompose into real DSP bands:
            // Bass (<175 Hz)
            val bassL = ch.bassLp.processLeft(l)
            val bassR = ch.bassLp.processRight(r)
            // High Air/Hats (>5.2 kHz)
            val airL = ch.highAirHp.processLeft(l)
            val airR = ch.highAirHp.processRight(r)
            // Mid-range residual
            val midRangeL = l - bassL - airL
            val midRangeR = r - bassR - airR

            // Mid/Side decomposition in vocal frequency range
            val center = (midRangeL + midRangeR) * 0.5f
            val side = (midRangeL - midRangeR) * 0.5f
            val vocalBand = ch.vocalBandMid.process(center)
            val centerNonVocal = center - vocalBand

            // Transient detector for drum punch
            val instMag = abs(bassL + bassR) * 0.5f + abs(airL + airR) * 0.7f
            ch.fastEnv += 0.045f * (instMag - ch.fastEnv)
            ch.slowEnv += 0.004f * (instMag - ch.slowEnv)
            val transientRatio = ((ch.fastEnv - ch.slowEnv) * 4.5f).coerceIn(0f, 1f)

            val drumL = bassL * (0.35f + 0.65f * transientRatio) + airL * 0.85f
            val drumR = bassR * (0.35f + 0.65f * transientRatio) + airR * 0.85f
            val subBassL = bassL - bassL * (0.35f + 0.65f * transientRatio) * 0.6f
            val subBassR = bassR - bassR * (0.35f + 0.65f * transientRatio) * 0.6f
            val melodicL = centerNonVocal + side + airL * 0.15f
            val melodicR = centerNonVocal - side + airR * 0.15f

            var vGain = effectiveStemGain("VOCALS", stems.vocalsGain, stems.vocalsMuted, stems.soloStem)
            var dGain = effectiveStemGain("DRUMS", stems.drumsGain, stems.drumsMuted, stems.soloStem)
            var bGain = effectiveStemGain("BASS", stems.bassGain, stems.bassMuted, stems.soloStem)
            var mGain = effectiveStemGain("MELODIC", stems.melodicGain, stems.melodicMuted, stems.soloStem)

            if (vr.enabled) {
                if (vr.isolateVocals) {
                    // Acapella isolation mode
                    vGain *= (1.15f + vr.strength * 0.35f)
                    val bgAtten = (1f - vr.strength * 0.92f).coerceIn(0.05f, 1f)
                    dGain *= bgAtten
                    bGain *= bgAtten
                    mGain *= bgAtten
                } else {
                    // Vocal Remover mode (karaoke/instrumental)
                    vGain *= (1f - vr.strength * 0.96f).coerceIn(0.02f, 1f)
                    bGain *= (0.85f + vr.bassPreserve * 0.25f)
                }
            }

            l = vocalBand * vGain + drumL * dGain + subBassL * bGain + melodicL * mGain
            r = vocalBand * vGain + drumR * dGain + subBassR * bGain + melodicR * mGain
        }

        // 2. Per-Deck 3-Band EQ
        l = ch.eqLow.processLeft(l)
        r = ch.eqLow.processRight(r)
        l = ch.eqMid.processLeft(l)
        r = ch.eqMid.processRight(r)
        l = ch.eqHigh.processLeft(l)
        r = ch.eqHigh.processRight(r)

        // 3. Channel Volume Fader
        val vol = ch.channelVolume
        out[0] = l * vol
        out[1] = r * vol
    }

    private fun effectiveStemGain(
        name: String,
        gain: Float,
        muted: Boolean,
        soloStem: String?
    ): Float {
        if (soloStem != null) {
            return if (soloStem == name) gain else 0f
        }
        return if (muted) 0f else gain
    }

    private fun applyFx(fx: FxState, sample: FloatArray, bpm: Float) {
        val dryL = sample[0]
        val dryR = sample[1]
        val wet = fx.wetMix.coerceIn(0f, 1f)
        var fxL = dryL
        var fxR = dryR

        when (fx.selectedFx) {
            FxType.FILTER -> {
                fxL = fxFilter.processLeft(dryL)
                fxR = fxFilter.processRight(dryR)
            }
            FxType.ECHO -> {
                val beatSamples = (SAMPLE_RATE * 60f / bpm.coerceIn(60f, 200f)).toInt()
                val mult = when {
                    fx.paramX < 0.25f -> 0.25f
                    fx.paramX < 0.50f -> 0.50f
                    fx.paramX < 0.75f -> 0.75f
                    else -> 1.0f
                }
                val delaySamples = (beatSamples * mult).toInt().coerceIn(512, echoBufL.size - 1)
                val readIdx = (echoWriteIdx - delaySamples + echoBufL.size) % echoBufL.size
                val fb = (0.15f + fx.paramY * 0.72f).coerceIn(0.1f, 0.88f)
                val delayedL = echoBufL[readIdx]
                val delayedR = echoBufR[readIdx]
                echoBufL[echoWriteIdx] = (dryL + delayedR * fb).coerceIn(-1.5f, 1.5f)
                echoBufR[echoWriteIdx] = (dryR + delayedL * fb).coerceIn(-1.5f, 1.5f)
                echoWriteIdx = (echoWriteIdx + 1) % echoBufL.size
                fxL = dryL + delayedL * 0.9f
                fxR = dryR + delayedR * 0.9f
            }
            FxType.REVERB -> {
                val fb = (0.45f + fx.paramX * 0.42f).coerceIn(0.35f, 0.88f)
                val mono = (dryL + dryR) * 0.5f
                val c1 = revComb1[revIdx1]; revComb1[revIdx1] = mono + c1 * fb; revIdx1 = (revIdx1 + 1) % revComb1.size
                val c2 = revComb2[revIdx2]; revComb2[revIdx2] = mono + c2 * fb; revIdx2 = (revIdx2 + 1) % revComb2.size
                val c3 = revComb3[revIdx3]; revComb3[revIdx3] = mono + c3 * fb; revIdx3 = (revIdx3 + 1) % revComb3.size
                val c4 = revComb4[revIdx4]; revComb4[revIdx4] = mono + c4 * fb; revIdx4 = (revIdx4 + 1) % revComb4.size
                val revL = (c1 + c3) * 0.35f
                val revR = (c2 + c4) * 0.35f
                val revScale = 0.35f + fx.paramY * 0.9f
                fxL = dryL * 0.7f + revL * revScale
                fxR = dryR * 0.7f + revR * revScale
            }
            FxType.FLANGER -> {
                val rateHz = 0.15 + fx.paramX * 3.5
                flangerPhase += 2.0 * PI * rateHz / SAMPLE_RATE
                val depthSamples = 20f + fx.paramY * 220f
                val delay = (depthSamples * (0.5f + 0.5f * sin(flangerPhase).toFloat())).toInt().coerceIn(2, flangerBufL.size - 2)
                val readIdx = (flangerWriteIdx - delay + flangerBufL.size) % flangerBufL.size
                val flL = flangerBufL[readIdx]
                val flR = flangerBufR[readIdx]
                flangerBufL[flangerWriteIdx] = dryL + flL * 0.45f
                flangerBufR[flangerWriteIdx] = dryR + flR * 0.45f
                flangerWriteIdx = (flangerWriteIdx + 1) % flangerBufL.size
                fxL = dryL * 0.65f + flL * 0.65f
                fxR = dryR * 0.65f + flR * 0.65f
            }
            FxType.BITCRUSH -> {
                val step = (1 + (fx.paramX * 18f).toInt()).coerceIn(1, 20)
                val levels = (32f - fx.paramY * 26f).coerceIn(4f, 32f)
                if (crushCounter++ % step == 0) {
                    crushHoldL = kotlin.math.round(dryL * levels) / levels
                    crushHoldR = kotlin.math.round(dryR * levels) / levels
                }
                fxL = crushHoldL
                fxR = crushHoldR
            }
            FxType.GATE -> {
                val beatSamples = (SAMPLE_RATE * 60f / bpm.coerceIn(60f, 200f)).toFloat()
                val div = when {
                    fx.paramX < 0.33f -> 2f
                    fx.paramX < 0.66f -> 4f
                    else -> 8f
                }
                val period = (beatSamples / div).coerceAtLeast(256f)
                val phase = (gateSampleCounter % period.toInt()) / period
                gateSampleCounter++
                val gateGain = if (phase < 0.5f) 1f else (1f - fx.paramY * 0.95f)
                fxL = dryL * gateGain
                fxR = dryR * gateGain
            }
        }

        sample[0] = dryL * (1f - wet) + fxL * wet
        sample[1] = dryR * (1f - wet) + fxR * wet
    }
}
