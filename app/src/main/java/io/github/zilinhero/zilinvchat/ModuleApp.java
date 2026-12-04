package io.github.zilinhero.zilinvchat;

import android.app.Application;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.lang.ref.WeakReference;

import io.github.libxposed.service.XposedService;
import io.github.libxposed.service.XposedServiceHelper;

/** Writes module settings to the framework's cross-process remote preferences. */
public final class ModuleApp extends Application implements XposedServiceHelper.OnServiceListener {
    private static final String TAG = "ZilinVchat";
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private volatile XposedService service;
    private WeakReference<MainActivity> currentActivity = new WeakReference<>(null);
    private volatile String status = "正在连接 Vector/LSPosed 服务…";

    @Override public void onCreate() {
        super.onCreate();
        try {
            XposedServiceHelper.registerListener(this);
        } catch (Throwable error) {
            status = "框架服务初始化失败，设置暂未同步";
            Log.e(TAG, "SERVICE_REGISTER_FAILED", error);
        }
    }

    @Override public void onServiceBind(XposedService newService) {
        service = newService;
        mainHandler.post(() -> {
            if (service != newService) return;
            status = "框架已连接，正在同步…";
            notifyActivity();
            sync();
        });
    }

    @Override public void onServiceDied(XposedService oldService) {
        if (service == oldService) {
            service = null;
            status = "框架连接已断开；更改将保存在本机";
            mainHandler.post(this::notifyActivity);
        }
    }

    /** Save locally first in the UI. This method mirrors four Me-page settings plus WXID, original-image, gallery-limit and floating-nav settings to Xposed. */
    public boolean sync() {
        XposedService current = service;
        if (current == null) {
            status = "未连接框架：设置已在本机保存，暂未应用到微信";
            notifyActivity();
            return false;
        }
        try {
            SharedPreferences local = getSharedPreferences(HideSettings.LOCAL_PREFS, MODE_PRIVATE);
            // One-time cleanup: Phase 2.8 exposed a Discover setting we no longer use.
            local.edit().remove("hide_discover_moments").apply();
            SharedPreferences remote = current.getRemotePreferences(HideSettings.REMOTE_GROUP);
            SharedPreferences.Editor editor = remote.edit();
            for (int i = 0; i < HideSettings.KEYS.length; i++) {
                editor.putBoolean(HideSettings.KEYS[i], HideSettings.enabled(local, i));
            }
            editor.putBoolean(WxidSettings.KEY, WxidSettings.enabled(local));
            editor.putBoolean(OriginalImageSettings.KEY, OriginalImageSettings.enabled(local));
            editor.putBoolean(GalleryLimitSettings.KEY, GalleryLimitSettings.enabled(local));
            editor.putBoolean(FloatingNavSettings.KEY, FloatingNavSettings.enabled(local));
            editor.putInt(FloatingNavSettings.KEY_ALPHA_PERCENT, FloatingNavSettings.alphaPercent(local));
            editor.putInt(FloatingNavSettings.KEY_SCALE_PERCENT, FloatingNavSettings.scalePercent(local));
            NavAppearanceSettings.write(editor,NavAppearanceSettings.read(local));
            ReadAllAppearanceSettings.write(editor,ReadAllAppearanceSettings.read(local));
            editor.putBoolean(ReadAllSettings.KEY, ReadAllSettings.enabled(local));
            editor.putInt(ReadAllSettings.KEY_ALPHA_PERCENT, ReadAllSettings.alphaPercent(local));
            editor.putInt(ReadAllSettings.KEY_SCALE_PERCENT, ReadAllSettings.scalePercent(local));
            editor.putInt(ReadAllSettings.KEY_RIGHT_DP, ReadAllSettings.rightDp(local));
            editor.putInt(ReadAllSettings.KEY_BOTTOM_DP, ReadAllSettings.bottomDp(local));
            editor.putBoolean(VoiceForwardSettings.KEY, VoiceForwardSettings.enabled(local));
            editor.putBoolean(PlaybackSpeedSettings.KEY_VOICE, PlaybackSpeedSettings.voiceEnabled(local));
            editor.putBoolean(PlaybackSpeedSettings.KEY_VIDEO, PlaybackSpeedSettings.videoEnabled(local));
            editor.putBoolean(VoiceDurationSpoofSettings.KEY_ENABLED, VoiceDurationSpoofSettings.enabled(local));
            editor.putInt(VoiceDurationSpoofSettings.KEY_SECONDS, VoiceDurationSpoofSettings.seconds(local));
            editor.putBoolean(TypingStatusSettings.KEY, TypingStatusSettings.enabled(local));
            editor.putBoolean(AntiRevokeSettings.KEY, AntiRevokeSettings.enabled(local));
            editor.putBoolean(ChatExportHook.KEY, ChatExportHook.enabled(local));
            PriorityChatSettings.mirror(local,editor);
            editor.putBoolean(AntiRevokeNoticeSettings.KEY,AntiRevokeNoticeSettings.enabled(local));
            editor.putString(AntiRevokeNoticeSettings.KEY_CUSTOM_TEXT,AntiRevokeNoticeSettings.customText(local));
            // Remove the obsolete remote key so the framework holds only four settings.
            for (int i=0;i<ChatListCustomization.KEYS.length;i++) editor.putBoolean(ChatListCustomization.KEYS[i],ChatListCustomization.enabled(local,i));
            editor.putInt(ChatListCustomization.HEIGHT_KEY,ChatListCustomization.percent(local,ChatListCustomization.HEIGHT_KEY));
            editor.putInt(ChatListCustomization.AVATAR_KEY,ChatListCustomization.percent(local,ChatListCustomization.AVATAR_KEY));
            editor.remove("hide_discover_moments");
            editor.remove("playback_speed_probe_enabled");
            boolean ok = editor.commit();
            status = ok ? "已同步到框架 · 重启微信后生效" : "同步失败：框架未确认保存";
            Log.i(TAG, "SETTINGS_SYNC " + (ok ? "OK" : "FAILED"));
            notifyActivity();
            return ok;
        } catch (Throwable error) {
            status = "同步失败：" + error.getClass().getSimpleName();
            Log.e(TAG, "SETTINGS_SYNC_FAILED", error);
            notifyActivity();
            return false;
        }
    }

    public String getStatus() { return status; }

    public void setCurrentActivity(MainActivity activity) {
        currentActivity = new WeakReference<>(activity);
        notifyActivity();
    }

    public void clearCurrentActivity(MainActivity activity) {
        if (currentActivity.get() == activity) currentActivity.clear();
    }

    private void notifyActivity() {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            mainHandler.post(this::notifyActivity);
            return;
        }
        MainActivity activity = currentActivity.get();
        if (activity != null) activity.updateConnectionStatus(status);
    }
}
