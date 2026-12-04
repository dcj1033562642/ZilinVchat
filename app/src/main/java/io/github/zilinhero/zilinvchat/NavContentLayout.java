package io.github.zilinhero.zilinvchat;

import android.graphics.Rect;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;

/** Repair only the verified native four-tab row. Keep native icons, labels, badges and listeners. */
final class NavContentLayout {
    private static final String TAG="ZilinVchat";
    private NavContentLayout() {}

    private static final class Row {
        final LinearLayout view;
        final RelativeLayout[] tabs=new RelativeLayout[4];
        final TextView[] labels=new TextView[4];
        Row(LinearLayout view) { this.view=view; }
    }

    private static Row find(View bar) {
        if (!(bar instanceof ViewGroup)) return null;
        ViewGroup group=(ViewGroup)bar;
        Row result=null;
        for(int i=0;i<group.getChildCount();i++) {
            View child=group.getChildAt(i);
            if (!(child instanceof LinearLayout)) continue;
            LinearLayout row=(LinearLayout)child;
            if(row.getOrientation()!=LinearLayout.HORIZONTAL || row.getChildCount()!=4
                    || row.getVisibility()!=View.VISIBLE || row.getWidth()*4L<bar.getWidth()*3L) continue;
            Row candidate=new Row(row);
            boolean ok=true;
            for(int j=0;j<4;j++) {
                View tab=row.getChildAt(j);
                if(!(tab instanceof RelativeLayout)||!tab.isClickable()||tab.getVisibility()!=View.VISIBLE) {ok=false;break;}
                candidate.tabs[j]=(RelativeLayout)tab;
                candidate.labels[j]=findLabel(candidate.tabs[j]);
                if(candidate.labels[j]==null || tab.getLayoutParams()==null) {ok=false;break;}
            }
            if(!ok||row.getLayoutParams()==null) continue;
            if(result!=null) return null; // Ambiguous layout: do not guess.
            result=candidate;
        }
        return result;
    }

    private static TextView findLabel(RelativeLayout tab) {
        TextView result=null;
        for(int i=0;i<tab.getChildCount();i++) {
            View v=tab.getChildAt(i);
            if(!(v instanceof LinearLayout)) continue;
            LinearLayout content=(LinearLayout)v;
            if(content.getOrientation()!=LinearLayout.VERTICAL) continue;
            boolean hasIcon=false;
            TextView label=null;
            for(int j=0;j<content.getChildCount();j++) {
                View child=content.getChildAt(j);
                if(child instanceof TextView) {
                    if(label!=null) {label=null;break;}
                    label=(TextView)child;
                } else if(child instanceof ViewGroup) {
                    ViewGroup icons=(ViewGroup)child;
                    for(int k=0;k<icons.getChildCount();k++) {
                        if(icons.getChildAt(k).getClass().getName().endsWith(".TabIconView")) hasIcon=true;
                    }
                }
            }
            if(hasIcon&&label!=null) {if(result!=null)return null;result=label;}
        }
        return result;
    }

    /** Returns true only when a layout pass has been requested. */
    static boolean repair(View bar, boolean report) {
        Row r=find(bar);
        if(r==null) {
            if(report)Log.i(TAG,"NAV_CONTENT_LAYOUT status=unsupported_structure");
            return false;
        }
        LinearLayout row=r.view;
        int required=0;
        for(TextView label:r.labels) {
            // Label -> content column -> tab -> row. Use local layout coordinates, not scaled screen pixels.
            View content=(View)label.getParent();
            View tab=(View)content.getParent();
            required=Math.max(required,tab.getTop()+content.getTop()+label.getBottom());
        }
        int rowHeight=NavLayerRules.availableHeight(bar.getHeight(),bar.getPaddingTop(),bar.getPaddingBottom(),verticalMargins(row));
        // The floating bar owns its own bottom margin. A stale native vertical inset must not
        // consume the content area, but only drop it if doing so can accommodate the native label.
        boolean clearVerticalPadding=rowHeight<required && required<=NavLayerRules.availableHeight(bar.getHeight(),0,0,verticalMargins(row));
        if(clearVerticalPadding)rowHeight=NavLayerRules.availableHeight(bar.getHeight(),0,0,verticalMargins(row));
        if(rowHeight<=0||rowHeight<required) {
            if(report)Log.i(TAG,"NAV_CONTENT_LAYOUT status=insufficient_space rowH="+row.getHeight()+" available="+rowHeight+" required="+required);
            return false;
        }
        int[] tabHeights=new int[4];
        for(int j=0;j<4;j++) {
            tabHeights[j]=NavLayerRules.availableHeight(rowHeight,row.getPaddingTop(),row.getPaddingBottom(),verticalMargins(r.tabs[j]));
            View content=(View)r.labels[j].getParent();
            if(tabHeights[j]<content.getHeight() || tabHeights[j]<=0) {
                if(report)Log.i(TAG,"NAV_CONTENT_LAYOUT status=insufficient_tab_space index="+j);
                return false;
            }
        }
        boolean changed=false;
        if(clearVerticalPadding) {
            if(bar.isPaddingRelative())bar.setPaddingRelative(bar.getPaddingStart(),0,bar.getPaddingEnd(),0);
            else bar.setPadding(bar.getPaddingLeft(),0,bar.getPaddingRight(),0);
            changed=true;
        }
        int oldHeight=row.getHeight();
        changed|=setHeight(row,rowHeight);
        for(int j=0;j<4;j++)changed|=setHeight(r.tabs[j],tabHeights[j]);
        if(changed) {
            bar.requestLayout();
            Log.i(TAG,"NAV_CONTENT_LAYOUT status=requested oldRowH="+oldHeight+" targetRowH="+rowHeight+" barH="+bar.getHeight()+" labelBottom="+required+" clearedVerticalPadding="+clearVerticalPadding);
        }
        return changed;
    }

    private static boolean setHeight(View v,int target) {
        ViewGroup.LayoutParams p=v.getLayoutParams();
        if(v.getHeight()==target || p.height==target)return false;
        p.height=target;
        v.setLayoutParams(p);
        return true;
    }

    private static int verticalMargins(View v) {
        ViewGroup.LayoutParams p=v.getLayoutParams();
        if(!(p instanceof ViewGroup.MarginLayoutParams))return 0;
        ViewGroup.MarginLayoutParams m=(ViewGroup.MarginLayoutParams)p;
        return Math.max(0,m.topMargin)+Math.max(0,m.bottomMargin);
    }

    private static View findIconGroup(TextView label) {
        if (!(label.getParent() instanceof LinearLayout)) return null;
        LinearLayout column=(LinearLayout)label.getParent();
        View found=null;
        for(int i=0;i<column.getChildCount();i++) {
            View v=column.getChildAt(i);
            if(!(v instanceof ViewGroup))continue;
            ViewGroup g=(ViewGroup)v;
            for(int j=0;j<g.getChildCount();j++)if(g.getChildAt(j).getClass().getName().endsWith(".TabIconView")) {
                if(found!=null)return null;
                found=v;
            }
        }
        return found;
    }

    /** Keep the native layout and touch targets. INVISIBLE preserves measurement; move icon + badges together. */
    static void hideLabels(View bar, boolean report) {
        Row r=find(bar); if(r==null)return;
        View[] icons=new View[4]; float[] translations=new float[4];
        for(int i=0;i<4;i++) {
            TextView label=r.labels[i]; View content=(View)label.getParent();
            View icon=findIconGroup(label); View tab=r.tabs[i];
            if(icon==null || icon.getHeight()<=0 || tab.getHeight()<icon.getHeight())return;
            float target=NavLayerRules.iconTranslation(tab.getHeight(),content.getTop(),content.getHeight(),icon.getTop(),icon.getHeight(),tab.getTop(),r.view.getHeight());
            if(Float.isNaN(target))return;
            icons[i]=icon;translations[i]=target;
        }
        boolean changed=false;
        for(int i=0;i<4;i++) {
            if(r.labels[i].getVisibility()!=View.INVISIBLE){r.labels[i].setVisibility(View.INVISIBLE);changed=true;}
            if(Math.abs(icons[i].getTranslationY()-translations[i])>.5f){icons[i].setTranslationY(translations[i]);changed=true;}
        }
        if(changed || report)Log.i(TAG,"NAV_LABEL_MODE mode=icons_only hidden=4 centered=4");
    }

    static void verify(View bar, boolean showLabels) {
        Row r=find(bar); if(r==null)return;
        int complete=0,hidden=0;
        for(int i=0;i<4;i++) {
            TextView label=r.labels[i];
            Rect rect=new Rect();
            boolean visible=label.getGlobalVisibleRect(rect);
            int visibleH=visible?rect.height():0;
            if(label.getVisibility()==View.INVISIBLE)hidden++;
            // Compare screen-space bounds with the scaled height, not local layout pixels.
            int expected=Math.round(label.getHeight()*Math.abs(bar.getScaleY()));
            if(label.isShown() && visibleH>=expected-2 && label.getHeight()>0 && label.getAlpha()>0 && (label.getCurrentTextColor()>>>24)>0 && label.length()>0)complete++;
            Log.i(TAG,"NAV_LABEL_VERIFY index="+i+" height="+label.getHeight()+" visibleH="+visibleH+" shown="+label.isShown()+" alpha="+label.getAlpha()+" colorAlpha="+(label.getCurrentTextColor()>>>24)+" textLength="+label.length());
        }
        Log.i(TAG,"NAV_CONTENT_VERIFY rowH="+r.view.getHeight()+" barH="+bar.getHeight()+" labelsFullyVisible="+complete+" labelsHidden="+hidden+" showLabels="+showLabels+" total=4");
    }
}
