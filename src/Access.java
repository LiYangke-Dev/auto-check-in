package com.autocheck.app;
import android.content.*;
import android.os.*;
import android.provider.Settings;
import static com.autocheck.app.Timer.*;

final class Access {
 // 系统回调留下的实例可能已经失效。锁屏下读不到窗口不代表服务断开。
 static Flow live(){
  Flow f=Flow.active;
  if(f==null||f.retired)return null;
  try{return f.getServiceInfo()!=null&&f==Flow.active&&!f.retired?f:null;}
  catch(RuntimeException unavailable){return null;}
 }
 static boolean readable(Flow f,String ownPackage){
  if(f==null||Flow.busy.get())return false;
  try{
   android.view.accessibility.AccessibilityNodeInfo node=f.getRootInActiveWindow();
   if(node==null)return false;
   try{return android.text.TextUtils.equals(ownPackage,node.getPackageName())&&node.refresh();}
   finally{node.recycle();}
  }catch(RuntimeException ignored){return false;}
 }
 static boolean enabled(Context c){
  if(live()!=null)return true;
  return selected(c);
 }
 static boolean selected(Context c){
  ComponentName mine=new ComponentName(c,Flow.class);
  String selected=Settings.Secure.getString(c.getContentResolver(),Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
  if(selected!=null)for(String s:selected.split(":"))if(mine.equals(ComponentName.unflattenFromString(s)))return true;
  return false;
 }
 static String status(Context c){
  return !selected(c)?"开关已关闭":live()!=null?"已连接":"已开启但未连接";
 }
 static String issue(Context c){
  return Diagnosis.accessIssue(selected(c),live()!=null);
 }
 static String message(Context c){
  String problem=issue(c);
  return problem.isEmpty()?"无障碍服务已重新连接，请检查本次运行结果。":problem;
 }
 static void changed(Context c,boolean live){
  if(live){AccessHistory.connected(c);restored(c);}
  else {
   AccessHistory.lost(c);
   Context app=c.getApplicationContext();
   Retry.main.postDelayed(()->missing(app),12000);
  }
  Retry.main.post(()->{
   if(live&&p(c).getBoolean("privacy1",false)&&Preflight.check(c).first==null)Protection.clear(c);
   Main m=Main.visible.get();
   if(m!=null&&(m.tab==0||m.tab==2)){m.draw();if(live)m.probeWindow(0);}
  });
 }
 static void restored(Context c){
  SharedPreferences v=p(c);
  if(v.getBoolean("accessIncident",false)&&live()!=null)AccessHistory.connected(c);
  if(v.contains("accessReminder"))v.edit().remove("accessReminder").apply();
  try{c.getSystemService(android.app.NotificationManager.class).cancel(648);}catch(RuntimeException ignored){}
 }
 static void missing(Context c){
  if(!p(c).getBoolean("privacy1",false)||live()!=null||!selected(c))return;
  AccessHistory.lost(c);remind(c);
 }
 static void remind(Context c){
  SharedPreferences pref=p(c);
  long now=System.currentTimeMillis();
  if(!pref.getBoolean("privacy1",false)||pref.getInt("notice",1)==0||!selected(c)
    ||now-pref.getLong("accessReminder",0)<3600000)return;
  try{
   channel(c);
   android.app.PendingIntent pi=android.app.PendingIntent.getActivity(c,648,
    new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),android.app.PendingIntent.FLAG_IMMUTABLE);
   c.getSystemService(android.app.NotificationManager.class).notify(648,new android.app.Notification.Builder(c,"result")
    .setSmallIcon(R.drawable.clock).setContentTitle("无障碍服务需要检查")
    .setContentText("已开启但暂不可用，点此进入系统设置重新开启").setContentIntent(pi)
    .setAutoCancel(true).setTimeoutAfter(3600000).build());
   pref.edit().putLong("accessReminder",now).apply();
  }catch(RuntimeException ignored){}
 }
 static String details(Context c){
  long bound=p(c).getLong("lastBound",0),lost=p(c).getLong("lastUnbound",0);
  String issue=issue(c);
  return (bound>0?"上次连接 "+fmt(bound,"MM/dd HH:mm:ss")+"。":"")+
   (lost>bound?"断开于 "+fmt(lost,"HH:mm:ss")+"。":"")+
   (issue.isEmpty()?"服务可用，无需重复开启。":issue);
 }
 static void fail(Context c,int mode,String title){
  log(c,title+" · 失败",message(c),false);Bell.outcome(c,mode,false,false,title);
 }
 static void await(Context app,int mode,String title){
  final long until=SystemClock.elapsedRealtime()+10000;
  PowerManager.WakeLock wake=app.getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"AutoCheckIn:connect");
  wake.acquire(12000);
  new Runnable(){
   public void run(){
    Flow f=live();
    if(f==null&&SystemClock.elapsedRealtime()<until&&enabled(app)){Retry.main.postDelayed(this,400);return;}
    try{
     if(f!=null)f.runTask(mode,title);else fail(app,mode,title);
    }finally{if(wake.isHeld())wake.release();}
   }
  }.run();
 }
}