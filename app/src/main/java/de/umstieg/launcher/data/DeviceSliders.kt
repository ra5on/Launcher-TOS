package de.umstieg.launcher.data

import android.annotation.SuppressLint
import android.content.Context
import android.app.AppOpsManager
import android.database.ContentObserver
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings.System as Device
import android.util.Log
import de.umstieg.launcher.core.BrightnessScale
import de.umstieg.launcher.core.volumeIndex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

data class SliderLevels(
    val volume: Float?, val steps: Int, val fixed: Boolean,
    val brightness: Float?, val automatic: Boolean, val writable: Boolean,
)

class DeviceSliders(private val ctx: Context) {
    private val audio = ctx.getSystemService(AudioManager::class.java)
    private val resolver = ctx.contentResolver
    private val music = AudioManager.STREAM_MUSIC
    private val scale by lazy {
        val max = limit("config_screenBrightnessSettingMaximum", 255).coerceAtLeast(2)
        val min = limit("config_screenBrightnessSettingMinimum", 1).coerceIn(1, max - 1)
        BrightnessScale(min, max, Build.VERSION.SDK_INT >= 28)
    }

    @SuppressLint("DiscouragedApi")
    private fun limit(key: String, fallback: Int): Int {
        val id = ctx.resources.getIdentifier(key, "integer", "android")
        return if (id == 0) fallback else ctx.resources.getInteger(id)
    }

    private fun automatic() =
        Device.getInt(resolver, Device.SCREEN_BRIGHTNESS_MODE, 0) == Device.SCREEN_BRIGHTNESS_MODE_AUTOMATIC

    fun read(): SliderLevels {
        val max = audio.getStreamMaxVolume(music)
        val raw = Device.getInt(resolver, Device.SCREEN_BRIGHTNESS, -1)
        return SliderLevels(
            if (max > 0) audio.getStreamVolume(music).coerceIn(0, max) / max.toFloat() else null,
            max, audio.isVolumeFixed, if (raw >= 0) scale.fraction(raw) else null,
            automatic(), Device.canWrite(ctx),
        )
    }

    // Collection is scoped to the visible panel. Some audio routes persist volume with a delay.
    private val writes = kotlinx.coroutines.flow.MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val changes = callbackFlow {
        val handler = Handler(Looper.getMainLooper())
        val observer = object : ContentObserver(handler) {
            override fun onChange(selfChange: Boolean) { trySend(Unit) }
        }
        val devices = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<AudioDeviceInfo>) { trySend(Unit) }
            override fun onAudioDevicesRemoved(removedDevices: Array<AudioDeviceInfo>) { trySend(Unit) }
        }
        val appOps = ctx.getSystemService(AppOpsManager::class.java)
        val permission = AppOpsManager.OnOpChangedListener { _, _ -> trySend(Unit) }
        val observed = runCatching {
            resolver.registerContentObserver(Device.CONTENT_URI, true, observer)
        }.onFailure { Log.w("TosLevels", "Settings observer unavailable", it) }.isSuccess
        val routes = runCatching {
            audio.registerAudioDeviceCallback(devices, handler)
        }.onFailure { Log.w("TosLevels", "Route observer unavailable", it) }.isSuccess
        val watching = runCatching {
            appOps.startWatchingMode(AppOpsManager.OPSTR_WRITE_SETTINGS, ctx.packageName, permission)
        }.onFailure { Log.w("TosLevels", "Permission observer unavailable", it) }.isSuccess
        val fallback = launch {
            var previous = -1
            while (true) {
                val level = audio.getStreamVolume(music)
                if (level != previous || !observed || !routes || !watching) trySend(Unit)
                previous = level
                delay(300)
            }
        }
        val readBack = launch { writes.collect { trySend(Unit) } }
        trySend(Unit)
        awaitClose {
            readBack.cancel()
            fallback.cancel()
            if (observed) resolver.unregisterContentObserver(observer)
            if (routes) audio.unregisterAudioDeviceCallback(devices)
            if (watching) appOps.stopWatchingMode(permission)
        }
    }.conflate().map { read() }.distinctUntilChanged().flowOn(Dispatchers.IO)

    fun setBrightness(value: Float) = write {
        Device.canWrite(ctx) && !automatic() &&
            Device.putInt(resolver, Device.SCREEN_BRIGHTNESS, scale.raw(value))
    }

    fun setAutomatic(on: Boolean) = write {
        Device.canWrite(ctx) && Device.putInt(resolver, Device.SCREEN_BRIGHTNESS_MODE,
            if (on) Device.SCREEN_BRIGHTNESS_MODE_AUTOMATIC else Device.SCREEN_BRIGHTNESS_MODE_MANUAL)
    }

    fun setVolume(value: Float) = write {
        val index = volumeIndex(value, audio.getStreamMaxVolume(music))
        if (audio.isVolumeFixed) false else {
            if (audio.getStreamVolume(music) != index) audio.setStreamVolume(music, index, 0)
            true
        }
    }

    private fun write(action: () -> Boolean) = runCatching(action)
        .onFailure { Log.w("TosLevels", "System setting rejected", it) }.getOrDefault(false).also { writes.tryEmit(Unit) }
}
