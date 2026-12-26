package com.example.ui.lab

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import com.example.ui.theme.DeepNavyBanner
import com.example.ui.theme.EmeraldTertiary
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.VoltageDanger
import com.example.ui.theme.VoltageWarning
import kotlinx.coroutines.delay
import kotlin.math.hypot
import kotlin.random.Random

private enum class ActiveProbe { RED, BLACK }

@Composable
fun InteractiveFaultBench(
    caseId: String,
    modifier: Modifier = Modifier
) {
    val bench = remember(caseId) { FaultTestBenchRepository.getBench(caseId) }
    val haptics = LocalHapticFeedback.current
    val textMeasurer = rememberTextMeasurer()

    var powered by rememberSaveable(caseId) { mutableStateOf(bench.defaultPowered) }
    var meterMode by rememberSaveable(caseId) { mutableStateOf(MeterMode.AC_V) }
    var isHeld by rememberSaveable(caseId) { mutableStateOf(false) }
    var soundEnabled by rememberSaveable { mutableStateOf(true) }
    var activeProbe by remember(caseId) { mutableStateOf(ActiveProbe.RED) }

    // Normalized probe positions (0f..1f) inside the board
    var redNorm by remember(caseId) { mutableStateOf(Offset(0.66f, 0.90f)) }
    var blackNorm by remember(caseId) { mutableStateOf(Offset(0.34f, 0.90f)) }
    var draggingProbe by remember(caseId) { mutableStateOf<ActiveProbe?>(null) }

    // Snap state to test points
    var redSnappedId by remember(caseId) { mutableStateOf<String?>(null) }
    var blackSnappedId by remember(caseId) { mutableStateOf<String?>(null) }

    // Recorded unique measurements discovered by the student
    val recordedLog = remember(caseId) { mutableStateListOf<RecordedMeasurement>() }

    // Subtle realistic AC RMS jitter every 650ms
    var acJitter by remember { mutableDoubleStateOf(0.0) }
    LaunchedEffect(powered, meterMode, isHeld) {
        if (powered && meterMode == MeterMode.AC_V && !isHeld) {
            while (true) {
                acJitter = (Random.nextDouble() - 0.5) * 0.4
                delay(650)
            }
        } else {
            acJitter = 0.0
        }
    }

    val redPoint = bench.points.firstOrNull { it.id == redSnappedId }
    val blackPoint = bench.points.firstOrNull { it.id == blackSnappedId }

    var heldReading by remember(caseId) { mutableStateOf<MeterReading?>(null) }
    val liveReading = evaluateMeterReading(
        mode = meterMode,
        powered = powered,
        redPoint = redPoint,
        blackPoint = blackPoint,
        bench = bench,
        acJitter = acJitter
    )
    val displayedReading = if (isHeld && heldReading != null) heldReading!! else liveReading

    // Record discovered measurement automatically when both probes touch distinct terminals
    LaunchedEffect(redPoint?.id, blackPoint?.id, meterMode, powered) {
        if (redPoint != null && blackPoint != null && redPoint.id != blackPoint.id && meterMode != MeterMode.OFF) {
            val pairSorted = if (redPoint.id <= blackPoint.id) "${redPoint.id}-${blackPoint.id}" else "${blackPoint.id}-${redPoint.id}"
            val key = "${meterMode.name}_${pairSorted}_${powered}"
            if (recordedLog.none { it.key == key } && !liveReading.isDanger) {
                val pLabel = "${redPoint.code}–${blackPoint.code}"
                val valStr = if (liveReading.unit.isNotEmpty()) "${liveReading.display} ${liveReading.unit}" else liveReading.display
                val text = if (liveReading.isBeep) "$valStr (Bip)" else valStr
                // Avoid cluttering log with 0V readings when power is off on AC/DC mode
                if (!(meterMode in listOf(MeterMode.AC_V, MeterMode.DC_V) && !powered)) {
                    recordedLog.add(
                        0,
                        RecordedMeasurement(
                            key = key,
                            modeLabel = meterMode.shortLabel,
                            probeLabel = pLabel,
                            readingText = text,
                            isAbnormal = liveReading.isAbnormal,
                            isBeep = liveReading.isBeep
                        )
                    )
                }
            }
        }
    }

    // Pulse animation for contact ring, beep waves, and danger warning
    val inf = rememberInfiniteTransition(label = "bench_anim")
    val ringScale by inf.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_scale"
    )
    val ringAlpha by inf.animateFloat(
        initialValue = 0.85f,
        targetValue = 0.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_alpha"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Enerji / LOTO Control Bar
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = (if (powered) VoltageDanger else EmeraldTertiary).copy(alpha = 0.12f),
            border = BorderStroke(1.dp, (if (powered) VoltageDanger else EmeraldTertiary).copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (powered) Icons.Rounded.Bolt else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = if (powered) VoltageDanger else EmeraldTertiary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = if (powered) "ENERJİ AÇIK (CANLI HAT)" else "ENERJİ KESİK (LOTO GÜVENLİ)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (powered) VoltageDanger else EmeraldTertiary
                        )
                        Text(
                            text = if (powered) "Ω / ))) ölçmek için önce enerjiyi kesin" else "Direnç (Ω) ve süreklilik ())) testi yapılabilir",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = powered,
                    onCheckedChange = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        powered = it
                    },
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = VoltageDanger,
                        uncheckedTrackColor = EmeraldTertiary
                    ),
                    modifier = Modifier.testTag("bench_power_switch")
                )
            }
        }

        // Probe Selection Quick Pill + Drag Hint + Reset
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ProbeBadge(
                label = "Kırmızı: ${redPoint?.code ?: "Boşta"}",
                color = Color(0xFFEF4444),
                selected = activeProbe == ActiveProbe.RED,
                onClick = { activeProbe = ActiveProbe.RED },
                modifier = Modifier
                    .weight(1f)
                    .testTag("select_red_probe")
            )
            ProbeBadge(
                label = "Siyah: ${blackPoint?.code ?: "Boşta"}",
                color = Color(0xFF334155),
                selected = activeProbe == ActiveProbe.BLACK,
                onClick = { activeProbe = ActiveProbe.BLACK },
                modifier = Modifier
                    .weight(1f)
                    .testTag("select_black_probe")
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                        redNorm = Offset(0.66f, 0.90f)
                        blackNorm = Offset(0.34f, 0.90f)
                        redSnappedId = null
                        blackSnappedId = null
                        isHeld = false
                        heldReading = null
                    }
                    .testTag("bench_reset_probes")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = "Probları sıfırla", tint = MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        // Interactive Circuit Board & Draggable Probes Canvas
        val density = LocalDensity.current
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(265.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(DeepNavyBanner)
        ) {
            val boardW = with(density) { maxWidth.toPx() }
            val boardH = with(density) { maxHeight.toPx() }
            val snapRadiusPx = with(density) { 36.dp.toPx() }
            val pickRadiusPx = with(density) { 54.dp.toPx() }

            val latestPoints by rememberUpdatedState(bench.points)
            val latestRedSnapped by rememberUpdatedState(redSnappedId)
            val latestBlackSnapped by rememberUpdatedState(blackSnappedId)

            fun findNearestTerminal(px: Float, py: Float): TestPoint? {
                return latestPoints
                    .map { pt -> pt to hypot(px - pt.nx * boardW, py - pt.ny * boardH) }
                    .filter { it.second <= snapRadiusPx }
                    .minByOrNull { it.second }
                    ?.first
            }

            fun moveProbeTo(probe: ActiveProbe, rawX: Float, rawY: Float) {
                val cx = rawX.coerceIn(22f, boardW - 22f)
                val cy = rawY.coerceIn(22f, boardH - 18f)
                val hit = findNearestTerminal(cx, cy)
                val nx = if (hit != null) hit.nx else cx / boardW
                val ny = if (hit != null) hit.ny else cy / boardH
                if (probe == ActiveProbe.RED) {
                    if (hit?.id != null && hit.id != latestRedSnapped) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    redNorm = Offset(nx, ny)
                    redSnappedId = hit?.id
                } else {
                    if (hit?.id != null && hit.id != latestBlackSnapped) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    blackNorm = Offset(nx, ny)
                    blackSnappedId = hit?.id
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("fault_test_bench_canvas")
                    .pointerInput(caseId, boardW, boardH) {
                        detectDragGestures(
                            onDragStart = { start ->
                                val redPx = Offset(redNorm.x * boardW, redNorm.y * boardH)
                                val blkPx = Offset(blackNorm.x * boardW, blackNorm.y * boardH)
                                val dRed = hypot(start.x - redPx.x, start.y - redPx.y)
                                val dBlk = hypot(start.x - blkPx.x, start.y - blkPx.y)
                                draggingProbe = when {
                                    dRed <= pickRadiusPx && dRed <= dBlk -> ActiveProbe.RED
                                    dBlk <= pickRadiusPx -> ActiveProbe.BLACK
                                    else -> null
                                }
                                draggingProbe?.let { p ->
                                    activeProbe = p
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            },
                            onDragEnd = { draggingProbe = null },
                            onDragCancel = { draggingProbe = null },
                            onDrag = { change, _ ->
                                val target = draggingProbe ?: return@detectDragGestures
                                change.consume()
                                moveProbeTo(target, change.position.x, change.position.y)
                            }
                        )
                    }
                    .pointerInput(caseId, boardW, boardH) {
                        detectTapGestures { tap ->
                            val hit = findNearestTerminal(tap.x, tap.y)
                            if (hit != null) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                moveProbeTo(activeProbe, hit.nx * boardW, hit.ny * boardH)
                            }
                        }
                    }
            ) {
                val w = size.width
                val h = size.height

                // Subtle PCB / industrial grid lines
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

                // Draw Circuit Schematic Blocks (Devices / Panels)
                bench.blocks.forEach { blk ->
                    val bw = blk.nw * w
                    val bh = blk.nh * h
                    val topLeft = Offset(blk.nx * w - bw / 2f, blk.ny * h - bh / 2f)
                    val acc = Color(blk.accentHex)
                    drawRoundRect(
                        color = acc.copy(alpha = 0.12f),
                        topLeft = topLeft,
                        size = Size(bw, bh),
                        cornerRadius = CornerRadius(14f, 14f)
                    )
                    drawRoundRect(
                        color = acc.copy(alpha = 0.55f),
                        topLeft = topLeft,
                        size = Size(bw, bh),
                        cornerRadius = CornerRadius(14f, 14f),
                        style = Stroke(width = 2f)
                    )
                    val titleLayout = textMeasurer.measure(
                        blk.label,
                        TextStyle(color = acc, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = JetBrainsMono)
                    )
                    val subLayout = textMeasurer.measure(
                        blk.subLabel,
                        TextStyle(color = Color.White.copy(alpha = 0.7f), fontSize = 9.sp)
                    )
                    drawText(
                        titleLayout,
                        topLeft = Offset(blk.nx * w - titleLayout.size.width / 2f, blk.ny * h - titleLayout.size.height / 2f - 6f)
                    )
                    drawText(
                        subLayout,
                        topLeft = Offset(blk.nx * w - subLayout.size.width / 2f, blk.ny * h + 4f)
                    )
                }

                // Draw Circuit Wires (Edges)
                val pointMap = bench.points.associateBy { it.id }
                bench.edges.forEach { edge ->
                    val a = pointMap[edge.fromId] ?: return@forEach
                    val b = pointMap[edge.toId] ?: return@forEach
                    val pA = Offset(a.nx * w, a.ny * h)
                    val pB = Offset(b.nx * w, b.ny * h)
                    val wireColor = Color(edge.colorHex)
                    if (edge.showBreakMark) {
                        val mid = Offset((pA.x + pB.x) / 2f, (pA.y + pB.y) / 2f)
                        val gap = 18f
                        drawLine(wireColor.copy(alpha = 0.75f), pA, Offset(mid.x - gap, mid.y), 4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)))
                        drawLine(wireColor.copy(alpha = 0.75f), Offset(mid.x + gap, mid.y), pB, 4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)))
                        // Red X break indicator
                        drawLine(Color(0xFFEF4444), Offset(mid.x - 9f, mid.y - 9f), Offset(mid.x + 9f, mid.y + 9f), 4f, StrokeCap.Round)
                        drawLine(Color(0xFFEF4444), Offset(mid.x + 9f, mid.y - 9f), Offset(mid.x - 9f, mid.y + 9f), 4f, StrokeCap.Round)
                    } else {
                        drawLine(
                            color = wireColor.copy(alpha = if (edge.isDashed) 0.65f else 0.85f),
                            start = pA,
                            end = pB,
                            strokeWidth = if (edge.isDashed) 3.5f else 4.5f,
                            cap = StrokeCap.Round,
                            pathEffect = if (edge.isDashed) PathEffect.dashPathEffect(floatArrayOf(10f, 8f)) else null
                        )
                    }
                }

                // Draw Interactive Test Terminals
                bench.points.forEach { pt ->
                    val center = Offset(pt.nx * w, pt.ny * h)
                    val ptColor = Color(pt.colorHex)
                    val isRedHere = redSnappedId == pt.id
                    val isBlackHere = blackSnappedId == pt.id
                    val isLiveNow = powered && pt.isLiveWhenPowered

                    // Animated danger or continuity ring when snapped
                    if (isRedHere || isBlackHere) {
                        val pColor = when {
                            displayedReading.isDanger -> Color(0xFFEF4444)
                            displayedReading.isBeep -> Color(0xFF22C55E)
                            isRedHere -> Color(0xFFEF4444)
                            else -> Color(0xFF38BDF8)
                        }
                        drawCircle(
                            color = pColor.copy(alpha = ringAlpha),
                            radius = 18.dp.toPx() * ringScale,
                            center = center,
                            style = Stroke(width = 3.5f)
                        )
                    } else if (isLiveNow) {
                        drawCircle(
                            color = Color(0xFFF59E0B).copy(alpha = 0.25f),
                            radius = 17.dp.toPx(),
                            center = center
                        )
                    }

                    // Copper/Brass screw terminal
                    drawCircle(color = Color(0xFF0B1120), radius = 14.dp.toPx(), center = center)
                    drawCircle(color = ptColor, radius = 14.dp.toPx(), center = center, style = Stroke(width = 3.5f))
                    drawCircle(color = Color(0xFFCBD5E1), radius = 5.dp.toPx(), center = center)

                    // Terminal Code Pill directly under/above terminal
                    val badgeLayout = textMeasurer.measure(
                        pt.code,
                        TextStyle(color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, fontFamily = JetBrainsMono)
                    )
                    val labelY = if (pt.ny > 0.65f) center.y - 31.dp.toPx() else center.y + 18.dp.toPx()
                    val pillW = badgeLayout.size.width + 10f
                    val pillH = badgeLayout.size.height + 4f
                    drawRoundRect(
                        color = Color(0xFF0F172A).copy(alpha = 0.90f),
                        topLeft = Offset(center.x - pillW / 2f, labelY - 2f),
                        size = Size(pillW, pillH),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                    drawText(
                        badgeLayout,
                        topLeft = Offset(center.x - badgeLayout.size.width / 2f, labelY)
                    )
                }

                // Draw Flexible Silicone Test Leads coming from the meter below
                val blackAnchor = Offset(w * 0.36f, h + 14f)
                val redAnchor = Offset(w * 0.64f, h + 14f)
                val blackTip = Offset(blackNorm.x * w, blackNorm.y * h)
                val redTip = Offset(redNorm.x * w, redNorm.y * h)

                drawProbeLeadAndHandle(
                    anchor = blackAnchor,
                    tip = blackTip,
                    leadColor = Color(0xFF64748B),
                    handleColor = Color(0xFF1E293B),
                    accentColor = Color(0xFF94A3B8),
                    isSelected = draggingProbe == ActiveProbe.BLACK || activeProbe == ActiveProbe.BLACK,
                    tiltSign = -1f
                )
                drawProbeLeadAndHandle(
                    anchor = redAnchor,
                    tip = redTip,
                    leadColor = Color(0xFFEF4444),
                    handleColor = Color(0xFFDC2626),
                    accentColor = Color(0xFFFCA5A5),
                    isSelected = draggingProbe == ActiveProbe.RED || activeProbe == ActiveProbe.RED,
                    tiltSign = 1f
                )
            }

            // Top Left Board Title Overlay
            Surface(
                shape = RoundedCornerShape(bottomEnd = 10.dp),
                color = Color(0xFF0F172A).copy(alpha = 0.85f),
                modifier = Modifier.align(Alignment.TopStart)
            ) {
                Text(
                    text = bench.boardTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF38BDF8),
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            // Subtle drag instruction pill (bottom center inside board when not holding probes)
            if (redSnappedId == null && blackSnappedId == null) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF0F172A).copy(alpha = 0.86f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.PanTool, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(13.dp))
                        Text(
                            text = "Probları terminallere sürükleyin veya dokunun",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }

        // Realistic Interactive Digital Multimeter Right Below the Test Bench
        InteractiveMultimeter(
            mode = meterMode,
            reading = displayedReading,
            isHeld = isHeld,
            soundEnabled = soundEnabled,
            onSelectMode = {
                meterMode = it
                isHeld = false
                heldReading = null
            },
            onCycleMode = {
                val all = MeterMode.entries
                meterMode = all[(all.indexOf(meterMode) + 1) % all.size]
                isHeld = false
                heldReading = null
            },
            onToggleHold = {
                if (!isHeld) {
                    heldReading = liveReading
                    isHeld = true
                } else {
                    isHeld = false
                    heldReading = null
                }
            },
            onToggleSound = { soundEnabled = !soundEnabled }
        )

        // Discovered Measurements Log (Auto-collected while probing!)
        if (recordedLog.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldTertiary, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Kaydedilen Ölçümlerin (${recordedLog.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    TextButton(onClick = { recordedLog.clear() }) {
                        Text("Temizle", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    recordedLog.forEach { rec ->
                        val chipColor = when {
                            rec.isAbnormal -> VoltageDanger
                            rec.isBeep -> EmeraldTertiary
                            else -> MaterialTheme.colorScheme.primary
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = chipColor.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, chipColor.copy(alpha = 0.45f))
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                Text(
                                    text = "${rec.modeLabel} • ${rec.probeLabel}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (rec.isAbnormal) {
                                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = VoltageDanger, modifier = Modifier.size(12.dp))
                                    }
                                    Text(
                                        text = rec.readingText,
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
                                        fontWeight = FontWeight.Bold,
                                        color = chipColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawProbeLeadAndHandle(
    anchor: Offset,
    tip: Offset,
    leadColor: Color,
    handleColor: Color,
    accentColor: Color,
    isSelected: Boolean,
    tiltSign: Float
) {
    // Handle tail extends diagonally down-outward from the steel tip
    val tail = Offset(tip.x + tiltSign * 22f, tip.y + 44f)

    // Flexible Bézier silicone cable from meter jack to tail of probe handle
    val c1 = Offset(anchor.x + tiltSign * 18f, anchor.y - 68f)
    val c2 = Offset(tail.x + tiltSign * 30f, tail.y + 38f)
    val path = Path().apply {
        moveTo(anchor.x, anchor.y)
        cubicTo(c1.x, c1.y, c2.x, c2.y, tail.x, tail.y)
    }
    // Slight shadow under cable
    drawPath(path, Color.Black.copy(alpha = 0.35f), style = Stroke(width = 7f, cap = StrokeCap.Round))
    drawPath(path, leadColor, style = Stroke(width = 4.5f, cap = StrokeCap.Round))

    // Probe metallic needle tip (exact touch target point)
    val guardPt = Offset(tip.x + tiltSign * 8f, tip.y + 15f)
    drawLine(Color(0xFFE2E8F0), tip, guardPt, strokeWidth = 5f, cap = StrokeCap.Round)
    drawCircle(Color.White, radius = 3.5f, center = tip)

    // Insulated ribbed handle body
    drawLine(handleColor, guardPt, tail, strokeWidth = if (isSelected) 16f else 13f, cap = StrokeCap.Round)
    // Highlight stripe / finger guard
    drawLine(accentColor, Offset(guardPt.x - 4f, guardPt.y), Offset(guardPt.x + 8f, guardPt.y), strokeWidth = 5f, cap = StrokeCap.Round)
    if (isSelected) {
        drawCircle(accentColor.copy(alpha = 0.55f), radius = 12f, center = tail, style = Stroke(width = 2.5f))
    }
}

@Composable
private fun ProbeBadge(
    label: String,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) color.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) color else MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
