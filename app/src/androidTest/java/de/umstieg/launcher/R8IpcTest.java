package de.umstieg.launcher;

import android.app.Instrumentation;
import android.app.Notification;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.IBinder;
import android.os.ParcelFileDescriptor;
import android.service.notification.StatusBarNotification;
import android.util.Base64;

import de.umstieg.launcher.extras.api.IExtrasCallback;
import de.umstieg.launcher.extras.api.IExtrasService;
import static de.umstieg.launcher.extras.api.ExtrasApi.*;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** Runs with the launcher UID against two R8 APKs. Uses only the public ABI and Android. */
@android.annotation.TargetApi(34)
public class R8IpcTest extends Instrumentation {
    private boolean enabled;
    private final CountDownLatch bound = new CountDownLatch(1);
    private final CountDownLatch listening = new CountDownLatch(1);
    private final CountDownLatch posted = new CountDownLatch(1);
    private final CountDownLatch removed = new CountDownLatch(1);
    private volatile IExtrasService service;
    private volatile StatusBarNotification item;

    @Override public void onCreate(Bundle args) {
        super.onCreate(args);
        enabled = args != null && "true".equals(args.getString("deviceTests"));
        start();
    }

    @Override public void onStart() {
        Bundle result = new Bundle();
        try {
            check(enabled && "1".equals(shell("getprop ro.kernel.qemu")), "Disposable emulator only");
            exercise();
            result.putString("stream", "R8 IPC passed");
            finish(-1, result);
        } catch (Throwable failure) {
            result.putString("stream", "R8 IPC failure " + failure);
            finish(0, result);
        }
    }

    private void exercise() throws Exception {
        Context ctx = getTargetContext();
        ServiceConnection connection = new ServiceConnection() {
            @Override public void onServiceConnected(ComponentName name, IBinder binder) {
                service = IExtrasService.Stub.asInterface(binder);
                bound.countDown();
            }
            @Override public void onServiceDisconnected(ComponentName name) {}
        };
        IExtrasCallback callback = new IExtrasCallback.Stub() {
            @Override public void onStatus(Bundle status) {
                if (status.getBoolean(KEY_LISTENER_CONNECTED)) listening.countDown();
            }
            @Override public void onGesture(String name) {}
            @Override public void onNotificationsReset() {}
            @Override public void onMediaSessions(Bundle sessions) {}
            @Override public void onNotificationPosted(Bundle data) {
                StatusBarNotification sbn = data.getParcelable(KEY_SBN);
                if (sbn != null && "tosR8".equals(sbn.getTag())) {
                    item = sbn;
                    posted.countDown();
                }
            }
            @Override public void onNotificationRemoved(String key) {
                if (item != null && item.getKey().equals(key)) removed.countDown();
            }
        };
        String listener = EXTRAS_PACKAGE + "/" + LISTENER_CLASS;
        Intent bind = new Intent(ACTION_BIND).setComponent(new ComponentName(EXTRAS_PACKAGE, SERVICE_CLASS));
        check(ctx.bindService(bind, connection, Context.BIND_AUTO_CREATE), "bind rejected");
        try {
            await(bound, "binding");
            check(service.apiVersion() == API_VERSION && service.status().getInt(KEY_VERSION_CODE) > 0, "protocol");
            service.register(callback);
            shell("cmd notification allow_listener " + listener);
            await(listening, "listener");
            service.requestSnapshot();
            shell(pictureCommand("tosR8"));
            await(posted, "posting");
            check(!item.getNotification().extras.containsKey(Notification.EXTRA_PICTURE), "picture");
            check(!item.getNotification().extras.containsKey(Notification.EXTRA_PICTURE_ICON), "picture icon");
            service.cancelNotification(item.getKey());
            await(removed, "cancellation");
            service.unregister(callback);
        } finally {
            shell("cmd notification disallow_listener " + listener);
            ctx.unbindService(connection);
        }
    }

    /** A 4 MiB bitmap compressed to fit one shell argument. */
    static String pictureCommand(String tag) {
        Bitmap bmp = Bitmap.createBitmap(1024, 1024, Bitmap.Config.ARGB_8888);
        bmp.eraseColor(0xff406080);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        bmp.recycle();
        return "cmd notification post -t Test -S bigpicture --picture data:base64,"
                + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP) + " " + tag + " message";
    }

    private String shell(String command) throws IOException {
        try (ParcelFileDescriptor.AutoCloseInputStream input = new ParcelFileDescriptor.AutoCloseInputStream(
                getUiAutomation().executeShellCommand(command))) {
            return new String(input.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).trim();
        }
    }

    private static void await(CountDownLatch signal, String step) throws Exception {
        check(signal.await(12, TimeUnit.SECONDS), step);
    }

    private static void check(boolean ok, String step) {
        if (!ok) throw new AssertionError(step);
    }
}
