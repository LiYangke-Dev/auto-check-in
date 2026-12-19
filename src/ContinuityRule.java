package com.autocheck.app;

final class ContinuityRule {
 static final long EARLY=30*60000L;
 static final long WINDOW=5*60000L;
 static boolean check(long now,long due,long actual,boolean enabled){
  return enabled&&due==actual&&due>now&&due-now<=EARLY;
 }
 static boolean schedule(long now,long due){
  return due!=Long.MAX_VALUE&&due>now&&due-now>EARLY;
 }
 static boolean lost(long bound,long lost,long inferred,boolean open){
  return bound>0&&bound>Math.max(lost,inferred)&&!open;
 }
 static boolean interrupted(long bound,long exit,long until,long lastLoss,long lastEstimate){
  return bound>0&&exit>bound&&exit<until&&bound>Math.max(lastLoss,lastEstimate);
 }
}
