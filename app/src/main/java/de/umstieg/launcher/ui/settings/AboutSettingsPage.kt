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
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import de.umstieg.launcher.R
import de.umstieg.launcher.ui.theme.LocalPanelColors

// ---------- Über ----------

@Composable
fun AboutPage(p: PageEnv, versionName: String, licenses: () -> List<Pair<String, String>>) {
    val c = LocalPanelColors.current
    var shown by remember { mutableStateOf<String?>(null) }
    val texts = remember { licenses() }
    SubpageHeader(stringResource(R.string.settings_section_about), p.back)
    SettingsCard {
        Column(Modifier.fillMaxWidth().padding(18.dp)) {
            Text(stringResource(R.string.app_name), style = TitleStyle.copy(color = c.content))
            Text(stringResource(R.string.about_version, versionName), style = SummaryStyle.copy(color = c.secondary))
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.about_text), style = SummaryStyle.copy(color = c.content))
        }
    }
    SettingsCard { ActionRow(stringResource(R.string.setup_restart), stringResource(R.string.setup_restart_summary)) { p.actions.restartSetup() } }
    SettingsCard {
        Text(stringResource(R.string.about_licenses), style = TitleStyle.copy(color = c.content), modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp))
        Note(stringResource(R.string.about_licenses_summary))
        texts.forEach { (name, text) ->
            CardDivider()
            ActionRow(name) { shown = if (shown == name) null else name }
            if (shown == name) {
                Text(text, style = SummaryStyle.copy(color = c.secondary, fontSize = TextUnit(12f, TextUnitType.Sp)), modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp))
            }
        }
    }
}
