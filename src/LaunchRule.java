package com.autocheck.app;

// Pure rules for waiting on an app to reach the foreground. Only fixed category labels leave
// this class; real package names from the device are never written to the log or report.
final class LaunchRule {
 enum Seen { TARGET, HOME, SYSTEM_UI, PERMISSION, OTHER, NONE }
 static final long WAIT_MS=24000;
 static final long[] RETRY_AT={6000,13000};
 static final long MIN_RETRY_GAP_MS=6000;
 static Seen classify(String front,String target,String home){
  if(front==null||front.isEmpty())return Seen.NONE;
  if(front.equals(target))return Seen.TARGET;
  if(home!=null&&!home.isEmpty()&&front.equals(home))return Seen.HOME;
  if("com.android.systemui".equals(front))return Seen.SYSTEM_UI;
  if(SafetyRule.permissionWindow(front))return Seen.PERMISSION;
  return Seen.OTHER;
 }
 static String label(Seen seen){
  switch(seen){
   case HOME:return "桌面";
   case SYSTEM_UI:return "系统界面";
   case PERMISSION:return "权限窗口";
   case OTHER:return "其他应用";
   case TARGET:return "得力e+";
   default:return "无前台窗口";
  }
 }
 // Retries are scheduled at 6s and 13s. If the first attempt is delayed past 13s, the second
 // one still waits MIN_RETRY_GAP_MS after the first instead of firing back to back.
 static boolean retry(long elapsed,long lastRetryElapsed,int retries,boolean targetSeen,boolean permissionWindow,boolean interactiveUnlocked){
  return interactiveUnlocked&&!targetSeen&&!permissionWindow&&retries<RETRY_AT.length
   &&elapsed>=RETRY_AT[retries]&&(retries==0||elapsed-lastRetryElapsed>=MIN_RETRY_GAP_MS);
 }
}
