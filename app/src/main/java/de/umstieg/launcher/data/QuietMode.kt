package de.umstieg.launcher.data

import android.app.AutomaticZenRule
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.service.notification.Condition
import android.util.Log
import androidx.annotation.RequiresApi
import de.umstieg.launcher.MainActivity
import de.umstieg.launcher.R

enum class QuietAction { CHANGED, SYSTEM, PERMISSION, FAILED }

class QuietMode(private val ctx: Context) {
    private val manager = ctx.getSystemService(NotificationManager::class.java)
    private val uri = Condition.newId(ctx).appendPath("quiet").build()
    private val globalOn get() = manager.currentInterruptionFilter > NotificationManager.INTERRUPTION_FILTER_ALL

    @RequiresApi(35)
    private fun activeRule() = manager.automaticZenRules.entries.firstOrNull {
        it.value.isEnabled && manager.getAutomaticZenRuleState(it.key) == Condition.STATE_TRUE
    }

    fun status(): TileStatus {
        if (Build.VERSION.SDK_INT >= 35 && manager.isNotificationPolicyAccessGranted && activeRule() != null)
            return TileStatus(true, TileStatus.Detail.LAUNCHER)
        return when {
            !globalOn -> TileStatus(false, TileStatus.Detail.OFF)
            Build.VERSION.SDK_INT >= 35 -> TileStatus(true, TileStatus.Detail.SYSTEM)
            else -> TileStatus(true, TileStatus.Detail.ON)
        }
    }

    fun toggle(): QuietAction = runCatching {
        when {
            !manager.isNotificationPolicyAccessGranted ->
                if (Build.VERSION.SDK_INT >= 35 && globalOn) QuietAction.SYSTEM else QuietAction.PERMISSION
            Build.VERSION.SDK_INT >= 35 -> toggleRule()
            else -> {
                manager.setInterruptionFilter(if (globalOn) NotificationManager.INTERRUPTION_FILTER_ALL
                    else NotificationManager.INTERRUPTION_FILTER_PRIORITY)
                QuietAction.CHANGED
            }
        }
    }.onFailure { Log.w("TosQuiet", "Mode change rejected", it) }.getOrDefault(QuietAction.FAILED)

    @RequiresApi(35)
    private fun toggleRule(): QuietAction {
        val active = activeRule()
        if (active != null && active.value.conditionId != uri) {
            // Earlier versions created an implicit rule. ALL deactivates only that rule on API 35+.
            manager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
            return QuietAction.CHANGED
        }
        if (active == null && globalOn) return QuietAction.SYSTEM
        val existing = active ?: manager.automaticZenRules.entries.firstOrNull { it.value.conditionId == uri }
        if (existing?.value?.isEnabled == false) return QuietAction.SYSTEM
        val name = ctx.getString(R.string.app_name)
        val id = existing?.key ?: manager.addAutomaticZenRule(
            AutomaticZenRule.Builder(name, uri)
                .setConfigurationActivity(ComponentName(ctx, MainActivity::class.java))
                .setIconResId(R.drawable.ic_lucide_moon)
                .setManualInvocationAllowed(true)
                .setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
                .setEnabled(true).build(),
        ) ?: return QuietAction.FAILED
        val state = if (active == null) Condition.STATE_TRUE else Condition.STATE_FALSE
        manager.setAutomaticZenRuleState(id, Condition(uri, name, state, Condition.SOURCE_USER_ACTION))
        return QuietAction.CHANGED
    }
}
