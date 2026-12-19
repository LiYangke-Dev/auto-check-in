package com.autocheck.app;
import android.app.*;
import android.content.Context;
import android.net.*;
import java.net.URL;
import java.net.HttpURLConnection;
import java.util.ArrayList;
final class Preflight {
 static final String DELI="com.delicloud.app.smartoffice";
 enum BatteryStatus {
  EXEMPT("已豁免"), OPTIMIZED("未豁免"), UNKNOWN("无法读取");
  final String label;
  BatteryStatus(String label){this.label=label;}
 }
 static BatteryStatus batteryStatus(Context c){
  try{
   android.os.PowerManager power=c.getSystemService(android.os.PowerManager.class);
   if(power==null)return BatteryStatus.UNKNOWN;
   return power.isIgnoringBatteryOptimizations(c.getPackageName())?BatteryStatus.EXEMPT:BatteryStatus.OPTIMIZED;
  }catch(RuntimeException unavailable){
   return BatteryStatus.UNKNOWN;
  }
 }
 static String lock(Context c){
  KeyguardManager k=c.getSystemService(KeyguardManager.class);
  if(k.isDeviceSecure())return "安全锁 · 输入前核对键盘或图案";
  if(k.isKeyguardLocked())return "滑动锁屏";
  return "未锁定 · 无锁屏或滑动待实测";
 }
 static String mismatch(Context c){
  KeyguardManager k=c.getSystemService(KeyguardManager.class);
  return SafetyRule.conflict(k.isDeviceSecure(),UnlockSettings.mode(c));
 }
 enum Fix { PRIVACY, ACCESS, MOCK, TARGET, LOCATION, FINE, NOTICE, EXACT, BACKGROUND, UNLOCK, CHECK, NETWORK }
 static final class Problems {
  final ArrayList<String> messages=new ArrayList<>();
  Fix first;
  final java.util.EnumSet<Fix> seen=java.util.EnumSet.noneOf(Fix.class);
  void add(Fix fix,String message){if(!seen.add(fix))return;if(first==null)first=fix;messages.add(message);}
 }
 static String issues(Context c){return String.join("\n",check(c).messages);}
 static Problems check(Context c){
  Problems a=new Problems();
  if(!Timer.p(c).getBoolean("privacy1",false))a.add(Fix.PRIVACY,"请先阅读隐私说明");
  String access=Access.issue(c);if(!access.isEmpty())a.add(Fix.ACCESS,access);
  if(MockLocation.pending(c)&&!MockLocation.running())a.add(Fix.MOCK,"上次定位未清理，请恢复模拟权限后重新打开本应用");
  if(!MockLocation.mockAppAllowed(c))a.add(Fix.MOCK,"请将 AutoCheckIn 设为模拟位置信息应用");
  if(!MockLocation.locationEnabled(c))a.add(Fix.LOCATION,"请开启系统定位服务");
  if(!MockLocation.locationPermission(c))a.add(Fix.FINE,"请在应用权限中允许精确位置");
  if(!MockLocation.hasTarget(c))a.add(Fix.TARGET,"请先保存目标位置");
  NotificationManager n=c.getSystemService(NotificationManager.class);
  NotificationChannel ch=n.getNotificationChannel("result");
  if(!n.areNotificationsEnabled()||ch==null||ch.getImportance()==0)a.add(Fix.NOTICE,"请开启执行结果通知");
  if(!Timer.exact(c))a.add(Fix.EXACT,"请允许精确闹钟");
  if(c.getSystemService(ActivityManager.class).isBackgroundRestricted())a.add(Fix.BACKGROUND,"请解除后台限制");
  if(Timer.p(c).getBoolean("unlockBlocked",false))a.add(Fix.UNLOCK,"解锁已暂停，请重新配置");
  String mismatch=mismatch(c);
  if(!mismatch.isEmpty())a.add(Fix.UNLOCK,mismatch);
  String mode=UnlockSettings.mode(c);
  if(("pin".equals(mode)||"pattern".equals(mode))&&!Timer.p(c).contains(mode))a.add(Fix.UNLOCK,"请重新保存解锁信息");

  ConnectivityManager cm=c.getSystemService(ConnectivityManager.class);
  NetworkCapabilities net=cm.getNetworkCapabilities(cm.getActiveNetwork());
  if(net==null||!net.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED))a.add(Fix.NETWORK,"系统尚未确认网络可用");
  if(c.getPackageManager().getLaunchIntentForPackage(DELI)==null)a.add(Fix.CHECK,"未安装得力e+");
  else if(!ProtectionRule.verifiedBefore(System.currentTimeMillis(),Timer.p(c).getLong("loginChecked",0)))a.add(Fix.CHECK,"请确认得力e+ 账号并核验登录");
  return a;
 }
 static String summary(Context c){
  String problems=issues(c);
  return (problems.isEmpty()?"本机可检测条件已就绪":problems)+"\n"+lock(c)+"\n首次核验后，运行时自动复查登录页面。\n地图网络 · "+
   (Timer.p(c).contains("tiles")?"上次底图"+(Timer.p(c).getBoolean("tiles",false)?"可用":"失败")+"，搜索"+(Timer.p(c).getBoolean("search",false)?"可用":"失败"):"未检测")+"。可使用手填或已存目标。";
 }
 static boolean request(String address){
  HttpURLConnection h=null;
  try{
   h=(HttpURLConnection)new URL(address).openConnection();
   h.setRequestProperty("User-Agent","AutoCheckIn/"+AppVersion.NAME+" Android");
   h.setConnectTimeout(4000);h.setReadTimeout(4000);h.setInstanceFollowRedirects(false);
   if(h.getResponseCode()!=200)return false;
   try(java.io.InputStream in=h.getInputStream()){return in.read()!=-1;}
  }catch(Exception e){return false;}finally{if(h!=null)h.disconnect();}
 }
 static void probe(Main m){
  m.toast("正在检查地图与搜索服务");
  new Thread(()->{
   boolean tiles=request("https://webrd01.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=8&x=0&y=0&z=1");
   boolean search=request("https://photon.komoot.io/api/?q=Berlin&limit=1");
   Timer.p(m).edit().putBoolean("tiles",tiles).putBoolean("search",search).apply();
   m.runOnUiThread(()->{if(!m.isFinishing()&&!m.isDestroyed())new Popup(m).setTitle("地图网络").setMessage("底图 · "+(tiles?"可用":"连接失败")+"\n搜索 · "+(search?"可用":"连接失败")).setPositiveButton("关闭",null).show();});
  },"MapProbe").start();
 }
}
