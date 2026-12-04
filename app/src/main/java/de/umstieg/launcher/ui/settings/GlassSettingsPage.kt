package de.umstieg.launcher.ui.settings

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.umstieg.launcher.R
import de.umstieg.launcher.core.LauncherSettings
import de.umstieg.launcher.ui.theme.LocalPanelColors
import de.umstieg.launcher.ui.theme.Tos
import de.umstieg.launcher.ui.theme.styleFor

// ---------- Hintergrund & Glas ----------

/** Mini-Vorschau einer Glasfläche auf hellem Foto. */
@Composable
private fun GlassPreview(settings: LauncherSettings, wide: Boolean = false) {
    val style = styleFor(settings, null, false,
        dark = LocalPanelColors.current.dark)
    val sample = if (wide) Modifier.fillMaxWidth().height(76.dp) else Modifier.size(44.dp)
    Box(sample.clip(RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
        Box(Modifier.matchParentSize().blur((12 * style.blur).dp).background(
            Brush.linearGradient(listOf(Color(0xFFFFCC81), Color(0xFF2375AF)))
        ), contentAlignment = Alignment.CenterStart) {
            Box(Modifier.padding(start = 8.dp).size(30.dp).background(Color.White, Tos.PillShape))
        }
        val fallback = if (Build.VERSION.SDK_INT < 31) 0.28f * style.blur else 0f
        Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = 1f - (1f - style.dim) * (1f - fallback))))
        Box(Modifier.fillMaxWidth(0.72f).height(if (wide) 44.dp else 20.dp)
            .background(style.glassFill, RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
            Text(if (wide) stringResource(R.string.settings_section_glass) else "Aa",
                style = SummaryStyle.copy(color = style.content, fontSize = if (wide) 15.sp else 10.sp))
        }
    }
}

@Composable
fun GlassPage(p: PageEnv) {
    val s = p.s
    var preview by remember(s) { mutableStateOf(s) }
    val pct = percentFormat()
    SubpageHeader(stringResource(R.string.settings_section_glass), p.back)
    // Schnellwahl als Auswahlkarten; darunter fein einstellbar.
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(Triple(R.string.glass_clear, R.string.glass_clear_info, 20 to 40), Triple(R.string.glass_balanced, R.string.glass_balanced_info, 50 to 60), Triple(R.string.glass_strong, R.string.glass_strong_info, 75 to 80))
            .forEach { (t, i, v) ->
                OptionCard(null, stringResource(t), stringResource(i), s.glassTint == v.first && s.blurStrength == v.second, preview = { GlassPreview(s.copy(glassTint = v.first, blurStrength = v.second)) }) {
                    p.set { it.copy(glassTint = v.first, blurStrength = v.second) }
                }
            }
    }
    SettingsCard {
        GlassPreview(preview, wide = true)
        SliderBlock(
            // Angezeigt wird die Durchsichtigkeit (100 − Tönung): mehr Prozent = mehr Hintergrund sichtbar.
            stringResource(R.string.setting_glass_tint), 100 - s.glassTint, 0..100, pct, onPreview = { preview = preview.copy(glassTint = 100 - it) }, onCommit = { v -> p.set { it.copy(glassTint = 100 - v) } }, stepSize = 10,
            start = { SideGlyph(R.drawable.ic_lucide_sparkles) }, end = { SideGlyph(R.drawable.ic_lucide_sun_moon) },
        )
        Note(stringResource(R.string.setting_glass_tint_summary))
        CardDivider()
        SliderBlock(stringResource(R.string.setting_blur), s.blurStrength, 0..100, pct, onPreview = { preview = preview.copy(blurStrength = it) }, onCommit = { v -> p.set { it.copy(blurStrength = v) } }, stepSize = 10)
        Note(stringResource(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) R.string.setting_blur_summary else R.string.setting_blur_unsupported))
        CardDivider()
        SliderBlock(stringResource(R.string.setting_dim), s.dimWallpaper, 0..60, pct, onPreview = { preview = preview.copy(dimWallpaper = it) }, onCommit = { v -> p.set { it.copy(dimWallpaper = v) } }, stepSize = 5)
    }
    ResetSection { p.set { it.copy(glassTint = Defaults.glassTint, blurStrength = Defaults.blurStrength, dimWallpaper = Defaults.dimWallpaper) } }
}
