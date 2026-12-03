package io.github.zilinhero.zilinvchat;

/** Static exact-build evidence, checked again after runtime anchor scanning. */
final class AntiRevokeCompatibility {
    final String revokeOwner, revokeMethod, storeOwner, insertMethod, message;
    static final String REVOKE_DESCRIPTOR="(Ljava/lang/String;JLcom/tencent/mm/modelbase/p0;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V";
    private AntiRevokeCompatibility(String owner,String method,String store,String insert,String message) {
        this.revokeOwner=owner; this.revokeMethod=method; this.storeOwner=store;
        this.insertMethod=insert; this.message=message;
    }
    static AntiRevokeCompatibility forAdapter(WeChatCompatibility.Adapter adapter) {
        if(adapter==WeChatCompatibility.Adapter.PLAY_8079) return new AntiRevokeCompatibility("l51.u","c","com.tencent.mm.storage.f9","xc","com.tencent.mm.storage.e9");
        if(adapter==WeChatCompatibility.Adapter.PLAY_8080) return new AntiRevokeCompatibility("c61.t","c","com.tencent.mm.storage.g9","Yb","com.tencent.mm.storage.f9");
        if(adapter==WeChatCompatibility.Adapter.CN_8080) return new AntiRevokeCompatibility("w41.u","c","com.tencent.mm.storage.g9","Zb","com.tencent.mm.storage.f9");
        return null;
    }
    // 3202: the host revoke handler itself obtains its store via this getter.
    // Do not guess or reuse it for any other build.
    String storeGetterOwner(){return storeOwner.equals("com.tencent.mm.storage.g9")
        ? "com.tencent.mm.plugin.messenger.foundation.h2" : null;}
    String storeGetterMethod(){return storeGetterOwner()!=null?("Zb".equals(insertMethod)?"Oj":"Rj"):null;}
    boolean matchesStoreGetter(java.lang.reflect.Method m){
        return m!=null && storeGetterOwner()!=null
            && storeGetterOwner().equals(m.getDeclaringClass().getName())
            && storeGetterMethod().equals(m.getName()) && m.getParameterCount()==0
            && storeOwner.equals(m.getReturnType().getName())
            && !java.lang.reflect.Modifier.isStatic(m.getModifiers())
            && !java.lang.reflect.Modifier.isAbstract(m.getModifiers())
            && !java.lang.reflect.Modifier.isNative(m.getModifiers());
    }
    String insertDescriptor(){return "(L"+message.replace('.','/')+";)J";}
    boolean matchesRevoke(AntiRevokeDexFinder.Target t){return t!=null&&revokeOwner.equals(t.className)&&revokeMethod.equals(t.methodName)&&REVOKE_DESCRIPTOR.equals(t.descriptor);}
    boolean matchesInsert(AntiRevokeDexFinder.Target t){return t!=null&&storeOwner.equals(t.className)&&insertMethod.equals(t.methodName)&&insertDescriptor().equals(t.descriptor);}
    boolean matchesRevoke(java.lang.reflect.Method m){
        if(m==null||!revokeOwner.equals(m.getDeclaringClass().getName())||!revokeMethod.equals(m.getName())||m.getReturnType()!=void.class||java.lang.reflect.Modifier.isStatic(m.getModifiers()))return false;
        Class<?>[] a=m.getParameterTypes();
        return a.length==6&&a[0]==String.class&&a[1]==long.class&&a[2].getName().equals("com.tencent.mm.modelbase.p0")&&a[3]==String.class&&a[4]==String.class&&a[5]==String.class;
    }
}
