package android.content;
import java.lang.reflect.Proxy;
public class Context {
 public String getPackageName(){return "com.autocheck.app";}
 public SharedPreferences getSharedPreferences(String name,int mode){
  SharedPreferences.Editor editor=(SharedPreferences.Editor)Proxy.newProxyInstance(getClass().getClassLoader(),
   new Class[]{SharedPreferences.Editor.class},(p,m,a)->p);
  return (SharedPreferences)Proxy.newProxyInstance(getClass().getClassLoader(),
   new Class[]{SharedPreferences.class},(p,m,a)->editor);
 }
}
