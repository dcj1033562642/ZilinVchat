package io.github.zilinhero.zilinvchat;

import android.app.Activity;
import android.app.Application;
import android.graphics.Rect;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import android.widget.ListView;
import android.widget.TextView;

/** Visibility follows actual conversation page geometry before each drawn frame, not a timer. */
final class ReadAllVisibilityController implements ViewTreeObserver.OnPreDrawListener,
        ViewTreeObserver.OnGlobalLayoutListener, View.OnAttachStateChangeListener,
        Application.ActivityLifecycleCallbacks {
    private static final String TAG = "ZilinVchat";
    private final Activity activity;
    private final FrameLayout decor;
    private final TextView button;
    private final String recyclerClass;
    private final int right, bottom, width, height, scale;
    private final Runnable onDispose;
    private final Rect viewport = new Rect(), bounds = new Rect();
    private ViewTreeObserver observer;
    private View host;
    private boolean resumed = true, disposed, hierarchyChanged = true, loggedHost;
    private int remaining;

    ReadAllVisibilityController(Activity activity, FrameLayout decor, TextView button,
            String recyclerClass, int right, int bottom, int width, int height, int scale,
            Runnable onDispose) {
        this.activity=activity; this.decor=decor; this.button=button; this.recyclerClass=recyclerClass;
        this.right=right; this.bottom=bottom; this.width=width; this.height=height;
        this.scale=scale; this.onDispose=onDispose;
    }

    void install() {
        activity.registerActivityLifecycleCallbacks(this);
        decor.addOnAttachStateChangeListener(this);
        if (decor.isAttachedToWindow()) bindObserver();
        Log.i(TAG,"READ_ALL_VISIBILITY mode=predraw_lifecycle polling=false");
    }
    private void bindObserver() {
        unbindObserver();
        observer=decor.getViewTreeObserver();
        if (observer.isAlive()) {
            observer.addOnGlobalLayoutListener(this);
            observer.addOnPreDrawListener(this);
        }
        hierarchyChanged=true;
    }
    private void unbindObserver() {
        if(observer!=null && observer.isAlive()) {
            observer.removeOnPreDrawListener(this);
            observer.removeOnGlobalLayoutListener(this);
        }
        observer=null;
    }
    @Override public void onViewAttachedToWindow(View v) { if(!disposed) bindObserver(); }
    @Override public void onViewDetachedFromWindow(View v) {
        unbindObserver(); host=null; hierarchyChanged=true; setVisible(false,"detach");
    }
    @Override public void onGlobalLayout() { hierarchyChanged=true; }
    @Override public boolean onPreDraw() { refresh(); return true; }

    boolean refresh() {
        if(disposed || !resumed || activity.isDestroyed() || !decor.isAttachedToWindow()
                || decor.getWindowVisibility()!=View.VISIBLE || !decor.getGlobalVisibleRect(viewport)) {
            setVisible(false,"inactive"); return false;
        }
        // Same placement constraints as the old polling implementation; no repeated layout changes.
        FrameLayout.LayoutParams lp=(FrameLayout.LayoutParams)button.getLayoutParams();
        int r=ReadAllButtonPlacement.clampMarginPx(right,decor.getWidth(),width,scale);
        int b=ReadAllButtonPlacement.clampMarginPx(bottom,decor.getHeight(),height,scale);
        if(lp.rightMargin!=r || lp.bottomMargin!=b){lp.rightMargin=r;lp.bottomMargin=b;button.setLayoutParams(lp);}

        if(host!=null && (!host.isAttachedToWindow() || !belongsToDecor(host))) {host=null; hierarchyChanged=true;}
        boolean visible=eligible(host);
        // The known host is checked in O(depth) every frame, even when invisible or offscreen.
        // Rediscover only on hierarchy changes or before a host has been found.
        if(!visible && (host==null || hierarchyChanged)) {
            remaining=2500;
            View found=findHost(decor,0);
            if(found!=null){host=found;visible=true;}
        }
        hierarchyChanged=false;
        if(visible && !loggedHost){loggedHost=true;Log.i(TAG,"READ_ALL_VISIBLE_HOST class="+host.getClass().getName());}
        setVisible(visible,visible?"conversation_visible":"conversation_hidden");
        return visible;
    }
    private boolean belongsToDecor(View v){
        View current=v;
        for(int i=0;i<80 && current!=null;i++){
            if(current==decor)return true;
            ViewParent parent=current.getParent();current=parent instanceof View?(View)parent:null;
        }
        return false;
    }
    private boolean eligible(View v){
        if(v==null || !v.isShown() || !v.getGlobalVisibleRect(bounds))return false;
        View current=v;
        for(int i=0;i<80 && current!=null;i++){
            if(current.getAlpha()<=0.01f)return false;
            if(current==decor)break;
            ViewParent parent=current.getParent();current=parent instanceof View?(View)parent:null;
        }
        if(current!=decor)return false;
        return ReadAllVisibilityRules.coversConversationPage(viewport.left,viewport.top,viewport.right,viewport.bottom,
                bounds.left,bounds.top,bounds.right,bounds.bottom);
    }
    private View findHost(View v,int depth){
        if(v==button || depth>64 || --remaining<0 || !v.isShown() || v.getAlpha()<=0.01f)return null;
        String name=v.getClass().getName();
        if((v instanceof ListView && name.contains("ConversationListView")) || (recyclerClass!=null && recyclerClass.equals(name)))
            return eligible(v)?v:null;
        if(v instanceof ViewGroup){
            ViewGroup g=(ViewGroup)v;
            for(int i=0;i<g.getChildCount() && remaining>0;i++){
                View hit=findHost(g.getChildAt(i),depth+1);if(hit!=null)return hit;
            }
        }
        return null;
    }
    private void setVisible(boolean visible,String reason){
        int target=visible?View.VISIBLE:View.INVISIBLE;
        if(button.getVisibility()==target)return;
        button.setVisibility(target);
        Log.i(TAG,"READ_ALL_VISIBILITY state="+(visible?"shown":"hidden")+" reason="+reason);
    }
    @Override public void onActivityResumed(Activity a){if(a==activity&&!disposed){resumed=true;hierarchyChanged=true;decor.invalidate();}}
    @Override public void onActivityPaused(Activity a){if(a==activity){resumed=false;setVisible(false,"activity_paused");}}
    @Override public void onActivityStopped(Activity a){if(a==activity){resumed=false;setVisible(false,"activity_stopped");}}
    @Override public void onActivityDestroyed(Activity a){if(a==activity)dispose();}
    @Override public void onActivityCreated(Activity a,Bundle state){}
    @Override public void onActivityStarted(Activity a){}
    @Override public void onActivitySaveInstanceState(Activity a,Bundle state){}
    private void dispose(){
        if(disposed)return;disposed=true;host=null;setVisible(false,"destroy");unbindObserver();
        activity.unregisterActivityLifecycleCallbacks(this);decor.removeOnAttachStateChangeListener(this);
        if(button.getBackground() instanceof LiveBlurBackground)((LiveBlurBackground)button.getBackground()).dispose();
        button.setOnClickListener(null);if(button.getParent()==decor)decor.removeView(button);onDispose.run();
    }
}
