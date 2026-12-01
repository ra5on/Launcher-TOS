package de.umstieg.launcher.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.umstieg.launcher.R
import de.umstieg.launcher.core.AppItem
import de.umstieg.launcher.core.FolderBackground
import de.umstieg.launcher.core.FolderItem
import de.umstieg.launcher.core.Slot
import de.umstieg.launcher.ui.theme.Inter
import de.umstieg.launcher.ui.theme.LocalPanelColors
import de.umstieg.launcher.ui.theme.Tos
import de.umstieg.launcher.ui.theme.glass
import kotlin.math.ceil

/**
 * Geöffneter Ordner als Glas-Panel: Name (antippen zum Umbenennen), Anzahl, Raster der Apps (scrollt
 * bei vielen Apps). Ziehen innerhalb sortiert um, Herausziehen schließt das Panel.
 */
@Composable
fun FolderOverlay(folder: FolderItem, env: GridEnv, onGeometry: (Rect, GridGeometry) -> Unit) {
    val c = LocalPanelColors.current
    val density = LocalDensity.current
    val settings = env.settings
    val vm = env.vm
    val columns = settings.folderColumns
    val rows = ceil(folder.apps.size / columns.toFloat()).toInt().coerceAtLeast(1)
    val ink = if (c.dark) Tos.Ink else c.content
    var panelBounds by remember { mutableStateOf(Rect.Zero) }
    val maxPanel = (LocalConfiguration.current.screenHeightDp * 0.62f).dp
    val zoom = de.umstieg.launcher.ui.drawer.rememberZoomFrom(vm.folderOrigin)
    fun close() = zoom.close { vm.openFolder(null) }
    val bg = when (settings.folderBackground) {
        FolderBackground.GLASS -> if (c.dark) Color(0xD91B2738) else Color(0xF5F7FAFC)
        FolderBackground.SOLID -> if (c.dark) Color(0xF2182233) else Color(0xFAF2F4F7)
    }

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = zoom.progress() }
            .background(c.scrim)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { close() }
            .windowInsetsPadding(WindowInsets.systemBars),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Column(
                zoom.modifier
                    .padding(horizontal = 24.dp)
                    .fillMaxWidth()
                    .onGloballyPositioned { panelBounds = it.boundsInRoot() }
                    .glass(Tos.PanelShape, bg, c.glassLine)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .padding(horizontal = 18.dp, vertical = 22.dp),
            ) {
                FolderTitle(folder, ink, c.secondary, vm, onClose = { close() })
                Spacer(Modifier.height(18.dp))
                BoxWithConstraints(Modifier.fillMaxWidth().heightIn(max = maxPanel).verticalScroll(rememberScrollState())) {
                    val cellW = maxWidth / columns
                    val labelSpace = if (settings.labelsFolder) (labelHeight(settings.fontScale).value * density.fontScale * settings.labelLines).dp + 6.dp else 0.dp
                    val iconSize = iconDp(settings.iconSize, cellW * 0.78f)
                    val cellH = iconSize + labelSpace + 18.dp
                    val style = iconStyle(vm.icons, settings, env.shape, iconSize, c.dark)
                    val iconPx = with(density) { iconSize.toPx() }
                    val dy = with(density) { -(labelSpace.toPx() / 2f) }
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(cellH * rows)
                            .onGloballyPositioned { coords -> onGeometry(panelBounds, GridGeometry(coords.boundsInRoot(), columns, rows, dy, iconPx)) },
                    ) {
                        folder.apps.forEachIndexed { index, appKey ->
                            key(appKey.id) {
                                Box(
                                    Modifier.offset(cellW * (index % columns), cellH * (index / columns)).size(cellW, cellH),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    ItemCell(
                                        item = AppItem(appKey), slot = Slot.InFolder(folder.folderId, index), env = env,
                                        style = style, showLabel = settings.labelsFolder, highlighted = false, labelColor = ink,
                                        onLaunchOverride = { app, bounds ->
                                            vm.openFolder(null)
                                            env.onLaunch(app, bounds)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderTitle(folder: FolderItem, ink: Color, secondary: Color, vm: HomeViewModel, onClose: () -> Unit) {
    var editing by remember(folder.folderId) { mutableStateOf(false) }
    var receivedFocus by remember(folder.folderId) { mutableStateOf(false) }
    var text by remember(folder.folderId) { mutableStateOf(folder.name) }
    val focus = remember { FocusRequester() }
    val renameLabel = stringResource(R.string.folder_rename)
    val closeLabel = stringResource(R.string.folder_close)
    val titleStyle = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 30.sp, color = ink)
    fun commit() {
        if (editing) {
            editing = false
            vm.renameFolder(folder.folderId, text)
        }
    }
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (editing) {
            BasicTextField(
                value = text,
                onValueChange = { text = it.take(40) },
                singleLine = true,
                textStyle = titleStyle,
                cursorBrush = SolidColor(Tos.Accent),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { commit() }),
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focus)
                    .onFocusChanged {
                        if (it.isFocused) receivedFocus = true
                        else if (receivedFocus) commit()
                    },
            )
            LaunchedEffect(Unit) { focus.requestFocus() }
        } else {
            Row(
                Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable(onClickLabel = renameLabel, role = Role.Button) {
                        text = folder.name
                        receivedFocus = false
                        editing = true
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(folder.name, style = titleStyle, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.semantics { heading() })
                    Text(folderCountText(folder.apps.size), style = TextStyle(fontFamily = Inter, fontSize = 13.sp, color = secondary))
                }
                Spacer(Modifier.width(10.dp))
                Icon(painterResource(R.drawable.ic_lucide_pencil), null, tint = secondary, modifier = Modifier.size(18.dp))
            }
        }
        Box(
            Modifier.size(48.dp)
                .glass(Tos.PillShape, LocalPanelColors.current.chip, LocalPanelColors.current.glassLine)
                .clickable(onClickLabel = closeLabel, role = Role.Button) { commit(); onClose() }
                .semantics { contentDescription = closeLabel },
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.ic_lucide_x), null, tint = ink, modifier = Modifier.size(18.dp))
        }
    }
}
