package io.github.zilinhero.zilinvchat;

import android.content.Context;
import android.os.SystemClock;
import android.util.Log;
import java.util.concurrent.atomic.AtomicBoolean;

/** WeChat main process: only an asynchronous local lifecycle signal. No network or UUID. */
final class UsageStatsForeground {
    private static final AtomicBoolean busy = new AtomicBoolean();
    private static long lastSignal = -1;
    private UsageStatsForeground() {}

    static synchronized void resumed(Context context) {
        long now = SystemClock.elapsedRealtime();
        if (lastSignal >= 0 && now - lastSignal < 1000) return;
        if (!busy.compareAndSet(false, true)) return;
        lastSignal = now;
        try {
            final Context app = context.getApplicationContext();
            if (app == null) { busy.set(false); return; }
            new Thread(() -> {
                try {
                    app.getContentResolver().call(android.net.Uri.parse("content://io.github.zilinhero.zilinvchat.usage_stats"), "foreground", null, null);
                } catch (Throwable t) {
                    Log.w("ZilinVchat", "USAGE_STATS_SIGNAL_FAILED kind=" + t.getClass().getSimpleName());
                } finally { busy.set(false); }
            }, "ZilinStatsSignal").start();
        } catch (Throwable t) { busy.set(false); }
    }
}
