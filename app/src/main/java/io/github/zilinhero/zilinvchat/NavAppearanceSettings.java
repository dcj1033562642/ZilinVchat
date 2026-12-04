package io.github.zilinhero.zilinvchat;

import android.content.SharedPreferences;

final class NavAppearanceSettings {
    private static final String P="nav_appearance_";
    private NavAppearanceSettings() {}
    static NavAppearance read(SharedPreferences p) {
        if(p==null) return NavAppearance.defaults(0);
        try {
            int mode=p.getInt(P+"preset",0); if(mode<0||mode>=NavAppearance.LABELS.length) mode=0;
            NavAppearance d=NavAppearance.defaults(mode);
            return new NavAppearance(mode,p.getInt(P+"radius",d.radius),p.getInt(P+"opacity",d.opacity),p.getInt(P+"stroke",d.stroke),p.getInt(P+"elevation",d.elevation),p.getInt(P+"gap",d.gap),p.getString(P+"fill",d.fill),p.getString(P+"border",d.border),p.getBoolean(P+"show_labels",true),p.getInt(P+"blur_dp",d.blurDp));
        } catch (RuntimeException e) { return NavAppearance.defaults(0); }
    }
    static void write(SharedPreferences.Editor e,NavAppearance a) {
        e.putInt(P+"preset",a.preset).putInt(P+"radius",a.radius).putInt(P+"opacity",a.opacity)
                .putInt(P+"stroke",a.stroke).putInt(P+"elevation",a.elevation).putInt(P+"gap",a.gap)
                .putString(P+"fill",a.fill).putString(P+"border",a.border).putBoolean(P+"show_labels",a.showLabels).putInt(P+"blur_dp",a.blurDp);
    }
}
