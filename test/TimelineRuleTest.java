package com.autocheck.app;
import static com.autocheck.app.TimelineRule.*;
public class TimelineRuleTest {
 public static void main(String[] args){
  assert include(0,true)&&include(0,false);
  assert include(1,true)&&!include(1,false);
  assert !include(2,true)&&include(2,false);
  assert day("01/01 00:00:00","01/01","12/31").equals("今天");
  assert day("12/31 23:59:59","01/01","12/31").equals("昨天");
  assert day("10/05 23:59:59","01/01","12/31").equals("10/05");
  assert day("时间未知","01/01","12/31").equals("日期未知");
 }
}
