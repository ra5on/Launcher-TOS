package de.umstieg.launcher.ui.panels

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.umstieg.launcher.R
import de.umstieg.launcher.core.QsItem
import de.umstieg.launcher.core.QsSize
import de.umstieg.launcher.core.QsTile
import de.umstieg.launcher.data.MediaInfo
import de.umstieg.launcher.data.Requirement
import de.umstieg.launcher.data.SliderLevels
import de.umstieg.launcher.data.TileStatus
import de.umstieg.launcher.ui.home.HomeViewModel
import de.umstieg.launcher.ui.theme.Tos
import de.umstieg.launcher.ui.theme.glass
import kotlin.math.roundToInt

/** Ein Element in seiner Größe; Regler und Medien haben eigene Darstellungen. */
@Composable
internal fun QsItemView(item: QsItem, status: TileStatus, media: List<MediaInfo>, levels: SliderLevels, vm: HomeViewModel, act: (QsTile) -> Unit, need: (Requirement) -> Unit) {
    val sys = vm.system
    when (item.tile) {
        QsTile.BRIGHTNESS -> {
            val context = LocalContext.current
            fun permissionOrFailure() {
                if (!sys.canWriteSettings()) need(Requirement.WRITE_SETTINGS) else sys.unavailable()
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.weight(1f)) {
                    SliderPill(if (levels.writable) tileIcon(item.tile) else R.drawable.ic_lucide_lock,
                        tileName(item.tile), levels.brightness, levels.writable && !levels.automatic,
                        compact = item.size == QsSize.M,
                        note = if (levels.automatic) stringResource(R.string.qs_automatic) else null,
                        onLocked = {
                            if (!levels.writable) need(Requirement.WRITE_SETTINGS)
                            else sys.settingsIntent(item.tile)?.let { if (!sys.start(context, it)) sys.unavailable() }
                        },
                    ) { if (!sys.sliders.setBrightness(it)) permissionOrFailure() }
                }
                val desc = stringResource(R.string.qs_auto_brightness)
                Box(Modifier.size(48.dp).clip(CircleShape)
                    .background(if (levels.automatic) Tos.Accent else Tos.GlassControl)
                    .toggleable(levels.automatic, role = Role.Switch) {
                        if (!sys.sliders.setAutomatic(it)) permissionOrFailure()
                    }.semantics { contentDescription = desc }, contentAlignment = Alignment.Center) {
                    Text("A", style = Label.copy(color = if (levels.automatic) Tos.AccentInk else Tos.Content))
                }
            }
        }
        QsTile.VOLUME -> SliderPill(tileIcon(item.tile), tileName(item.tile), levels.volume, !levels.fixed,
            compact = item.size == QsSize.M, steps = (levels.steps - 1).coerceAtLeast(0),
            note = if (levels.fixed) stringResource(R.string.qs_fixed) else null,
        ) { if (!sys.sliders.setVolume(it)) sys.unavailable() }
        QsTile.MEDIA -> MediaCards(media, item.size == QsSize.L, vm) { act(QsTile.MEDIA) }
        else -> ToggleTile(item, status, act)
    }
}

@Composable
private fun ToggleTile(item: QsItem, status: TileStatus, act: (QsTile) -> Unit) {
    val name = tileName(item.tile)
    val active = status.active == true
    val detail = detailText(status)
    val bg = if (active) Tos.Accent else Tos.GlassControl
    val fg = if (active) Tos.AccentInk else Tos.Content
    val isSwitch = status.active != null && item.tile in listOf(QsTile.FLASHLIGHT, QsTile.ROTATION, QsTile.DND) &&
        status.detail != TileStatus.Detail.SYSTEM
    val action = (if (isSwitch) Modifier.toggleable(active, role = Role.Switch) { act(item.tile) }
        else Modifier.clickable(role = Role.Button) { act(item.tile) })
        .semantics(mergeDescendants = true) {
            contentDescription = name
            if (detail != null) stateDescription = detail
        }
    if (item.size == QsSize.S) {
        // Kompakt: 64-dp-Kachel, kleine Beschriftung darunter.
        Column(Modifier.width(72.dp).then(action), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(64.dp).clip(RoundedCornerShape(20.dp)).background(bg).border(1.dp, Tos.GlassLine, RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center,
            ) { Icon(painterResource(tileIcon(item.tile)), null, tint = fg, modifier = Modifier.size(22.dp)) }
            Spacer(Modifier.height(5.dp))
            FitText(name, Label.copy(color = Tos.Content, fontSize = 11.sp), 11)
            if (detail != null) FitText(detail, Small.copy(color = Tos.Muted, fontSize = 10.sp), 10)
        }
    } else {
        Row(
            Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(18.dp)).background(bg)
                .border(1.dp, Tos.GlassLine, RoundedCornerShape(18.dp))
                .then(action)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(tileIcon(item.tile)), null, tint = fg, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                FitText(name, Label.copy(color = fg, textAlign = TextAlign.Start, fontSize = 13.sp), 13)
                if (detail != null) Text(detail, style = Small.copy(color = fg, textAlign = TextAlign.Start, fontSize = 11.sp), maxLines = 1)
            }
            Icon(painterResource(R.drawable.ic_lucide_chevron_right), null, tint = fg.copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
        }
    }
}

/**
 * Flacher Regler (48 dp, Helligkeit, Lautstärke): dezente Füllung mit schmalem Knopf an der Kante.
 * Symbol, Name und Prozent bleiben immer lesbar (nie vom Füllbereich oder Knopf überdeckt).
 */
@Composable
internal fun SliderPill(
    icon: Int, name: String, level: Float?, enabled: Boolean, steps: Int = 0,
    compact: Boolean = false, note: String? = null, onLocked: (() -> Unit)? = null, onChange: (Float) -> Unit,
) {
    val value = level ?: 0f
    val interactive = enabled && level != null
    val change by rememberUpdatedState(onChange)
    val shape = RoundedCornerShape(16.dp)
    val ink = Tos.Content
    val fill = Tos.GlassStrong
    val display = note ?: if (level == null) stringResource(R.string.qs_unknown) else "${(value * 100).roundToInt()} %"
    val input = if (!interactive) Modifier
        .clickable(enabled = onLocked != null, role = Role.Button) { onLocked?.invoke() }
    else Modifier
        .pointerInput(Unit) {
            detectTapGestures { change((it.x / size.width).coerceIn(0f, 1f)) }
        }
        .pointerInput(Unit) {
            detectHorizontalDragGestures { event, _ ->
                event.consume()
                change((event.position.x / size.width).coerceIn(0f, 1f))
            }
        }
        .semantics {
            progressBarRangeInfo = ProgressBarRangeInfo(value, 0f..1f, steps)
            setProgress { change(it.coerceIn(0f, 1f)); true }
        }
    Row(
        Modifier.fillMaxWidth().height(48.dp).clip(shape).glass(shape, Tos.GlassControl, Tos.GlassLine)
            .then(input).semantics(mergeDescendants = true) { contentDescription = name; stateDescription = display }
            .drawBehind {
                if (interactive) {
                    val x = size.width * value
                    drawRect(fill, size = androidx.compose.ui.geometry.Size(x, size.height))
                    // Keep the thumb below both text columns, including at 90–100%.
                    val inset = minOf(14.dp.toPx(), size.width / 2)
                    drawCircle(ink, 2.5.dp.toPx(), androidx.compose.ui.geometry.Offset(
                        x.coerceIn(inset, size.width - inset), size.height - 6.dp.toPx()))
                }
            }.padding(horizontal = if (compact) 6.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), null, tint = if (interactive) ink else Tos.Muted, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        if (!compact) Text(name, style = Label.copy(color = ink, fontSize = 13.sp, textAlign = TextAlign.Start),
            modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (compact) Box(Modifier.weight(1f)) { FitText(display, Label.copy(color = Tos.Secondary), 12) }
        else Text(display, style = Label.copy(color = Tos.Secondary, fontSize = 12.sp), maxLines = 1)
    }
}

/**
 * Beschriftung ohne Abschneiden: mehrere Wörter dürfen auf zwei Zeilen umbrechen, sonst wird die
 * Schrift schrittweise verkleinert, bis der Text passt.
 */
@Composable
private fun FitText(text: String, style: TextStyle, maxSp: Int) {
    BasicText(
        text = text,
        style = style,
        maxLines = if (text.contains(' ')) 2 else 1,
        softWrap = text.contains(' '),
        autoSize = TextAutoSize.StepBased(minFontSize = 6.sp, maxFontSize = maxSp.sp, stepSize = 0.5.sp),
        modifier = Modifier.fillMaxWidth(),
    )
}
