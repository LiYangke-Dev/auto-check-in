package com.autocheck.app;

import java.time.*;
import java.time.format.*;
import java.util.*;
import java.util.regex.*;

// Old log rows have no year. Only assign a date if exactly one year fits the installation interval.
final class LegacyRule {
 static final DateTimeFormatter STAMP=DateTimeFormatter.ofPattern("uuuu/MM/dd HH:mm:ss",Locale.ROOT)
  .withResolverStyle(ResolverStyle.STRICT);
 static final DateTimeFormatter KEY=DateTimeFormatter.ofPattern("uuuuMMddHHmm",Locale.ROOT);
 static final Pattern COUNT=Pattern.compile("第 ([0-9]{1,6}) 次|共尝试 ([0-9]{1,6}) 次");
 static long candidate(String stamp,int year){
  try{return LocalDateTime.parse(year+"/"+stamp,STAMP).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();}
  catch(DateTimeException invalid){return 0;}
 }
 static int year(long t){return Instant.ofEpochMilli(t).atZone(ZoneId.systemDefault()).getYear();}
 static long timestamp(String stamp,long upper){
  if(stamp==null||stamp.length()!=14||upper<=0)return 0;
  int y=year(upper);
  long at=candidate(stamp,y);
  return at>0&&at<=upper?at:candidate(stamp,y-1);
 }
 static final class Row {
  final String key;
  int state,count,cause;
  boolean terminal;
  Row(String key){this.key=key;}
  void accept(String name,String body,boolean ok){
   TimelineRule.Result r=TimelineRule.result(name,body,ok);
   Matcher m=COUNT.matcher(name);
   if(!m.find()){m=COUNT.matcher(body);if(!m.find())m=null;}
   if(m!=null)count=Math.max(count,Integer.parseInt(m.group(1)!=null?m.group(1):m.group(2)));
   if(cause==0)cause=InsightRule.cause(body);
   if(terminal)return;
   if(r==TimelineRule.Result.SUCCESS){state=1;terminal=true;}
   else if(r==TimelineRule.Result.FAILED||name.endsWith(" · 失败")&&r!=TimelineRule.Result.VERIFY){state=3;terminal=true;}
   else if(r==TimelineRule.Result.STOPPED){state=4;terminal=true;}
   else {state=2;terminal=name.endsWith("到期未确认成功")||name.endsWith("已停止");}
  }
 }
 final long first,now;
 final Map<String,Row> rows=new LinkedHashMap<>();
 boolean ambiguous;
 LegacyRule(long first,long now){this.first=first;this.now=now;}
 void add(String stamp,String name,String detail,boolean ok){
  if(!TimelineRule.scheduled(name))return;
  long logged=timestamp(stamp,now);
  if(first<=0||logged<=0||logged+999<first){ambiguous=true;return;}
  for(int y=year(logged)-1;y>=year(first);y--){
   long older=candidate(stamp,y);
   if(older>0&&older+999>=first){ambiguous=true;return;}
  }
  long scheduled=timestamp(name.substring(0,11)+":00",logged);
  if(scheduled<=0||scheduled+59999<first||logged-scheduled>48*3600000L){ambiguous=true;return;}
  String key=KEY.format(Instant.ofEpochMilli(scheduled).atZone(ZoneId.systemDefault()));
  rows.computeIfAbsent(key,Row::new).accept(name,detail,ok);
 }
}
