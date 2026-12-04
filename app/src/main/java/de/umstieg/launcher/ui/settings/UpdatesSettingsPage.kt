package de.umstieg.launcher.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.umstieg.launcher.R
import de.umstieg.launcher.core.Accent
import de.umstieg.launcher.data.UpdateState
import de.umstieg.launcher.ui.theme.LocalPanelColors
import de.umstieg.launcher.ui.theme.Tos

// ---------- Updates ----------

@Composable
fun UpdatesPage(p: PageEnv) {
    val c = LocalPanelColors.current
    val state by p.vm.updateState.collectAsStateWithLifecycle()
    var canInstall by remember { mutableStateOf(p.vm.canInstall()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { canInstall = p.vm.canInstall() }
    SubpageHeader(stringResource(R.string.settings_section_updates), p.back)
    SettingsCard {
        Column(Modifier.fillMaxWidth().padding(18.dp)) {
            Text(stringResource(R.string.updates_installed, p.vm.installedVersion), style = TitleStyle.copy(color = c.content))
            Spacer(Modifier.height(6.dp))
            val status = when (val st = state) {
                UpdateState.Idle -> null
                UpdateState.Checking -> stringResource(R.string.updates_checking)
                UpdateState.UpToDate -> stringResource(R.string.updates_up_to_date)
                is UpdateState.Available -> stringResource(R.string.updates_available, st.release.version.name)
                is UpdateState.Downloading -> stringResource(R.string.updates_downloading, if (st.total > 0) (st.done * 100 / st.total).toInt() else 0)
                is UpdateState.Verifying -> stringResource(R.string.updates_verifying)
                is UpdateState.Installing -> stringResource(R.string.updates_installing)
                is UpdateState.NeedsPermission -> stringResource(R.string.updates_needs_permission)
                is UpdateState.Failed -> stringResource(
                    when (st.reason) {
                        UpdateState.Reason.NETWORK -> R.string.updates_failed_network
                        UpdateState.Reason.CHECKSUM -> R.string.updates_failed_checksum
                        UpdateState.Reason.SIGNATURE -> R.string.updates_failed_signature
                        UpdateState.Reason.PACKAGE -> R.string.updates_failed_package
                        UpdateState.Reason.INSTALL -> R.string.updates_failed_install
                    },
                ) + (
                    // Prüfsumme/Signatur sind schon klar benannt; bei Netz/Paket/Installation hilft der Grund.
                    st.detail?.takeIf { st.reason != UpdateState.Reason.CHECKSUM && st.reason != UpdateState.Reason.SIGNATURE }?.let { " ($it)" } ?: ""
                )
            }
            if (status != null) Text(status, style = SummaryStyle.copy(color = c.secondary))
            val progress = (state as? UpdateState.Downloading)?.let { if (it.total > 0) it.done.toFloat() / it.total else 0f }
            if (progress != null) {
                Spacer(Modifier.height(10.dp))
                androidx.compose.material3.LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth(), color = Tos.Accent)
            }
        }
        CardDivider()
        ActionRow(stringResource(R.string.updates_check_now), stringResource(R.string.updates_check_now_summary)) { p.vm.checkForUpdate() }
        val release = when (val st = state) {
            is UpdateState.Available -> st.release
            is UpdateState.NeedsPermission -> st.release
            is UpdateState.Failed -> st.release
            else -> null
        }
        if (release != null) {
            CardDivider()
            ActionRow(stringResource(R.string.updates_install, release.version.name), stringResource(R.string.updates_install_summary), color = Tos.Accent) { p.vm.install(release) }
        }
        if (release != null && !canInstall) {
            CardDivider()
            ActionRow(stringResource(R.string.updates_allow_install), stringResource(R.string.updates_allow_install_summary)) { p.actions.openIntent(p.vm.allowInstallIntent()) }
        }
    }
    val notes = (state as? UpdateState.Available)?.release?.notes ?: (state as? UpdateState.NeedsPermission)?.release?.notes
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

/** Hilfe zu „Eingeschränkten Einstellungen“ (Android 13+, Installation nicht aus einem Store). */
@Composable
fun RestrictedSettingsCard(p: PageEnv) {
    SettingsCard {
        Text(stringResource(R.string.restricted_title), style = TitleStyle.copy(color = LocalPanelColors.current.content), modifier = Modifier.padding(start = 18.dp, top = 12.dp, end = 18.dp))
        Note(stringResource(R.string.restricted_text))
        ActionRow(stringResource(R.string.setup_open_app_info), stringResource(R.string.restricted_after)) {
            p.vm.markAppInfoOpened()
            p.actions.openIntent(p.vm.appDetailsIntent())
        }
    }
}
