package com.autocheck.app;
import android.app.*;
import android.content.*;
import android.os.Build;
import android.graphics.Point;

import android.view.accessibility.AccessibilityNodeInfo;
import android.graphics.Rect;
import android.hardware.display.DisplayManager;

// Optional button recognition history. Does not store authentication coordinates.
final class ControlSettings {
 static final String[] keys={"relocate"};
 static final String[] titles={"得力e+重新定位"};
 static String scope(Context c,String pkg){
  Point size=new Point();c.getSystemService(DisplayManager.class).getDisplay(0).getRealSize(size);
  try{return Build.FINGERPRINT+"|"+size.x+"x"+size.y+"|"+pkg+"|"+c.getPackageManager().getPackageInfo(pkg,0).getLongVersionCode();}
  catch(Exception e){return "";}
 }
 static String target(int i){return "com.delicloud.app.smartoffice";}
 static int index(String key){
  for(int i=0;i<keys.length;i++)if(keys[i].equals(key))return i;
  return -1;
 }
 static String flags(Context c){
  android.content.res.Configuration config=c.getResources().getConfiguration();
  return "|"+config.densityDpi+"|"+config.fontScale+"|"+config.getLayoutDirection();
 }
 static String sample(Flow f,String key,AccessibilityNodeInfo n){
  int i=index(key);
  if(i<0||!target(i).equals(f.pkg)||n==null||!n.refresh()||!n.isEnabled()||!Controls.usable(n,f.pkg))return null;
  Rect r=f.box(n);
  return ControlRule.center(r.left,r.top,r.right,r.bottom,f.w,f.h);
 }
 static boolean save(Flow f,String key,String point){
  int i=index(key);
  if(i<0||point==null||!target(i).equals(f.pkg)||Flow.active!=f)return false;
  Point size=new Point();f.getSystemService(DisplayManager.class).getDisplay(0).getRealSize(size);
  if(f.w!=size.x||f.h!=size.y)return false;
  String scope=scope(f,f.pkg);
  if(scope.isEmpty())return false;
  String prefix="autoPoint."+key+".";
  Timer.p(f).edit().putString(prefix+"point",point).putString(prefix+"scope",scope+flags(f))
    .putLong(prefix+"time",System.currentTimeMillis()).apply();
  return true;
 }
 static String status(Context c){
  StringBuilder lines=new StringBuilder();
  for(int i=0;i<keys.length;i++){
   String key=keys[i],prefix="autoPoint."+key+".";
   long saved=Timer.p(c).getLong(prefix+"time",0);
   String state=get(c,key,target(i))!=null?(saved==0?"有历史记录":"已识别 "+Timer.fmt(saved,"HH:mm")):
     saved==0?"待识别":"环境变化，待更新";
   lines.append(titles[i]).append(" · ").append(state).append("\n");
  }
  return lines.toString();
 }
 static void show(Main m){
  new AlertDialog.Builder(m).setTitle("重新定位按钮检测")
   .setMessage(status(m)+"\n仅在找不到「重新定位」按钮时使用。请先打开得力e+ 定位页，保持竖屏。\n\n检测会打开得力e+，检查按钮位置是否稳定并保存识别记录。不会点击、启动模拟定位或打卡，也不会改变定位精度。")
   .setPositiveButton("开始检测",(d,i)->{
    if(Flow.busy.get()){m.toast("请等当前任务结束");return;}
    if(Flow.active==null){m.toast("请先连接无障碍服务");return;}
    Timer.start(m,9,"重新定位按钮检测");
   })
   .setNeutralButton("清除记录",(d,i)->new AlertDialog.Builder(m).setMessage("清除「重新定位」按钮识别记录？不会删除任务或解锁设置。")
    .setNegativeButton("取消",null).setPositiveButton("清除",(a,b)->{
     if(Flow.busy.get()){m.toast("请等当前任务结束");return;}
     SharedPreferences.Editor edit=Timer.p(m).edit();
     for(String key:keys){
      for(String name:new String[]{"point","scope","time"})edit.remove("autoPoint."+key+"."+name);
      edit.remove("control."+key+".point").remove("control."+key+".scope");
     }
     edit.apply();show(m);
    }).show()).setNegativeButton("关闭",null).show();
 }
 static float[] get(Context c,String key,String pkg){
  String expected=scope(c,pkg);
  int i=index(key);
  if(i<0||!target(i).equals(pkg)||expected.isEmpty())return null;
  SharedPreferences prefs=Timer.p(c);
  String prefix="autoPoint."+key+".";
  if(prefs.contains(prefix+"scope")){
   if(!(expected+flags(c)).equals(prefs.getString(prefix+"scope","")))return null;
   try{return ControlRule.point(prefs.getString(prefix+"point",""));}catch(Exception ex){return null;}
  }
  if(!expected.equals(Timer.p(c).getString("control."+key+".scope","")))return null;
  try{return ControlRule.point(Timer.p(c).getString("control."+key+".point",""));}catch(Exception ex){return null;}
 }
}
