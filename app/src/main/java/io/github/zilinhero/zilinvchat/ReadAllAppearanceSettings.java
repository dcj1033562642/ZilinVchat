package io.github.zilinhero.zilinvchat;
import android.content.SharedPreferences;
final class ReadAllAppearanceSettings {
    private static final String P="read_all_appearance_";
    private ReadAllAppearanceSettings(){}
    static ReadAllAppearance read(SharedPreferences p){
        if(p==null)return ReadAllAppearance.defaults(0);
        try{int mode=p.getInt(P+"preset",0);if(mode<0||mode>=ReadAllAppearance.LABELS.length)mode=0;ReadAllAppearance d=ReadAllAppearance.defaults(mode);
            return new ReadAllAppearance(mode,p.getInt(P+"radius",d.radius),p.getInt(P+"opacity",d.opacity),p.getInt(P+"stroke",d.stroke),p.getInt(P+"elevation",d.elevation),p.getInt(P+"blur",d.blur),p.getInt(P+"content",d.content),p.getString(P+"fill",d.fill),p.getString(P+"border",d.border),p.getString(P+"ink",d.ink));
        }catch(RuntimeException e){return ReadAllAppearance.defaults(0);}
    }
    static void write(SharedPreferences.Editor e,ReadAllAppearance a){e.putInt(P+"preset",a.preset).putInt(P+"radius",a.radius).putInt(P+"opacity",a.opacity).putInt(P+"stroke",a.stroke).putInt(P+"elevation",a.elevation).putInt(P+"blur",a.blur).putInt(P+"content",a.content).putString(P+"fill",a.fill).putString(P+"border",a.border).putString(P+"ink",a.ink);}
}
