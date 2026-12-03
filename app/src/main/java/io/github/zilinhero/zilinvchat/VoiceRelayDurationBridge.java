package io.github.zilinhero.zilinvchat;

import android.os.SystemClock;
import android.util.Log;
import java.lang.reflect.Field;

/** Transaction-bound outgoing duration override for native voice forwarding only. */
final class VoiceRelayDurationBridge {
    private static final String TAG="ZilinVchat";
    private static final long TTL_MS=25_000L;
    private static int desiredMs;
    private static String recipient, recordingKey;
    private static long startedAt;
    private static int writes;
    private VoiceRelayDurationBridge() {}

    static synchronized void arm(int ms,String target) {
        cancel();
        if(ms<1 || ms>60_000 || target==null || target.isEmpty())return;
        desiredMs=ms;recipient=target;startedAt=SystemClock.elapsedRealtime();
        Log.i(TAG,"VOICE_RELAY_DURATION status=armed durationMs="+ms);
    }
    static synchronized void bindNativeState(Object state) {
        if(!active() || state==null)return;
        String to=strField(state,"a"), key=strField(state,"b");
        if(!recipient.equals(to) || key==null || key.length()<4 || key.length()>180)return;
        recordingKey=key;
        Log.i(TAG,"VOICE_RELAY_DURATION status=bound_native_record");
    }
    static synchronized boolean applyIfMatch(Object record,String method) {
        if(!active() || recordingKey==null || record==null
                || !VoiceCompatibility.current().record.equals(record.getClass().getName()))return false;
        String key=strField(record,"b");
        if(!recordingKey.equals(key))return false;
        String c=strField(record,"c"), x=strField(record,"x");
        if(!recipient.equals(c) && !recipient.equals(x))return false;
        try {
            Field duration=record.getClass().getDeclaredField("l");
            if(duration.getType()!=int.class)return false;
            duration.setAccessible(true);
            int old=duration.getInt(record);
            if(old<0 || old>180_000)return false;
            duration.setInt(record,desiredMs);
            if(++writes<=4)Log.i(TAG,"VOICE_RELAY_DURATION status=applied source=original"
                    +" method="+method+" durationMs="+desiredMs);
            return true;
        }catch(Throwable t){
            Log.w(TAG,"VOICE_RELAY_DURATION status=field_write_failed kind="+t.getClass().getSimpleName());
            return false;
        }
    }
    static synchronized void uploadSubmitted() {
        // Keep the exact target key for short asynchronous native DB writes.
        if(active())Log.i(TAG,"VOICE_RELAY_DURATION status=upload_submitted applied="+(writes>0));
    }
    static synchronized void cancel() {
        desiredMs=0;recipient=null;recordingKey=null;startedAt=0;writes=0;
    }
    private static boolean active() {
        if(desiredMs<=0 || startedAt<=0)return false;
        long age=SystemClock.elapsedRealtime()-startedAt;
        if(age<0 || age>TTL_MS) {cancel();return false;}
        return true;
    }
    private static String strField(Object obj,String key) {
        for(Class<?> c=obj==null?null:obj.getClass();c!=null && c!=Object.class;c=c.getSuperclass()) {
            try{Field f=c.getDeclaredField(key);f.setAccessible(true);Object v=f.get(obj);
                return v instanceof String ? (String)v:null;
            } catch(NoSuchFieldException ignored) { }
            catch(Throwable t){return null;}
        }
        return null;
    }
}
