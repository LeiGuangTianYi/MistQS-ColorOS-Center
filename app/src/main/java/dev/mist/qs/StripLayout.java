package dev.mist.qs;

/** Geometry in dp shared by the collapsed height, expanded height and drawing. */
final class StripLayout {
 static final int ABOVE=9, BELOW=10, LINE=11, WIDTH=12, THICKNESS=13;
 static final int HALF_TEXT=8, DOT_Y=18;
 static int center(int[] r){
  return r[ABOVE]+HALF_TEXT+(r[LINE]>0?4+r[LINE]:0);
 }
 static int height(int[] r,boolean expanded){
  int textBottom=center(r)+HALF_TEXT;
  if(expanded)return center(r)+DOT_Y+10;
  return textBottom+r[BELOW]+(r[WIDTH]>0?4+r[THICKNESS]:0);
 }
}
