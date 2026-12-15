package com.autocheck.app;
public class LaunchRuleTest {
 public static void main(String[] args){
  assert LaunchRule.processHint(true,false,false,200,100).contains("缓存");
  assert LaunchRule.processHint(false,true,false,200,-1).contains("后台进程");
  assert LaunchRule.processHint(false,false,true,200,-1).contains("可见");
  assert LaunchRule.processHint(false,false,false,200,-1).contains("无法确认");
  assert LaunchRule.processHint(false,false,false,60000,1).contains("未知");
  assert LaunchRule.processHint(false,false,false,60001,1).contains("无法确认");
  LaunchRule.Wait w=new LaunchRule.Wait(100);
  assert !w.sample(true,280)&&!w.sample(true,460)&&w.sample(true,640);
  w=new LaunchRule.Wait(0);
  assert !w.sample(true,180)&&!w.sample(true,360);
  assert !w.sample(true,60300)&&w.expired(60300)&&w.seen;
  w=new LaunchRule.Wait(0);
  assert !w.sample(true,180)&&!w.sample(true,360)&&!w.sample(true,4000);
  assert !w.sample(true,4100);
  assert !w.sample(false,4180)&&w.seen;
  assert !w.sample(true,4360)&&!w.sample(true,4540)&&w.sample(true,4720);
  w=new LaunchRule.Wait(0);
  assert !w.sample(true,23999)&&w.deadline==25999;
  assert !w.sample(false,24100)&&!w.sample(true,25999);
  assert w.deadline==25999;
  w=new LaunchRule.Wait(0);
  assert !w.sample(true,300)&&!w.sample(true,500);
  w.recovered(60300);
  assert w.deadline==32000&&!w.sample(true,60300);
  w=new LaunchRule.Wait(0);
  assert !w.sample(true,300)&&!w.sample(true,500);
  w.recovered(500);
  assert !w.sample(true,1100)&&!w.sample(true,1300)&&w.sample(true,1500);
  String target="com.delicloud.app.smartoffice",home="com.bbk.launcher2";
  assert LaunchRule.classify(null,target,home)==LaunchRule.Seen.NONE;
  assert LaunchRule.classify("",target,home)==LaunchRule.Seen.NONE;
  assert LaunchRule.classify(target,target,home)==LaunchRule.Seen.TARGET;
  assert LaunchRule.classify(home,target,home)==LaunchRule.Seen.HOME;
  assert LaunchRule.classify("com.android.systemui",target,home)==LaunchRule.Seen.SYSTEM_UI;
  assert LaunchRule.classify("com.android.permissioncontroller",target,home)==LaunchRule.Seen.PERMISSION;
  assert LaunchRule.classify("com.android.packageinstaller",target,home)==LaunchRule.Seen.PERMISSION;
  assert LaunchRule.classify("com.other.app",target,home)==LaunchRule.Seen.OTHER;
  assert LaunchRule.classify("com.other.app",target,"")==LaunchRule.Seen.OTHER;
  assert LaunchRule.classify(home,target,"")==LaunchRule.Seen.OTHER;
  for(LaunchRule.Seen seen:LaunchRule.Seen.values()){
   String label=LaunchRule.label(seen);
   assert !label.isEmpty()&&!label.contains("com.")&&!label.contains(".");
  }
  long[] at=LaunchRule.RETRY_AT;
  assert LaunchRule.WAIT_MS==24000;
  assert at.length==2&&at[0]==6000&&at[1]==13000;
  long none=-LaunchRule.MIN_RETRY_GAP_MS*2;
  assert !LaunchRule.retry(5999,none,0,false,false,true);
  assert LaunchRule.retry(6000,none,0,false,false,true);
  assert LaunchRule.retry(13000,6000,1,false,false,true);
  assert !LaunchRule.retry(12999,6000,1,false,false,true);
  assert !LaunchRule.retry(13000,none,2,false,false,true);
  assert !LaunchRule.retry(24000,6000,2,false,false,true);
  assert !LaunchRule.retry(6000,none,0,true,false,true);
  assert !LaunchRule.retry(6000,none,0,false,true,true);
  assert !LaunchRule.retry(6000,none,0,false,false,false);
  // If the first retry is delayed to 13s, the second one waits 6s after it instead of firing back to back.
  assert LaunchRule.retry(13000,none,0,false,false,true);
  assert !LaunchRule.retry(13200,13000,1,false,false,true);
  assert !LaunchRule.retry(18999,13000,1,false,false,true);
  assert LaunchRule.retry(19000,13000,1,false,false,true);
  System.out.println("launch classification, retry windows and labels passed");
 }
}
