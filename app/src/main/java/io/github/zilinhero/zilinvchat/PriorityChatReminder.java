package io.github.zilinhero.zilinvchat;

import android.app.NotificationManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.os.Build;
import android.os.SystemClock;
import android.os.VibrationAttributes;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.util.Log;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** Single worker and optional screen-off deadline wakeup. */
final class PriorityChatReminder {
    private static final String TAG = "ZilinPriority";
    private static final long INTERVAL = 300_000, ACTIVE_CHECK = 5_000, IDLE_CHECK = 15_000;
    private static final Object queueLock = new Object();
    private static final ThreadLocal<Boolean> ownQuery = new ThreadLocal<>();
    private static final ScheduledThreadPoolExecutor worker = new ScheduledThreadPoolExecutor(1, r -> {
        Thread t = new Thread(r, "ZilinPriority-reminder"); t.setDaemon(true); return t;
    });
    static { worker.setRemoveOnCancelPolicy(true); }
    private static final PriorityChatClock clock = new PriorityChatClock(INTERVAL);
    private static volatile Context app;
    private static volatile PriorityChatWakeup wakeup;
    private static volatile SharedPreferences settings;
    private static volatile ClassLoader hostLoader;
    private static volatile PriorityChatCompatibility mapping;
    private static String lastConfig="";
    private static final SharedPreferences.OnSharedPreferenceChangeListener configListener=(prefs,key)->{
        if(key==null||key.startsWith("priority_chat_"))signal();
    };
    private static ScheduledFuture<?> scheduled;
    private static long generation;
    private static String lastState = "";
    private static PriorityChatStore.Scope lastScope;
    private PriorityChatReminder() {}

    static boolean isOwnQuery() { return Boolean.TRUE.equals(ownQuery.get()); }
    static void init(Context context, SharedPreferences remote) {
        init(context,remote,PriorityChatCompatibility.forAdapter(WeChatCompatibility.Adapter.PLAY_8079));
    }
    static void init(Context context, SharedPreferences remote, PriorityChatCompatibility selected) {
        if(selected==null)return;
        if (app == null) {
            synchronized (queueLock) {
                if (app == null) {
                    app = context.getApplicationContext();
                    hostLoader=context.getClassLoader();
                    mapping=selected;
                    wakeup=PriorityChatWakeup.create(app,worker::execute);
                    PriorityChatLog.debug(TAG,"ENGINE_READY configurable=true wakeup="+(wakeup!=null));
                }
            }
        }
        if(settings!=remote){
            SharedPreferences previous=settings;settings=remote;
            try{if(previous!=null)previous.unregisterOnSharedPreferenceChangeListener(configListener);}catch(Throwable ignored){}
            try{if(remote!=null)remote.registerOnSharedPreferenceChangeListener(configListener);}catch(Throwable ignored){}
        }
        signal();
    }
    static void signal() { if (app != null) schedule(400); }
    private static void schedule(long delay) {
        synchronized (queueLock) {
            if (scheduled != null && !scheduled.isDone()) {
                if (scheduled.getDelay(TimeUnit.MILLISECONDS) <= delay) return;
                scheduled.cancel(false);
            }
            final long ticket = ++generation;
            scheduled = worker.schedule(() -> {
                synchronized (queueLock) {
                    if (ticket != generation) return;
                    scheduled = null;
                }
                runSample();
            }, Math.max(0, delay), TimeUnit.MILLISECONDS);
        }
    }
    // Only called from the same worker, including alarm delivery.
    static void sampleFromWakeup() { runSample(); }
    private static void runSample() {
        long next=IDLE_CHECK;
        try { next=sample(); }
        catch(Throwable t) { unavailable(t.getClass().getSimpleName()); }
        finally {
            PriorityChatWakeup w=wakeup;
            if(w!=null)try { w.reconcile(clock.deadline()); }
            catch(Throwable t){Log.w(TAG,"WAKEUP_RECONCILE_FAILED kind="+t.getClass().getSimpleName());}
        }
        if(next!=Long.MAX_VALUE)schedule(next);
    }
    private static void state(String s) {
        if (!s.equals(lastState)) { PriorityChatLog.debug(TAG,s); lastState = s; }
    }
    private static void stop(String reason) {
        if (clock.update(SystemClock.elapsedRealtime(), false) == PriorityChatClock.Action.STOP)
            PriorityChatLog.debug(TAG,"REMINDER_STOP reason=" + reason);
    }
    private static void unavailable(String kind) {
        stop("sourceUnavailable"); lastScope = null;
        state("ENGINE_UNAVAILABLE kind=" + kind);
    }
    private static long sample() throws Exception {
        Context context = app;
        if (context == null) return Long.MAX_VALUE;
        PriorityChatSettings config=PriorityChatSettings.read(settings);
        String configState="ENGINE_CONFIG enabled="+config.enabled+" minutes="+config.minutes+" pattern="+config.patternName()+" respectMute="+config.respectMute;
        if(!configState.equals(lastConfig)){PriorityChatLog.debug(TAG,configState);lastConfig=configState;}
        if(clock.setInterval(SystemClock.elapsedRealtime(),config.interval()))PriorityChatLog.debug(TAG,"INTERVAL_CHANGED minutes="+config.minutes);
        if(!config.enabled)stop("disabled");
        PriorityChatStore.Scope scope = PriorityChatStore.open(context);
        String token="";
        try{if(settings!=null)token=settings.getString(PriorityChatSettings.REQUEST,"");}catch(Throwable ignored){}
        if(scope!=null){ownQuery.set(true);try{PriorityChatManager.handle(context,scope,token);}finally{ownQuery.remove();}}
        if(!config.enabled)return IDLE_CHECK;
        if (scope == null) { unavailable("scope"); return IDLE_CHECK; }
        if (lastScope != scope) { stop("scopeChanged"); lastScope = scope; }
        Set<String> selected = PriorityChatStore.snapshot(scope);
        if (!PriorityChatStore.valid(scope)) { unavailable("scopeInvalid"); return IDLE_CHECK; }
        if (selected.isEmpty()) {
            stop("emptySelection"); state("ENGINE_STATE selected=0 pending=0"); return IDLE_CHECK;
        }
        int pending = countPending(scope, selected, config.respectMute);
        // Selection or account changed during the read: discard stale snapshot.
        synchronized (PriorityChatStore.class) {
            if (!PriorityChatStore.valid(scope)) { unavailable("scopeChangedDuringRead"); return IDLE_CHECK; }
            if (!selected.equals(PriorityChatStore.snapshot(scope))) return 400;
            PriorityChatSettings current=PriorityChatSettings.read(settings);
            if(!current.enabled){stop("disabled");return IDLE_CHECK;}
            if(current.minutes!=config.minutes||current.pattern!=config.pattern||current.respectMute!=config.respectMute)return 400;
            state("ENGINE_STATE selected=" + selected.size() + " pending=" + pending);
            long now = SystemClock.elapsedRealtime();
            PriorityChatClock.Action action = clock.update(now, pending > 0);
            if (action == PriorityChatClock.Action.START)
                PriorityChatLog.debug(TAG,"REMINDER_START pending="+pending+" nextSec="+config.minutes*60);
            else if (action == PriorityChatClock.Action.STOP)
                PriorityChatLog.debug(TAG,"REMINDER_STOP reason=allRead");
            else if (action == PriorityChatClock.Action.DUE) vibrate(context, pending,config);
        }
        if (pending == 0) return IDLE_CHECK;
        return Math.min(ACTIVE_CHECK, Math.max(1, clock.remaining(SystemClock.elapsedRealtime())));
    }
    private static int countPending(PriorityChatStore.Scope scope, Set<String> selected,boolean respectMute) throws Exception {
        List<Object> handles = PriorityChatStore.queryHandles(scope);
        Exception last = new IllegalStateException("NoHandle");
        ownQuery.set(true);
        try {
            for (Object db : handles) {
                try { return read(db,scope,selected,respectMute); }
                catch (Exception t) { last = t; }
            }
            throw last;
        } finally { ownQuery.remove(); }
    }
    private static int read(Object db, PriorityChatStore.Scope scope, Set<String> selected,boolean respectMute) throws Exception {
        if (!PriorityChatStore.matches(scope,db)) throw new IllegalStateException("WrongSource");
        Method raw = db.getClass().getMethod("rawQuery", String.class, Object[].class);
        List<String> ids = new ArrayList<>(selected);
        Set<String> pending = new HashSet<>(), seen = new HashSet<>();
        // Bound parameters only; never interpolate conversation IDs into SQL.
        for (int offset = 0; offset < ids.size(); offset += 100) {
            List<String> chunk = ids.subList(offset, Math.min(ids.size(),offset+100));
            String sql = "SELECT username, unReadCount, unReadMuteCount FROM rconversation WHERE username IN ("
                    + String.join(",",Collections.nCopies(chunk.size(),"?")) + ")";
            try (Cursor c = (Cursor)raw.invoke(db,sql,(Object)chunk.toArray(new Object[0]))) {
                int idCol=c.getColumnIndexOrThrow("username"), u=c.getColumnIndexOrThrow("unReadCount"), m=c.getColumnIndexOrThrow("unReadMuteCount");
                while(c.moveToNext()) {
                    String id=c.getString(idCol); long unread=c.getLong(u), muted=c.getLong(m);
                    if (!chunk.contains(id) || !seen.add(id) || c.isNull(u) || c.isNull(m) || unread<0 || muted<0)
                        throw new IllegalStateException("InvalidRow");
                    if (unread>0 || muted>0) pending.add(id);
                }
            }
        }
        // The native contact lookup can use WCDB too; perform it after closing cursors.
        if(respectMute){
            int unknown=0;
            for(java.util.Iterator<String> it=pending.iterator();it.hasNext();){
                String id=it.next();
                try{if(PriorityChatMute.muted(hostLoader,id,mapping))it.remove();}
                catch(Throwable failure){it.remove();unknown++;}
            }
            if(unknown>0)Log.w(TAG,"MUTE_LOOKUP_UNAVAILABLE skipped="+unknown);
        }
        return pending.size();
    }
    @SuppressWarnings("deprecation")
    private static void vibrate(Context context,int pending,PriorityChatSettings config) {
        try {
            NotificationManager nm=context.getSystemService(NotificationManager.class);
            AudioManager am=context.getSystemService(AudioManager.class);
            // Conservative system policy: no vibration in any active DND mode or silent ringer.
            if(nm==null || am==null || nm.getCurrentInterruptionFilter()!=NotificationManager.INTERRUPTION_FILTER_ALL
                    || am.getRingerMode()==AudioManager.RINGER_MODE_SILENT) {
                PriorityChatLog.debug(TAG,"VIBRATION_SKIPPED reason=systemPolicy pending="+pending); return;
            }
            Vibrator v;
            if (Build.VERSION.SDK_INT>=31) {
                VibratorManager manager=context.getSystemService(VibratorManager.class);
                v=manager==null?null:manager.getDefaultVibrator();
            } else v=context.getSystemService(Vibrator.class);
            if(v==null || !v.hasVibrator()) { Log.w(TAG,"VIBRATION_SKIPPED reason=noVibrator"); return; }
            VibrationEffect effect=VibrationEffect.createWaveform(config.waveform(),-1);
            if(Build.VERSION.SDK_INT>=33) v.vibrate(effect,new VibrationAttributes.Builder().setUsage(VibrationAttributes.USAGE_NOTIFICATION).build());
            else v.vibrate(effect,new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).build());
            PriorityChatLog.debug(TAG,"VIBRATION_REQUESTED pending="+pending+" pattern="+config.patternName()+" nextSec="+config.minutes*60);
        } catch(Throwable t) { Log.w(TAG,"VIBRATION_FAILED kind="+t.getClass().getSimpleName()); }
    }
}
