package de.umstieg.launcher.ui.drawer

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.umstieg.launcher.R
import de.umstieg.launcher.core.AppCategory
import de.umstieg.launcher.core.AppKey
import de.umstieg.launcher.core.AppMeta
import de.umstieg.launcher.core.BadgeCounter
import de.umstieg.launcher.core.Categories
import de.umstieg.launcher.core.DrawerView
import de.umstieg.launcher.core.LauncherData
import de.umstieg.launcher.core.iconOptions
import de.umstieg.launcher.data.AppInfo
import de.umstieg.launcher.ui.home.BadgeLook
import de.umstieg.launcher.ui.home.CountBadge
import de.umstieg.launcher.ui.home.HomeActions
import de.umstieg.launcher.ui.home.HomeViewModel
import de.umstieg.launcher.ui.home.LabelLook
import de.umstieg.launcher.ui.home.Overlay
import de.umstieg.launcher.ui.home.labelTextStyle
import de.umstieg.launcher.ui.icons.AppIconImage
import de.umstieg.launcher.ui.icons.SuperellipseShape
import de.umstieg.launcher.ui.theme.Inter
import de.umstieg.launcher.ui.theme.LocalPanelColors
import de.umstieg.launcher.ui.theme.Tos
import de.umstieg.launcher.ui.theme.glass

/** App-Übersicht (letzte Seite rechts): Kategorien, A–Z oder Raster; oben ein Suchfeld. */
@Composable
fun DrawerPage(vm: HomeViewModel, d: LauncherData, apps: Map<AppKey, AppInfo>, shape: SuperellipseShape, actions: HomeActions) {
    val list = remember(apps, d.hiddenApps) { visibleApps(d, apps) }
    val view = d.settings.drawerView
    Column(Modifier.fillMaxSize().wallpaperScrim().padding(horizontal = 16.dp)) {
        LibraryHeader(list.size, view) { next -> vm.controller.updateSettings { it.copy(drawerView = next) } }
        FakeSearchField { vm.showOverlay(Overlay.SEARCH) }
        Spacer(Modifier.height(14.dp))
        when (view) {
            DrawerView.TILES -> TileGrid(vm, d, list, shape)
            DrawerView.CATEGORIES -> CategoryList(vm, d, list, shape)
            DrawerView.AZ -> AzList(vm, d, list, shape, Modifier.weight(1f), prefix = {})
            DrawerView.GRID -> AppGrid(vm, d, list, shape)
        }
    }
}

private fun libraryViewName(view: DrawerView): Int = when (view) {
    DrawerView.TILES -> R.string.drawer_view_tiles
    DrawerView.CATEGORIES -> R.string.drawer_view_categories
    DrawerView.AZ -> R.string.drawer_view_az
    DrawerView.GRID -> R.string.drawer_view_grid
}

@Composable
private fun LibraryHeader(total: Int, view: DrawerView, onView: (DrawerView) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val switchLabel = stringResource(R.string.drawer_switch_view)
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 10.dp)
            .glass(Tos.CardShape, Tos.GlassHeader, Tos.GlassLine)
            .padding(start = 16.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.drawer_title),
                style = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 26.sp, color = Tos.Content),
                modifier = Modifier.semantics { heading() },
            )
            Text(
                pluralStringResource(R.plurals.app_count, total, total),
                style = TextStyle(fontFamily = Inter, fontSize = 13.sp, color = Tos.Secondary),
            )
        }
        Box {
            Row(
                Modifier.heightIn(min = 48.dp)
                    .clip(Tos.PillShape)
                    .glass(Tos.PillShape, Tos.GlassControl, Tos.GlassLine)
                    .clickable(onClickLabel = switchLabel, role = Role.Button) { expanded = true }
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(libraryViewName(view)),
                    style = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = Tos.Content),
                )
                Icon(painterResource(R.drawable.ic_lucide_chevron_down), null, tint = Tos.Content, modifier = Modifier.size(16.dp))
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                DrawerView.entries.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(stringResource(libraryViewName(option))) },
                        modifier = Modifier.semantics { selected = option == view },
                        onClick = {
                            expanded = false
                            if (view != option) onView(option)
                        },
                    )
                }
            }
        }
    }
}

/** Abdunkelung hinter Seiten auf hellem Hintergrund, damit Titel und Texte lesbar bleiben. */
@Composable
fun Modifier.wallpaperScrim(): Modifier {
    return background(Tos.Panel)
}

@Composable
private fun FakeSearchField(onClick: () -> Unit) {
    val label = stringResource(R.string.drawer_search_hint)
    Row(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .glass(Tos.PillShape, Tos.Glass, Tos.GlassLine)
            .clickable(onClickLabel = label, role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_lucide_search), null, tint = Tos.Secondary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, style = TextStyle(fontFamily = Inter, fontSize = 17.sp, color = Tos.Secondary))
    }
}

private fun launchFrom(vm: HomeViewModel, app: AppInfo, query: String?, launch: ((AppInfo, Rect) -> Unit)?) {
    vm.controller.recordSearch(query, app.key)
    if (launch != null) {
        launch(app, Rect.Zero)
    } else {
        vm.launch(app, null, null)
    }
}

/** Icon mit Beschriftung und Badge; lange drücken öffnet das App-Menü. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun AppTile(vm: HomeViewModel, d: LauncherData, app: AppInfo, shape: SuperellipseShape, size: Dp, onLaunch: () -> Unit) {
    val badges by vm.badges.collectAsStateWithLifecycle()
    val count = if (d.settings.badgesEnabled) BadgeCounter.forApp(badges, app.key, d.badgeDisabled) else 0
    val menu = stringResource(R.string.app_menu_open)
    Column(
        Modifier
            .combinedClickable(role = Role.Button, onLongClickLabel = menu, onLongClick = { vm.showMenu(app) }, onClick = onLaunch)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            AppIconImage(vm.icons, app, d.settings.iconOptions(LocalPanelColors.current.dark), shape, size, shadow = d.settings.iconShadow)
            CountBadge(count, BadgeLook(d.settings.badgesEnabled, d.settings.badgeStyle, d.settings.badgeColor), vm.icons.colorOf(app)?.let { Color(it) }, Modifier.align(Alignment.TopEnd))
        }
        Spacer(Modifier.height(6.dp))
        Text(
            app.label,
            style = labelTextStyle(LabelLook(d.settings.fontScale, d.settings.labelWeight, 1, d.settings.labelShadow, d.settings.labelColor), Tos.Content),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(size * 1.4f),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryList(vm: HomeViewModel, d: LauncherData, list: List<AppInfo>, shape: SuperellipseShape) {
    val groups = remember(list, d.categoryOverrides) {
        val byKey = list.associateBy { it.key }
        Categories.group(list.map { AppMeta(it.key, it.label, d.categoryOverrides[it.key.packageName] ?: it.category, it.firstInstallTime) }).map { (cat, metas) ->
            cat to metas.mapNotNull { byKey[it.key] }
        }
    }
    val expanded = remember { mutableStateMapOf<AppCategory, Boolean>() }
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        groups.forEach { (cat, apps) ->
            item(key = cat.name) {
                val open = expanded[cat] == true
                Column(Modifier.fillMaxWidth().glass(RoundedCornerShape(28.dp), Tos.Glass, Tos.GlassLine).padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(34.dp).background(Tos.GlassStrong, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                            Icon(painterResource(categoryIcon(cat)), null, tint = Tos.Content, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(categoryName(cat), style = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, color = Tos.Content))
                        Spacer(Modifier.width(8.dp))
                        Text("${apps.size}", style = TextStyle(fontFamily = Inter, fontSize = 15.sp, color = Tos.Secondary), modifier = Modifier.weight(1f))
                        if (apps.size > 5) {
                            Text(
                                stringResource(if (open) R.string.drawer_less else R.string.drawer_all),
                                style = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = Tos.Accent),
                                modifier = Modifier.clickable(role = Role.Button) { expanded[cat] = !open }.padding(8.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, maxItemsInEachRow = 5) {
                        (if (open) apps else apps.take(5)).forEach { app ->
                            AppTile(vm, d, app, shape, 52.dp) { launchFrom(vm, app, null, null) }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun AppGrid(vm: HomeViewModel, d: LauncherData, list: List<AppInfo>, shape: SuperellipseShape) {
    LazyVerticalGrid(GridCells.Adaptive(84.dp), Modifier.fillMaxSize()) {
        items(list, key = { it.key.id }) { app -> AppTile(vm, d, app, shape, 54.dp) { launchFrom(vm, app, null, null) } }
    }
}

/** A–Z-Liste mit Buchstaben-Leiste; [prefix] fügt oben eigene Einträge ein (z. B. Suchtreffer). */
@Composable
fun AzList(
    vm: HomeViewModel,
    d: LauncherData,
    list: List<AppInfo>,
    shape: SuperellipseShape,
    modifier: Modifier = Modifier,
    query: String? = null,
    launch: ((AppInfo, Rect) -> Unit)? = null,
    prefixCount: Int = 0,
    onRailJump: () -> Unit = {},
    prefix: LazyListScope.() -> Unit,
) {
    val state = rememberLazyListState()
    // Neue Treffer werden vor der A–Z-Liste eingefügt; die LazyColumn hält sonst den bisher obersten
    // Eintrag fest und die Treffer lägen unsichtbar darüber. Deshalb bei jeder Eingabe nach oben.
    LaunchedEffect(query) { state.scrollToItem(0) }
    val groups = remember(list) { list.groupBy { Categories.indexLetter(it.label) }.toSortedMap(compareBy { if (it == '#') '~' else it }) }
    val headerIndex = remember(groups, prefixCount) {
        var i = prefixCount
        groups.mapValues { (_, apps) -> i.also { i += 1 + apps.size } }
    }
    Row(modifier.fillMaxWidth()) {
        LazyColumn(Modifier.weight(1f).fillMaxSize(), state = state) {
            prefix()
            groups.forEach { (letter, apps) ->
                item(key = "h$letter") {
                    Text(
                        letter.toString(),
                        style = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Tos.Content),
                        modifier = Modifier.padding(start = 6.dp, top = 14.dp, bottom = 6.dp).semantics { heading() },
                    )
                }
                apps.forEach { app ->
                    item(key = "a" + app.key.id) {
                        AppRow(
                            app, vm.icons, d, shape, AnnotatedString(app.label), null, Tos.Content, Tos.Secondary,
                            onClick = { launchFrom(vm, app, query, launch) },
                            onLongClick = { vm.showMenu(app) },
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(80.dp)) }
        }
        LetterRail(groups.keys.toList(), state, { headerIndex[it] }, onJump = onRailJump)
    }
}
