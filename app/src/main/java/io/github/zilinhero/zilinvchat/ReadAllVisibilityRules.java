package io.github.zilinhero.zilinvchat;

/** Pure geometry: use the clipped overlap in root coordinates, including a nonzero root origin. */
final class ReadAllVisibilityRules {
    private ReadAllVisibilityRules() {}
    static boolean coversConversationPage(int vl,int vt,int vr,int vb,int l,int t,int r,int b){
        if(vr<=vl || vb<=vt || r<=l || b<=t)return false;
        int overlapW=Math.min(vr,r)-Math.max(vl,l);
        int overlapH=Math.min(vb,b)-Math.max(vt,t);
        // During a horizontal tab swipe, switch as the conversation page crosses the midpoint.
        return overlapW>(vr-vl)/2 && overlapH>0;
    }
}
