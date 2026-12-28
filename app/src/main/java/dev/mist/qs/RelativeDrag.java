package dev.mist.qs;

// The origin is the current setting, independent of the finger's screen position.
final class RelativeDrag {
 private float previous, value, span, slop;
 private boolean moving;
 void start(float y,float initial,float height,float threshold){
  previous=y; value=initial; span=Math.max(1f,height); slop=threshold; moving=false;
 }
 float update(float y){
  float delta=previous-y;
  if(!moving){
   if(Math.abs(delta)<=slop)return Float.NaN;
   delta-=Math.copySign(slop,delta);
   moving=true;
  }
  previous=y;
  float next=Math.max(0f,Math.min(1f,value+delta/span));
  if(next==value)return Float.NaN;
  value=next;
  return value;
 }
}
