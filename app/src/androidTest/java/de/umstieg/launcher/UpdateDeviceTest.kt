package de.umstieg.launcher

import android.os.ParcelFileDescriptor
import androidx.test.platform.app.InstrumentationRegistry
import de.umstieg.launcher.core.AppVersion
import de.umstieg.launcher.core.ReleaseInfo
import de.umstieg.launcher.core.UpdateLogic
import de.umstieg.launcher.core.UpdateTarget
import de.umstieg.launcher.data.UpdateState
import de.umstieg.launcher.data.Updater
import de.umstieg.launcher.extras.api.ExtrasApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.net.InetAddress
import java.net.ServerSocket

/** Debug-only, opt-in emulator test. The production certificate pin remains active. */
class UpdateDeviceTest {
    private val runner = InstrumentationRegistry.getInstrumentation()
    private val ctx = runner.targetContext
    private fun shell(cmd: String) = ParcelFileDescriptor.AutoCloseInputStream(
        runner.uiAutomation.executeShellCommand(cmd),
    ).bufferedReader().use { it.readText().trim() }

    @Test
    fun rejectInvalidExtrasBeforeCreatingSession() = runBlocking {
        assumeTrue(BuildConfig.DEBUG && InstrumentationRegistry.getArguments().getString("deviceTests") == "true" &&
            shell("getprop ro.kernel.qemu") == "1")
        val pm = ctx.packageManager
        val extras = pm.getPackageInfo(ExtrasApi.EXTRAS_PACKAGE, 0)
        val version = AppVersion.parse(extras.versionName!!)!!
        val bytes = File(extras.applicationInfo!!.sourceDir).readBytes()
        val target = UpdateTarget.EXTRAS
        val scope = CoroutineScope(Dispatchers.IO)
        val updater = Updater(ctx, scope)
        val before = pm.packageInstaller.mySessions.map { it.sessionId }.toSet()
        val hadPermission = updater.canInstall()
        try {
            if (!hadPermission) shell("appops set ${ctx.packageName} REQUEST_INSTALL_PACKAGES allow")
            assertTrue(updater.canInstall())

            suspend fun reject(payload: ByteArray, checksum: String, requested: AppVersion, expected: UpdateState.Reason) {
                ServerSocket(0, 2, InetAddress.getByName("127.0.0.1")).use { server ->
                    val url = "http://127.0.0.1:${server.localPort}"
                    val name = UpdateLogic.apkName(target, requested)
                    val release = ReleaseInfo(requested, "", "$url/$name", payload.size.toLong(), "$url/SHA256SUMS", target)
                    val responder = launch(Dispatchers.IO) {
                        server.soTimeout = 15_000
                        for (body in listOf("$checksum  $name\n".toByteArray(), payload)) {
                            server.accept().use { client ->
                                client.soTimeout = 5000
                                val input = client.getInputStream().bufferedReader()
                                while (!input.readLine().isNullOrEmpty()) { /* Consume request headers. */ }
                                val out = client.getOutputStream()
                                out.write("HTTP/1.1 200 OK\r\nConnection: close\r\nContent-Length: ${body.size}\r\n\r\n".toByteArray())
                                out.write(body)
                            }
                        }
                    }
                    updater.install(release)
                    val result = withTimeout(20_000) { updater.states.first { it[target] is UpdateState.Failed } }
                    assertEquals(result.toString(), expected, (result[target] as UpdateState.Failed).reason)
                    assertEquals(UpdateState.Idle, result[UpdateTarget.LAUNCHER])
                    assertTrue(!File(ctx.cacheDir, "updates/${target.name}/$name").exists())
                    responder.join()
                }
            }

            reject(bytes, "0".repeat(64), version, UpdateState.Reason.CHECKSUM)
            reject(bytes, UpdateLogic.sha256Hex(bytes), version.copy(major = version.major + 1), UpdateState.Reason.PACKAGE)
            val launcher = File(ctx.applicationInfo.sourceDir).readBytes()
            reject(launcher, UpdateLogic.sha256Hex(launcher), AppVersion.parse(BuildConfig.VERSION_NAME)!!, UpdateState.Reason.PACKAGE)
            // The debug APK has the correct package and version but a different signer.
            reject(bytes, UpdateLogic.sha256Hex(bytes), version, UpdateState.Reason.SIGNATURE)
            assertEquals(before, pm.packageInstaller.mySessions.map { it.sessionId }.toSet())
        } finally {
            scope.cancel()
            if (!hadPermission) shell("appops set ${ctx.packageName} REQUEST_INSTALL_PACKAGES default")
        }
    }
}
