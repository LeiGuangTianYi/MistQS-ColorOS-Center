package dev.mist.qs;

import android.content.*;
import android.nfc.*;
import android.location.LocationManager;
import android.os.SystemClock;
import android.util.Log;
import static de.robv.android.xposed.XposedHelpers.*;

// The extra tiles shown in the compact panel are not necessarily listening
// through MiuiQuickQSPanel. Keep the native tile current for its click handler.
final class TileSync {
 final boolean location;
 Board b;
 Object tile;
 final Object token=new Object();
 NfcAdapter adapter;
 boolean registered,known,on;
 long sampled;
 TileSync(Board view,boolean isLocation){b=view;location=isLocation;}
 final BroadcastReceiver changes=new BroadcastReceiver(){
  public void onReceive(Context c, Intent i){
   if(location){
    // Read only the system on/off switch, never any location coordinates.
    sample();refresh();b.invalidate();schedule();return;
   }
   int state=i.getIntExtra(NfcAdapter.EXTRA_ADAPTER_STATE,-1);
   if(state==NfcAdapter.STATE_ON||state==NfcAdapter.STATE_OFF){
    known=true;on=state==NfcAdapter.STATE_ON;sampled=SystemClock.uptimeMillis();
    refresh();b.invalidate();
   }
   schedule();
  }
 };
 final Runnable sync=()->{sample();refresh();b.invalidate();};
 void schedule(){b.removeCallbacks(sync);b.postDelayed(sync,350);}
 void refresh(){
  if(tile!=null)try{callMethod(tile,"refreshState");}catch(Throwable ignored){}
 }
 void sample(){
  try{
   if(location){
    LocationManager lm=b.getContext().getSystemService(LocationManager.class);
    if(lm!=null){on=lm.isLocationEnabled();known=true;}
   }else{
    if(adapter==null)adapter=NfcAdapter.getDefaultAdapter(b.getContext());
    if(adapter!=null){on=adapter.isEnabled();known=true;}
   }
  }catch(Throwable ignore){}
  sampled=SystemClock.uptimeMillis();
 }
 void beforeClick(){sample();refresh();schedule();}
 boolean read(Object target,boolean fallback){
  if(tile!=target){
   unbind();tile=target;
   try{callMethod(tile,"setListening",token,true);}catch(Throwable e){Log.w("MistQS","tile listener",e);}
   try{
    b.getContext().registerReceiver(changes,new IntentFilter(location?LocationManager.MODE_CHANGED_ACTION:NfcAdapter.ACTION_ADAPTER_STATE_CHANGED),Context.RECEIVER_EXPORTED);
    registered=true;
   }catch(Throwable e){Log.w("MistQS","tile state receiver",e);}
   sample();if(location)refresh();
  }
  if(SystemClock.uptimeMillis()-sampled>1200)sample();
  return known?on:fallback;
 }
 void unbind(){
  b.removeCallbacks(sync);
  if(registered)try{b.getContext().unregisterReceiver(changes);}catch(Throwable ignored){}
  if(tile!=null)try{callMethod(tile,"setListening",token,false);}catch(Throwable ignored){}
  tile=null;registered=false;known=false;
 }
}

