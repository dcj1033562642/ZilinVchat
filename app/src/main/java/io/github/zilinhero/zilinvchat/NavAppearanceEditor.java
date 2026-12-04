package io.github.zilinhero.zilinvchat;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.FrameLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

/** Local preview with explicit save; cancel never changes persisted settings. */
final class NavAppearanceEditor {
    private final MainActivity activity;
    private final SharedPreferences prefs;
    private final Runnable onSaved;
    private final LinearLayout body, sample, nav, controls;
    private final TextView[] tabs=new TextView[4];
    private final Spinner styles;
    private final Switch showLabels;
    private static final String[] LABELS={"微信","通讯录","发现","我"};
    private static final String[] SYMBOLS={"●●","▣","◇","♙"};
    private final SeekBar[] sliders=new SeekBar[6];
    private final TextView[] values=new TextView[6];
    private final String[] names={"圆角", "背景不透明度", "边框宽度", "阴影高度", "按钮间距", "背景模糊强度"};
    private final String[] units={" dp","%"," dp"," dp"," dp"," dp"};
    private final int[] maxima={64,100,8,24,16,32};
    private final EditText fill,border;
    private boolean night, binding;
    private int preset;
    private String lastMaterial="";
    private final PreviewRenderScheduler preview=new PreviewRenderScheduler(this::render);

    static void show(MainActivity a,SharedPreferences p,boolean night,Runnable saved) {
        new NavAppearanceEditor(a,p,night,saved).show();
    }
    private NavAppearanceEditor(MainActivity a,SharedPreferences p,boolean dark,Runnable saved) {
        activity=a;prefs=p;night=dark;onSaved=saved;
        body=column();body.setPadding(dp(20),dp(8),dp(20),dp(16));
        body.addView(text("预览使用示意图标，大小超过100%时按100%预览。保存后重启微信生效。",13,a.subtleColor()));
        sample=column();sample.setPadding(dp(14),dp(16),dp(14),dp(16));sample.setClipChildren(false);sample.setClipToPadding(false);
        nav=new LinearLayout(a);nav.setGravity(Gravity.CENTER);nav.setPadding(0,0,0,0);
         for(int i=0;i<4;i++){tabs[i]=text(SYMBOLS[i]+"\n"+LABELS[i],12,Color.BLACK);tabs[i].setGravity(Gravity.CENTER);nav.addView(tabs[i],new LinearLayout.LayoutParams(0,-1,1));}
        FrameLayout stage=new FrameLayout(a);stage.setClipChildren(false);stage.setClipToPadding(false);
        TextView backdrop=text("●  示例联系人     最近的聊天消息\n◆  文件传输助手  图片与文字\n■  工作群             新消息提醒",14,0xff808080);
        backdrop.setGravity(Gravity.CENTER_VERTICAL);stage.addView(backdrop,new FrameLayout.LayoutParams(-1,-1));
        stage.addView(nav,new FrameLayout.LayoutParams(-1,dp(60),Gravity.BOTTOM));
        sample.addView(stage,new LinearLayout.LayoutParams(-1,dp(94)));body.addView(sample,new LinearLayout.LayoutParams(-1,-2));
        Switch darkSwitch=new Switch(a);darkSwitch.setText("深色预览");darkSwitch.setChecked(night);body.addView(darkSwitch);
        darkSwitch.setOnCheckedChangeListener((b,v)->{night=v;preview.renderNow();});
        showLabels=new Switch(a);showLabels.setText("显示导航文字");showLabels.setChecked(true);body.addView(showLabels);
        showLabels.setOnCheckedChangeListener((b,v)->{if(!binding)preview.request();});
        body.addView(text("外观预设",14,a.inkColor()));
        body.addView(text("真实模糊需 Android 12 及以上；建议整体不透明度100%。不支持时回退仿玻璃。",12,a.subtleColor()));
        styles=new Spinner(a);ArrayAdapter<String> adapter=new ArrayAdapter<>(a,android.R.layout.simple_spinner_item,NavAppearance.LABELS);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);styles.setAdapter(adapter);body.addView(styles,new LinearLayout.LayoutParams(-1,-2));
        controls=column();body.addView(controls);
        for(int i=0;i<6;i++) {
            final int idx=i;values[i]=text(names[i],13,a.inkColor());controls.addView(values[i]);
            SeekBar bar=new SeekBar(a);sliders[i]=bar;bar.setMax(maxima[i]);bar.setContentDescription(names[i]);controls.addView(bar,new LinearLayout.LayoutParams(-1,-2));
            bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
                @Override public void onProgressChanged(SeekBar b,int v,boolean fromUser){values[idx].setText(names[idx]+" · "+v+units[idx]);if(!binding)preview.request();}
                @Override public void onStartTrackingTouch(SeekBar b){}
                @Override public void onStopTrackingTouch(SeekBar b){}
            });
        }
        fill=colorInput("背景颜色（留空跟随深浅模式）");border=colorInput("边框颜色（留空跟随深浅模式）");
        TextWatcher watcher=new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int after){} public void onTextChanged(CharSequence s,int st,int before,int c){if(!binding)preview.request();}public void afterTextChanged(Editable e){}};
        fill.addTextChangedListener(watcher);border.addTextChangedListener(watcher);
        bind(NavAppearanceSettings.read(p));
        styles.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onItemSelected(AdapterView<?> parent,View v,int position,long id){if(!binding&&position!=preset)bind(NavAppearance.defaults(position).withLabels(showLabels.isChecked()));}
            public void onNothingSelected(AdapterView<?> parent){}
        });
    }
    private EditText colorInput(String title){controls.addView(text(title,13,activity.inkColor()));EditText e=new EditText(activity);e.setSingleLine(true);e.setHint("#RRGGBB");e.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(7)});controls.addView(e,new LinearLayout.LayoutParams(-1,-2));return e;}
    private void bind(NavAppearance a){binding=true;showLabels.setChecked(a.showLabels);preset=a.preset;styles.setSelection(preset);int[] v={a.radius,a.opacity,a.stroke,a.elevation,a.gap,a.blurDp};for(int i=0;i<6;i++){sliders[i].setProgress(v[i]);values[i].setText(names[i]+" · "+v[i]+units[i]);}fill.setText(a.fill);border.setText(a.border);controls.setVisibility(preset==0?View.GONE:View.VISIBLE);boolean split=preset==NavAppearance.SPLIT;sliders[3].setVisibility(split?View.GONE:View.VISIBLE);values[3].setVisibility(split?View.GONE:View.VISIBLE);sliders[4].setVisibility(split?View.VISIBLE:View.GONE);values[4].setVisibility(split?View.VISIBLE:View.GONE);boolean blur=preset==NavAppearance.LIVE_BLUR;sliders[5].setVisibility(blur?View.VISIBLE:View.GONE);values[5].setVisibility(blur?View.VISIBLE:View.GONE);binding=false;preview.renderNow();}
    private NavAppearance current(){return new NavAppearance(preset,sliders[0].getProgress(),sliders[1].getProgress(),sliders[2].getProgress(),sliders[3].getProgress(),sliders[4].getProgress(),fill.getText().toString(),border.getText().toString(),showLabels.isChecked(),sliders[5].getProgress());}
    private void render(){sample.setBackgroundColor(night?0xff151719:0xffe4e8e8);NavAppearance c=current();nav.setAlpha(FloatingNavSettings.alphaPercent(prefs)/100f);String key=night+":"+c.preset+":"+c.radius+":"+c.opacity+":"+c.stroke+":"+c.elevation+":"+c.gap+":"+c.blurDp+":"+c.fill+":"+c.border;if(!key.equals(lastMaterial)){lastMaterial=key;AppearanceEngine.applyNavigation(nav,c,night);}float scale=FloatingNavSettings.scalePercent(prefs)/100f; // avoid clipping the dialog for oversized settings
        nav.setScaleX(Math.min(1f,scale));nav.setScaleY(Math.min(1f,scale));
        for(int i=0;i<4;i++){tabs[i].setText(SYMBOLS[i]+(showLabels.isChecked()?"\n"+LABELS[i]:""));tabs[i].setTextSize(showLabels.isChecked()?12:20);tabs[i].setTextColor(i==0?0xff07c160:night?0xffeeeeee:0xff222222);}
    }
    private void show(){ScrollView scroll=new ScrollView(activity);scroll.addView(body);AlertDialog dialog=new AlertDialog.Builder(activity).setTitle("导航栏外观").setView(scroll).setNegativeButton("取消",null).setNeutralButton("恢复默认",null).setPositiveButton("保存",null).create();dialog.setOnDismissListener(v->{preview.close();if(nav.getBackground() instanceof LiveBlurBackground)((LiveBlurBackground)nav.getBackground()).dispose();});dialog.show();dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->bind(NavAppearance.defaults(0)));dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
        if(preset!=0){boolean f=NavAppearance.valid(fill.getText().toString()),b=NavAppearance.valid(border.getText().toString());if(!f)fill.setError("请输入 #RRGGBB 或留空");if(!b)border.setError("请输入 #RRGGBB 或留空");if(!f||!b)return;}
        NavAppearance config=current();SharedPreferences.Editor editor=prefs.edit();NavAppearanceSettings.write(editor,config);editor.apply();boolean ok=((ModuleApp)activity.getApplication()).sync();Log.i("ZilinVchat","NAV_APPEARANCE_SETTINGS preset="+config.preset+" showLabels="+config.showLabels+" blurDp="+config.blurDp+" synced="+ok);Toast.makeText(activity,ok?"已保存，重启微信生效":"已保存，等待框架同步",Toast.LENGTH_SHORT).show();dialog.dismiss();onSaved.run();});Log.i("ZilinVchat","NAV_APPEARANCE_PREVIEW status=opened");}
    private LinearLayout column(){LinearLayout v=new LinearLayout(activity);v.setOrientation(LinearLayout.VERTICAL);return v;}
    private TextView text(String s,int sp,int c){TextView t=new TextView(activity);t.setText(s);t.setTextSize(sp);t.setTextColor(c);return t;}
    private int dp(int v){return Math.round(v*activity.getResources().getDisplayMetrics().density);}
}
