package com.autocheck.app;

final class RetryPlan {

 static long next(long failed,long deadline,int seconds){
  if(seconds<10||seconds>3600)throw new IllegalArgumentException("重试间隔应为 10–3600 秒");
  return Math.min(deadline,failed+seconds*1000L);
 }
 static boolean ring(boolean enabled,boolean immediate,boolean alreadyRang,boolean expired){
  return enabled&&!alreadyRang&&(immediate||expired);
 }
 static int length(int value,int fallback){
  if(value==10||value==30||value==60||value==120)return value;
  return fallback==10||fallback==60||fallback==120?fallback:30;
 }
 enum Action { WAIT, RUN, VERIFY, EXPIRE, END }
 static Action decide(long now,long next,long deadline,boolean submitted,boolean busy,boolean finished){
  if(finished)return Action.END;
  if(now>=deadline)return Action.EXPIRE;
  if(busy||now<next)return Action.WAIT;
  return submitted?Action.VERIFY:Action.RUN;
 }
}