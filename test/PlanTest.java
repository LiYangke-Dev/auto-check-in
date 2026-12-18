package com.autocheck.app;
import java.util.*;
import java.text.*;
public class PlanTest {
 public static void main(String[] args)throws Exception{
  TimeZone.setDefault(TimeZone.getTimeZone("Asia/Shanghai"));
  SimpleDateFormat f=new SimpleDateFormat("yyyy-MM-dd HH:mm");
  assert Plan.nextAlarm(5000,4000,3000)==4000;
  assert Plan.nextAlarm(5000,6000,3000)==5000;
  assert Plan.nextAlarm(5000,0,3000)==5000;
  assert Plan.nextAlarm(5000,3000,3000)==5000;
  long morning=f.parse("2026-12-11 08:00").getTime();
  long check=Plan.backup(morning),deadline=Plan.cutoff(morning,482);
  assert check==morning+30000&&Plan.backup(Long.MAX_VALUE)==Long.MAX_VALUE;
  assert !Plan.due(false,morning,check)&&!Plan.due(true,0,check);
  assert !Plan.due(true,morning,morning-1)&&Plan.due(true,morning,morning);
  assert Plan.due(true,morning,check)&&Plan.inside(check,morning,deadline);
  assert !Plan.inside(deadline,morning,deadline);
  assert !Plan.inside(f.parse("2026-12-11 08:30").getTime(),morning,deadline);
  // 主广播、备用检查、服务重连无论谁先到，下一次均应为下周一。
  for(long first:new long[]{morning,morning+1000,check}){
   long next=Plan.next(first,480,31);
   assert next==f.parse("2026-12-14 08:00").getTime();
   assert !Plan.due(true,next,check);
  }
  long mon=f.parse("2026-12-14 06:45").getTime();
  long day=86400000L;
  int count=0;
  for(int mask=1;mask<=127;mask++)for(int d=0;d<7;d++){
   long now=mon+d*day;
   int a=1,b=0;
   while((mask&(1<<((d+a)%7)))==0)a++;
   while((mask&(1<<((d+7-b)%7)))==0)b++;
   if(Plan.next(now,405,mask)!=now+a*day||Plan.latest(now,405,mask)!=now-b*day)throw new AssertionError();
   count++;
  }
  long end=f.parse("2026-12-14 07:00").getTime();
  if(Plan.next(mon-1,405,1)!=mon||Plan.cutoff(mon,420)!=end)throw new AssertionError();
  for(int s=-1;s<=901;s++){
   long now=mon+s*1000L;
   if(Plan.inside(now,mon,end)!=(s>=0&&s<900))throw new AssertionError("boundary "+s);
   if(s>=0&&s<900 && Plan.cutoff(Plan.latest(now,405,127),420)!=end)throw new AssertionError("drift");
  }
  long night=f.parse("2026-12-14 23:55").getTime(),after=f.parse("2026-12-15 00:10").getTime();
  if(Plan.cutoff(night,10)!=after||Plan.latest(after-1,1435,1)!=night||Plan.span(1435,10)!=15)throw new AssertionError();
  if(Plan.skipOnce(mon,405,127)!=mon+day||Plan.skipOnce(mon,405,1)!=mon+7*day||
    Plan.skipOnce(mon+4*day,405,31)!=mon+7*day||Plan.canUndo(mon,mon)||!Plan.canUndo(mon-1,mon))throw new AssertionError("skip");
  System.out.println("Daily, weekly, weekday skip and undo passed");
  System.out.println(count+" weekly cases, 903 start/cutoff cases and midnight passed");
 }
}
