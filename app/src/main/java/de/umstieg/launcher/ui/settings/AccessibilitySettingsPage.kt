package de.umstieg.launcher.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import de.umstieg.launcher.R
import de.umstieg.launcher.core.TriState

// ---------- Barrierefreiheit ----------

@Composable
fun AccessibilityPage(p: PageEnv) {
    val s = p.s
    SubpageHeader(stringResource(R.string.settings_section_accessibility), p.back)
    SettingsCard {
        SwitchRow(stringResource(R.string.setting_large_touch), stringResource(R.string.setting_large_touch_summary), s.largeTouch) { v -> p.set { it.copy(largeTouch = v) } }
        CardDivider()
        SwitchRow(stringResource(R.string.setting_simple_mode), stringResource(R.string.setting_simple_mode_summary), s.simpleMode) { v -> p.set { it.copy(simpleMode = v) } }
        CardDivider()
        SegmentedRow(
            stringResource(R.string.setting_reduce_motion),
            listOf(TriState.SYSTEM to stringResource(R.string.theme_system), TriState.ON to stringResource(R.string.on), TriState.OFF to stringResource(R.string.off)),
            s.reduceMotion,
        ) { v -> p.set { it.copy(reduceMotion = v) } }
    }
    ResetSection { p.set { it.copy(largeTouch = Defaults.largeTouch, simpleMode = Defaults.simpleMode, reduceMotion = Defaults.reduceMotion) } }
}
