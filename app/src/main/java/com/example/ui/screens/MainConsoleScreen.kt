package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.DeckId
import com.example.model.DeckState
import com.example.model.DjConsoleUiState
import com.example.model.DjScreen
import com.example.ui.components.AmoledNeonGeometricBackground
import com.example.ui.components.HorizontalDjCrossfader
import com.example.ui.components.InteractiveWaveformBar
import com.example.ui.components.RotaryHardwareKnob
import com.example.ui.components.StereoLedMeter
import com.example.ui.components.VerticalHardwareFader
import com.example.ui.components.VinylTurntablePlatter
import com.example.ui.components.formatTimeMs
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.ConsoleBorderSubtle
import com.example.ui.theme.ConsoleMetalPlate
import com.example.ui.theme.ConsoleNavyDark
import com.example.ui.theme.ConsoleNavyElevated
import com.example.ui.theme.ConsoleNavySurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LedGreen
import com.example.ui.theme.NeonCrimson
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
 * Main Flagship EchoBeat Professional DJ Console Screen:
 * - Pure black AMOLED canvas with bright neon purple geometric background accents
 * - Rounded dark navy metallic DJ console chassis with cyan/purple/magenta glowing borders
 * - Top Real-Time Dual Waveform Display (Cyan Deck A + Orange/Magenta Deck B + REC indicator)
 * - Dual Large Circular Spinning Vinyl Turntables flanking the Central Mixer
 * - Central Mixer with Stereo LED Level Meter, Channel Volumes, 3-Band EQ, Beat Sync, Master, Cue
 * - Bottom DJ Controls: Deck A & Deck B Load Track, Play, Pause, Stop + Precision Crossfader
 * - Direct Studio Rack access bar to all 9 additional professional DJ screens
 */
@Composable
fun MainConsoleScreen(
    state: DjConsoleUiState,
    viewModel: DjViewModel
) {
    val haptic = LocalHapticFeedback.current

    fun performHaptic() {
        if (state.settings.hapticFeedback) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AmoledNeonGeometricBackground(pureAmoled = state.settings.pureAmoledBlack)

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            val isWide = maxWidth >= 640.dp
            val platterDiameter = when {
                isWide -> 168.dp
                maxWidth >= 400.dp -> 126.dp
                else -> 112.dp
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // 1. TOP CONSOLE HEADER + REC INDICATOR + STUDIO MENU LAUNCHER
                ConsoleHeaderBar(
                    isRecording = state.isRecording,
                    recordingElapsedMs = state.recordingElapsedMs,
                    isAutoDjRunning = state.isAutoDjRunning,
                    onToggleRec = {
                        performHaptic()
                        viewModel.toggleRecording()
                    },
                    onOpenRecordStudio = { viewModel.navigateTo(DjScreen.RECORDING_STUDIO) },
                    onOpenSettings = { viewModel.navigateTo(DjScreen.SETTINGS) }
                )

                // 2. STUDIO RACK QUICK ACCESS STRIP (ALL 9 SCREENS 1 TAP AWAY)
                StudioToolsQuickBar(
                    state = state,
                    onNavigate = { screen ->
                        performHaptic()
                        viewModel.navigateTo(screen)
                    }
                )

                // Optional status toast strip (Sync / Auto DJ / Recording feedback)
                if (!state.statusBanner.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(NeonPurple.copy(alpha = 0.22f))
                            .border(1.dp, NeonPurpleBright.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            .clickable { viewModel.clearStatusBanner() }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = state.statusBanner,
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "OK",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan
                        )
                    }
                }

                // 3. MAIN ROUNDED DARK NAVY DJ HARDWARE CONSOLE CHASSIS
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF0B1224),
                                    ConsoleNavyDark,
                                    Color(0xFF070B16)
                                )
                            )
                        )
                        .border(
                            width = 1.6.dp,
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    NeonCyan.copy(alpha = 0.85f),
                                    NeonPurple.copy(alpha = 0.85f),
                                    NeonMagenta.copy(alpha = 0.85f)
                                )
                            ),
                            shape = RoundedCornerShape(22.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 3A. TOP WAVEFORM SECTION (DECK A CYAN + DECK B ORANGE/MAGENTA)
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        InteractiveWaveformBar(
                            deckLabel = "A",
                            trackTitle = state.deckA.track?.title ?: "No Track Loaded",
                            bpm = state.deckA.effectiveBpm,
                            positionFraction = state.deckA.positionFraction,
                            positionMs = state.deckA.positionMs,
                            durationMs = state.deckA.durationMs,
                            peaks = state.deckA.track?.waveformPeaks ?: List(120) { 0.15f },
                            primaryColor = NeonCyan,
                            secondaryColor = Color(0xFF7BFAFF),
                            isPlaying = state.deckA.isPlaying,
                            testTagName = "waveform_deck_a",
                            onSeek = { viewModel.seekDeck(DeckId.A, it) },
                            loopInFraction = state.deckA.loopInFraction,
                            loopOutFraction = state.deckA.loopOutFraction,
                            isLoopActive = state.deckA.isLoopActive
                        )
                        InteractiveWaveformBar(
                            deckLabel = "B",
                            trackTitle = state.deckB.track?.title ?: "No Track Loaded",
                            bpm = state.deckB.effectiveBpm,
                            positionFraction = state.deckB.positionFraction,
                            positionMs = state.deckB.positionMs,
                            durationMs = state.deckB.durationMs,
                            peaks = state.deckB.track?.waveformPeaks ?: List(120) { 0.15f },
                            primaryColor = NeonOrange,
                            secondaryColor = NeonMagenta,
                            isPlaying = state.deckB.isPlaying,
                            testTagName = "waveform_deck_b",
                            onSeek = { viewModel.seekDeck(DeckId.B, it) },
                            loopInFraction = state.deckB.loopInFraction,
                            loopOutFraction = state.deckB.loopOutFraction,
                            isLoopActive = state.deckB.isLoopActive
                        )
                    }

                    // 3B. DUAL TURNTABLE DECKS WITH CENTRAL MIXER DIRECTLY BETWEEN THEM
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        // LEFT DECK (DECK A — CYAN NEON)
                        TurntableDeckColumn(
                            deck = state.deckA,
                            accentColor = NeonCyan,
                            secondaryRingColor = Color(0xFF0077FF),
                            platterDiameter = platterDiameter,
                            tempoRangePercent = state.settings.tempoRangePercent,
                            isLeftDeck = true,
                            onPlayPause = {
                                performHaptic()
                                viewModel.togglePlayPause(DeckId.A)
                            },
                            onLoadTrack = {
                                performHaptic()
                                viewModel.selectToolDeck(DeckId.A)
                                viewModel.navigateTo(DjScreen.LIBRARY)
                            },
                            onTempoChange = { viewModel.setTempoOffset(DeckId.A, it) },
                            onPitchBend = { bend ->
                                if (bend != 0f) performHaptic()
                                viewModel.setPitchBend(DeckId.A, bend)
                            },
                            onLoopIn = { performHaptic(); viewModel.setLoopIn(DeckId.A) },
                            onLoopOut = { performHaptic(); viewModel.setLoopOut(DeckId.A) },
                            onReloopExit = { performHaptic(); viewModel.toggleReloopOrExit(DeckId.A) },
                            onScratchDelta = { viewModel.onVinylDrag(DeckId.A, it) },
                            onScratchRelease = { viewModel.onVinylRelease(DeckId.A) },
                            modifier = Modifier.weight(1.06f)
                        )

                        // CENTRAL MIXER (BETWEEN LEFT AND RIGHT DECKS)
                        CentralMixerColumn(
                            state = state,
                            onSyncA = { performHaptic(); viewModel.syncDeck(DeckId.A) },
                            onSyncB = { performHaptic(); viewModel.syncDeck(DeckId.B) },
                            onTapBpmA = { performHaptic(); viewModel.tapBpm(DeckId.A) },
                            onTapBpmB = { performHaptic(); viewModel.tapBpm(DeckId.B) },
                            onCueA = { performHaptic(); viewModel.toggleHeadphoneCue(DeckId.A) },
                            onCueB = { performHaptic(); viewModel.toggleHeadphoneCue(DeckId.B) },
                            onMasterVolume = { viewModel.setMasterVolume(it) },
                            onVolumeA = { viewModel.setChannelVolume(DeckId.A, it) },
                            onVolumeB = { viewModel.setChannelVolume(DeckId.B, it) },
                            onEqA = { l, m, h -> viewModel.setDeckEq(DeckId.A, l, m, h) },
                            onEqB = { l, m, h -> viewModel.setDeckEq(DeckId.B, l, m, h) },
                            modifier = Modifier.weight(1.0f)
                        )

                        // RIGHT DECK (DECK B — MAGENTA / RED NEON)
                        TurntableDeckColumn(
                            deck = state.deckB,
                            accentColor = NeonMagenta,
                            secondaryRingColor = NeonCrimson,
                            platterDiameter = platterDiameter,
                            tempoRangePercent = state.settings.tempoRangePercent,
                            isLeftDeck = false,
                            onPlayPause = {
                                performHaptic()
                                viewModel.togglePlayPause(DeckId.B)
                            },
                            onLoadTrack = {
                                performHaptic()
                                viewModel.selectToolDeck(DeckId.B)
                                viewModel.navigateTo(DjScreen.LIBRARY)
                            },
                            onTempoChange = { viewModel.setTempoOffset(DeckId.B, it) },
                            onPitchBend = { bend ->
                                if (bend != 0f) performHaptic()
                                viewModel.setPitchBend(DeckId.B, bend)
                            },
                            onLoopIn = { performHaptic(); viewModel.setLoopIn(DeckId.B) },
                            onLoopOut = { performHaptic(); viewModel.setLoopOut(DeckId.B) },
                            onReloopExit = { performHaptic(); viewModel.toggleReloopOrExit(DeckId.B) },
                            onScratchDelta = { viewModel.onVinylDrag(DeckId.B, it) },
                            onScratchRelease = { viewModel.onVinylRelease(DeckId.B) },
                            modifier = Modifier.weight(1.06f)
                        )
                    }

                    // 3C. BOTTOM DJ CONTROLS: DECK A & B TRANSPORT + PRECISION CROSSFADER
                    BottomTransportAndCrossfaderBay(
                        state = state,
                        onLoadA = {
                            performHaptic()
                            viewModel.selectToolDeck(DeckId.A)
                            viewModel.navigateTo(DjScreen.LIBRARY)
                        },
                        onPlayA = { performHaptic(); viewModel.playDeck(DeckId.A) },
                        onPauseA = { performHaptic(); viewModel.pauseDeck(DeckId.A) },
                        onStopA = { performHaptic(); viewModel.stopDeck(DeckId.A) },
                        onLoadB = {
                            performHaptic()
                            viewModel.selectToolDeck(DeckId.B)
                            viewModel.navigateTo(DjScreen.LIBRARY)
                        },
                        onPlayB = { performHaptic(); viewModel.playDeck(DeckId.B) },
                        onPauseB = { performHaptic(); viewModel.pauseDeck(DeckId.B) },
                        onStopB = { performHaptic(); viewModel.stopDeck(DeckId.B) },
                        onCrossfaderChange = { viewModel.setCrossfader(it) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ConsoleHeaderBar(
    isRecording: Boolean,
    recordingElapsedMs: Long,
    isAutoDjRunning: Boolean,
    onToggleRec: () -> Unit,
    onOpenRecordStudio: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(NeonCyan, NeonMagenta)))
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = "ECHOBEAT",
                style = MaterialTheme.typography.titleLarge.copy(letterSpacing = 2.2.sp),
                color = TextPrimary
            )
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(NeonPurple.copy(alpha = 0.25f))
                    .border(0.8.dp, NeonPurpleBright.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            ) {
                Text(
                    text = if (isAutoDjRunning) "AI LIVE" else "PRO DJ",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                    color = if (isAutoDjRunning) LedGreen else NeonPurpleBright
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Live Recording Indicator & Toggle Pill
            val recBorder by animateColorAsState(
                targetValue = if (isRecording) RecRed else ConsoleBorderSubtle,
                label = "rec_border"
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .height(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isRecording) RecRed.copy(alpha = 0.25f) else ConsoleNavySurface)
                    .border(1.2.dp, recBorder, RoundedCornerShape(10.dp))
                    .clickable { onToggleRec() }
                    .padding(horizontal = 10.dp)
                    .testTag("console_rec_indicator")
            ) {
                Icon(
                    imageVector = Icons.Filled.FiberManualRecord,
                    contentDescription = stringResource(R.string.label_rec),
                    tint = if (isRecording) RecRed else TextMuted,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (isRecording) formatTimeMs(recordingElapsedMs) else "REC",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = if (isRecording) Color.White else TextSecondary
                )
            }

            // Studio Settings Icon
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ConsoleNavySurface)
                    .border(1.dp, NeonPurple.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                    .clickable { onOpenSettings() }
                    .testTag("console_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = stringResource(R.string.screen_settings),
                    tint = NeonPurpleBright,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private data class ToolPillItem(
    val screen: DjScreen,
    val label: String,
    val icon: ImageVector,
    val accent: Color,
    val isActive: Boolean,
    val tag: String
)

@Composable
private fun StudioToolsQuickBar(
    state: DjConsoleUiState,
    onNavigate: (DjScreen) -> Unit
) {
    val items = listOf(
        ToolPillItem(DjScreen.LIBRARY, "Library", Icons.Filled.LibraryMusic, NeonCyan, false, "nav_library"),
        ToolPillItem(DjScreen.FILE_IMPORT, "Import", Icons.Filled.UploadFile, NeonCyan, state.isImportingFile, "nav_import"),
        ToolPillItem(
            DjScreen.VOCAL_REMOVER,
            "Vocal AI",
            Icons.Filled.RecordVoiceOver,
            NeonPurpleBright,
            state.deckA.vocalRemover.enabled || state.deckB.vocalRemover.enabled,
            "nav_vocal_remover"
        ),
        ToolPillItem(
            DjScreen.STEM_SEPARATION,
            "Stems",
            Icons.Filled.GraphicEq,
            NeonMagenta,
            state.deckA.stems.soloStem != null || state.deckB.stems.soloStem != null,
            "nav_stems"
        ),
        ToolPillItem(DjScreen.AI_AUTO_DJ, "Auto DJ", Icons.Filled.AutoAwesome, LedGreen, state.isAutoDjRunning, "nav_auto_dj"),
        ToolPillItem(DjScreen.TEN_BAND_EQ, "10-EQ", Icons.Filled.Equalizer, NeonCyan, state.tenBandEq.enabled, "nav_eq10"),
        ToolPillItem(DjScreen.AUDIO_EFFECTS, "FX Rack", Icons.Filled.Tune, NeonOrange, state.fxState.enabled, "nav_fx"),
        ToolPillItem(DjScreen.RECORDING_STUDIO, "Studio", Icons.Filled.FiberManualRecord, RecRed, state.isRecording, "nav_recording"),
        ToolPillItem(DjScreen.SETTINGS, "Settings", Icons.Filled.Settings, NeonPurpleBright, false, "nav_settings")
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items.forEach { item ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (item.isActive) item.accent.copy(alpha = 0.24f) else ConsoleNavySurface.copy(alpha = 0.9f)
                    )
                    .border(
                        width = if (item.isActive) 1.3.dp else 0.9.dp,
                        color = if (item.isActive) item.accent else ConsoleBorderSubtle,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .clickable { onNavigate(item.screen) }
                    .padding(horizontal = 9.dp)
                    .testTag(item.tag)
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.label,
                    tint = item.accent,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (item.isActive) TextPrimary else TextSecondary
                )
            }
        }
    }
}

@Composable
private fun TurntableDeckColumn(
    deck: DeckState,
    accentColor: Color,
    secondaryRingColor: Color,
    platterDiameter: Dp,
    tempoRangePercent: Float,
    isLeftDeck: Boolean,
    onPlayPause: () -> Unit,
    onLoadTrack: () -> Unit,
    onTempoChange: (Float) -> Unit,
    onPitchBend: (Float) -> Unit,
    onLoopIn: () -> Unit,
    onLoopOut: () -> Unit,
    onReloopExit: () -> Unit,
    onScratchDelta: (Float) -> Unit,
    onScratchRelease: () -> Unit,
    modifier: Modifier = Modifier
) {
    val deckKey = if (isLeftDeck) "a" else "b"
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0A1020).copy(alpha = 0.78f))
            .border(1.dp, accentColor.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
            .padding(horizontal = 4.dp, vertical = 6.dp)
    ) {
        // Deck Header: BPM Display + Load Track Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = if (isLeftDeck) "DECK A" else "DECK B",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = accentColor
                )
                Text(
                    text = "${"%.1f".format(deck.effectiveBpm)}",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 13.sp
                    ),
                    color = TextPrimary
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .height(28.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(accentColor.copy(alpha = 0.16f))
                    .border(1.dp, accentColor.copy(alpha = 0.7f), RoundedCornerShape(7.dp))
                    .clickable { onLoadTrack() }
                    .padding(horizontal = 6.dp)
                    .testTag("deck_${deckKey}_load_btn")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.FolderOpen,
                        contentDescription = "Load track on Deck ${deckKey.uppercase()}",
                        tint = accentColor,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "LOAD",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                        color = accentColor
                    )
                }
            }
        }

        // Large Circular Spinning Vinyl Turntable Platter
        VinylTurntablePlatter(
            accentColor = accentColor,
            secondaryRingColor = secondaryRingColor,
            isPlaying = deck.isPlaying,
            playbackRate = (1f + (deck.tempoOffsetPercent + deck.pitchBendPercent) / 100f).coerceIn(0.45f, 1.55f),
            beatPhase = deck.beatPhase,
            artworkRes = deck.track?.artworkRes,
            contentDesc = if (isLeftDeck) stringResource(R.string.cd_turntable_deck_a) else stringResource(R.string.cd_turntable_deck_b),
            testTagName = "turntable_deck_$deckKey",
            onScratchDeltaDeg = onScratchDelta,
            onScratchRelease = onScratchRelease,
            diameter = platterDiameter
        )

        // Play/Pause Circular Neon Button + Momentary +/- Pitch Bend + Vertical Tempo Slider
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Play / Pause Tactile Button (48dp target)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        if (deck.isPlaying) accentColor.copy(alpha = 0.28f) else ConsoleNavyElevated
                    )
                    .border(
                        width = 1.8.dp,
                        color = if (deck.isPlaying) accentColor else accentColor.copy(alpha = 0.55f),
                        shape = CircleShape
                    )
                    .clickable { onPlayPause() }
                    .testTag("deck_${deckKey}_play_pause_btn")
            ) {
                Icon(
                    imageVector = if (deck.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (deck.isPlaying) "Pause Deck ${deckKey.uppercase()}" else "Play Deck ${deckKey.uppercase()}",
                    tint = if (deck.isPlaying) Color.White else accentColor,
                    modifier = Modifier.size(26.dp)
                )
            }

            // Momentary +/- Pitch Bend Controls directly adjacent to Tempo Slider
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PitchBendHoldButton(
                        symbol = "+",
                        contentDesc = "Pitch bend up Deck ${deckKey.uppercase()}",
                        active = deck.pitchBendPercent > 0f,
                        accentColor = accentColor,
                        testTagName = "deck_${deckKey}_pitch_bend_plus",
                        onPressChange = { pressed -> onPitchBend(if (pressed) 4.0f else 0f) }
                    )
                    Text(
                        text = "BEND",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 6.5.sp),
                        color = TextMuted
                    )
                    PitchBendHoldButton(
                        symbol = "−",
                        contentDesc = "Pitch bend down Deck ${deckKey.uppercase()}",
                        active = deck.pitchBendPercent < 0f,
                        accentColor = accentColor,
                        testTagName = "deck_${deckKey}_pitch_bend_minus",
                        onPressChange = { pressed -> onPitchBend(if (pressed) -4.0f else 0f) }
                    )
                }

                // Vertical Tempo / Pitch Slider
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 1.dp)
                ) {
                    val displayPercent = deck.tempoOffsetPercent + deck.pitchBendPercent
                    Text(
                        text = "%+.1f%%".format(displayPercent),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 8.sp
                        ),
                        color = if (deck.pitchBendPercent != 0f) Color.White else accentColor
                    )
                    val normalizedTempo = ((deck.tempoOffsetPercent / tempoRangePercent) + 1f) * 0.5f
                    VerticalHardwareFader(
                        value = normalizedTempo.coerceIn(0f, 1f),
                        accentColor = accentColor,
                        centerDetent = true,
                        testTagName = "deck_${deckKey}_tempo_slider",
                        onValueChange = { norm ->
                            val offset = (norm * 2f - 1f) * tempoRangePercent
                            onTempoChange(offset)
                        },
                        modifier = Modifier
                            .width(30.dp)
                            .height(84.dp)
                    )
                    Text(
                        text = "TEMPO",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp),
                        color = TextMuted
                    )
                }
            }
        }

        // Seamless Audio Loop Controls: Loop In, Loop Out, Reloop/Exit
        val hasSavedLoop = deck.loopInFraction != null && deck.loopOutFraction != null
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            DeckLoopButton(
                label = stringResource(R.string.action_loop_in),
                contentDesc = "Loop In Deck ${deckKey.uppercase()}",
                active = deck.loopInFraction != null,
                accentColor = accentColor,
                testTagName = "deck_${deckKey}_loop_in_btn",
                onClick = onLoopIn,
                modifier = Modifier.weight(0.85f)
            )
            DeckLoopButton(
                label = stringResource(R.string.action_loop_out),
                contentDesc = "Loop Out Deck ${deckKey.uppercase()}",
                active = deck.loopOutFraction != null,
                accentColor = accentColor,
                testTagName = "deck_${deckKey}_loop_out_btn",
                onClick = onLoopOut,
                modifier = Modifier.weight(0.95f)
            )
            DeckLoopButton(
                label = if (deck.isLoopActive) stringResource(R.string.action_exit_loop) else stringResource(R.string.action_reloop),
                contentDesc = if (deck.isLoopActive) "Exit Loop Deck ${deckKey.uppercase()}" else "Reloop Deck ${deckKey.uppercase()}",
                active = deck.isLoopActive || hasSavedLoop,
                accentColor = if (deck.isLoopActive) LedGreen else NeonPurpleBright,
                testTagName = "deck_${deckKey}_reloop_exit_btn",
                onClick = onReloopExit,
                modifier = Modifier.weight(1.3f)
            )
        }
    }
}

@Composable
private fun DeckLoopButton(
    label: String,
    contentDesc: String,
    active: Boolean,
    accentColor: Color,
    testTagName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(30.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(if (active) accentColor.copy(alpha = 0.28f) else ConsoleNavyElevated)
            .border(
                width = if (active) 1.3.dp else 0.9.dp,
                color = if (active) accentColor else ConsoleBorderSubtle,
                shape = RoundedCornerShape(7.dp)
            )
            .semantics { contentDescription = contentDesc }
            .clickable { onClick() }
            .testTag(testTagName)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 7.5.sp,
                fontWeight = FontWeight.Bold
            ),
            color = if (active) Color.White else TextSecondary,
            maxLines = 1
        )
    }
}

/**
 * Momentary tactile DJ pitch bend key: engages temporary playback speed bend while pressed
 * (or a brief 110ms beat nudge on quick tap) and snaps cleanly back to 0% upon release.
 */
@Composable
private fun PitchBendHoldButton(
    symbol: String,
    contentDesc: String,
    active: Boolean,
    accentColor: Color,
    testTagName: String,
    onPressChange: (Boolean) -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(width = 28.dp, height = 34.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) accentColor.copy(alpha = 0.35f) else ConsoleNavyElevated)
            .border(
                width = if (active) 1.5.dp else 1.dp,
                color = if (active) accentColor else accentColor.copy(alpha = 0.5f),
                shape = RoundedCornerShape(8.dp)
            )
            .semantics {
                contentDescription = contentDesc
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        val pressStartMs = System.currentTimeMillis()
                        onPressChange(true)
                        try {
                            tryAwaitRelease()
                            val heldMs = System.currentTimeMillis() - pressStartMs
                            if (heldMs < 110L) {
                                kotlinx.coroutines.delay(110L - heldMs)
                            }
                        } finally {
                            onPressChange(false)
                        }
                    }
                )
            }
            .testTag(testTagName)
    ) {
        Text(
            text = symbol,
            style = MaterialTheme.typography.titleSmall.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            ),
            color = if (active) Color.White else accentColor
        )
    }
}

/**
 * Central Hardware DJ Mixer directly between Left Deck A and Right Deck B:
 * - Master Volume knob
 * - Beat Sync A / B & Headphone Cue A / B buttons
 * - 3-Band EQ (HI / MID / LOW) knobs for Deck A & Deck B
 * - Live Stereo LED Audio Level Meter
 * - Dual Channel Volume Faders A & B
 */
@Composable
private fun CentralMixerColumn(
    state: DjConsoleUiState,
    onSyncA: () -> Unit,
    onSyncB: () -> Unit,
    onTapBpmA: () -> Unit,
    onTapBpmB: () -> Unit,
    onCueA: () -> Unit,
    onCueB: () -> Unit,
    onMasterVolume: (Float) -> Unit,
    onVolumeA: (Float) -> Unit,
    onVolumeB: (Float) -> Unit,
    onEqA: (low: Float?, mid: Float?, high: Float?) -> Unit,
    onEqB: (low: Float?, mid: Float?, high: Float?) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.verticalGradient(
                    listOf(ConsoleNavySurface, ConsoleNavyDark)
                )
            )
            .border(1.dp, NeonPurple.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .padding(horizontal = 4.dp, vertical = 6.dp)
    ) {
        // Master Knob + Sync Row
        RotaryHardwareKnob(
            label = "MASTER",
            value = state.masterVolume,
            accentColor = NeonPurpleBright,
            defaultValue = 0.88f,
            testTagName = "mixer_master_knob",
            onValueChange = onMasterVolume,
            knobSize = 36.dp
        )

        // Beat Sync A & B Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            MixerMiniTogglePill(
                text = "SYNC",
                active = state.deckA.isSynced,
                accentColor = NeonCyan,
                testTagName = "mixer_sync_a",
                onClick = onSyncA,
                modifier = Modifier.weight(1f)
            )
            MixerMiniTogglePill(
                text = "SYNC",
                active = state.deckB.isSynced,
                accentColor = NeonMagenta,
                testTagName = "mixer_sync_b",
                onClick = onSyncB,
                modifier = Modifier.weight(1f)
            )
        }

        // Manual TAP BPM A & B Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            MixerMiniTogglePill(
                text = if (state.deckA.isTapActive && state.deckA.tapCount > 0) "TAP·${state.deckA.tapCount}" else stringResource(R.string.action_tap),
                active = state.deckA.isTapActive,
                accentColor = NeonCyan,
                testTagName = "mixer_tap_a",
                onClick = onTapBpmA,
                modifier = Modifier.weight(1f)
            )
            MixerMiniTogglePill(
                text = if (state.deckB.isTapActive && state.deckB.tapCount > 0) "TAP·${state.deckB.tapCount}" else stringResource(R.string.action_tap),
                active = state.deckB.isTapActive,
                accentColor = NeonMagenta,
                testTagName = "mixer_tap_b",
                onClick = onTapBpmB,
                modifier = Modifier.weight(1f)
            )
        }

        // 3-Band EQ Knobs (Deck A left, Deck B right)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                RotaryHardwareKnob(
                    label = "HI",
                    value = (state.deckA.eqHighDb + 12f) / 24f,
                    accentColor = NeonCyan,
                    testTagName = "eq_a_high",
                    onValueChange = { onEqA(null, null, it * 24f - 12f) },
                    knobSize = 30.dp
                )
                RotaryHardwareKnob(
                    label = "MID",
                    value = (state.deckA.eqMidDb + 12f) / 24f,
                    accentColor = NeonCyan,
                    testTagName = "eq_a_mid",
                    onValueChange = { onEqA(null, it * 24f - 12f, null) },
                    knobSize = 30.dp
                )
                RotaryHardwareKnob(
                    label = "LOW",
                    value = (state.deckA.eqLowDb + 12f) / 24f,
                    accentColor = NeonCyan,
                    testTagName = "eq_a_low",
                    onValueChange = { onEqA(it * 24f - 12f, null, null) },
                    knobSize = 30.dp
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                RotaryHardwareKnob(
                    label = "HI",
                    value = (state.deckB.eqHighDb + 12f) / 24f,
                    accentColor = NeonMagenta,
                    testTagName = "eq_b_high",
                    onValueChange = { onEqB(null, null, it * 24f - 12f) },
                    knobSize = 30.dp
                )
                RotaryHardwareKnob(
                    label = "MID",
                    value = (state.deckB.eqMidDb + 12f) / 24f,
                    accentColor = NeonMagenta,
                    testTagName = "eq_b_mid",
                    onValueChange = { onEqB(null, it * 24f - 12f, null) },
                    knobSize = 30.dp
                )
                RotaryHardwareKnob(
                    label = "LOW",
                    value = (state.deckB.eqLowDb + 12f) / 24f,
                    accentColor = NeonMagenta,
                    testTagName = "eq_b_low",
                    onValueChange = { onEqB(it * 24f - 12f, null, null) },
                    knobSize = 30.dp
                )
            }
        }

        // Headphone Cue Buttons (A & B)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            HeadphoneCuePill(
                active = state.deckA.headphoneCue,
                accentColor = NeonCyan,
                testTagName = "mixer_cue_a",
                onClick = onCueA,
                modifier = Modifier.weight(1f)
            )
            HeadphoneCuePill(
                active = state.deckB.headphoneCue,
                accentColor = NeonMagenta,
                testTagName = "mixer_cue_b",
                onClick = onCueB,
                modifier = Modifier.weight(1f)
            )
        }

        // Channel Volume Faders flanking the Central Stereo LED Level Meter
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            VerticalHardwareFader(
                value = state.deckA.channelVolume,
                accentColor = NeonCyan,
                testTagName = "mixer_vol_a",
                onValueChange = onVolumeA,
                modifier = Modifier
                    .width(28.dp)
                    .fillMaxHeight()
            )
            StereoLedMeter(
                levelLeft = state.masterLevelLeft,
                levelRight = state.masterLevelRight,
                peakLeft = state.masterPeakLeft,
                peakRight = state.masterPeakRight,
                modifier = Modifier
                    .width(18.dp)
                    .fillMaxHeight()
                    .padding(vertical = 4.dp)
            )
            VerticalHardwareFader(
                value = state.deckB.channelVolume,
                accentColor = NeonMagenta,
                testTagName = "mixer_vol_b",
                onValueChange = onVolumeB,
                modifier = Modifier
                    .width(28.dp)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun MixerMiniTogglePill(
    text: String,
    active: Boolean,
    accentColor: Color,
    testTagName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(26.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) accentColor.copy(alpha = 0.28f) else ConsoleMetalPlate.copy(alpha = 0.6f))
            .border(1.dp, if (active) accentColor else ConsoleBorderSubtle, RoundedCornerShape(6.dp))
            .clickable { onClick() }
            .testTag(testTagName)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
            color = if (active) Color.White else accentColor
        )
    }
}

@Composable
private fun HeadphoneCuePill(
    active: Boolean,
    accentColor: Color,
    testTagName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .height(26.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) accentColor.copy(alpha = 0.28f) else ConsoleMetalPlate.copy(alpha = 0.55f))
            .border(1.dp, if (active) accentColor else ConsoleBorderSubtle, RoundedCornerShape(6.dp))
            .clickable { onClick() }
            .testTag(testTagName)
    ) {
        Icon(
            imageVector = Icons.Filled.Headphones,
            contentDescription = stringResource(R.string.cd_headphone_cue),
            tint = if (active) Color.White else accentColor,
            modifier = Modifier.size(12.dp)
        )
        Spacer(Modifier.width(2.dp))
        Text(
            text = "CUE",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
            color = if (active) Color.White else accentColor
        )
    }
}

/**
 * Bottom DJ Controls Bay:
 * - Deck A and Deck B labels
 * - Load Track, Play, Pause, Stop buttons for both decks
 * - Full-precision Crossfader slider
 */
@Composable
private fun BottomTransportAndCrossfaderBay(
    state: DjConsoleUiState,
    onLoadA: () -> Unit,
    onPlayA: () -> Unit,
    onPauseA: () -> Unit,
    onStopA: () -> Unit,
    onLoadB: () -> Unit,
    onPlayB: () -> Unit,
    onPauseB: () -> Unit,
    onStopB: () -> Unit,
    onCrossfaderChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF060A14))
            .border(
                1.dp,
                Brush.horizontalGradient(listOf(NeonCyan.copy(alpha = 0.5f), NeonPurple.copy(alpha = 0.5f), NeonMagenta.copy(alpha = 0.5f))),
                RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Crossfader Row with DECK A / DECK B labels
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.deck_a_label),
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                color = NeonCyan,
                modifier = Modifier.width(54.dp)
            )
            HorizontalDjCrossfader(
                value = state.crossfader,
                testTagName = "bottom_crossfader",
                onValueChange = onCrossfaderChange,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = stringResource(R.string.deck_b_label),
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                color = NeonMagenta,
                textAlign = TextAlign.End,
                modifier = Modifier.width(54.dp)
            )
        }

        // Deck A & Deck B Transport Button Clusters (Load Track, Play, Pause, Stop)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DeckTransportCluster(
                deckKey = "a",
                accentColor = NeonCyan,
                isPlaying = state.deckA.isPlaying,
                onLoad = onLoadA,
                onPlay = onPlayA,
                onPause = onPauseA,
                onStop = onStopA,
                modifier = Modifier.weight(1f)
            )
            DeckTransportCluster(
                deckKey = "b",
                accentColor = NeonMagenta,
                isPlaying = state.deckB.isPlaying,
                onLoad = onLoadB,
                onPlay = onPlayB,
                onPause = onPauseB,
                onStop = onStopB,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DeckTransportCluster(
    deckKey: String,
    accentColor: Color,
    isPlaying: Boolean,
    onLoad: () -> Unit,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        TransportKeyButton(
            icon = Icons.Filled.FolderOpen,
            label = "LOAD",
            accentColor = accentColor,
            isActive = false,
            testTagName = "bottom_load_$deckKey",
            onClick = onLoad,
            modifier = Modifier.weight(1f)
        )
        TransportKeyButton(
            icon = Icons.Filled.PlayArrow,
            label = "PLAY",
            accentColor = accentColor,
            isActive = isPlaying,
            testTagName = "bottom_play_$deckKey",
            onClick = onPlay,
            modifier = Modifier.weight(1f)
        )
        TransportKeyButton(
            icon = Icons.Filled.Pause,
            label = "PAUSE",
            accentColor = accentColor,
            isActive = !isPlaying,
            testTagName = "bottom_pause_$deckKey",
            onClick = onPause,
            modifier = Modifier.weight(1f)
        )
        TransportKeyButton(
            icon = Icons.Filled.Stop,
            label = "STOP",
            accentColor = accentColor,
            isActive = false,
            testTagName = "bottom_stop_$deckKey",
            onClick = onStop,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun TransportKeyButton(
    icon: ImageVector,
    label: String,
    accentColor: Color,
    isActive: Boolean,
    testTagName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (isActive) accentColor.copy(alpha = 0.25f) else ConsoleNavySurface
            )
            .border(
                width = if (isActive) 1.5.dp else 1.dp,
                color = if (isActive) accentColor else ConsoleBorderSubtle,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable { onClick() }
            .testTag(testTagName)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (isActive) Color.White else accentColor,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp),
            color = if (isActive) Color.White else TextSecondary,
            maxLines = 1
        )
    }
}
