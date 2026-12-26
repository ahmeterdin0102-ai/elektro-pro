package com.example.ui.lab

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

data class NeutralBreakResult(
    val vL1N: Double,
    val vL2N: Double,
    val vL3N: Double,
    val vNeutralShift: Double,
    val shiftX: Double,
    val shiftY: Double
)

data class MeasurementReading(
    val probeLabel: String,
    val value: String,
    val isAbnormal: Boolean
)

data class FaultCase(
    val id: String,
    val title: String,
    val difficulty: String,
    val symptom: String,
    val measurements: List<MeasurementReading>,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class PanelPart(
    val id: String,
    val code: String,
    val title: String,
    val role: String,
    val fieldCheck: String
)

data class BadPracticeItem(
    val title: String,
    val riskLevel: String,
    val defect: String,
    val correctFix: String
)

data class LabQuizQuestion(
    val topic: String,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

object LabRepository {

    /**
     * Exact 3-phase Millman theorem calculation for broken/floating neutral.
     * Phase voltages at 230 V RMS: L1 = 0°, L2 = -120°, L3 = +120°.
     */
    fun computeFloatingNeutral(
        loadL1W: Double,
        loadL2W: Double,
        loadL3W: Double,
        isNeutralBroken: Boolean
    ): NeutralBreakResult {
        val u0 = 230.0
        val v1x = u0 * cos(0.0)
        val v1y = u0 * sin(0.0)
        val v2x = u0 * cos(-2.0 * PI / 3.0)
        val v2y = u0 * sin(-2.0 * PI / 3.0)
        val v3x = u0 * cos(2.0 * PI / 3.0)
        val v3y = u0 * sin(2.0 * PI / 3.0)

        if (!isNeutralBroken) {
            return NeutralBreakResult(u0, u0, u0, 0.0, 0.0, 0.0)
        }

        // Convert active resistive loads to admittance Y = P / U^2 (with tiny floor to avoid /0)
        val y1 = loadL1W.coerceAtLeast(15.0) / (u0 * u0)
        val y2 = loadL2W.coerceAtLeast(15.0) / (u0 * u0)
        val y3 = loadL3W.coerceAtLeast(15.0) / (u0 * u0)
        val ySum = y1 + y2 + y3

        val vnx = (y1 * v1x + y2 * v2x + y3 * v3x) / ySum
        val vny = (y1 * v1y + y2 * v2y + y3 * v3y) / ySum

        return NeutralBreakResult(
            vL1N = hypot(v1x - vnx, v1y - vny),
            vL2N = hypot(v2x - vnx, v2y - vny),
            vL3N = hypot(v3x - vnx, v3y - vny),
            vNeutralShift = hypot(vnx, vny),
            shiftX = vnx,
            shiftY = vny
        )
    }

    val faultCases = listOf(
        FaultCase(
            id = "case_rcd_trip",
            title = "Vaka 1: Yük Yokken Atan 30 mA RCD",
            difficulty = "Orta",
            symptom = "Mutfak priz sigortası kapalı olmasına rağmen bulaşık makinesi fişe takıldığında 30 mA kaçak akım rölesi anında atıyor.",
            measurements = listOf(
                MeasurementReading("L – N (Gerilim)", "231 V", false),
                MeasurementReading("N – PE (Süreklilik)", "0,8 Ω", true),
                MeasurementReading("İzolasyon (N–PE)", "0,02 MΩ", true),
                MeasurementReading("L – PE (Gerilim)", "230 V", false)
            ),
            options = listOf(
                "Şebeke gerilimi çok yüksek",
                "RCD arkasında Nötr–Toprak (N–PE) teması/köprüsü var",
                "Sigorta eğrisi B yerine C olmalı",
                "Topraklama direnci sıfıra yakın olduğu için"
            ),
            correctIndex = 1,
            explanation = "RCD çıkışındaki nötr iletkeni toprakla (PE) temas ederse, yük akımının bir kısmı topraktan geri döner. Bu dengesizlik 30 mA eşiği aşınca RCD sigorta kapalı olsa bile atar."
        ),
        FaultCase(
            id = "case_floating_neutral",
            title = "Vaka 2: Lambaların Parlayıp Sönmesi",
            difficulty = "Kritik",
            symptom = "Apartman girişinde su ısıtıcısı açıldığında bir dairedeki LED lambalar patladı, komşu dairede ise ışıklar soluklaştı.",
            measurements = listOf(
                MeasurementReading("L1 – N", "142 V", true),
                MeasurementReading("L2 – N", "308 V", true),
                MeasurementReading("L3 – N", "238 V", false),
                MeasurementReading("L1 – L2 (Faz-Faz)", "401 V", false)
            ),
            options = listOf(
                "Trafo sargısı yanmış",
                "Ana kolonda nötr kopması (yüzer nötr) var",
                "Kompanzasyon kondansatörleri devrede kalmış",
                "Sadece L1 fazı sigortası atmış"
            ),
            correctIndex = 1,
            explanation = "Fazlar arası gerilim normalken (≈400 V) bir fazın 142 V'a düşüp diğerinin 308 V'a çıkması klasik nötr kopması belirtisidir. Yükü az olan fazda yüksek gerilim oluşur ve cihazlar yanar."
        ),
        FaultCase(
            id = "case_high_zs",
            title = "Vaka 3: Uzak Hat Kısa Devresinde Açmayan MCB",
            difficulty = "İleri",
            symptom = "Bahçe deposundaki 200 m uzak prizde gövdeye temas olduğunda C16 sigorta açmıyor, kablo ısınıyor.",
            measurements = listOf(
                MeasurementReading("L – N", "224 V", false),
                MeasurementReading("Döngü Empedansı (Zs)", "3,45 Ω", true),
                MeasurementReading("Tahmini Kısa Devre (Ik)", "66 A", true),
                MeasurementReading("C16 Manyetik Açma (Ia)", "160 A", true)
            ),
            options = listOf(
                "Kablo kesiti küçük / hat uzun olduğu için Zs çok yüksek",
                "Priz ters bağlanmış",
                "C16 yerine D16 takılmalı",
                "300 mA RCD yerine sigorta büyütülmeli"
            ),
            correctIndex = 0,
            explanation = "TN sistemde otomatik açma için Zs × Ia ≤ U0 (230 V) şartı sağlanmalıdır. C16 için maks Zs ≈ 1,44 Ω iken ölçülen 3,45 Ω değeri açma akımına ulaşılmasını engeller."
        ),
        FaultCase(
            id = "case_n_pe_voltage",
            title = "Vaka 4: Metal Gövdede Karıncalanma",
            difficulty = "Orta",
            symptom = "Çamaşır makinesinin metal kasasına dokunulduğunda hafif çarpma hissediliyor ve N-PE arasında gerilim ölçülüyor.",
            measurements = listOf(
                MeasurementReading("L – N", "228 V", false),
                MeasurementReading("N – PE (Gerilim)", "26 V", true),
                MeasurementReading("PE Sürekliliği", "Açık devre (>99 Ω)", true),
                MeasurementReading("L – PE (Gerilim)", "195 V", true)
            ),
            options = listOf(
                "Normal parazit gerilimidir",
                "Prizin veya hattın koruma (PE) iletkeni kopuk",
                "Makine motoru ters dönüyor",
                "Nötr rengi mavi değil siyah"
            ),
            correctIndex = 1,
            explanation = "PE hattı süreksiz olduğunda EMI filtre kapasitörleri ve kaçak akımlar gövde üzerinde potansiyel oluşturur. Derhal PE bağlantısı onarılmalı ve 30 mA RCD testi yapılmalıdır."
        ),
        FaultCase(
            id = "case_motor_mcb",
            title = "Vaka 5: Kalkışta Düşen Klima / Kompresör Sigortası",
            difficulty = "Temel",
            symptom = "Atölyedeki tek faz kompresör çalışmaya başladığı anda panodaki B16 otomatik sigorta hemen atıyor, ancak cihaz testte kısa devre vermiyor.",
            measurements = listOf(
                MeasurementReading("Sargı İzolasyonu", "280 MΩ", false),
                MeasurementReading("Nominal Akım", "11,5 A", false),
                MeasurementReading("Kalkış Piki (Pens)", "74 A", true),
                MeasurementReading("Mevcut Sigorta", "B16 (48–80 A)", true)
            ),
            options = listOf(
                "Kompresör tamamen yanmış",
                "Yüksek demeraj nedeniyle B16 yerine C16 eğrisi gerekir",
                "B32 sigorta takılmalı (kablo 2,5 mm² kalsa da)",
                "Toprak kablosu sökülmeli"
            ),
            correctIndex = 1,
            explanation = "B eğrili sigorta 3–5×In (48–80 A) bandında manyetik açma yapar. Endüktif motor/kompresör kalkışında 5–10×In aralığına dayanıklı C16 seçilmeli; kablo kesiti ise asla sigorta büyütülerek aşılmamalıdır."
        )
    )

    val panelParts = listOf(
        PanelPart(
            id = "spd",
            code = "SPD",
            title = "Parafudr (Tip 2 Aşırı Gerilim Koruması)",
            role = "Yıldırım ve şebeke anahtarlama piklerini toprağa deşarj ederek hassas cihazları korur.",
            fieldCheck = "Kartuş penceresi yeşil mi? Kablo boyları mümkün olduğunca kısa (≤0,5 m) ve düz mü?"
        ),
        PanelPart(
            id = "rcd300",
            code = "300mA S",
            title = "Ana Kaçak Akım Rölesi (Yangın Koruma)",
            role = "300 mA S-selektif gecikmeli röle; pano/hat yangın koruması ve alt RCD ile seçicilik sağlar.",
            fieldCheck = "Test butonu çalışıyor mu? Termik/manyetik ana şalter ile akım koordinasyonu uygun mu?"
        ),
        PanelPart(
            id = "rcd30",
            code = "30mA A",
            title = "Linyeler Kaçak Akım Rölesi (Hayat Koruma)",
            role = "İnsan hayatını korur; 30 mA ve ≤40 ms (5×IΔn) içinde devreyi keser. Tip A darbeli DC kaçakları da görür.",
            fieldCheck = "Her daire/ıslak hacim 30 mA altında mı? Çıkış nötrü başka RCD ile karışmış mı?"
        ),
        PanelPart(
            id = "mcb",
            code = "MCB",
            title = "Otomatik Sigortalar (B / C Eğrisi)",
            role = "Kablo aşırı yük ve kısa devre koruması (Ib ≤ In ≤ Iz). Aydınlatma B10, priz B16/C16 standardıdır.",
            fieldCheck = "Terminal vidaları torkunda mı? Kesit-sigorta uyumu doğru mu (1,5mm²→10A, 2,5mm²→16A)?"
        ),
        PanelPart(
            id = "nbar",
            code = "N",
            title = "Nötr Barası (Mavi İzole)",
            role = "Her RCD grubunun çıkış nötrleri ayrı izole barada toplanmalıdır.",
            fieldCheck = "Kablo yüksükleri takılı mı? Gevşeklik/ısınma veya renk karışıklığı var mı?"
        ),
        PanelPart(
            id = "pebar",
            code = "PE",
            title = "Topraklama Barası (Sarı-Yeşil)",
            role = "Tüm koruma iletkenlerinin ve metal pano gövdesinin bağlandığı eşpotansiyel bara.",
            fieldCheck = "Tek klemense tek iletken bağlanmış mı? Ana topraklama hattıyla süreklilik <1 Ω mu?"
        )
    )

    val badPractices = listOf(
        BadPracticeItem(
            title = "Tek MCB Klemensine Birden Fazla Kablo",
            riskLevel = "Yüksek",
            defect = "Farklı kesitlerde 2–3 kablonun aynı otomatik sigorta vidasına sıkıştırılması gevşemeye ve ark/ısınmaya yol açar.",
            correctFix = "Dağıtım bloğu, tarak bara (busbar) veya uygun yüksüklü klemens kullanın."
        ),
        BadPracticeItem(
            title = "Nötr ve Toprağın (N–PE) RCD Arkasında Birleştirilmesi",
            riskLevel = "Kritik",
            defect = "Sıfırlama (köprüleme) RCD çıkışında yapıldığında röle gereksiz atar veya koruma işlevini kaybeder.",
            correctFix = "TT ve TN-S sistemde N ve PE daima ayrı baralarda kalmalıdır; köprü yalnızca PEN ayrım noktasında (girişte) yapılır."
        ),
        BadPracticeItem(
            title = "Sarı-Yeşil Kablonun Faz veya Nötr Olarak Kullanılması",
            riskLevel = "Kritik",
            defect = "Saha bakımında ciddi elektrik çarpma riskine ve standart ihlaline neden olur.",
            correctFix = "Sarı-yeşil yalnızca PE koruma iletkeni, mavi nötr, kahverengi/siyah/gri faz olarak kullanılmalıdır."
        ),
        BadPracticeItem(
            title = "Düzgün Etiketlenmemiş Pano Şalterleri",
            riskLevel = "Orta",
            defect = "Acil durumda veya arıza izolasyonunda yanlış devrenin kesilmesine, zaman kaybına yol açar.",
            correctFix = "Her sigorta/RCD için kalıcı etiketleme ve pano kapağı içine güncel tek hat şeması koyun."
        ),
        BadPracticeItem(
            title = "Dış Ortamda IP Koruması Düşük Buat",
            riskLevel = "Yüksek",
            defect = "IP44 altı buatlar yağmur ve toz alarak izolasyon hatasına ve 30 mA RCD atmasına sebep olur.",
            correctFix = "Dış mekânda en az IP65 rakorlu buat ve korozyona dayanıklı bağlantı kullanın."
        ),
        BadPracticeItem(
            title = "1,5 mm² Kabloya 20 A / 25 A Sigorta Takılması",
            riskLevel = "Kritik",
            defect = "Kablo akım taşıma sınırını (Iz ≈ 15–16 A) aştığı için sigorta açmadan kablo yalıtımı erir ve yangın çıkar.",
            correctFix = "1,5 mm² Cu için maks B10/B13, 2,5 mm² Cu için maks B16/C16 seçilmelidir."
        )
    )

    val quizQuestions = listOf(
        LabQuizQuestion(
            topic = "Döngü Empedansı (Zs)",
            question = "TN sistemde 230 V şebekede B16 sigortanın (Ia = 80 A) manyetik açma şartı için maksimum Zs yaklaşık kaç Ω olmalıdır?",
            options = listOf("0,50 Ω", "1,44 Ω", "2,87 Ω", "5,00 Ω"),
            correctIndex = 2,
            explanation = "Zs ≤ U0 / Ia = 230 / 80 = 2,875 Ω (sıcaklık güvenlik katsayısı uygulanırsa pratikte ~2,3 Ω)."
        ),
        LabQuizQuestion(
            topic = "Nötr Kopması",
            question = "Üç fazlı dengesiz bir yükte ana nötr hattı koparsa hangi durum oluşur?",
            options = listOf(
                "Üç fazda da gerilim 0 V olur",
                "Yükü az olan fazda 230 V üzerinde aşırı gerilim oluşur",
                "Yalnızca fazlar arası gerilim 500 V olur",
                "Sadece topraklama direnci artar"
            ),
            correctIndex = 1,
            explanation = "Nötr noktası yüklü faz tarafına kayar; yükü hafif olan fazlarda 280–340 V gibi cihaz yakan gerilimler görülür."
        ),
        LabQuizQuestion(
            topic = "Kaçak Akım (RCD)",
            question = "Ana pano girişinde 300 mA S-selektif RCD kullanılmasının temel amacı nedir?",
            options = listOf(
                "Aydınlatma faturasını düşürmek",
                "Alt koldaki 30 mA RCD ile zaman seçiciliği (selektivite) sağlamak",
                "Gerilim düşümünü sıfırlamak",
                "Kısa devre akımını sınırlamak"
            ),
            correctIndex = 1,
            explanation = "Tip S (gecikmeli) 300 mA RCD, bir dairede kaçak olduğunda önce o dairedeki 30 mA rölenin açmasına fırsat tanır."
        ),
        LabQuizQuestion(
            topic = "ATS & Jeneratör",
            question = "TT şebekeli bir binada nötrü köprülü (topraklı) jeneratör bağlanırken kaç kutuplu ATS seçilmelidir?",
            options = listOf("2 kutuplu", "3 kutuplu", "4 kutuplu (Nötr dahil kesmeli)", "Tek kutuplu"),
            correctIndex = 2,
            explanation = "İki farklı topraklanmış nötr kaynağının paralel kalmaması ve dolaşım akımı oluşmaması için 4 kutuplu ATS kullanılır."
        ),
        LabQuizQuestion(
            topic = "Kompanzasyon",
            question = "Endüktif yükü baskın bir tesiste cos φ değeri 0,75'ten 0,98'e çıkarıldığında ne değişir?",
            options = listOf(
                "Aktif güç (kW) artar",
                "Şebekeden çekilen görünür güç (kVA) ve akım (A) düşer",
                "Kablo kesiti büyütülür",
                "Frekans 60 Hz olur"
            ),
            correctIndex = 1,
            explanation = "Aynı aktif işi (kW) yaparken reaktif akım azaldığı için toplam akım düşer, kayıplar azalır ve reaktif ceza önlenir."
        ),
        LabQuizQuestion(
            topic = "Kablo Renkleri",
            question = "IEC 60446 standardına göre nötr ve koruma (PE) iletkeni renkleri sırasıyla hangisidir?",
            options = listOf(
                "Siyah – Kırmızı",
                "Mavi – Sarı/Yeşil",
                "Kahverengi – Mavi",
                "Gri – Beyaz"
            ),
            correctIndex = 1,
            explanation = "Nötr daima mavi, koruma topraklama (PE) ise daima sarı-yeşil şeritlidir."
        ),
        LabQuizQuestion(
            topic = "Trafo Kısa Devre",
            question = "Trafo kısa devre gerilimi (uk%) düşerse trafo sekonderindeki 3 faz kısa devre akımı (Ik3) nasıl değişir?",
            options = listOf("Azalır", "Değişmez", "Artar", "Sıfırlanır"),
            correctIndex = 2,
            explanation = "Ik3 = In / (uk/100) formülü gereği uk küçüldükçe iç empedans düşer ve kısa devre akımı büyür."
        ),
        LabQuizQuestion(
            topic = "Kısa Devre Dayanımı",
            question = "Konut tipi B/C otomatik sigortalarda yaygın kesme kapasitesi (Icn) ve trafo yakınında dikkat edilmesi gereken değer hangisidir?",
            options = listOf("1 kA yeterli", "En az 6 kA (trafo dibi 10 kA+)", "0,5 kA", "100 A"),
            correctIndex = 1,
            explanation = "Konut içlerinde genelde 6 kA kullanılır; ana panolar ve trafo yakını yüksek Ik değerleri için 10 kA veya MCCB gerekir."
        )
    )
}
