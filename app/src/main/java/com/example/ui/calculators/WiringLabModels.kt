package com.example.ui.calculators

data class WiringNode(
    val id: String,
    val code: String,
    val label: String,
    val nx: Float,
    val ny: Float,
    val colorHex: Long
)

data class WiringBox(
    val label: String,
    val subLabel: String,
    val nx: Float,
    val ny: Float,
    val nw: Float,
    val nh: Float,
    val accentHex: Long
)

data class WirePair(val a: String, val b: String) {
    fun normalized(): WirePair = if (a <= b) this else WirePair(b, a)
    override fun equals(other: Any?): Boolean {
        if (other !is WirePair) return false
        val n1 = normalized()
        val n2 = other.normalized()
        return n1.a == n2.a && n1.b == n2.b
    }
    override fun hashCode(): Int {
        val n = normalized()
        return 31 * n.a.hashCode() + n.b.hashCode()
    }
}

data class WireRuleWarning(
    val wrongPair: WirePair,
    val explanation: String
)

data class WiringScenario(
    val id: String,
    val shortTitle: String,
    val fullTitle: String,
    val goal: String,
    val boxes: List<WiringBox>,
    val nodes: List<WiringNode>,
    val requiredWires: List<WirePair>,
    val missingHints: Map<WirePair, String>,
    val specificWrongWarnings: List<WireRuleWarning> = emptyList(),
    val successMessage: String,
    val resultType: String // "MOTOR_LATCH", "MOTOR_REV", "MOTOR_STAR", "MOTOR_DELTA", "LAMP", "SOCKET"
)

data class WiringValidationResult(
    val isAllCorrect: Boolean,
    val correctWires: Set<WirePair>,
    val wrongWires: Map<WirePair, String>,
    val missingWires: Map<WirePair, String>
)

fun validateWiring(scenario: WiringScenario, userWires: Set<WirePair>): WiringValidationResult {
    val requiredSet = scenario.requiredWires.map { it.normalized() }.toSet()
    val userNorm = userWires.map { it.normalized() }.toSet()

    val correct = userNorm.intersect(requiredSet)
    val extras = userNorm - requiredSet
    val missing = requiredSet - userNorm

    val wrongMap = linkedMapOf<WirePair, String>()
    extras.forEach { wp ->
        val specific = scenario.specificWrongWarnings.firstOrNull { it.wrongPair.normalized() == wp }
        wrongMap[wp] = specific?.explanation
            ?: "${nodeCode(scenario, wp.a)} – ${nodeCode(scenario, wp.b)} bağlantısı bu şema için hatalı veya kısa devre riski taşıyor."
    }

    val missingMap = linkedMapOf<WirePair, String>()
    missing.forEach { wp ->
        missingMap[wp] = scenario.missingHints[wp]
            ?: scenario.missingHints[WirePair(wp.b, wp.a)]
            ?: "${nodeCode(scenario, wp.a)} – ${nodeCode(scenario, wp.b)} bağlantısı eksik."
    }

    return WiringValidationResult(
        isAllCorrect = wrongMap.isEmpty() && missingMap.isEmpty(),
        correctWires = correct,
        wrongWires = wrongMap,
        missingWires = missingMap
    )
}

private fun nodeCode(scenario: WiringScenario, id: String): String =
    scenario.nodes.firstOrNull { it.id == id }?.code ?: id

object WiringLabRepository {

    val scenarios: List<WiringScenario> = listOf(
        // 1. MÜHÜRLEME (Start/Stop + 13-14 NO Latching)
        WiringScenario(
            id = "lab_latch",
            shortTitle = "Mühürleme",
            fullTitle = "Mühürleme (Start / Stop) Kumanda Bağlantısı",
            goal = "Termik (95-96), STOP (1-2), START (3-4), KM bobini (A1-A2) ve START'a paralel KM 13-14 NO mühürleme kontağını doğru bağlayın.",
            boxes = listOf(
                WiringBox("TERMİK", "95-96 NC", 0.16f, 0.22f, 0.22f, 0.20f, 0xFF38BDF8),
                WiringBox("STOP", "1-2 NC", 0.44f, 0.22f, 0.20f, 0.20f, 0xFFEF4444),
                WiringBox("START", "3-4 NO", 0.44f, 0.56f, 0.20f, 0.20f, 0xFF34D399),
                WiringBox("KM NO", "13-14 NO", 0.78f, 0.56f, 0.22f, 0.20f, 0xFFFBBF24),
                WiringBox("KM BOBİN", "A1 – A2", 0.78f, 0.84f, 0.24f, 0.18f, 0xFFA78BFA)
            ),
            nodes = listOf(
                WiringNode("L", "L", "Faz (230V)", 0.14f, 0.56f, 0xFFF59E0B),
                WiringNode("T96", "96", "Termik Çıkış", 0.16f, 0.28f, 0xFF38BDF8),
                WiringNode("S2", "2", "STOP Çıkış", 0.44f, 0.30f, 0xFFEF4444),
                WiringNode("ST4", "4", "START Çıkış", 0.44f, 0.64f, 0xFF34D399),
                WiringNode("K13", "13", "KM NO Giriş", 0.78f, 0.48f, 0xFFFBBF24),
                WiringNode("A1", "A1", "KM Bobin A1", 0.78f, 0.80f, 0xFFA78BFA)
            ),
            requiredWires = listOf(
                WirePair("L", "T96"),
                WirePair("T96", "S2"),
                WirePair("S2", "ST4"),
                WirePair("ST4", "A1"),
                WirePair("S2", "K13"),
                WirePair("K13", "A1")
            ),
            missingHints = mapOf(
                WirePair("L", "T96") to "Eksik: Faz (L) → Termik 96 (aşırı akım koruması için faz önce termikten geçmeli).",
                WirePair("T96", "S2") to "Eksik: Termik 96 → STOP (2) bağlantısı yok; acil durdurma çalışmaz.",
                WirePair("S2", "ST4") to "Eksik: STOP çıkışı → START girişi bağlı değil.",
                WirePair("ST4", "A1") to "Eksik: START (4) → KM bobin A1 bağlantısı yapılmadı; motor başlamaz.",
                WirePair("S2", "K13") to "Eksik (Mühürleme!): STOP çıkışı → KM 13 NO ucuna paralel köprü yapılmazsa elinizi çekince motor durur!",
                WirePair("K13", "A1") to "Eksik (Mühürleme!): KM 13-14 NO çıkışı bobin A1 ucuna dönmüyor."
            ),
            specificWrongWarnings = listOf(
                WireRuleWarning(WirePair("L", "A1"), "TEHLİKE! Fazı doğrudan A1 bobinine bağlarsanız STOP ve Termik devre dışı kalır, motor durdurulamaz!"),
                WireRuleWarning(WirePair("L", "ST4"), "HATA! START doğrudan faza bağlanırsa STOP butonu ve Termik bypass edilir!")
            ),
            successMessage = "Harika! Termik, STOP, START ve 13-14 NO mühürleme kontağı doğru bağlandı. Motor kesintisiz çalışıyor!",
            resultType = "MOTOR_LATCH"
        ),

        // 2. İLERİ – GERİ (Cross NC Interlocking)
        WiringScenario(
            id = "lab_rev",
            shortTitle = "İleri-Geri",
            fullTitle = "İleri – Geri Çapraz Elektriksel Kilitleme",
            goal = "K1 (İleri) ve K2 (Geri) kontaktörlerinin aynı anda çekip 400V kısa devre yapmasını önlemek için birbirinin NC kilit kontaklarından geçirerek bağlayın.",
            boxes = listOf(
                WiringBox("İLERİ", "START-1", 0.16f, 0.24f, 0.22f, 0.20f, 0xFF34D399),
                WiringBox("GERİ", "START-2", 0.84f, 0.24f, 0.22f, 0.20f, 0xFFFBBF24),
                WiringBox("K2 NC", "Kilit 21-22", 0.24f, 0.56f, 0.24f, 0.18f, 0xFFEF4444),
                WiringBox("K1 NC", "Kilit 21-22", 0.76f, 0.56f, 0.24f, 0.18f, 0xFF38BDF8),
                WiringBox("K1 (İLERİ)", "Bobin A1", 0.24f, 0.84f, 0.24f, 0.16f, 0xFF34D399),
                WiringBox("K2 (GERİ)", "Bobin A1", 0.76f, 0.84f, 0.24f, 0.16f, 0xFFFBBF24)
            ),
            nodes = listOf(
                WiringNode("FWD", "İL", "İleri Buton", 0.16f, 0.28f, 0xFF34D399),
                WiringNode("REV", "GR", "Geri Buton", 0.84f, 0.28f, 0xFFFBBF24),
                WiringNode("K2NC", "K2-NC", "K2 Kapalı Kontak", 0.24f, 0.56f, 0xFFEF4444),
                WiringNode("K1NC", "K1-NC", "K1 Kapalı Kontak", 0.76f, 0.56f, 0xFF38BDF8),
                WiringNode("K1A1", "K1-A1", "K1 Bobini", 0.24f, 0.82f, 0xFF34D399),
                WiringNode("K2A1", "K2-A1", "K2 Bobini", 0.76f, 0.82f, 0xFFFBBF24)
            ),
            requiredWires = listOf(
                WirePair("FWD", "K2NC"),
                WirePair("K2NC", "K1A1"),
                WirePair("REV", "K1NC"),
                WirePair("K1NC", "K2A1")
            ),
            missingHints = mapOf(
                WirePair("FWD", "K2NC") to "Eksik: İleri butonu (İL) önce K2-NC kilitleme kontağına girmelidir.",
                WirePair("K2NC", "K1A1") to "Eksik: K2-NC çıkışı K1-A1 bobinine bağlanmalıdır.",
                WirePair("REV", "K1NC") to "Eksik: Geri butonu (GR) önce K1-NC kilitleme kontağına girmelidir.",
                WirePair("K1NC", "K2A1") to "Eksik: K1-NC çıkışı K2-A1 bobinine bağlanmalıdır."
            ),
            specificWrongWarnings = listOf(
                WireRuleWarning(WirePair("FWD", "K1A1"), "KISA DEVRE RİSKİ! İleri butonunu K2-NC kilidini atlayıp doğrudan K1-A1'e bağlarsanız iki kontaktör aynı anda çekip L1-L3 kısa devre olur!"),
                WireRuleWarning(WirePair("REV", "K2A1"), "KISA DEVRE RİSKİ! Geri butonunu K1-NC kilidini atlayıp doğrudan K2-A1'e bağlarsanız faz-faz kısa devresi oluşur!"),
                WireRuleWarning(WirePair("FWD", "K1NC"), "YANLIŞ KİLİT! K1 bobini kendi NC kontağından geçirilirse kontaktör çektiği an kendini bırakır (zırıltı yapar)!"),
                WireRuleWarning(WirePair("REV", "K2NC"), "YANLIŞ KİLİT! K2 bobini kendi NC kontağından geçirilirse çalışmaz, K1-NC kullanılmalıdır!")
            ),
            successMessage = "Tebrikler! Çapraz elektriksel kilitleme (K2-NC → K1, K1-NC → K2) kusursuz kuruldu; 400V kısa devre riski engellendi!",
            resultType = "MOTOR_REV"
        ),

        // 3. YILDIZ (Y) KLEMENS KÖPRÜSÜ
        WiringScenario(
            id = "lab_star",
            shortTitle = "Yıldız (Y)",
            fullTitle = "6 Uçlu Motor Klemensi — Yıldız (Y) Bağlantısı",
            goal = "Motorun kalkış akımını 1/3'e indirmek için alt sıradaki sargı çıkışlarını (W2 – U2 – V2) Yıldız noktasında köprüleyin.",
            boxes = listOf(
                WiringBox("MOTOR KLEMENSİ", "Yıldız (Y) • 400V", 0.50f, 0.50f, 0.72f, 0.66f, 0xFFFBBF24)
            ),
            nodes = listOf(
                WiringNode("U1", "U1", "Faz L1", 0.28f, 0.30f, 0xFFD97706),
                WiringNode("V1", "V1", "Faz L2", 0.50f, 0.30f, 0xFF94A3B8),
                WiringNode("W1", "W1", "Faz L3", 0.72f, 0.30f, 0xFFA78BFA),
                WiringNode("W2", "W2", "Sargı Çıkışı W2", 0.28f, 0.68f, 0xFFFDE68A),
                WiringNode("U2", "U2", "Sargı Çıkışı U2", 0.50f, 0.68f, 0xFFFDE68A),
                WiringNode("V2", "V2", "Sargı Çıkışı V2", 0.72f, 0.68f, 0xFFFDE68A)
            ),
            requiredWires = listOf(
                WirePair("W2", "U2"),
                WirePair("U2", "V2")
            ),
            missingHints = mapOf(
                WirePair("W2", "U2") to "Eksik: Alt sırada W2 ile U2 arasına yatay Yıldız köprüsü koyun.",
                WirePair("U2", "V2") to "Eksik: Alt sırada U2 ile V2 arasına yatay Yıldız köprüsü koyun."
            ),
            specificWrongWarnings = listOf(
                WireRuleWarning(WirePair("U1", "V1"), "KISA DEVRE! U1-V1 üst uçları doğrudan köprülenirse L1-L2 fazları kısa devre olur!"),
                WireRuleWarning(WirePair("V1", "W1"), "KISA DEVRE! V1-W1 üst uçları doğrudan köprülenirse L2-L3 fazları kısa devre olur!"),
                WireRuleWarning(WirePair("U1", "W1"), "KISA DEVRE! U1-W1 arası 400V faz-faz kısa devresidir!"),
                WireRuleWarning(WirePair("U1", "W2"), "UYARI: Bu dikey köprü Üçgen (Δ) bağlantısıdır, Yıldız (Y) için alt sırayı yatay köprüleyin!"),
                WireRuleWarning(WirePair("V1", "U2"), "UYARI: Bu dikey köprü Üçgen (Δ) bağlantısıdır, Yıldız (Y) için W2-U2-V2 birleştirilmeli!"),
                WireRuleWarning(WirePair("W1", "V2"), "UYARI: Bu dikey köprü Üçgen (Δ) bağlantısıdır, Yıldız (Y) için W2-U2-V2 birleştirilmeli!")
            ),
            successMessage = "Mükemmel! W2–U2–V2 yıldız noktasında birleştirildi. Motor düşük kalkış akımıyla Yıldız (Y) olarak dönüyor!",
            resultType = "MOTOR_STAR"
        ),

        // 4. ÜÇGEN (Δ) KLEMENS KÖPRÜSÜ
        WiringScenario(
            id = "lab_delta",
            shortTitle = "Üçgen (Δ)",
            fullTitle = "6 Uçlu Motor Klemensi — Üçgen (Δ) Bağlantısı",
            goal = "Tam güç çalışması için klemens plakalarını dikey olarak (U1–W2, V1–U2, W1–V2) köprüleyin.",
            boxes = listOf(
                WiringBox("MOTOR KLEMENSİ", "Üçgen (Δ) • Tam Güç", 0.50f, 0.50f, 0.72f, 0.66f, 0xFF34D399)
            ),
            nodes = listOf(
                WiringNode("U1", "U1", "Faz L1", 0.28f, 0.30f, 0xFFD97706),
                WiringNode("V1", "V1", "Faz L2", 0.50f, 0.30f, 0xFF94A3B8),
                WiringNode("W1", "W1", "Faz L3", 0.72f, 0.30f, 0xFFA78BFA),
                WiringNode("W2", "W2", "Sargı Çıkışı W2", 0.28f, 0.68f, 0xFF34D399),
                WiringNode("U2", "U2", "Sargı Çıkışı U2", 0.50f, 0.68f, 0xFF34D399),
                WiringNode("V2", "V2", "Sargı Çıkışı V2", 0.72f, 0.68f, 0xFF34D399)
            ),
            requiredWires = listOf(
                WirePair("U1", "W2"),
                WirePair("V1", "U2"),
                WirePair("W1", "V2")
            ),
            missingHints = mapOf(
                WirePair("U1", "W2") to "Eksik: Sol sütunda U1 – W2 dikey Üçgen köprüsü gerekli.",
                WirePair("V1", "U2") to "Eksik: Orta sütunda V1 – U2 dikey Üçgen köprüsü gerekli.",
                WirePair("W1", "V2") to "Eksik: Sağ sütunda W1 – V2 dikey Üçgen köprüsü gerekli."
            ),
            specificWrongWarnings = listOf(
                WireRuleWarning(WirePair("W2", "U2"), "YANLIŞ! Yatay W2-U2 köprüsü Yıldız (Y) bağlantısıdır; Üçgen (Δ) için dikey bağlayın."),
                WireRuleWarning(WirePair("U2", "V2"), "YANLIŞ! Yatay U2-V2 köprüsü Yıldız (Y) bağlantısıdır; Üçgen (Δ) için dikey bağlayın."),
                WireRuleWarning(WirePair("U1", "V1"), "KISA DEVRE! Üst sıra faz girişleri birbirine köprülenemez!"),
                WireRuleWarning(WirePair("V1", "W1"), "KISA DEVRE! Üst sıra faz girişleri birbirine köprülenemez!")
            ),
            successMessage = "Harika! U1–W2, V1–U2 ve W1–V2 dikey köprüleri tamamlandı. Motor tam güçle Üçgen (Δ) çalışıyor!",
            resultType = "MOTOR_DELTA"
        ),

        // 5. ADİ ANAHTAR & TOPRAKLI PRİZ
        WiringScenario(
            id = "lab_switch_socket",
            shortTitle = "Priz & Anahtar",
            fullTitle = "Adi Anahtar + Lamba & Topraklı Schuko Priz",
            goal = "Faz (L) anahtardan geçip lambaya gitsin, Nötr (N) doğrudan lambaya bağlansın. Prizde L–N–PE renk kuralını bozmayın!",
            boxes = listOf(
                WiringBox("ANAHTAR", "Adi Anahtar", 0.28f, 0.36f, 0.26f, 0.28f, 0xFFF59E0B),
                WiringBox("LAMBA", "230V Duy", 0.72f, 0.36f, 0.24f, 0.28f, 0xFFFDE68A),
                WiringBox("SCHUKO PRİZ", "L • N • PE", 0.50f, 0.80f, 0.58f, 0.22f, 0xFF38BDF8)
            ),
            nodes = listOf(
                WiringNode("L", "L", "Faz (Kahve)", 0.14f, 0.16f, 0xFFF59E0B),
                WiringNode("N", "N", "Nötr (Mavi)", 0.86f, 0.16f, 0xFF38BDF8),
                WiringNode("SW", "AN", "Anahtar Çıkış", 0.34f, 0.42f, 0xFFFBBF24),
                WiringNode("LAMP", "LM", "Lamba Duy Ucu", 0.68f, 0.42f, 0xFFFDE68A),
                WiringNode("SK_L", "P-L", "Priz Faz", 0.32f, 0.80f, 0xFFF59E0B),
                WiringNode("SK_PE", "PE", "Toprak Bara", 0.50f, 0.80f, 0xFFA3E635),
                WiringNode("SK_N", "P-N", "Priz Nötr", 0.68f, 0.80f, 0xFF38BDF8)
            ),
            requiredWires = listOf(
                WirePair("L", "SW"),
                WirePair("SW", "LAMP"),
                WirePair("N", "LAMP"),
                WirePair("L", "SK_L"),
                WirePair("N", "SK_N")
            ),
            missingHints = mapOf(
                WirePair("L", "SW") to "Eksik: Faz (L) anahtar girişine (AN) bağlanmalı.",
                WirePair("SW", "LAMP") to "Eksik: Anahtar çıkışı (AN) lamba duyuna (LM) gitmeli.",
                WirePair("N", "LAMP") to "Eksik: Nötr (N) doğrudan lambaya bağlanmalı.",
                WirePair("L", "SK_L") to "Eksik: Prizin faz ucuna (P-L) faz getirilmeli.",
                WirePair("N", "SK_N") to "Eksik: Prizin nötr ucuna (P-N) nötr getirilmeli."
            ),
            specificWrongWarnings = listOf(
                WireRuleWarning(WirePair("L", "LAMP"), "YANLIŞ! Fazı doğrudan lambaya verirseniz anahtar işlevsiz kalır, lamba sürekli yanık kalır!"),
                WireRuleWarning(WirePair("N", "SW"), "TEHLİKELİ HATA! Anahtardan Nötr kesilmez! Lamba kapalıyken duyda 230V faz kalır (çarpılma riski)!"),
                WireRuleWarning(WirePair("L", "SK_PE"), "HAYATİ TEHLİKE! Topraklama (PE) tırnağına Faz (L) bağladınız — takılı tüm cihaz gövdeleri 230V olur!"),
                WireRuleWarning(WirePair("N", "SK_PE"), "HATA (Sıfırlama Yasağı)! Nötr ile PE köprülenirse 30 mA RCD anında atar!")
            ),
            successMessage = "Harika! Anahtar fazı kesiyor, lamba güvenle yanıyor ve Schuko priz bağlantısı doğru!",
            resultType = "LAMP"
        )
    )
}
