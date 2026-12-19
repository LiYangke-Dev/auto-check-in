package com.autocheck.app;

import android.view.*;
import android.widget.*;
import org.json.*;

final class TaskSwipe extends FrameLayout {
 final Main m;
 final LinearLayout face;
 final String uid;
 final int width;
 float start,y,origin;
 boolean swiping;
 TaskSwipe(Main owner,LinearLayout card,int index,String id){
  super(owner);m=owner;face=card;uid=id;width=m.dp(144);
  LinearLayout tools=m.stack(true);
  m.flex(tools,m.btn("编辑",m.blue,m.pale,()->m.editor(index)));
  m.flex(tools,m.btn("删除",m.negative(),m.card,()->m.deleteTask(uid)));
  addView(tools,new FrameLayout.LayoutParams(width,-2,Gravity.END|Gravity.CENTER_VERTICAL));
  int pos=m.body.indexOfChild(face);m.body.removeView(face);
  addView(face,-1,-2);m.body.addView(this,pos,new LinearLayout.LayoutParams(-1,-2));
  face.setOnLongClickListener(v->{
   if(face.getTranslationX()!=0)return false;
   m.buzz(v);return v.startDragAndDrop(null,new View.DragShadowBuilder(v),this,0);
  });
  setOnDragListener((v,e)->{
   if(!(e.getLocalState() instanceof TaskSwipe))return false;
   switch(e.getAction()){
    case DragEvent.ACTION_DRAG_ENTERED:face.setAlpha(.65f);break;
    case DragEvent.ACTION_DRAG_EXITED:case DragEvent.ACTION_DRAG_ENDED:face.setAlpha(1);break;
    case DragEvent.ACTION_DROP:
     TaskSwipe from=(TaskSwipe)e.getLocalState();
     if(from!=this)post(()->move(from.uid));break;
   }
   return true;
  });
 }
 void move(String source){
  synchronized(Timer.class){
   JSONArray data=Timer.list(m,"tasks");int a=-1,b=-1;
   for(int i=0;i<data.length();i++){
    String id=data.optJSONObject(i).optString("uid");
    if(source.equals(id))a=i;if(uid.equals(id))b=i;
   }
   if(a<0||b<0)return;
   Object[] ordered=new Object[data.length()];
   for(int i=0;i<data.length();i++)ordered[InsightRule.destination(i,a,b)]=data.opt(i);
   JSONArray sorted=new JSONArray();
   for(Object row:ordered)sorted.put(row);
   Timer.save(m,sorted);
  }
  m.draw();
 }
 @Override public boolean onInterceptTouchEvent(MotionEvent e){
  if(e.getActionMasked()==0){
   start=e.getX();y=e.getY();origin=face.getTranslationX();swiping=false;
   if(origin<0&&start<getWidth()+origin)return true;
  }else if(e.getActionMasked()==2&&Math.abs(e.getX()-start)>Math.max(m.dp(10),Math.abs(e.getY()-y)*1.4f)){
   getParent().requestDisallowInterceptTouchEvent(true);swiping=true;return true;
  }
  return false;
 }
 @Override public boolean onTouchEvent(MotionEvent e){
  float dx=e.getX()-start;
  if(e.getActionMasked()==2){
   if(Math.abs(dx)>m.dp(8))swiping=true;
   face.setTranslationX(Math.min(0,Math.max(-width,origin+dx)));
  }
  if(e.getActionMasked()==1||e.getActionMasked()==3)
   face.animate().translationX(swiping&&origin+dx<-width*.4f?-width:0).setDuration(210).start();
  return true;
 }
}
