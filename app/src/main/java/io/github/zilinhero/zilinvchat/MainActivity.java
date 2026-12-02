package io.github.zilinhero.zilinvchat;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import android.text.InputFilter;
import android.text.InputType;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.SeekBar;
import android.widget.TextView;

/** A small native settings UI; no third-party UI toolkit or network permission. */
public final class MainActivity extends Activity {
    private static final int INK = Color.rgb(26, 35, 40);
    private static final int SUBTLE = Color.rgb(107, 117, 122);
    private static final int ACCENT = Color.rgb(7, 164, 86);
    private TextView connection;
    private final Switch[] switches = new Switch[HideSettings.KEYS.length];
    private SharedPreferences prefs;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(248, 250, 249));
        getWindow().setNavigationBarColor(Color.rgb(248, 250, 249));
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        prefs = getSharedPreferences(HideSettings.LOCAL_PREFS, MODE_PRIVATE);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.rgb(248, 250, 249));
        LinearLayout base = new LinearLayout(this);
        base.setOrientation(LinearLayout.VERTICAL);
        base.setPadding(dp(22), dp(29), dp(22), dp(32));
        scroll.addView(base);

        TextView brand = makeText("ZilinVchat", 27, INK, Typeface.BOLD);
        base.addView(brand);
        TextView summary = makeText("微信增强 · v1.4.0", 13, SUBTLE, Typeface.NORMAL);
        summary.setPadding(0, dp(4), 0, dp(25));
        base.addView(summary);

        TextView section = makeText("我的页面 · 入口管理", 19, INK, Typeface.BOLD);
        base.addView(section);
        TextView hint = makeText("仅管理「我的」页面；打开开关 = 隐藏入口。", 13, SUBTLE, Typeface.NORMAL);
        hint.setPadding(0, dp(7), 0, dp(12));
        base.addView(hint);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(makeBg(Color.WHITE, dp(15)));
        base.addView(card, new LinearLayout.LayoutParams(-1, -2));
        for (int i = 0; i < HideSettings.KEYS.length; i++) {
            final int index = i;
            LinearLayout item = new LinearLayout(this);
            item.setGravity(Gravity.CENTER_VERTICAL);
            item.setPadding(dp(15), dp(16), dp(13), dp(16));
            LinearLayout labels = new LinearLayout(this);
            labels.setOrientation(LinearLayout.VERTICAL);
            TextView title = makeText(HideSettings.TITLES[i], 17, INK, Typeface.NORMAL);
            labels.addView(title);
            TextView desc = makeText(HideSettings.DESCRIPTIONS[i], 12, SUBTLE, Typeface.NORMAL);
            desc.setPadding(0, dp(3), 0, 0);
            labels.addView(desc);
            item.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
            Switch toggle = new Switch(this);
            toggle.setContentDescription("隐藏" + HideSettings.TITLES[i]);
            toggle.setChecked(HideSettings.enabled(prefs, i));
            toggle.setThumbTintList(android.content.res.ColorStateList.valueOf(ACCENT));
            item.addView(toggle);
            switches[i] = toggle;
            toggle.setOnCheckedChangeListener((buttonView, checked) -> {
                prefs.edit().putBoolean(HideSettings.KEYS[index], checked).apply();
                ((ModuleApp) getApplication()).sync();
            });
            item.setOnClickListener(v -> toggle.setChecked(!toggle.isChecked()));
            card.addView(item);
            if (i < 3) {
                View line = new View(this);
                line.setBackgroundColor(Color.rgb(237, 240, 239));
                LinearLayout.LayoutParams lineParams = new LinearLayout.LayoutParams(-1, dp(1));
                lineParams.leftMargin = dp(15);
                lineParams.rightMargin = dp(15);
                card.addView(line, lineParams);
            }
        }

        TextView wxidSection = makeText("好友资料 · WXID", 19, INK, Typeface.BOLD);
        wxidSection.setPadding(0, dp(27), 0, dp(10));
        base.addView(wxidSection);
        LinearLayout wxidCard = new LinearLayout(this);
        wxidCard.setOrientation(LinearLayout.HORIZONTAL);
        wxidCard.setGravity(Gravity.CENTER_VERTICAL);
        wxidCard.setPadding(dp(15), dp(16), dp(13), dp(16));
        wxidCard.setBackground(makeBg(Color.WHITE, dp(15)));
        LinearLayout wxidLabels = new LinearLayout(this);
        wxidLabels.setOrientation(LinearLayout.VERTICAL);
        wxidLabels.addView(makeText("查看 / 复制好友 WXID", 17, INK, Typeface.NORMAL));
        TextView wxidDesc = makeText("好友资料页显示「查看 WXID」按钮", 12, SUBTLE, Typeface.NORMAL);
        wxidDesc.setPadding(0, dp(3), 0, 0);
        wxidLabels.addView(wxidDesc);
        wxidCard.addView(wxidLabels, new LinearLayout.LayoutParams(0, -2, 1));
        Switch wxidSwitch = new Switch(this);
        wxidSwitch.setContentDescription("查看好友WXID");
        wxidSwitch.setChecked(WxidSettings.enabled(prefs));
        wxidSwitch.setThumbTintList(android.content.res.ColorStateList.valueOf(ACCENT));
        wxidSwitch.setOnCheckedChangeListener((v, value) -> {
            prefs.edit().putBoolean(WxidSettings.KEY, value).apply();
            ((ModuleApp) getApplication()).sync();
        });
        wxidCard.addView(wxidSwitch);
        wxidCard.setOnClickListener(v -> wxidSwitch.setChecked(!wxidSwitch.isChecked()));
        base.addView(wxidCard, new LinearLayout.LayoutParams(-1, -2));

        TextView originalSection = makeText("图片发送 · 原图", 19, INK, Typeface.BOLD);
        originalSection.setPadding(0, dp(27), 0, dp(10));
        base.addView(originalSection);
        LinearLayout originalCard = new LinearLayout(this);
        originalCard.setOrientation(LinearLayout.HORIZONTAL);
        originalCard.setGravity(Gravity.CENTER_VERTICAL);
        originalCard.setPadding(dp(15), dp(16), dp(13), dp(16));
        originalCard.setBackground(makeBg(Color.WHITE, dp(15)));
        LinearLayout originalLabels = new LinearLayout(this);
        originalLabels.setOrientation(LinearLayout.VERTICAL);
        originalLabels.addView(makeText("默认发送原图", 17, INK, Typeface.NORMAL));
        TextView originalDesc = makeText("微信相册选图时默认勾选原图；可手动取消", 12, SUBTLE, Typeface.NORMAL);
        originalDesc.setPadding(0, dp(3), 0, 0);
        originalLabels.addView(originalDesc);
        originalCard.addView(originalLabels, new LinearLayout.LayoutParams(0, -2, 1));
        Switch originalSwitch = new Switch(this);
        originalSwitch.setContentDescription("默认发送原图");
        originalSwitch.setChecked(OriginalImageSettings.enabled(prefs));
        originalSwitch.setThumbTintList(android.content.res.ColorStateList.valueOf(ACCENT));
        originalSwitch.setOnCheckedChangeListener((v, value) -> {
            prefs.edit().putBoolean(OriginalImageSettings.KEY, value).apply();
            ((ModuleApp) getApplication()).sync();
        });
        originalCard.addView(originalSwitch);
        originalCard.setOnClickListener(v -> originalSwitch.setChecked(!originalSwitch.isChecked()));
        base.addView(originalCard, new LinearLayout.LayoutParams(-1, -2));

        TextView gallerySection = makeText("图片发送 · 数量限制", 19, INK, Typeface.BOLD);
        gallerySection.setPadding(0, dp(27), 0, dp(10));
        base.addView(gallerySection);
        LinearLayout galleryCard = new LinearLayout(this);
        galleryCard.setOrientation(LinearLayout.HORIZONTAL);
        galleryCard.setGravity(Gravity.CENTER_VERTICAL);
        galleryCard.setPadding(dp(15), dp(16), dp(13), dp(16));
        galleryCard.setBackground(makeBg(Color.WHITE, dp(15)));
        LinearLayout galleryLabels = new LinearLayout(this);
        galleryLabels.setOrientation(LinearLayout.VERTICAL);
        galleryLabels.addView(makeText("突破一次最多 9 张图片限制", 17, INK, Typeface.NORMAL));
        TextView galleryDesc = makeText("当前已验证可突破 9 张；最大值以微信实际处理能力为准", 12, SUBTLE, Typeface.NORMAL);
        galleryDesc.setPadding(0, dp(3), 0, 0);
        galleryLabels.addView(galleryDesc);
        galleryCard.addView(galleryLabels, new LinearLayout.LayoutParams(0, -2, 1));
        Switch gallerySwitch = new Switch(this);
        gallerySwitch.setContentDescription("解除相册选图九张上限");
        gallerySwitch.setChecked(GalleryLimitSettings.enabled(prefs));
        gallerySwitch.setThumbTintList(android.content.res.ColorStateList.valueOf(ACCENT));
        gallerySwitch.setOnCheckedChangeListener((v, value) -> {
            prefs.edit().putBoolean(GalleryLimitSettings.KEY, value).apply();
            ((ModuleApp) getApplication()).sync();
        });
        galleryCard.addView(gallerySwitch);
        galleryCard.setOnClickListener(v -> gallerySwitch.setChecked(!gallerySwitch.isChecked()));
        base.addView(galleryCard, new LinearLayout.LayoutParams(-1, -2));

        TextView navSection = makeText("首页界面 · 悬浮导航", 19, INK, Typeface.BOLD);
        navSection.setPadding(0, dp(27), 0, dp(10));
        base.addView(navSection);
        LinearLayout navCard = new LinearLayout(this);
        navCard.setOrientation(LinearLayout.HORIZONTAL);
        navCard.setGravity(Gravity.CENTER_VERTICAL);
        navCard.setPadding(dp(15), dp(16), dp(13), dp(16));
        navCard.setBackground(makeBg(Color.WHITE, dp(15)));
        LinearLayout navLabels = new LinearLayout(this);
        navLabels.setOrientation(LinearLayout.VERTICAL);
        navLabels.addView(makeText("悬浮式底部导航栏", 17, INK, Typeface.NORMAL));
        TextView navDesc = makeText("可调大小 10–200%、透明度 0–100%；保留四栏原生点击", 12, SUBTLE, Typeface.NORMAL);
        navDesc.setPadding(0, dp(3), 0, 0);
        navLabels.addView(navDesc);
        navCard.addView(navLabels, new LinearLayout.LayoutParams(0, -2, 1));
        Switch navSwitch = new Switch(this);
        navSwitch.setContentDescription("启用悬浮底部导航栏");
        navSwitch.setChecked(FloatingNavSettings.enabled(prefs));
        navSwitch.setThumbTintList(android.content.res.ColorStateList.valueOf(ACCENT));
        navSwitch.setOnCheckedChangeListener((v, value) -> {
            prefs.edit().putBoolean(FloatingNavSettings.KEY, value).apply();
            ((ModuleApp) getApplication()).sync();
        });
        navCard.addView(navSwitch);
        navCard.setOnClickListener(v -> navSwitch.setChecked(!navSwitch.isChecked()));
        base.addView(navCard, new LinearLayout.LayoutParams(-1, -2));

        // Two independent appearance controls underneath the existing on/off switch.
        // Progress is saved locally throughout the drag; we sync only after a drag
        // finishes, so the framework is not called hundreds of times per gesture.
        LinearLayout navTuningCard = new LinearLayout(this);
        navTuningCard.setOrientation(LinearLayout.VERTICAL);
        navTuningCard.setPadding(dp(15), dp(15), dp(15), dp(14));
        navTuningCard.setBackground(makeBg(Color.WHITE, dp(15)));
        LinearLayout.LayoutParams navTuningParams = new LinearLayout.LayoutParams(-1, -2);
        navTuningParams.topMargin = dp(6);
        base.addView(navTuningCard, navTuningParams);

        LinearLayout alphaHeading = new LinearLayout(this);
        alphaHeading.setGravity(Gravity.CENTER_VERTICAL);
        alphaHeading.addView(makeText("透明度", 16, INK, Typeface.NORMAL),
                new LinearLayout.LayoutParams(0, -2, 1));
        TextView alphaValue = makeText(FloatingNavSettings.alphaPercent(prefs) + "%",
                15, ACCENT, Typeface.BOLD);
        alphaHeading.addView(alphaValue);
        navTuningCard.addView(alphaHeading);
        SeekBar alphaSlider = new SeekBar(this);
        alphaSlider.setContentDescription("悬浮导航透明度，0到100百分比");
        alphaSlider.setMax(FloatingNavSettings.MAX_ALPHA_PERCENT);
        alphaSlider.setProgress(FloatingNavSettings.alphaPercent(prefs));
        navTuningCard.addView(alphaSlider, new LinearLayout.LayoutParams(-1, dp(44)));
        alphaSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int clamped = FloatingNavSettings.clampAlpha(progress);
                alphaValue.setText(clamped + "%");
                if (fromUser) {
                    prefs.edit().putInt(FloatingNavSettings.KEY_ALPHA_PERCENT, clamped).apply();
                    if (!seekBar.isPressed()) ((ModuleApp) getApplication()).sync();
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {
                ((ModuleApp) getApplication()).sync();
            }
        });

        View navSeparator = new View(this);
        navSeparator.setBackgroundColor(Color.rgb(237, 240, 239));
        LinearLayout.LayoutParams sepParams = new LinearLayout.LayoutParams(-1, dp(1));
        sepParams.topMargin = dp(6);
        sepParams.bottomMargin = dp(12);
        navTuningCard.addView(navSeparator, sepParams);

        LinearLayout scaleHeading = new LinearLayout(this);
        scaleHeading.setGravity(Gravity.CENTER_VERTICAL);
        scaleHeading.addView(makeText("大小", 16, INK, Typeface.NORMAL),
                new LinearLayout.LayoutParams(0, -2, 1));
        TextView scaleValue = makeText(FloatingNavSettings.scalePercent(prefs) + "%",
                15, ACCENT, Typeface.BOLD);
        scaleHeading.addView(scaleValue);
        navTuningCard.addView(scaleHeading);
        SeekBar scaleSlider = new SeekBar(this);
        scaleSlider.setContentDescription("悬浮导航大小，10到200百分比");
        scaleSlider.setMax(FloatingNavSettings.MAX_SCALE_PERCENT - FloatingNavSettings.MIN_SCALE_PERCENT);
        scaleSlider.setProgress(FloatingNavSettings.scalePercent(prefs) - FloatingNavSettings.MIN_SCALE_PERCENT);
        navTuningCard.addView(scaleSlider, new LinearLayout.LayoutParams(-1, dp(44)));
        scaleSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int clamped = FloatingNavSettings.clampScale(progress + FloatingNavSettings.MIN_SCALE_PERCENT);
                scaleValue.setText(clamped + "%");
                if (fromUser) {
                    prefs.edit().putInt(FloatingNavSettings.KEY_SCALE_PERCENT, clamped).apply();
                    if (!seekBar.isPressed()) ((ModuleApp) getApplication()).sync();
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {
                ((ModuleApp) getApplication()).sync();
            }
        });
        TextView navNote = makeText("调整后重启微信生效；透明度 0% 完全不可见，过大的导航栏可能超出屏幕边缘。",
                12, SUBTLE, Typeface.NORMAL);
        navNote.setPadding(0, dp(7), 0, 0);
        navTuningCard.addView(navNote);


        TextView readAllSection = makeText("会话管理 · 一键全部已读", 19, INK, Typeface.BOLD);
        readAllSection.setPadding(0, dp(27), 0, dp(10));
        base.addView(readAllSection);
        LinearLayout readAllCard = new LinearLayout(this);
        readAllCard.setOrientation(LinearLayout.HORIZONTAL);
        readAllCard.setGravity(Gravity.CENTER_VERTICAL);
        readAllCard.setPadding(dp(15), dp(16), dp(13), dp(16));
        readAllCard.setBackground(makeBg(Color.WHITE, dp(15)));
        LinearLayout readAllLabels = new LinearLayout(this);
        readAllLabels.setOrientation(LinearLayout.VERTICAL);
        readAllLabels.addView(makeText("启用一键全部已读", 17, INK, Typeface.NORMAL));
        TextView readAllDesc = makeText("首页悬浮按钮单击即执行；可在下方调整位置、大小和透明度", 12, SUBTLE, Typeface.NORMAL);
        readAllDesc.setPadding(0, dp(3), 0, 0);
        readAllLabels.addView(readAllDesc);
        readAllCard.addView(readAllLabels, new LinearLayout.LayoutParams(0, -2, 1));
        Switch readAllSwitch = new Switch(this);
        readAllSwitch.setContentDescription("启用全部已读按钮");
        readAllSwitch.setChecked(ReadAllSettings.enabled(prefs));
        readAllSwitch.setThumbTintList(android.content.res.ColorStateList.valueOf(ACCENT));
        readAllSwitch.setOnCheckedChangeListener((v, value) -> {
            prefs.edit().putBoolean(ReadAllSettings.KEY, value).apply();
            ((ModuleApp) getApplication()).sync();
        });
        readAllCard.addView(readAllSwitch);
        readAllCard.setOnClickListener(v -> readAllSwitch.setChecked(!readAllSwitch.isChecked()));
        base.addView(readAllCard, new LinearLayout.LayoutParams(-1, -2));

        // Button appearance follows the existing floating-nav settings style.
        // Missing keys deliberately reproduce the exact legacy look and position.
        LinearLayout readTuning = new LinearLayout(this);
        readTuning.setOrientation(LinearLayout.VERTICAL);
        readTuning.setPadding(dp(15), dp(15), dp(15), dp(14));
        readTuning.setBackground(makeBg(Color.WHITE, dp(15)));
        LinearLayout.LayoutParams readTuningParams = new LinearLayout.LayoutParams(-1, -2);
        readTuningParams.topMargin = dp(6);
        base.addView(readTuning, readTuningParams);

        SeekBar readAlpha = addReadAllSlider(readTuning, "透明度", "全部已读按钮透明度",
                ReadAllSettings.KEY_ALPHA_PERCENT,
                ReadAllSettings.MIN_ALPHA_PERCENT, ReadAllSettings.MAX_ALPHA_PERCENT,
                ReadAllSettings.alphaPercent(prefs), "%");
        addReadAllDivider(readTuning);
        SeekBar readScale = addReadAllSlider(readTuning, "大小", "全部已读按钮大小",
                ReadAllSettings.KEY_SCALE_PERCENT,
                ReadAllSettings.MIN_SCALE_PERCENT, ReadAllSettings.MAX_SCALE_PERCENT,
                ReadAllSettings.scalePercent(prefs), "%");
        addReadAllDivider(readTuning);
        SeekBar readRight = addReadAllSlider(readTuning, "水平位置 · 距右侧", "全部已读按钮距右侧",
                ReadAllSettings.KEY_RIGHT_DP,
                ReadAllSettings.MIN_RIGHT_DP, ReadAllSettings.MAX_RIGHT_DP,
                ReadAllSettings.rightDp(prefs), " dp");
        addReadAllDivider(readTuning);
        SeekBar readBottom = addReadAllSlider(readTuning, "垂直位置 · 距底部", "全部已读按钮距底部",
                ReadAllSettings.KEY_BOTTOM_DP,
                ReadAllSettings.MIN_BOTTOM_DP, ReadAllSettings.MAX_BOTTOM_DP,
                ReadAllSettings.bottomDp(prefs), " dp");
        TextView readNote = makeText("默认：大小 100%、透明度 50%、距右 12dp、距底 108dp。"
                        + "数值越大，离对应边缘越远；过大位置会在微信窗口内自动限位。"
                        + "透明度 0% 仍保留点击区域。调整后重启微信生效。",
                12, SUBTLE, Typeface.NORMAL);
        readNote.setPadding(0, dp(8), 0, 0);
        readTuning.addView(readNote);
        Button resetRead = new Button(this);
        resetRead.setAllCaps(false);
        resetRead.setText("恢复全部已读按钮默认外观与位置");
        resetRead.setOnClickListener(v -> {
            prefs.edit()
                .putInt(ReadAllSettings.KEY_ALPHA_PERCENT, ReadAllSettings.DEFAULT_ALPHA_PERCENT)
                .putInt(ReadAllSettings.KEY_SCALE_PERCENT, ReadAllSettings.DEFAULT_SCALE_PERCENT)
                .putInt(ReadAllSettings.KEY_RIGHT_DP, ReadAllSettings.DEFAULT_RIGHT_DP)
                .putInt(ReadAllSettings.KEY_BOTTOM_DP, ReadAllSettings.DEFAULT_BOTTOM_DP)
                .apply();
            readAlpha.setProgress(ReadAllSettings.DEFAULT_ALPHA_PERCENT - ReadAllSettings.MIN_ALPHA_PERCENT);
            readScale.setProgress(ReadAllSettings.DEFAULT_SCALE_PERCENT - ReadAllSettings.MIN_SCALE_PERCENT);
            readRight.setProgress(ReadAllSettings.DEFAULT_RIGHT_DP - ReadAllSettings.MIN_RIGHT_DP);
            readBottom.setProgress(ReadAllSettings.DEFAULT_BOTTOM_DP - ReadAllSettings.MIN_BOTTOM_DP);
            boolean synced = ((ModuleApp) getApplication()).sync();
            Toast.makeText(this, synced ? "已恢复默认；重启微信生效" : "已保存默认值，等待框架同步", Toast.LENGTH_SHORT).show();
        });
        readTuning.addView(resetRead, new LinearLayout.LayoutParams(-1, -2));

        TextView chatSection = makeText("聊天列表美化", 19, INK, Typeface.BOLD);
        chatSection.setPadding(0, dp(27), 0, dp(10));
        base.addView(chatSection);
        LinearLayout chatCard = new LinearLayout(this);
        chatCard.setOrientation(LinearLayout.VERTICAL);
        chatCard.setBackground(makeBg(Color.WHITE, dp(15)));
        base.addView(chatCard, new LinearLayout.LayoutParams(-1,-2));
        final Switch[] chatSwitches=new Switch[ChatListCustomization.KEYS.length];
        final SeekBar[] chatSliders=new SeekBar[2];
        for(int i : new int[]{0,1,3,2}) {
            final int index=i;
            if(i==3){
                LinearLayout tuning=new LinearLayout(this);tuning.setOrientation(LinearLayout.VERTICAL);tuning.setPadding(dp(15),dp(8),dp(15),dp(8));
                addReadAllDivider(tuning);
                chatSliders[0]=addReadAllSlider(tuning,"聊天条目高度","聊天条目高度",ChatListCustomization.HEIGHT_KEY,50,150,ChatListCustomization.percent(prefs,ChatListCustomization.HEIGHT_KEY),"%");
                addReadAllDivider(tuning);
                chatSliders[1]=addReadAllSlider(tuning,"聊天头像大小","聊天头像大小",ChatListCustomization.AVATAR_KEY,50,150,ChatListCustomization.percent(prefs,ChatListCustomization.AVATAR_KEY),"%");
                addReadAllDivider(tuning);chatCard.addView(tuning,new LinearLayout.LayoutParams(-1,-2));
            }
            LinearLayout item=new LinearLayout(this);
            item.setGravity(Gravity.CENTER_VERTICAL);
            item.setPadding(dp(15),dp(16),dp(13),dp(16));
            LinearLayout labels=new LinearLayout(this);
            labels.setOrientation(LinearLayout.VERTICAL);
            labels.addView(makeText(ChatListCustomization.TITLES[i],17,INK,Typeface.NORMAL));
            TextView description=makeText(ChatListCustomization.DESCRIPTIONS[i],12,SUBTLE,Typeface.NORMAL);
            description.setPadding(0,dp(3),0,0); labels.addView(description);
            item.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
            Switch toggle=new Switch(this);
            chatSwitches[i]=toggle;
            toggle.setContentDescription(ChatListCustomization.TITLES[i]);
            toggle.setChecked(ChatListCustomization.enabled(prefs,i));
            toggle.setThumbTintList(android.content.res.ColorStateList.valueOf(ACCENT));
            toggle.setOnCheckedChangeListener((v,checked)->{
                prefs.edit().putBoolean(ChatListCustomization.KEYS[index],checked).apply();
                ((ModuleApp)getApplication()).sync();
            });
            item.addView(toggle); item.setOnClickListener(v->toggle.setChecked(!toggle.isChecked()));
            chatCard.addView(item,new LinearLayout.LayoutParams(-1,-2));
        }
        Button resetChat=new Button(this);resetChat.setText("恢复默认设置");resetChat.setAllCaps(false);
        resetChat.setOnClickListener(v->{
            SharedPreferences.Editor ed=prefs.edit();for(String key:ChatListCustomization.KEYS)ed.putBoolean(key,false);
            ed.putInt(ChatListCustomization.HEIGHT_KEY,100).putInt(ChatListCustomization.AVATAR_KEY,100).apply();
            for(Switch sw:chatSwitches)sw.setChecked(false);for(SeekBar bar:chatSliders)bar.setProgress(50);
            boolean ok=((ModuleApp)getApplication()).sync();Toast.makeText(this,ok?"已恢复默认；重启微信生效":"已保存，等待框架同步",Toast.LENGTH_SHORT).show();
        });chatCard.addView(resetChat,new LinearLayout.LayoutParams(-1,-2));
        TextView chatHint=makeText("修改后重启微信生效；条目高度不足时自动保护头像和文字。",12,SUBTLE,Typeface.NORMAL);
        chatHint.setPadding(dp(4),dp(8),dp(4),0); base.addView(chatHint);

        // Independent default playback speed preferences.
        TextView speedSection = makeText("播放增强", 19, INK, Typeface.BOLD);
        speedSection.setPadding(0, dp(27), 0, dp(10));
        base.addView(speedSection);
        LinearLayout voiceRateCard = new LinearLayout(this);
        voiceRateCard.setGravity(Gravity.CENTER_VERTICAL);
        voiceRateCard.setPadding(dp(15), dp(16), dp(13), dp(16));
        voiceRateCard.setBackground(makeBg(Color.WHITE, dp(15)));
        LinearLayout voiceRateLabels = new LinearLayout(this);
        voiceRateLabels.setOrientation(LinearLayout.VERTICAL);
        voiceRateLabels.addView(makeText("语音默认2倍速", 17, INK, Typeface.NORMAL));
        TextView voiceRateHint = makeText("收到的语音默认2倍速播放。", 12, SUBTLE, Typeface.NORMAL);
        voiceRateHint.setPadding(0, dp(3), 0, 0);
        voiceRateLabels.addView(voiceRateHint);
        voiceRateCard.addView(voiceRateLabels, new LinearLayout.LayoutParams(0, -2, 1));
        Switch voiceRateSwitch = new Switch(this);
        voiceRateSwitch.setContentDescription("语音默认2倍速");
        voiceRateSwitch.setChecked(PlaybackSpeedSettings.voiceEnabled(prefs));
        voiceRateSwitch.setThumbTintList(android.content.res.ColorStateList.valueOf(ACCENT));
        voiceRateSwitch.setOnCheckedChangeListener((v, enabled) -> {
            prefs.edit().putBoolean(PlaybackSpeedSettings.KEY_VOICE, enabled).apply();
            ((ModuleApp) getApplication()).sync();
        });
        voiceRateCard.addView(voiceRateSwitch);
        voiceRateCard.setOnClickListener(v -> voiceRateSwitch.setChecked(!voiceRateSwitch.isChecked()));
        base.addView(voiceRateCard, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout videoRateCard = new LinearLayout(this);
        videoRateCard.setGravity(Gravity.CENTER_VERTICAL);
        videoRateCard.setPadding(dp(15), dp(16), dp(13), dp(16));
        videoRateCard.setBackground(makeBg(Color.WHITE, dp(15)));
        LinearLayout videoRateLabels = new LinearLayout(this);
        videoRateLabels.setOrientation(LinearLayout.VERTICAL);
        videoRateLabels.addView(makeText("视频默认2倍速", 17, INK, Typeface.NORMAL));
        TextView videoRateHint = makeText("聊天视频默认2倍速，保留手动调速。", 12, SUBTLE, Typeface.NORMAL);
        videoRateHint.setPadding(0, dp(3), 0, 0);
        videoRateLabels.addView(videoRateHint);
        videoRateCard.addView(videoRateLabels, new LinearLayout.LayoutParams(0, -2, 1));
        Switch videoRateSwitch = new Switch(this);
        videoRateSwitch.setContentDescription("视频默认2倍速");
        videoRateSwitch.setChecked(PlaybackSpeedSettings.videoEnabled(prefs));
        videoRateSwitch.setThumbTintList(android.content.res.ColorStateList.valueOf(ACCENT));
        videoRateSwitch.setOnCheckedChangeListener((v, enabled) -> {
            prefs.edit().putBoolean(PlaybackSpeedSettings.KEY_VIDEO, enabled).apply();
            ((ModuleApp) getApplication()).sync();
        });
        videoRateCard.addView(videoRateSwitch);
        videoRateCard.setOnClickListener(v -> videoRateSwitch.setChecked(!videoRateSwitch.isChecked()));
        base.addView(videoRateCard, new LinearLayout.LayoutParams(-1, -2));
        TextView voiceSection = makeText("语音转发 · 原生链路接入", 19, INK, Typeface.BOLD);
        voiceSection.setPadding(0, dp(27), 0, dp(10));
        base.addView(voiceSection);
        LinearLayout voiceCard = new LinearLayout(this);
        voiceCard.setOrientation(LinearLayout.HORIZONTAL);
        voiceCard.setGravity(Gravity.CENTER_VERTICAL);
        voiceCard.setPadding(dp(15), dp(16), dp(13), dp(16));
        voiceCard.setBackground(makeBg(Color.WHITE, dp(15)));
        LinearLayout voiceLabels = new LinearLayout(this);
        voiceLabels.setOrientation(LinearLayout.VERTICAL);
        voiceLabels.addView(makeText("启用原生语音转发", 17, INK, Typeface.NORMAL));
        TextView voiceDesc = makeText("长按收到的语音 → 转发 → 微信原生好友选择 → 自动发送；保留默认约 2 秒显示", 12, SUBTLE, Typeface.NORMAL);
        voiceDesc.setPadding(0, dp(3), 0, 0);
        voiceLabels.addView(voiceDesc);
        voiceCard.addView(voiceLabels, new LinearLayout.LayoutParams(0, -2, 1));
        Switch voiceSwitch = new Switch(this);
        voiceSwitch.setContentDescription("启用语音转发");
        voiceSwitch.setChecked(VoiceForwardSettings.enabled(prefs));
        voiceSwitch.setThumbTintList(android.content.res.ColorStateList.valueOf(ACCENT));
        voiceSwitch.setOnCheckedChangeListener((v, value) -> {
            prefs.edit().putBoolean(VoiceForwardSettings.KEY, value).apply();
            ((ModuleApp) getApplication()).sync();
        });
        voiceCard.addView(voiceSwitch);
        voiceCard.setOnClickListener(v -> voiceSwitch.setChecked(!voiceSwitch.isChecked()));
        base.addView(voiceCard, new LinearLayout.LayoutParams(-1, -2));

        TextView durationSection = makeText("语音消息 · 伪装显示时长", 19, INK, Typeface.BOLD);
        durationSection.setPadding(0, dp(27), 0, dp(10));
        base.addView(durationSection);
        LinearLayout durationCard = new LinearLayout(this);
        durationCard.setOrientation(LinearLayout.VERTICAL);
        durationCard.setPadding(dp(15), dp(16), dp(15), dp(14));
        durationCard.setBackground(makeBg(Color.WHITE, dp(15)));
        LinearLayout durationTop = new LinearLayout(this);
        durationTop.setGravity(Gravity.CENTER_VERTICAL);
        TextView durationLabel = makeText("启用伪装语音时长", 17, INK, Typeface.NORMAL);
        durationTop.addView(durationLabel, new LinearLayout.LayoutParams(0, -2, 1));
        Switch durationSwitch = new Switch(this);
        durationSwitch.setContentDescription("启用伪装语音时长");
        durationSwitch.setChecked(VoiceDurationSpoofSettings.enabled(prefs));
        durationSwitch.setThumbTintList(android.content.res.ColorStateList.valueOf(ACCENT));
        durationTop.addView(durationSwitch);
        durationCard.addView(durationTop);
        TextView durationDesc = makeText("开启后，新发送的所有语音消息都显示指定秒数；不改变实际声音或播放时长。关闭则恢复原生行为。", 12, SUBTLE, Typeface.NORMAL);
        durationDesc.setPadding(0, dp(5), 0, dp(10));
        durationCard.addView(durationDesc);
        LinearLayout durationEditRow = new LinearLayout(this);
        durationEditRow.setGravity(Gravity.CENTER_VERTICAL);
        EditText durationInput = new EditText(this);
        durationInput.setSingleLine(true);
        durationInput.setTextSize(18);
        durationInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        durationInput.setFilters(new InputFilter[]{new InputFilter.LengthFilter(2)});
        durationInput.setText(String.valueOf(VoiceDurationSpoofSettings.seconds(prefs)));
        durationInput.setSelection(durationInput.length());
        durationInput.setContentDescription("伪装语音时长，1 到 60 秒");
        durationEditRow.addView(durationInput, new LinearLayout.LayoutParams(0, dp(52), 1));
        TextView durationUnit = makeText("秒（1–60）", 13, SUBTLE, Typeface.NORMAL);
        durationUnit.setPadding(dp(7), 0, dp(8), 0);
        durationEditRow.addView(durationUnit);
        Button durationSave = new Button(this);
        durationSave.setText("保存");
        durationSave.setAllCaps(false);
        durationEditRow.addView(durationSave);
        durationCard.addView(durationEditRow);
        durationSave.setOnClickListener(v -> {
            int sec = VoiceDurationSpoofSettings.parse(durationInput.getText().toString());
            if (sec == -1) {
                durationInput.setError("请输入 1–60 之间的整数");
                Toast.makeText(this, "只允许 1–60 秒", Toast.LENGTH_SHORT).show();
                return;
            }
            prefs.edit().putInt(VoiceDurationSpoofSettings.KEY_SECONDS,sec).apply();
            boolean synced=((ModuleApp)getApplication()).sync();
            Toast.makeText(this, synced?"已保存 "+sec+" 秒；重启微信后生效":"已保存在本机，待框架同步",Toast.LENGTH_SHORT).show();
        });
        durationSwitch.setOnCheckedChangeListener((button,enabled)->{
            int sec=VoiceDurationSpoofSettings.parse(durationInput.getText().toString());
            if(enabled && sec<0){
                durationInput.setError("请输入 1–60 之间的整数");
                durationSwitch.setChecked(false);
                return;
            }
            SharedPreferences.Editor edit=prefs.edit().putBoolean(VoiceDurationSpoofSettings.KEY_ENABLED,enabled);
            if(enabled) edit.putInt(VoiceDurationSpoofSettings.KEY_SECONDS,sec);
            edit.apply();
            ((ModuleApp)getApplication()).sync();
        });
        durationCard.setOnClickListener(v -> durationInput.requestFocus());
        base.addView(durationCard, new LinearLayout.LayoutParams(-1,-2));

        TextView typingSection = makeText("聊天隐私 · 正在输入状态", 19, INK, Typeface.BOLD);
        typingSection.setPadding(0, dp(27), 0, dp(10));
        base.addView(typingSection);
        LinearLayout typingCard = new LinearLayout(this);
        typingCard.setGravity(Gravity.CENTER_VERTICAL);
        typingCard.setPadding(dp(15), dp(16), dp(13), dp(16));
        typingCard.setBackground(makeBg(Color.WHITE, dp(15)));
        LinearLayout typingLabels = new LinearLayout(this);
        typingLabels.setOrientation(LinearLayout.VERTICAL);
        typingLabels.addView(makeText("屏蔽我的正在输入状态", 17, INK, Typeface.NORMAL));
        TextView typingDesc = makeText("禁止向对方发送「正在输入…」信号；不影响输入、发消息和查看对方的输入状态。关闭后重启微信恢复。", 12, SUBTLE, Typeface.NORMAL);
        typingDesc.setPadding(0, dp(3), 0, 0);
        typingLabels.addView(typingDesc);
        typingCard.addView(typingLabels, new LinearLayout.LayoutParams(0, -2, 1));
        Switch typingSwitch = new Switch(this);
        typingSwitch.setContentDescription("屏蔽我的正在输入状态");
        typingSwitch.setChecked(TypingStatusSettings.enabled(prefs));
        typingSwitch.setThumbTintList(android.content.res.ColorStateList.valueOf(ACCENT));
        typingSwitch.setOnCheckedChangeListener((v, enabled) -> {
            prefs.edit().putBoolean(TypingStatusSettings.KEY, enabled).apply();
            ((ModuleApp)getApplication()).sync();
        });
        typingCard.addView(typingSwitch);
        typingCard.setOnClickListener(v -> typingSwitch.setChecked(!typingSwitch.isChecked()));
        base.addView(typingCard, new LinearLayout.LayoutParams(-1,-2));

        TextView recallSection = makeText("聊天隐私 · 防止撤回", 19, INK, Typeface.BOLD);
        recallSection.setPadding(0, dp(27), 0, dp(10));
        base.addView(recallSection);
        LinearLayout recallCard = new LinearLayout(this);
        recallCard.setGravity(Gravity.CENTER_VERTICAL);
        recallCard.setPadding(dp(15), dp(16), dp(13), dp(16));
        recallCard.setBackground(makeBg(Color.WHITE, dp(15)));
        LinearLayout recallLabels = new LinearLayout(this);
        recallLabels.setOrientation(LinearLayout.VERTICAL);
        recallLabels.addView(makeText("启用防止消息撤回", 17, INK, Typeface.NORMAL));
        TextView recallDesc = makeText("拦截微信原生撤回处理，保留本地原消息；不保证已撤回的历史消息能恢复。可选插入微信原生灰色撤回提示；启用后重启微信。", 12, SUBTLE, Typeface.NORMAL);
        recallDesc.setPadding(0, dp(3), 0, 0);
        recallLabels.addView(recallDesc);
        recallCard.addView(recallLabels, new LinearLayout.LayoutParams(0, -2, 1));
        Switch recallSwitch = new Switch(this);
        recallSwitch.setContentDescription("启用防止消息撤回");
        recallSwitch.setChecked(AntiRevokeSettings.enabled(prefs));
        recallSwitch.setThumbTintList(android.content.res.ColorStateList.valueOf(ACCENT));
        recallSwitch.setOnCheckedChangeListener((v, enabled) -> {
            prefs.edit().putBoolean(AntiRevokeSettings.KEY, enabled).apply();
            ((ModuleApp)getApplication()).sync();
        });
        recallCard.addView(recallSwitch);
        recallCard.setOnClickListener(v -> recallSwitch.setChecked(!recallSwitch.isChecked()));
        base.addView(recallCard, new LinearLayout.LayoutParams(-1,-2));
        LinearLayout noticeCard=new LinearLayout(this);
        noticeCard.setGravity(Gravity.CENTER_VERTICAL);
        noticeCard.setPadding(dp(15),dp(15),dp(13),dp(15));
        noticeCard.setBackground(makeBg(Color.WHITE,dp(15)));
        LinearLayout noticeLabels=new LinearLayout(this);
        noticeLabels.setOrientation(LinearLayout.VERTICAL);
        noticeLabels.addView(makeText("同时显示撤回提示（原生灰条）",17,INK,Typeface.NORMAL));
        TextView noticeDescription=makeText("撤回时保留原消息，另外通过微信原生消息存储生成『对方尝试撤回了一条消息（已阻止）』提示。需要开启防撤回；无法安全定位原消息时只保留原消息。",12,SUBTLE,Typeface.NORMAL);
        noticeDescription.setPadding(0,dp(3),0,0);
        noticeLabels.addView(noticeDescription);
        noticeCard.addView(noticeLabels,new LinearLayout.LayoutParams(0,-2,1));
        Switch noticeSwitch=new Switch(this);
        noticeSwitch.setContentDescription("显示对方撤回提示");
        noticeSwitch.setChecked(AntiRevokeNoticeSettings.enabled(prefs));
        noticeSwitch.setThumbTintList(android.content.res.ColorStateList.valueOf(ACCENT));
        noticeSwitch.setEnabled(recallSwitch.isChecked());
        recallSwitch.setOnCheckedChangeListener((v, enabled) -> {
            prefs.edit().putBoolean(AntiRevokeSettings.KEY,enabled).apply();
            noticeSwitch.setEnabled(enabled);
            ((ModuleApp)getApplication()).sync();
        });
        noticeSwitch.setOnCheckedChangeListener((v,enabled)->{
            prefs.edit().putBoolean(AntiRevokeNoticeSettings.KEY,enabled).apply();
            ((ModuleApp)getApplication()).sync();
        });
        noticeCard.addView(noticeSwitch);
        noticeCard.setOnClickListener(v->{if(noticeSwitch.isEnabled())noticeSwitch.setChecked(!noticeSwitch.isChecked());});
        LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(-1,-2);
        np.topMargin=dp(6);
        base.addView(noticeCard,np);

        TextView exportSection = makeText("聊天记录导出", 19, INK, Typeface.BOLD);
        exportSection.setPadding(0, dp(27), 0, dp(10));
        base.addView(exportSection);
        LinearLayout exportCard = new LinearLayout(this);
        exportCard.setGravity(Gravity.CENTER_VERTICAL);
        exportCard.setPadding(dp(15), dp(16), dp(13), dp(16));
        exportCard.setBackground(makeBg(Color.WHITE, dp(15)));
        LinearLayout exportLabels = new LinearLayout(this);
        exportLabels.setOrientation(LinearLayout.VERTICAL);
        exportLabels.addView(makeText("聊天记录导出", 17, INK, Typeface.NORMAL));
        exportLabels.addView(makeText("启用后重启微信，在好友或群聊信息页面底部导出 TXT，可选择时间范围和消息范围，固定保存至 Download。", 12, SUBTLE, Typeface.NORMAL));
        exportCard.addView(exportLabels, new LinearLayout.LayoutParams(0, -2, 1));
        Switch exportSwitch = new Switch(this);
        exportSwitch.setContentDescription("聊天记录导出");
        exportSwitch.setChecked(ChatExportHook.enabled(prefs));
        exportSwitch.setThumbTintList(android.content.res.ColorStateList.valueOf(ACCENT));
        exportSwitch.setOnCheckedChangeListener((v, enabled) -> {
            prefs.edit().putBoolean(ChatExportHook.KEY, enabled).apply();
            ((ModuleApp)getApplication()).sync();
        });
        exportCard.addView(exportSwitch);
        exportCard.setOnClickListener(v -> exportSwitch.setChecked(!exportSwitch.isChecked()));
        base.addView(exportCard, new LinearLayout.LayoutParams(-1,-2));

        PriorityChatPanel.append(this,base,prefs);

        connection = makeText("正在连接框架服务…", 13, SUBTLE, Typeface.NORMAL);
        connection.setPadding(0, dp(22), 0, dp(11));
        base.addView(connection);

        Button sync = new Button(this);
        sync.setText("重新同步设置");
        sync.setAllCaps(false);
        sync.setOnClickListener(v -> ((ModuleApp) getApplication()).sync());
        base.addView(sync, new LinearLayout.LayoutParams(-1, dp(48)));

        TextView instructions = makeText("操作说明\n1. 「伪装语音时长」可独立于「语音转发」启用；设置 1–60 秒并保存。\n2. 保存设置后彻底重启微信，新发的语音显示指定时长，实际音频不变。\n3. 原生转发仍可通过长按收到的语音 → 转发 → 选择好友完成。\n\n4. 「屏蔽我的正在输入状态」是独立开关：启用后重启微信，阻止向好友发送输入状态提示。\n\n5. 「防止消息撤回」默认关闭：启用后重启微信，在新收到的消息被撤回时保留原消息。可另行开启「撤回提示」，尝试插入原生灰色系统消息。\n\n此前已验证的功能保持不变。", 13, SUBTLE, Typeface.NORMAL);
        instructions.setLineSpacing(dp(5), 1.0f);
        instructions.setPadding(0, dp(20), 0, 0);
        base.addView(instructions);

        // Optional support; the original QR code is bundled as an offline resource.
        LinearLayout support = new LinearLayout(this);
        support.setOrientation(LinearLayout.VERTICAL);
        support.setGravity(Gravity.CENTER_HORIZONTAL);
        support.setPadding(dp(16), dp(24), dp(16), dp(20));
        support.setBackground(makeBg(Color.WHITE, dp(15)));
        LinearLayout.LayoutParams supportParams = new LinearLayout.LayoutParams(-1, -2);
        supportParams.topMargin = dp(28);
        base.addView(support, supportParams);
        TextView motto = makeText("我的微信我做主", 21, INK, Typeface.BOLD);
        motto.setGravity(Gravity.CENTER);
        support.addView(motto);
        TextView englishMotto = makeText("Make WeChat Yours.", 15, SUBTLE, Typeface.NORMAL);
        englishMotto.setGravity(Gravity.CENTER);
        englishMotto.setPadding(0, dp(5), 0, dp(16));
        support.addView(englishMotto);
        TextView donate = makeText("开发不易，欢迎打赏。", 15, INK, Typeface.NORMAL);
        donate.setGravity(Gravity.CENTER);
        support.addView(donate);
        android.widget.ImageView qr = new android.widget.ImageView(this);
        qr.setImageResource(R.drawable.donate_wechat);
        qr.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
        qr.setAdjustViewBounds(true);
        qr.setContentDescription("微信收款码，点击放大");
        LinearLayout.LayoutParams qrParams = new LinearLayout.LayoutParams(dp(204), -2);
        qrParams.topMargin = dp(14);
        support.addView(qr, qrParams);
        qr.setOnClickListener(v -> {
            android.widget.ImageView full = new android.widget.ImageView(this);
            full.setImageResource(R.drawable.donate_wechat);
            full.setAdjustViewBounds(true);
            full.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
            full.setContentDescription("微信收款码");
            new android.app.AlertDialog.Builder(this).setTitle("微信打赏")
                    .setView(full).setPositiveButton("关闭", null).show();
        });
        TextView supportHint = makeText("点击放大 · 可截图后使用微信扫一扫\n自愿打赏，不影响任何功能。", 12, SUBTLE, Typeface.NORMAL);
        supportHint.setGravity(Gravity.CENTER);
        supportHint.setPadding(0, dp(12), 0, 0);
        support.addView(supportHint);

        setContentView(scroll);
    }

    @Override protected void onStart() {
        super.onStart();
        ((ModuleApp) getApplication()).setCurrentActivity(this);
    }

    @Override protected void onStop() {
        ((ModuleApp) getApplication()).clearCurrentActivity(this);
        super.onStop();
    }

    void updateConnectionStatus(String message) {
        if (connection != null) connection.setText(message);
    }

    /** Each slider persists locally; cross-process sync happens once the gesture ends. */
    private SeekBar addReadAllSlider(LinearLayout parent, String title, String description,
                                     String key, int min, int max, int initial, String suffix) {
        LinearLayout heading = new LinearLayout(this);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        heading.addView(makeText(title, 16, INK, Typeface.NORMAL),
                new LinearLayout.LayoutParams(0, -2, 1));
        TextView number = makeText(initial + suffix, 15, ACCENT, Typeface.BOLD);
        heading.addView(number);
        parent.addView(heading);
        SeekBar slider = new SeekBar(this);
        slider.setContentDescription(description + "，范围 " + min + " 到 " + max + suffix);
        slider.setMax(max - min);
        slider.setProgress(initial - min);
        parent.addView(slider, new LinearLayout.LayoutParams(-1, dp(44)));
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                int value = ReadAllSettings.clamp(progress + min, min, max);
                number.setText(value + suffix);
                if (fromUser) {
                    prefs.edit().putInt(key, value).apply();
                    if (!bar.isPressed()) ((ModuleApp) getApplication()).sync();
                }
            }
            @Override public void onStartTrackingTouch(SeekBar bar) {}
            @Override public void onStopTrackingTouch(SeekBar bar) {
                ((ModuleApp) getApplication()).sync();
            }
        });
        return slider;
    }

    private void addReadAllDivider(LinearLayout parent) {
        View line = new View(this);
        line.setBackgroundColor(Color.rgb(237, 240, 239));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(1));
        lp.topMargin = dp(6);
        lp.bottomMargin = dp(12);
        parent.addView(line, lp);
    }

    private TextView makeText(String value, int size, int color, int typefaceStyle) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setTypeface(Typeface.DEFAULT, typefaceStyle);
        return view;
    }

    private android.graphics.drawable.GradientDrawable makeBg(int color, int radius) {
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(radius);
        return bg;
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
