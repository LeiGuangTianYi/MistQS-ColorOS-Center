package dev.mist.qs;
import android.app.*;
import android.os.*;
import android.content.*;
import android.widget.*;
import android.view.*;
import android.graphics.drawable.*;
public class Main extends Activity {
 LinearLayout body;
 int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 TextView title(String s,int size,int color){
  TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setPadding(0,dp(9),0,dp(6));body.addView(t);return t;
 }
 public void onCreate(Bundle state){
  super.onCreate(state);
  ScrollView scroll=new ScrollView(this);body=new LinearLayout(this);body.setOrientation(1);
  body.setPadding(dp(24),dp(44),dp(24),dp(48));scroll.addView(body);scroll.setBackgroundColor(0xff10141e);setContentView(scroll);
  title("雾屿控制中心",29,-1);
  title("经典模式  /  竖屏     ·     尺寸单位 dp",14,0xffa9bbd9);
  SharedPreferences p=getSharedPreferences("rows",0);
  SeekBar[] bars=new SeekBar[Prefs.DEF.length];
  String[] names={"Wi-Fi 卡片","移动数据卡片","首屏快捷开关","展开第一行","展开第二行","展开第三行","网络卡片图标","快捷开关图标","亮度和音量图标"};
  for(int i=0;i<bars.length;i++){
   if(i==6)title("图标大小",17,0xff88afff);
   if(i==0||i==3)title(i==0?"首屏与双竖条":"展开网格",17,0xff88afff);
   TextView t=title("",15,-1);
   SeekBar b=bars[i]=new SeekBar(this);b.setMin(Prefs.MIN[i]);b.setMax(Prefs.MAX[i]);
   final int j=i;
   b.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
    public void onProgressChanged(SeekBar s,int value,boolean user){t.setText(names[j]+"     "+value+" dp");}
    public void onStartTrackingTouch(SeekBar s){}
    public void onStopTrackingTouch(SeekBar s){}
   });
   b.setProgress(p.getInt("r"+i,Prefs.DEF[i]));t.setText(names[i]+"     "+b.getProgress()+" dp");body.addView(b,-1,dp(38));
  }
  title("沿竖条上滑增加，下滑减小。轻点或按住不动会保留当前值。",13,0xffa9bbd9);
  Button icons=new Button(this);icons.setText("仅重置图标大小");
  icons.setOnClickListener(v->{for(int i=6;i<bars.length;i++)bars[i].setProgress(Prefs.DEF[i]);});
  body.addView(icons);
  Button save=new Button(this),reset=new Button(this);save.setText("保存并应用");reset.setText("恢复全部默认尺寸");
  save.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff396bf0));
  body.addView(save);
  Button align=new Button(this);align.setText("两张网络卡片等高并保存");body.addView(align);
  align.setOnClickListener(v->{int h=Math.round((bars[0].getProgress()+bars[1].getProgress())*.5f);bars[0].setProgress(h);bars[1].setProgress(h);save.performClick();});
  body.addView(reset);
  save.setOnClickListener(v->{SharedPreferences.Editor e=p.edit();for(int i=0;i<bars.length;i++)e.putInt("r"+i,bars[i].getProgress());e.apply();getContentResolver().notifyChange(Prefs.URI,null);Toast.makeText(this,"已保存，请重新下拉查看",0).show();});
  reset.setOnClickListener(v->{for(int i=0;i<bars.length;i++)bars[i].setProgress(Prefs.DEF[i]);save.performClick();});
  title("在 LSPosed 中只勾选系统界面，首次启用需重启系统界面。亮度和媒体音量条随两张卡片同步伸缩。",13,0xffa9bbd9);
 }
}

