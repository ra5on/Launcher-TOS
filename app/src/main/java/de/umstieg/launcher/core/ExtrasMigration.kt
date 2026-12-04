package de.umstieg.launcher.core

import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.SetSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/** Gelöschte Einrichtungsschritte dürfen alte Layouts und Sicherungen nicht unlesbar machen. */
object SetupDeclinedSerializer : KSerializer<Set<SetupStep>> {
    private val names = SetSerializer(String.serializer())
    override val descriptor = names.descriptor
    override fun serialize(encoder: Encoder, value: Set<SetupStep>) =
        names.serialize(encoder, value.map { it.name }.toSet())

    override fun deserialize(decoder: Decoder): Set<SetupStep> {
        val saved = names.deserialize(decoder)
        return SetupStep.entries.filterTo(mutableSetOf()) { it.name in saved }
    }
}

object ExtrasMigration {
    private const val FIRST_SPLIT_VERSION = 150

    /** Zahlen, Medienkacheln und „überall“ waren bereits Standard und allein kein Nutzungsbeleg. */
    fun needsExtrasHint(data: LauncherData, listenerAttempted: Boolean, legacyListenerEnabled: Boolean): Boolean {
        if (data.lastSeenVersionCode >= FIRST_SPLIT_VERSION) return false
        val s = data.settings
        val defaults = LauncherSettings()
        val customizedBadges = s.badgesEnabled && (s.badgeColor != defaults.badgeColor ||
            s.badgeStyle != defaults.badgeStyle || data.badgeDisabled.isNotEmpty())
        val customizedMedia = data.quickSettings.pages.any { page ->
            val original = QsLayout.DEFAULT.pages.firstOrNull { it.id == page.id }
            page.items.any { it.tile == QsTile.MEDIA && it !in original?.items.orEmpty() }
        }
        return listenerAttempted || legacyListenerEnabled || s.systemGestures || customizedBadges || customizedMedia ||
            s.gestures.values.any { it.action == GestureAction.LOCK_SCREEN }
    }

    fun apply(data: LauncherData, current: Int, listenerAttempted: Boolean, legacyListenerEnabled: Boolean): LauncherData {
        if (data.lastSeenVersionCode >= current) return data
        val hint = needsExtrasHint(data, listenerAttempted, legacyListenerEnabled)
        // Bei abgeschlossener Einrichtung nicht zusätzlich für den neuen optionalen Schritt werben.
        val skipSetup = data.lastSeenVersionCode < FIRST_SPLIT_VERSION && data.onboardingDone
        return data.copy(
            lastSeenVersionCode = current,
            extrasMigrationHint = data.extrasMigrationHint || hint,
            setupDeclined = if (skipSetup) data.setupDeclined + SetupStep.EXTRAS else data.setupDeclined,
        )
    }
}
