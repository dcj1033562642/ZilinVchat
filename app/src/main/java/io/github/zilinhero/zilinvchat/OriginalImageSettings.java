package io.github.zilinhero.zilinvchat;

import android.content.SharedPreferences;

/** Default-original image sending; shares the existing local/remote settings group. */
public final class OriginalImageSettings {
    private OriginalImageSettings() {}

    public static final String KEY = "default_original_image";
    public static final boolean DEFAULT = true;

    public static boolean enabled(SharedPreferences preferences) {
        return preferences == null ? DEFAULT : preferences.getBoolean(KEY, DEFAULT);
    }
}
