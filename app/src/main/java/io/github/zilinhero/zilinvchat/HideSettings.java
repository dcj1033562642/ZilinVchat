package io.github.zilinhero.zilinvchat;

import android.content.SharedPreferences;

/** Settings names are shared by the companion app and the injected module. */
public final class HideSettings {
    private HideSettings() {}

    public static final String LOCAL_PREFS = "zilin_local_settings";
    public static final String REMOTE_GROUP = "zilin_hide_me_v1";

    public static final String[] KEYS = {
            "hide_moments", "hide_works", "hide_stickers", "hide_shop_cards"
    };
    public static final String[] TITLES = {
            "朋友圈", "作品", "表情", "小店与卡包"
    };
    public static final String[] DESCRIPTIONS = {
            "隐藏「我的」页面中的朋友圈入口",
            "隐藏「我的」页面中的作品入口",
            "隐藏「我的」页面中的表情入口",
            "隐藏「我的」页面中的小店与卡包入口"
    };
    public static final boolean[] DEFAULTS = {false, false, false, true};

    public static boolean enabled(SharedPreferences preferences, int index) {
        if (preferences == null) return DEFAULTS[index];
        return preferences.getBoolean(KEYS[index], DEFAULTS[index]);
    }

    /** Returns a Me-page feature index (0..3), or -1 if unrelated. */
    public static int featureForLabel(String label) {
        if (label == null) return -1;
        String s = label.trim();
        if ("朋友圈".equals(s)) return 0;
        if ("作品".equals(s)) return 1;
        if ("表情".equals(s)) return 2;
        if ("小店与卡包".equals(s) || "卡包".equals(s) || "卡券".equals(s)
                || "Cards & Offers".equalsIgnoreCase(s)) return 3;
        return -1;
    }
}
