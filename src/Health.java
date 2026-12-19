package com.autocheck.app;
import android.app.*;
import android.content.*;
import android.os.*;
import android.net.*;
import android.media.*;
import android.widget.*;
import org.json.*;
import static com.autocheck.app.Timer.*;

final class Health {
 final Main m;
 final LinearLayout form,normal;
 int issues;
 Health(Main owner){m=owner;form=m.stack(false);normal=m.stack(false);normal.setVisibility(8);}
 void item(boolean ok,String label,String value){
  if(!ok)issues++;
  LinearLayout r=m.stack(true);
  r.addView(m.txt(ok?"✓   ":"!    ",17,ok?(m.dark?0xff63d7bc:0xff0a785f):(m.dark?0xffffba77:0xffad4900),true));
  m.flex(r,m.txt(label,15,m.ink,true));r.addView(m.txt(value,14,ok?m.muted:(m.dark?0xffffba77:0xffad4900),false));
  LinearLayout parent=ok?normal:form;
  parent.addView(r);m.gap(parent,5);
 }
 void show(){
  int pad=m.dp(20);form.setPadding(pad,m.dp(8),pad,pad);
  JSONArray a=list(m,"tasks");long next=Long.MAX_VALUE;boolean sound=false;
  for(int i=0;i<a.length();i++){
   JSONObject j=a.optJSONObject(i);
   if(!j.optBoolean("on"))continue;
   next=Math.min(next,j.optLong("next"));sound|=j.optBoolean("sound");
  }
  boolean planned=next<Long.MAX_VALUE&&next>System.currentTimeMillis();
  form.addView(m.txt(planned?"下次定时任务  ·  "+fmt(next,"MM/dd EEE HH:mm"):"没有待执行的定时任务",17,m.blue,true));
  m.gap(form,10);
  SharedPreferences prefs=p(m);
  if(planned){
   boolean registered=false;
   try{
    android.app.job.JobInfo job=m.getSystemService(android.app.job.JobScheduler.class).getPendingJob(PlanRecovery.ID);
    registered=job!=null&&job.getExtras().getLong(PlanRecovery.DUE)==next;
   }catch(RuntimeException ignored){}
   item(registered,"系统补检任务",registered?"已登记":"未核实");
   AlarmManager.AlarmClockInfo alarm=m.getSystemService(AlarmManager.class).getNextAlarmClock();
   boolean seen=alarm!=null&&alarm.getTriggerTime()==next
    &&alarm.getShowIntent()!=null&&m.getPackageName().equals(alarm.getShowIntent().getCreatorPackage());
   item(seen,"系统下一闹钟",seen?"本应用时间匹配":"无法独立核实");
  }
  boolean restricted=m.getSystemService(ActivityManager.class).isBackgroundRestricted();
  item(!restricted,"系统后台限制",restricted?"已限制":"未限制");
  if(restricted)form.addView(m.btn("查看后台限制  ›",m.blue,m.pale,m::openDetails));
  form.addView(m.btn("自启动 · 需手动核对  ›",m.blue,m.pale,()->m.open(3)));
  long lag=prefs.getLong("alarmLag",-1);
  if(lag>=0)item(lag<60000,"最近计划触发延迟",lag/1000+" 秒");
  long interrupted=prefs.getLong("interruptedAt",0);
  if(interrupted>0)form.addView(m.txt("最近任务进程中断 "+fmt(interrupted,"MM/dd HH:mm")+"，是否被系统清理无法确定",13,m.caution(),false));
  String exits=Report.exitHistory(m);
  if(!exits.isEmpty())form.addView(m.txt("系统记录的进程退出（可能与任务无关）\n"+exits,13,m.muted,false));
  form.addView(m.txt(AccessHistory.summary(m),13,m.muted,false));
  boolean readable=!Flow.busy.get()&&Access.readable(Access.live(),m.getPackageName());
  if(Access.live()!=null)item(readable,"当前页面读取",readable?"已验证":Flow.busy.get()?"运行中，未检查":"待确认");
  boolean[] aok=m.checks();
  for(int i=0;i<aok.length;i++)item(aok[i],m.names[i],i==0?Access.status(m):aok[i]?"已开启":"待设置");
  if(!aok[0]||!readable)form.addView(m.btn("检查无障碍设置  ›",m.negative(),m.card,()->m.open(0)));
  if(!aok[1])form.addView(m.btn("检查精确闹钟  ›",m.negative(),m.card,()->m.open(1)));
  item(!p(m).getBoolean("unlockBlocked",false),"解锁方式",UnlockSettings.summary(m));
  form.addView(m.txt("可选测试  ·  解锁 "+SetupCheck.result(m,"unlock")+"\n试运行 "+SetupCheck.result(m,"chain")+"\n闹钟 "+SetupCheck.result(m,"alarm"),13,m.muted,false));
  ConnectivityManager cm=m.getSystemService(ConnectivityManager.class);
  NetworkCapabilities n=cm.getNetworkCapabilities(cm.getActiveNetwork());
  boolean online=n!=null&&n.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
  item(online,"网络连接",online?"系统已验证":"未验证联网");

  boolean deli=m.getPackageManager().getLaunchIntentForPackage("com.delicloud.app.smartoffice")!=null;
  item(deli,"得力e+",deli?"已安装":"未找到");
  if(deli)form.addView(m.txt(DeliState.hint(m),13,m.muted,false));
  String blocked=Preflight.issues(m);
  if(aok[0]||blocked.isEmpty())item(blocked.isEmpty(),"运行前检查",blocked.isEmpty()?"通过":blocked);
  item(MockLocation.locationPermission(m),"精确位置",MockLocation.locationPermission(m)?"已授权":"未授权");
   boolean target=MockLocation.hasTarget(m),allowed=MockLocation.mockAppAllowed(m),loc=MockLocation.locationEnabled(m);
   item(target,"内置定位目标",target?"已选择":"未选择");
   item(allowed,"模拟位置信息应用",allowed?"已选择 AutoCheckIn":"未选择");
   item(loc,"系统定位服务",loc?"已开启":"未开启");
  Preflight.BatteryStatus optimization=Preflight.batteryStatus(m);
  item(optimization==Preflight.BatteryStatus.EXEMPT,"电池优化",optimization.label);
  if(optimization!=Preflight.BatteryStatus.EXEMPT)form.addView(m.btn("检查电池优化  ›",m.blue,m.pale,m::openBatterySettings));
  BatteryManager b=m.getSystemService(BatteryManager.class);
  int pct=b.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
  Intent battery=m.registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
  int status=battery==null?0:battery.getIntExtra(BatteryManager.EXTRA_STATUS,0);
  boolean charging=b.isCharging()||status==BatteryManager.BATTERY_STATUS_CHARGING;
  String power=status==BatteryManager.BATTERY_STATUS_FULL?"已充满":charging?"充电中":battery!=null&&battery.getIntExtra(BatteryManager.EXTRA_PLUGGED,0)!=0?"已接电源":"未充电";
  item(pct>=20,"电量",(pct<0?"未知":pct+"%")+" · "+power);
  if(sound||Bell.enabled(m)){
   boolean available=Bell.available(m);
   item(available,"响铃控制通知",available?"已开启":"待设置");
   AudioManager audio=m.getSystemService(AudioManager.class);int s=AudioManager.STREAM_ALARM;
   int v=audio.getStreamVolume(s);item(v>0&&!audio.isStreamMute(s),"闹钟音量",v+" / "+audio.getStreamMaxVolume(s));
  }
  form.addView(m.txt("请另行核对后台、自启动和勿扰模式。检测不会解锁、播放铃声或提交打卡。",13,m.muted,false));
  TextView expand=m.btn("查看正常项  ›",m.good(),m.card,()->{});
  expand.setOnClickListener(v->{boolean open=normal.getVisibility()==8;normal.setVisibility(open?0:8);expand.setText(open?"收起正常项":"查看正常项  ›");});
  form.addView(expand);form.addView(normal);
  ScrollView scroll=new ScrollView(m);scroll.addView(form);
  new Popup(m).setTitle(issues==0?"可检测项已就绪":issues+" 项需要检查").setView(scroll)
   .setNegativeButton("关闭",null).setPositiveButton("查看设置",(d,i)->{m.tab=2;m.draw();}).show();
 }
}
