package io.github.zilinhero.zilinvchat;

import android.content.SharedPreferences;

/** One-click read-all control; appearance defaults exactly match Phase 3.9.51. */
public final class ReadAllSettings {
    private ReadAllSettings() {}
    public static final String KEY = "mark_all_read_enabled";
    public static final boolean DEFAULT = false;

    public static final String KEY_ALPHA_PERCENT = "mark_all_read_alpha_percent";
    public static final String KEY_SCALE_PERCENT = "mark_all_read_scale_percent";
    public static final String KEY_RIGHT_DP = "mark_all_read_right_margin_dp";
    public static final String KEY_BOTTOM_DP = "mark_all_read_bottom_margin_dp";

    // The existing button: 88 x 34 dp, 50% opacity, at END 12dp / BOTTOM 108dp.
    public static final int DEFAULT_ALPHA_PERCENT = 50;
    public static final int DEFAULT_SCALE_PERCENT = 100;
    public static final int DEFAULT_RIGHT_DP = 12;
    public static final int DEFAULT_BOTTOM_DP = 108;

    public static final int MIN_ALPHA_PERCENT = 0;
    public static final int MAX_ALPHA_PERCENT = 100;
    public static final int MIN_SCALE_PERCENT = 10;
    public static final int MAX_SCALE_PERCENT = 200;
    public static final int MIN_RIGHT_DP = 0;
    public static final int MAX_RIGHT_DP = 400;
    public static final int MIN_BOTTOM_DP = 0;
    public static final int MAX_BOTTOM_DP = 800;

    public static boolean enabled(SharedPreferences preferences) {
        return preferences != null && preferences.getBoolean(KEY, DEFAULT);
    }
    public static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
    private static int readInt(SharedPreferences p, String key, int fallback, int min, int max) {
        if (p == null) return fallback;
        try { return clamp(p.getInt(key, fallback), min, max); }
        catch (ClassCastException invalid) { return fallback; }
    }
    public static int alphaPercent(SharedPreferences p) {
        return readInt(p, KEY_ALPHA_PERCENT, DEFAULT_ALPHA_PERCENT, MIN_ALPHA_PERCENT, MAX_ALPHA_PERCENT);
    }
    public static int scalePercent(SharedPreferences p) {
        return readInt(p, KEY_SCALE_PERCENT, DEFAULT_SCALE_PERCENT, MIN_SCALE_PERCENT, MAX_SCALE_PERCENT);
    }
    public static int rightDp(SharedPreferences p) {
        return readInt(p, KEY_RIGHT_DP, DEFAULT_RIGHT_DP, MIN_RIGHT_DP, MAX_RIGHT_DP);
    }
    public static int bottomDp(SharedPreferences p) {
        return readInt(p, KEY_BOTTOM_DP, DEFAULT_BOTTOM_DP, MIN_BOTTOM_DP, MAX_BOTTOM_DP);
    }
}
