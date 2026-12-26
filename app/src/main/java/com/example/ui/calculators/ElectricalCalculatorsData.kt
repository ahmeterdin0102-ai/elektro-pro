package com.example.ui.calculators

import kotlin.math.ln
import kotlin.math.sqrt

data class CableRating(
    val sectionMm2: Double,
    val ampacityCuB1: Double,   // Boru içi / sıva altı (IEC 60364 B1/B2 approx)
    val ampacityCuC: Double,    // Sıva üstü / açık hava (C)
    val ampacityCuD: Double,    // Toprak altı (D)
    val ampacityAlFactor: Double = 0.78
)

enum class InstallMethod(val label: String, val shortLabel: String) {
    CONDUIT("Boru İçi / Sıva Altı (B1)", "Boru İçi"),
    SURFACE("Kablo Kanalı / Açık (C)", "Açık / Tava"),
    UNDERGROUND("Toprak Altı (D)", "Toprak Altı")
}

enum class LoadCategory(
    val label: String,
    val maxDropPercent: Double,
    val suggestedCurve: String,
    val note: String
) {
    LIGHTING("Aydınlatma", 1.5, "B", "Düşük demerajlı rezistif/LED yükler (≤ %1,5 gerilim düşümü)."),
    SOCKET("Priz / Ev Aleti", 1.5, "B / C", "Konut ve ofis priz linyeleri (≤ %1,5 gerilim düşümü)."),
    AC_APPLIANCE("Klima / Isıtıcı", 1.5, "C", "Kompresörlü ve kalkış akımlı cihazlar (C eğrisi önerilir)."),
    MOTOR("Motor / Kuvvet", 3.0, "C / D", "Endüktif yükler; yüksek kalkış akımı (≤ %3 gerilim düşümü)."),
    TRAFO_FEEDER("Trafo Besleme", 5.0, "MCCB", "Kendi trafosundan beslenen ana dağıtım hattı (≤ %5).")
}

enum class SoilPreset(val label: String, val rhoOhmM: Double) {
    WET_CLAY("Nemli Kil / Balçık", 35.0),
    GARDEN("Tarım / Bahçe", 100.0),
    DRY_CLAY("Kuru Kil", 200.0),
    SAND("Kuru Kum", 450.0),
    ROCK("Kayalık / Taşlı", 1200.0)
}

enum class GroundingMethod(val label: String) {
    ROD("Çubuk Elektrot"),
    STRIP("Şerit / Temel"),
    RING("Ring / Ağ Göz")
}

enum class RcdType(val label: String, val usage: String) {
    AC("Tip AC", "Sadece sinüzoidal AC kaçak akımlar (temel rezistif yükler)."),
    A("Tip A", "AC + titreşimli DC bileşenli yükler (çamaşır, kombi, LED, klima)."),
    F("Tip F", "Değişken hız sürücülü (inverter) tek faz cihazlar."),
    B("Tip B", "Düzgün DC dahil tüm kaçaklar (EV Wallbox, solar inverter, asansör).")
}

object ElectricalEngineeringTables {
    val cableRatings: List<CableRating> = listOf(
        CableRating(1.5, 15.5, 19.5, 22.0),
        CableRating(2.5, 21.0, 27.0, 29.0),
        CableRating(4.0, 28.0, 36.0, 38.0),
        CableRating(6.0, 36.0, 46.0, 48.0),
        CableRating(10.0, 50.0, 63.0, 64.0),
        CableRating(16.0, 68.0, 85.0, 84.0),
        CableRating(25.0, 89.0, 112.0, 108.0),
        CableRating(35.0, 110.0, 138.0, 131.0),
        CableRating(50.0, 134.0, 168.0, 155.0),
        CableRating(70.0, 171.0, 213.0, 192.0),
        CableRating(95.0, 207.0, 258.0, 229.0),
        CableRating(120.0, 239.0, 299.0, 262.0),
        CableRating(150.0, 272.0, 344.0, 295.0),
        CableRating(185.0, 310.0, 392.0, 332.0),
        CableRating(240.0, 364.0, 461.0, 385.0)
    )

    val standardBreakersA = listOf(6, 10, 16, 20, 25, 32, 40, 50, 63, 80, 100, 125, 160, 200, 250, 315, 400)
    val standardRcdMa = listOf(10, 30, 100, 300, 500)

    fun baseAmpacity(rating: CableRating, method: InstallMethod, isCopper: Boolean): Double {
        val cu = when (method) {
            InstallMethod.CONDUIT -> rating.ampacityCuB1
            InstallMethod.SURFACE -> rating.ampacityCuC
            InstallMethod.UNDERGROUND -> rating.ampacityCuD
        }
        return if (isCopper) cu else cu * rating.ampacityAlFactor
    }

    // PVC temperature correction factor (reference 30°C air / 20°C ground)
    fun tempFactor(ambientC: Double): Double = when {
        ambientC <= 20 -> 1.12
        ambientC <= 25 -> 1.06
        ambientC <= 30 -> 1.00
        ambientC <= 35 -> 0.94
        ambientC <= 40 -> 0.87
        ambientC <= 45 -> 0.79
        ambientC <= 50 -> 0.71
        else -> 0.61
    }

    // Grouping factor for adjacent circuits
    fun groupFactor(circuits: Int): Double = when {
        circuits <= 1 -> 1.00
        circuits == 2 -> 0.80
        circuits == 3 -> 0.70
        circuits == 4 -> 0.65
        circuits <= 6 -> 0.57
        else -> 0.50
    }

    fun designCurrent(powerW: Double, voltage: Double, cosPhi: Double, isThreePhase: Boolean): Double {
        val safePf = cosPhi.coerceIn(0.1, 1.0)
        val safeV = voltage.coerceAtLeast(1.0)
        return if (isThreePhase) powerW / (sqrt(3.0) * safeV * safePf) else powerW / (safeV * safePf)
    }

    fun voltageDropPercent(
        powerW: Double,
        lengthM: Double,
        sectionMm2: Double,
        voltage: Double,
        isCopper: Boolean,
        isThreePhase: Boolean
    ): Double {
        val k = if (isCopper) 56.0 else 35.0
        val factor = if (isThreePhase) 100.0 else 200.0
        val denom = k * sectionMm2.coerceAtLeast(0.5) * voltage * voltage
        return if (denom > 0) (factor * powerW * lengthM) / denom else 0.0
    }

    fun linePowerLossW(
        currentA: Double,
        lengthM: Double,
        sectionMm2: Double,
        isCopper: Boolean,
        isThreePhase: Boolean
    ): Double {
        val k = if (isCopper) 56.0 else 35.0
        val rSingle = lengthM / (k * sectionMm2.coerceAtLeast(0.5))
        return if (isThreePhase) 3.0 * currentA * currentA * rSingle else 2.0 * currentA * currentA * rSingle
    }

    fun groundingResistance(
        method: GroundingMethod,
        rhoOhmM: Double,
        lengthM: Double,
        count: Int,
        diameterM: Double = 0.02
    ): Double {
        val safeL = lengthM.coerceAtLeast(1.0)
        return when (method) {
            GroundingMethod.ROD -> {
                val single = (rhoOhmM / (2.0 * Math.PI * safeL)) * ln((4.0 * safeL) / diameterM)
                val pf = when (count.coerceIn(1, 8)) {
                    1 -> 1.0
                    2 -> 0.58
                    3 -> 0.42
                    4 -> 0.34
                    5 -> 0.29
                    6 -> 0.25
                    7 -> 0.22
                    else -> 0.20
                }
                single * pf
            }
            GroundingMethod.STRIP -> {
                // Horizontal strip/foundation electrode approximation: R ≈ 2ρ / L (for buried band)
                (2.0 * rhoOhmM) / (safeL * count.coerceAtLeast(1))
            }
            GroundingMethod.RING -> {
                // Ring/mesh approximation: R ≈ ρ / (4 * r_eq) + ρ / L_total
                val perimeter = safeL
                val rEq = perimeter / (2.0 * Math.PI)
                (rhoOhmM / (4.0 * rEq.coerceAtLeast(1.0))) + (rhoOhmM / (perimeter * count.coerceAtLeast(1)))
            }
        }
    }
}
