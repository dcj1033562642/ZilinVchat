package io.github.zilinhero.zilinvchat;

import android.content.SharedPreferences;

/** Shared settings. The default is deliberately disabled. */
final class PriorityChatSettings {
    static final String ENABLED="priority_chat_enabled", MINUTES="priority_chat_minutes", PATTERN="priority_chat_pattern", MUTE="priority_chat_respect_mute", REQUEST="priority_chat_request";
    final boolean enabled,respectMute;
    final int minutes,pattern;
    PriorityChatSettings(boolean e,int m,int p,boolean mute){enabled=e;minutes=Math.max(1,Math.min(120,m));pattern=p>=0&&p<=2?p:1;respectMute=mute;}
    static PriorityChatSettings read(SharedPreferences p){
        if(p==null)return new PriorityChatSettings(false,5,1,false);
        try{return new PriorityChatSettings(p.getBoolean(ENABLED,false),p.getInt(MINUTES,5),p.getInt(PATTERN,1),p.getBoolean(MUTE,false));}
        catch(RuntimeException e){return new PriorityChatSettings(false,5,1,false);}
    }
    long interval(){return minutes*60_000L;}
    String patternName(){return pattern==0?"single":pattern==2?"long":"triple";}
    long[] waveform(){return pattern==0?new long[]{0,350}:pattern==2?new long[]{0,1000}:new long[]{0,350,180,350,180,350};}
    static void mirror(SharedPreferences local,SharedPreferences.Editor e){
        PriorityChatSettings s=read(local);e.putBoolean(ENABLED,s.enabled).putInt(MINUTES,s.minutes).putInt(PATTERN,s.pattern).putBoolean(MUTE,s.respectMute).putString(REQUEST,local.getString(REQUEST,""));
    }
}
