package io.github.zilinhero.zilinvchat;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputFilter;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import android.view.View;
import android.view.Gravity;
import android.graphics.Color;
import android.graphics.Typeface;

/** Native module settings panel; management uses explicit, expiring requests. */
final class PriorityChatPanel {
    private final MainActivity activity;
    private final SharedPreferences prefs;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private String activeRequest="";
    private PriorityChatPanel(MainActivity a,SharedPreferences p){activity=a;prefs=p;INK=a.inkColor();SUBTLE=a.subtleColor();ACCENT=a.accentColor();}
    static void append(MainActivity a,LinearLayout parent,SharedPreferences p){new PriorityChatPanel(a,p).build(parent);}
    private int dp(int d){return Math.round(d*activity.getResources().getDisplayMetrics().density);}
    private TextView text(String value,int size,int color){TextView v=new TextView(activity);v.setText(value);v.setTextSize(size);v.setTextColor(color);return v;}
    private final int INK, SUBTLE, ACCENT;
    private void line(LinearLayout panel){View v=new View(activity);v.setBackgroundColor(activity.lineColor());LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(1));lp.topMargin=dp(10);lp.bottomMargin=dp(10);panel.addView(v,lp);}
    private Switch toggle(String title,boolean initial,LinearLayout parent){Switch s=new Switch(activity);s.setText(title);s.setTextColor(INK);s.setTextSize(16);s.setChecked(initial);s.setPadding(0,dp(5),0,dp(5));s.setThumbTintList(new android.content.res.ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},new int[]{ACCENT,Color.LTGRAY}));parent.addView(s,new LinearLayout.LayoutParams(-1,-2));return s;}
    private void sync(){((ModuleApp)activity.getApplication()).sync();}
    private void build(LinearLayout parent){
        TextView section=text("提醒设置",14,SUBTLE);section.setTypeface(Typeface.DEFAULT,Typeface.BOLD);section.setPadding(dp(4),dp(7),0,dp(7));parent.addView(section);
        TextView live=text("此项功能实时生效，无需重启微信。",12,SUBTLE);live.setPadding(0,0,0,dp(10));parent.addView(live);
        LinearLayout panel=new LinearLayout(activity);panel.setOrientation(LinearLayout.VERTICAL);panel.setPadding(dp(15),dp(12),dp(15),dp(12));
        android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();bg.setColor(activity.cardColor());bg.setCornerRadius(dp(15));panel.setBackground(bg);parent.addView(panel,new LinearLayout.LayoutParams(-1,-2));
        PriorityChatSettings cfg=PriorityChatSettings.read(prefs);
        Switch enabled=toggle("启用重要会话提醒",cfg.enabled,panel);
        panel.addView(text("重要会话存在未读消息时持续振动，全部已读即停止。关闭不删除名单。",12,SUBTLE));
        LinearLayout tuning=new LinearLayout(activity);tuning.setOrientation(LinearLayout.VERTICAL);panel.addView(tuning,new LinearLayout.LayoutParams(-1,-2));
        tuning.setVisibility(cfg.enabled?View.VISIBLE:View.GONE);
        enabled.setOnCheckedChangeListener((v,on)->{prefs.edit().putBoolean(PriorityChatSettings.ENABLED,on).apply();tuning.setVisibility(on?View.VISIBLE:View.GONE);sync();});
        line(tuning);tuning.addView(text("提醒间隔（1～120 分钟）",16,INK));
        LinearLayout intervalRow=new LinearLayout(activity);intervalRow.setGravity(Gravity.CENTER_VERTICAL);tuning.addView(intervalRow);
        EditText input=new EditText(activity);input.setSingleLine(true);input.setInputType(InputType.TYPE_CLASS_NUMBER);input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(3)});input.setText(String.valueOf(cfg.minutes));input.setContentDescription("提醒间隔分钟数");intervalRow.addView(input,new LinearLayout.LayoutParams(0,-2,1));intervalRow.addView(text("分钟",14,SUBTLE));
        Button save=new Button(activity);save.setText("保存");intervalRow.addView(save);save.setOnClickListener(v->{try{int m=Integer.parseInt(input.getText().toString());if(m<1||m>120)throw new IllegalArgumentException();prefs.edit().putInt(PriorityChatSettings.MINUTES,m).apply();sync();Toast.makeText(activity,"提醒间隔已保存",Toast.LENGTH_SHORT).show();}catch(Exception ex){input.setError("请输入 1～120 的整数");}});
        tuning.addView(text("修改间隔后重新计时。",12,SUBTLE));line(tuning);
        tuning.addView(text("振动方式",16,INK));RadioGroup group=new RadioGroup(activity);group.setOrientation(RadioGroup.VERTICAL);String[] patterns={"单次振动","连续三次振动","长振动"};int[] ids=new int[3];
        for(int i=0;i<3;i++){RadioButton r=new RadioButton(activity);ids[i]=View.generateViewId();r.setId(ids[i]);r.setText(patterns[i]);r.setTextColor(INK);group.addView(r);}
        group.check(ids[cfg.pattern]);tuning.addView(group);group.setOnCheckedChangeListener((g,id)->{for(int i=0;i<ids.length;i++)if(id==ids[i]){prefs.edit().putInt(PriorityChatSettings.PATTERN,i).apply();sync();break;}});
        line(tuning);Switch mute=toggle("遵循会话消息免打扰",cfg.respectMute,tuning);tuning.addView(text("开启后跳过免打扰会话；始终遵循系统静音和勿扰模式。",12,SUBTLE));mute.setOnCheckedChangeListener((v,on)->{prefs.edit().putBoolean(PriorityChatSettings.MUTE,on).apply();sync();});
        line(panel);Button manage=new Button(activity);manage.setText("管理重要会话");panel.addView(manage,new LinearLayout.LayoutParams(-1,-2));panel.addView(text("在微信聊天信息页添加；此处查看当前登录账号的名单或移除。微信需已启动。",12,SUBTLE));manage.setOnClickListener(v->manage());
        panel.addView(text("需保持框架连接与微信运行；系统深度休眠时提醒可能延迟。",12,SUBTLE));
    }
    private void manage(){
        LinearLayout body=new LinearLayout(activity);body.setOrientation(LinearLayout.VERTICAL);body.setPadding(dp(16),dp(8),dp(16),dp(8));
        ScrollView scroll=new ScrollView(activity);scroll.addView(body);AlertDialog dialog=new AlertDialog.Builder(activity).setTitle("管理重要会话").setView(scroll).setPositiveButton("关闭",null).setNeutralButton("刷新",null).create();
        dialog.setOnDismissListener(d->{PriorityChatBridge.cancel(activeRequest);activeRequest="";});dialog.show();dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->request(dialog,body,null,null));request(dialog,body,null,null);
    }
    private void request(AlertDialog dialog,LinearLayout body,String scope,String remove){
        PriorityChatBridge.cancel(activeRequest);String token=PriorityChatBridge.begin(scope,remove);activeRequest=token;
        body.removeAllViews();body.addView(text("正在向微信请求名单…",14,SUBTLE));
        prefs.edit().putString(PriorityChatSettings.REQUEST,token).apply();
        if(!((ModuleApp)activity.getApplication()).sync()){
            PriorityChatBridge.cancel(token);body.removeAllViews();body.addView(text("框架尚未连接，请从 Vector 打开模块设置后重试。",14,SUBTLE));return;
        }
        long started=android.os.SystemClock.elapsedRealtime();
        handler.postDelayed(new Runnable(){public void run(){
            if(activity.isFinishing()||activity.isDestroyed()||!dialog.isShowing()||!token.equals(activeRequest))return;
            Bundle response=PriorityChatBridge.result(token);
            if(response!=null){PriorityChatBridge.cancel(token);render(dialog,body,response);return;}
            if(android.os.SystemClock.elapsedRealtime()-started>=35_000){PriorityChatBridge.cancel(token);body.removeAllViews();body.addView(text("微信未响应。请确认微信已打开、模块作用域已启用，再点击刷新。移除是否成功请以刷新结果为准。",14,SUBTLE));return;}
            handler.postDelayed(this,400);
        }},400);
    }
    private void render(AlertDialog dialog,LinearLayout body,Bundle reply){
        body.removeAllViews();String error=reply.getString("error");if(error!=null){body.addView(text(error,14,SUBTLE));return;}
        String[] ids=reply.getStringArray("tokens"),labels=reply.getStringArray("labels");String scope=reply.getString("scope");
        if(ids==null||labels==null||ids.length!=labels.length||scope==null){body.addView(text("名单响应无效，请刷新。",14,SUBTLE));return;}
        int total=reply.getInt("total",ids.length);body.addView(text("当前账号 · "+total+" 个重要会话",14,SUBTLE));
        if(ids.length==0)body.addView(text("暂无重要会话，请在微信聊天信息页添加。",14,SUBTLE));
        if(total>ids.length)body.addView(text("本次显示前 "+ids.length+" 项，移除后可刷新。",12,SUBTLE));
        for(int i=0;i<ids.length;i++){
            final String id=ids[i],label=labels[i];LinearLayout row=new LinearLayout(activity);row.setGravity(Gravity.CENTER_VERTICAL);TextView name=text(label,15,INK);row.addView(name,new LinearLayout.LayoutParams(0,-2,1));Button remove=new Button(activity);remove.setText("移除");row.addView(remove);body.addView(row);
            remove.setOnClickListener(v->new AlertDialog.Builder(activity).setTitle("取消重要会话").setMessage(label+"\n仅取消重要会话标记，不删除聊天记录。 ").setNegativeButton("取消",null).setPositiveButton("移除",(d,w)->request(dialog,body,scope,id)).show());
        }
    }
}
