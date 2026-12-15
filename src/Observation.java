package com.autocheck.app;
import android.app.KeyguardManager;
import android.content.*;
import java.util.List;
import android.view.accessibility.AccessibilityNodeInfo;

// Separate from normal navigation, calibration, recovery and submission.
final class Observation {
 static final int MODE=11;
 static String issue(Context c,boolean manual){
  if(!manual){
   if(MockLocation.manual())return "请先在任务页关闭虚拟定位";
   String access=Access.issue(c);
   if(!access.isEmpty())return access;
  }
  if(!MockLocation.hasTarget(c))return "请先在地图保存目标位置";
  if(!MockLocation.mockAppAllowed(c))return "请将 AutoCheckIn 设为模拟位置信息应用";
  if(!MockLocation.locationEnabled(c))return "请开启系统定位";
  if(!MockLocation.locationPermission(c))return "请允许精确位置";
  if(!DisplayWake.on(c)||c.getSystemService(KeyguardManager.class).isKeyguardLocked()||c.getSystemService(KeyguardManager.class).isDeviceLocked())return "请先手动解锁并保持亮屏";
  return "";
 }
 static String sample(Flow f,List<AccessibilityNodeInfo> windows){
  if(Controls.findIn(f,windows,SafetyRule.SPLASH)!=null)return ObservationRule.AD;
  boolean map=Controls.findIn(f,windows,"我的位置")!=null,range=Controls.findIn(f,windows,"已在打卡范围内")!=null;
  if(range&&!map){
   AccessibilityNodeInfo dashboard=Controls.findIn(f,windows,null,ControlRule.CIRCLE);
   if(dashboard!=null){
    AccessibilityNodeInfo title=Controls.findIn(f,windows,null,ControlRule.SHIFT_LABEL);
    boolean matched=Controls.pairedCircle(f,dashboard,title);
    return "工作台 · 范围内 · 圆形控件："+describe(f,dashboard)
     +(matched?" · 已匹配同级打卡文字":" · 未确认同级打卡文字");
   }
   AccessibilityNodeInfo label=Controls.findIn(f,windows,ControlRule.SHIFT);
   AccessibilityNodeInfo circle=Controls.findIn(f,windows,null,"iv_map_check_in_out");
   if(label!=null||circle!=null){
    String status="工作台 · 范围内";
    if(label!=null)status+=" · 文字节点："+describe(f,label);
    if(circle!=null)status+=" · 圆形控件："+describe(f,circle);
    return status;
   }
  }
  return ObservationRule.state(map,range,Controls.findIn(f,windows,"重新定位")!=null,
   Controls.findIn(f,windows,SafetyRule.OUTSIDE)!=null,Controls.findIn(f,windows,SafetyRule.LOCATING)!=null);
 }
 static String describe(Flow f,AccessibilityNodeInfo n){
  boolean enabled=n.isEnabled();
  AccessibilityNodeInfo click=enabled?Controls.clickable(f,n):null;
  return ObservationRule.control(enabled,click!=null&&click.equals(n),click!=null);
 }
 static void run(Flow f)throws Exception{
  String issue=issue(f,false);f.check(issue.isEmpty(),issue);
  f.pkg=Preflight.DELI;
  Intent launch=f.getPackageManager().getLaunchIntentForPackage(f.pkg);
  f.check(launch!=null,"未安装得力e+");
  f.stage("内置模拟定位");f.checkpoint();
  Monitor monitor=f.monitor;
  MockLocation.Limit limit=new MockLocation.Limit(ObservationRule.LIMIT,()->monitor.cancelled);
  MockLocation.start(f,limit);f.mockStarted=true;
  f.step("已启动内置模拟定位 · 仅观察 30 秒");
  f.checkpoint();
  f.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
  boolean seen=false;
  String last="";
  int notice=-1;
  long missing=-1,nextSample=0;
  while(limit.elapsed()<ObservationRule.LIMIT){
   monitor.check();
   if(Flow.active!=f)throw f.disconnected();
   if(!MockLocation.running()){
    if(limit.expired)break;
    throw new InterruptedException("模拟定位中断，停止观察");
   }
   f.check(DisplayWake.on(f)&&!f.getSystemService(KeyguardManager.class).isKeyguardLocked()
    &&!f.getSystemService(KeyguardManager.class).isDeviceLocked(),"屏幕已熄灭或锁定，停止观察");
   long elapsed=limit.elapsed();
   if(elapsed>=nextSample){
    AccessibilityNodeInfo root=f.getRootInActiveWindow();
    List<AccessibilityNodeInfo> windows=Controls.roots(f,root);
    boolean visible=!windows.isEmpty();
    elapsed=limit.elapsed();
    monitor.check();
    if(elapsed>=ObservationRule.LIMIT)break;
    if(!seen)f.check(elapsed<ObservationRule.OPEN_LIMIT,"观察超时，未确认得力e+前台");
    if(!visible){
     if(missing<0){missing=elapsed;notice=-1;}
     boolean other=root!=null&&root.getPackageName()!=null&&!Controls.belongs(root,f.pkg);
     f.check(ObservationRule.canWait(seen,elapsed,elapsed-missing,other),"目标窗口已离开或暂时不可读，停止观察");
     nextSample=elapsed+200;
    }else{
     if(missing>=0)notice=-1;
     missing=-1;
     if(!seen){seen=true;f.step("已确认得力e+ 进入前台 · 只观察，不点击");}
     String state=sample(f,windows);
     if(limit.elapsed()>=ObservationRule.LIMIT)break;
     if(!last.equals(state)){f.step("定位观察 · "+state);last=state;notice=-1;}
     nextSample=limit.elapsed()+600;
    }
   }
   elapsed=limit.elapsed();
   int remaining=ObservationRule.remaining(elapsed),left=(remaining+999)/1000;
   if(left!=notice&&left>0){
    String info=!seen?"等待得力e+":missing>=0?"等待窗口恢复":last;
    monitor.update("仅观察 · "+left+" 秒 · "+info,ProgressRule.elapsed(elapsed,ObservationRule.LIMIT));
    notice=left;
   }
   Thread.sleep(Math.min(150,remaining));
  }
  monitor.check();
  f.check(limit.expired||MockLocation.running(),"模拟定位中断，停止观察");
  f.check(seen&&!last.isEmpty(),"观察超时，未获取有效页面");
  f.check(missing<0,"观察结束时窗口不可读，未确认页面状态");
  f.step("最后观察 · "+last);
  if("等待页面刷新".equals(last))f.step("未读到定位结果，无法确认是否生效");
  f.step("观察结束 · 未点击页面，未提交");
 }
}
