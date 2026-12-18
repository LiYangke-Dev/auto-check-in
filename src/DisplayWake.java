package com.autocheck.app;

import android.app.*;
import android.content.*;
import android.os.*;
import android.view.Display;
import android.hardware.display.DisplayManager;

final class DisplayWake {
 static final String CHANNEL="display_alarm";
 static final int NOTICE=193;
 interface Wait { void pause(int ms)throws Exception; }
 interface Log { void write(String s); }
 static boolean on(Context c){
  Display d=c.getSystemService(DisplayManager.class).getDisplay(Display.DEFAULT_DISPLAY);
  return c.getSystemService(PowerManager.class).isInteractive()&&d!=null&&d.getState()==Display.STATE_ON;
 }
 static boolean stable(Context c,Wait wait,int count)throws Exception{
  int hits=0;
  for(int i=0;i<count;i++){
   if(on(c)){if(++hits==2)return true;}else hits=0;
   wait.pause(150);
  }
  return false;
 }
 static boolean allowed(Context c){
  NotificationManager n=c.getSystemService(NotificationManager.class);
  return n.areNotificationsEnabled()&&(Build.VERSION.SDK_INT<34||n.canUseFullScreenIntent());
 }
 static boolean notifyAlarm(Context c,Log log){
  NotificationManager n=c.getSystemService(NotificationManager.class);
  if(!allowed(c)){log.write("全屏通知不可用，请检查通知与全屏权限");return false;}
  NotificationChannel ch=new NotificationChannel(CHANNEL,"定时亮屏",NotificationManager.IMPORTANCE_HIGH);
  ch.setSound(null,null);ch.enableVibration(false);
  n.createNotificationChannel(ch);
  if(n.getNotificationChannel(CHANNEL).getImportance()<NotificationManager.IMPORTANCE_HIGH){
   log.write("定时亮屏通知的重要程度不足");return false;
  }
  PendingIntent pi=PendingIntent.getActivity(c,NOTICE,new Intent(c,WakeScreen.class)
   .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
  n.notify(NOTICE,new Notification.Builder(c,CHANNEL).setSmallIcon(R.drawable.clock)
   .setCategory(Notification.CATEGORY_ALARM).setContentTitle("AutoCheckIn 定时亮屏")
   .setContentText("已到计划时间").setFullScreenIntent(pi,true).setTimeoutAfter(5000).setAutoCancel(true).build());
  return true;
 }
 static PowerManager.WakeLock acquire(Context c,Wait wait,Log log)throws Exception{
  PowerManager pm=c.getSystemService(PowerManager.class);
  PowerManager.WakeLock lock=pm.newWakeLock(PowerManager.SCREEN_BRIGHT_WAKE_LOCK|PowerManager.ACQUIRE_CAUSES_WAKEUP,"AutoCheckIn:display");
  boolean ok=false;
  try{
   lock.acquire(120000);
   wait.pause(600);
   ok=stable(c,wait,9);
   int mode=Timer.p(c).getInt("wake",0);
   if(!ok&&mode!=1){
    log.write("普通唤醒未亮屏，尝试亮屏页");
    try{c.startActivity(new Intent(c,WakeScreen.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}
    catch(RuntimeException ex){log.write("系统未允许打开亮屏页");}
    ok=stable(c,wait,14);
    if(ok){wait.pause(1300);ok=on(c);}
   }
   if(!ok&&mode==2){
    log.write("亮屏页未生效，尝试全屏通知");
    try{if(notifyAlarm(c,log)){ok=stable(c,wait,20);if(ok)wait.pause(1300);}}
    finally{c.getSystemService(NotificationManager.class).cancel(NOTICE);}
   }
   if(!ok||!on(c))throw new Exception("未确认亮屏，请核对后台启动和亮屏兼容设置");
   log.write("屏幕已亮，已确认显示状态");
   return lock;
  }catch(Exception ex){if(lock.isHeld())lock.release();throw ex;}
 }
}