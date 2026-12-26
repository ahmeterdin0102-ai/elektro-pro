package com.example.ui.regulations

enum class RegulationId(
    val shortTitle: String,
    val fullTitle: String,
    val gazetteInfo: String,
    val summary: String
) {
    PROJE(
        shortTitle = "Proje Yön.",
        fullTitle = "Elektrik Tesisleri Proje Yönetmeliği",
        gazetteInfo = "RG: 30.12.2014 / 29221",
        summary = "Elektrik üretim, depolama, iletim, dağıtım ve tüketim tesislerinin avan/uygulama proje hazırlık, onay ve yetki esasları."
    ),
    KABUL(
        shortTitle = "Kabul Yön.",
        fullTitle = "Elektrik Tesisleri Kabul Yönetmeliği",
        gazetteInfo = "RG: 07.05.1995 / 22280",
        summary = "Tamamlanan elektrik tesislerinin geçici ve kesin kabul süreçleri, heyet teşkili, saha testleri ve tutanak esasları."
    ),
    URETIM_DEPOLAMA(
        shortTitle = "Üretim & Dep.",
        fullTitle = "Elektrik Üretim ve Elektrik Depolama Tesisleri Kabul Yönetmeliği",
        gazetteInfo = "2026 Lisanssız & TEDAŞ Güncel",
        summary = "Lisanslı/lisanssız GES, RES ve depolama tesislerinde saatlik/aylık mahsuplaşma, 5 yıl ekipman yaşı, test ve kabul şartları."
    ),
    IC_TESISLER(
        shortTitle = "İç Tesisler",
        fullTitle = "Elektrik İç Tesisleri Yönetmeliği",
        gazetteInfo = "RG: 18565 + TS-HD 60364",
        summary = "Bina içi alçak gerilim tesisatı, gerilim düşümü, kablo kesitleri, priz-aydınlatma linyeleri, sigorta koruması ve güncel HD 60364 uyumu."
    ),
    KUVVETLI_AKIM(
        shortTitle = "Kuvvetli Akım",
        fullTitle = "Elektrik Kuvvetli Akım Tesisleri Yönetmeliği (EKAT)",
        gazetteInfo = "RG: 24246 + 2026 İSG Uyumu",
        summary = "AG ve YG kuvvetli akım tesislerinde emniyet mesafeleri, koridor genişlikleri, hava hatları ve EKAT çalışma belgesi kuralları."
    ),
    TOPRAKLAMALAR(
        shortTitle = "Topraklama",
        fullTitle = "Elektrik Tesislerinde Topraklamalar Yönetmeliği",
        gazetteInfo = "RG: 24500 + 23.12.2025/33116 RG",
        summary = "TT, TN, IT şebekeler, 50V sınırı, RCD koordinasyonu, İSG-KATİP sözleşmeli yıllık kontroller ve standart rapor formatı."
    ),
    YANGIN(
        shortTitle = "Yangın Yön.",
        fullTitle = "Binaların Yangından Korunması Hakkında Yönetmelik",
        gazetteInfo = "Elektrik Tesisatı & Acil Sistemler",
        summary = "Bina elektrik tesisatı yangın güvenliği, acil durum aydınlatması (lux/süre), TS EN 54 algılama ve jeneratör odası şartları."
    ),
    SAHA_DENETIM(
        shortTitle = "Saha Denetim",
        fullTitle = "Saha Denetim Kontrol Listesi",
        gazetteInfo = "İnteraktif Muayene Formu",
        summary = "Saha kabulü, periyodik kontrol ve pano denetimi sırasında işaretleyip kaydedebileceğiniz kategorize kontrol maddeleri."
    )
}

data class RegulationArticle(
    val id: String,
    val regulationId: RegulationId,
    val category: String,
    val articleNo: String,
    val title: String,
    val content: String,
    val keyValues: List<String> = emptyList(),
    val isCritical: Boolean = false
)

data class ChecklistEntry(
    val id: String,
    val category: String,
    val code: String,
    val description: String,
    val reference: String
)

object RegulationsRepository {

    val articles: List<RegulationArticle> = listOf(
        // ==================== 1. PROJE YÖNETMELİĞİ ====================
        RegulationArticle(
            id = "prj_1",
            regulationId = RegulationId.PROJE,
            category = "Kapsam ve Amaç",
            articleNo = "Madde 1 - 2",
            title = "Amaç, Kapsam ve İstisnalar",
            content = "Kamu veya özel sektör tarafından yurt düzeyinde kurulacak ya da tadil edilecek elektrik üretim, elektrik depolama, iletim, dağıtım ve tüketim tesisleri ile yardımcı tesislerin ilgili standartlara ve ulusal şebeke sistemine uyumlu şekilde projelendirilmesini kapsar. Bazı TCDD cer/sinyalizasyon beslemeleri, askeri tesisler ve özel Emniyet tesisleri kendi özel mevzuatlarına tabidir.",
            keyValues = listOf("Üretim & Depolama", "İletim & Dağıtım", "Tüketim Tesisleri")
        ),
        RegulationArticle(
            id = "prj_2",
            regulationId = RegulationId.PROJE,
            category = "Proje Aşamaları",
            articleNo = "Madde 4 - 5",
            title = "Avan (Ön) Proje",
            content = "Kesin/uygulama projesi öncesinde tesisin genel yerleşimini, ana elektriksel karakteristiğini, kurulu gücünü, enerji nakil/besleme yöntemlerini ve şebeke bağlantı noktasını gösteren ön tasarımdır. Depolamalı GES/RES ve büyük ölçekli sanayi yatırımlarında fizibilite ve şebeke entegrasyon onayında esas alınır.",
            keyValues = listOf("Yerleşim Planı", "Ana Tek Hat", "Kapasite Bilgisi")
        ),
        RegulationArticle(
            id = "prj_3",
            regulationId = RegulationId.PROJE,
            category = "Proje Aşamaları",
            articleNo = "Madde 6",
            title = "Uygulama (Kesin) Projesi İçeriği",
            content = "Sahadaki imalat ve montajın birebir yapılabileceği detayda hazırlanır. Tüm güç, akım taşıma, gerilim düşümü, kısa devre, topraklama ve koruma koordinasyonu hesapları; tek hat şemaları, kuvvet-aydınlatma-zayıf akım yerleşim planları, malzeme listeleri (BoQ) ve teknik şartnameler zorunludur.",
            keyValues = listOf("Hesap Raporları", "Tek Hat Şeması", "TSE / CE Uygunluk"),
            isCritical = true
        ),
        RegulationArticle(
            id = "prj_4",
            regulationId = RegulationId.PROJE,
            category = "Yetki ve Onay",
            articleNo = "Madde 7 - 8",
            title = "Proje Hazırlama Yetkisi (SMM)",
            content = "Elektrik projeleri ilgili branş mühendislerince (Elektrik, Elektrik-Elektronik) yürürlükteki mevzuata uygun Serbest Müşavir Mühendis (SMM) ve Büro Tescil Belgesi (BTB) kapsamında hazırlanıp imzalanmalıdır. Kullanılacak tüm ekipmanların TSE, EN, IEC veya CE belgeli olması şarttır.",
            keyValues = listOf("SMM / BTB Zorunlu", "Meslek Odası Kaydı")
        ),
        RegulationArticle(
            id = "prj_5",
            regulationId = RegulationId.PROJE,
            category = "Yetki ve Onay",
            articleNo = "Madde 9 - 10",
            title = "Proje Onay Mercileri",
            content = "Projeler Enerji ve Tabii Kaynaklar Bakanlığı veya yetkilendirdiği kurumlar (TEDAŞ, TEİAŞ, ilgili EDAŞ veya OSB) tarafından incelenir. Onaysız projeye göre tesis kurulumu ve enerji verilmesi yasaktır. Yetki sınırları Bakanlıkça yayımlanan güncel Yetkilendirme Tablolarına göre belirlenir.",
            keyValues = listOf("TEDAŞ / TEİAŞ", "EDAŞ / OSB", "Onaysız İmalat Yasak"),
            isCritical = true
        ),

        // ==================== 2. KABUL YÖNETMELİĞİ ====================
        RegulationArticle(
            id = "kbl_1",
            regulationId = RegulationId.KABUL,
            category = "Genel Esaslar",
            articleNo = "Madde 1 - 4",
            title = "Onaylı Proje Zorunluluğu",
            content = "Onaylı projesi bulunmayan hiçbir elektrik tesisinin kabulü yapılamaz. Tesisin onaylı projesine, fen ve sanat kurallarına, yürürlükteki yönetmeliklere (İç Tesisler, Kuvvetli Akım, Topraklamalar) ve ilgili standartlara tam uygunluğu aranır.",
            keyValues = listOf("Onaylı Proje Şart", "Standart Uygunluğu"),
            isCritical = true
        ),
        RegulationArticle(
            id = "kbl_2",
            regulationId = RegulationId.KABUL,
            category = "Başvuru ve Dosya",
            articleNo = "Madde 5",
            title = "Kabul Başvurusu ve Teknik Dosya",
            content = "Tesisin tamamlandığı yazılı olarak bildirilir. Dosyada onaylı vaziyet ve tek hat projeleri, malzeme tip test raporları, izolasyon ve topraklama ölçüm raporları, röle ayar cetvelleri, saha fotoğrafları ve yüklenici iş bitim belgeleri eksiksiz yer alır.",
            keyValues = listOf("Topraklama Raporu", "Tip Test Sertifikaları", "Röle Ayarları")
        ),
        RegulationArticle(
            id = "kbl_3",
            regulationId = RegulationId.KABUL,
            category = "Heyet ve Testler",
            articleNo = "Madde 6 - 8",
            title = "Kabul Heyeti Teşkili",
            content = "Yetkili kurum tarafından bir Başkan ve yeterli sayıda teknik üyeden oluşan Kabul Heyeti görevlendirilir. Heyette tesis sahibi, yüklenici temsilcisi ve ilgili enerji dağıtım/iletim kuruluşu temsilcileri saha incelemesinde hazır bulunur.",
            keyValues = listOf("Başkan + Teknik Üyeler", "EDAŞ / TEİAŞ Katılımı")
        ),
        RegulationArticle(
            id = "kbl_4",
            regulationId = RegulationId.KABUL,
            category = "Heyet ve Testler",
            articleNo = "Madde 9 - 11",
            title = "Geçici Kabul İnceleme ve Saha Testleri",
            content = "Makine, trafo, hücre, pano ve sayaç etiket değerleri projeyle karşılaştırılır. Topraklama direnç ölçümü, YG kablo izolasyon (meger) testi, koruma rölesi açtırma testleri ve devreye alma kontrolleri yapılarak Geçici Kabul Tutanağı düzenlenir.",
            keyValues = listOf("Etiket Kontrolü", "Meger & Röle Testi", "Geçici Kabul Tutanağı"),
            isCritical = true
        ),
        RegulationArticle(
            id = "kbl_5",
            regulationId = RegulationId.KABUL,
            category = "Kesin Kabul ve Tutanak",
            articleNo = "Madde 12 - 15",
            title = "Kesin Kabul Süreci (1 Yıl Sonra)",
            content = "Geçici kabulden genellikle 1 yıl sonra yapılır. Geçici kabuldeki eksiklerin giderilip giderilmediği ve işletme süresince normal kullanım altında imalat/montaj kusuru ortaya çıkıp çıkmadığı tespit edilir. Tutanaklarda tahrifat yapılamaz; standart tip format zorunludur.",
            keyValues = listOf("Süre: Genelde 1 Yıl", "Tahrifat Yasak", "Eksik Kapatma")
        ),

        // ==================== 3. ÜRETİM VE DEPOLAMA KABUL ====================
        RegulationArticle(
            id = "udk_1",
            regulationId = RegulationId.URETIM_DEPOLAMA,
            category = "Kapsam",
            articleNo = "Madde 1 - 2",
            title = "GES, RES ve Depolama Tesisleri Kapsamı",
            content = "Lisanslı ve lisanssız tüm elektrik üretim tesisleri (GES, RES, JES, BES, HES) ile müstakil veya üretime bütünleşik elektrik depolama tesislerinin can, mal ve şebeke güvenliği şartlarıyla kabul edilmesini düzenler.",
            keyValues = listOf("Lisanslı / Lisanssız", "GES / RES / Batarya")
        ),
        RegulationArticle(
            id = "udk_2",
            regulationId = RegulationId.URETIM_DEPOLAMA,
            category = "Ekipman ve Standart",
            articleNo = "Usul Esasları Md. 8",
            title = "Ekipman Üretim Yılı ve Etiket Uygunluğu",
            content = "Tesiste kullanılan PV paneller, inverterler, batarya modülleri, trafolar ve kesiciler onaylı projeyle birebir uyumlu, ilgili IEC/TSE standartlarına uygun ve kabul tarihinde genellikle son 5 yıl içinde üretilmiş yeni ekipman olmalıdır. Seri numaraları kabul tutanağına işlenir.",
            keyValues = listOf("Maks. 5 Yıl Üretim Yaşı", "Seri No Eşleşmesi", "IEC / TSE"),
            isCritical = true
        ),
        RegulationArticle(
            id = "udk_3",
            regulationId = RegulationId.URETIM_DEPOLAMA,
            category = "Kabul Testleri",
            articleNo = "Teknik Testler",
            title = "Şebeke Senkronizasyon ve Anti-Adalanma Testleri",
            content = "Şebeke kesintisinde inverterlerin yönetmelik süresinde devreden çıkması (anti-islanding), reaktif güç / cosφ kontrolü, harmonik limitleri (THD), haberleşme/SCADA veri aktarımı ve uzaktan durdurma-başlatma fonksiyonları test edilir.",
            keyValues = listOf("Anti-Adalanma", "SCADA / OSOS", "Reaktif & Cosφ"),
            isCritical = true
        ),
        RegulationArticle(
            id = "udk_4",
            regulationId = RegulationId.URETIM_DEPOLAMA,
            category = "Tutanak Esasları",
            articleNo = "Ek-1 Esasları",
            title = "Tek Kabul Kuralı ve Ek-1 Formatı",
            content = "Lisanssız üretim tesislerinde (mevzuatın izin verdiği istisnalar hariç) tesisin bütünü için tek kabul esastır. Başvuru dilekçesi ve tutanaklar güncel Ek-1 standart formatında hazırlanır; küçük çatı GES sistemlerinde ilgili dağıtım şirketi/POB kabul sürecini yürütür.",
            keyValues = listOf("Tek Kabul İlkesi", "Standart Ek-1 Formu")
        ),
        RegulationArticle(
            id = "udk_5",
            regulationId = RegulationId.URETIM_DEPOLAMA,
            category = "2026 Güncellemeleri",
            articleNo = "2026 Lisanssız Md. 5",
            title = "Saatlik vs Aylık Mahsuplaşma ve Depolama (1 Mayıs 2026)",
            content = "• Mesken aboneleri: Kurulu güç sözleşme gücünü aşamaz; mahsuplaşma AYLIK devam eder.\n• Ticari, sanayi ve diğer aboneler: 1 Mayıs 2026'dan itibaren SAATLİK mahsuplaşma geçerlidir (anlık öz tüketim kritiktir).\n• Sanayi/belediye/tarımsal sulama: Sözleşme gücünün 2 katına kadar çatı/cephe GES kurulabilir.\n• İzinsiz şebeke bağlantısına 3 yıla kadar başvuru yasağı uygulanır.",
            keyValues = listOf("Mesken: Aylık", "Ticari/Sanayi: Saatlik", "İzinsiz: 3 Yıl Yasak"),
            isCritical = true
        ),

        // ==================== 4. İÇ TESİSLER YÖNETMELİĞİ ====================
        RegulationArticle(
            id = "ict_1",
            regulationId = RegulationId.IC_TESISLER,
            category = "Gerilim Düşümü",
            articleNo = "Madde 57",
            title = "İzin Verilen Maksimum Gerilim Düşümü",
            content = "Yapı bağlantı kutusu (sayaç) ile en uzak tüketici arasındaki gerilim düşümü sınırları:\n• Aydınlatma ve priz devrelerinde: en çok %1,5\n• Motor ve kuvvet devrelerinde: en çok %3\n• Bina kendi trafosundan besleniyorsa trafo–yapı bağlantı arası ek %5'e kadar çıkabilir.",
            keyValues = listOf("Aydınlatma/Priz: ≤ %1,5", "Motor/Kuvvet: ≤ %3", "k(Bakır) = 56"),
            isCritical = true
        ),
        RegulationArticle(
            id = "ict_2",
            regulationId = RegulationId.IC_TESISLER,
            category = "Kablo ve Kesitler",
            articleNo = "Madde 56 - 58",
            title = "Minimum İletken Kesitleri",
            content = "Kablo seçimi hem ısıl (akım taşıma) hem de gerilim düşümü kriterine göre yapılır ve büyük olan kesit seçilir.\n• Yapı bağlantı hattı: Bakır min. 6 mm² (Alüminyum min. 10 mm²)\n• Kolon hatları (ana–tali pano): Bakır min. 4 mm²\n• Priz linyesi: Uygulamada min. 2,5 mm² Cu\n• Aydınlatma linyesi: Uygulamada min. 1,5 mm² Cu",
            keyValues = listOf("Besleme: ≥6 mm² Cu", "Kolon: ≥4 mm² Cu", "Priz: ≥2,5 mm² Cu"),
            isCritical = true
        ),
        RegulationArticle(
            id = "ict_3",
            regulationId = RegulationId.IC_TESISLER,
            category = "Sigorta ve Koruma",
            articleNo = "Madde 59",
            title = "Aşırı Akım Koruma Koordinasyonu",
            content = "Seçilen sigortanın/şalterin anma akımı (In), devrenin işletme akımından (Ib) büyük veya eşit, koruduğu kablonun sürekli akım taşıma kapasitesinden (Iz) küçük veya eşit olmalıdır. Konutlarda aydınlatmada 10A, priz linyelerinde 16A MCB standarttır.",
            keyValues = listOf("Ib ≤ In ≤ Iz", "Aydınlatma: 10A B", "Priz: 16A B/C"),
            isCritical = true
        ),
        RegulationArticle(
            id = "ict_4",
            regulationId = RegulationId.IC_TESISLER,
            category = "Priz ve Aydınlatma",
            articleNo = "Madde 50 - 54",
            title = "Linye Ayrımı ve Sorti Sınırları",
            content = "Aydınlatma ve priz devreleri ayrı linyelerden beslenmelidir. Yalnızca zorunlu hâllerde, panoda tek priz olmak şartıyla aydınlatma linyesine en çok 1 priz (veya priz linyesine 1 lamba) eklenebilir. Islak hacimlerde (banyo/mutfak) IP koruma sınıfı ve 30 mA kaçak akım rölesi zorunludur.",
            keyValues = listOf("Ayrı Linye Esası", "Maks. ~7–9 Sorti", "Islak Hacim: 30mA RCD")
        ),
        RegulationArticle(
            id = "ict_5",
            regulationId = RegulationId.IC_TESISLER,
            category = "İletken Renk Kodları",
            articleNo = "Standart TS HD 308",
            title = "Kablo İzole Renk Kodları",
            content = "Doğru tanımlama ve bakım güvenliği için:\n• Faz L1: Kahverengi\n• Faz L2: Siyah\n• Faz L3: Gri\n• Nötr (N): Açık Mavi\n• Koruma / Toprak (PE): Sarı-Yeşil",
            keyValues = listOf("L1/L2/L3: Kahve-Siyah-Gri", "N: Mavi", "PE: Sarı-Yeşil")
        ),
        RegulationArticle(
            id = "ict_6",
            regulationId = RegulationId.IC_TESISLER,
            category = "Priz ve Aydınlatma",
            articleNo = "TS HD 60364-7-701",
            title = "Banyo ve Islak Hacim Koruma Bölgeleri",
            content = "Küvet/duş çevresi bölgelere ayrılır:\n• Bölge 0 (küvet içi): maks. 12 V AC SELV ve IPX7\n• Bölge 1 (küvet üstü 2,25 m): IPX4/IPX5, priz yasak\n• Bölge 2 (0,6 m çevresi): IPX4, yalnızca tıraş prizi/özel armatür\n• Tüm devrelerde 30 mA kaçak akım rölesi (RCD) zorunludur.",
            keyValues = listOf("Bölge 0: 12V SELV", "Bölge 1-2: IPX4+", "30 mA RCD Zorunlu"),
            isCritical = true
        ),
        RegulationArticle(
            id = "ict_7",
            regulationId = RegulationId.IC_TESISLER,
            category = "Sigorta ve Koruma",
            articleNo = "Madde 60 - 63",
            title = "Tali Pano Yerleşimi ve Etiketleme",
            content = "Daire/tali panolar kolay ulaşılabilir, kuru, yangına dayanıklı bölgelerde ve genellikle yerden 150–180 cm yüksekliğe monte edilir. Pano kapısı/gövdesi topraklanmalı, her otomatik sigorta hangi linyeyi beslediğini gösterir şekilde kalıcı olarak etiketlenmelidir.",
            keyValues = listOf("Yükseklik: 150–180 cm", "Kapak Topraklama", "Tek Hat Etiketi")
        ),

        // ==================== 5. KUVVETLİ AKIM (EKAT) ====================
        RegulationArticle(
            id = "ekat_1",
            regulationId = RegulationId.KUVVETLI_AKIM,
            category = "Temel İlkeler",
            articleNo = "Madde 4 - 5",
            title = "Gerilim Sınıfları ve Dokunulmazlık İlkesi",
            content = "Etkin değeri 1000 V ve altındaki tesisler Alçak Gerilim (AG), 1000 V üstü Yüksek Gerilim (YG) sayılır. Herhangi bir kimsenin dikkatsizlikle dahi aktif (gerilimli) kısımlara doğrudan veya araçla dokunması imkansız hâle getirilmelidir.",
            keyValues = listOf("AG: ≤ 1000 V", "YG: > 1000 V"),
            isCritical = true
        ),
        RegulationArticle(
            id = "ekat_2",
            regulationId = RegulationId.KUVVETLI_AKIM,
            category = "Bina İçi Tesisler",
            articleNo = "Madde 35 / Çizelge-2",
            title = "Hücre ve Pano Geçit Genişlikleri",
            content = "Manevra ve denetleme koridorlarında güvenli müdahale için minimum açıklıklar bırakılmalıdır:\n• Tek taraflı gerilimli denetleme geçidi (F1): min. 1000 mm\n• İki taraflı manevra geçidi (F4): min. 1400 mm\n• 42V üzeri yalıtımsız parçalar 180 cm altındaysa muhafaza/tel kafes zorunludur.",
            keyValues = listOf("Tek Taraf: ≥1000 mm", "İki Taraf: ≥1400 mm", "42V+ Muhafaza"),
            isCritical = true
        ),
        RegulationArticle(
            id = "ekat_3",
            regulationId = RegulationId.KUVVETLI_AKIM,
            category = "Hava Hatları & Mesafeler",
            articleNo = "Madde 44",
            title = "Enerji Nakil Hatları Emniyet Mesafeleri",
            content = "İletkenlerin en büyük salgı (sarkma) durumunda binalara, ağaçlara, karayollarına ve demiryollarına bırakacağı minimum yatay/düşey mesafeler gerilim kademesine (1 kV – 36 kV – 154/380 kV) göre büyür.\n• Ağaçlara yaklaşma: ~1,5 m (AG) ile 5 m (YG) arası\n• Binalara yaklaşma: AG/OG'de ≥ 2 m'den başlayıp gerilimle artar\n• Yeraltı enerji kabloları doğalgaz/iletişim hatlarıyla uygun ayırma mesafesinde döşenir.",
            keyValues = listOf("Ağaç: 1,5–5 m", "Bina: ≥2 m+", "En Büyük Salgı Esası")
        ),
        RegulationArticle(
            id = "ekat_4",
            regulationId = RegulationId.KUVVETLI_AKIM,
            category = "Çalışma Güvenliği",
            articleNo = "Madde 60 & EKAT",
            title = "EKAT Yetki Belgesi ve Manevra",
            content = "Yüksek gerilimli tesislerde bakım, onarım ve manevra yapacak fen adamlarının 'EKAT' (Elektrik Kuvvetli Akım Tesislerinde Yüksek Gerilim Altında Çalışma İzin Belgesi) sahibi olması zorunludur. Kilitleme/etiketleme (LOTO), topraklama ve kısa devre etme prosedürü eksiksiz uygulanır.",
            keyValues = listOf("EKAT Belgesi Şart", "LOTO & Topraklama"),
            isCritical = true
        ),
        RegulationArticle(
            id = "ekat_5",
            regulationId = RegulationId.KUVVETLI_AKIM,
            category = "Bina İçi Tesisler",
            articleNo = "Madde 36 - 38",
            title = "Trafo Odası Güvenliği ve Yağ Toplama Çukuru",
            content = "Yağlı tip transformatörlerin bulunduğu odalarda trafo yağının tamamını alabilecek sızdırmaz yağ toplama çukuru ve alev tutucu ızgara/çakıl katmanı bulunmalıdır. Doğal veya cebri havalandırma açıklıkları yabancı cisim ve yağmur girişine karşı korumalı olmalı, kapılar dışa açılmalıdır.",
            keyValues = listOf("Yağ Çukuru Zorunlu", "Dışa Açılan Kapı", "Havalandırma")
        ),

        // ==================== 6. TOPRAKLAMALAR YÖNETMELİĞİ ====================
        RegulationArticle(
            id = "tpr_1",
            regulationId = RegulationId.TOPRAKLAMALAR,
            category = "Direnç ve Dokunma Gerilimi",
            articleNo = "Madde 5 - 8",
            title = "50V Dokunma Gerilimi ve Pratik Hedefler",
            content = "Yönetmelik tek bir sabit ohm dayatmaz; esas kriter hata anında tehlikeli dokunma geriliminin AC'de 50 V'u aşmamasıdır. Pratik tasarım hedefleri:\n• İşletme (nötr) topraklaması: ≤ 2 Ω\n• Koruma topraklaması: ≤ 5 Ω\n• Yıldırımdan korunma (paratoner): ≤ 10 Ω",
            keyValues = listOf("UL ≤ 50 V (AC)", "İşletme ≤ 2 Ω", "Koruma ≤ 5 Ω"),
            isCritical = true
        ),
        RegulationArticle(
            id = "tpr_2",
            regulationId = RegulationId.TOPRAKLAMALAR,
            category = "RCD ve TT Sistem",
            articleNo = "TT Formülü",
            title = "TT Sistemde RCD Koordinasyonu",
            content = "RA × IΔn ≤ 50 V koşulu sağlanmalıdır:\n• 30 mA RCD → Teorik üst sınır 1666 Ω (güvenli saha ≤ 200 Ω / ideal ≤ 5 Ω)\n• 300 mA RCD → Teorik üst sınır 166 Ω\n• Meskenlerde TT sistem yaygın olduğundan 30 mA hayat koruma ve 300 mA yangın koruma RCD zorunludur.",
            keyValues = listOf("RA × IΔn ≤ 50 V", "30 mA: Can Koruma", "300 mA: Yangın Koruma"),
            isCritical = true
        ),
        RegulationArticle(
            id = "tpr_3",
            regulationId = RegulationId.TOPRAKLAMALAR,
            category = "Şebeke Tipleri",
            articleNo = "TT / TN / IT",
            title = "Alçak Gerilim Topraklama Sistemleri",
            content = "• TT: Trafo nötrü ve cihaz gövdesi ayrı topraklara bağlıdır. RCD zorunludur.\n• TN (TN-S / TN-C / TN-C-S): Gövde doğrudan nötr/PE-PEN iletkenine bağlanır. Koruma koşulu: Zs × Ia ≤ U0.\n• IT: Trafo nötrü izoledir veya yüksek empedansla topraklıdır. İlk arızada enerji kesilmez, alarm verilir (ameliyathane, kritik proses).",
            keyValues = listOf("TT: RCD Zorunlu", "TN: Zs × Ia ≤ U0", "IT: Yalıtım İzleme")
        ),
        RegulationArticle(
            id = "tpr_4",
            regulationId = RegulationId.TOPRAKLAMALAR,
            category = "Temel ve Periyodik Kontrol",
            articleNo = "23.12.2025 / 33116 RG",
            title = "Temel Topraklaması ve 2026 Periyodik Kontrol Kuralları",
            content = "Yeni binalarda temel betonuna galvaniz şerit konularak temel topraklaması ve eşpotansiyel dengeleme barası yapılması esastır.\n\n23 Aralık 2025 (33116 sayılı RG) ve 01 Eylül 2025 ÇSGB kararı gereği:\n• Elektrik iç tesisatı, topraklama, paratoner, trafo ve jeneratör kontrolleri en fazla 1 YILDA BİR yapılır.\n• Tesisin onaylı PROJESİ aranır; projesi olmayan tesisatlar projelendirilmelidir.\n• Kontrolden en geç 1 gün önce İSG-KATİP sözleşmesi ve standart rapor formatı zorunludur.",
            keyValues = listOf("Yıllık Kontrol", "İSG-KATİP: -1 Gün", "Standart Rapor Zorunlu"),
            isCritical = true
        ),
        RegulationArticle(
            id = "tpr_5",
            regulationId = RegulationId.TOPRAKLAMALAR,
            category = "Temel ve Periyodik Kontrol",
            articleNo = "Madde 10 / Eşpotansiyel",
            title = "Ana ve Ek Eşpotansiyel Dengeleme",
            content = "Bina girişindeki su, doğalgaz ve ısıtma metal boruları, asansör rayları, çelik konstrüksiyon ve iletişim ekranları ana eşpotansiyel dengeleme barasına bağlanmalıdır. Banyo gibi yüksek riskli ıslak hacimlerde ise ek eşpotansiyel dengeleme uygulanır.",
            keyValues = listOf("Su/Gaz/Çelik Bağlantı", "Dokunma Farkı: 0 V")
        ),

        // ==================== 7. YANGINDAN KORUNMA ====================
        RegulationArticle(
            id = "yng_1",
            regulationId = RegulationId.YANGIN,
            category = "Genel Elektrik Güvenliği",
            articleNo = "Madde 67 - 69",
            title = "Kablo Geçişleri ve Yangın Bariyerleri",
            content = "Elektrik tesisatı İç Tesisler, Topraklamalar ve Kuvvetli Akım yönetmeliklerine uygun olmalıdır. Şaft ve yangın bölmesi kablo geçişleri, duman ve alevin yayılmasını önleyen sertifikalı yangın durdurucu (firestop) malzemelerle kapatılmalıdır.",
            keyValues = listOf("Firestop Bariyer", "Halojensiz Kablo (HFFR)")
        ),
        RegulationArticle(
            id = "yng_2",
            regulationId = RegulationId.YANGIN,
            category = "Acil Aydınlatma",
            articleNo = "Madde 70 - 73",
            title = "Acil Durum Aydınlatma Süre ve Lux Şartı",
            content = "Şebeke kesildiğinde otomatik devreye girer.\n• Standart süre: en az 60 dakika\n• Kullanıcı yükü > 200 kişi veya yüksek binalarda: en az 120 dakika\n• Kaçış yolu merkez hattı zemin aydınlık düzeyi: en az 1 lux (süre sonunda min. 0,5 lux)\n• Maks/Min aydınlatma oranı ≤ 40:1",
            keyValues = listOf("≥ 60 dk / ≥ 120 dk", "≥ 1 lux (Son: 0,5 lux)", "Max/Min ≤ 40"),
            isCritical = true
        ),
        RegulationArticle(
            id = "yng_3",
            regulationId = RegulationId.YANGIN,
            category = "Algılama ve Uyarı",
            articleNo = "Madde 74 - 83",
            title = "TS EN 54 Yangın Algılama Sistemi",
            content = "Dedektörler, ihbar butonları, siren/flaşörler ve yangın kontrol panellerinin tamamı TS EN 54 standartlarına uygun olmalıdır. Sistem; duman kontrol, basınçlandırma, söndürme, acil anons ve asansörlerin zemin kata çağrılması senaryolarıyla entegre çalışır.",
            keyValues = listOf("TS EN 54 Zorunlu", "Entegre Senaryo")
        ),
        RegulationArticle(
            id = "yng_4",
            regulationId = RegulationId.YANGIN,
            category = "Jeneratör Odaları",
            articleNo = "Madde 66",
            title = "Jeneratör Odası Yangın Dayanımı",
            content = "Jeneratör odasının duvar, taban ve tavanları en az 120 dakika yangına dayanıklı olmalıdır. Odadan temiz/pis su veya yanıcı gaz boruları geçirilemez; üst katta ıslak hacim (banyo/WC) düzenlenemez. Egzoz ve duman tahliyesi kaçış yollarını etkilememelidir.",
            keyValues = listOf("120 dk Dayanım", "Su/Gaz Borusu Yasak", "Üstte Islak Hacim Yok"),
            isCritical = true
        )
    )

    val checklistItems: List<ChecklistEntry> = listOf(
        // Pano & Sigorta
        ChecklistEntry("c1", "Pano ve Koruma", "P-01", "Ana panoda 300 mA selektif yangın koruma RCD, tali panolarda 30 mA hayat koruma RCD mevcut mu?", "İç Tes. / Topr."),
        ChecklistEntry("c2", "Pano ve Koruma", "P-02", "Sigorta/şalter anma akımları (In) kablo taşıma kapasitesine (Iz) uygun ve selektivite sağlanmış mı?", "İç Tes. Md.59"),
        ChecklistEntry("c3", "Pano ve Koruma", "P-03", "Tüm linyeler tek hat şemasıyla uyumlu etiketlenmiş ve pano kapağı topraklanmış mı?", "İç Tes. / EKAT"),
        ChecklistEntry("c4", "Pano ve Koruma", "P-04", "Pano önünde yalıtkan paspas ve en az 1000 mm serbest manevra boşluğu var mı?", "EKAT Md.35"),
        ChecklistEntry("c5", "Pano ve Koruma", "P-05", "Termal kamera kontrolünde klemens ve baralarda aşırı ısınma (ΔT > 15°C) tespit edilmedi mi?", "Bakım Std."),
        // Topraklama
        ChecklistEntry("c6", "Topraklama ve Eşpotansiyel", "T-01", "İşletme topraklaması (≤ 2 Ω) ve koruma topraklaması (≤ 5 Ω) güncel ölçümle doğrulandı mı?", "Topraklama Yön."),
        ChecklistEntry("c7", "Topraklama ve Eşpotansiyel", "T-02", "Ana eşpotansiyel dengeleme barasına temel, su/doğalgaz ve metal aksamlar bağlı mı?", "Topraklama Yön."),
        ChecklistEntry("c8", "Topraklama ve Eşpotansiyel", "T-03", "Kablo renk kodları (L: Kahve/Siyah/Gri, N: Mavi, PE: Sarı-Yeşil) eksiksiz uygulanmış mı?", "TS HD 308"),
        ChecklistEntry("c9", "Topraklama ve Eşpotansiyel", "T-04", "TT sistemlerde RA × IΔn ≤ 50 V şartı test cihazıyla doğrulandı mı?", "Topraklama Yön."),
        // Kablo & Gerilim Düşümü
        ChecklistEntry("c10", "Kablo ve Tesisat", "K-01", "Aydınlatma/priz linyelerinde gerilim düşümü ≤ %1,5 ve kuvvet hatlarında ≤ %3 mü?", "İç Tes. Md.57"),
        ChecklistEntry("c11", "Kablo ve Tesisat", "K-02", "Yapı bağlantı hattı en az 6 mm² Cu ve kolon hatları en az 4 mm² Cu mu?", "İç Tes. Md.56"),
        ChecklistEntry("c12", "Kablo ve Tesisat", "K-03", "Islak hacimlerde priz/armatür IP koruma sınıfları uygun mu?", "İç Tes."),
        // Yangın & Acil
        ChecklistEntry("c13", "Yangın ve Acil Sistemler", "Y-01", "Acil aydınlatma armatürleri en az 60/120 dk yanıyor ve ≥ 1 lux sağlıyor mu?", "Yangın Md.72"),
        ChecklistEntry("c14", "Yangın ve Acil Sistemler", "Y-02", "Şaft ve duvar kablo geçişlerinde sertifikalı firestop (yangın durdurucu) uygulanmış mı?", "Yangın Md.69"),
        ChecklistEntry("c15", "Yangın ve Acil Sistemler", "Y-03", "Yangın algılama sistemi (TS EN 54) test edildi ve duman tahliye/asansörle entegre mi?", "Yangın Md.74"),
        ChecklistEntry("c16", "Yangın ve Acil Sistemler", "Y-04", "Jeneratör odasından su/gaz borusu geçmiyor ve 120 dk yangın kapısı mevcut mu?", "Yangın Md.66"),
        // İSG / EKAT
        ChecklistEntry("c17", "İSG ve EKAT", "İ-01", "YG hücrelerinde görevli personelin geçerli EKAT belgesi mevcut mu?", "EKAT Md.60"),
        ChecklistEntry("c18", "İSG ve EKAT", "İ-02", "Tehlike/yüksek gerilim uyarı levhaları ve kilitleme/etiketleme (LOTO) ekipmanı hazır mı?", "EKAT / İSG")
    )

    fun buildCompactKnowledgeContext(): String = buildString {
        appendLine("UYGULAMA İÇİ TÜRK ELEKTRİK MEVZUATI VE 2026 GÜNCEL VERİ ÖZETİ:")
        articles.forEach { a ->
            appendLine("- [${a.id} | ${a.regulationId.shortTitle} | ${a.category} | ${a.articleNo}] ${a.title}: ${a.content.replace("\n", " ")}")
        }
        appendLine("2026 EPDK MESKEN ELEKTRİK TARİFELERİ (vergiler dahil, 4 Nisan 2026 bazlı): Düşük kademe (≤240 kWh/ay): 3,24 TL/kWh; Yüksek kademe (>240 kWh/ay): 4,86 TL/kWh; 3 Zamanlı Gece (22-06): 3,26 TL/kWh; Gündüz (06-17): 4,92 TL/kWh; Puant (17-22): 7,00 TL/kWh. SKTT limiti 2026: yıllık 4.000 kWh (2027 için 3.000 kWh duyuruldu, SKTT ~6,84 TL/kWh).")
        appendLine("2026 TR EV ŞARJ TARİFELERİ (ortalama, KDV dahil): ZES AC ~9,99, DC ~12,99-16,49 TL/kWh; Trugo AC ~9,95, DC ~13,78-14,98 TL/kWh; Eşarj AC ~9,90, DC ~11,50-13,50 TL/kWh; Voltrun AC ~9,90, DC ~10,49-12,90 TL/kWh.")
        appendLine("2026 ÇATI GES: Konut (3-50 kWp) ~650-900 USD/kWp (~32-45 bin TL/kWp), Sanayi (100 kWp-1 MWp) ~400-550 USD/kWp (~25,4-33,9 bin TL/kWp). 1 Mayıs 2026 itibarıyla ticari/sanayide saatlik, meskende aylık mahsuplaşma.")
    }
}
