package io.github.zilinhero.zilinvchat;

import android.app.Activity;
import android.content.res.Configuration;
import android.graphics.drawable.Drawable;
import android.util.Log;
import android.widget.FrameLayout;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Configurable-size, configurable-opacity floating native tab bar.
 *
 * We only resize/restyle WeChat's existing LauncherUIBottomTabView.
 * We do NOT replace or synthesize tab clicks: unread badges, selection,
 * and long-press handlers remain owned by WeChat.
 *
 * View class based on public analysis of WeChat's LauncherUI; this is
 * original implementation, not a dependency on any other module.
 */
final class FloatingNavHook {
    private static final String TAG = "ZilinVchat";
    private static final String NATIVE_BAR = "com.tencent.mm.ui.LauncherUIBottomTabView";
    // Visually shrink the complete native bar, including its four tabs and badges.
    // Scale properties (not smaller layout params) preserve internal tab spacing.
    private static final int MAX_ATTEMPTS = 18;
    private static final long RETRY_MS = 450L;
    private static final Set<Activity> scheduled =
            Collections.newSetFromMap(new WeakHashMap<>());

    private FloatingNavHook() {}

    static void onLauncherResumed(Activity activity, int scalePercent, int alphaPercent, NavAppearance appearance) {
        if (!activity.getClass().getName().contains("LauncherUI")) return;
        final float visualScale = FloatingNavSettings.clampScale(scalePercent) / 100f;
        final float visualAlpha = FloatingNavSettings.clampAlpha(alphaPercent) / 100f;
        if (!scheduled.add(activity)) return;
        View decor = activity.getWindow() == null ? null : activity.getWindow().getDecorView();
        if (decor == null) {
            scheduled.remove(activity);
            return;
        }
        Log.i(TAG, "NAV_ATTACH_STARTED");
        decor.postDelayed(new Runnable() {
            private int attempts;
            @Override public void run() {
                if (activity.isDestroyed() || !decor.isAttachedToWindow()) {
                    scheduled.remove(activity);
                    return;
                }
                attempts++;
                View bar = findNativeTabBar(decor, new int[]{2600});
                if (bar != null && bar.getWidth() > 0 && bar.getHeight() > 0) {
                    if (restyleBar(bar, visualScale, visualAlpha, appearance)) return;
                    // A known but unsupported layout should not be forced.
                    scheduled.remove(activity);
                    return;
                }
                if (attempts < MAX_ATTEMPTS) {
                    decor.postDelayed(this, RETRY_MS);
                } else {
                    Log.w(TAG, "NAV_NOT_FOUND class=LauncherUIBottomTabView attempts=" + attempts);
                    scheduled.remove(activity);
                }
            }
        }, 550L);
    }

    private static View findNativeTabBar(View node, int[] budget) {
        if (node == null || --budget[0] < 0) return null;
        String actualName = node.getClass().getName();
        if (NATIVE_BAR.equals(actualName) || actualName.endsWith(".LauncherUIBottomTabView")) {
            return node;
        }
        if (node instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) node;
            for (int i = 0; i < group.getChildCount() && budget[0] > 0; i++) {
                View match = findNativeTabBar(group.getChildAt(i), budget);
                if (match != null) return match;
            }
        }
        return null;
    }

    private static boolean restyleBar(View bar, float visualScale, float visualAlpha, NavAppearance appearance) {
        ViewParent actualParent = bar.getParent();
        ViewGroup.LayoutParams actualParams = bar.getLayoutParams();
        // Layout adaptation is intentionally restricted to the known FrameLayout case.
        if (!(actualParent instanceof FrameLayout)
                || !(actualParams instanceof FrameLayout.LayoutParams)) {
            Log.w(TAG, "NAV_LAYOUT_UNSUPPORTED parent="
                    + (actualParent == null ? "null" : actualParent.getClass().getName())
                    + " params=" + (actualParams == null ? "null" : actualParams.getClass().getName()));
            return false;
        }
        FrameLayout parent = (FrameLayout) actualParent;
        FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) actualParams;
        final int parentWidth = parent.getWidth();
        final int barHeight = bar.getHeight();
        final int nativeWidth = bar.getWidth();
        final int maxHeight = dp(bar, 128);
        // Avoid changing unrelated views or a collapsed/huge view.
        if (parentWidth <= dp(bar, 250) || barHeight < dp(bar, 38) || barHeight > maxHeight) {
            Log.w(TAG, "NAV_GEOMETRY_UNSUPPORTED parentW=" + parentWidth
                    + " nativeW=" + nativeWidth + " nativeH=" + barHeight);
            return false;
        }
        final int newWidth = Math.min(dp(bar, 302), parentWidth - dp(bar, 36));
        final int newHeight = Math.max(dp(bar, 57), Math.min(barHeight, dp(bar, 66)));
        final int origWidth = params.width;
        final int origHeight = params.height;
        final int origGravity = params.gravity;
        final int origBottomMargin = params.bottomMargin;
        final int origLeftMargin = params.leftMargin;
        final int origRightMargin = params.rightMargin;
        final int origTopMargin = params.topMargin;
        final Drawable origBackground = bar.getBackground();
        final float origElevation = bar.getElevation();
        final float origScaleX = bar.getScaleX();
        final float origScaleY = bar.getScaleY();
        final float origAlpha = bar.getAlpha();

        Log.i(TAG, "NAV_HOST_FOUND bar=" + bar.getClass().getName()
                + " nativeW=" + nativeWidth + " nativeH=" + barHeight
                + " parentW=" + parentWidth);
        try {
            final boolean night = (bar.getResources().getConfiguration().uiMode
                    & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
            AppearanceSpec spec = appearance.spec(night);

            params.width = newWidth;
            params.height = newHeight;
            params.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
            params.bottomMargin = dp(bar, 14);
            params.leftMargin = 0;
            params.rightMargin = 0;
            params.topMargin = 0;
            bar.setLayoutParams(params);
            AppearanceEngine.applyNavigation(bar, appearance, night);
            Log.i(TAG, "APPEARANCE_APPLIED target=navigation preset=" + appearance.preset + " radiusDp=" + spec.cornerDp + " backgroundPercent=" + (appearance.preset==0?100:appearance.opacity) + " strokeDp=" + spec.strokeDp + " elevationDp=" + spec.elevationDp + " gapDp=" + appearance.gap + " showLabels=" + appearance.showLabels + " blurDp=" + appearance.blurDp + " night=" + night);
            // Android applies the same transform to rendering and hit-testing.
            // This scales the existing four clickable tabs instead of replacing clicks.
            // Pivot defaults to the centre, so the floating pill stays centred.
            bar.setScaleX(visualScale);
            bar.setScaleY(visualScale);
            // Apply transparency to the entire pill (background, icons and labels).
            bar.setAlpha(visualAlpha);
            bar.requestLayout();
            // Phase 5b: native child surfaces must not cover the custom material.
            // Keep legacy background behavior when labels are shown; repair the row in all styles.
            NavLayerGuard.install(bar, night, appearance);
            Log.i(TAG, "NAV_STYLE_APPLIED width=" + newWidth
                    + " height=" + newHeight + " bottomMargin=" + dp(bar, 14)
                    + " night=" + night);
            Log.i(TAG, "NAV_VISUAL_APPLIED scale=" + visualScale
                    + " alpha=" + visualAlpha);
            bar.postDelayed(() -> {
                if (bar.getParent() == parent) {
                    Log.i(TAG, "NAV_MEASURE_VERIFY width=" + bar.getWidth()
                            + " height=" + bar.getHeight()
                            + " visualW=" + Math.round(bar.getWidth() * bar.getScaleX())
                            + " visualH=" + Math.round(bar.getHeight() * bar.getScaleY())
                            + " scaleX=" + bar.getScaleX()
                            + " scaleY=" + bar.getScaleY()
                            + " alpha=" + bar.getAlpha()
                            + " attached=" + bar.isAttachedToWindow());
                }
            }, 500);
            return true;
        } catch (Throwable error) {
            // Restore all the values we touched if anything fails.
            try {
                params.width = origWidth;
                params.height = origHeight;
                params.gravity = origGravity;
                params.bottomMargin = origBottomMargin;
                params.leftMargin = origLeftMargin;
                params.rightMargin = origRightMargin;
                params.topMargin = origTopMargin;
                bar.setLayoutParams(params);
                if(bar.getBackground() instanceof LiveBlurBackground) ((LiveBlurBackground)bar.getBackground()).dispose();
                bar.setBackground(origBackground);
                bar.setElevation(origElevation);
                bar.setScaleX(origScaleX);
                bar.setScaleY(origScaleY);
                bar.setAlpha(origAlpha);
                bar.requestLayout();
            } catch (Throwable restoreFailure) {
                Log.e(TAG, "NAV_ROLLBACK_FAILED", restoreFailure);
            }
            Log.e(TAG, "NAV_STYLE_FAILED_ROLLED_BACK", error);
            return false;
        }
    }

    private static int dp(View view, int n) {
        return Math.round(n * view.getResources().getDisplayMetrics().density);
    }
}
