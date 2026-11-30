package io.github.zilinhero.zilinvchat;

import android.content.SharedPreferences;

/** Independent feature settings. Use the existing libxposed remote-preferences group. */
public final class WxidSettings {
    private WxidSettings() {}

    public static final String KEY = "show_friend_wxid";
    public static final boolean DEFAULT = true;

    public static boolean enabled(SharedPreferences prefs) {
        return prefs == null ? DEFAULT : prefs.getBoolean(KEY, DEFAULT);
    }
}
