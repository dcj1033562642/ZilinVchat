package io.github.zilinhero.zilinvchat;

/** Independent appearance settings; preset 0 reproduces the previous button exactly. */
final class ReadAllAppearance {
    static final int LEGACY=0,SOLID=1,OUTLINE=2,GLASS=3,LIVE_BLUR=4;
    static final String[] LABELS={"原有样式","自定义实色","极简描边","液态玻璃（仿玻璃）","液态玻璃（真实背景模糊）"};
    static final String[] CONTENT={"仅文字","仅图标","图标与文字"};
    final int preset,radius,opacity,stroke,elevation,blur,content;
    final String fill,border,ink;
    ReadAllAppearance(int preset,int radius,int opacity,int stroke,int elevation,int blur,int content,String fill,String border,String ink){
        this.preset=clamp(preset,0,LIVE_BLUR);this.radius=clamp(radius,0,64);this.opacity=clamp(opacity,0,100);this.stroke=clamp(stroke,0,8);this.elevation=clamp(elevation,0,24);this.blur=clamp(blur,0,32);this.content=clamp(content,0,2);
        this.fill=NavAppearance.normalize(fill);this.border=NavAppearance.normalize(border);this.ink=NavAppearance.normalize(ink);
    }
    static ReadAllAppearance defaults(int mode){
        switch(mode){
            case SOLID:return new ReadAllAppearance(mode,19,100,0,3,0,0,"","","");
            case OUTLINE:return new ReadAllAppearance(mode,19,0,1,0,0,0,"","","");
            case GLASS:return new ReadAllAppearance(mode,19,65,1,4,0,0,"","","");
            case LIVE_BLUR:return new ReadAllAppearance(mode,19,22,1,4,2,0,"","","");
            default:return new ReadAllAppearance(LEGACY,19,90,0,0,0,0,"","","");
        }
    }
    int widthDp(){return content==1?34:content==2?108:88;}
    int heightDp(){return 34;}
    AppearanceSpec spec(boolean night){
        if(preset==LEGACY)return AppearanceSpec.readAllDefault();
        boolean glass=preset==GLASS||preset==LIVE_BLUR;
        int bg=fill.isEmpty()?(glass?(night?0xff28292d:0xfff4f5f7):0xff00a86b):parse(fill);
        int edge=border.isEmpty()?(glass?(night?0x48ffffff:0x1c000000):0xff00a86b):parse(border);
        return new AppearanceSpec(bg,edge,radius,stroke,elevation).withBackgroundOpacity(opacity);
    }
    int inkColor(boolean night){if(!ink.isEmpty())return parse(ink);return preset==LEGACY||preset==SOLID?0xffffffff:preset==OUTLINE?(night?0xff68e4ae:0xff008650):night?0xffeeeeee:0xff252525;}
    String displayText(){return content==1?"✓✓":content==2?"✓✓  全部已读":"全部已读";}
    private static int parse(String s){return 0xff000000|Integer.parseInt(s.substring(1),16);}
    private static int clamp(int v,int lo,int hi){return Math.max(lo,Math.min(hi,v));}
}
