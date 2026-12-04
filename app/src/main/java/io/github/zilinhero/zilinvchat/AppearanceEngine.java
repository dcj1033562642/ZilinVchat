package io.github.zilinhero.zilinvchat;

import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.view.View;

/** Common renderer. Does not change layout, whole-view opacity, click listeners or child views. */
final class AppearanceEngine {
    private AppearanceEngine() {}

    static GradientDrawable background(View view, AppearanceSpec spec) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setColor(spec.fillColor);
        drawable.setCornerRadius(dp(view, spec.cornerDp));
        if (spec.strokeDp > 0) drawable.setStroke(dp(view, spec.strokeDp), spec.strokeColor);
        return drawable;
    }

    static void apply(View view, AppearanceSpec spec) {
        // Construct before mutating the view. Call only on the UI thread.
        GradientDrawable drawable = background(view, spec);
        view.setBackground(drawable);
        view.setElevation(dp(view, spec.elevationDp));
    }

    /** Four equal background segments; leaves all native tab children and click handlers untouched. */
    static void applyNavigation(View view, NavAppearance appearance, boolean night) {
        if(view.getBackground() instanceof LiveBlurBackground) ((LiveBlurBackground)view.getBackground()).dispose();
        AppearanceSpec spec=appearance.spec(night);
        if(appearance.preset==NavAppearance.LIVE_BLUR) {
            LiveBlurBackground drawable=new LiveBlurBackground(view,spec,night,!appearance.border.isEmpty(),appearance.blurDp);
            NavLayerGuard.replaceBackground(view,drawable);
            view.setElevation(dp(view,spec.elevationDp));
            drawable.install();
            return;
        }
        if(appearance.preset==NavAppearance.LEGACY) { apply(view,spec); return; }
        if(appearance.preset==NavAppearance.GLASS) {
            NavLayerGuard.replaceBackground(view,new GlassBackground(view,spec,night,!appearance.border.isEmpty()));
            view.setElevation(dp(view,spec.elevationDp));
            return;
        }
        if(appearance.preset!=NavAppearance.SPLIT) {
            NavLayerGuard.replaceBackground(view,background(view,spec));
            view.setElevation(dp(view,spec.elevationDp));
            return;
        }
        NavLayerGuard.replaceBackground(view,new SegmentedBackground(view,spec,appearance.gap));
        view.setElevation(0);
    }

    static void applyReadAll(android.widget.TextView view, ReadAllAppearance appearance, boolean night) {
        if(view.getBackground() instanceof LiveBlurBackground) ((LiveBlurBackground)view.getBackground()).dispose();
        AppearanceSpec spec=appearance.spec(night);
        if(appearance.preset==ReadAllAppearance.LIVE_BLUR){
            LiveBlurBackground drawable=new LiveBlurBackground(view,spec,night,!appearance.border.isEmpty(),appearance.blur);
            NavLayerGuard.replaceBackground(view,drawable);view.setElevation(dp(view,spec.elevationDp));drawable.install();
        }else if(appearance.preset==ReadAllAppearance.GLASS){
            NavLayerGuard.replaceBackground(view,new GlassBackground(view,spec,night,!appearance.border.isEmpty()));view.setElevation(dp(view,spec.elevationDp));
        }else apply(view,spec);
        view.setText(appearance.displayText());view.setTextColor(appearance.inkColor(night));
        view.setTextSize(appearance.content==1?16:11);
        view.setPadding(dp(view,appearance.content==1?0:8),0,dp(view,appearance.content==1?0:8),0);
    }

    private static final class SegmentedBackground extends Drawable {
        private final GradientDrawable[] cells = new GradientDrawable[4];
        private final int gap, radius, stroke, edge;
        SegmentedBackground(View view,AppearanceSpec spec,int gapDp) {
            gap=dp(view,gapDp);
            radius=dp(view,spec.cornerDp); stroke=dp(view,spec.strokeDp); edge=spec.strokeColor;
            for(int i=0;i<4;i++) cells[i]=background(view,spec);
        }
        @Override protected void onBoundsChange(Rect bounds) {
            int width=bounds.width();
            int safeGap=NavLayerRules.gap(width,gap);
            for(int i=0;i<4;i++) {
                int left=bounds.left+NavLayerRules.left(width,safeGap,i);
                int right=bounds.left+NavLayerRules.right(width,safeGap,i);
                int cellWidth=Math.max(0,right-left);
                cells[i].setCornerRadius(NavLayerRules.radius(radius,cellWidth,bounds.height()));
                cells[i].setStroke(NavLayerRules.stroke(stroke,cellWidth,bounds.height()),edge);
                cells[i].setBounds(left,bounds.top,Math.max(left,right),bounds.bottom);
            }
        }
        @Override public void draw(Canvas canvas){ for(GradientDrawable cell:cells) cell.draw(canvas); }
        @Override public void setAlpha(int alpha){ for(GradientDrawable cell:cells) cell.setAlpha(alpha); invalidateSelf(); }
        @Override public void setColorFilter(ColorFilter filter){ for(GradientDrawable cell:cells) cell.setColorFilter(filter); invalidateSelf(); }
        @Override public int getOpacity(){ return PixelFormat.TRANSLUCENT; }
    }

    private static int dp(View view, int value) {
        return Math.round(value * view.getResources().getDisplayMetrics().density);
    }
}
