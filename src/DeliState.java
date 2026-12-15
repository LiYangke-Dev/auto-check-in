package com.autocheck.app;

import android.app.ActivityManager;
import android.content.Context;
import static android.app.ActivityManager.RunningAppProcessInfo.*;

// Only positive evidence about the fixed target. No usage-access permission or polling.
final class DeliState {
 private static volatile long lastWindow=-1;
 static void windowSeen(){lastWindow=android.os.SystemClock.elapsedRealtime();}
 static String check(Context c){
  int state=IMPORTANCE_GONE;
  try{
   ActivityManager am=c.getSystemService(ActivityManager.class);
   java.util.List<ActivityManager.RunningAppProcessInfo> processes=am.getRunningAppProcesses();
   if(processes!=null)for(ActivityManager.RunningAppProcessInfo p:processes){
    if(p==null||!Preflight.DELI.equals(p.processName))continue;
    state=p.importance;
    break;
   }
  }catch(RuntimeException ignored){}
  return LaunchRule.processHint(state>=IMPORTANCE_CACHED&&state<IMPORTANCE_GONE,
   state>IMPORTANCE_VISIBLE&&state<IMPORTANCE_CACHED,state>0&&state<=IMPORTANCE_VISIBLE,
   android.os.SystemClock.elapsedRealtime(),lastWindow);
 }
 static String hint(Context c){
  return "得力e+ · "+check(c)+"。如定位未刷新，可先自行退出得力e+，再做不提交测试。";
 }
}
