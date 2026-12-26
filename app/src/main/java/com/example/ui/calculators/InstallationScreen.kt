package com.example.ui.calculators

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cable
import androidx.compose.material.icons.rounded.ElectricalServices
import androidx.compose.material.icons.rounded.PrecisionManufacturing
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SettingsInputComponent
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.SectionCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.EmeraldTertiary

private data class CalcTabMeta(
    val title: String,
    val icon: ImageVector,
    val tag: String
)

private val electricalCalculatorTabs = listOf(
    CalcTabMeta("Kablo Kesiti", Icons.Rounded.Cable, "elec_tab_cable"),
    CalcTabMeta("Sigorta & Şalter", Icons.Rounded.SettingsInputComponent, "elec_tab_breaker"),
    CalcTabMeta("Gerilim Düşümü", Icons.Rounded.TrendingDown, "elec_tab_vdrop"),
    CalcTabMeta("Topraklama", Icons.Rounded.Security, "elec_tab_grounding"),
    CalcTabMeta("Kaçak Akım", Icons.Rounded.Shield, "elec_tab_rcd")
)

/**
 * Dedicated Elektrik Hesaplayıcıları module hosting interactive inputs and results for:
 * Kablo kesiti, Sigorta & Şalter, Gerilim düşümü, Topraklama, and Kaçak akım (RCD).
 */
@Composable
fun InstallationScreen(
    modifier: Modifier = Modifier,
    initialTab: Int = 0
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(initialTab.coerceIn(0, electricalCalculatorTabs.lastIndex)) }

    LaunchedEffect(initialTab) {
        if (initialTab in electricalCalculatorTabs.indices) {
            selectedTab = initialTab
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Elektrik Hesaplayıcıları",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Kablo kesiti, sigorta/şalter, gerilim düşümü, topraklama ve kaçak akım (RCD)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                electricalCalculatorTabs.forEachIndexed { index, meta ->
                    val isSelected = selectedTab == index
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedTab = index },
                        label = { Text(meta.title, maxLines = 1) },
                        leadingIcon = {
                            Icon(
                                imageVector = meta.icon,
                                contentDescription = null,
                                modifier = Modifier.size(FilterChipDefaults.IconSize)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag(meta.tag)
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> item { CableSectionCalculatorView() }
            1 -> item { BreakerSelectorView() }
            2 -> item { VoltageDropCalculatorView() }
            3 -> item { GroundingCalculatorView() }
            4 -> item { RcdCalculatorView() }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

/**
 * Interactive Priz/Anahtar and Motor Kumanda wiring schematics screen.
 */
@Composable
fun SchematicsScreen(
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf(
        CalcTabMeta("Priz / Anahtar", Icons.Rounded.ElectricalServices, "schematic_tab_switch"),
        CalcTabMeta("Motor Kumanda", Icons.Rounded.PrecisionManufacturing, "schematic_tab_motor"),
        CalcTabMeta("Bağlantı Lab", Icons.Rounded.Cable, "schematic_tab_wiring_lab")
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Bağlantı ve Kumanda Şemaları",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "İnteraktif anahtar, priz ve motor kontaktör bağlantı simülatörleri",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tabs.forEachIndexed { index, meta ->
                    val isSelected = selectedTab == index
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedTab = index },
                        label = { Text(meta.title, maxLines = 1) },
                        leadingIcon = {
                            Icon(
                                imageVector = meta.icon,
                                contentDescription = null,
                                modifier = Modifier.size(FilterChipDefaults.IconSize)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag(meta.tag)
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> item {
                SectionCard {
                    SectionHeader(
                        title = "Priz ve Anahtar Bağlantı Şemaları",
                        subtitle = "İnteraktif anahtar simülasyonlu kablo şemaları",
                        icon = Icons.Rounded.ElectricalServices,
                        accentColor = AmberSecondary
                    )
                    Spacer(Modifier.height(12.dp))
                    SwitchSchematicInteractive()
                }
            }
            1 -> item {
                SectionCard {
                    SectionHeader(
                        title = "Motor Bağlantı ve Kumanda Şemaları",
                        subtitle = "Animasyonlu motor, kontaktör ve zaman röleli yol verme",
                        icon = Icons.Rounded.PrecisionManufacturing,
                        accentColor = EmeraldTertiary
                    )
                    Spacer(Modifier.height(12.dp))
                    MotorSchematicInteractive()
                }
            }
            2 -> item {
                WiringLabInteractive()
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
