package com.autocheck.app;
final class ObservationRule {
 static final String AD="启动广告 · 等待自动结束";
 static String result(String detail){
  String marker="最后观察 · ";
  int start=detail.lastIndexOf(marker);
  if(start<0)return "已观察";
  String state=detail.substring(start+marker.length());
  if(state.startsWith("超出打卡范围"))return "范围外";
  if(state.startsWith("工作台 · 范围内")||state.startsWith("范围内"))return "范围内";
  if(state.startsWith(AD))return "广告遮挡";
  if(state.startsWith("正在获取位置"))return "获取中";
  if(state.startsWith("显示重新定位"))return "待重新定位";
  return "未确认";
 }
 static final long LIMIT=30000,OPEN_LIMIT=10000;
 static final long GAP_LIMIT=1500;
 static boolean canWait(boolean seen,long elapsed,long gap,boolean otherApp){
  if(elapsed>=LIMIT)return false;
  return seen?!otherApp&&gap<GAP_LIMIT:elapsed<OPEN_LIMIT;
 }
 static String control(boolean enabled,boolean direct,boolean parent){
  return !enabled?"按钮未启用":direct?"按钮本身可点击":parent?"父控件可点击":"未找到可点击控件";
 }
 static String state(boolean map,boolean range,boolean relocate,boolean outside,boolean locating){
  return locating?"正在获取位置":outside?"超出打卡范围":relocate?"显示重新定位":
   map?"地图定位页":range?"范围内，未识别打卡控件":"等待页面刷新";
 }
 static int remaining(long elapsed){return (int)Math.max(0,LIMIT-elapsed);}
}
