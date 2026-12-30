package dev.mist.qs;
import android.app.usage.NetworkStats;
import android.app.usage.NetworkStatsManager;
import android.content.Context;
import android.graphics.*;
import android.net.ConnectivityManager;
import android.os.SystemClock;
import android.telephony.*;
import android.util.Log;
import java.util.*;

final class UsageStrip {
 private final Board board;
 private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final Context context;
 private long next;
 private boolean busy;
 private String[] entries={"流量统计中…"};
 UsageStrip(Board b){board=b;context=b.getContext();}
 void refresh(){
  if(busy||SystemClock.elapsedRealtime()<next)return;
  busy=true;
  new Thread(()->{
   String[] result;
   try{result=query();}
   catch(Throwable t){result=new String[]{"流量暂不可用"};Log.w("MistQS","usage "+t.getClass().getSimpleName());}
   String[] data=result;
   board.post(()->{
    busy=false;entries=data;
    next=SystemClock.elapsedRealtime()+30000;
    board.invalidate();
   });
  },"MistMobileUsage").start();
 }
 static String format(long n){
  if(n<0)return "—";
  if(n==0)return "0 B";
  double scaled=n;String[] units={"B","KB","MB","GB","TB"};int u=0;
  while(scaled>=1024&&u<units.length-1){scaled/=1024;u++;}
  String fmt=scaled>=100||u==0?"%.0f":scaled>=10?"%.1f":"%.2f";
  return String.format(Locale.US,fmt,scaled)+units[u];
 }
 private long bytes(NetworkStatsManager mgr,String subscriber,long from,long to){
  if(subscriber==null||subscriber.isEmpty())return -1;
  try{
   NetworkStats.Bucket bucket=mgr.querySummaryForDevice(ConnectivityManager.TYPE_MOBILE,subscriber,from,to);
   if(bucket==null)return -1;
   return bucket.getRxBytes()+bucket.getTxBytes();
  }catch(Throwable e){Log.w("MistQS","mobile stats "+e.getClass().getSimpleName());return -1;}
 }
 private String[] query(){
  SubscriptionManager sm=context.getSystemService(SubscriptionManager.class);
  TelephonyManager tm=context.getSystemService(TelephonyManager.class);
  NetworkStatsManager mgr=context.getSystemService(NetworkStatsManager.class);
  List<SubscriptionInfo> all=sm.getActiveSubscriptionInfoList();
  if(all==null||all.isEmpty())return new String[]{"无可用 SIM 卡"};
  TreeMap<Integer,Integer> slots=new TreeMap<>();
  for(SubscriptionInfo info:all)if(info.getSimSlotIndex()>=0)slots.put(info.getSimSlotIndex(),info.getSubscriptionId());
  if(slots.isEmpty())return new String[]{"无可用 SIM 卡"};
  Calendar clock=Calendar.getInstance();
  long now=clock.getTimeInMillis();
  clock.set(Calendar.HOUR_OF_DAY,0);clock.set(Calendar.MINUTE,0);
  clock.set(Calendar.SECOND,0);clock.set(Calendar.MILLISECOND,0);
  long today=clock.getTimeInMillis();
  clock.set(Calendar.DAY_OF_MONTH,1);long month=clock.getTimeInMillis();
  List<String> lines=new ArrayList<>();Set<String> seen=new HashSet<>();
  for(Map.Entry<Integer,Integer> slot:slots.entrySet()){
   String subscriber=null;
   try{subscriber=tm.createForSubscriptionId(slot.getValue()).getSubscriberId();}catch(Throwable ignored){}
   // Never query a wildcard subscriber. It would merge both SIMs.
   if(subscriber!=null&&!seen.add(subscriber))subscriber=null;
   long day=bytes(mgr,subscriber,today,now),total=bytes(mgr,subscriber,month,now);
   String prefix=slots.size()>1?"卡"+(slot.getKey()+1)+"  ":"";
   lines.add(prefix+"今日 "+format(day)+"   本月 "+format(total));
   if(lines.size()==2)break;
  }
  return lines.toArray(new String[0]);
 }
 void draw(Canvas canvas,float width,float top,boolean dark){
  refresh();
  float unit=board.density;
  pen.setStyle(Paint.Style.FILL);pen.setStrokeWidth(Math.max(1,unit*.5f));
  pen.setColor(dark?0x42ffffff:0x50ffffff);
  int[] r=board.rows;
  float center=top+board.dp(StripLayout.center(r));
  if(r[StripLayout.LINE]>0){
   float lineY=top+unit*(r[StripLayout.ABOVE]+r[StripLayout.LINE]*.5f);
   pen.setStrokeWidth(unit*r[StripLayout.LINE]);
   canvas.drawLine(unit*6,lineY,width-unit*6,lineY,pen);
   pen.setStrokeWidth(Math.max(1,unit*.5f));
  }
  float part=width/entries.length;
  if(entries.length==2)canvas.drawLine(part,center-unit*7,part,center+unit*7,pen);
  pen.setTextSize(unit*(entries.length==1?13:11.5f));pen.setTextAlign(Paint.Align.CENTER);
  pen.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
  float size=pen.getTextSize();
  for(String line:entries)size=Math.min(size,pen.getTextSize()*(part-10*unit)/Math.max(1,pen.measureText(line)));
  pen.setTextSize(size);
  pen.setColor(0xfff6f7fa);pen.setShadowLayer(unit*2,0,unit*.5f,0x99000000);
  float baseline=center-(pen.ascent()+pen.descent())/2;
  for(int j=0;j<entries.length;j++)canvas.drawText(entries[j],part*(j+.5f),baseline,pen);
  pen.clearShadowLayer();
 }
}
