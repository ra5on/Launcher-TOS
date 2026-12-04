package de.umstieg.launcher.ui.settings

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import de.umstieg.launcher.R
import de.umstieg.launcher.core.DrawerView
import de.umstieg.launcher.core.LauncherSettings

// ---------- App-Übersicht & versteckte Apps ----------

@Composable
fun DrawerSettingsPage(p: PageEnv) {
    val s = p.s
    SubpageHeader(stringResource(R.string.settings_section_drawer), p.back)
    SettingsCard {
        PageSideRow(stringResource(R.string.setting_drawer_side), stringResource(R.string.setting_drawer_summary), s.drawerSide) { v -> p.set { it.copy(drawerSide = v) } }
        CardDivider()
        SegmentedRow(
            stringResource(R.string.setting_drawer_view),
            listOf(DrawerView.TILES to stringResource(R.string.drawer_view_tiles), DrawerView.CATEGORIES to stringResource(R.string.drawer_view_categories), DrawerView.AZ to stringResource(R.string.drawer_view_az), DrawerView.GRID to stringResource(R.string.drawer_view_grid)),
            s.drawerView,
        ) { v -> p.set { it.copy(drawerView = v) } }
        if (s.drawerView == DrawerView.TILES) {
            CardDivider()
            SegmentedRow(stringResource(R.string.setting_tile_apps), LauncherSettings.TILE_APPS.map { it to "$it" }, s.tileApps) { v -> p.set { it.copy(tileApps = v) } }
        }
    }
    SettingsCard {
        ActionRow(stringResource(R.string.settings_section_hidden), value = "${p.d.hiddenApps.size}") {
            if (s.hiddenAppsLocked) p.actions.authenticate { p.open(Section.HIDDEN) } else p.open(Section.HIDDEN)
        }
        CardDivider()
        SwitchRow(stringResource(R.string.setting_hidden_lock), stringResource(R.string.setting_hidden_lock_summary), s.hiddenAppsLocked) { v ->
            p.actions.authenticate { p.set { it.copy(hiddenAppsLocked = v) } }
        }
    }
    ResetSection { p.set { it.copy(drawerSide = Defaults.drawerSide, drawerView = Defaults.drawerView, tileApps = Defaults.tileApps) } }
}

@Composable
fun HiddenAppsPage(p: PageEnv) {
    SubpageHeader(stringResource(R.string.settings_section_hidden)) { p.open(Section.DRAWER) }
    SettingsCard {
        Note(stringResource(R.string.hidden_info))
        p.apps.sortedBy { it.label.lowercase() }.forEach { app ->
            SwitchRow(app.label, checked = app.key in p.d.hiddenApps) { on -> p.vm.setHidden(app.key, on) }
        }
    }
}
