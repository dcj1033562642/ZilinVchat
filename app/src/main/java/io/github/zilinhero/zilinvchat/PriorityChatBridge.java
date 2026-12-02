package io.github.zilinhero.zilinvchat;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.SystemClock;
import java.util.UUID;

/** Local, request-scoped bridge. Only the actual WeChat UID may consume/reply.
 * No exported query/read API, disk copy of names or raw chat IDs. */
public final class PriorityChatBridge extends ContentProvider {
    static final Uri URI=Uri.parse("content://io.github.zilinhero.zilinvchat.priority");
    static final int LIMIT=500;
    private static String token="";
    private static Bundle request,response;
    private static long expires;
    private static boolean consumed;
    static synchronized String begin(String scope,String remove){
        token=UUID.randomUUID().toString(); request=new Bundle();response=null;consumed=false;
        request.putString("scope",scope);request.putString("remove",remove);
        expires=SystemClock.elapsedRealtime()+45_000;return token;
    }
    static synchronized Bundle result(String key){return live(key)&&response!=null?new Bundle(response):null;}
    static synchronized void cancel(String key){if(token.equals(key)){token="";request=null;response=null;consumed=false;}}
    private static boolean live(String key){return request!=null&&token.equals(key)&&SystemClock.elapsedRealtime()<expires;}
    @Override public boolean onCreate(){return true;}
    @Override public Bundle call(String method,String arg,Bundle extras){
        String caller=getCallingPackage();
        if(!"com.tencent.mm".equals(caller)||getContext()==null)throw new SecurityException("WeChat only");
        try {
            if(getContext().getPackageManager().getApplicationInfo("com.tencent.mm",0).uid!=Binder.getCallingUid())throw new SecurityException("UID mismatch");
        } catch(android.content.pm.PackageManager.NameNotFoundException e){throw new SecurityException("Unknown caller");}
        synchronized(PriorityChatBridge.class){
            if(!live(arg))return null;
            if("take".equals(method)&&!consumed){consumed=true;return new Bundle(request);}
            if("reply".equals(method)&&consumed&&response==null&&extras!=null){
                // Bound payload; caller cannot obtain any list via this method.
                String[] ids=extras.getStringArray("tokens"), labels=extras.getStringArray("labels");
                if(ids!=null&&(labels==null||ids.length!=labels.length||ids.length>LIMIT))throw new IllegalArgumentException("Invalid list");
                response=new Bundle(extras);return new Bundle();
            }
            return null;
        }
    }
    @Override public Cursor query(Uri u,String[] p,String s,String[] a,String o){throw new SecurityException("No query");}
    @Override public String getType(Uri u){return null;}
    @Override public Uri insert(Uri u,ContentValues v){throw new SecurityException("No insert");}
    @Override public int delete(Uri u,String s,String[] a){throw new SecurityException("No delete");}
    @Override public int update(Uri u,ContentValues v,String s,String[] a){throw new SecurityException("No update");}
}
