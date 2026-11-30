package io.github.zilinhero.zilinvchat;
import android.content.SharedPreferences;
/** Optional host-native system notice. Original anti-revoke is independent. */
public final class AntiRevokeNoticeSettings {
    public static final String KEY="anti_revoke_notice_enabled";
    private AntiRevokeNoticeSettings(){}
    public static boolean enabled(SharedPreferences p){return p!=null&&p.getBoolean(KEY,false);}
}
