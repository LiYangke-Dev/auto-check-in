package com.autocheck.app;
import static com.autocheck.app.TimelineRule.*;
public class TimelineRuleTest {
 public static void main(String[] args){
  String title="12/31 06:45 · 第 2 次 · 完成";
  assert include(0,title,true)&&include(1,title,true)&&include(1,"手动运行 · 完成",true);
  assert include(2,"锁屏连贯试运行 · 完成",true)&&!include(1,"锁屏连贯试运行 · 完成",true);
  assert !include(3,title,true)&&include(3,"未执行",false);
  assert remaining(0,453*60000L).equals("距执行 7 小时 33 分");
  assert remaining(60000,59999).equals("已到计划时间");
  assert remaining(5,60000).equals("距执行 1 分钟");
  assert remaining(1,86400001).equals("距执行 1 天 0 小时");
  Week week=new Week(new java.util.GregorianCalendar(2026,0,1).getTimeInMillis());
  assert week.rate().equals("—")&&week.dates[5].equals("12/31");
  week.add("01/01 08:45 · 到期未确认成功","已发出过提交请求，请核对记录。",false);
  week.add("01/01 08:45 · 第 1 次 · 等待核对","",false);
  week.add(title,"",true);
  week.add("12/31 06:45 · 第 1 次 · 等待重试","",false);
  week.add("12/31 05:15 · 错过时段","",false);
  week.add("12/31 04:15 · 已合并","",true);
  week.add("12/10 12:00 · 错过时段","",false);
  week.add("测试解锁 · 完成","",true);
  assert week.failed==1&&week.success==1&&week.verify==1&&week.rate().equals("50%");
  assert week.todayTime.equals("08:45")&&week.today==Result.VERIFY;
  assert week.daily[5]==Result.FAILED&&week.daily[6]==Result.VERIFY;
  Week empty=new Week(new java.util.GregorianCalendar(2026,0,2).getTimeInMillis());
  empty.add("01/01 06:45 · 第 2 次 · 完成","",true);
  empty.add("01/01 06:45 · 第 1 次 · 等待核对","",false);
  assert empty.today==Result.NONE&&empty.success==1&&empty.verify==0&&empty.rate().equals("100%");
  assert result("01/01 06:45 · 第 1 次 · 等待截止","请求点击打卡控件",false)==Result.VERIFY;
  assert result("01/01 06:45 · 第 1 次 · 等待截止","无障碍断开",false)==Result.WAIT;
  assert day("01/01 00:00:00","01/01","12/31").equals("今天");
  assert day("12/31 23:59:59","01/01","12/31").equals("昨天");
  assert day("10/05 23:59:59","01/01","12/31").equals("10/05");
  assert day("时间未知","01/01","12/31").equals("日期未知");
 }
}
