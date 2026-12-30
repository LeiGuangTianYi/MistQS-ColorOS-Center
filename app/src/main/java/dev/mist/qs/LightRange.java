package dev.mist.qs;

// Normalized UI position and the display's allowed linear brightness range.
final class LightRange {
 float min=.000366256f,max=1f;
 void configure(float lo,float hi){
  if(Float.isFinite(lo)&&Float.isFinite(hi)&&lo>=0&&hi<=1&&hi>lo){min=lo;max=hi;}
 }
 float encode(float position){
  if(position<=0)return min;
  if(position>=1)return max;
  return min+(max-min)*position*position;
 }
 float decode(float actual){
  // Low-end display rounding and the settling ramp can read slightly above min.
  if(!Float.isFinite(actual)||actual<=min+Math.min(.00012f,(max-min)*.00012f))return 0;
  if(actual>=max)return 1;
  return (float)Math.sqrt((actual-min)/(max-min));
 }
}

