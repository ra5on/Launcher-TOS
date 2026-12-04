package de.umstieg.launcher

import android.app.WallpaperManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.umstieg.launcher.core.GestureClassifier
import de.umstieg.launcher.extras.api.ExtrasApi
import de.umstieg.launcher.core.WidgetEntry
import de.umstieg.launcher.core.WidgetItem
import de.umstieg.launcher.core.WidgetOps
import de.umstieg.launcher.data.AppInfo
import de.umstieg.launcher.data.DefaultLauncher
import de.umstieg.launcher.ui.home.HomeActions
import de.umstieg.launcher.ui.home.HomeScreen
import de.umstieg.launcher.ui.home.HomeViewModel
import de.umstieg.launcher.ui.home.WidgetTarget

/** Homescreen-Activity (HOME/DEFAULT, singleTask). */
class MainActivity : ComponentActivity() {
    private val vm: HomeViewModel by viewModels()
    private val isDefault = mutableStateOf(true)
    private val wallpaperColor = mutableStateOf<androidx.compose.ui.graphics.Color?>(null)
    private val lightWallpaper = mutableStateOf(false)
    private val blurEnabled = mutableStateOf(false)
    private val blurListener = java.util.function.Consumer<Boolean> { blurEnabled.value = it }
    private val colorsListener by lazy {
        if (Build.VERSION.SDK_INT >= 27) WallpaperManager.OnColorsChangedListener { _, which ->
            if (which and WallpaperManager.FLAG_SYSTEM != 0) readWallpaperColor()
        } else null
    }

    /** Widget, das gerade gebunden/konfiguriert wird. */
    private var pending: Triple<Int, AppWidgetProviderInfo, WidgetTarget>? = null

    private val roleRequest = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        isDefault.value = DefaultLauncher.isDefault(this)
    }

    private val bindRequest = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) configureOrFinish() else cancelPending()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Helle Statusleisten-Symbole über dem Systemhintergrund.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        // Auch in den Kamera-Ausschnitt/Statusleistenbereich zeichnen (auch bei ausgeblendeter Statusleiste),
        // damit Overlays, Abdunkelung und Unschärfe bis ganz oben reichen.
        // Fenster über den ganzen Bildschirm: keine Einpassung an Statusleiste/Gestenleiste durch das System
        // (sonst beginnt das Fenster unter der Statusleiste: dort bliebe das Hintergrundbild unverändert, und der
        // Inhalt rutscht um die Statusleistenhöhe zu tief, weil Compose die Insets zusätzlich anwendet).
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                fitInsetsTypes = 0
                fitInsetsSides = 0
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        readWallpaperColor()
        handleGestureIntent(intent)
        val actions = HomeActions(
            openSettings = { section ->
                startActivity(
                    Intent(this, SettingsActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        .putExtra(SettingsActivity.EXTRA_SECTION, section),
                )
            },
            requestDefault = { runCatching { roleRequest.launch(DefaultLauncher.requestIntent(this)) } },
            setWindowBlur = ::setWindowBlur,
            addWidget = ::startAddWidget,
            uninstall = ::uninstall,
            unlockHidden = { it() },
            wallpaperColor = null,
            systemReduceMotion = Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f,
            lightWallpaper = false,
        )
        setContent {
            val data by vm.data.collectAsStateWithLifecycle()
            val hideStatus = data?.settings?.hideStatusBar == true
            LaunchedEffect(hideStatus) { applyStatusBar(hideStatus) }
            HomeScreen(vm, isDefault.value, HomeActions(
                actions.openSettings, actions.requestDefault, actions.setWindowBlur, actions.addWidget,
                actions.uninstall, actions.unlockHidden, wallpaperColor.value, actions.systemReduceMotion, lightWallpaper.value,
                blurEnabled.value, { light ->
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = light
                        isAppearanceLightNavigationBars = light
                    }
                },
            ))
        }
    }

    override fun onStart() {
        super.onStart()
        if (Build.VERSION.SDK_INT >= 31) windowManager.addCrossWindowBlurEnabledListener(blurListener)
        if (Build.VERSION.SDK_INT >= 27) WallpaperManager.getInstance(this).addOnColorsChangedListener(colorsListener!!, android.os.Handler(mainLooper))
        runCatching { vm.widgets.host.startListening() }
    }

    override fun onStop() {
        super.onStop()
        if (Build.VERSION.SDK_INT >= 31) windowManager.removeCrossWindowBlurEnabledListener(blurListener)
        if (Build.VERSION.SDK_INT >= 27) WallpaperManager.getInstance(this).removeOnColorsChangedListener(colorsListener!!)
        runCatching { vm.widgets.host.stopListening() }
    }

    override fun onResume() {
        super.onResume()
        vm.extras.refresh()
        isDefault.value = DefaultLauncher.isDefault(this)
        readWallpaperColor()
        // Wöchentliche Update-Prüfung (nur wenn eingeschaltet).
        vm.controller.maybeAutoCheck()
        vm.controller.weeklyBackup.check()
    }

    /** Home-Taste bei laufendem Launcher: Panels schließen, erste Seite (animiert, wenn schon sichtbar). */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleGestureIntent(intent)
        if (Intent.ACTION_MAIN == intent.action && intent.hasCategory(Intent.CATEGORY_HOME)) {
            vm.onHomePressed(visible = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
        }
    }

    /** Wisch auf der Statusleiste (Bedienungshilfe): passende Aktion auf dem Homescreen ausführen. */
    private fun handleGestureIntent(intent: Intent?) {
        if (intent?.action == "android.app.action.AUTOMATIC_ZEN_RULE") {
            vm.showOverlay(de.umstieg.launcher.ui.home.Overlay.QUICK_SETTINGS)
        }
        // Der direkte HOME-Einstieg ist öffentlich. Nur der Alias verlangt die Signatur-Permission.
        if (intent?.component?.className != ExtrasApi.GESTURE_ACTIVITY) return
        val name = runCatching { intent.getStringExtra(ExtrasApi.EXTRA_GESTURE_ACTION) }.getOrNull() ?: return
        intent.removeExtra(ExtrasApi.EXTRA_GESTURE_ACTION)
        GestureClassifier.externalAction(name)?.let(vm::requestAction)
    }

    /** Hauptfarbe des Hintergrunds (für „Akzent aus Hintergrund“). */
    private fun readWallpaperColor() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            val colors = runCatching { WallpaperManager.getInstance(this).getWallpaperColors(WallpaperManager.FLAG_SYSTEM) }.getOrNull()
            wallpaperColor.value = colors?.primaryColor?.toArgb()?.let { androidx.compose.ui.graphics.Color(it) }
            // Hell? Ab Android 12 sagt es das System (dunkle Schrift passt), sonst nach Helligkeit der Hauptfarbe.
            lightWallpaper.value = colors != null && de.umstieg.launcher.core.GlassLogic.isLightWallpaper(
                hintDarkText = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    colors.colorHints and android.app.WallpaperColors.HINT_SUPPORTS_DARK_TEXT != 0,
                primary = colors.primaryColor.luminance(),
                secondary = colors.secondaryColor?.luminance(),
                tertiary = colors.tertiaryColor?.luminance(),
            )
        }
    }

    /** Fenster-Unschärfe des Systemhintergrunds (ab API 31, wenn das Gerät sie erlaubt). */
    internal fun setWindowBlur(strength: Float) {
        if (Build.VERSION.SDK_INT < 31) return
        val radius = de.umstieg.launcher.core.GlassLogic.radius(strength)
        val flag = WindowManager.LayoutParams.FLAG_BLUR_BEHIND
        window.attributes = window.attributes.apply {
            flags = if (radius == 0) flags and flag.inv() else flags or flag
            blurBehindRadius = radius
            fitInsetsTypes = 0
            fitInsetsSides = 0
        }
    }

    private fun applyStatusBar(hidden: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (hidden) controller.hide(WindowInsetsCompat.Type.statusBars()) else controller.show(WindowInsetsCompat.Type.statusBars())
    }

    private fun uninstall(app: AppInfo) {
        if (app.isWorkProfile) {
            vm.controller.apps.showAppDetails(app, null)
            return
        }
        runCatching { startActivity(Intent(Intent.ACTION_DELETE, "package:${app.component.packageName}".toUri())) }
    }

    // ---------- Widgets hinzufügen: binden → ggf. konfigurieren → ins Layout ----------

    private fun startAddWidget(info: AppWidgetProviderInfo, target: WidgetTarget) {
        val id = vm.widgets.allocate()
        pending = Triple(id, info, target)
        if (vm.widgets.bindIfAllowed(id, info.provider, info)) {
            configureOrFinish()
        } else {
            val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.profile)
            runCatching { bindRequest.launch(intent) }.onFailure { cancelPending() }
        }
    }

    private fun configureOrFinish() {
        val (id, info, _) = pending ?: return
        if (info.configure != null) {
            val started = runCatching {
                vm.widgets.host.startAppWidgetConfigureActivityForResult(this, id, 0, REQUEST_CONFIGURE, null)
            }.isSuccess
            if (!started) finishWidget()
        } else {
            finishWidget()
        }
    }

    @Deprecated("Ergebnis der Widget-Konfiguration (nur über diesen Weg erreichbar).")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CONFIGURE) {
            if (resultCode == RESULT_OK) finishWidget() else cancelPending()
        }
    }

    private fun finishWidget() {
        val (id, info, target) = pending ?: return
        pending = null
        val density = resources.displayMetrics.density
        val wDp = (info.minWidth / density).toInt()
        val hDp = (info.minHeight / density).toInt()
        val provider = info.provider.flattenToString()
        when (target) {
            WidgetTarget.Page -> vm.controller.addWidgetToPage(WidgetEntry(id, provider, WidgetOps.rowsFor(hDp)))
            is WidgetTarget.Grid -> {
                val s = vm.data.value?.settings ?: return
                val (sx, sy) = WidgetOps.spanFor(wDp, hDp, s.grid)
                vm.controller.addWidgetToGrid(WidgetItem(id, provider, sx, sy), target.page)
            }
        }
    }

    private fun cancelPending() {
        pending?.let { vm.widgets.delete(it.first) }
        pending = null
    }

    companion object {
        private const val REQUEST_CONFIGURE = 0x7A
    }
}
