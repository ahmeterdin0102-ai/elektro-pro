package com.example.ui.lab

import kotlin.math.abs

enum class MeterMode(
    val shortLabel: String,
    val fullLabel: String,
    val unit: String,
    val dialAngleDeg: Float
) {
    OFF("OFF", "Kapalı", "", -62f),
    AC_V("V~", "AC Gerilim", "V~", -30f),
    DC_V("V⎓", "DC Gerilim", "V⎓", 0f),
    OHM("Ω", "Direnç", "Ω", 30f),
    CONTINUITY(")))", "Süreklilik", "Ω", 62f)
}

data class TestPoint(
    val id: String,
    val code: String,
    val label: String,
    val nx: Float,
    val ny: Float,
    val colorHex: Long,
    val isLiveWhenPowered: Boolean = false
)

data class CircuitBlock(
    val label: String,
    val subLabel: String,
    val nx: Float,
    val ny: Float,
    val nw: Float,
    val nh: Float,
    val accentHex: Long
)

data class CircuitEdge(
    val fromId: String,
    val toId: String,
    val colorHex: Long,
    val isDashed: Boolean = false,
    val showBreakMark: Boolean = false
)

data class PairPhysics(
    val acV: Double = 0.0,
    val dcV: Double = 0.0,
    val ohm: Double? = null,
    val displayOhmOverride: String? = null,
    val isDangerousLive: Boolean = false,
    val isAbnormal: Boolean = false,
    val note: String = ""
)

data class MeterReading(
    val display: String,
    val unit: String,
    val statusText: String,
    val isBeep: Boolean = false,
    val isDanger: Boolean = false,
    val isAbnormal: Boolean = false,
    val isOl: Boolean = false,
    val isFluctuatingAc: Boolean = false,
    val polarityHint: String? = null,
    val detailNote: String = ""
)

data class RecordedMeasurement(
    val key: String,
    val modeLabel: String,
    val probeLabel: String,
    val readingText: String,
    val isAbnormal: Boolean,
    val isBeep: Boolean
)

data class FaultTestBench(
    val caseId: String,
    val boardTitle: String,
    val defaultPowered: Boolean,
    val blocks: List<CircuitBlock>,
    val edges: List<CircuitEdge>,
    val points: List<TestPoint>,
    val hintText: String,
    val resolve: (a: String, b: String, powered: Boolean) -> PairPhysics
)

private fun pairKey(a: String, b: String): String =
    if (a <= b) "${a}__${b}" else "${b}__${a}"

fun formatTrNumber(value: Double, decimals: Int = 1): String {
    val raw = String.format(java.util.Locale.US, "%.${decimals}f", value)
    return raw.replace('.', ',')
}

/**
 * Evaluates a physically realistic DMM reading for the selected rotary dial mode
 * and the two terminals currently touched by Red (+) and Black (COM) probes.
 */
fun evaluateMeterReading(
    mode: MeterMode,
    powered: Boolean,
    redPoint: TestPoint?,
    blackPoint: TestPoint?,
    bench: FaultTestBench,
    acJitter: Double = 0.0
): MeterReading {
    if (mode == MeterMode.OFF) {
        return MeterReading(
            display = "----",
            unit = "",
            statusText = "Cihaz kapalı • Kadrana dokunarak aç",
            detailNote = "AC/DC gerilim, direnç veya süreklilik testi seçin."
        )
    }

    if (redPoint == null || blackPoint == null) {
        val status = when {
            redPoint != null -> "Kırmızı: ${redPoint.code} • Siyah probu bir noktaya değdir"
            blackPoint != null -> "Siyah: ${blackPoint.code} • Kırmızı probu bir noktaya değdir"
            else -> "Her iki probu terminallere sürükleyip değdirin"
        }
        return MeterReading(
            display = if (mode == MeterMode.OHM || mode == MeterMode.CONTINUITY) "OL" else "0,0",
            unit = mode.unit,
            statusText = status,
            isOl = mode == MeterMode.OHM || mode == MeterMode.CONTINUITY,
            detailNote = bench.hintText
        )
    }

    // Both probes touching the exact same terminal (or shorted probe test)
    if (redPoint.id == blackPoint.id) {
        return when (mode) {
            MeterMode.AC_V -> MeterReading("0,0", "V~", "${redPoint.code}–${blackPoint.code} aynı nokta", detailNote = "Farklı iki terminal arasında ölçüm alın.")
            MeterMode.DC_V -> MeterReading("0,0", "V⎓", "${redPoint.code}–${blackPoint.code} aynı nokta", detailNote = "Farklı iki terminal arasında ölçüm alın.")
            MeterMode.OHM -> MeterReading("0,1", "Ω", "Prob kısa devre testi", detailNote = "Kablolar sağlam (≈0,1 Ω).")
            MeterMode.CONTINUITY -> MeterReading(
                "0,1",
                "Ω",
                "BİP! Süreklilik var (kendi ucu)",
                isBeep = true,
                detailNote = "Buzzer ve prob uçları test edildi."
            )
            MeterMode.OFF -> MeterReading("----", "", "Kapalı")
        }
    }

    val physics = bench.resolve(redPoint.id, blackPoint.id, powered)

    return when (mode) {
        MeterMode.AC_V -> {
            val v = if (physics.acV > 0.5) (physics.acV + acJitter).coerceAtLeast(0.0) else 0.0
            val hint = if (physics.acV < 0.5 && abs(physics.dcV) > 0.5) {
                "DC gerilim var → V⎓ kademesini seç"
            } else null
            MeterReading(
                display = formatTrNumber(v, 1),
                unit = "V~",
                statusText = if (powered) "${redPoint.code} – ${blackPoint.code} AC gerilim" else "Enerji kesik (LOTO)",
                isAbnormal = physics.isAbnormal && v > 0.5,
                isFluctuatingAc = v > 1.0,
                polarityHint = hint,
                detailNote = physics.note.ifBlank {
                    if (!powered) "Gerilim ölçmek için enerjiyi açın." else "Normal AC ölçüm."
                }
            )
        }

        MeterMode.DC_V -> {
            val isReversed = redPoint.id > blackPoint.id && abs(physics.dcV) > 0.1
            val signedDc = if (isReversed) -physics.dcV else physics.dcV
            val hint = if (abs(physics.dcV) < 0.2 && physics.acV > 10.0) {
                "AC gerilim algılandı → V~ kademesine geç"
            } else if (isReversed) {
                "Ters polarite (probları değiştir)"
            } else null
            val display = if (abs(signedDc) < 0.05) "0,0" else {
                val sign = if (signedDc < 0) "-" else ""
                "$sign${formatTrNumber(abs(signedDc), 1)}"
            }
            MeterReading(
                display = display,
                unit = "V⎓",
                statusText = "${redPoint.code} (+) – ${blackPoint.code} (COM) DC",
                isAbnormal = physics.isAbnormal && abs(physics.dcV) > 0.5,
                polarityHint = hint,
                detailNote = physics.note.ifBlank {
                    if (abs(physics.dcV) < 0.2 && physics.acV > 10.0) {
                        "AC hatta DC kademesi ortalama sıfıra yakın okur."
                    } else if (abs(physics.dcV) > 0.5) {
                        "DC kontrol / besleme hattı ölçüldü."
                    } else {
                        "Bu iki nokta arasında DC gerilim yok."
                    }
                }
            )
        }

        MeterMode.OHM -> {
            if (powered && physics.isDangerousLive) {
                return MeterReading(
                    display = "Err!",
                    unit = "",
                    statusText = "TEHLİKE! CANLI HATTA Ω ÖLÇÜLEMEZ",
                    isDanger = true,
                    isAbnormal = true,
                    detailNote = "Önce yukarıdaki LOTO anahtarıyla enerjiyi kesin!"
                )
            }
            val ohm = physics.ohm
            if (ohm == null) {
                MeterReading(
                    display = physics.displayOhmOverride ?: "OL",
                    unit = if (physics.displayOhmOverride?.contains("MΩ") == true) "" else "Ω",
                    statusText = "${redPoint.code} – ${blackPoint.code} açık devre",
                    isOl = true,
                    isAbnormal = physics.isAbnormal,
                    detailNote = physics.note.ifBlank { "İki nokta arasında iletken yol yok (açık devre)." }
                )
            } else {
                val display = physics.displayOhmOverride ?: formatTrNumber(ohm, if (ohm >= 10) 1 else 2)
                val unit = if (physics.displayOhmOverride != null) "" else "Ω"
                MeterReading(
                    display = display,
                    unit = unit,
                    statusText = "${redPoint.code} – ${blackPoint.code} direnç",
                    isAbnormal = physics.isAbnormal,
                    detailNote = physics.note.ifBlank { "Ölçülen ohmik direnç değeri." }
                )
            }
        }

        MeterMode.CONTINUITY -> {
            if (powered && physics.isDangerousLive) {
                return MeterReading(
                    display = "Err!",
                    unit = "",
                    statusText = "TEHLİKE! CANLI HATTA SÜREKLİLİK YASAK",
                    isDanger = true,
                    isAbnormal = true,
                    detailNote = "Enerji kesilmeden ))) testi cihazı yakar ve çarpma riski taşır!"
                )
            }
            val ohm = physics.ohm
            val shouldBeep = ohm != null && ohm <= 35.0
            if (ohm == null) {
                MeterReading(
                    display = "OL",
                    unit = "Ω",
                    statusText = "Ses yok • Açık devre (kopuk)",
                    isOl = true,
                    isAbnormal = physics.isAbnormal,
                    detailNote = physics.note.ifBlank { "Süreklilik yok; hat veya koruma iletkeni kopuk olabilir." }
                )
            } else if (shouldBeep) {
                MeterReading(
                    display = formatTrNumber(ohm, if (ohm >= 10) 1 else 2),
                    unit = "Ω",
                    statusText = "BİP! Süreklilik mevcut (≤35 Ω)",
                    isBeep = true,
                    isAbnormal = physics.isAbnormal,
                    detailNote = physics.note.ifBlank { "İletken kısa devre / sürekli geçiş veriyor." }
                )
            } else {
                MeterReading(
                    display = formatTrNumber(ohm, 1),
                    unit = "Ω",
                    statusText = "Ses yok • Yüksek direnç (>35 Ω)",
                    isAbnormal = physics.isAbnormal,
                    detailNote = physics.note.ifBlank { "Yüksek dirençli bağlantı tespit edildi." }
                )
            }
        }

        MeterMode.OFF -> MeterReading("----", "", "Kapalı")
    }
}

object FaultTestBenchRepository {

    fun getBench(caseId: String): FaultTestBench = when (caseId) {
        "case_rcd_trip" -> rcdTripBench
        "case_floating_neutral" -> floatingNeutralBench
        "case_high_zs" -> highZsBench
        "case_n_pe_voltage" -> nPeVoltageBench
        "case_motor_mcb" -> motorMcbBench
        else -> rcdTripBench
    }

    // Vaka 1: 30 mA RCD tripping due to N-PE bridge downstream
    private val rcdTripBench = FaultTestBench(
        caseId = "case_rcd_trip",
        boardTitle = "Mutfak Pano & RCD Çıkış Klemensleri",
        defaultPowered = true,
        blocks = listOf(
            CircuitBlock("30mA RCD", "Hayat Koruma", 0.14f, 0.28f, 0.22f, 0.30f, 0xFF34D399),
            CircuitBlock("B16 MCB", "Mutfak Priz", 0.44f, 0.22f, 0.18f, 0.20f, 0xFF38BDF8),
            CircuitBlock("MUTFAK", "Bulaşık Mak.", 0.78f, 0.56f, 0.24f, 0.34f, 0xFFFBBF24)
        ),
        edges = listOf(
            CircuitEdge("IN_L", "L", 0xFFD97706),
            CircuitEdge("IN_N", "N", 0xFF3B82F6),
            CircuitEdge("N", "PE", 0xFFEF4444, isDashed = true),
            CircuitEdge("PE", "BODY", 0xFF84CC16),
            CircuitEdge("L", "BODY", 0xFFD97706, isDashed = true)
        ),
        points = listOf(
            TestPoint("IN_L", "G-L", "RCD Giriş Faz", 0.14f, 0.16f, 0xFFF59E0B, true),
            TestPoint("IN_N", "G-N", "RCD Giriş Nötr", 0.14f, 0.44f, 0xFF60A5FA),
            TestPoint("L", "L", "Mutfak Faz", 0.44f, 0.36f, 0xFFF59E0B, true),
            TestPoint("N", "N", "RCD Çıkış Nötr", 0.44f, 0.74f, 0xFF60A5FA),
            TestPoint("PE", "PE", "Toprak Bara", 0.74f, 0.80f, 0xFFA3E635),
            TestPoint("BODY", "K", "Makine Gövdesi", 0.84f, 0.42f, 0xFFCBD5E1)
        ),
        hintText = "V~ ile L–N / L–PE ölç, sonra LOTO'yu kesip ))) ile N–PE arası sürekliliğe bak!",
        resolve = { a, b, powered ->
            val p = pairKey(a, b)
            when (p) {
                pairKey("IN_L", "IN_N"), pairKey("L", "N"), pairKey("IN_L", "N"), pairKey("L", "IN_N") ->
                    PairPhysics(acV = if (powered) 231.2 else 0.0, ohm = 48.0, isDangerousLive = powered, note = "Hat gerilimi normal (≈230 V).")
                pairKey("L", "PE"), pairKey("IN_L", "PE"), pairKey("L", "BODY"), pairKey("IN_L", "BODY") ->
                    PairPhysics(acV = if (powered) 230.4 else 0.0, ohm = null, displayOhmOverride = "OL (>10 MΩ)", isDangerousLive = powered, note = "Faz–Toprak gerilimi normal; yalıtım açık.")
                pairKey("N", "PE"), pairKey("N", "BODY") ->
                    PairPhysics(
                        acV = 0.1,
                        ohm = 0.8,
                        isAbnormal = true,
                        note = "ANORMAL! RCD çıkışında N–PE arasında 0,8 Ω temas/köprü var (≈0,02 MΩ)."
                    )
                pairKey("PE", "BODY") ->
                    PairPhysics(acV = 0.0, ohm = 0.2, note = "Makine gövdesi PE barasına sağlıklı bağlı (0,2 Ω).")
                pairKey("IN_L", "L") ->
                    PairPhysics(acV = 0.0, ohm = 0.3, isDangerousLive = powered, note = "RCD ve MCB kapalı geçiş veriyor.")
                pairKey("IN_N", "N") ->
                    PairPhysics(acV = 0.0, ohm = 0.2, note = "RCD nötr geçişi sağlam.")
                else -> PairPhysics(acV = 0.0, ohm = null, note = "Açık devre / kayda değer potansiyel yok.")
            }
        }
    )

    // Vaka 2: Broken/floating neutral on 3-phase riser
    private val floatingNeutralBench = FaultTestBench(
        caseId = "case_floating_neutral",
        boardTitle = "Apartman Ana Kolon & Daire Nötr Klemensi",
        defaultPowered = true,
        blocks = listOf(
            CircuitBlock("KOLON", "3F+N Şebeke", 0.14f, 0.50f, 0.20f, 0.62f, 0xFF38BDF8),
            CircuitBlock("KLEMENS", "Nötr Kopuk", 0.48f, 0.78f, 0.22f, 0.16f, 0xFFEF4444),
            CircuitBlock("DAİRELER", "D1 • D2 • D3", 0.82f, 0.50f, 0.24f, 0.62f, 0xFFFBBF24)
        ),
        edges = listOf(
            CircuitEdge("L1", "L2", 0xFFF59E0B, isDashed = true),
            CircuitEdge("L2", "L3", 0xFFA78BFA, isDashed = true),
            CircuitEdge("N_GRID", "N_LOAD", 0xFFEF4444, isDashed = true, showBreakMark = true)
        ),
        points = listOf(
            TestPoint("L1", "L1", "D1 Faz (Isıtıcı)", 0.26f, 0.22f, 0xFFFBBF24, true),
            TestPoint("L2", "L2", "D2 Faz (LED)", 0.52f, 0.20f, 0xFF38BDF8, true),
            TestPoint("L3", "L3", "D3 Faz (Normal)", 0.78f, 0.22f, 0xFFA78BFA, true),
            TestPoint("N_GRID", "N0", "Şebeke Nötr", 0.24f, 0.78f, 0xFF60A5FA),
            TestPoint("N_LOAD", "N'", "Yük Nötr (Yüzer)", 0.74f, 0.78f, 0xFFFB7185, true)
        ),
        hintText = "V~ ile L1–N', L2–N' ve L1–L2 ölç! Enerjiyi kesip ))) ile N0–N' arasını dene.",
        resolve = { a, b, powered ->
            val p = pairKey(a, b)
            when (p) {
                pairKey("L1", "L2"), pairKey("L2", "L3"), pairKey("L1", "L3") ->
                    PairPhysics(acV = if (powered) 401.2 else 0.0, ohm = 95.0, isDangerousLive = powered, note = "Fazlar arası gerilim normal (~400 V).")
                pairKey("L1", "N_LOAD") ->
                    PairPhysics(acV = if (powered) 142.0 else 0.0, ohm = 26.0, isDangerousLive = powered, isAbnormal = true, note = "DÜŞÜK GERİLİM (142 V)! Ağır yüklü faz aşağı çekildi.")
                pairKey("L2", "N_LOAD") ->
                    PairPhysics(acV = if (powered) 308.4 else 0.0, ohm = 180.0, isDangerousLive = powered, isAbnormal = true, note = "TEHLİKELİ AŞIRI GERİLİM (308 V)! LED/cihaz yakan gerilim!")
                pairKey("L3", "N_LOAD") ->
                    PairPhysics(acV = if (powered) 238.1 else 0.0, ohm = 52.0, isDangerousLive = powered, note = "L3–N' yaklaşık nominal değerde (238 V).")
                pairKey("L1", "N_GRID"), pairKey("L2", "N_GRID"), pairKey("L3", "N_GRID") ->
                    PairPhysics(acV = if (powered) 230.5 else 0.0, ohm = null, isDangerousLive = powered, note = "Şebeke nötrüne (N0) göre faz gerilimi sağlam (230 V).")
                pairKey("N_GRID", "N_LOAD") ->
                    PairPhysics(
                        acV = if (powered) 88.6 else 0.0,
                        ohm = null,
                        isDangerousLive = powered,
                        isAbnormal = true,
                        note = "ARIZA BULUNDU! N0–N' arası kopuk (OL) ve enerjiliyken 88,6 V kayma gerilimi var!"
                    )
                else -> PairPhysics(acV = 0.0, ohm = null)
            }
        }
    )

    // Vaka 3: High loop impedance Zs on 200 m garden line
    private val highZsBench = FaultTestBench(
        caseId = "case_high_zs",
        boardTitle = "Ana Pano → 200 m Bahçe Priz Hattı",
        defaultPowered = true,
        blocks = listOf(
            CircuitBlock("ANA PANO", "C16 MCB • Ia=160A", 0.16f, 0.50f, 0.24f, 0.62f, 0xFF38BDF8),
            CircuitBlock("200 m", "İnce Kesit Hat", 0.50f, 0.50f, 0.22f, 0.28f, 0xFFFB7185),
            CircuitBlock("BAHÇE", "Uzak Priz (TN)", 0.84f, 0.50f, 0.22f, 0.62f, 0xFFFBBF24)
        ),
        edges = listOf(
            CircuitEdge("PL", "RL", 0xFFF59E0B),
            CircuitEdge("PN", "RN", 0xFF60A5FA),
            CircuitEdge("PN", "RPE", 0xFFA3E635, isDashed = true)
        ),
        points = listOf(
            TestPoint("PL", "P-L", "Pano Faz Çıkış", 0.18f, 0.24f, 0xFFF59E0B, true),
            TestPoint("PN", "P-N", "Pano Nötr / PEN", 0.18f, 0.76f, 0xFF60A5FA),
            TestPoint("RL", "U-L", "Uzak Priz Faz", 0.82f, 0.24f, 0xFFF59E0B, true),
            TestPoint("RN", "U-N", "Uzak Priz Nötr", 0.82f, 0.54f, 0xFF60A5FA),
            TestPoint("RPE", "U-PE", "Uzak Priz Toprak", 0.82f, 0.80f, 0xFFA3E635)
        ),
        hintText = "V~ ile pano ve uzak priz gerilimini kıyasla; LOTO'yu kesip Ω ile hat direncini ölç!",
        resolve = { a, b, powered ->
            val p = pairKey(a, b)
            when (p) {
                pairKey("PL", "PN") ->
                    PairPhysics(acV = if (powered) 230.6 else 0.0, ohm = 0.28, isDangerousLive = powered, note = "Pano çıkış gerilimi normal (230,6 V).")
                pairKey("RL", "RN"), pairKey("RL", "RPE") ->
                    PairPhysics(acV = if (powered) 224.0 else 0.0, ohm = 3.45, isDangerousLive = powered, isAbnormal = true, note = "Gerilim 224 V; Ω modunda yüksek döngü direnci: 3,45 Ω (Ik≈66 A < 160 A)!")
                pairKey("PL", "RL") ->
                    PairPhysics(acV = if (powered) 6.6 else 0.0, ohm = 1.72, isDangerousLive = powered, isAbnormal = true, note = "200 m ince faz kablosunda yüksek direnç (1,72 Ω) ve 6,6 V düşüm!")
                pairKey("PN", "RN"), pairKey("PN", "RPE") ->
                    PairPhysics(acV = if (powered) 0.4 else 0.0, ohm = 1.73, isAbnormal = true, note = "Dönüş hattı direnci de yüksek (1,73 Ω) → toplam Zs ≈ 3,45 Ω!")
                pairKey("RN", "RPE") ->
                    PairPhysics(acV = 0.2, ohm = 0.3, note = "TN sistemde uzak uçta N–PE potansiyeli yakın.")
                else -> PairPhysics(acV = if (powered) 227.0 else 0.0, ohm = null, isDangerousLive = powered)
            }
        }
    )

    // Vaka 4: Tingling washing machine chassis (broken PE)
    private val nPeVoltageBench = FaultTestBench(
        caseId = "case_n_pe_voltage",
        boardTitle = "Çamaşır Makinesi Prizi & Toprak Hattı",
        defaultPowered = true,
        blocks = listOf(
            CircuitBlock("PRİZ", "Duvar Prizi", 0.22f, 0.48f, 0.24f, 0.64f, 0xFF38BDF8),
            CircuitBlock("KOPUK PE", "İletken Kopuk", 0.50f, 0.78f, 0.20f, 0.16f, 0xFFEF4444),
            CircuitBlock("MAKİNE", "Metal Gövde", 0.80f, 0.48f, 0.24f, 0.64f, 0xFFFBBF24)
        ),
        edges = listOf(
            CircuitEdge("L", "BODY", 0xFFF59E0B, isDashed = true),
            CircuitEdge("N", "BODY", 0xFF60A5FA, isDashed = true),
            CircuitEdge("PE_BAR", "PE_SCKT", 0xFFEF4444, isDashed = true, showBreakMark = true),
            CircuitEdge("PE_SCKT", "BODY", 0xFFA3E635)
        ),
        points = listOf(
            TestPoint("L", "L", "Priz Faz", 0.20f, 0.24f, 0xFFF59E0B, true),
            TestPoint("N", "N", "Priz Nötr", 0.20f, 0.52f, 0xFF60A5FA),
            TestPoint("PE_BAR", "T-ANA", "Ana Toprak Bara", 0.20f, 0.80f, 0xFFA3E635),
            TestPoint("PE_SCKT", "PE", "Priz Toprak Ucu", 0.78f, 0.78f, 0xFFA3E635),
            TestPoint("BODY", "GÖV", "Makine Kasası", 0.80f, 0.30f, 0xFFFB7185)
        ),
        hintText = "V~ ile N–GÖV ve L–GÖV gerilimini oku; enerjiyi kesip ))) ile T-ANA–PE arasını ölç!",
        resolve = { a, b, powered ->
            val p = pairKey(a, b)
            when (p) {
                pairKey("L", "N") ->
                    PairPhysics(acV = if (powered) 228.0 else 0.0, ohm = 44.0, isDangerousLive = powered, note = "Şebeke L–N gerilimi normal (228 V).")
                pairKey("L", "PE_BAR") ->
                    PairPhysics(acV = if (powered) 227.6 else 0.0, ohm = null, isDangerousLive = powered, note = "Ana toprak barası (T-ANA) sağlıklı.")
                pairKey("N", "BODY"), pairKey("N", "PE_SCKT") ->
                    PairPhysics(acV = if (powered) 26.4 else 0.0, ohm = null, isAbnormal = true, note = "ANORMAL (26,4 V)! Gövde üzerinde tehlikeli kaçak/EMI potansiyeli!")
                pairKey("L", "BODY"), pairKey("L", "PE_SCKT") ->
                    PairPhysics(acV = if (powered) 195.2 else 0.0, ohm = null, isDangerousLive = powered, isAbnormal = true, note = "DÜŞÜK L–GÖVDE (195,2 V)! Gövde toprağa bağlı değil!")
                pairKey("PE_BAR", "PE_SCKT"), pairKey("PE_BAR", "BODY") ->
                    PairPhysics(acV = if (powered) 26.0 else 0.0, ohm = null, isAbnormal = true, note = "ARIZA BULUNDU! Priz PE hattı ile ana toprak barası kopuk (OL)!")
                pairKey("PE_SCKT", "BODY") ->
                    PairPhysics(acV = 0.0, ohm = 0.2, note = "Fiş ve makine gövdesi içi PE sağlam (0,2 Ω).")
                else -> PairPhysics(acV = 0.0, ohm = null)
            }
        }
    )

    // Vaka 5: Compressor tripping B16 on startup (also includes 24V DC control supply to test V⎓ mode!)
    private val motorMcbBench = FaultTestBench(
        caseId = "case_motor_mcb",
        boardTitle = "Kompresör Klemensi, B16 & 24V DC Kontrol Kartı",
        defaultPowered = true,
        blocks = listOf(
            CircuitBlock("B16 MCB", "48–80 A Pik", 0.16f, 0.28f, 0.22f, 0.30f, 0xFF38BDF8),
            CircuitBlock("24V DC", "Kontrol Bes.", 0.16f, 0.74f, 0.22f, 0.28f, 0xFF34D399),
            CircuitBlock("KOMPRESÖR", "Sargı + Gövde", 0.80f, 0.48f, 0.24f, 0.62f, 0xFFFBBF24)
        ),
        edges = listOf(
            CircuitEdge("ML", "U", 0xFFF59E0B),
            CircuitEdge("MN", "N", 0xFF60A5FA),
            CircuitEdge("DC_P", "DC_N", 0xFF34D399, isDashed = true)
        ),
        points = listOf(
            TestPoint("ML", "L", "B16 Faz", 0.20f, 0.16f, 0xFFF59E0B, true),
            TestPoint("MN", "N", "Nötr Bara", 0.20f, 0.42f, 0xFF60A5FA),
            TestPoint("DC_P", "DC+", "24V Kontrol (+)", 0.14f, 0.78f, 0xFFEF4444),
            TestPoint("DC_N", "DC-", "0V Kontrol (-)", 0.32f, 0.78f, 0xFF94A3B8),
            TestPoint("U", "U1", "Motor Sargı U", 0.78f, 0.24f, 0xFFF59E0B, true),
            TestPoint("N", "U2", "Motor Sargı N", 0.78f, 0.52f, 0xFF60A5FA),
            TestPoint("CPE", "PE", "Kompresör Gövde", 0.78f, 0.80f, 0xFFA3E635)
        ),
        hintText = "V~ ile L–N, V⎓ ile DC+ / DC- ölç; LOTO'yu kesip Ω / ))) ile U1–U2 sargı ve U1–PE izolasyonunu kontrol et!",
        resolve = { a, b, powered ->
            val p = pairKey(a, b)
            when (p) {
                pairKey("ML", "MN"), pairKey("U", "N") ->
                    PairPhysics(
                        acV = if (powered) 229.4 else 0.0,
                        ohm = 4.2,
                        isDangerousLive = powered,
                        note = if (powered) "229,4 V~ besleme normal." else "Motor sargı direnci 4,2 Ω — sargı sağlam (kısa devre yok!)."
                    )
                pairKey("U", "CPE"), pairKey("N", "CPE"), pairKey("ML", "CPE") ->
                    PairPhysics(
                        acV = if (powered) 229.0 else 0.0,
                        ohm = null,
                        displayOhmOverride = "OL (280 MΩ)",
                        isDangerousLive = powered,
                        note = "İzolasyon mükemmel (~280 MΩ)! Gövdeye kaçak yok."
                    )
                pairKey("DC_P", "DC_N") ->
                    PairPhysics(
                        acV = 0.0,
                        dcV = if (powered) 24.2 else 0.0,
                        ohm = 620.0,
                        note = if (powered) "24,2 V⎓ kontrol beslemesi normal (röle kartı sağlam)." else "Enerji kesik; DC besleme 0 V."
                    )
                pairKey("ML", "U"), pairKey("MN", "N") ->
                    PairPhysics(acV = 0.0, ohm = 0.2, isDangerousLive = powered && a == "ML", note = "Motor bağlantı kablosu sağlam (0,2 Ω).")
                else -> PairPhysics(acV = 0.0, ohm = null)
            }
        }
    )
}
