package com.autocheck.app;

import android.app.*;
import android.content.*;
import android.os.*;

// All switch and notification actions are serialized on the main thread.
final class LocationSwitch {
 private static final int ID=93;
 private static final String CHANNEL="manual_location";
 private static String current;
 static void start(Context context)throws Exception{
  Context app=context.getApplicationContext();
  String token=java.util.UUID.randomUUID().toString();
  Handler ui=new Handler(Looper.getMainLooper());
  MockLocation.startManual(app,()->ui.post(()->finished(app,token)));
  current=token;
  try{
   NotificationManager manager=app.getSystemService(NotificationManager.class);
   if(!manager.areNotificationsEnabled())return;
   manager.createNotificationChannel(new NotificationChannel(CHANNEL,"虚拟定位开关",NotificationManager.IMPORTANCE_LOW));
   PendingIntent stop=PendingIntent.getBroadcast(app,ID,new Intent(app,StopProgress.class).setAction(token),
    PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_ONE_SHOT);
   PendingIntent open=PendingIntent.getActivity(app,ID,new Intent(app,Main.class),PendingIntent.FLAG_IMMUTABLE);
   manager.notify(ID,new Notification.Builder(app,CHANNEL).setSmallIcon(R.drawable.ic_pin)
    .setContentTitle("虚拟定位已开启").setContentText("可能影响其他应用，用完请关闭")
    .setOnlyAlertOnce(true).setOngoing(true).setContentIntent(open).setVisibility(Notification.VISIBILITY_PRIVATE)
    .addAction(new Notification.Action.Builder((android.graphics.drawable.Icon)null,"关闭定位",stop).build()).build());
  }catch(RuntimeException ignored){}
 }
 static void clearNotification(Context c){
  try{c.getSystemService(NotificationManager.class).cancel(ID);}catch(RuntimeException ignored){}
 }
 static boolean stop(Context c,String action){
  if(current==null||!current.equals(action))return false;
  stop(c);return true;
 }
 static void stop(Context c){
  MockLocation.stopManual();
  if(current!=null)finished(c,current);
 }
 private static void finished(Context c,String token){
  if(!token.equals(current))return;
  current=null;
  clearNotification(c);
  Main.refreshRetryView();
  if(MockLocation.pending(c)&&!MockLocation.running())
   android.widget.Toast.makeText(c,"定位清理未完成，请恢复模拟位置权限后重新打开应用",android.widget.Toast.LENGTH_LONG).show();
 }
}
