package com.autocheck.app;

// Stage milestones, not estimates of time to completion.
final class ProgressRule {
 static final int DEFAULT_STYLE=1;
 static int stage(String stage){
  switch(stage){
   case "进度测试":return 0;
   case "亮屏与解锁":return 20;
   case "内置模拟定位":return 40;
   case "得力e+定位确认":return 65;
   case "提交与结果确认":return 85;
   default:return 5;
  }
 }
 static int color(int value){
  return value<30?0xff408cff:value<60?0xff9973ff:value<85?0xff00b6c8:0xff16b981;
 }
 static int elapsed(long ms,long duration){
  if(duration<=0||ms<=0)return 0;
  return ms>=duration?100:(int)(ms*100/duration);
 }
}
