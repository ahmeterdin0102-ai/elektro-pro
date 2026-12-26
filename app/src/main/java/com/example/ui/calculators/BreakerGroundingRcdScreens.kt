package com.example.ui.calculators

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SettingsInputComponent
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.FormulaBadge
import com.example.ui.components.LabeledSlider
import com.example.ui.components.MetricResultCard
import com.example.ui.components.NumericInputField
import com.example.ui.components.SectionCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.formatNumber
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.DeepNavyBanner
import com.example.ui.theme.EmeraldTertiary
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.VoltageDanger
import com.example.ui.theme.VoltageWarning

@Composable
fun BreakerSelectorView() {
    var isThreePhase by rememberSaveable { mutableStateOf(true) }
    var loadCategory by rememberSaveable { mutableStateOf(LoadCategory.MOTOR) }
    var powerKwText by rememberSaveable { mutableStateOf("11") }
    var cosPhi by rememberSaveable { mutableFloatStateOf(0.85f) }
    var safetyMarginPct by rememberSaveable { mutableFloatStateOf(15f) }
    var cableIndex by rememberSaveable { mutableIntStateOf(4) } // 10 mm²

    val powerW = (powerKwText.toDoubleOrNull() ?: 0.0) * 1000.0
    val voltage = if (isThreePhase) 400.0 else 230.0
    val ib = ElectricalEngineeringTables.designCurrent(powerW, voltage, cosPhi.toDouble(), isThreePhase)
    val targetIn = ib * (1.0 + safetyMarginPct / 100.0)
    val selectedBreakerIn = ElectricalEngineeringTables.standardBreakersA.firstOrNull { it >= targetIn }
        ?: ElectricalEngineeringTables.standardBreakersA.last()

    val selectedCable = ElectricalEngineeringTables.cableRatings[cableIndex.coerceIn(0, ElectricalEngineeringTables.cableRatings.lastIndex)]
    val cableIz = ElectricalEngineeringTables.baseAmpacity(selectedCable, InstallMethod.CONDUIT, isCopper = true)
    val isCoordinated = ib <= selectedBreakerIn && selectedBreakerIn <= cableIz
    val deviceType = if (selectedBreakerIn <= 63) "MCB (Otomatik Sigorta)" else "MCCB (Kompakt Şalter)"
    val shortCircuitKa = when {
        selectedBreakerIn <= 32 -> "6 kA"
        selectedBreakerIn <= 63 -> "10 kA"
        selectedBreakerIn <= 160 -> "25 kA"
        else -> "36 kA"
    }
    val statusColor = if (isCoordinated) EmeraldTertiary else VoltageDanger

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionCard {
            SectionHeader(
                title = "Sigorta ve Şalter Seçici",
                subtitle = "Ib ≤ In ≤ Iz koordinasyon testi ve B/C/D eğri önerisi",
                icon = Icons.Rounded.SettingsInputComponent,
                accentColor = AmberSecondary
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = !isThreePhase, onClick = { isThreePhase = false }, label = { Text("1F - 230V") })
                FilterChip(selected = isThreePhase, onClick = { isThreePhase = true }, label = { Text("3F - 400V") })
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LoadCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = loadCategory == cat,
                        onClick = { loadCategory = cat },
                        label = { Text(cat.label, maxLines = 1) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            NumericInputField(
                value = powerKwText,
                onValueChange = { powerKwText = it },
                label = "Bağlı Yük Gücü (P)",
                suffix = "kW",
                modifier = Modifier.testTag("breaker_power_input")
            )
            Spacer(Modifier.height(8.dp))
            LabeledSlider(
                label = "Güç Katsayısı (cos φ)",
                valueText = formatNumber(cosPhi.toDouble(), 2),
                value = cosPhi,
                onValueChange = { cosPhi = it },
                valueRange = 0.60f..1.00f
            )
            LabeledSlider(
                label = "Güvenlik Payı",
                valueText = "%${safetyMarginPct.toInt()}",
                value = safetyMarginPct,
                onValueChange = { safetyMarginPct = it },
                valueRange = 0f..35f
            )
            LabeledSlider(
                label = "Korunacak Kablo Kesiti (Cu, B1)",
                valueText = "${formatNumber(selectedCable.sectionMm2, if (selectedCable.sectionMm2 < 3) 1 else 0)} mm² (Iz=${cableIz.toInt()}A)",
                value = cableIndex.toFloat(),
                onValueChange = { cableIndex = it.toInt().coerceIn(0, ElectricalEngineeringTables.cableRatings.lastIndex) },
                valueRange = 0f..(ElectricalEngineeringTables.cableRatings.lastIndex.toFloat()),
                steps = ElectricalEngineeringTables.cableRatings.size - 2
            )
        }

        SectionCard(borderColor = statusColor.copy(alpha = 0.45f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricResultCard(
                    label = "Önerilen Anma (In)",
                    value = "$selectedBreakerIn",
                    unit = "A",
                    subtitle = "${if (isThreePhase) "3P" else "1P"} • ${loadCategory.suggestedCurve} Eğrisi",
                    accentColor = AmberSecondary,
                    modifier = Modifier.weight(1f)
                )
                MetricResultCard(
                    label = "Kısa Devre / Tip",
                    value = shortCircuitKa,
                    unit = "",
                    subtitle = deviceType,
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))

            // Coordination visual check bar
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = statusColor.copy(alpha = 0.1f),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (isCoordinated) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = statusColor
                    )
                    Column {
                        Text(
                            text = if (isCoordinated) "Koordinasyon UYGUN: Ib ≤ In ≤ Iz" else "UYARI: Kablo sigortadan zayıf!",
                            style = MaterialTheme.typography.titleSmall,
                            color = statusColor
                        )
                        Text(
                            text = "Ib = ${formatNumber(ib, 1)} A   |   In = $selectedBreakerIn A   |   Iz = ${formatNumber(cableIz, 1)} A",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = loadCategory.note,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            FormulaBadge(formula = "B: 3–5×In (Priz/Ayd.)  •  C: 5–10×In (Klima/Motor)  •  D: 10–20×In (Trafo)")
        }
    }
}

@Composable
fun GroundingCalculatorView() {
    var method by rememberSaveable { mutableStateOf(GroundingMethod.ROD) }
    var soilRhoText by rememberSaveable { mutableStateOf("100") }
    var lengthM by rememberSaveable { mutableFloatStateOf(2.0f) }
    var count by rememberSaveable { mutableIntStateOf(2) }
    var seasonalFactor by rememberSaveable { mutableFloatStateOf(1.2f) } // Kurak mevsim payı

    val rho = (soilRhoText.toDoubleOrNull() ?: 100.0).coerceAtLeast(5.0)
    val baseOhm = ElectricalEngineeringTables.groundingResistance(method, rho, lengthM.toDouble(), count)
    val designOhm = baseOhm * seasonalFactor
    val statusColor = when {
        designOhm <= 2.0 -> EmeraldTertiary
        designOhm <= 5.0 -> AmberSecondary
        designOhm <= 10.0 -> VoltageWarning
        else -> VoltageDanger
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionCard {
            SectionHeader(
                title = "Topraklama Direnci Hesaplayıcı",
                subtitle = "Çubuk, şerit/temel ve ring yöntemleri — mevsimsel katsayı destekli",
                icon = Icons.Rounded.Shield,
                accentColor = statusColor
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GroundingMethod.entries.forEach { m ->
                    FilterChip(
                        selected = method == m,
                        onClick = {
                            method = m
                            lengthM = when (m) {
                                GroundingMethod.ROD -> 2.0f
                                GroundingMethod.STRIP -> 25.0f
                                GroundingMethod.RING -> 40.0f
                            }
                            count = if (m == GroundingMethod.ROD) 2 else 1
                        },
                        label = { Text(m.label, maxLines = 1) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            NumericInputField(
                value = soilRhoText,
                onValueChange = { soilRhoText = it },
                label = "Toprak Özgül Direnci (ρ)",
                suffix = "Ω·m"
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SoilPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = soilRhoText == preset.rhoOhmM.toInt().toString(),
                        onClick = { soilRhoText = preset.rhoOhmM.toInt().toString() },
                        label = { Text("${preset.label} (${preset.rhoOhmM.toInt()})") }
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            LabeledSlider(
                label = when (method) {
                    GroundingMethod.ROD -> "Elektrot Boyu (L)"
                    GroundingMethod.STRIP -> "Şerit Uzunluğu (L)"
                    GroundingMethod.RING -> "Ring Çevresi (L)"
                },
                valueText = "${formatNumber(lengthM.toDouble(), 1)} m",
                value = lengthM,
                onValueChange = { lengthM = it },
                valueRange = if (method == GroundingMethod.ROD) 1.5f..4.0f else 10f..100f
            )
            LabeledSlider(
                label = if (method == GroundingMethod.ROD) "Paralel Kazık Sayısı" else "Paralel Kol Sayısı",
                valueText = "$count adet",
                value = count.toFloat(),
                onValueChange = { count = it.toInt().coerceIn(1, 8) },
                valueRange = 1f..8f,
                steps = 6
            )
            LabeledSlider(
                label = "Mevsimsel Güvenlik Katsayısı",
                valueText = "×${formatNumber(seasonalFactor.toDouble(), 2)}",
                value = seasonalFactor,
                onValueChange = { seasonalFactor = it },
                valueRange = 1.0f..1.5f
            )
        }

        SectionCard(borderColor = statusColor.copy(alpha = 0.45f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricResultCard(
                    label = "Ham Direnç",
                    value = formatNumber(baseOhm, 2),
                    unit = "Ω",
                    subtitle = method.label,
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                MetricResultCard(
                    label = "Tasarım Direnci",
                    value = formatNumber(designOhm, 2),
                    unit = "Ω",
                    subtitle = when {
                        designOhm <= 2.0 -> "İşletme ≤ 2Ω OK"
                        designOhm <= 5.0 -> "Koruma ≤ 5Ω OK"
                        designOhm <= 10.0 -> "Paratoner ≤ 10Ω OK"
                        else -> "Ek elektrot gerekli"
                    },
                    accentColor = statusColor,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            // Target scale indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ScaleBadge("≤ 2Ω İşletme", designOhm <= 2.0, EmeraldTertiary)
                ScaleBadge("≤ 5Ω Koruma", designOhm <= 5.0, AmberSecondary)
                ScaleBadge("≤ 10Ω Paratoner", designOhm <= 10.0, VoltageWarning)
            }
            Spacer(Modifier.height(8.dp))
            FormulaBadge(
                formula = when (method) {
                    GroundingMethod.ROD -> "R = (ρ / 2πL) × ln(4L / d) × η_paralel"
                    GroundingMethod.STRIP -> "R ≈ (2 × ρ) / (L × n)"
                    GroundingMethod.RING -> "R ≈ ρ / (4×r_eş) + ρ / L_toplam"
                }
            )
        }
    }
}

@Composable
fun RcdCalculatorView() {
    var rcdMa by rememberSaveable { mutableIntStateOf(30) }
    var rcdType by rememberSaveable { mutableStateOf(RcdType.A) }
    var isSelective by rememberSaveable { mutableStateOf(false) }
    var raText by rememberSaveable { mutableStateOf("4.5") }
    var isTnSystem by rememberSaveable { mutableStateOf(false) }

    val ra = (raText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val idnA = rcdMa / 1000.0
    val touchVoltage = ra * idnA
    val maxAllowedRa = 50.0 / idnA
    val safe = touchVoltage <= 50.0
    val statusColor = if (safe) EmeraldTertiary else VoltageDanger
    val tripTimeMs = if (isSelective) "130 – 500 ms (S)" else when (rcdMa) {
        10, 30 -> "≤ 40 ms (5×IΔn)"
        else -> "≤ 300 ms (1×IΔn)"
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionCard {
            SectionHeader(
                title = "Kaçak Akım (RCD) Hesaplayıcı",
                subtitle = "TT / TN güvenlik testi, Tip AC/A/F/B seçimi ve açma süresi",
                icon = Icons.Rounded.Security,
                accentColor = statusColor
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = !isTnSystem, onClick = { isTnSystem = false }, label = { Text("TT Sistem") })
                FilterChip(selected = isTnSystem, onClick = { isTnSystem = true }, label = { Text("TN-S / TN-C-S") })
                FilterChip(
                    selected = isSelective,
                    onClick = { isSelective = !isSelective },
                    label = { Text(if (isSelective) "S-Selektif ✓" else "Standart") }
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ElectricalEngineeringTables.standardRcdMa.forEach { ma ->
                    FilterChip(
                        selected = rcdMa == ma,
                        onClick = { rcdMa = ma },
                        label = { Text("$ma mA") }
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RcdType.entries.forEach { t ->
                    FilterChip(
                        selected = rcdType == t,
                        onClick = { rcdType = t },
                        label = { Text(t.label) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            NumericInputField(
                value = raText,
                onValueChange = { raText = it },
                label = if (isTnSystem) "Çevrim Empedansı (Zs)" else "Ölçülen Topraklama Direnci (RA)",
                suffix = "Ω",
                modifier = Modifier.testTag("rcd_ra_input")
            )
        }

        SectionCard(borderColor = statusColor.copy(alpha = 0.45f)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(138.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(DeepNavyBanner)
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .width(190.dp)
                        .height(115.dp)
                ) {
                    val strokeW = 20f
                    val arcSize = Size(size.width - strokeW, size.width - strokeW)
                    val ratio = (touchVoltage / 75.0).toFloat().coerceIn(0f, 1f)
                    drawArc(
                        color = Color(0xFF334155),
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(strokeW / 2f, strokeW / 2f),
                        size = arcSize,
                        style = Stroke(strokeW, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = statusColor,
                        startAngle = 180f,
                        sweepAngle = 180f * ratio,
                        useCenter = false,
                        topLeft = Offset(strokeW / 2f, strokeW / 2f),
                        size = arcSize,
                        style = Stroke(strokeW, cap = StrokeCap.Round)
                    )
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = 40.dp)
                ) {
                    Text(
                        text = "${formatNumber(touchVoltage, 2)} V",
                        style = MaterialTheme.typography.headlineLarge.copy(fontFamily = JetBrainsMono),
                        color = statusColor
                    )
                    Text(
                        text = if (safe) "GÜVENLİ (UL ≤ 50 V)" else "TEHLİKELİ! (> 50 V)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricResultCard(
                    label = "Üst Direnç Sınırı",
                    value = formatNumber(maxAllowedRa, 0),
                    unit = "Ω",
                    subtitle = "$rcdMa mA için teorik",
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                MetricResultCard(
                    label = "Açma Süresi",
                    value = tripTimeMs,
                    unit = "",
                    subtitle = "${rcdType.label} koruma",
                    accentColor = AmberSecondary,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "${rcdType.label}: ${rcdType.usage}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            FormulaBadge(formula = "TT Şartı: RA × IΔn ≤ 50 V   |   Can Koruma: 30 mA • Yangın: 300 mA")
        }
    }
}

@Composable
private fun ScaleBadge(text: String, ok: Boolean, color: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (ok) color.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, if (ok) color else MaterialTheme.colorScheme.outlineVariant)
    ) {
        Text(
            text = if (ok) "✓ $text" else text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (ok) FontWeight.Bold else FontWeight.Normal,
            color = if (ok) color else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
        )
    }
}
