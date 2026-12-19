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
 LinearLayout overlay;
 SpectrumBar bar;
 int percent;
 String stage="准备";
 String label(){
  if(cancelled)return message;
  String phase=mode==8&&message.startsWith("进度测试 · 剩余")?message:stage;
  return phase+" · "+percent+"%";
 }
 int color(){return cancelled?0xffef5350:ProgressRule.color(percent);}
 volatile boolean cancelled,closed,submitted;
 final long start=SystemClock.elapsedRealtime();
 final long wall=System.currentTimeMillis();
 String message="启动中";
 boolean initialized;
 long lastNotice;
 final int mode;
 Monitor(Flow service,int mode){
  this.mode=mode;f=service;manager=f.getSystemService(WindowManager.class);
  notices=f.getSystemService(NotificationManager.class);
 }
 int dp(int x){return Math.round(x*f.getResources().getDisplayMetrics().density);}
 void cancel(){
  if(closed)return;
  cancelled=true;message=submitted?"正在停止 · 已发出提交请求":"正在停止";
  render();
 }
 void check()throws InterruptedException{if(cancelled)throw new InterruptedException("用户已停止");}
 void update(String s){update(s,mode==Observation.MODE?0:ProgressRule.stage(f.stage));}
 void update(String s,int value){
  String currentStage=f.stage;
  ui.post(()->{
   if(closed||cancelled)return;
   stage=currentStage;message=s;percent=Math.max(percent,value);
   if(!initialized){
    initialized=true;
    if(Timer.p(f).getInt("progressStyle",ProgressRule.DEFAULT_STYLE)==1)show();
    ui.postDelayed(tick,1000);
   }
   render();notifyProgress();
  });
 }
 void notifyProgress(){
  lastNotice=SystemClock.elapsedRealtime();
  try{
   if(!InsightRule.notifyProgress(Timer.p(f).getInt("progressStyle",ProgressRule.DEFAULT_STYLE))){notices.cancel(NOTICE);return;}
   if(!notices.areNotificationsEnabled())return;
   if(notices.getNotificationChannel(CHANNEL)==null){
    NotificationChannel c=new NotificationChannel(CHANNEL,"运行进度",NotificationManager.IMPORTANCE_LOW);
    c.setSound(null,null);c.enableVibration(false);c.setShowBadge(false);
    notices.createNotificationChannel(c);
   }
   Intent intent=new Intent(f,StopProgress.class).setAction(token);
   PendingIntent stop=PendingIntent.getBroadcast(f,0,intent,PendingIntent.FLAG_IMMUTABLE);
   RemoteViews content=new RemoteViews(f.getPackageName(),R.layout.run_progress);
   content.setTextViewText(R.id.run_detail,percent+"%  ·  "+stage+" · "+message);
   content.setImageViewBitmap(R.id.run_spectrum,SpectrumBar.snapshot(percent,cancelled));
   Notification.Builder builder=new Notification.Builder(f,CHANNEL).setSmallIcon(R.drawable.clock)
     .setContentTitle("AutoCheckIn · "+stage).setContentText(message)
     .setColor(color()).setProgress(100,percent,false)
     .setOngoing(true).setOnlyAlertOnce(true).setCategory(Notification.CATEGORY_PROGRESS)
     .setWhen(wall).setUsesChronometer(true).setTimeoutAfter(180000)
     .setVisibility(Notification.VISIBILITY_PRIVATE)
     .addAction(new Notification.Action.Builder((android.graphics.drawable.Icon)null,"停止运行",stop).build());
   try{
    Notification n=builder.setStyle(new Notification.DecoratedCustomViewStyle())
      .setCustomContentView(content).setCustomBigContentView(content).build();
    notices.notify(NOTICE,n);
   }catch(RuntimeException unavailable){
    notices.notify(NOTICE,builder.setCustomContentView(null).setCustomBigContentView(null).setStyle(null).build());
   }
  }catch(Exception ignored){}
 }
 void render(){
  if(detail!=null)detail.setText("AutoCheckIn   "+((SystemClock.elapsedRealtime()-start)/1000)+" 秒\n"+message);
  if(bar!=null)bar.update(percent,cancelled);
  Main main=Main.visible.get();
  if(overlay!=null)overlay.setVisibility(main==null?View.VISIBLE:View.GONE);
  if(main!=null&&main.tab==0&&main.taskProgress!=null&&Flow.runningMonitor==this){
   main.taskProgress.update(percent,cancelled);
   if(main.runningStage!=null)main.runningStage.setText(label());
  }
 }
 final Runnable tick=new Runnable(){public void run(){
  if(closed)return;
  render();
  if(!cancelled&&percent>0&&SystemClock.elapsedRealtime()-lastNotice>=1000
     &&android.animation.ValueAnimator.areAnimatorsEnabled()&&DisplayWake.on(f))notifyProgress();
  ui.postDelayed(this,1000);
 }};
 void show(){
  detail=new TextView(f);detail.setTextColor(0xffd6d8de);detail.setTextSize(12);detail.setMaxLines(2);detail.setEllipsize(android.text.TextUtils.TruncateAt.END);
  overlay=new LinearLayout(f);overlay.setOrientation(LinearLayout.VERTICAL);
  overlay.setPadding(dp(12),dp(7),dp(12),dp(9));
  overlay.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
  GradientDrawable bg=new GradientDrawable();bg.setCornerRadius(dp(14));bg.setColor(0xf00b0b0b);bg.setStroke(1,0xff9c7d44);overlay.setBackground(bg);
  overlay.addView(detail,-1,-2);
  bar=new SpectrumBar(f);
  overlay.addView(bar,-1,dp(7));
  WindowManager.LayoutParams lp=new WindowManager.LayoutParams(Math.min(dp(205),f.w-dp(18)),-2,TYPE_ACCESSIBILITY_OVERLAY,
    FLAG_NOT_FOCUSABLE|FLAG_NOT_TOUCH_MODAL|FLAG_NOT_TOUCHABLE,android.graphics.PixelFormat.TRANSLUCENT);
  lp.gravity=Gravity.TOP|Gravity.CENTER_HORIZONTAL;lp.y=dp(5);
  lp.setTitle("AutoCheckIn 运行进度");
  if(Main.visible.get()!=null)overlay.setVisibility(View.GONE);
  try{manager.addView(overlay,lp);}catch(Exception e){detail=null;overlay=null;bar=null;}
 }
 void close(){
  closed=true;
  ui.post(()->{
   ui.removeCallbacks(tick);
   if(overlay!=null&&overlay.isAttachedToWindow())try{manager.removeViewImmediate(overlay);}catch(Exception ignored){}
   if(f.monitor==null||f.monitor==this)notices.cancel(NOTICE);
  });
 }
}
