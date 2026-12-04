package de.umstieg.launcher.ui.panels

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.umstieg.launcher.R
import de.umstieg.launcher.core.playbackPosition
import de.umstieg.launcher.data.MediaInfo
import de.umstieg.launcher.ui.home.HomeViewModel
import de.umstieg.launcher.ui.theme.Inter
import de.umstieg.launcher.ui.theme.Tos
import de.umstieg.launcher.ui.theme.glass
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** One card per current session. A stable token keeps selection across playback changes. */
@Composable
internal fun MediaCards(items: List<MediaInfo>, large: Boolean, vm: HomeViewModel, onNoAccess: () -> Unit) {
    if (items.size <= 1) {
        MediaCard(items.firstOrNull(), large, vm, onNoAccess)
        return
    }
    val pager = androidx.compose.foundation.pager.rememberPagerState { items.size }
    val scope = rememberCoroutineScope()
    Column {
        HorizontalPager(pager, key = { items[it].controller.sessionToken }) { i ->
            MediaCard(items[i], large, vm, onNoAccess)
        }
        val index = pager.currentPage.coerceAtMost(items.lastIndex)
        val desc = stringResource(R.string.qs_sessions, index + 1, items.size)
        Text("‹   $desc   ›", style = Small.copy(color = Tos.Secondary),
            modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) {
                scope.launch { pager.animateScrollToPage((index + 1) % items.size) }
            }.padding(vertical = 4.dp))
    }
}

@Composable
internal fun MediaCard(info: MediaInfo?, large: Boolean, vm: HomeViewModel, onNoAccess: () -> Unit) {
    val extras by vm.extras.state.collectAsStateWithLifecycle()
    if (!extras.ready) return
    val granted = extras.listenerEnabled && extras.listenerConnected
    val shape = RoundedCornerShape(18.dp)
    if (!granted || info == null) {
        Row(
            Modifier.fillMaxWidth().height(44.dp).glass(shape, Tos.Glass, Tos.GlassLine)
                .clickable(enabled = !granted) {
                    if (extras.listenerEnabled) vm.extras.refresh() else onNoAccess()
                }.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(R.drawable.ic_lucide_music), null, tint = Tos.Secondary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(
                stringResource(when {
                    !extras.listenerEnabled -> R.string.qs_media_no_access
                    !extras.listenerConnected -> R.string.extras_reconnect
                    else -> R.string.qs_media_none
                }),
                style = TextStyle(fontFamily = Inter, fontSize = 12.5.sp, color = Tos.Secondary),
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
            )
        }
        return
    }
    val art = remember(info.art) { info.art?.asImageBitmap() }
    androidx.compose.foundation.layout.BoxWithConstraints {
        val compact = maxWidth < 260.dp
        Column(Modifier.fillMaxWidth().glass(shape, Tos.Glass, Tos.GlassLine).padding(horizontal = 8.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (art != null) {
                    Image(art, null, contentScale = ContentScale.Crop, modifier = Modifier.size(40.dp).clip(RoundedCornerShape(11.dp)))
                } else {
                    Box(Modifier.size(40.dp).clip(RoundedCornerShape(11.dp)).background(Tos.GlassStrong), contentAlignment = Alignment.Center) {
                        Icon(painterResource(R.drawable.ic_lucide_music), null, tint = Tos.Secondary, modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(info.title, style = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = Tos.Content), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(listOf(info.artist, info.album).filter { it.isNotBlank() }.joinToString(" · "), style = TextStyle(fontFamily = Inter, fontSize = 11.sp, color = Tos.Secondary), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (!compact) MediaButtons(info, large, vm)
            }
            if (compact) Row(Modifier.fillMaxWidth(),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MediaButtons(info, large, vm)
            }
            if (large && info.durationMs > 0) {
                Spacer(Modifier.height(8.dp))
                val clock = remember(info) {
                    kotlinx.coroutines.flow.flow {
                        do {
                            emit(android.os.SystemClock.elapsedRealtime())
                            if (info.speed != 0f) delay(1000)
                        } while (info.speed != 0f)
                    }
                }
                val now by clock.collectAsStateWithLifecycle(initialValue = android.os.SystemClock.elapsedRealtime())
                val position = playbackPosition(info.positionMs, info.updatedAt, now, info.speed, info.durationMs)
                val fraction = position.toFloat() / info.durationMs
                val desc = stringResource(R.string.qs_seek)
                if (info.canSeek) {
                    var seek by remember(info.controller.sessionToken, info.title) { mutableStateOf<Float?>(null) }
                    androidx.compose.material3.Slider(
                        value = seek ?: fraction, onValueChange = { seek = it },
                        onValueChangeFinished = { seek?.let { info.seekTo((it * info.durationMs).toLong()) }; seek = null },
                        modifier = Modifier.fillMaxWidth().semantics { contentDescription = desc },
                    )
                } else {
                    Box(Modifier.fillMaxWidth().padding(horizontal = 4.dp).height(3.dp).clip(Tos.PillShape)
                        .background(Tos.GlassStrong).semantics {
                            contentDescription = desc
                            progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
                        }) {
                        Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).background(Tos.Content, Tos.PillShape))
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaButtons(info: MediaInfo, large: Boolean, vm: HomeViewModel) {
    val context = LocalContext.current
    IconAction(R.drawable.ic_lucide_skip_back, stringResource(R.string.qs_media_previous), small = true) { info.previous() }
    Box(
        Modifier.size(34.dp).clip(CircleShape).background(Tos.Content).clickable(role = Role.Button) { info.playPause() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(if (info.playing) R.drawable.ic_lucide_pause else R.drawable.ic_lucide_play),
            stringResource(if (info.playing) R.string.qs_media_pause else R.string.qs_media_play),
            tint = Tos.Sheet.copy(alpha = 1f), modifier = Modifier.size(15.dp),
        )
    }
    IconAction(R.drawable.ic_lucide_skip_forward, stringResource(R.string.qs_media_next), small = true) { info.next() }
    if (large) IconAction(R.drawable.ic_lucide_cast, stringResource(R.string.qs_media_output), small = true) { vm.media.showOutputSwitcher(context, info.packageName) }
}
