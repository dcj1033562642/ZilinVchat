package io.github.zilinhero.zilinvchat;

import android.content.SharedPreferences;

/** Explicit opt-in: native voice forwarder; sends only after user selects a recipient. */
public final class VoiceForwardSettings {
    private VoiceForwardSettings() {}
    public static final String KEY = "voice_forward_probe_enabled";
    public static final boolean DEFAULT = false;
    public static boolean enabled(SharedPreferences preferences) {
        return preferences != null && preferences.getBoolean(KEY, DEFAULT);
    }
}
