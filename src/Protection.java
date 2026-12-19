package com.autocheck.app;

import android.app.*;
import android.content.*;
import org.json.*;
import static com.autocheck.app.Timer.*;

// 独立的只读检查。不能启动任务、解锁、操作页面或启用定位。
final class Protection {
 static final String ACTION="inspect_plan";
 static final int NOTICE=629;
 static void schedule(Context c,long next){
  AccessCheck.schedule(c,next);
  long when=ProtectionRule.checkAt(System.currentTimeMillis(),next);
  AlarmManager alarms=c.getSystemService(AlarmManager.class);
  PendingIntent pi=PendingIntent.getBroadcast(c,NOTICE,new Intent(c,Timer.class)
    .setAction(ACTION).putExtra("due",next),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
  try{
   if(when==Long.MAX_VALUE)alarms.cancel(pi);
   else if(exact(c))alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,pi);
   else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,pi);
  }catch(SecurityException|IllegalStateException unavailable){
   record(c,"未能安排提前检查","请检查系统闹钟权限，原定时计划不变。",false,false);
  }
  if(when!=Long.MAX_VALUE||next==Long.MAX_VALUE)clear(c);
 }
 static boolean pending(Context c,long expected){
  if(Flow.busy.get()||!p(c).getBoolean("privacy1",false))return false;
  JSONArray tasks=list(c,"tasks");
  long now=System.currentTimeMillis();
  for(int i=0;i<tasks.length();i++){
   JSONObject j=tasks.optJSONObject(i);
   if(j!=null&&ProtectionRule.current(now,expected,j.optLong("next"),j.optBoolean("on")))return true;
  }
  return false;
 }
 static void clear(Context c){c.getSystemService(NotificationManager.class).cancel(NOTICE);}
 static void inspect(Context context,long expected,BroadcastReceiver.PendingResult result){
  Context c=context.getApplicationContext();
  new Runnable(){
   int attempts;
   Preflight.Fix previous;
   public void run(){
    boolean deferred=false;
    try{
     if(!pending(c,expected))return;
     Preflight.Problems checks=Preflight.check(c);
     // 冷启动后给系统重新绑定和恢复网络留出时间。只提醒稳定复现的问题。
     switch(ProtectionRule.decide(++attempts,previous,checks.first)){
      case CLEAR:clear(c);return;
      case STOP:return;
      case WAIT:
       previous=checks.first;
       deferred=Retry.main.postDelayed(this,1800);
       return;
      case ALERT:break;
     }
     if(!pending(c,expected))return;
     if(checks.first==Preflight.Fix.ACCESS&&Access.live()==null&&Access.selected(c))AccessHistory.lost(c);
     String reason=checks.messages.get(0);
     record(c,"任务前检查 · 需要处理",reason,false,false);
     if(p(c).getInt("notice",1)!=0){
      PendingIntent open=PendingIntent.getActivity(c,NOTICE,new Intent(c,Main.class)
        .putExtra("inspect",true),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
      c.getSystemService(NotificationManager.class).notify(NOTICE,new Notification.Builder(c,"result")
       .setSmallIcon(R.drawable.clock).setContentTitle("任务前检查 · 需要处理")
       .setContentText(reason).setContentIntent(open).setAutoCancel(true)
       .setTimeoutAfter(Math.max(1,expected-System.currentTimeMillis())).build());
     }
    }catch(RuntimeException unavailable){
     record(c,"任务前检查未完成","未能读取系统状态，任务到时会重新检查。",false,false);
    }finally{if(!deferred)result.finish();}
   }
  }.run();
 }
}
