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
   return (labeled?"vivo / iQOO · ":"")+"在 AutoCheckIn 的应用信息中打开「权限 → 单项权限设置」，确保「后台弹出界面」和「自启动」开启，并把电池「后台耗电管理」设为「允许后台高耗电」（保持「智能控制后台耗电」时，锁屏或试运行/定时任务闹钟触发后可能被系统强制停止）；另外在得力e+ 的应用信息中打开「权限 → 单项权限设置」，开启「关联启动」（不便开启时，可先手动打开一次得力e+ 再试），否则得力e+ 无进程/任务时（例如重启后首次或得力e+ 被结束时）从后台打开得力e+ 会被系统拦截。";
  if(id.contains("oppo")||id.contains("realme")||id.contains("oneplus"))
   return (labeled?"OPPO / realme / 一加 · ":"")+"检查应用启动管理中的自启动，允许后台活动，并在耗电管理中核对后台限制。";
  if(id.contains("xiaomi")||id.contains("redmi")||id.contains("poco"))
   return (labeled?"小米 / Redmi / POCO · ":"")+"核对自启动、后台弹出界面，并在省电策略中选择无限制。";
  if(id.contains("huawei")||id.contains("honor"))
   return (labeled?"华为 / 荣耀 · ":"")+"查看应用启动管理，选择手动管理，允许自启动和后台活动。";
  if(id.contains("samsung"))
   return (labeled?"三星 · ":"")+"在电池设置中检查后台使用限制，将应用从深度休眠列表移除，按需加入从不休眠应用。";
  return "在应用信息中检查自启动、后台活动和后台弹出界面，再到电池设置核对耗电限制。";
 }
 static String timeout(String manufacturer,String brand){return timeout(manufacturer,brand,true);}
 static String timeout(String manufacturer,String brand,boolean targetSeen){
  String head=targetSeen
   ?"得力e+ 未稳定进入前台。请检查网络及 AutoCheckIn 的后台权限。"
   :"得力e+ 未稳定进入前台：启动请求后没有出现得力e+窗口，更像是被系统的后台启动限制拦截（网络通常不是原因）。";
  return head+forDevice(manufacturer,brand);
 }
}
