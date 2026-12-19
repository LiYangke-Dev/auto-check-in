package com.autocheck.app;
import android.content.*;
import android.os.Build;
import android.app.AlertDialog;
import android.widget.*;
import org.json.*;

final class Report {
 static synchronized void event(Context c,int code){
  JSONArray a=Timer.list(c,"accessTimeline"),b=new JSONArray();
  b.put(new JSONArray().put(Timer.fmt(System.currentTimeMillis(),"MM/dd HH:mm:ss")).put(code));
  for(int i=0;i<Math.min(39,a.length());i++)b.put(a.opt(i));
  Timer.p(c).edit().putString("accessTimeline",b.toString()).apply();
 }
 static String timeline(Context c,int limit){
  StringBuilder s=new StringBuilder();
  JSONArray a=Timer.list(c,"accessTimeline");
  for(int i=0;i<Math.min(limit,a.length());i++){
   JSONArray j=a.optJSONArray(i);if(j==null)continue;
   s.append(Diagnosis.date(j.optString(0))).append("  ").append(Diagnosis.event(j.optInt(1,-1))).append('\n');
  }
  return s.length()==0?"暂无连接事件\n":s.toString();
 }
 static String exitHistory(Context c){
  if(Build.VERSION.SDK_INT<30)return "当前系统不提供进程退出记录";
  try{
   StringBuilder s=new StringBuilder();
   for(android.app.ApplicationExitInfo info:c.getSystemService(android.app.ActivityManager.class)
       .getHistoricalProcessExitReasons(c.getPackageName(),0,3)){
    String reason;
    switch(info.getReason()){
     case android.app.ApplicationExitInfo.REASON_LOW_MEMORY:reason="内存不足";break;
     case android.app.ApplicationExitInfo.REASON_ANR:reason="应用无响应";break;
     case android.app.ApplicationExitInfo.REASON_CRASH:
     case android.app.ApplicationExitInfo.REASON_CRASH_NATIVE:reason="应用崩溃";break;
     case android.app.ApplicationExitInfo.REASON_USER_REQUESTED:reason="用户请求停止";break;
     case android.app.ApplicationExitInfo.REASON_PACKAGE_UPDATED:reason="应用更新";break;
     case android.app.ApplicationExitInfo.REASON_SIGNALED:reason="收到退出信号";break;
     case android.app.ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE:reason="资源使用过高";break;
     case android.app.ApplicationExitInfo.REASON_OTHER:reason="系统终止（具体原因未知）";break;
     default:reason="其他或未知（"+info.getReason()+"）";
    }
    if(s.length()>0)s.append('\n');
    s.append(Timer.fmt(info.getTimestamp(),"MM/dd HH:mm:ss")).append("  ").append(reason);
   }
   return s.length()==0?"系统暂无记录":s.toString();
  }catch(RuntimeException ex){return "系统暂未提供退出信息";}
 }
 static String environment(Context c){
  android.os.PowerManager pm=c.getSystemService(android.os.PowerManager.class);
  android.app.ActivityManager am=c.getSystemService(android.app.ActivityManager.class);
  Flow f=Flow.active;
  String current="未连接";
  if(f!=null)try{current=f.reportedExtra()?"增强":"标准";}catch(RuntimeException ex){current="未知";}
  String loc="内置模拟定位 · 模拟位置信息应用"+(MockLocation.mockAppAllowed(c)?"已选择":"未选择");
  return "AutoCheckIn "+AppVersion.NAME+"\n"+
   "控件模式 "+(Flow.enhanced(c)?"增强":"标准")+" · 实际 "+current+"\n"+
   "定位来源 "+loc+"\n"+
   "无障碍"+Access.status(c)+" · 精确闹钟"+(Timer.exact(c)?"可用":"不可用")+"\n"+
   "通知"+(c.getSystemService(android.app.NotificationManager.class).areNotificationsEnabled()?"已开启":"关闭")+
   " · 省电模式"+(pm.isPowerSaveMode()?"开启":"关闭")+"\n"+
   "电池优化"+Preflight.batteryStatus(c).label+
   " · 系统后台限制"+(am.isBackgroundRestricted()?"开启":"未报告")+
   "\n\n最近进程退出（系统记录）\n"+exitHistory(c)+"\n\n退出记录可能来自升级或其他时段，请按时间对照。";
 }
 static String build(Context c){
  StringBuilder s=new StringBuilder(environment(c)+"\n\n运行前检查\n"+Preflight.summary(c)+"\n上次按时进入锁屏试运行的偏差 · "+(Timer.p(c).contains("trialDelay")?Timer.p(c).getLong("trialDelay",0)+" ms":"暂无")+"\n模拟源待清理 · "+(MockLocation.pending(c)?"是":"否")+"\n\n连接与中断事件 · 最新在前\n");
  s.append(AccessHistory.summary(c)).append('\n');
  s.append(timeline(c,40)).append("\n运行摘要\n");
  JSONArray a=Timer.list(c,"logs");
  for(int i=0;i<Math.min(20,a.length());i++){
   JSONArray j=a.optJSONArray(i);if(j==null)continue;
   s.append(Diagnosis.date(j.optString(0))).append(j.optBoolean(3)?"仅测试定位 · 观察结束".equals(j.optString(1))?"  观察结束\n":"  成功\n":"  未完成\n");
   if(!j.optBoolean(3)&&j.optJSONObject(4)!=null)s.append(RunHistory.safe(j.optJSONObject(4))).append('\n');
   s.append(Diagnosis.summary(j.optString(2)));
  }
  return s.toString();
 }
 static void troubleshoot(Main m){
  Preflight.Problems issues=Preflight.check(m);
  String status=issues.first==null?"基础权限和配置已就绪。若任务未运行，请对照下方退出时间和连接记录。":
   "需要处理 "+issues.messages.size()+" 项\n"+String.join("\n",issues.messages);
  AlertDialog.Builder dialog=new Popup(m).setTitle("故障排查")
   .setMessage(status+"\n\n"+DeliState.hint(m)+"\n\n"+environment(m))
   .setNegativeButton("关闭",null).setNeutralButton("诊断报告",(d,i)->preview(m));
  if(issues.first!=null)dialog.setPositiveButton("处理第一项",(d,i)->m.fixFirst(issues.first));
  dialog.show();
 }
 static void preview(Main m){
  Context app=m.getApplicationContext();
  AlertDialog dialog=new Popup(m).setTitle("诊断报告")
   .setMessage("正在生成脱敏报告…").setPositiveButton("一键复制",null)
   .setNegativeButton("关闭",null).show();
  Button copy=dialog.getButton(AlertDialog.BUTTON_POSITIVE);
  copy.setEnabled(false);
  new Thread(()->{
   try{
    String report=build(app);
    m.runOnUiThread(()->{
     if(m.isFinishing()||m.isDestroyed()||!dialog.isShowing())return;
     dialog.setMessage(report);
     copy.setEnabled(true);
     copy.setOnClickListener(v->{
      try{
       ClipData clip=ClipData.newPlainText("AutoCheckIn 诊断报告",report);
       android.os.PersistableBundle extras=new android.os.PersistableBundle();
       extras.putBoolean("android.content.extra.IS_SENSITIVE",true);
       clip.getDescription().setExtras(extras);
       m.getSystemService(ClipboardManager.class).setPrimaryClip(clip);
       m.toast("报告已复制，分享前请核对内容");
       dialog.dismiss();
      }catch(RuntimeException ex){m.toast("复制失败，请稍后重试");}
     });
    });
   }catch(RuntimeException ex){m.runOnUiThread(()->{
    if(!m.isDestroyed()&&dialog.isShowing())dialog.setMessage("生成失败，请关闭后重试。");
   });}
  },"ReportPreview").start();
 }
}
