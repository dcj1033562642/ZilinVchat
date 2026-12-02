package io.github.zilinhero.zilinvchat;

import android.content.Context;
import android.database.Cursor;
import android.os.Bundle;
import android.util.Log;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Set;

/** Host-side management requests, executed only on the reminder worker. */
final class PriorityChatManager {
    private static String handled="";
    static void handle(Context c,PriorityChatStore.Scope scope,String token){
        if(token==null||token.isEmpty()||token.equals(handled))return;
        try{
            Bundle req=c.getContentResolver().call(PriorityChatBridge.URI,"take",token,null);
            // Null can mean the app closed the request; do not repeatedly start it.
            handled=token;
            if(req==null)return;
            Bundle reply=new Bundle();
            String remove=req.getString("remove"), expected=req.getString("scope");
            if(!PriorityChatStore.valid(scope)){reply.putString("error","微信账号尚未就绪，请打开微信后重试");}
            else {
                String account=PriorityChatStore.scopeToken(scope);
                if(remove!=null){
                    if(!account.equals(expected))throw new IllegalStateException("ScopeMismatch");
                    boolean found=false;
                    for(String id:PriorityChatStore.snapshot(scope))if(PriorityChatStore.entryToken(scope,id).equals(remove)){
                        if(!PriorityChatStore.set(scope,id,false))throw new IllegalStateException("RemoveFailed");found=true;break;
                    }
                    if(!found)throw new IllegalStateException("EntryChanged");
                }
                Set<String> selected=PriorityChatStore.snapshot(scope);
                ArrayList<String> tokens=new ArrayList<>(), labels=new ArrayList<>();
                for(String id:selected){
                    if(tokens.size()>=PriorityChatBridge.LIMIT)break;
                    tokens.add(PriorityChatStore.entryToken(scope,id));
                    labels.add(label(scope,id,tokens.size()));
                }
                if(!PriorityChatStore.valid(scope)||!selected.equals(PriorityChatStore.snapshot(scope)))throw new IllegalStateException("SelectionChanged");
                reply.putString("scope",account);reply.putStringArray("tokens",tokens.toArray(new String[0]));reply.putStringArray("labels",labels.toArray(new String[0]));reply.putInt("total",selected.size());
            }
            c.getContentResolver().call(PriorityChatBridge.URI,"reply",token,reply);
            PriorityChatLog.debug("ZilinPriority","MANAGER_REPLY removed="+(remove!=null&&!reply.containsKey("error"))+" count="+reply.getInt("total",0));
        }catch(Throwable t){
            handled=token;
            Log.w("ZilinPriority","MANAGER_FAILED kind="+t.getClass().getSimpleName());
            try{Bundle b=new Bundle();b.putString("error","名单请求未完成，请刷新后重试");c.getContentResolver().call(PriorityChatBridge.URI,"reply",token,b);}catch(Throwable ignored){}
        }
    }
    private static String label(PriorityChatStore.Scope scope,String id,int number){
        boolean group=id.endsWith("@chatroom");String prefix=group?"群聊 · ":"好友 · ";
        for(Object db:PriorityChatStore.queryHandles(scope)){
            if(!PriorityChatStore.matches(scope,db))continue;
            try{
                Method raw=db.getClass().getMethod("rawQuery",String.class,Object[].class);
                try(Cursor cur=(Cursor)raw.invoke(db,"SELECT conRemark,nickname FROM rcontact WHERE username=? LIMIT 1",(Object)new Object[]{id})){
                    if(cur.moveToFirst()){
                        String name=cur.getString(0);if(name==null||name.trim().isEmpty())name=cur.getString(1);
                        if(name!=null&&!name.trim().isEmpty())return prefix+ChatExportFormatter.singleLine(name,128);
                    }
                }
            }catch(Throwable ignored){}
        }
        return prefix+"未命名会话 "+number;
    }
}
