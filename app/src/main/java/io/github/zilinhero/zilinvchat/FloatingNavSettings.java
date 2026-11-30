package io.github.zilinhero.zilinvchat;

import android.content.SharedPreferences;

/** Floating native tab appearance, synchronized across the module and WeChat. */
public final class FloatingNavSettings {
    private FloatingNavSettings() {}
    public static final String KEY = "floating_bottom_nav";
    public static final boolean DEFAULT = false;

    public static final String KEY_ALPHA_PERCENT = "floating_nav_alpha_percent";
    public static final String KEY_SCALE_PERCENT = "floating_nav_scale_percent";
    public static final int DEFAULT_ALPHA_PERCENT = 50;
    public static final int DEFAULT_SCALE_PERCENT = 50;
    public static final int MIN_ALPHA_PERCENT = 0;
    public static final int MAX_ALPHA_PERCENT = 100;
    public static final int MIN_SCALE_PERCENT = 10;
    public static final int MAX_SCALE_PERCENT = 200;

    public static boolean enabled(SharedPreferences preferences) {
        return preferences != null && preferences.getBoolean(KEY, DEFAULT);
    }

    public static int clampAlpha(int value) {
        return Math.max(MIN_ALPHA_PERCENT, Math.min(MAX_ALPHA_PERCENT, value));
    }

    public static int clampScale(int value) {
        return Math.max(MIN_SCALE_PERCENT, Math.min(MAX_SCALE_PERCENT, value));
    }

    public static int alphaPercent(SharedPreferences preferences) {
        if (preferences == null) return DEFAULT_ALPHA_PERCENT;
        try { return clampAlpha(preferences.getInt(KEY_ALPHA_PERCENT, DEFAULT_ALPHA_PERCENT)); }
        catch (ClassCastException invalid) { return DEFAULT_ALPHA_PERCENT; }
    }

    public static int scalePercent(SharedPreferences preferences) {
        if (preferences == null) return DEFAULT_SCALE_PERCENT;
        try { return clampScale(preferences.getInt(KEY_SCALE_PERCENT, DEFAULT_SCALE_PERCENT)); }
        catch (ClassCastException invalid) { return DEFAULT_SCALE_PERCENT; }
    }
}
