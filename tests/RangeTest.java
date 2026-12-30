package dev.mist.qs;
public final class RangeTest{
 public static void main(String[] args){
  LightRange l=new LightRange();int count=0;
  for(float min:new float[]{0,.000366256f,.001f,.008f,.03f}){
   l.configure(min,1);
   if(l.encode(0)!=min||l.decode(min)!=0||l.decode(l.encode(0))!=0||l.encode(1)!=1)throw new AssertionError();
   float prev=min;
   for(int i=0;i<=1000;i++){
    float position=i/1000f,raw=l.encode(position);
    if(raw<prev||(position>.011f && Math.abs(l.decode(raw)-position)>.0011f))throw new AssertionError(position);
    prev=raw;count++;
   }
  }
  l.configure(.000366256f,1);if(l.decode(.0003958631f)!=0||l.decode(.00045586957f)!=0||l.decode(.001f)<=0)throw new AssertionError("bottom");
  System.out.println(count+" brightness samples passed");
 }
}

