package com.autocheck.app;
import java.util.*;
class Plan {
 static long nextAlarm(long firstTask,long once,long now){
  return once>now?Math.min(firstTask,once):firstTask;
 }
 static long backup(long first){
  return first==Long.MAX_VALUE?Long.MAX_VALUE:first+30000L;
 }
 static boolean due(boolean enabled,long next,long now){
  return enabled&&next>0&&next<=now;
 }
 static long next(long now,int minutes,int days){
  Calendar c=Calendar.getInstance();
  c.setTimeInMillis(now);
  c.set(Calendar.HOUR_OF_DAY,minutes/60);c.set(Calendar.MINUTE,minutes%60);
  c.set(Calendar.SECOND,0);c.set(Calendar.MILLISECOND,0);
  for(int i=0;i<=7;i++,c.add(Calendar.DATE,1)){
   int day=(c.get(Calendar.DAY_OF_WEEK)+5)%7;
   if((days&(1<<day))!=0 && c.getTimeInMillis()>now)return c.getTimeInMillis();
  }
  throw new IllegalArgumentException("请选择星期");
 }
 static long latest(long now,int minutes,int days){
  Calendar c=Calendar.getInstance();
  c.setTimeInMillis(now);
  c.set(Calendar.HOUR_OF_DAY,minutes/60);c.set(Calendar.MINUTE,minutes%60);
  c.set(Calendar.SECOND,0);c.set(Calendar.MILLISECOND,0);
  for(int i=0;i<=7;i++,c.add(Calendar.DATE,-1)){
   int day=(c.get(Calendar.DAY_OF_WEEK)+5)%7;
   if((days&(1<<day))!=0 && c.getTimeInMillis()<=now)return c.getTimeInMillis();
  }
  throw new IllegalArgumentException();
 }
 static long skipOnce(long scheduled,int time,int days){
  return next(scheduled,time,days);
 }
 static boolean canUndo(long now,long skip){return skip>now;}
 static int span(int start,int finish){
  return (finish-start+1440)%1440;
 }
 static long cutoff(long scheduled,int finish){
  Calendar c=Calendar.getInstance();
  c.setTimeInMillis(scheduled);
  int start=c.get(Calendar.HOUR_OF_DAY)*60+c.get(Calendar.MINUTE);
  if(finish<=start)c.add(Calendar.DATE,1);
  c.set(Calendar.HOUR_OF_DAY,finish/60);c.set(Calendar.MINUTE,finish%60);
  c.set(Calendar.SECOND,0);c.set(Calendar.MILLISECOND,0);
  return c.getTimeInMillis();
 }
 static boolean inside(long now,long start,long end){return start<=now&&now<end;}

}
