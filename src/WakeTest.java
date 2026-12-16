package com.autocheck.app;

import android.app.*;
import android.content.*;
import android.os.*;

public final class WakeTest extends BroadcastReceiver {
 static final int PROBE=13;
 static void plan(Main m,boolean unlock){
  plan(m,unlock,false);
 }
 static void plan(Main m,boolean unlock,boolean probe){
  if(!Timer.exact(m)){m.toast("请先开启精确闹钟");m.open(1);return;}
  long due=System.currentTimeMillis()+5000;
  Intent i=new Intent(m,WakeTest.class).setAction("display_test").putExtra("due",due).putExtra("unlock",unlock).putExtra("probe",probe);
  PendingIntent pi=PendingIntent.getBroadcast(m,194,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  Timer.schedule(m,due,pi);
  m.toast("请在 5 秒内手动锁屏，结果见运行记录");
 }
 public void onReceive(Context c,Intent i){
  long delta=System.currentTimeMillis()-i.getLongExtra("due",0);
  if(delta<0||delta>15000){Timer.log(c,"亮屏测试过期","未启动测试，请重新安排",false);return;}
  if(i.getBooleanExtra("probe",false)){
   Timer.start(c,PROBE,"锁屏页面检测（不输入）");return;
  }
  if(i.getBooleanExtra("unlock",false)){
   if(!c.getSystemService(KeyguardManager.class).isKeyguardLocked()){
    Timer.log(c,"解锁测试未开始","未进入锁屏状态，请重新测试",false);return;
   }
   Timer.start(c,2,"测试解锁");return;
  }
  Context app=c.getApplicationContext();
  PendingResult pending=goAsync();
  PowerManager.WakeLock cpu=app.getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"AutoCheckIn:wakeTest");
  cpu.acquire(12000);
  new Thread(()->{
   PowerManager.WakeLock screen=null;
   StringBuilder details=new StringBuilder("系统闹钟已触发，偏差 "+delta+" 毫秒\n");
   boolean passed=false;
   try{
    if(DisplayWake.on(app))details.append("触发前屏幕已亮，请熄屏后重测");
    else{
     screen=DisplayWake.acquire(app,Thread::sleep,s->details.append(s).append("\n"));
     passed=true;
    }
   }catch(Exception e){
    details.append(e.getMessage());
   }finally{
    try{
     if(screen!=null&&screen.isHeld())screen.release();
     Timer.log(app,passed?"亮屏测试通过":"亮屏测试未通过",details.toString().trim(),passed);
     SetupCheck.record(app,"wake",passed,SetupCheck.fingerprint(app));
    }finally{
     if(cpu.isHeld())cpu.release();
     pending.finish();
    }
   }
  },"DisplayTest").start();
 }
}
