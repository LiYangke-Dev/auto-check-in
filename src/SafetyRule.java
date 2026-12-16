package com.autocheck.app;
final class SafetyRule {
 static final String OTHER_CREDENTIAL="(?i).*(?:\\bSIM\\b|SIM卡|SIM 卡|PUK|紧急拨号盘|紧急拨号键盘|Emergency dialer|输入字母密码).*";
 static final String OUTSIDE="(?s).*(?:不在打卡位置内|不在打卡范围|超出打卡范围).*";
 static final String LOCATING="(?s).*(?:正在获取当前位置|定位中|正在定位|正在获取位置).*";
 static final class RangeWait {
  private final long start;
  private long firstOutside=-1;
  private int samples;
  RangeWait(long start){this.start=start;}
  boolean expired(long now){return now-start>=18000;}
  boolean outside(long now,boolean outside,boolean locating){
   if(!outside||locating){firstOutside=-1;samples=0;return false;}
   if(firstOutside<0)firstOutside=now;
   return ++samples>=3&&now-firstOutside>=4000;
  }
 }
 static final String LOGIN=".*(?:账号已过期|登录已失效|账号已失效|重新登录|请先登录|登录过期|登录已过期|账号登录|密码登录|验证码登录|登录失效).*|登录|登 录";
 static final String DIALOG=".*(?:发现新版本|立即更新|立即升级|权限申请|请求权限|允许访问|需要权限|开启定位权限|版本更新|暂不更新).*|允许|不允许|仅在使用中允许";
 private static final String COUNT="[（(]?\\s*[0-9]{1,2}\\s*(?:s|秒)?\\s*[）)]?";
 static final String SPLASH="(?i)\\s*(?:(?:跳过(?:广告)?|skip(?: ad)?)\\s*(?:[|·]?\\s*"+COUNT+")?"
   +"|"+COUNT+"\\s*(?:[|·]?\\s*(?:跳过(?:广告)?|skip(?: ad)?)|后自动关闭(?:广告)?)|广告\\s*"+COUNT+")\\s*";
 static final String LAUNCH="正在启动.*|正在加载.*|加载中.*|得力e\\+|跳过.*|(?i:skip.*)";
 static final String REPEAT_BUTTON="(?:重新打卡|再次打卡|更新打卡|再打一次卡)";
 static boolean canLeaveReceipt(int mode,boolean verifying,boolean sent,boolean alreadyReturned){
  return (mode==0||mode==6)&&!verifying&&!sent&&!alreadyReturned;
 }
 static boolean newReceipt(String before,String after){
  if(after==null||!after.matches("(?:[01]?[0-9]|2[0-3]):[0-5][0-9]:[0-5][0-9]"))return false;
  if(before==null)return true;
  return !(before.length()==7?"0"+before:before).equals(after.length()==7?"0"+after:after);
 }
 // Compare the displayed clock with the request window. Legacy tickets lack sentAt.
 static boolean receiptInWindow(long sentAt,long now,String stamp){
  if(!newReceipt(null,stamp))return false;
  if(sentAt==0)return true;
  if(sentAt>now)return false;
  java.util.Calendar time=java.util.Calendar.getInstance();
  time.setTimeInMillis(now);
  String[] fields=stamp.split(":");
  time.set(java.util.Calendar.HOUR_OF_DAY,Integer.parseInt(fields[0]));
  time.set(java.util.Calendar.MINUTE,Integer.parseInt(fields[1]));
  time.set(java.util.Calendar.SECOND,Integer.parseInt(fields[2]));
  time.set(java.util.Calendar.MILLISECOND,0);
  if(time.getTimeInMillis()>now)time.add(java.util.Calendar.DATE,-1);
  return time.getTimeInMillis()>=sentAt-sentAt%1000;
 }
 static final String WORKBENCH="(?s).*(?:今日考勤|正在获取当前位置).*";
 static final long PAGE_WAIT=10000,SLOW_PAGE_WAIT=25000;
 static final int SWIPE_FIRST_SETTLE=6,SWIPE_BACKUP_SETTLE=14;
 static long waitMs(boolean startup,boolean workbench){return startup||workbench?SLOW_PAGE_WAIT:PAGE_WAIT;}
 static int swipeSettle(int attempt){return attempt==0?SWIPE_FIRST_SETTLE:SWIPE_BACKUP_SETTLE;}
 static boolean permissionWindow(String pkg){
  return "com.android.permissioncontroller".equals(pkg)||"com.google.android.permissioncontroller".equals(pkg)
   ||"com.android.packageinstaller".equals(pkg)||"com.google.android.packageinstaller".equals(pkg);
 }
 static boolean ready(boolean location,boolean inRange,boolean button,boolean blocked,boolean success){
  return (location||inRange)&&button&&!blocked&&!success;
 }
 static String conflict(boolean secure,String mode){
  if("manual".equals(mode))return "";
  if(secure&&"swipe".equals(mode))return "系统有安全锁，滑动方式不匹配";
  if(!secure&&!"swipe".equals(mode))return "系统未启用密码锁，请核对解锁方式";
  return "";
 }
 static boolean canSlide(boolean showing,boolean secure,boolean locked,boolean lit,boolean systemUi){
  return showing&&!secure&&!locked&&lit&&systemUi;
 }
 static boolean fresh(long now,long at){return at>0&&now>=at&&now-at<24*3600000L;}
 static boolean retry(boolean startup,int attempts){return startup&&attempts==0;}
}
