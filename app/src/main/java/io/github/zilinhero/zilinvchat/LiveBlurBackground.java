package io.github.zilinhero.zilinvchat;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Outline;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.SystemClock;
import android.util.Log;
import android.view.View;
import android.view.ViewTreeObserver;

/** Live material behind the native tab content. Never captures or changes the whole window. */
final class LiveBlurBackground extends Drawable implements View.OnAttachStateChangeListener,
        ViewTreeObserver.OnPreDrawListener, ViewTreeObserver.OnScrollChangedListener,
        ViewTreeObserver.OnGlobalLayoutListener, ViewTreeObserver.OnWindowFocusChangeListener {
    private static final String TAG="ZilinVchat";
    private static final long MIN_FRAME_MS=40L;
    private final View host;
    private final GlassBackground material;
    private final float radiusPx, blurPx;
    private final boolean night;
    private final Path clip=new Path();
    private final RectF body=new RectF();
    private BackdropRenderer31 renderer;
    private ViewTreeObserver observer;
    private boolean disposed, dirty=true, failed, skipOwnFrame, pending;
    private boolean wasVisible;
    private final Runnable settleAfterFocus=() -> restoreRendering("focus_settled");
    private long lastRecord;
    private String lastMode="";
    private int frames;
    private final Runnable refresh=this::refreshNow;
    private void refreshNow(){
        pending=false;
        if(!localPath() || !dirty)return;
        long wait=MIN_FRAME_MS-(SystemClock.uptimeMillis()-lastRecord);
        if(wait>0){pending=true;host.postDelayed(refresh,wait);return;}
        skipOwnFrame=true;host.invalidate();
    }

    LiveBlurBackground(View host,AppearanceSpec spec,boolean night,boolean customBorder,int blurDp) {
        this.host=host; this.night=night;
        material=new GlassBackground(host,spec,night,customBorder);
        float density=host.getResources().getDisplayMetrics().density;
        radiusPx=spec.cornerDp*density; blurPx=blurDp*density;
    }
    void install(){host.addOnAttachStateChangeListener(this);if(host.isAttachedToWindow())attach();}
    private void attach(){
        if(disposed || failed || Build.VERSION.SDK_INT<31 || blurPx<=0)return;
        detach();observer=host.getViewTreeObserver();
        if(observer.isAlive()){
            observer.addOnPreDrawListener(this);observer.addOnScrollChangedListener(this);
            observer.addOnGlobalLayoutListener(this);
            observer.addOnWindowFocusChangeListener(this);
        }
        dirty=true;wasVisible=windowVisible();
    }
    private void detach(){
        if(observer!=null&&observer.isAlive()){
            observer.removeOnPreDrawListener(this);observer.removeOnScrollChangedListener(this);
            observer.removeOnGlobalLayoutListener(this);
            observer.removeOnWindowFocusChangeListener(this);
        }
        observer=null;host.removeCallbacks(refresh);host.removeCallbacks(settleAfterFocus);pending=false;
    }
    void dispose(){disposed=true;detach();host.removeOnAttachStateChangeListener(this);renderer=null;}
    @Override public void onViewAttachedToWindow(View v){attach();}
    @Override public void onViewDetachedFromWindow(View v){detach();renderer=null;dirty=true;lastRecord=0;}
    private boolean windowVisible(){return host.isAttachedToWindow() && host.getWindowVisibility()==View.VISIBLE && host.isShown();}
    private boolean localPath(){return !disposed&&!failed&&blurPx>0&&Build.VERSION.SDK_INT>=31
            && host.getBackground()==this && windowVisible() && (renderer==null||!renderer.usingNative());}
    // A retained Activity can regain a different hardware rendering surface without a View detach.
    // Drop both renderer caches and invalidate the host's display list, not just the Drawable.
    private void restoreRendering(String reason){
        if(disposed || blurPx<=0 || Build.VERSION.SDK_INT<31 || !host.isAttachedToWindow())return;
        host.removeCallbacks(refresh);pending=false;renderer=null;dirty=true;lastRecord=0;skipOwnFrame=false;lastMode="";
        if(host.getBackground()!=this)return;
        Log.i(TAG,"NAV_BLUR_RESTORE reason="+reason+" target="+host.getClass().getSimpleName()+" visible="+windowVisible()+" failed="+failed);
        host.invalidateOutline();invalidateSelf();host.invalidate();
    }
    @Override public void onWindowFocusChanged(boolean hasFocus){
        host.removeCallbacks(settleAfterFocus);
        if(!hasFocus || disposed || failed)return;
        restoreRendering("window_focus");
        // One bounded follow-up after surface/transition settling; never a recurring task.
        host.postDelayed(settleAfterFocus,120L);
    }
    private void requestRefresh(){
        if(!localPath())return;
        dirty=true;
        if(!pending){pending=true;host.postDelayed(refresh,Math.max(0,MIN_FRAME_MS-(SystemClock.uptimeMillis()-lastRecord)));}
    }
    @Override public void onScrollChanged(){requestRefresh();}
    @Override public void onGlobalLayout(){requestRefresh();}
    @Override public boolean onPreDraw(){
        boolean visible=windowVisible();
        if(visible && !wasVisible && !failed){restoreRendering("visible_again");}
        wasVisible=visible;
        if(!localPath())return true;
        if(skipOwnFrame){skipOwnFrame=false;return true;}
        // Also follow non-scroll content redraws. Never create an idle invalidation loop.
        if(!pending && SystemClock.uptimeMillis()-lastRecord>=120){dirty=true;skipOwnFrame=true;host.invalidate();}
        return true;
    }
    @Override protected void onBoundsChange(Rect b){
        material.setBounds(b);body.set(b);clip.reset();
        if(!body.isEmpty()){float r=Math.min(radiusPx,Math.min(body.width(),body.height())*.5f);clip.addRoundRect(body,r,r,Path.Direction.CW);}
        renderer=null;dirty=true;lastRecord=0;
    }
    @Override public void draw(Canvas c){
        if(body.isEmpty())return;
        if(!disposed&&!failed&&blurPx>0&&Build.VERSION.SDK_INT>=31&&c.isHardwareAccelerated()){
            int save=c.save();
            try {
                c.clipPath(clip);
                if(renderer==null)renderer=new BackdropRenderer31(host,night);
                long now=SystemClock.uptimeMillis();
                if(renderer.drawNative(c,getBounds(),radiusPx,blurPx)){
                    // The material is deliberately outside the backdrop node. A resumed GPU
                    // surface must not blur the glass rim or lose its recorded gradient.
                    report("native_backdrop",0);
                    material.draw(c);
                    return;
                }
                if(lastRecord==0 || renderer.lostLocalDisplayList() || (dirty&&now-lastRecord>=MIN_FRAME_MS)){
                    long start=SystemClock.uptimeMillis();
                    int sources=renderer.recordLocal(getBounds(),blurPx);
                    lastRecord=now;dirty=false;
                    if(sources>0){frames++;report("local_gpu",sources);if(frames==1||frames%20==0)Log.i(TAG,"NAV_BLUR_FRAME count="+frames+" sources="+sources+" recordMs="+(SystemClock.uptimeMillis()-start));}
                    else report("fallback_no_source",0);
                }
                if(renderer.hasContent())renderer.drawLocal(c,getBounds());
            }catch(Throwable e){failed=true;renderer=null;detach();report("fallback_"+e.getClass().getSimpleName(),0);}
            finally {c.restoreToCount(save);}
        }else if(!disposed)report(blurPx<=0?"off":Build.VERSION.SDK_INT<31?"fallback_sdk":failed?"fallback_error":"fallback_software_canvas",0);
        material.draw(c);
    }
    private void report(String mode,int sources){if(!mode.equals(lastMode)){lastMode=mode;Log.i(TAG,"NAV_BLUR status="+mode+" target="+host.getClass().getSimpleName()+" sdk="+Build.VERSION.SDK_INT+" radiusPx="+Math.round(blurPx)+" sources="+sources);}}
    @Override public void getOutline(Outline o){material.getOutline(o);}
    @Override public void setAlpha(int a){material.setAlpha(a);renderer=null;dirty=true;lastRecord=0;invalidateSelf();}
    @Override public int getAlpha(){return material.getAlpha();}
    @Override public void setColorFilter(ColorFilter f){material.setColorFilter(f);renderer=null;dirty=true;lastRecord=0;invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
