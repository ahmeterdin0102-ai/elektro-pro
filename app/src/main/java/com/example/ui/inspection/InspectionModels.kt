package com.example.ui.inspection

enum class CheckStatus(val label: String) {
    UNCHECKED("Bekliyor"),
    PASS("Uygun"),
    FAIL("Uygunsuz"),
    NA("K. Dışı")
}

enum class InspectionTemplate(
    val shortTitle: String,
    val fullTitle: String,
    val subtitle: String,
    val regBasis: String
) {
    GENERAL_PERIODIC(
        shortTitle = "Periyodik",
        fullTitle = "Periyodik Kontrol & İç Tesisat",
        subtitle = "23.12.2025/33116 RG • Yıllık kontrol, topraklama ve pano muayenesi",
        regBasis = "İç Tesisler • Topraklamalar • EKAT"
    ),
    ACCEPTANCE(
        shortTitle = "Kabul",
        fullTitle = "Geçici / Kesin Kabul Kontrolü",
        subtitle = "Onaylı proje eşleşmesi, meger/röle testleri ve heyet tutanağı",
        regBasis = "Kabul Yön. (RG 22280) • Proje Yön."
    ),
    SOLAR_GES(
        shortTitle = "Çatı GES",
        fullTitle = "Üretim & Depolama (GES) Kabulü",
        subtitle = "Ekipman yaşı, anti-adalanma, SCADA ve 2026 mahsuplaşma kontrolü",
        regBasis = "Üretim & Depolama Kabul Yön."
    ),
    FIRE_SAFETY(
        shortTitle = "Yangın",
        fullTitle = "Yangın & Acil Sistemler",
        subtitle = "Acil aydınlatma lux/süre, TS EN 54, firestop ve jeneratör odası",
        regBasis = "Binaların Yangından Korunması Yön."
    )
}

data class InspectionCheckItem(
    val id: String,
    val template: InspectionTemplate,
    val category: String,
    val code: String,
    val description: String,
    val reference: String,
    val isCritical: Boolean = false,
    val toolHint: String? = null
)

data class InspectionSiteInfo(
    val facilityName: String = "",
    val inspectorName: String = "",
    val dateText: String = "",
    val reportNo: String = "",
    val isgKatipRegistered: Boolean = false
)

object InspectionRepository {

    val allItems: List<InspectionCheckItem> = listOf(
        // ==================== 1. PERİYODİK KONTROL & İÇ TESİSAT ====================
        // Preserves c1..c18 IDs for compatibility with existing checklist prefs & AI context
        InspectionCheckItem("c1", InspectionTemplate.GENERAL_PERIODIC, "Pano ve Koruma", "P-01", "Ana panoda 300 mA selektif yangın koruma RCD, tali panolarda 30 mA hayat koruma RCD mevcut mu?", "Topraklama / İç Tes.", true, "RCD Test Cihazı"),
        InspectionCheckItem("c2", InspectionTemplate.GENERAL_PERIODIC, "Pano ve Koruma", "P-02", "Sigorta/şalter anma akımları (In) kablo taşıma kapasitesine (Iz) uygun ve selektivite sağlanmış mı?", "İç Tes. Md. 59", true, "Gözle / Proje"),
        InspectionCheckItem("c3", InspectionTemplate.GENERAL_PERIODIC, "Pano ve Koruma", "P-03", "Tüm linyeler tek hat şemasıyla uyumlu etiketlenmiş ve pano kapağı topraklanmış mı?", "İç Tes. / EKAT", false, "Multimetre"),
        InspectionCheckItem("c4", InspectionTemplate.GENERAL_PERIODIC, "Pano ve Koruma", "P-04", "Pano önünde yalıtkan paspas ve en az 1000 mm serbest manevra boşluğu var mı?", "EKAT Md. 35", true, "Şerit Metre"),
        InspectionCheckItem("c5", InspectionTemplate.GENERAL_PERIODIC, "Pano ve Koruma", "P-05", "Termal kamera kontrolünde klemens ve baralarda aşırı ısınma (ΔT > 15°C) tespit edilmedi mi?", "Bakım Std.", false, "Termal Kamera"),
        InspectionCheckItem("c6", InspectionTemplate.GENERAL_PERIODIC, "Topraklama ve Eşpotansiyel", "T-01", "İşletme topraklaması (≤ 2 Ω) ve koruma topraklaması (≤ 5 Ω) güncel ölçümle doğrulandı mı?", "Topraklama Yön.", true, "Meger / Toprak Test"),
        InspectionCheckItem("c7", InspectionTemplate.GENERAL_PERIODIC, "Topraklama ve Eşpotansiyel", "T-02", "Ana eşpotansiyel dengeleme barasına temel, su/doğalgaz ve metal aksamlar bağlı mı?", "Topraklama Md. 10", true, "Süreklilik Testi"),
        InspectionCheckItem("c8", InspectionTemplate.GENERAL_PERIODIC, "Topraklama ve Eşpotansiyel", "T-03", "Kablo renk kodları (L: Kahve/Siyah/Gri, N: Mavi, PE: Sarı-Yeşil) eksiksiz uygulanmış mı?", "TS HD 308", false, "Gözle Kontrol"),
        InspectionCheckItem("c9", InspectionTemplate.GENERAL_PERIODIC, "Topraklama ve Eşpotansiyel", "T-04", "TT sistemlerde RA × IΔn ≤ 50 V şartı test cihazıyla doğrulandı mı?", "Topraklama Yön.", true, "Çevrim / RCD Test"),
        InspectionCheckItem("c10", InspectionTemplate.GENERAL_PERIODIC, "Kablo ve Tesisat", "K-01", "Aydınlatma/priz linyelerinde gerilim düşümü ≤ %1,5 ve kuvvet hatlarında ≤ %3 mü?", "İç Tes. Md. 57", false, "Analizör"),
        InspectionCheckItem("c11", InspectionTemplate.GENERAL_PERIODIC, "Kablo ve Tesisat", "K-02", "Yapı bağlantı hattı en az 6 mm² Cu ve kolon hatları en az 4 mm² Cu mu?", "İç Tes. Md. 56", false, "Kumpas / Proje"),
        InspectionCheckItem("c12", InspectionTemplate.GENERAL_PERIODIC, "Kablo ve Tesisat", "K-03", "Islak hacimlerde priz/armatür IP koruma sınıfları (Bölge 1-2 için IPX4+) uygun mu?", "TS HD 60364-7-701", true, "Gözle Kontrol"),
        InspectionCheckItem("c17", InspectionTemplate.GENERAL_PERIODIC, "İSG ve Yasal Uygunluk", "İ-01", "YG hücrelerinde görevli personelin geçerli EKAT belgesi mevcut mu?", "EKAT Md. 60", true, "Belge Kontrol"),
        InspectionCheckItem("c18", InspectionTemplate.GENERAL_PERIODIC, "İSG ve Yasal Uygunluk", "İ-02", "Tehlike/yüksek gerilim uyarı levhaları ve kilitleme/etiketleme (LOTO) ekipmanı hazır mı?", "EKAT / İSG", true, "Gözle Kontrol"),
        InspectionCheckItem("c19", InspectionTemplate.GENERAL_PERIODIC, "İSG ve Yasal Uygunluk", "İ-03", "Kontrol tarihinden en geç 1 gün önce İSG-KATİP sözleşmesi ve standart rapor formatı hazır mı?", "23.12.2025/33116 RG", true, "İSG-KATİP"),

        // ==================== 2. GEÇİCİ / KESİN KABUL ====================
        InspectionCheckItem("k1", InspectionTemplate.ACCEPTANCE, "Proje ve Dosya", "KB-01", "Onaylı uygulama projesi (SMM/BTB imzalı, TEDAŞ/EDAŞ/OSB onaylı) sahada mevcut mu?", "Proje / Kabul Md. 4", true, "Dosya Kontrol"),
        InspectionCheckItem("k2", InspectionTemplate.ACCEPTANCE, "Proje ve Dosya", "KB-02", "Tüm ana ekipmanların TSE / CE / IEC tip test sertifikaları ve iş bitim belgeleri eksiksiz mi?", "Kabul Md. 5", false, "Dosya Kontrol"),
        InspectionCheckItem("k3", InspectionTemplate.ACCEPTANCE, "Etiket ve Fiziki İmalat", "KB-03", "Trafo, hücre, kesici, pano ve sayaç etiket değerleri onaylı projeyle birebir örtüşüyor mu?", "Kabul Md. 9", true, "Gözle Kontrol"),
        InspectionCheckItem("k4", InspectionTemplate.ACCEPTANCE, "Etiket ve Fiziki İmalat", "KB-04", "Yağlı trafo odasında yağ toplama çukuru, havalandırma ve dışa açılan kapı uygun mu?", "EKAT Md. 36-38", true, "Gözle Kontrol"),
        InspectionCheckItem("k5", InspectionTemplate.ACCEPTANCE, "Saha Testleri", "KB-05", "YG/AG kablolarda izolasyon direnci (meger) testi kabul edilebilir sınırda mı?", "Kabul Md. 10", true, "İzolasyon Megeri"),
        InspectionCheckItem("k6", InspectionTemplate.ACCEPTANCE, "Saha Testleri", "KB-06", "Koruma röleleri ayar cetveline göre sekonder enjeksiyon / açtırma testinden geçti mi?", "Kabul Md. 11", true, "Röle Test Cihazı"),
        InspectionCheckItem("k7", InspectionTemplate.ACCEPTANCE, "Kesin Kabul & Tutanak", "KB-07", "Geçici kabul tutanağındaki tüm eksikler giderildi ve tahrifatsız standart tutanak hazır mı?", "Kabul Md. 12-15", false, "Tutanak Kontrol"),

        // ==================== 3. ÇATI GES & DEPOLAMA KABULÜ ====================
        InspectionCheckItem("g1", InspectionTemplate.SOLAR_GES, "Ekipman ve Belgeler", "GS-01", "PV paneller, inverterler ve batarya modülleri son 5 yıl içinde üretilmiş yeni ekipman mı?", "Üretim Kabul Md. 8", true, "Etiket / Seri No"),
        InspectionCheckItem("g2", InspectionTemplate.SOLAR_GES, "Ekipman ve Belgeler", "GS-02", "Panel ve inverter seri numaraları kabul tutanağı Ek-1 listesiyle birebir eşleşiyor mu?", "Ek-1 Esasları", false, "Seri No Tarama"),
        InspectionCheckItem("g3", InspectionTemplate.SOLAR_GES, "Koruma ve Topraklama", "GS-03", "DC/AC parafudr (SPD), DC ayırıcı ve string sigortaları projeye uygun monte edilmiş mi?", "İç Tes. / IEC 62548", true, "Gözle Kontrol"),
        InspectionCheckItem("g4", InspectionTemplate.SOLAR_GES, "Koruma ve Topraklama", "GS-04", "PV konstrüksiyon, taşıyıcı raylar ve inverter gövdesi eşpotansiyel topraklamaya bağlı mı?", "Topraklama Yön.", true, "Süreklilik Testi"),
        InspectionCheckItem("g5", InspectionTemplate.SOLAR_GES, "Şebeke Testleri", "GS-05", "Şebeke kesintisinde inverter anti-adalanma (anti-islanding) korumasının çalıştığı test edildi mi?", "Üretim Kabul Testi", true, "Şebeke Kesme Testi"),
        InspectionCheckItem("g6", InspectionTemplate.SOLAR_GES, "Şebeke Testleri", "GS-06", "Çift yönlü sayaç, OSOS/SCADA haberleşmesi ve reaktif/cosφ kontrolü aktif mi?", "2026 Lisanssız", true, "SCADA / OSOS"),

        // ==================== 4. YANGIN & ACİL SİSTEMLER ====================
        InspectionCheckItem("c13", InspectionTemplate.FIRE_SAFETY, "Acil Aydınlatma", "Y-01", "Acil aydınlatma armatürleri en az 60 dk (yüksek bina / >200 kişi için 120 dk) yanıyor ve ≥ 1 lux sağlıyor mu?", "Yangın Md. 72", true, "Lüksmetre / Krono"),
        InspectionCheckItem("y2", InspectionTemplate.FIRE_SAFETY, "Acil Aydınlatma", "Y-02", "Kaçış yönlendirme tabelaları kesintisiz görünür ve maks/min aydınlatma oranı ≤ 40:1 mi?", "Yangın Md. 70-73", false, "Lüksmetre"),
        InspectionCheckItem("c14", InspectionTemplate.FIRE_SAFETY, "Pasif Yangın & Kablo", "Y-03", "Şaft ve yangın bölmesi kablo geçişlerinde sertifikalı firestop (yangın durdurucu) uygulandı mı?", "Yangın Md. 69", true, "Gözle Kontrol"),
        InspectionCheckItem("y4", InspectionTemplate.FIRE_SAFETY, "Pasif Yangın & Kablo", "Y-04", "Kaçış yolları ve yüksek tehlikeli alanlarda halojensiz (HFFR) ve alev yürütmez kablo kullanıldı mı?", "Yangın Md. 67-69", true, "Kablo İşareti"),
        InspectionCheckItem("c15", InspectionTemplate.FIRE_SAFETY, "Algılama ve Uyarı", "Y-05", "Yangın algılama sistemi (TS EN 54) test edildi ve duman tahliye/asansör senaryolarıyla entegre mi?", "Yangın Md. 74-83", true, "Duman Test Spreyi"),
        InspectionCheckItem("c16", InspectionTemplate.FIRE_SAFETY, "Jeneratör Odası", "Y-06", "Jeneratör odası 120 dk yangına dayanıklı mı; su/gaz borusu geçmiyor ve üst katta ıslak hacim yok mu?", "Yangın Md. 66", true, "Gözle / Proje")
    )

    fun itemsForTemplate(template: InspectionTemplate): List<InspectionCheckItem> =
        allItems.filter { it.template == template }

    fun buildShareableReportText(
        template: InspectionTemplate,
        siteInfo: InspectionSiteInfo,
        statuses: Map<String, CheckStatus>,
        notes: Map<String, String>
    ): String = buildString {
        val items = itemsForTemplate(template)
        val pass = items.count { statuses[it.id] == CheckStatus.PASS }
        val fail = items.count { statuses[it.id] == CheckStatus.FAIL }
        val na = items.count { statuses[it.id] == CheckStatus.NA }
        val pending = items.size - pass - fail - na

        appendLine("ELEKTROPRO — SAHA DENETİM RAPORU")
        appendLine("Şablon: ${template.fullTitle}")
        appendLine("Dayanak: ${template.regBasis}")
        if (siteInfo.facilityName.isNotBlank()) appendLine("Tesis: ${siteInfo.facilityName}")
        if (siteInfo.inspectorName.isNotBlank()) appendLine("Denetçi / SMM: ${siteInfo.inspectorName}")
        if (siteInfo.dateText.isNotBlank()) appendLine("Tarih: ${siteInfo.dateText}")
        if (siteInfo.reportNo.isNotBlank()) appendLine("Rapor No: ${siteInfo.reportNo}")
        if (template == InspectionTemplate.GENERAL_PERIODIC) {
            appendLine("İSG-KATİP Kaydı (-1 Gün): ${if (siteInfo.isgKatipRegistered) "Onaylı" else "Eksik"}")
        }
        appendLine("-----------------------------------")
        appendLine("Özet: Uygun=$pass | Uygunsuz=$fail | K.Dışı=$na | Bekliyor=$pending")
        appendLine("-----------------------------------")
        items.forEach { item ->
            val st = statuses[item.id] ?: CheckStatus.UNCHECKED
            val note = notes[item.id].orEmpty().trim()
            val critTag = if (item.isCritical) " [KRİTİK]" else ""
            appendLine("${item.code}$critTag [${st.label.uppercase()}] — ${item.description} (${item.reference})")
            if (note.isNotBlank()) {
                appendLine("   Not/Ölçüm: $note")
            }
        }
    }
}
