package io.github.zilinhero.zilinvchat;

import android.os.Handler;
import android.os.Looper;

/** Coalesces slider/text changes on the UI thread; never writes settings. */
final class PreviewRenderScheduler {
    private static final long INTERVAL_MS = 50L;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable render;
    private boolean pending, closed;
    private final Runnable dispatch = this::runPending;

    PreviewRenderScheduler(Runnable render) { this.render = render; }

    void request() {
        if (closed || pending) return;
        pending = true;
        handler.postDelayed(dispatch, INTERVAL_MS);
    }

    void renderNow() {
        if (closed) return;
        handler.removeCallbacks(dispatch);
        pending = false;
        render.run();
    }

    private void runPending() {
        pending = false;
        if (!closed) render.run();
    }

    void close() {
        closed = true;
        pending = false;
        handler.removeCallbacks(dispatch);
    }
}
