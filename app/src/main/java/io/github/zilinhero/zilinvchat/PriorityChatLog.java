package io.github.zilinhero.zilinvchat;

import android.util.Log;

/** Optional, metadata-only diagnostics; warnings remain available. */
final class PriorityChatLog {
    private PriorityChatLog() {}
    static void debug(String tag, String message) {
        if (Log.isLoggable(tag, Log.DEBUG)) Log.d(tag, message);
    }
}
