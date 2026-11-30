package io.github.zilinhero.zilinvchat;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.util.Log;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/** Installs an exact-target, no-network typing-status blocker. */
final class TypingStatusHook {
    interface Installer { void install(Method target) throws Throwable; }
    private static final String TAG = "ZilinVchat";
    private static final AtomicBoolean STARTED = new AtomicBoolean();
    private static final AtomicBoolean ACTIVE = new AtomicBoolean();
    private static int blocked;
    private TypingStatusHook() {}

    static void maybeStart(Context context, ClassLoader loader, Installer installer) {
        if(context==null || loader==null || installer==null) return;
        try {
            if(!"com.tencent.mm".equals(context.getPackageName()))return;
            String process=android.app.Application.getProcessName();
            if(process!=null&&!"com.tencent.mm".equals(process))return;
            if(!STARTED.compareAndSet(false,true))return;
            ApplicationInfo info=context.getApplicationInfo();
            String main=info.sourceDir;
            String[] splits=info.splitSourceDirs;
            int extra=splits==null?0:splits.length;
            String[] apks=new String[1+extra];
            apks[0]=main;
            if(extra>0)System.arraycopy(splits,0,apks,1,extra);
            Thread worker=new Thread(()->discover(apks,loader,installer),"ZilinTypingStatusResolve");
            worker.setDaemon(true);
            worker.start();
            Log.i(TAG,"TYPING_BLOCK_DISCOVERY status=started mainProcess=true anchors=2");
        } catch(Throwable t){
            Log.w(TAG,"TYPING_BLOCK_DISCOVERY status=start_failed kind="+t.getClass().getSimpleName());
        }
    }

    private static void discover(String[] apks,ClassLoader loader,Installer installer){
        try{
            List<TypingDexFinder.Target> found=TypingDexFinder.scanPaths(apks);
            if(found.size()!=1) {
                Log.w(TAG,"TYPING_BLOCK_DISCOVERY status=unavailable candidates="+found.size()+" reason="+(found.isEmpty()?"anchors_not_found":"ambiguous"));
                return;
            }
            TypingDexFinder.Target t=found.get(0);
            Class<?> owner=Class.forName(t.className,false,loader);
            Method match=null;
            for(Method m:owner.getDeclaredMethods()){
                if(!m.getName().equals(t.methodName)||!descriptor(m).equals(t.descriptor))continue;
                if(match!=null){Log.w(TAG,"TYPING_BLOCK_DISCOVERY status=ambiguous_reflection");return;}
                match=m;
            }
            if(match==null){Log.w(TAG,"TYPING_BLOCK_DISCOVERY status=reflection_missing");return;}
            int flags=match.getModifiers();
            Class<?> ret=match.getReturnType();
            if(Modifier.isAbstract(flags)||Modifier.isNative(flags)||Modifier.isStatic(flags)
                    ||(ret!=void.class&&ret.isPrimitive())){
                Log.w(TAG,"TYPING_BLOCK_DISCOVERY status=unsupported_signature");return;
            }
            installer.install(match);
            ACTIVE.set(true);
            Log.i(TAG,"TYPING_BLOCK_HOOK status=ok anchor=MicroMsg.SignallingComponent target="+t.className+"#"+t.methodName+" desc="+t.descriptor);
        } catch(Throwable t){
            Log.w(TAG,"TYPING_BLOCK_HOOK status=failed kind="+t.getClass().getSimpleName());
        }
    }

    private static String descriptor(Method m){
        StringBuilder b=new StringBuilder("(");
        for(Class<?> p:m.getParameterTypes())b.append(type(p));
        return b.append(')').append(type(m.getReturnType())).toString();
    }
    private static String type(Class<?> c){
        if(c==void.class)return "V";
        if(c==boolean.class)return "Z";
        if(c==byte.class)return "B";
        if(c==char.class)return "C";
        if(c==short.class)return "S";
        if(c==int.class)return "I";
        if(c==long.class)return "J";
        if(c==float.class)return "F";
        if(c==double.class)return "D";
        if(c.isArray())return c.getName().replace('.','/');
        return "L"+c.getName().replace('.','/')+";";
    }
    static void blocked(){
        if(!ACTIVE.get())return;
        int n=++blocked;
        if(n<=8)Log.i(TAG,"TYPING_BLOCK_EVENT suppressed=true outgoingOnly=true count="+n);
    }
}
