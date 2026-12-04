package de.umstieg.launcher.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import de.umstieg.launcher.R
import de.umstieg.launcher.core.ReleaseInfo
import de.umstieg.launcher.core.UpdateTarget
import de.umstieg.launcher.data.UpdateState
import de.umstieg.launcher.ui.theme.LocalPanelColors
import de.umstieg.launcher.ui.theme.Tos

@Composable
fun UpdatesPage(p: PageEnv) {
    val c = LocalPanelColors.current
    val states by p.vm.updater.states.collectAsStateWithLifecycle()
    val state = states.getValue(UpdateTarget.LAUNCHER)
    val install = installAction(p, UpdateTarget.LAUNCHER)
    val extras by p.vm.extras.state.collectAsStateWithLifecycle()
    SubpageHeader(stringResource(R.string.settings_section_updates), p.back)
    SettingsCard {
        Text(stringResource(R.string.updates_installed, p.vm.installedVersion), style = TitleStyle.copy(color = c.content), modifier = Modifier.padding(18.dp))
        UpdateStatus(state, UpdateTarget.LAUNCHER)
        if (!state.installing && state != UpdateState.Checking) {
            CardDivider()
            ActionRow(stringResource(R.string.updates_check_now), stringResource(R.string.updates_check_now_summary)) { p.vm.checkForUpdate() }
            val release = state.offeredRelease()
            if (release != null) {
                CardDivider()
                ActionRow(stringResource(R.string.updates_install, release.version.name), stringResource(R.string.updates_install_summary), color = Tos.Accent) { install(release) }
            }
        }
    }
    SettingsCard {
        val extraState = states.getValue(UpdateTarget.EXTRAS)
        val available = extraState.offeredRelease()?.version?.takeIf { it.code > extras.versionCode }
        val installed = if (extras.installed) stringResource(R.string.extras_installed, extras.versionName)
            else stringResource(R.string.extras_not_installed)
        val summary = if (available != null) stringResource(R.string.extras_versions, installed, available.name) else installed
        ActionRow(stringResource(R.string.settings_section_extras), summary) { p.open(Section.EXTRAS) }
    }
    val notes = state.offeredRelease()?.notes
    if (!notes.isNullOrBlank()) {
        SettingsCard {
            Text(stringResource(R.string.updates_changelog), style = TitleStyle.copy(color = c.content), modifier = Modifier.padding(start = 18.dp, top = 12.dp))
            Text(notes, style = SummaryStyle.copy(color = c.content), modifier = Modifier.padding(18.dp))
        }
    }
    SettingsCard {
        SwitchRow(stringResource(R.string.setting_auto_update), stringResource(R.string.setting_auto_update_summary), p.s.autoUpdateCheck) { v ->
            p.vm.updateData { it.copy(updateChoiceMade = true, settings = it.settings.copy(autoUpdateCheck = v)) }
        }
        Note(stringResource(R.string.updates_privacy))
    }
}

internal fun UpdateState.offeredRelease(): ReleaseInfo? = when (this) {
    is UpdateState.Available -> release
    is UpdateState.NeedsPermission -> release
    is UpdateState.Failed -> release
    else -> null
}

/** Nur nach einer ausdrücklichen Installationsanfrage fortfahren. Android-Dialoge im Vordergrund öffnen. */
@Composable
internal fun installAction(p: PageEnv, target: UpdateTarget): (ReleaseInfo) -> Unit {
    val updater = p.vm.updater
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val context = LocalContext.current
    LaunchedEffect(updater, target, lifecycle, context) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            updater.confirmations.collect { if (target in it) updater.confirm(target, context) }
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        val pending = updater.states.value[target] as? UpdateState.NeedsPermission
        if (pending != null && updater.canInstall()) updater.install(pending.release)
    }
    return { release ->
        updater.install(release)
        if (updater.states.value[target] is UpdateState.NeedsPermission) {
            runCatching { permission.launch(updater.allowInstallIntent()) }
                .onFailure { p.actions.openIntent(updater.allowInstallIntent()) }
        }
    }
}

@Composable
internal fun UpdateStatus(state: UpdateState, target: UpdateTarget) {
    val text = when (state) {
        UpdateState.Idle -> return
        UpdateState.Checking -> stringResource(R.string.updates_checking)
        UpdateState.UpToDate -> stringResource(if (target == UpdateTarget.LAUNCHER) R.string.updates_up_to_date else R.string.extras_up_to_date)
        is UpdateState.Available -> stringResource(R.string.updates_available, state.release.version.name)
        is UpdateState.Downloading -> stringResource(R.string.updates_downloading, if (state.total > 0) (state.done * 100 / state.total).toInt() else 0)
        is UpdateState.Verifying -> stringResource(R.string.updates_verifying)
        is UpdateState.Installing -> stringResource(R.string.install_pending)
        is UpdateState.NeedsPermission -> stringResource(R.string.updates_needs_permission)
        is UpdateState.Failed -> stringResource(when (state.reason) {
            UpdateState.Reason.NETWORK -> R.string.updates_failed_network
            UpdateState.Reason.UNAVAILABLE -> R.string.release_unavailable
            UpdateState.Reason.CHECKSUM -> R.string.updates_failed_checksum
            UpdateState.Reason.SIGNATURE -> R.string.updates_failed_signature
            UpdateState.Reason.PACKAGE -> R.string.update_package_mismatch
            UpdateState.Reason.INSTALL -> R.string.updates_failed_install
            UpdateState.Reason.BLOCKED -> R.string.install_blocked
        })
    }
    Note(text)
    if (state is UpdateState.Downloading) {
        val modifier = Modifier.fillMaxWidth().padding(18.dp)
        if (state.total > 0L) {
            LinearProgressIndicator(progress = { (state.done.toFloat() / state.total).coerceIn(0f, 1f) }, modifier = modifier, color = Tos.Accent)
        } else {
            LinearProgressIndicator(modifier = modifier, color = Tos.Accent)
        }
    }
    if (state is UpdateState.Failed && state.reason !in setOf(UpdateState.Reason.SIGNATURE, UpdateState.Reason.CHECKSUM)) {
        state.detail?.takeIf { it.isNotBlank() }?.let { Note(it.take(500)) }
    }
}
