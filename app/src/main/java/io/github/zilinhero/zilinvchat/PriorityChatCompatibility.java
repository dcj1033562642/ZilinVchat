package io.github.zilinhero.zilinvchat;

/** Native preference and contact mute contract, selected only after exact build verification. */
final class PriorityChatCompatibility {
    final long versionCode;
    final int switchId;
    final String titleMethod, renderMethod, listenerClass, serviceLocator, storageGetter, contactClass, storageClass, muteOwner;
    private PriorityChatCompatibility(long code,int id,String title,String render,String listener,String locator,String getter,String contact,String storage,String mute) {
        versionCode=code; switchId=id; titleMethod=title; renderMethod=render; listenerClass=listener;
        serviceLocator=locator; storageGetter=getter; contactClass=contact; storageClass=storage; muteOwner=mute;
    }
    private static final PriorityChatCompatibility OLD=new PriorityChatCompatibility(3183,0x7f0a111e,"T","t","mv5.d2","pq0.i1","zj","com.tencent.mm.storage.y3","com.tencent.mm.storage.j4","l51.e2");
    private static final PriorityChatCompatibility NEW=new PriorityChatCompatibility(3202,0x7f0a110e,"S","q","ov5.l2","fr0.j1","Ij","com.tencent.mm.storage.z3","com.tencent.mm.storage.k4","c61.d2");
    private static final PriorityChatCompatibility CN=new PriorityChatCompatibility(3220,0x7f0a1117,"R","q","iu5.l2","zp0.j1","Fj","com.tencent.mm.storage.z3","com.tencent.mm.storage.k4","w41.e2");
    String usernameGetter() { return versionCode==3220 ? "a1" : "Z0"; }
    static PriorityChatCompatibility forAdapter(WeChatCompatibility.Adapter a) {
        return a==WeChatCompatibility.Adapter.PLAY_8079 ? OLD : a==WeChatCompatibility.Adapter.PLAY_8080 ? NEW : a==WeChatCompatibility.Adapter.CN_8080 ? CN : null;
    }
    static PriorityChatCompatibility forCode(long code) { return code==3183 ? OLD : code==3202 ? NEW : code==3220 ? CN : null; }
}
