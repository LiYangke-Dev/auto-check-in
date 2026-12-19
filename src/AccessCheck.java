package com.autocheck.app;

import android.app.job.*;
import android.content.*;
import android.os.*;
import org.json.*;
import static com.autocheck.app.Timer.*;

// One read-only JobScheduler check per plan. No recurring timer or task execution here.
public final class AccessCheck extends JobService {
 static final int ID=3813;
 static void schedule(Context c,long due){
  try{
   JobScheduler scheduler=c.getSystemService(JobScheduler.class);
   long now=System.currentTimeMillis();
   JobInfo existing=scheduler.getPendingJob(ID);
   boolean same=existing!=null&&existing.getExtras().getLong("due")==due;
   if(!ContinuityRule.schedule(now,due)||!p(c).getBoolean("privacy1",false)){
    if(existing!=null&&(!same||due<=now||due==Long.MAX_VALUE||!p(c).getBoolean("privacy1",false)))scheduler.cancel(ID);
    return;
   }
   if(same)return;
   PersistableBundle extras=new PersistableBundle();extras.putLong("due",due);
   long delay=due-now-ContinuityRule.EARLY;
   JobInfo job=new JobInfo.Builder(ID,new ComponentName(c,AccessCheck.class))
    .setMinimumLatency(delay).setOverrideDeadline(delay+ContinuityRule.WINDOW).setExtras(extras).build();
   if(scheduler.schedule(job)!=JobScheduler.RESULT_SUCCESS)Report.event(c,29);
  }catch(RuntimeException unavailable){Report.event(c,29);}
 }
 boolean current(JobParameters params){
  if(Flow.busy.get()||!p(this).getBoolean("privacy1",false))return false;
  long due=params.getExtras().getLong("due"),now=System.currentTimeMillis();
  JSONArray tasks=list(this,"tasks");
  for(int i=0;i<tasks.length();i++){
   JSONObject j=tasks.optJSONObject(i);
   if(j!=null&&ContinuityRule.check(now,due,j.optLong("next"),j.optBoolean("on")))return true;
  }
  return false;
 }
 Runnable pending;
 public boolean onStartJob(JobParameters params){
  if(!current(params)||Access.live()!=null||!Access.selected(this))return false;
  pending=()->{
   pending=null;
   try{if(current(params))Access.missing(this);}
   finally{jobFinished(params,false);}
  };
  return Retry.main.postDelayed(pending,8000);
 }
 public boolean onStopJob(JobParameters params){
  if(pending!=null)Retry.main.removeCallbacks(pending);
  pending=null;return false;
 }
}
