package com.example.ui.calculators

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cable
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.SectionCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.DeepNavyBanner
import com.example.ui.theme.EmeraldTertiary
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.VoltageDanger
import com.example.ui.theme.VoltageWarning
import kotlin.math.hypot

@Composable
fun WiringLabInteractive() {
    var scenarioIdx by rememberSaveable { mutableIntStateOf(0) }
    val scenario = WiringLabRepository.scenarios[scenarioIdx]
    val haptics = LocalHapticFeedback.current
    val textMeasurer = rememberTextMeasurer()

    val userWires = remember(scenario.id) { mutableStateListOf<WirePair>() }
    var selectedNodeId by remember(scenario.id) { mutableStateOf<String?>(null) }
    var validation by remember(scenario.id) { mutableStateOf<WiringValidationResult?>(null) }
    var showHints by remember(scenario.id) { mutableStateOf(false) }

    val inf = rememberInfiniteTransition(label = "wiring_lab_anim")
    val flowPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing)),
        label = "wire_flow"
    )
    val pulse by inf.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(520, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "wire_pulse"
    )
    val spinDeg by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing)),
        label = "lab_motor_spin"
    )

    val allPassed = validation?.isAllCorrect == true

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Scenario Picker Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            WiringLabRepository.scenarios.forEachIndexed { idx, s ->
                FilterChip(
                    selected = scenarioIdx == idx,
                    onClick = { scenarioIdx = idx },
                    label = { Text(s.shortTitle, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldTertiary,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("wiring_lab_tab_$idx")
                )
            }
        }

        SectionCard {
            SectionHeader(
                title = scenario.fullTitle,
                subtitle = scenario.goal,
                icon = Icons.Rounded.Cable,
                accentColor = if (allPassed) EmeraldTertiary else MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(10.dp))

            // Instruction hint bar
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (selectedNodeId != null) {
                        val selCode = scenario.nodes.firstOrNull { it.id == selectedNodeId }?.code ?: ""
                        "Seçili uç: $selCode • Bağlamak (veya sökmek) için ikinci terminale dokunun."
                    } else {
                        "İki terminale sırayla dokunarak kablo bağlayın. Aynı çifte tekrar dokunursanız kablo sökülür."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }
            Spacer(Modifier.height(8.dp))

            // Interactive Wiring Canvas
            val density = LocalDensity.current
            val hitRadiusPx = with(density) { 30.dp.toPx() }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(295.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(DeepNavyBanner)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("wiring_lab_canvas")
                        .pointerInput(scenario.id) {
                            detectTapGestures { tap ->
                                val w = size.width.toFloat()
                                val h = size.height.toFloat()
                                val hit = scenario.nodes
                                    .map { n -> n to hypot(tap.x - n.nx * w, tap.y - n.ny * h) }
                                    .filter { it.second <= hitRadiusPx }
                                    .minByOrNull { it.second }
                                    ?.first

                                if (hit == null) {
                                    selectedNodeId = null
                                    return@detectTapGestures
                                }

                                val currentSel = selectedNodeId
                                if (currentSel == null) {
                                    selectedNodeId = hit.id
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                } else if (currentSel == hit.id) {
                                    selectedNodeId = null
                                } else {
                                    val pair = WirePair(currentSel, hit.id).normalized()
                                    if (userWires.any { it.normalized() == pair }) {
                                        userWires.removeAll { it.normalized() == pair }
                                    } else {
                                        userWires.add(pair)
                                    }
                                    selectedNodeId = null
                                    validation = null
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                            }
                        }
                ) {
                    val w = size.width
                    val h = size.height

                    // Subtle grid
                    val step = 28.dp.toPx()
                    var gx = step
                    while (gx < w) {
                        drawLine(Color.White.copy(alpha = 0.04f), Offset(gx, 0f), Offset(gx, h), 1f)
                        gx += step
                    }
                    var gy = step
                    while (gy < h) {
                        drawLine(Color.White.copy(alpha = 0.04f), Offset(0f, gy), Offset(w, gy), 1f)
                        gy += step
                    }

                    // Draw Device Boxes
                    scenario.boxes.forEach { box ->
                        val bw = box.nw * w
                        val bh = box.nh * h
                        val tl = Offset(box.nx * w - bw / 2f, box.ny * h - bh / 2f)
                        val acc = Color(box.accentHex)
                        drawRoundRect(acc.copy(alpha = 0.11f), tl, Size(bw, bh), CornerRadius(14f, 14f))
                        drawRoundRect(acc.copy(alpha = 0.55f), tl, Size(bw, bh), CornerRadius(14f, 14f), style = Stroke(2f))
                        val tLayout = textMeasurer.measure(
                            box.label,
                            TextStyle(color = acc, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = JetBrainsMono)
                        )
                        val sLayout = textMeasurer.measure(
                            box.subLabel,
                            TextStyle(color = Color.White.copy(alpha = 0.65f), fontSize = 9.sp)
                        )
                        drawText(tLayout, topLeft = Offset(tl.x + 8f, tl.y + 6f))
                        drawText(sLayout, topLeft = Offset(tl.x + 8f, tl.y + 20f))
                    }

                    val nodeMap = scenario.nodes.associateBy { it.id }

                    // Draw Hint Dashed Wires when enabled
                    if (showHints) {
                        scenario.requiredWires.forEach { req ->
                            val norm = req.normalized()
                            if (userWires.none { it.normalized() == norm }) {
                                val a = nodeMap[norm.a] ?: return@forEach
                                val b = nodeMap[norm.b] ?: return@forEach
                                drawLine(
                                    color = Color(0xFFFBBF24).copy(alpha = 0.72f),
                                    start = Offset(a.nx * w, a.ny * h),
                                    end = Offset(b.nx * w, b.ny * h),
                                    strokeWidth = 4f,
                                    cap = StrokeCap.Round,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                                )
                            }
                        }
                    }

                    // Draw User Connected Wires with Validation Color & Animation
                    val vResult = validation
                    userWires.forEach { wp ->
                        val norm = wp.normalized()
                        val a = nodeMap[norm.a] ?: return@forEach
                        val b = nodeMap[norm.b] ?: return@forEach
                        val pA = Offset(a.nx * w, a.ny * h)
                        val pB = Offset(b.nx * w, b.ny * h)
                        val mid = Offset((pA.x + pB.x) / 2f, (pA.y + pB.y) / 2f)
                        val curveOffset = if (kotlin.math.abs(pA.x - pB.x) > 40f) 24f else -24f
                        val ctrl = Offset(mid.x, mid.y + curveOffset)

                        val isRight = vResult?.correctWires?.contains(norm) == true
                        val isWrong = vResult?.wrongWires?.containsKey(norm) == true
                        val wireColor = when {
                            isRight -> Color(0xFF22C55E)
                            isWrong -> Color(0xFFEF4444).copy(alpha = 0.55f + 0.45f * pulse)
                            else -> Color(0xFF38BDF8)
                        }

                        val path = Path().apply {
                            moveTo(pA.x, pA.y)
                            quadraticTo(ctrl.x, ctrl.y, pB.x, pB.y)
                        }
                        drawPath(path, Color.Black.copy(alpha = 0.35f), style = Stroke(width = 8f, cap = StrokeCap.Round))
                        drawPath(path, wireColor, style = Stroke(width = 5.5f, cap = StrokeCap.Round))

                        // Animated electrons on verified correct wires
                        if (isRight) {
                            for (i in 0..2) {
                                val t = (flowPhase + i / 3f) % 1f
                                val inv = 1f - t
                                val ex = inv * inv * pA.x + 2 * inv * t * ctrl.x + t * t * pB.x
                                val ey = inv * inv * pA.y + 2 * inv * t * ctrl.y + t * t * pB.y
                                drawCircle(Color.White, radius = 3.8f, center = Offset(ex, ey))
                            }
                        }

                        // Flashing Red X on wrong wires
                        if (isWrong) {
                            val mx = 0.25f * pA.x + 0.5f * ctrl.x + 0.25f * pB.x
                            val my = 0.25f * pA.y + 0.5f * ctrl.y + 0.25f * pB.y
                            drawCircle(Color(0xFFEF4444), 11f, Offset(mx, my))
                            drawLine(Color.White, Offset(mx - 5f, my - 5f), Offset(mx + 5f, my + 5f), 3f, StrokeCap.Round)
                            drawLine(Color.White, Offset(mx + 5f, my - 5f), Offset(mx - 5f, my + 5f), 3f, StrokeCap.Round)
                        }
                    }

                    // Draw Terminals
                    scenario.nodes.forEach { n ->
                        val c = Offset(n.nx * w, n.ny * h)
                        val isSelected = selectedNodeId == n.id
                        val nCol = Color(n.colorHex)

                        if (isSelected) {
                            drawCircle(Color(0xFFFBBF24).copy(alpha = pulse), 22.dp.toPx(), c, style = Stroke(3.5f))
                        }

                        drawCircle(Color(0xFF0B1120), 14.dp.toPx(), c)
                        drawCircle(if (isSelected) Color(0xFFFBBF24) else nCol, 14.dp.toPx(), c, style = Stroke(3.5f))
                        drawCircle(Color(0xFFE2E8F0), 5.dp.toPx(), c)

                        val lblLayout = textMeasurer.measure(
                            n.code,
                            TextStyle(color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, fontFamily = JetBrainsMono)
                        )
                        val pillW = lblLayout.size.width + 10f
                        val pillH = lblLayout.size.height + 4f
                        val ly = if (n.ny > 0.72f) c.y - 30.dp.toPx() else c.y + 17.dp.toPx()
                        drawRoundRect(
                            color = Color(0xFF0F172A).copy(alpha = 0.92f),
                            topLeft = Offset(c.x - pillW / 2f, ly - 2f),
                            size = Size(pillW, pillH),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                        drawText(lblLayout, topLeft = Offset(c.x - lblLayout.size.width / 2f, ly))
                    }

                    // Animated Mini Result Indicator (Spinning Motor / Lit Bulb) when all correct!
                    if (allPassed) {
                        val badgeCenter = Offset(w - 34.dp.toPx(), 34.dp.toPx())
                        if (scenario.resultType.startsWith("MOTOR")) {
                            drawCircle(Color(0xFF064E3B), 22.dp.toPx(), badgeCenter)
                            drawCircle(Color(0xFF22C55E), 22.dp.toPx(), badgeCenter, style = Stroke(3f))
                            rotate(degrees = spinDeg, pivot = badgeCenter) {
                                for (b in 0..3) {
                                    rotate(degrees = b * 90f, pivot = badgeCenter) {
                                        drawRoundRect(
                                            Color(0xFF34D399),
                                            Offset(badgeCenter.x - 3f, badgeCenter.y - 16.dp.toPx()),
                                            Size(6f, 12.dp.toPx()),
                                            CornerRadius(3f, 3f)
                                        )
                                    }
                                }
                            }
                            drawCircle(Color.White, 4.dp.toPx(), badgeCenter)
                        } else {
                            drawCircle(Color(0xFFFEF08A).copy(alpha = 0.35f + 0.35f * pulse), 26.dp.toPx(), badgeCenter)
                            drawCircle(Color(0xFFFACC15), 14.dp.toPx(), badgeCenter)
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Active Wire Pills (tap X/pill to delete individual cable)
            if (userWires.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    userWires.forEach { wp ->
                        val aCode = scenario.nodes.firstOrNull { it.id == wp.a }?.code ?: wp.a
                        val bCode = scenario.nodes.firstOrNull { it.id == wp.b }?.code ?: wp.b
                        val isRight = validation?.correctWires?.contains(wp.normalized()) == true
                        val isWrong = validation?.wrongWires?.containsKey(wp.normalized()) == true
                        val chipCol = when {
                            isRight -> EmeraldTertiary
                            isWrong -> VoltageDanger
                            else -> MaterialTheme.colorScheme.primary
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = chipCol.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, chipCol.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    userWires.remove(wp)
                                    validation = null
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "$aCode ↔ $bCode",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                    fontWeight = FontWeight.Bold,
                                    color = chipCol
                                )
                                Text("×", style = MaterialTheme.typography.labelSmall, color = chipCol)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            // Action Buttons: Kontrol Et, İpucu / Çözüm, Temizle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        validation = validateWiring(scenario, userWires.toSet())
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldTertiary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("wiring_check_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Kontrol Et", fontWeight = FontWeight.Bold, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { showHints = !showHints },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("wiring_hint_button")
                ) {
                    Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = AmberSecondary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (showHints) "Gizle" else "İpucu", maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        userWires.clear()
                        selectedNodeId = null
                        validation = null
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("wiring_clear_button")
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Tüm kabloları temizle", tint = VoltageDanger)
                }
            }

            // Validation Feedback Card (Green when correct, Red/Amber with exact explanations when wrong!)
            validation?.let { res ->
                Spacer(Modifier.height(10.dp))
                if (res.isAllCorrect) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = EmeraldTertiary.copy(alpha = 0.14f),
                        border = BorderStroke(1.5.dp, EmeraldTertiary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wiring_success_card")
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldTertiary, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("Doğru Bağlantı! Devre Çalışıyor", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = EmeraldTertiary)
                                Text(scenario.successMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = VoltageDanger.copy(alpha = 0.10f),
                        border = BorderStroke(1.5.dp, VoltageDanger.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wiring_error_card")
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = VoltageDanger, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Hatalı veya Eksik Bağlantı Tespit Edildi",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = VoltageDanger
                                )
                            }
                            res.wrongWires.values.forEach { msg ->
                                Row(verticalAlignment = Alignment.Top) {
                                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = VoltageDanger, modifier = Modifier.size(15.dp).padding(top = 2.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                            res.missingWires.values.forEach { msg ->
                                Row(verticalAlignment = Alignment.Top) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 6.dp)
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(VoltageWarning)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
