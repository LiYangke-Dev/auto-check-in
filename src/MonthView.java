package com.autocheck.app;

import android.view.*;
import android.widget.*;
import java.util.*;
import org.json.*;

final class MonthView {
 final Main m;
 final Calendar date=Calendar.getInstance();
 final LinearLayout panel,details;
 final JSONObject rows;
 final int[] days=new int[32];
 final String[] labels={"无记录","成功","待确认","失败","已停止"};
 int color(int state){return state==1?m.good():state==3?m.negative():state==0?m.muted:m.caution();}
 MonthView(Main owner){
  m=owner;date.set(Calendar.DAY_OF_MONTH,1);date.add(Calendar.MONTH,m.monthOffset);
  RunHistory.importLegacy(m);
  rows=load();panel=m.panel();
  LinearLayout bar=m.stack(true);
  bar.addView(m.btn("‹",m.blue,m.pale,()->{m.monthOffset--;m.draw();}));
  TextView title=m.txt(Timer.fmt(date.getTimeInMillis(),"yyyy 年 M 月"),18,m.ink,true);
  title.setGravity(Gravity.CENTER);m.flex(bar,title);
  TextView next=m.btn("›",m.blue,m.pale,()->{m.monthOffset++;m.draw();});
  next.setEnabled(m.monthOffset<0);next.setAlpha(next.isEnabled()?1:.35f);
  next.setContentDescription(next.isEnabled()?"下个月":"已到本月");bar.addView(next);panel.addView(bar);
  InsightRule.Month stats=count(rows,true);
  LinearLayout week=m.stack(true);panel.addView(week);
  for(char c:"一二三四五六日".toCharArray())cell(week,""+c,m.muted);
  int offset=(date.get(Calendar.DAY_OF_WEEK)+5)%7;
  for(int i=0;i<offset+date.getActualMaximum(Calendar.DAY_OF_MONTH);i++){
   if(i%7==0){week=m.stack(true);panel.addView(week);}
   final int day=i-offset+1;
   TextView v=cell(week,day>0?""+day:"",color(day>0?days[day]:0));
   if(day>0){
    v.setContentDescription(day+"日 · "+labels[days[day]]);
    if(days[day]!=0)v.setBackground(m.shape((color(days[day])&0xffffff)|0x20000000,12));
    v.setOnClickListener(x->select(day));
   }
  }
  while(week.getChildCount()<7)cell(week,"",m.muted);
  panel.addView(m.txt("绿 成功   红 失败   橙 待确认或停止   灰 无记录",12,m.muted,false));
  details=m.stack(false);panel.addView(details);
  select(m.monthOffset==0?Calendar.getInstance().get(Calendar.DAY_OF_MONTH):1);
  date.add(Calendar.MONTH,-1);
  InsightRule.Month last=count(load(),false);
  LinearLayout report=m.panel();
  report.addView(m.txt("定时任务  ·  当月 / 上月",17,m.ink,true));
  report.addView(m.txt("成功  "+stats.success+" / "+last.success+"     成功率  "+stats.rate()+" / "+last.rate()+
   "\n首次成功  "+stats.first+" / "+last.first+"     重试  "+stats.retries+" / "+last.retries+
   "\n平均执行耗时  "+stats.average()+" / "+last.average()+"\n失败  "+stats.failed+" / "+last.failed+"     未计入  "+stats.pending+" / "+last.pending,14,m.ink,false));
  for(int i=0;i<stats.reasons.length;i++)if(stats.reasons[i]>0){
   report.addView(m.txt(InsightRule.causes[i]+"  ·  "+stats.reasons[i]+" 次  "+InsightRule.percent(stats.reasons[i],stats.failed),13,m.muted,false));
   ProgressBar graph=new ProgressBar(m,null,android.R.attr.progressBarStyleHorizontal);
   graph.setMax(stats.failed);graph.setProgress(stats.reasons[i]);graph.setProgressTintList(android.content.res.ColorStateList.valueOf(m.blue));report.addView(graph,-1,m.dp(9));
  }
  String note="按计划日期统计。已纳入可确认日期的旧记录，未知耗时不参与平均值。待核对或停止不计入成功率。失败原因是推测。";
  if(Timer.p(m).getBoolean("legacyAmbiguous",false))note+=" 部分旧记录日期无法确认，仅在列表显示。";
  report.addView(m.txt(note,12,m.muted,false));
 }
 TextView cell(LinearLayout row,String label,int tint){
  TextView v=m.txt(label,14,tint,true);v.setGravity(Gravity.CENTER);v.setMinHeight(m.dp(41));m.flex(row,v);return v;
 }
 JSONObject load(){return RunHistory.month(m,Timer.fmt(date.getTimeInMillis(),"yyyyMM"));}
 List<String> keys(JSONObject data){
  List<String> keys=new ArrayList<>();
  for(Iterator<String> it=data.keys();it.hasNext();){
   String k=it.next();if(k.matches("(0[1-9]|[12][0-9]|3[01])[0-9]{4}")&&data.optJSONArray(k)!=null)keys.add(k);
  }
  Collections.sort(keys);return keys;
 }
 InsightRule.Month count(JSONObject data,boolean paint){
  InsightRule.Month month=new InsightRule.Month();
  for(String key:keys(data)){
   JSONArray a=data.optJSONArray(key);int d=Integer.parseInt(key.substring(0,2)),state=a.optInt(0);
   month.add(state,a.optInt(1),a.optLong(2,-1),a.optInt(3));
   if(paint)days[d]=Math.max(days[d],state==4?2:state);
  }
  return month;
 }
 void select(int day){
  details.removeAllViews();
  for(String key:keys(rows))if(Integer.parseInt(key.substring(0,2))==day){
   JSONArray a=rows.optJSONArray(key);int state=a.optInt(0);
   if(state<=0||state>=labels.length)continue;
   details.addView(m.txt(day+" 日  "+key.substring(2,4)+":"+key.substring(4)+"  ·  "+labels[state]+(a.optBoolean(4)?" · 旧记录":"")+
    (a.optBoolean(4)&&a.optInt(1)==0?"":" · "+a.optInt(1)+" 次尝试")+
    (state==3?"\n"+InsightRule.advice(a.optInt(3)):""),14,color(state),false));
  }
  if(details.getChildCount()==0)details.addView(m.txt(day+" 日 · 暂无定时任务记录",14,m.muted,false));
 }
}
