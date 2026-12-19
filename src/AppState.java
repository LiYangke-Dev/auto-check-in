package com.autocheck.app;
import android.app.Application;
import android.content.SharedPreferences;

// Process startup only. A service rebind in this process is not a process restart.
public final class AppState extends Application {
 public void onCreate(){
  super.onCreate();
  LocationSwitch.clearNotification(this);
  MockLocation.recoverPending(this);
  SharedPreferences p=Timer.p(this);
  AccessHistory.reconcile(this);
  int phase=p.getInt("unfinishedStage",-1);
  if(phase>=0&&phase<Diagnosis.STAGES.length){
   int event=Diagnosis.stageEvent(phase);
   if(event>=0)Report.event(this,event);
   p.edit().putLong("interruptedAt",System.currentTimeMillis()).remove("unfinishedStage").apply();
  }
 }
}