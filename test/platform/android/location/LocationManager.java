package android.location;
public class LocationManager {
 public static final String GPS_PROVIDER="gps",NETWORK_PROVIDER="network";
 public final java.util.Set<String> active=java.util.concurrent.ConcurrentHashMap.newKeySet();
 public volatile boolean failInject,failRemoval,modern,failSecond;
 public boolean isLocationEnabled(){return true;}
 public boolean isProviderEnabled(String key){return true;}
 public void addTestProvider(String key,Object... config){
  modern=config.length==1;
  if(failSecond&&key.equals(NETWORK_PROVIDER))throw new SecurityException();
  if(!active.add(key))throw new IllegalStateException("stale provider");
 }
 public void setTestProviderEnabled(String key,boolean b){}
 public void setTestProviderLocation(String key,Location value){
  if(failInject||!active.contains(key))throw new IllegalStateException();
 }
 public void removeTestProvider(String key){
  if(failRemoval)throw new SecurityException();
  if(!active.remove(key))throw new IllegalArgumentException();
 }
}
