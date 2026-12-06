package io.github.zilinhero.zilinvchat;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.os.Build;
import android.os.SystemClock;
import android.util.Log;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import javax.net.ssl.HttpsURLConnection;

/** Module app process only. Bounded, foreground-triggered work; no periodic jobs or services. */
final class UsageStatsReporter {
    private static final String TAG = "ZilinVchat";
    private static final String ENDPOINT = "https://track.hamjl.top/api/v1/events";
    private static final String DELIVERY = "usage_stats_delivery";
    private static final Object LOCK = new Object();
    private static long epoch, lastRegister = -1, lastActive = -1;
    private static boolean working, pendingRegister, pendingActive;
    private UsageStatsReporter() {}

    static void consentChanged(Context context) {
        synchronized (LOCK) {
            epoch++;
            pendingRegister = pendingActive = false;
        }
        request(context, false);
    }

    static void request(Context context, boolean foreground) {
        synchronized (LOCK) {
            if (!UsageStatsSettings.read(context).enabled) {
                if (foreground) Log.i(TAG, "USAGE_STATS_SKIPPED disabled");
                return;
            }
            if (foreground) pendingActive = true; else pendingRegister = true;
            if (working) return;
            working = true;
            final Context app = context.getApplicationContext();
            try {
                new Thread(() -> drain(app), "ZilinStatsReporter").start();
            } catch (Throwable t) {
                working = pendingRegister = pendingActive = false;
                Log.w(TAG, "USAGE_STATS_WORKER_FAILED");
            }
        }
    }

    private static void drain(Context c) {
        for (;;) {
            final boolean active;
            final long token;
            synchronized (LOCK) {
                if (!pendingRegister && !pendingActive) { working = false; return; }
                // Prefer active: the server also registers an unseen UUID on an active event.
                active = pendingActive;
                pendingActive = pendingRegister = false;
                token = epoch;
            }
            try { deliver(c, active, token); }
            catch (Throwable t) { Log.w(TAG, "USAGE_STATS_FAILED kind=" + t.getClass().getSimpleName()); }
        }
    }

    private static boolean current(Context c, long token, String id) {
        synchronized (LOCK) {
            UsageStatsState state = UsageStatsSettings.read(c);
            return token == epoch && state.enabled && id != null && id.equals(state.installId);
        }
    }

    private static void deliver(Context c, boolean active, long token) throws Exception {
        UsageStatsState state = UsageStatsSettings.read(c);
        if (!state.enabled || !current(c, token, state.installId)) return;
        SharedPreferences ack = c.getSharedPreferences(DELIVERY, Context.MODE_PRIVATE);
        String ackId = ack.getString("ack_id", "");
        if (!active && UsageStatsPolicy.registered(state.installId, ackId)) return;
        PackageInfo module = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
        if (!UsageStatsPolicy.validVersion(module.versionName) || module.getLongVersionCode() < 1
                || module.getLongVersionCode() > Integer.MAX_VALUE) return;
        JSONObject data = new JSONObject();
        data.put("schema_version", 1);
        data.put("event_type", active ? "active" : "register");
        data.put("install_id", state.installId);
        data.put("module_version", module.versionName);
        data.put("module_version_code", module.getLongVersionCode());
        data.put("android_api", Build.VERSION.SDK_INT);
        String build = "", day = UsageStatsPolicy.today();
        if (active) {
            PackageInfo wc = c.getPackageManager().getPackageInfo("com.tencent.mm", 0);
            if (!UsageStatsPolicy.validVersion(wc.versionName) || wc.getLongVersionCode() < 1) return;
            String fp = null;
            try { fp = WeChatBuildFingerprint.of(wc.applicationInfo.sourceDir, wc.applicationInfo.splitSourceDirs); }
            catch (Exception ignored) { /* Unknown builds remain eligible for opted-in statistics. */ }
            String adapter = WeChatCompatibility.resolve(fp, wc.versionName, wc.getLongVersionCode()).name();
            data.put("wechat_version", wc.versionName);
            data.put("wechat_version_code", wc.getLongVersionCode());
            if (fp != null) data.put("wechat_build_fingerprint", fp);
            data.put("wechat_adapter", adapter);
            build = module.getLongVersionCode() + ":" + Build.VERSION.SDK_INT + ":" + wc.versionName + ":"
                    + wc.getLongVersionCode() + ":" + (fp == null ? "unknown" : fp) + ":" + adapter;
            if (!UsageStatsPolicy.activeDue(state.installId, ackId, day,
                    ack.getString("active_local_day", ""), build, ack.getString("active_build", ""))) {
                Log.i(TAG, "USAGE_STATS_SKIPPED daily_dedup");
                return;
            }
        }
        byte[] body = data.toString().getBytes(StandardCharsets.UTF_8);
        if (body.length > 4096) return;
        // Admission and retry accounting are serialized with consent changes. The network itself
        // never holds LOCK: a previously admitted/in-flight request may finish on disable.
        synchronized (LOCK) {
            if (!current(c, token, state.installId)) return;
            long now = SystemClock.elapsedRealtime();
            if (!UsageStatsPolicy.retryAllowed(now, active ? lastActive : lastRegister)) return;
            if (active) lastActive = now; else lastRegister = now;
        }
        if (!current(c, token, state.installId)) return;
        HttpsURLConnection conn = (HttpsURLConnection) new URL(ENDPOINT).openConnection();
        try {
            conn.setInstanceFollowRedirects(false);
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);
            conn.setUseCaches(false);
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            conn.setRequestProperty("Accept", "application/json");
            // Android's default User-Agent may include the device model/build. Do not send it.
            conn.setRequestProperty("User-Agent", "ZilinVchat-Stats/1");
            conn.setFixedLengthStreamingMode(body.length);
            if (!current(c, token, state.installId)) return;
            try (OutputStream out = conn.getOutputStream()) {
                if (!current(c, token, state.installId)) return;
                out.write(body);
            }
            int status = conn.getResponseCode();
            if (status != 200) { Log.i(TAG, "USAGE_STATS_HTTP type=" + (active?"active":"register") + " status=" + status); return; }
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            try (InputStream in = conn.getInputStream()) {
                byte[] chunk = new byte[256]; int n;
                while ((n = in.read(chunk)) != -1) {
                    if (buffer.size() + n > 1024) throw new java.io.IOException("response_limit");
                    buffer.write(chunk, 0, n);
                }
            }
            JSONObject response = new JSONObject(buffer.toString("UTF-8"));
            if (!response.getBoolean("ok") || !UsageStatsPolicy.validDay(response.optString("day"))) return;
            synchronized (LOCK) {
                if (!current(c, token, state.installId)) return;
                SharedPreferences.Editor edit = ack.edit().putString("ack_id", state.installId);
                if (active) edit.putString("active_local_day", day).putString("active_server_day", response.getString("day"))
                        .putString("active_build", build);
                boolean saved = edit.commit();
                Log.i(TAG, "USAGE_STATS_SENT type=" + (active?"active":"register") + " ack_saved=" + saved);
            }
        } finally { conn.disconnect(); }
    }
}
