package de.umstieg.launcher.extras.api;

import android.os.Bundle;
import de.umstieg.launcher.extras.api.IExtrasCallback;

interface IExtrasService {
    int apiVersion();
    void register(IExtrasCallback callback);     // ersetzt einen früheren; löst sofort onStatus aus
    void unregister(IExtrasCallback callback);
    Bundle status();                             // KEY_API_VERSION, KEY_VERSION_CODE, KEY_A11Y_CONNECTED, KEY_LISTENER_CONNECTED
    void setGestureConfig(in Bundle config);     // Zonen, Belegung, „überall“; Extras speichern selbst für den Neustart
    boolean performGlobalAction(int action);     // nur wenn der Dienst verbunden ist
    void cancelNotification(String key);
    void cancelNotifications(in String[] keys);
    void cancelAllNotifications();
    void snoozeNotification(String key, long durationMs);
    void requestSnapshot();                      // onNotificationsReset + je Eintrag onNotificationPosted + onMediaSessions
}
