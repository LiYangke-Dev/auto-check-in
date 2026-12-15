package com.autocheck.app;

// Pure rules for waiting on an app to reach the foreground. Only fixed category labels leave
// this class; real package names from the device are never written to the log or report.
final class LaunchRule {
 enum Seen { TARGET, HOME, SYSTEM_UI, PERMISSION, OTHER, NONE }
 static String processHint(boolean cached,boolean background,boolean visible,long now,long lastWindow){
  if(cached)return "检测到缓存进程";
  if(background)return "检测到后台进程";
  if(visible)return "检测到进程，可能仍可见";
  if(lastWindow>=0&&now>=lastWindow&&now-lastWindow<60000)return "近 1 分钟见过窗口，后台状态未知";
  return "系统未提供状态，无法确认";
 }
 static final long WAIT_MS=24000;
 static final class Wait {
  final long start;
  long deadline,lastHit;
  int hits;
  boolean seen;
  Wait(long now){start=now;deadline=now+WAIT_MS;}
  boolean expired(long now){return now>=deadline;}
  void recovered(long delay){
   hits=0;
   deadline+=Math.min(8000,Math.max(0,delay));
  }
  boolean sample(boolean visible,long now){
   if(expired(now))return false;
   if(!visible){hits=0;return false;}
   seen=true;
   // Long gaps cannot establish continuous visibility.
   if(hits>0&&now-lastHit>2000)hits=0;
   if(hits==0)deadline=Math.max(deadline,Math.min(start+30000,now+2000));
   lastHit=now;
   return ++hits>=3;
  }
 }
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
