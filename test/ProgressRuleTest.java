package com.autocheck.app;
public class ProgressRuleTest {
 public static void main(String[] args){
  assert ProgressRule.DEFAULT_STYLE==1;
  int last=0;
  for(String phase:new String[]{"准备","亮屏与解锁","内置模拟定位","得力e+定位确认","提交与结果确认"}){
   int value=ProgressRule.stage(phase);
   assert value>last&&value<100;
   last=value;
  }
  assert ProgressRule.elapsed(-1,30000)==0;
  assert ProgressRule.elapsed(15000,30000)==50;
  assert ProgressRule.elapsed(30001,30000)==100;
  assert ProgressRule.color(5)!=ProgressRule.color(40);
  assert ProgressRule.color(65)!=ProgressRule.color(85);
 }
}
