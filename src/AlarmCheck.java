package com.autocheck.app;
import android.app.*;
import android.content.*;
import static com.autocheck.app.Timer.*;

// Independent diagnostic receiver. It never starts a task.
public class AlarmCheck extends BroadcastReceiver {
 static void test(Main m){
  if(!exact(m)){m.toast("请先允许精确闹钟");return;}
  long due=System.currentTimeMillis()+15000;
  Intent i=new Intent(m,AlarmCheck.class).setAction("clock_check").putExtra("due",due).putExtra("fp",SetupCheck.fingerprint(m));
  PendingIntent pi=PendingIntent.getBroadcast(m,97,i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
  schedule(m,due,pi);
  m.toast("定时自检 "+fmt(due,"HH:mm:ss")+"，结果写入记录，不执行打卡");
 }
 public void onReceive(Context c,Intent i){
  long now=System.currentTimeMillis(),due=i.getLongExtra("due",0);
  if(due==0)return;
  String result="计划 "+fmt(due,"HH:mm:ss.SSS")+"，收到 "+fmt(now,"HH:mm:ss.SSS")+"，相差 "+(now-due)+" 毫秒。无障碍"+Access.status(c);
  SetupCheck.record(c,"alarm",Math.abs(now-due)<1000,i.getStringExtra("fp")==null?"":i.getStringExtra("fp"));
  record(c,"定时自检 · 相差 "+(now-due)+" 毫秒",result,Math.abs(now-due)<1000,false);
  android.util.Log.i("AutoCheckInClock",result);
 }
}