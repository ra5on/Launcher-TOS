package de.umstieg.launcher.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.umstieg.launcher.R
import de.umstieg.launcher.core.DotsMode
import de.umstieg.launcher.core.HomeLayout
import de.umstieg.launcher.core.IndicatorStyle
import de.umstieg.launcher.core.PageTransition
import de.umstieg.launcher.ui.drawer.DrawerPage
import de.umstieg.launcher.ui.theme.Inter
import de.umstieg.launcher.ui.theme.LocalTosStyle
import de.umstieg.launcher.ui.theme.Tos
import kotlin.math.abs
import kotlinx.coroutines.delay

@Composable
internal fun HomePager(
    env: GridEnv, map: PageMap, pagerState: PagerState, actions: HomeActions,
    preview: HomeLayout, bottomDp: Dp,
    wrap: NestedScrollConnection,
    onBounds: (Rect) -> Unit, onMetrics: (Float, Float) -> Unit,
) {
    val d = env.d
    val vm = env.vm
    val s = env.settings
    val drag = env.drag
    val apps = env.apps
    val shape = env.shape
    val tosStyle = LocalTosStyle.current
    HorizontalPager(
        state = pagerState,
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(wrap)
            .onGloballyPositioned { onBounds(it.boundsInRoot()) },
        userScrollEnabled = !drag.active,
        beyondViewportPageCount = 1,
        key = { it },
    ) { index ->
        Box(Modifier.fillMaxSize().pageTransition(pagerState, index, if (tosStyle.reduceMotion) PageTransition.SLIDE else s.pageTransition)) {
            val home = map.homeIndex(index)
            when {
                home != null -> Box(Modifier.padding(bottom = bottomDp)) {
                    PageGrid(home, if (drag.active) preview else d.layout, env) { dy, px -> onMetrics(dy, px) }
                }
                index == map.drawerIndex -> DrawerPage(vm, d, apps, shape, actions)
                else -> WidgetPage(vm, d, actions)
            }
        }
    }
}

@Composable
internal fun HomeIndicator(env: GridEnv, map: PageMap, pagerState: PagerState, folderOpen: Boolean) {
    val editMode = env.editMode
    val vm = env.vm
    val s = env.settings
    val drag = env.drag
    val tosStyle = LocalTosStyle.current
    // Feste Höhe, damit Raster und Pager beim Bearbeiten/Ziehen nicht springen; der Hinweis liegt darüber.
    Box(Modifier.fillMaxWidth().height(INDICATOR_AREA), contentAlignment = Alignment.Center) {
        // Punkte beim Blättern und beim Bearbeiten. Wenn sie ausgeblendet sind,
        // bleibt die Suche als sichtbare Aktion an derselben Stelle erreichbar.
        var recentlyScrolled by remember { mutableStateOf(false) }
        LaunchedEffect(pagerState.isScrollInProgress) {
            if (pagerState.isScrollInProgress) {
                recentlyScrolled = true
            } else {
                delay(1_500)
                recentlyScrolled = false
            }
        }
        val dotsShown = editMode || when (s.dotsMode) {
            DotsMode.ALWAYS -> true
            DotsMode.SCROLL -> recentlyScrolled
            DotsMode.OFF -> false
        }
        val dotsAlpha by animateFloatAsState(
            if (dotsShown && s.indicator != IndicatorStyle.NONE) 1f else 0f,
            tween(if (tosStyle.reduceMotion) 0 else 260),
            label = "dots",
        )
        val maxDot = (map.homePages - 1).toFloat()
        val dotsTarget = dotsShown && s.indicator != IndicatorStyle.NONE
        if (!editMode && !dotsTarget && dotsAlpha == 0f) {
            HomeSearchControl(onClick = { vm.showOverlay(Overlay.SEARCH) })
        }
        if (dotsAlpha > 0f) {
            PageIndicator(
                style = s.indicator,
                pageCount = map.homePages,
                position = { ((pagerState.currentPage - map.firstHome) + pagerState.currentPageOffsetFraction).coerceIn(0f, maxDot) },
                hasNewPage = editMode,
                modifier = Modifier.graphicsLayer { alpha = dotsAlpha },
                onSearch = if (editMode || !dotsShown) null else ({ vm.showOverlay(Overlay.SEARCH) }),
            )
        }
        if (editMode && drag.active && !folderOpen) {
            Text(
                stringResource(R.string.edit_hint_edge),
                style = TextStyle(fontFamily = Inter, fontSize = 14.sp, color = Tos.Ink2, textAlign = TextAlign.Center),
                modifier = Modifier.align(Alignment.TopCenter).offset(y = (-26).dp).fillMaxWidth(),
            )
        }
    }
}

private fun Modifier.pageTransition(state: PagerState, page: Int, transition: PageTransition): Modifier = graphicsLayer {
    if (transition == PageTransition.SLIDE) return@graphicsLayer
    val offset = (state.currentPage - page) + state.currentPageOffsetFraction
    if (abs(offset) >= 1f) return@graphicsLayer
    when (transition) {
        PageTransition.FADE -> {
            translationX = offset * size.width
            alpha = 1f - abs(offset)
        }
        PageTransition.STACK -> if (offset > 0f) {
            translationX = offset * size.width
            val sc = 1f - 0.12f * offset
            scaleX = sc
            scaleY = sc
            alpha = 1f - offset
        }
        PageTransition.CUBE -> {
            cameraDistance = 12f * density
            transformOrigin = TransformOrigin(if (offset < 0f) 0f else 1f, 0.5f)
            rotationY = -offset * 70f
        }
        PageTransition.SLIDE -> Unit
    }
}

private val INDICATOR_AREA = 76.dp
