package io.github.zilinhero.zilinvchat;

import android.util.Log;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Read-only local metadata for the exact selected voice. No message contents in logs. */
final class VoiceRelaySourceMetadata {
    private static final String TAG="ZilinVchat";
    private static final Pattern XML_LENGTH=Pattern.compile(
            "\\bvoicelength\\s*=\\s*[\"']([0-9]{1,6})[\"']",Pattern.CASE_INSENSITIVE);
    private VoiceRelaySourceMetadata() {}

    static int durationMs(Object message) {
        if (!isVoice(message))return -1;
        Object rawKey=field(message,"field_imgPath");
        if (rawKey instanceof String) {
            String key=(String)rawKey;
            if (key.length()>=6 && key.length()<=180 && key.indexOf('/')<0 && key.indexOf('\\')<0) {
                try {
                    ClassLoader loader=message.getClass().getClassLoader();
                    Class<?> store=Class.forName(VoiceCompatibility.current().logic,false,loader);
                    Method lookup=store.getDeclaredMethod("k",String.class);
                    if (Modifier.isStatic(lookup.getModifiers())) {
                        lookup.setAccessible(true);
                        Object record=lookup.invoke(null,key);
                        if (record!=null && VoiceCompatibility.current().record.equals(record.getClass().getName())) {
                            Object ms=field(record,"l");
                            if(ms instanceof Number && valid(((Number)ms).intValue())) {
                                Log.i(TAG,"VOICE_SOURCE_DURATION status=ok source=native_voice_record");
                                return ((Number)ms).intValue();
                            }
                        }
                    }
                }catch(Throwable t) {
                    Log.i(TAG,"VOICE_SOURCE_DURATION status=native_lookup_unavailable kind="
                            + t.getClass().getSimpleName());
                }
            }
        }
        Object content=field(message,"field_content");
        if (content instanceof String) {
            String body=(String)content;
            // Only source voice XML. Never print, persist or transmit body.
            if (body.length()<=20000 && body.contains("<voicemsg")) {
                Matcher matcher=XML_LENGTH.matcher(body);
                if (matcher.find()) {
                    try {
                        int ms=Integer.parseInt(matcher.group(1));
                        if(valid(ms)) {
                            Log.i(TAG,"VOICE_SOURCE_DURATION status=ok source=voice_xml");
                            return ms;
                        }
                    }catch(NumberFormatException ignored) { }
                }
            }
        }
        Log.w(TAG,"VOICE_SOURCE_DURATION status=unavailable invalidOrMissing=true");
        return -1;
    }
    private static boolean valid(int ms) { return ms>=1 && ms<=60_000; }
    private static boolean isVoice(Object msg) {
        if (msg==null || !VoiceCompatibility.current().message.equals(msg.getClass().getName()))return false;
        Object type=field(msg,"field_type"), sent=field(msg,"field_isSend");
        return type instanceof Number && ((Number)type).intValue()==34
                && sent instanceof Number
                && (((Number)sent).intValue()==0 || ((Number)sent).intValue()==1);
    }
    private static Object field(Object obj,String name) {
        for(Class<?> c=obj==null?null:obj.getClass();c!=null && c!=Object.class;c=c.getSuperclass()) {
            try{Field f=c.getDeclaredField(name);f.setAccessible(true);return f.get(obj);}
            catch(NoSuchFieldException ignored) { }
            catch(Throwable ignored) { return null; }
        }
        return null;
    }
}
