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
 String caption(String name,int index,int value){
  boolean hidden=value==0&&(index==StripLayout.LINE||index==StripLayout.WIDTH);
  return name+"     "+(hidden?"已隐藏":value+" dp");
 }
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
  String[] names={"Wi-Fi 卡片","移动数据卡片","首屏快捷开关","展开第一行","展开第二行","展开第三行","网络卡片图标","快捷开关图标","亮度和音量图标",
    "快捷开关与流量间距","流量与首条通知间距","上方分隔线粗细","下方短横条长度","下方短横条粗细"};
  for(int i=0;i<bars.length;i++){
   if(i==6)title("图标大小",17,0xff88afff);
   if(i==StripLayout.ABOVE){
    title("沿竖条上滑增加，下滑减小。轻点或按住不动会保留当前值。",13,0xffa9bbd9);
    Button icons=new Button(this);icons.setText("仅重置图标大小");
    icons.setOnClickListener(v->{for(int k=6;k<StripLayout.ABOVE;k++)bars[k].setProgress(Prefs.DEF[k]);});
    body.addView(icons);
    title("流量栏与通知",17,0xff88afff);
    title("分隔线粗细或短横条长度调到 0 即可隐藏，不再占位。短横条只在折叠时显示。",13,0xffa9bbd9);
   }
   if(i==0||i==3)title(i==0?"首屏与双竖条":"展开网格",17,0xff88afff);
   TextView t=title("",15,-1);
   SeekBar b=bars[i]=new SeekBar(this);b.setMin(Prefs.MIN[i]);b.setMax(Prefs.MAX[i]);
   final int j=i;
   b.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
    public void onProgressChanged(SeekBar s,int value,boolean user){t.setText(caption(names[j],j,value));}
    public void onStartTrackingTouch(SeekBar s){}
    public void onStopTrackingTouch(SeekBar s){}
   });
   b.setProgress(p.getInt("r"+i,Prefs.DEF[i]));t.setText(caption(names[i],i,b.getProgress()));body.addView(b,-1,dp(38));
  }
  Button compact=new Button(this);compact.setText("仅恢复流量栏紧凑布局");
  compact.setOnClickListener(v->{for(int i=StripLayout.ABOVE;i<bars.length;i++)bars[i].setProgress(Prefs.DEF[i]);});
  body.addView(compact);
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

