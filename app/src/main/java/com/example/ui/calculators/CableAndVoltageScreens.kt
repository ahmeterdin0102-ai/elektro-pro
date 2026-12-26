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
import androidx.compose.material.icons.rounded.Cable
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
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
import com.example.ui.components.formatCurrency
import com.example.ui.components.formatNumber
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.DeepNavyBanner
import com.example.ui.theme.EmeraldTertiary
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.VoltageDanger
import com.example.ui.theme.VoltageWarning

@Composable
fun CableSectionCalculatorView() {
    var isThreePhase by rememberSaveable { mutableStateOf(true) }
    var isCopper by rememberSaveable { mutableStateOf(true) }
    var method by rememberSaveable { mutableStateOf(InstallMethod.CONDUIT) }
    var loadCategory by rememberSaveable { mutableStateOf(LoadCategory.MOTOR) }
    var powerKwText by rememberSaveable { mutableStateOf("15") }
    var lengthText by rememberSaveable { mutableStateOf("35") }
    var cosPhi by rememberSaveable { mutableFloatStateOf(0.85f) }
    var ambientTemp by rememberSaveable { mutableFloatStateOf(30f) }
    var groupedCircuits by rememberSaveable { mutableIntStateOf(1) }

    val powerW = (powerKwText.toDoubleOrNull() ?: 0.0) * 1000.0
    val lengthM = (lengthText.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.5)
    val voltage = if (isThreePhase) 400.0 else 230.0
    val ib = ElectricalEngineeringTables.designCurrent(powerW, voltage, cosPhi.toDouble(), isThreePhase)

    val kTemp = ElectricalEngineeringTables.tempFactor(ambientTemp.toDouble())
    val kGroup = ElectricalEngineeringTables.groupFactor(groupedCircuits)
    val combinedDerating = (kTemp * kGroup).coerceAtLeast(0.35)
    val requiredBaseAmpacity = ib / combinedDerating

    val recommendedCable = ElectricalEngineeringTables.cableRatings.firstOrNull { rating ->
        val izBase = ElectricalEngineeringTables.baseAmpacity(rating, method, isCopper)
        val drop = ElectricalEngineeringTables.voltageDropPercent(powerW, lengthM, rating.sectionMm2, voltage, isCopper, isThreePhase)
        izBase >= requiredBaseAmpacity && drop <= loadCategory.maxDropPercent
    } ?: ElectricalEngineeringTables.cableRatings.last()

    val deratedIz = ElectricalEngineeringTables.baseAmpacity(recommendedCable, method, isCopper) * combinedDerating
    val actualDrop = ElectricalEngineeringTables.voltageDropPercent(
        powerW, lengthM, recommendedCable.sectionMm2, voltage, isCopper, isThreePhase
    )
    val recommendedBreaker = ElectricalEngineeringTables.standardBreakersA
        .firstOrNull { it >= ib && it <= deratedIz }
        ?: ElectricalEngineeringTables.standardBreakersA.lastOrNull { it <= deratedIz } ?: 16

    val loadUtilization = if (deratedIz > 0) (ib / deratedIz).toFloat().coerceIn(0f, 1.2f) else 0f
    val compliant = ib <= deratedIz && actualDrop <= loadCategory.maxDropPercent

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionCard {
            SectionHeader(
                title = "Kablo Kesiti Hesaplayıcı",
                subtitle = "Akım taşıma, sıcaklık ve gruplama düzeltme faktörlü (IEC 60364 / İç Tes.)",
                icon = Icons.Rounded.Cable,
                accentColor = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = !isThreePhase,
                    onClick = { isThreePhase = false },
                    label = { Text("1F - 230V") },
                    modifier = Modifier.testTag("cable_1f")
                )
                FilterChip(
                    selected = isThreePhase,
                    onClick = { isThreePhase = true },
                    label = { Text("3F - 400V") },
                    modifier = Modifier.testTag("cable_3f")
                )
                FilterChip(
                    selected = isCopper,
                    onClick = { isCopper = true },
                    label = { Text("Bakır (Cu)") }
                )
                FilterChip(
                    selected = !isCopper,
                    onClick = { isCopper = false },
                    label = { Text("Alüminyum") }
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                InstallMethod.entries.forEach { m ->
                    FilterChip(
                        selected = method == m,
                        onClick = { method = m },
                        label = { Text(m.shortLabel, maxLines = 1) }
                    )
                }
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
                        label = { Text("${cat.label} (≤%${formatNumber(cat.maxDropPercent, 1)})", maxLines = 1) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NumericInputField(
                    value = powerKwText,
                    onValueChange = { powerKwText = it },
                    label = "Güç (P)",
                    suffix = "kW",
                    modifier = Modifier
                        .weight(1f)
                        .testTag("cable_power_input")
                )
                NumericInputField(
                    value = lengthText,
                    onValueChange = { lengthText = it },
                    label = "Hat Boyu (L)",
                    suffix = "m",
                    modifier = Modifier
                        .weight(1f)
                        .testTag("cable_length_input")
                )
            }
            Spacer(Modifier.height(8.dp))
            LabeledSlider(
                label = "Güç Katsayısı (cos φ)",
                valueText = formatNumber(cosPhi.toDouble(), 2),
                value = cosPhi,
                onValueChange = { cosPhi = it },
                valueRange = 0.60f..1.00f
            )
            LabeledSlider(
                label = "Ortam Sıcaklığı (k₁=${formatNumber(kTemp, 2)})",
                valueText = "${ambientTemp.toInt()} °C",
                value = ambientTemp,
                onValueChange = { ambientTemp = it },
                valueRange = 20f..55f,
                accentColor = if (ambientTemp > 35f) VoltageWarning else MaterialTheme.colorScheme.primary
            )
            LabeledSlider(
                label = "Yan Yana Devre Sayısı (k₂=${formatNumber(kGroup, 2)})",
                valueText = "$groupedCircuits devre",
                value = groupedCircuits.toFloat(),
                onValueChange = { groupedCircuits = it.toInt().coerceIn(1, 8) },
                valueRange = 1f..8f,
                steps = 6
            )
        }

        // Result Screen
        SectionCard(borderColor = (if (compliant) EmeraldTertiary else VoltageDanger).copy(alpha = 0.45f)) {
            SectionHeader(
                title = "Önerilen Kablo ve Kontrol Sonucu",
                subtitle = "Toplam düzeltme katsayısı: k = ${formatNumber(combinedDerating, 2)}",
                icon = Icons.Rounded.ElectricBolt,
                accentColor = if (compliant) EmeraldTertiary else VoltageDanger
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricResultCard(
                    label = "Önerilen Kesit",
                    value = formatNumber(recommendedCable.sectionMm2, if (recommendedCable.sectionMm2 < 3) 1 else 0),
                    unit = "mm²",
                    subtitle = "${if (isCopper) "Bakır" else "Alüminyum"} • ${if (isThreePhase) "5×" else "3×"}${formatNumber(recommendedCable.sectionMm2, if (recommendedCable.sectionMm2 < 3) 1 else 0)}",
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                MetricResultCard(
                    label = "Düzeltilmiş Kapasite (Iz)",
                    value = formatNumber(deratedIz, 1),
                    unit = "A",
                    subtitle = "İşletme Ib: ${formatNumber(ib, 1)} A",
                    accentColor = EmeraldTertiary,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricResultCard(
                    label = "Gerilim Düşümü",
                    value = "%${formatNumber(actualDrop, 2)}",
                    unit = "",
                    subtitle = "Sınır: ≤ %${formatNumber(loadCategory.maxDropPercent, 1)}",
                    accentColor = if (actualDrop <= loadCategory.maxDropPercent) EmeraldTertiary else VoltageDanger,
                    modifier = Modifier.weight(1f)
                )
                MetricResultCard(
                    label = "Uygun Sigorta (In)",
                    value = "$recommendedBreaker",
                    unit = "A",
                    subtitle = "${loadCategory.suggestedCurve} Eğrisi önerilir",
                    accentColor = AmberSecondary,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Kablo Doluluk Oranı (Ib / Iz)", style = MaterialTheme.typography.bodySmall)
                Text(
                    "%${(loadUtilization * 100).toInt()}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (loadUtilization <= 0.85f) EmeraldTertiary else if (loadUtilization <= 1f) VoltageWarning else VoltageDanger
                )
            }
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { loadUtilization.coerceIn(0f, 1f) },
                color = if (loadUtilization <= 0.85f) EmeraldTertiary else if (loadUtilization <= 1f) VoltageWarning else VoltageDanger,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(50))
            )
            Spacer(Modifier.height(10.dp))
            FormulaBadge(formula = "Iz_düzeltilmiş = Iz_tablo × k₁ × k₂   |   Ib ≤ In ≤ Iz_düzeltilmiş")
        }

        // Quick nearby ampacity table
        SectionCard {
            Text(
                text = "Karşılaştırmalı Kesit Tablosu (${method.shortLabel})",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            val recIndex = ElectricalEngineeringTables.cableRatings.indexOf(recommendedCable)
            val window = ElectricalEngineeringTables.cableRatings.subList(
                (recIndex - 1).coerceAtLeast(0),
                (recIndex + 3).coerceAtMost(ElectricalEngineeringTables.cableRatings.size)
            )
            window.forEach { r ->
                val iz = ElectricalEngineeringTables.baseAmpacity(r, method, isCopper) * combinedDerating
                val e = ElectricalEngineeringTables.voltageDropPercent(powerW, lengthM, r.sectionMm2, voltage, isCopper, isThreePhase)
                val isSelected = r == recommendedCable
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else Color.Transparent,
                    border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "${formatNumber(r.sectionMm2, if (r.sectionMm2 < 3) 1 else 0)} mm²",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                        Text("Iz: ${formatNumber(iz, 1)} A", style = MaterialTheme.typography.labelMedium)
                        Text(
                            "%e: ${formatNumber(e, 2)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (e <= loadCategory.maxDropPercent) EmeraldTertiary else VoltageDanger
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VoltageDropCalculatorView() {
    var isThreePhase by rememberSaveable { mutableStateOf(false) }
    var isCopper by rememberSaveable { mutableStateOf(true) }
    var loadCategory by rememberSaveable { mutableStateOf(LoadCategory.SOCKET) }
    var powerKwText by rememberSaveable { mutableStateOf("5.5") }
    var lengthText by rememberSaveable { mutableStateOf("45") }
    var sectionIndex by rememberSaveable { mutableIntStateOf(2) } // 4 mm²
    var cosPhi by rememberSaveable { mutableFloatStateOf(0.90f) }
    var dailyHours by rememberSaveable { mutableFloatStateOf(6f) }

    val selectedRating = ElectricalEngineeringTables.cableRatings[sectionIndex.coerceIn(0, ElectricalEngineeringTables.cableRatings.lastIndex)]
    val powerW = (powerKwText.toDoubleOrNull() ?: 0.0) * 1000.0
    val lengthM = (lengthText.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.5)
    val voltage = if (isThreePhase) 400.0 else 230.0
    val dropPercent = ElectricalEngineeringTables.voltageDropPercent(
        powerW, lengthM, selectedRating.sectionMm2, voltage, isCopper, isThreePhase
    )
    val dropVolts = voltage * (dropPercent / 100.0)
    val endVoltage = (voltage - dropVolts).coerceAtLeast(0.0)
    val current = ElectricalEngineeringTables.designCurrent(powerW, voltage, cosPhi.toDouble(), isThreePhase)
    val lossW = ElectricalEngineeringTables.linePowerLossW(current, lengthM, selectedRating.sectionMm2, isCopper, isThreePhase)
    val annualLossCost = (lossW / 1000.0) * dailyHours * 365.0 * 4.86 // 2026 yüksek kademe

    val compliant = dropPercent <= loadCategory.maxDropPercent
    val nextSafeCable = ElectricalEngineeringTables.cableRatings.firstOrNull { r ->
        ElectricalEngineeringTables.voltageDropPercent(powerW, lengthM, r.sectionMm2, voltage, isCopper, isThreePhase) <= loadCategory.maxDropPercent
    }
    val statusColor = when {
        dropPercent <= loadCategory.maxDropPercent * 0.75 -> EmeraldTertiary
        dropPercent <= loadCategory.maxDropPercent -> AmberSecondary
        else -> VoltageDanger
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionCard {
            SectionHeader(
                title = "Gerilim Düşümü Hesaplayıcı",
                subtitle = "İç Tesisler Md. 57 — Hat sonu voltajı ve yıllık kablo kayıp analizi",
                icon = Icons.Rounded.TrendingDown,
                accentColor = statusColor
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = !isThreePhase, onClick = { isThreePhase = false }, label = { Text("1F - 230V") })
                FilterChip(selected = isThreePhase, onClick = { isThreePhase = true }, label = { Text("3F - 400V") })
                FilterChip(selected = isCopper, onClick = { isCopper = true }, label = { Text("Bakır") })
                FilterChip(selected = !isCopper, onClick = { isCopper = false }, label = { Text("Alüminyum") })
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
                        label = { Text("${cat.label} (≤%${formatNumber(cat.maxDropPercent, 1)})") }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NumericInputField(
                    value = powerKwText,
                    onValueChange = { powerKwText = it },
                    label = "Yük Gücü",
                    suffix = "kW",
                    modifier = Modifier.weight(1f)
                )
                NumericInputField(
                    value = lengthText,
                    onValueChange = { lengthText = it },
                    label = "Mesafe (L)",
                    suffix = "m",
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(8.dp))
            LabeledSlider(
                label = "Seçili Kablo Kesiti",
                valueText = "${formatNumber(selectedRating.sectionMm2, if (selectedRating.sectionMm2 < 3) 1 else 0)} mm²",
                value = sectionIndex.toFloat(),
                onValueChange = { sectionIndex = it.toInt().coerceIn(0, ElectricalEngineeringTables.cableRatings.lastIndex) },
                valueRange = 0f..(ElectricalEngineeringTables.cableRatings.lastIndex.toFloat()),
                steps = ElectricalEngineeringTables.cableRatings.size - 2
            )
            LabeledSlider(
                label = "cos φ",
                valueText = formatNumber(cosPhi.toDouble(), 2),
                value = cosPhi,
                onValueChange = { cosPhi = it },
                valueRange = 0.65f..1.00f
            )
            LabeledSlider(
                label = "Günlük Çalışma (Kayıp hesabı)",
                valueText = "${dailyHours.toInt()} saat",
                value = dailyHours,
                onValueChange = { dailyHours = it },
                valueRange = 1f..24f
            )
        }

        // Visual Gauge Card
        SectionCard(borderColor = statusColor.copy(alpha = 0.45f)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(145.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(DeepNavyBanner)
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .width(190.dp)
                        .height(120.dp)
                ) {
                    val strokeW = 22f
                    val arcSize = Size(size.width - strokeW, (size.width - strokeW))
                    val topLeft = Offset(strokeW / 2f, strokeW / 2f)
                    val maxGauge = (loadCategory.maxDropPercent * 2.0).coerceAtLeast(3.0)
                    val ratio = (dropPercent / maxGauge).toFloat().coerceIn(0f, 1f)

                    drawArc(
                        color = Color(0xFF334155),
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(strokeW, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = statusColor,
                        startAngle = 180f,
                        sweepAngle = 180f * ratio,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(strokeW, cap = StrokeCap.Round)
                    )
                    // Threshold tick at 50% (which equals maxDropPercent)
                    val midX = size.width / 2f
                    drawLine(Color.White, Offset(midX, 0f), Offset(midX, strokeW + 8f), 4f)
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = 42.dp)
                ) {
                    Text(
                        text = "%${formatNumber(dropPercent, 2)}",
                        style = MaterialTheme.typography.headlineLarge.copy(fontFamily = JetBrainsMono),
                        color = statusColor
                    )
                    Text(
                        text = if (compliant) "UYGUN (Sınır ≤ %${formatNumber(loadCategory.maxDropPercent, 1)})" else "SINIR AŞILDI!",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricResultCard(
                    label = "Hat Sonu Gerilimi",
                    value = formatNumber(endVoltage, 1),
                    unit = "V",
                    subtitle = "Kayıp: −${formatNumber(dropVolts, 1)} V",
                    accentColor = statusColor,
                    modifier = Modifier.weight(1f)
                )
                MetricResultCard(
                    label = "Hat Isı Kaybı",
                    value = formatNumber(lossW, 1),
                    unit = "W",
                    subtitle = "Yıllık: ${formatCurrency(annualLossCost)}",
                    accentColor = AmberSecondary,
                    modifier = Modifier.weight(1f)
                )
            }
            if (!compliant && nextSafeCable != null) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = VoltageDanger.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, VoltageDanger.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Öneri: %${formatNumber(loadCategory.maxDropPercent, 1)} sınırını sağlamak için kesiti en az ${formatNumber(nextSafeCable.sectionMm2, if (nextSafeCable.sectionMm2 < 3) 1 else 0)} mm² değerine yükseltin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VoltageDanger,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            FormulaBadge(
                formula = if (isThreePhase) "%e = (100×P×L)/(k×S×U²)   |   P_kayıp = 3×I²×R"
                else "%e = (200×P×L)/(k×S×U²)   |   P_kayıp = 2×I²×R"
            )
        }
    }
}
