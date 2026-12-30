package dev.mist.qs;
import android.content.*;
import android.database.*;
import android.net.Uri;
public class Prefs extends ContentProvider {
 static final Uri URI=Uri.parse("content://dev.mist.qs.config/rows");
 // Keep the original r0..r8 keys stable across upgrades.
 static final int[] DEF={70,70,74,88,88,88,24,24,24, 6,5,0,0,4};
 static final int[] MIN={52,52,56,74,74,74,16,16,16, 0,0,0,0,1};
 static final int[] MAX={112,112,112,112,112,112,36,36,36, 24,40,4,100,8};
 public boolean onCreate(){return true;}
 public Cursor query(Uri u,String[] a,String b,String[] c,String d){
  MatrixCursor m=new MatrixCursor(new String[]{"height"});
  SharedPreferences p=getContext().getSharedPreferences("rows",0);
  for(int i=0;i<DEF.length;i++)m.addRow(new Object[]{p.getInt("r"+i,DEF[i])});
  return m;
 }
 public String getType(Uri u){return "vnd.android.cursor.dir/height";}
 public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
 public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
 public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
}
