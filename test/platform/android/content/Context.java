package android.content;
public class Context {
 public final android.location.LocationManager manager=new android.location.LocationManager();
 public final android.app.AppOpsManager ops=new android.app.AppOpsManager();
 private final SharedPreferences prefs=new SharedPreferences();
 public SharedPreferences getSharedPreferences(String key,int mode){return prefs;}
 public Context getApplicationContext(){return this;}
 public int checkSelfPermission(String key){return 0;}
 public String getPackageName(){return "com.autocheck.app";}
 public <T>T getSystemService(Class<T> c){return c.cast(c.isInstance(ops)?ops:manager);}
}
