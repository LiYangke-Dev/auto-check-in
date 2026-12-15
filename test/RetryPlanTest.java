package com.autocheck.app;
import static com.autocheck.app.RetryPlan.*;
class RetryPlanTest {
 static void expect(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args){
  java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("UTC"));
  for(int i=0;i<16;i++){
   boolean enabled=(i&1)!=0,early=(i&2)!=0,played=(i&4)!=0,end=(i&8)!=0;
   boolean expected=i==3||i==9||i==11;
   expect(ring(enabled,early,played,end)==expected);
  }
  for(int seconds:new int[]{10,30,60,120}){expect(length(seconds,30)==seconds);expect(length(0,seconds)==seconds);}
  expect(length(100000,-1)==30);
  long start=(6*60+45)*60000L,limit=Plan.cutoff(start,420);
  expect(limit==7*3600000L);
  expect(Plan.cutoff(1439*60000L,14)==1454*60000L);
  for(int i=0;i<15;i++){
   long t=start+i*60000;
   expect(decide(t,t,limit,false,false,false)==Action.RUN);
   expect(decide(t,t,limit,true,false,false)==Action.VERIFY);
   expect(decide(t,t,limit,false,true,false)==Action.WAIT);
   expect(decide(t,t+1,limit,false,false,false)==Action.WAIT);
   expect(next(t,limit,60)==t+60000);
  }
  expect(next(limit-1,limit,30)==limit);
  for(int i=0;i<4;i++){
   expect(decide(limit,limit,limit,i%2==1,i>1,false)==Action.EXPIRE);
   expect(decide(limit,limit,limit,i%2==1,i>1,true)==Action.END);
  }
  System.out.println("retry boundaries, pending receipt, cancellation and expiry passed");
 }
}