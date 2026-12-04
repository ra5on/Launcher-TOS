package de.umstieg.launcher.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtrasUpdateTest {
    private val release = """
        {"tag_name":"v1.5.0","assets":[
          {"name":"LauncherTOS-Extras-1.0.0.apk","browser_download_url":"https://test/extras","size":444},
          {"name":"LauncherTOS-1.5.0.apk","browser_download_url":"https://test/launcher"},
          {"name":"SHA256SUMS","browser_download_url":"https://test/sums"}]}
    """.trimIndent()

    @Test
    fun selectIndependentAssetsAndChecksums() {
        val launcher = UpdateLogic.parseLatest(release)!!
        val extras = UpdateLogic.parseLatestExtras(release)!!
        assertEquals(UpdateTarget.LAUNCHER, launcher.target)
        assertEquals(UpdateTarget.EXTRAS, extras.target)
        assertEquals(150, launcher.version.code)
        assertEquals(100, extras.version.code)
        assertEquals("https://test/launcher", launcher.apkUrl)
        assertEquals("https://test/extras", extras.apkUrl)
        assertEquals(444L, extras.apkSize)
        assertEquals(launcher.sumsUrl, extras.sumsUrl)

        val a = "a".repeat(64)
        val b = "b".repeat(64)
        val sums = "$a  LauncherTOS-1.5.0.apk\n$b  LauncherTOS-Extras-1.0.0.apk\n"
        assertEquals(a, UpdateLogic.sumFor(sums, UpdateLogic.apkName(launcher.version)))
        assertEquals(b, UpdateLogic.sumFor(sums, UpdateLogic.apkName(extras.target, extras.version)))
        assertNull(UpdateLogic.sumFor(sums + sums, UpdateLogic.apkName(extras.target, extras.version)))
    }

    @Test
    fun compareEachPackageAgainstItsOwnVersion() {
        val launcher = UpdateLogic.parseLatest(release)!!.version
        val extras = UpdateLogic.parseLatestExtras(release)!!.version
        assertTrue(UpdateLogic.isNewer(launcher, "1.4.0", 140))
        assertTrue(UpdateLogic.isNewer(extras, null, 0))
        assertFalse(UpdateLogic.isNewer(extras, "1.0.0", 100))
        assertFalse(UpdateLogic.isNewer(extras, "0.9.9", 101))
        val next = UpdateLogic.parseLatestExtras(release.replace("1.0.0.apk", "1.0.1.apk"))!!
        assertTrue(UpdateLogic.isNewer(next.version, "1.0.0", 100))
    }

    @Test
    fun invalidReleaseNeverOffersAnInstall() {
        listOf(
            release.replace("v1.5.0", "extras-v1.0.0"),
            release.replace("SHA256SUMS", "checksums"),
            release.replace("LauncherTOS-1.5.0.apk", "LauncherTOS-1.5.1.apk"),
            release.replace("\"tag_name\"", "\"prerelease\":true,\"tag_name\""),
            release.replace("\"tag_name\"", "\"draft\":true,\"tag_name\""),
        ).forEach { assertTrue(UpdateLogic.parseReleases(it).isEmpty()) }
    }

    @Test
    fun invalidOrMissingExtrasDoNotDisableLauncherUpdates() {
        listOf("v1.0.0", "01.0.0", "1.10.1", "1.0.10", "999999999999.0.0", "21474836.4.8", "invalid").forEach {
            val bad = release.replace("1.0.0.apk", "$it.apk")
            assertNull(UpdateLogic.parseLatestExtras(bad))
            assertEquals(150, UpdateLogic.parseLatest(bad)!!.version.code)
        }
        val old = release.replace("LauncherTOS-Extras-", "Unrelated-")
        assertNull(UpdateLogic.parseLatestExtras(old))
        assertEquals(150, UpdateLogic.parseLatest(old)!!.version.code)
    }
}
