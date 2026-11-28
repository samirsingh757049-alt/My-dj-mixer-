package com.example.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.ai.EchoBeatAiService
import com.example.audio.AudioFileDecoder
import com.example.audio.BpmDetector
import com.example.audio.DjAudioEngine
import com.example.audio.StudioTrackSynthesizer
import com.example.data.SettingsRepository
import com.example.model.AiTaskState
import com.example.model.AutoDjPlan
import com.example.model.DeckId
import com.example.model.DeckState
import com.example.model.DjConsoleUiState
import com.example.model.DjScreen
import com.example.model.DjSettings
import com.example.model.DjTrack
import com.example.model.FxTarget
import com.example.model.FxType
import com.example.model.StemConfig
import com.example.model.VocalRemoverConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

class DjViewModel(application: Application) : AndroidViewModel(application) {

    private val engine = DjAudioEngine(application.applicationContext)
    private val aiService = EchoBeatAiService()
    private val settingsRepo = SettingsRepository(application.applicationContext)

    // In-memory PCM cache for instant zero-latency deck loading
    private val pcmCache = ConcurrentHashMap<String, ShortArray>()

    private val _uiState = MutableStateFlow(DjConsoleUiState())
    val uiState: StateFlow<DjConsoleUiState> = _uiState.asStateFlow()

    private var telemetryJob: Job? = null
    private var autoDjJob: Job? = null
    private var triggerImmediateTransition = false

    // Sequential TAP BPM tracking per deck (monotonic elapsedRealtime timestamps)
    private val tapTimestampsA = ArrayDeque<Long>()
    private val tapTimestampsB = ArrayDeque<Long>()
    private var tapResetJobA: Job? = null
    private var tapResetJobB: Job? = null

    init {
        engine.start()
        observeSettings()
        initializeBuiltInLibrary()
        refreshRecordings()
        startTelemetryLoop()
    }

    private fun observeSettings() {
        viewModelScope.launch {
            settingsRepo.settingsFlow.collect { settings ->
                engine.setCrossfaderCurve(settings.crossfaderCurve)
                engine.setBufferFrames(settings.bufferFrames)
                engine.setSplitHeadphoneCue(settings.splitHeadphoneCue)
                _uiState.update { it.copy(settings = settings) }
            }
        }
    }

    private fun initializeBuiltInLibrary() {
        viewModelScope.launch(Dispatchers.Default) {
            val builtTracks = mutableListOf<DjTrack>()
            for (preset in StudioTrackSynthesizer.presets) {
                val (track, pcm) = StudioTrackSynthesizer.createTrackAndPcm(preset)
                pcmCache[track.id] = pcm
                builtTracks.add(track)
            }

            val trackA = builtTracks[0]
            val trackB = builtTracks[1]
            pcmCache[trackA.id]?.let { engine.loadTrackPcm(DeckId.A, it, trackA.bpm) }
            pcmCache[trackB.id]?.let { engine.loadTrackPcm(DeckId.B, it, trackB.bpm) }

            _uiState.update { state ->
                state.copy(
                    libraryTracks = builtTracks,
                    deckA = state.deckA.copy(
                        track = trackA,
                        baseBpm = trackA.bpm,
                        durationMs = trackA.durationMs
                    ),
                    deckB = state.deckB.copy(
                        track = trackB,
                        baseBpm = trackB.bpm,
                        durationMs = trackB.durationMs
                    )
                )
            }
        }
    }

    private fun startTelemetryLoop() {
        telemetryJob?.cancel()
        telemetryJob = viewModelScope.launch {
            while (isActive) {
                val t = engine.consumeTelemetry()
                val previewRunning = engine.isPreviewing()
                _uiState.update { state ->
                    state.copy(
                        deckA = state.deckA.copy(
                            isPlaying = t.deckAIsPlaying,
                            positionFraction = t.deckAPositionFraction,
                            positionMs = t.deckAPositionMs,
                            durationMs = if (t.deckADurationMs > 0) t.deckADurationMs else state.deckA.durationMs,
                            peakLevel = t.deckAPeak,
                            beatPhase = t.deckABeatPhase,
                            vinylAngleDeg = (state.deckA.vinylAngleDeg + t.deckAVinylDeltaDeg) % 360f
                        ),
                        deckB = state.deckB.copy(
                            isPlaying = t.deckBIsPlaying,
                            positionFraction = t.deckBPositionFraction,
                            positionMs = t.deckBPositionMs,
                            durationMs = if (t.deckBDurationMs > 0) t.deckBDurationMs else state.deckB.durationMs,
                            peakLevel = t.deckBPeak,
                            beatPhase = t.deckBBeatPhase,
                            vinylAngleDeg = (state.deckB.vinylAngleDeg + t.deckBVinylDeltaDeg) % 360f
                        ),
                        masterLevelLeft = t.masterLevelLeft,
                        masterLevelRight = t.masterLevelRight,
                        masterPeakLeft = t.masterPeakLeft,
                        masterPeakRight = t.masterPeakRight,
                        recordingElapsedMs = if (state.isRecording) t.recordingElapsedMs else 0L,
                        playingRecordingPath = if (previewRunning) state.playingRecordingPath else null
                    )
                }
                delay(33L) // ~30 FPS ultra-smooth vinyl, waveform, and LED metering
            }
        }
    }

    // --- Navigation ---
    fun navigateTo(screen: DjScreen) {
        _uiState.update { it.copy(currentScreen = screen, statusBanner = null) }
    }

    fun navigateBackToConsole() {
        _uiState.update { it.copy(currentScreen = DjScreen.CONSOLE) }
    }

    fun selectToolDeck(deckId: DeckId) {
        _uiState.update { it.copy(selectedToolDeck = deckId) }
    }

    fun clearStatusBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    // --- Deck Transport & Vinyl Controls ---
    fun togglePlayPause(deckId: DeckId) {
        val deck = if (deckId == DeckId.A) _uiState.value.deckA else _uiState.value.deckB
        if (deck.track == null) return
        val nextPlaying = !deck.isPlaying
        engine.setPlaying(deckId, nextPlaying)
        updateDeck(deckId) { it.copy(isPlaying = nextPlaying) }
    }

    fun playDeck(deckId: DeckId) {
        val deck = if (deckId == DeckId.A) _uiState.value.deckA else _uiState.value.deckB
        if (deck.track == null) return
        engine.setPlaying(deckId, true)
        updateDeck(deckId) { it.copy(isPlaying = true) }
    }

    fun pauseDeck(deckId: DeckId) {
        engine.setPlaying(deckId, false)
        updateDeck(deckId) { it.copy(isPlaying = false) }
    }

    fun stopDeck(deckId: DeckId) {
        engine.stopDeck(deckId)
        updateDeck(deckId) {
            it.copy(isPlaying = false, positionFraction = 0f, positionMs = 0L)
        }
    }

    fun seekDeck(deckId: DeckId, fraction: Float) {
        engine.seekFraction(deckId, fraction)
        updateDeck(deckId) {
            val ms = (fraction.coerceIn(0f, 1f) * it.durationMs).toLong()
            it.copy(positionFraction = fraction.coerceIn(0f, 1f), positionMs = ms)
        }
    }

    fun setLoopIn(deckId: DeckId) {
        val (inFrac, outFrac, active) = engine.setLoopIn(deckId)
        updateDeck(deckId) {
            it.copy(
                loopInFraction = inFrac,
                loopOutFraction = outFrac,
                isLoopActive = active
            )
        }
        if (inFrac != null) {
            _uiState.update { it.copy(statusBanner = "Deck ${deckId.name} Loop IN set") }
        }
    }

    fun setLoopOut(deckId: DeckId) {
        val (inFrac, outFrac, active) = engine.setLoopOut(deckId)
        updateDeck(deckId) {
            it.copy(
                loopInFraction = inFrac,
                loopOutFraction = outFrac,
                isLoopActive = active
            )
        }
        if (active) {
            _uiState.update { it.copy(statusBanner = "Deck ${deckId.name} Seamless Loop ACTIVE") }
        }
    }

    fun toggleReloopOrExit(deckId: DeckId) {
        val (inFrac, outFrac, active) = engine.toggleReloopOrExit(deckId)
        updateDeck(deckId) {
            it.copy(
                loopInFraction = inFrac,
                loopOutFraction = outFrac,
                isLoopActive = active
            )
        }
        val label = when {
            active -> "Deck ${deckId.name} RELOOP engaged"
            inFrac != null && outFrac != null -> "Deck ${deckId.name} exited loop (Reloop ready)"
            else -> "Set Loop IN and OUT points first"
        }
        _uiState.update { it.copy(statusBanner = label) }
    }

    fun onVinylDrag(deckId: DeckId, deltaAngleDeg: Float) {
        val sens = _uiState.value.settings.jogSensitivity
        // 360 deg = ~1.8 seconds of vinyl travel
        val deltaFrames = (deltaAngleDeg / 360.0) * 1.8 * DjAudioEngine.SAMPLE_RATE * sens
        engine.applyVinylScratchDelta(deckId, deltaFrames)
        updateDeck(deckId) {
            it.copy(vinylAngleDeg = (it.vinylAngleDeg + deltaAngleDeg) % 360f)
        }
    }

    fun onVinylRelease(deckId: DeckId) {
        engine.releaseVinylScratch(deckId)
    }

    fun setTempoOffset(deckId: DeckId, percent: Float) {
        val maxRange = _uiState.value.settings.tempoRangePercent
        val clamped = percent.coerceIn(-maxRange, maxRange)
        engine.setTempoOffsetPercent(deckId, clamped)
        updateDeck(deckId) { it.copy(tempoOffsetPercent = clamped, isSynced = false) }
    }

    /**
     * Temporarily bends playback speed (+/-%) while held for precision beat matching,
     * returning smoothly to the deck's tempo slider speed upon release.
     */
    fun setPitchBend(deckId: DeckId, bendPercent: Float) {
        val clamped = bendPercent.coerceIn(-8f, 8f)
        engine.setPitchBendPercent(deckId, clamped)
        updateDeck(deckId) { it.copy(pitchBendPercent = clamped) }
    }

    fun syncDeck(deckId: DeckId) {
        val newOffset = engine.syncBeatToOtherDeck(deckId)
        updateDeck(deckId) { it.copy(tempoOffsetPercent = newOffset, isSynced = true) }
        _uiState.update {
            it.copy(statusBanner = "Deck ${deckId.name} beat-synced to ${"%.1f".format((if (deckId == DeckId.A) it.deckB else it.deckA).effectiveBpm)} BPM")
        }
    }

    /**
     * Sequential manual TAP BPM calculator:
     * Computes a rolling average BPM across up to the last 8 tap intervals (resetting automatically
     * after 2.2 seconds of inactivity) and applies it directly to the audio engine's beat grid.
     */
    fun tapBpm(deckId: DeckId) {
        val nowMs = android.os.SystemClock.elapsedRealtime()
        val taps = if (deckId == DeckId.A) tapTimestampsA else tapTimestampsB

        // Start a fresh tap sequence if idle for > 2.2 seconds
        if (taps.isNotEmpty() && (nowMs - taps.last()) > 2200L) {
            taps.clear()
        }
        taps.addLast(nowMs)
        // Keep up to 9 timestamps (8 intervals) for responsive yet rock-solid averaging
        while (taps.size > 9) {
            taps.removeFirst()
        }

        val count = taps.size
        if (count >= 2) {
            var totalIntervalMs = 0L
            for (i in 1 until count) {
                totalIntervalMs += (taps[i] - taps[i - 1])
            }
            val avgIntervalMs = totalIntervalMs.toDouble() / (count - 1)
            if (avgIntervalMs in 280.0..1200.0) {
                val rawBpm = (60_000.0 / avgIntervalMs).toFloat()
                val averagedBpm = (kotlin.math.round(rawBpm * 10f) / 10f).coerceIn(60f, 200f)
                engine.setDeckBaseBpm(deckId, averagedBpm)
                updateDeck(deckId) {
                    it.copy(
                        baseBpm = averagedBpm,
                        tempoOffsetPercent = 0f,
                        isSynced = false,
                        tapCount = count,
                        isTapActive = true
                    )
                }
                _uiState.update {
                    it.copy(statusBanner = "Deck ${deckId.name} TAP BPM: ${"%.1f".format(averagedBpm)} ($count taps)")
                }
            }
        } else {
            updateDeck(deckId) { it.copy(tapCount = 1, isTapActive = true) }
            _uiState.update {
                it.copy(statusBanner = "Deck ${deckId.name} TAP: keep tapping to the beat...")
            }
        }

        // Auto-clear active tap highlight after 2.2s pause
        val resetJob = viewModelScope.launch {
            delay(2200L)
            updateDeck(deckId) { it.copy(tapCount = 0, isTapActive = false) }
        }
        if (deckId == DeckId.A) {
            tapResetJobA?.cancel()
            tapResetJobA = resetJob
        } else {
            tapResetJobB?.cancel()
            tapResetJobB = resetJob
        }
    }

    // --- Mixer Controls ---
    fun setChannelVolume(deckId: DeckId, volume: Float) {
        val v = volume.coerceIn(0f, 1f)
        engine.setChannelVolume(deckId, v)
        updateDeck(deckId) { it.copy(channelVolume = v) }
    }

    fun setDeckEq(deckId: DeckId, lowDb: Float? = null, midDb: Float? = null, highDb: Float? = null) {
        val current = if (deckId == DeckId.A) _uiState.value.deckA else _uiState.value.deckB
        val newLow = (lowDb ?: current.eqLowDb).coerceIn(-12f, 12f)
        val newMid = (midDb ?: current.eqMidDb).coerceIn(-12f, 12f)
        val newHigh = (highDb ?: current.eqHighDb).coerceIn(-12f, 12f)
        engine.setDeckEq(deckId, newLow, newMid, newHigh)
        updateDeck(deckId) { it.copy(eqLowDb = newLow, eqMidDb = newMid, eqHighDb = newHigh) }
    }

    fun toggleHeadphoneCue(deckId: DeckId) {
        val current = if (deckId == DeckId.A) _uiState.value.deckA else _uiState.value.deckB
        val next = !current.headphoneCue
        engine.setHeadphoneCue(deckId, next)
        updateDeck(deckId) { it.copy(headphoneCue = next) }
    }

    fun setCrossfader(value: Float) {
        val clamped = value.coerceIn(-1f, 1f)
        engine.setCrossfader(clamped)
        _uiState.update { it.copy(crossfader = clamped) }
    }

    fun setMasterVolume(value: Float) {
        val clamped = value.coerceIn(0f, 1f)
        engine.setMasterVolume(clamped)
        _uiState.update { it.copy(masterVolume = clamped) }
    }

    // --- Library & Track Loading ---
    fun loadTrackToDeck(track: DjTrack, deckId: DeckId, returnToConsole: Boolean = false) {
        viewModelScope.launch {
            updateDeck(deckId) { it.copy(isLoading = true) }
            val pcm = pcmCache[track.id] ?: withContext(Dispatchers.IO) {
                if (track.isBuiltIn) {
                    val preset = StudioTrackSynthesizer.presets.getOrElse(track.presetIndex) { StudioTrackSynthesizer.presets.first() }
                    StudioTrackSynthesizer.synthesizeStereoPcm(preset, bars = 16)
                } else if (track.sourceUri != null) {
                    runCatching {
                        AudioFileDecoder.decodeFromUri(
                            getApplication(),
                            Uri.parse(track.sourceUri),
                            _uiState.value.settings.autoBpmOnImport
                        ).stereoPcm
                    }.getOrNull()
                } else null
            }

            if (pcm != null) {
                pcmCache[track.id] = pcm
                engine.loadTrackPcm(deckId, pcm, track.bpm)
                engine.setTempoOffsetPercent(deckId, 0f)
                updateDeck(deckId) {
                    it.copy(
                        track = track,
                        isLoading = false,
                        baseBpm = track.bpm,
                        tempoOffsetPercent = 0f,
                        pitchBendPercent = 0f,
                        isSynced = false,
                        loopInFraction = null,
                        loopOutFraction = null,
                        isLoopActive = false,
                        positionFraction = 0f,
                        positionMs = 0L,
                        durationMs = track.durationMs
                    )
                }
                _uiState.update {
                    it.copy(
                        statusBanner = "Loaded \"${track.title}\" on Deck ${deckId.name}",
                        currentScreen = if (returnToConsole) DjScreen.CONSOLE else it.currentScreen
                    )
                }
            } else {
                updateDeck(deckId) { it.copy(isLoading = false) }
                _uiState.update { it.copy(statusBanner = "Could not load audio data for ${track.title}") }
            }
        }
    }

    fun importAudioFiles(uris: List<Uri>, autoLoadDeck: DeckId? = null) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(isImportingFile = true, importStatusMessage = "Decoding audio & detecting BPM...")
            }
            val imported = mutableListOf<DjTrack>()
            var lastError: String? = null
            val contentResolver = getApplication<Application>().contentResolver

            for (uri in uris) {
                try {
                    runCatching {
                        contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    }
                    val decoded = AudioFileDecoder.decodeFromUri(
                        context = getApplication(),
                        uri = uri,
                        autoDetectBpm = _uiState.value.settings.autoBpmOnImport
                    )
                    pcmCache[decoded.track.id] = decoded.stereoPcm
                    imported.add(decoded.track)
                } catch (e: Exception) {
                    lastError = e.localizedMessage ?: "Unsupported audio file format."
                }
            }

            if (imported.isNotEmpty()) {
                _uiState.update { state ->
                    state.copy(
                        libraryTracks = imported + state.libraryTracks,
                        isImportingFile = false,
                        importStatusMessage = "Imported ${imported.size} track(s) · BPM & waveforms analyzed!"
                    )
                }
                if (autoLoadDeck != null) {
                    loadTrackToDeck(imported.first(), autoLoadDeck, returnToConsole = false)
                }
            } else {
                _uiState.update {
                    it.copy(
                        isImportingFile = false,
                        importStatusMessage = "Import failed: ${lastError ?: "No valid audio found"}"
                    )
                }
            }
        }
    }

    // --- Vocal Remover & 4-Stem Separation ---
    fun updateVocalRemover(deckId: DeckId, transform: (VocalRemoverConfig) -> VocalRemoverConfig) {
        val current = if (deckId == DeckId.A) _uiState.value.deckA.vocalRemover else _uiState.value.deckB.vocalRemover
        val updated = transform(current)
        engine.setVocalRemover(deckId, updated)
        updateDeck(deckId) { it.copy(vocalRemover = updated) }
    }

    fun updateStems(deckId: DeckId, transform: (StemConfig) -> StemConfig) {
        val current = if (deckId == DeckId.A) _uiState.value.deckA.stems else _uiState.value.deckB.stems
        val updated = transform(current)
        engine.setStems(deckId, updated)
        updateDeck(deckId) { it.copy(stems = updated) }
    }

    fun resetStems(deckId: DeckId) {
        val clean = StemConfig()
        engine.setStems(deckId, clean)
        updateDeck(deckId) { it.copy(stems = clean) }
    }

    fun runAiStemOptimization(deckId: DeckId, goal: String) {
        val track = (if (deckId == DeckId.A) _uiState.value.deckA else _uiState.value.deckB).track ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(aiStemState = AiTaskState.Loading) }
            val result = aiService.generateStemOptimization(track, goal)
            result.onSuccess { rec ->
                // Apply AI DSP profile live to audio engine!
                updateStems(deckId) {
                    it.copy(
                        vocalsGain = rec.vocalsGain,
                        drumsGain = rec.drumsGain,
                        bassGain = rec.bassGain,
                        melodicGain = rec.melodicGain,
                        vocalsMuted = rec.vocalsGain < 0.05f,
                        drumsMuted = rec.drumsGain < 0.05f,
                        bassMuted = rec.bassGain < 0.05f,
                        melodicMuted = rec.melodicGain < 0.05f,
                        soloStem = null
                    )
                }
                updateVocalRemover(deckId) {
                    it.copy(
                        lowCutHz = rec.vocalLowCutHz,
                        highCutHz = rec.vocalHighCutHz,
                        strength = rec.vocalStrength
                    )
                }
                _uiState.update {
                    it.copy(
                        aiStemState = AiTaskState.Success(rec),
                        statusBanner = "Applied AI Stem Profile: ${rec.presetTitle}"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(aiStemState = AiTaskState.Error(err.message ?: "AI Stem analysis failed."))
                }
            }
        }
    }

    // --- 10-Band Master Graphic EQ ---
    fun setTenBandEnabled(enabled: Boolean) {
        val updated = _uiState.value.tenBandEq.copy(enabled = enabled)
        engine.updateTenBandEq(updated)
        _uiState.update { it.copy(tenBandEq = updated) }
    }

    fun setTenBandGain(bandIndex: Int, gainDb: Float) {
        val current = _uiState.value.tenBandEq
        val nextGains = current.gainsDb.toMutableList()
        if (bandIndex in nextGains.indices) {
            nextGains[bandIndex] = gainDb.coerceIn(-12f, 12f)
        }
        val updated = current.copy(gainsDb = nextGains, presetName = "Custom")
        engine.updateTenBandEq(updated)
        _uiState.update { it.copy(tenBandEq = updated) }
    }

    fun applyTenBandPreset(name: String, gains: List<Float>) {
        val updated = _uiState.value.tenBandEq.copy(
            enabled = true,
            presetName = name,
            gainsDb = gains
        )
        engine.updateTenBandEq(updated)
        _uiState.update { it.copy(tenBandEq = updated) }
    }

    // --- Real-Time Audio FX Rack ---
    fun setFxTarget(target: FxTarget) {
        val updated = _uiState.value.fxState.copy(target = target)
        engine.updateFxState(updated)
        _uiState.update { it.copy(fxState = updated) }
    }

    fun setFxType(type: FxType) {
        val updated = _uiState.value.fxState.copy(selectedFx = type)
        engine.updateFxState(updated)
        _uiState.update { it.copy(fxState = updated) }
    }

    fun setFxEnabled(enabled: Boolean) {
        val updated = _uiState.value.fxState.copy(enabled = enabled)
        engine.updateFxState(updated)
        _uiState.update { it.copy(fxState = updated) }
    }

    fun setFxXy(x: Float, y: Float) {
        val updated = _uiState.value.fxState.copy(
            paramX = x.coerceIn(0f, 1f),
            paramY = y.coerceIn(0f, 1f)
        )
        engine.updateFxState(updated)
        _uiState.update { it.copy(fxState = updated) }
    }

    fun setFxWetMix(wet: Float) {
        val updated = _uiState.value.fxState.copy(wetMix = wet.coerceIn(0f, 1f))
        engine.updateFxState(updated)
        _uiState.update { it.copy(fxState = updated) }
    }

    // --- AI Auto DJ (Gemini + Real Console Automation) ---
    fun setAutoDjOptions(style: String? = null, beats: Int? = null) {
        _uiState.update {
            it.copy(
                autoDjStyle = style ?: it.autoDjStyle,
                autoDjBeats = beats ?: it.autoDjBeats
            )
        }
    }

    fun generateAiAutoDjPlan() {
        val tracks = _uiState.value.libraryTracks
        val style = _uiState.value.autoDjStyle
        val beats = _uiState.value.autoDjBeats
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    autoDjPlanState = AiTaskState.Loading,
                    autoDjStatusText = "Gemini is analyzing BPM, Camelot keys & energy curves..."
                )
            }
            val result = aiService.generateAutoDjPlan(tracks, style, beats)
            result.onSuccess { plan ->
                _uiState.update {
                    it.copy(
                        autoDjPlanState = AiTaskState.Success(plan),
                        autoDjStatusText = "AI Plan Ready: \"${plan.mixTitle}\" (${plan.orderedTrackIds.size} tracks)"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        autoDjPlanState = AiTaskState.Error(err.message ?: "Failed to generate Auto DJ plan."),
                        autoDjStatusText = "AI Auto DJ error"
                    )
                }
            }
        }
    }

    fun startAutoDjSession() {
        val planState = _uiState.value.autoDjPlanState
        val plan = (planState as? AiTaskState.Success<AutoDjPlan>)?.data ?: return
        val trackMap = _uiState.value.libraryTracks.associateBy { it.id }
        val playlist = plan.orderedTrackIds.mapNotNull { trackMap[it] }
        if (playlist.size < 2) return

        autoDjJob?.cancel()
        autoDjJob = viewModelScope.launch {
            _uiState.update { it.copy(isAutoDjRunning = true) }

            // Load initial track on Deck A and start playing with crossfader full A
            var activeDeck = DeckId.A
            var currentIdx = 0
            loadTrackToDeck(playlist[0], DeckId.A)
            loadTrackToDeck(playlist[1], DeckId.B)
            delay(200)
            setCrossfader(-1f)
            setDeckEq(DeckId.A, 0f, 0f, 0f)
            setDeckEq(DeckId.B, 0f, 0f, 0f)
            playDeck(DeckId.A)

            while (isActive) {
                val nextIdx = (currentIdx + 1) % playlist.size
                val nextDeck = if (activeDeck == DeckId.A) DeckId.B else DeckId.A
                val currentTrack = playlist[currentIdx]
                val nextTrack = playlist[nextIdx]
                val stepMeta = plan.transitions.firstOrNull {
                    it.fromTrackId == currentTrack.id && it.toTrackId == nextTrack.id
                }
                val transitionStyle = stepMeta?.transitionStyle ?: "BASS_SWAP"
                val beats = stepMeta?.transitionBeats ?: _uiState.value.autoDjBeats

                _uiState.update {
                    it.copy(
                        autoDjStatusText = "Playing ${currentTrack.title} on Deck ${activeDeck.name} · Queued: ${nextTrack.title} ($transitionStyle)"
                    )
                }

                // Wait until 62% of track or manual "Trigger Next Transition" tap
                triggerImmediateTransition = false
                while (isActive && !triggerImmediateTransition) {
                    val activeState = if (activeDeck == DeckId.A) _uiState.value.deckA else _uiState.value.deckB
                    if (activeState.positionFraction >= 0.62f) break
                    delay(150)
                }
                if (!isActive) break

                // Execute real-time beat-matched transition!
                _uiState.update {
                    it.copy(
                        autoDjStatusText = "Mixing ${currentTrack.title} → ${nextTrack.title} ($transitionStyle · ${beats}b)"
                    )
                }
                syncDeck(nextDeck)
                if (transitionStyle == "BASS_SWAP") {
                    setDeckEq(nextDeck, lowDb = -10f, midDb = 0f, highDb = 0f)
                }
                playDeck(nextDeck)

                val activeBpm = (if (activeDeck == DeckId.A) _uiState.value.deckA else _uiState.value.deckB).effectiveBpm
                val transitionMs = ((beats * 60_000f) / activeBpm.coerceIn(85f, 160f)).toLong().coerceIn(3500L, 12000L)
                val steps = 40
                val stepDelay = transitionMs / steps

                for (s in 1..steps) {
                    if (!isActive) break
                    val p = s.toFloat() / steps
                    val xf = if (activeDeck == DeckId.A) -1f + 2f * p else 1f - 2f * p
                    setCrossfader(xf)
                    if (transitionStyle == "BASS_SWAP") {
                        setDeckEq(activeDeck, lowDb = -10f * p)
                        setDeckEq(nextDeck, lowDb = -10f * (1f - p))
                    } else if (transitionStyle == "FILTER_SWEEP") {
                        setFxType(FxType.FILTER)
                        setFxTarget(if (activeDeck == DeckId.A) FxTarget.DECK_A else FxTarget.DECK_B)
                        setFxEnabled(true)
                        setFxXy(0.5f + p * 0.35f, 0.45f)
                    }
                    delay(stepDelay)
                }

                // Finalize swap
                setFxEnabled(false)
                setDeckEq(activeDeck, 0f, 0f, 0f)
                setDeckEq(nextDeck, 0f, 0f, 0f)
                pauseDeck(activeDeck)

                // Queue upcoming track onto the now-idle deck
                val upcomingIdx = (nextIdx + 1) % playlist.size
                loadTrackToDeck(playlist[upcomingIdx], activeDeck)
                activeDeck = nextDeck
                currentIdx = nextIdx
                delay(400)
            }
        }
    }

    fun triggerAutoDjTransitionNow() {
        triggerImmediateTransition = true
    }

    fun stopAutoDjSession() {
        autoDjJob?.cancel()
        autoDjJob = null
        setFxEnabled(false)
        _uiState.update {
            it.copy(
                isAutoDjRunning = false,
                autoDjStatusText = "AI Auto DJ stopped · Manual booth control active"
            )
        }
    }

    // --- Recording Studio ---
    fun toggleRecording() {
        if (_uiState.value.isRecording) {
            val saved = engine.stopRecording()
            refreshRecordings()
            _uiState.update {
                it.copy(
                    isRecording = false,
                    recordingElapsedMs = 0L,
                    statusBanner = if (saved != null) "Saved mix: ${saved.fileName}" else "Recording stopped"
                )
            }
        } else {
            val started = engine.startRecording()
            _uiState.update {
                it.copy(
                    isRecording = started,
                    statusBanner = if (started) "Recording Master Mix (44.1kHz Stereo WAV)" else "Could not start recording"
                )
            }
        }
    }

    fun onMicPermissionResult(granted: Boolean) {
        _uiState.update { it.copy(micPermissionGranted = granted) }
        if (granted) {
            setMicOverdub(true)
        }
    }

    fun setMicOverdub(enabled: Boolean) {
        val ok = engine.setMicOverdubEnabled(enabled)
        _uiState.update {
            it.copy(
                micOverdubEnabled = if (enabled) ok else false,
                statusBanner = if (enabled && !ok) "Microphone unavailable on this device" else null
            )
        }
    }

    fun refreshRecordings() {
        viewModelScope.launch(Dispatchers.IO) {
            val items = engine.wavRecorder.listRecordings()
            _uiState.update { it.copy(recordings = items) }
        }
    }

    fun toggleRecordingPlayback(filePath: String) {
        if (_uiState.value.playingRecordingPath == filePath) {
            engine.stopRecordingPreview()
            _uiState.update { it.copy(playingRecordingPath = null) }
        } else {
            viewModelScope.launch(Dispatchers.IO) {
                engine.startRecordingPreview(filePath)
                _uiState.update { it.copy(playingRecordingPath = filePath) }
            }
        }
    }

    fun loadRecordingToDeck(filePath: String, title: String, deckId: DeckId) {
        viewModelScope.launch(Dispatchers.IO) {
            val pcm = engine.wavRecorder.readWavAsStereoPcm(filePath)
            if (pcm.isEmpty()) return@launch
            val bpm = BpmDetector.detectBpm(pcm, DjAudioEngine.SAMPLE_RATE)
            val peaks = BpmDetector.extractWaveformPeaks(pcm, 260)
            val durationMs = ((pcm.size / 2) * 1000L) / DjAudioEngine.SAMPLE_RATE
            val track = DjTrack(
                id = "rec_${filePath.hashCode()}",
                title = title.removeSuffix(".wav"),
                artist = "EchoBeat Live Mix",
                genre = "Recorded Set",
                bpm = bpm,
                musicalKey = "MIX",
                durationMs = durationMs,
                energy = 0.85f,
                artworkRes = R.drawable.img_cover_neon_horizon_1795789871556,
                waveformPeaks = peaks,
                isBuiltIn = false
            )
            pcmCache[track.id] = pcm
            withContext(Dispatchers.Main) {
                loadTrackToDeck(track, deckId, returnToConsole = true)
            }
        }
    }

    fun deleteRecording(filePath: String) {
        if (_uiState.value.playingRecordingPath == filePath) {
            engine.stopRecordingPreview()
        }
        viewModelScope.launch(Dispatchers.IO) {
            engine.wavRecorder.deleteRecording(filePath)
            refreshRecordings()
        }
    }

    // --- Settings ---
    fun updateSettings(transform: (DjSettings) -> DjSettings) {
        val updated = transform(_uiState.value.settings)
        _uiState.update { it.copy(settings = updated) }
        engine.setCrossfaderCurve(updated.crossfaderCurve)
        engine.setBufferFrames(updated.bufferFrames)
        engine.setSplitHeadphoneCue(updated.splitHeadphoneCue)
        viewModelScope.launch {
            settingsRepo.saveSettings(updated)
        }
    }

    private fun updateDeck(deckId: DeckId, transform: (DeckState) -> DeckState) {
        _uiState.update { state ->
            if (deckId == DeckId.A) state.copy(deckA = transform(state.deckA))
            else state.copy(deckB = transform(state.deckB))
        }
    }

    override fun onCleared() {
        autoDjJob?.cancel()
        telemetryJob?.cancel()
        engine.release()
        super.onCleared()
    }
}
