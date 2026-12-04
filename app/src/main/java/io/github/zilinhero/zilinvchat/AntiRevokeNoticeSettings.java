package io.github.zilinhero.zilinvchat;
import android.content.SharedPreferences;
/** Optional host-native system notice. Original anti-revoke is independent. */
public final class AntiRevokeNoticeSettings {
    public static final String KEY="anti_revoke_notice_enabled";
    public static final String KEY_CUSTOM_TEXT="anti_revoke_notice_custom_text";
    private AntiRevokeNoticeSettings(){}
    public static String customText(SharedPreferences p){
        try {return AntiRevokeNoticeText.normalize(p==null?null:p.getString(KEY_CUSTOM_TEXT,""));}
        catch(RuntimeException e){return "";}
    }
    public static String text(SharedPreferences p){return AntiRevokeNoticeText.resolve(customText(p));}
    public static boolean enabled(SharedPreferences p){return p!=null&&p.getBoolean(KEY,false);}
}
