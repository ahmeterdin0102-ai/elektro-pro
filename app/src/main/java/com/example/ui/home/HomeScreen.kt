package com.example.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Cable
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.EvStation
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.SolarPower
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.HeroBannerCard
import com.example.ui.components.SectionHeader
import com.example.ui.regulations.RegulationId
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.EmeraldTertiary
import com.example.ui.theme.VoltageDanger

enum class HomeShortcutTarget {
    ELECTRICAL_CALC,
    POWER_CALC,
    FIELD_LAB,
    FIELD_CALCS,
    SCHEMATICS,
    REGULATIONS,
    FIELD_CHECKLIST,
    SOLAR_GES,
    APPLIANCE_AC,
    EV_CENTER,
    GEMINI_AI
}

@Composable
fun HomeScreen(
    onNavigate: (HomeShortcutTarget, RegulationId?) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Banner
        item {
            HeroBannerCard(
                imageRes = R.drawable.img_hero_dashboard_1798288553600,
                badge = "ELEKTROPRO • MÜHENDİSLİK PAKETİ",
                title = "Elektrik Hesap, Mevzuat & Enerji",
                subtitle = "Güç hesapları, 8 Türk yönetmeliği, şemalar, Çatı GES, EV ve Gemini AI",
                accentColor = Color(0xFF38BDF8),
                footer = {
                    Button(
                        onClick = { onNavigate(HomeShortcutTarget.GEMINI_AI, null) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFF59E0B),
                            contentColor = Color(0xFF0A1C32)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("home_open_gemini_cta")
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Gemini'ye Sor (Ücretsiz AI)", fontWeight = FontWeight.Bold)
                    }
                }
            )
        }

        // Quick Module Grid (2 columns)
        item {
            SectionHeader(
                title = "Mühendislik Modülleri",
                subtitle = "Tüm hesaplayıcılar, şemalar ve saha rehberleri"
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ModuleTile(
                    title = "Elektrik Hesapları",
                    subtitle = "Kablo, sigorta, gerilim, RCD",
                    icon = Icons.Rounded.Cable,
                    accent = AmberSecondary,
                    onClick = { onNavigate(HomeShortcutTarget.ELECTRICAL_CALC, null) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tile_installation")
                )
                ModuleTile(
                    title = "Güç Hesapları",
                    subtitle = "1F/3F, cosφ, Ohm",
                    icon = Icons.Rounded.Bolt,
                    accent = MaterialTheme.colorScheme.primary,
                    onClick = { onNavigate(HomeShortcutTarget.POWER_CALC, null) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tile_power")
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ModuleTile(
                    title = "Saha Laboratuvarı",
                    subtitle = "Nötr, vaka, röntgen, test",
                    icon = Icons.Rounded.Science,
                    accent = VoltageDanger,
                    onClick = { onNavigate(HomeShortcutTarget.FIELD_LAB, null) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tile_field_lab")
                )
                ModuleTile(
                    title = "İleri Hesaplar",
                    subtitle = "Ik3, kVAr, jeneratör, ATS",
                    icon = Icons.Rounded.Tune,
                    accent = EmeraldTertiary,
                    onClick = { onNavigate(HomeShortcutTarget.FIELD_CALCS, null) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tile_field_calcs")
                )
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onNavigate(HomeShortcutTarget.SCHEMATICS, null) }
                    .testTag("tile_schematics")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Cable,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Priz, Anahtar & Motor Şemaları",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "İnteraktif bağlantı ve kontaktör kumanda simülasyonları",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Şemaları aç",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ModuleTile(
                    title = "Yönetmelikler",
                    subtitle = "8 kategori • Madde madde",
                    icon = Icons.Rounded.Gavel,
                    accent = VoltageDanger,
                    onClick = { onNavigate(HomeShortcutTarget.REGULATIONS, RegulationId.IC_TESISLER) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tile_regulations")
                )
                ModuleTile(
                    title = "Saha Denetim",
                    subtitle = "4 şablon • Rapor & notlar",
                    icon = Icons.Rounded.Checklist,
                    accent = EmeraldTertiary,
                    onClick = { onNavigate(HomeShortcutTarget.FIELD_CHECKLIST, RegulationId.SAHA_DENETIM) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tile_checklist")
                )
            }
        }

        item {
            SectionHeader(
                title = "Enerji ve E-Mobilite",
                subtitle = "Yatırım analizi, klima BTU ve şarj simülasyonları"
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ModuleTile(
                    title = "Çatı GES Analizi",
                    subtitle = "Fatura, çatı alanı & ROI",
                    icon = Icons.Rounded.SolarPower,
                    accent = AmberSecondary,
                    onClick = { onNavigate(HomeShortcutTarget.SOLAR_GES, null) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tile_solar")
                )
                ModuleTile(
                    title = "Klima & Beyaz Eşya",
                    subtitle = "BTU ve tüketim hesabı",
                    icon = Icons.Rounded.AcUnit,
                    accent = MaterialTheme.colorScheme.primary,
                    onClick = { onNavigate(HomeShortcutTarget.APPLIANCE_AC, null) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tile_appliance")
                )
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = EmeraldTertiary.copy(alpha = 0.11f),
                border = BorderStroke(1.dp, EmeraldTertiary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onNavigate(HomeShortcutTarget.EV_CENTER, null) }
                    .testTag("tile_ev_banner")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(EmeraldTertiary.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.EvStation,
                            contentDescription = null,
                            tint = EmeraldTertiary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Elektrikli Araçlar (EV) Merkezi",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Şarj maliyeti, SoH tahmini, TR ağ tarifeleri ve CC-CV simülatörü",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Aç",
                        tint = EmeraldTertiary
                    )
                }
            }
        }

        // Quick Regulations Strip
        item {
            SectionHeader(
                title = "Hızlı Yönetmelik Erişimi",
                subtitle = "Doğrudan ilgili mevzuat başlığına gidin"
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    RegulationId.PROJE,
                    RegulationId.KABUL,
                    RegulationId.URETIM_DEPOLAMA,
                    RegulationId.KUVVETLI_AKIM,
                    RegulationId.TOPRAKLAMALAR,
                    RegulationId.YANGIN
                ).chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { reg ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onNavigate(HomeShortcutTarget.REGULATIONS, reg) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.Gavel,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = reg.shortTitle,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun ModuleTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(23.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
