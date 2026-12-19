package com.autocheck.app;

import android.content.*;
import android.net.*;
import org.json.*;
import static com.autocheck.app.Timer.*;

final class RunHistory {
 static JSONObject capture(Context c,String stage,long elapsed,boolean sent,long delay,long[] times){
  JSONObject v=new JSONObject();
  Retry.put(v,"at",System.currentTimeMillis());
  Retry.put(v,"stage",Diagnosis.stage(stage));
  Retry.put(v,"ms",elapsed);Retry.put(v,"sent",sent);Retry.put(v,"delay",delay);
  JSONArray spans=new JSONArray();
  for(long t:times)spans.put(t);
  Retry.put(v,"spans",spans);
  try{
   Retry.put(v,"screen",DisplayWake.on(c));
   Retry.put(v,"locked",c.getSystemService(android.app.KeyguardManager.class).isKeyguardLocked());
   Retry.put(v,"access",Access.live()!=null);
   Retry.put(v,"enabled",Access.selected(c));
   Retry.put(v,"location",MockLocation.locationEnabled(c));
   ConnectivityManager cm=c.getSystemService(ConnectivityManager.class);
   NetworkCapabilities n=cm.getNetworkCapabilities(cm.getActiveNetwork());
   Retry.put(v,"online",n!=null&&n.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED));
  }catch(RuntimeException ignored){}
  return v;
 }
 static String state(JSONObject v,String k){return !v.has(k)?"未知":v.optBoolean(k)?"是":"否";}
 static String safe(JSONObject v){
  if(v==null)return "此记录没有现场快照";
  int phase=v.optInt("stage",-1);
  long delay=v.optLong("delay",-1);
  StringBuilder b=new StringBuilder("记录时间 · "+fmt(v.optLong("at"),"yyyy/MM/dd HH:mm:ss")+
   "\n阶段 · "+(phase<0||phase>=Diagnosis.STAGES.length?"未知":Diagnosis.STAGES[phase])+
   "\n亮屏 "+state(v,"screen")+" · 锁屏 "+state(v,"locked")+
   "\n无障碍开启 "+state(v,"enabled")+" · 已连接 "+state(v,"access")+
   "\n网络已验证 "+state(v,"online")+" · 系统定位开启 "+state(v,"location")+
   "\n可能已提交 "+state(v,"sent")+" · 调度延迟 "+(delay<0?"未知":delay+" ms"));
  if(v.has("accepted"))b.append("\n本次点击获系统接受 ").append(state(v,"accepted"));
  JSONArray a=v.optJSONArray("spans");
  if(a!=null)for(int i=0;i<Diagnosis.STAGES.length;i++)if(a.optLong(i)>0)
   b.append("\n").append(Diagnosis.STAGES[i]).append(" · ").append(a.optLong(i)).append(" ms");
  return b.toString();
 }
 static int reason(JSONArray entry){
  JSONObject v=entry.optJSONObject(4);
  if(v!=null&&v.optBoolean("sent")||entry.optString(2).contains("已发出过提交请求"))return 8;
  if(v!=null&&v.has("access")&&!v.optBoolean("access"))return 1;
  return v!=null&&v.has("reason")?InsightRule.valid(v.optInt("reason")):InsightRule.cause(entry.optString(2));
 }
 static String advice(JSONArray entry){
  int r=reason(entry);
  return r==0?"原因尚未确定\n"+ProtectionRule.advice(entry.optString(1),entry.optString(2)):InsightRule.advice(r);
 }
 static void copy(Main m,JSONArray entry){
  String safe=InsightRule.advice(reason(entry))+"\n"+safe(entry.optJSONObject(4));
  m.getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("AutoCheckIn",safe));
  m.toast("已复制脱敏诊断");
 }
 static synchronized void importLegacy(Context c){
  SharedPreferences prefs=p(c);
  if(prefs.getBoolean("legacyCalendar1",false)||!prefs.getBoolean("privacy1",false))return;
  try{
   long first=c.getPackageManager().getPackageInfo(c.getPackageName(),0).firstInstallTime;
   if(first<=0)return;
   LegacyRule old=new LegacyRule(first,System.currentTimeMillis());
   JSONArray logs=new JSONArray(prefs.getString("logs","[]"));
   for(int i=0;i<logs.length();i++){
    JSONArray row=logs.optJSONArray(i);
    if(row!=null&&row.length()>=4)old.add(row.optString(0),row.optString(1),row.optString(2),row.optBoolean(3));
   }
   java.util.Map<String,JSONObject> months=new java.util.HashMap<>();
   for(LegacyRule.Row row:old.rows.values()){
    String key=row.key.substring(0,6),minute=row.key.substring(6);
    JSONObject data=months.get(key);
    if(data==null){data=new JSONObject(prefs.getString("month."+key,"{}"));months.put(key,data);}
    if(!data.has(minute))data.put(minute,new JSONArray().put(row.state).put(row.count).put(-1).put(row.cause).put(true));
   }
   SharedPreferences.Editor edit=prefs.edit();
   for(String key:months.keySet())edit.putString("month."+key,months.get(key).toString());
   edit.putBoolean("legacyCalendar1",true).putBoolean("legacyAmbiguous",old.ambiguous).apply();
  }catch(Exception invalid){/* Preserve all original rows and retry next time. */}
 }
 static JSONObject month(Context c,String key){
  try{return new JSONObject(p(c).getString("month."+key,"{}"));}catch(Exception e){return new JSONObject();}
 }
 // One row per scheduled minute. A retry replaces the pending row, never an earlier month.
 static synchronized void saveRun(Context c,JSONObject job,int state){
  long at=job.optLong("scheduled");if(at<=0)return;
  String key=job.optString("monthKey",fmt(at,"yyyyMM"));
  JSONObject month=month(c,key);
  Retry.put(month,job.optString("minuteKey",fmt(at,"ddHHmm")),new JSONArray().put(state).put(job.optInt("count"))
   .put(job.optLong("total",-1)).put(job.optInt("reason")));
  p(c).edit().putString("month."+key,month.toString()).apply();
 }
}
