package dev.mist.qs;

import android.app.ActivityManager;
import android.app.Notification;
import android.content.Context;
import android.os.SystemClock;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import de.robv.android.xposed.XC_MethodHook;
import static de.robv.android.xposed.XposedHelpers.*;

/** Correlate a row tap with SystemUI's subsequent removal of that exact row. */
final class ChatDismiss {
    private static final String PKG = "com.tencent.mm";
    private static final String CHANNEL = "message_channel_new_id";
    private static final String PREFIX = "com.android.systemui.statusbar.notification.";
    private static final AtomicReference<Tap> pending = new AtomicReference<>();

    private static final class Tap {
        final String key;
        final Context context;
        final long time = System.currentTimeMillis();
        final long elapsed = SystemClock.elapsedRealtime();
        Tap(String key, Context context) {
            this.key = key;
            this.context = context;
        }
    }

    static void install(ClassLoader loader) {
        try {
            Class<?> listener = findClass(PREFIX + "MiuiNotificationListener", loader);
            Class<?> clicker = findClass(PREFIX + "NotificationClicker", loader);
            findAndHookMethod(listener, "onNotificationRemoved", StatusBarNotification.class,
                    NotificationListenerService.RankingMap.class, int.class, new XC_MethodHook() {
                @Override protected void afterHookedMethod(MethodHookParam p) {
                    Tap tap = pending.get();
                    if (tap == null || p.hasThrowable()) return;
                    try {
                        StatusBarNotification row = (StatusBarNotification) p.args[0];
                        if (row == null || !tap.key.equals(row.getKey())
                                || !pending.compareAndSet(tap, null)) return;
                        int reason = (Integer) p.args[2];
                        // HyperOS reports CANCEL even for an auto-cancelled click.
                        if (SystemClock.elapsedRealtime() - tap.elapsed > 5000
                                || !(reason == NotificationListenerService.REASON_CLICK
                                || reason == NotificationListenerService.REASON_CANCEL
                                || reason == NotificationListenerService.REASON_APP_CANCEL
                                || reason == NotificationListenerService.REASON_APP_CANCEL_ALL)
                                || !message(row) || row.getPostTime() > tap.time) return;
                        NotificationListenerService svc = (NotificationListenerService) p.thisObject;
                        new Thread(() -> dismiss(svc, row, tap), "MistChatDismiss").start();
                    } catch (Throwable t) { failure(t); }
                }
            });
            findAndHookMethod(clicker, "onClick", View.class, new XC_MethodHook() {
                @Override protected void beforeHookedMethod(MethodHookParam p) {
                    pending.set(null);
                    try {
                        View view = (View) p.args[0];
                        String key = (String) callMethod(view, "getKey");
                        if (key == null || !key.contains("|" + PKG + "|")) return;
                        // The listener is registered manually, not attached as an Android Service.
                        Tap tap = new Tap(key, view.getContext().getApplicationContext());
                        pending.set(tap);
                        new android.os.Handler(android.os.Looper.getMainLooper())
                                .postDelayed(() -> pending.compareAndSet(tap, null), 5000);
                    } catch (Throwable t) { failure(t); }
                }
            });
            Log.i("MistQS", "chat dismissal ready");
        } catch (Throwable t) { failure(t); }
    }

    private static boolean message(StatusBarNotification row) {
        if (row == null || !PKG.equals(row.getPackageName()) || !row.isClearable()) return false;
        Notification n = row.getNotification();
        return CHANNEL.equals(n.getChannelId()) && n.contentIntent != null
                && (n.flags & (Notification.FLAG_GROUP_SUMMARY | Notification.FLAG_FOREGROUND_SERVICE)) == 0;
    }

    private static boolean sameChat(StatusBarNotification opened, StatusBarNotification other, long cutoff) {
        if (!message(other) || other.getPostTime() >= cutoff || other.getUid() != opened.getUid()
                || !other.getUser().equals(opened.getUser()) || opened.getKey().equals(other.getKey()))
            return false;
        Notification a = opened.getNotification(), b = other.getNotification();
        if (!a.contentIntent.equals(b.contentIntent) || !Objects.equals(a.getShortcutId(), b.getShortcutId()))
            return false;
        CharSequence title = a.extras.getCharSequence(Notification.EXTRA_TITLE);
        return !TextUtils.isEmpty(title) && TextUtils.equals(title, b.extras.getCharSequence(Notification.EXTRA_TITLE));
    }

    @SuppressWarnings("deprecation")
    private static void dismiss(NotificationListenerService svc, StatusBarNotification opened, Tap tap) {
        try {
            ActivityManager am = tap.context.getSystemService(ActivityManager.class);
            // A swipe or a failed launch must never fan out to other notifications.
            for (int i = 0; ; i++) {
                if (i >= 15 || SystemClock.elapsedRealtime() - tap.elapsed > 5500) {
                    Log.i("MistQS", "chat launch unconfirmed");
                    return;
                }
                Thread.sleep(120);
                List<ActivityManager.RunningTaskInfo> tasks = am.getRunningTasks(1);
                if (!tasks.isEmpty() && tasks.get(0).topActivity != null
                        && PKG.equals(tasks.get(0).topActivity.getPackageName())) break;
            }
            StatusBarNotification[] active = svc.getActiveNotifications();
            if (active == null) return;
            int count = 0;
            for (StatusBarNotification row : active) {
                if (!sameChat(opened, row, tap.time)) continue;
                // Recheck a reused key immediately before cancellation.
                StatusBarNotification[] now = svc.getActiveNotifications(new String[]{row.getKey()});
                if (now == null || now.length != 1 || !sameChat(opened, now[0], tap.time)
                        || now[0].getPostTime() != row.getPostTime()) continue;
                svc.cancelNotification(row.getKey());
                count++;
            }
            Log.i("MistQS", "chat siblings dismissed=" + count);
        } catch (Throwable t) { failure(t); }
    }

    private static void failure(Throwable t) {
        Log.w("MistQS", "chat dismissal skipped: " + t.getClass().getSimpleName());
        for (StackTraceElement frame : t.getStackTrace()) {
            if (frame.getClassName().startsWith(ChatDismiss.class.getName())) {
                Log.w("MistQS", "chat failure at " + frame);
                break;
            }
        }
    }
}
