package io.github.zilinhero.zilinvchat;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.TextUtils;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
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
    private static final String VALUE_TAG = "zilin_wxid_profile_value";
    private static final String ACTION_TAG = "zilin_wxid_profile_action";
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

        TextView anchor = findNativeIdLine(root, 0);
        LinearLayout host = anchor == null ? null : (LinearLayout) anchor.getParent();
        View existing = root.findViewWithTag(PILL_TAG);
        View entry;
        if (host != null) {
            if (existing instanceof LinearLayout && existing.getParent() == host) {
                entry = existing;
            } else {
                removeEntry(existing);
                entry = createInlineEntry(activity, anchor);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                LinearLayout.LayoutParams anchorLp = (LinearLayout.LayoutParams) anchor.getLayoutParams();
                lp.setMarginStart(anchorLp.getMarginStart());
                lp.setMarginEnd(anchorLp.getMarginEnd());
                host.addView(entry, host.indexOfChild(anchor) + 1, lp);
                Log.i(TAG, "WXID_BUTTON_ADDED style=inline");
            }
            TextView value = entry.findViewWithTag(VALUE_TAG);
            TextView action = entry.findViewWithTag(ACTION_TAG);
            // Contact_User is not always a canonical WXID; never label it as a WeChat ID.
            value.setText(wxidFormat ? "WXID: " + contactUser : "联系人标识");
            styleInlineText(value, anchor);
            styleInlineText(action, anchor);
            entry.setBackground(pressedBackground(activity, Color.TRANSPARENT));
        } else {
            // Safe fallback: retain the proven placement but remove the green pill and shadow.
            TextView link;
            if (existing instanceof TextView && existing.getParent() == root) {
                link = (TextView) existing;
            } else {
                removeEntry(existing);
                link = new TextView(activity);
                link.setTag(PILL_TAG);
                link.setText("查看 WXID");
                link.setTextSize(13);
                link.setGravity(Gravity.CENTER);
                link.setPadding(dp(activity, 12), 0, dp(activity, 12), 0);
                link.setMinHeight(dp(activity, 38));
                link.setElevation(0);
                FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, dp(activity, 38),
                        Gravity.TOP | Gravity.END);
                lp.topMargin = dp(activity, 68);
                lp.setMarginEnd(dp(activity, 12));
                root.addView(link, lp);
                Log.i(TAG, "WXID_BUTTON_ADDED style=neutral_link");
            }
            boolean night = isNight(activity);
            link.setTextColor(night ? 0xffb5b5b5 : 0xff626262);
            link.setBackground(pressedBackground(activity, night ? 0xff303030 : 0xfff3f3f3));
            entry = link;
        }
        // onPostResume can be called again with new Intent data; refresh listener.
        entry.setOnClickListener(v -> showDialog(activity, contactUser, wxidFormat));
        entry.setFocusable(true);
    }

    private static void removeEntry(View existing) {
        if (existing != null && existing.getParent() instanceof ViewGroup) {
            ((ViewGroup) existing.getParent()).removeView(existing);
        }
    }

    /** Only attach beside a recognizable native ID line in an expandable vertical layout. */
    private static TextView findNativeIdLine(View view, int depth) {
        if (depth > 24 || view.getVisibility() != View.VISIBLE || PILL_TAG.equals(view.getTag())) return null;
        if (view instanceof TextView && view.getParent() instanceof LinearLayout) {
            TextView text = (TextView) view;
            CharSequence raw = text.getText();
            String label = raw == null ? "" : raw.toString().trim();
            if (label.startsWith("微信号：") || label.startsWith("微信号:")
                    || label.startsWith("WeChat ID:") || label.startsWith("WeChat ID：")) {
                LinearLayout parent = (LinearLayout) view.getParent();
                ViewGroup.LayoutParams lp = parent.getLayoutParams();
                if (parent.getOrientation() == LinearLayout.VERTICAL && lp != null
                        && lp.height == ViewGroup.LayoutParams.WRAP_CONTENT
                        && lp.width != ViewGroup.LayoutParams.WRAP_CONTENT
                        && view.getLayoutParams() instanceof LinearLayout.LayoutParams
                        && ((LinearLayout.LayoutParams) view.getLayoutParams()).weight == 0f
                        && !hasRecyclingAncestor(parent)) {
                    boolean weighted = false;
                    for (int i = 0; i < parent.getChildCount(); i++) {
                        ViewGroup.LayoutParams childLp = parent.getChildAt(i).getLayoutParams();
                        if (childLp instanceof LinearLayout.LayoutParams
                                && ((LinearLayout.LayoutParams) childLp).weight != 0f) weighted = true;
                    }
                    if (!weighted) return text;
                }
            }
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                TextView result = findNativeIdLine(group.getChildAt(i), depth + 1);
                if (result != null) return result;
            }
        }
        return null;
    }

    private static boolean hasRecyclingAncestor(View view) {
        for (android.view.ViewParent p = view.getParent(); p instanceof View; p = p.getParent()) {
            if (p instanceof android.widget.AdapterView || p.getClass().getName().contains("RecyclerView")) return true;
        }
        return false;
    }

    private static LinearLayout createInlineEntry(Activity activity, TextView anchor) {
        LinearLayout row = new LinearLayout(activity);
        row.setTag(PILL_TAG);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPaddingRelative(anchor.getPaddingStart(), 0, anchor.getPaddingEnd(), 0);
        row.setMinimumHeight(dp(activity, 36));
        TextView value = new TextView(activity);
        value.setTag(VALUE_TAG);
        value.setSingleLine(true);
        value.setEllipsize(TextUtils.TruncateAt.END);
        row.addView(value, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView action = new TextView(activity);
        action.setTag(ACTION_TAG);
        action.setText("查看 / 复制");
        action.setSingleLine(true);
        action.setPaddingRelative(dp(activity, 10), 0, 0, 0);
        row.addView(action, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return row;
    }

    private static void styleInlineText(TextView target, TextView anchor) {
        target.setTextSize(TypedValue.COMPLEX_UNIT_PX, anchor.getTextSize());
        target.setTextColor(anchor.getTextColors());
        target.setTypeface(anchor.getTypeface());
    }

    private static boolean isNight(Activity activity) {
        return (activity.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
    }

    private static RippleDrawable pressedBackground(Activity activity, int color) {
        GradientDrawable content = new GradientDrawable();
        content.setColor(color);
        content.setCornerRadius(dp(activity, 6));
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(Color.WHITE);
        mask.setCornerRadius(dp(activity, 6));
        return new RippleDrawable(ColorStateList.valueOf(isNight(activity) ? 0x24ffffff : 0x18000000),
                content, mask);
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
