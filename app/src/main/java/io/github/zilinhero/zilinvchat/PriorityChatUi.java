package io.github.zilinhero.zilinvchat;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

/** Native UI with account-scoped durable selections. */
final class PriorityChatUi {
    static final String TAG = "ZilinPriority";
    private static final String SWITCH_CLASS = "com.tencent.mm.ui.widget.MMSwitchBtn";
    private PriorityChatUi() {}

    static String target(Activity activity, boolean group) {
        Intent intent = activity.getIntent();
        String id = intent == null ? null : intent.getStringExtra(group ? "RoomInfo_Id" : "Single_Chat_Talker");
        if (id == null || id.trim().isEmpty() || id.length() > 512 || id.endsWith("@chatroom") != group)
            throw new IllegalStateException("Invalid chat target");
        return id;
    }

    static View create(Activity activity, ViewGroup parent, boolean group, PriorityChatCompatibility mapping) throws Exception {
        if (mapping == null) throw new IllegalStateException("Unvalidated priority build");
        String id = target(activity, group);
        PriorityChatStore.Scope scope = PriorityChatStore.open(activity);
        ClassLoader loader = activity.getClassLoader();
        Class<?> preference = Class.forName("com.tencent.mm.ui.base.preference.CheckBoxPreference", false, loader);
        // The 3183 single/group info XMLs both use CheckBoxPreference for room_placed_to_the_top.
        // Instantiate an entirely separate native preference; never bind or alter the live host row.
        Object item = preference.getConstructor(Context.class).newInstance(activity);
        preference.getMethod(mapping.titleMethod, CharSequence.class).invoke(item, "重要会话");
        preference.getMethod("W", boolean.class).invoke(item, PriorityChatStore.contains(scope, id));
        Object rendered = preference.getMethod(mapping.renderMethod, View.class, ViewGroup.class).invoke(item, null, parent);
        if (!(rendered instanceof View)) throw new IllegalStateException("No native row");
        View row = (View) rendered;
        View title = row.findViewById(android.R.id.title);
        View toggle = row.findViewById(mapping.switchId);
        if (!(title instanceof TextView) || toggle == null || !SWITCH_CLASS.equals(toggle.getClass().getName()))
            throw new IllegalStateException("Unexpected native checkbox layout");
        ((TextView)title).setText("重要会话");
        Class<?> listener = Class.forName(mapping.listenerClass, false, loader);
        Method setCheck = toggle.getClass().getMethod("setCheck", boolean.class);
        Method setListener = toggle.getClass().getMethod("setSwitchListener", listener);
        // Remove the native preference's listener and replace it with an isolated callback.
        setListener.invoke(toggle, new Object[]{null});
        toggle.getClass().getMethod("setRemoveAnimateEndPost", boolean.class).invoke(toggle, true);
        setCheck.invoke(toggle, PriorityChatStore.contains(scope, id));
        final boolean[] refreshing = {false};
        Object callback = Proxy.newProxyInstance(loader, new Class<?>[]{listener}, (proxy, method, args) -> {
            if ("onStatusChange".equals(method.getName()) && args != null && args.length == 1 && args[0] instanceof Boolean) {
                try {
                    if (!refreshing[0]) {
                        refreshing[0] = true;
                        try {
                            if (id.equals(target(activity, group))) update(scope, id, group, (Boolean)args[0]);
                            setCheck.invoke(toggle, PriorityChatStore.contains(scope, id));
                            if (!PriorityChatStore.valid(scope)) { row.setEnabled(false); toggle.setEnabled(false); }
                        } finally { refreshing[0] = false; }
                    }
                } catch (Throwable t) { Log.w(TAG, "UI_TOGGLE_FAILED kind=" + t.getClass().getSimpleName()); }
                return null;
            }
            if ("hashCode".equals(method.getName())) return System.identityHashCode(proxy);
            if ("equals".equals(method.getName())) return args != null && args.length == 1 && proxy == args[0];
            if ("toString".equals(method.getName())) return "PriorityChatSwitchListener";
            return null;
        });
        setListener.invoke(toggle, callback);
        row.setTag("zilinvchat_priority_chat_switch");
        row.setOnClickListener(v -> {
            try {
                if (!id.equals(target(activity, group)) || !PriorityChatStore.valid(scope)) return;
                boolean checked = !PriorityChatStore.contains(scope, id);
                refreshing[0] = true;
                try {
                    update(scope, id, group, checked);
                    setCheck.invoke(toggle, PriorityChatStore.contains(scope, id));
                    if (!PriorityChatStore.valid(scope)) { row.setEnabled(false); toggle.setEnabled(false); }
                } finally { refreshing[0] = false; }
            } catch (Throwable t) { Log.w(TAG, "UI_TOGGLE_FAILED kind=" + t.getClass().getSimpleName()); }
        });
        row.setFocusable(true);
        if (!PriorityChatStore.valid(scope)) {
            row.setEnabled(false); toggle.setEnabled(false);
            Log.w(TAG, "UI_SCOPE_UNAVAILABLE reopenPage=true");
        }
        PriorityChatLog.debug(TAG, "UI_READY group=" + group + " checked=" + PriorityChatStore.contains(scope, id) + " style=native_checkbox storeReady=" + PriorityChatStore.valid(scope));
        return row;
    }

    static void refresh(Activity a, View row, boolean group, PriorityChatCompatibility mapping) {
        if(row==null || mapping==null)return;
        try {
            String id=target(a,group);PriorityChatStore.Scope scope=PriorityChatStore.open(a);
            View toggle=row.findViewById(mapping.switchId);
            if(toggle==null)return;
            boolean valid=PriorityChatStore.valid(scope);
            if(valid && row.isEnabled() && toggle.isEnabled())toggle.getClass().getMethod("setCheck",boolean.class).invoke(toggle,PriorityChatStore.contains(scope,id));
        }catch(Throwable ignored){}
    }
    private static void update(PriorityChatStore.Scope scope, String id, boolean group, boolean checked) {
        boolean old = PriorityChatStore.contains(scope, id);
        if (!PriorityChatStore.set(scope, id, checked)) {
            Log.w(TAG, "UI_TOGGLE_REJECTED scopeUnavailable=true"); return;
        }
        if (old != checked) PriorityChatLog.debug(TAG, "UI_TOGGLE group=" + group + " checked=" + checked + " selectedCount=" + PriorityChatStore.snapshot(scope).size());
    }
}
