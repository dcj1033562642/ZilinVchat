package io.github.zilinhero.zilinvchat;
public final class BuildFingerprintCli {
    public static void main(String[] args) throws Exception {
        if(args.length==0) throw new IllegalArgumentException("base.apk [split.apk ...]");
        String fp=WeChatBuildFingerprint.of(args[0],java.util.Arrays.copyOfRange(args,1,args.length));
        WeChatCompatibility.Adapter a=WeChatCompatibility.resolve(fp);
        System.out.println("fingerprint="+fp+" adapter="+a.name()+" route="+WeChatCompatibility.routeFor(a));
    }
}
