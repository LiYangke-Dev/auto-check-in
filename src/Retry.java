package com.autocheck.app;
import android.app.*;
import android.content.*;
import android.os.*;
import org.json.*;
import java.util.*;
import static com.autocheck.app.Timer.*;

public class Retry extends BroadcastReceiver {
 static final Handler main=new Handler(Looper.getMainLooper());
 static final String KEY="cycle.";
 static Runnable pending;
 static volatile Ticket running;
 static class Ticket {
  final JSONObject job;
  final String id,title,kind,target;
  final long end,sentAt;
  final boolean verify;
  volatile boolean stopped,confirmed;
  volatile String alert;
  Ticket(String id,JSONObject j){
   job=j;kind=j.optString("kind",RunType.ORIGINAL);target=j.optString("package","");
   this.id=id;end=j.optLong("end");verify=j.optBoolean("sent");sentAt=j.optLong("sentAt",0);
   title=j.optString("name")+" · 第 "+j.optInt("count")+" 次";
  }
  void guard()throws InterruptedException{
   if(stopped)throw new InterruptedException("已停止本轮");
   if(!confirmed&&System.currentTimeMillis()>=end)throw new InterruptedException("已到重试截止时间");
  }
 }
 static JSONObject get(Context c,String id){
  try{return new JSONObject(p(c).getString(KEY+id,""));}catch(Exception e){return null;}
 }
 static void put(JSONObject j,String k,Object value){
  try{j.put(k,value);}catch(JSONException e){throw new IllegalArgumentException(e);}
 }
 static boolean saveJob(Context c,String id,JSONObject j){return p(c).edit().putString(KEY+id,j.toString()).commit();}
 static void remove(Context c,String id){RetryNotice.clear(c,id);p(c).edit().remove(KEY+id).commit();}
 static List<String> ids(Context c){
  List<String> a=new ArrayList<>();
  for(String key:p(c).getAll().keySet())if(key.startsWith(KEY))a.add(key.substring(KEY.length()));
  return a;
 }
 static void begin(Context c,JSONObject task,String name,long scheduledAt){
  long now=System.currentTimeMillis();String id=task.optString("uid");
  if(get(c,id)!=null)return;
  JSONObject j=new JSONObject();
  put(j,"kind",task.optString("kind",RunType.ORIGINAL));put(j,"package",task.optString("package",""));
  put(j,"monthKey",fmt(scheduledAt,"yyyyMM"));put(j,"minuteKey",fmt(scheduledAt,"ddHHmm"));
  put(j,"scheduled",scheduledAt);put(j,"delay",Math.max(0,now-scheduledAt));
  put(j,"name",name);put(j,"end",Plan.cutoff(scheduledAt,Timer.finish(task)));
  put(j,"repeat",task.optBoolean("retry"));
  put(j,"soundFirst",task.optBoolean("soundFirst"));
  put(j,"soundSeconds",task.optInt("soundSeconds"));
  put(j,"next",now);put(j,"gap",task.optInt("gap",60));put(j,"sound",task.optBoolean("sound"));
  RunHistory.saveRun(c,j,2);
  if(!saveJob(c,id,j)){RunHistory.saveRun(c,j,3);log(c,name+" · 无法开始重试","保存任务状态失败，请检查存储空间",false);}
 }
 static void arm(Context c,long due){
  if(pending!=null)main.removeCallbacks(pending);
  Context app=c.getApplicationContext();
  AlarmManager a=app.getSystemService(AlarmManager.class);
  PendingIntent pi=PendingIntent.getBroadcast(app,85,new Intent(app,Retry.class).setAction("retry"),PendingIntent.FLAG_IMMUTABLE);
  if(due==Long.MAX_VALUE){a.cancel(pi);return;}
  pending=()->pump(app);
  main.postDelayed(pending,Math.max(100,due-System.currentTimeMillis()));
  schedule(app,due,pi);
 }
 public void onReceive(Context c,Intent i){
  if(RetryNotice.STOP.equals(i.getAction())){
   String uid=i.getStringExtra("id");JSONObject j=get(c,uid);
   if(j!=null&&InsightRule.canCancel(j.optLong("end"),j.optLong("next"),i.getLongExtra("end",-1),i.getLongExtra("next",-1))
    &&(running==null||!running.id.equals(uid)))cancel(c,uid);
   return;
  }
  pump(c);
 }
 static void ringFirst(Context c,String id,JSONObject j){
  if(!RetryPlan.ring(j.optBoolean("sound"),j.optBoolean("soundFirst"),j.optBoolean("rang"),false)
     ||System.currentTimeMillis()>=j.optLong("end"))return;
  put(j,"rang",true);
  if(saveJob(c,id,j)){
   Bell.play(c,j.optString("name")+" · 首次失败",Bell.taskSeconds(c,j));
  }else j.remove("rang");
 }
 static void alertOnce(Context c,JSONObject j,String message){
  if(message==null||j.optString("alerted").equals(message))return;
  put(j,"alerted",message);
  if(p(c).getInt("notice",1)!=0)try{notifyUser(c,"AutoCheckIn · 需要检查",message);}catch(Exception ignored){}
 }
 static void connected(Context c){
  if(Flow.active==null)return;
  for(String id:ids(c)){
   JSONObject j=get(c,id);
   if(j!=null&&j.has("waitingAccess")){
    j.remove("waitingAccess");j.remove("alerted");
    put(j,"next",System.currentTimeMillis());
    saveJob(c,id,j);
   }
  }
  Timer.recover(c);
  Report.event(c,21);
 }
 static synchronized void pump(Context c){
  if(Looper.myLooper()!=Looper.getMainLooper()){main.post(()->pump(c));return;}
  long now=System.currentTimeMillis(),wake=Long.MAX_VALUE;
  for(String id:ids(c)){
   JSONObject j=get(c,id);if(j==null)continue;
   long end=j.optLong("end"),next=j.optLong("next");
   boolean own=running!=null&&running.id.equals(id);
   RetryPlan.Action action=RetryPlan.decide(now,next,end,j.optBoolean("sent"),Flow.busy.get()||running!=null,false);
   if(action==RetryPlan.Action.EXPIRE){
    if(own)running.stopped=true;
    remove(c,id);
    String title=j.optString("name")+" · 到期未确认成功";
    boolean sent=j.optBoolean("sent");
    JSONObject info=j.optJSONObject("snapshot");
    if(info==null)info=RunHistory.capture(c,"准备",0,sent,j.optLong("delay",-1),new long[0]);
    put(info,"sent",sent);put(info,"reason",j.optInt("reason"));
    RunHistory.saveRun(c,j,sent?2:3);
    record(c,title,"已停止重试，共尝试 "+j.optInt("count")+" 次。"+(j.optBoolean("sent")?"已发出过提交请求，请核对记录。":"请查看此前的失败日志。"),false,true,info);
    if(RetryPlan.ring(j.optBoolean("sound"),j.optBoolean("soundFirst"),j.optBoolean("rang"),true))
     Bell.play(c,title,Bell.taskSeconds(c,j));
    continue;
   }
   wake=Math.min(wake,end);
   if(own)continue;
   if(action==RetryPlan.Action.WAIT){RetryNotice.show(c,id,j);wake=Math.min(wake,next>now?next:now+3000);continue;}
   Flow f=Access.live();
   if(f==null){
    boolean enabled=Access.enabled(c);
    long since=j.optLong("waitingAccess",now);
    if(!j.has("waitingAccess"))record(c,j.optString("name")+" · 等待无障碍",Access.status(c),false,false);
    put(j,"waitingAccess",since);put(j,"reason",1);
    if(enabled&&now-since>=10000)AccessHistory.lost(c);
    if(!enabled||now-since>=10000){alertOnce(c,j,Access.message(c));ringFirst(c,id,j);}
    long due=Math.min(end,now+(enabled&&now-since<10000?2000:30000));
    put(j,"next",due);saveJob(c,id,j);RetryNotice.show(c,id,j);wake=Math.min(wake,due);
    continue;
   }
   j.remove("waitingAccess");
   put(j,"count",j.optInt("count")+1);RunHistory.saveRun(c,j,2);
   long after=j.optBoolean("repeat",true)?RetryPlan.next(now,end,j.optInt("gap")):end;
   put(j,"next",after);saveJob(c,id,j);
   Ticket t=new Ticket(id,j);

   RetryNotice.clear(c,id);running=t;
   f.runTask(0,t.title,t);
  }
  arm(c,wake);
  Main.refreshRetryView();
 }
 static void mark(Context c,Ticket t,String key)throws Exception{
  synchronized(Retry.class){
   t.guard();JSONObject j=get(c,t.id);
   if(j==null)throw new InterruptedException("本轮已取消");
   put(j,key,true);
   if("sent".equals(key))put(j,"sentAt",System.currentTimeMillis());
   if(!saveJob(c,t.id,j))throw new Exception("无法保存进度，停止本次操作");
  }
 }
 static synchronized void confirm(Context c,Ticket t)throws Exception{
  t.guard();if(get(c,t.id)==null)throw new InterruptedException("本轮已结束");
  t.confirmed=true;remove(c,t.id);
 }
 static synchronized void cancel(Context c,String id){
  JSONObject cancelled=get(c,id);if(cancelled==null)return;
  RunHistory.saveRun(c,cancelled,cancelled.optBoolean("sent")?2:4);
  if(running!=null&&running.id.equals(id))running.stopped=true;
  remove(c,id);
  record(c,"本轮重试已取消","不影响后续计划，不触发到期响铃",true,false);
  main.post(()->pump(c.getApplicationContext()));
 }
 static void finish(Context c,Ticket t,boolean ok,boolean stopped,String detail,JSONObject snapshot){
  Context app=c.getApplicationContext();
  main.post(()->{
   if(running==t)running=null;
   JSONObject j=get(app,t.id);
   JSONObject data=j==null?t.job:j;
   put(data,"total",data.optLong("total")+snapshot.optLong("ms"));
   put(data,"reason",InsightRule.cause(detail));put(data,"snapshot",snapshot);
   if(ok||t.confirmed)RunHistory.saveRun(app,data,1);
   else if(j!=null&&(stopped||t.stopped))RunHistory.saveRun(app,data,data.optBoolean("sent")?2:4);
   if(ok||t.confirmed||stopped||t.stopped||j==null){
    if(j!=null)remove(app,t.id);
    record(app,t.title+(ok||t.confirmed?" · 完成":" · 已停止"),detail,ok||t.confirmed,ok||t.confirmed,snapshot);
   }else{
    long due=j.optBoolean("repeat",true)?RetryPlan.next(System.currentTimeMillis(),t.end,j.optInt("gap")):t.end;
    alertOnce(app,j,t.alert);
    ringFirst(app,t.id,j);
    put(j,"next",due);saveJob(app,t.id,j);RunHistory.saveRun(app,j,2);
    String state=due>=t.end?"等待截止":j.optBoolean("sent")?"等待核对":"等待重试";
    record(app,t.title+" · "+state,detail+"\n"+state+" "+fmt(due,"HH:mm:ss"),false,false,snapshot);
   }
   pump(app);
  });
 }
}
