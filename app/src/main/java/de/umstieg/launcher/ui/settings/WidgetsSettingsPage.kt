package de.umstieg.launcher.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import de.umstieg.launcher.R

// ---------- Widgets ----------

@Composable
fun WidgetsPage(p: PageEnv) {
    val s = p.s
    SubpageHeader(stringResource(R.string.settings_section_widgets), p.back)
    SettingsCard {
        PageSideRow(stringResource(R.string.setting_widget_side), stringResource(R.string.setting_widget_page_summary), s.widgetSide) { v -> p.set { it.copy(widgetSide = v) } }
        CardDivider()
        SwitchRow(stringResource(R.string.setting_widgets_home), stringResource(R.string.setting_widgets_home_summary), s.widgetsOnHome) { v -> p.set { it.copy(widgetsOnHome = v) } }
        CardDivider()
        SwitchRow(stringResource(R.string.setting_widget_glass), checked = s.widgetGlass) { v -> p.set { it.copy(widgetGlass = v) } }
    }
    ResetSection { p.set { it.copy(widgetSide = Defaults.widgetSide, widgetsOnHome = Defaults.widgetsOnHome, widgetGlass = Defaults.widgetGlass) } }
}
