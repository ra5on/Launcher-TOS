package de.umstieg.launcher.ui.panels

import android.content.Intent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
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
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.umstieg.launcher.R
import de.umstieg.launcher.core.QsLayout
import de.umstieg.launcher.core.QsOps
import de.umstieg.launcher.core.QsPage
import de.umstieg.launcher.core.QsTile
import de.umstieg.launcher.data.QuietAction
import de.umstieg.launcher.data.Requirement
import de.umstieg.launcher.data.TileStatus
import de.umstieg.launcher.ui.home.HomeViewModel
import de.umstieg.launcher.ui.home.MinusBadge
import de.umstieg.launcher.ui.theme.Inter
import de.umstieg.launcher.ui.theme.Tos
import de.umstieg.launcher.ui.theme.glass
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

internal val Label = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, textAlign = TextAlign.Center)
internal val Small = TextStyle(fontFamily = Inter, fontSize = 13.sp, textAlign = TextAlign.Center)

@Composable
fun tileName(t: QsTile): String = stringResource(
    when (t) {
        QsTile.WIFI -> R.string.qs_wifi
        QsTile.BLUETOOTH -> R.string.qs_bluetooth
        QsTile.MOBILE_DATA -> R.string.qs_mobile
        QsTile.AIRPLANE -> R.string.qs_airplane
        QsTile.HOTSPOT -> R.string.qs_hotspot
        QsTile.NFC -> R.string.qs_nfc
        QsTile.LOCATION -> R.string.qs_location
        QsTile.MEDIA -> R.string.qs_media
        QsTile.BRIGHTNESS -> R.string.qs_brightness
        QsTile.VOLUME -> R.string.qs_volume
        QsTile.FLASHLIGHT -> R.string.qs_flashlight
        QsTile.DND -> R.string.qs_dnd
        QsTile.ROTATION -> R.string.qs_rotation
        QsTile.BATTERY_SAVER -> R.string.qs_battery_saver
        QsTile.CALCULATOR -> R.string.qs_calculator
        QsTile.CAMERA -> R.string.qs_camera
        QsTile.ALARM -> R.string.qs_alarm
        QsTile.QR -> R.string.qs_qr
        QsTile.SYSTEM_PANEL -> R.string.qs_system
    },
)

fun tileIcon(t: QsTile): Int = when (t) {
    QsTile.WIFI -> R.drawable.ic_lucide_wifi
    QsTile.BLUETOOTH -> R.drawable.ic_lucide_bluetooth
    QsTile.MOBILE_DATA -> R.drawable.ic_lucide_signal_high
    QsTile.AIRPLANE -> R.drawable.ic_lucide_plane
    QsTile.HOTSPOT -> R.drawable.ic_lucide_radio_tower
    QsTile.NFC -> R.drawable.ic_lucide_nfc
    QsTile.LOCATION -> R.drawable.ic_lucide_map_pin
    QsTile.MEDIA -> R.drawable.ic_lucide_music
    QsTile.BRIGHTNESS -> R.drawable.ic_lucide_sun
    QsTile.VOLUME -> R.drawable.ic_lucide_volume_2
    QsTile.FLASHLIGHT -> R.drawable.ic_lucide_flashlight
    QsTile.DND -> R.drawable.ic_lucide_moon
    QsTile.ROTATION -> R.drawable.ic_lucide_rotate_ccw
    QsTile.BATTERY_SAVER -> R.drawable.ic_lucide_battery_charging
    QsTile.CALCULATOR -> R.drawable.ic_lucide_calculator
    QsTile.CAMERA -> R.drawable.ic_lucide_camera
    QsTile.ALARM -> R.drawable.ic_lucide_alarm_clock
    QsTile.QR -> R.drawable.ic_lucide_scan_qr_code
    QsTile.SYSTEM_PANEL -> R.drawable.ic_lucide_sliders_horizontal
}

@Composable
private fun pageName(p: QsPage, showMedia: Boolean): String = p.name.ifBlank {
    stringResource(
        when (p.id) {
            "control" -> R.string.qs_page_control
            "connections" -> R.string.qs_page_connections
            "media" -> if (showMedia) R.string.qs_page_media else R.string.qs_volume
            else -> R.string.qs_page_new
        },
    )
}

@Composable
internal fun detailText(s: TileStatus): String? = when (s.detail) {
    TileStatus.Detail.CONNECTED -> stringResource(R.string.qs_connected)
    TileStatus.Detail.DISCONNECTED -> stringResource(R.string.qs_disconnected)
    TileStatus.Detail.ON -> stringResource(R.string.on)
    TileStatus.Detail.OFF -> stringResource(R.string.off)
    TileStatus.Detail.SYSTEM -> stringResource(R.string.qs_dnd_system)
    TileStatus.Detail.LAUNCHER -> stringResource(R.string.qs_dnd_launcher)
    TileStatus.Detail.WIFI_IDLE -> stringResource(R.string.qs_wifi_idle)
    TileStatus.Detail.AVAILABLE -> stringResource(R.string.qs_available)
    TileStatus.Detail.UNAVAILABLE -> stringResource(R.string.qs_unavailable)
    TileStatus.Detail.UNKNOWN -> stringResource(R.string.qs_unknown)
    else -> null
}

/** Schnellzugriff (Wisch von oben rechts): Seiten als Tabs, Elemente in den Größen S/M/L, bearbeitbar. */
@Composable
fun QuickSettingsPanel(vm: HomeViewModel, layout: QsLayout) {
    val context = LocalContext.current
    val extras by vm.extras.state.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf(false) }
    var managePages by remember { mutableStateOf(false) }
    var addItem by remember { mutableStateOf(false) }
    var needs by remember(extras.ready) { mutableStateOf<Requirement?>(null) }
    var tick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }
    // Seiten liegen untereinander und werden senkrecht geblättert; die letzte (leere) Seite fügt eine neue hinzu.
    val pager = androidx.compose.foundation.pager.rememberPagerState { layout.pages.size + 1 }
    val pageIndex = pager.currentPage.coerceIn(0, layout.pages.lastIndex)
    val page = layout.pages.getOrElse(pageIndex) { layout.pages.first() }
    var selected by remember(page.id, extras.ready) { mutableStateOf<Int?>(null) }
    val scope = rememberCoroutineScope()
    val sys = vm.system
    val media by vm.media.sessions.collectAsStateWithLifecycle()
    val torch by sys.torch.collectAsStateWithLifecycle()

    val levels by sys.sliders.changes.collectAsStateWithLifecycle(initialValue = remember { sys.sliders.read() })
    val states by remember(page, tick, torch) {
        sys.changes.map { page.items.associate { it.tile to sys.status(it.tile) } }
            .flowOn(Dispatchers.IO)
    }.collectAsStateWithLifecycle(initialValue = emptyMap())
    val hints = remember { context.getSharedPreferences("hints", android.content.Context.MODE_PRIVATE) }

    fun act(tile: QsTile) {
        val done = when (tile) {
            QsTile.FLASHLIGHT -> sys.setTorch(!torch)
            QsTile.DND -> when (sys.quiet.toggle()) {
                QuietAction.PERMISSION -> { needs = Requirement.NOTIFICATION_POLICY; true }
                QuietAction.SYSTEM -> {
                    sys.unavailable(R.string.qs_dnd_external)
                    sys.start(context, sys.settingsIntent(tile)!!) ||
                        sys.start(context, Intent(android.provider.Settings.ACTION_SOUND_SETTINGS))
                }
                QuietAction.FAILED -> { sys.unavailable(); false }
                QuietAction.CHANGED -> true
            }
            QsTile.ROTATION -> if (!sys.canWriteSettings()) { needs = Requirement.WRITE_SETTINGS; true } else sys.setRotationLock(sys.status(tile).active != true)
            QsTile.SYSTEM_PANEL -> sys.expandStatusBar(true)
            QsTile.MEDIA -> if (extras.ready && !extras.listenerEnabled) { needs = Requirement.NOTIFICATION_LISTENER; true } else false
            else -> false
        }
        if (!done) {
            if (sys.requirement(tile) == Requirement.SYSTEM_ONLY && tile != QsTile.SYSTEM_PANEL &&
                !hints.getBoolean("system", false)) {
                sys.unavailable(R.string.qs_system_hint)
                hints.edit { putBoolean("system", true) }
            }
            if (sys.settingsIntent(tile)?.let { sys.start(context, it) } != true)
                sys.unavailable(if (tile == QsTile.FLASHLIGHT) R.string.qs_torch_failed else R.string.qs_failed)
        }
        tick++
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Tos.Panel)
            .windowInsetsPadding(WindowInsets.systemBars)
            .padding(horizontal = 16.dp),
    ) {
        if (editing) {
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.qs_edit_title, pageName(page, extras.ready)), style = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Tos.Content), modifier = Modifier.semantics { heading() })
                    Text(stringResource(R.string.qs_edit_hint), style = TextStyle(fontFamily = Inter, fontSize = 13.sp, color = Tos.Secondary))
                }
                PillButton(stringResource(R.string.qs_pages), accent = false) { managePages = true }
            }
        } else {
            // Klein und ruhig: Seitenname links, Stift rechts. Keine Tabs.
            Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.qs_header, pageName(page, extras.ready)),
                    style = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = Tos.Secondary),
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                Box(
                    Modifier.size(36.dp).clip(CircleShape).background(Tos.GlassControl).clickable(role = Role.Button) { editing = true },
                    contentAlignment = Alignment.Center,
                ) { Icon(painterResource(R.drawable.ic_lucide_pencil), stringResource(R.string.qs_edit), tint = Tos.Content, modifier = Modifier.size(16.dp)) }
            }
        }

        val view = LocalView.current
        Box(
            Modifier.weight(1f).fillMaxWidth()
                // Langes Drücken irgendwo auf der Seite startet das Bearbeiten (wie der Stift).
                .pointerInput(editing) {
                    if (editing) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        val ended = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                            while (true) {
                                val ev = awaitPointerEvent(PointerEventPass.Initial)
                                val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                                if (!c.pressed || (c.position - down.position).getDistance() > viewConfiguration.touchSlop) break
                            }
                            true
                        }
                        if (ended == null) {
                            view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                            editing = true
                            // Restliche Geste verbrauchen, damit die Kachel beim Loslassen nicht zusätzlich auslöst.
                            while (true) {
                                val ev = awaitPointerEvent(PointerEventPass.Initial)
                                ev.changes.forEach { it.consume() }
                                if (ev.changes.none { it.pressed }) break
                            }
                        }
                    }
                },
        ) {
            VerticalPager(
                state = pager,
                modifier = Modifier.fillMaxSize().padding(end = 40.dp),
                userScrollEnabled = !editing,
                key = { it },
            ) { pi ->
                val pg = layout.pages.getOrNull(pi)
                if (pg == null) {
                    // Leere Seite am Ende: neue Seite anlegen.
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Row(
                            Modifier.fillMaxWidth().height(96.dp).glass(RoundedCornerShape(22.dp), Tos.Glass, Tos.GlassLine)
                                .clickable(role = Role.Button) {
                                    vm.controller.updateQuickSettings { QsOps.addPage(it, UUID.randomUUID().toString(), "") }
                                    editing = true
                                },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(painterResource(R.drawable.ic_lucide_plus), null, tint = Tos.Secondary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.qs_add_page), style = Label.copy(color = Tos.Secondary))
                        }
                    }
                    return@VerticalPager
                }
                // Kein inneres Scrollen: senkrechte Wische gehören dem Seiten-Pager.
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    var index = 0
                    // Zum Bearbeiten die Indizes im gespeicherten Layout beibehalten.
                    val visible = QsOps.visibleIndices(pg, extras.ready)
                    QsOps.packRows(visible.map { pg.items[it] }).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                            row.forEach { item ->
                                val i = visible[index++]
                                Box(Modifier.weight(item.size.units.toFloat()), contentAlignment = Alignment.TopCenter) {
                                    val status = states[item.tile] ?: TileStatus(null)
                                    QsItemView(item, status, media, levels, vm, ::act) { needs = it }
                                    if (editing && pg.id == page.id) {
                                        Box(
                                            Modifier.matchParentSize()
                                                .border(2.dp, if (selected == i) Tos.Accent else Color.Transparent, RoundedCornerShape(20.dp))
                                                .pointerInput(i, pg.id, extras.ready) { detectTapGestures { selected = if (selected == i) null else i } },
                                        )
                                        MinusBadge(stringResource(R.string.qs_remove, tileName(item.tile)), false, onClick = {
                                            vm.controller.updateQuickSettings { QsOps.removeItem(it, pg.id, i) }
                                            selected = null
                                        }, Modifier.offset((-10).dp, (-10).dp))
                                    }
                                }
                            }
                            val used = row.sumOf { it.size.units }
                            if (used < QsOps.ROW_UNITS) Spacer(Modifier.weight((QsOps.ROW_UNITS - used).toFloat()))
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                    Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                }
            }
            // Punkte rechts: eine pro Seite, dazu „+“; antippen springt zur Seite.
            Column(
                Modifier.align(Alignment.CenterEnd).offset(x = 12.dp).width(48.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(7.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                for (i in 0..layout.pages.size) {
                    val on = i == pager.currentPage
                    val desc = if (i < layout.pages.size) pageName(layout.pages[i], extras.ready) else stringResource(R.string.qs_add_page)
                    Box(
                        Modifier.size(48.dp).semantics { contentDescription = desc }
                            .clickable(role = Role.Tab, onClickLabel = desc) { scope.launch { pager.animateScrollToPage(i) } },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (i < layout.pages.size) {
                            val h by animateDpAsState(if (on) 18.dp else 6.dp, label = "qsDot")
                            Box(Modifier.size(width = 6.dp, height = h).clip(Tos.PillShape).background(if (on) Tos.Content else Tos.Muted))
                        } else {
                            Icon(painterResource(R.drawable.ic_lucide_plus), desc, tint = if (on) Tos.Content else Tos.Muted, modifier = Modifier.size(10.dp))
                        }
                    }
                }
            }
        }

        if (editing) {
            selected?.let { i ->
                val item = page.items.getOrNull(i)
                if (item != null) {
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 10.dp).glass(Tos.PillShape, Tos.GlassControl, Tos.GlassLine).padding(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(stringResource(R.string.qs_size), style = Label.copy(color = Tos.Secondary), modifier = Modifier.padding(horizontal = 10.dp))
                        QsOps.allowedSizes(item.tile).forEach { sz ->
                            val on = sz == item.size
                            Box(
                                Modifier.size(48.dp).clip(CircleShape).background(if (on) Tos.Accent else Color.Transparent)
                                    .clickable(role = Role.RadioButton) { vm.controller.updateQuickSettings { QsOps.setSize(it, page.id, i, sz) } },
                                contentAlignment = Alignment.Center,
                            ) { Text(sz.name, style = Label.copy(color = if (on) Tos.AccentInk else Tos.Content)) }
                        }
                        Spacer(Modifier.weight(1f))
                        fun move(delta: Int) {
                            val visible = QsOps.visibleIndices(page, extras.ready)
                            val target = visible.getOrNull(visible.indexOf(i) + delta) ?: return
                            vm.controller.updateQuickSettings { QsOps.moveItem(it, page.id, i, target) }
                            selected = target
                        }
                        IconAction(R.drawable.ic_lucide_chevron_left, stringResource(R.string.qs_move_back)) { move(-1) }
                        IconAction(R.drawable.ic_lucide_chevron_right, stringResource(R.string.qs_move_forward)) { move(1) }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                PillButton("+ " + stringResource(R.string.qs_add_item), accent = false) { addItem = true }
                Spacer(Modifier.weight(1f))
                PillButton(stringResource(R.string.edit_done), accent = true) {
                    editing = false
                    selected = null
                }
            }
        }
    }

    if (addItem) {
        AlertDialog(
            onDismissRequest = { addItem = false },
            title = { Text(stringResource(R.string.qs_add_item)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    QsOps.available(layout, page.id, extras.ready).forEach { t ->
                        Row(
                            Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).clickable {
                                vm.controller.updateQuickSettings { QsOps.addItem(it, page.id, t) }
                                addItem = false
                            },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(painterResource(tileIcon(t)), null)
                            Spacer(Modifier.width(12.dp))
                            Text(tileName(t))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { addItem = false }) { Text(stringResource(R.string.close)) } },
        )
    }
    if (managePages) PagesDialog(vm, layout) { managePages = false }
    needs?.let { r -> PermissionDialog(r, vm) { needs = null } }
}

@Composable
internal fun IconAction(icon: Int, description: String, small: Boolean = false, onClick: () -> Unit) {
    Box(Modifier.size(if (small) 40.dp else 48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), description, tint = Tos.Content, modifier = Modifier.size(if (small) 17.dp else 24.dp))
    }
}

/** Seiten verwalten: umbenennen, sortieren, löschen, hinzufügen. */
@Composable
private fun PagesDialog(vm: HomeViewModel, layout: QsLayout, onClose: () -> Unit) {
    val extras by vm.extras.state.collectAsStateWithLifecycle()
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.qs_pages)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                layout.pages.forEachIndexed { i, p ->
                    var name by remember(p.id) { mutableStateOf(p.name) }
                    val fallback = pageName(p, extras.ready)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BasicTextField(
                            value = name.ifEmpty { "" },
                            onValueChange = {
                                name = it.take(24)
                                vm.controller.updateQuickSettings { l -> QsOps.renamePage(l, p.id, name) }
                            },
                            singleLine = true,
                            cursorBrush = SolidColor(Tos.Accent),
                            decorationBox = { inner -> Box { if (name.isEmpty()) Text(fallback, color = Color.Gray); inner() } },
                            modifier = Modifier.weight(1f).padding(8.dp),
                        )
                        TextButton(onClick = { vm.controller.updateQuickSettings { QsOps.movePage(it, i, i - 1) } }) { Text("↑") }
                        TextButton(onClick = { vm.controller.updateQuickSettings { QsOps.movePage(it, i, i + 1) } }) { Text("↓") }
                        if (layout.pages.size > 1) {
                            TextButton(onClick = { vm.controller.updateQuickSettings { QsOps.removePage(it, p.id) } }) {
                                Text(stringResource(R.string.qs_page_delete), color = Tos.Danger)
                            }
                        }
                    }
                }
                TextButton(onClick = { vm.controller.updateQuickSettings { QsOps.addPage(it, UUID.randomUUID().toString(), "") } }) {
                    Text("+ " + stringResource(R.string.qs_page_add))
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.edit_done)) } },
    )
}

/** Erklärt eine fehlende Berechtigung und führt zur Systemseite. */
@Composable
fun PermissionDialog(r: Requirement, vm: HomeViewModel, onClose: () -> Unit) {
    val context = LocalContext.current
    val (title, text, intent) = when (r) {
        Requirement.WRITE_SETTINGS -> Triple(R.string.perm_write_settings_title, R.string.perm_write_settings_text, vm.system.writeSettingsIntent())
        Requirement.NOTIFICATION_POLICY -> Triple(R.string.perm_dnd_title, R.string.perm_dnd_text, vm.system.policyAccessIntent())
        else -> Triple(R.string.listener_title, R.string.listener_text, vm.system.listenerSettingsIntent())
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(title)) },
        text = { Text(stringResource(text)) },
        confirmButton = {
            TextButton(onClick = {
                if (r == Requirement.WRITE_SETTINGS || r == Requirement.NOTIFICATION_POLICY) vm.system.start(context, Intent(intent)) else vm.requestListenerAccess(context)
                onClose()
            }) { Text(stringResource(R.string.perm_open_settings)) }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.cancel)) } },
    )
}
