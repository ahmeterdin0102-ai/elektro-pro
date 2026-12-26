package com.example.ui.lab

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMono
import kotlinx.coroutines.delay

private val MeterYellow = Color(0xFFF5B700)
private val MeterYellowDark = Color(0xFFCA8A04)
private val MeterBodyDark = Color(0xFF1E242B)
private val MeterBodyFace = Color(0xFF28303A)
private val LcdBacklightIdle = Color(0xFF9EB092)
private val LcdBacklightBeep = Color(0xFF7BE0A8)
private val LcdBacklightDanger = Color(0xFFFCA5A5)
private val LcdInk = Color(0xFF101912)
private val JackRed = Color(0xFFEF4444)
private val JackBlack = Color(0xFF111827)

@Composable
fun InteractiveMultimeter(
    mode: MeterMode,
    reading: MeterReading,
    isHeld: Boolean,
    soundEnabled: Boolean,
    onSelectMode: (MeterMode) -> Unit,
    onCycleMode: () -> Unit,
    onToggleHold: () -> Unit,
    onToggleSound: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current

    // Optional clean continuity buzzer sound (zero Android permissions required)
    val toneGenerator = remember {
        runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 55) }.getOrNull()
    }
    DisposableEffect(Unit) {
        onDispose { runCatching { toneGenerator?.release() } }
    }
    LaunchedEffect(reading.isBeep, soundEnabled, mode) {
        if (reading.isBeep && soundEnabled && mode == MeterMode.CONTINUITY) {
            runCatching { toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 120) }
            delay(140)
        }
    }

    val dialAngle by animateFloatAsState(
        targetValue = mode.dialAngleDeg,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.65f),
        label = "dmm_dial_angle"
    )

    val inf = rememberInfiniteTransition(label = "dmm_pulse")
    val pulseAlpha by inf.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(420, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dmm_pulse_alpha"
    )

    val lcdColor = when {
        mode == MeterMode.OFF -> Color(0xFF6B7268)
        reading.isDanger -> LcdBacklightDanger.copy(alpha = 0.72f + 0.28f * pulseAlpha)
        reading.isBeep -> LcdBacklightBeep
        else -> LcdBacklightIdle
    }

    // Outer safety-yellow rugged rubber holster
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MeterYellow,
        border = BorderStroke(2.5.dp, MeterYellowDark),
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("interactive_multimeter_body")
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 10.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.verticalGradient(listOf(MeterBodyFace, MeterBodyDark))
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top Brand Bar + Live LED
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    reading.isDanger -> Color(0xFFEF4444).copy(alpha = pulseAlpha)
                                    reading.isBeep -> Color(0xFF22C55E).copy(alpha = pulseAlpha)
                                    mode != MeterMode.OFF -> Color(0xFFFBBF24)
                                    else -> Color(0xFF475569)
                                }
                            )
                    )
                    Text(
                        text = "ELEKTROPRO DMM-26",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMono,
                            letterSpacing = 0.8.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFDE68A)
                    )
                }
                Text(
                    text = "CAT III 600V • True RMS",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontFamily = JetBrainsMono),
                    color = Color.White.copy(alpha = 0.58f)
                )
            }

            // Backlit Recessed LCD Display (clickable to cycle range too)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = lcdColor,
                border = BorderStroke(3.dp, Color(0xFF0F1419)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCycleMode()
                    }
                    .testTag("dmm_lcd_screen")
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            LcdTag("AUTO", active = mode != MeterMode.OFF)
                            LcdTag("AC", active = mode == MeterMode.AC_V)
                            LcdTag("DC", active = mode == MeterMode.DC_V)
                            LcdTag("Ω", active = mode == MeterMode.OHM || mode == MeterMode.CONTINUITY)
                            if (isHeld) LcdTag("HOLD", active = true, warn = true)
                        }
                        if (reading.isBeep) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = "Süreklilik sesi aktif",
                                tint = LcdInk.copy(alpha = pulseAlpha),
                                modifier = Modifier.size(18.dp)
                            )
                        } else if (reading.isDanger) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = "Canlı hat tehlikesi",
                                tint = Color(0xFF991B1B).copy(alpha = pulseAlpha),
                                modifier = Modifier.size(18.dp)
                            )
                        } else if (mode == MeterMode.CONTINUITY) {
                            Text(
                                text = ")))",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                fontWeight = FontWeight.Bold,
                                color = LcdInk.copy(alpha = 0.7f)
                            )
                        }
                    }

                    Spacer(Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        AnimatedContent(
                            targetState = reading.display,
                            transitionSpec = { fadeIn(tween(90)) togetherWith fadeOut(tween(90)) },
                            label = "lcd_digits"
                        ) { digits ->
                            Text(
                                text = digits,
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontFamily = JetBrainsMono,
                                    fontSize = 36.sp,
                                    letterSpacing = 2.sp
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                color = if (reading.isDanger) Color(0xFF7F1D1D) else LcdInk,
                                maxLines = 1
                            )
                        }
                        if (reading.unit.isNotEmpty()) {
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = reading.unit,
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                                fontWeight = FontWeight.Bold,
                                color = LcdInk.copy(alpha = 0.85f),
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }
                    }

                    // Status strip inside LCD bottom
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = reading.statusText,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono, fontSize = 10.sp),
                            color = if (reading.isDanger) Color(0xFF7F1D1D) else LcdInk.copy(alpha = 0.82f),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (reading.polarityHint != null) {
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = reading.polarityHint,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF7C2D12),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Function Buttons Row: HOLD & SES + Mode cycle hint
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MeterFaceButton(
                    label = if (isHeld) "TUTULDU" else "HOLD",
                    active = isHeld,
                    icon = if (isHeld) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    activeColor = Color(0xFFF59E0B),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleHold()
                    },
                    modifier = Modifier.testTag("dmm_hold_button")
                )
                MeterFaceButton(
                    label = if (soundEnabled) "SES AÇIK" else "SESSİZ",
                    active = soundEnabled,
                    icon = if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                    activeColor = Color(0xFF10B981),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleSound()
                    },
                    modifier = Modifier.testTag("dmm_sound_button")
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "Kadrana dokun",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.55f)
                )
            }

            // Interactive Rotary Selector Dial + Range Labels
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Direct Range Buttons Row (48.dp touch target) for instant accurate selection
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MeterMode.entries.forEach { m ->
                        val selected = m == mode
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MeterYellow else Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) Color(0xFFFDE68A) else Color.White.copy(alpha = 0.16f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectMode(m)
                                }
                                .testTag("dmm_mode_${m.name.lowercase()}")
                        ) {
                            Column(
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(horizontal = 2.dp)
                            ) {
                                Text(
                                    text = m.shortLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (selected) MeterBodyDark else Color.White,
                                    maxLines = 1
                                )
                                Text(
                                    text = when (m) {
                                        MeterMode.OFF -> "Kapat"
                                        MeterMode.AC_V -> "AC"
                                        MeterMode.DC_V -> "DC"
                                        MeterMode.OHM -> "Direnç"
                                        MeterMode.CONTINUITY -> "Bip"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = if (selected) MeterBodyDark.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.6f),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.width(10.dp))

                // Rotating Physical Dial Knob (tap to cycle)
                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .clip(CircleShape)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCycleMode()
                        }
                        .testTag("dmm_rotary_dial"),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val r = size.minDimension / 2f - 4f

                        // Outer tick ring
                        MeterMode.entries.forEach { m ->
                            val rad = Math.toRadians((m.dialAngleDeg - 90f).toDouble())
                            val pOut = Offset(
                                c.x + (r * kotlin.math.cos(rad)).toFloat(),
                                c.y + (r * kotlin.math.sin(rad)).toFloat()
                            )
                            val pIn = Offset(
                                c.x + ((r - 6f) * kotlin.math.cos(rad)).toFloat(),
                                c.y + ((r - 6f) * kotlin.math.sin(rad)).toFloat()
                            )
                            drawLine(
                                color = if (m == mode) MeterYellow else Color.White.copy(alpha = 0.4f),
                                start = pIn,
                                end = pOut,
                                strokeWidth = if (m == mode) 5f else 2.5f,
                                cap = StrokeCap.Round
                            )
                        }

                        // Dial base recess
                        drawCircle(
                            color = Color(0xFF0F1419),
                            radius = r - 8f,
                            center = c
                        )
                        drawCircle(
                            color = Color(0xFF334155),
                            radius = r - 11f,
                            center = c,
                            style = Stroke(width = 2f)
                        )

                        // Rotating center ridge pointer
                        rotate(degrees = dialAngle, pivot = c) {
                            drawRoundRect(
                                color = Color(0xFF475569),
                                topLeft = Offset(c.x - 10f, c.y - (r - 12f)),
                                size = Size(20f, (r - 12f) * 2f),
                                cornerRadius = CornerRadius(10f, 10f)
                            )
                            // Yellow indicator arrow at top end
                            drawLine(
                                color = MeterYellow,
                                start = Offset(c.x, c.y - 6f),
                                end = Offset(c.x, c.y - (r - 15f)),
                                strokeWidth = 6f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
            }

            // Detailed Reading Explanation Strip
            if (reading.detailNote.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = (if (reading.isDanger || reading.isAbnormal) Color(0xFFEF4444) else Color(0xFF38BDF8)).copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = reading.detailNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (reading.isDanger) Color(0xFFFCA5A5) else if (reading.isAbnormal) Color(0xFFFDE68A) else Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // Bottom Banana Probe Jacks (Visual anchors matching Red/Black cables)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BananaJack("10A", Color(0xFF475569))
                BananaJack("COM (−)", JackBlack)
                BananaJack("V Ω )))", JackRed)
            }
        }
    }
}

@Composable
private fun LcdTag(text: String, active: Boolean, warn: Boolean = false) {
    if (!active) return
    Surface(
        shape = RoundedCornerShape(3.dp),
        color = if (warn) Color(0xFFB45309) else LcdInk.copy(alpha = 0.85f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontFamily = JetBrainsMono),
            fontWeight = FontWeight.Bold,
            color = if (warn) Color.White else LcdBacklightIdle,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
        )
    }
}

@Composable
private fun MeterFaceButton(
    label: String,
    active: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (active) activeColor.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, if (active) activeColor else Color.White.copy(alpha = 0.2f)),
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = if (active) activeColor else Color.White.copy(alpha = 0.7f), modifier = Modifier.size(14.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono, fontSize = 10.sp),
                fontWeight = FontWeight.Bold,
                color = if (active) Color.White else Color.White.copy(alpha = 0.72f)
            )
        }
    }
}

@Composable
private fun BananaJack(label: String, collarColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(collarColor),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF020617))
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontFamily = JetBrainsMono),
            color = Color.White.copy(alpha = 0.7f)
        )
    }
}
