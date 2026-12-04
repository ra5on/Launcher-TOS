package de.umstieg.launcher.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import de.umstieg.launcher.R
import de.umstieg.launcher.core.FontWeightSetting
import de.umstieg.launcher.core.LabelColor
import de.umstieg.launcher.core.LauncherSettings

// ---------- Beschriftung ----------

@Composable
fun LabelsPage(p: PageEnv) {
    val s = p.s
    var preview by remember(s) { mutableStateOf(s) }
    val pct = percentFormat()
    SubpageHeader(stringResource(R.string.settings_section_labels), p.back)
    IconRowPreview(p.apps, p.vm.icons, preview, caption = false)
    SettingsCard {
        SwitchRow(stringResource(R.string.setting_labels_home), checked = s.labelsHome) { v -> p.set { it.copy(labelsHome = v) } }
        CardDivider()
        SwitchRow(stringResource(R.string.setting_labels_dock), checked = s.labelsDock) { v -> p.set { it.copy(labelsDock = v) } }
        CardDivider()
        SwitchRow(stringResource(R.string.setting_labels_folder), checked = s.labelsFolder) { v -> p.set { it.copy(labelsFolder = v) } }
    }
    SettingsCard {
        SliderBlock(stringResource(R.string.setting_font_size), s.fontScale, LauncherSettings.FONT_SCALE, pct,
            onPreview = { preview = preview.copy(fontScale = it) }, onCommit = { v -> p.set { it.copy(fontScale = v) } }, stepSize = 5)
        CardDivider()
        SegmentedRow(
            stringResource(R.string.setting_font_weight),
            listOf(FontWeightSetting.NORMAL to stringResource(R.string.weight_normal), FontWeightSetting.MEDIUM to stringResource(R.string.weight_medium), FontWeightSetting.BOLD to stringResource(R.string.weight_bold)),
            s.labelWeight,
        ) { v -> p.set { it.copy(labelWeight = v) } }
        CardDivider()
        SegmentedRow(stringResource(R.string.setting_label_lines), listOf(1 to "1", 2 to "2"), s.labelLines) { v -> p.set { it.copy(labelLines = v) } }
        CardDivider()
        SwitchRow(stringResource(R.string.setting_label_shadow), checked = s.labelShadow) { v -> p.set { it.copy(labelShadow = v) } }
        CardDivider()
        SegmentedRow(
            stringResource(R.string.setting_label_color),
            listOf(LabelColor.AUTO to stringResource(R.string.label_color_auto), LabelColor.LIGHT to stringResource(R.string.theme_light), LabelColor.DARK to stringResource(R.string.theme_dark)),
            s.labelColor,
        ) { v -> p.set { it.copy(labelColor = v) } }
    }
    ResetSection {
        p.set {
            it.copy(
                labelsHome = Defaults.labelsHome, labelsDock = Defaults.labelsDock, labelsFolder = Defaults.labelsFolder, fontScale = Defaults.fontScale,
                labelWeight = Defaults.labelWeight, labelLines = Defaults.labelLines, labelShadow = Defaults.labelShadow, labelColor = Defaults.labelColor,
            )
        }
    }
}
