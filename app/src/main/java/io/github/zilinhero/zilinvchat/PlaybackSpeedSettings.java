package io.github.zilinhero.zilinvchat;

import android.content.SharedPreferences;

public final class PlaybackSpeedSettings {
    private PlaybackSpeedSettings() {}
    public static final String KEY_VOICE = "default_voice_speed_2x";
    public static final String KEY_VIDEO = "default_video_speed_2x";
    public static boolean voiceEnabled(SharedPreferences p) {
        return p != null && p.getBoolean(KEY_VOICE, false);
    }
    public static boolean videoEnabled(SharedPreferences p) {
        return p != null && p.getBoolean(KEY_VIDEO, false);
    }
}
