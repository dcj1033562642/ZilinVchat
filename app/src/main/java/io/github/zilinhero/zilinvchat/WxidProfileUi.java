package io.github.zilinhero.zilinvchat;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.Toast;

/**
 * Read the contact identifier from the current profile Activity's Intent only.
 * Never enumerate contacts, read WeChat's databases or log the identifier.
 *
 * ContactInfoUI / Contact_User occurs in publicly documented historical
 * WeChat builds; this remains a per-device compatibility experiment.
 */
public final class WxidProfileUi {
    private static final String TAG = "ZilinVchat";
    private static final String PILL_TAG = "zilin_wxid_profile_pill_v1";
    private static final String PROFILE_ACTIVITY = "com.tencent.mm.plugin.profile.ui.ContactInfoUI";

    private WxidProfileUi() {}

    public static void onPostResume(Activity activity) {
        if (!PROFILE_ACTIVITY.equals(activity.getClass().getName())) return;
        try {
            attachOrUpdate(activity);
        } catch (Throwable t) {
            // Never fail the original Activity lifecycle because of our UI.
            Log.w(TAG, "WXID_PROFILE_ATTACH_FAILED", t);
        }
    }

    private static void attachOrUpdate(Activity activity) {
        View content = activity.findViewById(android.R.id.content);
        if (!(content instanceof FrameLayout)) {
            Log.i(TAG, "WXID_PROFILE_UNSUPPORTED_CONTENT");
            return;
        }
        FrameLayout root = (FrameLayout) content;
        String contactUser = readContactUser(activity.getIntent());
        boolean wxidFormat = isWxidFormat(contactUser);
        // No personal identifiers or contact names in logcat.
        Log.i(TAG, "WXID_PROFILE_READY contactUserPresent=" + (contactUser != null)
                + " wxidFormat=" + wxidFormat);

        View existing = root.findViewWithTag(PILL_TAG);
        Button button;
        if (existing instanceof Button) {
            button = (Button) existing;
        } else {
            button = new Button(activity);
            button.setTag(PILL_TAG);
            button.setText("查看 WXID");
            button.setTextSize(12);
            button.setAllCaps(false);
            button.setTextColor(Color.WHITE);
            button.setPadding(dp(activity, 14), 0, dp(activity, 14), 0);
            button.setMinHeight(dp(activity, 38));
            button.setMinimumHeight(dp(activity, 38));
            button.setElevation(dp(activity, 5));
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(Color.rgb(7, 164, 86));
            bg.setCornerRadius(dp(activity, 24));
            button.setBackground(bg);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(activity, 38),
                    Gravity.TOP | Gravity.END);
            lp.topMargin = dp(activity, 68);
            lp.rightMargin = dp(activity, 12);
            root.addView(button, lp);
            Log.i(TAG, "WXID_BUTTON_ADDED");
        }
        // onPostResume can be called again with new Intent data; refresh listener.
        button.setOnClickListener(v -> showDialog(activity, contactUser, wxidFormat));
    }

    private static String readContactUser(Intent intent) {
        if (intent == null) return null;
        try {
            String raw = intent.getStringExtra("Contact_User");
            if (raw == null) return null;
            String trimmed = raw.trim();
            return trimmed.isEmpty() || trimmed.length() > 256 ? null : trimmed;
        } catch (Throwable t) {
            Log.w(TAG, "WXID_CONTACT_USER_READ_FAILED " + t.getClass().getSimpleName());
            return null;
        }
    }

    private static boolean isWxidFormat(String value) {
        if (value == null || !value.startsWith("wxid_") || value.length() <= 5) return false;
        for (int i = 5; i < value.length(); i++) {
            char c = value.charAt(i);
            if (!(c >= 'a' && c <= 'z') && !(c >= 'A' && c <= 'Z')
                    && !(c >= '0' && c <= '9') && c != '_') return false;
        }
        return true;
    }

    private static void showDialog(Activity activity, String contactUser, boolean wxidFormat) {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        if (contactUser == null) {
            new AlertDialog.Builder(activity)
                    .setTitle("未取得 WXID")
                    .setMessage("当前好友资料页没有提供 Contact_User 参数。\n"
                            + "可尝试从好友聊天页点击头像进入资料页。\n"
                            + "我们不会把微信号或昵称猜测成 WXID。")
                    .setPositiveButton("知道了", null)
                    .show();
            Log.i(TAG, "WXID_DIALOG_NO_CONTACT_USER");
            return;
        }
        String title = wxidFormat ? "好友 WXID" : "微信内部联系人标识";
        String message = contactUser;
        if (!wxidFormat) {
            message += "\n\n注意：此值来自 Contact_User，但不是 wxid_ 格式。"
                    + "不能保证它就是好友的标准 WXID。";
        }
        new AlertDialog.Builder(activity)
                .setTitle(title)
                .setMessage(message)
                .setNegativeButton("关闭", null)
                .setPositiveButton("复制", (dialog, which) -> copy(activity, contactUser))
                .show();
        Log.i(TAG, "WXID_DIALOG_SHOWN wxidFormat=" + wxidFormat);
    }

    private static void copy(Activity activity, String value) {
        try {
            ClipboardManager clipboard = (ClipboardManager)
                    activity.getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboard == null) throw new IllegalStateException("Clipboard unavailable");
            clipboard.setPrimaryClip(ClipData.newPlainText("Contact_User", value));
            Toast.makeText(activity, "已复制到剪贴板", Toast.LENGTH_SHORT).show();
            Log.i(TAG, "WXID_COPIED");
        } catch (Throwable t) {
            Log.w(TAG, "WXID_COPY_FAILED", t);
            Toast.makeText(activity, "复制失败", Toast.LENGTH_SHORT).show();
        }
    }

    private static int dp(Activity a, float d) {
        return (int) (d * a.getResources().getDisplayMetrics().density + 0.5f);
    }
}
