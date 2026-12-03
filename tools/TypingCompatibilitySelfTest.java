package io.github.zilinhero.zilinvchat;
public final class TypingCompatibilitySelfTest {
    public static void main(String[] args) throws Exception {
        WeChatCompatibility.Adapter[] a={WeChatCompatibility.Adapter.PLAY_8079,WeChatCompatibility.Adapter.PLAY_8080};
        for(int i=0;i<2;i++){
            TypingCompatibility m=TypingCompatibility.forAdapter(a[i]);
            var t=TypingDexFinder.scanPaths(new String[]{args[i]});
            if(t.size()!=1||!m.owner.equals(t.get(0).className)||!m.method.equals(t.get(0).methodName)||!"(I)V".equals(t.get(0).descriptor))throw new AssertionError(t.toString());
            System.out.println("PASS "+a[i]+" typing="+t);
        }
    }
}
