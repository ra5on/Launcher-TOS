package de.umstieg.launcher.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import de.umstieg.launcher.R
import de.umstieg.launcher.core.Accent
import de.umstieg.launcher.core.ThemeMode
import de.umstieg.launcher.ui.theme.LocalPanelColors
import de.umstieg.launcher.ui.theme.Tos
import de.umstieg.launcher.ui.theme.accentColor

// ---------- Design & Farben ----------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DesignPage(p: PageEnv) {
    val s = p.s
    SubpageHeader(stringResource(R.string.settings_section_design), p.back)
    SettingsCard {
        SegmentedRow(stringResource(R.string.setting_theme), ThemeMode.entries.map { it to stringResource(themeName(it)) }, s.theme) { v -> p.set { it.copy(theme = v) } }
        Note(stringResource(R.string.setting_theme_summary))
    }
    SettingsCard {
        Text(stringResource(R.string.setting_accent), style = TitleStyle.copy(color = LocalPanelColors.current.content), modifier = Modifier.padding(start = 18.dp, top = 12.dp))
        val names = mapOf(
            Accent.MINT to R.string.accent_mint, Accent.BLUE to R.string.accent_blue, Accent.VIOLET to R.string.accent_violet,
            Accent.CORAL to R.string.accent_coral, Accent.AMBER to R.string.accent_amber, Accent.WALLPAPER to R.string.accent_wallpaper,
            Accent.CUSTOM to R.string.accent_custom,
        )
        FlowRow(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Accent.entries.forEach { a ->
                val on = a == s.accent
                val col = accentColor(s.copy(accent = a), null)
                Row(
                    Modifier.defaultMinSize(minHeight = 44.dp).background(if (on) col.copy(alpha = 0.25f) else LocalPanelColors.current.chip, Tos.PillShape)
                        .border(if (on) 2.dp else 0.dp, if (on) col else Color.Transparent, Tos.PillShape)
                        .clickable(role = Role.RadioButton) { p.set { it.copy(accent = a) } }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(18.dp).background(col, CircleShape))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(names.getValue(a)), style = SummaryStyle.copy(color = LocalPanelColors.current.content))
                }
            }
        }
        if (s.accent == Accent.CUSTOM) ColorChooser(Color(s.accentCustom.toInt())) { c -> p.set { it.copy(accentCustom = c.toArgb().toLong() and 0xFFFFFFFFL) } }
        if (s.accent == Accent.WALLPAPER) Note(stringResource(R.string.accent_wallpaper_note))
    }
    SettingsCard {
        SwitchRow(stringResource(R.string.setting_contrast), stringResource(R.string.setting_contrast_summary), s.highContrast) { v -> p.set { it.copy(highContrast = v) } }
    }
    ResetSection { p.set { it.copy(theme = Defaults.theme, accent = Defaults.accent, accentCustom = Defaults.accentCustom, highContrast = Defaults.highContrast) } }
}
