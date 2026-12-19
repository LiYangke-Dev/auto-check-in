package com.autocheck.app;
import android.view.accessibility.AccessibilityNodeInfo;
import android.os.SystemClock;

// Drive the APK's compiled Flow and Controls against local nodes. No device, IPC or network.
final class Monitor {
 boolean submitted,cancelled;
 void check()throws InterruptedException{if(cancelled)throw new InterruptedException();}
}
public class ReceiptReplay extends Flow {
 enum Page { SWAP, MISSING, DELAYED, UNKNOWN_RANGE, SLOW_REFRESH, SLOW_RANGE, STILL_OUTSIDE, STUCK_REFRESH, OLD, MAP, REPEAT, RELOCATE, BOTH, BLOCKED, STUCK, NEW, UNCHANGED, STALE, KEEP, LATE, FOREIGN, LOGIN }
 Page page,initial;
 long blockedAt,waitingSince=-1;
 boolean swapped;
 AccessibilityNodeInfo root;
 int backs,submits,relocations;
 boolean stuck,unchanged,stale,keep,late;
 ReceiptReplay(Page initial){
  this.initial=initial;
  active=this;pkg=Preflight.DELI;monitor=new Monitor();
  stuck=initial==Page.STUCK;unchanged=initial==Page.UNCHANGED;
  stale=initial==Page.STALE;keep=initial==Page.KEEP;late=initial==Page.LATE;
  if(initial==Page.SWAP||initial==Page.MISSING||initial==Page.DELAYED){display(Page.OLD);return;}
  display(initial==Page.UNKNOWN_RANGE||initial==Page.SLOW_REFRESH||initial==Page.SLOW_RANGE||initial==Page.STILL_OUTSIDE||initial==Page.STUCK_REFRESH?Page.OLD:initial);
 }
 void display(Page next){
  page=next;
  root=new AccessibilityNodeInfo("",null,null);
  if(next==Page.LOGIN)root.add("登录已失效",null,null);
  if(next!=Page.MAP&&next!=Page.RELOCATE&&next!=Page.BLOCKED){
   root.add("上班打卡成功","tv_status",null);
   root.add(next==Page.NEW?(stale?"05:11:22":"08:05:07"):"02:11:22","tv_time",null);
  }
  if(next==Page.OLD||next==Page.STUCK||next==Page.NEW||next==Page.FOREIGN)return;
  if(next==Page.RELOCATE||next==Page.BOTH||next==Page.KEEP){
   root.add("重新定位","tv_map_check_in",()->{relocations++;display(keep?Page.REPEAT:Page.MAP);});
  }
  root.add("我的位置",null,null);
  if(next==Page.BLOCKED)root.add("超出打卡范围",null,null);
  root.add(next!=Page.MAP&&next!=Page.BLOCKED&&next!=Page.RELOCATE?"再次打卡":"上班打卡","btn_check_in",()->{
   submits++;
   if(!unchanged&&!late)display(Page.NEW);
  });
 }
 void loading(){
  root=new AccessibilityNodeInfo("",null,null);
  root.add("已在打卡范围内",null,null);
 }
 @Override AccessibilityNodeInfo find(String re){
  AccessibilityNodeInfo found=super.find(re);
  if(initial==Page.SWAP&&!swapped&&backs==1&&found!=null&&"上班打卡".equals(label(found))){
   swapped=true;
   loading();
   root.add("重新定位","tv_map_check_in",()->{relocations++;loading();});
  }
  return found;
 }
 @Override public AccessibilityNodeInfo getRootInActiveWindow(){return root;}
 @Override public boolean performGlobalAction(int action){
  assert action==1;
  backs++;
  if(page==Page.FOREIGN){
   root=new AccessibilityNodeInfo("",null,null){
    @Override public CharSequence getPackageName(){return "other.app";}
   };
  }else if(initial==Page.SWAP){
   display(Page.MAP);
  }else if(initial==Page.MISSING||initial==Page.DELAYED){
   loading();
  }else if(initial!=Page.OLD&&initial!=Page.STUCK&&page==Page.OLD){
   display(Page.BLOCKED);blockedAt=SystemClock.now;
  }else if(!stuck)display(Page.RELOCATE);
  return true;
 }
 @Override void requireTarget()throws Exception{checkpoint();}
 @Override void launch(String name){assert name.equals("得力e+");}
 @Override String homePackage(){return "example.home";}
 @Override void pause(int delay)throws Exception{
  checkpoint();SystemClock.now+=delay;
  if(waitingSince>=0&&SystemClock.now-waitingSince>=16000&&submits==0&&
     (initial==Page.DELAYED||initial==Page.SWAP&&relocations==1))display(Page.MAP);
  if(page==Page.BLOCKED&&SystemClock.now-blockedAt>=6000){
   if(initial==Page.UNKNOWN_RANGE)display(Page.MAP);
   if(initial==Page.SLOW_REFRESH)display(Page.RELOCATE);
   if(initial==Page.SLOW_RANGE){display(Page.MAP);root.add("已在打卡范围内",null,null);}
   if(initial==Page.STUCK_REFRESH&&relocations==0&&find("重新定位")==null)
    root.add("重新定位","tv_map_check_in",()->relocations++);
  }
  if(late&&submits==1&&delay==200)display(Page.NEW);
 }
 @Override long wallNow(){
  java.util.Calendar c=java.util.Calendar.getInstance();
  c.clear();c.set(2026,0,1,8,5,7);return c.getTimeInMillis();
 }
 @Override void stage(String name){stage=name;}
 @Override void step(String message){}
 @Override void pageCheck(String p,String state,long start){
  if(backs==1&&"启动页".equals(p))waitingSince=SystemClock.now;
  if(initial==Page.MISSING&&"定位就绪".equals(p))assert SystemClock.now-waitingSince==18000;
 }
 @Override void confirmPoint(String key){}
 static void replay(Page page,int mode,int back,int relocate,int clicks,String failure)throws Exception{
  ReceiptReplay f=new ReceiptReplay(page);
  try{f.deli(mode);assert failure==null:"expected stop "+page;}
  catch(Exception ex){if(failure==null||!ex.getMessage().contains(failure))throw ex;}
  System.out.println(page+" mode="+mode+" back="+f.backs+" relocate="+f.relocations+" simulated clicks="+f.submits);
  assert f.backs==back&&f.relocations==relocate&&f.submits==clicks:page;
  assert f.monitor.submitted==(clicks==1);
  if(failure==null&&mode==0)assert f.page==Page.NEW;
 }
 public static void main(String[] args)throws Exception{
  PatternReplay.scenarios();
  replay(Page.LOGIN,0,0,0,0,"登录失效");
  replay(Page.LOGIN,6,0,0,0,"登录失效");
  replay(Page.OLD,0,1,1,1,null);
  replay(Page.OLD,6,1,1,0,null);
  replay(Page.REPEAT,0,0,0,1,null);
  replay(Page.REPEAT,6,0,0,0,null);
  replay(Page.STUCK,0,1,0,0,"上次打卡成功页");
  replay(Page.UNCHANGED,0,0,0,1,"未看到成功页");
  replay(Page.BLOCKED,0,0,0,0,"超出打卡范围");
  replay(Page.MAP,0,0,0,1,null);
  replay(Page.BOTH,0,0,1,1,null);
  replay(Page.BOTH,6,0,1,0,null);
  replay(Page.KEEP,0,0,1,1,null);
  replay(Page.STALE,0,0,0,1,"未看到成功页");
  replay(Page.LATE,0,0,0,1,null);
  replay(Page.SLOW_REFRESH,0,1,1,1,null);
  replay(Page.SLOW_REFRESH,6,1,1,0,null);
  replay(Page.SLOW_RANGE,0,1,0,1,null);
  replay(Page.UNKNOWN_RANGE,0,1,0,0,"未稳定就绪");
  replay(Page.STILL_OUTSIDE,0,1,0,0,"超出打卡范围");
  replay(Page.STUCK_REFRESH,0,1,1,0,"超出打卡范围");
  replay(Page.SWAP,0,1,1,1,null);
  replay(Page.SWAP,6,1,1,0,null);
  replay(Page.DELAYED,0,1,0,1,null);
  replay(Page.MISSING,0,1,0,0,"未稳定就绪");
  replay(Page.FOREIGN,0,1,0,0,"前台应用已变化");
 }
}
