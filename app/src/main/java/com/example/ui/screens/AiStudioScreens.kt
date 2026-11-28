package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AiStemRecommendation
import com.example.model.AiTaskState
import com.example.model.AutoDjPlan
import com.example.model.DeckId
import com.example.model.DjConsoleUiState
import com.example.ui.components.ConsoleSubScreenScaffold
import com.example.ui.components.DeckSelectorTabs
import com.example.ui.components.VerticalHardwareFader
import com.example.ui.theme.ConsoleBorderSubtle
import com.example.ui.theme.ConsoleNavyDark
import com.example.ui.theme.ConsoleNavySurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedGreen
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonPurpleBright
import com.example.ui.theme.RecRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.DjViewModel

/**
 * AI Vocal Remover Screen:
 * Real-time mid-side band-limited vocal cancellation & acapella isolation DSP +
 * Firebase AI Logic curve optimizer tailored to the loaded track.
 */
@Composable
fun VocalRemoverScreen(
    state: DjConsoleUiState,
    viewModel: DjViewModel
) {
    BackHandler { viewModel.navigateBackToConsole() }

    val deckId = state.selectedToolDeck
    val deck = if (deckId == DeckId.A) state.deckA else state.deckB
    val accent = if (deckId == DeckId.A) NeonCyan else NeonMagenta
    val vr = deck.vocalRemover

    ConsoleSubScreenScaffold(
        title = "AI Vocal Remover",
        subtitle = "Real-Time Mid-Side Formant DSP · Gemini Curve Optimizer",
        accentColor = NeonPurpleBright,
        pureAmoled = state.settings.pureAmoledBlack,
        onBack = { viewModel.navigateBackToConsole() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DeckSelectorTabs(
                selectedDeck = deckId,
                deckATitle = state.deckA.track?.title ?: "Empty",
                deckBTitle = state.deckB.track?.title ?: "Empty",
                onSelect = { viewModel.selectToolDeck(it) }
            )

            // Master Power & Mode Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(ConsoleNavySurface.copy(alpha = 0.94f))
                    .border(1.2.dp, if (vr.enabled) accent else ConsoleBorderSubtle, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("REAL-TIME VOCAL DSP", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            text = if (vr.enabled) (if (vr.isolateVocals) "Acapella Solo Active" else "Instrumental Karaoke Active") else "Bypassed (Full Mix)",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (vr.enabled) LedGreen else TextMuted
                        )
                    }
                    Switch(
                        checked = vr.enabled,
                        onCheckedChange = { enabled ->
                            viewModel.updateVocalRemover(deckId) { it.copy(enabled = enabled) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.Black,
                            checkedTrackColor = accent
                        ),
                        modifier = Modifier.testTag("vocal_remover_toggle")
                    )
                }

                // Mode Switcher: Remove Vocals (Instrumental) vs Isolate Vocals (Acapella)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (!vr.isolateVocals) accent.copy(alpha = 0.24f) else ConsoleNavyDark)
                            .border(1.2.dp, if (!vr.isolateVocals) accent else ConsoleBorderSubtle, RoundedCornerShape(12.dp))
                            .clickable {
                                viewModel.updateVocalRemover(deckId) { it.copy(enabled = true, isolateVocals = false) }
                            }
                            .testTag("vocal_mode_remove")
                    ) {
                        Text("REMOVE VOCALS", style = MaterialTheme.typography.labelLarge, color = if (!vr.isolateVocals) Color.White else TextSecondary)
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (vr.isolateVocals) NeonPurple.copy(alpha = 0.30f) else ConsoleNavyDark)
                            .border(1.2.dp, if (vr.isolateVocals) NeonPurpleBright else ConsoleBorderSubtle, RoundedCornerShape(12.dp))
                            .clickable {
                                viewModel.updateVocalRemover(deckId) { it.copy(enabled = true, isolateVocals = true) }
                            }
                            .testTag("vocal_mode_isolate")
                    ) {
                        Text("ISOLATE ACAPELLA", style = MaterialTheme.typography.labelLarge, color = if (vr.isolateVocals) Color.White else TextSecondary)
                    }
                }

                // Extraction Depth Slider
                ParameterSliderRow(
                    label = "EXTRACTION DEPTH",
                    valueText = "${(vr.strength * 100).toInt()}%",
                    value = vr.strength,
                    range = 0f..1f,
                    accent = accent,
                    testTag = "vocal_strength_slider",
                    onChange = { v -> viewModel.updateVocalRemover(deckId) { it.copy(strength = v) } }
                )
                ParameterSliderRow(
                    label = "VOCAL LOW CUTOFF",
                    valueText = "${vr.lowCutHz.toInt()} Hz",
                    value = vr.lowCutHz,
                    range = 160f..600f,
                    accent = NeonPurpleBright,
                    testTag = "vocal_lowcut_slider",
                    onChange = { v -> viewModel.updateVocalRemover(deckId) { it.copy(lowCutHz = v) } }
                )
                ParameterSliderRow(
                    label = "VOCAL HIGH CUTOFF",
                    valueText = "${vr.highCutHz.toInt()} Hz",
                    value = vr.highCutHz,
                    range = 2400f..5600f,
                    accent = NeonPurpleBright,
                    testTag = "vocal_highcut_slider",
                    onChange = { v -> viewModel.updateVocalRemover(deckId) { it.copy(highCutHz = v) } }
                )
                ParameterSliderRow(
                    label = "SUB-BASS PRESERVATION",
                    valueText = "${(vr.bassPreserve * 100).toInt()}%",
                    value = vr.bassPreserve,
                    range = 0f..1f,
                    accent = LedGreen,
                    testTag = "vocal_bass_preserve_slider",
                    onChange = { v -> viewModel.updateVocalRemover(deckId) { it.copy(bassPreserve = v) } }
                )
            }

            // Gemini AI Curve Optimization Card
            AiStemOptimizationCard(
                aiState = state.aiStemState,
                buttonLabel = "AI OPTIMIZE VOCAL CURVE",
                onInvoke = {
                    val goal = if (vr.isolateVocals) "Crystal-clear acapella vocal isolation for live mashup"
                    else "Clean club instrumental vocal removal while preserving kick & bass punch"
                    viewModel.runAiStemOptimization(deckId, goal)
                }
            )
        }
    }
}

/**
 * 4-Stem Instrument Separation Console:
 * Real-time Vocals, Drums, Bass, and Melodic independent faders, Mute/Solo switches,
 * instant club remix scenes, and Gemini AI stem optimization.
 */
@Composable
fun StemSeparationScreen(
    state: DjConsoleUiState,
    viewModel: DjViewModel
) {
    BackHandler { viewModel.navigateBackToConsole() }

    val deckId = state.selectedToolDeck
    val deck = if (deckId == DeckId.A) state.deckA else state.deckB
    val stems = deck.stems

    ConsoleSubScreenScaffold(
        title = "Instrument Separation",
        subtitle = "Real-Time 4-Stem Neural & Spectral Isolation",
        accentColor = NeonMagenta,
        pureAmoled = state.settings.pureAmoledBlack,
        onBack = { viewModel.navigateBackToConsole() },
        trailingAction = {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .height(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ConsoleNavyDark)
                    .border(1.dp, ConsoleBorderSubtle, RoundedCornerShape(10.dp))
                    .clickable { viewModel.resetStems(deckId) }
                    .padding(horizontal = 10.dp)
                    .testTag("stems_reset_btn")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Reset stems", tint = NeonCyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("RESET", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                }
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DeckSelectorTabs(
                selectedDeck = deckId,
                deckATitle = state.deckA.track?.title ?: "Empty",
                deckBTitle = state.deckB.track?.title ?: "Empty",
                onSelect = { viewModel.selectToolDeck(it) }
            )

            // 4-Channel Stem Mixer Bank
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(270.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(ConsoleNavySurface.copy(alpha = 0.94f))
                    .border(1.2.dp, NeonPurple.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StemChannelStrip(
                    title = "VOCALS",
                    gain = stems.vocalsGain,
                    muted = stems.vocalsMuted,
                    soloed = stems.soloStem == "VOCALS",
                    color = NeonPurpleBright,
                    tag = "stem_vocals",
                    onGainChange = { g -> viewModel.updateStems(deckId) { it.copy(vocalsGain = g) } },
                    onToggleMute = { viewModel.updateStems(deckId) { it.copy(vocalsMuted = !it.vocalsMuted) } },
                    onToggleSolo = { viewModel.updateStems(deckId) { it.copy(soloStem = if (it.soloStem == "VOCALS") null else "VOCALS") } },
                    modifier = Modifier.weight(1f)
                )
                StemChannelStrip(
                    title = "DRUMS",
                    gain = stems.drumsGain,
                    muted = stems.drumsMuted,
                    soloed = stems.soloStem == "DRUMS",
                    color = NeonOrange,
                    tag = "stem_drums",
                    onGainChange = { g -> viewModel.updateStems(deckId) { it.copy(drumsGain = g) } },
                    onToggleMute = { viewModel.updateStems(deckId) { it.copy(drumsMuted = !it.drumsMuted) } },
                    onToggleSolo = { viewModel.updateStems(deckId) { it.copy(soloStem = if (it.soloStem == "DRUMS") null else "DRUMS") } },
                    modifier = Modifier.weight(1f)
                )
                StemChannelStrip(
                    title = "BASS",
                    gain = stems.bassGain,
                    muted = stems.bassMuted,
                    soloed = stems.soloStem == "BASS",
                    color = NeonCyan,
                    tag = "stem_bass",
                    onGainChange = { g -> viewModel.updateStems(deckId) { it.copy(bassGain = g) } },
                    onToggleMute = { viewModel.updateStems(deckId) { it.copy(bassMuted = !it.bassMuted) } },
                    onToggleSolo = { viewModel.updateStems(deckId) { it.copy(soloStem = if (it.soloStem == "BASS") null else "BASS") } },
                    modifier = Modifier.weight(1f)
                )
                StemChannelStrip(
                    title = "MELODIC",
                    gain = stems.melodicGain,
                    muted = stems.melodicMuted,
                    soloed = stems.soloStem == "MELODIC",
                    color = NeonMagenta,
                    tag = "stem_melodic",
                    onGainChange = { g -> viewModel.updateStems(deckId) { it.copy(melodicGain = g) } },
                    onToggleMute = { viewModel.updateStems(deckId) { it.copy(melodicMuted = !it.melodicMuted) } },
                    onToggleSolo = { viewModel.updateStems(deckId) { it.copy(soloStem = if (it.soloStem == "MELODIC") null else "MELODIC") } },
                    modifier = Modifier.weight(1f)
                )
            }

            // Instant Live Remix Stem Scenes
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StemQuickSceneButton("INSTRUMENTAL", NeonCyan, Modifier.weight(1f)) {
                    viewModel.updateStems(deckId) {
                        it.copy(vocalsGain = 0f, vocalsMuted = true, drumsGain = 1.05f, bassGain = 1.1f, melodicGain = 1.05f, drumsMuted = false, bassMuted = false, melodicMuted = false, soloStem = null)
                    }
                }
                StemQuickSceneButton("DRUM & BASS", NeonOrange, Modifier.weight(1f)) {
                    viewModel.updateStems(deckId) {
                        it.copy(vocalsGain = 0f, vocalsMuted = true, melodicGain = 0.1f, melodicMuted = true, drumsGain = 1.25f, bassGain = 1.25f, drumsMuted = false, bassMuted = false, soloStem = null)
                    }
                }
                StemQuickSceneButton("ACAPELLA", NeonPurpleBright, Modifier.weight(1f)) {
                    viewModel.updateStems(deckId) {
                        it.copy(vocalsGain = 1.35f, vocalsMuted = false, soloStem = "VOCALS")
                    }
                }
            }

            AiStemOptimizationCard(
                aiState = state.aiStemState,
                buttonLabel = "GENERATE AI REMIX STEM PROFILE",
                onInvoke = {
                    viewModel.runAiStemOptimization(
                        deckId,
                        "Create an energetic live club mashup stem balance highlighting rhythm and clear spatial separation"
                    )
                }
            )
        }
    }
}

@Composable
private fun StemChannelStrip(
    title: String,
    gain: Float,
    muted: Boolean,
    soloed: Boolean,
    color: Color,
    tag: String,
    onGainChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onToggleSolo: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(12.dp))
            .background(ConsoleNavyDark)
            .border(1.dp, if (soloed) color else ConsoleBorderSubtle, RoundedCornerShape(12.dp))
            .padding(vertical = 8.dp, horizontal = 4.dp)
    ) {
        Text(title, style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1)
        Text(
            text = "${(gain * 100).toInt()}%",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
            color = TextPrimary
        )
        VerticalHardwareFader(
            value = (gain / 1.5f).coerceIn(0f, 1f),
            accentColor = color,
            testTagName = "${tag}_fader",
            onValueChange = { onGainChange(it * 1.5f) },
            modifier = Modifier
                .width(36.dp)
                .weight(1f)
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(if (soloed) LedAmber else ConsoleNavySurface)
                .border(1.dp, if (soloed) LedAmber else ConsoleBorderSubtle, RoundedCornerShape(7.dp))
                .clickable { onToggleSolo() }
                .testTag("${tag}_solo")
        ) {
            Text("SOLO", style = MaterialTheme.typography.labelSmall, color = if (soloed) Color.Black else LedAmber)
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(if (muted) RecRed else ConsoleNavySurface)
                .border(1.dp, if (muted) RecRed else ConsoleBorderSubtle, RoundedCornerShape(7.dp))
                .clickable { onToggleMute() }
                .testTag("${tag}_mute")
        ) {
            Text("MUTE", style = MaterialTheme.typography.labelSmall, color = if (muted) Color.White else RecRed)
        }
    }
}

@Composable
private fun StemQuickSceneButton(
    label: String,
    accent: Color,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.16f))
            .border(1.dp, accent, RoundedCornerShape(12.dp))
            .clickable { onClick() }
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextPrimary, maxLines = 1)
    }
}

@Composable
private fun AiStemOptimizationCard(
    aiState: AiTaskState<AiStemRecommendation>,
    buttonLabel: String,
    onInvoke: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(ConsoleNavySurface.copy(alpha = 0.94f))
            .border(1.2.dp, NeonPurpleBright.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = NeonPurpleBright, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("AI STEM INTELLIGENCE", style = MaterialTheme.typography.titleSmall, color = NeonPurpleBright)
        }
        Button(
            onClick = onInvoke,
            enabled = aiState !is AiTaskState.Loading,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = NeonPurple, contentColor = Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("ai_stem_optimize_btn")
        ) {
            if (aiState is AiTaskState.Loading) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text("ANALYZING TRACK...", style = MaterialTheme.typography.labelLarge)
            } else {
                Text(buttonLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
        when (aiState) {
            is AiTaskState.Success -> {
                Text(aiState.data.presetTitle, style = MaterialTheme.typography.titleMedium, color = LedGreen)
                Text(aiState.data.rationale, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            is AiTaskState.Error -> {
                Text(aiState.message, style = MaterialTheme.typography.bodySmall, color = RecRed)
            }
            else -> {
                Text(
                    "Analyzes active track BPM, genre, and energy to auto-configure real-time stem gains & crossover bands.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        }
    }
}

/**
 * AI Auto DJ Screen:
 * Powered by Firebase AI Logic (Gemini 3.8 Flash) + Real-Time Console Automation Engine.
 */
@Composable
fun AiAutoDjScreen(
    state: DjConsoleUiState,
    viewModel: DjViewModel
) {
    BackHandler { viewModel.navigateBackToConsole() }

    val trackById = state.libraryTracks.associateBy { it.id }

    ConsoleSubScreenScaffold(
        title = "AI Auto DJ",
        subtitle = "Harmonic Camelot Sequencing & Live Beat-Matched Mixing",
        accentColor = LedGreen,
        pureAmoled = state.settings.pureAmoledBlack,
        onBack = { viewModel.navigateBackToConsole() }
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Mix Style & Beat Length Config Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(ConsoleNavySurface.copy(alpha = 0.95f))
                    .border(1.2.dp, LedGreen.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("MIXING STYLE", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Club Seamless", "Festival Energy", "Deep Hypnotic").forEach { style ->
                        val active = state.autoDjStyle == style
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) NeonCyan.copy(alpha = 0.24f) else ConsoleNavyDark)
                                .border(1.dp, if (active) NeonCyan else ConsoleBorderSubtle, RoundedCornerShape(10.dp))
                                .clickable { viewModel.setAutoDjOptions(style = style) }
                                .padding(horizontal = 4.dp)
                        ) {
                            Text(style, style = MaterialTheme.typography.labelSmall, color = if (active) Color.White else TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                Text("TRANSITION LENGTH", style = MaterialTheme.typography.labelSmall, color = NeonMagenta)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(8, 16, 32).forEach { beats ->
                        val active = state.autoDjBeats == beats
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) NeonMagenta.copy(alpha = 0.24f) else ConsoleNavyDark)
                                .border(1.dp, if (active) NeonMagenta else ConsoleBorderSubtle, RoundedCornerShape(10.dp))
                                .clickable { viewModel.setAutoDjOptions(beats = beats) }
                        ) {
                            Text("$beats BEATS", style = MaterialTheme.typography.labelSmall, color = if (active) Color.White else TextSecondary)
                        }
                    }
                }

                Button(
                    onClick = { viewModel.generateAiAutoDjPlan() },
                    enabled = state.autoDjPlanState !is AiTaskState.Loading,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonPurple, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("generate_auto_dj_plan_btn")
                ) {
                    if (state.autoDjPlanState is AiTaskState.Loading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("BUILDING HARMONIC SETLIST...", style = MaterialTheme.typography.labelLarge)
                    } else {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("GENERATE AI MIX PLAN", style = MaterialTheme.typography.labelLarge)
                    }
                }

                // Live Auto DJ Status Banner
                Text(
                    text = state.autoDjStatusText,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (state.isAutoDjRunning) LedGreen else TextSecondary
                )
            }

            // Live Transport Controls when plan is ready
            when (val planState = state.autoDjPlanState) {
                is AiTaskState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(RecRed.copy(alpha = 0.16f))
                            .border(1.dp, RecRed, RoundedCornerShape(14.dp))
                            .padding(14.dp)
                    ) {
                        Text(planState.message, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                    }
                }
                is AiTaskState.Success<AutoDjPlan> -> {
                    val plan = planState.data
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (state.isAutoDjRunning) viewModel.stopAutoDjSession()
                                else viewModel.startAutoDjSession()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (state.isAutoDjRunning) RecRed else LedGreen,
                                contentColor = Color.Black
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("auto_dj_start_stop_btn")
                        ) {
                            Icon(if (state.isAutoDjRunning) Icons.Filled.Stop else Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (state.isAutoDjRunning) "STOP AUTO DJ" else "START LIVE MIX", style = MaterialTheme.typography.labelLarge)
                        }
                        if (state.isAutoDjRunning) {
                            Button(
                                onClick = { viewModel.triggerAutoDjTransitionNow() },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = Color.Black),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("auto_dj_mix_now_btn")
                            ) {
                                Icon(Icons.Filled.SkipNext, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("MIX NEXT NOW", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    Text(
                        text = "${plan.mixTitle.uppercase()} · ${plan.vibeSummary}",
                        style = MaterialTheme.typography.bodySmall,
                        color = NeonCyan
                    )

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(plan.transitions) { idx, step ->
                            val fromTitle = trackById[step.fromTrackId]?.title ?: step.fromTrackId
                            val toTitle = trackById[step.toTrackId]?.title ?: step.toTrackId
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(ConsoleNavySurface.copy(alpha = 0.92f))
                                    .border(1.dp, ConsoleBorderSubtle, RoundedCornerShape(14.dp))
                                    .padding(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "MIX #${idx + 1} · ${step.transitionStyle}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonMagenta
                                    )
                                    Text(
                                        text = "${"%.1f".format(step.targetBpm)} BPM · ${step.transitionBeats}b",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = NeonCyan
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text("$fromTitle  →  $toTitle", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Spacer(Modifier.height(3.dp))
                                Text(step.djCueNote, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                    }
                }
                else -> {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(ConsoleNavyDark.copy(alpha = 0.78f))
                            .border(1.dp, ConsoleBorderSubtle, RoundedCornerShape(16.dp))
                            .padding(20.dp)
                    ) {
                        Text(
                            text = "Tap Generate AI Mix Plan to sequence your tracks harmonically and automate live beat-matched crossfades & bass swaps on Deck A & Deck B.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ParameterSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    testTag: String,
    onChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(valueText, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily), color = accent)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = ConsoleBorderSubtle
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
