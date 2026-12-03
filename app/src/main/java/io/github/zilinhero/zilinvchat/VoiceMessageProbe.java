package io.github.zilinhero.zilinvchat;

import android.view.View;
import android.view.ViewParent;
import java.lang.ref.WeakReference;
import java.lang.reflect.Field;

/** Transient current incoming/outgoing-voice selection, from the verified bubble tag. */
final class VoiceMessageProbe {
    private static WeakReference<Object> selectedMessage = new WeakReference<>(null);
    private VoiceMessageProbe() { }
    static synchronized void onLongPress(View target) {
        Object msg = null;
        // Outgoing voice bubbles may carry the chat-item tag on a parent View.
        // Inspect only the long-pressed view and its nearest ancestors.
        View current=target;
        for (int i=0; current!=null && i<5; i++) {
            msg = messageFromTag(current.getTag());
            if (msg!=null) break;
            ViewParent parent=current.getParent();
            current=parent instanceof View ? (View)parent : null;
        }
        selectedMessage = new WeakReference<>(msg);
        VoiceSourceFileBridgeProbe.select(msg);
    }
    static synchronized Object selectedVoiceMessage() {
        return selectedMessage.get();
    }
    static Object messageFromTag(Object tag) {
        if (tag == null || !tag.getClass().getName().startsWith("com.tencent.mm.ui.chatting.viewitems."))
            return null;
        Object a=field(tag,"a");
        Object d=field(a,"d");
        Object msg=field(d,"b");
        if (validVoice(msg))return msg;
        // Outgoing and incoming bubble wrappers can differ. Search a strictly
        // bounded part of the same long-pressed tag; never scan unrelated chats.
        java.util.Set<Object> seen=java.util.Collections.newSetFromMap(
                new java.util.IdentityHashMap<Object,Boolean>());
        return nestedVoice(tag,0,seen);
    }
    private static boolean validVoice(Object msg) {
        if (msg==null || !VoiceCompatibility.current().message.equals(msg.getClass().getName()))return false;
        Object type=field(msg,"field_type"), direction=field(msg,"field_isSend");
        if (!(type instanceof Number) || ((Number)type).intValue()!=34
                || !(direction instanceof Number))return false;
        int sent=((Number)direction).intValue();
        return sent==0 || sent==1;
    }
    private static Object nestedVoice(Object node,int depth,java.util.Set<Object> seen) {
        if(node==null || depth>3 || seen.size()>48 || !seen.add(node))return null;
        if(validVoice(node))return node;
        String cls=node.getClass().getName();
        if(!cls.startsWith("com.tencent.mm.ui.chatting.viewitems."))return null;
        for(Class<?> c=node.getClass();c!=null && c!=Object.class;c=c.getSuperclass()) {
            for(java.lang.reflect.Field f:c.getDeclaredFields()) {
                if(java.lang.reflect.Modifier.isStatic(f.getModifiers()) || f.isSynthetic())continue;
                Class<?> type=f.getType();
                if(type.isPrimitive() || type.isArray() || type==String.class || type.isInterface())continue;
                try {
                    f.setAccessible(true);
                    Object candidate=f.get(node);
                    if(validVoice(candidate))return candidate;
                    if(candidate!=null && candidate.getClass().getName().startsWith(
                            "com.tencent.mm.ui.chatting.viewitems.")) {
                        Object found=nestedVoice(candidate,depth+1,seen);
                        if(found!=null)return found;
                    }
                }catch(Throwable ignored) { }
            }
        }
        return null;
    }
    private static Object field(Object object, String name) {
        if (object == null) return null;
        for (Class<?> c=object.getClass(); c!=null && c!=Object.class; c=c.getSuperclass()) {
            try { Field f=c.getDeclaredField(name); f.setAccessible(true); return f.get(object); }
            catch (NoSuchFieldException ignored) { }
            catch (Throwable ignored) { return null; }
        }
        return null;
    }
}
