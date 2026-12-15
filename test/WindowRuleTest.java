package com.autocheck.app;
public class WindowRuleTest {
 public static void main(String[] args) {
  for(int t=0;t<1440;t++){
   boolean am=t>=390&&t<420;
   boolean night=t>=1380||t<90;
   if(WindowRule.includes(t,390,420)!=am||WindowRule.includes(t,1380,90)!=night||WindowRule.includes(t,450,450))throw new AssertionError("Range "+t);
   for(int mode=0;mode<=8;mode++)for(int mask=0;mask<8;mask++){
    boolean enabled=(mask&1)!=0,success=(mask&2)!=0,cancel=(mask&4)!=0;
    boolean actual=WindowRule.ring(enabled,mode,success,cancel,WindowRule.includes(t,390,420)||WindowRule.includes(t,1380,90));
    if(actual!=(mask==1&&mode==0&&(am||night)))throw new AssertionError("Decision "+t);
   }
  }
  System.out.println("1440 minute boundaries and 103680 decisions passed");
 }
}