package com.autocheck.app;

import java.util.*;

public class LegacyRuleTest {
 static long at(int y,int m,int d){return new GregorianCalendar(y,m-1,d).getTimeInMillis();}
 public static void main(String[] args){
  LegacyRule r=new LegacyRule(at(2026,12,19),at(2027,1,2));
  r.add("01/01 00:02:00","12/31 23:56 · 到期未确认成功","已发出过提交请求，共尝试 3 次",false);
  r.add("12/19 16:27:23","12/19 16:26 · 第 2 次 · 完成","",true);
  r.add("12/19 16:26:09","12/19 16:26 · 第 1 次 · 等待重试","定位未就绪",false);
  r.add("12/19 15:47:12","12/19 06:45 · 错过时段","没有补执行。",false);
  r.add("12/19 15:47:12","12/19 06:45 · 已合并","",true);
  r.add("12/19 16:46:52","倒计时 · 完成","",true);
  r.add("12/19 16:46:58","试运行 · 完成","",true);
  assert r.rows.size()==3&&!r.ambiguous;
  LegacyRule.Row success=r.rows.get("202612191626");
  assert success.state==1&&success.count==2;
  assert r.rows.get("202612190645").state==3;
  LegacyRule.Row verify=r.rows.get("202612312356");
  assert verify.state==2&&verify.count==3;
  LegacyRule old=new LegacyRule(at(2025,1,1),at(2027,1,1));
  old.add("12/19 16:27:23","12/19 16:26 · 第 2 次 · 完成","",true);
  assert old.rows.isEmpty()&&old.ambiguous;
  r.add("02/30 05:00:00","02/30 04:59 · 完成","",true);
  r.add("01/01 01:00:00","01/01 25:00 · 完成","",true);
  assert r.rows.size()==3&&r.ambiguous;
 }
}
