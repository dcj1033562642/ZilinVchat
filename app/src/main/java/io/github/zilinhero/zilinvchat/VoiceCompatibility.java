package io.github.zilinhero.zilinvchat;

/** Per-process immutable exact-build voice mapping. Select before installing voice hooks. */
final class VoiceCompatibility {
    private static final VoiceCompatibility OLD = new VoiceCompatibility(3183,"com.tencent.mm.storage.e9","f81.c1","f81.m1","u1","v1","f81.d1","f81.l1","xm.y0","fk0.d","nk0.x","nk0.","ab6.l","E","x","xm.","f81.");
    private static final VoiceCompatibility NEXT = new VoiceCompatibility(3202,"com.tencent.mm.storage.f9","w81.d1","w81.n1","A1","H1","w81.e1","w81.m1","bn.y0","sk0.d","al0.x","al0.","ob6.l","C","t","bn.","w81.");
    private static final VoiceCompatibility CN = new VoiceCompatibility(3220,"com.tencent.mm.storage.f9","q71.d1","q71.n1","N1","P1","q71.e1","q71.m1","bm.y0","pj0.d","xj0.x","xj0.","eb6.l","H","t","bm.","q71.");
    final int versionCode;
    final String message, record, storage, insert, update, logic, recorder, controller, state, upload, outgoingPrefix, callback, uploadMethod, playbackPath, controllerPrefix, recordPrefix;
    private VoiceCompatibility(int versionCode,String message,String record,String storage,String insert,String update,String logic,String recorder,String controller,String state,String upload,String outgoingPrefix,String callback,String uploadMethod,String playbackPath,String controllerPrefix,String recordPrefix) {
        this.versionCode=versionCode;this.message=message;this.record=record;this.storage=storage;this.insert=insert;this.update=update;this.logic=logic;this.recorder=recorder;this.controller=controller;this.state=state;this.upload=upload;this.outgoingPrefix=outgoingPrefix;this.callback=callback;this.uploadMethod=uploadMethod;this.playbackPath=playbackPath;this.controllerPrefix=controllerPrefix;this.recordPrefix=recordPrefix;
    }
    static VoiceCompatibility forAdapter(WeChatCompatibility.Adapter adapter) {
        if(adapter==WeChatCompatibility.Adapter.PLAY_8079)return OLD;
        if(adapter==WeChatCompatibility.Adapter.PLAY_8080)return NEXT;
        if(adapter==WeChatCompatibility.Adapter.CN_8080)return CN;
        return null;
    }
    // All hooks in a host process share the exact same selected build.
    private static volatile VoiceCompatibility selected=OLD;
    static synchronized boolean select(WeChatCompatibility.Adapter adapter) {
        VoiceCompatibility mapping=forAdapter(adapter);
        if(mapping==null)return false;
        selected=mapping;return true;
    }
    static VoiceCompatibility current(){return selected;}
    String popupRoot(){return versionCode==3220?"ak5.d5":"gl5.d5";}
    boolean isOutgoing(String className){return (outgoingPrefix+"g").equals(className)||(outgoingPrefix+"j").equals(className)||(outgoingPrefix+"u").equals(className)||upload.equals(className);}
    boolean graphType(String className){return className.startsWith(controllerPrefix)||className.startsWith(recordPrefix);}
}
