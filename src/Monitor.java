package com.autocheck.app;
import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.graphics.drawable.GradientDrawable;
import static android.view.WindowManager.LayoutParams.*;

class Monitor {
 static final int NOTICE=92;
 static final String CHANNEL="progress";
 final Flow f;
 final Handler ui=new Handler(Looper.getMainLooper());
 final WindowManager manager;
 final NotificationManager notices;
 final String token=java.util.UUID.randomUUID().toString();
 TextView detail;
 volatile boolean cancelled,closed,submitted;
 final long start=SystemClock.elapsedRealtime();
 final long wall=System.currentTimeMillis();
 String message="启动中";
 boolean initialized;
 Monitor(Flow service){
  f=service;manager=f.getSystemService(WindowManager.class);
  notices=f.getSystemService(NotificationManager.class);
 }
 int dp(int x){return Math.round(x*f.getResources().getDisplayMetrics().density);}
 void cancel(){
  if(closed)return;
  cancelled=true;message=submitted?"正在停止 · 已发出提交请求":"正在停止";
  render();
 }
 void check()throws InterruptedException{if(cancelled)throw new InterruptedException("用户已停止");}
 void update(String s){
  ui.post(()->{
   if(closed||cancelled)return;
   message=s;
   if(!initialized){
    initialized=true;
    if(Timer.p(f).getInt("progressStyle",0)==1)show();
   }
   render();notifyProgress();
  });
 }
 void notifyProgress(){
  try{
   if(!notices.areNotificationsEnabled())return;
   if(notices.getNotificationChannel(CHANNEL)==null){
    NotificationChannel c=new NotificationChannel(CHANNEL,"运行进度",NotificationManager.IMPORTANCE_LOW);
    c.setSound(null,null);c.enableVibration(false);c.setShowBadge(false);
    notices.createNotificationChannel(c);
   }
   Intent intent=new Intent(f,StopProgress.class).setAction(token);
   PendingIntent stop=PendingIntent.getBroadcast(f,0,intent,PendingIntent.FLAG_IMMUTABLE);
   Notification n=new Notification.Builder(f,CHANNEL).setSmallIcon(R.drawable.clock)
     .setContentTitle("AutoCheckIn · 运行中").setContentText(message)
     .setOngoing(true).setOnlyAlertOnce(true).setCategory(Notification.CATEGORY_PROGRESS)
     .setWhen(wall).setUsesChronometer(true).setTimeoutAfter(180000)
     .setVisibility(Notification.VISIBILITY_PRIVATE)
     .addAction(new Notification.Action.Builder((android.graphics.drawable.Icon)null,"停止运行",stop).build()).build();
   notices.notify(NOTICE,n);
  }catch(Exception ignored){}
 }
 void render(){if(detail!=null)detail.setText("AutoCheckIn   "+((SystemClock.elapsedRealtime()-start)/1000)+" 秒\n"+message);}
 final Runnable tick=new Runnable(){public void run(){if(closed)return;render();ui.postDelayed(this,1000);}};
 void show(){
  detail=new TextView(f);detail.setTextColor(-1);detail.setTextSize(12);detail.setMaxLines(2);detail.setEllipsize(android.text.TextUtils.TruncateAt.END);
  detail.setPadding(dp(12),dp(6),dp(12),dp(6));
  detail.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
  GradientDrawable bg=new GradientDrawable();bg.setCornerRadius(dp(14));bg.setColor(0xe21c2d4e);detail.setBackground(bg);
  WindowManager.LayoutParams lp=new WindowManager.LayoutParams(Math.min(dp(205),f.w-dp(18)),-2,TYPE_ACCESSIBILITY_OVERLAY,
    FLAG_NOT_FOCUSABLE|FLAG_NOT_TOUCH_MODAL|FLAG_NOT_TOUCHABLE,android.graphics.PixelFormat.TRANSLUCENT);
  lp.gravity=Gravity.TOP|Gravity.CENTER_HORIZONTAL;lp.y=dp(5);
  lp.setTitle("AutoCheckIn 运行进度");
  try{manager.addView(detail,lp);ui.post(tick);}catch(Exception e){detail=null;}
 }
 void close(){
  closed=true;
  ui.post(()->{
   ui.removeCallbacks(tick);
   if(detail!=null&&detail.isAttachedToWindow())try{manager.removeViewImmediate(detail);}catch(Exception ignored){}
   if(f.monitor==null||f.monitor==this)notices.cancel(NOTICE);
  });
 }
}