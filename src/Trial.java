package com.autocheck.app;
import android.app.*;
import android.content.*;
import static com.autocheck.app.Timer.*;

public class Trial extends BroadcastReceiver {
 static PendingIntent intent(Context c){
  return PendingIntent.getBroadcast(c,98,new Intent(c,Trial.class).setAction("locked_trial"),
   PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
 }
 static void scheduleTrial(Main m){scheduleTrial(m,20000,"20 秒");}
 static void choose(Main m){
  String[] labels={"20 秒","3 分钟","10 分钟","2 小时","8 小时"};
  long[] delay={20000,180000,600000,7200000,28800000};
  new AlertDialog.Builder(m).setTitle("锁屏试运行 · 不提交")
   .setItems(labels,(d,i)->scheduleTrial(m,delay[i],labels[i])).show();
 }
 static void scheduleTrial(Main m,long delay,String label){
  if(!Preflight.issues(m).isEmpty()){Info.compatibility(m);return;}
  if(!exact(m)){m.toast("请先开启精确闹钟");return;}
  long due=System.currentTimeMillis()+delay;
  if(!p(m).edit().putLong("trialDue",due).commit()){m.toast("无法保存试运行");return;}
  schedule(m,due,intent(m));m.draw();
  m.toast(label+"后锁屏连贯试运行，请锁屏。将开启内置模拟定位，停在提交前。");
 }
 static void cancel(Context c){
  c.getSystemService(AlarmManager.class).cancel(intent(c));p(c).edit().remove("trialDue").commit();
 }
 // Only reconcile a missed diagnostic. Never execute a trial from the UI.
 static void reconcile(Context c){
  long due=p(c).getLong("trialDue",0);
  if(due==0)return;
  if(System.currentTimeMillis()-due>60000){
   cancel(c);
   record(c,"锁屏连贯试运行 · 已过期","未收到有效闹钟，请检查重启后的无障碍和自启动设置。",false,false);
  }
 }
 public void onReceive(Context c,Intent i){
  long due=p(c).getLong("trialDue",0),now=System.currentTimeMillis();
  if(due==0)return;
  if(now<due){schedule(c,due,intent(c));return;}
  p(c).edit().remove("trialDue").commit();
  if(now-due>60000){log(c,"锁屏连贯试运行 · 过期","延迟超过一分钟，未运行",false);return;}
  if(!c.getSystemService(KeyguardManager.class).isKeyguardLocked()){
   log(c,"锁屏连贯试运行 · 未开始","手机尚未真正锁定，请锁屏后重测。未操作业务应用。",false);return;
  }
  p(c).edit().putLong("trialDelay",now-due).apply();
  start(c,6,"锁屏连贯试运行");
 }
}
