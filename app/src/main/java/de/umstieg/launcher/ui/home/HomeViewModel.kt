package de.umstieg.launcher.ui.home

import android.app.ActivityOptions
import android.app.Application
import android.graphics.Rect
import androidx.lifecycle.AndroidViewModel
import de.umstieg.launcher.TosApplication
import de.umstieg.launcher.core.AppCategory
import de.umstieg.launcher.core.AppKey
import de.umstieg.launcher.core.DropTarget
import de.umstieg.launcher.core.GestureAction
import de.umstieg.launcher.core.SetupStep
import de.umstieg.launcher.core.Slot
import de.umstieg.launcher.data.AppInfo
import de.umstieg.launcher.data.EdgeGestureService
import de.umstieg.launcher.data.PermissionHelp
import de.umstieg.launcher.data.SearchSources
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/** Vollbild-Ebenen über dem Homescreen. */
enum class Overlay { NONE, SEARCH, NOTIFICATIONS, QUICK_SETTINGS }

/** Wohin ein neues Widget soll. */
sealed interface WidgetTarget {
    data object Page : WidgetTarget
    data class Grid(val page: Int) : WidgetTarget
}

/** Zustand des Homescreens: Bearbeitungsmodus, Ordner, Overlays, Menüs; Aktionen auf dem Layout. */
class HomeViewModel(application: Application) : AndroidViewModel(application) {
    /** Zusätzliche Suchquellen (Kurzbefehle, Kontakte, Dateien). */
    val searchSources by lazy { SearchSources(application) }

    val controller = (application as TosApplication).controller
    val data = controller.data
    val apps: StateFlow<Map<AppKey, AppInfo>> = controller.appsByKey
    val icons = controller.icons
    val badges = controller.badgeCounts
    val media = controller.media
    val system = controller.system
    val widgets = controller.widgets

    private val _editMode = MutableStateFlow(false)
    val editMode: StateFlow<Boolean> = _editMode.asStateFlow()

    private val _openFolder = MutableStateFlow<String?>(null)
    val openFolder: StateFlow<String?> = _openFolder.asStateFlow()

    private val _addSheet = MutableStateFlow(false)
    val addSheet: StateFlow<Boolean> = _addSheet.asStateFlow()

    private val _overlay = MutableStateFlow(Overlay.NONE)
    val overlay: StateFlow<Overlay> = _overlay.asStateFlow()

    /** Lange gedrückte App (Menü). */
    private val _menuApp = MutableStateFlow<AppInfo?>(null)
    val menuApp: StateFlow<AppInfo?> = _menuApp.asStateFlow()

    /** App, deren Name/Icon angepasst wird. */
    private val _customize = MutableStateFlow<AppInfo?>(null)
    val customize: StateFlow<AppInfo?> = _customize.asStateFlow()

    /** Widget-Auswahl offen für dieses Ziel. */
    private val _widgetPicker = MutableStateFlow<WidgetTarget?>(null)
    val widgetPicker: StateFlow<WidgetTarget?> = _widgetPicker.asStateFlow()

    /** Widget-Seite im Bearbeiten-Modus. */
    private val _widgetEdit = MutableStateFlow(false)
    val widgetEdit: StateFlow<Boolean> = _widgetEdit.asStateFlow()

    /** Pausiertes Profil: App, die gestartet werden sollte. */
    private val _quietApp = MutableStateFlow<AppInfo?>(null)
    val quietApp: StateFlow<AppInfo?> = _quietApp.asStateFlow()

    /** Grid-Widget, dessen Größe gerade geändert wird. */
    private val _resizeWidget = MutableStateFlow<Int?>(null)
    val resizeWidget: StateFlow<Int?> = _resizeWidget.asStateFlow()

    /** Einrichtung erneut zeigen (Karte „Einrichtung fortsetzen“). */
    private val _setupRequested = MutableStateFlow(false)
    val setupRequested: StateFlow<Boolean> = _setupRequested.asStateFlow()

    /**
     * „Benachrichtigungszugriff erlauben“ aus Panels: bei „Eingeschränkten Einstellungen“ erst der
     * Einrichtungsschritt mit Hilfe (App-Info, dann Zugriff), sonst direkt die Systemseite.
     */
    fun requestListenerAccess(context: android.content.Context) {
        val help = controller.permissions
        help.markAttempt(PermissionHelp.Kind.LISTENER)
        if (help.restricted()) {
            showOverlay(Overlay.NONE)
            controller.setupOnly = SetupStep.NOTIFICATIONS
            controller.setupIndex = SetupStep.NOTIFICATIONS.ordinal
            _setupRequested.value = true
        } else {
            system.start(context, system.listenerSettingsIntent())
        }
    }

    /** Android-Benachrichtigungsleiste öffnen: über die Bedienungshilfe (sauber), sonst über den Statusleisten-Dienst. */
    fun openSystemNotifications(quickSettings: Boolean = false) {
        if (!EdgeGestureService.openSystemPanel(quickSettings) && !system.expandStatusBar(quickSettings)) system.unavailable()
    }

    /** Aktion von außen (Bedienungshilfe), ausgeführt vom Homescreen. */
    // Mit Wiederholung, damit eine Aktion beim Kaltstart nicht verloren geht (wird nach dem Ausführen gelöscht).
    private val _actions = MutableSharedFlow<GestureAction>(replay = 1, extraBufferCapacity = 4)
    val externalActions: SharedFlow<GestureAction> = _actions

    fun requestAction(action: GestureAction) {
        _actions.tryEmit(action)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun actionHandled() = _actions.resetReplayCache()

    fun showSetup(show: Boolean) {
        if (show) controller.setupOnly = null
        if (show) controller.setupIndex = 0
        _setupRequested.value = show
    }

    private val _toFirstPage = MutableSharedFlow<Boolean>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    /** Aufforderung, zur ersten Homescreen-Seite zu blättern (true = animiert). */
    val toFirstPage: SharedFlow<Boolean> = _toFirstPage.asSharedFlow()

    private val _toDrawer = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    /** Aufforderung, zur App-Übersicht zu blättern. */
    val toDrawer: SharedFlow<Unit> = _toDrawer.asSharedFlow()

    /** Panel, das gerade per Wisch aufgezogen wird, mit Fortschritt 0..1. */
    private val _peek = MutableStateFlow<Pair<Overlay, Float>?>(null)
    val peek: StateFlow<Pair<Overlay, Float>?> = _peek.asStateFlow()

    fun setPeek(o: Overlay?, progress: Float = 0f) {
        _peek.value = o?.let { it to progress.coerceIn(0f, 1f) }
    }

    fun setEditMode(on: Boolean) {
        _editMode.value = on
        if (!on) {
            _addSheet.value = false
            _resizeWidget.value = null
        }
    }

    /** Herkunft (Fensterkoordinaten) für den Zoom beim Öffnen. */
    var folderOrigin: androidx.compose.ui.geometry.Rect? = null
        private set

    fun openFolder(id: String?, origin: androidx.compose.ui.geometry.Rect? = null) {
        folderOrigin = origin
        _openFolder.value = id
    }

    /** Geöffnete Kategorie der App-Übersicht (mit Herkunft der Kachel). */
    data class CategoryOpen(val category: AppCategory, val origin: androidx.compose.ui.geometry.Rect?)

    private val _openCategory = MutableStateFlow<CategoryOpen?>(null)
    val openCategory: StateFlow<CategoryOpen?> = _openCategory.asStateFlow()

    fun openCategory(cat: AppCategory?, origin: androidx.compose.ui.geometry.Rect?) {
        _openCategory.value = cat?.let { CategoryOpen(it, origin) }
    }

    fun showAddSheet(show: Boolean) {
        _addSheet.value = show
    }

    fun showOverlay(o: Overlay) {
        _openFolder.value = null
        _overlay.value = o
    }

    fun showMenu(app: AppInfo?) {
        _menuApp.value = app
    }

    fun showCustomize(app: AppInfo?) {
        _customize.value = app
    }

    fun showWidgetPicker(target: WidgetTarget?) {
        _widgetPicker.value = target
    }

    fun setWidgetEdit(on: Boolean) {
        _widgetEdit.value = on
    }

    fun showQuietDialog(app: AppInfo?) {
        _quietApp.value = app
    }

    fun showResize(widgetId: Int?) {
        _resizeWidget.value = widgetId
    }

    fun goToDrawer() {
        _overlay.value = Overlay.NONE
        _toDrawer.tryEmit(Unit)
    }

    /** Home-Taste: alles schließen, zurück auf Seite 1. */
    fun onHomePressed(visible: Boolean) {
        _openFolder.value = null
        _addSheet.value = false
        _editMode.value = false
        _overlay.value = Overlay.NONE
        _openCategory.value = null
        _peek.value = null
        _menuApp.value = null
        _customize.value = null
        _widgetPicker.value = null
        _widgetEdit.value = false
        _resizeWidget.value = null
        _toFirstPage.tryEmit(visible)
    }

    /** Zurück: schließt das oberste Panel; sonst nichts. */
    fun onBack() {
        when {
            _customize.value != null -> _customize.value = null
            _menuApp.value != null -> _menuApp.value = null
            _widgetPicker.value != null -> _widgetPicker.value = null
            _resizeWidget.value != null -> _resizeWidget.value = null
            _addSheet.value -> _addSheet.value = false
            _openCategory.value != null -> _openCategory.value = null
            _overlay.value != Overlay.NONE -> _overlay.value = Overlay.NONE
            _openFolder.value != null -> _openFolder.value = null
            _widgetEdit.value -> _widgetEdit.value = false
            _editMode.value -> _editMode.value = false
        }
    }

    /** Vom Homescreen gesetzt: Start mit Öffnungs-Animation aus [Rect] (Fensterkoordinaten). */
    var animatedLaunch: ((AppInfo, androidx.compose.ui.geometry.Rect) -> Unit)? = null

    fun launchFrom(app: AppInfo, bounds: androidx.compose.ui.geometry.Rect) {
        animatedLaunch?.invoke(app, bounds) ?: launch(app, null, null)
    }

    fun launch(app: AppInfo, bounds: Rect?, options: ActivityOptions?): Boolean {
        if (app.quiet) {
            _quietApp.value = app
            return true
        }
        return controller.apps.launch(app, bounds, options)
    }

    fun drop(from: Slot, target: DropTarget) = controller.drop(from, target)
    fun remove(slot: Slot) = controller.removeFromHome(slot)
    fun addApp(app: AppKey, page: Int) = controller.addApp(app, page)
    fun renameFolder(id: String, name: String) = controller.renameFolder(id, name)
    fun moveInFolder(id: String, from: Int, to: Int) = controller.moveInFolder(id, from, to)
    fun dismissDefaultHint() = controller.dismissDefaultHint()
}
