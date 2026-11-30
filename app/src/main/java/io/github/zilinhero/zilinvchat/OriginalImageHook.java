package io.github.zilinhero.zilinvchat;

import android.app.Activity;
import android.content.Intent;
import android.os.SystemClock;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.CompoundButton;
import android.widget.FrameLayout;
import android.widget.TextView;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Original quality when opening WeChat's gallery:
 * (1) set its known, non-obfuscated send_raw_img Intent extra before launch;
 * (2) if the target gallery presents a standard checkbox, select it once.
 *
 * The fallback respects manual unchecking for the rest of this Activity instance.
 * It never traverses conversation views or reads image/contact data.
 */
public final class OriginalImageHook {
    private static final String TAG = "ZilinVchat";
    private static final String WECHAT = "com.tencent.mm";
    private static final String ORIGINAL_EXTRA = "send_raw_img";
    private static final String ALBUM = "com.tencent.mm.plugin.gallery.ui.AlbumPreviewUI";
    private static final String PREVIEW = "com.tencent.mm.plugin.gallery.ui.ImagePreviewUI";
    private static final int MAX_VISITS = 1600;
    private static final long CHECK_PERIOD_MS = 1300;
    private static final long LOG_PERIOD_MS = 16000;
    // UI-thread only, weak keys; no long-term reference to another app's screens.
    private final Set<View> observed = Collections.newSetFromMap(new WeakHashMap<>());
    private final Set<View> handled = Collections.newSetFromMap(new WeakHashMap<>());

    /** Called before Activity.startActivity/startActivityForResult is executed. */
    public static void patchOutgoing(Activity caller, Intent intent) {
        if (caller == null || intent == null || !WECHAT.equals(caller.getPackageName())) return;
        String destination = intent.getComponent() == null ? null : intent.getComponent().getClassName();
        if (!isSupportedGallery(destination)) return;
        try {
            if (!intent.getBooleanExtra(ORIGINAL_EXTRA, false)) {
                intent.putExtra(ORIGINAL_EXTRA, true);
                Log.i(TAG, "ORIGINAL_INTENT_PATCHED screen=" + shortName(destination));
            }
        } catch (Throwable t) {
            Log.w(TAG, "ORIGINAL_INTENT_PATCH_FAILED type=" + t.getClass().getSimpleName());
        }
    }

    public void onActivityResumed(Activity activity) {
        String activityName = activity.getClass().getName();
        if (!isSupportedGallery(activityName)) return;
        // If this activity was launched through a different route, preserve the
        // flag for subsequent WeChat reads. The UI fallback handles late reads.
        Intent openedWith = activity.getIntent();
        boolean extraWasEnabled = false;
        try {
            if (openedWith != null) {
                extraWasEnabled = openedWith.getBooleanExtra(ORIGINAL_EXTRA, false);
                if (!extraWasEnabled) openedWith.putExtra(ORIGINAL_EXTRA, true);
            }
        } catch (Throwable t) {
            Log.w(TAG, "ORIGINAL_GALLERY_INTENT_FAILED type=" + t.getClass().getSimpleName());
        }

        View decor = activity.getWindow() == null ? null : activity.getWindow().getDecorView();
        if (!(decor instanceof ViewGroup) || !observed.add(decor)) return;
        ViewGroup root = (ViewGroup) decor;
        Log.i(TAG, "ORIGINAL_GALLERY_OPEN screen=" + shortName(activityName)
                + " incomingRawFlag=" + extraWasEnabled);
        final long[] lastLog = {0L};
        final Runnable scan = () -> {
            if (handled.contains(root) || !root.isAttachedToWindow()) return;
            try {
                CompoundButton originalCheckbox = findOriginalCheckbox(root, new int[]{MAX_VISITS});
                if (originalCheckbox != null) {
                    boolean alreadyChecked = originalCheckbox.isChecked();
                    if (!alreadyChecked) {
                        // performClick runs WeChat's OnCheckedChange/OnClick callbacks
                        // and is preferred to writing a private field.
                        originalCheckbox.performClick();
                        if (!originalCheckbox.isChecked()) originalCheckbox.setChecked(true);
                    }
                    if (originalCheckbox.isChecked()) {
                        handled.add(root);
                        Log.i(TAG, alreadyChecked ? "ORIGINAL_UI_ALREADY_CHECKED"
                                : "ORIGINAL_UI_CHECKED");
                    }
                } else {
                    long now = SystemClock.uptimeMillis();
                    if (now - lastLog[0] >= LOG_PERIOD_MS) {
                        Log.i(TAG, "ORIGINAL_UI_CHECKBOX_NOT_FOUND screen=" + shortName(activityName));
                        lastLog[0] = now;
                    }
                }
            } catch (Throwable t) {
                Log.w(TAG, "ORIGINAL_UI_SCAN_FAILED type=" + t.getClass().getSimpleName());
            }
        };
        ViewTreeObserver.OnGlobalLayoutListener listener = scan::run;
        root.getViewTreeObserver().addOnGlobalLayoutListener(listener);
        Runnable periodic = new Runnable() {
            @Override public void run() {
                if (!root.isAttachedToWindow() || activity.isDestroyed()) {
                    if (root.getViewTreeObserver().isAlive()) {
                        root.getViewTreeObserver().removeOnGlobalLayoutListener(listener);
                    }
                    observed.remove(root);
                    handled.remove(root);
                    return;
                }
                if (!handled.contains(root)) scan.run();
                root.postDelayed(this, CHECK_PERIOD_MS);
            }
        };
        root.postDelayed(periodic, 300);
    }

    private static boolean isSupportedGallery(String className) {
        return ALBUM.equals(className) || PREVIEW.equals(className);
    }

    private static String shortName(String className) {
        if (className == null) return "unknown";
        int dot = className.lastIndexOf('.');
        return dot < 0 ? className : className.substring(dot + 1);
    }

    /** Locate only a visible, standard CompoundButton tied to the exact 原图 label. */
    private static CompoundButton findOriginalCheckbox(View node, int[] budget) {
        if (node == null || --budget[0] < 0 || !node.isShown()) return null;
        if (node instanceof CompoundButton) {
            CompoundButton button = (CompoundButton) node;
            if (isOriginalLabel(button.getText())) return button;
        }
        if (node instanceof TextView && !(node instanceof CompoundButton)) {
            TextView label = (TextView) node;
            if (isOriginalLabel(label.getText())) {
                // Usually the original-quality caption and its actual checkbox
                // are siblings inside the same short bottom-toolbar row.
                CompoundButton candidate = findCompanionCheckbox(label);
                if (candidate != null) return candidate;
            }
        }
        if (node instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) node;
            for (int i = 0; i < group.getChildCount() && budget[0] > 0; i++) {
                CompoundButton match = findOriginalCheckbox(group.getChildAt(i), budget);
                if (match != null) return match;
            }
        }
        return null;
    }

    private static CompoundButton findCompanionCheckbox(TextView label) {
        View row = label;
        for (int depth = 0; depth < 3; depth++) {
            if (!(row.getParent() instanceof ViewGroup)) break;
            row = (View) row.getParent();
            ViewGroup group = (ViewGroup) row;
            if (group.getHeight() > dp(row, 110) || group.getChildCount() > 12) break;
            // Require exactly one visible checkbox in this small label container.
            Candidate match = new Candidate();
            searchCompoundButtons(group, new int[]{100}, match);
            if (match.count == 1) return match.first;
        }
        return null;
    }

    private static final class Candidate {
        CompoundButton first;
        int count;
    }

    private static void searchCompoundButtons(View root, int[] budget, Candidate candidate) {
        if (root == null || --budget[0] < 0 || !root.isShown() || candidate.count > 1) return;
        if (root instanceof CompoundButton) {
            candidate.count++;
            candidate.first = (CompoundButton) root;
        }
        if (root instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) root;
            for (int i = 0; i < group.getChildCount() && budget[0] > 0; i++) {
                searchCompoundButtons(group.getChildAt(i), budget, candidate);
            }
        }
    }

    private static boolean isOriginalLabel(CharSequence text) {
        if (text == null) return false;
        String value = text.toString().trim();
        return "原图".equals(value) || "发送原图".equals(value)
                || "Original".equalsIgnoreCase(value)
                || "Original quality".equalsIgnoreCase(value);
    }

    private static int dp(View view, int value) {
        return (int) (value * view.getResources().getDisplayMetrics().density + 0.5f);
    }
}
