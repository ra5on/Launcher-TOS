package de.umstieg.launcher.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import de.umstieg.launcher.R
import de.umstieg.launcher.core.Accent
import de.umstieg.launcher.core.DotsMode
import de.umstieg.launcher.core.LauncherData
import de.umstieg.launcher.core.LauncherSettings
import de.umstieg.launcher.core.PageSide
import de.umstieg.launcher.data.AppInfo
import de.umstieg.launcher.ui.theme.LocalPanelColors
import de.umstieg.launcher.ui.theme.Tos

/** Was jede Unterseite braucht. */
class PageEnv(
    val vm: SettingsViewModel,
    val d: LauncherData,
    val apps: List<AppInfo>,
    val actions: SettingsActions,
    val back: () -> Unit,
    val open: (Section) -> Unit,
) {
    val s: LauncherSettings get() = d.settings
    fun set(block: (LauncherSettings) -> LauncherSettings) = vm.update(block)
}

internal val Defaults = LauncherSettings()

@Composable
internal fun percentFormat(): (Int) -> String {
    val format = stringResource(R.string.percent_value)
    return remember(format) { { v: Int -> String.format(format, v) } }
}

@Composable
internal fun ResetSection(onReset: () -> Unit) {
    SettingsCard { ActionRow(stringResource(R.string.settings_reset_section), onClick = onReset) }
}

/** „Links / Rechts / Aus“ für eine Zusatzseite. */
@Composable
fun PageSideRow(title: String, summary: String, value: PageSide, onChange: (PageSide) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = TitleStyle.copy(color = LocalPanelColors.current.content))
        Text(summary, style = SummaryStyle.copy(color = LocalPanelColors.current.secondary))
        PageSide.entries.forEach { side ->
            OptionCard(
                icon = null,
                title = stringResource(when (side) { PageSide.LEFT -> R.string.side_left; PageSide.RIGHT -> R.string.side_right; PageSide.OFF -> R.string.off }),
                info = stringResource(when (side) { PageSide.LEFT -> R.string.side_left_info; PageSide.RIGHT -> R.string.side_right_info; PageSide.OFF -> R.string.side_off_info }),
                selected = side == value,
                preview = { SidePreview(side) },
            ) { onChange(side) }
        }
    }
}

/** Mini-Vorschau: drei Seiten nebeneinander, die besondere Seite hervorgehoben. */
@Composable
private fun SidePreview(side: PageSide) {
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        listOf(PageSide.LEFT, null, PageSide.RIGHT).forEach { pos ->
            val special = pos != null && pos == side
            val home = pos == null
            Box(
                Modifier.size(16.dp, 28.dp).clip(RoundedCornerShape(4.dp))
                    .background(if (special) Tos.Accent else if (home) Color.White.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.08f)),
            )
        }
    }
}

/** Mini-Vorschau der Seitenpunkte über dem Dock. */
@Composable
internal fun DotsPreview(mode: DotsMode) {
    Box(Modifier.size(30.dp, 52.dp).clip(RoundedCornerShape(7.dp)).background(Color(0xFF1B2A4A)), contentAlignment = Alignment.BottomCenter) {
        Row(Modifier.padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            val a = when (mode) { DotsMode.ALWAYS -> 1f; DotsMode.SCROLL -> 0.45f; DotsMode.OFF -> 0f }
            Box(Modifier.size(7.dp, 3.dp).clip(Tos.PillShape).background(Color.White.copy(alpha = a)))
            Box(Modifier.size(3.dp).clip(Tos.PillShape).background(Color.White.copy(alpha = a * 0.5f)))
        }
        Box(Modifier.padding(bottom = 3.dp, start = 3.dp, end = 3.dp).fillMaxWidth().height(6.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.2f)))
    }
}
