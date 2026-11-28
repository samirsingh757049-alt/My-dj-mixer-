package com.example.audio

import com.example.R
import com.example.model.DjTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Generates high-impact 44.1kHz stereo multi-instrument club tracks into PCM buffers.
 * Each track contains realistic stereo separation:
 * - Centered Sub Kick & Bass (<180 Hz)
 * - Centered Formant Vocal Lead (350-3500 Hz) so Vocal Remover & Vocal Stem dramatically isolate/cancel it
 * - Wide Stereo Synth Chords & Arps (Mid/Side rich) for Melodic Stem
 * - Crisp Percussive Hi-Hats & Snare/Clap transients for Drums Stem
 */
object StudioTrackSynthesizer {
    const val SAMPLE_RATE = 44100

    data class BuiltInPreset(
        val id: String,
        val title: String,
        val artist: String,
        val genre: String,
        val bpm: Float,
        val musicalKey: String,
        val energy: Float,
        val artworkRes: Int,
        val presetIndex: Int,
        val rootMidi: Int,
        val scaleIntervals: IntArray,
        val chordProgression: IntArray,
        val synthBright: Float
    )

    val presets = listOf(
        BuiltInPreset(
            id = "builtin_cyber_pulse",
            title = "Cyber Pulse",
            artist = "EchoBeat Lab",
            genre = "Tech House",
            bpm = 126.0f,
            musicalKey = "8A · Am",
            energy = 0.88f,
            artworkRes = R.drawable.img_cover_cyber_pulse_1795789869604,
            presetIndex = 0,
            rootMidi = 45, // A2
            scaleIntervals = intArrayOf(0, 3, 5, 7, 10, 12, 15, 19),
            chordProgression = intArrayOf(0, 0, 5, 3),
            synthBright = 1.0f
        ),
        BuiltInPreset(
            id = "builtin_crimson_bass",
            title = "Crimson Bass",
            artist = "Neon Voltage",
            genre = "Bass House",
            bpm = 128.0f,
            musicalKey = "9A · Em",
            energy = 0.94f,
            artworkRes = R.drawable.img_cover_crimson_bass_1795789871028,
            presetIndex = 1,
            rootMidi = 40, // E2
            scaleIntervals = intArrayOf(0, 2, 3, 7, 10, 12, 14, 15),
            chordProgression = intArrayOf(0, 3, 5, 7),
            synthBright = 1.25f
        ),
        BuiltInPreset(
            id = "builtin_neon_horizon",
            title = "Neon Horizon",
            artist = "AMOLED Nights",
            genre = "Melodic Synth",
            bpm = 122.0f,
            musicalKey = "11A · F#m",
            energy = 0.78f,
            artworkRes = R.drawable.img_cover_neon_horizon_1795789871556,
            presetIndex = 2,
            rootMidi = 42, // F#2
            scaleIntervals = intArrayOf(0, 2, 3, 5, 7, 8, 10, 12),
            chordProgression = intArrayOf(0, 8, 3, 5),
            synthBright = 0.9f
        ),
        BuiltInPreset(
            id = "builtin_solar_drop",
            title = "Solar Drop",
            artist = "Pulse Architecture",
            genre = "Peak Techno",
            bpm = 132.0f,
            musicalKey = "6A · Gm",
            energy = 0.96f,
            artworkRes = R.drawable.img_cover_solar_drop_1795789871885,
            presetIndex = 3,
            rootMidi = 43, // G2
            scaleIntervals = intArrayOf(0, 3, 5, 6, 7, 10, 12, 15),
            chordProgression = intArrayOf(0, 0, 3, 7),
            synthBright = 1.35f
        )
    )

    fun createTrackAndPcm(preset: BuiltInPreset): Pair<DjTrack, ShortArray> {
        val pcm = synthesizeStereoPcm(preset, bars = 16)
        val durationMs = ((pcm.size / 2) * 1000L) / SAMPLE_RATE
        val peaks = BpmDetector.extractWaveformPeaks(pcm, binCount = 260)
        val track = DjTrack(
            id = preset.id,
            title = preset.title,
            artist = preset.artist,
            genre = preset.genre,
            bpm = preset.bpm,
            musicalKey = preset.musicalKey,
            durationMs = durationMs,
            energy = preset.energy,
            artworkRes = preset.artworkRes,
            waveformPeaks = peaks,
            isBuiltIn = true,
            presetIndex = preset.presetIndex
        )
        return track to pcm
    }

    fun synthesizeStereoPcm(preset: BuiltInPreset, bars: Int = 16): ShortArray {
        val secondsPerBeat = 60.0 / preset.bpm
        val totalBeats = bars * 4
        val totalFrames = (totalBeats * secondsPerBeat * SAMPLE_RATE).toInt()
        val pcm = ShortArray(totalFrames * 2)

        val framesPerBeat = secondsPerBeat * SAMPLE_RATE
        val framesPer16th = framesPerBeat / 4.0

        var noiseSeed = 1337 + preset.presetIndex * 9973
        var bassPhase = 0.0
        var arpPhaseL = 0.0
        var arpPhaseR = 0.0
        var vocalPhase = 0.0
        var vocalVibrato = 0.0
        var kickPhase = 0.0

        val arpPattern = when (preset.presetIndex) {
            0 -> intArrayOf(0, 3, 4, 7, 5, 3, 2, 4, 0, 5, 7, 5, 4, 3, 2, 1)
            1 -> intArrayOf(0, 0, 3, 5, 7, 5, 3, 2, 0, 3, 6, 7, 5, 3, 0, 2)
            2 -> intArrayOf(0, 2, 4, 7, 5, 4, 2, 0, 1, 3, 5, 7, 6, 5, 3, 2)
            else -> intArrayOf(0, 4, 0, 7, 5, 3, 7, 4, 0, 3, 5, 6, 7, 5, 3, 0)
        }

        val vocalMelody = when (preset.presetIndex) {
            0 -> intArrayOf(5, -1, 4, 3, 5, -1, 7, 5, 4, -1, 3, 2, 3, -1, 0, -1)
            1 -> intArrayOf(7, -1, 5, -1, 4, 5, 7, -1, 5, 3, 2, -1, 3, 5, -1, -1)
            2 -> intArrayOf(4, 5, 7, -1, 5, 4, 2, -1, 3, 5, 7, 6, 5, -1, 4, -1)
            else -> intArrayOf(7, 7, -1, 5, 6, 5, 3, -1, 7, -1, 5, 3, 5, -1, 0, -1)
        }

        for (frame in 0 until totalFrames) {
            val t = frame.toDouble() / SAMPLE_RATE
            val beatPos = frame / framesPerBeat
            val beatIdx = floor(beatPos).toInt()
            val beatFrac = beatPos - beatIdx
            val step16Pos = frame / framesPer16th
            val step16Idx = floor(step16Pos).toInt()
            val step16Frac = step16Pos - step16Idx

            val barIdx = (beatIdx / 4) % bars
            val section = barIdx / 4 // 0=Intro groove, 1=Full vocal drop, 2=Break+build, 3=Peak drop
            val chordShift = preset.chordProgression[barIdx % preset.chordProgression.size]

            // Fast PRNG white noise
            noiseSeed = noiseSeed * 1664525 + 1013904223
            val whiteNoise = ((noiseSeed ushr 16) and 0x7FFF) / 16384.0 - 1.0

            // 1. PUNCHY 4-ON-THE-FLOOR CLUB KICK (centered sub-bass)
            val kickActive = section != 2 || (barIdx % 4 == 3 && step16Idx % 2 == 0)
            var kick = 0.0
            if (kickActive) {
                val kTime = if (section == 2 && barIdx % 4 == 3) step16Frac * (secondsPerBeat / 4.0) else beatFrac * secondsPerBeat
                if (kTime < 0.28) {
                    val pitchSweep = 48.0 + 135.0 * exp(-kTime * 36.0)
                    kickPhase += 2.0 * PI * pitchSweep / SAMPLE_RATE
                    val env = exp(-kTime * 11.5)
                    val click = exp(-kTime * 160.0) * 0.35
                    kick = (sin(kickPhase) + click) * env * 0.62
                } else {
                    kickPhase = 0.0
                }
            }

            // 2. ROLLING SUB & ACID BASSLINE (sidechained to kick)
            val sidechain = if (kickActive) (1.0 - exp(-beatFrac * 7.5)) else 1.0
            val bassNoteOffset = if (step16Idx % 4 == 2 || step16Idx % 8 == 7) 12 else 0
            val bassMidi = preset.rootMidi + chordShift + bassNoteOffset - 12
            val bassFreq = midiToFreq(bassMidi)
            bassPhase += 2.0 * PI * bassFreq / SAMPLE_RATE
            val bassEnv = exp(-step16Frac * 3.8)
            val bassRaw = sin(bassPhase) * 0.72 + sin(bassPhase * 2.0) * 0.25 + sin(bassPhase * 3.0) * 0.12
            val bass = tanh(bassRaw * 1.35) * bassEnv * sidechain * 0.38

            // 3. CRISP STEREO HI-HATS & CLAP (Drums transient band)
            val hatStep = step16Idx % 4
            val hatDecay = if (hatStep == 2) 14.0 else 38.0
            val hatAmp = when (hatStep) {
                2 -> 0.22
                1, 3 -> 0.10
                else -> 0.05
            }
            val hatEnv = exp(-step16Frac * hatDecay)
            val hatSample = whiteNoise * hatEnv * hatAmp
            val hatPanL = if (step16Idx % 2 == 0) 1.2 else 0.75
            val hatPanR = if (step16Idx % 2 == 0) 0.75 else 1.2

            val isClapBeat = (beatIdx % 2 == 1) && beatFrac < 0.22
            val clapEnv = if (isClapBeat) exp(-beatFrac * 26.0) * (0.7 + 0.3 * sin(beatFrac * 90.0)) else 0.0
            val clap = whiteNoise * clapEnv * 0.26

            // 4. WIDE STEREO MELODIC SYNTH CHORDS & ARPEGGIO (strong L-R stereo width)
            val arpNote = arpPattern[step16Idx % arpPattern.size]
            val arpMidi = preset.rootMidi + 12 + chordShift + preset.scaleIntervals[arpNote % preset.scaleIntervals.size]
            val arpFreq = midiToFreq(arpMidi)
            arpPhaseL += 2.0 * PI * (arpFreq * 1.0035) / SAMPLE_RATE
            arpPhaseR += 2.0 * PI * (arpFreq * 0.9965) / SAMPLE_RATE
            val arpEnv = exp(-step16Frac * 5.2) * (0.65 + 0.35 * sidechain)
            val arpWaveL = (sin(arpPhaseL) + 0.42 * sin(arpPhaseL * 2.0) * preset.synthBright + 0.2 * sin(arpPhaseL * 3.0))
            val arpWaveR = (sin(arpPhaseR + 1.1) + 0.42 * sin(arpPhaseR * 2.0 + 0.8) * preset.synthBright + 0.2 * sin(arpPhaseR * 3.0))
            val stereoArpL = arpWaveL * arpEnv * 0.20
            val stereoArpR = -arpWaveR * arpEnv * 0.20 // Opposite stereo phase highlights Side/Melodic stem

            // Lush stereo pad chord
            val padRoot = midiToFreq(preset.rootMidi + 12 + chordShift)
            val padThird = midiToFreq(preset.rootMidi + 15 + chordShift)
            val padFifth = midiToFreq(preset.rootMidi + 19 + chordShift)
            val padGain = (if (section == 2) 0.16 else 0.10) * (0.55 + 0.45 * sidechain)
            val padL = (sin(2.0 * PI * padRoot * t) + 0.7 * sin(2.0 * PI * padThird * t + 0.6)) * padGain
            val padR = (sin(2.0 * PI * padFifth * t + 1.4) + 0.7 * sin(2.0 * PI * padRoot * 1.004 * t)) * padGain

            // 5. CENTER-PANNED VOCAL FORMANT LEAD (specifically lives in 350..3200Hz Center channel!)
            val vocalActive = section == 1 || section == 3
            var vocalCenter = 0.0
            if (vocalActive) {
                val vStep = (step16Idx / 2) % vocalMelody.size
                val vNote = vocalMelody[vStep]
                if (vNote >= 0) {
                    val vFrac = (step16Pos / 2.0) - floor(step16Pos / 2.0)
                    val vMidi = preset.rootMidi + 24 + preset.scaleIntervals[vNote % preset.scaleIntervals.size]
                    vocalVibrato += 2.0 * PI * 5.6 / SAMPLE_RATE
                    val vFreq = midiToFreq(vMidi) * (1.0 + 0.008 * sin(vocalVibrato))
                    vocalPhase += 2.0 * PI * vFreq / SAMPLE_RATE
                    // Formant-like harmonics centered around 600Hz, 1200Hz, 2400Hz ("Ahhh/Oohh" synth vocal)
                    val attack = (vFrac * 10.0).coerceAtMost(1.0)
                    val release = exp(-vFrac * 2.2)
                    val formant = 0.55 * sin(vocalPhase) +
                        0.45 * sin(vocalPhase * 2.0) +
                        0.32 * sin(vocalPhase * 3.0) +
                        0.18 * sin(vocalPhase * 4.0)
                    vocalCenter = formant * attack * release * 0.24
                }
            }

            // Combine into Stereo L/R with soft tape saturation limiter
            val mixL = tanh((kick + bass + clap + vocalCenter + hatSample * hatPanL + stereoArpL + padL) * 0.92)
            val mixR = tanh((kick + bass + clap + vocalCenter + hatSample * hatPanR + stereoArpR + padR) * 0.92)

            pcm[frame * 2] = (mixL * 32000.0).toInt().coerceIn(-32767, 32767).toShort()
            pcm[frame * 2 + 1] = (mixR * 32000.0).toInt().coerceIn(-32767, 32767).toShort()
        }

        return pcm
    }

    private fun midiToFreq(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)
}
