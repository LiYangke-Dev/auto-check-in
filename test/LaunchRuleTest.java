package com.autocheck.app;
public class LaunchRuleTest {
 public static void main(String[] args){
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
