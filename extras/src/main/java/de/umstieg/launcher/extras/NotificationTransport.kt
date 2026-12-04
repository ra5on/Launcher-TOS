package de.umstieg.launcher.extras

import android.app.Notification
import android.os.Bundle
import android.os.Parcel
import android.service.notification.StatusBarNotification
import de.umstieg.launcher.extras.api.ExtrasApi.KEY_SBN
import de.umstieg.launcher.extras.api.IExtrasCallback

/** Binder's transaction buffer is shared. Keep each item small and retry with text only. */
internal object NotificationTransport {
    private const val MAX_BYTES = 96 * 1024

    @Suppress("DEPRECATION")
    fun send(callback: IExtrasCallback, source: StatusBarNotification) {
        val sent = runCatching {
            val item = source.clone()
            item.notification.apply {
                contentView = null
                bigContentView = null
                headsUpContentView = null
                extras.remove(Notification.EXTRA_PICTURE)
                if (android.os.Build.VERSION.SDK_INT >= 31) extras.remove(Notification.EXTRA_PICTURE_ICON)
                extras.remove(Notification.EXTRA_LARGE_ICON_BIG)
            }
            val parcel = Parcel.obtain()
            val fits = try {
                item.writeToParcel(parcel, 0)
                parcel.dataSize() <= MAX_BYTES
            } finally {
                parcel.recycle()
            }
            if (fits) callback.onNotificationPosted(bundle(item))
            fits
        }.getOrDefault(false)
        if (!sent) {
            val item = source.clone()
            item.notification.apply {
                val original = extras
                extras = Bundle().apply {
                    for (key in listOf(Notification.EXTRA_TITLE, Notification.EXTRA_TEXT, Notification.EXTRA_BIG_TEXT)) {
                        original.getCharSequence(key)?.let { putString(key, it.toString().take(2048)) }
                    }
                    if (original.containsKey(Notification.EXTRA_MEDIA_SESSION)) putBoolean(Notification.EXTRA_MEDIA_SESSION, true)
                }
                actions = null
                publicVersion = null
                contentView = null
                bigContentView = null
                headsUpContentView = null
                largeIcon = null
            }
            callback.onNotificationPosted(bundle(item))
        }
    }

    private fun bundle(item: StatusBarNotification) = Bundle().apply { putParcelable(KEY_SBN, item) }
}
