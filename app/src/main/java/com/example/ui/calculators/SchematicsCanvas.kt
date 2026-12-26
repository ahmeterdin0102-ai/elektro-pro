package com.example.ui.calculators

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.DeepNavyBanner
import com.example.ui.theme.EmeraldTertiary
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.NeutralGround
import com.example.ui.theme.VoltageDanger
import com.example.ui.theme.VoltageWarning
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SwitchSchematicInteractive() {
    var selectedDiagram by rememberSaveable { mutableIntStateOf(0) }
    var switch1On by rememberSaveable { mutableStateOf(true) }
    var switch2On by rememberSaveable { mutableStateOf(false) }

    val titles = listOf("Adi Anahtar", "Komütatör", "Vaviyen", "Topraklı Priz")
    val textMeasurer = rememberTextMeasurer()

    val inf = rememberInfiniteTransition(label = "switch_flow")
    val flowPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "flow_phase"
    )
    val glowPulse by inf.animateFloat(
        initialValue = 0.86f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            titles.forEachIndexed { i, title ->
                val active = selectedDiagram == i
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("switch_schema_tab_$i"),
                    onClick = { selectedDiagram = i }
                ) {
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        val lamp1Lit = when (selectedDiagram) {
            0 -> switch1On
            1 -> switch1On
            2 -> switch1On != switch2On
            else -> true
        }
        val lamp2Lit = selectedDiagram == 1 && switch2On

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(255.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(DeepNavyBanner)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp)
            ) {
                val w = size.width
                val h = size.height
                val liveColor = Color(0xFFF59E0B)
                val deadColor = Color(0xFF475569)
                val neutralColor = Color(0xFF38BDF8)
                val groundColor = Color(0xFF22C55E)
                val stroke = 6f

                // Top & bottom supply busbars with terminal labels
                drawLine(liveColor, Offset(24f, 18f), Offset(w, 18f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawTerminalTag(textMeasurer, "L (FAZ)", Offset(0f, 4f), liveColor)

                drawLine(neutralColor, Offset(24f, h - 18f), Offset(w, h - 18f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawTerminalTag(textMeasurer, "N (NÖTR)", Offset(0f, h - 32f), neutralColor)

                when (selectedDiagram) {
                    0 -> { // Adi Anahtar (realistic rocker + glowing filament bulb + flowing dots)
                        val swCenter = Offset(w * 0.30f, h * 0.50f)
                        val lampCenter = Offset(w * 0.72f, h * 0.44f)
                        val topT = Offset(swCenter.x, swCenter.y - 26f)
                        val botT = Offset(swCenter.x, swCenter.y + 26f)

                        // L -> Switch
                        drawAnimatedWire(Offset(swCenter.x, 18f), topT, liveColor, true, flowPhase)
                        // Switch housing & moving rocker blade
                        drawWallSwitchBox(swCenter, isOn = switch1On, isDouble = false, textMeasurer = textMeasurer, label = "ANAHTAR")
                        drawLine(
                            color = if (switch1On) liveColor else Color.White,
                            start = topT,
                            end = if (switch1On) botT else Offset(swCenter.x + 24f, swCenter.y + 10f),
                            strokeWidth = 6f,
                            cap = StrokeCap.Round
                        )
                        drawCircle(Color(0xFFFDE68A), 6f, topT)
                        drawCircle(Color(0xFFFDE68A), 6f, botT)

                        // Switch -> Bulb
                        val retColor = if (lamp1Lit) liveColor else deadColor
                        val corner = Offset(lampCenter.x, botT.y)
                        drawAnimatedWire(botT, corner, retColor, lamp1Lit, flowPhase)
                        drawAnimatedWire(corner, Offset(lampCenter.x, lampCenter.y + 28f), retColor, lamp1Lit, flowPhase)

                        // Realistic Bulb
                        drawRealisticBulb(lampCenter, lamp1Lit, glowPulse)
                        drawTerminalTag(textMeasurer, if (lamp1Lit) "AÇIK • 230V" else "KAPALI", Offset(lampCenter.x - 36f, lampCenter.y - 62f), if (lamp1Lit) Color(0xFFFDE68A) else Color(0xFF94A3B8))

                        // Bulb -> N
                        drawAnimatedWire(
                            Offset(lampCenter.x + 14f, lampCenter.y + 28f),
                            Offset(lampCenter.x + 14f, h - 18f),
                            neutralColor,
                            lamp1Lit,
                            flowPhase
                        )
                    }

                    1 -> { // Komütatör (2 Lambalı bağımsız)
                        val swCenter = Offset(w * 0.25f, h * 0.52f)
                        val l1 = Offset(w * 0.58f, h * 0.42f)
                        val l2 = Offset(w * 0.82f, h * 0.42f)

                        drawAnimatedWire(Offset(swCenter.x, 18f), Offset(swCenter.x, swCenter.y - 30f), liveColor, true, flowPhase)
                        drawWallSwitchBox(swCenter, isOn = switch1On || switch2On, isDouble = true, textMeasurer = textMeasurer, label = "KOMÜTATÖR")

                        val p1Top = Offset(swCenter.x - 16f, swCenter.y - 26f)
                        val p2Top = Offset(swCenter.x + 16f, swCenter.y - 26f)
                        drawLine(liveColor, p1Top, p2Top, 4f)
                        drawCircle(Color(0xFFFDE68A), 5f, p1Top)
                        drawCircle(Color(0xFFFDE68A), 5f, p2Top)

                        val p1Bot = Offset(swCenter.x - 16f, swCenter.y + 20f)
                        val p2Bot = Offset(swCenter.x + 16f, swCenter.y + 34f)
                        drawLine(if (switch1On) liveColor else Color.White, p1Top, if (switch1On) p1Bot else Offset(p1Bot.x - 18f, p1Bot.y - 10f), 5f, StrokeCap.Round)
                        drawLine(if (switch2On) liveColor else Color.White, p2Top, if (switch2On) p2Bot else Offset(p2Bot.x + 18f, p2Bot.y - 10f), 5f, StrokeCap.Round)

                        drawAnimatedWire(p1Bot, Offset(l1.x - 8f, p1Bot.y), if (lamp1Lit) liveColor else deadColor, lamp1Lit, flowPhase)
                        drawAnimatedWire(Offset(l1.x - 8f, p1Bot.y), Offset(l1.x - 8f, l1.y + 26f), if (lamp1Lit) liveColor else deadColor, lamp1Lit, flowPhase)

                        drawAnimatedWire(p2Bot, Offset(l2.x - 8f, p2Bot.y), if (lamp2Lit) liveColor else deadColor, lamp2Lit, flowPhase)
                        drawAnimatedWire(Offset(l2.x - 8f, p2Bot.y), Offset(l2.x - 8f, l2.y + 26f), if (lamp2Lit) liveColor else deadColor, lamp2Lit, flowPhase)

                        drawRealisticBulb(l1, lamp1Lit, glowPulse)
                        drawRealisticBulb(l2, lamp2Lit, glowPulse)
                        drawTerminalTag(textMeasurer, "L1", Offset(l1.x - 8f, l1.y - 54f), Color.White)
                        drawTerminalTag(textMeasurer, "L2", Offset(l2.x - 8f, l2.y - 54f), Color.White)

                        drawAnimatedWire(Offset(l1.x + 12f, l1.y + 26f), Offset(l1.x + 12f, h - 18f), neutralColor, lamp1Lit, flowPhase)
                        drawAnimatedWire(Offset(l2.x + 12f, l2.y + 26f), Offset(l2.x + 12f, h - 18f), neutralColor, lamp2Lit, flowPhase)
                    }

                    2 -> { // Vaviyen (2 noktalı merdiven)
                        val sw1 = Offset(w * 0.22f, h * 0.50f)
                        val sw2 = Offset(w * 0.54f, h * 0.50f)
                        val lampC = Offset(w * 0.82f, h * 0.46f)
                        val topY = h * 0.36f
                        val botY = h * 0.64f

                        drawWallSwitchBox(sw1, isOn = switch1On, isDouble = false, textMeasurer = textMeasurer, label = "VAVİYEN 1")
                        drawWallSwitchBox(sw2, isOn = switch2On, isDouble = false, textMeasurer = textMeasurer, label = "VAVİYEN 2")

                        val s1C = Offset(sw1.x - 24f, sw1.y)
                        val s1Top = Offset(sw1.x + 22f, topY)
                        val s1Bot = Offset(sw1.x + 22f, botY)
                        val s2Top = Offset(sw2.x - 22f, topY)
                        val s2Bot = Offset(sw2.x - 22f, botY)
                        val s2C = Offset(sw2.x + 24f, sw2.y)

                        drawAnimatedWire(Offset(s1C.x, 18f), s1C, liveColor, true, flowPhase)
                        val topLive = !switch1On
                        drawAnimatedWire(s1Top, s2Top, if (topLive) liveColor else deadColor, topLive, flowPhase)
                        drawAnimatedWire(s1Bot, s2Bot, if (!topLive) liveColor else deadColor, !topLive, flowPhase)

                        // Blades
                        drawLine(liveColor, s1C, if (topLive) s1Top else s1Bot, 6f, StrokeCap.Round)
                        drawLine(if (lamp1Lit) liveColor else Color.White, s2C, if (!switch2On) s2Top else s2Bot, 6f, StrokeCap.Round)
                        listOf(s1C, s1Top, s1Bot, s2Top, s2Bot, s2C).forEach {
                            drawCircle(Color(0xFFFDE68A), 5.5f, it)
                        }

                        drawAnimatedWire(s2C, Offset(lampC.x - 8f, lampC.y + 24f), if (lamp1Lit) liveColor else deadColor, lamp1Lit, flowPhase)
                        drawRealisticBulb(lampC, lamp1Lit, glowPulse)
                        drawAnimatedWire(Offset(lampC.x + 12f, lampC.y + 24f), Offset(lampC.x + 12f, h - 18f), neutralColor, lamp1Lit, flowPhase)
                    }

                    else -> { // Realistic Topraklı Schuko Priz
                        val cy = h * 0.50f
                        val cx = w * 0.50f
                        // PE busbar across center
                        drawLine(groundColor, Offset(24f, cy), Offset(w, cy), 5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)))
                        drawTerminalTag(textMeasurer, "PE (TOPRAK)", Offset(0f, cy - 22f), groundColor)

                        // Outer realistic wall faceplate
                        drawRoundRect(
                            color = Color(0xFFE2E8F0),
                            topLeft = Offset(cx - 72f, cy - 68f),
                            size = Size(144f, 136f),
                            cornerRadius = CornerRadius(24f, 24f)
                        )
                        drawRoundRect(
                            color = Color(0xFF94A3B8),
                            topLeft = Offset(cx - 72f, cy - 68f),
                            size = Size(144f, 136f),
                            cornerRadius = CornerRadius(24f, 24f),
                            style = Stroke(3f)
                        )
                        // Recessed inner circular well
                        drawCircle(Color(0xFFCBD5E1), radius = 50f, center = Offset(cx, cy))
                        drawCircle(Color(0xFF64748B), radius = 50f, center = Offset(cx, cy), style = Stroke(2.5f))

                        // Metallic brass earth clips (top & bottom)
                        drawRoundRect(Color(0xFFA3E635), Offset(cx - 10f, cy - 52f), Size(20f, 14f), CornerRadius(4f, 4f))
                        drawRoundRect(Color(0xFFA3E635), Offset(cx - 10f, cy + 38f), Size(20f, 14f), CornerRadius(4f, 4f))
                        drawLine(groundColor, Offset(cx - 60f, cy), Offset(cx, cy - 45f), 4f)
                        drawLine(groundColor, Offset(cx, cy + 45f), Offset(cx + 60f, cy), 4f)

                        // L & N animated supply wires into brass sleeves
                        drawAnimatedWire(Offset(cx - 24f, 18f), Offset(cx - 24f, cy - 6f), liveColor, true, flowPhase)
                        drawAnimatedWire(Offset(cx + 24f, h - 18f), Offset(cx + 24f, cy + 6f), neutralColor, true, flowPhase)

                        // Socket pin holes with copper rings
                        drawCircle(Color(0xFFD97706), radius = 12f, center = Offset(cx - 24f, cy))
                        drawCircle(Color(0xFF0F172A), radius = 7f, center = Offset(cx - 24f, cy))
                        drawCircle(Color(0xFF2563EB), radius = 12f, center = Offset(cx + 24f, cy))
                        drawCircle(Color(0xFF0F172A), radius = 7f, center = Offset(cx + 24f, cy))

                        drawTerminalTag(textMeasurer, "230 V~ • 16 A • IP20 / IP44+", Offset(cx + 82f, cy - 10f), Color(0xFF34D399))
                        drawTerminalTag(textMeasurer, "L (Kahve)", Offset(cx - 115f, 26f), liveColor)
                        drawTerminalTag(textMeasurer, "N (Mavi)", Offset(cx + 34f, h - 38f), neutralColor)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LegendDot("L", AmberSecondary)
                LegendDot("N", Color(0xFF38BDF8))
                if (selectedDiagram == 3) LegendDot("PE", NeutralGround)
            }
        }

        if (selectedDiagram != 3) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { switch1On = !switch1On },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (switch1On) AmberSecondary else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (switch1On) Color.White else MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("switch_toggle_1")
                ) {
                    Text(if (selectedDiagram == 2) "Anahtar 1: ${if (switch1On) "B" else "A"}" else "Anahtar 1: ${if (switch1On) "AÇIK" else "KAPALI"}")
                }
                if (selectedDiagram == 1 || selectedDiagram == 2) {
                    Button(
                        onClick = { switch2On = !switch2On },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (switch2On) EmeraldTertiary else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (switch2On) Color.White else MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("switch_toggle_2")
                    ) {
                        Text(if (selectedDiagram == 2) "Anahtar 2: ${if (switch2On) "B" else "A"}" else "Anahtar 2: ${if (switch2On) "AÇIK" else "KAPALI"}")
                    }
                }
            }
        }

        Text(
            text = when (selectedDiagram) {
                0 -> "Adi Anahtar: Tek bir lamba grubunu tek noktadan açıp kapatır. Faz (L) her zaman anahtardan geçirilmeli, Nötr (N) doğrudan lambaya bağlanmalıdır."
                1 -> "Komütatör: İki ayrı lamba grubunu tek kasadan bağımsız kontrol eder. Ortak faz girişinden iki ayrı dönüş ucu çıkar."
                2 -> "Vaviyen (Merdiven): Bir lambayı iki farklı noktadan (koridor başı/sonu) kontrol etmek için 2 vaviyen anahtar ve 2 taşıyıcı iletken kullanılır."
                else -> "Topraklı Priz (Schuko): Sol/Sağ terminallere Faz (L-Kahve) ve Nötr (N-Mavi), orta tırnaklara mutlaka Koruma Toprağı (PE-Sarı/Yeşil) bağlanır."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun MotorSchematicInteractive() {
    var mode by rememberSaveable { mutableIntStateOf(0) } // 0=Mühürleme, 1=İleri-Geri, 2=Yıldız-Üçgen
    var motorState by rememberSaveable { mutableIntStateOf(0) } // 0=STOP, 1=RUN/FWD/Y, 2=REV/Δ
    var autoTimerRunning by remember { mutableStateOf(false) }
    var timerSec by remember { mutableIntStateOf(0) }

    val textMeasurer = rememberTextMeasurer()

    // Automatic Star -> Delta timer countdown simulation
    LaunchedEffect(autoTimerRunning) {
        if (autoTimerRunning) {
            motorState = 1
            for (s in 4 downTo 1) {
                timerSec = s
                delay(1000)
            }
            timerSec = 0
            motorState = 2
            autoTimerRunning = false
        }
    }

    // Smooth real-time rotor angle driven by frame clock (accelerates smoothly!)
    var rotorAngle by remember { mutableFloatStateOf(0f) }
    val targetSpeedDegPerSec = when {
        motorState == 0 -> 0f
        mode == 1 && motorState == 2 -> -260f // Counter-clockwise (Geri)
        mode == 2 && motorState == 1 -> 140f  // Star ramp-up speed
        mode == 2 && motorState == 2 -> 380f  // Delta full speed
        else -> 260f
    }
    val currentSpeed by animateFloatAsState(
        targetValue = targetSpeedDegPerSec,
        animationSpec = tween(durationMillis = 700),
        label = "motor_speed"
    )
    LaunchedEffect(Unit) {
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    val dt = (ns - lastNs) / 1_000_000_000f
                    rotorAngle = (rotorAngle + currentSpeed * dt) % 360f
                }
                lastNs = ns
            }
        }
    }

    val inf = rememberInfiniteTransition(label = "motor_flow")
    val flowPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing)),
        label = "motor_flow_phase"
    )

    val modes = listOf("Mühürleme", "İleri-Geri", "Yıldız-Üçgen")
    val stateLabel = when {
        motorState == 0 -> "DURUYOR • 0 RPM"
        mode == 0 -> "ÇALIŞIYOR • KM Mühürlü"
        mode == 1 && motorState == 1 -> "İLERİ (SAĞ) • K1 Aktif, K2 Kilitli"
        mode == 1 && motorState == 2 -> "GERİ (SOL) • K2 Aktif, K1 Kilitli"
        mode == 2 && motorState == 1 && autoTimerRunning -> "YILDIZ KALKIŞ (Y) • ${timerSec}s → Δ"
        mode == 2 && motorState == 1 -> "YILDIZ (Y) • ~%33 Kalkış Akımı"
        else -> "ÜÇGEN (Δ) • %100 Tam Güç"
    }
    val stateColor = when {
        motorState == 0 -> VoltageDanger
        mode == 2 && motorState == 1 -> VoltageWarning
        else -> EmeraldTertiary
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            modes.forEachIndexed { idx, label ->
                val active = mode == idx
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("motor_schema_tab_$idx"),
                    onClick = {
                        autoTimerRunning = false
                        timerSec = 0
                        mode = idx
                        motorState = 0
                    }
                ) {
                    Box(modifier = Modifier.height(48.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(275.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(DeepNavyBanner)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp)
            ) {
                val w = size.width
                val h = size.height
                val lColors = listOf(Color(0xFFD97706), Color(0xFF94A3B8), Color(0xFFA78BFA))
                val xs = listOf(w * 0.19f, w * 0.30f, w * 0.41f)

                // L1, L2, L3 bus labels
                listOf("L1", "L2", "L3").forEachIndexed { i, lbl ->
                    drawTerminalTag(textMeasurer, lbl, Offset(xs[i] - 9f, 2f), lColors[i])
                    drawAnimatedWire(Offset(xs[i], 22f), Offset(xs[i], h * 0.28f), lColors[i], motorState > 0, flowPhase)
                }

                // Realistic Contactor Block with Mechanical Plunger Animation
                val cTop = h * 0.28f
                val cH = h * 0.24f
                val contactorTitle = when (mode) {
                    0 -> "KM + TERMİK"
                    1 -> if (motorState == 2) "K2 (GERİ)" else "K1 (İLERİ)"
                    else -> if (motorState == 1) "KM + K-YILDIZ" else if (motorState == 2) "KM + K-ÜÇGEN" else "KM / KY / KΔ"
                }
                drawRoundRect(
                    color = Color(0xFF1E293B),
                    topLeft = Offset(w * 0.11f, cTop),
                    size = Size(w * 0.38f, cH),
                    cornerRadius = CornerRadius(12f, 12f)
                )
                drawRoundRect(
                    color = if (motorState > 0) stateColor else Color(0xFF64748B),
                    topLeft = Offset(w * 0.11f, cTop),
                    size = Size(w * 0.38f, cH),
                    cornerRadius = CornerRadius(12f, 12f),
                    style = Stroke(width = 3f)
                )
                // Moving contact blades inside contactor
                xs.forEachIndexed { idx, x ->
                    val yStart = cTop + 10f
                    val yEnd = cTop + cH - 10f
                    if (motorState > 0) {
                        // Closed blade + energized phase swap visualization on Reverse
                        val targetX = if (mode == 1 && motorState == 2 && idx != 1) {
                            if (idx == 0) xs[2] else xs[0]
                        } else x
                        drawLine(stateColor, Offset(x, yStart), Offset(targetX, yEnd), 5f, StrokeCap.Round)
                    } else {
                        // Open angled blade
                        drawLine(Color(0xFF94A3B8), Offset(x, yStart), Offset(x + 12f, yEnd - 8f), 4f, StrokeCap.Round)
                    }
                    drawCircle(Color.White, 4f, Offset(x, yStart))
                    drawCircle(Color.White, 4f, Offset(x, yEnd))
                }
                drawTerminalTag(textMeasurer, contactorTitle, Offset(w * 0.11f + 6f, cTop - 18f), stateColor)

                // Contactor -> Motor power leads (animated electrons!)
                xs.forEachIndexed { i, x ->
                    drawAnimatedWire(
                        Offset(x, cTop + cH),
                        Offset(x, h * 0.62f),
                        if (motorState > 0) stateColor else Color(0xFF475569),
                        motorState > 0,
                        flowPhase
                    )
                }

                // REALISTIC 3-Phase Finned Cast-Iron Induction Motor with Spinning Fan Blades!
                val mCenter = Offset(w * 0.30f, h * 0.78f)
                val outerR = 46f
                // Cooling fins around stator housing
                for (i in 0 until 16) {
                    val a = i * (360.0 / 16.0)
                    val rad = Math.toRadians(a)
                    val p1 = Offset(mCenter.x + ((outerR - 2f) * cos(rad)).toFloat(), mCenter.y + ((outerR - 2f) * sin(rad)).toFloat())
                    val p2 = Offset(mCenter.x + ((outerR + 8f) * cos(rad)).toFloat(), mCenter.y + ((outerR + 8f) * sin(rad)).toFloat())
                    drawLine(Color(0xFF64748B), p1, p2, strokeWidth = 4f, cap = StrokeCap.Round)
                }
                // Motor frame body
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFF334155), Color(0xFF0F172A)), center = mCenter, radius = outerR),
                    radius = outerR,
                    center = mCenter
                )
                drawCircle(
                    color = if (motorState > 0) stateColor else Color(0xFF64748B),
                    radius = outerR,
                    center = mCenter,
                    style = Stroke(width = 3.5f)
                )

                // Spinning Fan / Impeller Blades inside Motor Shroud
                rotate(degrees = rotorAngle, pivot = mCenter) {
                    val bladeColor = if (motorState > 0) stateColor else Color(0xFF94A3B8)
                    for (b in 0 until 6) {
                        rotate(degrees = b * 60f, pivot = mCenter) {
                            drawRoundRect(
                                color = bladeColor.copy(alpha = if (motorState > 0) 0.9f else 0.55f),
                                topLeft = Offset(mCenter.x - 5f, mCenter.y - (outerR - 10f)),
                                size = Size(10f, outerR - 18f),
                                cornerRadius = CornerRadius(5f, 5f)
                            )
                        }
                    }
                    // Center steel rotor shaft
                    drawCircle(Color(0xFFE2E8F0), radius = 10f, center = mCenter)
                    drawCircle(Color(0xFF0F172A), radius = 4f, center = mCenter)
                }

                // Direction Arrow around motor when spinning
                if (motorState > 0) {
                    val dirLabel = if (mode == 1 && motorState == 2) "↺ SOL" else "↻ SAĞ"
                    drawTerminalTag(textMeasurer, dirLabel, Offset(mCenter.x - 22f, h - 18f), stateColor)
                }

                // Right Side: Realistic 6-Terminal Motor Klemens Plate (U1 V1 W1 / W2 U2 V2)
                val kX = w * 0.56f
                val kW = w * 0.41f
                val kY = h * 0.28f
                val kH = h * 0.56f
                drawRoundRect(Color(0xFF1E293B), Offset(kX, kY), Size(kW, kH), CornerRadius(14f, 14f))
                drawRoundRect(Color(0xFF475569), Offset(kX, kY), Size(kW, kH), CornerRadius(14f, 14f), style = Stroke(2f))
                drawTerminalTag(textMeasurer, "MOTOR KLEMENSİ", Offset(kX + 10f, kY + 8f), Color(0xFF38BDF8))

                val c1 = kX + kW * 0.20f
                val c2 = kX + kW * 0.50f
                val c3 = kX + kW * 0.80f
                val topRowY = kY + kH * 0.38f
                val botRowY = kY + kH * 0.72f

                // Brass bridges for Star (Y) or Delta (Δ)
                if (mode == 2 && motorState == 1) {
                    // Horizontal Star bridge across W2-U2-V2
                    drawLine(VoltageWarning, Offset(c1, botRowY), Offset(c3, botRowY), strokeWidth = 10f, cap = StrokeCap.Round)
                    drawTerminalTag(textMeasurer, "YILDIZ (Y) KÖPRÜ", Offset(kX + 12f, kY + kH - 22f), VoltageWarning)
                } else if (mode == 2 && motorState == 2) {
                    // 3 Vertical Delta bridges
                    listOf(c1, c2, c3).forEach { cx ->
                        drawLine(EmeraldTertiary, Offset(cx, topRowY), Offset(cx, botRowY), strokeWidth = 10f, cap = StrokeCap.Round)
                    }
                    drawTerminalTag(textMeasurer, "ÜÇGEN (Δ) KÖPRÜ", Offset(kX + 12f, kY + kH - 22f), EmeraldTertiary)
                } else {
                    // Normal winding lines
                    listOf(c1, c2, c3).forEach { cx ->
                        drawLine(Color(0xFF475569), Offset(cx, topRowY), Offset(cx, botRowY), strokeWidth = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
                    }
                    val statusSub = when {
                        motorState == 0 -> "Enerji Yok"
                        mode == 1 && motorState == 2 -> "L1↔L3 Ters"
                        else -> "K1/KM Aktif"
                    }
                    drawTerminalTag(textMeasurer, statusSub, Offset(kX + 12f, kY + kH - 22f), stateColor)
                }

                // 6 Brass Studs
                listOf(
                    "U1" to Offset(c1, topRowY), "V1" to Offset(c2, topRowY), "W1" to Offset(c3, topRowY),
                    "W2" to Offset(c1, botRowY), "U2" to Offset(c2, botRowY), "V2" to Offset(c3, botRowY)
                ).forEach { (lbl, pt) ->
                    drawCircle(Color(0xFFB45309), 11f, pt)
                    drawCircle(Color(0xFFFDE68A), 6f, pt)
                    drawTerminalTag(
                        textMeasurer,
                        lbl,
                        Offset(pt.x - 8f, if (pt.y == topRowY) pt.y - 26f else pt.y + 13f),
                        Color.White.copy(alpha = 0.85f)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = stateColor.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, stateColor.copy(alpha = 0.5f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
            ) {
                Text(
                    text = stateLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                    fontWeight = FontWeight.Bold,
                    color = stateColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        // Control Buttons Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    autoTimerRunning = false
                    timerSec = 0
                    motorState = 0
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("motor_stop_button")
            ) {
                Icon(Icons.Rounded.Stop, contentDescription = null, tint = VoltageDanger, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("STOP", color = VoltageDanger, maxLines = 1)
            }
            Button(
                onClick = {
                    autoTimerRunning = false
                    motorState = 1
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldTertiary),
                modifier = Modifier
                    .weight(1f)
                    .testTag("motor_start_button")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(2.dp))
                Text(
                    when (mode) {
                        0 -> "START"
                        1 -> "İLERİ"
                        else -> "YILDIZ (Y)"
                    },
                    maxLines = 1
                )
            }
            if (mode > 0) {
                Button(
                    onClick = {
                        autoTimerRunning = false
                        motorState = 2
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AmberSecondary),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("motor_alt_button")
                ) {
                    Text(if (mode == 1) "GERİ" else "ÜÇGEN (Δ)", maxLines = 1)
                }
            }
        }

        if (mode == 2) {
            OutlinedButton(
                onClick = { autoTimerRunning = true },
                enabled = !autoTimerRunning,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("motor_auto_yd_button")
            ) {
                Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    if (autoTimerRunning) "Otomatik Geçiş Aktif (${timerSec} sn kaldı)..." else "Otomatik Yıldız → Üçgen Kalkış (4 sn Zaman Rölesi)",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Text(
            text = when (mode) {
                0 -> "Mühürleme Devresi: Start butonuna paralel bağlanan kontaktör açık kontağı (13-14 NO), el çekilince bobini enerjili tutar. Termik röle (95-96 NC) aşırı akımda devreyi keser."
                1 -> "İleri-Geri Kumanda: L1 ve L3 fazlarının yeri değiştirilerek dönüş yönü tersine çevrilir. K1/K2 çapraz NC kilitlemesi kısa devreyi önler."
                else -> "Yıldız-Üçgen Yol Verme: 4 kW üzeri motorlarda kalkış akımını 1/3'e indirmek için önce Yıldız (W2-U2-V2 köprü), süre sonunda Üçgen (U1-W2, V1-U2, W1-V2) çalışmaya geçilir."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun DrawScope.drawAnimatedWire(
    start: Offset,
    end: Offset,
    color: Color,
    isActive: Boolean,
    phase: Float
) {
    drawLine(color = color.copy(alpha = if (isActive) 0.9f else 0.55f), start = start, end = end, strokeWidth = 5.5f, cap = StrokeCap.Round)
    if (isActive) {
        val totalDots = 3
        for (i in 0 until totalDots) {
            val t = ((phase + i.toFloat() / totalDots) % 1f)
            val dx = start.x + (end.x - start.x) * t
            val dy = start.y + (end.y - start.y) * t
            drawCircle(Color.White.copy(alpha = 0.92f), radius = 4f, center = Offset(dx, dy))
        }
    }
}

private fun DrawScope.drawRealisticBulb(
    center: Offset,
    isLit: Boolean,
    glowPulse: Float
) {
    if (isLit) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFDE68A).copy(alpha = 0.55f * glowPulse), Color(0xFFF59E0B).copy(alpha = 0.16f), Color.Transparent),
                center = center,
                radius = 56f * glowPulse
            ),
            radius = 56f * glowPulse,
            center = center
        )
    }
    // Screw metallic base
    drawRoundRect(
        color = Color(0xFF94A3B8),
        topLeft = Offset(center.x - 10f, center.y + 18f),
        size = Size(20f, 14f),
        cornerRadius = CornerRadius(4f, 4f)
    )
    // Glass globe
    drawCircle(
        color = if (isLit) Color(0xFFFEF08A) else Color(0xFF1E293B),
        radius = 22f,
        center = center
    )
    drawCircle(
        color = if (isLit) Color(0xFFF59E0B) else Color.White.copy(alpha = 0.65f),
        radius = 22f,
        center = center,
        style = Stroke(2.5f)
    )
    // Filament inside bulb
    val filCol = if (isLit) Color(0xFFD97706) else Color.White.copy(alpha = 0.45f)
    val path = Path().apply {
        moveTo(center.x - 7f, center.y + 16f)
        lineTo(center.x - 7f, center.y)
        lineTo(center.x - 3f, center.y - 6f)
        lineTo(center.x, center.y)
        lineTo(center.x + 3f, center.y - 6f)
        lineTo(center.x + 7f, center.y)
        lineTo(center.x + 7f, center.y + 16f)
    }
    drawPath(path, filCol, style = Stroke(2.5f, cap = StrokeCap.Round))
}

private fun DrawScope.drawWallSwitchBox(
    center: Offset,
    isOn: Boolean,
    isDouble: Boolean,
    textMeasurer: TextMeasurer,
    label: String
) {
    val wBox = if (isDouble) 86f else 68f
    val hBox = 76f
    drawRoundRect(
        color = Color(0xFF1E293B),
        topLeft = Offset(center.x - wBox / 2f, center.y - hBox / 2f),
        size = Size(wBox, hBox),
        cornerRadius = CornerRadius(12f, 12f)
    )
    drawRoundRect(
        color = if (isOn) Color(0xFFF59E0B).copy(alpha = 0.8f) else Color.White.copy(alpha = 0.35f),
        topLeft = Offset(center.x - wBox / 2f, center.y - hBox / 2f),
        size = Size(wBox, hBox),
        cornerRadius = CornerRadius(12f, 12f),
        style = Stroke(2.5f)
    )
    drawTerminalTag(textMeasurer, label, Offset(center.x - wBox / 2f, center.y + hBox / 2f + 4f), Color.White.copy(alpha = 0.72f))
}

private fun DrawScope.drawTerminalTag(
    textMeasurer: TextMeasurer,
    text: String,
    topLeft: Offset,
    color: Color
) {
    val layout = textMeasurer.measure(
        text,
        TextStyle(color = color, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = JetBrainsMono)
    )
    drawText(layout, topLeft = topLeft)
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = Color.White)
    }
}
