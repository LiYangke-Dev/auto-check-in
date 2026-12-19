package com.autocheck.app;

import android.app.*;
import android.content.*;
import org.json.JSONObject;

final class RetryNotice {
 static final int ID=643;
 static final String STOP="stop-cycle";
 static void clear(Context c,String uid){
  try{c.getSystemService(NotificationManager.class).cancel(uid,ID);}catch(RuntimeException ignored){}
 }
 static void show(Context c,String uid,JSONObject j){
  long due=j.optLong("next"),end=j.optLong("end"),now=System.currentTimeMillis();
  if(due<=now||due>=end||!InsightRule.notifyProgress(Timer.p(c).getInt("progressStyle",ProgressRule.DEFAULT_STYLE))){clear(c,uid);return;}
  try{
   NotificationManager n=c.getSystemService(NotificationManager.class);
   if(!n.areNotificationsEnabled())return;
   if(n.getNotificationChannel(Monitor.CHANNEL)==null){
    NotificationChannel channel=new NotificationChannel(Monitor.CHANNEL,"运行进度",NotificationManager.IMPORTANCE_LOW);
    channel.setSound(null,null);channel.setShowBadge(false);channel.enableVibration(false);n.createNotificationChannel(channel);
   }
   Intent stop=new Intent(c,Retry.class).setAction(STOP).setData(new android.net.Uri.Builder().scheme("autocheck").authority("stop")
    .appendPath(uid).appendPath(""+end).appendPath(""+due).build()).putExtra("id",uid).putExtra("end",end).putExtra("next",due);
   PendingIntent stopIntent=PendingIntent.getBroadcast(c,ID,stop,PendingIntent.FLAG_IMMUTABLE);
   String status=j.has("waitingAccess")?"等待无障碍连接":j.optBoolean("sent")?"等待核对结果":"等待重试";
   n.notify(uid,ID,new Notification.Builder(c,Monitor.CHANNEL).setSmallIcon(R.drawable.clock)
    .setContentTitle("AutoCheckIn · "+status).setContentText("下次检查 "+Timer.fmt(due,"HH:mm:ss"))
    .setWhen(due).setUsesChronometer(true).setChronometerCountDown(true).setOnlyAlertOnce(true)
    .setOngoing(true).setVisibility(Notification.VISIBILITY_PRIVATE).setTimeoutAfter(due-now)
    .addAction(new Notification.Action.Builder((android.graphics.drawable.Icon)null,"停止本轮",stopIntent).build()).build());
  }catch(RuntimeException ignored){}
 }
}
