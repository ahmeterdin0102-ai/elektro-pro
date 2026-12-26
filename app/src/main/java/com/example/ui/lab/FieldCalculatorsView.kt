package com.example.ui.lab

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ElectricMeter
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Power
import androidx.compose.material.icons.rounded.SyncAlt
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.example.ui.theme.EmeraldTertiary
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.VoltageDanger
import com.example.ui.theme.VoltageWarning
import kotlin.math.acos
import kotlin.math.sqrt
import kotlin.math.tan

@Composable
fun FieldCalculatorsView() {
    var calcIdx by rememberSaveable { mutableIntStateOf(0) }
    val options = listOf("Trafo Ik3", "Kompanzasyon", "Jeneratör", "Zs & ATS")

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEachIndexed { i, title ->
                FilterChip(
                    selected = calcIdx == i,
                    onClick = { calcIdx = i },
                    label = { Text(title, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("field_calc_tab_$i")
                )
            }
        }

        when (calcIdx) {
            0 -> TransformerShortCircuitCalc()
            1 -> CompensationCalc()
            2 -> GeneratorSizingCalc()
            3 -> LoopImpedanceAndAtsCalc()
        }
    }
}

@Composable
private fun TransformerShortCircuitCalc() {
    var kvaText by rememberSaveable { mutableStateOf("630") }
    var ukPct by rememberSaveable { mutableFloatStateOf(4.0f) }
    var secondaryV by rememberSaveable { mutableIntStateOf(400) }
    var kappa by rememberSaveable { mutableFloatStateOf(1.8f) }

    val kva = (kvaText.toDoubleOrNull() ?: 630.0).coerceAtLeast(10.0)
    val v = secondaryV.toDouble()
    val inAmp = (kva * 1000.0) / (sqrt(3.0) * v)
    val ik3Ka = (inAmp / (ukPct / 100.0)) / 1000.0
    val ipKa = ik3Ka * sqrt(2.0) * kappa

    val breakerClass = when {
        ik3Ka <= 6.0 -> "6 kA MCB"
        ik3Ka <= 10.0 -> "10 kA MCB / 16 kA MCCB"
        ik3Ka <= 25.0 -> "25–36 kA MCCB"
        ik3Ka <= 36.0 -> "36–50 kA MCCB"
        else -> "50–65 kA+ ACB / TMŞ"
    }

    SectionCard {
        SectionHeader(
            title = "Trafo Kısa Devre Akımı (Ik3 & ip)",
            subtitle = "Şalter kesme kapasitesi (Icu) ön boyutlandırması",
            icon = Icons.Rounded.FlashOn,
            accentColor = VoltageDanger
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("160", "250", "400", "630", "1000", "1600").forEach { p ->
                FilterChip(
                    selected = kvaText == p,
                    onClick = { kvaText = p },
                    label = { Text("$p kVA") }
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumericInputField(
                value = kvaText,
                onValueChange = { kvaText = it },
                label = "Trafo Gücü (Sn)",
                suffix = "kVA",
                modifier = Modifier.weight(1f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                FilterChip(
                    selected = secondaryV == 400,
                    onClick = { secondaryV = 400 },
                    label = { Text("400V") }
                )
                FilterChip(
                    selected = secondaryV == 420,
                    onClick = { secondaryV = 420 },
                    label = { Text("420V") }
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        LabeledSlider(
            label = "Kısa Devre Gerilimi (uk)",
            valueText = "%${formatNumber(ukPct.toDouble(), 1)}",
            value = ukPct,
            onValueChange = { ukPct = it },
            valueRange = 3.0f..8.0f,
            accentColor = VoltageWarning
        )
        LabeledSlider(
            label = "Darbe Katsayısı (κ)",
            valueText = formatNumber(kappa.toDouble(), 2),
            value = kappa,
            onValueChange = { kappa = it },
            valueRange = 1.4f..2.0f
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricResultCard(
                label = "Anma Akımı (In)",
                value = formatNumber(inAmp, 0),
                unit = "A",
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            MetricResultCard(
                label = "3F Kısa Devre (Ik3)",
                value = formatNumber(ik3Ka, 2),
                unit = "kA",
                accentColor = VoltageDanger,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricResultCard(
                label = "Darbe Akımı (ip)",
                value = formatNumber(ipKa, 1),
                unit = "kA",
                accentColor = AmberSecondary,
                modifier = Modifier.weight(1f)
            )
            MetricResultCard(
                label = "Önerilen Kesici",
                value = breakerClass,
                unit = "",
                accentColor = EmeraldTertiary,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(8.dp))
        FormulaBadge(formula = "Ik3 = In / (uk/100)   |   ip = √2 × κ × Ik3   (Bara dibi teorik üst sınır)")
    }
}

@Composable
private fun CompensationCalc() {
    var activeKwText by rememberSaveable { mutableStateOf("100") }
    var cos1 by rememberSaveable { mutableFloatStateOf(0.75f) }
    var cos2 by rememberSaveable { mutableFloatStateOf(0.98f) }

    val pKw = (activeKwText.toDoubleOrNull() ?: 100.0).coerceAtLeast(1.0)
    val c1 = cos1.toDouble().coerceIn(0.4, 0.99)
    val c2 = cos2.toDouble().coerceIn(c1, 0.995)
    val qcKvar = pKw * (tan(acos(c1)) - tan(acos(c2)))
    val s1 = pKw / c1
    val s2 = pKw / c2
    val i1 = (s1 * 1000.0) / (sqrt(3.0) * 400.0)
    val i2 = (s2 * 1000.0) / (sqrt(3.0) * 400.0)
    val currentDropPct = if (i1 > 0) ((i1 - i2) / i1) * 100.0 else 0.0

    SectionCard {
        SectionHeader(
            title = "Kompanzasyon & Güç Faktörü",
            subtitle = "Reaktif güç (kVAr) ve hat akımı düşüşü hesabı",
            icon = Icons.Rounded.ElectricMeter,
            accentColor = EmeraldTertiary
        )
        Spacer(Modifier.height(10.dp))
        NumericInputField(
            value = activeKwText,
            onValueChange = { activeKwText = it },
            label = "Aktif Güç (P)",
            suffix = "kW"
        )
        Spacer(Modifier.height(6.dp))
        LabeledSlider(
            label = "Mevcut cos φ₁",
            valueText = formatNumber(c1, 2),
            value = cos1,
            onValueChange = { cos1 = it },
            valueRange = 0.50f..0.95f,
            accentColor = VoltageWarning
        )
        LabeledSlider(
            label = "Hedef cos φ₂",
            valueText = formatNumber(c2, 2),
            value = cos2,
            onValueChange = { cos2 = it },
            valueRange = 0.90f..0.99f,
            accentColor = EmeraldTertiary
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricResultCard(
                label = "Gerekli Kondansatör (Qc)",
                value = formatNumber(qcKvar, 1),
                unit = "kVAr",
                subtitle = "12 kademeli pano önerilir",
                accentColor = EmeraldTertiary,
                modifier = Modifier.weight(1f)
            )
            MetricResultCard(
                label = "Akım Azalması",
                value = "-%${formatNumber(currentDropPct, 1)}",
                unit = "",
                subtitle = "${formatNumber(i1, 0)} A → ${formatNumber(i2, 0)} A",
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricResultCard(
                label = "Önceki Görünür (S₁)",
                value = formatNumber(s1, 1),
                unit = "kVA",
                accentColor = VoltageWarning,
                modifier = Modifier.weight(1f)
            )
            MetricResultCard(
                label = "Yeni Görünür (S₂)",
                value = formatNumber(s2, 1),
                unit = "kVA",
                accentColor = AmberSecondary,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(8.dp))
        FormulaBadge(formula = "Qc = P × (tan φ₁ − tan φ₂)   |   Harmonik %5+ ise şönt/harmonik filtre reaktörü önerilir")
    }
}

@Composable
private fun GeneratorSizingCalc() {
    var baseKwText by rememberSaveable { mutableStateOf("80") }
    var maxMotorKwText by rememberSaveable { mutableStateOf("22") }
    var startModeIdx by rememberSaveable { mutableIntStateOf(1) } // 0=DOL, 1=Y-Δ, 2=Soft, 3=VFD
    var powerFactor by rememberSaveable { mutableFloatStateOf(0.80f) }

    val startLabels = listOf("DOL (6×)", "Yıldız-Üçgen (2,5×)", "Soft Starter (3×)", "VFD / Sürücü (1,2×)")
    val startMultipliers = listOf(6.0, 2.5, 3.0, 1.2)
    val baseKw = (baseKwText.toDoubleOrNull() ?: 80.0).coerceAtLeast(1.0)
    val motorKw = (maxMotorKwText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val pf = powerFactor.toDouble().coerceAtLeast(0.6)

    val runningKva = (baseKw + motorKw) / pf
    val startingPeakKva = (baseKw / pf) + ((motorKw / pf) * startMultipliers[startModeIdx])
    val designKva = maxOf(runningKva * 1.15, startingPeakKva * 0.80)
    val stdGens = listOf(22, 33, 45, 65, 85, 110, 140, 165, 220, 275, 330, 400, 500, 650, 825, 1000, 1250)
    val recommendedGen = stdGens.firstOrNull { it >= designKva } ?: designKva.toInt()

    SectionCard {
        SectionHeader(
            title = "Motor Kalkışlı Jeneratör Güç Seçimi",
            subtitle = "Sürekli talep + en büyük motor kalkış piki hesabı",
            icon = Icons.Rounded.Power,
            accentColor = AmberSecondary
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumericInputField(
                value = baseKwText,
                onValueChange = { baseKwText = it },
                label = "Baz Tesis Yükü",
                suffix = "kW",
                modifier = Modifier.weight(1f)
            )
            NumericInputField(
                value = maxMotorKwText,
                onValueChange = { maxMotorKwText = it },
                label = "En Büyük Motor",
                suffix = "kW",
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            startLabels.forEachIndexed { idx, lbl ->
                FilterChip(
                    selected = startModeIdx == idx,
                    onClick = { startModeIdx = idx },
                    label = { Text(lbl, maxLines = 1) }
                )
            }
        }
        LabeledSlider(
            label = "Jeneratör Güç Faktörü (cos φ)",
            valueText = formatNumber(pf, 2),
            value = powerFactor,
            onValueChange = { powerFactor = it },
            valueRange = 0.70f..0.95f
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricResultCard(
                label = "Sürekli Güç",
                value = formatNumber(runningKva, 0),
                unit = "kVA",
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            MetricResultCard(
                label = "Kalkış Pik Yükü",
                value = formatNumber(startingPeakKva, 0),
                unit = "kVA",
                accentColor = VoltageWarning,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(8.dp))
        MetricResultCard(
            label = "Önerilen Standart Jeneratör (Standby)",
            value = "$recommendedGen",
            unit = "kVA",
            subtitle = "Gerilim düşümü %15–20 sınırı & sürekli çalışma marjı ile",
            accentColor = EmeraldTertiary,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun LoopImpedanceAndAtsCalc() {
    var curveIdx by rememberSaveable { mutableIntStateOf(0) } // B, C, D
    var breakerIn by rememberSaveable { mutableIntStateOf(16) }
    var measuredZsText by rememberSaveable { mutableStateOf("1.65") }
    var gridSystemIdx by rememberSaveable { mutableIntStateOf(0) } // TT, TN-C-S, TN-S
    var genNeutralBonded by rememberSaveable { mutableStateOf(true) }

    val curves = listOf("B (5×In)" to 5.0, "C (10×In)" to 10.0, "D (20×In)" to 20.0)
    val ia = breakerIn * curves[curveIdx].second
    val maxZs = 230.0 / ia
    val measuredZs = measuredZsText.toDoubleOrNull() ?: 0.0
    val zsPass = measuredZs in 0.01..maxZs
    val estimatedIk = if (measuredZs > 0.01) 230.0 / measuredZs else 0.0

    val gridName = listOf("TT", "TN-C-S", "TN-S")[gridSystemIdx]
    val atsPoles = if (genNeutralBonded || gridName == "TT") "4 Kutuplu ATS (Nötr Kesmeli)" else "3 Kutuplu veya 4 Kutuplu ATS"
    val atsAdvice = when {
        gridName == "TT" && genNeutralBonded -> "Şebeke ve jeneratör nötrleri ayrı tutulmalıdır. 4P ATS kullanın; jeneratör gövde-nötr köprüsü şebeke RCD'sinden önce kalmalıdır."
        genNeutralBonded -> "İki topraklanmış nötr kaynağının paralel kalmaması için 4P ATS zorunludur; aksi halde dolaşım akımı ve RCD açmaları oluşur."
        else -> "Jeneratör nötrü yüzerse yıldız noktası şebeke üzerinden referans alır; şebeke nötrü koptuğunda jeneratör koruma empedansı (Zs) mutlaka doğrulanmalıdır."
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionCard {
            SectionHeader(
                title = "Arıza Döngü Empedansı (Zs) Kontrolü",
                subtitle = "TN Sistem otomatik kesme: Zs × Ia ≤ U0 (230 V)",
                icon = Icons.Rounded.Bolt,
                accentColor = if (zsPass) EmeraldTertiary else VoltageDanger
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                curves.forEachIndexed { idx, (lbl, _) ->
                    FilterChip(
                        selected = curveIdx == idx,
                        onClick = { curveIdx = idx },
                        label = { Text(lbl) }
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(10, 16, 20, 25, 32, 40, 63).forEach { a ->
                    FilterChip(
                        selected = breakerIn == a,
                        onClick = { breakerIn = a },
                        label = { Text("${a}A") }
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            NumericInputField(
                value = measuredZsText,
                onValueChange = { measuredZsText = it },
                label = "Ölçülen Zs Değeri",
                suffix = "Ω"
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricResultCard(
                    label = "Maksimum İzinli Zs",
                    value = formatNumber(maxZs, 2),
                    unit = "Ω",
                    subtitle = "Ia = ${ia.toInt()} A",
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                MetricResultCard(
                    label = "Değerlendirme",
                    value = if (zsPass) "UYGUN" else "YÜKSEK",
                    unit = "",
                    subtitle = "Ik ≈ ${estimatedIk.toInt()} A",
                    accentColor = if (zsPass) EmeraldTertiary else VoltageDanger,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        SectionCard {
            SectionHeader(
                title = "ATS & Jeneratör Topraklama Karar Tablosu",
                subtitle = "3 Kutuplu vs 4 Kutuplu transfer şalter seçimi",
                icon = Icons.Rounded.SyncAlt,
                accentColor = AmberSecondary
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("TT", "TN-C-S", "TN-S").forEachIndexed { idx, s ->
                    FilterChip(
                        selected = gridSystemIdx == idx,
                        onClick = { gridSystemIdx = idx },
                        label = { Text(s) }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = genNeutralBonded,
                    onClick = { genNeutralBonded = true },
                    label = { Text("Jeneratör Nötr Köprülü") }
                )
                FilterChip(
                    selected = !genNeutralBonded,
                    onClick = { genNeutralBonded = false },
                    label = { Text("Yüzer Nötr") }
                )
            }
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = AmberSecondary.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, AmberSecondary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = atsPoles,
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
                        fontWeight = FontWeight.Bold,
                        color = AmberSecondary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(atsAdvice, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}
