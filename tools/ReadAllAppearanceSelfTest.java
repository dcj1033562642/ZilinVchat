package io.github.zilinhero.zilinvchat;
final class ReadAllAppearanceSelfTest {
    private static int count;
    private static void check(boolean b){count++;if(!b)throw new AssertionError("case "+count);}
    public static void main(String[] args){
        ReadAllAppearance legacy=ReadAllAppearance.defaults(0);
        check(legacy.spec(false).fillColor==AppearanceSpec.readAllDefault().fillColor);
        check(legacy.spec(true).cornerDp==19);check(legacy.widthDp()==88);check(legacy.heightDp()==34);check(legacy.inkColor(false)==0xffffffff);check(legacy.displayText().equals("全部已读"));
        for(int mode=0;mode<ReadAllAppearance.LABELS.length;mode++){
            ReadAllAppearance d=ReadAllAppearance.defaults(mode);check(d.preset==mode);
            for(int content=0;content<3;content++){
                ReadAllAppearance a=new ReadAllAppearance(mode,d.radius,d.opacity,d.stroke,d.elevation,d.blur,content,"#112233","#445566","#778899");
                check(a.widthDp()==new int[]{88,34,108}[content]);check(a.heightDp()==34);check(a.inkColor(true)==0xff778899);
                if(mode!=0){check((a.spec(false).fillColor&0xffffff)==0x112233);check(a.spec(true).strokeColor==0xff445566);}
            }
        }
        ReadAllAppearance a=new ReadAllAppearance(99,-1,120,99,-1,99,99,"invalid","abcdef","bad");check(a.preset==4);check(a.radius==0);check(a.opacity==100);check(a.stroke==8);check(a.elevation==0);check(a.blur==32);check(a.content==2);check(a.fill.isEmpty());check(a.border.equals("#ABCDEF"));check(a.ink.isEmpty());
        check(ReadAllAppearance.defaults(4).spec(true).fillColor!=ReadAllAppearance.defaults(4).spec(false).fillColor);
        System.out.println("PASS read-all appearance assertions="+count);
    }
}
