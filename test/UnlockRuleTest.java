package com.autocheck.app;
public class UnlockRuleTest {
 static void equal(String a,String b){if(!a.equals(b))throw new AssertionError();}
 static void invalid(String a){try{UnlockRule.pattern(a);}catch(IllegalArgumentException expected){return;}throw new AssertionError();}
 public static void main(String[] args){
  equal(UnlockRule.pattern("1236"),"1236");
  equal(UnlockRule.pattern("1397"),"1236987");
  equal(UnlockRule.pattern("1596"),"1596");
  invalid("1123");invalid("123");invalid("1230");invalid("1324");
  if(UnlockRule.grid("")!=null)throw new AssertionError();
  if(UnlockRule.grid("20,50,80,80")[2]!=80)throw new AssertionError();
  for(String s:new String[]{"NaN,50,80,80","80,50,20,80","0,0,100,100","20,50,80","20,50,21,51"}){
   try{UnlockRule.grid(s);}catch(IllegalArgumentException expected){continue;}throw new AssertionError();
  }
  System.out.println("UnlockRuleTest passed");
 }
}