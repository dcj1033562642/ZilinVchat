package io.github.zilinhero.zilinvchat;

import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.StateListDrawable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.TextAppearanceSpan;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.ImageView;
import java.lang.reflect.Method;
import java.util.WeakHashMap;
import java.util.HashSet;
import java.util.Set;

/** Chat list customization scoped to the exact-build adapter and row layout. */
final class ChatListCustomization {
    static final String TAG = "ZilinChatList";
    static final String[] KEYS = {"chat_hide_divider", "chat_hide_pinned_background", "chat_hide_wecom_label", "chat_hide_preview"};
    static final String[] TITLES = {"隐藏会话分割线", "隐藏置顶会话灰色背景", "隐藏企业微信标识", "隐藏最后一条消息预览"};
    static final String[] DESCRIPTIONS = {"隐藏横线，保留原有高度", "仅浅色模式，保留按压反馈", "仅移除已识别的橙色 @企业名称后缀", "隐藏摘要，保留昵称、时间和状态图标"};
    private static final String LIST = "com.tencent.mm.ui.conversation.ConversationListView";
    private static final String ROW = "com.tencent.mm.ui.conversation.ConversationFolderItemView";
    private final ChatListCompatibility mapping;
    static final String HEIGHT_KEY="chat_row_height_percent", AVATAR_KEY="chat_avatar_size_percent";

    private final boolean divider, pinned, wecom, preview;
    private final int heightPercent, avatarPercent;
    static int percent(SharedPreferences p,String key) {return p==null?100:Math.max(50,Math.min(150,p.getInt(key,100)));}
    private final WeakHashMap<View, State> states = new WeakHashMap<>();
    private final Set<String> reported = new HashSet<>();
    private final Method getText, setText;
    static boolean enabled(SharedPreferences p, int i) { return p != null && p.getBoolean(KEYS[i], false); }
    ChatListCustomization(SharedPreferences p, ClassLoader cl, ChatListCompatibility mapping) throws ReflectiveOperationException {
        if(mapping==null)throw new IllegalArgumentException("Unknown build");
        this.mapping=mapping;
        divider = enabled(p,0); pinned = enabled(p,1); wecom = enabled(p,2); preview=enabled(p,3); heightPercent=percent(p,HEIGHT_KEY); avatarPercent=percent(p,AVATAR_KEY);
        Class<?> text = Class.forName("com.tencent.mm.ui.base.NoMeasuredTextView", false, cl);
        getText = text.getMethod("getText");
        setText = text.getMethod("setText", CharSequence.class);
    }
    boolean active() { return divider || pinned || wecom || preview || heightPercent!=100 || avatarPercent!=100; }
    String config() { return "divider="+divider+" pinned="+pinned+" wecom="+wecom+" preview="+preview+" height="+heightPercent+" avatar="+avatarPercent; }
    private final WeakHashMap<View, Boolean> verifiedLists = new WeakHashMap<>();
    boolean target(View parent) {
        if (parent == null || !LIST.equals(parent.getClass().getName()) || parent.getId()!=mapping.list) return false;
        Boolean known=verifiedLists.get(parent); if(known!=null)return known;
        try { boolean ok=parent.getContext().getPackageManager().getPackageInfo("com.tencent.mm",0).getLongVersionCode()==mapping.versionCode; verifiedLists.put(parent,ok); return ok; }
        catch (Throwable e) { return false; }
    }
    void reportBinding(String path, View view) {
        once("BIND_OBSERVED path="+path+" class="+(view==null?"null":view.getClass().getName())+" id="+(view==null?"null":Integer.toHexString(view.getId())));
    }
    boolean acceptsRecyclerRow(View view) { return row(view); }
    private boolean row(View v) { return v != null && ROW.equals(v.getClass().getName()) && v.getId()==mapping.row; }
    private static final class State {
        Drawable bg; Drawable replacement;
        int left, top, right, bottom;
        Float dividerAlpha;
        CharSequence originalName;
        String changedName;
        LayoutState layout;
    }
    private void once(String s) { if(reported.size()<40 && reported.add(s)) Log.i(TAG,s); }
    void restore(View v) {
        if (!row(v)) return;
        State s=states.remove(v);
        if(s==null)return;
        if(s.layout!=null)try {restoreLayout(v,s.layout);}catch(Throwable e){once("RESTORE_LAYOUT_FAILED "+e.getClass().getSimpleName());}
        try { if(s.replacement!=null && v.getBackground()==s.replacement) { v.setBackground(s.bg); v.setPadding(s.left,s.top,s.right,s.bottom); } }
        catch(Throwable e){once("RESTORE_BG_FAILED "+e.getClass().getSimpleName());}
        try { View line=v.findViewById(mapping.divider); if(line!=null && s.dividerAlpha!=null)line.setAlpha(s.dividerAlpha); }
        catch(Throwable e){once("RESTORE_DIVIDER_FAILED "+e.getClass().getSimpleName());}
        try { View nick=v.findViewById(mapping.nick); if(nick!=null && s.originalName!=null && s.changedName!=null) {
            Object text=getText.invoke(nick); if(text instanceof CharSequence && s.changedName.contentEquals((CharSequence)text))setText.invoke(nick,s.originalName);
        }} catch(Throwable e){once("RESTORE_NAME_FAILED "+e.getClass().getSimpleName());}
    }
    void apply(View v) {
        if(!row(v))return;
        once("COMPAT_ROW_MATCH versionCode="+mapping.versionCode);
        // A recycled row is restored before the adapter binds it. Avoid stacking changes.
        if(states.containsKey(v))return;
        State s=new State(); states.put(v,s);
        if(divider)try {
            View line=v.findViewById(mapping.divider);
            if(line!=null){ s.dividerAlpha=line.getAlpha(); line.setAlpha(0f); once("DIVIDER_APPLIED"); }
        }catch(Throwable e){once("DIVIDER_FAILED "+e.getClass().getSimpleName());}
        if(pinned)try {
            int night=v.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
            Drawable bg=v.getBackground();
            Drawable curr=bg==null?null:bg.getCurrent();
            if(night==Configuration.UI_MODE_NIGHT_NO && bg instanceof StateListDrawable && curr instanceof ColorDrawable && ((ColorDrawable)curr).getColor()==0xffededed && !v.isPressed() && !v.isSelected()){
                s.bg=bg; s.left=v.getPaddingLeft(); s.top=v.getPaddingTop(); s.right=v.getPaddingRight(); s.bottom=v.getPaddingBottom();
                Drawable.ConstantState cs=bg.getConstantState();
                if(cs!=null){
                    StateListDrawable replacement=new StateListDrawable();
                    replacement.addState(new int[]{android.R.attr.state_pressed},cs.newDrawable(v.getResources()).mutate());
                    replacement.addState(new int[]{android.R.attr.state_focused},cs.newDrawable(v.getResources()).mutate());
                    replacement.addState(new int[]{android.R.attr.state_selected},cs.newDrawable(v.getResources()).mutate());
                    replacement.addState(new int[0],new ColorDrawable(Color.WHITE));
                    s.replacement=replacement; v.setBackground(replacement); v.setPadding(s.left,s.top,s.right,s.bottom); once("PINNED_APPLIED_LIGHT");
                } else once("PINNED_SKIP_NO_CONSTANT_STATE");
            } else if(night==Configuration.UI_MODE_NIGHT_YES){once("PINNED_SKIP_DARK_UNVERIFIED");}
        }catch(Throwable e){once("PINNED_FAILED "+e.getClass().getSimpleName());}
        if(preview || heightPercent!=100 || avatarPercent!=100)try {applyLayout(v,s);}catch(Throwable e){once("LAYOUT_FAILED "+e.getClass().getSimpleName()); if(s.layout!=null)try {restoreLayout(v,s.layout);s.layout=null;}catch(Throwable ignored){}}
        if(wecom)try {
            View nick=v.findViewById(mapping.nick);
            if(nick==null || !getText.getDeclaringClass().isInstance(nick))return;
            Object value=getText.invoke(nick);
            if(!(value instanceof Spanned))return;
            Spanned text=(Spanned)value;
            for(TextAppearanceSpan span:text.getSpans(0,text.length(),TextAppearanceSpan.class)){
                int start=text.getSpanStart(span),end=text.getSpanEnd(span);
                if(start<0 || end<=start || end>text.length())continue;
                ColorStateList colors=span.getTextColor();
                int color=colors==null?0:colors.getColorForState(nick.getDrawableState(),colors.getDefaultColor());
                int r=Color.red(color),g=Color.green(color),b=Color.blue(color);
                boolean orange=colors!=null && Color.alpha(color)>0 && r>=180 && g>=70 && g<=220 && r-g>=20 && g-b>=15;
                int at=start; while(at<end && Character.isWhitespace(text.charAt(at)))at++;
                if(at<end && text.charAt(at)!='@' && at>0 && text.charAt(at-1)=='@')at--;
                boolean atSign=at<end && text.charAt(at)=='@';
                boolean suffix=true; for(int j=end;j<text.length();j++)if(!Character.isWhitespace(text.charAt(j)))suffix=false;
                if(!orange || !atSign || !suffix || at==0)continue;
                int cut=at; while(cut>0 && Character.isWhitespace(text.charAt(cut-1)))cut--;
                if(cut==0)continue;
                SpannableStringBuilder changed=new SpannableStringBuilder(text); changed.delete(cut,changed.length());
                s.originalName=new android.text.SpannedString(text); s.changedName=changed.toString();
                setText.invoke(nick,changed); once("WECOM_APPLIED"); break;
            }
        }catch(Throwable e){once("WECOM_FAILED "+e.getClass().getSimpleName());}
    }
    private static final class LayoutState {
        int innerH, innerMin, avatarW, avatarH, boxW, boxH, targetHeight;
        int columnGravity, titleGravity, bottomVisibility, statusIndex, statusGravity;
        ViewGroup.LayoutParams statusParams;
        boolean movedStatus, hidPreview, resized;
    }
    private static ViewGroup parent(View v) {return v!=null && v.getParent() instanceof ViewGroup?(ViewGroup)v.getParent():null;}
    private static int dp(View v,float n){return Math.round(n*v.getResources().getDisplayMetrics().density);}
    private static void dimensions(View v,int w,int h){ViewGroup.LayoutParams lp=v.getLayoutParams();if(lp.width!=w||lp.height!=h){lp.width=w;lp.height=h;v.setLayoutParams(lp);}}
    private static int scale(int x,int p){return Math.max(1,Math.round(x*p/100f));}
    private void applyLayout(View row,State state) {
        View inner=row.findViewById(mapping.inner), avatar=row.findViewById(mapping.avatar), title=row.findViewById(mapping.title), summary=row.findViewById(mapping.preview), time=row.findViewById(mapping.time);
        ViewGroup box=parent(avatar), column=parent(title), previewBox=parent(summary), bottom=parent(previewBox);
        if(!(inner instanceof LinearLayout) || !(avatar instanceof ImageView) || !(box instanceof RelativeLayout) || parent(box)!=inner || !(title instanceof LinearLayout) || !(column instanceof LinearLayout) || !(previewBox instanceof LinearLayout) || !(bottom instanceof LinearLayout) || parent(bottom)!=column || parent(time)!=title || bottom.getChildCount()!=2 || bottom.getChildAt(0)!=previewBox || !(bottom.getChildAt(1) instanceof LinearLayout)) {once("LAYOUT_SKIP_STRUCTURE");return;}
        LinearLayout titleRow=(LinearLayout)title, textColumn=(LinearLayout)column, status=(LinearLayout)bottom.getChildAt(1);
        ViewGroup.LayoutParams il=inner.getLayoutParams(), al=avatar.getLayoutParams(), bl=box.getLayoutParams();
        if(il==null||al==null||bl==null||al.width<=0||al.height<=0||bl.width<=0||bl.height<=0||inner.getMinimumHeight()<=0){once("LAYOUT_SKIP_SIZE");return;}
        LayoutState ls=new LayoutState();state.layout=ls;
        ls.innerH=il.height;ls.innerMin=inner.getMinimumHeight();ls.avatarW=al.width;ls.avatarH=al.height;ls.boxW=bl.width;ls.boxH=bl.height;
        ls.columnGravity=textColumn.getGravity();ls.titleGravity=titleRow.getGravity();ls.bottomVisibility=bottom.getVisibility();ls.statusIndex=bottom.indexOfChild(status);ls.statusGravity=status.getGravity();ls.statusParams=status.getLayoutParams();
        int aw=scale(ls.avatarW,avatarPercent),ah=scale(ls.avatarH,avatarPercent);
        int bw=aw+Math.max(0,ls.boxW-ls.avatarW),bh=ah+Math.max(0,ls.boxH-ls.avatarH);
        if(preview){
            // Move only the native status-icon container into the title row, preserving all its child views.
            // Restore the original hierarchy before the next adapter bind.
            LinearLayout.LayoutParams moved=new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,ViewGroup.LayoutParams.WRAP_CONTENT);
            moved.gravity=Gravity.CENTER_VERTICAL; moved.leftMargin=dp(row,4);
            bottom.removeView(status);
            try {titleRow.addView(status,titleRow.indexOfChild(time),moved);ls.movedStatus=true;}
            catch(RuntimeException | Error error){bottom.addView(status,ls.statusIndex,ls.statusParams);throw error;}
            status.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
            ls.hidPreview=true;bottom.setVisibility(View.GONE);
            textColumn.setGravity((ls.columnGravity & ~Gravity.VERTICAL_GRAVITY_MASK)|Gravity.CENTER_VERTICAL);
            titleRow.setGravity((ls.titleGravity & ~Gravity.VERTICAL_GRAVITY_MASK)|Gravity.CENTER_VERTICAL);
            once("PREVIEW_APPLIED");
        }
        if(heightPercent!=100 || avatarPercent!=100){
            ls.resized=true;
            dimensions(avatar,aw,ah);dimensions(box,bw,bh);
            int titleHeight=Math.round(ls.innerMin*0.36f);
            int summaryHeight=preview?0:Math.round(ls.innerMin*0.31f);
            // Use the verified native row minimum as baseline, not the previous recycled measurement.
            int floor=Math.max(bh+dp(row,4),titleHeight+summaryHeight+dp(row,4));
            int requested=scale(ls.innerMin,heightPercent), actual=Math.max(requested,floor);
            if(heightPercent==100 && avatarPercent<=100)actual=ls.innerMin;
            ls.targetHeight=actual;
            inner.setMinimumHeight(actual);dimensions(inner,il.width,actual);
            once("HEIGHT_APPLIED base="+ls.innerMin+" requested="+requested+" actual="+actual);
            if(actual>requested)once("HEIGHT_CLAMPED");
            once("AVATAR_APPLIED base="+ls.avatarW+"x"+ls.avatarH+" actual="+aw+"x"+ah);
        }
    }
    // Only rows that were already verified and modified by the scoped adapter hook.
    int desiredOuterHeight(View row) {
        if(!row(row))return 0;
        State s=states.get(row);
        if(s==null || s.layout==null || !s.layout.resized)return 0;
        // Expanded folder rows contain an extra native control: do not force their total height.
        View folderExtra=row.findViewById(mapping.folderExtra);
        if(folderExtra!=null && folderExtra.getVisibility()==View.VISIBLE){once("OUTER_SKIP_EXPANDED_FOLDER");return 0;}
        return s.layout.targetHeight;
    }
    boolean needsHeightHook(){return heightPercent!=100 || avatarPercent!=100;}
    void reportOuterMeasure(String status,int oldHeight,int target,View row){
        if(row.getMeasuredHeight()!=target)once("OUTER_MEASURE_MISMATCH "+status+" target="+target+" measured="+row.getMeasuredHeight());
        else if(mapping.versionCode==3220L)once("OUTER_MEASURE_OK "+status+" target="+target+" measured="+row.getMeasuredHeight());
    }
    void reportOuterError(String message){once(message);}
    private void restoreLayout(View row,LayoutState ls){
        View inner=row.findViewById(mapping.inner), avatar=row.findViewById(mapping.avatar), title=row.findViewById(mapping.title), summary=row.findViewById(mapping.preview);
        ViewGroup box=parent(avatar), column=parent(title), bottom=parent(parent(summary));
        if(ls.movedStatus && title instanceof LinearLayout && bottom instanceof LinearLayout){
            LinearLayout tr=(LinearLayout)title;
            // Identify the moved container by a known native status icon; no text inspection.
            View icon=row.findViewById(mapping.statusIcon);ViewGroup status=parent(icon);
            if(status instanceof LinearLayout && parent(status)==tr){tr.removeView(status);bottom.addView(status,Math.min(ls.statusIndex,bottom.getChildCount()),ls.statusParams);((LinearLayout)status).setGravity(ls.statusGravity);}
        }
        if(ls.hidPreview){if(bottom!=null)bottom.setVisibility(ls.bottomVisibility);if(column instanceof LinearLayout)((LinearLayout)column).setGravity(ls.columnGravity);if(title instanceof LinearLayout)((LinearLayout)title).setGravity(ls.titleGravity);}
        if(ls.resized){if(inner!=null){inner.setMinimumHeight(ls.innerMin);dimensions(inner,inner.getLayoutParams().width,ls.innerH);}if(avatar!=null)dimensions(avatar,ls.avatarW,ls.avatarH);if(box!=null)dimensions(box,ls.boxW,ls.boxH);}
    }

}
