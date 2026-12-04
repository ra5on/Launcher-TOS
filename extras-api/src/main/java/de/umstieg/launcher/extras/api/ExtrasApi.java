package de.umstieg.launcher.extras.api;

/** Append methods and Bundle keys compatibly. Increase API_VERSION for breaking changes only. */
public final class ExtrasApi {
    private ExtrasApi() {}
    public static final int API_VERSION = 1;
    public static final String LAUNCHER_PACKAGE = "de.umstieg.launcher";
    public static final String EXTRAS_PACKAGE = LAUNCHER_PACKAGE + ".extras";
    public static final String SERVICE_CLASS = EXTRAS_PACKAGE + ".ExtrasService";
    public static final String LISTENER_CLASS = EXTRAS_PACKAGE + ".TosNotificationListener";
    public static final String EDGE_CLASS = EXTRAS_PACKAGE + ".EdgeGestureService";
    public static final String ACTION_BIND = EXTRAS_PACKAGE + ".BIND";
    public static final String PERMISSION = LAUNCHER_PACKAGE + ".permission.BIND_EXTRAS";
    public static final String EXTRA_GESTURE_ACTION = LAUNCHER_PACKAGE + ".GESTURE_ACTION";
    public static final String GESTURE_ACTIVITY = LAUNCHER_PACKAGE + ".ExtrasGestureActivity";
    public static final String KEY_API_VERSION = "apiVersion";
    public static final String KEY_VERSION_CODE = "versionCode";
    public static final String KEY_A11Y_CONNECTED = "a11yConnected";
    public static final String KEY_LISTENER_CONNECTED = "listenerConnected";
    public static final String KEY_SBN = "sbn";
    public static final String KEY_TOKENS = "tokens";
    public static final String KEY_GESTURES = "systemGestures";
    public static final String KEY_EVERYWHERE = "systemGesturesEverywhere";
    public static final String KEY_FULL = "systemGestureFull";
    public static final String KEY_SPLIT = "edgeSplit";
    public static final String KEY_LEFT = "swipeZoneLeft";
    public static final String KEY_RIGHT = "swipeZoneRight";
}
