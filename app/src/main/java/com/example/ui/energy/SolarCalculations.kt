package com.example.ui.energy

import kotlin.math.floor
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

data class SolarRegion(
    val name: String,
    val annualKwhPerKwp: Double,
    val monthlyWeights: List<Double>
)

data class RoofOrientation(
    val label: String,
    val shortLabel: String,
    val efficiencyFactor: Double
)

data class RoofType(
    val label: String,
    val spacingMultiplier: Double
)

data class TariffPreset(
    val label: String,
    val pricePerKwh: Double,
    val isCommercial: Boolean
)

data class SolarPanelSpec(
    val wattPeak: Int,
    val areaM2: Double
)

data class SolarInputs(
    val monthlyBillTl: Double,
    val unitPriceTl: Double,
    val roofAreaM2: Double,
    val region: SolarRegion,
    val orientation: RoofOrientation,
    val roofType: RoofType,
    val panelSpec: SolarPanelSpec,
    val isCommercial: Boolean,
    val selfConsumptionRatio: Double,
    val shadingEfficiency: Double,
    val installCostPerKwp: Double,
    val annualTariffEscalation: Double
)

data class SolarAnalysisResult(
    val monthlyConsumptionKwh: Double,
    val annualConsumptionKwh: Double,
    val neededKwp: Double,
    val maxPanelsByRoof: Int,
    val maxKwpByRoof: Double,
    val panelCount: Int,
    val actualKwp: Double,
    val usedRoofAreaM2: Double,
    val roofUtilizationPercent: Double,
    val isLimitedByRoof: Boolean,
    val recommendedInverterKw: Double,
    val inverterPhaseText: String,
    val annualProductionKwh: Double,
    val monthlyProductionKwh: List<Double>,
    val offsetRatioPercent: Double,
    val systemCostTl: Double,
    val year1SavingsTl: Double,
    val newMonthlyBillTl: Double,
    val monthlySavingsTl: Double,
    val paybackYears: Double,
    val paybackYearIndex: Int?,
    val cashFlows25Years: List<Double>,
    val year5NetTl: Double,
    val year10NetTl: Double,
    val total25YearProfitTl: Double,
    val roi25YearPercent: Double,
    val annualCo2SavedTons: Double,
    val equivalentTreesPerYear: Int
)

object SolarReferenceData {
    val monthLabels = listOf("O", "Ş", "M", "N", "M", "H", "T", "A", "E", "E", "K", "A")

    val regions = listOf(
        SolarRegion(
            name = "Güneydoğu",
            annualKwhPerKwp = 1680.0,
            monthlyWeights = listOf(0.048, 0.056, 0.078, 0.088, 0.108, 0.122, 0.128, 0.118, 0.098, 0.068, 0.048, 0.040)
        ),
        SolarRegion(
            name = "Akdeniz",
            annualKwhPerKwp = 1620.0,
            monthlyWeights = listOf(0.050, 0.058, 0.079, 0.089, 0.107, 0.120, 0.124, 0.115, 0.095, 0.071, 0.050, 0.042)
        ),
        SolarRegion(
            name = "Ege",
            annualKwhPerKwp = 1550.0,
            monthlyWeights = listOf(0.045, 0.055, 0.078, 0.090, 0.110, 0.124, 0.130, 0.118, 0.094, 0.068, 0.048, 0.040)
        ),
        SolarRegion(
            name = "İç Anadolu",
            annualKwhPerKwp = 1480.0,
            monthlyWeights = listOf(0.044, 0.054, 0.077, 0.088, 0.110, 0.125, 0.132, 0.120, 0.094, 0.069, 0.047, 0.040)
        ),
        SolarRegion(
            name = "Doğu Anadolu",
            annualKwhPerKwp = 1520.0,
            monthlyWeights = listOf(0.042, 0.052, 0.075, 0.086, 0.108, 0.128, 0.135, 0.122, 0.098, 0.069, 0.046, 0.039)
        ),
        SolarRegion(
            name = "Marmara",
            annualKwhPerKwp = 1320.0,
            monthlyWeights = listOf(0.040, 0.050, 0.074, 0.090, 0.114, 0.129, 0.136, 0.121, 0.092, 0.066, 0.046, 0.042)
        ),
        SolarRegion(
            name = "Karadeniz",
            annualKwhPerKwp = 1180.0,
            monthlyWeights = listOf(0.042, 0.052, 0.074, 0.089, 0.112, 0.126, 0.131, 0.118, 0.093, 0.069, 0.050, 0.044)
        )
    )

    val orientations = listOf(
        RoofOrientation("Tam Güney (Optimum)", "Güney", 1.00),
        RoofOrientation("Güney-Doğu / Batı", "GD / GB", 0.94),
        RoofOrientation("Doğu – Batı", "D / B", 0.85),
        RoofOrientation("Kuzey / Düşük Eğim", "Diğer", 0.72)
    )

    val roofTypes = listOf(
        RoofType("Eğimli Çatı", 1.15),
        RoofType("Düz Teras", 1.45)
    )

    val tariffPresets = listOf(
        TariffPreset("Düşük 3,24 ₺", 3.24, false),
        TariffPreset("Yüksek 4,86 ₺", 4.86, false),
        TariffPreset("SKTT / Ticari 6,84 ₺", 6.84, true)
    )

    val panelSpecs = listOf(
        SolarPanelSpec(450, 2.15),
        SolarPanelSpec(550, 2.55),
        SolarPanelSpec(580, 2.58),
        SolarPanelSpec(610, 2.70)
    )

    private val standardInvertersKw = listOf(
        3.0, 4.0, 5.0, 6.0, 8.0, 10.0, 12.0, 15.0, 20.0, 25.0, 30.0, 40.0, 50.0, 60.0, 80.0, 100.0
    )

    fun analyze(input: SolarInputs): SolarAnalysisResult {
        val safeBill = input.monthlyBillTl.coerceAtLeast(0.0)
        val safePrice = input.unitPriceTl.coerceAtLeast(0.5)
        val safeRoof = input.roofAreaM2.coerceAtLeast(0.0)

        val monthlyConsumptionKwh = safeBill / safePrice
        val annualConsumptionKwh = monthlyConsumptionKwh * 12.0

        val effectiveYieldPerKwp = (
            input.region.annualKwhPerKwp *
                input.orientation.efficiencyFactor *
                input.shadingEfficiency
            ).coerceAtLeast(100.0)

        val areaPerPanelWithClearance = input.panelSpec.areaM2 * input.roofType.spacingMultiplier
        val maxPanelsByRoof = floor(safeRoof / areaPerPanelWithClearance).toInt().coerceAtLeast(0)
        val maxKwpByRoof = (maxPanelsByRoof * input.panelSpec.wattPeak) / 1000.0

        val neededKwp = (annualConsumptionKwh / effectiveYieldPerKwp).coerceAtLeast(0.0)
        val targetKwp = min(neededKwp, maxKwpByRoof)
        val panelCount = if (maxPanelsByRoof == 0) {
            0
        } else {
            val rawPanels = (targetKwp * 1000.0) / input.panelSpec.wattPeak
            rawPanels.roundToInt().coerceIn(1, maxPanelsByRoof)
        }
        val actualKwp = (panelCount * input.panelSpec.wattPeak) / 1000.0
        val isLimitedByRoof = maxKwpByRoof > 0.0 && neededKwp > maxKwpByRoof + 0.05

        val usedRoofAreaM2 = panelCount * areaPerPanelWithClearance
        val roofUtilizationPercent = if (safeRoof > 0.0) {
            (usedRoofAreaM2 / safeRoof * 100.0).coerceIn(0.0, 100.0)
        } else 0.0

        val recommendedInverterKw = if (actualKwp <= 0.0) {
            0.0
        } else {
            val targetAc = actualKwp / 1.15
            standardInvertersKw.firstOrNull { it >= targetAc } ?: (actualKwp * 0.9)
        }
        val inverterPhaseText = when {
            recommendedInverterKw <= 0.0 -> "—"
            recommendedInverterKw <= 6.0 -> "1 Faz (230V) / 3F"
            else -> "3 Faz (400V)"
        }

        val annualProductionKwh = actualKwp * effectiveYieldPerKwp
        val monthlyProductionKwh = input.region.monthlyWeights.map { annualProductionKwh * it }
        val offsetRatioPercent = if (annualConsumptionKwh > 0.0) {
            (annualProductionKwh / annualConsumptionKwh * 100.0).coerceAtMost(100.0)
        } else 0.0

        val systemCostTl = actualKwp * input.installCostPerKwp

        // For 01.05.2026 commercial hourly net metering, surplus beyond self-consumption yields lower effective value (~62%)
        val year1SavingsTl = if (input.isCommercial) {
            val selfConsumed = annualProductionKwh * input.selfConsumptionRatio
            val surplus = annualProductionKwh * (1.0 - input.selfConsumptionRatio)
            val usableSelf = min(selfConsumed, annualConsumptionKwh)
            val surplusExportValue = surplus * safePrice * 0.62
            (usableSelf * safePrice + surplusExportValue).coerceAtLeast(0.0)
        } else {
            // Residential monthly net metering offsets bill up to annual consumption
            val offsetKwh = min(annualProductionKwh, annualConsumptionKwh)
            val excessKwh = (annualProductionKwh - annualConsumptionKwh).coerceAtLeast(0.0)
            offsetKwh * safePrice + excessKwh * safePrice * 0.55
        }

        val monthlySavingsTl = year1SavingsTl / 12.0
        val newMonthlyBillTl = (safeBill - monthlySavingsTl).coerceAtLeast(0.0)
        val paybackYears = if (year1SavingsTl > 0.0 && systemCostTl > 0.0) {
            systemCostTl / year1SavingsTl
        } else 0.0

        // 25-year cumulative net cash flow (0.5% annual panel degradation)
        val cashFlows = mutableListOf<Double>()
        var cumulative = -systemCostTl
        for (year in 1..25) {
            val degradation = 0.995.pow(year - 1)
            val escalation = (1.0 + input.annualTariffEscalation).pow(year - 1)
            val yearlySaving = year1SavingsTl * degradation * escalation
            cumulative += yearlySaving
            cashFlows.add(cumulative)
        }

        val paybackIdx = cashFlows.indexOfFirst { it >= 0.0 }.takeIf { it >= 0 }?.plus(1)
        val year5Net = cashFlows.getOrNull(4) ?: 0.0
        val year10Net = cashFlows.getOrNull(9) ?: 0.0
        val total25YearProfit = cashFlows.lastOrNull() ?: 0.0
        val roi25 = if (systemCostTl > 0.0) (total25YearProfit / systemCostTl) * 100.0 else 0.0

        val annualCo2SavedTons = annualProductionKwh * 0.00044
        val equivalentTrees = (annualCo2SavedTons * 1000.0 / 22.0).roundToInt()

        return SolarAnalysisResult(
            monthlyConsumptionKwh = monthlyConsumptionKwh,
            annualConsumptionKwh = annualConsumptionKwh,
            neededKwp = neededKwp,
            maxPanelsByRoof = maxPanelsByRoof,
            maxKwpByRoof = maxKwpByRoof,
            panelCount = panelCount,
            actualKwp = actualKwp,
            usedRoofAreaM2 = usedRoofAreaM2,
            roofUtilizationPercent = roofUtilizationPercent,
            isLimitedByRoof = isLimitedByRoof,
            recommendedInverterKw = recommendedInverterKw,
            inverterPhaseText = inverterPhaseText,
            annualProductionKwh = annualProductionKwh,
            monthlyProductionKwh = monthlyProductionKwh,
            offsetRatioPercent = offsetRatioPercent,
            systemCostTl = systemCostTl,
            year1SavingsTl = year1SavingsTl,
            newMonthlyBillTl = newMonthlyBillTl,
            monthlySavingsTl = monthlySavingsTl,
            paybackYears = paybackYears,
            paybackYearIndex = paybackIdx,
            cashFlows25Years = cashFlows,
            year5NetTl = year5Net,
            year10NetTl = year10Net,
            total25YearProfitTl = total25YearProfit,
            roi25YearPercent = roi25,
            annualCo2SavedTons = annualCo2SavedTons,
            equivalentTreesPerYear = equivalentTrees
        )
    }
}
