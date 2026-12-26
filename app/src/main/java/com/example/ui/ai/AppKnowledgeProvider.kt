package com.example.ui.ai

import android.content.Context
import com.example.ui.calculators.CableRating
import com.example.ui.calculators.ElectricalEngineeringTables
import com.example.ui.energy.EvReferenceData
import com.example.ui.energy.SolarReferenceData
import com.example.ui.inspection.CheckStatus
import com.example.ui.inspection.InspectionRepository
import com.example.ui.lab.LabRepository
import com.example.ui.regulations.RegulationsRepository

private const val CHECKLIST_PREFS = "elektropro_saha_checklist"
private const val INSPECTION_PREFS_V2 = "elektropro_inspection_v2"
private const val BOOKMARKS_PREFS = "elektropro_reg_bookmarks"

data class KnowledgeModuleSummary(
    val id: String,
    val title: String,
    val detail: String
)

/**
 * Aggregates read-only structured data from all ElektroPro modules plus live
 * user checklist/bookmark state so Gemini answers with exact in-app values.
 */
object AppKnowledgeProvider {

    private fun resolveItemStatus(context: Context, itemId: String): CheckStatus {
        val v2Prefs = context.getSharedPreferences(INSPECTION_PREFS_V2, Context.MODE_PRIVATE)
        val saved = v2Prefs.getString("st_$itemId", null)
        if (saved != null) {
            return CheckStatus.entries.firstOrNull { it.name == saved } ?: CheckStatus.UNCHECKED
        }
        val legacyPrefs = context.getSharedPreferences(CHECKLIST_PREFS, Context.MODE_PRIVATE)
        return if (legacyPrefs.getBoolean(itemId, false)) CheckStatus.PASS else CheckStatus.UNCHECKED
    }

    fun listModules(context: Context? = null): List<KnowledgeModuleSummary> {
        val items = InspectionRepository.allItems
        var passCount = 0
        var failCount = 0
        var naCount = 0
        if (context != null) {
            items.forEach { item ->
                when (resolveItemStatus(context, item.id)) {
                    CheckStatus.PASS -> passCount++
                    CheckStatus.FAIL -> failCount++
                    CheckStatus.NA -> naCount++
                    CheckStatus.UNCHECKED -> Unit
                }
            }
        }
        val bookmarkCount = context?.let { ctx ->
            val prefs = ctx.getSharedPreferences(BOOKMARKS_PREFS, Context.MODE_PRIVATE)
            RegulationsRepository.articles.count { prefs.getBoolean(it.id, false) }
        } ?: 0

        return listOf(
            KnowledgeModuleSummary(
                id = "regulations",
                title = "Türk Elektrik Yönetmelikleri",
                detail = "${RegulationsRepository.articles.size} madde • 8 kategori • $bookmarkCount kayıtlı madde"
            ),
            KnowledgeModuleSummary(
                id = "checklist",
                title = "Saha Denetim Kontrol Listeleri",
                detail = "4 şablon • $passCount uygun, $failCount uygunsuz, $naCount k.dışı / ${items.size} madde"
            ),
            KnowledgeModuleSummary(
                id = "cables",
                title = "Kablo Kesit, Sigorta & RCD Tabloları",
                detail = "${ElectricalEngineeringTables.cableRatings.size} kesit (B1/C/D), topraklama ve RCD sınırları"
            ),
            KnowledgeModuleSummary(
                id = "solar",
                title = "Çatı GES & 2026 EPDK Tarifeleri",
                detail = "${SolarReferenceData.regions.size} bölge verimi, ${SolarReferenceData.panelSpecs.size} panel tipi, mahsuplaşma"
            ),
            KnowledgeModuleSummary(
                id = "ev",
                title = "EV Modelleri & TR Şarj Ağları",
                detail = "${EvReferenceData.vehiclePresets.size} araç, ${EvReferenceData.turkishNetworks.size} şarj ağı, SoH modeli"
            ),
            KnowledgeModuleSummary(
                id = "lab",
                title = "Saha Laboratuvarı & İleri Hesaplar",
                detail = "${LabRepository.faultCases.size} arıza vakası, ${LabRepository.badPractices.size} montaj hatası, Ik3/ATS"
            )
        )
    }

    fun buildFullContext(context: Context? = null): String = buildString {
        appendLine(RegulationsRepository.buildCompactKnowledgeContext())
        appendLine()

        // Electrical cable ampacity summary
        appendLine("UYGULAMA İÇİ KABLO AKIM TAŞIMA TABLOSU (Bakır Cu, 30°C, IEC 60364-5-52 özet):")
        ElectricalEngineeringTables.cableRatings.take(10).forEach { r: CableRating ->
            appendLine("- ${r.sectionMm2} mm² Cu: B1=${r.ampacityCuB1.toInt()}A, C=${r.ampacityCuC.toInt()}A, D=${r.ampacityCuD.toInt()}A")
        }
        appendLine("Standart MCB/MCCB akımları: ${ElectricalEngineeringTables.standardBreakersA.joinToString(", ")} A.")
        appendLine()

        // Solar GES regional yields & presets
        appendLine("UYGULAMA İÇİ ÇATI GES VERİLERİ:")
        appendLine("Bölge yıllık verim (kWh/kWp): " + SolarReferenceData.regions.joinToString(", ") { "${it.name}=${it.annualKwhPerKwp.toInt()}" })
        appendLine("Tarife presetleri: " + SolarReferenceData.tariffPresets.joinToString(", ") { "${it.label} (${it.pricePerKwh} TL/kWh)" })
        appendLine("Paneller: " + SolarReferenceData.panelSpecs.joinToString(", ") { "${it.wattPeak}Wp (${it.areaM2}m²)" })
        appendLine()

        // EV vehicles & charging networks
        appendLine("UYGULAMA İÇİ EV VE ŞARJ AĞLARI VERİLERİ:")
        appendLine("Benzin referansı: ${EvReferenceData.defaultFuelPricePerLiter} TL/L (2026 EPDK ort.)")
        appendLine("Araçlar: " + EvReferenceData.vehiclePresets.joinToString(", ") { "${it.name} (${it.batteryKwh}kWh, ${it.consumptionPer100Km}kWh/100km)" })
        EvReferenceData.turkishNetworks.forEach { n ->
            appendLine("- ${n.name} (maks ${n.maxPowerKw}kW, ${n.sockets}): AC ${n.acLabel}, DC ${n.dcLabel}")
        }
        appendLine()

        // Lab fault cases & bad practices
        appendLine("UYGULAMA İÇİ SAHA LABORATUVARI VAKALARI:")
        LabRepository.faultCases.forEach { fc ->
            appendLine("- ${fc.title}: ${fc.explanation}")
        }

        // Live user state (inspection v2 statuses/notes & bookmarked articles)
        if (context != null) {
            val v2Prefs = context.getSharedPreferences(INSPECTION_PREFS_V2, Context.MODE_PRIVATE)
            val items = InspectionRepository.allItems
            val statuses = items.associateWith { resolveItemStatus(context, it.id) }
            val passCount = statuses.values.count { it == CheckStatus.PASS }
            val failItems = statuses.filterValues { it == CheckStatus.FAIL }.keys.toList()
            val naCount = statuses.values.count { it == CheckStatus.NA }
            val pendingCount = statuses.values.count { it == CheckStatus.UNCHECKED }

            appendLine()
            appendLine("KULLANICININ CANLI SAHA DENETİM DURUMU (4 şablon, toplam ${items.size} madde): $passCount uygun, ${failItems.size} uygunsuz, $naCount kapsam dışı, $pendingCount bekliyor.")
            if (failItems.isNotEmpty()) {
                appendLine("Uygunsuz işaretlenen maddeler:")
                failItems.take(8).forEach { item ->
                    val note = v2Prefs.getString("note_${item.id}", "").orEmpty().trim()
                    val noteSuffix = if (note.isNotEmpty()) " [Not: $note]" else ""
                    appendLine("- [${item.template.shortTitle}] ${item.code} (${item.reference}): ${item.description}$noteSuffix")
                }
            }

            val bmPrefs = context.getSharedPreferences(BOOKMARKS_PREFS, Context.MODE_PRIVATE)
            val saved = RegulationsRepository.articles.filter { bmPrefs.getBoolean(it.id, false) }
            if (saved.isNotEmpty()) {
                appendLine("Kullanıcının kaydettiği (yer imi) yönetmelik maddeleri: " + saved.joinToString(", ") { "${it.regulationId.shortTitle} ${it.articleNo} (${it.title})" })
            }
        }
    }
}
