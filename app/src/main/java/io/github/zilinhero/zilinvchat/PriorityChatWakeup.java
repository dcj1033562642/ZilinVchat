package io.github.zilinhero.zilinvchat;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.util.Log;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/** One optional system wakeup at the actual reminder deadline, only with screen off.
 * The existing single worker owns all alarm state. No continuous wakelock. */
final class PriorityChatWakeup {
    private static final String TAG="ZilinPriority";
    private static final String ACTION="io.github.zilinhero.zilinvchat.PRIORITY_WAKEUP";
    private final Context context;
    private final AlarmManager alarms;
    private final PowerManager power;
    private final PendingIntent operation;
    private final Handler main=new Handler(Looper.getMainLooper());
    private long armed=-1;
    private boolean exact;
    private PriorityChatWakeup(Context c, Consumer<Runnable> dispatch) {
        context=c;
        alarms=c.getSystemService(AlarmManager.class);
        power=c.getSystemService(PowerManager.class);
        if(alarms==null||power==null)throw new IllegalStateException("MissingService");
        Intent intent=new Intent(ACTION).setPackage(c.getPackageName());
        operation=PendingIntent.getBroadcast(c,0x5a17,intent,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_CANCEL_CURRENT);
        BroadcastReceiver receiver=new BroadcastReceiver(){
            @Override public void onReceive(Context ctx,Intent received){
                String action=received.getAction();
                if(Intent.ACTION_SCREEN_ON.equals(action)||Intent.ACTION_SCREEN_OFF.equals(action)){
                    PriorityChatReminder.signal();return;
                }
                if(!ACTION.equals(action))return;
                final long receivedAt=SystemClock.elapsedRealtime();
                final PendingResult result=goAsync();
                PowerManager.WakeLock lock=null;
                try{lock=power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"ZilinVchat:PriorityDeadline");lock.acquire(8_000);}catch(Throwable t){Log.w(TAG,"WAKE_LOCK_UNAVAILABLE kind="+t.getClass().getSimpleName());}
                final PowerManager.WakeLock held=lock;
                AtomicBoolean finished=new AtomicBoolean();
                Runnable finish=()->{if(finished.compareAndSet(false,true)){try{if(held!=null&&held.isHeld())held.release();}catch(Throwable ignored){}finally{result.finish();}}};
                // Bound the broadcast lifetime even if the existing database worker is blocked.
                main.postDelayed(finish,8_000);
                try{dispatch.accept(()->{
                    try{
                        if(finished.get())return;
                        long due=armed;
                        if(due>=0&&receivedAt>=due)armed=-1;
                        PriorityChatLog.debug(TAG,"WAKEUP_FIRED idle="+power.isDeviceIdleMode()+" lateMs="+(due<0?-1:Math.max(0,receivedAt-due)));
                        PriorityChatReminder.sampleFromWakeup();
                    }finally{main.removeCallbacks(finish);finish.run();}
                });}catch(Throwable t){main.removeCallbacks(finish);finish.run();Log.w(TAG,"WAKEUP_DISPATCH_FAILED kind="+t.getClass().getSimpleName());}
            }
        };
        IntentFilter filter=new IntentFilter(ACTION);filter.addAction(Intent.ACTION_SCREEN_ON);filter.addAction(Intent.ACTION_SCREEN_OFF);
        if(Build.VERSION.SDK_INT>=33)c.registerReceiver(receiver,filter,Context.RECEIVER_NOT_EXPORTED);
        else c.registerReceiver(receiver,filter,c.getPackageName()+".permission.MM_MESSAGE",null);
        PriorityChatLog.debug(TAG,"WAKEUP_READY exactAllowed="+canExact()+" interactive="+power.isInteractive());
    }
    static PriorityChatWakeup create(Context context,Consumer<Runnable> dispatch){
        try{return new PriorityChatWakeup(context,dispatch);}catch(Throwable t){Log.w(TAG,"WAKEUP_UNAVAILABLE kind="+t.getClass().getSimpleName());return null;}
    }
    private boolean canExact(){try{return Build.VERSION.SDK_INT<31||alarms.canScheduleExactAlarms();}catch(Throwable ignored){return false;}}
    void reconcile(long deadline){
        if(deadline<0||power.isInteractive()){cancel();return;}
        boolean wantExact=canExact();
        if(armed==deadline)return;
        // Avoid repeatedly submitting overdue alarms while the worker is rechecking state.
        long trigger=Math.max(SystemClock.elapsedRealtime()+1000,deadline);
        try{
            if(wantExact){
                try{alarms.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP,trigger,operation);}
                catch(SecurityException revoked){wantExact=false;alarms.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP,trigger,operation);}
            }else alarms.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP,trigger,operation);
            armed=deadline;exact=wantExact;
            PriorityChatLog.debug(TAG,"WAKEUP_ARM mode="+(exact?"exact":"inexact")+" nextMs="+Math.max(0,trigger-SystemClock.elapsedRealtime())+" idle="+power.isDeviceIdleMode());
        }catch(Throwable t){cancel();Log.w(TAG,"WAKEUP_ARM_FAILED kind="+t.getClass().getSimpleName());}
    }
    private void cancel(){
        if(armed<0)return;
        try{alarms.cancel(operation);PriorityChatLog.debug(TAG,"WAKEUP_CANCEL");}catch(Throwable t){Log.w(TAG,"WAKEUP_CANCEL_FAILED kind="+t.getClass().getSimpleName());}
        finally{armed=-1;}
    }
}
