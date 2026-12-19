package com.autocheck.app;

final class ProtectionRule {
 static final long LEAD=5*60000L;
 static long checkAt(long now,long next){
  return next==Long.MAX_VALUE||next<=now+LEAD?Long.MAX_VALUE:next-LEAD;
 }
 static boolean current(long now,long expected,long next,boolean enabled){
  return enabled&&expected>0&&expected==next&&now<next&&next-now<=LEAD;
 }
 static final long RECOVERY_WINDOW_MS=10000L;
 static long recoveryDelay(long now,long due){
  return Math.max(0,due-now);
 }
 static boolean sameRecovery(long scheduledDue,long window,long due){
  return scheduledDue==due&&window==RECOVERY_WINDOW_MS;
 }
 static boolean recoverable(long now,long expected,long next,long end,boolean enabled){
  return enabled&&expected>0&&expected==next&&Plan.inside(now,next,end);
 }
 enum Decision { CLEAR, WAIT, ALERT, STOP }
 static <T> Decision decide(int count,T last,T current){
  if(current==null)return Decision.CLEAR;
  if(count>=3&&last==current)return Decision.ALERT;
  return count<4?Decision.WAIT:Decision.STOP;
 }
 static boolean verifiedBefore(long now,long last){return last>0&&last<=now;}
 static String advice(String title,String detail){
  String reason=Diagnosis.reason(detail);
  if(detail.contains("已发出过提交")||detail.contains("系统已接受请求")||detail.contains("已请求提交")
    ||detail.contains("仅核对成功页面")||title.contains("等待核对")||detail.contains("请求点击打卡控件"))
   return "先核对得力e+ 的实际记录，结果不明时不要重复提交。";
  if(title.contains("错过时段"))return "已过截止时间。请查看连接记录，检查精确闹钟和后台限制。";
  if(title.contains("无障碍")||reason.contains("无障碍")||reason.contains("服务已断开"))
   return "系统会尝试恢复连接。若仍未连接，请在无障碍设置中关闭再开启本服务。";
  if(reason.contains("登录"))return "请先确认得力e+ 当前账号并登录，再核验登录。";
  if(reason.contains("未确认亮屏"))return "先单独测试亮屏，核对后台弹出权限和亮屏兼容方式。";
  if(reason.contains("上滑")||reason.contains("图案页"))return "用「检测图案锁屏页」检查上滑和控件识别。检测不会输入图案。";
  if(reason.matches(".*(亮屏|图案|锁屏|解锁|数字键盘).*"))return "先在设备与流程测试中单独检查亮屏和锁屏识别，勿反复尝试密码。";
  if(reason.matches(".*(定位|位置|范围).*"))return "检查系统定位和目标位置，再用「仅测试定位」观察。";
  if(reason.contains("前台"))return "检查后台启动权限和得力e+ 弹窗，再做不提交试运行。";
  if(reason.contains("网络"))return "请检查网络连接。";
  return "请先核对本次记录，再查看当前运行条件。";
 }
}
