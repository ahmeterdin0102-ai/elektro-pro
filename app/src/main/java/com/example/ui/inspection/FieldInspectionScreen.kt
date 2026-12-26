package com.example.ui.inspection

import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SolarPower
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.SectionCard
import com.example.ui.regulations.CategorySectionHeader
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.EmeraldTertiary
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.VoltageDanger
import com.example.ui.theme.VoltageWarning
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val LEGACY_CHECKLIST_PREFS = "elektropro_saha_checklist"
private const val INSPECTION_PREFS_V2 = "elektropro_inspection_v2"

private enum class ItemFilter(val label: String) {
    ALL("Tümü"),
    PENDING("Bekleyen"),
    FAILED("Uygunsuz"),
    CRITICAL("Kritik")
}

@Composable
fun FieldInspectionScreen(
    onAskGemini: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val legacyPrefs = remember(context) { context.getSharedPreferences(LEGACY_CHECKLIST_PREFS, Context.MODE_PRIVATE) }
    val v2Prefs = remember(context) { context.getSharedPreferences(INSPECTION_PREFS_V2, Context.MODE_PRIVATE) }

    var activeTemplate by rememberSaveable { mutableStateOf(InspectionTemplate.GENERAL_PERIODIC) }
    var activeFilter by rememberSaveable { mutableStateOf(ItemFilter.ALL) }
    var siteCardExpanded by rememberSaveable { mutableStateOf(false) }
    var showResetDialog by rememberSaveable { mutableStateOf(false) }
    var expandedNoteItemId by rememberSaveable { mutableStateOf<String?>(null) }

    val defaultDate = remember { SimpleDateFormat("dd.MM.yyyy", Locale("tr", "TR")).format(Date()) }
    var facilityName by rememberSaveable { mutableStateOf(v2Prefs.getString("site_facility", "").orEmpty()) }
    var inspectorName by rememberSaveable { mutableStateOf(v2Prefs.getString("site_inspector", "").orEmpty()) }
    var dateText by rememberSaveable { mutableStateOf(v2Prefs.getString("site_date", defaultDate).orEmpty()) }
    var reportNo by rememberSaveable { mutableStateOf(v2Prefs.getString("site_report_no", "").orEmpty()) }
    var isgKatip by rememberSaveable { mutableStateOf(v2Prefs.getBoolean("site_isg_katip", false)) }

    val statusMap = remember {
        mutableStateMapOf<String, CheckStatus>().apply {
            InspectionRepository.allItems.forEach { item ->
                val saved = v2Prefs.getString("st_${item.id}", null)
                val status = when {
                    saved != null -> runCatching { CheckStatus.valueOf(saved) }.getOrDefault(CheckStatus.UNCHECKED)
                    legacyPrefs.getBoolean(item.id, false) -> CheckStatus.PASS
                    else -> CheckStatus.UNCHECKED
                }
                put(item.id, status)
            }
        }
    }

    val notesMap = remember {
        mutableStateMapOf<String, String>().apply {
            InspectionRepository.allItems.forEach { item ->
                put(item.id, v2Prefs.getString("note_${item.id}", "").orEmpty())
            }
        }
    }

    val updateStatus: (String, CheckStatus) -> Unit = { id, newStatus ->
        statusMap[id] = newStatus
        v2Prefs.edit().putString("st_$id", newStatus.name).apply()
        // Keep legacy boolean map synced for AI context compatibility
        legacyPrefs.edit().putBoolean(id, newStatus == CheckStatus.PASS).apply()
    }

    val updateNote: (String, String) -> Unit = { id, note ->
        notesMap[id] = note
        v2Prefs.edit().putString("note_$id", note).apply()
    }

    val templateItems = remember(activeTemplate) { InspectionRepository.itemsForTemplate(activeTemplate) }
    val passCount = templateItems.count { statusMap[it.id] == CheckStatus.PASS }
    val failCount = templateItems.count { statusMap[it.id] == CheckStatus.FAIL }
    val naCount = templateItems.count { statusMap[it.id] == CheckStatus.NA }
    val pendingCount = templateItems.size - passCount - failCount - naCount
    val evaluatedCount = passCount + failCount
    val compliancePct = if (evaluatedCount > 0) (passCount * 100) / evaluatedCount else 0

    val displayedItems = remember(templateItems, activeFilter, statusMap.toMap()) {
        when (activeFilter) {
            ItemFilter.ALL -> templateItems
            ItemFilter.PENDING -> templateItems.filter { (statusMap[it.id] ?: CheckStatus.UNCHECKED) == CheckStatus.UNCHECKED }
            ItemFilter.FAILED -> templateItems.filter { statusMap[it.id] == CheckStatus.FAIL }
            ItemFilter.CRITICAL -> templateItems.filter { it.isCritical }
        }
    }

    val siteInfo = InspectionSiteInfo(facilityName, inspectorName, dateText, reportNo, isgKatip)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        item {
            Column {
                Text(
                    text = "Saha Denetim & Kontrol Listeleri",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "4 Türk mevzuatı şablonu • Uygun / Uygunsuz / K. Dışı • Rapor paylaşımı",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Template Selector Strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InspectionTemplate.entries.forEach { tmpl ->
                    val selected = activeTemplate == tmpl
                    val icon = when (tmpl) {
                        InspectionTemplate.GENERAL_PERIODIC -> Icons.Rounded.Checklist
                        InspectionTemplate.ACCEPTANCE -> Icons.Rounded.FactCheck
                        InspectionTemplate.SOLAR_GES -> Icons.Rounded.SolarPower
                        InspectionTemplate.FIRE_SAFETY -> Icons.Rounded.LocalFireDepartment
                    }
                    FilterChip(
                        selected = selected,
                        onClick = {
                            activeTemplate = tmpl
                            activeFilter = ItemFilter.ALL
                        },
                        label = { Text(tmpl.shortTitle, maxLines = 1) },
                        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldTertiary,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White
                        ),
                        modifier = Modifier.testTag("inspection_tmpl_${tmpl.name.lowercase()}")
                    )
                }
            }
        }

        // Collapsible Site Metadata Card
        item {
            SectionCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { siteCardExpanded = !siteCardExpanded },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (facilityName.isNotBlank()) facilityName else "Tesis & Denetçi Bilgileri",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$dateText${if (reportNo.isNotBlank()) " • Rapor #$reportNo" else ""}${if (inspectorName.isNotBlank()) " • $inspectorName" else ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = if (siteCardExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (siteCardExpanded) "Daralt" else "Düzenle"
                    )
                }
                AnimatedVisibility(visible = siteCardExpanded) {
                    Column(
                        modifier = Modifier.padding(top = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = facilityName,
                            onValueChange = {
                                facilityName = it
                                v2Prefs.edit().putString("site_facility", it).apply()
                            },
                            label = { Text("Tesis / Bina Adı") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("site_facility_input")
                        )
                        OutlinedTextField(
                            value = inspectorName,
                            onValueChange = {
                                inspectorName = it
                                v2Prefs.edit().putString("site_inspector", it).apply()
                            },
                            label = { Text("Denetçi / SMM Mühendis") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = dateText,
                                onValueChange = {
                                    dateText = it
                                    v2Prefs.edit().putString("site_date", it).apply()
                                },
                                label = { Text("Tarih") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = reportNo,
                                onValueChange = {
                                    reportNo = it
                                    v2Prefs.edit().putString("site_report_no", it).apply()
                                },
                                label = { Text("Rapor No") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (activeTemplate == InspectionTemplate.GENERAL_PERIODIC) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable {
                                    isgKatip = !isgKatip
                                    v2Prefs.edit().putBoolean("site_isg_katip", isgKatip).apply()
                                }
                            ) {
                                Checkbox(
                                    checked = isgKatip,
                                    onCheckedChange = {
                                        isgKatip = it
                                        v2Prefs.edit().putBoolean("site_isg_katip", it).apply()
                                    }
                                )
                                Text(
                                    text = "İSG-KATİP sözleşmesi ≥1 gün önce tanımlandı",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }
        }

        // Compliance Summary Card + Stacked Bar + Actions
        item {
            SectionCard(borderColor = (if (failCount > 0) VoltageDanger else EmeraldTertiary).copy(alpha = 0.4f)) {
                Text(activeTemplate.fullTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(activeTemplate.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))

                // Stacked compliance bar
                val total = templateItems.size.coerceAtLeast(1).toFloat()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    if (passCount > 0) {
                        Box(Modifier.weight(passCount / total).height(10.dp).background(EmeraldTertiary))
                    }
                    if (failCount > 0) {
                        Box(Modifier.weight(failCount / total).height(10.dp).background(VoltageDanger))
                    }
                    if (naCount > 0) {
                        Box(Modifier.weight(naCount / total).height(10.dp).background(MaterialTheme.colorScheme.outline))
                    }
                    if (pendingCount > 0) {
                        Box(Modifier.weight(pendingCount / total).height(10.dp).background(Color.Transparent))
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatBadge("Uygun", "$passCount", EmeraldTertiary, Modifier.weight(1f))
                    StatBadge("Uygunsuz", "$failCount", VoltageDanger, Modifier.weight(1f))
                    StatBadge("K. Dışı", "$naCount", MaterialTheme.colorScheme.outline, Modifier.weight(1f))
                    StatBadge("Uygunluk", "%$compliancePct", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                }

                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val report = InspectionRepository.buildShareableReportText(activeTemplate, siteInfo, statusMap, notesMap)
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "${activeTemplate.fullTitle} Raporu")
                                putExtra(Intent.EXTRA_TEXT, report)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(sendIntent, "Denetim Raporunu Paylaş"))
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("inspection_share_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Rapor Paylaş", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            val failed = templateItems.filter { statusMap[it.id] == CheckStatus.FAIL }
                            val summaryPrompt = if (failed.isNotEmpty()) {
                                val list = failed.joinToString("; ") { "${it.code} (${it.reference}): ${it.description}" }
                                "Saha denetimimde (${activeTemplate.fullTitle}) şu maddeler UYGUNSUZ çıktı: $list. Düzeltici aksiyon planı ve mevzuat risklerini özetler misin?"
                            } else {
                                "${activeTemplate.fullTitle} kapsamında sahada en sık tespit edilen kritik uygunsuzlukları ve dikkat edilecek noktaları özetler misin?"
                            }
                            onAskGemini(summaryPrompt)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("inspection_ai_summary_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("AI Özet", maxLines = 1)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = { showResetDialog = true }, modifier = Modifier.testTag("inspection_reset_button")) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Bu Şablonu Sıfırla")
                    }
                }
            }
        }

        // Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ItemFilter.entries.forEach { f ->
                    FilterChip(
                        selected = activeFilter == f,
                        onClick = { activeFilter = f },
                        label = { Text(f.label, maxLines = 1) },
                        modifier = Modifier.testTag("inspection_filter_${f.name.lowercase()}")
                    )
                }
            }
        }

        // Categorized Checklist Items
        if (displayedItems.isEmpty()) {
            item {
                SectionCard {
                    Text(
                        text = "Bu filtrede gösterilecek madde bulunmuyor.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            displayedItems.groupBy { it.category }.forEach { (category, list) ->
                item(key = "insp_cat_${activeTemplate.name}_$category") {
                    CategorySectionHeader(title = category, count = list.size)
                }
                items(list, key = { it.id }) { entry ->
                    InspectionItemCard(
                        entry = entry,
                        status = statusMap[entry.id] ?: CheckStatus.UNCHECKED,
                        note = notesMap[entry.id].orEmpty(),
                        noteExpanded = expandedNoteItemId == entry.id,
                        onStatusSelected = { st ->
                            val next = if (statusMap[entry.id] == st) CheckStatus.UNCHECKED else st
                            updateStatus(entry.id, next)
                        },
                        onToggleNote = {
                            expandedNoteItemId = if (expandedNoteItemId == entry.id) null else entry.id
                        },
                        onNoteChanged = { updateNote(entry.id, it) },
                        onAskGemini = {
                            onAskGemini("${entry.reference} (${entry.code}): \"${entry.description}\" maddesi için sahada uygunluk nasıl sağlanır ve ölçüm nasıl yapılır?")
                        }
                    )
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Şablonu Sıfırla") },
            text = { Text("${activeTemplate.fullTitle} kapsamındaki tüm işaretlemeler ve notlar temizlenecektir.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        templateItems.forEach { item ->
                            updateStatus(item.id, CheckStatus.UNCHECKED)
                            updateNote(item.id, "")
                        }
                        showResetDialog = false
                    }
                ) {
                    Text("Sıfırla", color = VoltageDanger)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("İptal") }
            }
        )
    }
}

@Composable
private fun StatBadge(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.11f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
                fontWeight = FontWeight.Bold,
                color = color,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun InspectionItemCard(
    entry: InspectionCheckItem,
    status: CheckStatus,
    note: String,
    noteExpanded: Boolean,
    onStatusSelected: (CheckStatus) -> Unit,
    onToggleNote: () -> Unit,
    onNoteChanged: (String) -> Unit,
    onAskGemini: () -> Unit
) {
    val borderColor = when (status) {
        CheckStatus.PASS -> EmeraldTertiary.copy(alpha = 0.45f)
        CheckStatus.FAIL -> VoltageDanger.copy(alpha = 0.65f)
        CheckStatus.NA -> MaterialTheme.colorScheme.outline
        CheckStatus.UNCHECKED -> if (entry.isCritical) VoltageWarning.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant
    }
    val bgColor = when (status) {
        CheckStatus.PASS -> EmeraldTertiary.copy(alpha = 0.06f)
        CheckStatus.FAIL -> VoltageDanger.copy(alpha = 0.07f)
        else -> MaterialTheme.colorScheme.surface
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("inspection_item_${entry.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Text(
                        entry.code,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Text(
                    entry.reference,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                if (entry.isCritical) {
                    Surface(shape = RoundedCornerShape(6.dp), color = VoltageWarning.copy(alpha = 0.16f)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = VoltageWarning, modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("Kritik", style = MaterialTheme.typography.labelSmall, color = VoltageWarning, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(entry.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            if (!entry.toolHint.isNullOrBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    "Araç / Yöntem: ${entry.toolHint}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(8.dp))

            // Pass / Fail / N/A selector pills (48dp touch height via Surface/Row)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusActionChip(
                    label = "Uygun",
                    icon = Icons.Rounded.CheckCircle,
                    selected = status == CheckStatus.PASS,
                    accent = EmeraldTertiary,
                    onClick = { onStatusSelected(CheckStatus.PASS) },
                    modifier = Modifier.weight(1f).testTag("status_pass_${entry.id}")
                )
                StatusActionChip(
                    label = "Uygunsuz",
                    icon = Icons.Rounded.Cancel,
                    selected = status == CheckStatus.FAIL,
                    accent = VoltageDanger,
                    onClick = { onStatusSelected(CheckStatus.FAIL) },
                    modifier = Modifier.weight(1f).testTag("status_fail_${entry.id}")
                )
                StatusActionChip(
                    label = "K. Dışı",
                    icon = Icons.Rounded.RemoveCircleOutline,
                    selected = status == CheckStatus.NA,
                    accent = MaterialTheme.colorScheme.outline,
                    onClick = { onStatusSelected(CheckStatus.NA) },
                    modifier = Modifier.weight(1f).testTag("status_na_${entry.id}")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onToggleNote) {
                    Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (note.isNotBlank()) "Notu Düzenle" else "Not / Ölçüm Ekle", style = MaterialTheme.typography.labelMedium)
                }
                if (status == CheckStatus.FAIL) {
                    TextButton(onClick = onAskGemini) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = AmberSecondary, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Çözüm Öner (AI)", color = AmberSecondary, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            AnimatedVisibility(visible = noteExpanded || note.isNotBlank()) {
                OutlinedTextField(
                    value = note,
                    onValueChange = onNoteChanged,
                    placeholder = { Text("Örn: RA = 2,4 Ω ölçüldü / düzeltme tarihi...") },
                    maxLines = 3,
                    shape = RoundedCornerShape(10.dp),
                    textStyle = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun StatusActionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) accent.copy(alpha = 0.20f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) accent else MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
