package de.umstieg.launcher.extras.api;

import android.os.Bundle;

oneway interface IExtrasCallback {
    void onStatus(in Bundle status);
    void onGesture(String actionName);                  // Name von GestureAction im Launcher
    void onNotificationsReset();
    void onNotificationPosted(in Bundle notification);  // KEY_SBN = StatusBarNotification
    void onNotificationRemoved(String key);
    void onMediaSessions(in Bundle sessions);           // KEY_TOKENS = ArrayList<MediaSession.Token>
}
