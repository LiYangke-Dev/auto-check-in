package com.autocheck.app;
import android.app.KeyguardManager;
import android.content.SharedPreferences;
import android.graphics.Rect;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityNodeInfo;
import java.lang.reflect.Proxy;

// JVM-only system window. No credentials or physical gestures.
final class DisplayWake {
 static boolean on(android.content.Context c){return true;}
}
final class PatternReplay extends Flow {
 String scene,saved="";
 int count,firstX;
 PatternReplay(String name){scene=name;pkg="com.android.systemui";w=1200;h=2670;active=this;SystemClock.now=0;}
 @Override String layout(){return "portrait";}
 @Override public SharedPreferences getSharedPreferences(String name,int flags){
  SharedPreferences.Editor edit=(SharedPreferences.Editor)Proxy.newProxyInstance(getClass().getClassLoader(),
    new Class[]{SharedPreferences.Editor.class},(p,m,a)->{
     if(m.getName().equals("putString")){assert ROUTE.equals(a[0]);saved=(String)a[1];}
     return p;
    });
  return (SharedPreferences)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{SharedPreferences.class},
   (p,m,a)->{
    if(m.getName().equals("getInt"))return scene.equals("manual")?1:0;
    if(m.getName().equals("getString"))return saved;
    if(m.getName().equals("edit"))return edit;
    throw new AssertionError(m);
   });
 }
 @Override public AccessibilityNodeInfo getRootInActiveWindow(){
  boolean pattern=scene.equals("already")||count>0&&scene.equals("normal")||count==2&&scene.equals("retry");
  String prompt=pattern?"":count>0&&scene.equals("hint")?"绘制图案":scene.equals("clock")?"":"上滑解锁";
  String id=pattern?"lockPatternView":scene.equals("blocked")?"gxzw_icon":"keyguard_clock_view";
  return new AccessibilityNodeInfo(prompt,id,null){
   @Override public CharSequence getPackageName(){return pkg;}
   @Override public void getBoundsInScreen(Rect r){r.left=0;r.right=w;r.top=pattern?800:1800;r.bottom=2300;}
  };
 }
 @Override void requireTarget(){}
 @Override void step(String s){}
 @Override void pause(int ms){SystemClock.now+=ms;}
 @Override void gesture(int x,int y,int to,int duration){
  assert y>to&&duration==400;
  if(++count==1)firstX=x;else assert count==2&&firstX==360&&x==840;
 }
 static void run(String scene,int expected,boolean success)throws Exception{
  PatternReplay f=new PatternReplay(scene);
  try{f.preparePatternPage(new KeyguardManager(),1);assert success:scene;}
  catch(Exception ex){
   if(success||!(ex.getMessage().contains("未确认图案页")||ex.getMessage().contains("安全上滑位置")))throw ex;
  }
  assert f.count==expected:scene;
  assert f.saved.isEmpty()==(!success||expected==0):scene;
  if(scene.equals("retry")){
   f.scene="normal";f.count=0;
   f.preparePatternPage(new KeyguardManager(),1);
   assert f.firstX==840&&f.count==1;
  }
  System.out.println("pattern "+scene+" swipes="+expected);
 }
 static void scenarios()throws Exception{
  run("normal",1,true);run("retry",2,true);run("manual",1,false);
  run("hint",1,false);run("clock",1,false);run("blocked",0,false);
  run("already",0,true);run("stuck",2,false);
 }
}
