package io.github.zilinhero.zilinvchat;

import android.content.Context;
import android.util.Log;
import java.io.File;
import java.io.FileInputStream;
import java.lang.reflect.Field;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

/**
 * Resolve ONLY the selected local voice (received OR sent, type 34), using its real WeChat
 * message storage key. Does not call playback, send anything or read other
 * message records. Never logs filenames, keys, paths, or audio.
 *
 * WeChat's real playback path was previously shown to contain field_imgPath.
 * Directory walk is restricted to voice/voice2 trees in this app's own files,
 * with a short deadline and bounded number of entries.
 */
final class VoiceRelayReceivedResolver {
    private static final String TAG="ZilinVchat";
    private static final int MAX_ENTRIES=18000;
    private static final long DEADLINE_MS=2800;
    private static final byte[] HEADER = new byte[]{2,'#','!','S','I','L','K','_','V','3'};
    private VoiceRelayReceivedResolver(){}

    static File resolve(Context context,Object selected) {
        if(context==null || selected==null || !numEquals(selected,"field_type",34)
                || !validDirection(selected))return null;
        Object val=field(selected,"field_imgPath");
        if(!(val instanceof String))return null;
        String key=((String)val).trim();
        if(key.length()<6 || key.length()>180 || key.contains("..") || key.contains("/"))return null;
        long deadline=System.nanoTime()+DEADLINE_MS*1_000_000L;
        try {
            File direct=new File(key);
            if(direct.isAbsolute() && matchesFile(direct,key))return direct;
            File app=context.getFilesDir().getParentFile();
            if(app==null)return null;
            Set<String> seen=new HashSet<>();
            File[] roots={
                new File(app,"MicroMsg"),new File(app,"files/MicroMsg"),
                new File(app,"files"), new File(app,"cache/MicroMsg"),
                context.getExternalFilesDir(null)
            };
            // Discover voice2 directories, not arbitrary private data files.
            int[] budget={MAX_ENTRIES};
            for(File root:roots) {
                File f=scan(root,key,0,false,deadline,budget,seen);
                if(f!=null){Log.i(TAG,"VOICE_NATIVE_SOURCE status=resolved_by_storage_key");return f;}
                if(System.nanoTime()>deadline || budget[0]<=0)break;
            }
        }catch(Throwable t){Log.w(TAG,"VOICE_NATIVE_SOURCE status=resolver_failed kind="+t.getClass().getSimpleName());}
        Log.i(TAG,"VOICE_NATIVE_SOURCE status=not_found_without_playback");
        return null;
    }

    private static File scan(File dir,String key,int depth,boolean voiceTree,long deadline,
                             int[] budget,Set<String> seen) {
        if(dir==null || !dir.isDirectory() || depth>9 || budget[0]<=0 || System.nanoTime()>deadline)return null;
        String name=dir.getName().toLowerCase(java.util.Locale.ROOT);
        boolean insideVoice=voiceTree || name.equals("voice") || name.equals("voice2")
                || name.equals("voice3");
        if(!insideVoice && depth>4)return null;
        String absolute=dir.getAbsolutePath();
        if(!seen.add(absolute))return null;
        File[] children=dir.listFiles();
        if(children==null)return null;
        for(File child:children) {
            if(--budget[0]<=0 || System.nanoTime()>deadline)return null;
            if(child.isFile()) {
                if(insideVoice && matchesFile(child,key))return child;
            } else if(child.isDirectory()) {
                if(!insideVoice && depth<=4) {
                    String n=child.getName();
                    // Account-hash dirs and voice/media dirs, not message DBs,
                    // preferences, caches, webview profiles, etc.
                    String low=n.toLowerCase(java.util.Locale.ROOT);
                    if(!(low.startsWith("voice") || low.equals("micromsg")
                            || n.matches("[0-9a-fA-F]{32}") || low.equals("files"))) continue;
                }
                File found=scan(child,key,depth+1,insideVoice,deadline,budget,seen);
                if(found!=null)return found;
            }
        }
        return null;
    }

    private static boolean matchesFile(File file,String key) {
        try {
            if(!file.isFile() || !file.canRead() || file.length()<16 || file.length()>8_388_608L)return false;
            String name=file.getName();
            if(!name.toLowerCase(java.util.Locale.ROOT).endsWith(".amr") || !name.contains(key))return false;
            byte[] buf=new byte[HEADER.length];
            try(FileInputStream in=new FileInputStream(file)) {
                if(in.read(buf)!=HEADER.length)return false;
                for(int i=0;i<HEADER.length;i++)if(buf[i]!=HEADER[i])return false;
            }
            return true;
        }catch(Throwable t){return false;}
    }
    private static boolean validDirection(Object selected) {
        Object direction=field(selected,"field_isSend");
        return direction instanceof Number
                && (((Number)direction).intValue()==0 || ((Number)direction).intValue()==1);
    }
    private static boolean numEquals(Object obj,String key,int n) {
        Object v=field(obj,key);
        return v instanceof Number && ((Number)v).intValue()==n;
    }
    private static Object field(Object obj,String name) {
        if(obj==null)return null;
        for(Class<?> c=obj.getClass();c!=null && c!=Object.class;c=c.getSuperclass()){
            try{Field f=c.getDeclaredField(name);f.setAccessible(true);return f.get(obj);}
            catch(NoSuchFieldException ignore){}
            catch(Throwable t){return null;}
        }
        return null;
    }
}
