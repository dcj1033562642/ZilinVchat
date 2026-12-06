package io.github.zilinhero.zilinvchat;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

/** Module-process only. Never mirror consent or UUID into Xposed remote preferences. */
final class UsageStatsSettings {
    static final String PREFS = "usage_stats";
    static final String KEY_ENABLED = "enabled";
    static final String KEY_INSTALL_ID = "install_id";
    private static final String TAG = "ZilinVchat";
    // Fail closed for this process after a failed disk write, until a successful explicit toggle.
    private static boolean writeFailed;

    private UsageStatsSettings() {}

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static UsageStatsState stored(SharedPreferences prefs) {
        try {
            return UsageStatsState.fromStored(prefs.getBoolean(KEY_ENABLED, true),
                    prefs.getString(KEY_INSTALL_ID, null));
        } catch (RuntimeException e) {
            return UsageStatsState.fromStored(false, null);
        }
    }

    static synchronized UsageStatsState read(Context context) {
        try {
            SharedPreferences prefs = prefs(context);

            if (!writeFailed && !prefs.contains(KEY_ENABLED)) {
                setEnabled(context, true);
            }

            UsageStatsState state = stored(prefs);
            return writeFailed ? state.withEnabled(false) : state;
        } catch (RuntimeException e) {
            return UsageStatsState.fromStored(false, null);
        }
    }

    static synchronized boolean setEnabled(Context context, boolean enabled) {
        try {
            SharedPreferences prefs = prefs(context);
            UsageStatsState old = stored(prefs);
            UsageStatsState next = old.withEnabled(enabled);
            // Commit both keys in one transaction. No UUID is generated on disable or read.
            SharedPreferences.Editor editor = prefs.edit().putBoolean(KEY_ENABLED, next.enabled);
            if (next.installId == null) editor.remove(KEY_INSTALL_ID);
            else editor.putString(KEY_INSTALL_ID, next.installId);
            if (!editor.commit()) {
                writeFailed = true;
                // SharedPreferences may update its in-memory map even when disk writes fail.
                // Best-effort rollback to disabled; do not retain a newly generated ID.
                SharedPreferences.Editor rollback = prefs.edit().putBoolean(KEY_ENABLED, false);
                if (old.installId == null) rollback.remove(KEY_INSTALL_ID);
                else rollback.putString(KEY_INSTALL_ID, old.installId);
                rollback.commit();
                Log.w(TAG, "USAGE_STATS_CONSENT_SAVE_FAILED");
                return false;
            }
            writeFailed = false;
            // Never print the installation identifier or other statistics payloads.
            Log.i(TAG, "USAGE_STATS_CONSENT enabled=" + next.enabled + " id_present=" + (next.installId != null));
            return true;
        } catch (RuntimeException e) {
            writeFailed = true;
            Log.w(TAG, "USAGE_STATS_CONSENT_SAVE_FAILED");
            return false;
        }
    }
}
