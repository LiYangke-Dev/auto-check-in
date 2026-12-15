package com.autocheck.app;
import android.app.*;
import android.content.*;
import android.media.*;
import android.os.*;
import org.json.*;
import java.util.Calendar;
import static com.autocheck.app.Timer.p;

public class Bell extends BroadcastReceiver {
 static final String ID="failureAlarm";
 static final Handler main=new Handler(Looper.getMainLooper());
 static Ringtone tone;
 static PowerManager.WakeLock lock;
 static Runnable expiry;
 static int seq;
 static boolean enabled(Context c){return p(c).getBoolean("bell",false);}
 static JSONArray ranges(Context c){
  return p(c).contains("windows")?Timer.list(c,"windows"):new JSONArray().put(new JSONArray().put(390).put(420));
 }
 static boolean inside(Context c){
  Calendar now=Calendar.getInstance();
  int m=now.get(Calendar.HOUR_OF_DAY)*60+now.get(Calendar.MINUTE);
  JSONArray a=ranges(c);
  for(int i=0;i<a.length();i++){
   JSONArray r=a.optJSONArray(i);
   if(r!=null&&WindowRule.includes(m,r.optInt(0,-1),r.optInt(1,-1)))return true;
  }
  return false;
 }
 static void channel(Context c){
  NotificationChannel ch=new NotificationChannel(ID,"失败响铃控制",NotificationManager.IMPORTANCE_DEFAULT);
  ch.setSound(null,null);ch.enableVibration(false);
  c.getSystemService(NotificationManager.class).createNotificationChannel(ch);
 }
 static boolean available(Context c){
  channel(c);
  NotificationManager n=c.getSystemService(NotificationManager.class);
  return n.areNotificationsEnabled()&&n.getNotificationChannel(ID).getImportance()>0;
 }
 static int taskSeconds(Context c,JSONObject task){
  return RetryPlan.length(task.optInt("soundSeconds"),p(c).getInt("seconds",30));
 }
 static void outcome(Context c,int mode,boolean success,boolean cancelled,String title){
  if(mode!=0||success||cancelled||!enabled(c))return;
  Context app=c.getApplicationContext();
  if(WindowRule.ring(true,mode,success,cancelled,inside(c)))
   main.post(()->{if(enabled(app)&&inside(app))play(app,title+" · 未成功",p(app).getInt("seconds",30));});
 }
 static void stop(Context c){
  seq++;
  if(expiry!=null)main.removeCallbacks(expiry);
  expiry=null;
  if(tone!=null)try{tone.stop();}catch(Exception ignored){}
  tone=null;
  if(lock!=null&&lock.isHeld())lock.release();
  lock=null;
  c.getSystemService(NotificationManager.class).cancel(91);
 }
 public void onReceive(Context c,Intent i){if(i.getIntExtra("seq",-1)==seq)stop(c);}
 static String play(Context c,String title,int seconds){
  Context app=c.getApplicationContext();
  stop(app);
  try{
   if(!available(app))throw new Exception("请开启失败响铃控制通知");
   AudioManager am=app.getSystemService(AudioManager.class);
   if(am.getStreamVolume(AudioManager.STREAM_ALARM)==0)throw new Exception("闹钟音量为零");
   tone=RingtoneManager.getRingtone(app,RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM));
   if(tone==null)throw new Exception("系统闹钟铃声不可用");
   tone.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
   tone.setLooping(true);
   int ms=Math.max(3,Math.min(seconds,120))*1000;
   lock=app.getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"AutoCheckIn:Bell");
   lock.acquire(ms+2000);
   PendingIntent off=PendingIntent.getBroadcast(app,seq,new Intent(app,Bell.class).putExtra("seq",seq),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
   Notification n=new Notification.Builder(app,ID).setSmallIcon(R.drawable.clock).setContentTitle(title)
     .setContentText("点按停止响铃 · 最长 "+seconds+" 秒").setCategory(Notification.CATEGORY_ALARM)
     .setOngoing(true).setTimeoutAfter(ms).setContentIntent(off).setDeleteIntent(off)
     .addAction(new Notification.Action.Builder((android.graphics.drawable.Icon)null,"停止响铃",off).build()).build();
   app.getSystemService(NotificationManager.class).notify(91,n);
   expiry=()->stop(app);
   main.postDelayed(expiry,ms);
   tone.play();
   return "正在播放，点击通知可停止";
  }catch(Exception e){
   stop(app);
   String msg="无法响铃："+e.getMessage();
   Timer.log(app,"响铃提示",msg,false);
   return msg;
  }
 }
}