package io.github.zilinhero.zilinvchat;

import java.util.Arrays;
import java.io.File;
import java.io.IOException;
import java.io.FileOutputStream;
import java.util.zip.ZipOutputStream;
import java.util.zip.ZipEntry;

public final class CnPhase5aSelfTest {
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    public static void main(String[] args) throws Exception {
        check(args.length >= 1, "base APK required");
        String fp = WeChatBuildFingerprint.of(args[0], Arrays.copyOfRange(args, 1, args.length));
        var cn = WeChatCompatibility.Adapter.CN_8080;
        var play = WeChatCompatibility.Adapter.PLAY_8080;
        var old = WeChatCompatibility.Adapter.PLAY_8079;
        var unknown = WeChatCompatibility.Adapter.UNKNOWN;
        check(WeChatCompatibility.resolve(fp) == cn, "CN sample fingerprint");
        check(WeChatCompatibility.resolve(fp, "8.0.80", 3220) == cn, "CN metadata match");
        check(WeChatCompatibility.resolve(fp, "8.0.80", 3202) == unknown, "CN cannot identify as Play");
        check(WeChatCompatibility.resolve(play.fingerprint, "8.0.80", 3220) == unknown, "Play cannot identify as CN");
        check(WeChatCompatibility.resolve(fp, "8.0.79", 3220) == unknown, "wrong name blocked");
        check(WeChatCompatibility.resolve("unexpected") == unknown, "unknown fingerprint blocked");
        check(WeChatCompatibility.resolve(null) == unknown, "null fingerprint blocked");
        check(WeChatCompatibility.routeFor(cn) == WeChatCompatibility.Route.CN_3220_VERSIONED, "CN isolated UI route");
        check(!cn.legacyHooksAllowed, "CN legacy gate");
        check(WeChatCompatibility.routeFor(old) == WeChatCompatibility.Route.LEGACY_3183, "old route unchanged");
        check(WeChatCompatibility.routeFor(play) == WeChatCompatibility.Route.VERSIONED, "Play 3202 route unchanged");
        check(WeChatCompatibility.routeFor(unknown) == WeChatCompatibility.Route.BLOCKED, "unknown route blocked");
        for (var f : WeChatCompatibility.Feature.values()) {
            boolean expected = f == WeChatCompatibility.Feature.HIDE_ME || f == WeChatCompatibility.Feature.FLOATING_NAV || f == WeChatCompatibility.Feature.WXID_PROFILE || f == WeChatCompatibility.Feature.ORIGINAL_IMAGE || f == WeChatCompatibility.Feature.GALLERY_LIMIT || f == WeChatCompatibility.Feature.VOICE_SPEED || f == WeChatCompatibility.Feature.VIDEO_SPEED || f == WeChatCompatibility.Feature.CHAT_LIST;
            check(WeChatCompatibility.allowsVersionedUi(cn, f) == expected, "CN UI allowlist: " + f);
            check(WeChatCompatibility.allowsVersionedUi(play, f), "Play UI unchanged: " + f);
        }
        for (var f : WeChatCompatibility.BusinessFeature.values()) {
            check(WeChatCompatibility.allowsVersionedBusiness(cn, f) == (f == WeChatCompatibility.BusinessFeature.READ_ALL || f == WeChatCompatibility.BusinessFeature.BLOCK_TYPING || f == WeChatCompatibility.BusinessFeature.VOICE_FORWARD || f == WeChatCompatibility.BusinessFeature.VOICE_DURATION || f == WeChatCompatibility.BusinessFeature.ANTI_REVOKE || f == WeChatCompatibility.BusinessFeature.CHAT_EXPORT || f == WeChatCompatibility.BusinessFeature.PRIORITY_CHAT), "CN business allowlist: " + f);
            check(WeChatCompatibility.allowsVersionedBusiness(play, f), "Play business unchanged: " + f);
        }
        var list = ChatListCompatibility.forAdapter(cn);
        check(list != null && list.versionCode==3220L && "cp5.a1".equals(list.adapterClass) && "cp5.s".equals(list.holderClass) && "p".equals(list.heightField) && list.recyclerConverter==null, "CN list adapter and height mapping");
        check(list.list==0x7f0a4647 && list.row==0x7f0a16c0 && list.divider==0x7f0a1a41 && list.nick==0x7f0a4d3b && list.inner==0x7f0a16bf && list.avatar==0x7f0a06fc && list.title==0x7f0a6843 && list.preview==0x7f0a3d94 && list.time==0x7f0a6dac && list.folderExtra==0x7f0a16bb && list.statusIcon==0x7f0a3971, "CN exact resource IDs");
        check(ChatListCompatibility.forAdapter(play).versionCode==3202L && "oq5.o".equals(ChatListCompatibility.forAdapter(play).recyclerConverter) && ChatListCompatibility.forAdapter(old).versionCode==3183L && ChatListCompatibility.forAdapter(unknown)==null, "Play and unknown list isolation");
        var export = ChatExportCompatibility.forAdapter(cn);
        check(export!=null && export.versionCode==3220 && "byv".equals(export.layoutName) && export.layoutId==0x7f0e1594 && export.arrowId==0x7f0a59a1 && "com.tencent.mm.ui.nd".equals(export.inflaterClass),"CN export mapping");
        var priority = PriorityChatCompatibility.forAdapter(cn);
        check(priority!=null && priority==PriorityChatCompatibility.forCode(3220) && priority.switchId==0x7f0a1117 && "R".equals(priority.titleMethod) && "q".equals(priority.renderMethod) && "iu5.l2".equals(priority.listenerClass) && "zp0.j1".equals(priority.serviceLocator) && "Fj".equals(priority.storageGetter) && "w41.e2".equals(priority.muteOwner) && "a1".equals(priority.usernameGetter()),"CN priority mapping");
        check(ChatExportCompatibility.forAdapter(play).versionCode==3202 && ChatExportCompatibility.forAdapter(old).versionCode==3183 && ChatExportCompatibility.forAdapter(unknown)==null,"export isolation");
        check(PriorityChatCompatibility.forAdapter(play).versionCode==3202 && PriorityChatCompatibility.forAdapter(old).versionCode==3183 && "Z0".equals(PriorityChatCompatibility.forAdapter(play).usernameGetter()) && PriorityChatCompatibility.forAdapter(unknown)==null,"priority isolation");
        var voice = VoiceCompatibility.forAdapter(cn);
        check(voice!=null && voice.versionCode==3220 && "q71.d1".equals(voice.record) && "N1".equals(voice.insert) && "P1".equals(voice.update) && "bm.y0".equals(voice.controller) && "xj0.x".equals(voice.upload) && "H".equals(voice.uploadMethod) && "ak5.d5".equals(voice.popupRoot()), "CN voice mapping");
        check(voice.isOutgoing("xj0.g") && !voice.isOutgoing("al0.g") && !voice.isOutgoing("nk0.g"), "CN outgoing guard");
        check(VoiceCompatibility.select(cn) && VoiceCompatibility.current()==voice,"CN selected");
        check(VoiceCompatibility.select(play) && VoiceCompatibility.current().versionCode==3202 && "gl5.d5".equals(VoiceCompatibility.current().popupRoot()),"Play mapping unchanged");
        check(VoiceCompatibility.select(old) && VoiceCompatibility.current().versionCode==3183,"legacy mapping unchanged");
        check(VoiceCompatibility.forAdapter(unknown)==null,"unknown voice blocked");
        var revoke = AntiRevokeCompatibility.forAdapter(cn);
        var rev = AntiRevokeDexFinder.scanPaths(args);
        var ins = AntiRevokeDexFinder.scanPaths(args,"MsgInfo processAddMsg insert db error");
        check(revoke!=null && rev.size()==1 && revoke.matchesRevoke(rev.get(0)),"CN revoke exact anchor");
        check(ins.size()==1 && revoke.matchesInsert(ins.get(0)) && "Oj".equals(revoke.storeGetterMethod()),"CN native insert and getter");
        check(!AntiRevokeCompatibility.forAdapter(play).matchesRevoke(rev.get(0)) && !AntiRevokeCompatibility.forAdapter(play).matchesInsert(ins.get(0)),"Play reject CN revoke methods");
        check(AntiRevokeCompatibility.forAdapter(unknown)==null,"unknown revoke blocked");
        var read = ReadAllCompatibility.forAdapter(cn);
        check(read != null && "com.tencent.mm.storage.m4".equals(read.storageClass) && "com.tencent.mm.storage.l4".equals(read.conversationClass) && "com.tencent.mm.ui.conversation.ConversationListView".equals(read.recyclerView), "CN read mapping");
        var typing = TypingCompatibility.forAdapter(cn);
        var targets = TypingDexFinder.scanPaths(args);
        check(typing != null && targets.size()==1 && typing.owner.equals(targets.get(0).className) && typing.method.equals(targets.get(0).methodName) && "(I)V".equals(targets.get(0).descriptor), "CN exact typing DEX anchors");
        var media = PlaybackCompatibility.forAdapter(cn);
        check(media != null && "ys4.m".equals(media.videoPlayer) && "xa".equals(media.videoInit) && "h".equals(media.voiceRate), "CN independent playback mapping");
        check(!media.videoPlayer.equals(PlaybackCompatibility.forAdapter(play).videoPlayer), "CN distinct player");
        File split = File.createTempFile("cn-phase1", ".apk");
        try {
            try (ZipOutputStream z = new ZipOutputStream(new FileOutputStream(split))) {
                z.putNextEntry(new ZipEntry("classes.dex")); z.write(1); z.closeEntry();
            }
            boolean rejected = false;
            try { WeChatBuildFingerprint.of(args[0], new String[]{split.getPath()}); }
            catch (IOException expected) { rejected = true; }
            check(rejected, "extra split DEX rejected");
        } finally { split.delete(); }
        System.out.println("PASS CN fingerprint, version metadata, isolated UI route, feature allowlist, old route and split guards");
    }
}
