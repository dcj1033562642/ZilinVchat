package io.github.zilinhero.zilinvchat;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

/** Preview is local; changes are published only on Save. */
final class ReadAllAppearanceEditor {
    private final MainActivity a;
    private final SharedPreferences prefs;
    private final Runnable saved;
    private final LinearLayout body,controls;
    private final FrameLayout stage;
    private final TextView sample;
    private final Spinner presets,contents;
    private final SeekBar[] bars=new SeekBar[5];
    private final TextView[] values=new TextView[5];
    private final String[] names={"圆角","背景不透明度","边框宽度","阴影高度","背景模糊强度"};
    private final String[] units={" dp","%"," dp"," dp"," dp"};
    private final int[] limits={64,100,8,24,32};
    private final EditText fill,border,ink;
    private boolean night,binding;
    private int mode;
    private String lastRender="";
    private final PreviewRenderScheduler preview=new PreviewRenderScheduler(this::render);
    static void show(MainActivity a,SharedPreferences p,boolean night,Runnable saved){new ReadAllAppearanceEditor(a,p,night,saved).show();}
    private ReadAllAppearanceEditor(MainActivity activity,SharedPreferences p,boolean dark,Runnable callback){
        a=activity;prefs=p;night=dark;saved=callback;
        body=column();body.setPadding(dp(20),dp(8),dp(20),dp(16));
        body.addView(text("预览使用示例聊天内容；大小超过100%时按100%预览。保存后重启微信生效。",13,a.subtleColor()));
        stage=new FrameLayout(a);stage.setClipChildren(false);stage.setClipToPadding(false);
        TextView backdrop=text("●  示例联系人   最近的聊天消息\n◆  文件传输助手   图片与文字\n■  工作群   新消息提醒",14,0xff808080);backdrop.setGravity(Gravity.CENTER_VERTICAL);backdrop.setPadding(dp(8),0,dp(8),0);stage.addView(backdrop,new FrameLayout.LayoutParams(-1,-1));
        sample=text("全部已读",11,0xffffffff);sample.setSingleLine(true);sample.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(dp(88),dp(34),Gravity.CENTER);stage.addView(sample,lp);body.addView(stage,new LinearLayout.LayoutParams(-1,dp(100)));
        Switch darkToggle=new Switch(a);darkToggle.setText("深色预览");darkToggle.setChecked(night);body.addView(darkToggle);darkToggle.setOnCheckedChangeListener((v,b)->{night=b;preview.renderNow();});
        body.addView(text("外观预设",14,a.inkColor()));body.addView(text("真实模糊需 Android 12 及以上；建议整体不透明度100%。不支持时回退仿玻璃。",12,a.subtleColor()));presets=spinner(ReadAllAppearance.LABELS);body.addView(presets);
        body.addView(text("显示内容",14,a.inkColor()));contents=spinner(ReadAllAppearance.CONTENT);body.addView(contents);
        controls=column();body.addView(controls);
        for(int i=0;i<bars.length;i++){final int j=i;values[i]=text(names[i],13,a.inkColor());controls.addView(values[i]);bars[i]=new SeekBar(a);bars[i].setMax(limits[i]);bars[i].setContentDescription(names[i]);controls.addView(bars[i]);bars[i].setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int v,boolean fromUser){values[j].setText(names[j]+" · "+v+units[j]);if(!binding)preview.request();}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}});}
        fill=colorInput(controls,"背景颜色（留空使用预设）");border=colorInput(controls,"边框颜色（留空使用预设）");ink=colorInput(body,"图标与文字颜色（留空自动）");
        TextWatcher watcher=new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int after){}public void onTextChanged(CharSequence s,int st,int before,int c){if(!binding)preview.request();}public void afterTextChanged(Editable e){}};
        fill.addTextChangedListener(watcher);border.addTextChangedListener(watcher);ink.addTextChangedListener(watcher);
        bind(ReadAllAppearanceSettings.read(p));
        presets.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> parent,View v,int pos,long id){if(!binding&&pos!=mode){ReadAllAppearance d=ReadAllAppearance.defaults(pos);bind(new ReadAllAppearance(pos,d.radius,d.opacity,d.stroke,d.elevation,d.blur,contents.getSelectedItemPosition(),d.fill,d.border,ink.getText().toString()));}}public void onNothingSelected(AdapterView<?> p){}});
        contents.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> parent,View v,int pos,long id){if(!binding)preview.request();}public void onNothingSelected(AdapterView<?> p){}});
    }
    private Spinner spinner(String[] labels){Spinner s=new Spinner(a);ArrayAdapter<String> ad=new ArrayAdapter<>(a,android.R.layout.simple_spinner_item,labels);ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);s.setAdapter(ad);return s;}
    private EditText colorInput(LinearLayout parent,String title){parent.addView(text(title,13,a.inkColor()));EditText e=new EditText(a);e.setSingleLine(true);e.setHint("#RRGGBB");e.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(7)});parent.addView(e);return e;}
    private void bind(ReadAllAppearance c){binding=true;mode=c.preset;presets.setSelection(mode);contents.setSelection(c.content);int[] v={c.radius,c.opacity,c.stroke,c.elevation,c.blur};for(int i=0;i<v.length;i++){bars[i].setProgress(v[i]);values[i].setText(names[i]+" · "+v[i]+units[i]);}fill.setText(c.fill);border.setText(c.border);ink.setText(c.ink);controls.setVisibility(mode==0?View.GONE:View.VISIBLE);bars[4].setVisibility(mode==ReadAllAppearance.LIVE_BLUR?View.VISIBLE:View.GONE);values[4].setVisibility(bars[4].getVisibility());binding=false;preview.renderNow();}
    private ReadAllAppearance current(){return new ReadAllAppearance(mode,bars[0].getProgress(),bars[1].getProgress(),bars[2].getProgress(),bars[3].getProgress(),bars[4].getProgress(),contents.getSelectedItemPosition(),fill.getText().toString(),border.getText().toString(),ink.getText().toString());}
    private void render(){ReadAllAppearance c=current();String key=night+":"+c.preset+":"+c.radius+":"+c.opacity+":"+c.stroke+":"+c.elevation+":"+c.blur+":"+c.content+":"+c.fill+":"+c.border+":"+c.ink;if(key.equals(lastRender))return;lastRender=key;
        stage.setBackgroundColor(night?0xff151719:0xffe4e8e8);sample.setAlpha(ReadAllSettings.alphaPercent(prefs)/100f);float scale=Math.min(1f,ReadAllSettings.scalePercent(prefs)/100f);sample.setScaleX(scale);sample.setScaleY(scale);
        FrameLayout.LayoutParams lp=(FrameLayout.LayoutParams)sample.getLayoutParams();lp.width=dp(c.widthDp());lp.height=dp(c.heightDp());sample.setLayoutParams(lp);AppearanceEngine.applyReadAll(sample,c,night);
    }
    private void show(){ScrollView scroll=new ScrollView(a);scroll.addView(body);AlertDialog d=new AlertDialog.Builder(a).setTitle("全部已读 · 按钮外观").setView(scroll).setNegativeButton("取消",null).setNeutralButton("恢复默认",null).setPositiveButton("保存",null).create();d.setOnDismissListener(v->{preview.close();if(sample.getBackground() instanceof LiveBlurBackground)((LiveBlurBackground)sample.getBackground()).dispose();});d.show();d.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->bind(ReadAllAppearance.defaults(0)));d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{if(!valid(ink)|| (mode!=0&&(!valid(fill)|!valid(border))))return;ReadAllAppearance c=current();SharedPreferences.Editor e=prefs.edit();ReadAllAppearanceSettings.write(e,c);e.apply();boolean ok=((ModuleApp)a.getApplication()).sync();Log.i("ZilinVchat","READ_ALL_APPEARANCE_SETTINGS preset="+c.preset+" content="+c.content+" blurDp="+c.blur+" synced="+ok);Toast.makeText(a,ok?"已保存，重启微信生效":"已保存，等待框架同步",Toast.LENGTH_SHORT).show();d.dismiss();saved.run();});Log.i("ZilinVchat","READ_ALL_APPEARANCE_PREVIEW status=opened");}
    private boolean valid(EditText e){boolean ok=NavAppearance.valid(e.getText().toString());if(!ok)e.setError("请输入 #RRGGBB 或留空");return ok;}
    private LinearLayout column(){LinearLayout l=new LinearLayout(a);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private TextView text(String s,int size,int color){TextView t=new TextView(a);t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;}
    private int dp(int v){return Math.round(v*a.getResources().getDisplayMetrics().density);}
}
