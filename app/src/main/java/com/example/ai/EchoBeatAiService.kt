package com.example.ai

import android.util.Log
import com.example.model.AiStemRecommendation
import com.example.model.AutoDjPlan
import com.example.model.AutoDjTransitionStep
import com.example.model.DjTrack
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "EchoBeatAiService"

/**
 * Firebase AI Logic (Gemini 3.8 Flash) intelligence layer for:
 * 1. AI Auto DJ harmonic setlist sequencing & transition automation plans
 * 2. AI Vocal Remover & 4-Stem DSP crossover optimization
 */
class EchoBeatAiService {

    private val autoDjSchema = Schema.obj(
        properties = mapOf(
            "mixTitle" to Schema.string(description = "Short futuristic DJ set name"),
            "vibeSummary" to Schema.string(description = "One-sentence summary of the harmonic flow"),
            "orderedTrackIds" to Schema.array(
                items = Schema.string(),
                description = "Exact track IDs from the provided library in optimal mixing order"
            ),
            "transitions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "fromTrackId" to Schema.string(),
                        "toTrackId" to Schema.string(),
                        "targetBpm" to Schema.double(description = "Synced transition BPM"),
                        "transitionStyle" to Schema.enumeration(
                            values = listOf("BASS_SWAP", "FILTER_SWEEP", "ECHO_OUT", "SMOOTH_BLEND")
                        ),
                        "transitionBeats" to Schema.integer(description = "8, 16, or 32 beats"),
                        "djCueNote" to Schema.string(description = "Short actionable DJ booth cue note")
                    )
                ),
                description = "Sequential transitions between consecutive tracks in orderedTrackIds"
            )
        )
    )

    private val stemOptimizationSchema = Schema.obj(
        properties = mapOf(
            "presetTitle" to Schema.string(description = "Short stem mix preset title"),
            "rationale" to Schema.string(description = "Brief audio-engineering explanation"),
            "vocalsGain" to Schema.double(description = "0.0 to 1.4"),
            "drumsGain" to Schema.double(description = "0.0 to 1.4"),
            "bassGain" to Schema.double(description = "0.0 to 1.4"),
            "melodicGain" to Schema.double(description = "0.0 to 1.4"),
            "vocalLowCutHz" to Schema.double(description = "Low cutoff Hz for vocal band 180-500"),
            "vocalHighCutHz" to Schema.double(description = "High cutoff Hz for vocal band 2800-5500"),
            "vocalStrength" to Schema.double(description = "Vocal removal or isolation strength 0.5-1.0")
        )
    )

    private val autoDjModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = autoDjSchema
            }
        )
    }

    private val stemModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = stemOptimizationSchema
            }
        )
    }

    suspend fun generateAutoDjPlan(
        tracks: List<DjTrack>,
        style: String,
        preferredBeats: Int
    ): Result<AutoDjPlan> {
        if (tracks.size < 2) {
            return Result.failure(IllegalArgumentException("Load at least 2 tracks in your library for AI Auto DJ."))
        }
        val librarySummary = tracks.joinToString("\n") { t ->
            "- id=${t.id} | title=\"${t.title}\" | artist=\"${t.artist}\" | genre=${t.genre} | bpm=${t.bpm} | key=${t.musicalKey} | energy=${"%.2f".format(t.energy)}"
        }
        val prompt = """
            You are a world-class club DJ music director inside the EchoBeat Pro DJ Console.
            Design an optimal harmonic DJ setlist and beat-matched transition plan using ONLY the exact track IDs below.
            Mixing Style: $style
            Preferred Transition Length: $preferredBeats beats
            Library:
            $librarySummary

            Order all available tracks for maximum dancefloor energy and Camelot key compatibility, and provide a transition step between each consecutive pair.
        """.trimIndent()

        return try {
            val response = withTimeout(60_000L) {
                autoDjModel.generateContent(prompt)
            }
            val rawJson = response.text
                ?: return Result.failure(IllegalStateException("Gemini returned an empty Auto DJ plan."))
            val json = JSONObject(rawJson)

            val validIds = tracks.map { it.id }.toSet()
            val orderedArray = json.getJSONArray("orderedTrackIds")
            val orderedIds = buildList {
                for (i in 0 until orderedArray.length()) {
                    val id = orderedArray.getString(i)
                    if (id in validIds && id !in this) add(id)
                }
                // Ensure every track is represented if model omitted any
                tracks.forEach { if (it.id !in this) add(it.id) }
            }

            val transitionsArray = json.getJSONArray("transitions")
            val transitions = buildList {
                for (i in 0 until transitionsArray.length()) {
                    val obj = transitionsArray.getJSONObject(i)
                    val fromId = obj.getString("fromTrackId")
                    val toId = obj.getString("toTrackId")
                    if (fromId in validIds && toId in validIds) {
                        add(
                            AutoDjTransitionStep(
                                fromTrackId = fromId,
                                toTrackId = toId,
                                targetBpm = obj.optDouble("targetBpm", 126.0).toFloat().coerceIn(85f, 155f),
                                transitionStyle = obj.optString("transitionStyle", "BASS_SWAP"),
                                transitionBeats = obj.optInt("transitionBeats", preferredBeats).coerceIn(8, 32),
                                djCueNote = obj.optString("djCueNote", "Lock beat grid and swap bass smoothly.")
                            )
                        )
                    }
                }
            }

            Result.success(
                AutoDjPlan(
                    mixTitle = json.optString("mixTitle", "EchoBeat Neon Set"),
                    vibeSummary = json.optString("vibeSummary", "Harmonic club progression."),
                    orderedTrackIds = orderedIds,
                    transitions = transitions
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI Auto DJ request timed out", e)
            Result.failure(Exception("AI Auto DJ timed out after 60 seconds. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI Auto DJ failed", e)
            Result.failure(Exception(e.localizedMessage ?: "AI Auto DJ request failed."))
        }
    }

    suspend fun generateStemOptimization(
        track: DjTrack,
        goal: String
    ): Result<AiStemRecommendation> {
        val prompt = """
            You are an expert live DJ audio engineer optimizing real-time DSP stem separation & mid-side vocal processing.
            Track: "${track.title}" by ${track.artist}
            Genre: ${track.genre} | BPM: ${track.bpm} | Key: ${track.musicalKey} | Energy: ${"%.2f".format(track.energy)}
            DJ Objective: $goal

            Provide optimal real-time stem gains (0.0 to 1.4) and mid-side vocal band cutoff frequencies (vocalLowCutHz 180..480, vocalHighCutHz 2800..5200, vocalStrength 0.55..1.0).
        """.trimIndent()

        return try {
            val response = withTimeout(60_000L) {
                stemModel.generateContent(prompt)
            }
            val rawJson = response.text
                ?: return Result.failure(IllegalStateException("Gemini returned an empty stem profile."))
            val json = JSONObject(rawJson)

            Result.success(
                AiStemRecommendation(
                    presetTitle = json.optString("presetTitle", "AI Club Stem Profile"),
                    rationale = json.optString("rationale", "Balanced vocal band crossover with preserved sub-bass punch."),
                    vocalsGain = json.optDouble("vocalsGain", 1.0).toFloat().coerceIn(0f, 1.4f),
                    drumsGain = json.optDouble("drumsGain", 1.0).toFloat().coerceIn(0f, 1.4f),
                    bassGain = json.optDouble("bassGain", 1.0).toFloat().coerceIn(0f, 1.4f),
                    melodicGain = json.optDouble("melodicGain", 1.0).toFloat().coerceIn(0f, 1.4f),
                    vocalLowCutHz = json.optDouble("vocalLowCutHz", 260.0).toFloat().coerceIn(180f, 500f),
                    vocalHighCutHz = json.optDouble("vocalHighCutHz", 4200.0).toFloat().coerceIn(2600f, 5500f),
                    vocalStrength = json.optDouble("vocalStrength", 0.88).toFloat().coerceIn(0.4f, 1.0f)
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI Stem optimization timed out", e)
            Result.failure(Exception("AI Stem analysis timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI Stem optimization failed", e)
            Result.failure(Exception(e.localizedMessage ?: "AI Stem analysis failed."))
        }
    }
}
