package com.autocheck.app;
public class UnlockRuleTest {
 static void equal(String a,String b){if(!a.equals(b))throw new AssertionError();}
 static void invalid(String a){try{UnlockRule.pattern(a);}catch(IllegalArgumentException expected){return;}throw new AssertionError();}
 public static void main(String[] args){
  UnlockRule.Routes paths=new UnlockRule.Routes(1200,2670);
  assert paths.choose(0,0)==30&&paths.choose(70,0)==70;
  paths.avoid(0,10,1200,130);
  paths.avoid(480,1880,720,2260);
  assert paths.choose(30,0)==30;
  paths.avoid(290,1950,450,2300);
  assert paths.choose(30,0)==70;
  assert paths.choose(30,30)==70&&paths.choose(70,70)==0;
  paths.avoid(600,1700,1200,2200);
  assert paths.choose(30,0)==0;
  assert new UnlockRule.Routes(2670,1200).choose(30,0)==0;
  String profile="1200x2670:0:1";
  String saved=new UnlockRule.Learned(70,2,1500).encode(profile);
  assert UnlockRule.Learned.read("",profile)==null;
  assert UnlockRule.Learned.read(saved,profile+"1")==null;
  assert UnlockRule.Learned.read(saved,"1200x2670:2:1")==null;
  assert UnlockRule.Learned.read(saved,"1080x2400:0:1")==null;
  assert UnlockRule.Learned.read(profile+"|50|2|1500",profile)==null;
  assert UnlockRule.Learned.read(profile+"|30|1|bad",profile)==null;
  UnlockRule.Learned learned=UnlockRule.Learned.read(saved,profile);
  assert learned.percent==70&&learned.style==2&&UnlockRule.retryAfter(learned)==2200;
  assert UnlockRule.retryAfter(new UnlockRule.Learned(30,1,4900))==4300;
  assert UnlockRule.retrySwipe(true,0,true,true,250);
  assert !UnlockRule.retrySwipe(true,1,true,true,250);
  assert !UnlockRule.retrySwipe(false,0,true,true,250);
  assert !UnlockRule.retrySwipe(true,0,false,true,250);
  assert !UnlockRule.retrySwipe(true,0,true,false,250);
  assert !UnlockRule.retrySwipe(true,0,true,true,850);
  assert UnlockRule.swipeX(1200)==360;
  assert UnlockRule.swipeX(720)==216;
  assert UnlockRule.swipeX(1080)==324;
  assert UnlockRule.swipeX(1440)==432;
  assert UnlockRule.swipeX(1081)==324;
  assert UnlockRule.state(true,false)==UnlockRule.LockState.UNSTABLE;
  assert UnlockRule.state(false,true)==UnlockRule.LockState.UNSTABLE;
  assert UnlockRule.state(true,true)==UnlockRule.LockState.LOCKED;
  assert UnlockRule.state(false,false)==UnlockRule.LockState.OPEN;
  UnlockRule.LockSamples samples=new UnlockRule.LockSamples();
  assert samples.sample(true,true)==UnlockRule.LockState.UNSTABLE;
  assert samples.sample(false,true)==UnlockRule.LockState.UNSTABLE;
  assert samples.sample(true,true)==UnlockRule.LockState.UNSTABLE;
  assert samples.sample(true,true)==UnlockRule.LockState.LOCKED;
  assert samples.sample(false,false)==UnlockRule.LockState.UNSTABLE;
  assert samples.sample(false,false)==UnlockRule.LockState.OPEN;
  assert UnlockRule.patternInTime(0)&&UnlockRule.patternInTime(2999);
  assert UnlockRule.patternInTime(4999)&&!UnlockRule.patternInTime(5000)&&!UnlockRule.patternInTime(60300);
  assert UnlockRule.settled(600,true,true,true);
  assert !UnlockRule.settled(599,true,true,true)&&UnlockRule.settled(3000,true,true,true);
  assert !UnlockRule.settled(5000,true,true,true);
  UnlockRule.HomeSamples home=new UnlockRule.HomeSamples();
  assert !home.sample(700,false)&&!home.sample(1100,true)&&home.sample(1260,true);
  assert !home.sample(1420,false)&&!home.sample(1580,true);
  assert !home.sample(3500,true)&&home.sample(3660,true);
  assert !home.sample(4800,true)&&!home.sample(5000,true);
  assert !home.sample(5100,true);
  assert !UnlockRule.settled(700,false,true,true)&&!UnlockRule.settled(700,true,false,true);
  assert !UnlockRule.settled(700,true,true,false);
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
