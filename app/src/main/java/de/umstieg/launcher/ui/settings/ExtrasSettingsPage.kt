package de.umstieg.launcher.ui.settings

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.umstieg.launcher.R
import de.umstieg.launcher.core.UpdateTarget
import de.umstieg.launcher.data.UpdateState
import de.umstieg.launcher.extras.api.ExtrasApi
import de.umstieg.launcher.ui.theme.Tos
import kotlinx.coroutines.launch

/** Installation und beide unabhängigen, jederzeit widerrufbaren Zugriffe. */
@Composable
fun ExtrasPage(p: PageEnv) {
    val gateway = p.vm.extras
    val extras by gateway.state.collectAsStateWithLifecycle()
    val updater = p.vm.updater
    val states by updater.states.collectAsStateWithLifecycle()
    val target = UpdateTarget.EXTRAS
    val state = states.getValue(target)
    val scope = rememberCoroutineScope()
    val install = installAction(p, target)

    val offered = state.offeredRelease()?.takeIf { it.version.code > extras.versionCode }
    val busy = state.installing || state == UpdateState.Checking
    val activate: () -> Unit = {
        if (offered != null && state !is UpdateState.Failed) {
            install(offered)
        } else {
            scope.launch {
                updater.check()
                updater.states.value.getValue(target).offeredRelease()?.let(install)
            }
        }
    }

    SubpageHeader(stringResource(R.string.settings_section_extras), p.back)
    SettingsCard {
        Note(stringResource(R.string.extras_purpose))
        Note(if (extras.installed) stringResource(R.string.extras_installed, extras.versionName)
            else stringResource(R.string.extras_not_installed))
        if (extras.installed) {
            Note(stringResource(when {
                !extras.trusted -> R.string.extras_untrusted
                extras.incompatible -> R.string.extras_incompatible
                !extras.ready -> R.string.extras_disconnected
                !extras.a11yEnabled && !extras.listenerEnabled -> R.string.extras_choose
                else -> R.string.extras_operational
            }))
        }
        if (!extras.installed || extras.trusted) {
            // Paketereignisse können eine frühere Update-Prüfung überholen.
            if (!(state is UpdateState.Available && offered == null) &&
                !(state == UpdateState.UpToDate && (!extras.installed || extras.incompatible))) {
                UpdateStatus(state, target)
            }
            if (!busy) {
                CardDivider()
                when {
                    state is UpdateState.Failed && state.release != null -> ActionRow(
                        stringResource(R.string.extras_retry),
                        stringResource(R.string.extras_install_summary),
                        color = Tos.Accent,
                        onClick = activate,
                    )
                    !extras.installed -> {
                        SwitchRow(stringResource(R.string.extras_activate), stringResource(R.string.extras_install_summary), false) { activate() }
                        if (state is UpdateState.Failed) {
                            ActionRow(stringResource(R.string.extras_retry), stringResource(R.string.updates_check_now_summary)) { p.vm.checkForUpdate() }
                        }
                    }
                    state is UpdateState.Failed -> ActionRow(stringResource(R.string.extras_retry), stringResource(R.string.updates_check_now_summary)) { p.vm.checkForUpdate() }
                    offered != null -> ActionRow(stringResource(R.string.extras_update), stringResource(R.string.updates_install_summary), color = Tos.Accent) { install(offered) }
                    else -> ActionRow(stringResource(R.string.updates_check_now), stringResource(R.string.updates_check_now_summary)) { p.vm.checkForUpdate() }
                }
            }
            if (extras.installed && !extras.ready && !extras.incompatible) {
                ActionRow(stringResource(R.string.extras_reconnect)) { gateway.refresh() }
            }
        }
    }

    if (extras.ready) {
        SettingsCard {
            Note(stringResource(R.string.extras_optional_access))
            CardDivider()
            ActionRow(
                stringResource(if (extras.a11yEnabled) R.string.extras_edge_manage else R.string.extras_edge_grant),
                stringResource(R.string.extras_edge_description),
            ) {
                if (!extras.a11yEnabled) p.set { it.copy(systemGestures = true) }
                p.actions.openIntent(p.vm.edgeAccessIntent())
            }
            if (extras.a11yEnabled && !extras.a11yConnected) Note(stringResource(R.string.extras_service_waiting))
            CardDivider()
            ActionRow(
                stringResource(if (extras.listenerEnabled) R.string.extras_listener_manage else R.string.extras_listener_grant),
                stringResource(R.string.extras_listener_description),
            ) { p.actions.openIntent(p.vm.listenerAccessIntent()) }
            if (extras.listenerEnabled && !extras.listenerConnected) Note(stringResource(R.string.extras_service_waiting))
        }
        if (!extras.a11yEnabled || !extras.listenerEnabled) RestrictedSettingsCard(p)
    }
    if (!extras.installed || state is UpdateState.Failed) {
        SettingsCard {
            Note(stringResource(R.string.extras_install_help))
        }
    }
    if (extras.installed && !state.installing) {
        SettingsCard {
            ActionRow(stringResource(R.string.extras_remove), stringResource(R.string.extras_remove_summary)) {
                p.actions.openIntent(Intent(Intent.ACTION_DELETE, "package:${ExtrasApi.EXTRAS_PACKAGE}".toUri()))
            }
        }
    }
}

@Composable
fun RestrictedSettingsCard(p: PageEnv) {
    val extras by p.vm.extras.state.collectAsStateWithLifecycle()
    if (!extras.ready) return
    SettingsCard {
        Note(stringResource(R.string.extras_restricted_help))
        ActionRow(stringResource(R.string.extras_app_info)) { p.actions.openIntent(p.vm.appDetailsIntent()) }
    }
}
