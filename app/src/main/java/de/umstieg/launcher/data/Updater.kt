package de.umstieg.launcher.data

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.pm.PackageInfoCompat
import androidx.core.net.toUri
import de.umstieg.launcher.BuildConfig
import de.umstieg.launcher.core.ReleaseInfo
import de.umstieg.launcher.core.UpdateLogic
import de.umstieg.launcher.core.UpdateTarget
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/** Zustand des Selbst-Updates (für Einstellungen und Homescreen-Hinweis). */
sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val release: ReleaseInfo) : UpdateState
    data class Downloading(val release: ReleaseInfo, val done: Long, val total: Long) : UpdateState
    data class Verifying(val release: ReleaseInfo) : UpdateState
    data class Installing(val release: ReleaseInfo) : UpdateState
    /** „Unbekannte Apps installieren“ fehlt noch. */
    data class NeedsPermission(val release: ReleaseInfo) : UpdateState
    data class Failed(val reason: Reason, val detail: String? = null, val release: ReleaseInfo? = null) : UpdateState

    enum class Reason { NETWORK, UNAVAILABLE, CHECKSUM, SIGNATURE, PACKAGE, INSTALL, BLOCKED }

    val installing: Boolean get() = this is Downloading || this is Verifying || this is Installing
}

/**
 * Selbst-Update über GitHub: einzige Netzverbindung der App, nur zu GitHub (Releases).
 * Geprüft wird vor der Installation: SHA-256 gegen SHA256SUMS des Releases, Paketname, höhere Version
 * und das Signaturzertifikat gegen den fest hinterlegten Fingerabdruck der Releases. Installiert wird
 * über eine PackageInstaller-Sitzung (Android fragt nach).
 */
class Updater(context: Context, private val scope: CoroutineScope) {
    private val ctx = context.applicationContext
    private val _states = MutableStateFlow<Map<UpdateTarget, UpdateState>>(UpdateTarget.entries.associateWith { UpdateState.Idle })
    val states = _states.asStateFlow()
    val state: StateFlow<UpdateState> = states.map { it.getValue(UpdateTarget.LAUNCHER) }
        .stateIn(scope, SharingStarted.Eagerly, UpdateState.Idle)

    private val checkLock = Mutex()
    private val _confirmations = MutableStateFlow<Map<UpdateTarget, Intent>>(emptyMap())
    internal val confirmations = _confirmations.asStateFlow()

    val installedName: String = BuildConfig.VERSION_NAME

    private fun packageName(target: UpdateTarget) = target.packageName ?: ctx.packageName

    private fun installed(target: UpdateTarget): PackageInfo? = try {
        ctx.packageManager.getPackageInfo(packageName(target), 0)
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }

    private fun set(target: UpdateTarget, value: UpdateState) {
        _states.update { it + (target to value) }
    }

    /** In Debug-Builds lässt sich die Adresse für Tests überschreiben (Datei files/update-url.txt). */
    private fun apiUrl(): String {
        if (BuildConfig.DEBUG) {
            File(ctx.filesDir, "update-url.txt").takeIf { it.isFile }?.readText()?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
        }
        return API_URL
    }

    fun canInstall(): Boolean = ctx.packageManager.canRequestPackageInstalls()

    fun allowInstallIntent(): Intent =
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:${ctx.packageName}".toUri())

    /** Eine Anfrage für beide Ziele. Eine laufende Installation hat immer Vorrang. */
    suspend fun check(): ReleaseInfo? = checkLock.withLock {
        _states.update { states ->
            states.mapValues { (_, previous) ->
                if (previous.installing || previous is UpdateState.NeedsPermission) previous else UpdateState.Checking
            }
        }
        val result = try {
            withContext(Dispatchers.IO) {
                val releases = UpdateLogic.parseReleases(get(apiUrl()))
                UpdateTarget.entries.associateWith { target ->
                    val release = releases[target]
                    val current = installed(target)
                    val code = current?.let(PackageInfoCompat::getLongVersionCode) ?: 0L
                    when {
                        release == null -> UpdateState.Failed(UpdateState.Reason.UNAVAILABLE)
                        UpdateLogic.isNewer(release.version, current?.versionName, code) -> UpdateState.Available(release)
                        else -> UpdateState.UpToDate
                    }
                }
            }
        } catch (e: CancellationException) {
            _states.update { states -> states.mapValues { if (it.value == UpdateState.Checking) UpdateState.Idle else it.value } }
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Update-Prüfung fehlgeschlagen", e)
            UpdateTarget.entries.associateWith { UpdateState.Failed(UpdateState.Reason.NETWORK, e.message) }
        }
        _states.update { states ->
            states.mapValues { (target, previous) ->
                if (previous == UpdateState.Checking) result.getValue(target) else previous
            }
        }
        (states.value[UpdateTarget.LAUNCHER] as? UpdateState.Available)?.release
    }

    /** Nur nach Nutzeraktion. Parallele Klicks dürfen keine zweite Sitzung für dasselbe Paket anlegen. */
    @Synchronized
    fun install(release: ReleaseInfo) {
        val target = release.target
        if (states.value.getValue(target).installing) return
        if (!canInstall()) {
            set(target, UpdateState.NeedsPermission(release))
            return
        }
        set(target, UpdateState.Downloading(release, 0, release.apkSize))
        scope.launch(Dispatchers.IO) {
            try {
                downloadVerifyCommit(release)
            } catch (e: Exception) {
                Log.w(TAG, "Update fehlgeschlagen", e)
                val reason = (e as? UpdateException)?.reason ?: when (states.value[target]) {
                    is UpdateState.Installing -> UpdateState.Reason.INSTALL
                    is UpdateState.Verifying -> UpdateState.Reason.PACKAGE
                    else -> UpdateState.Reason.NETWORK
                }
                set(target, UpdateState.Failed(reason, e.message, release))
            }
        }
    }

    private class UpdateException(val reason: UpdateState.Reason, message: String) : IOException(message)

    private fun downloadVerifyCommit(release: ReleaseInfo) {
        val target = release.target
        val dir = File(ctx.cacheDir, "updates/${target.name}").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val name = UpdateLogic.apkName(target, release.version)
        val expected = UpdateLogic.sumFor(get(release.sumsUrl), name)
            ?: throw UpdateException(UpdateState.Reason.CHECKSUM, "$name fehlt in SHA256SUMS")
        val apk = File(dir, name)
        try {
            val actual = download(release, apk)
            set(target, UpdateState.Verifying(release))
            if (!UpdateLogic.checksumMatches(actual, expected)) {
                throw UpdateException(UpdateState.Reason.CHECKSUM, "Prüfsumme stimmt nicht")
            }
            verifyArchive(apk, release)
            set(target, UpdateState.Installing(release))
            commit(apk, release)
        } finally {
            apk.delete()
        }
    }

    private fun open(url: String): HttpURLConnection {
        val address = URL(url)
        if (!BuildConfig.DEBUG && url != API_URL &&
            !url.startsWith("https://github.com/ra5on/Launcher-TOS/releases/download/")) {
            throw IOException("Unexpected release URL")
        }
        val c = address.openConnection() as HttpURLConnection
        c.connectTimeout = 15_000
        c.readTimeout = 30_000
        c.instanceFollowRedirects = true
        c.setRequestProperty("Accept", "application/vnd.github+json")
        c.setRequestProperty("User-Agent", "LauncherTOS-Updater")
        return c
    }

    private fun get(url: String): String {
        val c = open(url)
        try {
            if (c.responseCode !in 200..299) throw IOException("HTTP ${c.responseCode}")
            return c.inputStream.use { input ->
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    if (out.size() + n > 2 * 1024 * 1024) throw IOException("Response too large")
                    out.write(buffer, 0, n)
                }
                out.toString("UTF-8")
            }
        } finally {
            c.disconnect()
        }
    }

    private fun download(release: ReleaseInfo, to: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val c = open(release.apkUrl)
        try {
            if (c.responseCode !in 200..299) throw IOException("HTTP ${c.responseCode}")
            val total = c.contentLengthLong.takeIf { it > 0 } ?: release.apkSize
            var done = 0L
            var lastReport = 0L
            c.inputStream.use { input ->
                to.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        if (done + n > 128L * 1024 * 1024) throw IOException("APK too large")
                        out.write(buf, 0, n)
                        digest.update(buf, 0, n)
                        done += n
                        if (done - lastReport > 128 * 1024) {
                            lastReport = done
                            set(release.target, UpdateState.Downloading(release, done, total))
                        }
                    }
                }
            }
        } finally {
            c.disconnect()
        }
        return UpdateLogic.hex(digest.digest())
    }

    @Suppress("DEPRECATION")
    private fun verifyArchive(apk: File, release: ReleaseInfo) {
        val pm = ctx.packageManager
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
        val info: PackageInfo = pm.getPackageArchiveInfo(apk.path, flags)
            ?: throw UpdateException(UpdateState.Reason.PACKAGE, "keine gültige APK")
        val code = PackageInfoCompat.getLongVersionCode(info)
        if (info.packageName != packageName(release.target) ||
            info.versionName != release.version.name || code != release.version.code.toLong()
        ) {
            throw UpdateException(UpdateState.Reason.PACKAGE, "${info.packageName} ($code)")
        }
        val certs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.signingInfo?.apkContentsSigners
        } else {
            info.signatures
        }
        if (!UpdateLogic.certificateMatches(certs.orEmpty().map { it.toByteArray() })) {
            throw UpdateException(UpdateState.Reason.SIGNATURE, "Signatur passt nicht")
        }
        val installedCode = installed(release.target)?.let(PackageInfoCompat::getLongVersionCode) ?: 0L
        if (code <= installedCode) throw UpdateException(UpdateState.Reason.PACKAGE, "$code ≤ $installedCode")
    }

    private fun commit(apk: File, release: ReleaseInfo) {
        val target = release.target
        val installer = ctx.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(packageName(target))
            setSize(apk.length())
            if (target == UpdateTarget.EXTRAS) {
                // Eigene Add-on-Sitzung. Android erhält auch die tatsächliche Herkunft der APK.
                setOriginatingUri(release.apkUrl.toUri())
                if (Build.VERSION.SDK_INT >= 33) setPackageSource(PackageInstaller.PACKAGE_SOURCE_OTHER)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }
        val id = installer.createSession(params)
        try {
            installer.openSession(id).use { session ->
                session.openWrite("base.apk", 0, apk.length()).use { out ->
                    apk.inputStream().use { it.copyTo(out) }
                    session.fsync(out)
                }
                val intent = Intent(ctx, InstallReceiver::class.java)
                    .setPackage(ctx.packageName)
                    .putExtra(EXTRA_TARGET, target.name)
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
                // Sitzungs-ID als requestCode: auch zwei verschiedene Ziele können sich nie überschreiben.
                session.commit(PendingIntent.getBroadcast(ctx, id, intent, flags).intentSender)
            }
        } catch (e: Exception) {
            runCatching { installer.abandonSession(id) }
            throw e
        }
    }

    /** Nur die sichtbare Einstellungsseite öffnet den Systemdialog. */
    internal fun confirm(target: UpdateTarget, context: Context) {
        val intent = confirmations.value[target] ?: return
        _confirmations.update { it - target }
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            onInstallResult(target, PackageInstaller.STATUS_FAILURE, e.message, null)
        }
    }

    internal fun onInstallResult(target: UpdateTarget, status: Int, message: String?, confirmation: Intent?) {
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION && confirmation != null) {
            _confirmations.update { it + (target to confirmation) }
            return
        }
        _confirmations.update { it - target }
        val release = (states.value[target] as? UpdateState.Installing)?.release
        val result = when (status) {
            PackageInstaller.STATUS_SUCCESS -> UpdateState.UpToDate
            PackageInstaller.STATUS_FAILURE_BLOCKED -> UpdateState.Failed(UpdateState.Reason.BLOCKED, message, release)
            else -> UpdateState.Failed(UpdateState.Reason.INSTALL, message, release)
        }
        set(target, result)
    }

    companion object {
        internal const val EXTRA_TARGET = "de.umstieg.launcher.update.TARGET"
        private const val TAG = "TosUpdate"
        const val API_URL = "https://api.github.com/repos/ra5on/Launcher-TOS/releases/latest"

        /** Prozessweite Instanz für den Empfänger (gesetzt von der Anwendung; hält nur den App-Kontext). */
        @android.annotation.SuppressLint("StaticFieldLeak")
        @Volatile
        var instance: Updater? = null
    }
}

/** Ergebnis der Installations-Sitzung: Bestätigung von Android anzeigen oder Zustand melden. */
class InstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        // Selbst-Update von 1.4.0: Die alte Sitzung kennt EXTRA_TARGET noch nicht.
        val name = intent.getStringExtra(Updater.EXTRA_TARGET) ?: UpdateTarget.LAUNCHER.name
        val target = UpdateTarget.entries.firstOrNull { it.name == name } ?: return
        @Suppress("DEPRECATION")
        val confirm: Intent? = if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
        } else {
            intent.getParcelableExtra(Intent.EXTRA_INTENT)
        }
        Updater.instance?.onInstallResult(target, status, intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE), confirm)
    }
}
