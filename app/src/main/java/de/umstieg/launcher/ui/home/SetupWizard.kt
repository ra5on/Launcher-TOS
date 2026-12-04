package de.umstieg.launcher.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.umstieg.launcher.R
import de.umstieg.launcher.core.Gesture
import de.umstieg.launcher.core.GestureClassifier
import de.umstieg.launcher.core.LauncherData
import de.umstieg.launcher.core.SetupFacts
import de.umstieg.launcher.core.SetupLogic
import de.umstieg.launcher.core.SetupStep
import de.umstieg.launcher.data.PermissionHelp
import de.umstieg.launcher.ui.settings.actionName
import de.umstieg.launcher.ui.theme.Inter
import de.umstieg.launcher.ui.theme.Tos
import de.umstieg.launcher.ui.theme.glass

/** Liest den aktuellen Zustand aller Einrichtungs-Schritte vom Gerät. */
fun setupFacts(vm: HomeViewModel, d: LauncherData, isDefault: Boolean, extrasInstalled: Boolean) = SetupFacts(
    isDefault = isDefault,
    dnd = vm.system.hasPolicyAccess(),
    writeSettings = vm.system.canWriteSettings(),
    // Ohne automatische Updates braucht es „Unbekannte Apps installieren“ nicht.
    canInstall = vm.controller.updater.canInstall() || (d.updateChoiceMade && !d.settings.autoUpdateCheck),
    updateChoiceMade = d.updateChoiceMade,
    gesturesSeen = d.gesturesSeen,
    extras = extrasInstalled,
)

/** Einrichtung beim ersten Start. Erledigte Schritte werden übersprungen. */
@Composable
fun SetupWizard(vm: HomeViewModel, d: LauncherData, isDefault: Boolean, actions: HomeActions, onClose: () -> Unit) {
    val context = LocalContext.current
    val help = vm.controller.permissions
    var tick by remember { mutableIntStateOf(0) }
    // Fortschritt prozessweit merken: Android startet die Activity neu, wenn Launcher TOS Standard wird.
    var index by remember { mutableIntStateOf(vm.controller.setupIndex) }
    androidx.compose.runtime.SideEffect { vm.controller.setupIndex = index }
    val extras by vm.extras.state.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }
    val facts = remember(tick, d, isDefault, extras.trusted) { setupFacts(vm, d, isDefault, extras.trusted) }
    val step = SetupLogic.next(index, facts, d.setupDeclined, includeWelcome = index == 0)

    fun finish() {
        vm.controller.setupIndex = 0
        vm.controller.updateData { it.copy(onboardingDone = true) }
        onClose()
    }
    fun later() {
        if (step == null) return finish()
        index = step.ordinal + 1
        if (SetupLogic.next(index, facts, d.setupDeclined, includeWelcome = false) == null) finish()
    }
    if (step == null) {
        finish()
        return
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0F16))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            .windowInsetsPadding(WindowInsets.systemBars)
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Dots(SetupStep.entries.size, step.ordinal)
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                when (step) {
                    SetupStep.WELCOME -> StepBody(R.drawable.ic_launcher_foreground, R.string.setup_welcome_title, R.string.setup_welcome_text, bigIcon = true)
                    SetupStep.DEFAULT_HOME -> StepBody(R.drawable.ic_lucide_house, R.string.setup_default_title, R.string.setup_default_text)
                    SetupStep.DND -> StepBody(R.drawable.ic_lucide_moon, R.string.setup_dnd_title, R.string.setup_dnd_text)
                    SetupStep.WRITE_SETTINGS -> StepBody(R.drawable.ic_lucide_sun, R.string.setup_write_title, R.string.setup_write_text)
                    SetupStep.UPDATES -> StepBody(R.drawable.ic_lucide_download, R.string.setup_updates_title, R.string.setup_updates_text)
                    SetupStep.INSTALL_UNKNOWN -> StepBody(R.drawable.ic_lucide_shield, R.string.setup_install_title, R.string.setup_install_text)
                    SetupStep.EXTRAS -> StepBody(R.drawable.ic_lucide_sparkles, R.string.settings_section_extras, R.string.setup_extras_text)
                    SetupStep.GESTURES -> GestureSketch(d)
                }
            }
            val primary = when (step) {
                SetupStep.WELCOME -> R.string.setup_start
                SetupStep.DEFAULT_HOME -> R.string.setup_default_action
                SetupStep.DND, SetupStep.WRITE_SETTINGS, SetupStep.INSTALL_UNKNOWN -> R.string.setup_allow
                SetupStep.EXTRAS -> R.string.extras_activate
                SetupStep.UPDATES -> R.string.setup_updates_yes
                SetupStep.GESTURES -> R.string.intro_done
            }
            BigButton(stringResource(primary)) {
                when (step) {
                    SetupStep.WELCOME -> index = 1
                    SetupStep.DEFAULT_HOME -> actions.requestDefault()
                    SetupStep.DND -> {
                        help.markAttempt(PermissionHelp.Kind.DND)
                        vm.system.start(context, vm.system.policyAccessIntent())
                    }
                    SetupStep.WRITE_SETTINGS -> vm.system.start(context, vm.system.writeSettingsIntent())
                    SetupStep.EXTRAS -> {
                        later()
                        actions.openSettings("EXTRAS")
                    }
                    SetupStep.UPDATES -> vm.controller.updateData { it.copy(updateChoiceMade = true, settings = it.settings.copy(autoUpdateCheck = true)) }
                    SetupStep.INSTALL_UNKNOWN -> vm.system.start(context, vm.controller.updater.allowInstallIntent())
                    SetupStep.GESTURES -> {
                        vm.controller.setupIndex = 0
                        vm.controller.updateData { it.copy(gesturesSeen = true, onboardingDone = true) }
                        onClose()
                    }
                }
            }
            if (step == SetupStep.UPDATES) {
                TextLink(stringResource(R.string.setup_updates_no)) {
                    vm.controller.updateData { it.copy(updateChoiceMade = true, settings = it.settings.copy(autoUpdateCheck = false)) }
                }
            } else if (step != SetupStep.WELCOME && step != SetupStep.GESTURES) {
                TextLink(stringResource(R.string.setup_later)) {
                    if (step == SetupStep.EXTRAS) vm.controller.updateData { it.copy(setupDeclined = it.setupDeclined + step) }
                    later()
                }
            } else if (step == SetupStep.WELCOME) {
                TextLink(stringResource(R.string.setup_skip_all)) { finish() }
            }
        }
    }
}

@Composable
private fun Dots(count: Int, current: Int) {
    val desc = stringResource(R.string.intro_step, current + 1, count)
    Row(Modifier.padding(vertical = 12.dp).semantics { contentDescription = desc }, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(count) { i ->
            Box(Modifier.size(width = if (i == current) 22.dp else 8.dp, height = 8.dp).background(if (i <= current) Tos.Accent else Tos.Ink3, CircleShape))
        }
    }
}

@Composable
private fun StepBody(icon: Int, title: Int, text: Int, bigIcon: Boolean = false) {
    Box(
        Modifier.size(if (bigIcon) 112.dp else 88.dp).background(if (bigIcon) Color(0xFF14243A) else Tos.Accent, RoundedCornerShape(28.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), null, tint = if (bigIcon) Color.Unspecified else Tos.AccentInk, modifier = Modifier.size(if (bigIcon) 112.dp else 44.dp))
    }
    Spacer(Modifier.height(28.dp))
    Text(
        stringResource(title),
        style = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 28.sp, color = Tos.Ink, textAlign = TextAlign.Center),
        modifier = Modifier.semantics { heading() },
    )
    Spacer(Modifier.height(12.dp))
    Text(
        stringResource(text),
        style = TextStyle(fontFamily = Inter, fontSize = 18.sp, lineHeight = 25.sp, color = Tos.Ink2, textAlign = TextAlign.Center),
    )
}

@Composable
private fun BigButton(text: String, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().defaultMinSize(minHeight = 60.dp).clip(Tos.PillShape).background(Tos.Accent)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 20.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 19.sp, color = Tos.AccentInk, textAlign = TextAlign.Center))
    }
}

@Composable
private fun TextLink(text: String, onClick: () -> Unit) {
    Text(
        text,
        style = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = Tos.Ink2),
        modifier = Modifier.padding(top = 8.dp).defaultMinSize(minHeight = 48.dp).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
    )
}

/** Abschluss: die drei Gesten an einer Skizze (Statusleiste = Android, darunter Launcher TOS). */
@Composable
private fun GestureSketch(d: LauncherData) {
    val s = d.settings
    Text(
        stringResource(R.string.setup_gestures_title),
        style = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 28.sp, color = Tos.Ink, textAlign = TextAlign.Center),
        modifier = Modifier.semantics { heading() },
    )
    Spacer(Modifier.height(16.dp))
    val small = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = Tos.Ink, textAlign = TextAlign.Center, hyphens = androidx.compose.ui.text.style.Hyphens.Auto, lineBreak = androidx.compose.ui.text.style.LineBreak.Paragraph)
    Box(
        Modifier.fillMaxWidth(0.72f).aspectRatio(0.5f).clip(RoundedCornerShape(32.dp)).glass(RoundedCornerShape(32.dp), Color(0xFF14243A), Tos.GlassLine),
    ) {
        Column(Modifier.fillMaxSize()) {
            // Statusleiste: gehört Android.
            Box(Modifier.fillMaxWidth().height(36.dp).background(Color.White.copy(alpha = 0.10f)), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.setup_gestures_statusbar), style = small.copy(color = Tos.Ink2))
            }
            // Randzone darunter: Launcher TOS.
            Row(Modifier.fillMaxWidth().weight(s.edgeHeightPercent.toFloat().coerceAtLeast(10f))) {
                val zones = if (s.edgeSplit) listOf(Gesture.EDGE_LEFT, Gesture.EDGE_CENTER, Gesture.EDGE_RIGHT) else listOf(Gesture.EDGE)
                zones.forEachIndexed { i, g ->
                    Box(
                        Modifier.weight(1f).fillMaxHeight().padding(4.dp).background(Tos.Accent.copy(alpha = if (i % 2 == 0) 0.30f else 0.20f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("↓\n" + actionName(GestureClassifier.binding(s, g).action), style = small.copy(fontSize = 12.sp), modifier = Modifier.padding(horizontal = 4.dp))
                    }
                }
            }
            Box(Modifier.fillMaxWidth().weight(100f - s.edgeHeightPercent), contentAlignment = Alignment.Center) {
                Text("↓\n" + actionName(GestureClassifier.binding(s, Gesture.SWIPE_DOWN).action), style = small.copy(fontSize = 15.sp))
            }
        }
    }
    Spacer(Modifier.height(16.dp))
    Text(
        stringResource(R.string.setup_gestures_text),
        style = TextStyle(fontFamily = Inter, fontSize = 16.sp, lineHeight = 22.sp, color = Tos.Ink2, textAlign = TextAlign.Center),
    )
}

/** Kleine, wegwischbare Karte auf dem Homescreen: „Einrichtung fortsetzen (n offen)“. */
@Composable
fun SetupCard(open: Int, onOpen: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .windowInsetsPadding(WindowInsets.systemBars)
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .fillMaxWidth()
            .glass(Tos.CardShape, Tos.IntroCard, Tos.GlassLine)
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(start = 16.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_lucide_sparkles), null, tint = Tos.Accent, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Text(
            stringResource(R.string.setup_card, open),
            style = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = Tos.Ink),
            modifier = Modifier.weight(1f),
        )
        Box(Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onDismiss), contentAlignment = Alignment.Center) {
            Icon(painterResource(R.drawable.ic_lucide_x), stringResource(R.string.setup_card_dismiss), tint = Tos.Ink2)
        }
    }
}

/** Erscheint nach dem Umzug nur bis zur ersten Antwort. */
@Composable
fun ExtrasMigrationCard(onOpen: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.windowInsetsPadding(WindowInsets.systemBars)
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .fillMaxWidth()
            .glass(Tos.CardShape, Tos.IntroCard, Tos.GlassLine)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.extras_migration_hint), style = TextStyle(fontFamily = Inter, fontSize = 16.sp, color = Tos.Ink))
        Spacer(Modifier.height(12.dp))
        BigButton(stringResource(R.string.extras_activate), onOpen)
        TextLink(stringResource(R.string.setup_later), onDismiss)
    }
}

/** Kleine Karte „Update verfügbar“. */
@Composable
fun UpdateCard(version: String, onOpen: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .windowInsetsPadding(WindowInsets.systemBars)
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .fillMaxWidth()
            .glass(Tos.CardShape, Tos.IntroCard, Tos.GlassLine)
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(start = 16.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_lucide_download), null, tint = Tos.Accent, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Text(
            stringResource(R.string.update_card, version),
            style = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = Tos.Ink),
            modifier = Modifier.weight(1f),
        )
        Box(Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onDismiss), contentAlignment = Alignment.Center) {
            Icon(painterResource(R.drawable.ic_lucide_x), stringResource(R.string.setup_card_dismiss), tint = Tos.Ink2)
        }
    }
}

