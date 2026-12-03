package io.github.zilinhero.zilinvchat;

import android.app.Activity;
import android.content.Context;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/**
 * Phase 3.9.45: obtain a *real* xm.y0 instance when WeChat has not yet
 * initialized its voice-input UI. Always prefer pre-existing WeChat objects.
 *
 * Only native class metadata and live object references are used: we do not
 * invent message identifiers, synthesize touch input, patch WeChat fields or
 * call unknown factories. On-demand constructors are attempted ONLY if every
 * parameter is backed by a concrete object of the requested type. No nulls
 * are guessed for unknown collaborators.
 */
final class VoiceRelayControllerResolver {
    private static final String TAG = "ZilinVchat";
    private static final int MAX_VISITS = 500;
    private static final int MAX_DEPTH = 5;
    private static final int MAX_VIEWS = 2800;

    private VoiceRelayControllerResolver() { }

    static Object resolve(Activity activity, ClassLoader loader) {
        if (activity == null) {
            log("VOICE_NATIVE_CONTROLLER status=unavailable reason=context_missing");
            return null;
        }
        try {
            Class<?> nativeClass = null;
            Throwable firstError = null;
            if (loader != null) {
                try { nativeClass = Class.forName(VoiceCompatibility.current().controller, false, loader); }
                catch (Throwable t) { firstError = t; }
            }
            if (nativeClass == null) {
                try {
                    // An Activity-owned loader may differ from the loader used
                    // during an early Xposed lifecycle callback.
                    nativeClass = Class.forName(VoiceCompatibility.current().controller, false, activity.getClassLoader());
                    log("VOICE_NATIVE_CONTROLLER status=loader_fallback_ok");
                } catch (Throwable t) {
                    log("VOICE_NATIVE_CONTROLLER status=unavailable reason=class_not_found"
                            + " primary=" + (firstError == null ? "missing" : firstError.getClass().getSimpleName())
                            + " activity=" + t.getClass().getSimpleName());
                    return null;
                }
            }
            Object existing=staticInstance(nativeClass);
            if(existing!=null){
                log("VOICE_NATIVE_CONTROLLER status=ready source=static_instance");
                return existing;
            }
            // The chat may keep its recorder in a non-view controller (e.g.
            // h4 or chatting components), not directly inside ChatFooter.
            existing=findInUi(activity,nativeClass);
            if(existing!=null){
                log("VOICE_NATIVE_CONTROLLER status=ready source=chat_components");
                return existing;
            }
            Constructor<?>[] ctors=nativeClass.getDeclaredConstructors();
            java.util.Arrays.sort(ctors,java.util.Comparator.comparingInt(Constructor::getParameterCount));
            int attempt=0;
            for(Constructor<?> c:ctors){
                Class<?>[] types=c.getParameterTypes();
                log("VOICE_NATIVE_CONTROLLER_CTOR argc="+types.length+" types="+types(types));
                if(types.length>3) continue;
                Object[] args=new Object[types.length];
                boolean resolvable=true;
                for(int i=0;i<types.length;i++){
                    Class<?> t=types[i];
                    if(t==Context.class || t==android.content.ContextWrapper.class || t.isInstance(activity)) {
                        args[i]=activity;
                    } else if (t==boolean.class && types.length==2 && types[0]==Context.class
                            && i==1) {
                        // WeChat 8.0.79 (versionCode 3183) exposes EXACTLY
                        // xm.y0(Context, boolean). Phase 3.9.44 accidentally
                        // rejected this primitive, hence attempted=0.
                        // Use an explicit, single default false mode; do not
                        // try both modes or guess for any other primitive.
                        args[i]=Boolean.FALSE;
                        log("VOICE_NATIVE_CONTROLLER_FLAG value=false source=explicit_default "
                                +"signature=xm.y0(Context,boolean) semantics=unverified");
                    } else if(t.isPrimitive() || t==Object.class || t==String.class || t.isArray()
                            || t.getName().startsWith("java.")) {
                        resolvable=false;break;
                    } else {
                        args[i]=findInUi(activity,t);
                    }
                    if(args[i]==null){resolvable=false;break;}
                }
                if(!resolvable) continue;
                try {
                    c.setAccessible(true);
                    attempt++;
                    Object result=c.newInstance(args);
                    if(nativeClass.isInstance(result)){
                        log("VOICE_NATIVE_CONTROLLER status=ready source=native_constructor argc="+types.length);
                        return result;
                    }
                }catch(Throwable t){
                    Throwable reason=t instanceof java.lang.reflect.InvocationTargetException && t.getCause()!=null
                            ?t.getCause():t;
                    log("VOICE_NATIVE_CONTROLLER status=ctor_failed kind="+reason.getClass().getSimpleName());
                }
            }
            log("VOICE_NATIVE_CONTROLLER status=unavailable reason=constructors_unresolved count="+ctors.length+" attempted="+attempt);
        }catch(Throwable t){
            log("VOICE_NATIVE_CONTROLLER status=unavailable reason=class_error kind="+t.getClass().getSimpleName());
        }
        return null;
    }

    private static Object staticInstance(Class<?> type){
        for(Class<?> c=type;c!=null && c!=Object.class;c=c.getSuperclass()) {
            for(Field f:c.getDeclaredFields()) {
                if(!Modifier.isStatic(f.getModifiers()) || !type.isAssignableFrom(f.getType()))continue;
                try {f.setAccessible(true);Object v=f.get(null);if(type.isInstance(v))return v;}
                catch(Throwable ignored) { }
            }
        }
        return null;
    }

    /** Return an actual live object, never a newly fabricated chat component. */
    static Object findInUi(Activity a,Class<?> wanted) {
        if(a==null || wanted==null)return null;
        if(wanted.isInstance(a)) return a;
        try {
            Set<Object> seen=Collections.newSetFromMap(new IdentityHashMap<Object,Boolean>());
            ArrayDeque<Item> q=new ArrayDeque<>();
            q.add(new Item(a,0));
            try {
                if(a.getWindow()!=null){
                    View root=a.getWindow().getDecorView();
                    if(root!=null){
                        ArrayDeque<View> views=new ArrayDeque<>();views.add(root);int n=0;
                        while(!views.isEmpty() && n++<MAX_VIEWS){
                            View v=views.removeFirst();
                            String name=v.getClass().getName();
                            if(wanted.isInstance(v))return v;
                            if(name.contains("ChatFooter") || name.startsWith("com.tencent.mm.ui.chatting"))
                                q.add(new Item(v,0));
                            if(v instanceof ViewGroup){
                                ViewGroup g=(ViewGroup)v;
                                for(int k=0;k<g.getChildCount();k++){
                                    View child=g.getChildAt(k);
                                    if(child!=null)views.addLast(child);
                                }
                            }
                        }
                    }
                }
            }catch(Throwable ignored) { }
            int count=0;
            while(!q.isEmpty() && count<MAX_VISITS){
                Item item=q.removeFirst();Object obj=item.value;
                if(obj==null || !seen.add(obj))continue;
                count++;
                if(wanted.isInstance(obj))return obj;
                if(item.depth>=MAX_DEPTH)continue;
                for(Class<?> c=obj.getClass();c!=null && c!=Object.class;c=c.getSuperclass()){
                    // Never traverse Android framework or standard library object internals.
                    if(c.getName().startsWith("android.") || c.getName().startsWith("java."))break;
                    for(Field f:c.getDeclaredFields()){
                        if(Modifier.isStatic(f.getModifiers()) || f.isSynthetic()) continue;
                        Class<?> t=f.getType();
                        if(t.isPrimitive() || t==String.class || t.isArray() || t.isEnum())continue;
                        if(!wanted.isAssignableFrom(t) && !isNativeGraphType(t))continue;
                        try {
                            f.setAccessible(true);Object child=f.get(obj);
                            if(child==null)continue;
                            if(wanted.isInstance(child))return child;
                            if(isNativeGraphType(child.getClass()) && !seen.contains(child))
                                q.addLast(new Item(child,item.depth+1));
                        }catch(Throwable ignored) { }
                    }
                }
            }
        }catch(Throwable t){log("VOICE_NATIVE_CONTROLLER status=ui_search_error kind="+t.getClass().getSimpleName());}
        return null;
    }
    private static boolean isNativeGraphType(Class<?> c){
        String n=c.getName();
        return n.startsWith("com.tencent.mm.ui.chatting.")
                || n.startsWith("com.tencent.mm.pluginsdk.ui.chat.")
                || n.startsWith(VoiceCompatibility.current().controllerPrefix) || n.startsWith(VoiceCompatibility.current().recordPrefix);
    }
    private static String types(Class<?>[] ps){
        if(ps.length==0)return "none";
        StringBuilder b=new StringBuilder();for(Class<?> p:ps){
            if(b.length()>0)b.append(',');b.append(p.getName());
        }return b.toString();
    }
    private static final class Item{
        final Object value;final int depth;
        Item(Object o,int d){value=o;depth=d;}
    }
    private static void log(String s){Log.i(TAG,s);}
}
