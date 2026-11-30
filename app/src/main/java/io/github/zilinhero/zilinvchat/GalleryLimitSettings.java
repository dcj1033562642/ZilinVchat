package io.github.zilinhero.zilinvchat;

import android.content.SharedPreferences;

/** Separate switch for the experimental gallery selection-cap adapter. */
public final class GalleryLimitSettings {
    private GalleryLimitSettings() {}

    public static final String KEY = "allow_more_than_nine_images";
    public static final boolean DEFAULT = true;
    public static final int TARGET_CAP = 99;

    public static boolean enabled(SharedPreferences prefs) {
        return prefs == null ? DEFAULT : prefs.getBoolean(KEY, DEFAULT);
    }
}
