package io.github.zilinhero.zilinvchat;
final class NavAppearanceSelfTest {
    private static int count;
    private static void check(boolean ok){if(!ok)throw new AssertionError("case "+(count+1));count++;}
    public static void main(String[] args){
        for(boolean night:new boolean[]{false,true}){
            AppearanceSpec a=NavAppearance.defaults(0).spec(night),b=AppearanceSpec.navigationDefault(night);
            check(a.fillColor==b.fillColor&&a.strokeColor==b.strokeColor&&a.cornerDp==b.cornerDp&&a.strokeDp==b.strokeDp&&a.elevationDp==b.elevationDp);
        }
        NavAppearance a=new NavAppearance(1,999,-1,999,999,-10,"aabbcc","#010203");
        check(a.radius==64&&a.opacity==0&&a.stroke==8&&a.elevation==24&&a.gap==0);
        check(a.fill.equals("#AABBCC")&&a.border.equals("#010203"));
        check(a.spec(false).fillColor==0x00aabbcc&&a.spec(false).strokeColor==0xff010203);
        check(NavAppearance.defaults(2).spec(false).fillColor>>>24==0);
        check(NavAppearance.defaults(3).spec(false).elevationDp==0);
        check(NavAppearance.defaults(3).gap==6);
        check(NavAppearance.valid("")&&NavAppearance.valid("#abcdef")&&NavAppearance.valid("112233"));
        check(!NavAppearance.valid("#123")&&!NavAppearance.valid("not a color")&&!NavAppearance.valid(null));
        check(NavAppearance.normalize("bad!").isEmpty());
        check(NavAppearance.defaults(-1).preset==0);
        check(NavAppearance.defaults(1).spec(true).fillColor==0xd928292d);
        check(NavAppearance.LABELS.length==6);
        for(int i=0;i<6;i++){
            NavAppearance d=NavAppearance.defaults(i), h=d.withLabels(false);
            check(d.preset==i && d.showLabels && !h.showLabels && h.preset==i && h.radius==d.radius && h.opacity==d.opacity);
        }
        check(NavAppearance.defaults(4).spec(false).fillColor>>>24==166);
        check(NavAppearance.defaults(4).spec(true).fillColor>>>24==166);
        NavAppearance blur=NavAppearance.defaults(5);
        check(blur.preset==5 && blur.blurDp==18 && blur.opacity==22 && blur.showLabels);
        check(blur.withLabels(false).blurDp==18 && !blur.withLabels(false).showLabels);
        check(new NavAppearance(5,38,22,1,5,4,"","",true,-5).blurDp==0);
        check(new NavAppearance(5,38,22,1,5,4,"","",false,99).blurDp==32);
        check(new NavAppearance(4,38,65,1,5,4,"","",true).preset==4);
        check(blur.spec(false).fillColor>>>24==56);
        check(blur.spec(true).fillColor>>>24==56);
        check(NavAppearance.defaults(0).preset==0);
        System.out.println("PASS NavAppearance cases="+count);
    }
}
