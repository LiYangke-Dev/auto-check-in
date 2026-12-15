package com.autocheck.app;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;

// Only the gradient moves between milestones. The filled extent follows measured progress.
final class SpectrumBar extends View {
 private static final int[] COLORS={0xff3579f6,0xff9058ed,0xffea679b,0xffffae45,0xff12bf94,0xff1caada,0xff3579f6};
 private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final Matrix shift=new Matrix();
 private Shader spectrum;
 private float from;
 private int target;
 private long changed;
 private boolean stopped;
 SpectrumBar(Context context){super(context);}
 private static Shader gradient(float width){
  return new LinearGradient(0,0,width,0,COLORS,null,Shader.TileMode.REPEAT);
 }
 @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){
  if(w>0)spectrum=gradient(w*.86f);
 }
 private float current(long now){
  return from+(target-from)*Math.min(1f,(now-changed)/300f);
 }
 void update(int progress,boolean cancelled){
  long now=SystemClock.uptimeMillis();
  if(target!=progress){
   from=current(now);changed=now;target=progress;
   setContentDescription("运行进度 "+progress+"%");
  }
  stopped=cancelled;invalidate();
 }
 private static void track(Canvas c,Paint p,Shader shader,float width,float height,float percent,boolean stopped){
  float radius=height/2;
  p.setShader(null);p.setColor(0x557e8594);
  c.drawRoundRect(0,0,width,height,radius,radius,p);
  if(percent<=0)return;
  p.setColor(0xffda5353);
  if(!stopped)p.setShader(shader);
  c.drawRoundRect(0,0,width*percent/100,height,radius,radius,p);
 }
 @Override protected void onDraw(Canvas c){
  if(spectrum==null)return;
  long now=SystemClock.uptimeMillis();
  boolean animate=!stopped&&android.animation.ValueAnimator.areAnimatorsEnabled();
  shift.setTranslate(animate?getWidth()*.86f*(now%2600)/2600f:0,0);
  spectrum.setLocalMatrix(shift);
  track(c,paint,spectrum,getWidth(),getHeight(),animate?current(now):target,stopped);
  if(animate&&target>0&&isShown())postInvalidateOnAnimation();
 }
 // SystemUI renders a snapshot at each progress update, never a per-frame notification.
 static Bitmap snapshot(int percent,boolean stopped){
  Bitmap image=Bitmap.createBitmap(720,16,Bitmap.Config.ARGB_8888);
  Shader colors=gradient(540);
  Matrix offset=new Matrix();
  if(android.animation.ValueAnimator.areAnimatorsEnabled())offset.setTranslate(540f*(SystemClock.uptimeMillis()%7200)/7200,0);
  colors.setLocalMatrix(offset);
  track(new Canvas(image),new Paint(Paint.ANTI_ALIAS_FLAG),colors,720,16,percent,stopped);
  return image;
 }
}
