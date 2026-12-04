package io.github.zilinhero.zilinvchat;

import android.content.res.ColorStateList;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RippleDrawable;
import android.os.SystemClock;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.ImageView;
import android.widget.TextView;

/**
 * Remove competing native surfaces only inside the already verified floating tab bar.
 * Never replace tabs or click listeners; only the explicit icons-only mode hides verified labels.
 * Keep a bounded, throttled pre-draw check because WeChat may rebind its tab backgrounds.
 */
final class NavLayerGuard implements ViewTreeObserver.OnPreDrawListener, View.OnAttachStateChangeListener {
    private static final String TAG = "ZilinVchat";
    private static final int MAX_NODES = 96, MAX_DEPTH = 8, MAX_CHANGES = 64;
    private static final long INTERVAL_MS = 300L;
    private final View bar;
    private final Drawable intended;
    private final boolean night;
    private final NavAppearance appearance;
    private ViewTreeObserver observer;
    private long nextScan;
    private int totalChanges, scans;
    private boolean stopped;
    private int layoutRepairs;
    private boolean layoutVerified;

    private NavLayerGuard(View bar, boolean night, NavAppearance appearance) {
        this.appearance=appearance;
        this.bar = bar;
        this.intended = bar.getBackground();
        this.night = night;
    }

    static void install(View bar, boolean night, NavAppearance appearance) {
        NavLayerGuard guard = new NavLayerGuard(bar, night, appearance);
        bar.addOnAttachStateChangeListener(guard);
        if (bar.isAttachedToWindow()) guard.attach();
    }

    private void attach() {
        if (stopped) return;
        detach();
        observer = bar.getViewTreeObserver();
        if (observer.isAlive()) observer.addOnPreDrawListener(this);
        nextScan = 0L;
    }
    private void detach() {
        if (observer != null && observer.isAlive()) observer.removeOnPreDrawListener(this);
        observer = null;
    }
    @Override public void onViewAttachedToWindow(View v) { attach(); }
    @Override public void onViewDetachedFromWindow(View v) { detach(); }

    @Override public boolean onPreDraw() {
        long now = SystemClock.uptimeMillis();
        if (stopped || now < nextScan || bar.getWidth() <= 0 || bar.getHeight() <= 0
                || !bar.isShown()) return true;
        nextScan = now + INTERVAL_MS;
        try {
            final boolean first = scans++ == 0;
            final int before = totalChanges;
            if (bar.getBackground() != intended && intended != null) {
                replaceBackground(bar, intended);
                totalChanges++;
                Log.i(TAG, "NAV_LAYER_REAPPLY target=bar");
            }
            if (appearance.preset != NavAppearance.LEGACY || !appearance.showLabels) {
                clearForeground(bar, true);
                walk(bar, 0, new int[]{MAX_NODES}, first);
            }
            if (first || totalChanges != before) {
                Log.i(TAG, "NAV_LAYER_SCAN status=ok scan=" + scans + " changed=" + (totalChanges - before)
                        + " total=" + totalChanges + " width=" + bar.getWidth() + " height=" + bar.getHeight());
            }
            // Repair the native row after background changes and before drawing. A bounded
            // number of layout passes avoids a loop if a different WeChat build owns measurement.
            if (layoutRepairs < 3 && NavContentLayout.repair(bar, !layoutVerified)) {
                layoutRepairs++;
                layoutVerified=false;
                nextScan=0L;
                return false;
            }
            if (!appearance.showLabels) NavContentLayout.hideLabels(bar, !layoutVerified);
            if (!layoutVerified) {
                NavContentLayout.verify(bar, appearance.showLabels);
                layoutVerified=true;
            }
            if (totalChanges >= MAX_CHANGES) {
                Log.w(TAG, "NAV_LAYER_SCAN status=budget_exhausted");
                stop();
            }
        } catch (Throwable error) {
            Log.w(TAG, "NAV_LAYER_SCAN status=failed type=" + error.getClass().getSimpleName());
            stop();
        }
        return true;
    }

    private void stop() {
        stopped = true;
        detach();
        bar.removeOnAttachStateChangeListener(this);
    }

    private void walk(View v, int depth, int[] budget, boolean first) {
        if (v == null || depth > MAX_DEPTH || --budget[0] < 0 || totalChanges >= MAX_CHANGES) return;
        boolean root = v == bar;
        boolean group = v instanceof ViewGroup;
        boolean structural = !root && NavLayerRules.isSurface(group, v.getClass() == View.class,
                v instanceof TextView || v instanceof ImageView,
                v.isClickable() || v.isLongClickable(), v.getWidth(), v.getHeight(), bar.getWidth(), bar.getHeight());
        if (first) Log.i(TAG, "NAV_LAYER_NODE depth=" + depth + " class=" + v.getClass().getName()
                + " w=" + v.getWidth() + " h=" + v.getHeight() + " left=" + v.getLeft() + " top=" + v.getTop()
                + " bg=" + name(v.getBackground()) + " fg=" + name(v.getForeground())
                + " structural=" + structural + " clickable=" + v.isClickable() + " visible=" + v.getVisibility()
                + " willNotDraw=" + v.willNotDraw()
                + " image=" + (v instanceof ImageView ? name(((ImageView)v).getDrawable()) : "none"));
        if (structural && v.getVisibility() == View.VISIBLE) {
            Drawable background = v.getBackground();
            if (background != null && !isTransparent(background) && !isBareRipple(background)) {
                Drawable replacement = background instanceof RippleDrawable ? bareRipple() : null;
                replaceBackground(v, replacement);
                totalChanges++;
                Log.i(TAG, "NAV_LAYER_CLEAR layer=background class=" + v.getClass().getName()
                        + " w=" + v.getWidth() + " h=" + v.getHeight() + " from=" + name(background));
            }
            clearForeground(v, false);
        }
        if (group) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount() && budget[0] > 0; i++) walk(g.getChildAt(i), depth + 1, budget, first);
        }
    }

    private void clearForeground(View v, boolean root) {
        if (totalChanges >= MAX_CHANGES) return;
        Drawable foreground = v.getForeground();
        if (foreground == null || isTransparent(foreground) || isBareRipple(foreground)) return;
        v.setForeground(foreground instanceof RippleDrawable ? bareRipple() : null);
        totalChanges++;
        Log.i(TAG, "NAV_LAYER_CLEAR layer=foreground root=" + root + " class=" + v.getClass().getName()
                + " from=" + name(foreground));
    }

    private RippleDrawable bareRipple() {
        return new RippleDrawable(ColorStateList.valueOf(night ? 0x22ffffff : 0x18000000),
                null, new ColorDrawable(0xffffffff));
    }
    private static boolean isBareRipple(Drawable d) {
        if (!(d instanceof RippleDrawable)) return false;
        RippleDrawable r = (RippleDrawable) d;
        for (int i = 0; i < r.getNumberOfLayers(); i++) if (r.getId(i) != android.R.id.mask) return false;
        return true;
    }
    private static boolean isTransparent(Drawable d) {
        return d.getAlpha() == 0 || (d instanceof ColorDrawable && (((ColorDrawable)d).getColor() >>> 24) == 0);
    }
    static void replaceBackground(View v, Drawable drawable) {
        // Background replacement may overwrite native content insets. Preserve both LTR and RTL.
        boolean relative = v.isPaddingRelative();
        int l = v.getPaddingLeft(), r = v.getPaddingRight(), t = v.getPaddingTop(), b = v.getPaddingBottom();
        int start = v.getPaddingStart(), end = v.getPaddingEnd();
        v.setBackground(drawable);
        if (relative) {
            if (!v.isPaddingRelative() || start != v.getPaddingStart() || end != v.getPaddingEnd()
                    || t != v.getPaddingTop() || b != v.getPaddingBottom()) v.setPaddingRelative(start,t,end,b);
        } else if (l != v.getPaddingLeft() || r != v.getPaddingRight() || t != v.getPaddingTop() || b != v.getPaddingBottom()) {
            v.setPadding(l,t,r,b);
        }
    }
    private static String name(Drawable d) { return d == null ? "none" : d.getClass().getSimpleName(); }
}
