package io.github.zilinhero.zilinvchat;

import android.app.Activity;
import android.graphics.Rect;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Diagnostics + conservative native sync for WeChat 8.0.79 (3183).
 *
 * The conversation database and visible row data are updated by ReadAllAction.
 * These two remaining unread indicators may be backed by separate native models.
 * In particular, never invoke random obfuscated (int)->void methods: some are
 * navigation methods and calling them could switch tabs or mutate other counts.
 * This helper logs only class/method signatures and narrowly classified UI
 * candidates, never message text, contact names, user IDs or database contents.
 */
final class UnreadIndicatorSync {
    private static final String TAG = "ZilinVchat";
    private static final Pattern WECHAT_COUNT =
            Pattern.compile("^微信\\s*[（(]\\s*[0-9]+\\s*[）)]\\s*$");
    private static final Pattern ONLY_COUNT = Pattern.compile("^[0-9]{1,4}$");
    private static final String NATIVE_BAR = "com.tencent.mm.ui.LauncherUIBottomTabView";
    private static final String[] SAFE_SETTERS = {
            "updateMainTabUnread", "setMainTabUnread",
            "updateMainTabUnreadCount", "setMainTabUnreadCount"
    };

    private UnreadIndicatorSync() {}

    static void afterVerifiedClear(Activity activity, ViewGroup root, View tabBar) {
        // This method is called only after the database count has been verified as 0.
        try {
            attemptActivityTitleSync(activity);
            if (tabBar != null && NATIVE_BAR.equals(tabBar.getClass().getName())) {
                inspectAndTryKnownTabSetters(tabBar);
            } else {
                Log.i(TAG, "READ_ALL_NATIVE_TAB_UNAVAILABLE reason=notFoundOrDifferentClass");
            }
            probeVisibleIndicators(root, tabBar, "immediate");
            root.postDelayed(() -> {
                if (!activity.isFinishing() && !activity.isDestroyed()
                        && root.isAttachedToWindow()) {
                    // Diagnostics only: a new incoming message must not be hidden.
                    probeVisibleIndicators(root, tabBar, "after900ms");
                }
            }, 900);
        } catch (Throwable t) {
            Log.w(TAG, "READ_ALL_INDICATOR_SYNC_FAILED type=" + t.getClass().getSimpleName());
        }
    }

    /** Only change the Android activity/action-bar title when it exactly identifies a chat count. */
    private static void attemptActivityTitleSync(Activity activity) {
        try {
            CharSequence title = activity.getTitle();
            if (title != null && WECHAT_COUNT.matcher(title.toString().trim()).matches()) {
                activity.setTitle("微信");
                Log.i(TAG, "READ_ALL_ACTIVITY_TITLE_SYNC result=updated");
            } else {
                Log.i(TAG, "READ_ALL_ACTIVITY_TITLE_SYNC result=notNumericTitle");
            }
        } catch (Throwable ex) {
            Log.i(TAG, "READ_ALL_ACTIVITY_TITLE_SYNC result=unavailable");
        }
        try {
            Object actionBar = Activity.class.getMethod("getActionBar").invoke(activity);
            if (actionBar == null) return;
            Method getter = actionBar.getClass().getMethod("getTitle");
            Object title = getter.invoke(actionBar);
            if (title instanceof CharSequence
                    && WECHAT_COUNT.matcher(title.toString().trim()).matches()) {
                actionBar.getClass().getMethod("setTitle", CharSequence.class)
                        .invoke(actionBar, "微信");
                Log.i(TAG, "READ_ALL_ACTIONBAR_TITLE_SYNC result=updated");
            }
        } catch (Throwable ex) {
            // WeChat can use a custom ActionBar, which is not Android ActionBar.
        }
    }

    /** Native method names from older WeChat versions are hints, not confirmed 8.0.79 mappings. */
    private static void inspectAndTryKnownTabSetters(View tabBar) {
        Set<String> candidates = new LinkedHashSet<>();
        int count = 0;
        int invoked = 0;
        for (Class<?> c = tabBar.getClass(); c != null && c != ViewGroup.class; c = c.getSuperclass()) {
            for (Method method : c.getDeclaredMethods()) {
                Class<?>[] params = method.getParameterTypes();
                if (Modifier.isStatic(method.getModifiers()) || params.length != 1
                        || params[0] != int.class || method.getReturnType() != void.class) continue;
                count++;
                if (candidates.size() < 60) candidates.add(method.getName());
                boolean known = false;
                for (String safe : SAFE_SETTERS) {
                    if (safe.equals(method.getName())) { known = true; break; }
                }
                if (!known) continue;
                try {
                    method.setAccessible(true);
                    method.invoke(tabBar, 0);
                    invoked++;
                    Log.i(TAG, "READ_ALL_NATIVE_TAB_SETTER_USED name=" + method.getName());
                } catch (Throwable error) {
                    Log.w(TAG, "READ_ALL_NATIVE_TAB_SETTER_FAILED name=" + method.getName()
                            + " type=" + error.getClass().getSimpleName());
                }
            }
        }
        StringBuilder names = new StringBuilder();
        for (String name : candidates) {
            if (names.length() > 850) break;
            if (names.length() > 0) names.append(',');
            names.append(name);
        }
        Log.i(TAG, "READ_ALL_NATIVE_TAB_METHODS candidateCount=" + count
                + " names=" + names);
        Log.i(TAG, "READ_ALL_NATIVE_TAB_SYNC invoked=" + invoked);
    }

    private static final class Stats {
        int topExact;
        int topWeChat;
        int topNumeric;
        int bottomNumeric;
        int bottomDescendants;
        int bottomUnreadNamed;
        final StringBuilder topExamples = new StringBuilder();
        final StringBuilder bottomExamples = new StringBuilder();
    }

    private static void probeVisibleIndicators(ViewGroup root, View tabBar, String stage) {
        Stats stats = new Stats();
        int[] origin = new int[2];
        root.getLocationOnScreen(origin);
        scanTop(root, origin[1], dp(root, 178), new int[]{4200}, stats);
        if (tabBar != null) scanBottom(tabBar, new int[]{1000}, stats);
        Log.i(TAG, "READ_ALL_INDICATOR_PROBE stage=" + stage
                + " topExact=" + stats.topExact
                + " topWeChat=" + stats.topWeChat
                + " topNumeric=" + stats.topNumeric
                + " bottomNumeric=" + stats.bottomNumeric
                + " bottomNamed=" + stats.bottomUnreadNamed
                + " bottomViews=" + stats.bottomDescendants
                + " topInfo=" + stats.topExamples
                + " bottomInfo=" + stats.bottomExamples);
    }

    private static void scanTop(View view, int rootTop, int limit, int[] budget, Stats stats) {
        if (view == null || --budget[0] < 0) return;
        if (view instanceof TextView) {
            TextView tv = (TextView) view;
            CharSequence raw = tv.getText();
            if (raw != null) {
                String text = raw.toString().trim();
                String kind = null;
                if (WECHAT_COUNT.matcher(text).matches()) { stats.topExact++; kind="exact"; }
                else if ("微信".equals(text)) { stats.topWeChat++; kind="wechat"; }
                else if (ONLY_COUNT.matcher(text).matches()) { stats.topNumeric++; kind="number"; }
                if (kind != null) {
                    int[] point = new int[2];
                    tv.getLocationOnScreen(point);
                    if (point[1] >= rootTop && point[1] < rootTop + limit
                            && stats.topExamples.length() < 300) {
                        if (stats.topExamples.length() > 0) stats.topExamples.append('|');
                        stats.topExamples.append(kind).append('@').append(point[0]).append(',').append(point[1])
                                .append(':').append(tv.getClass().getSimpleName());
                    }
                }
            }
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i=0; i<group.getChildCount() && budget[0] > 0; i++) {
                scanTop(group.getChildAt(i),rootTop,limit,budget,stats);
            }
        }
    }

    private static void scanBottom(View view, int[] budget, Stats stats) {
        if (view == null || --budget[0] < 0) return;
        stats.bottomDescendants++;
        String clazz = view.getClass().getName();
        String lower = clazz.toLowerCase(java.util.Locale.ROOT);
        if (lower.contains("unread") || lower.contains("badge") || lower.contains("dot")) {
            stats.bottomUnreadNamed++;
            if (stats.bottomExamples.length() < 350) {
                if (stats.bottomExamples.length() > 0) stats.bottomExamples.append('|');
                stats.bottomExamples.append("widget:").append(view.getClass().getSimpleName());
            }
        }
        if (view instanceof TextView) {
            TextView t = (TextView) view;
            CharSequence raw = t.getText();
            if (raw != null && ONLY_COUNT.matcher(raw.toString().trim()).matches()) {
                stats.bottomNumeric++;
                if (stats.bottomExamples.length() < 350) {
                    int[] point = new int[2];
                    t.getLocationOnScreen(point);
                    if (stats.bottomExamples.length() > 0) stats.bottomExamples.append('|');
                    stats.bottomExamples.append("num@").append(point[0]).append(',')
                            .append(point[1]).append(':').append(t.getClass().getSimpleName());
                }
            }
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i=0; i<group.getChildCount() && budget[0]>0; i++) {
                scanBottom(group.getChildAt(i),budget,stats);
            }
        }
    }

    private static int dp(View v, int d) {
        return Math.round(d * v.getResources().getDisplayMetrics().density);
    }
}
