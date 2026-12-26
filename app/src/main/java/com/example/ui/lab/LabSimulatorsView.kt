package com.example.ui.lab

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.LabeledSlider
import com.example.ui.components.MetricResultCard
import com.example.ui.components.SectionCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.formatNumber
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.DeepNavyBanner
import com.example.ui.theme.EmeraldTertiary
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.VoltageDanger
import com.example.ui.theme.VoltageWarning
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LabSimulatorsView() {
    var labIdx by rememberSaveable { mutableIntStateOf(0) }
    val options = listOf("Nötr Kopması", "Hatayı Bul", "Pano Röntgeni", "Kötü Örnekler", "Kendini Dene")

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEachIndexed { idx, title ->
                FilterChip(
                    selected = labIdx == idx,
                    onClick = { labIdx = idx },
                    label = { Text(title, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VoltageDanger,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("lab_sim_tab_$idx")
                )
            }
        }

        when (labIdx) {
            0 -> NeutralBreakSimulator()
            1 -> FaultCasesView()
            2 -> PanelXrayView()
            3 -> BadPracticesView()
            4 -> SelfTestQuizView()
        }
    }
}

@Composable
private fun NeutralBreakSimulator() {
    var loadL1W by rememberSaveable { mutableFloatStateOf(2200f) }
    var loadL2W by rememberSaveable { mutableFloatStateOf(300f) }
    var loadL3W by rememberSaveable { mutableFloatStateOf(1000f) }
    var isBroken by rememberSaveable { mutableStateOf(true) }

    val result = LabRepository.computeFloatingNeutral(
        loadL1W = loadL1W.toDouble(),
        loadL2W = loadL2W.toDouble(),
        loadL3W = loadL3W.toDouble(),
        isNeutralBroken = isBroken
    )

    val phaseColor: (Double) -> Color = { v ->
        when {
            v > 253.0 -> VoltageDanger
            v < 207.0 -> VoltageWarning
            else -> EmeraldTertiary
        }
    }

    SectionCard(borderColor = if (isBroken) VoltageDanger.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant) {
        SectionHeader(
            title = "Nötr Kopması (Yüzer Nötr) Simülatörü",
            subtitle = "Millman teoremi ile faz gerilim kayması ve yıldız vektör diyagramı",
            icon = Icons.Rounded.ElectricBolt,
            accentColor = if (isBroken) VoltageDanger else EmeraldTertiary
        )
        Spacer(Modifier.height(10.dp))

        // Break Neutral Switch Banner
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = (if (isBroken) VoltageDanger else EmeraldTertiary).copy(alpha = 0.12f),
            border = BorderStroke(1.dp, (if (isBroken) VoltageDanger else EmeraldTertiary).copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isBroken) "ARIZA: Ana Nötr Hattı KOPUK" else "NORMAL: Nötr Hattı Bağlı",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isBroken) VoltageDanger else EmeraldTertiary
                    )
                    Text(
                        text = "Nötr Kayma Gerilimi (U_N): ${formatNumber(result.vNeutralShift, 1)} V",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Switch(
                    checked = isBroken,
                    onCheckedChange = { isBroken = it },
                    modifier = Modifier.testTag("neutral_break_switch")
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // 3-phase star phasor Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(DeepNavyBanner)
                .padding(12.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = (minOf(size.width, size.height) / 2f) * 0.80f
                val scale = radius / 230f

                // Reference circle (230V)
                drawCircle(
                    color = Color.White.copy(alpha = 0.14f),
                    radius = radius,
                    center = center,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = 2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                    )
                )

                val p1 = Offset(center.x + (230.0 * cos(0.0)).toFloat() * scale, center.y - (230.0 * sin(0.0)).toFloat() * scale)
                val p2 = Offset(center.x + (230.0 * cos(-2 * PI / 3)).toFloat() * scale, center.y - (230.0 * sin(-2 * PI / 3)).toFloat() * scale)
                val p3 = Offset(center.x + (230.0 * cos(2 * PI / 3)).toFloat() * scale, center.y - (230.0 * sin(2 * PI / 3)).toFloat() * scale)

                // Triangle outer L1-L2-L3 (400V)
                drawLine(Color.White.copy(alpha = 0.2f), p1, p2, 2f)
                drawLine(Color.White.copy(alpha = 0.2f), p2, p3, 2f)
                drawLine(Color.White.copy(alpha = 0.2f), p3, p1, 2f)

                // Shifted Neutral N'
                val nPoint = Offset(
                    center.x + (result.shiftX * scale).toFloat(),
                    center.y - (result.shiftY * scale).toFloat()
                )

                drawLine(phaseColor(result.vL1N), nPoint, p1, strokeWidth = 5f, cap = StrokeCap.Round)
                drawLine(phaseColor(result.vL2N), nPoint, p2, strokeWidth = 5f, cap = StrokeCap.Round)
                drawLine(phaseColor(result.vL3N), nPoint, p3, strokeWidth = 5f, cap = StrokeCap.Round)

                drawCircle(Color(0xFFFBBF24), 7f, p1)
                drawCircle(Color(0xFF38BDF8), 7f, p2)
                drawCircle(Color(0xFFA78BFA), 7f, p3)
                drawCircle(Color.White.copy(alpha = 0.4f), 4f, center)
                drawCircle(if (isBroken) Color(0xFFFB7185) else Color(0xFF34D399), 9f, nPoint)
            }
            Text(
                text = "L1 • L2 • L3  (U_LL = 400 V sabit)",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                color = Color.White.copy(alpha = 0.7f),
                modifier = Modifier.align(Alignment.TopStart)
            )
            Text(
                text = "N'",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                fontWeight = FontWeight.Bold,
                color = if (isBroken) Color(0xFFFB7185) else Color(0xFF34D399),
                modifier = Modifier.align(Alignment.BottomEnd)
            )
        }

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricResultCard("L1–N", formatNumber(result.vL1N, 0), "V", phaseColor(result.vL1N), modifier = Modifier.weight(1f))
            MetricResultCard("L2–N", formatNumber(result.vL2N, 0), "V", phaseColor(result.vL2N), modifier = Modifier.weight(1f))
            MetricResultCard("L3–N", formatNumber(result.vL3N, 0), "V", phaseColor(result.vL3N), modifier = Modifier.weight(1f))
        }

        Spacer(Modifier.height(8.dp))
        LabeledSlider("L1 Faz Yükü (Örn: Fırın/Isıtıcı)", "${loadL1W.toInt()} W", loadL1W, { loadL1W = it }, 100f..4000f, accentColor = Color(0xFFFBBF24))
        LabeledSlider("L2 Faz Yükü (Örn: TV/LED)", "${loadL2W.toInt()} W", loadL2W, { loadL2W = it }, 100f..4000f, accentColor = Color(0xFF38BDF8))
        LabeledSlider("L3 Faz Yükü (Örn: Priz/Klima)", "${loadL3W.toInt()} W", loadL3W, { loadL3W = it }, 100f..4000f, accentColor = Color(0xFFA78BFA))

        val maxV = maxOf(result.vL1N, result.vL2N, result.vL3N)
        if (isBroken && maxV > 253.0) {
            Text(
                text = "Uyarı: Yükü en hafif fazda ${formatNumber(maxV, 0)} V oluştu! Elektronik kartlar ve LED sürücüler bu seviyede kalıcı hasar görür.",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = VoltageDanger
            )
        }
    }
}

@Composable
private fun FaultCasesView() {
    var caseIdx by rememberSaveable { mutableIntStateOf(0) }
    var revealedMeasurements by rememberSaveable(caseIdx) { mutableStateOf(false) }
    var chosenOption by rememberSaveable(caseIdx) { mutableIntStateOf(-1) }

    val fault = LabRepository.faultCases[caseIdx]
    val answered = chosenOption >= 0
    val isCorrect = chosenOption == fault.correctIndex

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LabRepository.faultCases.forEachIndexed { idx, c ->
                FilterChip(
                    selected = caseIdx == idx,
                    onClick = { caseIdx = idx },
                    label = { Text("Vaka ${idx + 1}") },
                    modifier = Modifier.testTag("fault_case_chip_$idx")
                )
            }
        }

        SectionCard {
            SectionHeader(
                title = fault.title,
                subtitle = "Zorluk: ${fault.difficulty}",
                icon = Icons.Rounded.BugReport,
                accentColor = VoltageWarning
            )
            Spacer(Modifier.height(8.dp))
            Text(fault.symptom, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(10.dp))

            // Interactive Dual-Probe Circuit Board & Realistic Digital Multimeter
            InteractiveFaultBench(caseId = fault.id)

            Spacer(Modifier.height(6.dp))
            if (!revealedMeasurements) {
                OutlinedButton(
                    onClick = { revealedMeasurements = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("fault_measure_button")
                ) {
                    Text("İpucu: Beklenen Ölçüm Tablosunu Göster", fontWeight = FontWeight.SemiBold)
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = DeepNavyBanner,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("REFERANS ÖLÇÜM İPUCU", style = MaterialTheme.typography.labelSmall, color = Color(0xFF38BDF8))
                        fault.measurements.forEach { m ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(m.probeLabel, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                                Text(
                                    m.value,
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
                                    fontWeight = FontWeight.Bold,
                                    color = if (m.isAbnormal) Color(0xFFFB7185) else Color(0xFF34D399)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Text("Arızanın en olası nedeni nedir?", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(6.dp))
            fault.options.forEachIndexed { idx, opt ->
                val bg = when {
                    !answered -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    idx == fault.correctIndex -> EmeraldTertiary.copy(alpha = 0.16f)
                    idx == chosenOption -> VoltageDanger.copy(alpha = 0.16f)
                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                }
                val border = when {
                    !answered -> MaterialTheme.colorScheme.outlineVariant
                    idx == fault.correctIndex -> EmeraldTertiary
                    idx == chosenOption -> VoltageDanger
                    else -> MaterialTheme.colorScheme.outlineVariant
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = bg,
                    border = BorderStroke(1.dp, border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = !answered) { chosenOption = idx }
                ) {
                    Text(
                        text = opt,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                    )
                }
            }

            if (answered) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = (if (isCorrect) EmeraldTertiary else VoltageWarning).copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, (if (isCorrect) EmeraldTertiary else VoltageWarning).copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = if (isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = if (isCorrect) EmeraldTertiary else VoltageWarning,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = if (isCorrect) "Doğru Teşhis!" else "Yanlış Teşhis",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isCorrect) EmeraldTertiary else VoltageWarning,
                                fontWeight = FontWeight.Bold
                            )
                            Text(fault.explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PanelXrayView() {
    var selectedId by rememberSaveable { mutableStateOf("rcd30") }
    val selected = LabRepository.panelParts.firstOrNull { it.id == selectedId } ?: LabRepository.panelParts.first()

    SectionCard {
        SectionHeader(
            title = "Pano Röntgeni (Daire Panosu)",
            subtitle = "Elemanlara dokunarak görevini ve saha kontrol noktasını görün",
            icon = Icons.Rounded.ViewModule,
            accentColor = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(10.dp))

        // Interactive DIN rail mock panel
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = DeepNavyBanner,
            border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.18f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("ÜST RAY • GİRİŞ VE KORUMA", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.6f))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    PanelBlock("SPD", "Parafudr", selectedId == "spd", Color(0xFFFBBF24), Modifier.weight(1f)) { selectedId = "spd" }
                    PanelBlock("300mA S", "Yangın RCD", selectedId == "rcd300", Color(0xFFFB7185), Modifier.weight(1.2f)) { selectedId = "rcd300" }
                    PanelBlock("30mA A", "Hayat RCD", selectedId == "rcd30", Color(0xFF34D399), Modifier.weight(1.2f)) { selectedId = "rcd30" }
                }
                Text("ALT RAY • LİNYELER VE BARALAR", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.6f))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    PanelBlock("MCB", "B10 / B16", selectedId == "mcb", Color(0xFF38BDF8), Modifier.weight(1.4f)) { selectedId = "mcb" }
                    PanelBlock("N", "Nötr Bara", selectedId == "nbar", Color(0xFF60A5FA), Modifier.weight(1f)) { selectedId = "nbar" }
                    PanelBlock("PE", "Toprak", selectedId == "pebar", Color(0xFFA3E635), Modifier.weight(1f)) { selectedId = "pebar" }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(selected.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text("Görev: ${selected.role}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                Text("Saha Kontrolü: ${selected.fieldCheck}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = EmeraldTertiary)
            }
        }
    }
}

@Composable
private fun PanelBlock(
    code: String,
    subtitle: String,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) accent.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.08f),
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) accent else Color.White.copy(alpha = 0.22f)),
        modifier = modifier
            .height(62.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(code, style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono), fontWeight = FontWeight.Bold, color = accent, maxLines = 1)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f), maxLines = 1)
        }
    }
}

@Composable
private fun BadPracticesView() {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionCard {
            SectionHeader(
                title = "Sahadan Kötü Örnekler & Doğru Çözüm",
                subtitle = "Saha denetimlerinde en sık görülen kritik montaj hataları",
                icon = Icons.Rounded.ReportProblem,
                accentColor = VoltageDanger
            )
            Spacer(Modifier.height(8.dp))
            LabRepository.badPractices.forEach { item ->
                val riskColor = when (item.riskLevel) {
                    "Kritik" -> VoltageDanger
                    "Yüksek" -> VoltageWarning
                    else -> AmberSecondary
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, riskColor.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.Warning, contentDescription = null, tint = riskColor, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            Surface(shape = RoundedCornerShape(6.dp), color = riskColor.copy(alpha = 0.16f)) {
                                Text(
                                    item.riskLevel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = riskColor,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text("Hata: ${item.defect}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Doğrusu: ${item.correctFix}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = EmeraldTertiary)
                    }
                }
            }
        }
    }
}

@Composable
private fun SelfTestQuizView() {
    val questions = LabRepository.quizQuestions
    var qIdx by rememberSaveable { mutableIntStateOf(0) }
    var selectedOpt by rememberSaveable(qIdx) { mutableIntStateOf(-1) }
    var score by rememberSaveable { mutableIntStateOf(0) }
    var finished by rememberSaveable { mutableStateOf(false) }

    SectionCard {
        SectionHeader(
            title = "Kendini Dene — Saha Testi",
            subtitle = "Soru ${qIdx + 1} / ${questions.size}  •  Skor: $score",
            icon = Icons.Rounded.Quiz,
            accentColor = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { if (finished) 1f else (qIdx + 1f) / questions.size },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
        )
        Spacer(Modifier.height(12.dp))

        if (finished) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "$score / ${questions.size}",
                    style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMono),
                    fontWeight = FontWeight.Bold,
                    color = if (score >= 6) EmeraldTertiary else AmberSecondary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (score >= 6) "Harika! Saha bilgin oldukça güçlü." else "Güzel deneme; laboratuvar simülatörleriyle tekrar edebilirsin.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        qIdx = 0
                        selectedOpt = -1
                        score = 0
                        finished = false
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("quiz_restart_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Testi Yeniden Başlat")
                }
            }
        } else {
            val q = questions[qIdx]
            val answered = selectedOpt >= 0
            Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)) {
                Text(
                    q.topic,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(q.question, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(8.dp))

            q.options.forEachIndexed { idx, opt ->
                val bg = when {
                    !answered -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    idx == q.correctIndex -> EmeraldTertiary.copy(alpha = 0.16f)
                    idx == selectedOpt -> VoltageDanger.copy(alpha = 0.16f)
                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                }
                val border = when {
                    !answered -> MaterialTheme.colorScheme.outlineVariant
                    idx == q.correctIndex -> EmeraldTertiary
                    idx == selectedOpt -> VoltageDanger
                    else -> MaterialTheme.colorScheme.outlineVariant
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = bg,
                    border = BorderStroke(1.dp, border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = !answered) {
                            selectedOpt = idx
                            if (idx == q.correctIndex) score++
                        }
                ) {
                    Text(opt, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
                }
            }

            if (answered) {
                Spacer(Modifier.height(8.dp))
                Text(q.explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        if (qIdx + 1 < questions.size) {
                            qIdx++
                        } else {
                            finished = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quiz_next_button")
                ) {
                    Text(if (qIdx + 1 < questions.size) "Sonraki Soru" else "Sonucu Gör")
                }
            }
        }
    }
}
