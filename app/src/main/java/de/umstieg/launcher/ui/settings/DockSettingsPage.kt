package de.umstieg.launcher.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import de.umstieg.launcher.R
import de.umstieg.launcher.core.DockBackground
import de.umstieg.launcher.core.FolderBackground
import de.umstieg.launcher.core.LauncherSettings

// ---------- Dock & Ordner ----------

@Composable
fun DockPage(p: PageEnv) {
    val s = p.s
    var preview by remember(s) { mutableStateOf(s) }
    val pct = percentFormat()
    SubpageHeader(stringResource(R.string.settings_section_dock), p.back)
    GridPreview(p.apps, p.vm.icons, preview)
    SettingsCard {
        SwitchRow(stringResource(R.string.setting_dock), checked = s.dockEnabled) { v -> p.set { it.copy(dockEnabled = v) } }
        if (s.dockEnabled) {
            CardDivider()
            SliderBlock(stringResource(R.string.setting_dock_count), s.dockCount, LauncherSettings.DOCK_COUNT, { "$it" },
                onPreview = { preview = preview.copy(dockCount = it) }, onCommit = { v -> p.set { it.copy(dockCount = v) } })
            CardDivider()
            SegmentedRow(
                stringResource(R.string.setting_dock_background),
                listOf(DockBackground.GLASS to stringResource(R.string.bg_glass), DockBackground.SOLID to stringResource(R.string.bg_solid), DockBackground.TRANSPARENT to stringResource(R.string.bg_transparent)),
                s.dockBackground,
            ) { v -> p.set { it.copy(dockBackground = v) } }
            CardDivider()
            SliderBlock(stringResource(R.string.setting_dock_rounding), s.dockRounding, 0..100, pct, onPreview = {}, onCommit = { v -> p.set { it.copy(dockRounding = v) } }, stepSize = 10)
        }
    }
    SettingsCard {
        SwitchRow(stringResource(R.string.setting_folder_by_drag), stringResource(R.string.setting_folder_by_drag_summary), s.folderByDrag) { v -> p.set { it.copy(folderByDrag = v) } }
        CardDivider()
        SegmentedRow(stringResource(R.string.setting_folder_preview), listOf(false to "2 × 2", true to "3 × 3"), s.folderPreview3x3) { v -> p.set { it.copy(folderPreview3x3 = v) } }
        CardDivider()
        SliderBlock(stringResource(R.string.setting_folder_columns), s.folderColumns, LauncherSettings.FOLDER_COLUMNS, { "$it" }, onPreview = {}, onCommit = { v -> p.set { it.copy(folderColumns = v) } })
        CardDivider()
        SegmentedRow(
            stringResource(R.string.setting_folder_background),
            listOf(FolderBackground.GLASS to stringResource(R.string.bg_glass), FolderBackground.SOLID to stringResource(R.string.bg_solid)),
            s.folderBackground,
        ) { v -> p.set { it.copy(folderBackground = v) } }
    }
    ResetSection {
        p.set {
            it.copy(
                dockEnabled = Defaults.dockEnabled, dockCount = Defaults.dockCount, dockBackground = Defaults.dockBackground, dockRounding = Defaults.dockRounding,
                folderByDrag = Defaults.folderByDrag, folderPreview3x3 = Defaults.folderPreview3x3, folderColumns = Defaults.folderColumns,
                folderBackground = Defaults.folderBackground,
            )
        }
    }
}
