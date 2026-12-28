package dev.mist.qs;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.media.AudioManager;
import android.net.wifi.*;
import android.provider.Settings;
import android.telephony.*;
import android.util.Log;
import android.view.*;
import android.widget.*;
import java.util.*;
import static de.robv.android.xposed.XposedHelpers.*;

final class Details {
 final Board b;
 final Context c;
 final Dialog dialog;
 final LinearLayout panel;
 final int kind;
 int dp(float x){return b.dp(x);}
 interface Action{void run() throws Throwable;}
 void safe(Action a){try{a.run();}catch(Throwable t){Log.w("MistQS","detail",t);Toast.makeText(c,"请在系统设置中完成操作",0).show();}}
 GradientDrawable bg(int color,int radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;}
 Details(Board board,int k){
  b=board;c=b.getContext();kind=k;
  dialog=new Dialog(c,android.R.style.Theme_Material_Dialog_NoActionBar);
  Window w=dialog.getWindow();w.setType(2017);w.setBackgroundDrawable(new ColorDrawable(0));w.setDimAmount(.58f);
  w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND|WindowManager.LayoutParams.FLAG_SECURE);
  panel=new LinearLayout(c);panel.setOrientation(1);panel.setPadding(dp(14),dp(16),dp(14),dp(16));panel.setBackground(bg(0xf9242529,32));
  dialog.setContentView(panel);dialog.setCanceledOnTouchOutside(true);
  dialog.setOnDismissListener(d->{b.endDetailDrag();b.invalidate();b.popup=null;});
 }
 void show(){
  if(c.getSystemService(KeyguardManager.class).isKeyguardLocked())return;
  build();dialog.show();dialog.getWindow().setLayout(Math.min(b.getWidth()-dp(12),dp(332)),-2);
  panel.setAlpha(0);panel.setScaleX(.91f);panel.setScaleY(.91f);panel.animate().alpha(1).scaleX(1).scaleY(1).setDuration(205).start();
 }
 void build(){
  panel.removeAllViews();
  if(kind==14)brightness();else if(kind==15)volume();else{
   safe(()->{if(kind==0)wifi();else mobile();});
   add(button("更多设置",false,()->open(kind==0?Settings.ACTION_WIFI_SETTINGS:Settings.ACTION_WIRELESS_SETTINGS)),48);
  }
 }
 void refresh(){panel.postDelayed(()->{if(dialog.isShowing())safe(this::build);},500);}
 void open(String s){
  dialog.dismiss();callMethod(c.getSystemService("statusbar"),"collapsePanels");
  c.startActivity(new Intent(s).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
 }
 TextView button(String s,boolean on,Action a){
  TextView t=new TextView(c);t.setText(s);t.setTextSize(15);t.setTextColor(on?0xff15161a:0xffeeeeef);t.setGravity(Gravity.CENTER);
  t.setPadding(dp(8),0,dp(8),0);t.setMaxLines(2);t.setEllipsize(android.text.TextUtils.TruncateAt.END);
  t.setBackground(bg(on?0xffeeeeef:0xff3a3b40,18));t.setOnClickListener(v->safe(a));return t;
 }
 void add(View v,int h){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(h));p.setMargins(0,dp(4),0,dp(4));panel.addView(v,p);}
 LinearLayout row(int h){LinearLayout r=new LinearLayout(c);r.setGravity(Gravity.CENTER);add(r,h);return r;}
 void part(LinearLayout r,View v,float weight){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-1,weight);p.setMargins(dp(4),0,dp(4),0);r.addView(v,p);}
 void title(String name,boolean on,Action a){
  LinearLayout r=row(44);TextView t=new TextView(c);t.setText(name);t.setTextSize(22);t.setTextColor(-1);t.setGravity(Gravity.CENTER_VERTICAL);part(r,t,3);
  Switch sw=new Switch(c);sw.setChecked(on);sw.setOnClickListener(v->{safe(a);refresh();});part(r,sw,1);
 }
 void brightness(){
  LinearLayout r=row(190);r.addView(new Meter(-1,"亮度"),dp(84),-1);
  ContentResolver cr=c.getContentResolver();
  boolean auto=Settings.System.getInt(cr,"screen_brightness_mode",0)==1;
  LinearLayout buttons=row(55);
  part(buttons,button("自动亮度",auto,()->{Settings.System.putInt(cr,"screen_brightness_mode",auto?0:1);refresh();}),1);
  part(buttons,button("深色模式",b.night,()->{dialog.dismiss();b.tileClick("night");}),1);
  part(buttons,button("护眼模式",Settings.System.getInt(cr,"screen_paper_mode_enabled",0)==1,()->{b.tileClick("papermode");refresh();}),1);
 }
 void volume(){
  LinearLayout r=row(184);int[] streams={3,2,4,5};String[] names={"媒体","铃声","闹钟","通知"};
  for(int j=0;j<4;j++)part(r,new Meter(streams[j],names[j]),1);
  timer(false);timer(true);
 }
 void timer(boolean zen){
  Class<?> sm=findClass("android.provider.MiuiSettings$SoundMode",c.getClassLoader());
  boolean on=(boolean)callStaticMethod(sm,zen?"isZenModeOn":"isSilenceModeOn",c);
  LinearLayout r=row(54);
  part(r,button(zen?"勿扰":"静音",on,()->{b.tileClick(zen?"quietmode":"mute");refresh();}),1);
  FrameLayout f=new FrameLayout(c);f.setBackground(bg(0xff414249,18));part(r,f,2.5f);
  TextView t=new TextView(c);t.setGravity(Gravity.CENTER);t.setTextColor(-1);t.setText("滑动定时");f.addView(t,-1,-1);
  int[] mins={0,30,60,120,240,480};
  f.setOnTouchListener((v,e)->{
   int idx=Math.round(b.clamp(e.getX()/Math.max(1,v.getWidth()))*(mins.length-1));int m=mins[idx];
   if(e.getActionMasked()==0){v.setTag(e.getX());return true;}
   if(v.getTag()==null||Math.abs(e.getX()-(float)v.getTag())<dp(5))return true;
   t.setText(m==0?"关闭定时":m+" 分钟");
   if(e.getActionMasked()==1)safe(()->{
    if(zen)callStaticMethod(sm,"setZenModeForDuration",c,m,"MistQS");
    else{
     AlarmManager am=c.getSystemService(AlarmManager.class);
     PendingIntent pi=PendingIntent.getBroadcast(c,0,new Intent("com.android.settings.silentmode.COUNT_DOWN_TURN_OFF"),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
     am.cancel(pi);long until=m==0?0:System.currentTimeMillis()+m*60000L;
     if(m>0){am.setExact(AlarmManager.RTC_WAKEUP,until,pi);callStaticMethod(sm,"setSilenceModeOn",c,true);}
     Settings.Secure.putLong(c.getContentResolver(),"remain_time",until);
    }
    Toast.makeText(c,t.getText(),0).show();refresh();
   });
   return true;
  });
 }
 class Meter extends View{
  final int stream;final String name;final RelativeDrag drag=new RelativeDrag();final Paint p=new Paint(3);
  int max,step;float value;
  Meter(int id,String s){super(c);stream=id;name=s;setContentDescription(s);read();}
  void read(){
   if(stream<0)value=b.clamp((float)Math.sqrt((float)callMethod(b.display,"getBrightness",0)));
   else{max=Math.max(1,b.audio.getStreamMaxVolume(stream));step=b.audio.getStreamVolume(stream);value=(float)step/max;}
  }
  protected void onDraw(Canvas canvas){
   float w=getWidth(),h=getHeight();Path path=new Path();path.addRoundRect(0,0,w,h,dp(22),dp(22),Path.Direction.CW);
   canvas.clipPath(path);canvas.drawColor(0xff48494d);p.setColor(-1);canvas.drawRect(0,h*(1-value),w,h,p);
   p.setTextAlign(Paint.Align.CENTER);p.setFakeBoldText(true);p.setTextSize(dp(14));p.setColor(value*h>dp(24)?0xff396bed:-1);
   if(stream>=0)canvas.drawText(name,w/2,h-dp(18),p);
  }
  public boolean onTouchEvent(MotionEvent e){
   safe(()->{
    int a=e.getActionMasked();
    if(a==0){read();if(stream<0||stream==3)b.detailMoving=true;drag.start(e.getRawY(),value,getHeight(),dp(3));}
    else if((a==2||a==1)&&e.getPointerCount()==1){
     float f=drag.update(e.getRawY());if(!Float.isFinite(f))return;
     value=f;
     if(stream==3){b.volume=f;b.postInvalidateOnAnimation();}
     if(stream<0)b.updateLight(f);
     else if(step!=Math.round(f*max)){step=Math.round(f*max);b.audio.setStreamVolume(stream,step,0);}
     invalidate();
    }
   });
   if(e.getActionMasked()==1||e.getActionMasked()==3)b.endDetailDrag();
   return true;
  }
 }
 void wifi(){
  WifiManager wm=c.getSystemService(WifiManager.class);boolean on=wm.isWifiEnabled();
  title("WLAN",on,()->b.tileClick("wifi"));if(!on)return;
  ScrollView scroll=new ScrollView(c);LinearLayout list=new LinearLayout(c);list.setOrientation(1);scroll.addView(list);add(scroll,284);
  new Thread(()->{
   try{
    WifiInfo info=wm.getConnectionInfo();String active=info==null?"":info.getSSID().replace("\"","");
    Map<String,Integer> saved=new HashMap<>();
    try{for(WifiConfiguration cfg:wm.getConfiguredNetworks())if(cfg.SSID!=null)saved.put(cfg.SSID.replace("\"",""),cfg.networkId);}catch(Throwable ignored){}
    Set<String> names=new LinkedHashSet<>();if(!active.isEmpty()&&!active.equals("<unknown ssid>"))names.add(active);
    List<ScanResult> results=new ArrayList<>(wm.getScanResults());results.sort((a,z)->Integer.compare(z.level,a.level));
    for(ScanResult s:results)if(!s.SSID.isEmpty())names.add(s.SSID);
    panel.post(()->safe(()->{
     if(!list.isAttachedToWindow())return;
     for(String name:names){
      boolean connected=active.equals(name);Integer id=saved.get(name);
      TextView t=button(name+(connected?"\n已连接":id!=null?"\n已保存":""),connected,()->{
       if(connected||id==null||!wm.enableNetwork(id,true))open(Settings.ACTION_WIFI_SETTINGS);else refresh();
      });
      t.setGravity(Gravity.CENTER_VERTICAL);t.setPadding(dp(18),0,dp(12),0);
      LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(60));lp.bottomMargin=dp(6);list.addView(t,lp);
     }
     if(names.isEmpty())list.addView(button("查看可用网络",false,()->open(Settings.ACTION_WIFI_SETTINGS)),-1,dp(52));
    }));
   }catch(Throwable t){Log.w("MistQS","wifi list",t);panel.post(()->list.addView(button("查看可用网络",false,()->open(Settings.ACTION_WIFI_SETTINGS)),-1,dp(52)));}
  },"MistWifi").start();
 }
 void mobile(){
  SubscriptionManager sm=c.getSystemService(SubscriptionManager.class);int active=SubscriptionManager.getDefaultDataSubscriptionId();
  TelephonyManager tm=c.getSystemService(TelephonyManager.class).createForSubscriptionId(active);
  title("移动数据",tm.isDataEnabled(),()->b.tileClick("cell"));
  List<SubscriptionInfo> subs=sm.getActiveSubscriptionInfoList();if(subs==null)return;
  for(SubscriptionInfo sub:subs){
   int id=sub.getSubscriptionId();String number=sub.getNumber();
   String desc="SIM "+(sub.getSimSlotIndex()+1)+"    "+sub.getDisplayName();
   if(number!=null&&number.length()>4)desc+="\n•••• "+number.substring(number.length()-4);
   add(button(desc,id==active,()->{if(id!=active){callMethod(sm,"setDefaultDataSubId",id);refresh();}}),72);
  }
  if(subs.size()>1){
   boolean smart=Settings.Global.getInt(c.getContentResolver(),"smart_dual_sim",0)==1;
   title("智能双卡",smart,()->Settings.Global.putInt(c.getContentResolver(),"smart_dual_sim",smart?0:1));
  }
 }
}
