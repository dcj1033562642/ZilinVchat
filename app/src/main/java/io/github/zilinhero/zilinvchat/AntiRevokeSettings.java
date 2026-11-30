package io.github.zilinhero.zilinvchat;

import android.content.SharedPreferences;

/** Opt-in local anti-revoke. This is not a backup and cannot recover past recalls. */
public final class AntiRevokeSettings {
    private AntiRevokeSettings() {}
    public static final String KEY = "anti_revoke_enabled";
    public static boolean enabled(SharedPreferences prefs) {
        return prefs != null && prefs.getBoolean(KEY, false);
    }
}
