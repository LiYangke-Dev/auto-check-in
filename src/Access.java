package com.autocheck.app;
import android.content.*;
import android.os.*;
import android.provider.Settings;
import static com.autocheck.app.Timer.*;

final class Access {
 static boolean enabled(Context c){
  if(Flow.active!=null)return true;
  return selected(c);
 }
 static boolean selected(Context c){
  ComponentName mine=new ComponentName(c,Flow.class);
  String selected=Settings.Secure.getString(c.getContentResolver(),Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
  if(selected!=null)for(String s:selected.split(":"))if(mine.equals(ComponentName.unflattenFromString(s)))return true;
  return false;
 }
 static String status(Context c){
  return !selected(c)?"开关已关闭":Flow.active!=null?"已连接":"已开启但未连接";
 }
 static String issue(Context c){
  return Diagnosis.accessIssue(selected(c),Flow.active!=null);
 }
 static String message(Context c){
  String problem=issue(c);
  return problem.isEmpty()?"无障碍服务已重新连接，请检查本次运行结果。":problem;
 }
 static void changed(Context c,boolean live){
  p(c).edit().putLong(live?"lastBound":"lastUnbound",System.currentTimeMillis()).apply();
  Retry.main.post(()->{
   Main m=Main.visible.get();
   if(m!=null&&(m.tab==0||m.tab==2))m.draw();
  });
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
    Flow f=Flow.active;
    if(f==null&&SystemClock.elapsedRealtime()<until&&enabled(app)){Retry.main.postDelayed(this,400);return;}
    try{
     if(f!=null)f.runTask(mode,title);else fail(app,mode,title);
    }finally{if(wake.isHeld())wake.release();}
   }
  }.run();
 }
}