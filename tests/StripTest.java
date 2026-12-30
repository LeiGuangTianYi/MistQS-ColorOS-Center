package dev.mist.qs;
public final class StripTest {
 public static void main(String[] args) {
  int[] r={80,80,56,88,88,88,24,34,24,6,5,0,0,4};
  if(StripLayout.height(r,false)!=27)throw new AssertionError();
  int n=0;
  for(int a=0;a<=24;a++)for(int b=0;b<=40;b++)for(int l=0;l<=4;l++)
   for(int w:new int[]{0,1,52,100})for(int t=1;t<=8;t++){
    r[9]=a;r[10]=b;r[11]=l;r[12]=w;r[13]=t;
    int c=StripLayout.center(r);
    if(c-8<a+l || StripLayout.height(r,false)-c-8-b!=(w>0?4+t:0)
       || StripLayout.height(r,true)-c-StripLayout.DOT_Y<4)throw new AssertionError();
    n++;
   }
  System.out.println(n+" strip layout checks passed");
 }
}
