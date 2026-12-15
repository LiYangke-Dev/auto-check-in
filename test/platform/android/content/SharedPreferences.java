package android.content;
public class SharedPreferences {
 private final java.util.Map<String,Object> p=new java.util.concurrent.ConcurrentHashMap<>();
 public boolean getBoolean(String k,boolean v){return (Boolean)p.getOrDefault(k,v);}
 public String getString(String k,String v){return (String)p.getOrDefault(k,v);}
 public SharedPreferences edit(){return this;}
 public SharedPreferences putString(String k,String v){p.put(k,v);return this;}
 public SharedPreferences putBoolean(String k,boolean v){p.put(k,v);return this;}
 public SharedPreferences remove(String k){p.remove(k);return this;}
 public boolean commit(){return true;}
}
