package com.autocheck.app;
public class ObservationRuleTest {
 public static void main(String[] args){
  assert ObservationRule.remaining(0)==30000;
  assert ObservationRule.remaining(29999)==1;
  assert ObservationRule.remaining(30000)==0;
  assert ObservationRule.remaining(30050)==0;
  assert ObservationRule.OPEN_LIMIT<ObservationRule.LIMIT;
  assert ObservationRule.control(true,true,true).equals("按钮本身可点击");
  assert ObservationRule.control(true,false,true).equals("父控件可点击");
  assert ObservationRule.control(false,true,true).equals("按钮未启用");
  assert ObservationRule.control(true,false,false).equals("未找到可点击控件");
  assert ObservationRule.state(false,false,true,false,false).equals("显示重新定位");
  assert ObservationRule.state(false,true,false,false,false).equals("范围内，未识别打卡控件");
  assert ObservationRule.state(true,true,false,false,false).equals("地图定位页");
  assert ObservationRule.state(true,false,true,true,true).equals("正在获取位置");
  assert ObservationRule.state(false,false,true,true,false).equals("超出打卡范围");
 }
}
