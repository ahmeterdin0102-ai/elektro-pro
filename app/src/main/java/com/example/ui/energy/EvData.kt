package com.example.ui.energy

import kotlin.math.pow

data class EvVehiclePreset(
    val name: String,
    val batteryKwh: Double,
    val consumptionPer100Km: Float,
    val isLfp: Boolean
)

data class EvTariffPreset(
    val shortLabel: String,
    val pricePerKwh: Double,
    val chargerPowerKw: Double,
    val efficiency: Double,
    val isDc: Boolean
)

enum class EvClimate(val label: String, val stressMultiplier: Double) {
    COOL("Serin", 0.90),
    MODERATE("Ilıman", 1.00),
    HOT("Sıcak", 1.30)
}

enum class NetworkFilter(val label: String) {
    ALL("Tümü"),
    AC_VALUE("Uygun AC"),
    DC_FAST("DC Hızlı"),
    ULTRA_HPC("180+ kW HPC")
}

data class ChargingNetwork(
    val name: String,
    val operatorBadge: String,
    val acPrice: Double,
    val acLabel: String,
    val dcPrice: Double,
    val dcLabel: String,
    val hpcLabel: String,
    val maxPowerKw: Int,
    val sockets: String,
    val note: String
)

object EvReferenceData {
    val defaultFuelPricePerLiter = 77.34 // 2026 EPDK ort. benzin

    val vehiclePresets = listOf(
        EvVehiclePreset("Togg T10X LR", 88.5, 18.5f, isLfp = false),
        EvVehiclePreset("Togg T10X SR", 52.4, 17.0f, isLfp = false),
        EvVehiclePreset("Model Y SR (LFP)", 60.0, 15.8f, isLfp = true),
        EvVehiclePreset("Model Y LR", 75.0, 16.5f, isLfp = false),
        EvVehiclePreset("Ioniq 5 LR", 77.4, 18.0f, isLfp = false)
    )

    val tariffPresets = listOf(
        EvTariffPreset("Ev Gece", 3.26, 7.4, 0.90, isDc = false),
        EvTariffPreset("Ev Yüksek", 4.86, 7.4, 0.90, isDc = false),
        EvTariffPreset("SKTT", 6.84, 11.0, 0.91, isDc = false),
        EvTariffPreset("Halka AC", 9.95, 11.0, 0.91, isDc = false),
        EvTariffPreset("DC Hızlı", 13.50, 120.0, 0.92, isDc = true),
        EvTariffPreset("HPC Ultra", 15.36, 220.0, 0.91, isDc = true)
    )

    val turkishNetworks = listOf(
        ChargingNetwork(
            name = "ZES",
            operatorBadge = "Zorlu Energy",
            acPrice = 9.99,
            acLabel = "9,99 – 10,50 ₺",
            dcPrice = 12.99,
            dcLabel = "~12,99 ₺",
            hpcLabel = "16,49 ₺'ye kadar",
            maxPowerKw = 300,
            sockets = "Tip 2 • CCS2",
            note = "Türkiye genelinde en yaygın ağlardan biri; yüksek güçlü DC soketlerde kademeli fiyatlama."
        ),
        ChargingNetwork(
            name = "Trugo",
            operatorBadge = "Togg",
            acPrice = 9.95,
            acLabel = "~9,95 ₺",
            dcPrice = 14.98,
            dcLabel = "14,98 – 15,36 ₺",
            hpcLabel = "180–300 kW HPC",
            maxPowerKw = 300,
            sockets = "Tip 2 • CCS2",
            note = "Otoyol ve ana arterlerde %100 yenilenebilir enerji sertifikalı yüksek hızlı şarj noktaları."
        ),
        ChargingNetwork(
            name = "Eşarj",
            operatorBadge = "Enerjisa",
            acPrice = 9.90,
            acLabel = "~9,90 ₺",
            dcPrice = 12.40,
            dcLabel = "9,90 – 14,90 ₺",
            hpcLabel = "Dinamik tarife",
            maxPowerKw = 240,
            sockets = "Tip 2 • CCS2",
            note = "AVM, otopark ve karayollarında istasyon gücü ve konuma göre dinamik kWh tarifesi."
        ),
        ChargingNetwork(
            name = "Voltrun",
            operatorBadge = "Voltrun",
            acPrice = 9.90,
            acLabel = "~9,90 ₺",
            dcPrice = 12.90,
            dcLabel = "~12,90 ₺",
            hpcLabel = "180 kW'a kadar",
            maxPowerKw = 180,
            sockets = "Tip 2 • CCS2",
            note = "Rekabetçi orta segment kWh fiyatları ve abonelik/kampanya paketleri."
        ),
        ChargingNetwork(
            name = "Tesla Supercharger",
            operatorBadge = "Tesla",
            acPrice = 0.0,
            acLabel = "Anlaşmalı AC",
            dcPrice = 13.00,
            dcLabel = "~13,00 ₺ (Genel)",
            hpcLabel = "250 kW V3/V4",
            maxPowerKw = 250,
            sockets = "CCS2",
            note = "Tesla dışı EV'lere de açık istasyonlar; üyelik ve araç durumuna göre fiyat değişir."
        ),
        ChargingNetwork(
            name = "Diğer TR Ağları",
            operatorBadge = "Sharz • Beefull • Wat",
            acPrice = 9.89,
            acLabel = "9,89 – 11,00 ₺",
            dcPrice = 13.50,
            dcLabel = "11,00 – 16,50 ₺",
            hpcLabel = "İstasyona göre",
            maxPowerKw = 180,
            sockets = "Tip 2 • CCS2",
            note = "Sektör geneli 2026 ortalama aralığı; yola çıkmadan uygulama fiyatını doğrulayın."
        )
    )

    /**
     * Engineering-inspired battery degradation estimator (calendar + cycle + DC thermal + high SoC + climate).
     * LFP cells tolerate daily 100% charging and cycle count better than NMC/NCA cells.
     */
    fun estimateSoh(
        ageYears: Double,
        mileageKm: Double,
        dcSharePct: Double,
        chargesTo100: Boolean,
        isLfp: Boolean,
        climate: EvClimate
    ): Double {
        val calendarRate = if (isLfp) 1.05 else 1.45
        val cycleRatePer100k = if (isLfp) 3.6 else 5.8
        val dcRate = if (isLfp) 0.45 else 0.78
        val socRate = if (chargesTo100) {
            if (isLfp) 0.25 else 0.88
        } else 0.0

        val calendarLoss = ageYears * calendarRate * climate.stressMultiplier
        val cycleLoss = (mileageKm / 100000.0) * cycleRatePer100k
        val dcStress = (dcSharePct / 100.0) * ageYears * dcRate * climate.stressMultiplier
        val socStress = ageYears * socRate
        val rawLoss = calendarLoss + cycleLoss + dcStress + socStress
        // Slight asymptotic flattening in later years
        val adjustedLoss = if (rawLoss > 0) 24.0 * (1.0 - (1.0 - (rawLoss / 24.0).coerceAtMost(0.95)).pow(1.05)) else 0.0
        return (100.0 - adjustedLoss).coerceIn(65.0, 100.0)
    }

    fun sohProjection10Years(
        annualKm: Double,
        dcSharePct: Double,
        chargesTo100: Boolean,
        isLfp: Boolean,
        climate: EvClimate
    ): List<Double> {
        return (0..10).map { year ->
            estimateSoh(
                ageYears = year.toDouble(),
                mileageKm = annualKm * year,
                dcSharePct = dcSharePct,
                chargesTo100 = chargesTo100,
                isLfp = isLfp,
                climate = climate
            )
        }
    }

    fun chargingPowerAtSoc(soc: Double, peakKw: Double): Double = when {
        soc < 10.0 -> peakKw * (0.45 + 0.055 * soc)
        soc <= 55.0 -> peakKw
        soc <= 80.0 -> peakKw * (1.0 - ((soc - 55.0) / 25.0) * 0.42)
        else -> peakKw * (0.58 - ((soc - 80.0) / 20.0) * 0.48)
    }.coerceAtLeast(10.0)
}
