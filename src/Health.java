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
 final LinearLayout form;
 int issues;
 Health(Main owner){m=owner;form=m.stack(false);}
 void item(boolean ok,String label,String value){
  if(!ok)issues++;
  LinearLayout r=m.stack(true);
  r.addView(m.txt(ok?"✓   ":"!    ",17,ok?(m.dark?0xff63d7bc:0xff0a785f):(m.dark?0xffffba77:0xffad4900),true));
  m.flex(r,m.txt(label,15,m.ink,true));r.addView(m.txt(value,14,ok?m.muted:(m.dark?0xffffba77:0xffad4900),false));
  form.addView(r);m.gap(form,5);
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
  item(planned,"定时计划",planned?"已启用":"待检查");
  boolean[] aok=m.checks();
  for(int i=0;i<aok.length;i++)item(aok[i],m.names[i],i==0?Access.status(m):aok[i]?"已开启":"待设置");
  item(!p(m).getBoolean("unlockBlocked",false),"解锁方式",UnlockSettings.summary(m));
  item(SetupCheck.passed(m,"unlock"),"实测解锁",SetupCheck.result(m,"unlock"));
  item(SetupCheck.passed(m,"chain"),"连贯试运行",SetupCheck.result(m,"chain"));
  item(SetupCheck.passed(m,"alarm"),"定时自检",SetupCheck.result(m,"alarm"));
  ConnectivityManager cm=m.getSystemService(ConnectivityManager.class);
  NetworkCapabilities n=cm.getNetworkCapabilities(cm.getActiveNetwork());
  boolean online=n!=null&&n.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
  item(online,"网络连接",online?"系统已验证":"未验证联网");

  boolean deli=m.getPackageManager().getLaunchIntentForPackage("com.delicloud.app.smartoffice")!=null;
  item(deli,"得力e+",deli?"已安装":"未找到");
  if(deli)form.addView(m.txt(DeliState.hint(m),13,m.muted,false));
  String blocked=Preflight.issues(m);
  item(blocked.isEmpty(),"运行前检查",blocked.isEmpty()?"通过":blocked);
  item(MockLocation.locationPermission(m),"精确位置",MockLocation.locationPermission(m)?"已授权":"未授权");
   boolean target=MockLocation.hasTarget(m),allowed=MockLocation.mockAppAllowed(m),loc=MockLocation.locationEnabled(m);
   item(target,"内置定位目标",target?"已选择":"未选择");
   item(allowed,"模拟位置信息应用",allowed?"已选择 AutoCheckIn":"未选择");
   item(loc,"系统定位服务",loc?"已开启":"未开启");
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
  ScrollView scroll=new ScrollView(m);scroll.addView(form);
  new AlertDialog.Builder(m).setTitle(issues==0?"可检测项已就绪":issues+" 项需要检查").setView(scroll)
   .setNegativeButton("关闭",null).setPositiveButton("查看设置",(d,i)->{m.tab=2;m.draw();}).show();
 }
}
