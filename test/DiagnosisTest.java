package com.autocheck.app;
import static com.autocheck.app.Diagnosis.*;
public class DiagnosisTest {
 public static void main(String[] args){
  assert !summary("12:00:00  +1 ms  启动前 · 得力e+ · 检测到后台进程").contains("后台进程");
  String prefix="12:00:00  +1 ms  ";
  String timing="前台耗时 · 活动窗口 · 60300 ms";
  assert summary(prefix+timing).contains(timing);
  assert !summary(prefix+timing+" sensitive").contains("60300");
  assert !summary(prefix+"前台耗时 · sensitive · 12 ms").contains("sensitive");
  assert summary(prefix+"等待锁屏首页控件").contains("等待锁屏首页控件");
  assert !summary(prefix+"等待锁屏首页控件 私密内容").contains("私密内容");
  assert summary(prefix+"锁屏换侧上滑完成").contains("锁屏换侧上滑完成");
  assert summary(prefix+"已确认图案页").contains("已确认图案页");
  assert !summary(prefix+"已确认图案页 sensitive").contains("sensitive");
  assert summary(prefix+"锁屏上滑手势完成").contains("锁屏上滑手势完成");
  assert summary(prefix+"锁屏状态未稳定").contains("锁屏状态未稳定");
  assert summary(prefix+"等待图案控件超时").contains("等待图案控件超时");
  assert accessIssue(true,true).isEmpty();
  assert accessIssue(false,true).equals(accessIssue(false,false));
  assert accessIssue(false,false).startsWith(DISABLED);
  assert accessIssue(true,false).contains("关闭再开启");
  assert summary(accessIssue(true,false)+" sensitive").equals("  "+DISCONNECTED+"\n");
  assert summary(accessIssue(false,false)).equals("  "+DISABLED+"\n");
  for(int i=0;i<32;i++){
   boolean page=(i&1)>0,sent=(i&2)>0,cancel=(i&4)>0,used=(i&8)>0,on=(i&16)>0;
   Resume r=resume(page,sent,cancel,used,on);
   if(!on||used||cancel)assert r==Resume.STOP;
   else if(sent)assert r==Resume.RECEIPT;
   else assert r==(page?Resume.PAGE:Resume.STOP);
  }
  for(String page:PAGES)for(String state:new String[]{"已识别","超时","中断"}){
   String line=page(page,state,365);
   assert summary("12:00:01  +400 ms  "+line).contains(line)&&!line.isEmpty();
  }
  assert page("私人地址","已识别",1).isEmpty();
  assert page("定位页","隐私",2).isEmpty();
  assert !summary("12:00:00  +1 ms  页面检查 · 定位页 · 超时 · 22 ms 私密").contains("私密");
  assert safePage("页面检查 · 定位页 · 超时 · 2000000000 ms").isEmpty();
  assert page("定位页","超时",-10).endsWith(" 0 ms");
  for(int n=0;n<STAGES.length;n++){
   assert stage(STAGES[n])==n;
   int code=stageEvent(n);
   assert code>=0&&event(code).contains("中断");
  }
  assert stageEvent(-1)==-1&&stageEvent(99)==-1;
  assert event(18).contains("控件");
  assert event(20).contains("开机")&&event(21).contains("核对计划");
  assert event(22).contains("主闹钟")&&event(23).contains("备用检查");
  assert stageEvent(5)==19&&event(19).contains("内置模拟定位");
  String sample="12:10:12  +321 ms  阶段 · 得力e+定位确认 机密姓名 TEST_PHONE_000\n原因 · 服务已断开 密码 地址\n输入 123456\nhttps://secret";
  assert summary(sample).equals("  +321ms 得力e+定位确认\n  服务已断开\n");
  assert !summary("未知的隐私数据").contains("隐私");
  assert summary("12:00:01  +1 ms  已启动内置模拟定位 36.200000, 117.130000").equals("  +1ms 已启动内置模拟定位\n");
  assert summary("12:00:02  +1 ms  原因 · 请将 AutoCheckIn 设为模拟位置信息应用").equals("  +1ms 模拟位置信息应用\n");
  assert event(-1).equals("未知事件")&&event(1000).equals("未知事件");
  assert date("12/14 17:00:00 x").equals("时间未知");
  assert date("12/14 17:00:00").equals("12/14 17:00:00");
  String trace="12:00:00  +300 ms  前台观察 · 未出现得力e+窗口，前台为桌面\n12:00:01  +400 ms  重新请求打开 得力e+（第 1 次）\n12:00:02  +1 ms  中止阶段 · 得力e+定位确认\n原因 · 得力e+ 未稳定进入前台：启动请求后没有出现得力e+窗口";
  String s=summary(trace);
  assert s.contains("前台观察 · 未出现得力e+窗口，前台为桌面")&&s.contains("重新请求打开 得力e+")&&s.contains("未稳定进入前台");
  assert !s.contains("com.");
  for(String where:new String[]{"前台为系统界面","前台为其他应用","无前台窗口"})
   assert summary("12:00:00  +1 ms  前台观察 · 未出现得力e+窗口，"+where).contains("前台观察 · 未出现得力e+窗口，"+where);
  assert summary("12:00:00  +1 ms  前台观察 · 得力e+ 窗口已出现但未稳定在前台").contains("前台观察 · 得力e+ 窗口已出现但未稳定");
  String raw="12:00:00  +1 ms  中止阶段 · 得力e+定位确认\n原因 · SecurityException: starting Intent { cmp=com.delicloud.app.smartoffice/.ui.activity.SplashActivity }";
  assert !summary(raw).contains("com.")&&!summary(raw).contains("smartoffice");
  assert reason(raw).startsWith("SecurityException");
  assert reason("09:19:01  +1 ms  中止阶段 · 得力e+定位确认\n原因 · 得力e+ 未稳定进入前台。\n09:19:01  +21 ms  已停止内置模拟定位").equals("得力e+ 未稳定进入前台。");
  assert reason("12:00:00  +1 ms  已停止内置模拟定位").equals("12:00:00  +1 ms  已停止内置模拟定位");
  assert reason("a\nb").equals("b");
  assert reason(null).isEmpty();
  System.out.println("32 recovery decisions and diagnostic whitelist passed");
 }
}
