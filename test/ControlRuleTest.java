package com.autocheck.app;
import java.util.regex.Pattern;
public class ControlRuleTest {
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args){
  check(ControlRule.label("打卡，按钮").equals("打卡，按钮"));
  Pattern punch=Pattern.compile("(?:上班|下班)?打卡(?:\\s*[0-9]{1,2}:[0-9]{2}(?::[0-9]{2})?)?");
  check(ControlRule.score(punch,"上班打卡12:03:04",null,null)==300);
  check(ControlRule.score(punch,"", "下班打卡 18:03",null)==200);
  check(ControlRule.score(punch,"",null,"打卡")==100);
  check(ControlRule.score(punch,"打卡记录",null,null)==0);
  check(ControlRule.score(Pattern.compile("6"),"16",null,null)==0);
  check(ControlRule.score(Pattern.compile("6")," ","6","")==200);
  check(ControlRule.score(Pattern.compile("6"),"\u200b6\u00a0",null,null)==300);
  check(ControlRule.id("btn_check_in","example:id/btn_check_in"));
  check(!ControlRule.id("btn_check_in","example:id/not_btn_check_in"));
  check(!ControlRule.id("one:id/btn","two:id/btn"));
  check(ControlRule.point("")==null);
  for(int w:new int[]{587,720,1080,1440}){
   int h=w*2+193;
   for(int x=10;x<w-10;x+=17){
    float[] p=ControlRule.point(ControlRule.center(x-8,h-100,x+8,h-20,w,h));
    check(Math.round(p[0]*w/100)==x&&Math.round(p[1]*h/100)==h-60);
   }
   check(ControlRule.center(-1,0,40,90,w,h)==null);
   check(ControlRule.center(0,0,w,h,w,h)==null);
   check(ControlRule.center(0,0,0,0,w,h)==null);
   check(ControlRule.center(0,0,100,100,h,w)==null);
  }
  check(ControlRule.point("25，75")[1]==75);
  for(String value:new String[]{"NaN,50","Infinity,50","0,10","100,50","20","20,30,40"}){
   try{ControlRule.point(value);}catch(IllegalArgumentException expected){continue;}throw new AssertionError(value);
  }
  System.out.println("ControlRule matching, ID boundaries and coordinate validation passed");
 }
}
