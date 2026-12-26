package com.example

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.EnergySavingsLeaf
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EnergySavingsLeaf
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.ai.AiAssistantScreen
import com.example.ui.ai.AiViewModel
import com.example.ui.calculators.InstallationScreen
import com.example.ui.calculators.PowerCalculatorsScreen
import com.example.ui.calculators.SchematicsScreen
import com.example.ui.lab.LabScreen
import com.example.ui.energy.ApplianceScreen
import com.example.ui.energy.EvScreen
import com.example.ui.energy.SolarScreen
import com.example.ui.home.HomeScreen
import com.example.ui.home.HomeShortcutTarget
import com.example.ui.inspection.FieldInspectionScreen
import com.example.ui.regulations.RegulationId
import com.example.ui.regulations.RegulationsScreen

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    HOME("Ana Sayfa", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    REGULATIONS("Mevzuat", Icons.Rounded.Gavel, Icons.Outlined.Gavel, "nav_regulations"),
    CALCULATORS("Hesapla", Icons.Rounded.Calculate, Icons.Outlined.Calculate, "nav_calculators"),
    ENERGY("Enerji", Icons.Rounded.EnergySavingsLeaf, Icons.Outlined.EnergySavingsLeaf, "nav_energy"),
    GEMINI("Gemini AI", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_gemini")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ElektroProApp(
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    aiViewModel: AiViewModel = viewModel()
) {
    var activeTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var calcSubIndex by rememberSaveable { mutableIntStateOf(0) } // 0=Elektrik, 1=Güç, 2=Saha Lab, 3=Şema
    var elecCalcInitialTab by rememberSaveable { mutableIntStateOf(0) }
    var labInitialSection by rememberSaveable { mutableIntStateOf(0) }
    var energySubIndex by rememberSaveable { mutableIntStateOf(0) } // 0=GES, 1=Klima, 2=EV
    var regSubIndex by rememberSaveable { mutableIntStateOf(0) } // 0=Yönetmelikler, 1=Saha Denetim
    var selectedRegulationTarget by rememberSaveable { mutableStateOf<RegulationId?>(null) }
    var pendingAiPrompt by rememberSaveable { mutableStateOf<String?>(null) }
    val smartSearchState by aiViewModel.smartSearchState.collectAsStateWithLifecycle()

    if (activeTab != MainTab.HOME) {
        BackHandler {
            activeTab = MainTab.HOME
        }
    }

    val askGemini: (String) -> Unit = { prompt ->
        pendingAiPrompt = prompt
        activeTab = MainTab.GEMINI
    }

    val handleShortcut: (HomeShortcutTarget, RegulationId?) -> Unit = { target, regId ->
        when (target) {
            HomeShortcutTarget.ELECTRICAL_CALC -> {
                elecCalcInitialTab = 0
                calcSubIndex = 0
                activeTab = MainTab.CALCULATORS
            }
            HomeShortcutTarget.POWER_CALC -> {
                calcSubIndex = 1
                activeTab = MainTab.CALCULATORS
            }
            HomeShortcutTarget.FIELD_LAB -> {
                labInitialSection = 0
                calcSubIndex = 2
                activeTab = MainTab.CALCULATORS
            }
            HomeShortcutTarget.FIELD_CALCS -> {
                labInitialSection = 1
                calcSubIndex = 2
                activeTab = MainTab.CALCULATORS
            }
            HomeShortcutTarget.SCHEMATICS -> {
                calcSubIndex = 3
                activeTab = MainTab.CALCULATORS
            }
            HomeShortcutTarget.REGULATIONS -> {
                regSubIndex = 0
                selectedRegulationTarget = regId ?: RegulationId.IC_TESISLER
                activeTab = MainTab.REGULATIONS
            }
            HomeShortcutTarget.FIELD_CHECKLIST -> {
                regSubIndex = 1
                activeTab = MainTab.REGULATIONS
            }
            HomeShortcutTarget.SOLAR_GES -> {
                energySubIndex = 0
                activeTab = MainTab.ENERGY
            }
            HomeShortcutTarget.APPLIANCE_AC -> {
                energySubIndex = 1
                activeTab = MainTab.ENERGY
            }
            HomeShortcutTarget.EV_CENTER -> {
                energySubIndex = 2
                activeTab = MainTab.ENERGY
            }
            HomeShortcutTarget.GEMINI_AI -> {
                activeTab = MainTab.GEMINI
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = "ElektroPro",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = onToggleTheme,
                            modifier = Modifier.testTag("theme_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (darkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = if (darkTheme) "Açık tema" else "Koyu tema"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        MainTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail {
                        Spacer(Modifier.weight(0.2f))
                        MainTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 760.dp)
                    ) {
                        when (activeTab) {
                            MainTab.HOME -> HomeScreen(onNavigate = handleShortcut)
                            MainTab.REGULATIONS -> {
                                val regOptions = listOf("Yönetmelikler", "Saha Denetim")
                                SingleChoiceSegmentedButtonRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp)
                                ) {
                                    regOptions.forEachIndexed { index, label ->
                                        SegmentedButton(
                                            selected = regSubIndex == index,
                                            onClick = { regSubIndex = index },
                                            shape = SegmentedButtonDefaults.itemShape(
                                                index = index,
                                                count = regOptions.size
                                            ),
                                            modifier = Modifier.testTag("reg_segment_$index")
                                        ) {
                                            Text(label, maxLines = 1)
                                        }
                                    }
                                }
                                if (regSubIndex == 0) {
                                    RegulationsScreen(
                                        onAskGemini = askGemini,
                                        smartSearchState = smartSearchState,
                                        onSmartSearch = { aiViewModel.smartSearchRegulations(it) },
                                        onClearSmartSearch = { aiViewModel.clearSmartSearch() },
                                        initialRegulation = selectedRegulationTarget,
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    FieldInspectionScreen(
                                        onAskGemini = askGemini,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            MainTab.CALCULATORS -> {
                                val calcOptions = listOf("Elektrik", "Güç", "Saha Lab", "Şema")
                                SingleChoiceSegmentedButtonRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp)
                                ) {
                                    calcOptions.forEachIndexed { index, label ->
                                        SegmentedButton(
                                            selected = calcSubIndex == index,
                                            onClick = { calcSubIndex = index },
                                            shape = SegmentedButtonDefaults.itemShape(
                                                index = index,
                                                count = calcOptions.size
                                            ),
                                            modifier = Modifier.testTag("calc_segment_$index")
                                        ) {
                                            Text(label, maxLines = 1)
                                        }
                                    }
                                }
                                when (calcSubIndex) {
                                    0 -> InstallationScreen(
                                        initialTab = elecCalcInitialTab,
                                        modifier = Modifier.weight(1f)
                                    )
                                    1 -> PowerCalculatorsScreen(modifier = Modifier.weight(1f))
                                    2 -> LabScreen(
                                        initialSection = labInitialSection,
                                        modifier = Modifier.weight(1f)
                                    )
                                    else -> SchematicsScreen(modifier = Modifier.weight(1f))
                                }
                            }
                            MainTab.ENERGY -> {
                                val energyOptions = listOf("Çatı GES", "Klima / Eşya", "EV Araç")
                                SingleChoiceSegmentedButtonRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp)
                                ) {
                                    energyOptions.forEachIndexed { index, label ->
                                        SegmentedButton(
                                            selected = energySubIndex == index,
                                            onClick = { energySubIndex = index },
                                            shape = SegmentedButtonDefaults.itemShape(
                                                index = index,
                                                count = energyOptions.size
                                            )
                                        ) {
                                            Text(label, maxLines = 1)
                                        }
                                    }
                                }
                                when (energySubIndex) {
                                    0 -> SolarScreen(onAskGemini = askGemini, modifier = Modifier.weight(1f))
                                    1 -> ApplianceScreen(modifier = Modifier.weight(1f))
                                    else -> EvScreen(onAskGemini = askGemini, modifier = Modifier.weight(1f))
                                }
                            }
                            MainTab.GEMINI -> AiAssistantScreen(
                                viewModel = aiViewModel,
                                pendingPrompt = pendingAiPrompt,
                                onPendingPromptConsumed = { pendingAiPrompt = null }
                            )
                        }
                    }
                }
            }
        }
    }
}
