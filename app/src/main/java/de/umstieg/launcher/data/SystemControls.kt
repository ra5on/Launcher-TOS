package de.umstieg.launcher.data

import android.annotation.SuppressLint
import android.app.ActivityOptions
import android.app.NotificationManager
import android.app.PendingIntent
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.location.LocationManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.launch
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.nfc.NfcAdapter
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.util.Log
import androidx.core.net.toUri
import de.umstieg.launcher.extras.api.ExtrasApi
import de.umstieg.launcher.core.QsTile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Was ein Element des Schnellzugriffs braucht, um direkt zu schalten. */
enum class Requirement { NONE, WRITE_SETTINGS, NOTIFICATION_POLICY, NOTIFICATION_LISTENER, SYSTEM_ONLY }

/** Zustand eines Elements: an/aus/unbekannt plus optionaler Hinweis-Schlüssel. */
data class TileStatus(val active: Boolean?, val detail: Detail = Detail.NONE) {
    enum class Detail { NONE, CONNECTED, DISCONNECTED, ON, OFF, UNKNOWN, WIFI_IDLE, LAUNCHER, SYSTEM, AVAILABLE, UNAVAILABLE }
}

/**
 * Systemfunktionen für Schnellzugriff, Gesten und Panels – nur über öffentliche APIs.
 * Was Android Apps nicht direkt erlaubt (WLAN, Mobile Daten, Bluetooth ab API 33, Flugmodus,
 * Hotspot, NFC, Standort), öffnet das passende System-Panel bzw. die Einstellungsseite.
 */
class SystemControls(context: Context) {
    private val ctx = context.applicationContext
    private val camera = ctx.getSystemService(CameraManager::class.java)
    val sliders = DeviceSliders(ctx)
    val quiet = QuietMode(ctx)
    private val notifications = ctx.getSystemService(NotificationManager::class.java)

    private val _torch = MutableStateFlow(false)
    val torch: StateFlow<Boolean> = _torch.asStateFlow()
    private var torchId: String? = null

    init {
        runCatching {
            torchId = camera.cameraIdList.firstOrNull { id ->
                camera.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            camera.registerTorchCallback(
                object : CameraManager.TorchCallback() {
                    override fun onTorchModeUnavailable(cameraId: String) {
                        if (cameraId == torchId) _torch.value = false
                    }

                    override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                        if (cameraId == torchId) _torch.value = enabled
                    }
                },
                Handler(Looper.getMainLooper()),
            )
        }.onFailure { Log.w(TAG, "Torch unavailable", it) }
    }

    val hasTorch: Boolean get() = torchId != null

    fun canWriteSettings(): Boolean = Settings.System.canWrite(ctx)
    fun hasPolicyAccess(): Boolean = notifications.isNotificationPolicyAccessGranted

    fun requirement(tile: QsTile): Requirement = when (tile) {
        QsTile.BRIGHTNESS, QsTile.ROTATION -> Requirement.WRITE_SETTINGS
        QsTile.DND -> Requirement.NOTIFICATION_POLICY
        QsTile.MEDIA -> Requirement.NOTIFICATION_LISTENER
        QsTile.WIFI, QsTile.BLUETOOTH, QsTile.MOBILE_DATA, QsTile.AIRPLANE, QsTile.HOTSPOT, QsTile.NFC,
        QsTile.LOCATION, QsTile.BATTERY_SAVER, QsTile.SYSTEM_PANEL -> Requirement.SYSTEM_ONLY
        else -> Requirement.NONE
    }

    // ---------- Zustand ----------

    fun status(tile: QsTile): TileStatus = runCatching {
        when (tile) {
            QsTile.WIFI -> connected(NetworkCapabilities.TRANSPORT_WIFI)
            QsTile.MOBILE_DATA -> connected(NetworkCapabilities.TRANSPORT_CELLULAR)
            QsTile.BLUETOOTH -> {
                val on = runCatching { ctx.getSystemService(BluetoothManager::class.java)?.adapter?.isEnabled }.getOrNull()
                TileStatus(on, if (on == null) TileStatus.Detail.UNKNOWN else onOff(on))
            }
            QsTile.AIRPLANE -> {
                val on = Settings.Global.getInt(ctx.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
                TileStatus(on, onOff(on))
            }
            QsTile.NFC -> {
                val on = NfcAdapter.getDefaultAdapter(ctx)?.isEnabled
                TileStatus(on, if (on == null) TileStatus.Detail.UNKNOWN else onOff(on))
            }
            QsTile.LOCATION -> {
                val lm = ctx.getSystemService(LocationManager::class.java)
                val on = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) lm.isLocationEnabled else null
                TileStatus(on, if (on == null) TileStatus.Detail.UNKNOWN else onOff(on))
            }
            QsTile.BATTERY_SAVER -> {
                val on = ctx.getSystemService(PowerManager::class.java).isPowerSaveMode
                TileStatus(on, onOff(on))
            }
            QsTile.FLASHLIGHT -> TileStatus(_torch.value, onOff(_torch.value))
            QsTile.DND -> quiet.status()
            QsTile.ROTATION -> {
                val auto = Settings.System.getInt(ctx.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 1) == 1
                // „Drehsperre an“ = automatisches Drehen aus.
                TileStatus(!auto, onOff(!auto))
            }
            else -> TileStatus(null)
        }
    }.getOrDefault(TileStatus(null, TileStatus.Detail.UNKNOWN))

    private fun onOff(on: Boolean) = if (on) TileStatus.Detail.ON else TileStatus.Detail.OFF

    private fun connected(transport: Int): TileStatus {
        val cm = ctx.getSystemService(ConnectivityManager::class.java)
        @Suppress("DEPRECATION")
        val connected = cm.allNetworks.any { network ->
            cm.getNetworkCapabilities(network)?.let { caps ->
                caps.hasTransport(transport) && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            } == true
        }
        return when {
            transport == NetworkCapabilities.TRANSPORT_CELLULAR ->
                TileStatus(connected, if (connected) TileStatus.Detail.AVAILABLE else TileStatus.Detail.UNAVAILABLE)
            connected -> TileStatus(true, TileStatus.Detail.CONNECTED)
            ctx.getSystemService(android.net.wifi.WifiManager::class.java).isWifiEnabled ->
                TileStatus(true, TileStatus.Detail.WIFI_IDLE)
            else -> TileStatus(false, TileStatus.Detail.OFF)
        }
    }

    /** Public callbacks plus a fallback for tiles without change notifications. */
    val changes = kotlinx.coroutines.flow.callbackFlow {
        val cm = ctx.getSystemService(ConnectivityManager::class.java)
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: android.net.Network, caps: NetworkCapabilities) { trySend(Unit) }
            override fun onLost(network: android.net.Network) { trySend(Unit) }
        }
        val registered = runCatching {
            cm.registerNetworkCallback(android.net.NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build(), callback)
        }.onFailure { Log.w(TAG, "Network callback unavailable", it) }.isSuccess
        val timer = launch {
            while (true) { trySend(Unit); kotlinx.coroutines.delay(2_000) }
        }
        awaitClose {
            timer.cancel()
            if (registered) cm.unregisterNetworkCallback(callback)
        }
    }.conflate()

    // ---------- Schalten ----------

    fun setTorch(on: Boolean): Boolean = runCatching {
        camera.setTorchMode(torchId ?: return false, on)
        true
    }.onFailure { Log.w(TAG, "Torch rejected", it) }.getOrDefault(false)

    fun setRotationLock(locked: Boolean): Boolean {
        if (!canWriteSettings()) return false
        return runCatching { Settings.System.putInt(ctx.contentResolver, Settings.System.ACCELEROMETER_ROTATION, if (locked) 0 else 1) }
            .onFailure { Log.w(TAG, "Rotation rejected", it) }.getOrDefault(false)
    }

    // ---------- Seiten und Apps öffnen ----------

    /** Intent für ein Element, das nur über das System geht (Panel ab API 29, sonst Einstellungsseite). */
    fun settingsIntent(tile: QsTile): Intent? = when (tile) {
        QsTile.WIFI -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Intent(Settings.Panel.ACTION_WIFI) else Intent(Settings.ACTION_WIFI_SETTINGS)
        QsTile.MOBILE_DATA -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY) else Intent(Settings.ACTION_DATA_ROAMING_SETTINGS)
        QsTile.BLUETOOTH -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
        QsTile.AIRPLANE -> Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)
        QsTile.HOTSPOT -> Intent(Settings.ACTION_WIRELESS_SETTINGS)
        QsTile.NFC -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Intent(Settings.Panel.ACTION_NFC) else Intent(Settings.ACTION_NFC_SETTINGS)
        QsTile.LOCATION -> Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
        QsTile.BATTERY_SAVER -> Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
        QsTile.BRIGHTNESS, QsTile.ROTATION -> Intent(Settings.ACTION_DISPLAY_SETTINGS)
        QsTile.VOLUME -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Intent(Settings.Panel.ACTION_VOLUME) else Intent(Settings.ACTION_SOUND_SETTINGS)
        QsTile.DND -> Intent("android.settings.ZEN_MODE_SETTINGS")
        QsTile.CALCULATOR -> Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALCULATOR)
        QsTile.CAMERA -> Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
        QsTile.ALARM -> Intent(AlarmClock.ACTION_SHOW_ALARMS)
        // Kein Standard-Intent für QR: die Kamera-App (die meisten erkennen QR-Codes selbst).
        QsTile.QR -> Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
        else -> null
    }

    fun writeSettingsIntent(): Intent =
        Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, "package:${ctx.packageName}".toUri())

    fun policyAccessIntent(): Intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)

    fun listenerSettingsIntent(): Intent {
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            val component = android.content.ComponentName(ExtrasApi.EXTRAS_PACKAGE, ExtrasApi.LISTENER_CLASS)
            val detail = Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, component.flattenToString())
            if (detail.resolveActivity(ctx.packageManager) != null) return detail
        }
        return Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
    }

    /** Startet einen Intent sicher; false, wenn es keine passende App gibt. */
    fun start(context: Context, intent: Intent): Boolean = runCatching {
        context.startActivity(Intent(intent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    }.onFailure { Log.w(TAG, "Kein Ziel für ${intent.action}", it) }.getOrDefault(false)

    fun unavailable(message: Int = de.umstieg.launcher.R.string.qs_failed) {
        android.widget.Toast.makeText(ctx, message, android.widget.Toast.LENGTH_SHORT).show()
    }

    /** Assistent des Systems (Standard für „Doppeltipp unten“). */
    fun openAssistant(context: Context): Boolean =
        start(context, Intent(Intent.ACTION_ASSIST)) || start(context, Intent(Intent.ACTION_VOICE_COMMAND))

    /** Öffnet die System-Benachrichtigungsleiste bzw. Schnelleinstellungen (nicht öffentlich: per Reflection). */
    @SuppressLint("WrongConstant")
    fun expandStatusBar(quickSettings: Boolean): Boolean = runCatching {
        val service = ctx.getSystemService("statusbar") ?: return false
        val method = service.javaClass.getMethod(if (quickSettings) "expandSettingsPanel" else "expandNotificationsPanel")
        method.invoke(service)
        true
    }.onFailure { Log.w(TAG, "Statusleiste nicht aufklappbar", it) }.getOrDefault(false)

    /** Sendet den Inhalt einer Benachrichtigung (Tippen) – mit Erlaubnis zum Start aus dem Vordergrund. */
    fun send(pending: PendingIntent?): Boolean = runCatching {
        if (pending == null) return false
        val options = if (Build.VERSION.SDK_INT >= 34) {
            ActivityOptions.makeBasic().setPendingIntentBackgroundActivityStartMode(
                ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED,
            ).toBundle()
        } else {
            null
        }
        pending.send(ctx, 0, null, null, null, null, options)
        true
    }.onFailure { Log.w(TAG, "Benachrichtigung nicht zu öffnen", it) }.getOrDefault(false)

    companion object {
        private const val TAG = "TosSystem"
    }
}
