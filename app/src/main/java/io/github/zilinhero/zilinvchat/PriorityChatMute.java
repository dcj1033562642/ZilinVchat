package io.github.zilinhero.zilinvchat;

import java.lang.reflect.Method;

/** WeChat 3183 native contact lookup and mute predicate, used by SingleChatInfoUI/ChatroomInfoUI. */
final class PriorityChatMute {
    private static ClassLoader loader;
    private static Method getService,getStorage,getContact,isMuted;
    private static Class<?> serviceClass;
    static boolean muted(ClassLoader l,String id) throws Exception {
        if(loader!=l || getService==null){
            Class<?> service=Class.forName("com.tencent.mm.plugin.messenger.foundation.h2",false,l);
            Class<?> contact=Class.forName("com.tencent.mm.storage.y3",false,l);
            Class<?> storage=Class.forName("com.tencent.mm.storage.j4",false,l);
            Method a=Class.forName("pq0.i1",false,l).getMethod("v",Class.class);
            Method b=service.getMethod("zj"), c=storage.getMethod("n",String.class,boolean.class);
            Method d=Class.forName("l51.e2",false,l).getMethod("S",contact);
            serviceClass=service;getService=a;getStorage=b;getContact=c;isMuted=d;loader=l;
        }
        Object service=getService.invoke(null,serviceClass);
        Object storage=getStorage.invoke(service);
        Object contact=getContact.invoke(storage,id,false);
        if(contact==null || !id.equals(contact.getClass().getMethod("Z0").invoke(contact)))throw new IllegalStateException("MissingContact");
        Object result=isMuted.invoke(null,contact);
        if(!(result instanceof Boolean))throw new IllegalStateException("MuteResult");
        return (Boolean)result;
    }
}
