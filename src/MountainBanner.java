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
 MountainBanner(Bitmap image,boolean night,float radius){
  this.image=image;this.night=night;this.radius=radius;
 }
 @Override protected void onBoundsChange(Rect bounds){
  dst.set(bounds);clip.reset();clip.addRoundRect(dst,radius,radius,Path.Direction.CW);
  if(bounds.isEmpty())return;
  int w=image.getWidth(),h=image.getHeight()/2-4,top=(night?image.getHeight()/2:0)+2;
  float scale=Math.max(dst.width()/w,dst.height()/h);
  int cropW=Math.round(dst.width()/scale),cropH=Math.round(dst.height()/scale);
  int x=Math.round((w-cropW)*0.72f),y=top+Math.round((h-cropH)*0.16f);
  src.set(x,y,x+cropW,y+cropH);
  wash=new LinearGradient(dst.left,0,dst.right,0,
    night?new int[]{0xa6081735,0x74091c39,0x00091c39}:new int[]{0xe3f3faff,0xc4e7f5ff,0x00e7f5ff},
    new float[]{0,.34f,.75f},Shader.TileMode.CLAMP);
 }
 @Override public void draw(Canvas c){
  c.save();c.clipPath(clip);brush.setShader(null);c.drawBitmap(image,src,dst,brush);
  brush.setShader(wash);c.drawRect(dst,brush);c.restore();
 }
 @Override public void setAlpha(int a){brush.setAlpha(a);invalidateSelf();}
 @Override public void setColorFilter(ColorFilter filter){brush.setColorFilter(filter);invalidateSelf();}
 @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
