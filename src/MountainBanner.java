package com.autocheck.app;

import android.graphics.*;
import android.graphics.drawable.Drawable;

// Day and night share a horizon. Leave a small inset along the atlas seam.
final class MountainBanner extends Drawable {
 private final Bitmap image;
 private final boolean night;
 private final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
 private final Rect src=new Rect();
 private final RectF dst=new RectF();
 private final Path clip=new Path();
 private Shader wash;
 private final float radius;
 private final GoldTrace traces;
 private final ColorMatrixColorFilter monochrome;
 MountainBanner(Bitmap image,boolean night,float radius){
  this.image=image;this.night=night;this.radius=radius;
  traces=new GoldTrace(night,true,radius/19f);
  ColorMatrix matrix=new ColorMatrix();matrix.setSaturation(0);
  monochrome=new ColorMatrixColorFilter(matrix);
 }
 @Override protected void onBoundsChange(Rect bounds){
  dst.set(bounds);clip.reset();clip.addRoundRect(dst,radius,radius,Path.Direction.CW);
  if(bounds.isEmpty())return;
  traces.setBounds(bounds);
  int w=image.getWidth(),h=image.getHeight()/2-4,top=(night?image.getHeight()/2:0)+2;
  float scale=Math.max(dst.width()/w,dst.height()/h);
  int cropW=Math.round(dst.width()/scale),cropH=Math.round(dst.height()/scale);
  int x=Math.round((w-cropW)*0.72f),y=top+Math.round((h-cropH)*0.16f);
  src.set(x,y,x+cropW,y+cropH);
  wash=new LinearGradient(dst.left,0,dst.right,0,
    night?new int[]{0xf5000000,0xdf000000,0x63000000}:new int[]{0xfffff3d5,0xedfae7bc,0x69efc56f},
    new float[]{0,.48f,.94f},Shader.TileMode.CLAMP);
 }
 @Override public void draw(Canvas c){
  c.save();c.clipPath(clip);brush.setShader(null);brush.setColorFilter(monochrome);
  c.drawBitmap(image,src,dst,brush);brush.setColorFilter(null);
  brush.setShader(wash);c.drawRect(dst,brush);traces.draw(c);c.restore();
 }
 @Override public void setAlpha(int a){brush.setAlpha(a);invalidateSelf();}
 @Override public void setColorFilter(ColorFilter filter){brush.setColorFilter(filter);invalidateSelf();}
 @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
