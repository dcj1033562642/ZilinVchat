package io.github.zilinhero.zilinvchat;

import java.io.File;
import java.io.IOException;
import java.util.zip.ZipOutputStream;
import java.util.zip.ZipEntry;
import java.io.FileOutputStream;

public final class WeChatCompatibilitySelfTest {
    private static void check(boolean b, String message) {
        if (!b) throw new AssertionError(message);
    }
    public static void main(String[] args) throws Exception {
        check(args.length == 2, "pass 8.0.79 and 8.0.80 base APK paths");
        String old = WeChatBuildFingerprint.of(args[0], null);
        String next = WeChatBuildFingerprint.of(args[1], null);
        check(WeChatCompatibility.resolve(old) == WeChatCompatibility.Adapter.PLAY_8079, "old profile");
        check(WeChatCompatibility.resolve(next) == WeChatCompatibility.Adapter.PLAY_8080, "new profile");
        check(WeChatCompatibility.routeFor(WeChatCompatibility.resolve(old)) == WeChatCompatibility.Route.LEGACY_3183, "old route");
        check(WeChatCompatibility.routeFor(WeChatCompatibility.resolve(next)) == WeChatCompatibility.Route.VERSIONED, "new route");
        check(WeChatCompatibility.routeFor(WeChatCompatibility.Adapter.UNKNOWN) == WeChatCompatibility.Route.BLOCKED, "unknown route");
        check(WeChatCompatibility.routeFor(null) == WeChatCompatibility.Route.BLOCKED, "null route");
        check(WeChatCompatibility.resolve(next, "8.0.80", 3202) == WeChatCompatibility.Adapter.PLAY_8080, "metadata match");
        check(WeChatCompatibility.resolve(next, "8.0.79", 3202) == WeChatCompatibility.Adapter.UNKNOWN, "wrong versionName");
        check(WeChatCompatibility.resolve(next, "8.0.80", 3183) == WeChatCompatibility.Adapter.UNKNOWN, "wrong versionCode");
        check(WeChatCompatibility.resolve(old).legacyHooksAllowed, "old gate");
        check(!WeChatCompatibility.resolve(next).legacyHooksAllowed, "new gate");
        check(!WeChatCompatibility.resolve("unexpected").legacyHooksAllowed, "unknown gate");
        check(WeChatCompatibility.resolve(null) == WeChatCompatibility.Adapter.UNKNOWN, "null gate");
        for (WeChatCompatibility.Feature feature : WeChatCompatibility.Feature.values()) {
            check(WeChatCompatibility.allowsVersionedUi(WeChatCompatibility.Adapter.PLAY_8080, feature), "new UI candidate");
            check(!WeChatCompatibility.allowsVersionedUi(WeChatCompatibility.Adapter.UNKNOWN, feature), "unknown UI blocked");
            check(!WeChatCompatibility.allowsVersionedUi(WeChatCompatibility.Adapter.PLAY_8079, feature), "old unchanged legacy route");
        }
        check(!WeChatCompatibility.allowsVersionedUi(WeChatCompatibility.Adapter.PLAY_8080, null), "unlisted UI blocked");
        ChatListCompatibility a = ChatListCompatibility.forAdapter(WeChatCompatibility.Adapter.PLAY_8079);
        ChatListCompatibility b = ChatListCompatibility.forAdapter(WeChatCompatibility.Adapter.PLAY_8080);
        check(a.versionCode == 3183L && b.versionCode == 3202L, "chat mapping build");
        int[] oldIds={a.list,a.row,a.divider,a.nick,a.inner,a.avatar,a.title,a.preview,a.time,a.folderExtra,a.statusIcon};
        int[] newIds={b.list,b.row,b.divider,b.nick,b.inner,b.avatar,b.title,b.preview,b.time,b.folderExtra,b.statusIcon};
        for(int i=0;i<oldIds.length;i++)check(oldIds[i]!=newIds[i], "resource role must not reuse old id");
        check(ChatListCompatibility.forAdapter(WeChatCompatibility.Adapter.UNKNOWN)==null, "unknown list mapping blocked");
        check(a.recyclerConverter == null && a.recyclerBind == null, "legacy recycler route unchanged");
        check("oq5.o".equals(b.recyclerConverter) && "h".equals(b.recyclerBind)
            && "wx5.s0".equals(b.recyclerHolder) && "wx5.c".equals(b.recyclerItem)
            && "itemView".equals(b.recyclerItemViewField), "3202 recycler mapping");
        PlaybackCompatibility oldPlay = PlaybackCompatibility.forAdapter(WeChatCompatibility.Adapter.PLAY_8079);
        PlaybackCompatibility newPlay = PlaybackCompatibility.forAdapter(WeChatCompatibility.Adapter.PLAY_8080);
        check(oldPlay.message.endsWith(".e9") && "o".equals(oldPlay.voiceRate) && "ga".equals(oldPlay.videoInit), "old playback mapping");
        check(newPlay.message.endsWith(".f9") && "h".equals(newPlay.voiceRate) && "za".equals(newPlay.videoInit), "new voice and init mapping");
        check(newPlay.videoCallback.endsWith(".yg") && newPlay.videoGallery.endsWith(".hh") && newPlay.videoAdapter.endsWith(".u1") && newPlay.videoPage.endsWith(".rh") && "du4.m".equals(newPlay.videoPlayer), "new video mapping");
        check(PlaybackCompatibility.forAdapter(WeChatCompatibility.Adapter.UNKNOWN) == null, "unknown playback mapping blocked");
        for (WeChatCompatibility.BusinessFeature feature: WeChatCompatibility.BusinessFeature.values()) {
            check(WeChatCompatibility.allowsVersionedBusiness(WeChatCompatibility.Adapter.PLAY_8080,feature),"3202 business candidate");
            check(!WeChatCompatibility.allowsVersionedBusiness(WeChatCompatibility.Adapter.UNKNOWN,feature),"unknown business blocked");
            check(!WeChatCompatibility.allowsVersionedBusiness(WeChatCompatibility.Adapter.PLAY_8079,feature),"legacy route unchanged");
        }
        check(!WeChatCompatibility.allowsVersionedBusiness(WeChatCompatibility.Adapter.PLAY_8080,null),"unlisted business blocked");
        ReadAllCompatibility oldRead=ReadAllCompatibility.forAdapter(WeChatCompatibility.Adapter.PLAY_8079);
        ReadAllCompatibility newRead=ReadAllCompatibility.forAdapter(WeChatCompatibility.Adapter.PLAY_8080);
        check(oldRead.storageClass.endsWith(".l4") && oldRead.conversationClass.endsWith(".k4") && oldRead.recyclerView==null,"old read mapping");
        check(newRead.storageClass.endsWith(".m4") && newRead.conversationClass.endsWith(".l4") && newRead.recyclerView.endsWith(".ConversationRecyclerView") && "b0".equals(newRead.markMethod),"new read mapping");
        check(ReadAllCompatibility.forAdapter(WeChatCompatibility.Adapter.UNKNOWN)==null,"unknown read mapping blocked");
        check(TypingCompatibility.forAdapter(WeChatCompatibility.Adapter.PLAY_8080).owner.endsWith(".wn") && "u0".equals(TypingCompatibility.forAdapter(WeChatCompatibility.Adapter.PLAY_8080).method), "typing mapping");
        check(TypingCompatibility.forAdapter(WeChatCompatibility.Adapter.UNKNOWN)==null, "unknown typing blocked");
        VoiceCompatibility oldVoice=VoiceCompatibility.forAdapter(WeChatCompatibility.Adapter.PLAY_8079);
        VoiceCompatibility newVoice=VoiceCompatibility.forAdapter(WeChatCompatibility.Adapter.PLAY_8080);
        check(oldVoice.versionCode==3183 && "xm.y0".equals(oldVoice.controller) && "E".equals(oldVoice.uploadMethod) && "x".equals(oldVoice.playbackPath),"legacy voice mapping");
        check(newVoice.versionCode==3202 && "bn.y0".equals(newVoice.controller) && "C".equals(newVoice.uploadMethod) && "t".equals(newVoice.playbackPath),"new voice mapping");
        check("w81.d1".equals(newVoice.record) && "A1".equals(newVoice.insert) && "H1".equals(newVoice.update) && newVoice.isOutgoing("al0.g") && !newVoice.isOutgoing("nk0.g"),"new duration mapping");
        check(VoiceCompatibility.forAdapter(WeChatCompatibility.Adapter.UNKNOWN)==null,"unknown voice blocked");
        check(VoiceCompatibility.select(WeChatCompatibility.Adapter.PLAY_8080) && VoiceCompatibility.current()==newVoice,"new voice selected");
        check(VoiceCompatibility.select(WeChatCompatibility.Adapter.PLAY_8079) && VoiceCompatibility.current()==oldVoice,"old voice selected");
        ChatExportCompatibility oldExport=ChatExportCompatibility.forAdapter(WeChatCompatibility.Adapter.PLAY_8079);
        ChatExportCompatibility newExport=ChatExportCompatibility.forAdapter(WeChatCompatibility.Adapter.PLAY_8080);
        check(oldExport.layoutId==0x7f0e15a4 && oldExport.arrowId==0x7f0a5aef && "db2".equals(oldExport.layoutName),"old export mapping");
        check(newExport.layoutId==0x7f0e1594 && newExport.arrowId==0x7f0a5997 && "dam".equals(newExport.layoutName) && newExport.inflaterClass.endsWith(".qd"),"new export mapping");
        check("RoomInfo_Id".equals(newExport.groupExtra) && "Single_Chat_Talker".equals(newExport.singleExtra),"export extras");
        check(ChatExportCompatibility.forAdapter(WeChatCompatibility.Adapter.UNKNOWN)==null,"unknown export blocked");
        PriorityChatCompatibility oldPriority=PriorityChatCompatibility.forAdapter(WeChatCompatibility.Adapter.PLAY_8079);
        PriorityChatCompatibility newPriority=PriorityChatCompatibility.forAdapter(WeChatCompatibility.Adapter.PLAY_8080);
        check(oldPriority.switchId==0x7f0a111e && "T".equals(oldPriority.titleMethod) && "t".equals(oldPriority.renderMethod) && "mv5.d2".equals(oldPriority.listenerClass),"legacy priority mapping");
        check(newPriority.switchId==0x7f0a110e && "S".equals(newPriority.titleMethod) && "q".equals(newPriority.renderMethod) && "ov5.l2".equals(newPriority.listenerClass),"new priority UI mapping");
        check("fr0.j1".equals(newPriority.serviceLocator) && "Ij".equals(newPriority.storageGetter) && newPriority.contactClass.endsWith(".z3") && newPriority.storageClass.endsWith(".k4") && "c61.d2".equals(newPriority.muteOwner),"new mute mapping");
        check(PriorityChatCompatibility.forAdapter(WeChatCompatibility.Adapter.UNKNOWN)==null && PriorityChatCompatibility.forCode(999)==null,"unknown priority blocked");
        File split = File.createTempFile("compat-test", ".apk");
        try {
            try (ZipOutputStream z = new ZipOutputStream(new FileOutputStream(split))) {
                z.putNextEntry(new ZipEntry("classes.dex")); z.write(1); z.closeEntry();
            }
            boolean rejected = false;
            try { WeChatBuildFingerprint.of(args[0], new String[]{split.getPath()}); }
            catch (IOException expected) { rejected = true; }
            check(rejected, "unexpected split DEX must be rejected");
        } finally { split.delete(); }
        System.out.println("PASS old=" + old + " new=" + next + " unknown and split gates verified");
    }
}
