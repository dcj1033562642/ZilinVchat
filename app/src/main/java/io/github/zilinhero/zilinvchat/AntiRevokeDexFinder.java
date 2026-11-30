package io.github.zilinhero.zilinvchat;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Read-only, narrow DEX lookup of WAuxiliary's doRevokeMsg string anchor.
 * This code never executes target methods, writes DEX, or hooks broad API surfaces.
 * A target is accepted only if ONE method uses the one exact revoke string. Failing or ambiguous scans disable only this feature.
 * No third-party or runtime network dependencies.
 */
final class AntiRevokeDexFinder {
    private static final String ANCHOR = "doRevokeMsg xmlSrvMsgId=%d talker=%s isGet=%s";
    private static final byte[] ANCHOR_ASCII = ANCHOR.getBytes(StandardCharsets.US_ASCII);
    private static final int MAX_DEX = 110 * 1024 * 1024;
    private static final int MAX_APKS = 15;
    private static final int MAX_DEX_ENTRIES = 80;

    static final class Target {
        final String className;
        final String methodName;
        final String descriptor;
        Target(String cls, String name, String desc) {
            className = cls; methodName = name; descriptor = desc;
        }
        public String toString() { return className+"#"+methodName+descriptor; }
    }
    private AntiRevokeDexFinder() {}

    static List<Target> scanPaths(String[] paths) throws IOException {
        return scanPaths(paths, ANCHOR);
    }

    static List<Target> scanPaths(String[] paths, String textAnchor) throws IOException {
        if (textAnchor == null || textAnchor.isEmpty() || textAnchor.length() > 160)
            return new ArrayList<>();
        byte[] anchorBytes=textAnchor.getBytes(StandardCharsets.UTF_8);
        List<Target> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        if (paths == null) return out;
        int apkCount=0, dexCount=0;
        for(String path:paths) {
            if (path==null || path.isEmpty() || ++apkCount>MAX_APKS) break;
            File f = new File(path);
            if (!f.isFile()) continue;
            try(ZipFile zip = new ZipFile(f)) {
                java.util.Enumeration<? extends ZipEntry> entries = zip.entries();
                while(entries.hasMoreElements() && dexCount<MAX_DEX_ENTRIES) {
                    ZipEntry e=entries.nextElement();
                    String name=e.getName();
                    if (!name.matches("classes(?:[0-9]+)?\\.dex") || e.isDirectory()) continue;
                    dexCount++;
                    if (e.getSize()>MAX_DEX) continue;
                    byte[] bytes;
                    try(InputStream in = zip.getInputStream(e)) { bytes=limitedRead(in,MAX_DEX); }
                    if(bytes==null) continue;
                    for(Target t:scan(bytes,anchorBytes)) if(seen.add(t.toString()))out.add(t);
                }
            } catch (IOException badApk) {
                // Some split paths may not be APK archives. Scan remaining files.
            }
        }
        return out;
    }

    private static byte[] limitedRead(InputStream in,int limit) throws IOException {
        ByteArrayOutputStream out=new ByteArrayOutputStream(128*1024);
        byte[] chunk=new byte[32*1024];int n;
        while((n=in.read(chunk))!=-1) {
            if(out.size()>limit-n)return null;
            out.write(chunk,0,n);
        }
        return out.toByteArray();
    }

    static List<Target> scan(byte[] dex) {
        return scan(dex,ANCHOR_ASCII);
    }
    private static List<Target> scan(byte[] dex,byte[] textAnchor) {
        try { return new Parser(dex).find(textAnchor); }
        catch (RuntimeException malformed) { return new ArrayList<>(); }
    }

    private static final class Parser {
        final byte[] b;
        final int stringsN, stringsOff, typesN, typesOff, protosN, protosOff;
        final int methodsN, methodsOff, classesN, classesOff;
        Parser(byte[] bytes) {
            b=bytes;
            if(b==null||b.length<112||b[0]!='d'||b[1]!='e'||b[2]!='x'||b[3]!='\n') throw new IllegalArgumentException("not_dex");
            if(i32(0x24)!=112 || i32(0x28)!=0x12345678)throw new IllegalArgumentException("header");
            stringsN=i32(0x38);stringsOff=i32(0x3c);
            typesN=i32(0x40);typesOff=i32(0x44);
            protosN=i32(0x48);protosOff=i32(0x4c);
            methodsN=i32(0x58);methodsOff=i32(0x5c);
            classesN=i32(0x60);classesOff=i32(0x64);
            table(stringsOff,stringsN,4);table(typesOff,typesN,4);table(protosOff,protosN,12);
            table(methodsOff,methodsN,8);table(classesOff,classesN,32);
        }
        void table(int off,int n,int bytes) {
            if(n<0 || n>1500000 || off<0 || (long)off+(long)n*bytes>b.length)throw new IllegalArgumentException("table_bounds");
        }
        void check(int p,int n) {
            if(p<0||n<0||(long)p+n>b.length)throw new IllegalArgumentException("bounds");
        }
        int u8(int p){check(p,1);return b[p]&255;}
        int u16(int p){check(p,2);return u8(p)|(u8(p+1)<<8);}
        int i32(int p){check(p,4);return u8(p)|(u8(p+1)<<8)|(u8(p+2)<<16)|(u8(p+3)<<24);}
        int uleb(Pos cursor) {
            int answer=0;
            for(int n=0;n<5;n++){
                int v=u8(cursor.p++);
                answer|=(v&127)<<(n*7);
                if((v&128)==0)return answer;
            }
            throw new IllegalArgumentException("uleb");
        }
        String str(int index) {
            if(index<0||index>=stringsN)throw new IllegalArgumentException("str_index");
            int p=i32(stringsOff+index*4);
            Pos pos=new Pos(p);
            uleb(pos); // UTF-16 length, not byte length.
            int start=pos.p;
            while(u8(pos.p++)!=0){if(pos.p-start>1024)return "";}
            return new String(b,start,pos.p-start-1,StandardCharsets.UTF_8);
        }
        String typ(int idx) {
            if(idx<0||idx>=typesN)throw new IllegalArgumentException("typ_index");
            return str(i32(typesOff+4*idx));
        }
        static final class Pos {int p;Pos(int x){p=x;}}

        List<Target> find(byte[] textAnchor) {
            int anchor=-1;
            for(int k=0;k<stringsN;k++) {
                int off=i32(stringsOff+4*k);
                if(eqAscii(off,textAnchor)) { anchor=k; break; }
            }
            List<Target> out=new ArrayList<>();
            if(anchor<0)return out;
            for(int k=0;k<classesN;k++) {
                int off=classesOff+k*32;
                String cls=typ(i32(off));
                // Never match runtime/Java classes. WeChat's obfuscated classes may
                // live in short packages such as f81, so do not impose a package name.
                if(!cls.startsWith("L")||!cls.endsWith(";"))continue;
                if(cls.startsWith("Landroid/")||cls.startsWith("Ljava/")
                        ||cls.startsWith("Lcom/zilin/"))continue;
                int data=i32(off+24);if(data==0)continue;
                Pos p=new Pos(data);
                int staticFields=uleb(p), instanceFields=uleb(p), direct=uleb(p), virtual=uleb(p);
                if(staticFields>10000||instanceFields>10000||direct>30000||virtual>30000)continue;
                for(int i=0;i<staticFields+instanceFields;i++){uleb(p);uleb(p);}
                int idx=0;
                for(int i=0;i<direct;i++){
                    idx+=uleb(p);uleb(p);int codeOff=uleb(p);
                    if(codeOff!=0&&usesAnchor(codeOff,anchor))add(out,cls,idx);
                }
                idx=0;
                for(int i=0;i<virtual;i++){
                    idx+=uleb(p);uleb(p);int codeOff=uleb(p);
                    if(codeOff!=0&&usesAnchor(codeOff,anchor))add(out,cls,idx);
                }
            }
            return out;
        }
        boolean eqAscii(int data,byte[] w) {
            if(data<=0||data>=b.length)return false;
            int p=data;
            int n=0,v;
            do { if(n++>=5)return false;v=u8(p++); }while((v&128)!=0);
            if(p<0||(long)p+w.length>=b.length)return false;
            for(int i=0;i<w.length;i++)if(b[p+i]!=w[i])return false;
            return b[p+w.length]==0;
        }
        boolean usesAnchor(int codeOff,int anchor) {
            check(codeOff,16);
            int count=i32(codeOff+12);
            if(count<=0||count>200000||codeOff+16L+count*2L>b.length)return false;
            int p=codeOff+16;
            for(int w=0;w<count;w++){
                int op=u16(p+w*2)&255;int sid=-1;
                if(op==0x1a&&w+1<count)sid=u16(p+(w+1)*2);
                if(op==0x1b&&w+2<count)sid=u16(p+(w+1)*2)|(u16(p+(w+2)*2)<<16);
                if(sid==anchor)return true;
            }
            return false;
        }
        void add(List<Target> out,String cls,int index) {
            if(index<0||index>=methodsN)return;
            int m=methodsOff+index*8;
            int owner=u16(m), proto=u16(m+2), nameIndex=i32(m+4);
            if(!typ(owner).equals(cls)||proto>=protosN)return;
            int p=protosOff+12*proto;
            StringBuilder desc=new StringBuilder("(");
            int paramOff=i32(p+8);
            if(paramOff!=0){
                int count=i32(paramOff);
                if(count>30||count<0)return;
                check(paramOff+4,count*2);
                for(int i=0;i<count;i++)desc.append(typ(u16(paramOff+4+2*i)));
            }
            desc.append(')').append(typ(i32(p+4)));
            String pretty=cls.substring(1,cls.length()-1).replace('/','.');
            out.add(new Target(pretty,str(nameIndex),desc.toString()));
        }
    }
}
