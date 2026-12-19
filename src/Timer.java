package com.autocheck.app;
import android.app.*;
import android.content.*;
import android.os.*;
import org.json.*;
import java.util.*;
import java.text.SimpleDateFormat;

public class Timer extends BroadcastReceiver {
 static SharedPreferences p(Context c){return c.getSharedPreferences("auto",0);}
 static JSONArray list(Context c,String k){
  try{return new JSONArray(p(c).getString(k,"[]"));}catch(Exception e){return new JSONArray();}
 }
 static String fmt(long t,String f){return new SimpleDateFormat(f,Locale.CHINA).format(new Date(t));}
 static boolean exact(Context c){return Build.VERSION.SDK_INT<31||c.getSystemService(AlarmManager.class).canScheduleExactAlarms();}
 static PendingIntent alarm(Context c){return PendingIntent.getBroadcast(c,7,new Intent(c,Timer.class).setAction("tick"),PendingIntent.FLAG_IMMUTABLE);}
 static boolean visibleAlarm(Context c,long t,PendingIntent pi){
  if(!exact(c))return false;
  PendingIntent view=PendingIntent.getActivity(c,39,new Intent(c,Main.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),PendingIntent.FLAG_IMMUTABLE);
  try{
   c.getSystemService(AlarmManager.class).setAlarmClock(new AlarmManager.AlarmClockInfo(t,view),pi);
   return true;
  }catch(SecurityException e){return false;}
 }
 static void set(Context c,long t){
  AlarmManager a=c.getSystemService(AlarmManager.class);
  if(t==Long.MAX_VALUE){a.cancel(alarm(c));return;}
  schedule(c,t,alarm(c));
 }
 static void backup(Context c,long first){
  PendingIntent pi=PendingIntent.getBroadcast(c,8,new Intent(c,Timer.class).setAction("check_plan"),PendingIntent.FLAG_IMMUTABLE);
  long due=Plan.backup(first);
  if(due==Long.MAX_VALUE)c.getSystemService(AlarmManager.class).cancel(pi);
  else try{schedule(c,due,pi);}
  catch(SecurityException|IllegalStateException e){
   record(c,"备用检查未设置","请检查系统闹钟权限和后台限制。主计划已单独安排。",false,false);
  }
 }
 // 备用广播和服务重连只检查当前仍启用的计划，不根据旧广播重建任务。
 static synchronized void recover(Context c){
  long now=System.currentTimeMillis(),first=Long.MAX_VALUE;
  JSONArray tasks=list(c,"tasks");
  for(int i=0;i<tasks.length();i++){
   JSONObject j=tasks.optJSONObject(i);
   if(j==null||!j.optBoolean("on"))continue;
   long next=j.optLong("next");
   if(next<=0||Plan.due(j.optBoolean("on"),next,now)){
    refresh(c,false,true);
    return;
   }
   first=Math.min(first,next);
  }
  // 重启后系统可能先绑定无障碍，再送达开机广播。复用同一组 PendingIntent。
  long once=p(c).getLong("once",0);
  if(first!=Long.MAX_VALUE){
   if(once==0||once>now||now-once>=60000)set(c,Plan.nextAlarm(first,once,now));
   backup(c,first);
   Protection.schedule(c,first);
   PlanRecovery.schedule(c,first);
  }
  if(!Retry.ids(c).isEmpty())Retry.pump(c);
 }
 static synchronized void recoverFromJob(Context c,long expected){
  JSONArray tasks=list(c,"tasks");
  long now=System.currentTimeMillis();
  for(int i=0;i<tasks.length();i++){
   JSONObject task=tasks.optJSONObject(i);
   if(task==null)continue;
   long next=task.optLong("next");
   if(ProtectionRule.recoverable(now,expected,next,Plan.cutoff(next,finish(task)),task.optBoolean("on"))){
    refresh(c,false,true);
    return;
   }
  }
 }
 static void schedule(Context c,long t,PendingIntent pi){
  if(visibleAlarm(c,t,pi))return;
  AlarmManager a=c.getSystemService(AlarmManager.class);
  if(exact(c))try{a.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,t,pi);return;}catch(SecurityException ignored){}
  a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,t,pi);
 }
 static void save(Context c,JSONArray a){p(c).edit().putString("tasks",a.toString()).commit();}
 static int finish(JSONObject j){
  int old=j.optBoolean("retry")?j.optInt("minutes",15):j.optInt("policy")==2?j.optInt("limit",15):15;
  return j.optInt("finish",(j.optInt("time")+old)%1440);
 }
 static synchronized boolean skipOnce(Context c,String id,long expected,boolean undo){
  long now=System.currentTimeMillis();
  JSONArray a=list(c,"tasks");
  for(int i=0;i<a.length();i++){
   JSONObject j=a.optJSONObject(i);
   if(!j.optString("uid").equals(id)||!j.optBoolean("on"))continue;
   long next=j.optLong("next"),skip=j.optLong("skip");
   if(expected<=now||expected!=(undo?skip:next))return false;
   if(undo){
    j.remove("skip");Retry.put(j,"next",skip);
   }else{
    if(Plan.canUndo(now,skip))return false;
    Retry.put(j,"skip",next);Retry.put(j,"next",Plan.skipOnce(next,j.optInt("time"),j.optInt("days")));
   }
   save(c,a);refresh(c,false);
   record(c,undo?"已恢复下次任务":"已跳过一次",fmt(expected,"yyyy/MM/dd HH:mm"),true,false);
   return true;
  }
  return false;
 }
 static synchronized void refresh(Context c,boolean zone){
  refresh(c,zone,false);
 }
 private static void refresh(Context c,boolean zone,boolean recovery){
  long now=System.currentTimeMillis(),first=Long.MAX_VALUE;
  JSONArray a=list(c,"tasks");
  boolean run=false;String title="";
  Set<String> dueTargets=new HashSet<>();
  for(int i=0;i<a.length();i++){
   JSONObject j=a.optJSONObject(i);
   if(!j.has("uid"))Retry.put(j,"uid",UUID.randomUUID().toString());
   if(!j.has("finish")){
    Retry.put(j,"finish",finish(j));
    if(!j.optBoolean("retry"))Retry.put(j,"sound",false);
    j.remove("minutes");j.remove("policy");j.remove("limit");
   }
   if(!j.optBoolean("on"))continue;
   long t=j.optLong("next");
   int m=j.optInt("time"),days=j.optInt("days");
   if(zone||!Plan.canUndo(now,j.optLong("skip")))j.remove("skip");
   if(t>0&&t<=now&&!zone){
    t=Plan.latest(now,m,days);
    String kind=j.optString("kind",RunType.ORIGINAL),pkg=j.optString("package","");
    String label=fmt(t,"MM/dd HH:mm");
    long end=Plan.cutoff(t,finish(j));
    p(c).edit().putLong("alarmLag",Math.max(0,now-t)).apply();
    if(!Plan.inside(now,t,end)||!RunType.supported(kind,pkg)){
     JSONObject missed=new JSONObject();Retry.put(missed,"scheduled",t);
     Retry.put(missed,"reason",now>=end?6:0);RunHistory.saveRun(c,missed,3);
    }
    if(Plan.inside(now,t,end)){
     if(!RunType.supported(kind,pkg))log(c,label+" · 未执行","任务类型无效，请重新设置",false);
     else if(!dueTargets.add(RunType.key(kind,pkg)))record(c,label+" · 已合并","多个任务同时到期，只执行一次。",true,false);
     else Retry.begin(c,j,label,t);
    }else{
     log(c,label+" · 错过时段","截止 "+fmt(end,"MM/dd HH:mm")+"，没有补执行。",false);
     if(j.optBoolean("sound"))Bell.play(c,label+" · 截止前未运行",Bell.taskSeconds(c,j));
    }
   }
   if(zone||t<=now)t=Plan.next(now,m,days);
   try{j.put("next",t);}catch(Exception ignored){}
   first=Math.min(first,t);
  }

  save(c,a);
  long firstTask=first,once=p(c).getLong("once",0);
  // 恢复时也要合并同一时段到期的倒计时，避免迟到的主广播再次启动。
  if(once!=0&&once<=now&&(!recovery||dueTargets.contains(RunType.ORIGINAL))){
   p(c).edit().remove("once").commit();
   if(now-once<60000){title="倒计时";run=!dueTargets.contains(RunType.ORIGINAL);}
   else log(c,"倒计时 · 已过期","延迟超过一分钟",false);
  }else first=Plan.nextAlarm(first,once,now);
  set(c,first);
  if(run)start(c,0,title);
  Retry.pump(c);
  backup(c,firstTask);
  Protection.schedule(c,firstTask);
  PlanRecovery.schedule(c,firstTask);
 }
 public void onReceive(Context c,Intent i){
  if(Protection.ACTION.equals(i.getAction())){Protection.inspect(c,i.getLongExtra("due",0),goAsync());return;}
  if("check_plan".equals(i.getAction())){Report.event(c,23);recover(c);return;}
  if("tick".equals(i.getAction()))Report.event(c,22);
  if(Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())){
   Report.event(c,20);
   if(p(c).getLong("trialDue",0)>0)new Trial().onReceive(c,i);
  }
  if(Intent.ACTION_TIME_CHANGED.equals(i.getAction())||Intent.ACTION_TIMEZONE_CHANGED.equals(i.getAction()))
   {PlanRecovery.schedule(c,Long.MAX_VALUE);AccessCheck.schedule(c,Long.MAX_VALUE);}
  refresh(c,Intent.ACTION_TIMEZONE_CHANGED.equals(i.getAction()));}
 static void start(Context c,int mode,String title){
  Context app=c.getApplicationContext();
  Flow f=Access.live();
  if(f!=null){f.runTask(mode,title);return;}
  if(!Access.enabled(app)){Access.fail(app,mode,title);return;}
  Access.await(app,mode,title);
 }
 static void channel(Context c){
  c.getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("result","执行结果",3));
 }
 static void notifyUser(Context c,String title,String msg){
  channel(c);
  NotificationManager n=c.getSystemService(NotificationManager.class);
  PendingIntent pi=PendingIntent.getActivity(c,0,new Intent(c,Main.class).putExtra("logs",true),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
  n.notify(1,new Notification.Builder(c,"result").setSmallIcon(R.drawable.clock).setContentTitle(title).setContentText(msg).setAutoCancel(true).setContentIntent(pi).build());
 }
 static void log(Context c,String title,String detail,boolean ok){record(c,title,detail,ok,true);}
 static synchronized void record(Context c,String title,String detail,boolean ok,boolean announce){
  record(c,title,detail,ok,announce,null);
 }
 static synchronized void record(Context c,String title,String detail,boolean ok,boolean announce,JSONObject snapshot){
  JSONArray a=list(c,"logs"),b=new JSONArray();
  JSONArray row=new JSONArray().put(fmt(System.currentTimeMillis(),"MM/dd HH:mm:ss")).put(title).put(detail).put(ok);
  if(snapshot!=null)row.put(snapshot);
  b.put(row);
  if(InsightRule.newFailure(title,detail,ok))p(c).edit().putBoolean("unreadFailure",true).apply();
  for(int i=0;i<Math.min(99,a.length());i++)b.put(a.opt(i));
  int n=p(c).getInt("notice",1);
  p(c).edit().putString("logs",b.toString()).commit();
  if(announce&&(n==2||(!ok&&n==1)))try{notifyUser(c,title,Diagnosis.reason(detail));}catch(Exception ignored){}
 }
}
