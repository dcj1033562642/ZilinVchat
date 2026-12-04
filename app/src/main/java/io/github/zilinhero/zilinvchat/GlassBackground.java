package io.github.zilinhero.zilinvchat;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.view.View;

/** Lightweight glass-look surface: no screen capture, live blur, or refraction. */
final class GlassBackground extends Drawable {
    private final Paint fill=new Paint(Paint.ANTI_ALIAS_FLAG), rim=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF body=new RectF(), edge=new RectF();
    private final AppearanceSpec spec;
    private final boolean night, customBorder;
    private final float requestedRadius, requestedStroke;
    private float radius, stroke;
    private int alpha=255;

    GlassBackground(View view, AppearanceSpec spec, boolean night, boolean customBorder) {
        this.spec=spec;this.night=night;this.customBorder=customBorder;
        float density=view.getResources().getDisplayMetrics().density;
        requestedRadius=spec.cornerDp*density;requestedStroke=spec.strokeDp*density;
        rim.setStyle(Paint.Style.STROKE);
    }
    @Override protected void onBoundsChange(Rect bounds) {
        body.set(bounds); if(body.isEmpty())return;
        float limit=Math.min(body.width(),body.height())/2f;
        radius=Math.min(requestedRadius,limit);stroke=Math.min(requestedStroke,limit);
        edge.set(body);edge.inset(stroke/2f,stroke/2f);rim.setStrokeWidth(stroke);
        int c=spec.fillColor;
        fill.setShader(new LinearGradient(body.left,body.top,body.left,body.bottom,
                new int[]{mix(c,0xffffff,night?.22f:.62f,1f),mix(c,0xffffff,night?.03f:.10f,.67f),mix(c,night?0x111827:0xc5d3dc,.38f,.82f)},
                new float[]{0f,.46f,1f},Shader.TileMode.CLAMP));
        int top=customBorder?spec.strokeColor:(night?0xb5ffffff:0xf8ffffff);
        int bottom=customBorder?spec.strokeColor:(night?0x448da2b8:0x6683919f);
        int middle=customBorder?spec.strokeColor:(night?0x397b8ba0:0x4cb1bdc8);
        rim.setShader(new LinearGradient(body.left,body.top,body.right,body.bottom,
                new int[]{top,middle,bottom},new float[]{0f,.53f,1f},Shader.TileMode.CLAMP));
    }
    static int mix(int base,int tint,float ratio,float opacity) {
        int a=Math.round((base>>>24)*opacity);
        int r=Math.round(((base>>>16)&255)*(1-ratio)+((tint>>>16)&255)*ratio);
        int g=Math.round(((base>>>8)&255)*(1-ratio)+((tint>>>8)&255)*ratio);
        int b=Math.round((base&255)*(1-ratio)+(tint&255)*ratio);
        return (a<<24)|(r<<16)|(g<<8)|b;
    }
    @Override public void draw(Canvas canvas) {
        if(body.isEmpty())return;
        canvas.drawRoundRect(body,radius,radius,fill);
        if(stroke>0 && !edge.isEmpty()) {
            float r=Math.max(0,radius-stroke/2f);
            canvas.drawRoundRect(edge,r,r,rim);
        }
    }
    @Override public void getOutline(Outline outline) {
        if(getBounds().isEmpty()){outline.setEmpty();return;}
        outline.setRoundRect(getBounds(),radius);
        outline.setAlpha((spec.fillColor>>>24)/255f*alpha/255f);
    }
    @Override public void setAlpha(int value){alpha=value;fill.setAlpha(value);rim.setAlpha(value);invalidateSelf();}
    @Override public int getAlpha(){return alpha;}
    @Override public void setColorFilter(ColorFilter filter){fill.setColorFilter(filter);rim.setColorFilter(filter);invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
