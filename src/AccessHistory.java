package com.autocheck.app;

import android.app.*;
import android.content.*;
import android.os.Build;
import org.json.*;
import static com.autocheck.app.Timer.*;

// Each binding can end once. A missing lifecycle callback is not evidence of a Java crash.
final class AccessHistory {
 static synchronized void lost(Context c){
  SharedPreferences v=p(c);
  if(!ContinuityRule.lost(v.getLong("lastBound",0),v.getLong("lastUnbound",0),
    v.getLong("inferredAt",0),v.getBoolean("accessIncident",false)))return;
  v.edit().putBoolean("accessIncident",true).putLong("lastUnbound",System.currentTimeMillis())
   .putInt("disconnectCount",v.getInt("disconnectCount",0)+1).commit();
  Report.event(c,26);
 }
 static synchronized void connected(Context c){
  SharedPreferences v=p(c);
  boolean recovered=v.getBoolean("accessIncident",false);
  v.edit().putLong("lastBound",System.currentTimeMillis()).remove("accessIncident").remove("accessReminder").commit();
  if(recovered)Report.event(c,28);
 }
 static String summary(Context c){
  SharedPreferences v=p(c);
  long bound=v.getLong("lastBound",0),lost=v.getLong("lastUnbound",0),inferred=v.getLong("inferredAt",0);
  return "确认断开 "+v.getInt("disconnectCount",0)+" 次 · 推测中断 "+v.getInt("inferredCount",0)+" 次"+
   (lost>0?"\n最近确认断开 "+fmt(lost,"MM/dd HH:mm:ss"):"")+
   (inferred>0?"\n最近异常退出 "+fmt(inferred,"MM/dd HH:mm:ss"):"")+
   (bound>0?"\n最近连接 "+fmt(bound,"MM/dd HH:mm:ss"):"");
 }
 // During upgrade, recover the previous binding interval only if no unbind separates the two.
 static long previous(Context c,long upper){
  JSONArray a=list(c,"accessTimeline");
  boolean skipped=false;
  for(int i=0;i<a.length();i++){
   JSONArray row=a.optJSONArray(i);if(row==null)continue;
   int code=row.optInt(1,-1);
   if(skipped&&(code==2||code==3||code==5||code==20||code==26||code==27))return 0;
   if(code!=0&&code!=1&&code!=7)continue;
   if(!skipped){skipped=true;continue;}
   long when=LegacyRule.timestamp(row.optString(0),upper);
   return when>0&&upper-when<7*86400000L?when:0;
  }
  return 0;
 }
 static synchronized void reconcile(Context c){
  SharedPreferences v=p(c);
  long bound=v.getLong("lastBound",0);
  if(bound<=0||Build.VERSION.SDK_INT<30||!v.getBoolean("privacy1",false))return;
  boolean first=!v.getBoolean("exitScanStarted",false);
  try{
   long prior=first?previous(c,bound):0;
   long now=System.currentTimeMillis(),lost=v.getLong("lastUnbound",0),estimate=v.getLong("inferredAt",0);
   for(ApplicationExitInfo info:c.getSystemService(ActivityManager.class).getHistoricalProcessExitReasons(c.getPackageName(),0,12)){
    if(!c.getPackageName().equals(info.getProcessName()))continue;
    long at=info.getTimestamp();
    boolean current=at>bound;
    if(!ContinuityRule.interrupted(current?bound:prior,at,current?now:bound,!current&&lost>=bound?0:lost,estimate))continue;
    int reason=info.getReason();
    if(reason!=ApplicationExitInfo.REASON_OTHER&&reason!=ApplicationExitInfo.REASON_CRASH&&
       reason!=ApplicationExitInfo.REASON_CRASH_NATIVE&&reason!=ApplicationExitInfo.REASON_LOW_MEMORY&&
       reason!=ApplicationExitInfo.REASON_ANR&&reason!=ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE)continue;
    SharedPreferences.Editor edit=v.edit().putLong("inferredAt",at).putInt("inferredCount",v.getInt("inferredCount",0)+1);
    if(current)edit.putBoolean("accessIncident",true);
    edit.commit();Report.event(c,27);break;
   }
   if(first)v.edit().putBoolean("exitScanStarted",true).apply();
  }catch(RuntimeException ignored){} // No usable OS history: rely on live probes and callbacks.
 }
}
