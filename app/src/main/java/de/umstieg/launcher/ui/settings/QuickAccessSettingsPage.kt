package de.umstieg.launcher.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import de.umstieg.launcher.R
import de.umstieg.launcher.core.QsLayout

// ---------- Schnellzugriff ----------

@Composable
fun QuickPage(p: PageEnv) {
    SubpageHeader(stringResource(R.string.settings_section_quick), p.back)
    SettingsCard {
        Note(stringResource(R.string.quick_info))
        Note(stringResource(R.string.qs_system_hint))
    }
    SettingsCard {
        ActionRow(stringResource(R.string.perm_dnd_title), stringResource(R.string.perm_dnd_text)) {
            p.actions.openIntent(android.content.Intent(android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        }
        CardDivider()
        ActionRow(stringResource(R.string.perm_write_settings_title), stringResource(R.string.perm_write_settings_text)) {
            p.actions.openIntent(p.vm.writeSettingsIntent())
        }
    }
    SettingsCard {
        ActionRow(stringResource(R.string.quick_reset)) { p.vm.updateData { it.copy(quickSettings = QsLayout.DEFAULT) } }
    }
}
