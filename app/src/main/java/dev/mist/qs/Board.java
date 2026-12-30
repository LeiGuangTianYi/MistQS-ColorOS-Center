package dev.mist.qs;
import android.content.*;
import android.database.*;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.media.AudioManager;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.util.Log;
import android.text.*;
import java.util.*;
import static de.robv.android.xposed.XposedHelpers.*;

class Board extends View {
 FrameLayout host;
 final ViewGroup root;
 final AudioManager audio;
 final Object display;
 final float density;
 int[] rows=Prefs.DEF;
 boolean active,full,failed,reported;
 final TileSync nfc=new TileSync(this,false);
 final TileSync location=new TileSync(this,true);
 static boolean isLocation(String spec){return "gps".equals(spec)||"location".equals(spec);}
 static final int DARK_TILE=0xdb28282a;
 static int tileBackground(boolean card,boolean on,boolean night){
  if(night)return card||!on?DARK_TILE:0xff257bff;
  return on?(card?0xffeeeeef:0xff407af9):0xdde4edfa;
 }
 final UsageStrip usage;
 final LightRange range=new LightRange();
 void updateRange(){
  try{
   Object info=callMethod(getDisplay(),"getBrightnessInfo");
   if(info!=null)range.configure(getFloatField(info,"brightnessMinimum"),getFloatField(info,"brightnessMaximum"));
  }catch(Throwable ignored){}
 }
 float readLight(){
  updateRange();
  return range.decode((float)callMethod(display,"getBrightness",0));
 }
 final LightPreview preview=new LightPreview(this);
 protected void onConfigurationChanged(android.content.res.Configuration cfg){
  super.onConfigurationChanged(cfg);icons.clear();sources.clear();invalidate();
 }
 protected void onWindowVisibilityChanged(int visibility){
  super.onWindowVisibilityChanged(visibility);
  if(visibility!=VISIBLE){
   if(preview!=null)preview.close();
   if(nfc!=null)nfc.unbind();
   if(location!=null)location.unbind();
  }
 }
 int page,pages=1,slider=-1;
 float light=.3f,volume,downX,downY;
 long last;
 // Both panels render the same input sample. Only one system write per frame.
 boolean writeQueued,detailMoving;
 final Runnable refreshIdle=this::invalidate;
 final Runnable writeFrame=()->{
  writeQueued=false;
  try{callMethod(displayService(),"setBrightness",0,range.encode(light));}
  catch(Throwable t){Log.w("MistQS","brightness",t);}
 };
 Object displayService(){return display;}
 void updateLight(float f){
  light=f;preview.show();
  if(!writeQueued){writeQueued=true;postOnAnimation(writeFrame);}
  postInvalidateOnAnimation();
 }
 void flushLight(){
  if(writeQueued){removeCallbacks(writeFrame);writeFrame.run();}
  last=SystemClock.uptimeMillis();
 }
 void endDetailDrag(){
  if(detailMoving){preview.close();detailMoving=false;flushLight();invalidate();}
 }
 final Paint paint=new Paint(3);
 final TextPaint text=new TextPaint(3);
 final RectF[] boxes=new RectF[16];
 final View[] targets=new View[14]; final String[] specs=new String[14]; String pressed;
 final Rect empty=new Rect();
 final ContentObserver observer=new ContentObserver(new Handler(Looper.getMainLooper())){
  public void onChange(boolean self){load();}
 };
 final ViewTreeObserver.OnPreDrawListener listener=()->{
  if(active){
   for(int i=0;i<host.getChildCount();i++){
    View v=host.getChildAt(i);
    if(v!=this&&!empty.equals(v.getClipBounds()))v.setClipBounds(empty);
   }
  }
  return true;
 };
 Board(FrameLayout h,ViewGroup r){
  super(h.getContext());host=h;root=r;usage=new UsageStrip(this);density=getResources().getDisplayMetrics().density;
  audio=getContext().getSystemService(AudioManager.class);display=getContext().getSystemService("display");
  for(int i=0;i<16;i++)boxes[i]=new RectF();
  setVisibility(GONE);setClickable(true);setContentDescription("雾屿控制中心");
 }
 protected void onAttachedToWindow(){
  super.onAttachedToWindow();getViewTreeObserver().addOnPreDrawListener(listener);
  try{getContext().getContentResolver().registerContentObserver(Prefs.URI,false,observer);}catch(Throwable ignored){}
  load();
 }
 protected void onDetachedFromWindow(){
  getViewTreeObserver().removeOnPreDrawListener(listener);
  try{getContext().getContentResolver().unregisterContentObserver(observer);}catch(Throwable ignored){}
  preview.close();nfc.unbind();location.unbind();removeCallbacks(refreshIdle);flushLight();removeCallbacks(hold);if(popup!=null)popup.dialog.dismiss();if(glide!=null)glide.cancel();if(pulse!=null)pulse.cancel();super.onDetachedFromWindow();
 }
 void load(){
  new Thread(()->{
   try(Cursor c=getContext().getContentResolver().query(Prefs.URI,null,null,null,null)){
    int[] a=new int[Prefs.DEF.length];
    for(int i=0;i<a.length;i++){if(c==null||!c.moveToNext())return;a[i]=Math.max(Prefs.MIN[i],Math.min(Prefs.MAX[i],c.getInt(0)));}
    post(()->{rows=a;root.requestLayout();invalidate();Log.i("MistQS","rows "+Arrays.toString(a));});
   }catch(Throwable t){Log.w("MistQS","config",t);}
  },"MistPrefs").start();
 }
 int dp(float n){return Math.round(density*n);}
 int height(boolean big){
  // Match the header inset, gap between cards and grid inset used by onDraw.
  return dp(6)+dp(14)+dp(7)+dp(rows[0]+rows[1])
    +dp(big?rows[3]+rows[4]+rows[5]:rows[2])+dp(StripLayout.height(rows,big));
 }
 List<?> records(){return (List<?>)getObjectField(getObjectField(root,"qsPanel"),"mRecords");}
 boolean ready(){return !failed&&getObjectField(root,"qsPanel")!=null&&records().size()>=2;}
 void activate(boolean on){
  if(active==on)return;
  if(!on){preview.close();nfc.unbind();location.unbind();}
  active=on;setVisibility(on?VISIBLE:GONE);
  if(!on)for(int i=0;i<host.getChildCount();i++)host.getChildAt(i).setClipBounds(null);
  post(root::requestLayout);
 }
 float progress,position,startPage,depth;
 boolean dragging,blocked;
 String feedback;
 android.animation.ValueAnimator glide,pulse;
 final android.view.animation.PathInterpolator ease=new android.view.animation.PathInterpolator(.18f,.8f,.22f,1f);
 float clamp(float x){return Math.max(0,Math.min(1,x));}
 float smooth(float x){x=clamp(x);return x*x*(3-2*x);}
 float mix(float a,float b,float t){return a+(b-a)*t;}
 void expand(float f){
  if(!Float.isFinite(f))return;
  progress=clamp(f);
  full=progress>.97f;
  if(progress<.01f){
   if(glide!=null&&glide.isRunning())glide.cancel();
   dragging=false;position=page=0;
  }
  invalidate();
 }
 void settle(int target){
  if(glide!=null)glide.cancel();
  page=Math.max(0,Math.min(pages-1,target));
  glide=android.animation.ValueAnimator.ofFloat(position,page);
  glide.setDuration(190+(int)(140*Math.abs(position-page)));
  glide.setInterpolator(ease);
  glide.addUpdateListener(a->{position=(float)a.getAnimatedValue();invalidate();});
  glide.start();
 }
 void press(boolean begin){
  if(pulse!=null)pulse.cancel();
  if(begin){feedback=pressed;depth=0;}
  if(feedback==null)return;
  pulse=android.animation.ValueAnimator.ofFloat(depth,begin?1:0);
  pulse.setDuration(begin?105:270);
  if(begin)pulse.setInterpolator(ease);else pulse.setInterpolator(new android.view.animation.OvershootInterpolator(1.45f));
  pulse.addUpdateListener(a->{depth=(float)a.getAnimatedValue();invalidate();});
  pulse.start();
 }
 final ArrayList<Object> rest=new ArrayList<>();
 final HashMap<String,Drawable> icons=new HashMap<>();
 final HashMap<String,Drawable> sources=new HashMap<>();
 float labelAlpha;
 void cell(int k,int n,float l,float t,float w,float h,float opacity,float scale,boolean hit){
  if(n>=rest.size()||opacity<=.001f||l>=getWidth()||l+w<=0)return;
  int i=k+2;
  boxes[i].set(l,t,l+w,t+h);
  int save=opacity>=.999f?draw.save():draw.saveLayerAlpha(l-dp(2),t-dp(8),l+w+dp(2),t+h+dp(8),(int)(255*opacity));
  draw.scale(scale,scale,l+w/2,t+h/2);
  tile(rest.get(n),i);draw.restoreToCount(save);
  if(!hit)targets[i]=null;
 }
 void grid(float w,float y){
  pages=Math.max(1,(rest.size()+11)/12);page=Math.min(page,pages-1);
  float p=progress,u=smooth(p),bottom=y+mix(dp(rows[2]),dp(rows[3]+rows[4]+rows[5]),p);
  boolean hit=full&&!dragging&&Math.abs(position-page)<.001f;
  int saved=draw.save();draw.clipRect(0,y-dp(5),w,bottom);
  labelAlpha=0;
  if(p<1){
   for(int j=0;j<5;j++){
    float alpha=1-smooth((p-.10f)/.43f);
    if(page==0&&j<4)continue;
    cell(j,j,w*j/5,y+dp(8)*p,w/5,dp(rows[2]),alpha,1-.2f*u,p<.02f);
   }
  }
  labelAlpha=smooth((p-.35f)/.54f);
  int first=Math.max(0,(int)Math.floor(position)),last=Math.min(pages-1,(int)Math.ceil(position));
  for(int pg=first;pg<=last;pg++){
   float shift=(pg-position)*w;
   for(int row=0;row<3;row++){
    float h=dp(rows[row+3]);
    float reveal=smooth((p-.12f-row*.18f)/.50f);
    float offset=(1-reveal)*dp(13+row*5);
    for(int j=0;j<4;j++){
     int k=row*4+j,n=pg*12+k;
     if(row==0&&pg==0&&page==0){
      float cw=mix(w/5,w/4,u);
      cell(k,n,shift+j*cw,y,cw,mix(dp(rows[2]),h,u),1,1,hit||p<.02f);
     }else cell(k,n,shift+j*w/4,y+offset,w/4,h,reveal,.86f+.14f*reveal,hit);
    }
    y+=h;
   }
   y-=dp(rows[3])+dp(rows[4])+dp(rows[5]);
  }
  draw.restoreToCount(saved);
  usage.draw(draw,w,bottom,night);
  float center=bottom+dp(StripLayout.center(rows));
  float dot=smooth((p-.45f)/.48f);
  if(rows[StripLayout.WIDTH]>0&&dot<1){
   float half=dp(rows[StripLayout.WIDTH])*.5f*(1-dot);
   float top=center+dp(StripLayout.HALF_TEXT+4),thickness=dp(rows[StripLayout.THICKNESS]);
   paint.setStyle(Paint.Style.FILL);paint.setColor(Color.WHITE);
   paint.setAlpha((int)((night?58:136)*(1-dot)));
   draw.drawRoundRect(w/2-half,top,w/2+half,top+thickness,thickness/2,thickness/2,paint);
  }
  for(int j=0;j<pages;j++){
   float focus=clamp(1-Math.abs(position-j));
   paint.setColor(-1);paint.setAlpha((int)((85+170*focus)*dot));
   draw.drawCircle(w/2+(j-(pages-1)*.5f)*dp(14),center+dp(StripLayout.DOT_Y),dp(2.6f)+focus*density*.7f,paint);
  }
 }
 void pill(RectF r,float round,int color){
  paint.setStyle(Paint.Style.FILL);paint.setColor(color);draw.drawRoundRect(r,round,round,paint);
 }
 Canvas draw; boolean night;
 void label(String value,float x,float y,float max,int size,int color,boolean center){
  text.setColor(color);text.setTextSize(dp(size));text.setFakeBoldText(true);text.setTextAlign(center?Paint.Align.CENTER:Paint.Align.LEFT);
  draw.drawText(TextUtils.ellipsize(value,text,Math.max(1,max),TextUtils.TruncateAt.END).toString(),x,y-(text.ascent()+text.descent())/2,text);
 }
 String spec(Object rec){return (String)callMethod(getObjectField(rec,"tile"),"getTileSpec");}
 void tile(Object rec,int i){
  RectF r=boxes[i]; boolean card=i<2;
  Object tile=getObjectField(rec,"tile"),state=callMethod(tile,"getState");
  specs[i]=spec(rec);View v=targets[i]=(View)getObjectField(rec,"tileView");
  draw.save();
  if(!card&&specs[i].equals(feedback)){
   float shrink=1-depth*(card?.045f:.12f);
   draw.scale(shrink,shrink,r.centerX(),r.centerY());
  }
  boolean on=getIntField(state,"state")==2;
  if("nfc".equals(specs[i]))on=nfc.read(tile,on);
  else if(isLocation(specs[i]))on=location.read(tile,on);
  int ink=on?Color.WHITE:card&&night?0xffbcbcc0:night?0xffededee:0xff303945;
  float cx=card?r.left+dp(27):r.centerX(),cy=r.centerY()-(card?0:dp(11)*smooth(progress));
  float radius=dp(26)-smooth(progress)*density;
  RectF bg=card?r:new RectF(cx-radius,cy-radius,cx+radius,cy+radius);
  pill(bg,card?dp(23):radius,tileBackground(card,on,night));
  if(card&&specs[i].equals(feedback)){
   float s=1-depth*.05f;
   draw.scale(s,s,r.centerX(),r.centerY());
  }
  // Keep the card neutral. Only the circular icon background shows activation.
  if(card&&on){
   float badge=dp(Math.max(20f,rows[6]/2f+4f));
   paint.setStyle(Paint.Style.FILL);
   paint.setColor(tileBackground(false,true,night));
   draw.drawCircle(cx,cy,badge,paint);
  }
  ImageView icon=v.findViewById(android.R.id.icon);
  Drawable d=icon==null?null:icon.getDrawable();
  if(d instanceof android.graphics.drawable.LayerDrawable){
   android.graphics.drawable.LayerDrawable layers=(android.graphics.drawable.LayerDrawable)d;
   d=layers.getDrawable(layers.getNumberOfLayers()-1);
  }
  if(d!=null&&d.getConstantState()!=null){
   String id=specs[i];
   if(sources.get(id)!=d){
    if(sources.size()>64){sources.clear();icons.clear();}
    sources.put(id,d);icons.put(id,d.getConstantState().newDrawable(getResources()).mutate());
   }
   d=icons.get(id);d.setTint(ink);d.setState(icon.getDrawableState());d.setLevel(icon.getDrawable().getLevel());d.jumpToCurrentState();
   int s=dp(rows[card?6:7]*.5f);d.setBounds((int)cx-s,(int)cy-s,(int)cx+s,(int)cy+s);d.draw(draw);
  }else label(card?(i==0?"W":"⇅"):"•",cx,cy,dp(25),18,ink,true);
  String name=String.valueOf(getObjectField(state,"label")).replace("\"","");
  if(card){
   int fg=night?(on?Color.WHITE:0xffcdcdcf):on?0xff17181b:ink;
   float max=r.width()-dp(68);
   label(name,r.left+dp(54),cy-dp(10),max,16,fg,false);
   String sub=on?(i==0&&!"WLAN".equals(name)&&!"Wi-Fi".equals(name)?"已连接":"已开启"):"已关闭";
   text.setFakeBoldText(false);text.setTextSize(dp(13));text.setColor(night?(on?0xffdedede:0xffa4a4a6):on?0xff616268:0xff535761);
   text.setTextAlign(Paint.Align.LEFT);draw.drawText(sub,r.left+dp(54),cy+dp(14),text);
  }else if(labelAlpha>0)label(name,cx,cy+dp(36)+dp(5)*(1-labelAlpha),r.width()-dp(4),11,Color.argb((int)(255*labelAlpha),255,255,255),true);
  draw.restore();
 }
 void bar(int i,float amount){
  RectF r=boxes[i];float x=r.centerX(),y=r.bottom-dp(28),s=dp(rows[8]/3f);
  Path clip=new Path();clip.addRoundRect(r,dp(20),dp(20),Path.Direction.CW);
  draw.save();draw.clipPath(clip);draw.drawColor(night?0xdb28282a:0x66ffffff);
  paint.setColor(night?0xffb8b8ba:0xffdce7fb);draw.drawRect(r.left,r.bottom-amount*r.height(),r.right,r.bottom,paint);draw.restore();
  float line=r.bottom-amount*r.height();
  for(int part=0;part<(night?2:1);part++){
   draw.save();
   if(night)draw.clipRect(r.left,part==0?r.top:line,r.right,part==0?line:r.bottom);
   paint.setColor(night?(part==1?0xff28282b:0xffededee):0xff303945);paint.setStrokeWidth(dp(rows[8]/12f));paint.setStrokeCap(Paint.Cap.ROUND);
  if(i==14){
   draw.drawCircle(x,y,s*.75f,paint);
   for(int j=0;j<8;j++){draw.drawLine(x,y-s*1.2f,x,y-s*1.5f,paint);draw.rotate(45,x,y);}
  }else{
   Path p=new Path();p.moveTo(x-s*1.35f,y-s*.5f);p.rLineTo(s*.6f,0);p.lineTo(x,y-s*1.2f);p.lineTo(x,y+s*1.2f);p.lineTo(x-s*.75f,y+s*.5f);p.lineTo(x-s*1.35f,y+s*.5f);p.close();draw.drawPath(p,paint);
   paint.setStyle(Paint.Style.STROKE);
   if(amount>0){for(int j=1;j<=2;j++)draw.drawArc(x-s*j*.65f,y-s*j*.65f,x+s*j*.65f,y+s*j*.65f,-45,90,false,paint);}
   else draw.drawLine(x-s,y-s*1.4f,x+s*1.3f,y+s*1.4f,paint);
   paint.setStyle(Paint.Style.FILL);
  }
  draw.restore();
  }
 }
 protected void onDraw(Canvas canvas){
  if(!active)return;
  try{
   night=(getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK)==android.content.res.Configuration.UI_MODE_NIGHT_YES;
   draw=canvas;float w=getWidth(),top=((View)getObjectField(root,"header")).getHeight()+dp(6),g=dp(14),mid=Math.round(w*.49f),end=top+dp(rows[0]+rows[1])+g;
   boxes[0].set(dp(6),top,mid,top+dp(rows[0]));
   boxes[1].set(boxes[0].left,boxes[0].bottom+g,boxes[0].right,end);
   float bw=(w-mid-2*g-dp(6))/2;
   boxes[14].set(mid+g,top,mid+g+bw,end);boxes[15].set(w-dp(6)-bw,top,w-dp(6),end);
   if(slider<0&&!detailMoving&&!writeQueued&&SystemClock.uptimeMillis()-last>250){
    last=SystemClock.uptimeMillis();
    volume=audio.getStreamVolume(3)/(float)Math.max(1,audio.getStreamMaxVolume(3));
    light=readLight();
   }
   bar(14,light);bar(15,volume);
   Arrays.fill(targets,null);rest.clear();
   for(Object rec:records()){
    String id=spec(rec);
    if("wifi".equals(id))tile(rec,0);else if("cell".equals(id))tile(rec,1);else rest.add(rec);
   }
   grid(w,end+dp(7));
   removeCallbacks(refreshIdle);
   if(!detailMoving&&slider<0&&isShown()&&root.getY()+root.getHeight()>0)postDelayed(refreshIdle,420);
  }catch(Throwable t){failed=true;Log.e("MistQS","drawing",t);post(()->activate(false));}
  finally{draw=null;}
 }
 final RelativeDrag adjust=new RelativeDrag();
 int musicMax,musicStep;
 void releaseSlider(){
  if(slider==14){preview.close();flushLight();}slider=-1;invalidate();
  if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(false);
 }
 Details popup;
 int pending=-1;
 void tileClick(String id){
  for(Object rec:records())if(id.equals(spec(rec))){
   View v=(View)getObjectField(rec,"tileView");
   if(v instanceof ViewGroup&&((ViewGroup)v).getChildCount()>0&&((ViewGroup)v).getChildAt(0).performClick())return;
   if(v.performClick())return;
  }
  throw new IllegalStateException(id);
 }
 void detail(int i){
  if(popup!=null||!isShown()||!active)return;
  blocked=true;pressed=null;press(false);releaseSlider();
  try{
   performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
   Details d=new Details(this,i);d.show();if(d.dialog.isShowing())popup=d;
  }catch(Throwable t){Log.e("MistQS","show detail",t);}
 }
 final Runnable hold=()->{if(pending>=0)detail(pending);};
 public boolean onTouchEvent(MotionEvent e){
  float x=e.getX(),y=e.getY();int a=e.getActionMasked();
  try{
   if(a==0){
    preview.close();downX=x;downY=y;slider=-1;pressed=null;
    for(int j=0;j<14;j++)if(targets[j]!=null&&boxes[j].contains(x,y))pressed=specs[j];
    if(y<boxes[0].top||y>boxes[0].top-dp(6)+height(full))return false;
    for(int i=14;i<16;i++)if(boxes[i].contains(x,y)){slider=i;getParent().requestDisallowInterceptTouchEvent(true);}
   }
   if(a==0){
    blocked=glide!=null&&glide.isRunning();
    startPage=position;dragging=false;
    if(!blocked&&slider<0)press(true);
   }
   if(a==0){
    removeCallbacks(hold);
    pending=slider>=0?slider:("wifi".equals(pressed)?0:"cell".equals(pressed)?1:-1);
    if(pending>=0&&!blocked)postDelayed(hold,450);
   }else if(a!=2||Math.hypot(x-downX,y-downY)>dp(3)){
    pending=-1;removeCallbacks(hold);
   }
   if(a==1||a==3)press(false);
   if(slider>=0){
    if(a==MotionEvent.ACTION_DOWN){
     if(slider==14){
      float current=(float)callMethod(display,"getBrightness",0);
      if(!Float.isFinite(current)||current<0){releaseSlider();blocked=true;return true;}
      updateRange();light=range.decode(current);
     }else{
      musicMax=Math.max(1,audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
      musicStep=audio.getStreamVolume(AudioManager.STREAM_MUSIC);
      volume=(float)musicStep/musicMax;
     }
     adjust.start(e.getRawY(),slider==14?light:volume,boxes[slider].height(),dp(3));
    }else if(a==MotionEvent.ACTION_CANCEL||e.getPointerCount()>1){
     blocked=true;releaseSlider();
    }else if(a==MotionEvent.ACTION_MOVE||a==MotionEvent.ACTION_UP){
     float value=adjust.update(e.getRawY());
     if(Float.isFinite(value)){
      if(slider==14){
       updateLight(value);
      }else{
       volume=value;
       int step=Math.round(value*musicMax);
       if(step!=musicStep){audio.setStreamVolume(AudioManager.STREAM_MUSIC,step,0);musicStep=step;}
      }
     }
     if(a==MotionEvent.ACTION_UP)releaseSlider();
    }
   }else if(!blocked){
    float dx=x-downX,dy=y-downY;
    if(a==2&&full&&!dragging&&Math.abs(dx)>dp(8)&&Math.abs(dx)>Math.abs(dy)*1.2f){
     dragging=true;press(false);getParent().requestDisallowInterceptTouchEvent(true);
    }
    if(dragging){
     float next=startPage-dx/Math.max(1,getWidth());
     position=next<0?next*.16f:next>pages-1?pages-1+(next-pages+1)*.16f:next;
     if(a==1||a==3){
      dragging=false;getParent().requestDisallowInterceptTouchEvent(false);
      settle(a==1&&Math.abs(dx)>dp(36)?page+(dx<0?1:-1):page);
     }
    }else if(a==1&&Math.hypot(dx,dy)<dp(14)){
     for(int i=0;i<14;i++)if(targets[i]!=null&&boxes[i].contains(x,y)){
      if(!specs[i].equals(pressed))break;Log.i("MistQS","action "+specs[i]+" slot "+i);View target=targets[i];if(target instanceof ViewGroup&&((ViewGroup)target).getChildCount()>0)target=((ViewGroup)target).getChildAt(0);
      if(i<2&&x>boxes[i].right-dp(29))detail(i);else if(e.getEventTime()-e.getDownTime()>500)target.performLongClick();
      else {
       if("nfc".equals(specs[i]))nfc.beforeClick();
       else if(isLocation(specs[i]))location.beforeClick();
       if(!target.performClick())targets[i].performClick();
      }
      break;
     }
    }
   }
   invalidate();
  }catch(Throwable t){blocked=true;releaseSlider();Log.e("MistQS","touch",t);}
  return true;
 }
}







