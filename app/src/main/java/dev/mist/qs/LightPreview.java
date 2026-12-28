package dev.mist.qs;
import android.app.KeyguardManager;
import android.graphics.*;
import android.util.Log;
import android.view.*;
import java.lang.ref.WeakReference;
import static de.robv.android.xposed.XposedHelpers.*;

// Let HyperOS animate the shade, scrims and blur. Only replace the
// horizontal mirror artwork, keeping the actual gesture target alive.
final class LightPreview {
 static WeakReference<Object> controller=new WeakReference<>(null);
 final Board b;
 Object running;
 ViewGroup window;
 View horizontal, meter;
 float oldAlpha,dialogAlpha,dialogDim;
 Window dialog;
 boolean attempted;
 final Runnable timeout=this::close;
 LightPreview(Board board){b=board;}
 void show(){
  if(running!=null){
   meter.invalidate();b.removeCallbacks(timeout);b.postDelayed(timeout,8000);return;
  }
  if(attempted)return;
  attempted=true;
  Object ctrl=controller.get();
  try{
   if(ctrl==null||!b.isAttachedToWindow()||b.getContext().getSystemService(KeyguardManager.class).isKeyguardLocked())return;
   window=(ViewGroup)getObjectField(ctrl,"statusBarWindow");
   if(window!=b.getRootView())return;
   horizontal=(View)callMethod(ctrl,"getBrightnessMirror");oldAlpha=horizontal.getAlpha();
   int[] xy=new int[2];b.getLocationInWindow(xy);
   RectF r=b.boxes[14];
   int left=xy[0]+Math.round(r.left),top=xy[1]+Math.round(r.top);
   int width=Math.round(r.width()),height=Math.round(r.height());
   if(b.popup!=null&&b.popup.kind==14){
    dialog=b.popup.dialog.getWindow();
    dialogAlpha=dialog.getAttributes().alpha;dialogDim=dialog.getAttributes().dimAmount;
    View source=b.popup.panel.getChildAt(0);
    source.getLocationOnScreen(xy);
    width=b.dp(84);height=source.getHeight();
    left=xy[0]+(source.getWidth()-width)/2;top=xy[1];
   }
   meter=new View(b.getContext()){
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    protected void onDraw(Canvas canvas){
     float w=getWidth(),h=getHeight(),radius=b.dp(21);
     Path path=new Path();path.addRoundRect(0,0,w,h,radius,radius,Path.Direction.CW);
     canvas.clipPath(path);canvas.drawColor(0xb9282930);
     float line=h*(1-b.clamp(b.light));
     p.setColor(0xf5eff3ff);canvas.drawRect(0,line,w,h,p);
     float x=w/2,y=h-b.dp(28),s=b.dp(b.rows[8]/3f);
     p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(b.dp(2));
     for(int k=0;k<2;k++){
      canvas.save();canvas.clipRect(0,k==0?0:line,w,k==0?line:h);
      p.setColor(k==0?Color.WHITE:0xff262d3b);
      canvas.drawCircle(x,y,s*.75f,p);
      for(int i=0;i<8;i++){canvas.drawLine(x,y-s*1.2f,x,y-s*1.5f,p);canvas.rotate(45,x,y);}
      canvas.restore();
     }
    }
   };
   meter.layout(left,top,left+width,top+height);
   window.getOverlay().add(meter);
   running=ctrl;
   horizontal.setAlpha(0);
   callMethod(ctrl,"showMirror");
   if(dialog!=null){dialog.setDimAmount(0);dialog.setWindowAnimations(0);dialog.setAttributes(withAlpha(dialog,.001f));}
   b.postDelayed(timeout,8000);
   Log.d("MistQS","brightness mirror active");
  }catch(Throwable e){Log.w("MistQS","mirror show",e);close();attempted=true;}
 }
 WindowManager.LayoutParams withAlpha(Window w,float alpha){
  WindowManager.LayoutParams p=w.getAttributes();p.alpha=alpha;return p;
 }
 void close(){
  b.removeCallbacks(timeout);attempted=false;
  try{if(running!=null)callMethod(running,"hideMirror");}catch(Throwable e){Log.w("MistQS","mirror hide",e);}
  try{if(horizontal!=null){horizontal.setVisibility(View.INVISIBLE);horizontal.setAlpha(oldAlpha);}}catch(Throwable ignored){}
  try{if(meter!=null&&window!=null)window.getOverlay().remove(meter);}catch(Throwable ignored){}
  try{if(dialog!=null){dialog.setDimAmount(dialogDim);dialog.setAttributes(withAlpha(dialog,dialogAlpha));}}catch(Throwable ignored){}
  dialog=null;running=null;meter=null;horizontal=null;window=null;
 }
}
