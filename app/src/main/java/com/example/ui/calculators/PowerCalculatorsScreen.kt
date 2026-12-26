package com.example.ui.calculators

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ElectricMeter
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.FormulaBadge
import com.example.ui.components.LabeledSlider
import com.example.ui.components.MetricResultCard
import com.example.ui.components.NumericInputField
import com.example.ui.components.SectionCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.formatCurrencyDecimals
import com.example.ui.components.formatNumber
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.EmeraldTertiary
import com.example.ui.theme.VoltageDanger
import kotlin.math.acos
import kotlin.math.sqrt
import kotlin.math.tan

@Composable
fun PowerCalculatorsScreen(
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf("Güç (1F / 3F)", "Kompanzasyon", "Ohm Yasası")

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Güç Hesaplamaları",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Aktif, reaktif, görünür güç, akım ve kompanzasyon analizleri",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tabs.forEachIndexed { index, label ->
                    FilterChip(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        label = { Text(label, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("power_tab_$index")
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> item { PowerThreePhaseCard() }
            1 -> item { CompensationCard() }
            2 -> item { OhmLawCard() }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun PowerThreePhaseCard() {
    var isThreePhase by rememberSaveable { mutableStateOf(true) }
    var voltageText by rememberSaveable { mutableStateOf("400") }
    var currentText by rememberSaveable { mutableStateOf("32") }
    var cosPhi by rememberSaveable { mutableFloatStateOf(0.85f) }
    var hoursPerDay by rememberSaveable { mutableFloatStateOf(8f) }
    var unitPriceText by rememberSaveable { mutableStateOf("3.24") }

    val voltage = voltageText.toDoubleOrNull() ?: if (isThreePhase) 400.0 else 230.0
    val current = currentText.toDoubleOrNull() ?: 0.0
    val unitPrice = unitPriceText.toDoubleOrNull() ?: 3.24
    val pf = cosPhi.toDouble().coerceIn(0.1, 1.0)
    val sinPhi = sqrt((1.0 - pf * pf).coerceAtLeast(0.0))

    val phaseFactor = if (isThreePhase) sqrt(3.0) else 1.0
    val apparentKva = (phaseFactor * voltage * current) / 1000.0
    val activeKw = apparentKva * pf
    val reactiveKvar = apparentKva * sinPhi
    val monthlyKwh = activeKw * hoursPerDay * 30.0
    val monthlyCost = monthlyKwh * unitPrice

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionCard {
            SectionHeader(
                title = "Şebeke Tipi & Giriş Değerleri",
                icon = Icons.Rounded.Bolt,
                accentColor = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !isThreePhase,
                    onClick = {
                        isThreePhase = false
                        voltageText = "230"
                    },
                    label = { Text("Monofaze (1F - 230V)") },
                    modifier = Modifier.testTag("phase_single")
                )
                FilterChip(
                    selected = isThreePhase,
                    onClick = {
                        isThreePhase = true
                        voltageText = "400"
                    },
                    label = { Text("Trifaze (3F - 400V)") },
                    modifier = Modifier.testTag("phase_three")
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NumericInputField(
                    value = voltageText,
                    onValueChange = { voltageText = it },
                    label = "Gerilim (U)",
                    suffix = "V",
                    modifier = Modifier.weight(1f)
                )
                NumericInputField(
                    value = currentText,
                    onValueChange = { currentText = it },
                    label = "Akım (I)",
                    suffix = "A",
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            LabeledSlider(
                label = "Güç Katsayısı (cos φ)",
                valueText = formatNumber(pf, 2),
                value = cosPhi,
                onValueChange = { cosPhi = it },
                valueRange = 0.50f..1.00f,
                accentColor = if (pf >= 0.90) EmeraldTertiary else AmberSecondary
            )
            LabeledSlider(
                label = "Günlük Çalışma Süresi",
                valueText = "${hoursPerDay.toInt()} saat",
                value = hoursPerDay,
                onValueChange = { hoursPerDay = it },
                valueRange = 1f..24f
            )
            NumericInputField(
                value = unitPriceText,
                onValueChange = { unitPriceText = it },
                label = "2026 Elektrik Birim Fiyatı",
                suffix = "₺/kWh"
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Düşük 3,24" to "3.24", "Yüksek 4,86" to "4.86", "SKTT 6,84" to "6.84").forEach { (lbl, p) ->
                    FilterChip(
                        selected = unitPriceText == p,
                        onClick = { unitPriceText = p },
                        label = { Text(lbl, maxLines = 1) }
                    )
                }
            }
        }

        SectionCard {
            SectionHeader(
                title = "Hesaplanan Güç Üçgeni",
                subtitle = if (isThreePhase) "3 Fazlı Sistem Sonuçları" else "1 Fazlı Sistem Sonuçları",
                icon = Icons.Rounded.ElectricMeter,
                accentColor = EmeraldTertiary
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricResultCard(
                    label = "Aktif Güç (P)",
                    value = formatNumber(activeKw, 2),
                    unit = "kW",
                    accentColor = EmeraldTertiary,
                    modifier = Modifier.weight(1f)
                )
                MetricResultCard(
                    label = "Görünür Güç (S)",
                    value = formatNumber(apparentKva, 2),
                    unit = "kVA",
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricResultCard(
                    label = "Reaktif Güç (Q)",
                    value = formatNumber(reactiveKvar, 2),
                    unit = "kVAr",
                    accentColor = AmberSecondary,
                    modifier = Modifier.weight(1f)
                )
                MetricResultCard(
                    label = "Aylık Tüketim",
                    value = formatNumber(monthlyKwh, 0),
                    unit = "kWh",
                    subtitle = formatCurrencyDecimals(monthlyCost),
                    accentColor = if (pf < 0.85) VoltageDanger else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            FormulaBadge(
                formula = if (isThreePhase) {
                    "P = √3 × U × I × cosφ   |   Q = √3 × U × I × sinφ   |   S = √3 × U × I"
                } else {
                    "P = U × I × cosφ   |   Q = U × I × sinφ   |   S = U × I"
                }
            )
        }
    }
}

@Composable
private fun CompensationCard() {
    var activePowerText by rememberSaveable { mutableStateOf("100") }
    var currentCosPhi by rememberSaveable { mutableFloatStateOf(0.72f) }
    var targetCosPhi by rememberSaveable { mutableFloatStateOf(0.95f) }

    val activeKw = activePowerText.toDoubleOrNull() ?: 0.0
    val phi1 = acos(currentCosPhi.toDouble().coerceIn(0.4, 0.999))
    val phi2 = acos(targetCosPhi.toDouble().coerceIn(0.8, 0.999))
    val requiredKvar = (activeKw * (tan(phi1) - tan(phi2))).coerceAtLeast(0.0)
    val oldKva = activeKw / currentCosPhi.toDouble().coerceAtLeast(0.1)
    val newKva = activeKw / targetCosPhi.toDouble().coerceAtLeast(0.1)
    val savingPercent = if (oldKva > 0) ((oldKva - newKva) / oldKva) * 100.0 else 0.0

    val ratio = if (activeKw > 0) (requiredKvar / activeKw) * 100.0 else 0.0
    val reactivePenaltyRisk = ratio > 20.0 && currentCosPhi < 0.98f

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionCard {
            SectionHeader(
                title = "Reaktif Güç Kompanzasyon Hesabı",
                subtitle = "EPDK endüktif ceza sınırına göre kondansatör seçimi",
                icon = Icons.Rounded.Tune,
                accentColor = AmberSecondary
            )
            Spacer(Modifier.height(10.dp))
            NumericInputField(
                value = activePowerText,
                onValueChange = { activePowerText = it },
                label = "Aktif Güç (P)",
                suffix = "kW"
            )
            Spacer(Modifier.height(10.dp))
            LabeledSlider(
                label = "Mevcut cos φ₁",
                valueText = formatNumber(currentCosPhi.toDouble(), 2),
                value = currentCosPhi,
                onValueChange = { currentCosPhi = it },
                valueRange = 0.50f..0.98f,
                accentColor = if (currentCosPhi < 0.90f) VoltageDanger else AmberSecondary
            )
            LabeledSlider(
                label = "Hedef cos φ₂",
                valueText = formatNumber(targetCosPhi.toDouble(), 2),
                value = targetCosPhi,
                onValueChange = { targetCosPhi = it },
                valueRange = 0.85f..0.99f,
                accentColor = EmeraldTertiary
            )
        }

        SectionCard {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricResultCard(
                    label = "Gerekli Kondansatör (Qc)",
                    value = formatNumber(requiredKvar, 1),
                    unit = "kVAr",
                    accentColor = AmberSecondary,
                    modifier = Modifier.weight(1f)
                )
                MetricResultCard(
                    label = "Kapasite Tasarrufu",
                    value = "%${formatNumber(savingPercent, 1)}",
                    unit = "",
                    subtitle = "${formatNumber(oldKva, 1)} → ${formatNumber(newKva, 1)} kVA",
                    accentColor = EmeraldTertiary,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = if (reactivePenaltyRisk) {
                    "Uyarı: Mevcut cos φ değeriyle endüktif/aktif oranı %20 sınırını aşabilir. Kademeli otomatik kompanzasyon panosu önerilir."
                } else {
                    "İyi durum: Güç katsayınız yüksek ve şebeke verimliliği uygun aralıktadır."
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (reactivePenaltyRisk) VoltageDanger else EmeraldTertiary
            )
            Spacer(Modifier.height(8.dp))
            FormulaBadge(formula = "Qc = P × (tan(φ₁) − tan(φ₂))   [kVAr]")
        }
    }
}

@Composable
private fun OhmLawCard() {
    var voltageText by rememberSaveable { mutableStateOf("230") }
    var resistanceText by rememberSaveable { mutableStateOf("14.375") }

    val voltage = voltageText.toDoubleOrNull() ?: 0.0
    val resistance = resistanceText.toDoubleOrNull() ?: 1.0
    val current = if (resistance > 0) voltage / resistance else 0.0
    val power = voltage * current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionCard {
            SectionHeader(
                title = "Ohm Yasası Hesaplayıcı",
                subtitle = "Gerilim (V) ve dirençten (Ω) akım ve güç hesabı",
                icon = Icons.Rounded.Speed,
                accentColor = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NumericInputField(
                    value = voltageText,
                    onValueChange = { voltageText = it },
                    label = "Gerilim (V)",
                    suffix = "V",
                    modifier = Modifier.weight(1f)
                )
                NumericInputField(
                    value = resistanceText,
                    onValueChange = { resistanceText = it },
                    label = "Direnç (R)",
                    suffix = "Ω",
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricResultCard(
                    label = "Akım (I)",
                    value = formatNumber(current, 2),
                    unit = "A",
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                MetricResultCard(
                    label = "Güç (P)",
                    value = formatNumber(power, 1),
                    unit = "W",
                    accentColor = AmberSecondary,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            FormulaBadge(formula = "V = I × R   |   I = V / R   |   P = V × I = I² × R")
        }
    }
}
