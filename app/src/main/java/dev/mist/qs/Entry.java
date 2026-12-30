package dev.mist.qs;
import android.view.*;
import android.widget.*;
import android.util.Log;
import de.robv.android.xposed.*;
import de.robv.android.xposed.callbacks.XC_LoadPackage;
import static de.robv.android.xposed.XposedHelpers.*;

public class Entry implements IXposedHookLoadPackage {
 public void handleLoadPackage(XC_LoadPackage.LoadPackageParam l){
  if(!"com.android.systemui".equals(l.processName))return;
  Class<?> c=findClassIfExists("com.android.systemui.qs.MiuiQSContainer",l.classLoader);
  if(c==null)return;
  Log.i("MistQS","loaded");
  ChatDismiss.install(l.classLoader);
  Class<?> mirror=findClassIfExists("com.android.systemui.qs.brightness.MiuiBrightnessMirrorController",l.classLoader);
  if(mirror!=null)XposedBridge.hookAllConstructors(mirror,new XC_MethodHook(){
   protected void afterHookedMethod(MethodHookParam p){
    if(!p.hasThrowable())LightPreview.controller=new java.lang.ref.WeakReference<>(p.thisObject);
   }
  });
  Class<?> content=findClass("com.android.systemui.qs.QSContent",l.classLoader);
  findAndHookMethod(content,"dispatchTouchEvent",MotionEvent.class,new XC_MethodHook(){
   protected void beforeHookedMethod(MethodHookParam p){
    FrameLayout h=(FrameLayout)p.thisObject;
    Board b=(Board)getAdditionalInstanceField(h,"mist");
    if(b==null||!b.active||!b.isShown()||h.getAlpha()<=0)return;
    // The native scroll view has elevation. Clipping it does not remove its hit targets.
    MotionEvent event=(MotionEvent)p.args[0];
    p.setResult(b.dispatchTouchEvent(event));
   }
  });
  for(String method:new String[]{"addQSContent","getMinHeight","onMeasure","updateExpansion"}){
   XposedBridge.hookAllMethods(c,method,new XC_MethodHook(){
    protected void afterHookedMethod(MethodHookParam p){
     try{
      ViewGroup root=(ViewGroup)p.thisObject;
      FrameLayout host=(FrameLayout)getObjectField(root,"qsContent");
      if(host==null)return;
      Board b=(Board)getAdditionalInstanceField(host,"mist");
      if(method.equals("addQSContent")&&b==null){
       b=new Board(host,root);
       setAdditionalInstanceField(host,"mist",b);
       host.addView(b,new FrameLayout.LayoutParams(-1,-1));
       Log.i("MistQS","attached");
      }
      if(b==null)return;
      boolean active=root.getResources().getConfiguration().orientation==1&&getBooleanField(root,"showQsPanel")&&b.ready();
      if(method.equals("onMeasure")||method.equals("updateExpansion"))b.activate(active);
      if(!active)return;
      View header=(View)getObjectField(root,"header");
      if(header==null)return;
      int h=header.getMeasuredHeight();
      if(method.equals("getMinHeight"))p.setResult(h+b.height(false));
      if(method.equals("onMeasure")){
       int full=h+b.height(true);
       callMethod(root,"setMeasuredDimension",root.getMeasuredWidth(),full);
       host.measure(View.MeasureSpec.makeMeasureSpec(host.getMeasuredWidth(),1073741824),View.MeasureSpec.makeMeasureSpec(full,1073741824));
      }
      if(method.equals("updateExpansion"))b.expand(getFloatField(root,"qsExpansion"));
     }catch(Throwable t){Log.e("MistQS","hook "+method,t);}
    }
   });
  }
 }
}

