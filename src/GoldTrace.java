package com.autocheck.app;

import android.graphics.*;
import android.graphics.drawable.Drawable;

// Thin circuit traces confined to the header gutter and the clear side of the banner.
final class GoldTrace extends Drawable {
 private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final Path wire=new Path();
 private final boolean night,banner;
 private final float unit;
 GoldTrace(boolean night,boolean banner,float density){
  this.night=night;this.banner=banner;unit=density;
  pen.setStrokeJoin(Paint.Join.ROUND);pen.setStrokeCap(Paint.Cap.ROUND);
 }
 protected void onBoundsChange(Rect b){
  if(b.isEmpty())return;
  int left=night?0xff855d23:0xffb98a3c,mid=night?0xffffde8e:0xffe8ca83;
  pen.setShader(new LinearGradient(b.left,0,b.right,0,new int[]{left,mid,left,mid},
   new float[]{0,.39f,.74f,1},Shader.TileMode.CLAMP));
 }
 private void trace(Canvas c,float from,float y,float bend,float rise,float end){
  pen.setStyle(Paint.Style.STROKE);
  wire.reset();wire.moveTo(from,y);wire.lineTo(bend,y);
  wire.lineTo(bend+Math.signum(end-from)*Math.abs(rise),y+rise);
  wire.lineTo(end,y+rise);c.drawPath(wire,pen);
  pen.setStyle(Paint.Style.FILL);c.drawCircle(end,y+rise,1.85f*unit,pen);
 }
 public void draw(Canvas c){
  Rect b=getBounds();float w=b.width(),h=b.height();
  c.save();c.translate(b.left,b.top);pen.setStrokeWidth(Math.max(1,unit*.9f));
  if(banner){
   for(int i=0;i<3;i++)trace(c,w,h*(.17f+i*.065f),w*(.89f+i*.023f),Math.min(h*.19f,w*.09f),w*(.66f+i*.047f));
   trace(c,w,h*.83f,w*.82f,-Math.min(h*.09f,w*.05f),w*.72f);
  }else{
   trace(c,0,h*.67f,w*.32f,-h*.34f,w*.52f);
   trace(c,w,h*.33f,w*.71f,h*.34f,w*.55f);
  }
  c.restore();
 }
 public void setAlpha(int value){pen.setAlpha(value);invalidateSelf();}
 public void setColorFilter(ColorFilter f){pen.setColorFilter(f);invalidateSelf();}
 public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
