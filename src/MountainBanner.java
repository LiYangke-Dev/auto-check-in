package com.autocheck.app;

import android.graphics.*;
import android.graphics.drawable.Drawable;

// Anchor the moon and peaks to the right while keeping the left edge readable.
final class MountainBanner extends Drawable {
 private final Bitmap image;
 private final boolean night,compact;
 private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
 private final Rect src=new Rect();
 private final RectF dst=new RectF();
 private final Path clip=new Path();
 private final float radius;
 private Shader wash;
 MountainBanner(Bitmap image,boolean night,float radius,boolean compact){
  this.image=image;this.night=night;this.radius=radius;this.compact=compact;
 }
 @Override protected void onBoundsChange(Rect bounds){
  if(bounds.isEmpty())return;
  dst.set(bounds);clip.reset();clip.addRoundRect(dst,radius,radius,Path.Direction.CW);
  int w=image.getWidth(),h=night?image.getHeight():image.getHeight()/2-4;
  float scale=Math.max(dst.width()/w,dst.height()/h);
  int cw=Math.round(dst.width()/scale),ch=Math.round(dst.height()/scale);
  int x=Math.round((w-cw)*.8f),y=Math.round((h-ch)*(compact?.67f:.18f))+(night?0:2);
  src.set(x,y,x+cw,y+ch);
  int[] shades=night?(compact?new int[]{0xf419191e,0xc318191e,0x42111417}:new int[]{0x990c0d0f,0x550c0d0f,0x020c0d0f})
                   :new int[]{0xfff6eddb,0xeef7ecd9,compact?0xb8f6eddb:0x42ffeccd};
  wash=new LinearGradient(dst.left,0,dst.right,0,shades,new float[]{0,.5f,1},Shader.TileMode.CLAMP);
 }
 @Override public void draw(Canvas canvas){
  canvas.save();canvas.clipPath(clip);
  paint.setShader(null);canvas.drawBitmap(image,src,dst,paint);
  paint.setShader(wash);canvas.drawRect(dst,paint);canvas.restore();
 }
 @Override public void setAlpha(int a){paint.setAlpha(a);invalidateSelf();}
 @Override public void setColorFilter(ColorFilter f){paint.setColorFilter(f);invalidateSelf();}
 @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
