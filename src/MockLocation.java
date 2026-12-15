package com.autocheck.app;

import android.Manifest;
import android.app.AppOpsManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Process;
import android.os.SystemClock;

// Built-in mock location engine. It only replaces the GPS and NETWORK providers with test
// providers while a Flow run is active, injects the saved target, and restores the real
// providers in stop(). No foreground service is used; the injector thread lives between
// start() and stop().
final class MockLocation {
 private static final String PREF_LAT="mockLat";
 private static final String PREF_LNG="mockLng";
 private static final String PREF_ACTIVE="mockActive";
 private static final String NONE="未选择";
 private static final String ERR_TARGET="请先选择目标位置";
 private static final String ERR_MOCK_APP="请将 AutoCheckIn 设为模拟位置信息应用";
 private static final String ERR_LOCATION="请开启系统定位服务";
 private static final String ERR_START="无法启动内置模拟定位";
 private static final long INTERVAL_MS=100L;
 // The deprecated addTestProvider() overload takes the same integer buckets as ProviderProperties:
 // power high=3, power low=1, accuracy fine=1, accuracy coarse=2.
 private static final int LEGACY_POWER_HIGH=3,LEGACY_POWER_LOW=1,LEGACY_ACCURACY_FINE=1,LEGACY_ACCURACY_COARSE=2;
 private static final Object LOCK=new Object();

 // The following three fields are guarded by LOCK.
 private static Engine engine;
 private static LocationManager lastManager;
 private static Context lastContext;

 // Process-wide state: start/stop can be called from Flow's worker thread.
 static void recoverPending(Context c){
  if(c==null)return;
  Context app=appContext(c);
  synchronized(LOCK){
   lastContext=app;
   SharedPreferences prefs=store(app);
   boolean marked=false;
   try{marked=prefs.getBoolean(PREF_ACTIVE,false);}catch(Exception ignored){}
   if(!marked||engine!=null)return;
   // The previous process died while injecting. Providers may still be registered with the
   // system, so remove our overrides once, before the next run needs them.
   try{
    LocationManager manager=app.getSystemService(LocationManager.class);
    if(manager!=null){
     lastManager=manager;
     // Without the mock app op the system rejects/ignores test-provider calls; do not make
     // calls that could belong to whichever app is currently selected instead.
     if(!removeProviders(manager))return;
    }else return;
   }catch(Exception ignored){return;}
   try{prefs.edit().remove(PREF_ACTIVE).commit();}catch(Exception ignored){}
  }
 }

 static boolean hasTarget(Context c){
  return target(c)!=null;
 }

 static double[] target(Context c){
  if(c==null)return null;
  try{
   SharedPreferences prefs=store(c);
   String lat=prefs.getString(PREF_LAT,null),lng=prefs.getString(PREF_LNG,null);
   if(lat==null||lng==null)return null;
   return MockRule.parse(lat,lng);
  }catch(Exception ignored){
   return null;
  }
 }

 static boolean clearTarget(Context c){
  synchronized(LOCK){
   return engine==null&&store(c).edit().remove(PREF_LAT).remove(PREF_LNG).commit();
  }
 }

 static void saveTarget(Context c,double lat,double lng){
  if(!MockRule.valid(lat,lng))throw new IllegalArgumentException("目标位置无效");
  store(c).edit().putString(PREF_LAT,Double.toString(lat)).putString(PREF_LNG,Double.toString(lng)).commit();
 }

 static String targetText(Context c){
  double[] point=target(c);
  return point==null?NONE:MockRule.format(point[0],point[1]);
 }

 @SuppressWarnings("deprecation")
 static boolean mockAppAllowed(Context c){
  if(c==null)return false;
  try{
   Context app=appContext(c);
   AppOpsManager ops=app.getSystemService(AppOpsManager.class);
   if(ops==null)return false;
   int uid=Process.myUid(),mode;
   if(Build.VERSION.SDK_INT>=Build.VERSION_CODES.Q)mode=Api29.checkMockOp(ops,uid,app.getPackageName());
   else mode=ops.checkOpNoThrow(AppOpsManager.OPSTR_MOCK_LOCATION,uid,app.getPackageName());
   return mode==AppOpsManager.MODE_ALLOWED;
  }catch(Exception ignored){
   return false;
  }
 }

 static boolean locationPermission(Context c){
  if(c==null)return false;
  try{
   return c.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED;
  }catch(Exception ignored){
   return false;
  }
 }

 static boolean locationEnabled(Context c){
  if(c==null)return false;
  try{
   LocationManager manager=c.getSystemService(LocationManager.class);
   if(manager==null||!manager.isLocationEnabled())return false;
   return manager.isProviderEnabled(LocationManager.GPS_PROVIDER);
  }catch(Exception ignored){
   return false;
  }
 }

 static boolean pending(Context c){return store(c).getBoolean(PREF_ACTIVE,false);}
 static boolean running(){
  synchronized(LOCK){return engine!=null;}
 }

 static void start(Context c)throws Exception{
  if(c==null)throw new Exception(ERR_TARGET);
  Context app=appContext(c);
  synchronized(LOCK){
   lastContext=app;
   // Stop any in-process run (and clear orphaned overrides) before validating a new run.
   stopLocked();
   double[] point=target(app);
   if(point==null)throw new Exception(ERR_TARGET);
   if(!mockAppAllowed(app))throw new Exception(ERR_MOCK_APP);
   LocationManager manager=app.getSystemService(LocationManager.class);
   if(manager==null)throw new Exception(ERR_LOCATION);
   lastManager=manager;
   // A previous mock app can leave GPS/NETWORK test providers behind when it is force-stopped
   // or loses mock access on Android 10. We are the
   // selected mock app now; clear stale overrides before checking the real GPS state and
   // installing our own providers.
   if(!removeProviders(manager))throw new Exception(ERR_START);
   if(!locationEnabled(app))throw new Exception(ERR_LOCATION);
   Engine next=null;
   try{
    // Mark before touching providers so a process death at any later point can be recovered
    // by recoverPending() on the next process start.
    if(!store(app).edit().putBoolean(PREF_ACTIVE,true).commit())throw new Exception(ERR_START);
    addTestProvider(manager,LocationManager.GPS_PROVIDER,true);
    manager.setTestProviderEnabled(LocationManager.GPS_PROVIDER,true);
    addTestProvider(manager,LocationManager.NETWORK_PROVIDER,false);
    manager.setTestProviderEnabled(LocationManager.NETWORK_PROVIDER,true);
    next=new Engine(manager,point[0],point[1]);
    inject(next);
    engine=next;
    next.thread.start();
   }catch(Exception failure){
    discardFailedStart(next,manager);
    if(failure instanceof SecurityException)throw new Exception(ERR_MOCK_APP,failure);
    throw new Exception(ERR_START,failure);
   }catch(Error failure){
    discardFailedStart(next,manager);
    throw failure;
   }
  }
 }

 static void stop(){
  Engine current=null;
  synchronized(LOCK){
   try{
    current=engine;
    engine=null;
    if(current!=null){
     current.cancelled=true;
     try{current.thread.interrupt();}catch(Exception ignored){}
    }
    if(removeProviders(current!=null?current.manager:lastManager))clearMarkerLocked();
   }catch(Exception ignored){}
  }
  // The worker wakes from sleep, sees the cleared session and exits; joining outside LOCK
  // avoids blocking it while it tries to take the same lock in its finally block.
  if(current!=null&&current.thread!=Thread.currentThread()){
   try{current.thread.join(300);}catch(InterruptedException interrupted){Thread.currentThread().interrupt();}
  }
 }

 private static void stopLocked(){
  Engine current=engine;
  engine=null;
  if(current!=null){
   current.cancelled=true;
   try{current.thread.interrupt();}catch(Exception ignored){}
  }
  if(removeProviders(current!=null?current.manager:lastManager))clearMarkerLocked();
 }

 private static void discardFailedStart(Engine next,LocationManager manager){
  if(engine==next)engine=null;
  if(next!=null){
   next.cancelled=true;
   try{next.thread.interrupt();}catch(Exception ignored){}
  }
  if(removeProviders(manager))clearMarkerLocked();
 }

 private static Context appContext(Context c){
  if(c==null)return null;
  Context app=c.getApplicationContext();
  return app==null?c:app;
 }

 // Same "auto" store as Timer.p(c). Kept local so this engine has no dependency on R/Timer
 // and can be syntax-checked on its own with only the Android platform jar.
 private static SharedPreferences store(Context c){
  return c.getSharedPreferences("auto",0);
 }


 private static void clearMarkerLocked(){
  Context c=lastContext;
  if(c==null)return;
  try{store(c).edit().remove(PREF_ACTIVE).commit();}catch(Exception ignored){}
 }

 @SuppressWarnings("deprecation")
 private static void addTestProvider(LocationManager manager,String provider,boolean gps){
  if(Build.VERSION.SDK_INT>=Build.VERSION_CODES.S){
   Api31.addTestProvider(manager,provider,gps);
   return;
  }
  manager.addTestProvider(provider,
   !gps,                    // requiresNetwork
   gps,                     // requiresSatellite
   false,                   // requiresCell
   false,                   // hasMonetaryCost
   true,                    // supportsAltitude
   true,                    // supportsSpeed
   true,                    // supportsBearing
   gps?LEGACY_POWER_HIGH:LEGACY_POWER_LOW,
   gps?LEGACY_ACCURACY_FINE:LEGACY_ACCURACY_COARSE);
 }

 private static boolean removeProviders(LocationManager manager){
  if(manager==null||lastContext==null||!mockAppAllowed(lastContext))return false;
  boolean gps=teardown(manager,LocationManager.GPS_PROVIDER);
  boolean network=teardown(manager,LocationManager.NETWORK_PROVIDER);
  return gps&&network&&mockAppAllowed(lastContext);
 }
 private static boolean teardown(LocationManager manager,String provider){
  try{manager.removeTestProvider(provider);return true;}
  catch(IllegalArgumentException absent){return true;}
  catch(RuntimeException denied){return false;}
 }

 private static void inject(Engine target){
  target.manager.setTestProviderLocation(LocationManager.GPS_PROVIDER,buildLocation(LocationManager.GPS_PROVIDER,target.latitude,target.longitude));
  target.manager.setTestProviderLocation(LocationManager.NETWORK_PROVIDER,buildLocation(LocationManager.NETWORK_PROVIDER,target.latitude,target.longitude));
 }

 private static Location buildLocation(String provider,double latitude,double longitude){
  Location location=new Location(provider);
  location.setLatitude(latitude);
  location.setLongitude(longitude);
  location.setAltitude(55.0);
  location.setSpeed(1.2f);
  location.setBearing(0f);
  location.setAccuracy(LocationManager.GPS_PROVIDER.equals(provider)?1f:2f);
  location.setTime(System.currentTimeMillis());
  location.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());
  if(LocationManager.GPS_PROVIDER.equals(provider)){
   Bundle extras=new Bundle();
   extras.putInt("satellites",7);
   location.setExtras(extras);
  }
  return location;
 }

 private static final class Engine implements Runnable {
  final LocationManager manager;
  final double latitude,longitude;
  final Thread thread;
  volatile boolean cancelled;

  Engine(LocationManager manager,double latitude,double longitude){
   this.manager=manager;
   this.latitude=latitude;
   this.longitude=longitude;
   thread=new Thread(this,"AutoCheckInMockLocation");
   thread.setDaemon(true);
  }

  public void run(){loop();}

  void loop(){
   try{
    while(true){
     try{Thread.sleep(INTERVAL_MS);}catch(InterruptedException stop){break;}
     synchronized(LOCK){
      if(cancelled||engine!=this)break;
      try{
       if(!mockAppAllowed(lastContext))return;
       inject(this);
      }catch(RuntimeException failure){
       return;
      }
     }
    }
   }finally{
    synchronized(LOCK){
     if(engine==this){
      engine=null;
      if(removeProviders(manager))clearMarkerLocked();
     }
    }
   }
  }
 }

 private static final class Api29 {
  static int checkMockOp(AppOpsManager ops,int uid,String packageName){
   return ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_MOCK_LOCATION,uid,packageName);
  }
 }

 // Isolated so API 28-30 never resolve the API 31 ProviderProperties class.
 private static final class Api31 {
  static void addTestProvider(LocationManager manager,String provider,boolean gps){
   android.location.provider.ProviderProperties.Builder builder=new android.location.provider.ProviderProperties.Builder()
    .setHasNetworkRequirement(!gps)
    .setHasSatelliteRequirement(gps)
    .setHasCellRequirement(false)
    .setHasMonetaryCost(false)
    .setHasAltitudeSupport(true)
    .setHasSpeedSupport(true)
    .setHasBearingSupport(true)
    .setPowerUsage(gps?android.location.provider.ProviderProperties.POWER_USAGE_HIGH:android.location.provider.ProviderProperties.POWER_USAGE_LOW)
    .setAccuracy(gps?android.location.provider.ProviderProperties.ACCURACY_FINE:android.location.provider.ProviderProperties.ACCURACY_COARSE);
   manager.addTestProvider(provider,builder.build());
  }
 }
}
