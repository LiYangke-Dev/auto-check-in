package com.autocheck.app;
final class TimelineRule {
 enum Result { NONE, SUCCESS, FAILED, VERIFY, WAIT, STOPPED }
 static final java.util.regex.Pattern SCHEDULE=java.util.regex.Pattern.compile("[0-9]{2}/[0-9]{2} [0-9]{2}:[0-9]{2} · .+");
 static boolean scheduled(String name){return SCHEDULE.matcher(name).matches()&&!name.endsWith("已合并");}
 static boolean include(int filter,String title,boolean ok){
  switch(filter){
   case 1:return scheduled(title)||title.startsWith("手动运行 ·")||title.startsWith("倒计时 ·");
   case 2:return title.contains("试运行")||title.contains("测试")||title.contains("自检")||title.contains("检测");
   case 3:return !ok;
   default:return true;
  }
 }
 static Result result(String name,String detail,boolean ok){
  if(!scheduled(name))return Result.NONE;
  if(ok&&name.endsWith(" · 完成"))return Result.SUCCESS;
  if(name.endsWith("等待核对")||detail.contains("已发出过提交请求")||detail.contains("请求点击打卡控件")||detail.contains("仅核对成功页面"))return Result.VERIFY;
  if(name.endsWith("已停止"))return Result.STOPPED;
  if(name.endsWith("错过时段")||name.endsWith("到期未确认成功")||name.endsWith("未执行")||name.endsWith("无法开始重试"))return Result.FAILED;
  return Result.WAIT;
 }
 static String label(Result r){
  switch(r){
   case SUCCESS:return "已完成";
   case VERIFY:return "待核对";
   case FAILED:return "未完成";
   case STOPPED:return "已停止";
   case WAIT:return "等待中";
   default:return "暂无记录";
  }
 }
 static String remaining(long now,long time){
  if(time<=now)return "已到计划时间";
  long minutes=(time-now+59999)/60000;
  if(minutes<60)return "距执行 "+minutes+" 分钟";
  long hours=minutes/60;
  return "距执行 "+(hours>=24?hours/24+" 天 ":"")+hours%24+" 小时"+(minutes%60==0?"":" "+minutes%60+" 分");
 }
 // Newest first. The same scheduled minute may have many intermediate retry records.
 static final class Week {
  final String[] dates=new String[7];
  final Result[] daily=new Result[7];
  final java.util.Set<String> settled=new java.util.HashSet<>();
  int success,failed,verify;
  Result today=Result.NONE;
  String todayTime="";
  Week(long now){
   java.util.Calendar date=java.util.Calendar.getInstance();date.setTimeInMillis(now);
   java.text.SimpleDateFormat format=new java.text.SimpleDateFormat("MM/dd",java.util.Locale.CHINA);
   for(int i=6;i>=0;i--){dates[i]=format.format(date.getTime());daily[i]=Result.NONE;date.add(java.util.Calendar.DATE,-1);}
  }
  void add(String name,String detail,boolean ok){
   Result r=result(name,detail,ok);
   if(r==Result.NONE)return;
   String key=name.substring(0,11);
   for(int i=6;i>=0;i--)if(key.startsWith(dates[i])){
    if(i==6&&today==Result.NONE){today=r;todayTime=key.substring(6);}
    if(r==Result.STOPPED||r==Result.WAIT||!settled.add(key))return;
    if(r==Result.SUCCESS)success++;else if(r==Result.FAILED)failed++;else verify++;
    if(daily[i]==Result.NONE||r==Result.FAILED||r==Result.VERIFY&&daily[i]!=Result.FAILED)daily[i]=r;
    return;
   }
  }
  String rate(){
   if(success+failed==0)return "—";
   return String.format(java.util.Locale.CHINA,"%.1f%%",100.0*success/(success+failed)).replace(".0%","%");
  }
 }
 static String day(String stamp,String today,String yesterday){
  if(stamp.length()!=14)return "日期未知";
  String day=stamp.substring(0,5);
  if(today.equals(day))return "今天";
  if(yesterday.equals(day))return "昨天";
  return day;
 }
}
