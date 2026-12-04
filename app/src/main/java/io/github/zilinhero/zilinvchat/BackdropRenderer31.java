package io.github.zilinhero.zilinvchat;

import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Outline;
import android.graphics.RecordingCanvas;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.RenderEffect;
import android.graphics.RenderNode;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.view.SurfaceView;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;

/** API 31+. Separate render nodes keep blur away from foreground icons and badges. */
final class BackdropRenderer31 {
    private static final float SCALE=.5f;
    private final View host;
    private final boolean night;
    private RenderNode nativeNode, localNode;
    private boolean nativeChecked, nativeActive, content;
    private int pad;
    private final Matrix inverse=new Matrix(), global=new Matrix(), relative=new Matrix();
    private final RectF area=new RectF(), projected=new RectF();
    BackdropRenderer31(View host,boolean night){this.host=host;this.night=night;}
    boolean usingNative(){return nativeActive;}
    boolean hasContent(){return content && localNode!=null && localNode.hasDisplayList();}
    boolean lostLocalDisplayList(){return localNode!=null && !localNode.hasDisplayList();}

    boolean drawNative(Canvas out,Rect b,float corner,float blur) {
        if(nativeActive && (nativeNode==null || !nativeNode.hasDisplayList())){
            nativeNode=null;nativeActive=false;nativeChecked=false;
        }
        // New public QPR API may not exist in compileSdk 37 or on earlier Android 17 builds.
        // A partially transparent parent can isolate its backdrop; use local recording in that case.
        if(!nativeChecked){
            nativeChecked=true;
            if(host.getAlpha()>=.999f && host.getLayerType()==View.LAYER_TYPE_NONE){
                try{
                    Method setter=RenderNode.class.getMethod("setBackdropRenderEffect",RenderEffect.class);
                    RenderNode node=new RenderNode("ZilinNavBackdrop");
                    node.setPosition(b.left,b.top,b.right,b.bottom);
                    Outline outline=new Outline();outline.setRoundRect(0,0,b.width(),b.height(),Math.min(corner,Math.min(b.width(),b.height())*.5f));
                    outline.setAlpha(1f);node.setOutline(outline);node.setClipToOutline(true);
                    setter.invoke(node,RenderEffect.createBlurEffect(blur,blur,Shader.TileMode.CLAMP));
                    RecordingCanvas rec=node.beginRecording();
                    // Keep the node non-empty (near-transparent marker) so HWUI actually
                    // composites the backdrop; the crisp glass material is drawn by the caller.
                    try{rec.drawColor(0x01000000);}finally{node.endRecording();}
                    nativeNode=node;nativeActive=true;
                }catch(Throwable unsupported){nativeNode=null;nativeActive=false;}
            }
        }
        if(nativeActive){
            try{out.drawRenderNode(nativeNode);return true;}
            catch(RuntimeException|LinkageError unsupported){nativeActive=false;nativeNode=null;}
        }
        return false;
    }

    int recordLocal(Rect bounds,float blur) {
        content=false;
        if(bounds.isEmpty()||!host.isAttachedToWindow())return 0;
        global.reset();host.transformMatrixToGlobal(global);if(!global.invert(inverse))return 0;
        pad=Math.min(256,Math.max(2,(int)Math.ceil(blur*2f)));
        int w=(int)Math.ceil((bounds.width()+2*pad)*SCALE),h=(int)Math.ceil((bounds.height()+2*pad)*SCALE);
        if(w<=0||h<=0||w>1024||h>512)return 0;
        if(localNode==null)localNode=new RenderNode("ZilinNavLocalBlur");
        localNode.setPosition(0,0,w,h);
        localNode.setRenderEffect(RenderEffect.createBlurEffect(Math.max(.5f,blur*SCALE),Math.max(.5f,blur*SCALE),Shader.TileMode.CLAMP));
        area.set(bounds.left-pad,bounds.top-pad,bounds.right+pad,bounds.bottom+pad);
        ArrayList<View> chain=new ArrayList<>();View branch=host;
        while(branch!=null && chain.size()<32){chain.add(branch);branch=branch.getParent() instanceof View?(View)branch.getParent():null;}
        if(chain.size()<2||branch!=null)return 0;
        RecordingCanvas rec=localNode.beginRecording();int sources=0;
        try{
            rec.drawColor(night?0xff191919:0xfff5f5f5);
            rec.scale(SCALE,SCALE);rec.translate(-area.left,-area.top);
            // Only ancestors' backgrounds and sibling branches painted before the host.
            // No ancestor containing the host is ever drawn recursively, so no feedback loop.
            for(int i=chain.size()-1;i>0;i--){
                View ancestor=chain.get(i), child=chain.get(i-1);
                drawBackground(rec,ancestor);
                if(!(ancestor instanceof ViewGroup))continue;
                ViewGroup group=(ViewGroup)ancestor;
                if(group.getChildCount()>128)continue;
                ArrayList<View> ordered=new ArrayList<>();
                for(int j=0;j<group.getChildCount();j++)ordered.add(group.getChildAt(group.getChildDrawingOrder(j)));
                ordered.sort(Comparator.comparingDouble(View::getZ)); // stable for equal Z
                for(View sibling:ordered){
                    if(sibling==child)break;
                    if(sources>=24)break;
                    if(drawSibling(rec,sibling))sources++;
                }
            }
        }finally{localNode.endRecording();}
        content=sources>0;return sources;
    }
    private boolean transform(View v){
        if(v.getWidth()<=0||v.getHeight()<=0||v.getVisibility()!=View.VISIBLE||v.getAlpha()<=0f)return false;
        global.reset();v.transformMatrixToGlobal(global);relative.setConcat(inverse,global);
        projected.set(0,0,v.getWidth(),v.getHeight());relative.mapRect(projected);
        return RectF.intersects(area,projected);
    }
    private void drawBackground(Canvas c,View v){
        Drawable bg=v.getBackground();if(bg==null||!transform(v))return;
        int save=c.save();try{c.concat(relative);c.clipRect(0,0,v.getWidth(),v.getHeight());bg.draw(c);}finally{c.restoreToCount(save);}
    }
    private boolean drawSibling(Canvas c,View v){
        if(v instanceof SurfaceView||v instanceof TextureView||!transform(v))return false;
        int save=c.save();try{
            c.concat(relative);c.clipRect(0,0,v.getWidth(),v.getHeight());
            if(v.getAlpha()<1f)c.saveLayerAlpha(0,0,v.getWidth(),v.getHeight(),Math.round(255*v.getAlpha()));
            c.translate(-v.getScrollX(),-v.getScrollY());v.draw(c);return true;
        }finally{c.restoreToCount(save);}
    }
    void drawLocal(Canvas c,Rect bounds){
        if(!hasContent())return;
        int save=c.save();try{c.translate(bounds.left-pad,bounds.top-pad);c.scale(1f/SCALE,1f/SCALE);c.drawRenderNode(localNode);}finally{c.restoreToCount(save);}
    }
}
