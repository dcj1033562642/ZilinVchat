package io.github.zilinhero.zilinvchat;

import android.content.SharedPreferences;

/** Opt-in: prevent publishing OUR typing indicator, not the other person's. */
public final class TypingStatusSettings {
    private TypingStatusSettings() {}
    public static final String KEY = "typing_status_hidden";
    public static boolean enabled(SharedPreferences prefs) {
        return prefs != null && prefs.getBoolean(KEY, false);
    }
}
