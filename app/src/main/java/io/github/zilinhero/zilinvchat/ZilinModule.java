package io.github.zilinhero.zilinvchat;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.os.Bundle;
import android.os.PersistableBundle;
import android.os.SystemClock;
import android.content.Intent;
import android.content.SharedPreferences;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.ViewTreeObserver;
import android.widget.TextView;
import android.widget.ListView;
import android.widget.PopupWindow;
import android.widget.LinearLayout;
import android.widget.Toast;
import android.view.Gravity;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.Map;
import java.util.Iterator;

import io.github.libxposed.api.XposedModule;

/** Exact-build routing: preserve the legacy path and isolate the versioned hook path. */
public final class ZilinModule extends XposedModule {
    private static final String TAG = "ZilinVchat";
    private static final String WECHAT = "com.tencent.mm";
    private static final int SCAN_BUDGET = 2500;
    private static final long POLL_MS = 1200;
    private static final int COLLAPSED_HEIGHT_PX = 1;
    /** Weak keys avoid keeping recycled list item views alive. UI-thread access only. */
    private static final Map<View, OriginalRowState> collapsedRows = new WeakHashMap<>();

    private static final class OriginalRowState {
        final int layoutHeight;
        final int minimumHeight;
        final int visibility;
        final int featureIndex;
        OriginalRowState(View row, ViewGroup.LayoutParams lp, int featureIndex) {
            this.featureIndex = featureIndex;
            layoutHeight = lp.height;
            minimumHeight = row.getMinimumHeight();
            visibility = row.getVisibility();
        }
    }
    private final Set<View> observed = Collections.newSetFromMap(new WeakHashMap<>());
    private SharedPreferences remotePreferences;
    private RuntimeDiagnostics diagnostics;

    // Diagnostics are isolated from routing and never prevent the original callback.
    private void prepareDiagnostics() {
        if (!WECHAT.equals(android.app.Application.getProcessName())) return;
        try {
            if (diagnostics != null) return;
            diagnostics = new RuntimeDiagnostics();
            final RuntimeDiagnostics d = diagnostics;
            // onPackageReady can run before an Application context exists.
            try {
                Class<?> at = Class.forName("android.app.ActivityThread");
                Method current = at.getDeclaredMethod("currentApplication");
                current.setAccessible(true);
                Object app = current.invoke(null);
                if (app instanceof Context && WECHAT.equals(((Context) app).getPackageName())) d.context=(Context)app;
            } catch (Throwable ignored) { }
            if (d.context == null) {
                Method lifecycle=Instrumentation.class.getDeclaredMethod("callApplicationOnCreate",android.app.Application.class);
                hook(lifecycle).intercept(chain -> {
                    Object result=chain.proceed();
                    try {
                        Object app=chain.getArg(0);
                        if(app instanceof Context && WECHAT.equals(((Context)app).getPackageName())) {
                            d.context=(Context)app; d.publish(d.context,remotePreferences);
                        }
                    } catch(Throwable t) { Log.w(TAG,"DIAG_LIFECYCLE_FAILED kind="+t.getClass().getSimpleName()); }
                    return result;
                });
            }
        } catch(Throwable t) { Log.w(TAG,"DIAG_PREPARE_FAILED kind="+t.getClass().getSimpleName()); }
    }
    private void diagnosticLog(int priority,String tag,String message) {
        if(priority==Log.INFO)Log.i(tag,message); else if(priority==Log.WARN)Log.w(tag,message); else Log.e(tag,message);
        try { if(diagnostics!=null)diagnostics.observe(tag,message); } catch(Throwable ignored) { }
    }
    private void diagnosticLog(int priority,String tag,String message,Throwable error) {
        if(priority==Log.INFO)Log.i(tag,message,error); else if(priority==Log.WARN)Log.w(tag,message,error); else Log.e(tag,message,error);
        try { if(diagnostics!=null)diagnostics.observe(tag,message); } catch(Throwable ignored) { }
    }
    private void diagState(String feature,String state) {
        try { if(diagnostics!=null)diagnostics.state(feature,state); } catch(Throwable ignored) { }
    }
    private final OriginalImageHook originalImageHook = new OriginalImageHook();
    private volatile boolean[] enabledFeatures = HideSettings.DEFAULTS.clone();

    @Override public void onModuleLoaded(ModuleLoadedParam param) {
        Log.i(TAG, "ZilinVchat v" + RuntimeDiagnostics.VERSION + " loaded");
        try {
            remotePreferences = getRemotePreferences(HideSettings.REMOTE_GROUP);
            Log.i(TAG, "REMOTE_PREFS_OPEN_OK");
        } catch (Throwable error) {
            Log.e(TAG, "REMOTE_PREFS_OPEN_FAILED default:card_only", error);
        }
    }

    @Override public void onPackageReady(PackageReadyParam param) {
        try {
            if (!WECHAT.equals(param.getPackageName())) return;
            prepareDiagnostics();
            android.content.pm.ApplicationInfo host = param.getApplicationInfo();
            String fingerprint;
            try {
                fingerprint = WeChatBuildFingerprint.of(host.sourceDir, host.splitSourceDirs);
            } catch (Throwable t) {
                if(diagnostics!=null){diagnostics.fingerprintError=t instanceof java.io.IOException && "unmapped_split_dex".equals(t.getMessage())?"unmapped_split_dex":t.getClass().getSimpleName();diagnostics.routeState="fingerprint_failed";}
                Log.w(TAG, "COMPAT_DETECT_FAILED kind=" + t.getClass().getSimpleName());
                return;
            }
            WeChatCompatibility.Adapter compatAdapter = WeChatCompatibility.resolve(fingerprint);
            Log.i(TAG, "COMPAT_BUILD adapter=" + compatAdapter.name() + " expectedVersionName=" + compatAdapter.versionName
                    + " expectedVersionCode=" + compatAdapter.versionCode + " fingerprint=" + fingerprint
                    + " user=" + android.os.Process.myUserHandle().toString()
                    + " process=" + android.app.Application.getProcessName());
            WeChatCompatibility.Route route = WeChatCompatibility.routeFor(compatAdapter);
            if(diagnostics!=null){diagnostics.fingerprint=fingerprint;diagnostics.adapter=compatAdapter.name();diagnostics.route=route.name();diagnostics.routeState=route==WeChatCompatibility.Route.BLOCKED?"unvalidated_build":"allowed";}
            if (route == WeChatCompatibility.Route.CN_3220_VERSIONED) {
                if (WECHAT.equals(android.app.Application.getProcessName())) {
                    Log.i(TAG, "COMPAT_HOOK_GATE status=allowed route=CN_3220_VERSIONED adapter=CN_8080 process=main");
                    installCnVersionedHooks(param.getClassLoader(), compatAdapter);
                } else Log.i(TAG, "COMPAT_HOOK_GATE status=blocked route=CN_3220_VERSIONED reason=non_main_process");
                return;
            }
            if (route == WeChatCompatibility.Route.BLOCKED) {
                Log.i(TAG, "COMPAT_HOOK_GATE status=blocked reason=unvalidated_build");
                return;
            }
            if (route == WeChatCompatibility.Route.VERSIONED) {
                Log.i(TAG, "COMPAT_HOOK_GATE status=allowed route=versioned adapter=" + compatAdapter.name() + " legacy=blocked");
                installVersionedHooks(param.getClassLoader(), compatAdapter);
                return;
            }
            Log.i(TAG, "COMPAT_HOOK_GATE status=allowed adapter=" + compatAdapter.name());
            VoiceCompatibility.select(compatAdapter);
            if (remotePreferences == null) {
                try {
                    remotePreferences = getRemotePreferences(HideSettings.REMOTE_GROUP);
                    Log.i(TAG, "REMOTE_PREFS_RETRY_OK");
                } catch (Throwable t) { Log.w(TAG, "REMOTE_PREFS_RETRY_FAILED", t); }
            }
            boolean[] config = HideSettings.DEFAULTS.clone();
            for (int i = 0; i < config.length; i++) {
                try { config[i] = HideSettings.enabled(remotePreferences, i); }
                catch (Throwable t) { Log.w(TAG, "REMOTE_PREFS_READ_FAILED " + HideSettings.KEYS[i], t); }
            }
            enabledFeatures = config;
            Log.i(TAG, "ENTRY_HIDE_CONFIG meMoments=" + config[0] + " works=" + config[1]
                    + " stickers=" + config[2] + " cards=" + config[3]);
            boolean anyEnabled = false;
            for (boolean b : config) anyEnabled |= b;
            final boolean hideAny = anyEnabled;
            boolean showWxid = WxidSettings.DEFAULT;
            try { showWxid = WxidSettings.enabled(remotePreferences); }
            catch (Throwable t) { Log.w(TAG, "WXID_SETTINGS_READ_FAILED", t); }
            final boolean wxidEnabled = showWxid;
            Log.i(TAG, "WXID_CONFIG enabled=" + wxidEnabled);
            boolean originalEnabled = OriginalImageSettings.DEFAULT;
            try { originalEnabled = OriginalImageSettings.enabled(remotePreferences); }
            catch (Throwable t) { Log.w(TAG, "ORIGINAL_SETTINGS_READ_FAILED", t); }
            final boolean originalImageEnabled = originalEnabled;
            Log.i(TAG, "ORIGINAL_CONFIG enabled=" + originalImageEnabled);
            boolean galleryEnabled = GalleryLimitSettings.DEFAULT;
            try { galleryEnabled = GalleryLimitSettings.enabled(remotePreferences); }
            catch (Throwable t) { Log.w(TAG, "GALLERY_LIMIT_CONFIG_READ_FAILED", t); }
            final boolean galleryLimitEnabled = galleryEnabled;
            Log.i(TAG, "GALLERY_LIMIT_CONFIG enabled=" + galleryLimitEnabled
                    + " targetCap=" + GalleryLimitSettings.TARGET_CAP);
            boolean floatingEnabled = FloatingNavSettings.DEFAULT;
            try { floatingEnabled = FloatingNavSettings.enabled(remotePreferences); }
            catch (Throwable t) { Log.w(TAG, "NAV_SETTINGS_READ_FAILED", t); }
            final boolean floatingNavEnabled = floatingEnabled;
            int navScalePercent = FloatingNavSettings.DEFAULT_SCALE_PERCENT;
            int navAlphaPercent = FloatingNavSettings.DEFAULT_ALPHA_PERCENT;
            try {
                navScalePercent = FloatingNavSettings.scalePercent(remotePreferences);
                navAlphaPercent = FloatingNavSettings.alphaPercent(remotePreferences);
            } catch (Throwable t) { Log.w(TAG, "NAV_APPEARANCE_CONFIG_READ_FAILED", t); }
            final int floatingScalePercent = navScalePercent;
            final int floatingAlphaPercent = navAlphaPercent;
            Log.i(TAG, "NAV_CONFIG enabled=" + floatingNavEnabled
                    + " scalePercent=" + floatingScalePercent
                    + " alphaPercent=" + floatingAlphaPercent);
            boolean readAllProbeEnabled = false;
            try { readAllProbeEnabled = ReadAllSettings.enabled(remotePreferences); }
            catch (Throwable t) { Log.w(TAG, "READ_ALL_CONFIG_READ_FAILED", t); }
            final boolean readAllEnabled = readAllProbeEnabled;
            int readAlphaPercent = ReadAllSettings.DEFAULT_ALPHA_PERCENT;
            int readScalePercent = ReadAllSettings.DEFAULT_SCALE_PERCENT;
            int readRightDp = ReadAllSettings.DEFAULT_RIGHT_DP;
            int readBottomDp = ReadAllSettings.DEFAULT_BOTTOM_DP;
            try {
                readAlphaPercent = ReadAllSettings.alphaPercent(remotePreferences);
                readScalePercent = ReadAllSettings.scalePercent(remotePreferences);
                readRightDp = ReadAllSettings.rightDp(remotePreferences);
                readBottomDp = ReadAllSettings.bottomDp(remotePreferences);
            } catch (Throwable t) { Log.w(TAG, "READ_ALL_APPEARANCE_CONFIG_READ_FAILED", t); }
            final int readAlpha = readAlphaPercent;
            final int readScale = readScalePercent;
            final int readRight = readRightDp;
            final int readBottom = readBottomDp;
            Log.i(TAG, "READ_ALL_CONFIG enabled=" + readAllEnabled + " directClick=true"
                    + " alphaPercent=" + readAlpha + " scalePercent=" + readScale
                    + " rightDp=" + readRight + " bottomDp=" + readBottom);
            boolean voiceForwardEnabled = false;
            try { voiceForwardEnabled = VoiceForwardSettings.enabled(remotePreferences); }
            catch (Throwable t) { Log.w(TAG, "VOICE_FORWARD_CONFIG_READ_FAILED", t); }
            Log.i(TAG, "VOICE_FORWARD_CONFIG enabled=" + voiceForwardEnabled);
            boolean durationSpoofEnabled = false;
            int durationSpoofSeconds = VoiceDurationSpoofSettings.DEFAULT_SECONDS;
            try {
                durationSpoofEnabled = VoiceDurationSpoofSettings.enabled(remotePreferences);
                durationSpoofSeconds = VoiceDurationSpoofSettings.seconds(remotePreferences);
            } catch (Throwable t) { Log.w(TAG,"VOICE_DURATION_CONFIG_READ_FAILED kind="+t.getClass().getSimpleName()); }
            Log.i(TAG,"VOICE_DURATION_CONFIG enabled="+durationSpoofEnabled+" seconds="+durationSpoofSeconds);
            if (durationSpoofEnabled || voiceForwardEnabled)
                installVoiceDurationSpoofHooks(param.getClassLoader(),durationSpoofEnabled ? durationSpoofSeconds : 0);
            boolean typingEnabled = false;
            try { typingEnabled = TypingStatusSettings.enabled(remotePreferences); }
            catch(Throwable t) { Log.w(TAG,"TYPING_BLOCK_CONFIG_READ_FAILED kind="+t.getClass().getSimpleName()); }
            Log.i(TAG,"TYPING_BLOCK_CONFIG enabled="+typingEnabled+" optIn=true");
            final boolean typingBlockEnabled=typingEnabled;
            boolean recallEnabled=false;
            try {recallEnabled=AntiRevokeSettings.enabled(remotePreferences);}
            catch(Throwable t) {Log.w(TAG,"ANTI_REVOKE_CONFIG_READ_FAILED kind="+t.getClass().getSimpleName());}
            Log.i(TAG,"ANTI_REVOKE_CONFIG enabled="+recallEnabled+" optIn=true");
            final boolean antiRevokeEnabled=recallEnabled;
            boolean noticeEnabled=false;
            try {noticeEnabled=AntiRevokeNoticeSettings.enabled(remotePreferences);}
            catch(Throwable t) {Log.w(TAG,"ANTI_REVOKE_NOTICE_CONFIG_READ_FAILED kind="+t.getClass().getSimpleName());}
            final boolean antiRevokeNoticeEnabled=antiRevokeEnabled && noticeEnabled;
            final String noticeText=AntiRevokeNoticeSettings.text(remotePreferences);
            Log.i(TAG,"ANTI_REVOKE_NOTICE_CONFIG enabled="+antiRevokeNoticeEnabled);
            
            boolean voiceDefaultOn = false;
            boolean videoDefaultOn = false;
            try { voiceDefaultOn = PlaybackSpeedSettings.voiceEnabled(remotePreferences); }
            catch (Throwable t) { Log.w(TAG, "VOICE_DEFAULT_SPEED_CONFIG_READ_FAILED", t); }
            try { videoDefaultOn = PlaybackSpeedSettings.videoEnabled(remotePreferences); }
            catch (Throwable t) { Log.w(TAG, "VIDEO_DEFAULT_SPEED_CONFIG_READ_FAILED", t); }
            if (voiceDefaultOn) installDefaultVoiceSpeed(param.getClassLoader(), compatAdapter);
            if (videoDefaultOn) installDefaultVideoSpeed(param.getClassLoader(), compatAdapter);
            diagState("HIDE_ME",hideAny?"configured_enabled":"configured_disabled");
            diagState("FLOATING_NAV",floatingNavEnabled?"configured_enabled":"configured_disabled");
            diagState("WXID_PROFILE",wxidEnabled?"configured_enabled":"configured_disabled");
            diagState("ORIGINAL_IMAGE",originalImageEnabled?"configured_enabled":"configured_disabled");
            diagState("GALLERY_LIMIT",galleryLimitEnabled?"configured_enabled":"configured_disabled");
            diagState("READ_ALL",readAllEnabled?"configured_enabled":"configured_disabled");
            diagState("VOICE_FORWARD",voiceForwardEnabled?"configured_enabled":"configured_disabled");
            diagState("VOICE_DURATION",durationSpoofEnabled?"configured_enabled":"configured_disabled");
            diagState("BLOCK_TYPING",typingBlockEnabled?"configured_enabled":"configured_disabled");
            diagState("ANTI_REVOKE",antiRevokeEnabled?"configured_enabled":"configured_disabled");
            if(!voiceDefaultOn)diagState("VOICE_SPEED","configured_disabled");
            if(!videoDefaultOn)diagState("VIDEO_SPEED","configured_disabled");
            final boolean nativeVoiceEnabled = voiceForwardEnabled;
            if (voiceForwardEnabled) {
                VoiceRelayNativeForward.init(param.getClassLoader());
                VoiceRelayNativeForward.configureDurationSpoof(durationSpoofEnabled);
                installVoiceNativeForwardHooks(param.getClassLoader());
                installVoiceForwardHooks(param.getClassLoader());
            }
            // Keep this call inside the same try block where originalImageEnabled
            // is declared; otherwise Java reports "cannot find symbol".
            if (originalImageEnabled || galleryLimitEnabled) {
                installGalleryStartHooks(originalImageEnabled, galleryLimitEnabled);
            }
            if (galleryLimitEnabled) installGalleryCreationHooks();
            
            
            // Direction checking needs the original message's isSend even when
            // the separate native recall-notice option is disabled.
            boolean probeRequested = false;
            try { probeRequested = ChatExportHook.enabled(remotePreferences); }
            catch (Throwable t) { Log.w(ChatExportHook.TAG, "CONFIG_FAILED kind=" + t.getClass().getSimpleName()); }
            final boolean chatExportProbe = WECHAT.equals(android.app.Application.getProcessName()) && probeRequested;
            Log.i(ChatExportHook.TAG, "CONFIG enabled=" + chatExportProbe);
            final boolean priorityUi = WECHAT.equals(android.app.Application.getProcessName());
            diagState("CHAT_EXPORT",chatExportProbe?"configured_enabled":"configured_disabled");
            diagState("PRIORITY_CHAT",priorityUi?"eligible_live_config":"not_observed");

            if (readAllEnabled || antiRevokeEnabled || chatExportProbe || priorityUi)
                installSharedDatabaseCapture(param.getClassLoader(), readAllEnabled, antiRevokeEnabled, chatExportProbe, priorityUi);
            if (readAllEnabled) installReadAllNativeStorageHooks(param.getClassLoader());

            installChatListHooks(param.getClassLoader(), compatAdapter);

            Method method = Activity.class.getDeclaredMethod("onPostResume");
            hook(method).intercept(chain -> {
                // Install the pre-draw guard before the host Activity finishes its
                // resume callback. The first Me-tab frame must never contain
                // unfiltered rows. Repeated calls are deduplicated per decor.
                if (hideAny) {
                    try {
                        Activity early = (Activity) chain.getThisObject();
                        if (WECHAT.equals(early.getPackageName())
                                && early.getClass().getName().contains("LauncherUI")) observe(early);
                    } catch (Throwable t) {
                        Log.w(TAG, "MENU_EARLY_OBSERVER status=retry_after_resume kind="
                                + t.getClass().getSimpleName());
                    }
                }
                Object result = chain.proceed();
                try {
                    Activity activity = (Activity) chain.getThisObject();
                    if (WECHAT.equals(activity.getPackageName())) {
                        if (priorityUi) try { PriorityChatReminder.init(activity, remotePreferences); }
                        catch (Throwable t) { Log.w(PriorityChatUi.TAG,"ENGINE_INIT_FAILED kind="+t.getClass().getSimpleName()); }
                        if (chatExportProbe || priorityUi) {
                            try { ChatExportHook.onResumed(activity, chatExportProbe, priorityUi); }
                            catch (Throwable t) { Log.w(ChatExportHook.TAG, "UI_FAILED kind=" + t.getClass().getSimpleName()); }
                        }
                        if (activity.getClass().getName().contains("LauncherUI")) {
                            if (hideAny) observe(activity);
                            if (floatingNavEnabled) FloatingNavHook.onLauncherResumed(activity, floatingScalePercent, floatingAlphaPercent, NavAppearanceSettings.read(remotePreferences));
                            if (readAllEnabled) ReadAllAction.onLauncherResumed(activity, readScale, readAlpha, readRight, readBottom,ReadAllAppearanceSettings.read(remotePreferences));
                        }
                        if (typingBlockEnabled) {
                            TypingStatusHook.maybeStart(activity, param.getClassLoader(), target -> {
                                hook(target).intercept(typingChain -> {
                                    TypingStatusHook.blocked();
                                    // The single exact outgoing signalling method is intentionally
                                    // not executed; no message/keyboard operation is hooked.
                                    return null;
                                });
                            });
                        }
                        if (antiRevokeEnabled) {
                            AntiRevokeHook.maybeStart(activity, param.getClassLoader(), target -> {
                                hook(target).intercept(recallChain -> {
                                    AntiRevokeNativeNotice.RevokeEvent event;
                                    try {
                                        Object[] args=new Object[target.getParameterCount()];
                                        for(int j=0;j<args.length;j++)args[j]=recallChain.getArg(j);
                                        event=AntiRevokeNativeNotice.classify(args);
                                    } catch(Throwable e) {
                                        Log.w(TAG,"ANTI_REVOKE_DIRECTION status=unavailable kind="+e.getClass().getSimpleName());
                                        event=AntiRevokeNativeNotice.RevokeEvent.unknown("hook_arg_error");
                                    }
                                    if(event.direction==AntiRevokeNativeNotice.Direction.SELF){
                                        Log.i(TAG,"ANTI_REVOKE_EVENT action=passthrough direction=self");
                                        return recallChain.proceed();
                                    }
                                    if(event.direction==AntiRevokeNativeNotice.Direction.UNKNOWN){
                                        // Never accidentally block the user's own recall.
                                        // If a unique original record cannot be checked,
                                        // prefer the unmodified WeChat behavior.
                                        Log.w(TAG,"ANTI_REVOKE_EVENT action=passthrough direction=unknown reason="+event.reason);
                                        return recallChain.proceed();
                                    }
                                    AntiRevokeHook.blocked();
                                    if(antiRevokeNoticeEnabled){
                                        try {AntiRevokeNativeNotice.onBlocked(event,noticeText);}
                                        catch(Throwable e){
                                            Log.w(TAG,"ANTI_REVOKE_NOTICE status=skip reason=callback_exception kind="+e.getClass().getSimpleName());
                                        }
                                    }
                                    // Intercept only the verified incoming revoke.
                                    return null;
                                });
                            });
                        }
                        if (antiRevokeNoticeEnabled) {
                            AntiRevokeNativeNotice.maybeStart(activity,param.getClassLoader(), target -> {
                                hook(target).intercept(storeChain -> {
                                    AntiRevokeNativeNotice.captureStore(storeChain.getThisObject());
                                    return storeChain.proceed();
                                });
                            });
                        }
                        if (nativeVoiceEnabled) VoiceRelayNativeForward.onResumed(activity);
                        if (wxidEnabled) WxidProfileUi.onPostResume(activity);
                        if (originalImageEnabled) originalImageHook.onActivityResumed(activity);
                        if (galleryLimitEnabled) GalleryLimitHook.onActivityResumed(activity);
                    }
                } catch (Throwable t) {
                    Log.w(TAG, "Activity observer failed", t);
                }
                return result;
            });
            diagnosticLog(Log.INFO,TAG, "HOOK_OK Activity.onPostResume");
            Log.i("ZilinChatProbe", "PHASE1B_HOOK_OK");
        } catch (Throwable t) {
            diagnosticLog(Log.ERROR,TAG, "HOOK_FAILED Activity.onPostResume", t);
            if(diagnostics!=null)diagnostics.routeState="route_error";
        } finally {
            try { if(diagnostics!=null && diagnostics.context!=null)diagnostics.publish(diagnostics.context,remotePreferences); } catch(Throwable ignored) { }
        }
    }

    // Independent 3220 route; only explicitly allowlisted feature hooks.
    private boolean cnVersionedInstalled;
    private void installCnVersionedHooks(ClassLoader loader, WeChatCompatibility.Adapter adapter) {
        if (adapter != WeChatCompatibility.Adapter.CN_8080 || cnVersionedInstalled) return;
        if (remotePreferences == null) try { remotePreferences = getRemotePreferences(HideSettings.REMOTE_GROUP); }
        catch (Throwable t) { diagnosticLog(Log.WARN,TAG,"CN3_GATE status=blocked reason=prefs_unavailable"); return; }
        if (remotePreferences == null) { diagnosticLog(Log.WARN,TAG,"CN3_GATE status=blocked reason=prefs_unavailable"); return; }
        final boolean launcher = candidateClass(loader,"com.tencent.mm.ui.LauncherUI",Activity.class);
        if (launcher && WeChatCompatibility.allowsVersionedUi(adapter, WeChatCompatibility.Feature.CHAT_LIST)) {
            installChatListHooks(loader, adapter);
        }
        final boolean me = candidateClass(loader,"com.tencent.mm.ui.ProfileDispatchTouchEventLayout",ViewGroup.class);
        final boolean nav = candidateClass(loader,"com.tencent.mm.ui.LauncherUIBottomTabView",View.class);
        final boolean profile = candidateClass(loader,"com.tencent.mm.plugin.profile.ui.ContactInfoUI",Activity.class);
        boolean hideEnabled = false, navEnabled = false, wxidEnabled = false;
        int scale = FloatingNavSettings.DEFAULT_SCALE_PERCENT, alpha = FloatingNavSettings.DEFAULT_ALPHA_PERCENT;
        try {
            if (launcher && me && WeChatCompatibility.allowsVersionedUi(adapter,WeChatCompatibility.Feature.HIDE_ME)) {
                boolean[] config = HideSettings.DEFAULTS.clone();
                for (int i=0;i<config.length;i++) config[i]=HideSettings.enabled(remotePreferences,i);
                enabledFeatures=config;
                for (boolean b:config) hideEnabled |= b;
            }
        } catch (Throwable t) { hideEnabled=false; Log.w(TAG,"CN3_CONFIG_ERROR feature=HIDE_ME kind="+t.getClass().getSimpleName()); }
        try {
            if (launcher && nav && WeChatCompatibility.allowsVersionedUi(adapter,WeChatCompatibility.Feature.FLOATING_NAV)) {
                navEnabled=FloatingNavSettings.enabled(remotePreferences);
                scale=FloatingNavSettings.scalePercent(remotePreferences);
                alpha=FloatingNavSettings.alphaPercent(remotePreferences);
            }
        } catch (Throwable t) { navEnabled=false; Log.w(TAG,"CN3_CONFIG_ERROR feature=FLOATING_NAV kind="+t.getClass().getSimpleName()); }
        try {
            if (profile && WeChatCompatibility.allowsVersionedUi(adapter,WeChatCompatibility.Feature.WXID_PROFILE))
                wxidEnabled=WxidSettings.enabled(remotePreferences);
        } catch (Throwable t) { wxidEnabled=false; Log.w(TAG,"CN3_CONFIG_ERROR feature=WXID_PROFILE kind="+t.getClass().getSimpleName()); }
        diagState("HIDE_ME",!launcher||!me?"target_unavailable":hideEnabled?"preflight_ready":"disabled_or_config_error");
        diagState("FLOATING_NAV",!launcher||!nav?"target_unavailable":navEnabled?"preflight_ready":"disabled_or_config_error");
        diagState("WXID_PROFILE",!profile?"target_unavailable":wxidEnabled?"preflight_ready":"disabled_or_config_error");
        final boolean originalOn=cnMediaEnabled(adapter, WeChatCompatibility.Feature.ORIGINAL_IMAGE);
        final boolean galleryOn=cnMediaEnabled(adapter, WeChatCompatibility.Feature.GALLERY_LIMIT);
        final boolean voiceOn=cnMediaEnabled(adapter, WeChatCompatibility.Feature.VOICE_SPEED);
        final boolean videoOn=cnMediaEnabled(adapter, WeChatCompatibility.Feature.VIDEO_SPEED);
        diagState("ORIGINAL_IMAGE",originalOn?"configured_enabled":"disabled_or_config_error");
        diagState("GALLERY_LIMIT",galleryOn?"configured_enabled":"disabled_or_config_error");
        if(!voiceOn)diagState("VOICE_SPEED","disabled_or_config_error");
        if(!videoOn)diagState("VIDEO_SPEED","disabled_or_config_error");
        Log.i(TAG,"CN4_CONFIG original="+originalOn+" gallery="+galleryOn+" voice="+voiceOn+" video="+videoOn);
        if (originalOn || galleryOn) try { installGalleryStartHooks(originalOn,galleryOn); }
        catch(Throwable t) { Log.w(TAG,"CN4_GALLERY_START_FAILED kind="+t.getClass().getSimpleName()); }
        if (galleryOn) try { installGalleryCreationHooks(); }
        catch(Throwable t) { Log.w(TAG,"CN4_GALLERY_CREATE_FAILED kind="+t.getClass().getSimpleName()); }
        if (voiceOn) installDefaultVoiceSpeed(loader,adapter);
        if (videoOn) installDefaultVideoSpeed(loader,adapter);
        boolean read = false;
        int readScale = ReadAllSettings.DEFAULT_SCALE_PERCENT, readAlpha = ReadAllSettings.DEFAULT_ALPHA_PERCENT;
        int readRight = ReadAllSettings.DEFAULT_RIGHT_DP, readBottom = ReadAllSettings.DEFAULT_BOTTOM_DP;
        try {
            if (WeChatCompatibility.allowsVersionedBusiness(adapter, WeChatCompatibility.BusinessFeature.READ_ALL)
                    && launcher && ReadAllSettings.enabled(remotePreferences)) {
                readScale=ReadAllSettings.scalePercent(remotePreferences);
                readAlpha=ReadAllSettings.alphaPercent(remotePreferences);
                readRight=ReadAllSettings.rightDp(remotePreferences);
                readBottom=ReadAllSettings.bottomDp(remotePreferences);
                read=installVersionedReadAll(loader, adapter);
            }
            diagnosticLog(Log.INFO,TAG,"COMPAT_FEATURE id=READ_ALL state="+(read?"preflight_ready":"disabled_or_unavailable"));
        } catch (Throwable t) { read=false; diagnosticLog(Log.WARN,TAG,"COMPAT_FEATURE id=READ_ALL state=install_error kind="+t.getClass().getSimpleName()); }
        final TypingCompatibility typingMapping=TypingCompatibility.forAdapter(adapter);
        boolean typing = false;
        try {
            typing=typingMapping!=null && WeChatCompatibility.allowsVersionedBusiness(adapter, WeChatCompatibility.BusinessFeature.BLOCK_TYPING)
                    && TypingStatusSettings.enabled(remotePreferences);
            diagnosticLog(Log.INFO,TAG,"COMPAT_FEATURE id=BLOCK_TYPING state="+(typing?"preflight_ready":"disabled"));
        } catch (Throwable t) { typing=false; diagnosticLog(Log.WARN,TAG,"COMPAT_FEATURE id=BLOCK_TYPING state=config_error kind="+t.getClass().getSimpleName()); }
        boolean voiceForward=false;
        if (VoiceCompatibility.select(adapter)) try {
            VoiceCompatibility voice=VoiceCompatibility.current();
            boolean wantForward=WeChatCompatibility.allowsVersionedBusiness(adapter,WeChatCompatibility.BusinessFeature.VOICE_FORWARD) && VoiceForwardSettings.enabled(remotePreferences);
            boolean wantSpoof=WeChatCompatibility.allowsVersionedBusiness(adapter,WeChatCompatibility.BusinessFeature.VOICE_DURATION) && VoiceDurationSpoofSettings.enabled(remotePreferences);
            int seconds=wantSpoof?VoiceDurationSpoofSettings.seconds(remotePreferences):0;
            boolean durationReady=false;
            if ((wantForward||wantSpoof) && validateVoiceDuration(loader,voice)) {
                durationReady=installVoiceDurationSpoofHooks(loader,seconds);
            }
            diagnosticLog(Log.INFO,TAG,"COMPAT_FEATURE id=VOICE_DURATION state="+(durationReady?(wantSpoof?"preflight_ready":"relay_only"):"disabled_or_unavailable"));
            if (wantForward && durationReady && validateVoiceForward(loader,voice)) {
                VoiceRelayNativeForward.init(loader);
                VoiceRelayNativeForward.configureDurationSpoof(wantSpoof);
                installVoiceNativeForwardHooks(loader);
                voiceForward=installVoiceForwardHooks(loader);
            }
            diagnosticLog(Log.INFO,TAG,"COMPAT_FEATURE id=VOICE_FORWARD state="+(voiceForward?"preflight_ready":"disabled_or_unavailable"));
        } catch(Throwable t) { Log.w(TAG,"COMPAT_VOICE_GATE status=failed kind="+t.getClass().getSimpleName()); }
        final AntiRevokeCompatibility recallMapping=AntiRevokeCompatibility.forAdapter(adapter);
        boolean recall=false, recallNotice=false;
        try {
            recall=recallMapping!=null && WeChatCompatibility.allowsVersionedBusiness(adapter,WeChatCompatibility.BusinessFeature.ANTI_REVOKE)
                    && AntiRevokeSettings.enabled(remotePreferences);
            recallNotice=recall && AntiRevokeNoticeSettings.enabled(remotePreferences);
        } catch(Throwable t) { recall=false;recallNotice=false;Log.w(TAG,"ANTI_REVOKE_CONFIG_READ_FAILED kind="+t.getClass().getSimpleName()); }
        final boolean recallOn=recall, recallNoticeOn=recallNotice;
        final String noticeText=AntiRevokeNoticeSettings.text(remotePreferences);
        diagnosticLog(Log.INFO,TAG,"COMPAT_FEATURE id=ANTI_REVOKE state="+(recallOn?"preflight_ready":"disabled")+" notice="+recallNoticeOn);
        final ChatExportCompatibility exportMapping=ChatExportCompatibility.forAdapter(adapter);
        boolean export=false;
        try {
            if(exportMapping!=null && WeChatCompatibility.allowsVersionedBusiness(adapter, WeChatCompatibility.BusinessFeature.CHAT_EXPORT)
                    && ChatExportHook.enabled(remotePreferences)) {
                Class<?> single=Class.forName(exportMapping.singleActivity,false,loader);
                Class<?> group=Class.forName(exportMapping.groupActivity,false,loader);
                Class<?> wcdb=Class.forName("com.tencent.wcdb.database.SQLiteDatabase",false,loader);
                if(!Activity.class.isAssignableFrom(single) || !Activity.class.isAssignableFrom(group)
                        || !android.widget.ListView.class.isAssignableFrom(single.getMethod("getListView").getReturnType())
                        || !android.widget.ListView.class.isAssignableFrom(group.getMethod("getListView").getReturnType())
                        || wcdb.getMethod("getPath").getReturnType()!=String.class
                        || wcdb.getMethod("isOpen").getReturnType()!=boolean.class
                        || !android.database.Cursor.class.isAssignableFrom(wcdb.getMethod("rawQuery",String.class,Object[].class).getReturnType()))
                    throw new IllegalStateException("Unexpected chat export contract");
                Method inflater=Class.forName(exportMapping.inflaterClass,false,loader).getMethod("b",Context.class);
                if(!java.lang.reflect.Modifier.isStatic(inflater.getModifiers()) || inflater.getReturnType()!=android.view.LayoutInflater.class)
                    throw new IllegalStateException("Unexpected CN inflater contract");
                export=true;
                Log.i(ChatExportHook.TAG,"COMPAT_PREFLIGHT status=ok versionCode="+exportMapping.versionCode);
            }
        } catch(Throwable t) { Log.w(ChatExportHook.TAG,"COMPAT_PREFLIGHT status=failed kind="+t.getClass().getSimpleName()); }
        final boolean exportOn=export;
        diagnosticLog(Log.INFO,TAG,"COMPAT_FEATURE id=CHAT_EXPORT state="+(exportOn?"preflight_ready":"disabled_or_unavailable"));
        // Install for a verified build even when the master toggle is off: settings are live.
        final PriorityChatCompatibility priorityMapping=PriorityChatCompatibility.forAdapter(adapter);
        boolean priority=false;
        try {
            if(priorityMapping!=null && WeChatCompatibility.allowsVersionedBusiness(adapter, WeChatCompatibility.BusinessFeature.PRIORITY_CHAT)) {
                Class<?> pref=Class.forName("com.tencent.mm.ui.base.preference.CheckBoxPreference",false,loader);
                Class<?> toggle=Class.forName("com.tencent.mm.ui.widget.MMSwitchBtn",false,loader);
                Class<?> listener=Class.forName(priorityMapping.listenerClass,false,loader);
                Class<?> wcdb=Class.forName("com.tencent.wcdb.database.SQLiteDatabase",false,loader);
                pref.getConstructor(Context.class);
                if(!View.class.isAssignableFrom(pref.getMethod(priorityMapping.renderMethod,View.class,ViewGroup.class).getReturnType())
                        || pref.getMethod(priorityMapping.titleMethod,CharSequence.class).getReturnType()!=void.class
                        || pref.getMethod("W",boolean.class).getReturnType()!=void.class
                        || !listener.isInterface() || listener.getMethod("onStatusChange",boolean.class).getReturnType()!=void.class
                        || toggle.getMethod("setSwitchListener",listener).getReturnType()!=void.class
                        || toggle.getMethod("setCheck",boolean.class).getReturnType()!=void.class
                        || toggle.getMethod("setRemoveAnimateEndPost",boolean.class).getReturnType()!=void.class
                        || wcdb.getMethod("getPath").getReturnType()!=String.class
                        || wcdb.getMethod("isOpen").getReturnType()!=boolean.class
                        || !android.database.Cursor.class.isAssignableFrom(wcdb.getMethod("rawQuery",String.class,Object[].class).getReturnType()))
                    throw new IllegalStateException("Unexpected priority contract");
                Class<?> service=Class.forName("com.tencent.mm.plugin.messenger.foundation.h2",false,loader);
                Class<?> contact=Class.forName(priorityMapping.contactClass,false,loader);
                Class<?> contactStore=Class.forName(priorityMapping.storageClass,false,loader);
                Method locator=Class.forName(priorityMapping.serviceLocator,false,loader).getMethod("v",Class.class);
                Method mute=Class.forName(priorityMapping.muteOwner,false,loader).getMethod("S",contact);
                if(!java.lang.reflect.Modifier.isStatic(locator.getModifiers())
                        || service.getMethod(priorityMapping.storageGetter).getReturnType()!=contactStore
                        || contactStore.getMethod("n",String.class,boolean.class).getReturnType()!=contact
                        || contact.getMethod(priorityMapping.usernameGetter()).getReturnType()!=String.class
                        || !java.lang.reflect.Modifier.isStatic(mute.getModifiers()) || mute.getReturnType()!=boolean.class)
                    throw new IllegalStateException("Unexpected CN mute contract");
                priority=true;
                Log.i(PriorityChatUi.TAG,"COMPAT_PREFLIGHT status=ok versionCode="+priorityMapping.versionCode);
            }
        } catch(Throwable t) { Log.w(PriorityChatUi.TAG,"COMPAT_PREFLIGHT status=failed kind="+t.getClass().getSimpleName()); }
        final boolean priorityOn=priority;
        diagnosticLog(Log.INFO,TAG,"COMPAT_FEATURE id=PRIORITY_CHAT state="+(priorityOn?"preflight_ready":"unavailable"));
        if (read || recallOn || exportOn || priorityOn) installSharedDatabaseCapture(loader,read,recallOn,exportOn,priorityOn);
        if(recallNoticeOn && recallMapping!=null && recallMapping.storeGetterOwner()!=null) try {
            Class<?> owner=Class.forName(recallMapping.storeGetterOwner(),false,loader);
            Method getter=owner.getDeclaredMethod(recallMapping.storeGetterMethod());
            if(!recallMapping.matchesStoreGetter(getter))throw new IllegalStateException("unvalidated store getter");
            final Class<?> expectedStore=getter.getReturnType();
            hook(getter).intercept(storeChain -> {
                Object result=storeChain.proceed();
                try { AntiRevokeNativeNotice.captureGetterStore(result,expectedStore); }
                catch(Throwable e){ Log.w(TAG,"ANTI_REVOKE_STORE_GETTER status=capture_failed kind="+e.getClass().getSimpleName()); }
                return result;
            });
            Log.i(TAG,"ANTI_REVOKE_STORE_GETTER status=hooked versionCode=3220");
        } catch(Throwable t) {
            Log.w(TAG,"ANTI_REVOKE_STORE_GETTER status=unavailable kind="+t.getClass().getSimpleName());
        }
        final boolean cnVoiceForwardOn=voiceForward;
        final boolean cnReadOn=read, cnTypingOn=typing;
        final int cnReadScale=readScale, cnReadAlpha=readAlpha, cnReadRight=readRight, cnReadBottom=readBottom;
        Log.i(TAG,"CN5B_CONFIG readAll="+cnReadOn+" typing="+cnTypingOn+" forward="+cnVoiceForwardOn+" recall="+recallOn+" notice="+recallNoticeOn+" exportPriority="+(exportOn||priorityOn?"allowlisted":"disabled_or_unavailable"));
        final boolean hideOn=hideEnabled, navOn=navEnabled, wxidOn=wxidEnabled;
        final int navScale=scale, navAlpha=alpha;
        Log.i(TAG,"CN3_CONFIG launcher="+launcher+" meClass="+me+" navClass="+nav+" profileClass="+profile
                +" hide="+hideOn+" nav="+navOn+" wxid="+wxidOn+" navScale="+navScale+" navAlpha="+navAlpha);
        try {
            Method lifecycle=Activity.class.getDeclaredMethod("onPostResume");
            hook(lifecycle).intercept(chain -> {
                Activity a=(Activity)chain.getThisObject();
                boolean host=a!=null && WECHAT.equals(a.getPackageName());
                boolean home=host && "com.tencent.mm.ui.LauncherUI".equals(a.getClass().getName());
                if (home && hideOn) try { observe(a); }
                catch(Throwable t) { Log.w(TAG,"CN3_CALLBACK_ERROR feature=HIDE_ME kind="+t.getClass().getSimpleName()); }
                Object result=chain.proceed();
                if (home && hideOn) try { observe(a); }
                catch(Throwable t) { Log.w(TAG,"CN3_CALLBACK_ERROR feature=HIDE_ME kind="+t.getClass().getSimpleName()); }
                if (home && navOn) try { FloatingNavHook.onLauncherResumed(a,navScale,navAlpha,NavAppearanceSettings.read(remotePreferences)); }
                catch(Throwable t) { Log.w(TAG,"CN3_CALLBACK_ERROR feature=FLOATING_NAV kind="+t.getClass().getSimpleName()); }
                if (host && wxidOn && "com.tencent.mm.plugin.profile.ui.ContactInfoUI".equals(a.getClass().getName()))
                    try { WxidProfileUi.onPostResume(a); }
                    catch(Throwable t) { Log.w(TAG,"CN3_CALLBACK_ERROR feature=WXID_PROFILE kind="+t.getClass().getSimpleName()); }
                if (host && originalOn) try { originalImageHook.onActivityResumed(a); }
                catch(Throwable t) { Log.w(TAG,"CN4_ORIGINAL_CALLBACK_FAILED kind="+t.getClass().getSimpleName()); }
                if (host && galleryOn) try { GalleryLimitHook.onActivityResumed(a); }
                catch(Throwable t) { Log.w(TAG,"CN4_GALLERY_CALLBACK_FAILED kind="+t.getClass().getSimpleName()); }
                if (home && cnReadOn) try { ReadAllAction.onLauncherResumed(a,cnReadScale,cnReadAlpha,cnReadRight,cnReadBottom,ReadAllAppearanceSettings.read(remotePreferences)); }
                catch(Throwable t) { Log.w(TAG,"CN5A_READ_CALLBACK_FAILED kind="+t.getClass().getSimpleName()); }
                if (host && cnTypingOn) try {
                    TypingStatusHook.maybeStart(a,loader,target -> {
                        if (!typingMapping.matches(target)) throw new IllegalStateException("unvalidated CN typing target");
                        hook(target).intercept(typingChain -> {
                            TypingStatusHook.blocked();
                            return null;
                        });
                    });
                } catch(Throwable t) { Log.w(TAG,"CN5A_TYPING_CALLBACK_FAILED kind="+t.getClass().getSimpleName()); }
                if (host && cnVoiceForwardOn) try { VoiceRelayNativeForward.onResumed(a); }
                catch(Throwable t) { Log.w(TAG,"CN5B_VOICE_CALLBACK_FAILED kind="+t.getClass().getSimpleName()); }
                if (host) {
                    if (recallNoticeOn) try {
                        AntiRevokeNativeNotice.maybeStart(a,loader,recallMapping,target -> {
                            hook(target).intercept(storeChain -> {
                                AntiRevokeNativeNotice.captureStore(storeChain.getThisObject());
                                return storeChain.proceed();
                            });
                        });
                    } catch(Throwable t) { Log.w(TAG,"ANTI_REVOKE_NOTICE_NATIVE status=start_failed kind="+t.getClass().getSimpleName()); }
                    if (recallOn) try {
                        AntiRevokeHook.maybeStart(a,loader,target -> {
                            if(!recallMapping.matchesRevoke(target))throw new IllegalStateException("unvalidated revoke target");
                            hook(target).intercept(recallChain -> {
                                AntiRevokeNativeNotice.RevokeEvent event;
                                try {
                                    Object[] args=new Object[target.getParameterCount()];
                                    for(int j=0;j<args.length;j++)args[j]=recallChain.getArg(j);
                                    event=AntiRevokeNativeNotice.classify(args);
                                } catch(Throwable e) { event=AntiRevokeNativeNotice.RevokeEvent.unknown("hook_arg_error"); }
                                if(event.direction==AntiRevokeNativeNotice.Direction.SELF){
                                    Log.i(TAG,"ANTI_REVOKE_EVENT action=passthrough direction=self");
                                    return recallChain.proceed();
                                }
                                if(event.direction!=AntiRevokeNativeNotice.Direction.INCOMING){
                                    Log.w(TAG,"ANTI_REVOKE_EVENT action=passthrough direction=unknown reason="+event.reason);
                                    return recallChain.proceed();
                                }
                                AntiRevokeHook.blocked();
                                if(recallNoticeOn)try{AntiRevokeNativeNotice.onBlocked(event,noticeText);}
                                catch(Throwable e){Log.w(TAG,"ANTI_REVOKE_NOTICE status=skip reason=callback_exception kind="+e.getClass().getSimpleName());}
                                return null;
                            });
                        });
                    } catch(Throwable t) { diagnosticLog(Log.WARN,TAG,"COMPAT_FEATURE id=ANTI_REVOKE state=callback_error kind="+t.getClass().getSimpleName()); }
                }
                if (host && priorityOn) try { PriorityChatReminder.init(a,remotePreferences,priorityMapping); }
                catch(Throwable t) { Log.w(PriorityChatUi.TAG,"ENGINE_INIT_FAILED kind="+t.getClass().getSimpleName()); }
                if (host && (exportOn || priorityOn)) try { ChatExportHook.onResumed(a,exportOn,priorityOn,exportMapping); }
                catch(Throwable t) { Log.w(ChatExportHook.TAG,"COMPAT_FEATURE state=callback_error kind="+t.getClass().getSimpleName()); }
                return result;
            });
            cnVersionedInstalled=true;
            diagnosticLog(Log.INFO,TAG,"CN_COMPAT_READY main_only=true export="+exportOn+" priority="+priorityOn+" chatList=allowlisted");
        } catch(Throwable t) { diagnosticLog(Log.WARN,TAG,"CN3_UI_FAILED kind="+t.getClass().getSimpleName()); }
    }

    private boolean cnMediaEnabled(WeChatCompatibility.Adapter adapter, WeChatCompatibility.Feature feature) {
        if (adapter != WeChatCompatibility.Adapter.CN_8080 || !WeChatCompatibility.allowsVersionedUi(adapter,feature)) return false;
        try {
            switch(feature) {
                case ORIGINAL_IMAGE: return OriginalImageSettings.enabled(remotePreferences);
                case GALLERY_LIMIT: return GalleryLimitSettings.enabled(remotePreferences);
                case VOICE_SPEED: return PlaybackSpeedSettings.voiceEnabled(remotePreferences);
                case VIDEO_SPEED: return PlaybackSpeedSettings.videoEnabled(remotePreferences);
                default: return false;
            }
        } catch(Throwable t) { Log.w(TAG,"CN4_CONFIG_ERROR feature="+feature+" kind="+t.getClass().getSimpleName()); return false; }
    }

    /** Shared chat-list hook installation; exact-build mappings only. */
    private void installChatListHooks(ClassLoader loader, WeChatCompatibility.Adapter compatAdapter) {
            if (WECHAT.equals(android.app.Application.getProcessName())) try {
                ChatListCompatibility mapping=ChatListCompatibility.forAdapter(compatAdapter);
                if(mapping==null)return;
                ChatListCustomization chat = new ChatListCustomization(remotePreferences, loader, mapping);
                Log.i(ChatListCustomization.TAG, "CONFIG " + chat.config());
                diagState("CHAT_LIST",chat.active()?"configured_enabled":"configured_disabled");
                if (chat.active()) {
                    // Independent installation: the Recycler route must survive failure of the legacy route.
                    if (mapping.recyclerConverter != null) installRecyclerChatListHook(loader, mapping, chat);
                    try {
                    Class<?> adapter = Class.forName(mapping.adapterClass, false, loader);
                    Method binding = adapter.getDeclaredMethod("getView", int.class, View.class, ViewGroup.class);
                    if(!android.widget.BaseAdapter.class.isAssignableFrom(adapter) || binding.getReturnType()!=View.class)
                        throw new IllegalStateException("Unexpected adapter signature");
                    hook(binding).intercept(chain -> {
                        boolean target = false;
                        try {
                            if (mapping.recyclerConverter != null) chat.reportBinding("list_parent", (View) chain.getArg(2));
                            target = chat.target((View) chain.getArg(2));
                            if (target) chat.restore((View) chain.getArg(1));
                        } catch (Throwable t) { Log.w(ChatListCustomization.TAG,"BEFORE_FAILED",t); }
                        Object result = chain.proceed();
                        try {
                            if (mapping.recyclerConverter != null && result instanceof View) chat.reportBinding("list_result", (View)result);
                            if (target && result instanceof View) chat.apply((View)result);
                        }
                        catch (Throwable t) { Log.w(ChatListCustomization.TAG,"AFTER_FAILED",t); }
                        return result;
                    });
                    diagnosticLog(Log.INFO,ChatListCustomization.TAG,"ADAPTER_HOOK_OK versionCode="+mapping.versionCode);
                    } catch (Throwable error) { diagnosticLog(Log.WARN,ChatListCustomization.TAG,"LIST_BIND_HOOK_FAILED kind="+error.getClass().getSimpleName()); }
                    // Verified build ConversationFolderItemView.onMeasure reads iq5.s.p
                    // and turns it into an EXACTLY height spec. Override only during
                    // measurement, restoring the native holder even when proceed throws.
                    if(chat.needsHeightHook()) try {
                        Class<?> rowType=Class.forName("com.tencent.mm.ui.conversation.ConversationFolderItemView",false,loader);
                        Class<?> holderType=Class.forName(mapping.holderClass,false,loader);
                        java.lang.reflect.Field heightField=holderType.getDeclaredField(mapping.heightField);
                        if(heightField.getType()!=int.class)throw new IllegalStateException("Unexpected height field type");
                        heightField.setAccessible(true);
                        Method measure=rowType.getDeclaredMethod("onMeasure",int.class,int.class);
                        hook(measure).intercept(chain -> {
                            View row=(View)chain.getThisObject();
                            int desired=chat.desiredOuterHeight(row);
                            if(desired<=0)return chain.proceed();
                            Object holder=row.getTag();
                            if(holder==null || holder.getClass()!=holderType){
                                Object result=chain.proceed();
                                chat.reportOuterMeasure("NO_HOLDER",-1,desired,row);
                                return result;
                            }
                            int original;
                            try {
                                original=heightField.getInt(holder);
                                if(original>0 && original!=desired)heightField.setInt(holder,desired);
                            } catch(Throwable error){
                                chat.reportOuterError("OUTER_FIELD_FAILED "+error.getClass().getSimpleName());
                                return chain.proceed();
                            }
                            try {
                                Object result=chain.proceed();
                                chat.reportOuterMeasure(original>0?"HOLDER":"NATIVE_WRAP",original,desired,row);
                                return result;
                            } finally {
                                if(original>0 && original!=desired)try {heightField.setInt(holder,original);}
                                catch(Throwable error){chat.reportOuterError("OUTER_RESTORE_FAILED "+error.getClass().getSimpleName());}
                            }
                        });
                        Log.i(ChatListCustomization.TAG,"OUTER_MEASURE_HOOK_OK");
                    } catch(Throwable error){diagnosticLog(Log.WARN,ChatListCustomization.TAG,"OUTER_HOOK_FAILED",error);}

                }
            } catch (Throwable t) { diagnosticLog(Log.WARN,ChatListCustomization.TAG,"HOOK_FAILED kind="+t.getClass().getSimpleName()); }

    }

    /** 3202's Recycler converter binds the same native ConversationFolderItemView.
     * Validate the exact method signature and view identity; never touch other rows or data. */
    private void installRecyclerChatListHook(ClassLoader loader, ChatListCompatibility mapping, ChatListCustomization chat) {
        try {
            Class<?> converter=Class.forName(mapping.recyclerConverter,false,loader);
            Class<?> holder=Class.forName(mapping.recyclerHolder,false,loader);
            Class<?> item=Class.forName(mapping.recyclerItem,false,loader);
            Class<?> baseHolder=Class.forName("androidx.recyclerview.widget.k3",false,loader);
            if (!baseHolder.isAssignableFrom(holder)) throw new IllegalStateException("Unexpected holder hierarchy");
            java.lang.reflect.Field itemView=baseHolder.getDeclaredField(mapping.recyclerItemViewField);
            if (itemView.getType()!=View.class) throw new IllegalStateException("Unexpected itemView type");
            itemView.setAccessible(true);
            Method binding=converter.getDeclaredMethod(mapping.recyclerBind,holder,item,int.class,int.class,boolean.class,java.util.List.class);
            if (binding.getReturnType()!=void.class) throw new IllegalStateException("Unexpected converter return type");
            hook(binding).intercept(chain -> {
                View candidate=null;
                try {
                    Object value=chain.getArg(0);
                    if (holder.isInstance(value)) {
                        View view=(View)itemView.get(value);
                        chat.reportBinding("recycler",view);
                        if (chat.acceptsRecyclerRow(view)) {
                            candidate=view;
                            chat.restore(candidate);
                        }
                    }
                } catch (Throwable error) { chat.reportOuterError("RECYCLER_BEFORE_FAILED "+error.getClass().getSimpleName()); }
                Object result=chain.proceed();
                try {
                    if (candidate!=null && chat.acceptsRecyclerRow(candidate)) chat.apply(candidate);
                } catch (Throwable error) { chat.reportOuterError("RECYCLER_AFTER_FAILED "+error.getClass().getSimpleName()); }
                return result;
            });
            diagnosticLog(Log.INFO,ChatListCustomization.TAG,"RECYCLER_BIND_HOOK_OK versionCode="+mapping.versionCode);
        } catch (Throwable error) {
            diagnosticLog(Log.WARN,ChatListCustomization.TAG,"RECYCLER_BIND_HOOK_FAILED kind="+error.getClass().getSimpleName());
        }
    }

    private void installVersionedHooks(ClassLoader loader, WeChatCompatibility.Adapter adapter) {
        if (!WECHAT.equals(android.app.Application.getProcessName())) {
            Log.i(TAG, "COMPAT_UI_GATE status=skipped reason=non_main_process");
            return;
        }
        if (remotePreferences == null) {
            try { remotePreferences = getRemotePreferences(HideSettings.REMOTE_GROUP); }
            catch (Throwable t) { diagnosticLog(Log.WARN,TAG, "COMPAT_UI_GATE status=blocked reason=prefs_unavailable"); return; }
        }
        if (remotePreferences == null) {
            diagnosticLog(Log.WARN,TAG, "COMPAT_UI_GATE status=blocked reason=prefs_unavailable"); return;
        }
        if (WeChatCompatibility.allowsVersionedUi(adapter, WeChatCompatibility.Feature.CHAT_LIST)) {
            installChatListHooks(loader, adapter);
        }
        final boolean launcher = candidateClass(loader, "com.tencent.mm.ui.LauncherUI", Activity.class);
        boolean hide = false;
        boolean nav = false;
        int scale = FloatingNavSettings.DEFAULT_SCALE_PERCENT;
        int alpha = FloatingNavSettings.DEFAULT_ALPHA_PERCENT;
        try {
            if (WeChatCompatibility.allowsVersionedUi(adapter, WeChatCompatibility.Feature.HIDE_ME)
                    && launcher && candidateClass(loader, "com.tencent.mm.ui.ProfileDispatchTouchEventLayout", ViewGroup.class)) {
                boolean[] config = HideSettings.DEFAULTS.clone();
                for (int i=0; i<config.length; i++) config[i] = HideSettings.enabled(remotePreferences, i);
                enabledFeatures = config;
                for (boolean value : config) hide |= value;
                diagnosticLog(Log.INFO,TAG, "COMPAT_FEATURE id=HIDE_ME state=" + (hide ? "preflight_ready" : "disabled"));
            } else diagnosticLog(Log.WARN,TAG, "COMPAT_FEATURE id=HIDE_ME state=target_unavailable");
        } catch (Throwable t) { hide=false; diagnosticLog(Log.WARN,TAG, "COMPAT_FEATURE id=HIDE_ME state=config_error kind=" + t.getClass().getSimpleName()); }
        try {
            if (WeChatCompatibility.allowsVersionedUi(adapter, WeChatCompatibility.Feature.FLOATING_NAV)
                    && launcher && candidateClass(loader, "com.tencent.mm.ui.LauncherUIBottomTabView", View.class)) {
                nav = FloatingNavSettings.enabled(remotePreferences);
                scale = FloatingNavSettings.scalePercent(remotePreferences);
                alpha = FloatingNavSettings.alphaPercent(remotePreferences);
                diagnosticLog(Log.INFO,TAG, "COMPAT_FEATURE id=FLOATING_NAV state=" + (nav ? "preflight_ready" : "disabled"));
            } else diagnosticLog(Log.WARN,TAG, "COMPAT_FEATURE id=FLOATING_NAV state=target_unavailable");
        } catch (Throwable t) { nav=false; diagnosticLog(Log.WARN,TAG, "COMPAT_FEATURE id=FLOATING_NAV state=config_error kind=" + t.getClass().getSimpleName()); }
        boolean wxid = false;
        boolean original = false;
        try {
            if (WeChatCompatibility.allowsVersionedUi(adapter, WeChatCompatibility.Feature.WXID_PROFILE)
                    && candidateClass(loader, "com.tencent.mm.plugin.profile.ui.ContactInfoUI", Activity.class)) {
                wxid = WxidSettings.enabled(remotePreferences);
                diagnosticLog(Log.INFO,TAG, "COMPAT_FEATURE id=WXID_PROFILE state=" + (wxid ? "preflight_ready" : "disabled"));
            } else diagnosticLog(Log.WARN,TAG, "COMPAT_FEATURE id=WXID_PROFILE state=target_unavailable");
        } catch (Throwable t) { wxid=false; diagnosticLog(Log.WARN,TAG, "COMPAT_FEATURE id=WXID_PROFILE state=config_error kind=" + t.getClass().getSimpleName()); }
        try {
            if (WeChatCompatibility.allowsVersionedUi(adapter, WeChatCompatibility.Feature.ORIGINAL_IMAGE)
                    && candidateClass(loader, "com.tencent.mm.plugin.gallery.ui.AlbumPreviewUI", Activity.class)
                    && candidateClass(loader, "com.tencent.mm.plugin.gallery.ui.ImagePreviewUI", Activity.class)) {
                original = OriginalImageSettings.enabled(remotePreferences);
                diagnosticLog(Log.INFO,TAG, "COMPAT_FEATURE id=ORIGINAL_IMAGE state=" + (original ? "preflight_ready" : "disabled"));
            } else diagnosticLog(Log.WARN,TAG, "COMPAT_FEATURE id=ORIGINAL_IMAGE state=target_unavailable");
        } catch (Throwable t) { original=false; diagnosticLog(Log.WARN,TAG, "COMPAT_FEATURE id=ORIGINAL_IMAGE state=config_error kind=" + t.getClass().getSimpleName()); }
        boolean gallery = false;
        try {
            if (WeChatCompatibility.allowsVersionedUi(adapter, WeChatCompatibility.Feature.GALLERY_LIMIT)
                    && candidateClass(loader, "com.tencent.mm.plugin.gallery.ui.GalleryEntryUI", Activity.class)
                    && candidateClass(loader, "com.tencent.mm.plugin.gallery.ui.AlbumPreviewUI", Activity.class)
                    && candidateClass(loader, "com.tencent.mm.plugin.gallery.ui.ImagePreviewUI", Activity.class)) {
                gallery = GalleryLimitSettings.enabled(remotePreferences);
                diagnosticLog(Log.INFO,TAG, "COMPAT_FEATURE id=GALLERY_LIMIT state=" + (gallery ? "preflight_ready" : "disabled"));
            } else diagnosticLog(Log.WARN,TAG, "COMPAT_FEATURE id=GALLERY_LIMIT state=target_unavailable");
        } catch (Throwable t) { diagnosticLog(Log.WARN,TAG, "COMPAT_FEATURE id=GALLERY_LIMIT state=config_error kind=" + t.getClass().getSimpleName()); }
        try {
            if (WeChatCompatibility.allowsVersionedUi(adapter, WeChatCompatibility.Feature.VOICE_SPEED)
                    && PlaybackSpeedSettings.voiceEnabled(remotePreferences)) installDefaultVoiceSpeed(loader, adapter);
            else diagnosticLog(Log.INFO,TAG, "COMPAT_FEATURE id=VOICE_SPEED state=disabled");
        } catch (Throwable t) { diagnosticLog(Log.WARN,TAG, "COMPAT_FEATURE id=VOICE_SPEED state=install_error kind=" + t.getClass().getSimpleName()); }
        try {
            if (WeChatCompatibility.allowsVersionedUi(adapter, WeChatCompatibility.Feature.VIDEO_SPEED)
                    && PlaybackSpeedSettings.videoEnabled(remotePreferences)) installDefaultVideoSpeed(loader, adapter);
            else diagnosticLog(Log.INFO,TAG, "COMPAT_FEATURE id=VIDEO_SPEED state=disabled");
        } catch (Throwable t) { diagnosticLog(Log.WARN,TAG, "COMPAT_FEATURE id=VIDEO_SPEED state=install_error kind=" + t.getClass().getSimpleName()); }
        boolean read = false;
        int readScale = ReadAllSettings.DEFAULT_SCALE_PERCENT, readAlpha = ReadAllSettings.DEFAULT_ALPHA_PERCENT;
        int readRight = ReadAllSettings.DEFAULT_RIGHT_DP, readBottom = ReadAllSettings.DEFAULT_BOTTOM_DP;
        try {
            if (WeChatCompatibility.allowsVersionedBusiness(adapter, WeChatCompatibility.BusinessFeature.READ_ALL)
                    && launcher && ReadAllSettings.enabled(remotePreferences)) {
                readScale=ReadAllSettings.scalePercent(remotePreferences);
                readAlpha=ReadAllSettings.alphaPercent(remotePreferences);
                readRight=ReadAllSettings.rightDp(remotePreferences);
                readBottom=ReadAllSettings.bottomDp(remotePreferences);
                read=installVersionedReadAll(loader, adapter);
            }
            diagnosticLog(Log.INFO,TAG,"COMPAT_FEATURE id=READ_ALL state="+(read?"preflight_ready":"disabled_or_unavailable"));
        } catch (Throwable t) { read=false; diagnosticLog(Log.WARN,TAG,"COMPAT_FEATURE id=READ_ALL state=install_error kind="+t.getClass().getSimpleName()); }
        final TypingCompatibility typingMapping=TypingCompatibility.forAdapter(adapter);
        boolean typing = false;
        try {
            typing=typingMapping!=null && WeChatCompatibility.allowsVersionedBusiness(adapter, WeChatCompatibility.BusinessFeature.BLOCK_TYPING)
                    && TypingStatusSettings.enabled(remotePreferences);
            diagnosticLog(Log.INFO,TAG,"COMPAT_FEATURE id=BLOCK_TYPING state="+(typing?"preflight_ready":"disabled"));
        } catch (Throwable t) { typing=false; diagnosticLog(Log.WARN,TAG,"COMPAT_FEATURE id=BLOCK_TYPING state=config_error kind="+t.getClass().getSimpleName()); }
        boolean voiceForward=false;
        if (VoiceCompatibility.select(adapter)) try {
            VoiceCompatibility voice=VoiceCompatibility.current();
            boolean wantForward=WeChatCompatibility.allowsVersionedBusiness(adapter,WeChatCompatibility.BusinessFeature.VOICE_FORWARD) && VoiceForwardSettings.enabled(remotePreferences);
            boolean wantSpoof=WeChatCompatibility.allowsVersionedBusiness(adapter,WeChatCompatibility.BusinessFeature.VOICE_DURATION) && VoiceDurationSpoofSettings.enabled(remotePreferences);
            int seconds=wantSpoof?VoiceDurationSpoofSettings.seconds(remotePreferences):0;
            boolean durationReady=false;
            if ((wantForward||wantSpoof) && validateVoiceDuration(loader,voice)) {
                durationReady=installVoiceDurationSpoofHooks(loader,seconds);
            }
            diagnosticLog(Log.INFO,TAG,"COMPAT_FEATURE id=VOICE_DURATION state="+(durationReady?(wantSpoof?"preflight_ready":"relay_only"):"disabled_or_unavailable"));
            if (wantForward && durationReady && validateVoiceForward(loader,voice)) {
                VoiceRelayNativeForward.init(loader);
                VoiceRelayNativeForward.configureDurationSpoof(wantSpoof);
                installVoiceNativeForwardHooks(loader);
                voiceForward=installVoiceForwardHooks(loader);
            }
            diagnosticLog(Log.INFO,TAG,"COMPAT_FEATURE id=VOICE_FORWARD state="+(voiceForward?"preflight_ready":"disabled_or_unavailable"));
        } catch(Throwable t) { Log.w(TAG,"COMPAT_VOICE_GATE status=failed kind="+t.getClass().getSimpleName()); }
        final AntiRevokeCompatibility recallMapping=AntiRevokeCompatibility.forAdapter(adapter);
        boolean recall=false, recallNotice=false;
        try {
            recall=recallMapping!=null && WeChatCompatibility.allowsVersionedBusiness(adapter,WeChatCompatibility.BusinessFeature.ANTI_REVOKE)
                    && AntiRevokeSettings.enabled(remotePreferences);
            recallNotice=recall && AntiRevokeNoticeSettings.enabled(remotePreferences);
        } catch(Throwable t) { recall=false;recallNotice=false;Log.w(TAG,"ANTI_REVOKE_CONFIG_READ_FAILED kind="+t.getClass().getSimpleName()); }
        final boolean recallOn=recall, recallNoticeOn=recallNotice;
        final String noticeText=AntiRevokeNoticeSettings.text(remotePreferences);
        diagnosticLog(Log.INFO,TAG,"COMPAT_FEATURE id=ANTI_REVOKE state="+(recallOn?"preflight_ready":"disabled")+" notice="+recallNoticeOn);
        final ChatExportCompatibility exportMapping=ChatExportCompatibility.forAdapter(adapter);
        boolean export=false;
        try {
            if(exportMapping!=null && WeChatCompatibility.allowsVersionedBusiness(adapter, WeChatCompatibility.BusinessFeature.CHAT_EXPORT)
                    && ChatExportHook.enabled(remotePreferences)) {
                Class<?> single=Class.forName(exportMapping.singleActivity,false,loader);
                Class<?> group=Class.forName(exportMapping.groupActivity,false,loader);
                Class<?> wcdb=Class.forName("com.tencent.wcdb.database.SQLiteDatabase",false,loader);
                if(!Activity.class.isAssignableFrom(single) || !Activity.class.isAssignableFrom(group)
                        || !android.widget.ListView.class.isAssignableFrom(single.getMethod("getListView").getReturnType())
                        || !android.widget.ListView.class.isAssignableFrom(group.getMethod("getListView").getReturnType())
                        || wcdb.getMethod("getPath").getReturnType()!=String.class
                        || wcdb.getMethod("isOpen").getReturnType()!=boolean.class
                        || !android.database.Cursor.class.isAssignableFrom(wcdb.getMethod("rawQuery",String.class,Object[].class).getReturnType()))
                    throw new IllegalStateException("Unexpected chat export contract");
                export=true;
                Log.i(ChatExportHook.TAG,"COMPAT_PREFLIGHT status=ok versionCode="+exportMapping.versionCode);
            }
        } catch(Throwable t) { Log.w(ChatExportHook.TAG,"COMPAT_PREFLIGHT status=failed kind="+t.getClass().getSimpleName()); }
        final boolean exportOn=export;
        diagnosticLog(Log.INFO,TAG,"COMPAT_FEATURE id=CHAT_EXPORT state="+(exportOn?"preflight_ready":"disabled_or_unavailable"));
        // Install for a verified build even when the master toggle is off: settings are live.
        final PriorityChatCompatibility priorityMapping=PriorityChatCompatibility.forAdapter(adapter);
        boolean priority=false;
        try {
            if(priorityMapping!=null && WeChatCompatibility.allowsVersionedBusiness(adapter, WeChatCompatibility.BusinessFeature.PRIORITY_CHAT)) {
                Class<?> pref=Class.forName("com.tencent.mm.ui.base.preference.CheckBoxPreference",false,loader);
                Class<?> toggle=Class.forName("com.tencent.mm.ui.widget.MMSwitchBtn",false,loader);
                Class<?> listener=Class.forName(priorityMapping.listenerClass,false,loader);
                Class<?> wcdb=Class.forName("com.tencent.wcdb.database.SQLiteDatabase",false,loader);
                pref.getConstructor(Context.class);
                if(!View.class.isAssignableFrom(pref.getMethod(priorityMapping.renderMethod,View.class,ViewGroup.class).getReturnType())
                        || pref.getMethod(priorityMapping.titleMethod,CharSequence.class).getReturnType()!=void.class
                        || pref.getMethod("W",boolean.class).getReturnType()!=void.class
                        || !listener.isInterface() || listener.getMethod("onStatusChange",boolean.class).getReturnType()!=void.class
                        || toggle.getMethod("setSwitchListener",listener).getReturnType()!=void.class
                        || toggle.getMethod("setCheck",boolean.class).getReturnType()!=void.class
                        || toggle.getMethod("setRemoveAnimateEndPost",boolean.class).getReturnType()!=void.class
                        || wcdb.getMethod("getPath").getReturnType()!=String.class
                        || wcdb.getMethod("isOpen").getReturnType()!=boolean.class
                        || !android.database.Cursor.class.isAssignableFrom(wcdb.getMethod("rawQuery",String.class,Object[].class).getReturnType()))
                    throw new IllegalStateException("Unexpected priority contract");
                priority=true;
                Log.i(PriorityChatUi.TAG,"COMPAT_PREFLIGHT status=ok versionCode="+priorityMapping.versionCode);
            }
        } catch(Throwable t) { Log.w(PriorityChatUi.TAG,"COMPAT_PREFLIGHT status=failed kind="+t.getClass().getSimpleName()); }
        final boolean priorityOn=priority;
        diagnosticLog(Log.INFO,TAG,"COMPAT_FEATURE id=PRIORITY_CHAT state="+(priorityOn?"preflight_ready":"unavailable"));
        if(read||recallOn||exportOn||priorityOn) installSharedDatabaseCapture(loader,read,recallOn,exportOn,priorityOn);
        if(recallNoticeOn && recallMapping!=null && recallMapping.storeGetterOwner()!=null) try {
            Class<?> owner=Class.forName(recallMapping.storeGetterOwner(),false,loader);
            Method getter=owner.getDeclaredMethod(recallMapping.storeGetterMethod());
            if(!recallMapping.matchesStoreGetter(getter))throw new IllegalStateException("unvalidated store getter");
            final Class<?> expectedStore=getter.getReturnType();
            hook(getter).intercept(storeChain -> {
                Object result=storeChain.proceed();
                try { AntiRevokeNativeNotice.captureGetterStore(result,expectedStore); }
                catch(Throwable e){ Log.w(TAG,"ANTI_REVOKE_STORE_GETTER status=capture_failed kind="+e.getClass().getSimpleName()); }
                return result;
            });
            Log.i(TAG,"ANTI_REVOKE_STORE_GETTER status=hooked versionCode=3202");
        } catch(Throwable t) {
            Log.w(TAG,"ANTI_REVOKE_STORE_GETTER status=unavailable kind="+t.getClass().getSimpleName());
        }
        final boolean voiceForwardOn=voiceForward;
        final boolean readOn=read, typingOn=typing;
        final int readScaleFinal=readScale, readAlphaFinal=readAlpha, readRightFinal=readRight, readBottomFinal=readBottom;
        final boolean hideOn=hide, navOn=nav, wxidOn=wxid, originalOn=original, galleryOn=gallery;
        if (originalOn || galleryOn) try { installGalleryStartHooks(originalOn, galleryOn); }
        catch (Throwable t) { Log.w(TAG, "COMPAT_GALLERY_START state=error kind=" + t.getClass().getSimpleName()); }
        if (galleryOn) try { installGalleryCreationHooks(); }
        catch (Throwable t) { diagnosticLog(Log.WARN,TAG, "COMPAT_FEATURE id=GALLERY_LIMIT state=create_hook_error kind=" + t.getClass().getSimpleName()); }
        final int navScale=scale, navAlpha=alpha;
        if (!hideOn && !navOn && !wxidOn && !originalOn && !galleryOn && !readOn && !typingOn && !voiceForwardOn && !recallOn && !exportOn && !priorityOn) return;
        try {
            Method lifecycle=Activity.class.getDeclaredMethod("onPostResume");
            hook(lifecycle).intercept(chain -> {
                Activity activity=(Activity) chain.getThisObject();
                boolean isLauncher=activity != null && WECHAT.equals(activity.getPackageName())
                        && "com.tencent.mm.ui.LauncherUI".equals(activity.getClass().getName());
                if (isLauncher && hideOn) try { observe(activity); }
                catch (Throwable t) { diagnosticLog(Log.WARN,TAG, "COMPAT_FEATURE id=HIDE_ME state=early_error kind=" + t.getClass().getSimpleName()); }
                Object result=chain.proceed();
                if (isLauncher && hideOn) try { observe(activity); }
                catch (Throwable t) { diagnosticLog(Log.WARN,TAG, "COMPAT_FEATURE id=HIDE_ME state=callback_error kind=" + t.getClass().getSimpleName()); }
                if (isLauncher && navOn) try { FloatingNavHook.onLauncherResumed(activity, navScale, navAlpha, NavAppearanceSettings.read(remotePreferences)); }
                catch (Throwable t) { diagnosticLog(Log.WARN,TAG, "COMPAT_FEATURE id=FLOATING_NAV state=callback_error kind=" + t.getClass().getSimpleName()); }
                if (isLauncher && readOn) try { ReadAllAction.onLauncherResumed(activity,readScaleFinal,readAlphaFinal,readRightFinal,readBottomFinal,ReadAllAppearanceSettings.read(remotePreferences)); }
                catch (Throwable t) { diagnosticLog(Log.WARN,TAG,"COMPAT_FEATURE id=READ_ALL state=callback_error kind="+t.getClass().getSimpleName()); }
                if (activity != null && WECHAT.equals(activity.getPackageName())) {
                    if (voiceForwardOn) try { VoiceRelayNativeForward.onResumed(activity); }
                    catch(Throwable t) { diagnosticLog(Log.WARN,TAG,"COMPAT_FEATURE id=VOICE_FORWARD state=callback_error kind="+t.getClass().getSimpleName()); }
                    if (typingOn) try {
                        TypingStatusHook.maybeStart(activity,loader,target -> {
                            // Exact fingerprint plus scanner anchors plus exact static-analysis target.
                            if (!typingMapping.matches(target))
                                throw new IllegalStateException("unvalidated typing target");
                            hook(target).intercept(typingChain -> {
                                TypingStatusHook.blocked();
                                return null;
                            });
                        });
                    } catch (Throwable t) { diagnosticLog(Log.WARN,TAG,"COMPAT_FEATURE id=BLOCK_TYPING state=callback_error kind="+t.getClass().getSimpleName()); }
                    if (recallNoticeOn) try {
                        AntiRevokeNativeNotice.maybeStart(activity,loader,recallMapping,target -> {
                            hook(target).intercept(storeChain -> {
                                AntiRevokeNativeNotice.captureStore(storeChain.getThisObject());
                                return storeChain.proceed();
                            });
                        });
                    } catch(Throwable t) { Log.w(TAG,"ANTI_REVOKE_NOTICE_NATIVE status=start_failed kind="+t.getClass().getSimpleName()); }
                    if (recallOn) try {
                        AntiRevokeHook.maybeStart(activity,loader,target -> {
                            if(!recallMapping.matchesRevoke(target))throw new IllegalStateException("unvalidated revoke target");
                            hook(target).intercept(recallChain -> {
                                AntiRevokeNativeNotice.RevokeEvent event;
                                try {
                                    Object[] args=new Object[target.getParameterCount()];
                                    for(int j=0;j<args.length;j++)args[j]=recallChain.getArg(j);
                                    event=AntiRevokeNativeNotice.classify(args);
                                } catch(Throwable e) { event=AntiRevokeNativeNotice.RevokeEvent.unknown("hook_arg_error"); }
                                if(event.direction==AntiRevokeNativeNotice.Direction.SELF){
                                    Log.i(TAG,"ANTI_REVOKE_EVENT action=passthrough direction=self");
                                    return recallChain.proceed();
                                }
                                if(event.direction!=AntiRevokeNativeNotice.Direction.INCOMING){
                                    Log.w(TAG,"ANTI_REVOKE_EVENT action=passthrough direction=unknown reason="+event.reason);
                                    return recallChain.proceed();
                                }
                                AntiRevokeHook.blocked();
                                if(recallNoticeOn)try{AntiRevokeNativeNotice.onBlocked(event,noticeText);}
                                catch(Throwable e){Log.w(TAG,"ANTI_REVOKE_NOTICE status=skip reason=callback_exception kind="+e.getClass().getSimpleName());}
                                return null;
                            });
                        });
                    } catch(Throwable t) { diagnosticLog(Log.WARN,TAG,"COMPAT_FEATURE id=ANTI_REVOKE state=callback_error kind="+t.getClass().getSimpleName()); }
                    if (priorityOn) try { PriorityChatReminder.init(activity,remotePreferences,priorityMapping); }
                    catch(Throwable t) { Log.w(PriorityChatUi.TAG,"ENGINE_INIT_FAILED kind="+t.getClass().getSimpleName()); }
                    if (exportOn || priorityOn) try { ChatExportHook.onResumed(activity,exportOn,priorityOn,exportMapping); }
                    catch(Throwable t) { Log.w(ChatExportHook.TAG,"COMPAT_FEATURE state=callback_error kind="+t.getClass().getSimpleName()); }
                    if (wxidOn) try { WxidProfileUi.onPostResume(activity); }
                    catch (Throwable t) { diagnosticLog(Log.WARN,TAG, "COMPAT_FEATURE id=WXID_PROFILE state=callback_error kind=" + t.getClass().getSimpleName()); }
                    if (originalOn) try { originalImageHook.onActivityResumed(activity); }
                    catch (Throwable t) { diagnosticLog(Log.WARN,TAG, "COMPAT_FEATURE id=ORIGINAL_IMAGE state=callback_error kind=" + t.getClass().getSimpleName()); }
                    if (galleryOn) try { GalleryLimitHook.onActivityResumed(activity); }
                    catch (Throwable t) { diagnosticLog(Log.WARN,TAG, "COMPAT_FEATURE id=GALLERY_LIMIT state=callback_error kind=" + t.getClass().getSimpleName()); }
                }
                return result;
            });
            diagnosticLog(Log.INFO,TAG, "COMPAT_UI_HOOK status=installed hide="+hideOn+" nav="+navOn+" wxid="+wxidOn+" original="+originalOn+" gallery="+galleryOn);
        } catch (Throwable t) { diagnosticLog(Log.WARN,TAG, "COMPAT_UI_HOOK status=failed kind=" + t.getClass().getSimpleName()); }
    }

    private static boolean candidateClass(ClassLoader loader, String name, Class<?> expectedBase) {
        try { return expectedBase.isAssignableFrom(Class.forName(name, false, loader)); }
        catch (Throwable t) { return false; }
    }

    // Default 2x for received chat voice messages.
    private java.lang.reflect.Field voice5Field(Class<?> c, String name) throws NoSuchFieldException {
        for (; c != null; c = c.getSuperclass()) {
            try {
                java.lang.reflect.Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException ignored) { }
        }
        throw new NoSuchFieldException(name);
    }

    private void installDefaultVoiceSpeed(ClassLoader loader, WeChatCompatibility.Adapter adapter) {
        PlaybackCompatibility mapping = PlaybackCompatibility.forAdapter(adapter);
        if (mapping == null) return;
        try {
            Class<?> auto5 = Class.forName("com.tencent.mm.ui.chatting.x0", false, loader);
            Class<?> msg5 = Class.forName(mapping.message, false, loader);
            Class<?> player5 = Class.forName("com.tencent.mm.modelbase.d1", false, loader);
            Method start5 = auto5.getDeclaredMethod("H", msg5, boolean.class);
            Method speed5 = player5.getMethod(mapping.voiceRate, float.class);
            Method playing5 = player5.getMethod("isPlaying");
            Method id5 = msg5.getMethod("getMsgId");
            java.lang.reflect.Field p5 = voice5Field(auto5, "P");
            java.lang.reflect.Field i5 = voice5Field(auto5, "i");
            java.lang.reflect.Field m5 = voice5Field(auto5, "m");
            java.lang.reflect.Field g5 = voice5Field(auto5, "g");
            java.lang.reflect.Field send5 = voice5Field(msg5, "field_isSend");
            if ((adapter == WeChatCompatibility.Adapter.PLAY_8080 || adapter == WeChatCompatibility.Adapter.CN_8080) &&
                    (start5.getReturnType() != void.class || speed5.getReturnType() != boolean.class
                    || playing5.getReturnType() != boolean.class || id5.getReturnType() != long.class
                    || p5.getType() != float.class || i5.getType() != player5 || m5.getType() != long.class
                    || g5.getType() != msg5 || send5.getType() != int.class)) {
                diagnosticLog(Log.WARN,TAG, "VOICE_DEFAULT_SPEED INSTALL signature_mismatch"); return;
            }
            hook(start5).intercept(chain -> {
                Object self5 = chain.getThisObject();
                Object message5 = chain.getArg(0);
                Object result5 = chain.proceed();
                try {
                    if (self5 == null || message5 == null) return result5;
                    if (send5.getInt(message5) != 0) { Log.i(TAG, "VOICE_DEFAULT_SPEED SKIP outgoing"); return result5; }
                    Object native5 = i5.get(self5);
                    Object current5 = g5.get(self5);
                    long wanted5 = ((Number) id5.invoke(message5)).longValue();
                    if (native5 == null || current5 == null || wanted5 <= 0 || m5.getLong(self5) != wanted5 || ((Number) id5.invoke(current5)).longValue() != wanted5) {
                        Log.i(TAG, "VOICE_DEFAULT_SPEED SKIP current message mismatch"); return result5;
                    }
                    boolean active5 = Boolean.TRUE.equals(playing5.invoke(native5));
                    if (!active5) { Log.i(TAG, "VOICE_DEFAULT_SPEED SKIP not playing"); return result5; }
                    if (Boolean.TRUE.equals(speed5.invoke(native5, 2.0f))) {
                        p5.setFloat(self5, 2.0f);
                        Log.i(TAG, "VOICE_DEFAULT_SPEED APPLIED rate=2.0");
                    } else Log.i(TAG, "VOICE_DEFAULT_SPEED REJECTED native callback");
                } catch (Throwable t5) { Log.i(TAG, "VOICE_DEFAULT_SPEED ERROR " + t5.getClass().getSimpleName()); }
                return result5;
            });
            diagnosticLog(Log.INFO,TAG, "VOICE_DEFAULT_SPEED INSTALL OK");
        } catch (Throwable t5) { diagnosticLog(Log.INFO,TAG, "VOICE_DEFAULT_SPEED INSTALL " + t5.getClass().getSimpleName() + " " + t5.getMessage()); }
    }

    /** Chat-gallery speed: wait for the actual current player, not just the UI callback. */
    private void installDefaultVideoSpeed(ClassLoader loader, WeChatCompatibility.Adapter hostAdapter) {
        PlaybackCompatibility mapping = PlaybackCompatibility.forAdapter(hostAdapter);
        if (mapping == null) return;
        try {
            Class<?> seek = Class.forName("com.tencent.mm.pluginsdk.ui.tools.RedesignVideoPlayerSeekBarWithSeekbarAnimation", false, loader);
            Class<?> callback = Class.forName(mapping.videoCallback, false, loader);
            Class<?> gallery = Class.forName(mapping.videoGallery, false, loader);
            Class<?> adapter = Class.forName(mapping.videoAdapter, false, loader);
            Class<?> page = Class.forName(mapping.videoPage, false, loader);
            Class<?> player = Class.forName(mapping.videoPlayer, false, loader);
            Method setter = seek.getDeclaredMethod("setSpeedRatio", float.class);
            Method apply = callback.getDeclaredMethod("a", float.class);
            Method currentPage = adapter.getDeclaredMethod("u");
            Method initialized = player.getMethod("isInitialized");
            Method playing = player.getMethod("isPlaying");
            Method rate = player.getMethod("getVideoSpeedRatio");
            apply.setAccessible(true);
            currentPage.setAccessible(true);
            java.lang.reflect.Field callbackField = voice5Field(seek, "R");
            java.lang.reflect.Field uiRate = voice5Field(seek, "Q");
            java.lang.reflect.Field callbackGallery = voice5Field(callback, "d");
            java.lang.reflect.Field callbackBar = voice5Field(callback, "e");
            java.lang.reflect.Field galleryAdapter = voice5Field(gallery, "d");
            java.lang.reflect.Field pagePlayer = voice5Field(page, "p");
            if ((hostAdapter == WeChatCompatibility.Adapter.PLAY_8080 || hostAdapter == WeChatCompatibility.Adapter.CN_8080) &&
                    (setter.getReturnType() != void.class || apply.getReturnType() != void.class
                    || currentPage.getReturnType() != page || initialized.getReturnType() != boolean.class
                    || playing.getReturnType() != boolean.class || rate.getReturnType() != float.class
                    || !callbackField.getType().isAssignableFrom(callback) || uiRate.getType() != float.class
                    || callbackGallery.getType() != gallery || !callbackBar.getType().isAssignableFrom(seek)
                    || galleryAdapter.getType() != adapter)) {
                diagnosticLog(Log.WARN,TAG, "VIDEO_DEFAULT_SPEED INSTALL signature_mismatch"); return;
            }
            if (hostAdapter == WeChatCompatibility.Adapter.CN_8080) {
                Class<?> galleryUi = Class.forName("com.tencent.mm.ui.chatting.gallery.ImageGalleryUI", false, loader);
                Class<?> message = Class.forName(mapping.message, false, loader);
                Method initMethod = galleryUi.getDeclaredMethod(mapping.videoInit,int.class,message,boolean.class);
                if (initMethod.getReturnType() != void.class || !player.isInterface()
                        || player.getMethod("setVideoSpeedRatio",float.class).getReturnType()!=void.class) {
                    diagnosticLog(Log.WARN,TAG,"VIDEO_DEFAULT_SPEED INSTALL cn_signature_mismatch"); return;
                }
            }
            android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());

            // Main-thread only. One pending request for the selected page; no global player hooks.
            class Request {
                final java.lang.ref.WeakReference<View> bar;
                final long deadline = SystemClock.uptimeMillis() + 15000L;
                boolean attached;
                boolean applied;
                int attempts;
                Object previousPlayer;
                Object previousCallback;
                long readySince;
                Request(View view) { bar = new java.lang.ref.WeakReference<>(view); }
            }
            class State {
                Request pending;
                boolean applying;
                void cancel() { pending = null; }
                void schedule(View view) {
                    Request request = new Request(view);
                    pending = request;
                    handler.postDelayed(() -> tick(request), 350L);
                }
                void retry(Request request) {
                    if (pending != request) return;
                    if (SystemClock.uptimeMillis() >= request.deadline) {
                        cancel();
                        Log.i(TAG, "VIDEO_DEFAULT_SPEED TIMEOUT player not ready or rate not confirmed");
                        return;
                    }
                    handler.postDelayed(() -> tick(request), 250L);
                }
                void tick(Request request) {
                    if (pending != request) return;
                    View view = request.bar.get();
                    if (view == null) { cancel(); return; }
                    if (!view.isAttachedToWindow()) {
                        if (request.attached) cancel(); else retry(request);
                        return;
                    }
                    request.attached = true;
                    if (view.getWindowVisibility() != View.VISIBLE) { cancel(); return; }
                    try {
                        Object target = callbackField.get(view);
                        if (!callback.isInstance(target) || callbackBar.get(target) != view) { retry(request); return; }
                        Object owner = callbackGallery.get(target);
                        Object pages = owner == null ? null : galleryAdapter.get(owner);
                        Object selected = adapter.isInstance(pages) ? currentPage.invoke(pages) : null;
                        Object nativePlayer = page.isInstance(selected) ? pagePlayer.get(selected) : null;
                        if (!player.isInstance(nativePlayer)
                                || !Boolean.TRUE.equals(initialized.invoke(nativePlayer))
                                || !Boolean.TRUE.equals(playing.invoke(nativePlayer))) {
                            request.readySince = 0;
                            retry(request);
                            return;
                        }
                        // A newly selected or replaced player must be stable for one polling interval.
                        if (request.previousPlayer != nativePlayer || request.previousCallback != target) {
                            request.previousPlayer = nativePlayer;
                            request.previousCallback = target;
                            request.readySince = SystemClock.uptimeMillis();
                            request.applied = false;
                            request.attempts = 0;
                            retry(request);
                            return;
                        }
                        if (request.readySince == 0) {
                            request.readySince = SystemClock.uptimeMillis();
                            retry(request);
                            return;
                        }
                        float actual = ((Number) rate.invoke(nativePlayer)).floatValue();
                        if (request.applied && Math.abs(actual - 2.0f) < 0.01f
                                && Math.abs(uiRate.getFloat(view) - 2.0f) < 0.01f) {
                            cancel();
                            Log.i(TAG, "VIDEO_DEFAULT_SPEED CONFIRMED rate=2.0");
                            return;
                        }
                        if (request.attempts >= 3) {
                            cancel();
                            Log.i(TAG, "VIDEO_DEFAULT_SPEED NOT_CONFIRMED");
                            return;
                        }
                        // The native callback updates the player and the speed label together.
                        request.attempts++;
                        applying = true;
                        try { apply.invoke(target, 2.0f); }
                        finally { applying = false; }
                        request.applied = true;
                        Log.i(TAG, "VIDEO_DEFAULT_SPEED APPLIED attempt=" + request.attempts);
                        retry(request);
                    } catch (Throwable t) {
                        applying = false;
                        cancel();
                        Log.i(TAG, "VIDEO_DEFAULT_SPEED ERROR " + t.getClass().getSimpleName());
                    }
                }
            }
            State state = new State();
            // Cancel before native manual speed changes, even if the first auto request is still waiting.
            hook(apply).intercept(chain -> {
                if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper() && !state.applying) {
                    try {
                        Request r = state.pending;
                        if (r != null && callbackBar.get(chain.getThisObject()) == r.bar.get()) state.cancel();
                    } catch (Throwable ignored) { }
                }
                return chain.proceed();
            });
            hook(setter).intercept(chain -> {
                Object self = chain.getThisObject();
                float requested = ((Number) chain.getArg(0)).floatValue();
                boolean init = false;
                if (requested == 1.0f && !state.applying) {
                    for (StackTraceElement frame : Thread.currentThread().getStackTrace()) {
                        if (frame.getClassName().equals("com.tencent.mm.ui.chatting.gallery.ImageGalleryUI")
                                && frame.getMethodName().equals(mapping.videoInit)) { init = true; break; }
                    }
                }
                Object result = chain.proceed();
                if (init && self instanceof View && android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
                    state.schedule((View) self);
                }
                return result;
            });
            diagnosticLog(Log.INFO,TAG, "VIDEO_DEFAULT_SPEED INSTALL OK");
        } catch (Throwable t) { diagnosticLog(Log.INFO,TAG, "VIDEO_DEFAULT_SPEED INSTALL " + t.getClass().getSimpleName() + " " + t.getMessage()); }
    }

    /** Capture WeChat's already-open database handle; do not open WCDB ourselves. */
    private void installSharedDatabaseCapture(ClassLoader loader, boolean readAll, boolean revokeNotice, boolean exportProbe, boolean priorityStore) {
        try {
            Class<?> wcdb = Class.forName("com.tencent.wcdb.database.SQLiteDatabase", false, loader);
            int installed = 0;
            for (Method m : wcdb.getDeclaredMethods()) {
                String name = m.getName();
                if (!(name.equals("query") || name.startsWith("rawQuery") || name.equals("update")
                        || name.equals("updateWithOnConflict") || name.equals("execSQL")
                        || ((priorityStore || (readAll && ReadAllAction.usesCandidatePreflight())) && (name.equals("insert") || name.equals("insertWithOnConflict")
                        || (readAll && ReadAllAction.usesCandidatePreflight() && name.equals("insertOrThrow")) || name.equals("replace") || name.equals("replaceOrThrow") || name.equals("delete"))))) continue;
                if (java.lang.reflect.Modifier.isStatic(m.getModifiers())) continue;
                final boolean queryMethod = name.equals("query") || name.startsWith("rawQuery");
                if (!readAll && !revokeNotice && !priorityStore && !queryMethod) continue;
                boolean hasString = false;
                for (Class<?> type : m.getParameterTypes()) if (type == String.class) { hasString = true; break; }
                if (!hasString) continue;
                int argc = m.getParameterCount();
                try {
                    hook(m).intercept(chain -> {
                        Object result = chain.proceed();
                        try {
                            if (PriorityChatReminder.isOwnQuery()) return result;
                            if (priorityStore && queryMethod) PriorityChatStore.capture(chain.getThisObject());
                            if (exportProbe && queryMethod) ChatExportHook.capture(chain.getThisObject());
                            if (priorityStore && !queryMethod) {
                                for (int i=0;i<argc;i++) {
                                    Object arg=chain.getArg(i);
                                    if (arg instanceof String && ((String)arg).toLowerCase(java.util.Locale.ROOT).contains("rconversation")) {
                                        PriorityChatStore.capture(chain.getThisObject());
                                        PriorityChatReminder.signal(); break;
                                    }
                                }
                            }
                            if ((!readAll && !revokeNotice) || (!queryMethod && !name.equals("update") && !name.equals("updateWithOnConflict") && !name.equals("execSQL"))) return result;
                            Object[] args = new Object[argc];
                            for (int i=0; i<argc; i++) args[i] = chain.getArg(i);
                            if (readAll) {
                                for (Object arg : args) {
                                    if (arg instanceof String && ((String)arg).toLowerCase(java.util.Locale.ROOT).contains("rconversation")) {
                                        ReadAllAction.captureDb(chain.getThisObject());
                                        break;
                                    }
                                }
                            }
                            if (revokeNotice) AntiRevokeNativeNotice.captureDatabase(chain.getThisObject(), args);
                        } catch (Throwable ignored) { /* Never affect the host's DB call. */ }
                        return result;
                    });
                    installed++;
                } catch (Throwable t) { Log.w(TAG, "DB_CAPTURE_HOOK_SKIPPED " + name); }
            }
            Log.i(TAG, "DB_CAPTURE_HOOKS_INSTALLED count=" + installed);
        } catch (Throwable t) { Log.w(TAG, "DB_CAPTURE_UNAVAILABLE " + t.getClass().getSimpleName()); }
    }

    /** Exact 3202 candidate, do not run any of the other legacy business hooks. */
    private boolean installVersionedReadAll(ClassLoader loader, WeChatCompatibility.Adapter adapter) {
        ReadAllCompatibility mapping=ReadAllCompatibility.forAdapter(adapter);
        if (mapping==null || !WeChatCompatibility.allowsVersionedBusiness(adapter, WeChatCompatibility.BusinessFeature.READ_ALL)) return false;
        try {
            Class<?> owner=Class.forName(mapping.storageClass,false,loader);
            Class<?> conv=Class.forName(mapping.conversationClass,false,loader);
            Class<?> wcdb=Class.forName("com.tencent.wcdb.database.SQLiteDatabase",false,loader);
            Method mark=owner.getDeclaredMethod(mapping.markMethod,String.class);
            Method capture=owner.getDeclaredMethod(mapping.captureMethod,conv,String.class,boolean.class,boolean.class);
            if (mark.getReturnType()!=boolean.class || capture.getReturnType()!=int.class
                    || java.lang.reflect.Modifier.isStatic(mark.getModifiers())
                    || java.lang.reflect.Modifier.isStatic(capture.getModifiers())
                    || !candidateClass(loader,mapping.recyclerView,ViewGroup.class)) return false;
            boolean hasRaw=false;
            for (Method m:wcdb.getDeclaredMethods()) if (m.getName().equals("rawQuery")) hasRaw=true;
            if (!hasRaw) return false;
            NativeReadAll.configure(mapping);
            ReadAllAction.configure(mapping);
            int installed=0;
            for (Method m:new Method[]{mark,capture}) {
                try {
                    hook(m).intercept(chain -> {
                        try {
                            NativeReadAll.captureStorage(chain.getThisObject());
                        }
                        catch (Throwable ignored) { }
                        return chain.proceed();
                    });
                    installed++;
                } catch (Throwable t) { Log.w(TAG,"READ_ALL_NATIVE_CAPTURE_SKIPPED kind="+t.getClass().getSimpleName()); }
            }
            Log.i(TAG,"READ_ALL_NATIVE_STORAGE_HOOKS count="+installed+" versionCode="+adapter.versionCode+" class="+mapping.storageClass);
            if (installed==0) return false;
            return true;
        } catch (Throwable t) {
            Log.w(TAG,"READ_ALL_NATIVE_STORAGE_UNAVAILABLE "+t.getClass().getSimpleName());
            return false;
        }
    }

    /** Retain the verified original WeChat storage.l4#b0 object for one-tap mark-read. */
    private void installReadAllNativeStorageHooks(ClassLoader loader) {
        try {
            Class<?> cl = Class.forName("com.tencent.mm.storage.l4", false, loader);
            int installed = 0;
            for (Method m : cl.getDeclaredMethods()) {
                if (!m.getName().equals("b0") && !m.getName().equals("Y")) continue;
                if (java.lang.reflect.Modifier.isStatic(m.getModifiers())) continue;
                try {
                    hook(m).intercept(chain -> {
                        try { NativeReadAll.captureStorage(chain.getThisObject()); }
                        catch (Throwable ignored) { }
                        return chain.proceed();
                    });
                    installed++;
                } catch (Throwable ignored) { }
            }
            Log.i(TAG, "READ_ALL_NATIVE_STORAGE_HOOKS count=" + installed);
        } catch (Throwable t) { Log.w(TAG, "READ_ALL_NATIVE_STORAGE_UNAVAILABLE " + t.getClass().getSimpleName()); }
    }

    /** One set of startActivity hooks shared by the original and count features. */
    private void installGalleryStartHooks(boolean originalEnabled, boolean galleryLimitEnabled) {
        hookStartMethod("startActivity", new Class<?>[]{Intent.class}, originalEnabled, galleryLimitEnabled);
        hookStartMethod("startActivity", new Class<?>[]{Intent.class, Bundle.class}, originalEnabled, galleryLimitEnabled);
        hookStartMethod("startActivityForResult", new Class<?>[]{Intent.class, int.class}, originalEnabled, galleryLimitEnabled);
        hookStartMethod("startActivityForResult", new Class<?>[]{Intent.class, int.class, Bundle.class}, originalEnabled, galleryLimitEnabled);
    }

    private void hookStartMethod(String methodName, Class<?>[] argumentTypes,
                                 boolean originalEnabled, boolean galleryLimitEnabled) {
        try {
            Method method = Activity.class.getDeclaredMethod(methodName, argumentTypes);
            hook(method).intercept(chain -> {
                try {
                    Object receiver = chain.getThisObject();
                    Object firstArg = chain.getArg(0);
                    if (receiver instanceof Activity && firstArg instanceof Intent) {
                        if (originalEnabled) OriginalImageHook.patchOutgoing((Activity) receiver, (Intent) firstArg);
                        if (galleryLimitEnabled) GalleryLimitHook.patchOutgoing((Activity) receiver, (Intent) firstArg);
                    }
                } catch (Throwable t) {
                    Log.w(TAG, "ORIGINAL_INTENT_HOOK_ERROR type=" + t.getClass().getSimpleName());
                }
                return chain.proceed();
            });
            Log.i(TAG, "GALLERY_START_HOOK_OK " + methodName + " args=" + argumentTypes.length);
        } catch (Throwable t) {
            Log.w(TAG, "GALLERY_START_HOOK_FAILED " + methodName + " args=" + argumentTypes.length, t);
        }
    }

    /** The gallery reads its Intent during onCreate; patch before that happens. */
    private void installGalleryCreationHooks() {
        hookGalleryCreation(new Class<?>[]{Activity.class, Bundle.class});
        // On persistable activities, Android can use the three-argument overload.
        hookGalleryCreation(new Class<?>[]{Activity.class, Bundle.class, PersistableBundle.class});
    }

    private void hookGalleryCreation(Class<?>[] args) {
        try {
            Method method = Instrumentation.class.getDeclaredMethod("callActivityOnCreate", args);
            hook(method).intercept(chain -> {
                try {
                    Object target = chain.getArg(0);
                    if (target instanceof Activity) {
                        GalleryLimitHook.patchBeforeCreate((Activity) target);
                    }
                } catch (Throwable t) {
                    Log.w(TAG, "GALLERY_LIMIT_BEFORE_CREATE_FAILED type="
                            + t.getClass().getSimpleName());
                }
                return chain.proceed();
            });
            Log.i(TAG, "GALLERY_LIMIT_CREATE_HOOK_OK args=" + args.length);
        } catch (Throwable t) {
            Log.w(TAG, "GALLERY_LIMIT_CREATE_HOOK_FAILED args=" + args.length
                    + " type=" + t.getClass().getSimpleName());
        }
    }

    /**
     * A draw barrier rather than a timer-driven "hide after showing" strategy.
     * OnPreDraw runs after ListView binding/layout but before any pixels reach
     * the display. Each pass collapses every enabled Me row, then cancels the
     * current frame so Android can measure the resulting 1px rows. Inactive
     * tabs are left alone; the observer stays attached to LauncherUI for its
     * lifetime so subsequent visits also have no first-frame flash.
     */
    private void observe(Activity activity) {
        View decor = activity.getWindow() == null ? null : activity.getWindow().getDecorView();
        if (!(decor instanceof ViewGroup) || !observed.add(decor)) return;
        ViewGroup root = (ViewGroup) decor;
        final boolean[] pendingScan = {true};
        final View[] mePage = {null};
        final int[] unresolvedFrames = {0};
        final int[] hiddenCount = {0};
        final boolean[] logged = {false};
        Log.i(TAG, "MENU_PREDRAW_GUARD status=attached activity=" + activity.getClass().getSimpleName());

        ViewTreeObserver.OnGlobalLayoutListener layoutListener = () -> pendingScan[0] = true;
        ViewTreeObserver.OnPreDrawListener drawGuard = () -> {
            if (!root.isAttachedToWindow()) return true;
            // The Me page can be inflated lazily, after the Activity resumes.
            // Refresh this cached marker on every layout while it is missing.
            if (pendingScan[0] && (mePage[0] == null || !mePage[0].isAttachedToWindow()))
                mePage[0] = findMePage(root, new int[]{SCAN_BUDGET});
            if (!pendingScan[0] && (mePage[0] == null || !mePage[0].isShown())) return true;
            pendingScan[0] = false;
            try {
                ScanBatch batch = hideAllMeRows(root, enabledFeatures);
                if (batch.hidden > 0) {
                    hiddenCount[0] += batch.hidden;
                    if (!logged[0]) {
                        Log.i(TAG, "MENU_PREDRAW_GUARD status=before_first_draw_hidden count=" + hiddenCount[0]);
                        logged[0] = true;
                    }
                    unresolvedFrames[0] = 0;
                    pendingScan[0] = true;
                    return false; // Never draw intermediate, partially collapsed rows.
                }
                if (batch.unresolved) {
                    // An entry exists but WeChat has not produced a safe, single
                    // adapter row yet. Give its layout a few chances to settle;
                    // do not permanently freeze LauncherUI on a new WeChat build.
                    if (++unresolvedFrames[0] <= 4) {
                        root.postInvalidateOnAnimation();
                        pendingScan[0] = true;
                        return false;
                    }
                    if (unresolvedFrames[0] == 5)
                        Log.w(TAG, "MENU_PREDRAW_GUARD status=unresolved_row fail_safe=allow_frame");
                } else {
                    unresolvedFrames[0] = 0;
                }
            } catch (Throwable t) {
                Log.w(TAG, "MENU_PREDRAW_GUARD status=scan_exception kind=" + t.getClass().getSimpleName());
            }
            return true;
        };
        ViewTreeObserver tree = root.getViewTreeObserver();
        tree.addOnGlobalLayoutListener(layoutListener);
        tree.addOnPreDrawListener(drawGuard);

        // A low-frequency safety net only requests a future pre-draw pass. It
        // never hides rows after the display has already rendered them.
        Runnable periodic = new Runnable() {
            @Override public void run() {
                if (!root.isAttachedToWindow() || activity.isDestroyed()) {
                    ViewTreeObserver current = root.getViewTreeObserver();
                    if (current.isAlive()) {
                        current.removeOnGlobalLayoutListener(layoutListener);
                        current.removeOnPreDrawListener(drawGuard);
                    }
                    observed.remove(root);
                    return;
                }
                pendingScan[0] = true;
                if (mePage[0] != null && mePage[0].isShown()) root.postInvalidateOnAnimation();
                root.postDelayed(this, POLL_MS);
            }
        };
        root.postDelayed(periodic, 500);
    }

    private static final class ScanBatch {
        int hidden;
        boolean unresolved;
    }

    private static ScanBatch hideAllMeRows(ViewGroup root, boolean[] enabled) {
        restoreReusedRows(enabled);
        ScanBatch batch = new ScanBatch();
        // Four independently configurable entries: do not hide only the first
        // row and wait for a 300ms timer before hiding the next one.
        for (int pass = 0; pass < HideSettings.KEYS.length; pass++) {
            ScanResult result = scanAndHide(root, enabled);
            if (!result.hidden) {
                batch.unresolved = result.found;
                break;
            }
            batch.hidden++;
        }
        return batch;
    }

    private static View findMePage(View node, int[] budget) {
        if (node == null || --budget[0] < 0) return null;
        if ("com.tencent.mm.ui.ProfileDispatchTouchEventLayout".equals(node.getClass().getName()))
            return node;
        if (node instanceof ViewGroup) {
            ViewGroup parent = (ViewGroup) node;
            for (int i = 0; i < parent.getChildCount() && budget[0] > 0; i++) {
                View found = findMePage(parent.getChildAt(i), budget);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static final class ScanResult {
        final boolean found, hidden;
        final String label;
        final TextView labelView;
        final View target;
        ScanResult(boolean found, boolean hidden, String label, TextView labelView, View target) {
            this.found = found;
            this.hidden = hidden;
            this.label = label;
            this.labelView = labelView;
            this.target = target;
        }
    }

    private static ScanResult scanAndHide(ViewGroup root, boolean[] enabled) {
        int[] budget = {SCAN_BUDGET};
        TextView label = findLabel(root, budget, enabled);
        if (label == null || !label.isShown())
            return new ScanResult(false, false, "", label, null);
        int feature = resolveFeature(label);
        if (feature < 0 || !enabled[feature]) return new ScanResult(false, false, "", label, null);

        View row = chooseRow(label, root);
        if (row == null) return new ScanResult(true, false, label.getText().toString(), label, null);
        if (row.getVisibility() == View.GONE)
            return new ScanResult(true, false, label.getText().toString(), label, row);

        // The direct parent in this build is PullDownListView (a ListView).
        // ListView measures each adapter item separately and may keep its slot
        // even when the child view is GONE. A 1px EXACT-height INVISIBLE row
        // is a minimal, reversible workaround; no adapter/data changes.
        ViewParent parent = row.getParent();
        if (parent instanceof ListView) {
            ListView list = (ListView) parent;
            ViewGroup.LayoutParams lp = row.getLayoutParams();
            if (lp == null) {
                Log.w(TAG, "MENU_COLLAPSE_SKIPPED no layout params");
                return new ScanResult(true, false, label.getText().toString(), label, row);
            }
            if (!collapsedRows.containsKey(row)) {
                collapsedRows.put(row, new OriginalRowState(row, lp, feature));
            }

            row.setMinimumHeight(0);
            lp.height = COLLAPSED_HEIGHT_PX; // NOT 0: ListView treats <=0 as UNSPECIFIED
            row.setVisibility(View.INVISIBLE); // unclickable, but measured as 1px
            row.setLayoutParams(lp);
            list.requestLayout();
            list.invalidate();
        } else {
            // Fall back to the already-tested 2.5 behavior outside a ListView.
            row.setVisibility(View.GONE);
            if (parent instanceof View) ((View) parent).requestLayout();
            Log.i(TAG, "MENU_FALLBACK_GONE parent="
                    + (parent == null ? "null" : parent.getClass().getName()));
        }
        return new ScanResult(true, true, label.getText().toString(), label, row);
    }

    /**
     * Recycler safety: a collapsed list child may be reused for another item.
     * Inspect only the label in that same row; do not log other user content.
     * Restore a view's original height and visibility as soon as it no longer
     * contains the card label. This avoids a recycled row hiding another menu.
     */
    private static void restoreReusedRows(boolean[] enabled) {
        Iterator<Map.Entry<View, OriginalRowState>> it = collapsedRows.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<View, OriginalRowState> entry = it.next();
            View row = entry.getKey();
            if (row == null) { it.remove(); continue; }
            if (!row.isAttachedToWindow()) continue;
            OriginalRowState original = entry.getValue();
            if (enabled[original.featureIndex]
                    && containsLabelForFeature(row, new int[]{1200}, original.featureIndex)) continue;
            ViewGroup.LayoutParams lp = row.getLayoutParams();
            if (lp != null) { lp.height = original.layoutHeight; row.setLayoutParams(lp); }
            row.setMinimumHeight(original.minimumHeight);
            row.setVisibility(original.visibility);
            it.remove();
            Log.i(TAG, "MENU_ROW_RESTORED reused view");
        }
    }

    private static boolean containsLabelForFeature(View node, int[] budget, int featureIndex) {
        if (node == null || --budget[0] <= 0) return false;
        if (node instanceof TextView) {
            CharSequence text = ((TextView) node).getText();
            if (text != null && resolveFeature((TextView) node) == featureIndex) return true;
        }
        if (node instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) node;
            for (int i = 0; i < group.getChildCount() && budget[0] > 0; i++) {
                if (containsLabelForFeature(group.getChildAt(i), budget, featureIndex)) return true;
            }
        }
        return false;
    }

    /**
     * Choose only the outer menu item, not a text-only child.
     *
     * The preceding version picked the highest-scoring ancestor, including a
     * narrow text wrapper. That hid the title but left an empty clickable item.
     * This implementation deliberately fails closed if it cannot identify a
     * wide, single-item container. It uses no obfuscated WeChat class names.
     */
    private static View chooseRow(TextView label, ViewGroup root) {
        // In the verified WeChat 8.0.79 layout each entry is a direct ListView
        // child. This boundary exists before all dimensions are measurable;
        // preferring it is essential for hiding on the *first* pre-draw.
        for (View item = label; item != null && item != root;) {
            ViewParent parent = item.getParent();
            if (parent instanceof ListView) {
                if (!containsOtherMeMenuLabel(item, label, new int[]{1600})) return item;
                break; // Never collapse a row containing multiple Me entries.
            }
            item = parent instanceof View ? (View) parent : null;
        }
        float density = root.getResources().getDisplayMetrics().density;
        int minHeight = Math.max(1, (int) (34 * density));
        int maxHeight = Math.max(minHeight, (int) (180 * density));
        int rootWidth = Math.max(1, root.getWidth());
        int labelHeight = Math.max(1, label.getHeight());
        View best = null;
        int bestDepth = -1;
        int bestWidth = -1;

        View node = label;
        for (int depth = 0; depth < 28 && node != null && node != root; depth++) {
            if (node instanceof ViewGroup && node != label && node.isShown()) {
                int width = node.getWidth();
                int height = node.getHeight();
                // An entire WeChat menu item is typically almost full width;
                // never hide a narrow child wrapper around just the text.
                boolean wide = (long) width * 100 >= (long) rootWidth * 72;
                boolean plausibleHeight = height >= Math.max(minHeight, labelHeight)
                        && height <= maxHeight;
                // Do not remove a parent holding 收藏、朋友圈、作品、表情, etc.
                boolean singleItem = !containsOtherMeMenuLabel(node, label, new int[]{1600});
                if (wide && plausibleHeight && singleItem) {
                    // Pick the outermost plausible container so its icon, title,
                    // trailing arrow, click target and allocated height disappear.
                    // At equal depths use the widest container.
                    if (depth > bestDepth || (depth == bestDepth && width > bestWidth)) {
                        best = node;
                        bestDepth = depth;
                        bestWidth = width;
                    }
                }
            }
            ViewParent parent = node.getParent();
            node = parent instanceof View ? (View) parent : null;
        }
        return best;
    }

    /** Only inspect labels of the Me tab; no contact, conversation or chat text logging. */
    private static boolean containsOtherMeMenuLabel(View node, TextView target, int[] budget) {
        if (node == null || --budget[0] <= 0) return false;
        if (node instanceof TextView && node != target) {
            CharSequence cs = ((TextView) node).getText();
            if (cs != null && isOtherMeMenuTitle(cs.toString().trim())) return true;
        }
        if (node instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) node;
            for (int i = 0; i < g.getChildCount(); i++) {
                if (containsOtherMeMenuLabel(g.getChildAt(i), target, budget)) return true;
            }
        }
        return false;
    }

    private static boolean isOtherMeMenuTitle(String s) {
        return "服务".equals(s) || "收藏".equals(s) || "朋友圈".equals(s)
                || "作品".equals(s) || "表情".equals(s) || "设置".equals(s)
                || "支付".equals(s) || "视频号".equals(s)
                || "小店与卡包".equals(s) || "卡包".equals(s) || "卡券".equals(s)
                || "Favorites".equalsIgnoreCase(s) || "Settings".equalsIgnoreCase(s);
    }

    /**
     * Restrict every setting to the Me tab.  The same text "朋友圈" appears
     * in Discover, but this module intentionally never operates on that page.
     * ProfileDispatchTouchEventLayout was confirmed in the device's view trace.
     * If this marker changes in a later WeChat build, fail closed.
     */
    private static int resolveFeature(TextView label) {
        if (label == null || !hasMePageAncestor(label)) return -1;
        CharSequence value = label.getText();
        if (value == null) return -1;
        return HideSettings.featureForLabel(value.toString().trim());
    }

    private static boolean hasMePageAncestor(View view) {
        View current = view;
        for (int i = 0; i < 35 && current != null; i++) {
            if ("com.tencent.mm.ui.ProfileDispatchTouchEventLayout"
                    .equals(current.getClass().getName())) return true;
            ViewParent p = current.getParent();
            current = p instanceof View ? (View) p : null;
        }
        return false;
    }

    private static TextView findLabel(View node, int[] budget, boolean[] enabled) {
        if (node == null || --budget[0] < 0 || !node.isShown()) return null;
        if (node instanceof TextView) {
            CharSequence text = ((TextView) node).getText();
            if (text != null) {
                int index = resolveFeature((TextView) node);
                if (index >= 0 && enabled[index]) return (TextView) node;
            }
        }
        if (node instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) node;
            for (int i = 0; i < group.getChildCount() && budget[0] > 0; i++) {
                TextView found = findLabel(group.getChildAt(i), budget, enabled);
                if (found != null) return found;
            }
        }
        return null;
    }

    /** Phase 3.9.46: patch only new outgoing voice metadata at native VoiceStorage commits. */
    private static boolean validateVoiceDuration(ClassLoader loader, VoiceCompatibility v) {
        try {
            Class<?> record=Class.forName(v.record,false,loader);
            Class<?> storage=Class.forName(v.storage,false,loader);
            Class<?> logic=Class.forName(v.logic,false,loader);
            java.lang.reflect.Field length=record.getDeclaredField("l");
            if(length.getType()!=int.class || java.lang.reflect.Modifier.isStatic(length.getModifiers()))throw new IllegalStateException("duration field");
            if(storage.getDeclaredMethod(v.insert,record).getReturnType()!=boolean.class ||
               storage.getDeclaredMethod(v.update,String.class,record).getReturnType()!=boolean.class ||
               logic.getDeclaredMethod("x",record).getReturnType()!=boolean.class)throw new IllegalStateException("duration signature");
            Log.i(TAG,"VOICE_DURATION_PREFLIGHT status=ok versionCode="+v.versionCode);return true;
        }catch(Throwable t){Log.w(TAG,"VOICE_DURATION_PREFLIGHT status=failed kind="+t.getClass().getSimpleName());return false;}
    }
    private static boolean validateVoiceForward(ClassLoader loader, VoiceCompatibility v) {
        try {
            Class<?> msg=Class.forName(v.message,false,loader);
            Class<?> record=Class.forName(v.record,false,loader);
            Class<?> logic=Class.forName(v.logic,false,loader);
            Class<?> ctrl=Class.forName(v.controller,false,loader);
            Class<?> recorder=Class.forName(v.recorder,false,loader);
            Class<?> state=Class.forName(v.state,false,loader);
            Class<?> upload=Class.forName(v.upload,false,loader);
            Class<?> cb=Class.forName(v.callback,false,loader);
            Class<?> continuation=Class.forName("kotlin.coroutines.Continuation",false,loader);
            Class<?> player=Class.forName("com.tencent.mm.modelbase.d1",false,loader);
            Class<?> auto=Class.forName("com.tencent.mm.ui.chatting.x0",false,loader);
            ctrl.getDeclaredConstructor(android.content.Context.class,boolean.class);
            state.getDeclaredConstructor(String.class,String.class);
            if(ctrl.getDeclaredMethod("e",String.class,msg,String.class).getReturnType()!=boolean.class ||
               ctrl.getDeclaredMethod("stop").getReturnType()!=boolean.class ||
               ctrl.getDeclaredMethod("g").getReturnType()!=void.class ||
               recorder.getDeclaredMethod("startRecord",String.class).getReturnType()!=boolean.class ||
               upload.getDeclaredMethod(v.uploadMethod,cb,continuation).getReturnType()!=Object.class ||
               upload.getDeclaredField("i").getType()!=state ||
               state.getDeclaredField("a").getType()!=String.class || state.getDeclaredField("b").getType()!=String.class ||
               record.getDeclaredField("b").getType()!=String.class || record.getDeclaredField("c").getType()!=String.class || record.getDeclaredField("x").getType()!=String.class ||
               logic.getDeclaredMethod("k",String.class).getReturnType()!=record ||
               auto.getDeclaredMethod("H",msg,boolean.class).getReturnType()!=void.class ||
               auto.getDeclaredField("i").getType()!=player ||
               player.getMethod(v.playbackPath,String.class,boolean.class,boolean.class,int.class).getReturnType()!=boolean.class)
               throw new IllegalStateException("voice signature mismatch");
            if(!candidateClass(loader,"com.tencent.mm.ui.transmit.SelectConversationUI",Activity.class) ||
               !candidateClass(loader,v.popupRoot(),View.class))throw new IllegalStateException("voice UI missing");
            Log.i(TAG,"VOICE_FORWARD_PREFLIGHT status=ok versionCode="+v.versionCode);return true;
        }catch(Throwable t){Log.w(TAG,"VOICE_FORWARD_PREFLIGHT status=failed kind="+t.getClass().getSimpleName());return false;}
    }

    private volatile boolean candidateDurationReady;

    private boolean installVoiceDurationSpoofHooks(ClassLoader loader, int seconds) {
        if (loader == null || (seconds != 0 && !VoiceDurationSpoofSettings.valid(seconds))) return false;
        int installed=0;
        final boolean candidateBuild=VoiceCompatibility.current().versionCode!=3183;
        if(candidateBuild)candidateDurationReady=false;
        try {
            Class<?> record = Class.forName(VoiceCompatibility.current().record,false,loader);
            for (String[] spec : new String[][] {
                    {VoiceCompatibility.current().storage,VoiceCompatibility.current().insert}, {VoiceCompatibility.current().storage,VoiceCompatibility.current().update}, {VoiceCompatibility.current().logic,"x"}}) {
                final String ownerName=spec[0], methodName=spec[1];
                try {
                    Class<?> owner=Class.forName(ownerName,false,loader);
                    Method method;
                    if (VoiceCompatibility.current().update.equals(methodName))
                        method=owner.getDeclaredMethod(methodName,String.class,record);
                    else method=owner.getDeclaredMethod(methodName,record);
                    if (method.getReturnType()!=boolean.class || method.isSynthetic()
                            || method.isBridge() || java.lang.reflect.Modifier.isAbstract(method.getModifiers())) {
                        Log.w(TAG,"VOICE_DURATION_HOOK target="+ownerName+"#"+methodName+" status=signature_mismatch");
                        continue;
                    }
                    hook(method).intercept(chain -> {
                        try {
                            Object obj=chain.getArg(VoiceCompatibility.current().update.equals(methodName)?1:0);
                            if(!candidateBuild || candidateDurationReady) VoiceDurationSpoofHook.beforeStorageWrite(obj,seconds,ownerName+"#"+methodName);
                        } catch (Throwable t) {
                            Log.w(TAG,"VOICE_DURATION_WRITE_ERROR kind="+t.getClass().getSimpleName());
                        }
                        return chain.proceed(); // One original call, never suppressed.
                    });
                    installed++;
                    Log.i(TAG,"VOICE_DURATION_HOOK target="+ownerName+"#"+methodName+" status=ok seconds="+seconds);
                } catch (Throwable t) {
                    Log.w(TAG,"VOICE_DURATION_HOOK target="+ownerName+"#"+methodName
                            +" status=unavailable kind="+t.getClass().getSimpleName());
                }
            }
        } catch (Throwable t) { Log.w(TAG,"VOICE_DURATION_HOOK status=unavailable kind="+t.getClass().getSimpleName()); }
        if(candidateBuild)candidateDurationReady=installed==3;
        return installed==3;
    }

    /** 3.9.43: WeChat-native picker result + verified recorder controller lifecycle. */
    private void installVoiceNativeForwardHooks(ClassLoader loader) {
        try {
            Class<?> controller=Class.forName(VoiceCompatibility.current().controller,false,loader);
            int n=0;
            for(java.lang.reflect.Constructor<?> ctor:controller.getDeclaredConstructors()) {
                try {
                    hook(ctor).intercept(chain -> {
                        Object ret=chain.proceed();
                        VoiceRelayNativeForward.controllerConstructed(chain.getThisObject());
                        Log.i(TAG,"VOICE_NATIVE_CTOR status=observed runtime=true argc="+ctor.getParameterCount());
                        return ret;
                    });n++;
                }catch(Throwable t){Log.w(TAG,"VOICE_NATIVE_CTOR status=failed kind="+t.getClass().getSimpleName());}
            }
            Log.i(TAG,"VOICE_NATIVE_CTOR status=installed count="+n);
        }catch(Throwable t){Log.w(TAG,"VOICE_NATIVE_CTOR status=unavailable kind="+t.getClass().getSimpleName());}
        try {
            Method setResult=Activity.class.getDeclaredMethod("setResult",int.class,Intent.class);
            hook(setResult).intercept(chain -> {
                Object ret=chain.proceed();
                try {VoiceRelayNativeForward.activityResultSet((Activity)chain.getThisObject(),
                        (Integer)chain.getArg(0),(Intent)chain.getArg(1));}
                catch(Throwable t){Log.w(TAG,"VOICE_NATIVE_PICKER status=result_hook_exception");}
                return ret;
            });
            Log.i(TAG,"VOICE_NATIVE_PICKER_HOOK status=ok target=Activity.setResult");
        }catch(Throwable t){Log.w(TAG,"VOICE_NATIVE_PICKER_HOOK status=failed kind="+t.getClass().getSimpleName());}
        // Fallback for an Activity whose subclass delegates result delivery to
        // the standard Android implementation. The request code is unique.
        try {
            Method resultBase=Activity.class.getDeclaredMethod("onActivityResult",
                    int.class,int.class,Intent.class);
            hook(resultBase).intercept(chain -> {
                Object result=chain.proceed();
                try {VoiceRelayNativeForward.activityResultReceived((Activity)chain.getThisObject(),
                        (Integer)chain.getArg(0),(Integer)chain.getArg(1),(Intent)chain.getArg(2));}
                catch(Throwable ignored){}
                return result;
            });
            Log.i(TAG,"VOICE_NATIVE_PICKER_HOOK status=ok target=Activity.onActivityResult");
        }catch(Throwable t){Log.w(TAG,"VOICE_NATIVE_PICKER_HOOK status=base_result_unavailable");}
        // The original chat Activity may override onActivityResult. Hook the
        // actual class methods (plus base) so both modern and legacy dispatch work.
        for(String name:new String[]{"com.tencent.mm.ui.chatting.ChattingUI",
                "com.tencent.mm.ui.LauncherUI"}) {
            try {
                Class<?> c=Class.forName(name,false,loader);
                for(Method m:c.getDeclaredMethods()) {
                    if(!"onActivityResult".equals(m.getName()) || m.getParameterCount()!=3
                            || m.getParameterTypes()[0]!=int.class || m.getParameterTypes()[1]!=int.class
                            || m.getParameterTypes()[2]!=Intent.class)continue;
                    try {
                        hook(m).intercept(chain -> {
                            Object result=chain.proceed();
                            try {VoiceRelayNativeForward.activityResultReceived((Activity)chain.getThisObject(),
                                    (Integer)chain.getArg(0),(Integer)chain.getArg(1),(Intent)chain.getArg(2));}
                            catch(Throwable t){Log.w(TAG,"VOICE_NATIVE_PICKER status=result_callback_exception");}
                            return result;
                        });
                        Log.i(TAG,"VOICE_NATIVE_PICKER_HOOK status=ok target="+name+".onActivityResult");
                    }catch(Throwable ignored){}
                }
            }catch(Throwable ignored){}
        }
    }

    // WeChat 8.0.79 production voice flow: user selection, native picker,
    // genuine xm.y0 recording and a one-shot SILK replacement at nk0.x#E.
    private static long lastLongPress;
    private static final String VOICE_MENU_TAG = "zilin_voice_forward_demo";
    private final java.util.Set<String> audioPathsHooked = new java.util.HashSet<>();
    private final ThreadLocal<Object> playbackMessage = new ThreadLocal<>();

    private boolean installVoiceForwardHooks(ClassLoader loader) {
        boolean recording=installVoiceRecordingHooks(loader);
        boolean state=installVoiceStateHook(loader);
        boolean upload=installVoiceUploadHook(loader);
        if (VoiceCompatibility.current().versionCode!=3183 && !(recording && state && upload)) {
            Log.w(TAG,"VOICE_FORWARD_GATE status=blocked reason=critical_hook_missing"); return false;
        }
        installVoicePlaybackHooks(loader);
        installVoiceLongPress(new Class<?>[0]);
        installVoiceLongPress(new Class<?>[]{float.class, float.class});
        installVoicePopup("showAtLocation", new Class<?>[]{View.class, int.class, int.class, int.class});
        installVoicePopup("showAsDropDown", new Class<?>[]{View.class});
        installVoicePopup("showAsDropDown", new Class<?>[]{View.class, int.class, int.class});
        installVoicePopup("showAsDropDown", new Class<?>[]{View.class, int.class, int.class, int.class});
        Log.i(TAG, "VOICE_FORWARD_HOOKS_INSTALLED");
        return true;
    }

    private boolean installVoiceRecordingHooks(ClassLoader loader) {
        boolean recorderOk=false;
        try {
            Class<?> owner = Class.forName(VoiceCompatibility.current().recorder, false, loader);
            Method m = owner.getDeclaredMethod("startRecord", String.class);
            hook(m).intercept(chain -> {
                try { VoiceSourceFileBridgeProbe.recorderStart(chain.getArg(0)); }
                catch (Throwable ignored) { }
                return chain.proceed();
            });
            recorderOk=true;
            Log.i(TAG, "VOICE_RECORD_FILE_HOOK_OK");
        } catch (Throwable t) {
            Log.w(TAG, "VOICE_RECORD_FILE_HOOK_UNAVAILABLE " + t.getClass().getSimpleName());
        }
        // A native controller created by WeChat itself should be reused.
        try {
            Class<?> owner = Class.forName(VoiceCompatibility.current().controller, false, loader);
            Class<?> msg = Class.forName(VoiceCompatibility.current().message, false, loader);
            Method m = owner.getDeclaredMethod("e", String.class, msg, String.class);
            hook(m).intercept(chain -> {
                try { VoiceRelayNativeForward.controllerUsed(chain.getThisObject()); }
                catch (Throwable ignored) { }
                return chain.proceed();
            });
        } catch (Throwable t) {
            Log.w(TAG, "VOICE_RECORDER_CONTEXT_HOOK_UNAVAILABLE " + t.getClass().getSimpleName());
        }
        return recorderOk;
    }

    private boolean installVoiceStateHook(ClassLoader loader) {
        try {
            Class<?> owner = Class.forName(VoiceCompatibility.current().state, false, loader);
            java.lang.reflect.Constructor<?> ctor = owner.getDeclaredConstructor(String.class, String.class);
            hook(ctor).intercept(chain -> {
                Object result = chain.proceed();
                try { VoiceRelayNativeForward.nativeStateConstructed(chain.getThisObject()); }
                catch (Throwable ignored) { }
                return result;
            });
        } catch (Throwable t) {
            Log.w(TAG, "VOICE_STATE_HOOK_UNAVAILABLE " + t.getClass().getSimpleName());
            return false;
        }
        Log.i(TAG,"VOICE_STATE_HOOK_OK"); return true;
    }

    private boolean installVoiceUploadHook(ClassLoader loader) {
        try {
            Class<?> owner = Class.forName(VoiceCompatibility.current().upload, false, loader);
            Class<?> callback = Class.forName(VoiceCompatibility.current().callback, false, loader);
            Class<?> continuation = Class.forName("kotlin.coroutines.Continuation", false, loader);
            Method m = owner.getDeclaredMethod(VoiceCompatibility.current().uploadMethod, callback, continuation);
            hook(m).intercept(chain -> {
                boolean nativeAttempt = VoiceRelayNativeForward.isAwaitingUpload();
                boolean forwarded = false;
                try {
                    forwarded = VoiceForwardRelay.onNativeVoiceSend(
                            getDeclaredFieldSafe(chain.getThisObject(), "i"),
                            VoiceSourceFileBridgeProbe.currentRecordingFile());
                } catch (Throwable t) {
                    Log.e(TAG, "VOICE_RELAY_ERROR " + t.getClass().getSimpleName());
                }
                if (nativeAttempt) {
                    VoiceRelayNativeForward.onPayloadResult(forwarded);
                    if (!forwarded) {
                        Log.w(TAG, "VOICE_NATIVE_SEND blocked_before_upload");
                        return Integer.valueOf(-1);
                    }
                }
                return chain.proceed();
            });
            Log.i(TAG, "VOICE_NATIVE_UPLOAD_HOOK_OK");
        } catch (Throwable t) {
            Log.w(TAG, "VOICE_NATIVE_UPLOAD_HOOK_UNAVAILABLE " + t.getClass().getSimpleName());
            return false;
        }
        return true;
    }

    /** Bind native playback x(path) to the selected message without probing other media. */
    private void installVoicePlaybackHooks(ClassLoader loader) {
        try {
            Class<?> cls = Class.forName("com.tencent.mm.ui.chatting.x0", false, loader);
            Class<?> e9 = Class.forName(VoiceCompatibility.current().message, false, loader);
            Method m = cls.getDeclaredMethod("H", e9, boolean.class);
            hook(m).intercept(chain -> {
                inspectPlaybackController(chain.getThisObject());
                playbackMessage.set(chain.getArg(0));
                try { return chain.proceed(); }
                finally { playbackMessage.remove(); }
            });
            Log.i(TAG, "VOICE_PLAYBACK_HOOK_OK");
        } catch (Throwable t) {
            Log.w(TAG, "VOICE_PLAYBACK_HOOK_UNAVAILABLE " + t.getClass().getSimpleName());
        }
    }

    private void inspectPlaybackController(Object player) {
        if (player == null) return;
        Object controller = getDeclaredFieldSafe(player, "i");
        if (controller == null) return;
        for (Class<?> cls = controller.getClass(); cls != null && cls != Object.class; cls=cls.getSuperclass()) {
            for (Method m : cls.getDeclaredMethods()) {
                Class<?>[] p = m.getParameterTypes();
                if (!m.getName().equals(VoiceCompatibility.current().playbackPath) || p.length != 4 || p[0] != String.class || p[1] != boolean.class || p[2] != boolean.class || p[3] != int.class || m.getReturnType() != boolean.class
                        || java.lang.reflect.Modifier.isAbstract(m.getModifiers())
                        || java.lang.reflect.Modifier.isNative(m.getModifiers())) continue;
                String key = cls.getName()+"#"+VoiceCompatibility.current().playbackPath+"/4";
                if (!audioPathsHooked.add(key)) continue;
                try {
                    hook(m).intercept(chain -> {
                        try {
                            VoiceSourceFileBridgeProbe.playback(
                                    playbackMessage.get(), chain.getArg(0), VoiceMessageProbe.selectedVoiceMessage());
                        } catch (Throwable ignored) { }
                        return chain.proceed();
                    });
                    Log.i(TAG, "VOICE_PLAYBACK_PATH_HOOK_OK");
                } catch (Throwable t) {
                    audioPathsHooked.remove(key);
                    Log.w(TAG, "VOICE_PLAYBACK_PATH_HOOK_SKIPPED " + t.getClass().getSimpleName());
                }
            }
        }
    }

    private void installVoiceLongPress(Class<?>[] args) {
        try {
            Method m = View.class.getDeclaredMethod("performLongClick", args);
            hook(m).intercept(chain -> {
                View view = chain.getThisObject() instanceof View ? (View)chain.getThisObject() : null;
                long now = SystemClock.uptimeMillis();
                if (view != null && now - lastLongPress > 350) {
                    lastLongPress = now;
                    try { VoiceMessageProbe.onLongPress(view); }
                    catch (Throwable ignored) { }
                }
                return chain.proceed();
            });
        } catch (Throwable t) { Log.w(TAG, "VOICE_LONG_PRESS_HOOK_SKIPPED " + t.getClass().getSimpleName()); }
    }

    private void installVoicePopup(String name, Class<?>[] args) {
        try {
            Method m = PopupWindow.class.getDeclaredMethod(name, args);
            hook(m).intercept(chain -> {
                Object result = chain.proceed();
                try {
                    if (SystemClock.uptimeMillis() - lastLongPress < 3000) {
                        PopupWindow popup = (PopupWindow)chain.getThisObject();
                        View root = popup.getContentView();
                        if (root != null && VoiceCompatibility.current().popupRoot().equals(root.getClass().getName()))
                            root.postDelayed(() -> injectVoiceForwardMenu(root, popup), 180L);
                    }
                } catch (Throwable ignored) { }
                return result;
            });
        } catch (Throwable t) { Log.w(TAG, "VOICE_POPUP_HOOK_SKIPPED " + t.getClass().getSimpleName()); }
    }

    /** Reuse the verified WeChat voice popup structure and its native click event. */
    private static void injectVoiceForwardMenu(View root, PopupWindow popup) {
        try {
            if (!VoiceCompatibility.current().popupRoot().equals(root.getClass().getName())) return;
            // The selected item has already been verified as an authentic voice
            // message. Outgoing voice popups can differ in their playback and
            // transcription menu labels, so require only the stable 收藏 anchor.
            if (VoiceMessageProbe.selectedVoiceMessage() == null) return;
            TextView favorite = findExactLabel(root, "收藏", new int[]{0});
            if (favorite == null) return;
            ViewGroup row = findClickableAncestor(favorite, 4);
            if (row == null || !(row.getParent() instanceof LinearLayout)) return;
            LinearLayout group = (LinearLayout) row.getParent();
            for (int i=0; i<group.getChildCount(); i++)
                if (VOICE_MENU_TAG.equals(group.getChildAt(i).getTag())) return;
            LinearLayout item = new LinearLayout(root.getContext());
            item.setTag(VOICE_MENU_TAG);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            item.setClickable(true);
            item.setEnabled(true);
            item.setFocusable(true);
            item.setContentDescription("转发语音");
            ViewGroup.LayoutParams original = row.getLayoutParams();
            LinearLayout.LayoutParams params = original instanceof LinearLayout.LayoutParams
                    ? new LinearLayout.LayoutParams((LinearLayout.LayoutParams)original)
                    : new LinearLayout.LayoutParams(dp(root, 65), ViewGroup.LayoutParams.WRAP_CONTENT);
            TextView title = new TextView(root.getContext());
            title.setText("转发");
            title.setTextColor(favorite.getCurrentTextColor());
            title.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, favorite.getTextSize());
            title.setGravity(Gravity.CENTER);
            title.setPadding(dp(root, 7),dp(root, 13),dp(root, 7),dp(root, 13));
            item.addView(title, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
            item.setOnClickListener(v -> {
                try { popup.dismiss(); } catch (Throwable ignored) { }
                try { VoiceRelayNativeForward.openSelected(root); }
                catch (Throwable t) {
                    Log.w(TAG, "VOICE_FORWARD_MENU_FAILED " + t.getClass().getSimpleName());
                    Toast.makeText(root.getContext(), "转发准备失败，请重新打开菜单", Toast.LENGTH_SHORT).show();
                }
            });
            group.addView(item,group.indexOfChild(row)+1,params);
        } catch (Throwable t) { Log.w(TAG, "VOICE_FORWARD_MENU_INJECTION_FAILED " + t.getClass().getSimpleName()); }
    }

    private static Object getDeclaredFieldSafe(Object owner, String fieldName) {
        if (owner == null) return null;
        for (Class<?> cls = owner.getClass(); cls != null && cls != Object.class; cls = cls.getSuperclass()) {
            try {
                java.lang.reflect.Field f = cls.getDeclaredField(fieldName);
                f.setAccessible(true);
                return f.get(owner);
            } catch (NoSuchFieldException ignored) { }
            catch (Throwable ignored) { return null; }
        }
        return null;
    }

    private static int dp(View view, float amount) {
        return (int)(view.getResources().getDisplayMetrics().density*amount+0.5f);
    }
    private static ViewGroup findClickableAncestor(View view, int maxDepth) {
        for (int i=0; i<maxDepth && view!=null; i++) {
            if (view.isClickable() && view instanceof ViewGroup) return (ViewGroup)view;
            ViewParent parent = view.getParent();
            view = parent instanceof View ? (View)parent : null;
        }
        return null;
    }
    private static TextView findExactLabel(View view, String label, int[] visited) {
        if (view == null || visited[0]++ >= 110) return null;
        if (view instanceof TextView && label.contentEquals(((TextView)view).getText())) return (TextView)view;
        if (view instanceof ViewGroup) {
            ViewGroup group=(ViewGroup)view;
            for (int i=0; i<group.getChildCount(); i++) {
                TextView found=findExactLabel(group.getChildAt(i),label,visited);
                if (found!=null) return found;
            }
        }
        return null;
    }
}
