package de.umstieg.launcher.ui.settings

import android.content.Intent
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import de.umstieg.launcher.R
import de.umstieg.launcher.ui.theme.Tos

// ---------- Sichern ----------

@Composable
fun BackupPage(p: PageEnv) {
    val backup = p.vm.weeklyBackup
    val folder by backup.folder.collectAsStateWithLifecycle()
    val choose = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) result.data?.data?.let { backup.configure(it) }
    }
    var confirm by remember { mutableStateOf(false) }
    SubpageHeader(stringResource(R.string.settings_section_backup), p.back)
    SettingsCard {
        ActionRow(stringResource(R.string.backup_export), stringResource(R.string.backup_export_summary), onClick = p.actions.export)
        CardDivider()
        ActionRow(stringResource(R.string.backup_import), stringResource(R.string.backup_import_summary), onClick = p.actions.import)
    }
    SettingsCard {
        SwitchRow(stringResource(R.string.backup_weekly), stringResource(R.string.backup_weekly_summary),
            folder != null) { enabled ->
            if (enabled) choose.launch(Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).putExtra(Intent.EXTRA_LOCAL_ONLY, true))
            else backup.configure(null)
        }
        folder?.let { Note(android.provider.DocumentsContract.getTreeDocumentId(it)) }
    }
    SettingsCard { ActionRow(stringResource(R.string.backup_reset), stringResource(R.string.backup_reset_summary), color = Tos.Danger) { confirm = true } }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text(stringResource(R.string.backup_reset_confirm_title)) },
            text = { Text(stringResource(R.string.backup_reset_confirm_text)) },
            confirmButton = {
                TextButton(onClick = {
                    confirm = false
                    p.vm.resetLayout()
                }) { Text(stringResource(R.string.backup_reset_confirm), color = Tos.Danger) }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
