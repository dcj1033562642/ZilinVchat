package io.github.zilinhero.zilinvchat;

/** Pure immutable navigation appearance. Legacy values are never changed by new defaults. */
final class NavAppearance {
    static final int LEGACY=0, CAPSULE=1, OUTLINE=2, SPLIT=3, GLASS=4, LIVE_BLUR=5;
    static final String[] LABELS={"原有样式", "自定义胶囊", "极简描边", "独立四按钮", "液态玻璃（仿玻璃）", "液态玻璃（真实背景模糊）"};
    final int preset, radius, opacity, stroke, elevation, gap, blurDp;
    final String fill, border;
    final boolean showLabels;
    NavAppearance(int preset,int radius,int opacity,int stroke,int elevation,int gap,String fill,String border) {
        this(preset,radius,opacity,stroke,elevation,gap,fill,border,true);
    }
    NavAppearance(int preset,int radius,int opacity,int stroke,int elevation,int gap,String fill,String border,boolean showLabels) {
        this(preset,radius,opacity,stroke,elevation,gap,fill,border,showLabels,18);
    }
    NavAppearance(int preset,int radius,int opacity,int stroke,int elevation,int gap,String fill,String border,boolean showLabels,int blurDp) {
        this.showLabels=showLabels; this.blurDp=clamp(blurDp,0,32);
        this.preset=clamp(preset,0,LIVE_BLUR); this.radius=clamp(radius,0,64); this.opacity=clamp(opacity,0,100);
        this.stroke=clamp(stroke,0,8); this.elevation=clamp(elevation,0,24); this.gap=clamp(gap,0,16);
        this.fill=normalize(fill); this.border=normalize(border);
    }
    static NavAppearance defaults(int preset) {
        switch(preset) {
            case LIVE_BLUR: return new NavAppearance(preset,38,22,1,5,4,"","",true,18);
            case GLASS: return new NavAppearance(preset,38,65,1,5,4,"","");
            case OUTLINE: return new NavAppearance(preset,28,0,1,0,4,"","");
            case SPLIT: return new NavAppearance(preset,20,85,1,0,6,"","");
            case CAPSULE: return new NavAppearance(preset,28,85,1,7,4,"","");
            default: return new NavAppearance(LEGACY,38,100,1,7,4,"","");
        }
    }
    NavAppearance withLabels(boolean value) { return new NavAppearance(preset,radius,opacity,stroke,elevation,gap,fill,border,value,blurDp); }
    static String normalize(String s) {
        if(s==null) return "";
        s=s.trim(); if(s.isEmpty()) return "";
        if(s.matches("#?[0-9a-fA-F]{6}")) return (s.startsWith("#")?s:"#"+s).toUpperCase(java.util.Locale.ROOT);
        return "";
    }
    static boolean valid(String s) { return s!=null && (s.trim().isEmpty() || !normalize(s).isEmpty()); }
    AppearanceSpec spec(boolean night) {
        AppearanceSpec old=AppearanceSpec.navigationDefault(night);
        if(preset==LEGACY) return old;
        int bg=fill.isEmpty()?old.fillColor:parse(fill);
        int edge=border.isEmpty()?(preset==OUTLINE?(night?0x88ffffff:0x66000000):old.strokeColor):parse(border);
        return new AppearanceSpec(bg,edge,radius,stroke,preset==SPLIT?0:elevation).withBackgroundOpacity(opacity);
    }
    private static int parse(String color) { return 0xff000000 | Integer.parseInt(color.substring(1),16); }
    private static int clamp(int v,int lo,int hi){return Math.max(lo,Math.min(hi,v));}
}
