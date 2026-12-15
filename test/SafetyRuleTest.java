package com.autocheck.app;
public class SafetyRuleTest {
 public static void main(String[] args){
  for(String msg:new String[]{"您登录的账号已失效，请重新登录","请先登录","登录过期","验证码登录"})assert msg.matches(SafetyRule.LOGIN);
  for(String msg:new String[]{"权限申请","立即更新","发现新版本","允许"})assert msg.matches(SafetyRule.DIALOG);
  for(String msg:new String[]{"未知页面","登录","允许","重新定位","打卡成功"})assert !msg.matches(SafetyRule.LAUNCH);
  for(String s:new String[]{"5s 跳过","跳过 5 秒","广告 5s","5秒后自动关闭","跳过(4s)","SKIP AD","跳过广告"})assert s.matches(SafetyRule.SPLASH):s;
  for(String s:new String[]{"5","跳过下一次","广告设置","打卡倒计时5秒","重新定位","正在获取位置"})assert !s.matches(SafetyRule.SPLASH):s;
  assert "请输入 SIM 卡 PIN 码".matches(SafetyRule.OTHER_CREDENTIAL);
  assert "Enter PUK".matches(SafetyRule.OTHER_CREDENTIAL);
  assert !"输入锁屏密码".matches(SafetyRule.OTHER_CREDENTIAL);
  assert SafetyRule.permissionWindow("com.android.permissioncontroller");
  assert !SafetyRule.permissionWindow("com.delicloud.app.smartoffice");
  for(int i=0;i<32;i++){
   assert SafetyRule.canSlide((i&1)!=0,(i&2)!=0,(i&4)!=0,(i&8)!=0,(i&16)!=0)==(i==25);
   boolean allowed=SafetyRule.ready((i&1)!=0,(i&2)!=0,(i&4)!=0,(i&8)!=0,(i&16)!=0);
   assert allowed==(i==5||i==6||i==7);
  }
  assert SafetyRule.retry(true,0)&&!SafetyRule.retry(false,0)&&!SafetyRule.retry(true,1);
  assert "今日考勤".matches(SafetyRule.WORKBENCH)&&"正在获取当前位置".matches(SafetyRule.WORKBENCH);
  assert !"我的位置".matches(SafetyRule.WORKBENCH)&&!"我的考勤记录".matches(SafetyRule.WORKBENCH)&&!"重新定位".matches(SafetyRule.WORKBENCH);
  for(int i=0;i<4;i++){
   boolean startup=(i&1)!=0,workbench=(i&2)!=0;
   assert SafetyRule.waitMs(startup,workbench)==(startup||workbench?SafetyRule.SLOW_PAGE_WAIT:SafetyRule.PAGE_WAIT);
  }
  assert SafetyRule.PAGE_WAIT==10000&&SafetyRule.SLOW_PAGE_WAIT==25000;
  assert SafetyRule.swipeSettle(0)==6&&SafetyRule.swipeSettle(1)==14;
  assert !SafetyRule.fresh(100,0)&&!SafetyRule.fresh(1,2)&&SafetyRule.fresh(2,1)&&!SafetyRule.fresh(86400001,1);
  assert !SafetyRule.conflict(true,"swipe").isEmpty();
  assert !SafetyRule.conflict(false,"pin").isEmpty();
  assert SafetyRule.conflict(false,"swipe").isEmpty();
 }
}
