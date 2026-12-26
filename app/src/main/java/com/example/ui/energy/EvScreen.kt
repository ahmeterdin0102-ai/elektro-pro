package com.example.ui.energy

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EvStation
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.HeroBannerCard
import com.example.ui.components.LabeledSlider
import com.example.ui.components.MetricResultCard
import com.example.ui.components.NumericInputField
import com.example.ui.components.SectionCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.formatCurrency
import com.example.ui.components.formatCurrencyDecimals
import com.example.ui.components.formatNumber
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.DeepNavyBanner
import com.example.ui.theme.EmeraldTertiary
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.VoltageDanger
import com.example.ui.theme.VoltageWarning

private data class EvTabMeta(val label: String, val icon: ImageVector, val tag: String)

private val evTabs = listOf(
    EvTabMeta("Maliyet", Icons.Rounded.EvStation, "ev_tab_cost"),
    EvTabMeta("Akü Sağlığı", Icons.Rounded.HealthAndSafety, "ev_tab_soh"),
    EvTabMeta("TR Ağlar", Icons.Rounded.Speed, "ev_tab_networks"),
    EvTabMeta("EV Akademi", Icons.Rounded.School, "ev_tab_academy")
)

@Composable
fun EvScreen(
    onAskGemini: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HeroBannerCard(
                imageRes = R.drawable.img_hero_ev_1798288553887,
                badge = "E-MOBİLİTE • 2026 REHBERİ",
                title = "Elektrikli Araçlar Merkezi",
                subtitle = "Şarj maliyeti simülatörü, batarya SoH tahmini, TR ağ rehberi ve CC-CV",
                accentColor = Color(0xFF34D399)
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                evTabs.forEachIndexed { idx, meta ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = { Text(meta.label, maxLines = 1) },
                        leadingIcon = {
                            Icon(
                                imageVector = meta.icon,
                                contentDescription = null,
                                modifier = Modifier.size(FilterChipDefaults.IconSize)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldTertiary,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White
                        ),
                        modifier = Modifier.testTag(meta.tag)
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> item { EvChargingCostSimulator() }
            1 -> item { BatteryHealthEstimator() }
            2 -> item { TurkishChargingNetworksSection(onAskGemini) }
            3 -> item { EvAcademyAndCurveSimulator() }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun EvChargingCostSimulator() {
    var selectedVehicleIdx by rememberSaveable { mutableIntStateOf(0) }
    var batteryKwhText by rememberSaveable { mutableStateOf("88.5") }
    var startSoc by rememberSaveable { mutableFloatStateOf(20f) }
    var targetSoc by rememberSaveable { mutableFloatStateOf(80f) }
    var tariffIdx by rememberSaveable { mutableIntStateOf(0) }
    var unitPriceText by rememberSaveable { mutableStateOf("3.26") }
    var consumptionPer100 by rememberSaveable { mutableFloatStateOf(18.5f) }
    var monthlyKm by rememberSaveable { mutableFloatStateOf(1500f) }
    var fuelPriceText by rememberSaveable { mutableStateOf(EvReferenceData.defaultFuelPricePerLiter.toString()) }
    var fuelLitersPer100 by rememberSaveable { mutableFloatStateOf(7.2f) }

    val tariff = EvReferenceData.tariffPresets[tariffIdx]
    val batteryKwh = (batteryKwhText.toDoubleOrNull() ?: 60.0).coerceAtLeast(10.0)
    val effectiveTarget = targetSoc.coerceAtLeast(startSoc + 1f)
    val deltaSoc = (effectiveTarget - startSoc) / 100.0
    val energyNet = batteryKwh * deltaSoc
    val energyFromGrid = energyNet / tariff.efficiency
    val unitPrice = (unitPriceText.toDoubleOrNull() ?: tariff.pricePerKwh).coerceAtLeast(0.1)
    val totalCost = energyFromGrid * unitPrice
    val estHours = energyFromGrid / tariff.chargerPowerKw
    val rangeAddedKm = (energyNet / consumptionPer100.coerceAtLeast(10f)) * 100.0
    val costPer100Km = (consumptionPer100 / tariff.efficiency) * unitPrice

    // Fuel comparison
    val fuelPrice = (fuelPriceText.toDoubleOrNull() ?: EvReferenceData.defaultFuelPricePerLiter).coerceAtLeast(10.0)
    val iceCostPer100Km = fuelLitersPer100 * fuelPrice
    val monthlyEvCost = (monthlyKm / 100.0) * costPer100Km
    val monthlyIceCost = (monthlyKm / 100.0) * iceCostPer100Km
    val monthlySavings = (monthlyIceCost - monthlyEvCost).coerceAtLeast(0.0)
    val annualSavings = monthlySavings * 12.0

    val evHome100 = (consumptionPer100 / 0.90) * 3.26
    val evPublicAc100 = (consumptionPer100 / 0.91) * 9.95
    val evDc100 = (consumptionPer100 / 0.92) * 13.50

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionCard {
            SectionHeader(
                title = "Araç ve Tarife Seçimi",
                subtitle = "Hazır EV modelleri veya özel batarya kapasitesi",
                icon = Icons.Rounded.DirectionsCar,
                accentColor = EmeraldTertiary
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                EvReferenceData.vehiclePresets.forEachIndexed { idx, car ->
                    FilterChip(
                        selected = selectedVehicleIdx == idx,
                        onClick = {
                            selectedVehicleIdx = idx
                            batteryKwhText = car.batteryKwh.toString()
                            consumptionPer100 = car.consumptionPer100Km
                        },
                        label = { Text(car.name, maxLines = 1) },
                        modifier = Modifier.testTag("ev_vehicle_$idx")
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                EvReferenceData.tariffPresets.forEachIndexed { i, opt ->
                    FilterChip(
                        selected = tariffIdx == i,
                        onClick = {
                            tariffIdx = i
                            unitPriceText = opt.pricePerKwh.toString()
                        },
                        label = { Text("${opt.shortLabel} (${formatNumber(opt.pricePerKwh, 2)})", maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldTertiary,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.testTag("ev_tariff_$i")
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NumericInputField(
                    value = batteryKwhText,
                    onValueChange = { batteryKwhText = it },
                    label = "Batarya Kapasitesi",
                    suffix = "kWh",
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ev_input_battery")
                )
                NumericInputField(
                    value = unitPriceText,
                    onValueChange = { unitPriceText = it },
                    label = "Birim Tarife",
                    suffix = "₺/kWh",
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ev_input_price")
                )
            }
            Spacer(Modifier.height(8.dp))
            LabeledSlider(
                label = "Başlangıç Şarjı (%)",
                valueText = "%${startSoc.toInt()}",
                value = startSoc,
                onValueChange = { startSoc = it },
                valueRange = 0f..90f,
                accentColor = AmberSecondary
            )
            LabeledSlider(
                label = "Hedef Şarj (%)",
                valueText = "%${effectiveTarget.toInt()}",
                value = targetSoc,
                onValueChange = { targetSoc = it },
                valueRange = 10f..100f,
                accentColor = EmeraldTertiary
            )
            LabeledSlider(
                label = "Ort. Tüketim (kWh/100km)",
                valueText = formatNumber(consumptionPer100.toDouble(), 1),
                value = consumptionPer100,
                onValueChange = { consumptionPer100 = it },
                valueRange = 12f..28f
            )
        }

        SectionCard(borderColor = EmeraldTertiary.copy(alpha = 0.4f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricResultCard(
                    label = "Tek Şarj Tutarı",
                    value = formatCurrencyDecimals(totalCost),
                    unit = "",
                    subtitle = "Şebekeden: ${formatNumber(energyFromGrid, 1)} kWh (Verim %${(tariff.efficiency * 100).toInt()})",
                    accentColor = EmeraldTertiary,
                    modifier = Modifier.weight(1f)
                )
                MetricResultCard(
                    label = "Tahmini Süre",
                    value = if (estHours < 1.0) "${(estHours * 60).toInt()}" else formatNumber(estHours, 1),
                    unit = if (estHours < 1.0) "dk" else "saat",
                    subtitle = "+${rangeAddedKm.toInt()} km menzil",
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricResultCard(
                    label = "100 km EV Maliyeti",
                    value = formatCurrencyDecimals(costPer100Km),
                    unit = "",
                    subtitle = "1 km: ${formatCurrencyDecimals(costPer100Km / 100.0)}",
                    accentColor = AmberSecondary,
                    modifier = Modifier.weight(1f)
                )
                MetricResultCard(
                    label = "Yıllık Yakıt Tasarrufu",
                    value = formatCurrency(annualSavings),
                    unit = "",
                    subtitle = "Aylık: ${formatCurrency(monthlySavings)}",
                    accentColor = EmeraldTertiary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // EV vs Gasoline Comparison
        SectionCard {
            SectionHeader(
                title = "Benzinli Araçla Karşılaştırma",
                subtitle = "100 km maliyet & aylık kullanım tasarrufu",
                icon = Icons.Rounded.CompareArrows,
                accentColor = AmberSecondary
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NumericInputField(
                    value = fuelPriceText,
                    onValueChange = { fuelPriceText = it },
                    label = "Benzin Litre Fiyatı",
                    suffix = "₺/L",
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = VoltageWarning.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, VoltageWarning.copy(alpha = 0.35f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.LocalGasStation, contentDescription = null, tint = VoltageWarning, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("100 km Benzin", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            text = formatCurrencyDecimals(iceCostPer100Km),
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                            fontWeight = FontWeight.Bold,
                            color = VoltageWarning
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            LabeledSlider(
                label = "Aylık Sürüş Mesafesi",
                valueText = "${monthlyKm.toInt()} km",
                value = monthlyKm,
                onValueChange = { monthlyKm = it },
                valueRange = 500f..5000f
            )
            LabeledSlider(
                label = "Benzinli Tüketim (L/100km)",
                valueText = formatNumber(fuelLitersPer100.toDouble(), 1),
                value = fuelLitersPer100,
                onValueChange = { fuelLitersPer100 = it },
                valueRange = 4.5f..12f,
                accentColor = VoltageWarning
            )
            Spacer(Modifier.height(6.dp))
            CostComparisonBarChart(
                items = listOf(
                    Triple("Ev Gece AC", evHome100, Color(0xFF34D399)),
                    Triple("Halka AC", evPublicAc100, Color(0xFF38BDF8)),
                    Triple("DC Hızlı", evDc100, Color(0xFFFBBF24)),
                    Triple("Benzinli", iceCostPer100Km, Color(0xFFFB7185))
                )
            )
        }
    }
}

@Composable
private fun CostComparisonBarChart(items: List<Triple<String, Double, Color>>) {
    val maxVal = (items.maxOfOrNull { it.second } ?: 1.0).coerceAtLeast(1.0)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(DeepNavyBanner)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "100 km Maliyet Kıyaslaması (₺)",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.72f)
        )
        items.forEach { (label, value, color) ->
            val ratio = (value / maxVal).toFloat().coerceIn(0.03f, 1f)
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.width(78.dp)
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White.copy(alpha = 0.1f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(ratio)
                            .height(14.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(color)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${formatNumber(value, 0)} ₺",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                    fontWeight = FontWeight.Bold,
                    color = color,
                    modifier = Modifier.width(54.dp)
                )
            }
        }
    }
}

@Composable
private fun BatteryHealthEstimator() {
    var isLfp by rememberSaveable { mutableStateOf(false) }
    var capacityText by rememberSaveable { mutableStateOf("75") }
    var ageYears by rememberSaveable { mutableFloatStateOf(3f) }
    var mileageKm by rememberSaveable { mutableFloatStateOf(45000f) }
    var dcSharePct by rememberSaveable { mutableFloatStateOf(30f) }
    var chargesTo100 by rememberSaveable { mutableStateOf(false) }
    var climateIdx by rememberSaveable { mutableIntStateOf(1) }

    val climate = EvClimate.entries[climateIdx]
    val nominalKwh = (capacityText.toDoubleOrNull() ?: 75.0).coerceAtLeast(20.0)
    val estimatedSoh = EvReferenceData.estimateSoh(
        ageYears = ageYears.toDouble(),
        mileageKm = mileageKm.toDouble(),
        dcSharePct = dcSharePct.toDouble(),
        chargesTo100 = chargesTo100,
        isLfp = isLfp,
        climate = climate
    )
    val remainingKwh = nominalKwh * (estimatedSoh / 100.0)
    val nominalRangeKm = nominalKwh / 0.175
    val remainingRangeKm = nominalRangeKm * (estimatedSoh / 100.0)
    val annualKm = (if (ageYears >= 1f) mileageKm / ageYears else 15000f).toDouble().coerceIn(5000.0, 50000.0)
    val projection = remember(annualKm, dcSharePct, chargesTo100, isLfp, climate) {
        EvReferenceData.sohProjection10Years(
            annualKm = annualKm,
            dcSharePct = dcSharePct.toDouble(),
            chargesTo100 = chargesTo100,
            isLfp = isLfp,
            climate = climate
        )
    }

    val statusColor = when {
        estimatedSoh >= 90 -> EmeraldTertiary
        estimatedSoh >= 82 -> AmberSecondary
        else -> VoltageDanger
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionCard {
            SectionHeader(
                title = "Batarya Sağlığı (SoH) Tahminleyici",
                subtitle = "Kimya, iklim ve şarj alışkanlığına dayalı model",
                icon = Icons.Rounded.HealthAndSafety,
                accentColor = statusColor
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !isLfp,
                    onClick = { isLfp = false },
                    label = { Text("NMC / NCA") },
                    modifier = Modifier.testTag("soh_chem_nmc")
                )
                FilterChip(
                    selected = isLfp,
                    onClick = { isLfp = true },
                    label = { Text("LFP") },
                    modifier = Modifier.testTag("soh_chem_lfp")
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                EvClimate.entries.forEachIndexed { idx, cl ->
                    FilterChip(
                        selected = climateIdx == idx,
                        onClick = { climateIdx = idx },
                        label = { Text("${cl.label} iklim") }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            NumericInputField(
                value = capacityText,
                onValueChange = { capacityText = it },
                label = "Nominal Batarya Kapasitesi",
                suffix = "kWh"
            )
            Spacer(Modifier.height(6.dp))
            LabeledSlider(
                label = "Araç Yaşı",
                valueText = "${ageYears.toInt()} yıl",
                value = ageYears,
                onValueChange = { ageYears = it },
                valueRange = 0f..12f
            )
            LabeledSlider(
                label = "Toplam Kilometre",
                valueText = "${(mileageKm / 1000).toInt()} bin km",
                value = mileageKm,
                onValueChange = { mileageKm = it },
                valueRange = 5000f..300000f
            )
            LabeledSlider(
                label = "DC Hızlı Şarj Oranı",
                valueText = "%${dcSharePct.toInt()}",
                value = dcSharePct,
                onValueChange = { dcSharePct = it },
                valueRange = 0f..100f,
                accentColor = VoltageWarning
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !chargesTo100,
                    onClick = { chargesTo100 = false },
                    label = { Text("Günlük %20–%80") }
                )
                FilterChip(
                    selected = chargesTo100,
                    onClick = { chargesTo100 = true },
                    label = { Text("Sıkça %100 Şarj") }
                )
            }
        }

        SectionCard(borderColor = statusColor.copy(alpha = 0.45f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // Arc Gauge
                Box(
                    modifier = Modifier.size(110.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                        val stroke = 14f
                        drawArc(
                            color = Color.Gray.copy(alpha = 0.2f),
                            startAngle = 140f,
                            sweepAngle = 260f,
                            useCenter = false,
                            style = Stroke(stroke, cap = StrokeCap.Round)
                        )
                        val sweep = 260f * ((estimatedSoh - 60.0) / 40.0).toFloat().coerceIn(0.05f, 1f)
                        drawArc(
                            color = statusColor,
                            startAngle = 140f,
                            sweepAngle = sweep,
                            useCenter = false,
                            style = Stroke(stroke, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "%${formatNumber(estimatedSoh, 1)}",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                            fontWeight = FontWeight.Bold,
                            color = statusColor
                        )
                        Text(
                            text = "SoH",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = when {
                            estimatedSoh >= 90 -> "Mükemmel Kondisyon"
                            estimatedSoh >= 82 -> "Sağlıklı / Normal Yaşlanma"
                            else -> "Dikkat • BMS Testi Önerilir"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                    Text(
                        text = "Kalan Kapasite: ${formatNumber(remainingKwh, 1)} / ${formatNumber(nominalKwh, 1)} kWh",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tahmini Menzil: ~${remainingRangeKm.toInt()} km (ilk: ~${nominalRangeKm.toInt()} km)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = "10 Yıllık Tahmini Kapasite Eğrisi",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            SohCurveChart(projection = projection, currentAge = ageYears.toInt().coerceIn(0, 10))
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (isLfp) {
                    "LFP İpucu: Ayda bir kez %100'e şarj ederek BMS kalibrasyonu yapılabilir; döngü ömrü yüksektir."
                } else {
                    "NMC/NCA İpucu: Günlük kullanımda %20–%80 aralığı ve sıcak havada aşırı DC şarjdan kaçınmak ömrü belirgin uzatır."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SohCurveChart(projection: List<Double>, currentAge: Int) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(DeepNavyBanner)
            .padding(12.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (projection.isEmpty()) return@Canvas
            val minVal = 65.0
            val maxVal = 100.0
            val range = maxVal - minVal

            // 80% warranty threshold dashed line
            val y80 = size.height * ((maxVal - 80.0) / range).toFloat()
            drawLine(
                color = Color(0xFFFB7185).copy(alpha = 0.6f),
                start = Offset(0f, y80),
                end = Offset(size.width, y80),
                strokeWidth = 2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)
            )

            val linePath = Path()
            val fillPath = Path()
            projection.forEachIndexed { idx, soh ->
                val x = size.width * (idx.toFloat() / (projection.size - 1).coerceAtLeast(1))
                val y = size.height * ((maxVal - soh) / range).toFloat().coerceIn(0f, size.height)
                if (idx == 0) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, size.height)
                    fillPath.lineTo(x, y)
                } else {
                    linePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
            }
            fillPath.lineTo(size.width, size.height)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF34D399).copy(alpha = 0.25f), Color.Transparent)
                )
            )
            drawPath(linePath, Color(0xFF34D399), style = Stroke(4f, cap = StrokeCap.Round))

            val mx = size.width * (currentAge / 10f)
            val my = size.height * ((maxVal - projection[currentAge]) / range).toFloat().coerceIn(0f, size.height)
            drawCircle(Color(0xFFFBBF24), 8f, Offset(mx, my))
        }
    }
}

@Composable
private fun TurkishChargingNetworksSection(onAskGemini: (String) -> Unit) {
    var activeFilter by rememberSaveable { mutableStateOf(NetworkFilter.ALL) }
    val filtered = remember(activeFilter) {
        when (activeFilter) {
            NetworkFilter.ALL -> EvReferenceData.turkishNetworks
            NetworkFilter.AC_VALUE -> EvReferenceData.turkishNetworks.filter { it.acPrice in 0.1..10.0 || it.acPrice == 0.0 }
            NetworkFilter.DC_FAST -> EvReferenceData.turkishNetworks.sortedBy { it.dcPrice }
            NetworkFilter.ULTRA_HPC -> EvReferenceData.turkishNetworks.filter { it.maxPowerKw >= 180 }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionCard {
            SectionHeader(
                title = "Türkiye Şarj Ağları Rehberi",
                subtitle = "2026 EPDK lisanslı operatörlerin ortalama kWh fiyatları",
                icon = Icons.Rounded.EvStation,
                accentColor = EmeraldTertiary
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                NetworkFilter.entries.forEach { f ->
                    FilterChip(
                        selected = activeFilter == f,
                        onClick = { activeFilter = f },
                        label = { Text(f.label, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldTertiary,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.testTag("ev_net_filter_${f.name.lowercase()}")
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            filtered.forEach { net ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(net.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(net.operatorBadge, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Surface(shape = RoundedCornerShape(8.dp), color = EmeraldTertiary.copy(alpha = 0.14f)) {
                                Text(
                                    "Maks ${net.maxPowerKw} kW",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldTertiary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PriceMiniBadge("AC", net.acLabel, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                            PriceMiniBadge("DC", net.dcLabel, AmberSecondary, Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${net.sockets}  •  ${net.hpcLabel}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(net.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = {
                    onAskGemini("Türkiye'de ZES, Trugo, Eşarj, Voltrun ve Tesla Supercharger güncel AC ve DC elektrikli araç şarj fiyatları nedir?")
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ev_networks_ask_gemini")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Şarj Tarifelerini Gemini'ye Sor")
            }
        }
    }
}

@Composable
private fun PriceMiniBadge(label: String, priceText: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.Bold)
            Text(
                priceText,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun EvAcademyAndCurveSimulator() {
    var selectedSoc by rememberSaveable { mutableFloatStateOf(35f) }
    val peakKw = 180.0
    val curveKw = EvReferenceData.chargingPowerAtSoc(selectedSoc.toDouble(), peakKw)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionCard {
            SectionHeader(
                title = "İnteraktif DC Hızlı Şarj Eğrisi (CC-CV)",
                subtitle = "Batarya doluluk oranına (%) göre anlık güç değişimi",
                icon = Icons.Rounded.BatteryChargingFull,
                accentColor = EmeraldTertiary
            )
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(165.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(DeepNavyBanner)
                    .padding(14.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val path = Path()
                    for (soc in 0..100 step 2) {
                        val pKw = EvReferenceData.chargingPowerAtSoc(soc.toDouble(), peakKw)
                        val x = size.width * (soc / 100f)
                        val y = size.height * (1f - (pKw / peakKw).toFloat())
                        if (soc == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(path, Color(0xFF38BDF8), style = Stroke(width = 5f, cap = StrokeCap.Round))
                    val mx = size.width * (selectedSoc / 100f)
                    val my = size.height * (1f - (curveKw / peakKw).toFloat())
                    drawLine(Color.White.copy(alpha = 0.28f), Offset(mx, 0f), Offset(mx, size.height), 2f)
                    drawCircle(Color(0xFFFBBF24), 9f, Offset(mx, my))
                }
            }
            Spacer(Modifier.height(8.dp))
            LabeledSlider(
                label = "Batarya Doluluk (SoC)",
                valueText = "%${selectedSoc.toInt()}  →  ${formatNumber(curveKw, 0)} kW",
                value = selectedSoc,
                onValueChange = { selectedSoc = it },
                valueRange = 5f..100f,
                accentColor = if (selectedSoc > 80f) VoltageWarning else EmeraldTertiary
            )
            Text(
                text = if (selectedSoc > 80f) {
                    "%80 sonrası CV (Sabit Gerilim) fazı başlar; hücreleri korumak için şarj gücü hızla düşer. Uzun yolda %80'de durmak zaman kazandırır."
                } else {
                    "CC (Sabit Akım) fazı: Batarya en hızlı enerji kabul ettiği bölgededir."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        SectionCard {
            SectionHeader(
                title = "EV Akademisi — Temel Rehber",
                icon = Icons.Rounded.School,
                accentColor = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(8.dp))
            AcademyItem("Tip 2 (AC Konnektör)", "Avrupa ve Türkiye standardı. Evde Wallbox (7,4–22 kW) ve AVM'lerde kullanılır. Araç içi şarj cihazı (OBC) AC'yi DC'ye çevirir.")
            AcademyItem("CCS2 (DC Hızlı Konnektör)", "Tip 2 soketinin altında 2 kalın DC pini bulunur. 50–350 kW gücü doğrudan bataryaya iletir.")
            AcademyItem("Rejeneratif Frenleme", "Yavaşlama anında elektrik motoru jeneratör gibi çalışarak kinetik enerjiyi bataryaya geri kazanır.")
            AcademyItem("Evde Wallbox Kurulumu", "Trifaze 11/22 kW için 5×4 veya 5×6 mm² kablo, Tip A/B 30 mA RCD ve uygun C eğrili şalter önerilir.")
        }
    }
}

@Composable
private fun AcademyItem(title: String, body: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(2.dp))
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
