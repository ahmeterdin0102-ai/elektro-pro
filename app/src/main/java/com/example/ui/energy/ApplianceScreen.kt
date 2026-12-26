package com.example.ui.energy

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Kitchen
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
import com.example.ui.components.formatCurrencyDecimals
import com.example.ui.components.formatNumber
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.EmeraldTertiary

private data class ClimateZone(val name: String, val factor: Double)
private data class AppliancePreset(val name: String, val avgWatts: Double, val defaultHours: Float)

private val climateZones = listOf(
    ClimateZone("Akdeniz", 445.0),
    ClimateZone("Güneydoğu", 460.0),
    ClimateZone("Ege", 425.0),
    ClimateZone("İç Anadolu", 385.0),
    ClimateZone("Marmara", 395.0),
    ClimateZone("Karadeniz", 365.0),
    ClimateZone("Doğu Anadolu", 345.0)
)

private val appliancePresets = listOf(
    AppliancePreset("Buzdolabı", 140.0, 24f),
    AppliancePreset("Çamaşır Mak.", 1900.0, 1.5f),
    AppliancePreset("Bulaşık Mak.", 1800.0, 1.5f),
    AppliancePreset("Fırın", 2200.0, 1.0f),
    AppliancePreset("Kurutma Mak.", 2400.0, 1.2f),
    AppliancePreset("TV (LED 55\")", 110.0, 5.0f),
    AppliancePreset("Ütü", 2200.0, 0.5f)
)

@Composable
fun ApplianceScreen(
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Beyaz Eşya ve Klima",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Oda hacmine ve iklime göre BTU seçimi, cihaz tüketim ve fatura analizi",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    label = { Text("Klima BTU Hesabı") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("appliance_tab_ac")
                )
                FilterChip(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    label = { Text("Beyaz Eşya Tüketimi") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("appliance_tab_whitegoods")
                )
            }
        }

        if (selectedTab == 0) {
            item { AirConditionerCalculator() }
        } else {
            item { WhiteGoodsCalculator() }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun AirConditionerCalculator() {
    var areaText by rememberSaveable { mutableStateOf("28") }
    var ceilingHeight by rememberSaveable { mutableFloatStateOf(2.7f) }
    var regionIndex by rememberSaveable { mutableIntStateOf(0) }
    var peopleCount by rememberSaveable { mutableIntStateOf(3) }
    var sunExposureIndex by rememberSaveable { mutableIntStateOf(1) } // 0=Gölge, 1=Normal, 2=Güneşli/Çatı
    var hoursPerDay by rememberSaveable { mutableFloatStateOf(6f) }
    var unitPriceText by rememberSaveable { mutableStateOf("4.86") }

    val area = (areaText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val unitPrice = unitPriceText.toDoubleOrNull() ?: 4.86
    val heightMultiplier = (ceilingHeight / 2.7).coerceAtLeast(0.85)
    val sunMultiplier = when (sunExposureIndex) {
        0 -> 0.92
        1 -> 1.00
        else -> 1.15
    }
    val rawBtu = (area * climateZones[regionIndex].factor * heightMultiplier * sunMultiplier) + (peopleCount * 600.0)
    val standardBtu = listOf(9000, 12000, 18000, 24000, 30000, 36000, 48000)
        .firstOrNull { it >= rawBtu * 0.95 } ?: 48000

    // Inverter average electrical input power (~cooling kW / SEER average)
    val coolingKw = standardBtu / 3412.0
    val avgElectricalKw = (coolingKw / 4.2) * 0.72 // Inverter partial load
    val monthlyKwh = avgElectricalKw * hoursPerDay * 30.0
    val monthlyCost = monthlyKwh * unitPrice

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionCard {
            SectionHeader(
                title = "Oda ve İklim Parametreleri",
                icon = Icons.Rounded.AcUnit,
                accentColor = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NumericInputField(
                    value = areaText,
                    onValueChange = { areaText = it },
                    label = "Oda Büyüklüğü",
                    suffix = "m²",
                    modifier = Modifier.weight(1f)
                )
                NumericInputField(
                    value = unitPriceText,
                    onValueChange = { unitPriceText = it },
                    label = "Birim Fiyat",
                    suffix = "₺/kWh",
                    modifier = Modifier.weight(1f)
                )
            }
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
            Spacer(Modifier.height(6.dp))
            LabeledSlider(
                label = "Tavan Yüksekliği",
                valueText = "${formatNumber(ceilingHeight.toDouble(), 1)} m",
                value = ceilingHeight,
                onValueChange = { ceilingHeight = it },
                valueRange = 2.4f..4.2f
            )
            LabeledSlider(
                label = "Ortalama Kişi Sayısı",
                valueText = "$peopleCount kişi",
                value = peopleCount.toFloat(),
                onValueChange = { peopleCount = it.toInt().coerceIn(1, 10) },
                valueRange = 1f..10f,
                steps = 8
            )
            Text("İklim Bölgesi", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                climateZones.forEachIndexed { idx, cz ->
                    FilterChip(
                        selected = regionIndex == idx,
                        onClick = { regionIndex = idx },
                        label = { Text(cz.name) }
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Gölge / Yalıtımlı", "Normal", "Yoğun Güneş / Çatı").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = sunExposureIndex == idx,
                        onClick = { sunExposureIndex = idx },
                        label = { Text(label, maxLines = 1) }
                    )
                }
            }
            LabeledSlider(
                label = "Günlük Çalışma Süresi",
                valueText = "${hoursPerDay.toInt()} saat",
                value = hoursPerDay,
                onValueChange = { hoursPerDay = it },
                valueRange = 1f..24f
            )
        }

        SectionCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricResultCard(
                    label = "Önerilen Klima",
                    value = "%,d".format(standardBtu).replace(',', '.'),
                    unit = "BTU/h",
                    subtitle = "Hesaplanan: ${rawBtu.toInt()} BTU",
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                MetricResultCard(
                    label = "Soğutma Gücü",
                    value = formatNumber(coolingKw, 1),
                    unit = "kW",
                    subtitle = "Ort. çekiş ~${formatNumber(avgElectricalKw, 2)} kW",
                    accentColor = AmberSecondary,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricResultCard(
                    label = "Aylık Tüketim",
                    value = formatNumber(monthlyKwh, 0),
                    unit = "kWh",
                    accentColor = EmeraldTertiary,
                    modifier = Modifier.weight(1f)
                )
                MetricResultCard(
                    label = "Tahmini Aylık Maliyet",
                    value = formatCurrencyDecimals(monthlyCost),
                    unit = "",
                    subtitle = "Inverter A++ tahmini",
                    accentColor = EmeraldTertiary,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(8.dp))
            FormulaBadge(formula = "BTU ≈ (m² × Bölge Katsayısı × Tavan × Güneş) + (Kişi × 600)")
        }
    }
}

@Composable
private fun WhiteGoodsCalculator() {
    var selectedPresetIdx by rememberSaveable { mutableIntStateOf(0) }
    var powerWattText by rememberSaveable { mutableStateOf("140") }
    var hoursPerDay by rememberSaveable { mutableFloatStateOf(24f) }
    var unitPriceText by rememberSaveable { mutableStateOf("3.24") }
    var energyClassIdx by rememberSaveable { mutableIntStateOf(1) } // A++

    val classFactors = listOf("A+++" to 0.72, "A++" to 0.85, "A+" to 1.00, "B/C" to 1.22, "D/E" to 1.45)
    val baseW = powerWattText.toDoubleOrNull() ?: 0.0
    val unitPrice = unitPriceText.toDoubleOrNull() ?: 3.24
    val adjustedKw = (baseW * classFactors[energyClassIdx].second) / 1000.0
    // Duty cycle note: refrigerator compressor doesn't run 100% of the time; preset uses average watts
    val dailyKwh = adjustedKw * hoursPerDay
    val monthlyKwh = dailyKwh * 30.0
    val yearlyKwh = dailyKwh * 365.0

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionCard {
            SectionHeader(
                title = "Cihaz ve Enerji Sınıfı Seçimi",
                icon = Icons.Rounded.Kitchen,
                accentColor = AmberSecondary
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                appliancePresets.forEachIndexed { idx, preset ->
                    FilterChip(
                        selected = selectedPresetIdx == idx,
                        onClick = {
                            selectedPresetIdx = idx
                            powerWattText = preset.avgWatts.toInt().toString()
                            hoursPerDay = preset.defaultHours
                        },
                        label = { Text(preset.name) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AmberSecondary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NumericInputField(
                    value = powerWattText,
                    onValueChange = { powerWattText = it },
                    label = "Cihaz Gücü",
                    suffix = "W",
                    modifier = Modifier.weight(1f)
                )
                NumericInputField(
                    value = unitPriceText,
                    onValueChange = { unitPriceText = it },
                    label = "Birim Fiyat",
                    suffix = "₺/kWh",
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(8.dp))
            Text("Enerji Sınıfı Katsayısı", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                classFactors.forEachIndexed { idx, (label, _) ->
                    FilterChip(
                        selected = energyClassIdx == idx,
                        onClick = { energyClassIdx = idx },
                        label = { Text(label) }
                    )
                }
            }
            LabeledSlider(
                label = "Günlük Çalışma Süresi",
                valueText = "${formatNumber(hoursPerDay.toDouble(), 1)} saat",
                value = hoursPerDay,
                onValueChange = { hoursPerDay = it },
                valueRange = 0.5f..24f
            )
        }

        SectionCard {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricResultCard(
                    label = "Aylık Tüketim",
                    value = formatNumber(monthlyKwh, 1),
                    unit = "kWh",
                    subtitle = formatCurrencyDecimals(monthlyKwh * unitPrice),
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                MetricResultCard(
                    label = "Yıllık Maliyet",
                    value = formatCurrencyDecimals(yearlyKwh * unitPrice),
                    unit = "",
                    subtitle = "${formatNumber(yearlyKwh, 0)} kWh / yıl",
                    accentColor = AmberSecondary,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = EmeraldTertiary.copy(alpha = 0.1f),
                border = BorderStroke(1.dp, EmeraldTertiary.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Tasarruf İpucu: A+++ cihazlar, D/E sınıfına göre yıllık ortalama %40–%50 daha az enerji tüketir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
    }
}
