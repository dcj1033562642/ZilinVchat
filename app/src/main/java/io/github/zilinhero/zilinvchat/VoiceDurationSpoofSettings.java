package io.github.zilinhero.zilinvchat;

import android.content.SharedPreferences;

/** Separate opt-in for the displayed duration of NEW outgoing voice messages. */
public final class VoiceDurationSpoofSettings {
    private VoiceDurationSpoofSettings() {}
    public static final String KEY_ENABLED = "voice_duration_spoof_enabled";
    public static final String KEY_SECONDS = "voice_duration_spoof_seconds";
    public static final int DEFAULT_SECONDS = 10;
    public static boolean enabled(SharedPreferences p) {
        return p != null && p.getBoolean(KEY_ENABLED, false);
    }
    public static int seconds(SharedPreferences p) {
        try {
            int v = p == null ? DEFAULT_SECONDS : p.getInt(KEY_SECONDS, DEFAULT_SECONDS);
            return valid(v) ? v : DEFAULT_SECONDS;
        } catch (Throwable ignored) { return DEFAULT_SECONDS; }
    }
    public static boolean valid(int v) { return v >= 1 && v <= 60; }
    public static int parse(String s) {
        if (s == null) return -1;
        s=s.trim();
        if (s.isEmpty() || s.length() > 2) return -1;
        for (int i=0;i<s.length();i++) if(s.charAt(i)<'0'||s.charAt(i)>'9')return -1;
        try { int v=Integer.parseInt(s); return valid(v)?v:-1; }
        catch(NumberFormatException e){return -1;}
    }
}
