package com.autocheck.app;
final class TimelineRule {
 static boolean include(int filter,boolean ok){
  return filter==0||filter==(ok?1:2);
 }
 static String day(String stamp,String today,String yesterday){
  if(stamp.length()!=14)return "日期未知";
  String day=stamp.substring(0,5);
  if(today.equals(day))return "今天";
  if(yesterday.equals(day))return "昨天";
  return day;
 }
}
