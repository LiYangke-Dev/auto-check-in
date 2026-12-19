package com.autocheck.app;
public class ProtectionRuleTest {
 public static void main(String[] args){
  Object access=new Object(),net=new Object();
  assert ProtectionRule.decide(1,null,access)==ProtectionRule.Decision.WAIT;
  assert ProtectionRule.decide(2,access,null)==ProtectionRule.Decision.CLEAR;
  assert ProtectionRule.decide(2,access,access)==ProtectionRule.Decision.WAIT;
  assert ProtectionRule.decide(3,access,access)==ProtectionRule.Decision.ALERT;
  assert ProtectionRule.decide(3,access,net)==ProtectionRule.Decision.WAIT;
  assert ProtectionRule.decide(4,net,access)==ProtectionRule.Decision.STOP;
  assert ProtectionRule.decide(4,net,net)==ProtectionRule.Decision.ALERT;
  long t=600000L;
  assert ProtectionRule.checkAt(0,t)==300000;
  assert ProtectionRule.checkAt(300000,t)==Long.MAX_VALUE;
  assert ProtectionRule.checkAt(0,Long.MAX_VALUE)==Long.MAX_VALUE;
  assert !ProtectionRule.current(299999,t,t,true);
  assert ProtectionRule.current(300000,t,t,true);
  assert ProtectionRule.current(t-1,t,t,true);
  assert !ProtectionRule.current(t,t,t,true);
  assert !ProtectionRule.current(t-1,t,t,false);
  assert !ProtectionRule.current(t-1,t,t+1,true);
  assert !ProtectionRule.current(t-1,0,0,true);
  assert ProtectionRule.recoveryDelay(0,t)==t;
  assert ProtectionRule.recoveryDelay(t-1,t)==1;
  assert ProtectionRule.recoveryDelay(t,t)==0;
  assert !ProtectionRule.sameRecovery(t,0,t);
  assert ProtectionRule.sameRecovery(t,10000,t);
  assert !ProtectionRule.sameRecovery(t,10000,t+1);
  long tomorrow=t+86400000L;
  assert !ProtectionRule.recoverable(t+1,t,tomorrow,tomorrow+60000,true);
  assert !Plan.due(true,tomorrow,t+1);
  assert ProtectionRule.recoveryDelay(t+100000,t)==0;
  assert !ProtectionRule.recoverable(t-1,t,t,t+120000,true);
  assert ProtectionRule.recoverable(t,t,t,t+120000,true);
  assert ProtectionRule.recoverable(t+119999,t,t,t+120000,true);
  assert !ProtectionRule.recoverable(t+120000,t,t,t+120000,true);
  assert !ProtectionRule.recoverable(t,t,t+1,t+120000,true);
  assert !ProtectionRule.recoverable(t,t,t,t+120000,false);
  assert !ProtectionRule.verifiedBefore(t,0)&&!ProtectionRule.verifiedBefore(t,t+1);
  assert ProtectionRule.verifiedBefore(86400001,1);
  assert ProtectionRule.advice("错过时段","").contains("截止");
  assert ProtectionRule.advice("等待重试","原因 · 服务已断开\n等待重试").contains("无障碍");
  assert ProtectionRule.advice("等待核对","原因 · 登录失效").contains("不要重复");
  assert ProtectionRule.advice("失败","请求点击打卡控件\n原因 · 服务已断开").contains("不要重复");
  assert ProtectionRule.advice("失败","原因 · 登录失效").contains("账号");
 }
}
