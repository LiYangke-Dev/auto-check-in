package com.autocheck.app;
import java.util.regex.*;
final class Diagnosis {
 static final String DISCONNECTED="无障碍已开启但未连接";
 static final String DISABLED="无障碍开关已关闭";
 static String accessIssue(boolean selected,boolean connected){
  if(!selected)return DISABLED+"，请在系统无障碍设置中开启 AutoCheckIn。";
  if(connected)return "";
  return DISCONNECTED+"。若持续未连接，请在系统无障碍设置中关闭再开启 AutoCheckIn，返回确认显示“已连接”。";
 }
 static final String[] EVENTS={"服务连接","服务重建","系统解绑","实例销毁","系统中断","开关关闭","等待恢复","恢复原服务","切换新服务","恢复超时","恢复核对通过","停止恢复","开关已开启","上轮在准备阶段中断","上轮在亮屏与解锁阶段中断","上轮在得力e+定位确认阶段中断","上轮在提交与结果确认阶段中断","上轮在进度测试阶段中断","控件兼容设置未生效","上轮在内置模拟定位阶段中断","收到开机完成广播","服务连接后已核对计划","收到主闹钟广播","收到备用检查广播","收到系统补检任务","系统补检未能登记","发现无障碍连接中断","上次服务进程异常退出，推测连接中断","无障碍连接已恢复","提前连接检查未能登记"};
 static final String[] STAGES={"准备","亮屏与解锁","得力e+定位确认","提交与结果确认","进度测试","内置模拟定位"};
 static int stage(String text){
  for(int i=0;i<STAGES.length;i++)if(STAGES[i].equals(text))return i;
  return 0;
 }
 static int stageEvent(int phase){
  if(phase<0)return -1;
  if(phase<5)return 13+phase;
  return phase==5?19:-1;
 }
 static final String[] PAGES={"得力e+前台","启动页","定位页","我的位置","打卡控件","定位就绪"};
 static String page(String name,String state,long elapsed){
  for(String key:PAGES)if(key.equals(name)){
   if(!state.equals("已识别")&&!state.equals("超时")&&!state.equals("中断"))return "";
   return "页面检查 · "+key+" · "+state+" · "+Math.min(9999999,Math.max(0,elapsed))+" ms";
  }
  return "";
 }
 static String safePage(String text){
  String[] fields=text.split(" · ",-1);
  if(fields.length!=4||!fields[0].equals("页面检查")||!fields[3].matches("[0-9]{1,7} ms"))return "";
  return page(fields[1],fields[2],Long.parseLong(fields[3].split(" ")[0]));
 }
 static final String[] STEPS={"屏幕已熄灭","目标窗口暂时不可读","工作台 · 已在打卡页面","未找到打卡控件","打卡控件未启用","打卡控件不可点击","打卡控件无法确认","页面仍需重新定位","位置标志未出现","已就绪，等待连续确认","仍在获取位置",DISCONNECTED,DISABLED,"尝试备用上滑","已确认滑动解锁","滑动后仍在锁屏","未确认无密码系统锁屏","超出打卡范围","定位或打卡页面未稳定就绪","登录失效","更新或权限弹窗","未知或超时页面","模拟定位中断","未安装得力e+","执行结果通知","请解除后台限制","电池优化豁免","精确位置","核验得力e+登录","亮屏与解锁","已启动内置模拟定位","已停止内置模拟定位","停止内置模拟定位失败","内置模拟定位","请先选择目标位置","模拟位置信息应用","系统定位服务","得力e+定位确认","提交与结果确认","已请求打开 得力e+","已确认 得力e+ 进入前台","已进入定位页","已在打卡页面","已确认定位页面与打卡控件持续就绪","服务已断开","未稳定进入前台","等待恢复","恢复原服务","切换新服务","恢复超时","恢复核对通过","未确认亮屏","屏幕已亮","手动停止","流程完成","已到重试截止时间","重新锁定","前台应用已变化","未找到打卡按钮","未看到成功页","系统已接受请求","未识别系统数字键盘","前台观察 · 未出现得力e+窗口，前台为桌面","前台观察 · 未出现得力e+窗口，前台为系统界面","前台观察 · 未出现得力e+窗口，前台为其他应用","前台观察 · 未出现得力e+窗口，无前台窗口","前台观察 · 得力e+ 窗口已出现但未稳定","重新请求打开 得力e+"};
 static final Pattern DATE=Pattern.compile("[0-9]{2}/[0-9]{2} [0-9]{2}:[0-9]{2}:[0-9]{2}");
 static final Pattern LINE=Pattern.compile("^[0-9:]{8}  \\+([0-9]{1,7}) ms  (.*)$");
 static String date(String s){return DATE.matcher(s).matches()?s:"时间未知";}
 static String reason(String detail){
  if(detail==null)return "";
  int i=detail.lastIndexOf("原因 · ");
  if(i>=0){
   int end=detail.indexOf('\n',i+5);
   String r=detail.substring(i+5,end<0?detail.length():end).trim();
   if(!r.isEmpty())return r;
  }
  String s=detail.trim();
  int j=s.lastIndexOf('\n');
  return j<0?s:s.substring(j+1).trim();
 }
 static String event(int n){return n>=0&&n<EVENTS.length?EVENTS[n]:"未知事件";}
 private static final Pattern TIMING=Pattern.compile("前台耗时 · (启动请求|轮询间隔|活动窗口|备用窗口|系统检查|启动重试) · [0-9]{1,7} ms");
 static String summary(String body){
  StringBuilder out=new StringBuilder();
  for(String line:body.split("\n")){
   Matcher m=LINE.matcher(line);
   boolean timed=m.matches();
   String s=timed?m.group(2):line;
   String info=timed&&s.startsWith("页面检查")?safePage(s):"";
   if(timed&&TIMING.matcher(s).matches())info=s;
   if(timed&&(s.equals("等待锁屏首页控件")||s.equals("锁屏上滑手势完成")||s.equals("锁屏换侧上滑完成")||s.equals("已确认图案页")||s.equals("未找到安全上滑位置，已停止")||s.equals("普通唤醒未亮屏，尝试亮屏页")||s.equals("亮屏页未生效，尝试全屏通知")||s.equals("锁屏状态未稳定")||s.equals("等待图案控件超时")))info=s;
   if(!info.isEmpty())out.append("  ").append(info).append('\n');
   else for(String key:STEPS)if(s.contains(key)){
    out.append(timed?"  +"+Integer.parseInt(m.group(1))+"ms ":"  ").append(key).append('\n');break;
   }
   if(out.length()>1600)break;
  }
  return out.length()==0?"  无匹配的诊断步骤\n":out.toString();
 }
 enum Resume { STOP, PAGE, RECEIPT }
 static Resume resume(boolean inPage,boolean sent,boolean cancelled,boolean attempted,boolean enabled){
  if(cancelled||attempted||!enabled)return Resume.STOP;
  return sent?Resume.RECEIPT:inPage?Resume.PAGE:Resume.STOP;
 }
}
