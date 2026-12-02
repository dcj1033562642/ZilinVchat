package io.github.zilinhero.zilinvchat;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import java.lang.reflect.Method;
import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Host-private, account-scoped preferences. No message DB writes.
 * A second core DB path invalidates this process until restart; never guess the account.
 * All store operations are serialized; no IDs, paths, or account hashes in logs. */
final class PriorityChatStore {
    private static final String TAG = "ZilinPriority";
    private static final String KEY = "selected_ids_v1";
    private static final ChatExportSourceGuard source = new ChatExportSourceGuard();
    private static final List<WeakReference<Object>> handles = new ArrayList<>();
    private static volatile Method pathMethod;
    private static Scope active;
    private static String scopeName;
    private static boolean writeFailed;
    private PriorityChatStore() {}

    static final class Scope {
        private final SharedPreferences prefs;
        private Set<String> ids;
        private Scope(SharedPreferences prefs, Set<String> ids) {
            this.prefs = prefs; this.ids = ids;
        }
    }

    static void capture(Object db) {
        if (db == null) return;
        try {
            Method m = pathMethod;
            if (m == null || !m.getDeclaringClass().isInstance(db)) {
                m = db.getClass().getMethod("getPath"); pathMethod = m;
            }
            Object raw = m.invoke(db);
            if (!(raw instanceof String)) return;
            String path = (String) raw;
            if (!ChatExportSourceGuard.isCorePath(path)) return;
            synchronized (PriorityChatStore.class) {
                if (source.ambiguous()) return;
                boolean first = source.unbound();
                if (!source.observe(path)) {
                    active = null; scopeName = null; handles.clear();
                    Log.w(TAG, "STORE_SCOPE_AMBIGUOUS restartRequired=true"); PriorityChatReminder.signal(); return;
                }
                if (first) {
                    scopeName = "zilinvchat_priority_" + hash(path);
                    PriorityChatLog.debug(TAG, "STORE_SCOPE_READY core=true"); PriorityChatReminder.signal();
                }
                for (int i=handles.size()-1;i>=0;i--) {
                    Object old=handles.get(i).get();
                    if (old==null || old==db) handles.remove(i);
                }
                handles.add(new WeakReference<>(db));
                while (handles.size()>8) handles.remove(0);
            }
        } catch (Throwable t) { /* Never disrupt WeChat. */ }
    }

    private static String hash(String text) throws Exception {
        byte[] bytes=MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
        StringBuilder out=new StringBuilder(64);
        for (byte b:bytes) { int v=b&255; out.append(Character.forDigit(v>>>4,16)).append(Character.forDigit(v&15,16)); }
        return out.toString();
    }

    private static boolean usable() {
        if (source.ambiguous() || scopeName==null || writeFailed) return false;
        for (int i=handles.size()-1;i>=0;i--) {
            Object db=handles.get(i).get();
            if (db==null) { handles.remove(i); continue; }
            try { if (Boolean.TRUE.equals(db.getClass().getMethod("isOpen").invoke(db))) return true; }
            catch (Throwable ignored) { }
        }
        return false;
    }

    static synchronized Scope open(Context context) {
        if (!usable()) return null;
        if (active!=null) return active;
        try {
            SharedPreferences prefs=context.getApplicationContext().getSharedPreferences(scopeName, Context.MODE_PRIVATE);
            Set<String> stored=prefs.getStringSet(KEY, Collections.emptySet());
            Set<String> copy=new LinkedHashSet<>();
            if (stored!=null) for (String id:stored) {
                if (id==null || id.trim().isEmpty() || id.length()>512) throw new IllegalStateException("invalid stored selection");
                copy.add(id);
            }
            active=new Scope(prefs,copy);
            PriorityChatLog.debug(TAG,"STORE_LOADED selectedCount="+copy.size());
            return active;
        } catch (Throwable t) {
            Log.w(TAG,"STORE_LOAD_FAILED kind="+t.getClass().getSimpleName()); return null;
        }
    }

    static synchronized String scopeToken(Scope scope) throws Exception {
        if(!valid(scope))throw new IllegalStateException("InvalidScope");return hash("manager-v1:"+scopeName);
    }
    static synchronized String entryToken(Scope scope,String id) throws Exception {
        return hash(scopeToken(scope)+":"+id);
    }
    static synchronized boolean valid(Scope scope) { return scope!=null && scope==active && usable(); }
    static synchronized boolean contains(Scope scope,String id) { return valid(scope) && scope.ids.contains(id); }
    static synchronized Set<String> snapshot(Scope scope) {
        return valid(scope) ? new LinkedHashSet<>(scope.ids) : Collections.emptySet();
    }

    static synchronized List<Object> queryHandles(Scope scope) {
        List<Object> result = new ArrayList<>();
        if (!valid(scope)) return result;
        for (int i=handles.size()-1;i>=0;i--) {
            Object db=handles.get(i).get(); if (db!=null) result.add(db);
        }
        return result;
    }
    static synchronized boolean matches(Scope scope,Object db) {
        if (!valid(scope) || db==null) return false;
        try {
            return source.matches((String)db.getClass().getMethod("getPath").invoke(db))
                    && Boolean.TRUE.equals(db.getClass().getMethod("isOpen").invoke(db));
        } catch (Throwable ignored) { return false; }
    }

    static synchronized boolean set(Scope scope,String id,boolean checked) {
        if (!valid(scope) || id==null || id.trim().isEmpty() || id.length()>512) return false;
        Set<String> next=new LinkedHashSet<>(scope.ids);
        boolean changed=checked ? next.add(id) : next.remove(id);
        if (!changed) return true;
        try {
            if (!scope.prefs.edit().putStringSet(KEY,new LinkedHashSet<>(next)).commit()) throw new IllegalStateException("commit failed");
            scope.ids=next;
            PriorityChatLog.debug(TAG,"STORE_SAVED selectedCount="+next.size()); PriorityChatReminder.signal(); return true;
        } catch (Throwable t) {
            // Android may update its in-memory preferences even on commit failure.
            // Block further use rather than claiming persistence succeeded.
            writeFailed=true; active=null;
            Log.w(TAG,"STORE_SAVE_FAILED restartRequired=true kind="+t.getClass().getSimpleName()); PriorityChatReminder.signal(); return false;
        }
    }
}
