package de.umstieg.launcher.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.umstieg.launcher.R
import de.umstieg.launcher.ui.theme.LocalPanelColors
import de.umstieg.launcher.ui.theme.Tos

// ---------- Berechtigungen ----------

@Composable
fun PermissionsPage(p: PageEnv) {
    val extras by p.vm.extras.state.collectAsStateWithLifecycle()
    var tick by remember { mutableStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }
    val status = remember(tick) { p.vm.permissionStatus() }
    SubpageHeader(stringResource(R.string.settings_section_permissions), p.back)
    SettingsCard { Note(stringResource(R.string.perm_intro)) }
    if (extras.trusted) SettingsCard {
        PermissionRow(R.string.perm_listener_title, R.string.perm_listener_text, extras.listenerEnabled) {
            p.open(Section.EXTRAS)
        }
        CardDivider()
        PermissionRow(R.string.setting_system_gestures, R.string.setting_system_gestures_summary, extras.a11yEnabled) {
            p.open(Section.EXTRAS)
        }
    }
    SettingsCard {
        PermissionRow(R.string.perm_dnd_title, R.string.perm_dnd_text, status.policy) {
            p.actions.openIntent(android.content.Intent(android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        }
        CardDivider()
        PermissionRow(R.string.perm_write_settings_title, R.string.perm_write_settings_text, status.writeSettings) { p.actions.openIntent(p.vm.writeSettingsIntent()) }
        CardDivider()
        PermissionRow(R.string.perm_statusbar_title, R.string.perm_statusbar_text, true, null)
        CardDivider()
        PermissionRow(R.string.perm_network_title, R.string.perm_network_text, true, null)
        CardDivider()
        PermissionRow(R.string.perm_biometric_title, R.string.perm_biometric_text, true, null)
        CardDivider()
        PermissionRow(R.string.perm_delete_title, R.string.perm_delete_text, true, null)
        CardDivider()
        PermissionRow(R.string.perm_internet_title, R.string.perm_internet_text, true, null)
        CardDivider()
        PermissionRow(R.string.perm_install_title, R.string.perm_install_text, p.vm.canInstall()) { p.actions.openIntent(p.vm.allowInstallIntent()) }
    }
    SettingsCard { Note(stringResource(R.string.perm_internet_only_github)) }
}

@Composable
private fun PermissionRow(title: Int, text: Int, granted: Boolean, onClick: (() -> Unit)?) {
    val c = LocalPanelColors.current
    Column(
        Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier).padding(horizontal = 18.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(title), style = TitleStyle.copy(color = c.content), modifier = Modifier.weight(1f))
            Text(
                stringResource(if (onClick == null) R.string.perm_status_auto else if (granted) R.string.perm_status_granted else R.string.perm_status_missing),
                style = SummaryStyle.copy(color = if (granted) Tos.Accent else c.secondary),
            )
        }
        Text(stringResource(text), style = SummaryStyle.copy(color = c.secondary))
    }
}
