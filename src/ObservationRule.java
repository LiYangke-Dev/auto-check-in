package com.autocheck.app;
final class ObservationRule {
 static final long LIMIT=30000,OPEN_LIMIT=10000;
 static String control(boolean enabled,boolean direct,boolean parent){
  return !enabled?"按钮未启用":direct?"按钮本身可点击":parent?"父控件可点击":"未找到可点击控件";
 }
 static String state(boolean map,boolean range,boolean relocate,boolean outside,boolean locating){
  return locating?"正在获取位置":outside?"超出打卡范围":relocate?"显示重新定位":
   map?"地图定位页":range?"范围内，未识别打卡控件":"等待页面刷新";
 }
 static int remaining(long elapsed){return (int)Math.max(0,LIMIT-elapsed);}
}
