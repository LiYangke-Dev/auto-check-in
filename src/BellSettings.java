package com.autocheck.app;
import android.app.*;
import android.widget.*;
import android.graphics.Color;
import android.media.AudioManager;
import android.content.Intent;
import android.provider.Settings;
import org.json.*;
import static com.autocheck.app.Timer.p;

class BellSettings {
 final Main m;
 AlertDialog dlg;
 final JSONArray ranges;
 final LinearLayout form;
 BellSettings(Main activity){
  m=activity;ranges=Bell.ranges(m);
  ScrollView scroll=new ScrollView(m);
  form=m.stack(false);form.setPadding(m.dp(20),m.dp(6),m.dp(20),m.dp(12));scroll.addView(form);
  dlg=new AlertDialog.Builder(m).setTitle("失败响铃").setView(scroll).setPositiveButton("完成",null).create();
  dlg.setOnDismissListener(d->m.draw());
  render();dlg.show();
 }
 String label(JSONArray r){
  return m.clock(r.optInt(0))+"  –  "+(r.optInt(1)<r.optInt(0)?"次日 ":"")+m.clock(r.optInt(1));
 }
 void save(){p(m).edit().putString("windows",ranges.toString()).apply();render();}
 void edit(int index){
  JSONArray r=ranges.optJSONArray(index);
  int a=r==null?390:r.optInt(0),b=r==null?420:r.optInt(1);
  TimePickerDialog begin=new TimePickerDialog(m,(view,h,min)->{
   int start=h*60+min;
   TimePickerDialog end=new TimePickerDialog(m,(v,hh,mm)->{
    int finish=hh*60+mm;
    if(start==finish){m.toast("结束时间不能与开始时间相同");return;}
    JSONArray item=new JSONArray().put(start).put(finish);
    try{if(index<0)ranges.put(item);else ranges.put(index,item);save();}catch(Exception e){m.toast("时段保存失败");}
   },b/60,b%60,true);
   end.setTitle("结束时间 · 早于开始则跨天");end.show();
  },a/60,a%60,true);
  begin.setTitle("开始时间");begin.show();
 }
 void render(){
  form.removeAllViews();
  Switch sw=new Switch(m);sw.setText("启用失败响铃");sw.setTextSize(17);sw.setTextColor(m.ink);sw.setMinHeight(m.dp(48));sw.setChecked(Bell.enabled(m));
  form.addView(sw);
  sw.setOnCheckedChangeListener((v,on)->{
   if(on&&!Bell.available(m)){
    v.setChecked(false);m.toast("请开启 AutoCheckIn 通知和失败响铃控制");
    if(m.getSystemService(NotificationManager.class).areNotificationsEnabled())
     m.startActivity(new Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,m.getPackageName()).putExtra(Settings.EXTRA_CHANNEL_ID,Bell.ID));
    else m.open(2);
    return;
   }
   p(m).edit().putBoolean("bell",on).apply();
   if(!on)Bell.stop(m);
   m.draw();
  });
  form.addView(m.txt("此处时段适用于立即运行和倒计时。定时任务在添加或编辑时单独设置失败响铃。",14,m.muted,false));
  m.gap(form,8);
  for(int i=0;i<ranges.length();i++){
   final int index=i;LinearLayout line=m.stack(true);
   m.flex(line,m.btn(label(ranges.optJSONArray(i)),m.blue,m.pale,()->edit(index)));
   if(ranges.length()>1){
    m.gap(line,6);line.addView(m.btn(" 删除 ",0xffe15555,m.card,()->{ranges.remove(index);save();}));
   }
   form.addView(line);m.gap(form,6);
  }
  form.addView(m.btn("＋  添加时段",m.blue,m.card,()->edit(-1)));
  m.gap(form,10);
  form.addView(m.txt("响铃时长",15,m.ink,true));
  LinearLayout lengths=m.stack(true);
  for(int n:new int[]{10,30,60,120}){
   boolean chosen=p(m).getInt("seconds",30)==n;
   m.flex(lengths,m.btn(n+"秒",chosen?Color.WHITE:m.muted,chosen?0xff215edc:m.card,()->{p(m).edit().putInt("seconds",n).apply();render();}));
  }
  form.addView(lengths);m.gap(form,10);
  boolean muted=m.getSystemService(AudioManager.class).getStreamVolume(AudioManager.STREAM_ALARM)==0;
  form.addView(m.txt(muted?"当前闹钟音量为零，请先调整音量。":"使用系统闹钟音量。点通知可停铃，勿扰模式可能静音。",14,m.muted,false));
  LinearLayout preview=m.stack(true);
  m.flex(preview,m.btn("试听 3 秒",m.blue,m.pale,()->m.toast(Bell.play(m,"铃声试听",3))));
  m.gap(preview,6);m.flex(preview,m.btn("停止响铃",m.blue,m.pale,()->Bell.stop(m)));
  form.addView(preview);
 }
}