package de.umstieg.launcher.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import de.umstieg.launcher.R
import de.umstieg.launcher.core.AppOpenAnimation
import de.umstieg.launcher.core.HapticStrength
import java.util.Locale

// ---------- Haptik & Animationen ----------

@Composable
fun HapticsPage(p: PageEnv) {
    val s = p.s
    SubpageHeader(stringResource(R.string.settings_section_haptics), p.back)
    SettingsCard {
        SwitchRow(stringResource(R.string.setting_haptics), stringResource(R.string.setting_haptics_summary), s.haptics) { v -> p.set { it.copy(haptics = v) } }
        if (s.haptics) {
            CardDivider()
            SegmentedRow(stringResource(R.string.setting_haptics_strength), HapticStrength.entries.map { it to hapticName(it) }, s.hapticStrength) { v -> p.set { it.copy(hapticStrength = v) } }
        }
    }
    SettingsCard {
        SwitchRow(stringResource(R.string.setting_wobble), checked = s.wobble) { v -> p.set { it.copy(wobble = v) } }
        CardDivider()
        val off = stringResource(R.string.off)
        SliderBlock(
            stringResource(R.string.setting_animation_speed), s.animationSpeed, 0..200,
            { if (it == 0) off else String.format(Locale.getDefault(), "%.1f×", it / 100f) },
            onPreview = {}, onCommit = { v -> p.set { it.copy(animationSpeed = v) } }, stepSize = 25,
        )
        CardDivider()
        SegmentedRow(
            stringResource(R.string.setting_open_animation),
            listOf(AppOpenAnimation.ZOOM to stringResource(R.string.open_zoom), AppOpenAnimation.FADE to stringResource(R.string.transition_fade), AppOpenAnimation.NONE to stringResource(R.string.off)),
            s.appOpenAnimation,
        ) { v -> p.set { it.copy(appOpenAnimation = v) } }
    }
    ResetSection {
        p.set { it.copy(haptics = Defaults.haptics, hapticStrength = Defaults.hapticStrength, wobble = Defaults.wobble, animationSpeed = Defaults.animationSpeed, appOpenAnimation = Defaults.appOpenAnimation) }
    }
}
