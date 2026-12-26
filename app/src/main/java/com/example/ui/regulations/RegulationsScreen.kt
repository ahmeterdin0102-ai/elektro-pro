package com.example.ui.regulations

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.ui.ai.SmartSearchState
import com.example.ui.components.SectionCard
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.EmeraldTertiary
import com.example.ui.theme.VoltageDanger
import com.example.ui.theme.VoltageWarning

private const val CHECKLIST_PREFS = "elektropro_saha_checklist"
private const val BOOKMARKS_PREFS = "elektropro_reg_bookmarks"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegulationsScreen(
    onAskGemini: (String) -> Unit,
    smartSearchState: SmartSearchState = SmartSearchState.Idle,
    onSmartSearch: (String) -> Unit = {},
    onClearSmartSearch: () -> Unit = {},
    initialRegulation: RegulationId? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(CHECKLIST_PREFS, Context.MODE_PRIVATE) }
    val bookmarkPrefs = remember(context) { context.getSharedPreferences(BOOKMARKS_PREFS, Context.MODE_PRIVATE) }

    var selectedRegulation by rememberSaveable { mutableStateOf(initialRegulation ?: RegulationId.IC_TESISLER) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedSubCategory by rememberSaveable { mutableStateOf("Tümü") }
    var onlyCritical by rememberSaveable { mutableStateOf(false) }
    var onlyBookmarked by rememberSaveable { mutableStateOf(false) }
    var expandAll by rememberSaveable { mutableStateOf(false) }
    var expandedArticleId by rememberSaveable { mutableStateOf<String?>(null) }
    var showDirectorySheet by rememberSaveable { mutableStateOf(false) }

    // Sync target regulation when navigating from HomeScreen quick links
    LaunchedEffect(initialRegulation) {
        if (initialRegulation != null) {
            selectedRegulation = initialRegulation
            selectedSubCategory = "Tümü"
            onlyBookmarked = false
            onlyCritical = false
            searchQuery = ""
        }
    }

    val checkedMap = remember {
        mutableStateMapOf<String, Boolean>().apply {
            RegulationsRepository.checklistItems.forEach { item ->
                put(item.id, prefs.getBoolean(item.id, false))
            }
        }
    }

    val bookmarkedMap = remember {
        mutableStateMapOf<String, Boolean>().apply {
            RegulationsRepository.articles.forEach { art ->
                put(art.id, bookmarkPrefs.getBoolean(art.id, false))
            }
        }
    }

    val totalBookmarks = bookmarkedMap.values.count { it }

    val subCategories = remember(selectedRegulation) {
        if (selectedRegulation == RegulationId.SAHA_DENETIM) {
            listOf("Tümü") + RegulationsRepository.checklistItems.map { it.category }.distinct()
        } else {
            listOf("Tümü") + RegulationsRepository.articles
                .filter { it.regulationId == selectedRegulation }
                .map { it.category }
                .distinct()
        }
    }

    val filteredArticles = remember(selectedRegulation, selectedSubCategory, searchQuery, onlyCritical, onlyBookmarked, totalBookmarks) {
        val q = searchQuery.trim().lowercase()
        val base = when {
            onlyBookmarked -> RegulationsRepository.articles.filter { bookmarkedMap[it.id] == true }
            q.isNotBlank() -> RegulationsRepository.articles.filter {
                it.title.lowercase().contains(q) ||
                    it.content.lowercase().contains(q) ||
                    it.articleNo.lowercase().contains(q) ||
                    it.category.lowercase().contains(q) ||
                    it.regulationId.fullTitle.lowercase().contains(q)
            }
            else -> RegulationsRepository.articles
                .filter { it.regulationId == selectedRegulation }
                .filter { selectedSubCategory == "Tümü" || it.category == selectedSubCategory }
        }
        base.filter { !onlyCritical || it.isCritical }
    }

    val filteredChecklist = remember(selectedSubCategory, searchQuery) {
        val q = searchQuery.trim().lowercase()
        RegulationsRepository.checklistItems
            .filter { selectedSubCategory == "Tümü" || it.category == selectedSubCategory || q.isNotBlank() }
            .filter {
                q.isBlank() || it.description.lowercase().contains(q) ||
                    it.code.lowercase().contains(q) || it.category.lowercase().contains(q)
            }
    }

    val totalCheck = RegulationsRepository.checklistItems.size
    val doneCheck = RegulationsRepository.checklistItems.count { checkedMap[it.id] == true }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + Directory Overview Button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Yönetmelikler ve Mevzuat",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "8 kategori • ${RegulationsRepository.articles.size} madde • 2025-2026 güncel RG",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { showDirectorySheet = true },
                    modifier = Modifier.testTag("reg_directory_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GridView,
                        contentDescription = "Tüm yönetmelikleri listele",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Search Bar + Smart Semantic Match
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        if (it.isBlank()) onClearSmartSearch()
                    },
                    placeholder = { Text("Doğal dilde sor veya madde ara (örn: banyo priz koruması)") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Ara") },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = {
                                searchQuery = ""
                                onClearSmartSearch()
                            }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Temizle")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("regulation_search_input")
                )

                if (searchQuery.isNotBlank()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onSmartSearch(searchQuery) },
                            colors = ButtonDefaults.buttonColors(containerColor = AmberSecondary, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            enabled = smartSearchState !is SmartSearchState.Loading,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("smart_search_button")
                        ) {
                            if (smartSearchState is SmartSearchState.Loading) {
                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp), color = Color.White)
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text("Akıllı Eşleştir (AI)", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onAskGemini("\"$searchQuery\" konusunda 2026 güncel Türk elektrik yönetmeliği hükümleri nelerdir?") },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Gemini'ye Sor", maxLines = 1)
                        }
                    }
                }

                when (smartSearchState) {
                    is SmartSearchState.Results -> {
                        SectionCard(borderColor = AmberSecondary.copy(alpha = 0.5f)) {
                            Text("Anlamsal Eşleşme Sonuçları", style = MaterialTheme.typography.titleSmall, color = AmberSecondary)
                            if (smartSearchState.suggestion.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(smartSearchState.suggestion, style = MaterialTheme.typography.bodySmall)
                            }
                            Spacer(Modifier.height(8.dp))
                            smartSearchState.matches.forEach { m ->
                                val art = RegulationsRepository.articles.firstOrNull { it.id == m.articleId }
                                if (art != null) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 3.dp)
                                            .clickable {
                                                selectedRegulation = art.regulationId
                                                selectedSubCategory = "Tümü"
                                                onlyBookmarked = false
                                                expandedArticleId = art.id
                                                searchQuery = ""
                                                onClearSmartSearch()
                                            }
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text("${art.regulationId.shortTitle} • ${art.articleNo}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                                Text("%${m.score} uyum", style = MaterialTheme.typography.labelSmall, color = EmeraldTertiary, fontWeight = FontWeight.Bold)
                                            }
                                            Text(art.title, style = MaterialTheme.typography.titleSmall)
                                            if (m.reason.isNotBlank()) {
                                                Text(m.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    is SmartSearchState.Error -> {
                        Text(smartSearchState.message, style = MaterialTheme.typography.bodySmall, color = VoltageDanger)
                    }
                    else -> {}
                }
            }
        }

        // Regulation Category Strip (8 Regulations)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RegulationId.entries.forEach { reg ->
                    val selected = !onlyBookmarked && selectedRegulation == reg
                    FilterChip(
                        selected = selected,
                        onClick = {
                            onlyBookmarked = false
                            selectedRegulation = reg
                            selectedSubCategory = "Tümü"
                            searchQuery = ""
                        },
                        label = { Text(reg.shortTitle, maxLines = 1, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                        leadingIcon = { Icon(regulationIcon(reg), contentDescription = null, modifier = Modifier.size(16.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("reg_chip_${reg.name.lowercase()}")
                    )
                }
            }
        }

        // Quick Tools Row: Bookmarks / Critical Only / Expand All
        if (searchQuery.isBlank() && (onlyBookmarked || selectedRegulation != RegulationId.SAHA_DENETIM)) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = onlyBookmarked,
                        onClick = { onlyBookmarked = !onlyBookmarked },
                        label = { Text("Kaydedilenler ($totalBookmarks)", maxLines = 1) },
                        leadingIcon = { Icon(Icons.Rounded.Bookmark, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AmberSecondary,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White
                        ),
                        modifier = Modifier.testTag("reg_filter_bookmarked")
                    )
                    FilterChip(
                        selected = onlyCritical,
                        onClick = { onlyCritical = !onlyCritical },
                        label = { Text("Kritik Maddeler", maxLines = 1) },
                        leadingIcon = { Icon(Icons.Rounded.Warning, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VoltageWarning,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White
                        ),
                        modifier = Modifier.testTag("reg_filter_critical")
                    )
                    FilterChip(
                        selected = expandAll,
                        onClick = { expandAll = !expandAll },
                        label = { Text(if (expandAll) "Daralt" else "Tümünü Aç", maxLines = 1) },
                        leadingIcon = {
                            Icon(
                                imageVector = if (expandAll) Icons.Rounded.UnfoldLess else Icons.Rounded.UnfoldMore,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("reg_expand_all_toggle")
                    )
                }
            }
        }

        // Selected Regulation Overview Banner
        if (searchQuery.isBlank() && !onlyBookmarked) {
            item {
                val isChecklist = selectedRegulation == RegulationId.SAHA_DENETIM
                val accent = regulationAccent(selectedRegulation)
                SectionCard(borderColor = accent.copy(alpha = 0.35f)) {
                    Surface(shape = RoundedCornerShape(6.dp), color = accent.copy(alpha = 0.14f)) {
                        Text(
                            text = selectedRegulation.gazetteInfo,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(selectedRegulation.fullTitle, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(selectedRegulation.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    if (isChecklist) {
                        Spacer(Modifier.height(12.dp))
                        val progress = if (totalCheck > 0) doneCheck.toFloat() / totalCheck else 0f
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Denetim İlerlemesi: $doneCheck / $totalCheck (%${(progress * 100).toInt()})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = accent)
                            TextButton(onClick = {
                                prefs.edit().clear().apply()
                                RegulationsRepository.checklistItems.forEach { checkedMap[it.id] = false }
                            }) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Sıfırla")
                            }
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            color = accent,
                            trackColor = accent.copy(alpha = 0.18f),
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50))
                        )
                    } else {
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { onAskGemini("${selectedRegulation.fullTitle} hakkında güncel ve önemli maddeleri özetler misin?") },
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("ask_gemini_regulation_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Bu Yönetmeliği Gemini'ye Sor", color = accent, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Sub-category filter chips inside regulation
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    subCategories.forEach { sub ->
                        val selected = selectedSubCategory == sub
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { selectedSubCategory = sub }
                        ) {
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }

        // Content List: Checklist vs Categorized Articles
        if (selectedRegulation == RegulationId.SAHA_DENETIM && searchQuery.isBlank() && !onlyBookmarked) {
            filteredChecklist.groupBy { it.category }.forEach { (category, itemsInCat) ->
                item(key = "cat_$category") {
                    CategorySectionHeader(title = category, count = itemsInCat.size)
                }
                items(itemsInCat, key = { it.id }) { entry ->
                    ChecklistItemCard(
                        entry = entry,
                        checked = checkedMap[entry.id] == true,
                        onToggle = { next ->
                            checkedMap[entry.id] = next
                            prefs.edit().putBoolean(entry.id, next).apply()
                        }
                    )
                }
            }
        } else {
            if (filteredArticles.isEmpty()) {
                item {
                    SectionCard {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = if (onlyBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = if (onlyBookmarked) "Henüz kaydedilen madde yok" else "Eşleşen madde bulunamadı",
                                style = MaterialTheme.typography.titleMedium
                            )
                            if (searchQuery.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                TextButton(onClick = {
                                    onAskGemini("\"$searchQuery\" konusuyla ilgili Türk elektrik yönetmeliklerinde hangi maddeler geçerlidir?")
                                }) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Gemini'ye Sor")
                                }
                            }
                        }
                    }
                }
            } else {
                val showGroupedHeaders = searchQuery.isBlank() && !onlyBookmarked
                if (showGroupedHeaders) {
                    filteredArticles.groupBy { it.category }.forEach { (cat, list) ->
                        item(key = "art_cat_$cat") {
                            CategorySectionHeader(title = cat, count = list.size)
                        }
                        items(list, key = { it.id }) { article ->
                            ArticleCard(
                                article = article,
                                expanded = expandAll || expandedArticleId == article.id,
                                bookmarked = bookmarkedMap[article.id] == true,
                                showRegulationBadge = false,
                                onToggle = { expandedArticleId = if (expandedArticleId == article.id) null else article.id },
                                onToggleBookmark = {
                                    val next = !(bookmarkedMap[article.id] ?: false)
                                    bookmarkedMap[article.id] = next
                                    bookmarkPrefs.edit().putBoolean(article.id, next).apply()
                                },
                                onAskGemini = {
                                    onAskGemini("${article.regulationId.fullTitle} ${article.articleNo} (${article.title}) hakkında detaylı bilgi ve saha uygulama örneği verir misin?")
                                }
                            )
                        }
                    }
                } else {
                    items(filteredArticles, key = { it.id }) { article ->
                        ArticleCard(
                            article = article,
                            expanded = expandAll || expandedArticleId == article.id || searchQuery.isNotBlank(),
                            bookmarked = bookmarkedMap[article.id] == true,
                            showRegulationBadge = true,
                            onToggle = { expandedArticleId = if (expandedArticleId == article.id) null else article.id },
                            onToggleBookmark = {
                                val next = !(bookmarkedMap[article.id] ?: false)
                                bookmarkedMap[article.id] = next
                                bookmarkPrefs.edit().putBoolean(article.id, next).apply()
                            },
                            onAskGemini = {
                                onAskGemini("${article.regulationId.fullTitle} ${article.articleNo} (${article.title}) hakkında detaylı bilgi ve saha uygulama örneği verir misin?")
                            }
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showDirectorySheet) {
        ModalBottomSheet(onDismissRequest = { showDirectorySheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Tüm Yönetmelik Kategorileri (8)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                RegulationId.entries.forEach { reg ->
                    val artCount = if (reg == RegulationId.SAHA_DENETIM) {
                        RegulationsRepository.checklistItems.size
                    } else {
                        RegulationsRepository.articles.count { it.regulationId == reg }
                    }
                    val critCount = RegulationsRepository.articles.count { it.regulationId == reg && it.isCritical }
                    RegulationDirectoryRow(
                        reg = reg,
                        selected = !onlyBookmarked && selectedRegulation == reg,
                        articleCount = artCount,
                        criticalCount = critCount,
                        onClick = {
                            onlyBookmarked = false
                            selectedRegulation = reg
                            selectedSubCategory = "Tümü"
                            searchQuery = ""
                            showDirectorySheet = false
                        }
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
