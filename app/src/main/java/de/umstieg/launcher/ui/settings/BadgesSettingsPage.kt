package de.umstieg.launcher.ui.settings

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import de.umstieg.launcher.R
import de.umstieg.launcher.core.BadgeColor
import de.umstieg.launcher.core.BadgeStyle
import de.umstieg.launcher.data.NotificationCenter
import de.umstieg.launcher.ui.theme.LocalPanelColors

// ---------- Benachrichtigungen & Badges ----------

@Composable
fun BadgesPage(p: PageEnv) {
    val s = p.s
    val context = LocalContext.current
    var granted by remember { mutableStateOf(NotificationCenter.isPermissionGranted(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { granted = NotificationCenter.isPermissionGranted(context) }
    SubpageHeader(stringResource(R.string.settings_section_badges), p.back)
    if (p.vm.showRestrictedHelp(granted)) RestrictedSettingsCard(p)
    SettingsCard {
        Text(stringResource(R.string.listener_title), style = TitleStyle.copy(color = LocalPanelColors.current.content), modifier = Modifier.padding(start = 18.dp, top = 12.dp, end = 18.dp))
        Note(stringResource(R.string.listener_text))
        ActionRow(
            stringResource(if (granted) R.string.listener_granted else R.string.listener_allow),
            value = stringResource(if (granted) R.string.perm_status_granted else R.string.perm_status_missing),
        ) {
            p.actions.openIntent(p.vm.listenerAccessIntent())
        }
    }
    SettingsCard {
        SwitchRow(stringResource(R.string.setting_badges), stringResource(R.string.setting_badges_summary), s.badgesEnabled) { v -> p.set { it.copy(badgesEnabled = v) } }
        CardDivider()
        SegmentedRow(stringResource(R.string.setting_badge_style), listOf(BadgeStyle.NUMBER to stringResource(R.string.badge_number), BadgeStyle.DOT to stringResource(R.string.badge_dot)), s.badgeStyle) { v -> p.set { it.copy(badgeStyle = v) } }
        CardDivider()
        SegmentedRow(
            stringResource(R.string.setting_badge_color),
            listOf(BadgeColor.RED to stringResource(R.string.badge_red), BadgeColor.ACCENT to stringResource(R.string.badge_accent), BadgeColor.ICON to stringResource(R.string.legacy_bg_dominant)),
            s.badgeColor,
        ) { v -> p.set { it.copy(badgeColor = v) } }
        CardDivider()
        SwitchRow(stringResource(R.string.setting_own_notifications), stringResource(R.string.setting_own_notifications_summary), s.ownNotificationList) { v -> p.set { it.copy(ownNotificationList = v) } }
        CardDivider()
        SwitchRow(stringResource(R.string.setting_group_notifications), checked = s.groupNotifications) { v -> p.set { it.copy(groupNotifications = v) } }
    }
    SettingsCard {
        Text(stringResource(R.string.badges_per_app), style = TitleStyle.copy(color = LocalPanelColors.current.content), modifier = Modifier.padding(start = 18.dp, top = 12.dp))
        p.apps.distinctBy { it.key.packageName }.sortedBy { it.label.lowercase() }.forEach { app ->
            SwitchRow(app.label, checked = app.key.packageName !in p.d.badgeDisabled) { on -> p.vm.setBadgeDisabled(app.key.packageName, !on) }
        }
    }
    ResetSection {
        p.set {
            it.copy(
                badgesEnabled = Defaults.badgesEnabled, badgeStyle = Defaults.badgeStyle, badgeColor = Defaults.badgeColor,
                ownNotificationList = Defaults.ownNotificationList, groupNotifications = Defaults.groupNotifications,
            )
        }
    }
}
