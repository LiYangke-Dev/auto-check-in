package com.autocheck.app;
import java.util.Locale;

final class BackgroundGuide {
 static String forDevice(String manufacturer,String brand){
  return instructions(manufacturer,brand,true);
 }
 static String compatibility(String manufacturer,String brand){
  return instructions(manufacturer,brand,false);
 }
 private static String instructions(String manufacturer,String brand,boolean labeled){
  String id=(manufacturer+" "+brand).toLowerCase(Locale.ROOT);
  if(id.contains("vivo")||id.contains("iqoo"))
   return (labeled?"vivo / iQOO · ":"")+"核对 AutoCheckIn 的后台弹出界面和自启动，以及得力e+ 的关联启动。";
  if(id.contains("oppo")||id.contains("realme")||id.contains("oneplus"))
   return (labeled?"OPPO / realme / 一加 · ":"")+"检查应用启动管理中的自启动，允许后台活动。";
  if(id.contains("xiaomi")||id.contains("redmi")||id.contains("poco"))
   return (labeled?"小米 / Redmi / POCO · ":"")+"核对自启动和后台弹出界面。";
  if(id.contains("huawei")||id.contains("honor"))
   return (labeled?"华为 / 荣耀 · ":"")+"在应用启动管理中核对手动管理、自启动和后台活动。若得力e+无法打开，再核对它的关联启动设置。";
  if(id.contains("samsung"))
   return (labeled?"三星 · ":"")+"检查应用是否受后台运行限制。";
  return "在应用信息中检查自启动、后台活动和后台弹出界面。";
 }
 static String timeout(String manufacturer,String brand){return timeout(manufacturer,brand,true);}
 static String timeout(String manufacturer,String brand,boolean targetSeen){
  if(targetSeen)return "得力e+ 未稳定进入前台。已看到窗口，但未连续确认三次。请查看前台耗时和无障碍连接记录。";
  return "得力e+ 未稳定进入前台。观察期间没有出现得力e+窗口。请核对无障碍连接和后台启动设置。"+forDevice(manufacturer,brand);
 }
}
