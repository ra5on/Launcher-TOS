package de.umstieg.launcher

import android.app.NotificationManager
import android.media.AudioManager
import android.os.Build
import android.os.ParcelFileDescriptor
import android.provider.Settings
import androidx.test.platform.app.InstrumentationRegistry
import de.umstieg.launcher.data.DeviceSliders
import de.umstieg.launcher.data.QuietAction
import de.umstieg.launcher.data.QuietMode
import de.umstieg.launcher.data.TileStatus
import de.umstieg.launcher.extras.api.ExtrasApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test

/** Opt-in only on a disposable emulator. Changes device settings. */
class DeviceTest {
    private val runner = InstrumentationRegistry.getInstrumentation()
    private val ctx = runner.targetContext
    private fun shell(cmd: String) = ParcelFileDescriptor.AutoCloseInputStream(
        runner.uiAutomation.executeShellCommand(cmd)).bufferedReader().use { it.readText().trim() }

    @Before fun emulatorOnly() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("deviceTests") == "true" &&
            shell("getprop ro.kernel.qemu") == "1")
    }

    @Test fun externalVolumeAndBrightnessReachAnActiveObserver() = runBlocking {
        val audio = ctx.getSystemService(AudioManager::class.java)
        val music = AudioManager.STREAM_MUSIC
        val levels = DeviceSliders(ctx)
        val old = audio.getStreamVolume(music)
        val brightness = shell("settings get system screen_brightness")
        val mode = shell("settings get system screen_brightness_mode")
        try {
            shell("appops set ${ctx.packageName} WRITE_SETTINGS allow")
            shell("settings put system screen_brightness_mode 1")
            assertFalse(levels.setBrightness(0.3f))
            assertTrue(levels.read().automatic)
            val desired = if (old == 4) 6 else 4
            val ready = kotlinx.coroutines.CompletableDeferred<Unit>()
            val changed = async {
                levels.changes.first {
                    ready.complete(Unit)
                    !it.automatic && it.brightness!! > 0.91f && it.volume == desired / it.steps.toFloat()
                }
            }
            withTimeout(3000) { ready.await() }
            shell("settings put system screen_brightness_mode 0")
            shell("settings put system screen_brightness 225")
            audio.setStreamVolume(music, desired, 0)
            withTimeout(2500) { changed.await() }
            shell("appops set ${ctx.packageName} WRITE_SETTINGS deny")
            assertFalse(levels.setBrightness(0.1f))
            assertFalse(levels.read().writable)
        } finally {
            shell("appops set ${ctx.packageName} WRITE_SETTINGS default")
            shell("settings put system screen_brightness $brightness")
            shell("settings put system screen_brightness_mode $mode")
            audio.setStreamVolume(music, old, 0)
        }
    }

    private fun awaitState(condition: () -> Boolean) {
        repeat(80) { if (condition()) return; Thread.sleep(100) }
        assertTrue(condition())
    }

    private val extras get() = (ctx.applicationContext as TosApplication).controller.extras
    private val listener get() = android.content.ComponentName(ExtrasApi.EXTRAS_PACKAGE, ExtrasApi.LISTENER_CLASS).flattenToString()

    @Test fun clientReceivesAndCancelsLargeNotification() {
        awaitState { extras.state.value.ready }
        assertEquals(ExtrasApi.API_VERSION, extras.state.value.apiVersion)
        assertFalse(extras.performGlobalAction(999))
        val notices = extras.notifications.notifications
        try {
            shell("cmd notification allow_listener $listener")
            awaitState { extras.state.value.listenerConnected }
            shell(R8IpcTest.pictureCommand("tosTest"))
            awaitState { notices.value.any { it.tag == "tosTest" } }
            val item = notices.value.first { it.tag == "tosTest" }
            assertEquals("Test", item.notification.extras.getCharSequence(android.app.Notification.EXTRA_TITLE).toString())
            assertFalse(item.notification.extras.containsKey(android.app.Notification.EXTRA_PICTURE))
            assertFalse(item.notification.extras.containsKey(android.app.Notification.EXTRA_PICTURE_ICON))
            extras.notifications.cancel(item.key)
            awaitState { notices.value.none { it.key == item.key } }
        } finally {
            shell("cmd notification disallow_listener $listener")
        }
        awaitState { !extras.state.value.listenerConnected && notices.value.isEmpty() }
    }

    @Test fun persistedGestureSettingsSurviveServiceDeath() {
        val controller = (ctx.applicationContext as TosApplication).controller
        val pkg = ExtrasApi.EXTRAS_PACKAGE
        awaitState { extras.state.value.ready && controller.data.value != null }
        val original = controller.data.value!!.settings
        val width = if (original.swipeZoneLeft == 29) 31 else 29
        val expected = "name=\"swipeZoneLeft\" value=\"$width\""
        fun persisted() = shell("run-as $pkg cat shared_prefs/gestures.xml").contains(expected)
        try {
            controller.updateSettings { it.copy(swipeZoneLeft = width) }
            awaitState { persisted() }
            val pid = shell("pidof $pkg").toInt()
            val started = android.os.SystemClock.elapsedRealtime()
            // am kill skips processes held by BIND_AUTO_CREATE. Kill only this debug package's UID.
            shell("run-as $pkg kill -9 $pid")
            awaitState { extras.state.value.ready && shell("pidof $pkg").toIntOrNull()?.let { it != pid } == true }
            val elapsed = android.os.SystemClock.elapsedRealtime() - started
            assertTrue("reconnect took ${elapsed}ms", elapsed < 5_000)
            assertTrue(persisted())
        } finally {
            controller.updateSettings { it.copy(swipeZoneLeft = original.swipeZoneLeft) }
        }
    }

    @Test fun sessionsFollowMetadataBufferingAndDestruction() {
        val component = listener
        val sessions = (ctx.applicationContext as TosApplication).controller.media.sessions
        val one = android.media.session.MediaSession(ctx, "TestOne")
        val two = android.media.session.MediaSession(ctx, "TestTwo")
        val paused = java.util.concurrent.atomic.AtomicBoolean(false)
        one.setCallback(object : android.media.session.MediaSession.Callback() {
            override fun onPause() { paused.set(true) }
        }, android.os.Handler(android.os.Looper.getMainLooper()))
        try {
            shell("cmd notification allow_listener $component")
            for ((i, session) in listOf(one, two).withIndex()) {
                session.setMetadata(android.media.MediaMetadata.Builder()
                    .putString(android.media.MediaMetadata.METADATA_KEY_TITLE, "Test $i")
                    .putLong(android.media.MediaMetadata.METADATA_KEY_DURATION, 120000L).build())
                session.setPlaybackState(android.media.session.PlaybackState.Builder()
                    .setState(android.media.session.PlaybackState.STATE_BUFFERING, 1000L, 0f).build())
                session.isActive = true
            }
            awaitState { sessions.value.count { it.title.startsWith("Test") && it.playing } == 2 }
            one.setPlaybackState(android.media.session.PlaybackState.Builder()
                .setState(android.media.session.PlaybackState.STATE_PLAYING, 2000L, 1f).build())
            awaitState { sessions.value.any { it.title == "Test 0" && it.speed == 1f && it.updatedAt > 0 } }
            sessions.value.first { it.title == "Test 0" }.playPause()
            awaitState { paused.get() }
            one.release()
            awaitState { sessions.value.none { it.title == "Test 0" } && sessions.value.any { it.title == "Test 1" } }
        } finally {
            one.release()
            two.release()
            shell("cmd notification disallow_listener $component")
        }
    }

    @Test fun quietModeHonorsOwnershipAndCanBeTurnedOff() {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        val quiet = QuietMode(ctx)
        shell("cmd notification allow_dnd ${ctx.packageName}")
        val original = nm.automaticZenRules.keys
        try {
            if (Build.VERSION.SDK_INT >= 35) {
                shell("cmd notification set_dnd priority")
                awaitState { quiet.status().detail == TileStatus.Detail.SYSTEM }
                assertEquals(QuietAction.SYSTEM, quiet.toggle())
                val sys = (ctx.applicationContext as TosApplication).controller.system
                assertEquals("android.settings.ZEN_MODE_SETTINGS",
                    sys.settingsIntent(de.umstieg.launcher.core.QsTile.DND)?.action)
                assertEquals(original, nm.automaticZenRules.keys)
                shell("cmd notification set_dnd off")
                awaitState { quiet.status().active == false }
            }
            assertEquals(QuietAction.CHANGED, quiet.toggle())
            awaitState { quiet.status().active == true }
            if (Build.VERSION.SDK_INT >= 35) assertEquals(TileStatus.Detail.LAUNCHER, quiet.status().detail)
            assertEquals(QuietAction.CHANGED, quiet.toggle())
            awaitState { quiet.status().active == false }
            if (Build.VERSION.SDK_INT >= 35) {
                nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
                awaitState { quiet.status().active == true }
                assertEquals(TileStatus.Detail.LAUNCHER, quiet.status().detail)
                assertEquals(QuietAction.CHANGED, quiet.toggle())
                awaitState { quiet.status().active == false }
            }
        } finally {
            (nm.automaticZenRules.keys - original).forEach { nm.removeAutomaticZenRule(it) }
            shell("cmd notification set_dnd off")
            shell("cmd notification disallow_dnd ${ctx.packageName}")
        }
    }
}
