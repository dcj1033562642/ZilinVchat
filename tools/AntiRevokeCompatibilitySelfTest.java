package io.github.zilinhero.zilinvchat;
import java.util.List;
public final class AntiRevokeCompatibilitySelfTest {
    static void check(boolean b,String message){if(!b)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        check(args.length==2,"pass base79 and base80 paths");
        check(AntiRevokeCompatibility.forAdapter(WeChatCompatibility.Adapter.UNKNOWN)==null,"unknown blocked");
        WeChatCompatibility.Adapter[] profiles={WeChatCompatibility.Adapter.PLAY_8079,WeChatCompatibility.Adapter.PLAY_8080};
        for(int i=0;i<2;i++){
            AntiRevokeCompatibility m=AntiRevokeCompatibility.forAdapter(profiles[i]);
            if(i==0)check(m.storeGetterOwner()==null&&m.storeGetterMethod()==null,"legacy getter unchanged");
            else check("com.tencent.mm.plugin.messenger.foundation.h2".equals(m.storeGetterOwner())&&"Rj".equals(m.storeGetterMethod()),"3202 early getter mapping");
            check(!m.matchesStoreGetter(null),"null getter rejected");
            String[] paths={args[i]};
            List<AntiRevokeDexFinder.Target> rev=AntiRevokeDexFinder.scanPaths(paths);
            List<AntiRevokeDexFinder.Target> ins=AntiRevokeDexFinder.scanPaths(paths,"MsgInfo processAddMsg insert db error");
            check(rev.size()==1&&m.matchesRevoke(rev.get(0)),"unique revoke target");
            check(ins.size()==1&&m.matchesInsert(ins.get(0)),"unique insertion target");
            AntiRevokeCompatibility other=AntiRevokeCompatibility.forAdapter(profiles[1-i]);
            check(!other.matchesRevoke(rev.get(0))&&!other.matchesInsert(ins.get(0)),"cross-version mismatch rejected");
            check(!m.matchesInsert(new AntiRevokeDexFinder.Target(m.storeOwner,m.insertMethod,"()J")),"bad descriptor rejected");
            System.out.println("PASS "+profiles[i]+" revoke="+rev+" insert="+ins);
        }
    }
}
