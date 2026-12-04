package de.umstieg.launcher

import android.app.Application
import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import de.umstieg.launcher.core.LauncherData
import de.umstieg.launcher.core.LauncherSettings
import de.umstieg.launcher.core.QsLayout
import de.umstieg.launcher.ui.home.HomeViewModel
import de.umstieg.launcher.ui.icons.SuperellipseShape
import de.umstieg.launcher.ui.panels.NotificationPanel
import de.umstieg.launcher.ui.panels.QuickSettingsPanel
import de.umstieg.launcher.ui.theme.TosTheme
import de.umstieg.launcher.ui.theme.styleFor
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class PanelTest {
    @get:Rule val compose = createComposeRule()

    @Test fun openPanelTracksMediaVolume() {
        val args = androidx.test.platform.app.InstrumentationRegistry.getArguments()
        org.junit.Assume.assumeTrue(args.getString("deviceTests") == "true" &&
            (Build.HARDWARE.contains("ranchu") || Build.HARDWARE.contains("goldfish")))
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = HomeViewModel(app)
        val audio = app.getSystemService(android.media.AudioManager::class.java)
        val stream = android.media.AudioManager.STREAM_MUSIC
        val before = audio.getStreamVolume(stream)
        val target = if (before == 3) 5 else 3
        try {
            compose.setContent {
                TosTheme(true, styleFor(LauncherSettings(), null, false)) {
                    QuickSettingsPanel(vm, QsLayout.DEFAULT)
                }
            }
            val property = androidx.compose.ui.semantics.SemanticsProperties.ProgressBarRangeInfo
            val control = compose.onNode(hasContentDescription(app.getString(R.string.qs_volume)) and
                SemanticsMatcher.keyIsDefined(property))
            val max = audio.getStreamMaxVolume(stream).toFloat()
            assertEquals(before / max, control.fetchSemanticsNode().config[property].current, 0.001f)
            audio.setStreamVolume(stream, target, 0)
            compose.waitUntil(3000L) { control.fetchSemanticsNode().config[property].current == target / max }
        } finally {
            audio.setStreamVolume(stream, before, 0)
        }
    }

    @Test fun screenshotsRespondToTintInBothThemes() {
        data class Scene(val dark: Boolean, val bright: Boolean, val quick: Boolean, val tint: Int)
        val scene = mutableStateOf(Scene(true, false, true, 0))
        val vm = HomeViewModel(ApplicationProvider.getApplicationContext<Application>())
        compose.setContent {
            val (dark, bright, quick, tint) = scene.value
            val s = LauncherSettings(glassTint = tint)
            val bg = if (bright) Color(0xffcccccc) else Color(0xff444444)
            TosTheme(dark, styleFor(s, bg, false, bright, dark)) {
                Box(Modifier.fillMaxSize().testTag("panel").background(bg)) {
                    if (quick) QuickSettingsPanel(vm, QsLayout.DEFAULT)
                    else NotificationPanel(vm, LauncherData(settings = s), emptyMap(), SuperellipseShape(0.5f))
                }
            }
        }
        // The notifications UI is hidden until the authenticated Extras connection is ready.
        compose.waitUntil(5000L) { vm.extras.state.value.ready }
        val both = listOf(true, false)
        for (quick in both) for (dark in both) for (bright in both) {
            val samples = listOf(0, 50, 100).map { tint ->
                compose.runOnIdle { scene.value = Scene(dark, bright, quick, tint) }
                val pixels = compose.onNodeWithTag("panel").captureToImage().toPixelMap()
                pixels[5, pixels.height / 2].red
            }
            assertTrue("quick=$quick dark=$dark bright=$bright $samples", samples.zipWithNext().all { (a, b) ->
                if (dark) a > b else a < b
            })
        }
    }
}

class WindowTest {
    @Test fun zeroRemovesBlurFlagAndRadius() {
        if (Build.VERSION.SDK_INT < 31) return
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                for ((level, expected) in listOf(1f to 60, 0.5f to 30, 0f to 0)) {
                    activity.setWindowBlur(level)
                    val params = activity.window.attributes
                    assertEquals(expected, params.blurBehindRadius)
                    assertEquals(expected > 0, params.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND != 0)
                }
            }
        }
    }
}
