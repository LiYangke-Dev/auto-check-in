package com.autocheck.app;
import android.app.KeyguardManager;
import android.content.*;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityNodeInfo;

// Separate from normal navigation, calibration, recovery and submission.
final class Observation {
 static final int MODE=11;
 static String issue(Context c){
  String access=Access.issue(c);
  if(!access.isEmpty())return access;
  if(!MockLocation.hasTarget(c))return "请先在地图保存目标位置";
  if(!MockLocation.mockAppAllowed(c))return "请将 AutoCheckIn 设为模拟位置信息应用";
  if(!MockLocation.locationEnabled(c))return "请开启系统定位";
  if(!MockLocation.locationPermission(c))return "请允许精确位置";
  if(!DisplayWake.on(c)||c.getSystemService(KeyguardManager.class).isKeyguardLocked())return "请先手动解锁并保持亮屏";
  return "";
 }
 static String sample(Flow f){
  boolean map=f.find("我的位置")!=null,range=f.find("已在打卡范围内")!=null;
  if(range&&!map){
   AccessibilityNodeInfo dashboard=f.byId(ControlRule.CIRCLE);
   if(dashboard!=null){
    AccessibilityNodeInfo title=f.byId(ControlRule.SHIFT_LABEL);
    boolean matched=Controls.pairedCircle(f,dashboard,title);
    return "工作台 · 范围内 · 圆形控件："+describe(f,dashboard)
     +(matched?" · 已匹配同级打卡文字":" · 未确认同级打卡文字");
   }
   AccessibilityNodeInfo label=f.find(ControlRule.SHIFT);
   AccessibilityNodeInfo circle=f.byId("iv_map_check_in_out");
   if(label!=null||circle!=null){
    String status="工作台 · 范围内";
    if(label!=null)status+=" · 文字节点："+describe(f,label);
    if(circle!=null)status+=" · 圆形控件："+describe(f,circle);
    return status;
   }
  }
  return ObservationRule.state(map,range,f.find("重新定位")!=null,
   f.find(SafetyRule.OUTSIDE)!=null,f.find(SafetyRule.LOCATING)!=null);
 }
 static String describe(Flow f,AccessibilityNodeInfo n){
  boolean enabled=n.isEnabled();
  AccessibilityNodeInfo click=enabled?Controls.clickable(f,n):null;
  return ObservationRule.control(enabled,click!=null&&click.equals(n),click!=null);
 }
 static void run(Flow f)throws Exception{
  String issue=issue(f);f.check(issue.isEmpty(),issue);
  f.pkg=Preflight.DELI;
  Intent launch=f.getPackageManager().getLaunchIntentForPackage(f.pkg);
  f.check(launch!=null,"未安装得力e+");
  f.stage("内置模拟定位");f.checkpoint();
  MockLocation.start(f);f.mockStarted=true;
  long start=SystemClock.elapsedRealtime();
  f.step("已启动内置模拟定位 · 仅观察 30 秒");
  f.checkpoint();
  f.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
  boolean seen=false;
  String last="";
  int notice=-1;
  while(true){
   f.checkpoint();
   long elapsed=SystemClock.elapsedRealtime()-start;
   if(ObservationRule.remaining(elapsed)==0)break;
   f.check(DisplayWake.on(f)&&!f.getSystemService(KeyguardManager.class).isKeyguardLocked(),"屏幕已熄灭或锁定，停止观察");
   if(!seen){
    f.check(elapsed<ObservationRule.OPEN_LIMIT,"得力e+ 未稳定进入前台");
    if(!Controls.foreground(f)){f.pause(200);continue;}
    seen=true;f.step("已确认得力e+ 进入前台 · 只观察，不点击");
   }
   f.requireTarget();
   String state=sample(f);
   if(!last.equals(state)){f.step("定位观察 · "+state);last=state;notice=-1;}
   int left=(ObservationRule.remaining(SystemClock.elapsedRealtime()-start)+999)/1000;
   if(left!=notice&&left>0){f.monitor.update("仅测试定位 · 剩余 "+left+" 秒 · 不提交");notice=left;}
   f.pause(Math.min(600,ObservationRule.remaining(SystemClock.elapsedRealtime()-start)));
  }
  f.check(seen,"得力e+ 未稳定进入前台");
  f.step("观察结束 · 未点击页面，未提交");
 }
}
