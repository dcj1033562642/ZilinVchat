package io.github.zilinhero.zilinvchat;

import java.io.File;
import java.lang.ref.WeakReference;
import java.lang.reflect.Field;

/** Source / outgoing file association; no file access or modification here. */
final class VoiceSourceFileBridgeProbe {
    private static WeakReference<Object> selected = new WeakReference<>(null);
    private static String incomingPath;
    private static String outgoingPath;
    private static long lastPlayedId = -1;
    private static String lastPlayedPath;
    private static boolean linked;
    private VoiceSourceFileBridgeProbe() { }

    static synchronized void select(Object message) {
        if (!voice34(message)) {
            selected = new WeakReference<>(null);
            incomingPath = null;
            linked = false;
            return;
        }
        Object previous = selected.get();
        if (previous != message && !sameMsgId(previous,message)) {
            incomingPath = null;
            linked = false;
        }
        Object id = field(message,"field_msgId");
        if (id instanceof Number && ((Number)id).longValue()>0
                && ((Number)id).longValue()==lastPlayedId && lastPlayedPath!=null) {
            incomingPath = lastPlayedPath;
            linked = true;
        }
        selected = new WeakReference<>(message);
    }

    static synchronized void playback(Object message, Object rawPath, Object ignoredSelected) {
        if (!(rawPath instanceof String) || !voice34(message)) return;
        File file = new File((String) rawPath);
        if (!file.isAbsolute()) return;
        Object id = field(message,"field_msgId");
        if (id instanceof Number && ((Number)id).longValue()>0) {
            lastPlayedId = ((Number)id).longValue();
            lastPlayedPath = file.getAbsolutePath();
        }
        Object target=selected.get();
        if (target!=null && (target==message || sameMsgId(target,message))) {
            incomingPath = file.getAbsolutePath();
            linked = true;
        }
    }

    static synchronized void recorderStart(Object rawPath) {
        outgoingPath = rawPath instanceof String ? (String)rawPath : null;
    }
    static synchronized File currentRecordingFile() { return absolute(outgoingPath); }
    static synchronized File forwardSource() {
        Object message = selected.get();
        File file = absolute(incomingPath);
        Object sent = field(message,"field_isSend");
        return linked && voice34(message) && sent instanceof Number
                && (((Number)sent).intValue()==0 || ((Number)sent).intValue()==1)
                && file!=null && file.isFile() && file.canRead()
                ? file : null;
    }
    private static File absolute(String path) {
        if (path==null || path.isEmpty()) return null;
        File file=new File(path);
        return file.isAbsolute() ? file : null;
    }
    private static boolean voice34(Object message) {
        Object type=field(message,"field_type");
        return type instanceof Number && ((Number)type).intValue()==34;
    }
    private static boolean sameMsgId(Object a,Object b) {
        Object x=field(a,"field_msgId"), y=field(b,"field_msgId");
        return x instanceof Number && y instanceof Number && ((Number)x).longValue()>0
                && ((Number)x).longValue()==((Number)y).longValue();
    }
    private static Object field(Object object,String name) {
        if(object==null)return null;
        for(Class<?> c=object.getClass();c!=null && c!=Object.class;c=c.getSuperclass()) {
            try { Field f=c.getDeclaredField(name); f.setAccessible(true); return f.get(object); }
            catch(NoSuchFieldException ignored) { }
            catch(Throwable ignored) { return null; }
        }
        return null;
    }
}
