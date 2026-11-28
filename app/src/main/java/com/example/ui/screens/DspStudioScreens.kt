package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.model.CrossfaderCurve
import com.example.model.DeckId
import com.example.model.DjConsoleUiState
import com.example.model.FxTarget
import com.example.model.FxType
import com.example.ui.components.ConsoleSubScreenScaffold
import com.example.ui.components.StereoLedMeter
import com.example.ui.components.VerticalHardwareFader
import com.example.ui.components.formatTimeMs
import com.example.ui.theme.ConsoleBorderSubtle
import com.example.ui.theme.ConsoleNavyDark
import com.example.ui.theme.ConsoleNavySurface
import com.example.ui.theme.JetBrainsMonoFamily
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

private val EQ_LABELS = listOf("31", "62", "125", "250", "500", "1K", "2K", "4K", "8K", "16K")
private val EQ_PRESETS = listOf(
    "Club Flat" to listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f),
    "Club Bass" to listOf(6.5f, 5.5f, 3.5f, 1.0f, -1.0f, 0f, 1.5f, 2.5f, 3.5f, 2.5f),
    "Techno Punch" to listOf(5.0f, 6.0f, 2.5f, -1.5f, -0.5f, 1.5f, 3.0f, 4.0f, 3.0f, 2.0f),
    "Vocal Boost" to listOf(-2.0f, -1.0f, 0f, 1.5f, 3.5f, 5.0f, 4.5f, 2.5f, 1.0f, 0f),
    "AMOLED Sub" to listOf(8.0f, 6.0f, 2.0f, -1.0f, -2.0f, 0f, 2.0f, 3.5f, 4.5f, 5.0f),
    "Crystal Highs" to listOf(0f, 0f, -1.0f, 0f, 0.5f, 1.5f, 3.5f, 5.5f, 6.5f, 7.0f)
)

/**
 * 10-Band Master Graphic Equalizer connected live to 10 cascaded Stereo Biquad DSP filters.
 */
@Composable
fun TenBandEqScreen(
    state: DjConsoleUiState,
    viewModel: DjViewModel
) {
    BackHandler { viewModel.navigateBackToConsole() }

    val eq = state.tenBandEq

    ConsoleSubScreenScaffold(
        title = "10-Band Equalizer",
        subtitle = "Master 10-Band Parametric Biquad DSP · ${eq.presetName}",
        accentColor = NeonCyan,
        pureAmoled = state.settings.pureAmoledBlack,
        onBack = { viewModel.navigateBackToConsole() },
        trailingAction = {
            Switch(
                checked = eq.enabled,
                onCheckedChange = { viewModel.setTenBandEnabled(it) },
                colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = NeonCyan),
                modifier = Modifier.testTag("eq10_master_switch")
            )
        }
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Live Glowing Frequency Response Curve Visualizer
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF050812))
                    .border(1.dp, NeonCyan.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                val w = size.width
                val h = size.height
                val midY = h / 2f

                // Grid lines (-12dB, 0dB, +12dB)
                drawLine(Color.White.copy(alpha = 0.14f), Offset(0f, midY), Offset(w, midY), 1.4f)
                drawLine(Color.White.copy(alpha = 0.06f), Offset(0f, h * 0.2f), Offset(w, h * 0.2f), 1f)
                drawLine(Color.White.copy(alpha = 0.06f), Offset(0f, h * 0.8f), Offset(w, h * 0.8f), 1f)

                val stepX = w / 9f
                val path = Path()
                val fillPath = Path()
                eq.gainsDb.forEachIndexed { idx, db ->
                    val x = idx * stepX
                    val y = midY - (db / 12f) * (h * 0.42f)
                    if (idx == 0) {
                        path.moveTo(x, y)
                        fillPath.moveTo(x, midY)
                        fillPath.lineTo(x, y)
                    } else {
                        val prevX = (idx - 1) * stepX
                        val prevY = midY - (eq.gainsDb[idx - 1] / 12f) * (h * 0.42f)
                        val cx = (prevX + x) / 2f
                        path.cubicTo(cx, prevY, cx, y, x, y)
                        fillPath.cubicTo(cx, prevY, cx, y, x, y)
                    }
                    if (idx == eq.gainsDb.lastIndex) {
                        fillPath.lineTo(x, midY)
                        fillPath.close()
                    }
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.horizontalGradient(
                        listOf(NeonCyan.copy(alpha = 0.26f), NeonPurple.copy(alpha = 0.26f), NeonMagenta.copy(alpha = 0.26f))
                    )
                )
                drawPath(
                    path = path,
                    brush = Brush.horizontalGradient(listOf(NeonCyan, NeonPurpleBright, NeonMagenta)),
                    style = Stroke(width = 3.5f, cap = StrokeCap.Round)
                )

                eq.gainsDb.forEachIndexed { idx, db ->
                    val x = idx * stepX
                    val y = midY - (db / 12f) * (h * 0.42f)
                    drawCircle(Color.White, radius = 4.5f, center = Offset(x, y))
                }
            }

            // Preset Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EQ_PRESETS.forEach { (name, gains) ->
                    val active = eq.presetName == name
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) NeonPurple.copy(alpha = 0.30f) else ConsoleNavySurface)
                            .border(1.dp, if (active) NeonPurpleBright else ConsoleBorderSubtle, RoundedCornerShape(10.dp))
                            .clickable { viewModel.applyTenBandPreset(name, gains) }
                            .padding(horizontal = 12.dp)
                            .testTag("eq_preset_${name.lowercase().replace(' ', '_')}")
                    ) {
                        Text(name, style = MaterialTheme.typography.labelSmall, color = if (active) Color.White else TextSecondary)
                    }
                }
            }

            // 10 Vertical Graphic EQ Faders
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(ConsoleNavySurface.copy(alpha = 0.94f))
                    .border(1.2.dp, ConsoleBorderSubtle, RoundedCornerShape(18.dp))
                    .padding(horizontal = 6.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                eq.gainsDb.forEachIndexed { idx, db ->
                    val bandColor = when {
                        idx <= 2 -> NeonCyan
                        idx <= 6 -> NeonPurpleBright
                        else -> NeonMagenta
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Text(
                            text = "%+.0f".format(db),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 8.sp
                            ),
                            color = bandColor
                        )
                        VerticalHardwareFader(
                            value = ((db + 12f) / 24f).coerceIn(0f, 1f),
                            accentColor = bandColor,
                            centerDetent = true,
                            testTagName = "eq10_band_$idx",
                            onValueChange = { norm ->
                                viewModel.setTenBandGain(idx, norm * 24f - 12f)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                        Text(
                            text = EQ_LABELS[idx],
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}

/**
 * Audio Effects Screen:
 * Interactive Neon X/Y DSP FX Pad + 6 Real-Time DSP Effects assignable to Deck A, Deck B, or Master.
 */
@Composable
fun AudioEffectsScreen(
    state: DjConsoleUiState,
    viewModel: DjViewModel
) {
    BackHandler { viewModel.navigateBackToConsole() }

    val fx = state.fxState
    val accent = when (fx.target) {
        FxTarget.DECK_A -> NeonCyan
        FxTarget.DECK_B -> NeonMagenta
        FxTarget.MASTER -> NeonOrange
    }

    ConsoleSubScreenScaffold(
        title = "Audio Effects Rack",
        subtitle = "${fx.selectedFx.label} · Target: ${fx.target.label}",
        accentColor = NeonOrange,
        pureAmoled = state.settings.pureAmoledBlack,
        onBack = { viewModel.navigateBackToConsole() },
        trailingAction = {
            Switch(
                checked = fx.enabled,
                onCheckedChange = { viewModel.setFxEnabled(it) },
                colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = accent),
                modifier = Modifier.testTag("fx_power_switch")
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Routing Target Selector
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FxTarget.entries.forEach { target ->
                    val active = fx.target == target
                    val tColor = when (target) {
                        FxTarget.DECK_A -> NeonCyan
                        FxTarget.DECK_B -> NeonMagenta
                        FxTarget.MASTER -> NeonOrange
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) tColor.copy(alpha = 0.24f) else ConsoleNavySurface)
                            .border(1.2.dp, if (active) tColor else ConsoleBorderSubtle, RoundedCornerShape(12.dp))
                            .clickable { viewModel.setFxTarget(target) }
                            .testTag("fx_target_${target.name.lowercase()}")
                    ) {
                        Text(target.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = if (active) Color.White else tColor)
                    }
                }
            }

            // 6 FX Type Grid (2 rows x 3 cols)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FxType.entries.chunked(3).forEach { rowItems ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowItems.forEach { type ->
                            val active = fx.selectedFx == type
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(if (active) NeonPurple.copy(alpha = 0.30f) else ConsoleNavySurface)
                                    .border(1.2.dp, if (active) NeonPurpleBright else ConsoleBorderSubtle, RoundedCornerShape(11.dp))
                                    .clickable {
                                        viewModel.setFxType(type)
                                        if (!fx.enabled) viewModel.setFxEnabled(true)
                                    }
                                    .padding(horizontal = 4.dp)
                                    .testTag("fx_type_${type.name.lowercase()}")
                            ) {
                                Text(
                                    text = type.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) Color.White else TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Interactive Glowing X/Y Touch Pad
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF040710))
                    .border(1.6.dp, if (fx.enabled) accent else ConsoleBorderSubtle, RoundedCornerShape(20.dp))
                    .testTag("fx_xy_pad")
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            if (!fx.enabled) viewModel.setFxEnabled(true)
                            val nx = (offset.x / size.width).coerceIn(0f, 1f)
                            val ny = 1f - (offset.y / size.height).coerceIn(0f, 1f)
                            viewModel.setFxXy(nx, ny)
                        }
                    }
                    .pointerInput(Unit) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            if (!fx.enabled) viewModel.setFxEnabled(true)
                            val nx = (change.position.x / size.width).coerceIn(0f, 1f)
                            val ny = 1f - (change.position.y / size.height).coerceIn(0f, 1f)
                            viewModel.setFxXy(nx, ny)
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    // Grid lines
                    for (i in 1..5) {
                        drawLine(ConsoleBorderSubtle.copy(alpha = 0.45f), Offset(w * i / 6f, 0f), Offset(w * i / 6f, h), 1f)
                        drawLine(ConsoleBorderSubtle.copy(alpha = 0.45f), Offset(0f, h * i / 6f), Offset(w, h * i / 6f), 1f)
                    }
                    val px = fx.paramX * w
                    val py = (1f - fx.paramY) * h

                    // Crosshair laser guides
                    drawLine(accent.copy(alpha = 0.55f), Offset(px, 0f), Offset(px, h), 2f)
                    drawLine(accent.copy(alpha = 0.55f), Offset(0f, py), Offset(w, py), 2f)

                    // Neon orb at finger position
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(accent.copy(alpha = 0.65f), Color.Transparent),
                            center = Offset(px, py),
                            radius = 75f
                        ),
                        radius = 75f,
                        center = Offset(px, py)
                    )
                    drawCircle(color = accent, radius = 16f, center = Offset(px, py))
                    drawCircle(color = Color.White, radius = 6f, center = Offset(px, py))
                }
                Text(
                    text = "${fx.selectedFx.xLabel}: ${(fx.paramX * 100).toInt()}%  |  ${fx.selectedFx.yLabel}: ${(fx.paramY * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = TextPrimary,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                )
                Text(
                    text = if (fx.enabled) "ACTIVE · DRAG TO MODULATE" else "TOUCH PAD TO ENGAGE FX",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (fx.enabled) accent else TextMuted,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                )
            }

            // Wet / Dry Mix Slider
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ConsoleNavySurface.copy(alpha = 0.94f))
                    .border(1.dp, ConsoleBorderSubtle, RoundedCornerShape(16.dp))
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("WET / DRY MIX", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Text("${(fx.wetMix * 100).toInt()}%", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily), color = accent)
                }
                Slider(
                    value = fx.wetMix,
                    onValueChange = { viewModel.setFxWetMix(it) },
                    colors = SliderDefaults.colors(
                        thumbColor = accent,
                        activeTrackColor = accent,
                        inactiveTrackColor = ConsoleBorderSubtle
                    ),
                    modifier = Modifier.testTag("fx_wet_mix_slider")
                )
            }
        }
    }
}

/**
 * Recording Studio Screen:
 * Captures live 44.1kHz Stereo Master Mix directly to WAV files + optional Live Mic Overdub
 * + playback preview, load recording back onto Deck A/B, and delete.
 */
@Composable
fun RecordingStudioScreen(
    state: DjConsoleUiState,
    viewModel: DjViewModel
) {
    BackHandler { viewModel.navigateBackToConsole() }

    val context = LocalContext.current
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onMicPermissionResult(granted)
    }

    ConsoleSubScreenScaffold(
        title = "Recording Studio",
        subtitle = "44.1kHz Stereo 16-Bit WAV Master Mix Capture",
        accentColor = RecRed,
        pureAmoled = state.settings.pureAmoledBlack,
        onBack = { viewModel.navigateBackToConsole() }
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Live Recorder Deck Card
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(ConsoleNavySurface.copy(alpha = 0.95f))
                    .border(1.5.dp, if (state.isRecording) RecRed else ConsoleBorderSubtle, RoundedCornerShape(20.dp))
                    .padding(16.dp)
            ) {
                StereoLedMeter(
                    levelLeft = state.masterLevelLeft,
                    levelRight = state.masterLevelRight,
                    peakLeft = state.masterPeakLeft,
                    peakRight = state.masterPeakRight,
                    modifier = Modifier
                        .width(26.dp)
                        .height(106.dp)
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (state.isRecording) "RECORDING LIVE MIX" else "MASTER RECORDER READY",
                        style = MaterialTheme.typography.titleSmall,
                        color = if (state.isRecording) RecRed else NeonCyan
                    )
                    Text(
                        text = formatTimeMs(state.recordingElapsedMs),
                        style = MaterialTheme.typography.displayLarge.copy(fontFamily = JetBrainsMonoFamily),
                        color = TextPrimary
                    )
                    Button(
                        onClick = { viewModel.toggleRecording() },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (state.isRecording) Color.White else RecRed,
                            contentColor = if (state.isRecording) Color.Black else Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("studio_rec_toggle_btn")
                    ) {
                        Icon(
                            imageVector = if (state.isRecording) Icons.Filled.Stop else Icons.Filled.FiberManualRecord,
                            contentDescription = null
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (state.isRecording) "STOP & SAVE WAV" else "START MASTER RECORDING",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            // Optional Live Mic Overdub Card (uses Android RECORD_AUDIO runtime permission)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ConsoleNavySurface.copy(alpha = 0.92f))
                    .border(1.dp, if (state.micOverdubEnabled) NeonMagenta else ConsoleBorderSubtle, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Mic, contentDescription = null, tint = NeonMagenta)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Live Mic / MC Overdub", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text("Blend device microphone into live master output & WAV mix", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
                Switch(
                    checked = state.micOverdubEnabled,
                    onCheckedChange = { wantEnable ->
                        if (wantEnable) {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                viewModel.setMicOverdub(true)
                            } else {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        } else {
                            viewModel.setMicOverdub(false)
                        }
                    },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = NeonMagenta),
                    modifier = Modifier.testTag("studio_mic_overdub_switch")
                )
            }

            Text(
                text = "SAVED MIXES (${state.recordings.size})",
                style = MaterialTheme.typography.titleSmall,
                color = NeonPurpleBright
            )

            if (state.recordings.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(ConsoleNavyDark.copy(alpha = 0.8f))
                        .border(1.dp, ConsoleBorderSubtle, RoundedCornerShape(16.dp))
                ) {
                    Text(
                        text = "No recorded mixes yet. Play Deck A & Deck B and tap Start Master Recording!",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.recordings, key = { it.filePath }) { rec ->
                        val isPlaying = state.playingRecordingPath == rec.filePath
                        val kb = (rec.sizeBytes / 1024L).coerceAtLeast(1L)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(ConsoleNavySurface)
                                .border(1.dp, if (isPlaying) LedGreen else ConsoleBorderSubtle, RoundedCornerShape(14.dp))
                                .padding(10.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(if (isPlaying) LedGreen else NeonCyan.copy(alpha = 0.2f))
                                    .clickable { viewModel.toggleRecordingPlayback(rec.filePath) }
                                    .testTag("rec_play_${rec.fileName}")
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                    contentDescription = if (isPlaying) "Stop preview" else "Play recording",
                                    tint = if (isPlaying) Color.Black else NeonCyan
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rec.fileName, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = "${formatTimeMs(rec.durationMs)} · ${kb} KB · WAV",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = TextSecondary
                                )
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(NeonCyan.copy(alpha = 0.2f))
                                    .border(1.dp, NeonCyan, RoundedCornerShape(8.dp))
                                    .clickable { viewModel.loadRecordingToDeck(rec.filePath, rec.fileName, DeckId.A) }
                                    .padding(horizontal = 8.dp)
                            ) {
                                Text("→ A", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                            }
                            IconButton(
                                onClick = { viewModel.deleteRecording(rec.filePath) },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete recording", tint = RecRed, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Settings Screen backed by Jetpack DataStore Preferences and directly wired to DjAudioEngine.
 */
@Composable
fun SettingsScreen(
    state: DjConsoleUiState,
    viewModel: DjViewModel
) {
    BackHandler { viewModel.navigateBackToConsole() }

    val settings = state.settings

    ConsoleSubScreenScaffold(
        title = "Console Settings",
        subtitle = "Audio Engine · Crossfader Curve · AMOLED Display",
        accentColor = NeonPurpleBright,
        pureAmoled = settings.pureAmoledBlack,
        onBack = { viewModel.navigateBackToConsole() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Crossfader Curve Selector
            SettingsSectionCard(title = "CROSSFADER CURVE", accent = NeonCyan) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CrossfaderCurve.entries.forEach { curve ->
                        val active = settings.crossfaderCurve == curve
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) NeonCyan.copy(alpha = 0.24f) else ConsoleNavyDark)
                                .border(1.dp, if (active) NeonCyan else ConsoleBorderSubtle, RoundedCornerShape(10.dp))
                                .clickable { viewModel.updateSettings { it.copy(crossfaderCurve = curve) } }
                                .padding(horizontal = 4.dp)
                                .testTag("setting_curve_${curve.name.lowercase()}")
                        ) {
                            Text(curve.label, style = MaterialTheme.typography.labelSmall, color = if (active) Color.White else TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            // Tempo Range & Audio Buffer
            SettingsSectionCard(title = "PITCH / TEMPO RANGE", accent = NeonMagenta) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(8f, 16f, 50f).forEach { range ->
                        val active = settings.tempoRangePercent == range
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) NeonMagenta.copy(alpha = 0.24f) else ConsoleNavyDark)
                                .border(1.dp, if (active) NeonMagenta else ConsoleBorderSubtle, RoundedCornerShape(10.dp))
                                .clickable { viewModel.updateSettings { it.copy(tempoRangePercent = range) } }
                                .testTag("setting_tempo_${range.toInt()}")
                        ) {
                            Text("±${range.toInt()}%", style = MaterialTheme.typography.labelLarge, color = if (active) Color.White else TextSecondary)
                        }
                    }
                }
            }

            SettingsSectionCard(title = "AUDIO BUFFER LATENCY", accent = NeonPurpleBright) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(512 to "Ultra Low", 1024 to "Balanced", 2048 to "Safe").forEach { (frames, label) ->
                        val active = settings.bufferFrames == frames
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) NeonPurple.copy(alpha = 0.28f) else ConsoleNavyDark)
                                .border(1.dp, if (active) NeonPurpleBright else ConsoleBorderSubtle, RoundedCornerShape(10.dp))
                                .clickable { viewModel.updateSettings { it.copy(bufferFrames = frames) } }
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(label, style = MaterialTheme.typography.labelSmall, color = if (active) Color.White else TextSecondary)
                                Text("$frames smpl", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = TextMuted)
                            }
                        }
                    }
                }
            }

            // Toggle Switches
            SettingsSectionCard(title = "HARDWARE & DISPLAY", accent = LedGreen) {
                SettingsToggleRow(
                    title = "Pure Black AMOLED Backdrop",
                    subtitle = "True #000000 OLED pixels optimized for Motorola Edge",
                    checked = settings.pureAmoledBlack,
                    accent = NeonCyan,
                    tag = "setting_amoled_toggle",
                    onToggle = { v -> viewModel.updateSettings { it.copy(pureAmoledBlack = v) } }
                )
                SettingsToggleRow(
                    title = "Auto-BPM Detection on Import",
                    subtitle = "Run onset-flux BPM analyzer on imported audio files",
                    checked = settings.autoBpmOnImport,
                    accent = NeonCyan,
                    tag = "setting_autobpm_toggle",
                    onToggle = { v -> viewModel.updateSettings { it.copy(autoBpmOnImport = v) } }
                )
                SettingsToggleRow(
                    title = "Split Headphone Cue Output",
                    subtitle = "Routes CUE decks to Left channel & Master Mix to Right",
                    checked = settings.splitHeadphoneCue,
                    accent = NeonMagenta,
                    tag = "setting_splitcue_toggle",
                    onToggle = { v -> viewModel.updateSettings { it.copy(splitHeadphoneCue = v) } }
                )
                SettingsToggleRow(
                    title = "Tactile Haptic Feedback",
                    subtitle = "Crisp vibration feedback on deck buttons & detents",
                    checked = settings.hapticFeedback,
                    accent = NeonPurpleBright,
                    tag = "setting_haptic_toggle",
                    onToggle = { v -> viewModel.updateSettings { it.copy(hapticFeedback = v) } }
                )
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    accent: Color,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(ConsoleNavySurface.copy(alpha = 0.94f))
            .border(1.dp, ConsoleBorderSubtle, RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(title, style = MaterialTheme.typography.labelSmall, color = accent)
        content()
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    tag: String,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = accent),
            modifier = Modifier.testTag(tag)
        )
    }
}
