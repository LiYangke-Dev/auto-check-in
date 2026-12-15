package com.autocheck.app;
public class WorkbenchTest {
 public static void main(String[] args){
  for(String label:new String[]{"上班打卡","下班打卡","下班\n打卡","下班打卡\n18:03:11","上班　打卡 8：09","下班打卡\u00a017:00"}){
   assert ControlRule.shift(label,null);
   assert ControlRule.shift("18:03:11",label);
  }
  for(String label:new String[]{"下班","打卡","17:01:02","打卡记录","下班打卡成功","下班打卡 25:00","上班打卡 12:63","已下班打卡","下班打卡失败","下班打卡 17:32 已打卡"})
   assert !ControlRule.shift(label,null);
  assert !ControlRule.shift(null,null);
  String circle="test:id/iv_check_in_out",title="test:id/tv_check_in";
  for(String shift:new String[]{"上班打卡","下班打卡"}){
   assert ControlRule.paired(circle,title,shift,null,true,true,true,true,true);
   for(int missing=0;missing<5;missing++)
    assert !ControlRule.paired(circle,title,shift,null,missing!=0,missing!=1,missing!=2,missing!=3,missing!=4);
  }
  assert !ControlRule.paired("test:id/iv_map_check_in_out",title,"上班打卡",null,true,true,true,true,true);
  assert !ControlRule.paired(circle,"test:id/tv_today_check_in_time","下班打卡",null,true,true,true,true,true);
  assert !ControlRule.paired(circle,title,"下班打卡成功",null,true,true,true,true,true);
  String detail=Diagnosis.summary("最近一次检查 · 打卡控件不可点击 example-private");
  assert detail.contains("打卡控件不可点击")&&!detail.contains("example-private");
 }
}
