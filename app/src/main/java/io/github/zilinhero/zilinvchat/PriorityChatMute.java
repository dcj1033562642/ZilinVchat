package io.github.zilinhero.zilinvchat;

import java.lang.reflect.Method;

/** WeChat 3183 native contact lookup and mute predicate, used by SingleChatInfoUI/ChatroomInfoUI. */
final class PriorityChatMute {
    private static ClassLoader loader;
    private static PriorityChatCompatibility selected;
    private static Method getService,getStorage,getContact,isMuted;
    private static Class<?> serviceClass;
    static boolean muted(ClassLoader l,String id,PriorityChatCompatibility mapping) throws Exception {
        if(mapping==null)throw new IllegalStateException("Unvalidated priority build");
        if(loader!=l || selected!=mapping || getService==null){
            Class<?> service=Class.forName("com.tencent.mm.plugin.messenger.foundation.h2",false,l);
            Class<?> contact=Class.forName(mapping.contactClass,false,l);
            Class<?> storage=Class.forName(mapping.storageClass,false,l);
            Method a=Class.forName(mapping.serviceLocator,false,l).getMethod("v",Class.class);
            Method b=service.getMethod(mapping.storageGetter), c=storage.getMethod("n",String.class,boolean.class);
            Method d=Class.forName(mapping.muteOwner,false,l).getMethod("S",contact);
            if (!java.lang.reflect.Modifier.isStatic(a.getModifiers()) || b.getReturnType()!=storage || c.getReturnType()!=contact || !java.lang.reflect.Modifier.isStatic(d.getModifiers()) || d.getReturnType()!=boolean.class) throw new IllegalStateException("Unexpected mute contract");
            selected=mapping;serviceClass=service;getService=a;getStorage=b;getContact=c;isMuted=d;loader=l;
        }
        Object service=getService.invoke(null,serviceClass);
        Object storage=getStorage.invoke(service);
        Object contact=getContact.invoke(storage,id,false);
        if(contact==null || !id.equals(contact.getClass().getMethod(mapping.usernameGetter()).invoke(contact)))throw new IllegalStateException("MissingContact");
        Object result=isMuted.invoke(null,contact);
        if(!(result instanceof Boolean))throw new IllegalStateException("MuteResult");
        return (Boolean)result;
    }
}
