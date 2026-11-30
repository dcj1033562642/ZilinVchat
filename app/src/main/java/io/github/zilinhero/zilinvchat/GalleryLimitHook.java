package io.github.zilinhero.zilinvchat;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;

import java.util.Collections;
import java.util.Locale;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Phase 3.2: bounded, conservative attempt to raise WeChat's gallery selection
 * cap at the Intent boundary. WeChat may enforce another check in obfuscated
 * picker / send code; this class NEVER claims to have patched that check.
 *
 * Only targets WeChat's own named gallery activities. It does not intercept
 * outgoing media, access file paths, send media on the user's behalf, or modify
 * Moments' nine-image publishing limit deliberately.
 */
public final class GalleryLimitHook {
    private static final String TAG = "ZilinVchat";
    private static final String WECHAT = "com.tencent.mm";
    private static final String GALLERY_PREFIX = "com.tencent.mm.plugin.gallery.ui.";
    private static final int CAP = GalleryLimitSettings.TARGET_CAP;
    private static final String GENERIC_CAP_KEY = "max_select_count";
    private static final Set<Activity> reported =
            Collections.newSetFromMap(new WeakHashMap<>());

    private GalleryLimitHook() {}

    private static boolean isGallery(String className) {
        if (className == null || !className.startsWith(GALLERY_PREFIX)) return false;
        return className.equals(GALLERY_PREFIX + "GalleryEntryUI")
                || className.equals(GALLERY_PREFIX + "AlbumPreviewUI")
                || className.equals(GALLERY_PREFIX + "ImagePreviewUI");
    }

    /** Called before a normal explicit WeChat Activity launch. */
    public static void patchOutgoing(Activity caller, Intent intent) {
        if (caller == null || intent == null || !WECHAT.equals(caller.getPackageName())) return;
        if (intent.getComponent() == null) return;
        if (!WECHAT.equals(intent.getComponent().getPackageName())) return;
        String target = intent.getComponent().getClassName();
        if (!isGallery(target)) return;
        // Photos for Moments/avatar use a different picker mode: do not broaden
        // those calls if the initiating Activity is clearly an SNS/editor page.
        if (isNonChatCaller(caller.getClass().getName())) {
            Log.i(TAG, "GALLERY_LIMIT_SKIP_NON_CHAT screen=" + shortName(target));
            return;
        }
        patchIntent(intent, "launch", shortName(target));
    }

    /** Instrumentation.callActivityOnCreate: before the gallery reads its Intent. */
    public static void patchBeforeCreate(Activity gallery) {
        if (gallery == null || !WECHAT.equals(gallery.getPackageName())) return;
        String className = gallery.getClass().getName();
        if (!isGallery(className)) return;
        patchIntent(gallery.getIntent(), "beforeCreate", shortName(className));
    }

    /** Non-sensitive diagnostic after returning to an existing gallery instance. */
    public static void onActivityResumed(Activity activity) {
        if (activity == null || !isGallery(activity.getClass().getName())) return;
        if (!reported.add(activity)) return;
        String screen = shortName(activity.getClass().getName());
        Intent intent = activity.getIntent();
        if (intent == null) return;
        try {
            Bundle extras = intent.getExtras();
            int candidates = 0;
            int atCap = 0;
            if (extras != null) {
                for (String key : extras.keySet()) {
                    if (!looksLikeSelectionLimit(key)) continue;
                    Object value = extras.get(key);
                    if (!(value instanceof Integer)) continue;
                    candidates++;
                    if (((Integer) value) == CAP) atCap++;
                    // Deliberately do not print other extras: could hold images,
                    // conversations, URI/path or personal details.
                }
            }
            Log.i(TAG, "GALLERY_LIMIT_VISIBLE screen=" + screen
                    + " countKeys=" + candidates + " patchedCountKeys=" + atCap
                    + " genericCap=" + intent.getIntExtra(GENERIC_CAP_KEY, -1));
        } catch (Throwable t) {
            Log.w(TAG, "GALLERY_LIMIT_DIAGNOSTIC_FAILED type=" + t.getClass().getSimpleName());
        }
    }

    private static boolean isNonChatCaller(String name) {
        if (name == null) return false;
        String n = name.toLowerCase(Locale.ROOT);
        return n.contains(".sns.") || n.contains("avatar")
                || n.contains("headimg") || n.contains(".story.");
    }

    private static boolean looksLikeSelectionLimit(String key) {
        if (key == null) return false;
        String k = key.toLowerCase(Locale.ROOT);
        boolean aboutSelect = k.contains("select") || k.contains("image")
                || k.contains("photo") || k.contains("media");
        return aboutSelect && (k.contains("max") || k.contains("limit"));
    }

    /**
     * Patch only INT keys that look like a selection maximum and originally
     * equal the standard nine-image limit; never change a 1/3/5-image flow.
     * Additionally set a common picker extra, which is harmless if ignored.
     */
    private static void patchIntent(Intent intent, String stage, String screen) {
        if (intent == null) return;
        try {
            Bundle extras = intent.getExtras();
            int candidates = 0;
            int changed = 0;
            if (extras != null) {
                for (String key : extras.keySet()) {
                    if (!looksLikeSelectionLimit(key)) continue;
                    Object value = extras.get(key);
                    if (!(value instanceof Integer)) continue;
                    candidates++;
                    if (((Integer) value) == 9) {
                        intent.putExtra(key, CAP);
                        changed++;
                        Log.i(TAG, "GALLERY_LIMIT_KEY_PATCHED key=" + sanitizeKey(key));
                    }
                }
            }
            boolean injected = false;
            if (!intent.hasExtra(GENERIC_CAP_KEY)) {
                intent.putExtra(GENERIC_CAP_KEY, CAP);
                injected = true;
            }
            Log.i(TAG, "GALLERY_LIMIT_ATTEMPT stage=" + stage + " screen=" + screen
                    + " matchingIntKeys=" + candidates + " changed=" + changed
                    + " genericInserted=" + injected + " targetCap=" + CAP);
            if (candidates == 0) {
                Log.i(TAG, "GALLERY_LIMIT_NO_KNOWN_CAP stage=" + stage + " screen=" + screen);
            }
        } catch (Throwable t) {
            Log.w(TAG, "GALLERY_LIMIT_PATCH_FAILED type=" + t.getClass().getSimpleName());
        }
    }

    private static String sanitizeKey(String input) {
        // Only keys that pass looksLikeSelectionLimit reach here.
        return input.length() > 80 ? input.substring(0, 80) : input;
    }

    private static String shortName(String fullName) {
        int dot = fullName.lastIndexOf('.');
        return dot < 0 ? fullName : fullName.substring(dot + 1);
    }
}
