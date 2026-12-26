package com.example.ui.lab

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/**
 * Combined Saha Laboratuvarı (interactive simulators & quiz) and
 * İleri Hesap Araçları (transformer Ik3, compensation, generator sizing, Zs & ATS) module.
 */
@Composable
fun LabScreen(
    modifier: Modifier = Modifier,
    initialSection: Int = 0
) {
    var sectionIndex by rememberSaveable { mutableIntStateOf(initialSection.coerceIn(0, 1)) }

    LaunchedEffect(initialSection) {
        if (initialSection in 0..1) {
            sectionIndex = initialSection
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
                    text = "Saha Laboratuvarı & Araçlar",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Nötr kopması, arıza vakaları, pano röntgeni, testler, trafo Ik3, kompanzasyon, jeneratör ve ATS",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            val sections = listOf("Laboratuvar", "İleri Hesaplar")
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                sections.forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = sectionIndex == idx,
                        onClick = { sectionIndex = idx },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = sections.size),
                        modifier = Modifier.testTag("lab_section_$idx")
                    ) {
                        Text(label, maxLines = 1)
                    }
                }
            }
        }

        item {
            if (sectionIndex == 0) {
                LabSimulatorsView()
            } else {
                FieldCalculatorsView()
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
