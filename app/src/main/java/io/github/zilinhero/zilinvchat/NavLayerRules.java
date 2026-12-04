package io.github.zilinhero.zilinvchat;

/** Pure size checks shared by the guard and JVM regression tests. */
final class NavLayerRules {
    private NavLayerRules() {}
    static boolean isSurface(boolean group, boolean plainView, boolean content,
                             boolean clickable, int w, int h, int barW, int barH) {
        if (content || w <= 0 || h <= 0 || barW <= 0 || barH <= 0) return false;
        // Large layout containers (including clickable tab containers) only.
        if (group && w * 8L >= barW && h * 3L >= barH) return true;
        // Full-width background/line views; never discard clickable leaf controls.
        return plainView && !clickable && w * 4L >= barW * 3L;
    }
    static int availableHeight(int height,int topPadding,int bottomPadding,int margins) {
        return (int)Math.max(0L,(long)height-Math.max(0,topPadding)-Math.max(0,bottomPadding)-Math.max(0,margins));
    }
    /** Center a native icon group inside its tab without moving outside the content column or row. */
    static float iconTranslation(int tabHeight,int contentTop,int contentHeight,int iconTop,int iconHeight,int tabTop,int rowHeight) {
        if(iconHeight<=0 || tabHeight<iconHeight || contentHeight<iconHeight || rowHeight<=0)return Float.NaN;
        float top=(tabHeight-iconHeight)/2f;
        if(top<contentTop || top+iconHeight>contentTop+contentHeight+1 || tabTop+top<0 || tabTop+top+iconHeight>rowHeight+1)return Float.NaN;
        return top-contentTop-iconTop;
    }
    static int gap(int width, int requested) { return Math.max(0, Math.min(requested, width / 12)); }
    static int left(int width, int gap, int index) { return width * index / 4 + gap / 2; }
    static int right(int width, int gap, int index) { return width * (index + 1) / 4 - (gap - gap / 2); }
    static int radius(int requested, int w, int h) { return Math.max(0, Math.min(requested, Math.min(w,h)/2)); }
    static int stroke(int requested, int w, int h) { return Math.max(0, Math.min(requested, Math.min(w,h)/4)); }
}
