package de.umstieg.launcher.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.umstieg.launcher.R
import de.umstieg.launcher.core.AutoAddTarget
import de.umstieg.launcher.core.DotsMode
import de.umstieg.launcher.core.IndicatorStyle
import de.umstieg.launcher.core.LauncherSettings
import de.umstieg.launcher.core.PageCountMode
import de.umstieg.launcher.core.PageTransition
import de.umstieg.launcher.ui.theme.LocalPanelColors

// ---------- Homescreen & Raster ----------

@Composable
fun GridPage(p: PageEnv) {
    val s = p.s
    var preview by remember(s) { mutableStateOf(s) }
    SubpageHeader(stringResource(R.string.settings_section_grid), p.back)
    SettingsCard {
        PageSideRow(stringResource(R.string.setting_widget_side), stringResource(R.string.setting_widget_page_summary), s.widgetSide) { v -> p.set { it.copy(widgetSide = v) } }
        CardDivider()
        PageSideRow(stringResource(R.string.setting_drawer_side), stringResource(R.string.setting_drawer_summary), s.drawerSide) { v -> p.set { it.copy(drawerSide = v) } }
    }
    GridPreview(p.apps, p.vm.icons, preview)
    val dpFormat = stringResource(R.string.dp_value)
    SettingsCard {
        SliderBlock(stringResource(R.string.setting_columns), s.columns, LauncherSettings.COLUMNS, { "$it" },
            onPreview = { preview = preview.copy(columns = it) }, onCommit = { v -> p.set { it.copy(columns = v) } })
        CardDivider()
        SliderBlock(stringResource(R.string.setting_rows), s.rows, LauncherSettings.ROWS, { "$it" },
            onPreview = { preview = preview.copy(rows = it) }, onCommit = { v -> p.set { it.copy(rows = v) } })
        CardDivider()
        SliderBlock(stringResource(R.string.setting_side_margin), s.sideMarginDp, LauncherSettings.SIDE_MARGIN, { String.format(dpFormat, it) },
            onPreview = { preview = preview.copy(sideMarginDp = it) }, onCommit = { v -> p.set { it.copy(sideMarginDp = v) } }, stepSize = 4)
        CardDivider()
        SliderBlock(stringResource(R.string.setting_vertical_padding), s.topBottomPaddingDp, 0..48, { String.format(dpFormat, it) },
            onPreview = {}, onCommit = { v -> p.set { it.copy(topBottomPaddingDp = v) } }, stepSize = 4)
    }
    SettingsCard {
        SegmentedRow(
            stringResource(R.string.setting_page_count),
            listOf(PageCountMode.AUTO to stringResource(R.string.page_count_auto), PageCountMode.FIXED to stringResource(R.string.page_count_fixed)),
            s.pageCountMode,
        ) { v -> p.set { it.copy(pageCountMode = v) } }
        if (s.pageCountMode == PageCountMode.FIXED) {
            SliderBlock(stringResource(R.string.setting_fixed_pages), s.fixedPages, LauncherSettings.FIXED_PAGES, { "$it" },
                onPreview = {}, onCommit = { v -> p.set { it.copy(fixedPages = v) } })
        }
        CardDivider()
        SegmentedRow(stringResource(R.string.setting_indicator), IndicatorStyle.entries.map { it to indicatorName(it) }, s.indicator) { v -> p.set { it.copy(indicator = v) } }
        CardDivider()
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.setting_dots_mode), style = TitleStyle.copy(color = LocalPanelColors.current.content))
            listOf(
                DotsMode.SCROLL to (R.string.dots_scroll to R.string.dots_scroll_info),
                DotsMode.ALWAYS to (R.string.dots_always to R.string.dots_always_info),
                DotsMode.OFF to (R.string.off to R.string.dots_off_info),
            ).forEach { (mode, texts) ->
                OptionCard(null, stringResource(texts.first), stringResource(texts.second), s.dotsMode == mode, preview = { DotsPreview(mode) }) {
                    p.set { it.copy(dotsMode = mode) }
                }
            }
        }
        CardDivider()
        SegmentedRow(
            stringResource(R.string.setting_page_transition),
            listOf(
                PageTransition.SLIDE to stringResource(R.string.transition_slide),
                PageTransition.STACK to stringResource(R.string.transition_stack),
                PageTransition.FADE to stringResource(R.string.transition_fade),
                PageTransition.CUBE to stringResource(R.string.transition_cube),
            ),
            s.pageTransition,
        ) { v -> p.set { it.copy(pageTransition = v) } }
        CardDivider()
        SwitchRow(stringResource(R.string.setting_infinite_scroll), stringResource(R.string.setting_infinite_scroll_summary), s.infiniteScroll) { v -> p.set { it.copy(infiniteScroll = v) } }
    }
    SettingsCard {
        SwitchRow(stringResource(R.string.setting_auto_add), stringResource(R.string.setting_auto_add_summary), s.autoAdd) { v -> p.set { it.copy(autoAdd = v) } }
        if (s.autoAdd) {
            SegmentedRow(
                null,
                listOf(AutoAddTarget.NEXT_FREE to stringResource(R.string.auto_add_next_free), AutoAddTarget.LAST_PAGE to stringResource(R.string.auto_add_last_page)),
                s.autoAddTarget,
            ) { v -> p.set { it.copy(autoAddTarget = v) } }
        }
        CardDivider()
        SwitchRow(stringResource(R.string.setting_lock), stringResource(R.string.setting_lock_summary), s.layoutLocked) { v -> p.set { it.copy(layoutLocked = v) } }
        CardDivider()
        SwitchRow(stringResource(R.string.setting_hide_status_bar), stringResource(R.string.setting_hide_status_bar_summary), s.hideStatusBar) { v -> p.set { it.copy(hideStatusBar = v) } }
    }
    ResetSection {
        p.set {
            it.copy(
                columns = Defaults.columns, rows = Defaults.rows, sideMarginDp = Defaults.sideMarginDp, topBottomPaddingDp = Defaults.topBottomPaddingDp,
                pageCountMode = Defaults.pageCountMode, fixedPages = Defaults.fixedPages, indicator = Defaults.indicator,
                pageTransition = Defaults.pageTransition, infiniteScroll = Defaults.infiniteScroll, autoAdd = Defaults.autoAdd,
                autoAddTarget = Defaults.autoAddTarget, layoutLocked = Defaults.layoutLocked, hideStatusBar = Defaults.hideStatusBar,
            )
        }
    }
}
