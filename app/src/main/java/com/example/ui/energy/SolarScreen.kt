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
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.SolarPower
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.HeroBannerCard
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
import com.example.ui.theme.VoltageWarning
import kotlin.math.abs

@Composable
fun SolarScreen(
    onAskGemini: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var monthlyBillText by rememberSaveable { mutableStateOf("3200") }
    var unitPriceText by rememberSaveable { mutableStateOf("4.86") }
    var roofAreaText by rememberSaveable { mutableStateOf("65") }
    var regionIndex by rememberSaveable { mutableIntStateOf(1) } // Akdeniz
    var orientationIndex by rememberSaveable { mutableIntStateOf(0) } // Güney
    var roofTypeIndex by rememberSaveable { mutableIntStateOf(0) } // Eğimli Çatı
    var panelIndex by rememberSaveable { mutableIntStateOf(2) } // 580 Wp
    var isCommercial by rememberSaveable { mutableStateOf(false) }
    var selfConsumptionPct by rememberSaveable { mutableFloatStateOf(65f) }
    var shadingEfficiencyPct by rememberSaveable { mutableFloatStateOf(92f) }
    var installCostPerKwp by rememberSaveable { mutableFloatStateOf(36000f) }
    var tariffEscalationPct by rememberSaveable { mutableFloatStateOf(4f) }

    val monthlyBill = monthlyBillText.toDoubleOrNull() ?: 0.0
    val unitPrice = (unitPriceText.toDoubleOrNull() ?: 4.86).coerceAtLeast(0.5)
    val roofArea = (roofAreaText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)

    val result = remember(
        monthlyBill,
        unitPrice,
        roofArea,
        regionIndex,
        orientationIndex,
        roofTypeIndex,
        panelIndex,
        isCommercial,
        selfConsumptionPct,
        shadingEfficiencyPct,
        installCostPerKwp,
        tariffEscalationPct
    ) {
        SolarReferenceData.analyze(
            SolarInputs(
                monthlyBillTl = monthlyBill,
                unitPriceTl = unitPrice,
                roofAreaM2 = roofArea,
                region = SolarReferenceData.regions[regionIndex],
                orientation = SolarReferenceData.orientations[orientationIndex],
                roofType = SolarReferenceData.roofTypes[roofTypeIndex],
                panelSpec = SolarReferenceData.panelSpecs[panelIndex],
                isCommercial = isCommercial,
                selfConsumptionRatio = (selfConsumptionPct / 100.0).coerceIn(0.2, 1.0),
                shadingEfficiency = (shadingEfficiencyPct / 100.0).coerceIn(0.6, 1.0),
                installCostPerKwp = installCostPerKwp.toDouble(),
                annualTariffEscalation = (tariffEscalationPct / 100.0).coerceIn(0.0, 0.15)
            )
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HeroBannerCard(
                imageRes = R.drawable.img_hero_solar_1798288551957,
                badge = "ÇATI GES • YATIRIM ANALİZİ",
                title = "Güneş Enerjisi Fizibilite",
                subtitle = "Aylık fatura, birim fiyat ve çatı alanına göre 25 yıllık kazanç & ROI",
                accentColor = Color(0xFFFBBF24)
            )
        }

        // 1) Fatura ve Birim Fiyat
        item {
            SectionCard {
                SectionHeader(
                    title = "Fatura ve Elektrik Birim Fiyatı",
                    subtitle = "2026 EPDK tarifeleri veya kendi birim fiyatınızı girin",
                    icon = Icons.Rounded.ElectricBolt,
                    accentColor = AmberSecondary
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumericInputField(
                        value = monthlyBillText,
                        onValueChange = { monthlyBillText = it },
                        label = "Ort. Aylık Fatura",
                        suffix = "₺",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("solar_input_bill")
                    )
                    NumericInputField(
                        value = unitPriceText,
                        onValueChange = { unitPriceText = it },
                        label = "Birim Fiyat",
                        suffix = "₺/kWh",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("solar_input_unit_price")
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SolarReferenceData.tariffPresets.forEachIndexed { idx, preset ->
                        val selected = abs(unitPrice - preset.pricePerKwh) < 0.01
                        FilterChip(
                            selected = selected,
                            onClick = {
                                unitPriceText = preset.pricePerKwh.toString()
                                isCommercial = preset.isCommercial
                                installCostPerKwp = if (preset.isCommercial) 28000f else 36000f
                            },
                            label = { Text(preset.label, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AmberSecondary,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("solar_tariff_preset_$idx")
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Hesaplanan Tüketim",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${formatNumber(result.monthlyConsumptionKwh, 0)} kWh/ay  •  ${formatNumber(result.annualConsumptionKwh, 0)} kWh/yıl",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // 2) Çatı Alanı ve Bölge Parametreleri
        item {
            SectionCard {
                SectionHeader(
                    title = "Kullanılabilir Çatı Alanı & Konum",
                    subtitle = "Bölge güneşlenmesi, yön ve panel seçimi",
                    icon = Icons.Rounded.Home,
                    accentColor = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(10.dp))
                NumericInputField(
                    value = roofAreaText,
                    onValueChange = { roofAreaText = it },
                    label = "Kullanılabilir Çatı Alanı",
                    suffix = "m²",
                    modifier = Modifier.testTag("solar_input_roof_area")
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SolarReferenceData.roofTypes.forEachIndexed { idx, rt ->
                        FilterChip(
                            selected = roofTypeIndex == idx,
                            onClick = { roofTypeIndex = idx },
                            label = { Text(rt.label, maxLines = 1) },
                            modifier = Modifier.testTag("solar_roof_type_$idx")
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Çatı Yönelimi",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SolarReferenceData.orientations.forEachIndexed { idx, ori ->
                        FilterChip(
                            selected = orientationIndex == idx,
                            onClick = { orientationIndex = idx },
                            label = { Text("${ori.shortLabel} (%${(ori.efficiencyFactor * 100).toInt()})") },
                            modifier = Modifier.testTag("solar_orientation_$idx")
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Bölge (Yıllık kWh/kWp Verim)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SolarReferenceData.regions.forEachIndexed { idx, reg ->
                        FilterChip(
                            selected = regionIndex == idx,
                            onClick = { regionIndex = idx },
                            label = { Text("${reg.name} (${reg.annualKwhPerKwp.toInt()})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AmberSecondary,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("solar_region_$idx")
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Panel Gücü",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SolarReferenceData.panelSpecs.forEachIndexed { idx, spec ->
                        FilterChip(
                            selected = panelIndex == idx,
                            onClick = { panelIndex = idx },
                            label = { Text("${spec.wattPeak} Wp") },
                            modifier = Modifier.testTag("solar_panel_$idx")
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                LabeledSlider(
                    label = "Gölgeleme / Sistem Verim Faktörü",
                    valueText = "%${shadingEfficiencyPct.toInt()}",
                    value = shadingEfficiencyPct,
                    onValueChange = { shadingEfficiencyPct = it },
                    valueRange = 70f..100f,
                    accentColor = MaterialTheme.colorScheme.primary
                )
            }
        }

        // 3) Mahsuplaşma & Maliyet Varsayımları
        item {
            SectionCard {
                SectionHeader(
                    title = "Mahsuplaşma & Yatırım Varsayımları",
                    icon = Icons.Rounded.SolarPower,
                    accentColor = EmeraldTertiary
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !isCommercial,
                        onClick = {
                            isCommercial = false
                            installCostPerKwp = 36000f
                            unitPriceText = "4.86"
                        },
                        label = { Text("Konut (Aylık)") },
                        modifier = Modifier.testTag("solar_mode_residential")
                    )
                    FilterChip(
                        selected = isCommercial,
                        onClick = {
                            isCommercial = true
                            installCostPerKwp = 28000f
                            unitPriceText = "6.84"
                        },
                        label = { Text("Ticari (Saatlik)") },
                        modifier = Modifier.testTag("solar_mode_commercial")
                    )
                }
                if (isCommercial) {
                    Spacer(Modifier.height(4.dp))
                    LabeledSlider(
                        label = "Gündüz Öz Tüketim Oranı",
                        valueText = "%${selfConsumptionPct.toInt()}",
                        value = selfConsumptionPct,
                        onValueChange = { selfConsumptionPct = it },
                        valueRange = 25f..100f,
                        accentColor = AmberSecondary
                    )
                }
                LabeledSlider(
                    label = "2026 Anahtar Teslim Maliyet",
                    valueText = "${formatNumber(installCostPerKwp / 1000.0, 0)} bin ₺/kWp",
                    value = installCostPerKwp,
                    onValueChange = { installCostPerKwp = it },
                    valueRange = 22000f..55000f,
                    accentColor = AmberSecondary
                )
                LabeledSlider(
                    label = "Yıllık Reel Tarife Artışı",
                    valueText = "%${formatNumber(tariffEscalationPct.toDouble(), 1)}",
                    value = tariffEscalationPct,
                    onValueChange = { tariffEscalationPct = it },
                    valueRange = 0f..12f,
                    accentColor = EmeraldTertiary
                )
                Text(
                    text = if (isCommercial) {
                        "1 Mayıs 2026'dan itibaren ticari/sanayi çatılarda saatlik mahsuplaşma geçerlidir; gündüz öz tüketim oranı amortismanı doğrudan etkiler."
                    } else {
                        "Meskenlerde aylık mahsuplaşma devam eder. 2026 SKTT limiti yıllık 4.000 kWh (2027 için 3.000 kWh) olarak uygulanmaktadır."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 4) Yatırım Özeti & Sonuç Kartları
        item {
            SectionCard(borderColor = EmeraldTertiary.copy(alpha = 0.45f)) {
                SectionHeader(
                    title = "Yatırım & Sistem Özeti",
                    subtitle = "Tüketim karşılama: %${formatNumber(result.offsetRatioPercent, 0)}",
                    icon = Icons.Rounded.TrendingUp,
                    accentColor = EmeraldTertiary
                )
                Spacer(Modifier.height(10.dp))

                // Limiting factor insight banner
                val bannerColor = if (result.isLimitedByRoof) VoltageWarning else EmeraldTertiary
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = bannerColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, bannerColor.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (result.isLimitedByRoof) Icons.Rounded.Info else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = bannerColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (result.isLimitedByRoof) {
                                "Çatı alanı kısıtlayıcı: İhtiyaç ${formatNumber(result.neededKwp, 1)} kWp, çatıya maks ${formatNumber(result.maxKwpByRoof, 1)} kWp sığıyor."
                            } else {
                                "Çatı alanı yeterli: Tüketimin tamamı için ${formatNumber(result.actualKwp, 2)} kWp kurulum önerilir."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricResultCard(
                        label = "Önerilen Kurulum",
                        value = formatNumber(result.actualKwp, 2),
                        unit = "kWp",
                        subtitle = "${result.panelCount} × ${SolarReferenceData.panelSpecs[panelIndex].wattPeak} Wp",
                        accentColor = AmberSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricResultCard(
                        label = "Basit Amortisman",
                        value = formatNumber(result.paybackYears, 1),
                        unit = "yıl",
                        subtitle = result.paybackYearIndex?.let { "Reel başabaş: $it. yıl" } ?: "25 yıl üstü",
                        accentColor = EmeraldTertiary,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricResultCard(
                        label = "Yeni Ort. Fatura",
                        value = formatCurrency(result.newMonthlyBillTl),
                        unit = "/ay",
                        subtitle = "Tasarruf: ${formatCurrency(result.monthlySavingsTl)}/ay",
                        accentColor = EmeraldTertiary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricResultCard(
                        label = "Tahmini Yatırım",
                        value = formatCurrency(result.systemCostTl),
                        unit = "",
                        subtitle = "1. Yıl kazanç: ${formatCurrency(result.year1SavingsTl)}",
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricResultCard(
                        label = "Yıllık Üretim",
                        value = formatNumber(result.annualProductionKwh, 0),
                        unit = "kWh",
                        subtitle = "İnverter: ${formatNumber(result.recommendedInverterKw, 0)} kW (${result.inverterPhaseText})",
                        accentColor = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricResultCard(
                        label = "25 Yıl Net Kazanç",
                        value = formatCurrency(result.total25YearProfitTl),
                        unit = "",
                        subtitle = "ROI: %${formatNumber(result.roi25YearPercent, 0)}",
                        accentColor = EmeraldTertiary,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(12.dp))
                // Roof fit bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Çatı Alanı Kullanımı",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${formatNumber(result.usedRoofAreaM2, 0)} / ${formatNumber(roofArea, 0)} m² (%${formatNumber(result.roofUtilizationPercent, 0)})",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { (result.roofUtilizationPercent / 100.0).toFloat().coerceIn(0f, 1f) },
                    color = if (result.isLimitedByRoof) VoltageWarning else AmberSecondary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                )
            }
        }

        // 5) Aylık Üretim vs Tüketim Bar Chart
        item {
            SectionCard {
                SectionHeader(
                    title = "Aylık Üretim vs Tüketim",
                    subtitle = "Sarı sütunlar GES üretimi • Kesikli çizgi aylık tüketim",
                    icon = Icons.Rounded.BarChart,
                    accentColor = AmberSecondary
                )
                Spacer(Modifier.height(10.dp))
                MonthlyProductionChart(
                    monthlyProduction = result.monthlyProductionKwh,
                    monthlyConsumption = result.monthlyConsumptionKwh
                )
            }
        }

        // 6) 25 Yıllık Kümülatif Nakit Akışı & Çevre Etkisi
        item {
            SectionCard {
                SectionHeader(
                    title = "25 Yıllık Kümülatif Nakit Akışı",
                    subtitle = "Yıllık %0,5 panel kaybı ve %${formatNumber(tariffEscalationPct.toDouble(), 1)} reel tarife artışı",
                    icon = Icons.Rounded.Eco,
                    accentColor = EmeraldTertiary
                )
                Spacer(Modifier.height(10.dp))
                CashFlowCurveChart(cashFlows = result.cashFlows25Years)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MilestoneChip("5. Yıl", formatCurrency(result.year5NetTl), Modifier.weight(1f))
                    MilestoneChip("10. Yıl", formatCurrency(result.year10NetTl), Modifier.weight(1f))
                    MilestoneChip("25. Yıl", formatCurrency(result.total25YearProfitTl), Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldTertiary.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, EmeraldTertiary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Yıllık Karbon Azaltımı",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${formatNumber(result.annualCo2SavedTons, 2)} ton CO₂ / yıl",
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
                                fontWeight = FontWeight.Bold,
                                color = EmeraldTertiary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Ağaç Eşdeğeri",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "≈ ${result.equivalentTreesPerYear} ağaç / yıl",
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
                                fontWeight = FontWeight.Bold,
                                color = EmeraldTertiary
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        val modeLabel = if (isCommercial) "ticari/sanayi (saatlik mahsuplaşma)" else "konut (aylık mahsuplaşma)"
                        onAskGemini(
                            "Türkiye'de ${formatNumber(result.actualKwp, 1)} kWp $modeLabel çatı GES kurulumu için " +
                                "güncel lisanssız başvuru şartları, çağrı mektubu süreci ve 2026 mahsuplaşma kuralları nelerdir?"
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("solar_ask_gemini_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Çatı GES Mevzuatını Gemini'ye Sor", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun MonthlyProductionChart(
    monthlyProduction: List<Double>,
    monthlyConsumption: Double
) {
    val maxValue = (maxOf(monthlyProduction.maxOrNull() ?: 1.0, monthlyConsumption)).coerceAtLeast(1.0)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(DeepNavyBanner)
            .padding(horizontal = 12.dp, vertical = 14.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
        ) {
            if (monthlyProduction.isEmpty()) return@Canvas
            val barCount = monthlyProduction.size
            val slotWidth = size.width / barCount
            val barWidth = (slotWidth * 0.56f).coerceAtLeast(8f)

            monthlyProduction.forEachIndexed { idx, prod ->
                val ratio = (prod / maxValue).toFloat().coerceIn(0f, 1f)
                val barHeight = size.height * ratio
                val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                val top = size.height - barHeight
                val meetsDemand = prod >= monthlyConsumption
                drawRoundRect(
                    color = if (meetsDemand) Color(0xFF34D399) else Color(0xFFFBBF24),
                    topLeft = Offset(left, top),
                    size = Size(barWidth, barHeight.coerceAtLeast(2f)),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }

            // Monthly consumption dashed target line
            val consY = size.height * (1f - (monthlyConsumption / maxValue).toFloat().coerceIn(0f, 1f))
            drawLine(
                color = Color(0xFF38BDF8),
                start = Offset(0f, consY),
                end = Offset(size.width, consY),
                strokeWidth = 3f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            SolarReferenceData.monthLabels.forEach { m ->
                Text(
                    text = m,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                    color = Color.White.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CashFlowCurveChart(cashFlows: List<Double>) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(175.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(DeepNavyBanner)
            .padding(14.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (cashFlows.isEmpty()) return@Canvas
            val minVal = (cashFlows.minOrNull() ?: 0.0).coerceAtMost(-1.0)
            val maxVal = (cashFlows.maxOrNull() ?: 1.0).coerceAtLeast(1.0)
            val range = (maxVal - minVal).coerceAtLeast(1.0)
            val zeroY = size.height * (maxVal / range).toFloat()

            // Break-even horizontal axis
            drawLine(
                color = Color.White.copy(alpha = 0.35f),
                start = Offset(0f, zeroY),
                end = Offset(size.width, zeroY),
                strokeWidth = 2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)
            )

            val linePath = Path()
            val fillPath = Path()
            cashFlows.forEachIndexed { idx, v ->
                val x = size.width * (idx.toFloat() / (cashFlows.size - 1).coerceAtLeast(1))
                val y = size.height * ((maxVal - v) / range).toFloat()
                if (idx == 0) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, zeroY)
                    fillPath.lineTo(x, y)
                } else {
                    linePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
            }
            fillPath.lineTo(size.width, zeroY)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF34D399).copy(alpha = 0.28f),
                        Color(0xFF34D399).copy(alpha = 0.02f)
                    )
                )
            )
            drawPath(
                path = linePath,
                color = Color(0xFF34D399),
                style = Stroke(width = 5f, cap = StrokeCap.Round)
            )

            // Payback crossover point
            val pbIdx = cashFlows.indexOfFirst { it >= 0.0 }
            if (pbIdx >= 0) {
                val x = size.width * (pbIdx.toFloat() / (cashFlows.size - 1).coerceAtLeast(1))
                val y = size.height * ((maxVal - cashFlows[pbIdx]) / range).toFloat()
                drawCircle(Color(0xFFFBBF24).copy(alpha = 0.35f), 15f, Offset(x, y))
                drawCircle(Color(0xFFFBBF24), 7f, Offset(x, y))
            }
        }
    }
}

@Composable
private fun MilestoneChip(
    yearLabel: String,
    amountText: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = yearLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = amountText,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
                fontWeight = FontWeight.Bold,
                color = if (amountText.startsWith("-")) VoltageWarning else EmeraldTertiary,
                maxLines = 1
            )
        }
    }
}
