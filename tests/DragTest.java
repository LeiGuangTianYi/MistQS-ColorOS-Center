package dev.mist.qs;
public class DragTest {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args){
  RelativeDrag d=new RelativeDrag();int count=0;
  for(int y:new int[]{410,550,720,890})for(int h:new int[]{354,522,714})for(int v=0;v<=29;v++){
   float base=v/29f;
   d.start(y,base,h,9);
   check(Float.isNaN(d.update(y))&&Float.isNaN(d.update(y+9))&&Float.isNaN(d.update(y-8)));
   for(int sign:new int[]{-1,1}){
    d.start(y,base,h,9);
    float expected=Math.min(1,Math.max(0,base+sign*60f/h));
    float actual=d.update(y-sign*69);
    check(expected==base?Float.isNaN(actual):Math.abs(actual-expected)<.00001);
    check(Float.isNaN(d.update(y-sign*69)));
    d.update(y-sign*1000);
    check(Math.abs(d.update(y-sign*990)-(sign>0?1-10f/h:10f/h))<.00001);
    count++;
   }
  }
  System.out.println(count+" drag cases passed");
 }
}
