package io.github.zilinhero.zilinvchat;
final class NavLayerRulesSelfTest {
    private static int count;
    private static void check(boolean ok) { if (!ok) throw new AssertionError("case " + (count+1)); count++; }
    public static void main(String[] args) {
        check(NavLayerRules.isSurface(true,false,false,true,548,80,548,120));
        check(NavLayerRules.isSurface(true,false,false,true,137,80,548,120));
        check(!NavLayerRules.isSurface(true,false,false,false,26,26,548,120));
        check(!NavLayerRules.isSurface(false,false,true,true,137,80,548,120));
        check(NavLayerRules.isSurface(false,true,false,false,548,1,548,120));
        check(!NavLayerRules.isSurface(false,true,false,true,548,1,548,120));
        check(!NavLayerRules.isSurface(false,true,false,false,0,1,548,120));
        check(NavLayerRules.availableHeight(120,0,0,0)==120);
        check(NavLayerRules.availableHeight(120,0,46,0)==74);
        check(NavLayerRules.availableHeight(120,4,5,3)==108);
        check(NavLayerRules.availableHeight(20,10,20,0)==0);
        check(NavLayerRules.availableHeight(120,-1,-1,-1)==120);
        check(NavLayerRules.gap(548,100)==45);
        check(NavLayerRules.radius(116,108,120)==54);
        check(NavLayerRules.stroke(30,40,120)==10);
        check(NavLayerRules.iconTranslation(120,11,99,0,62,0,120)==18f);
        check(Float.isNaN(NavLayerRules.iconTranslation(120,11,99,0,62,0,74)));
        check(Float.isNaN(NavLayerRules.iconTranslation(50,0,50,0,62,0,50)));
        check(NavLayerRules.iconTranslation(100,10,80,0,60,0,100)==10f);
        check(Float.isNaN(NavLayerRules.iconTranslation(120,40,80,0,62,0,120)));
        for(int w=1;w<=1000;w++) {
            int gap=NavLayerRules.gap(w,999);
            for(int i=0;i<4;i++) {
                int l=NavLayerRules.left(w,gap,i),r=NavLayerRules.right(w,gap,i);
                check(l>=0&&r>=l&&r<=w);
                if(i>0)check(l-NavLayerRules.right(w,gap,i-1)==gap);
                check(Math.abs((l+r)/2.0 - w*(i+0.5)/4.0)<=1.5);
            }
        }
        System.out.println("PASS NavLayerRules cases="+count);
    }
}
