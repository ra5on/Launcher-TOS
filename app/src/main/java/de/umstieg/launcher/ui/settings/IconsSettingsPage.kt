package de.umstieg.launcher.ui.settings

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import de.umstieg.launcher.R
import de.umstieg.launcher.core.Accent
import de.umstieg.launcher.core.LauncherSettings
import de.umstieg.launcher.core.LegacyBackground
import de.umstieg.launcher.core.Shadow
import de.umstieg.launcher.ui.theme.LocalPanelColors
import de.umstieg.launcher.ui.theme.Tos

// ---------- App-Icons ----------

@Composable
fun IconsPage(p: PageEnv) {
    val s = p.s
    var preview by remember(s) { mutableStateOf(s) }
    val pct = percentFormat()
    SubpageHeader(stringResource(R.string.settings_section_icons), p.back)
    IconRowPreview(p.apps, p.vm.icons, preview.copy(labelsHome = true), caption = true)
    SettingsCard {
        SliderBlock(
            stringResource(R.string.setting_rounding), s.iconRounding, 0..100, pct,
            onPreview = { preview = preview.copy(iconRounding = it) }, onCommit = { v -> p.set { it.copy(iconRounding = v) } },
            start = { SideGlyph(R.drawable.ic_lucide_layout_grid) }, end = { SideGlyph(R.drawable.ic_lucide_circle_check) },
        )
        val quick = listOf(
            0 to stringResource(R.string.rounding_square), 30 to stringResource(R.string.rounding_soft),
            62 to stringResource(R.string.rounding_squircle), 100 to stringResource(R.string.rounding_circle),
        )
        ChipRow(quick, quick.firstOrNull { it.first == preview.iconRounding }?.first) { v -> p.set { it.copy(iconRounding = v) } }
        Spacer(Modifier.height(8.dp))
    }
    SettingsCard {
        SliderBlock(
            stringResource(R.string.setting_icon_size), s.iconSize, LauncherSettings.ICON_SIZE, pct,
            onPreview = { preview = preview.copy(iconSize = it) }, onCommit = { v -> p.set { it.copy(iconSize = v) } }, stepSize = 5,
            start = { SideGlyph(R.drawable.ic_lucide_minus) }, end = { SideGlyph(R.drawable.ic_lucide_plus) },
        )
    }
    SettingsCard {
        SegmentedRow(
            stringResource(R.string.setting_shadow),
            listOf(Shadow.NONE to stringResource(R.string.off), Shadow.LIGHT to stringResource(R.string.haptics_light), Shadow.STRONG to stringResource(R.string.haptics_strong)),
            s.iconShadow,
        ) { v -> p.set { it.copy(iconShadow = v) } }
        CardDivider()
        SegmentedRow(
            stringResource(R.string.setting_legacy_bg),
            listOf(
                LegacyBackground.WHITE to stringResource(R.string.legacy_bg_white),
                LegacyBackground.DOMINANT to stringResource(R.string.legacy_bg_dominant),
                LegacyBackground.CUSTOM to stringResource(R.string.legacy_bg_custom),
            ),
            s.legacyBackground,
        ) { v -> p.set { it.copy(legacyBackground = v) } }
        if (s.legacyBackground == LegacyBackground.CUSTOM) {
            ColorChooser(Color(s.legacyColor.toInt())) { c -> p.set { it.copy(legacyColor = c.toArgb().toLong() and 0xFFFFFFFFL) } }
        }
        Note(stringResource(R.string.setting_legacy_bg_summary))
        CardDivider()
        SwitchRow(
            stringResource(R.string.setting_themed_icons),
            stringResource(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) R.string.setting_themed_icons_summary else R.string.customize_mono_unsupported),
            s.themedIcons,
        ) { v -> p.set { it.copy(themedIcons = v) } }
    }
    ResetSection {
        p.set {
            it.copy(
                iconRounding = Defaults.iconRounding, iconSize = Defaults.iconSize, iconShadow = Defaults.iconShadow,
                legacyBackground = Defaults.legacyBackground, legacyColor = Defaults.legacyColor, themedIcons = Defaults.themedIcons,
            )
        }
    }
}

@Composable
fun Note(text: String) {
    Text(text, style = SummaryStyle.copy(color = LocalPanelColors.current.secondary), modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp))
}

/** Farbwahl aus festen Tönen (eigene Werte, keine fremden Paletten). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorChooser(current: Color, onPick: (Color) -> Unit) {
    val colors = listOf(
        0xFFFFFFFF, 0xFFF2F4F7, 0xFF10141C, 0xFF2EC4A6, 0xFF4F8DF7, 0xFF9B7BF2, 0xFFF2785C, 0xFFF2B33D,
        0xFFE0457A, 0xFF3FB86A, 0xFF1D6FD8, 0xFF7C8799,
    ).map { Color(it) }
    val c = LocalPanelColors.current
    FlowRow(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        colors.forEach { col ->
            val on = col.toArgb() == current.toArgb()
            val desc = "#" + Integer.toHexString(col.toArgb()).uppercase().takeLast(6)
            Box(
                Modifier.size(44.dp).background(col, CircleShape).border(if (on) 3.dp else 1.dp, if (on) Tos.Accent else c.glassLine, CircleShape)
                    .clickable(role = Role.RadioButton) { onPick(col) }
                    .semantics {
                        contentDescription = desc
                        selected = on
                    },
            )
        }
    }
}
