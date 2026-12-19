package com.autocheck.app;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.os.PersistableBundle;

public final class PlanRecovery extends JobService {
 static final int ID=3812;
 static final String DUE="due";
 static final String WINDOW="windowMs";

 static void schedule(Context context,long due){
  JobScheduler scheduler=context.getSystemService(JobScheduler.class);
  try{
   if(due==Long.MAX_VALUE){
    scheduler.cancel(ID);
    return;
   }
   JobInfo pending=scheduler.getPendingJob(ID);
   if(pending!=null){
    PersistableBundle previous=pending.getExtras();
    if(ProtectionRule.sameRecovery(previous.getLong(DUE),previous.getLong(WINDOW),due))return;
   }
   PersistableBundle extras=new PersistableBundle();
   extras.putLong(DUE,due);
   extras.putLong(WINDOW,ProtectionRule.RECOVERY_WINDOW_MS);
   long delay=ProtectionRule.recoveryDelay(System.currentTimeMillis(),due);
   int result=scheduler.schedule(new JobInfo.Builder(ID,new ComponentName(context,PlanRecovery.class))
    .setPersisted(true).setMinimumLatency(delay).setOverrideDeadline(delay+ProtectionRule.RECOVERY_WINDOW_MS)
    .setExtras(extras).build());
   if(result!=JobScheduler.RESULT_SUCCESS)Report.event(context,25);
  }catch(IllegalStateException|IllegalArgumentException|SecurityException ex){
   Report.event(context,25);
  }
 }

 @Override public boolean onStartJob(JobParameters params){
  long due=params.getExtras().getLong(DUE);
  Report.event(this,24);
  // Detach the completed job before the next plan can replace it under the same ID.
  jobFinished(params,false);
  Timer.recoverFromJob(this,due);
  return true;
 }

 @Override public boolean onStopJob(JobParameters params){return true;}
}
