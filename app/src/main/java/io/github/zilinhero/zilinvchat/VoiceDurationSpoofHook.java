package io.github.zilinhero.zilinvchat;

import android.util.Log;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

/**
 * Patch only the declared int 'l' in f81.c1 as WeChat persists a NEW
 * outbound voice record. The record's audio bytes, sender and recipient are
 * left intact. Units are milliseconds, matching VoiceStorage's own schema.
 *
 * The precise class/method contract has been observed on WeChat 8.0.79:
 * f81.m1#u1(c1), f81.m1#v1(String,c1), f81.d1#x(c1).
 * We additionally require that this invocation originates in the verified
 * outgoing nk0 recording/sending path. Never touch received voice records.
 */
final class VoiceDurationSpoofHook {
    private static final String TAG = "ZilinVchat";
    private static int writes, skips;
    private VoiceDurationSpoofHook() {}

    static void beforeStorageWrite(Object candidate, int seconds, String method) {
        if (candidate == null || !VoiceCompatibility.current().record.equals(candidate.getClass().getName())) return;
        if (!VoiceDurationSpoofSettings.valid(seconds)) {
            // Spoof disabled: patch ONLY the native voice record matched to the
            // currently forwarding source and exact target, not other messages.
            VoiceRelayDurationBridge.applyIfMatch(candidate,method);
            return;
        }
        if (!outgoingStack()) return;
        try {
            Field duration = candidate.getClass().getDeclaredField("l");
            if (duration.getType()!=int.class || Modifier.isStatic(duration.getModifiers())) {
                logSkip("invalid_field_type"); return;
            }
            duration.setAccessible(true);
            int before = duration.getInt(candidate);
            // Only natural voice-length magnitudes. A negative or giant value
            // suggests a changed class schema: fail closed, don't corrupt it.
            if (before < 0 || before > 180_000) { logSkip("unexpected_prior_value"); return; }
            int expected = seconds*1000;
            if (before != expected) duration.setInt(candidate, expected);
            if (++writes <= 24) {
                Log.i(TAG,"VOICE_DURATION_APPLY method="+method+" seconds="+seconds
                        +" beforeEqual="+(before==expected)+" field="+VoiceCompatibility.current().record+".l"
                        +" readonlyAudio=true outboundOnly=true");
            }
        } catch (NoSuchFieldException error) { logSkip("field_missing"); }
        catch (Throwable error) { logSkip("field_access_"+error.getClass().getSimpleName()); }
    }

    private static boolean outgoingStack() {
        try {
            for (StackTraceElement f : Thread.currentThread().getStackTrace()) {
                String c=f.getClassName();
                if (VoiceCompatibility.current().isOutgoing(c))
                    return true;
            }
        } catch (Throwable ignored) {}
        return false;
    }
    private static void logSkip(String why) {
        if (++skips<=8) Log.w(TAG,"VOICE_DURATION_SKIP reason="+why+" no_mutation=true");
    }
}
