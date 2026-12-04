package de.umstieg.launcher.data

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit
import androidx.core.net.toUri
import de.umstieg.launcher.core.SetupLogic
import de.umstieg.launcher.extras.api.ExtrasApi

/** Merkt Zugriffsversuche und bietet Hilfe an. Nur Android entscheidet über die Freigabe. */
class PermissionHelp(context: Context) {
    private val ctx = context.applicationContext
    private val prefs = ctx.getSharedPreferences("permission_help", Context.MODE_PRIVATE)

    enum class Kind { LISTENER, DND }

    fun markAttempt(kind: Kind) = prefs.edit { putBoolean("attempt_$kind", true) }
    fun attempted(kind: Kind): Boolean = prefs.getBoolean("attempt_$kind", false)

    /** Android kann nach dem Update den alten, wirkungslosen Eintrag behalten. */
    fun legacyListenerEnabled(): Boolean = runCatching {
        ctx.packageName in NotificationManagerCompat.getEnabledListenerPackages(ctx)
    }.getOrDefault(false)

    fun restricted(state: ExtrasState): Boolean {
        if (Build.VERSION.SDK_INT < 33 || !state.trusted) return false
        val source = runCatching { ctx.packageManager.getInstallSourceInfo(ExtrasApi.EXTRAS_PACKAGE) }.getOrNull()
        return SetupLogic.isRestricted(
            Build.VERSION.SDK_INT, source?.packageSource, source?.installingPackageName,
            state.a11yEnabled || state.listenerEnabled,
        )
    }

    fun appDetailsIntent(packageName: String = ctx.packageName): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$packageName".toUri())
}
