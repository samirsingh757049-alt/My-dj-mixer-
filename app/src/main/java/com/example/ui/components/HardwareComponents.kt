package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.ConsoleBorderSubtle
import com.example.ui.theme.ConsoleMetalPlate
import com.example.ui.theme.ConsoleNavyDark
import com.example.ui.theme.ConsoleNavyElevated
import com.example.ui.theme.ConsoleNavySurface
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedGreen
import com.example.ui.theme.LedRed
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonPurpleBright
import com.example.ui.theme.NeonPurpleDeep
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

fun formatTimeMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%02d:%02d".format(mins, secs)
}

/**
 * Pure black AMOLED canvas with bright neon purple angular geometric laser accents
 * and subtle cyan/magenta edge lighting matching futuristic DJ hardware.
 */
@Composable
fun AmoledNeonGeometricBackground(
    pureAmoled: Boolean = true,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        drawRect(if (pureAmoled) AmoledBlack else DeepObsidian)

        // Subtle ambient neon purple, cyan, and magenta radial blooms
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(NeonPurple.copy(alpha = 0.24f), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.08f),
                radius = w * 0.85f
            ),
            radius = w * 0.85f,
            center = Offset(w * 0.5f, h * 0.08f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(NeonCyan.copy(alpha = 0.14f), Color.Transparent),
                center = Offset(w * 0.05f, h * 0.52f),
                radius = w * 0.65f
            ),
            radius = w * 0.65f,
            center = Offset(w * 0.05f, h * 0.52f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(NeonMagenta.copy(alpha = 0.14f), Color.Transparent),
                center = Offset(w * 0.95f, h * 0.52f),
                radius = w * 0.65f
            ),
            radius = w * 0.65f,
            center = Offset(w * 0.95f, h * 0.52f)
        )

        // Bright Neon Purple geometric angular prism wings (top-left & top-right)
        val topLeftPoly = Path().apply {
            moveTo(0f, 0f)
            lineTo(w * 0.42f, 0f)
            lineTo(w * 0.18f, h * 0.16f)
            lineTo(0f, h * 0.24f)
            close()
        }
        drawPath(
            path = topLeftPoly,
            brush = Brush.linearGradient(
                colors = listOf(NeonPurple.copy(alpha = 0.28f), NeonPurpleDeep.copy(alpha = 0.05f)),
                start = Offset(0f, 0f),
                end = Offset(w * 0.4f, h * 0.22f)
            )
        )
        drawPath(
            path = topLeftPoly,
            color = NeonPurpleBright.copy(alpha = 0.65f),
            style = Stroke(width = 2.2f)
        )

        val topRightPoly = Path().apply {
            moveTo(w, 0f)
            lineTo(w * 0.58f, 0f)
            lineTo(w * 0.82f, h * 0.16f)
            lineTo(w, h * 0.24f)
            close()
        }
        drawPath(
            path = topRightPoly,
            brush = Brush.linearGradient(
                colors = listOf(NeonPurple.copy(alpha = 0.28f), NeonMagenta.copy(alpha = 0.08f)),
                start = Offset(w, 0f),
                end = Offset(w * 0.6f, h * 0.22f)
            )
        )
        drawPath(
            path = topRightPoly,
            color = NeonPurpleBright.copy(alpha = 0.65f),
            style = Stroke(width = 2.2f)
        )

        // Bottom geometric neon purple V-chevron accents
        val bottomLeftPoly = Path().apply {
            moveTo(0f, h * 0.78f)
            lineTo(w * 0.24f, h * 0.90f)
            lineTo(w * 0.42f, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = bottomLeftPoly,
            brush = Brush.linearGradient(
                colors = listOf(NeonPurple.copy(alpha = 0.22f), NeonCyan.copy(alpha = 0.10f)),
                start = Offset(0f, h),
                end = Offset(w * 0.4f, h * 0.8f)
            )
        )
        drawPath(
            path = bottomLeftPoly,
            color = NeonPurple.copy(alpha = 0.65f),
            style = Stroke(width = 2f)
        )

        val bottomRightPoly = Path().apply {
            moveTo(w, h * 0.78f)
            lineTo(w * 0.76f, h * 0.90f)
            lineTo(w * 0.58f, h)
            lineTo(w, h)
            close()
        }
        drawPath(
            path = bottomRightPoly,
            brush = Brush.linearGradient(
                colors = listOf(NeonPurple.copy(alpha = 0.22f), NeonMagenta.copy(alpha = 0.10f)),
                start = Offset(w, h),
                end = Offset(w * 0.6f, h * 0.8f)
            )
        )
        drawPath(
            path = bottomRightPoly,
            color = NeonPurple.copy(alpha = 0.65f),
            style = Stroke(width = 2f)
        )

        // Crisp neon diagonal laser framing lines
        drawLine(
            brush = Brush.linearGradient(listOf(NeonPurpleBright, NeonCyan.copy(alpha = 0.35f))),
            start = Offset(0f, h * 0.30f),
            end = Offset(w * 0.14f, h * 0.44f),
            strokeWidth = 2f
        )
        drawLine(
            brush = Brush.linearGradient(listOf(NeonPurpleBright, NeonMagenta.copy(alpha = 0.35f))),
            start = Offset(w, h * 0.30f),
            end = Offset(w * 0.86f, h * 0.44f),
            strokeWidth = 2f
        )
    }
}

/**
 * Flagship circular spinning vinyl turntable platter with glowing neon outer ring,
 * strobe dots, concentric micro-grooves, specular vinyl shine, center artwork,
 * native 60/120Hz Compose rotation animation triggered by the audio engine playback state,
 * realistic motor torque spin-up/brake inertia, and interactive touch-to-scratch jog wheel gesture.
 */
@Composable
fun VinylTurntablePlatter(
    accentColor: Color,
    secondaryRingColor: Color,
    isPlaying: Boolean,
    playbackRate: Float,
    beatPhase: Float,
    @DrawableRes artworkRes: Int?,
    contentDesc: String,
    testTagName: String,
    onScratchDeltaDeg: (Float) -> Unit,
    onScratchRelease: () -> Unit,
    modifier: Modifier = Modifier,
    diameter: Dp = 132.dp
) {
    var lastAngleRad by remember { mutableFloatStateOf(0f) }
    var isScratching by remember { androidx.compose.runtime.mutableStateOf(false) }
    var platterAngleDeg by remember { mutableFloatStateOf(0f) }
    var motorVelocityDegPerSec by remember { mutableFloatStateOf(0f) }

    val latestPlaybackRate by androidx.compose.runtime.rememberUpdatedState(playbackRate)
    val latestIsPlaying by androidx.compose.runtime.rememberUpdatedState(isPlaying)

    // Native Compose frame-clock rotation animation driven directly by audio engine playback state.
    // Spins at authentic 33.3 RPM (200 deg/sec) scaled by live tempo/beat-sync playbackRate,
    // with smooth direct-drive turntable torque ramp-up on play and rapid brake-to-stop on pause.
    androidx.compose.runtime.LaunchedEffect(isPlaying, isScratching) {
        if (isScratching) {
            motorVelocityDegPerSec = 0f
            return@LaunchedEffect
        }
        if (!isPlaying && motorVelocityDegPerSec <= 0.5f) {
            motorVelocityDegPerSec = 0f
            return@LaunchedEffect
        }
        var lastFrameNanos = androidx.compose.runtime.withFrameNanos { it }
        while (true) {
            val frameNanos = androidx.compose.runtime.withFrameNanos { it }
            val dtSec = ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastFrameNanos = frameNanos

            val targetSpeed = if (latestIsPlaying) 200f * latestPlaybackRate.coerceIn(0.5f, 1.5f) else 0f
            val rampRate = if (latestIsPlaying) 9.5f else 14.0f
            motorVelocityDegPerSec += (targetSpeed - motorVelocityDegPerSec) * (rampRate * dtSec).coerceIn(0f, 1f)

            if (!latestIsPlaying && kotlin.math.abs(motorVelocityDegPerSec) < 0.8f) {
                motorVelocityDegPerSec = 0f
                break
            }
            platterAngleDeg = (platterAngleDeg + motorVelocityDegPerSec * dtSec) % 360f
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(diameter)
            .testTag(testTagName)
            .semantics { contentDescription = contentDesc }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { startOffset ->
                        isScratching = true
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        lastAngleRad = atan2(startOffset.y - cy, startOffset.x - cx)
                    },
                    onDragEnd = {
                        isScratching = false
                        onScratchRelease()
                    },
                    onDragCancel = {
                        isScratching = false
                        onScratchRelease()
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val currRad = atan2(change.position.y - cy, change.position.x - cx)
                        var deltaRad = currRad - lastAngleRad
                        if (deltaRad > PI) deltaRad -= (2.0 * PI).toFloat()
                        if (deltaRad < -PI) deltaRad += (2.0 * PI).toFloat()
                        lastAngleRad = currRad
                        val deltaDeg = (deltaRad * 180f / PI).toFloat()
                        platterAngleDeg = (platterAngleDeg + deltaDeg) % 360f
                        onScratchDeltaDeg(deltaDeg)
                    }
                )
            }
    ) {
        // Outer neon ring + beat pulse + metallic housing (stationary)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            val beatGlow = if (isPlaying) (1f - beatPhase).coerceIn(0f, 1f) * 0.28f else 0f

            // Outer ambient neon glow halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.42f + beatGlow),
                        secondaryRingColor.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius * 1.06f
                ),
                radius = radius * 1.06f,
                center = center
            )

            // Brushed gunmetal outer bezel
            drawCircle(
                color = Color(0xFF0A0F1D),
                radius = radius * 0.96f,
                center = center
            )

            // Bright Neon Outer Ring
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(accentColor, secondaryRingColor, accentColor, accentColor.copy(alpha = 0.7f), accentColor),
                    center = center
                ),
                radius = radius * 0.93f,
                center = center,
                style = Stroke(width = radius * 0.055f)
            )

            // Inner glowing progress arc showing beat/rotation energy
            drawArc(
                color = accentColor.copy(alpha = if (isPlaying) 0.95f else 0.45f),
                startAngle = -90f,
                sweepAngle = if (isPlaying) (360f * (1f - beatPhase)).coerceIn(30f, 360f) else 120f,
                useCenter = false,
                topLeft = Offset(center.x - radius * 0.87f, center.y - radius * 0.87f),
                size = Size(radius * 1.74f, radius * 1.74f),
                style = Stroke(width = 2.5f, cap = StrokeCap.Round)
            )
        }

        // Spinning Vinyl Record Disc (rotates smoothly via Compose frame clock ONLY while playing or scratched)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize(0.84f)
                .graphicsLayer { rotationZ = platterAngleDeg }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                val c = Offset(size.width / 2f, size.height / 2f)

                // Deep black vinyl body
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF1A2033), Color(0xFF06080F), Color(0xFF101524)),
                        center = c,
                        radius = r
                    ),
                    radius = r,
                    center = c
                )

                // Concentric micro-grooves
                for (step in 5..12) {
                    val grooveR = r * (step / 13f)
                    drawCircle(
                        color = Color.White.copy(alpha = if (step % 2 == 0) 0.08f else 0.035f),
                        radius = grooveR,
                        center = c,
                        style = Stroke(width = 1f)
                    )
                }

                // Specular diagonal vinyl shine bands (clearly shows rotation!)
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to Color.Transparent,
                        0.08f to Color.White.copy(alpha = 0.16f),
                        0.16f to Color.Transparent,
                        0.50f to Color.Transparent,
                        0.58f to accentColor.copy(alpha = 0.18f),
                        0.66f to Color.Transparent,
                        1.0f to Color.Transparent,
                        center = c
                    ),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = true
                )

                // Strobe speed dots along outer platter rim
                val dotCount = 24
                for (i in 0 until dotCount) {
                    val angle = (i * 2.0 * PI / dotCount).toFloat()
                    val dx = c.x + cos(angle) * r * 0.92f
                    val dy = c.y + sin(angle) * r * 0.92f
                    drawCircle(
                        color = if (i == 0) accentColor else Color.White.copy(alpha = 0.35f),
                        radius = if (i == 0) r * 0.045f else r * 0.018f,
                        center = Offset(dx, dy)
                    )
                }

                // Neon cue marker line on vinyl for clear visual rotation reference
                drawLine(
                    color = accentColor,
                    start = Offset(c.x, c.y - r * 0.45f),
                    end = Offset(c.x, c.y - r * 0.86f),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round
                )
            }

            // Center Circular Song Artwork
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize(0.48f)
                    .clip(CircleShape)
                    .border(2.dp, accentColor.copy(alpha = 0.85f), CircleShape)
                    .background(ConsoleNavyDark)
            ) {
                if (artworkRes != null) {
                    Image(
                        painter = painterResource(id = artworkRes),
                        contentDescription = stringResource(R.string.cd_track_artwork),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                // Metallic center spindle cap
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(Color.White, Color(0xFF6B7C9E), Color(0xFF0A0F1D))
                            )
                        )
                        .border(1.dp, accentColor, CircleShape)
                )
            }
        }
    }
}

/**
 * Dual Stacked Real-Time Waveform Strip:
 * Deck A in Electric Cyan (#00F0FF), Deck B in Fiery Orange/Magenta (#FF6E27 -> #FF2A85).
 * Touch/drag anywhere on either waveform to seek real audio playback immediately.
 */
@Composable
fun InteractiveWaveformBar(
    deckLabel: String,
    trackTitle: String,
    bpm: Float,
    positionFraction: Float,
    positionMs: Long,
    durationMs: Long,
    peaks: List<Float>,
    primaryColor: Color,
    secondaryColor: Color,
    isPlaying: Boolean,
    testTagName: String,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
    loopInFraction: Float? = null,
    loopOutFraction: Float? = null,
    isLoopActive: Boolean = false
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF050812))
            .border(1.dp, primaryColor.copy(alpha = if (isPlaying) 0.55f else 0.25f), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(primaryColor.copy(alpha = 0.22f))
                        .border(0.8.dp, primaryColor, RoundedCornerShape(4.dp))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = deckLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = primaryColor
                    )
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    text = trackTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${formatTimeMs(positionMs)}/${formatTimeMs(durationMs)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = TextSecondary
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${"%.1f".format(bpm)} BPM",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = primaryColor
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        // Scrubbable Real-Time Waveform Canvas
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .testTag(testTagName)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        onSeek((offset.x / size.width).coerceIn(0f, 1f))
                    }
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        onSeek((change.position.x / size.width).coerceIn(0f, 1f))
                    }
                }
        ) {
            val w = size.width
            val h = size.height
            val centerY = h / 2f
            val count = max(1, peaks.size)
            val barSlot = w / count
            val barWidth = max(1.4f, barSlot * 0.68f)
            val playheadX = positionFraction.coerceIn(0f, 1f) * w

            // Subtle center horizontal zero-crossing line
            drawLine(
                color = primaryColor.copy(alpha = 0.16f),
                start = Offset(0f, centerY),
                end = Offset(w, centerY),
                strokeWidth = 1f
            )

            // Beat grid vertical ticks every 16 bins
            for (g in 0 until count step 16) {
                val gx = g * barSlot
                drawLine(
                    color = Color.White.copy(alpha = 0.08f),
                    start = Offset(gx, 0f),
                    end = Offset(gx, h),
                    strokeWidth = 1f
                )
            }

            // Draw real PCM waveform bars
            for (i in 0 until count) {
                val x = i * barSlot
                val amp = peaks[i].coerceIn(0.08f, 1f)
                val halfH = amp * (h * 0.46f)
                val passed = x <= playheadX
                val barColor = if (passed) {
                    if (i % 3 == 0) secondaryColor else primaryColor
                } else {
                    primaryColor.copy(alpha = 0.34f)
                }
                drawLine(
                    color = barColor,
                    start = Offset(x, centerY - halfH),
                    end = Offset(x, centerY + halfH),
                    strokeWidth = barWidth,
                    cap = StrokeCap.Round
                )
            }

            // Loop region overlay & glowing IN/OUT markers
            if (loopInFraction != null) {
                val inX = loopInFraction.coerceIn(0f, 1f) * w
                val markerColor = if (isLoopActive) LedGreen else NeonPurpleBright
                if (loopOutFraction != null && loopOutFraction > loopInFraction) {
                    val outX = loopOutFraction.coerceIn(0f, 1f) * w
                    drawRect(
                        color = markerColor.copy(alpha = if (isLoopActive) 0.24f else 0.12f),
                        topLeft = Offset(inX, 0f),
                        size = Size((outX - inX).coerceAtLeast(2f), h)
                    )
                    drawLine(
                        color = markerColor,
                        start = Offset(outX, 0f),
                        end = Offset(outX, h),
                        strokeWidth = 2.4f
                    )
                }
                drawLine(
                    color = markerColor,
                    start = Offset(inX, 0f),
                    end = Offset(inX, h),
                    strokeWidth = 2.4f
                )
            }

            // Glowing vertical Playhead needle
            drawLine(
                color = primaryColor.copy(alpha = 0.45f),
                start = Offset(playheadX, 0f),
                end = Offset(playheadX, h),
                strokeWidth = 6f
            )
            drawLine(
                color = Color.White,
                start = Offset(playheadX, 0f),
                end = Offset(playheadX, h),
                strokeWidth = 2f
            )
        }
    }
}

/**
 * Tactile brushed metallic rotary hardware knob (for 3-Band EQ & Master Volume).
 * Drag vertically to rotate; double-tap to snap back to center/default.
 */
@Composable
fun RotaryHardwareKnob(
    label: String,
    value: Float, // 0f..1f
    accentColor: Color,
    defaultValue: Float = 0.5f,
    testTagName: String,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    knobSize: Dp = 36.dp
) {
    val haptic = LocalHapticFeedback.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(knobSize)
                .testTag(testTagName)
                .pointerInput(value) {
                    detectTapGestures(
                        onDoubleTap = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onValueChange(defaultValue)
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val delta = (-dragAmount.y / 140f)
                        onValueChange((value + delta).coerceIn(0f, 1f))
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                val c = Offset(size.width / 2f, size.height / 2f)
                val startAngle = 135f
                val sweepTotal = 270f

                // Track arc
                drawArc(
                    color = ConsoleBorderSubtle,
                    startAngle = startAngle,
                    sweepAngle = sweepTotal,
                    useCenter = false,
                    topLeft = Offset(3f, 3f),
                    size = Size(size.width - 6f, size.height - 6f),
                    style = Stroke(width = 3.2f, cap = StrokeCap.Round)
                )

                // Active neon glow arc
                val activeSweep = if (defaultValue == 0.5f) {
                    (value - 0.5f) * sweepTotal
                } else {
                    value * sweepTotal
                }
                val activeStart = if (defaultValue == 0.5f) 270f else startAngle
                drawArc(
                    color = accentColor,
                    startAngle = activeStart,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = Offset(3f, 3f),
                    size = Size(size.width - 6f, size.height - 6f),
                    style = Stroke(width = 3.6f, cap = StrokeCap.Round)
                )

                // Metallic knob body
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF2C3A5E), Color(0xFF0E1526)),
                        center = Offset(c.x - r * 0.15f, c.y - r * 0.15f),
                        radius = r * 0.72f
                    ),
                    radius = r * 0.68f,
                    center = c
                )
                drawCircle(
                    color = accentColor.copy(alpha = 0.35f),
                    radius = r * 0.68f,
                    center = c,
                    style = Stroke(width = 1.2f)
                )

                // Indicator pointer line
                val angleDeg = startAngle + value * sweepTotal
                val rad = angleDeg * (PI / 180.0)
                val px = c.x + (cos(rad) * r * 0.54f).toFloat()
                val py = c.y + (sin(rad) * r * 0.54f).toFloat()
                drawLine(
                    color = Color.White,
                    start = c,
                    end = Offset(px, py),
                    strokeWidth = 2.4f,
                    cap = StrokeCap.Round
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, lineHeight = 10.sp),
            color = TextSecondary,
            maxLines = 1
        )
    }
}

/**
 * Dual-channel 12-segment Stereo LED VU Audio Level Meter with Peak Hold.
 */
@Composable
fun StereoLedMeter(
    levelLeft: Float,
    levelRight: Float,
    peakLeft: Float,
    peakRight: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val segments = 12
        val gap = 3f
        val segH = (size.height - gap * (segments - 1)) / segments
        val colW = (size.width - 4f) / 2f

        for (i in 0 until segments) {
            val threshold = (i + 1).toFloat() / segments
            val y = size.height - (i + 1) * segH - i * gap
            val segColor = when {
                i >= 10 -> LedRed
                i >= 7 -> LedAmber
                else -> LedGreen
            }

            val leftLit = levelLeft >= threshold * 0.92f || (peakLeft >= threshold * 0.92f && peakLeft < threshold + 0.09f)
            val rightLit = levelRight >= threshold * 0.92f || (peakRight >= threshold * 0.92f && peakRight < threshold + 0.09f)

            drawRoundRect(
                color = if (leftLit) segColor else Color(0xFF141D33),
                topLeft = Offset(0f, y),
                size = Size(colW, segH),
                cornerRadius = CornerRadius(2f, 2f)
            )
            drawRoundRect(
                color = if (rightLit) segColor else Color(0xFF141D33),
                topLeft = Offset(colW + 4f, y),
                size = Size(colW, segH),
                cornerRadius = CornerRadius(2f, 2f)
            )
        }
    }
}

/**
 * Precision vertical hardware fader (for Channel Volume & Tempo Pitch).
 */
@Composable
fun VerticalHardwareFader(
    value: Float, // 0f..1f (bottom=0, top=1)
    accentColor: Color,
    centerDetent: Boolean = false,
    testTagName: String,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .testTag(testTagName)
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { if (centerDetent) onValueChange(0.5f) },
                    onTap = { offset ->
                        val v = 1f - (offset.y / size.height).coerceIn(0f, 1f)
                        onValueChange(v)
                    }
                )
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val v = 1f - (change.position.y / size.height).coerceIn(0f, 1f)
                    onValueChange(v)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val padY = 12f
            val trackH = (size.height - padY * 2f).coerceAtLeast(10f)
            val thumbY = padY + (1f - value.coerceIn(0f, 1f)) * trackH

            // Scale tick marks
            val ticks = 9
            for (t in 0..ticks) {
                val ty = padY + (t.toFloat() / ticks) * trackH
                val isCenter = centerDetent && t == ticks / 2
                drawLine(
                    color = if (isCenter) accentColor else TextMuted.copy(alpha = 0.5f),
                    start = Offset(2f, ty),
                    end = Offset(size.width - 2f, ty),
                    strokeWidth = if (isCenter) 2f else 1f
                )
            }

            // Recessed track slot
            drawRoundRect(
                color = Color(0xFF040710),
                topLeft = Offset(cx - 3.5f, padY),
                size = Size(7f, trackH),
                cornerRadius = CornerRadius(4f, 4f)
            )

            // Active neon rail
            val railTop = if (centerDetent) minOf(padY + trackH / 2f, thumbY) else thumbY
            val railBottom = if (centerDetent) maxOf(padY + trackH / 2f, thumbY) else padY + trackH
            drawRoundRect(
                color = accentColor,
                topLeft = Offset(cx - 2.2f, railTop),
                size = Size(4.4f, (railBottom - railTop).coerceAtLeast(2f)),
                cornerRadius = CornerRadius(3f, 3f)
            )

            // Machined metallic fader cap
            val capW = (size.width * 0.88f).coerceIn(18f, 30f)
            val capH = 16f
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF3E4E75), Color(0xFF1A233A), Color(0xFF2B3857))
                ),
                topLeft = Offset(cx - capW / 2f, thumbY - capH / 2f),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawRoundRect(
                color = accentColor,
                topLeft = Offset(cx - capW / 2f, thumbY - capH / 2f),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(4f, 4f),
                style = Stroke(width = 1.4f)
            )
            drawLine(
                color = Color.White,
                start = Offset(cx - capW * 0.35f, thumbY),
                end = Offset(cx + capW * 0.35f, thumbY),
                strokeWidth = 2f,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Full-precision Horizontal DJ Crossfader (-1f Deck A .. 0f Center .. +1f Deck B)
 * with Cyan-Purple-Magenta neon rail and machined fader cap.
 */
@Composable
fun HorizontalDjCrossfader(
    value: Float, // -1f..+1f
    testTagName: String,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    Box(
        modifier = modifier
            .height(48.dp)
            .testTag(testTagName)
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onValueChange(0f)
                    },
                    onTap = { offset ->
                        val norm = (offset.x / size.width).coerceIn(0f, 1f)
                        onValueChange(norm * 2f - 1f)
                    }
                )
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val norm = (change.position.x / size.width).coerceIn(0f, 1f)
                    onValueChange(norm * 2f - 1f)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val padX = 20f
            val trackW = (size.width - padX * 2f).coerceAtLeast(20f)
            val cy = size.height / 2f
            val norm = ((value + 1f) * 0.5f).coerceIn(0f, 1f)
            val thumbX = padX + norm * trackW

            // Calibration tick marks
            val ticks = 10
            for (i in 0..ticks) {
                val tx = padX + (i.toFloat() / ticks) * trackW
                val isCenter = i == ticks / 2
                drawLine(
                    color = when {
                        isCenter -> NeonPurpleBright
                        i < ticks / 2 -> NeonCyan.copy(alpha = 0.5f)
                        else -> NeonMagenta.copy(alpha = 0.5f)
                    },
                    start = Offset(tx, cy - if (isCenter) 14f else 9f),
                    end = Offset(tx, cy + if (isCenter) 14f else 9f),
                    strokeWidth = if (isCenter) 2.4f else 1.2f
                )
            }

            // Recessed crossfader track
            drawRoundRect(
                color = Color(0xFF03050C),
                topLeft = Offset(padX, cy - 5f),
                size = Size(trackW, 10f),
                cornerRadius = CornerRadius(5f, 5f)
            )
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    listOf(NeonCyan, NeonPurple, NeonMagenta)
                ),
                topLeft = Offset(padX, cy - 2.2f),
                size = Size(trackW, 4.4f),
                cornerRadius = CornerRadius(3f, 3f)
            )

            // Machined metallic crossfader cap
            val capW = 28f
            val capH = 34f
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    listOf(Color(0xFF2B3857), Color(0xFF4C5E8A), Color(0xFF1A2238))
                ),
                topLeft = Offset(thumbX - capW / 2f, cy - capH / 2f),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(6f, 6f)
            )
            val capAccent = when {
                value < -0.15f -> NeonCyan
                value > 0.15f -> NeonMagenta
                else -> NeonPurpleBright
            }
            drawRoundRect(
                color = capAccent,
                topLeft = Offset(thumbX - capW / 2f, cy - capH / 2f),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(6f, 6f),
                style = Stroke(width = 2f)
            )
            drawLine(
                color = Color.White,
                start = Offset(thumbX, cy - capH * 0.34f),
                end = Offset(thumbX, cy + capH * 0.34f),
                strokeWidth = 2.4f,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Shared dark AMOLED hardware sub-screen scaffold with neon purple geometric backdrop,
 * crisp back-to-console top bar, and safe edge-to-edge WindowInsets.
 */
@Composable
fun ConsoleSubScreenScaffold(
    title: String,
    subtitle: String,
    accentColor: Color,
    pureAmoled: Boolean,
    onBack: () -> Unit,
    trailingAction: @Composable (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        AmoledNeonGeometricBackground(pureAmoled = pureAmoled)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ConsoleNavySurface.copy(alpha = 0.92f))
                    .border(
                        1.dp,
                        Brush.horizontalGradient(listOf(accentColor.copy(alpha = 0.7f), NeonPurple.copy(alpha = 0.5f))),
                        RoundedCornerShape(16.dp)
                    )
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("subscreen_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back_to_console),
                        tint = accentColor
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title.uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (trailingAction != null) {
                    trailingAction()
                }
            }
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                content()
            }
        }
    }
}

@Composable
fun DeckSelectorTabs(
    selectedDeck: com.example.model.DeckId,
    deckATitle: String,
    deckBTitle: String,
    onSelect: (com.example.model.DeckId) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val aSelected = selectedDeck == com.example.model.DeckId.A
        val bSelected = selectedDeck == com.example.model.DeckId.B
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (aSelected) NeonCyan.copy(alpha = 0.22f) else ConsoleNavySurface)
                .border(1.5.dp, if (aSelected) NeonCyan else ConsoleBorderSubtle, RoundedCornerShape(12.dp))
                .clickable { onSelect(com.example.model.DeckId.A) }
                .testTag("select_tool_deck_a")
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("DECK A", style = MaterialTheme.typography.labelLarge, color = if (aSelected) NeonCyan else TextSecondary)
                Text(deckATitle, style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (bSelected) NeonMagenta.copy(alpha = 0.22f) else ConsoleNavySurface)
                .border(1.5.dp, if (bSelected) NeonMagenta else ConsoleBorderSubtle, RoundedCornerShape(12.dp))
                .clickable { onSelect(com.example.model.DeckId.B) }
                .testTag("select_tool_deck_b")
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("DECK B", style = MaterialTheme.typography.labelLarge, color = if (bSelected) NeonMagenta else TextSecondary)
                Text(deckBTitle, style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
