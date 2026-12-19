package com.autocheck.app;
import android.accessibilityservice.*;
import android.view.accessibility.*;
import android.view.*;
import android.app.*;
import android.os.*;
import android.graphics.*;
import android.content.*;
import android.content.pm.*;
import android.provider.Settings;
import android.net.Uri;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Pattern;

public class Flow extends AccessibilityService {
 static volatile Flow active;
 static volatile Monitor runningMonitor;
 static boolean seenService;
 boolean boundBefore;
 static final AtomicBoolean busy=new AtomicBoolean();
 volatile String lifecycle="等待连接";
 volatile boolean retired;
 public void onAccessibilityEvent(AccessibilityEvent e){
  if(!retired&&e!=null&&e.getEventType()==AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
    &&android.text.TextUtils.equals(Preflight.DELI,e.getPackageName()))DeliState.windowSeen();
  if(!retired&&active==null){
   try{if(getServiceInfo()==null)return;}catch(RuntimeException unavailable){return;}
   connected();
  }
 }
 static boolean enhanced(Context c){return Timer.p(c).getBoolean("extraViews",false);}
 boolean reportedExtra(){
  AccessibilityServiceInfo info=getServiceInfo();
  return info!=null&&(info.flags&AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS)!=0;
 }
 boolean applyViews(boolean extra){
  try{
   AccessibilityServiceInfo info=getServiceInfo();
   if(info==null)return false;
   int bit=AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS;
   int flags=extra?info.flags|bit:info.flags&~bit;
   if(flags!=info.flags){info.flags=flags;setServiceInfo(info);}
   return reportedExtra()==extra;
  }catch(RuntimeException ex){return false;}
 }
 // Refresh a still-bound service once after several failed foreground probes.
 void refreshConnection(){
  if(this!=Access.live()||busy.get())return;
  try{
   AccessibilityServiceInfo info=getServiceInfo();
   if(info!=null){setServiceInfo(info);applyViews(enhanced(this));}
  }catch(RuntimeException ignored){}
 }
 void connected(){
  if(active==this)return;
  Report.event(this,boundBefore?7:seenService?1:0);
  seenService=true;boundBefore=true;
  if(!applyViews(enhanced(this)))Report.event(this,18);
  lifecycle="已连接";active=this;Access.changed(this,true);
  Retry.main.post(()->{if(active==this)Retry.connected(getApplicationContext());});
 }
 volatile Monitor monitor;
 volatile Retry.Ticket ticket;
 void stopRun(){Monitor m=runningMonitor;if(m!=null)m.cancel();}
 void checkpoint()throws InterruptedException{if(mockStarted&&(!MockLocation.running()||!MockLocation.mockAppAllowed(this)))throw new InterruptedException("模拟定位中断，停止操作");Retry.Ticket t=ticket;if(t!=null)t.guard();Monitor m=monitor;if(m!=null)m.check();}
 public void onInterrupt(){Report.event(this,4);if(active==this)stopRun();}
 protected void onServiceConnected(){
  super.onServiceConnected();retired=false;connected();
 }
 public boolean onUnbind(Intent i){
  retired=true;lifecycle="系统解除绑定";
  Report.event(this,2);Report.event(this,Access.selected(this)?12:5);
  if(active==this){active=null;Access.changed(this,false);}
  return super.onUnbind(i);
 }
 public void onDestroy(){Report.event(this,3);retired=true;lifecycle="服务已销毁";if(active==this){active=null;Access.changed(this,false);}if(monitor!=null&&monitor!=runningMonitor)monitor.close();super.onDestroy();}
 long stageStart;
 long[] spans;
 void measure(){
  long now=SystemClock.elapsedRealtime();
  if(spans!=null)spans[Diagnosis.stage(stage)]+=Math.max(0,now-stageStart);
  stageStart=now;
 }
 String stage="准备";
 void markStage(String name){
  measure();stage=name;Timer.p(this).edit().putInt("unfinishedStage",Diagnosis.stage(name)).apply();
 }
 void stage(String name){markStage(name);step("阶段 · "+name);}
 void pageCheck(String page,String state,long start){
  String line=Diagnosis.page(page,state,SystemClock.elapsedRealtime()-start);
  if(!line.isEmpty())step(line);
 }
 PowerManager.WakeLock screen; int w,h;String pkg;long last;StringBuilder trace;
 void step(String s){
  if(monitor!=null)monitor.update(s);
  long t=SystemClock.elapsedRealtime();
  if(trace.length()>0)trace.append("\n");
  trace.append(Timer.fmt(System.currentTimeMillis(),"HH:mm:ss")+"  +"+(t-last)+" ms  "+s);
  last=t;
 }
 void check(boolean b,String err)throws Exception{if(!b)throw new Exception(err);}
 void pause(int t)throws Exception{
  for(int left=t;left>0;left-=100){checkpoint();Thread.sleep(Math.min(100,left));}
  checkpoint();
  if(active!=this)throw disconnected();
 }
 Exception disconnected(){
  String detail=active!=null&&active!=this?"已连接新服务，旧任务停止":Access.status(this);
  return new InterruptedException("服务已断开 · "+lifecycle+" · "+detail);
 }
 static class LaunchTimeout extends Exception{
  final boolean seen;
  LaunchTimeout(String name,boolean seen){super(name+" 未稳定进入前台");this.seen=seen;}
 }
 String homePackage(){
  try{
   Intent home=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
   ResolveInfo info=getPackageManager().resolveActivity(home,PackageManager.MATCH_DEFAULT_ONLY);
   return info==null||info.activityInfo==null?"":info.activityInfo.packageName;
  }catch(RuntimeException ex){return "";}
 }
 // Record only the longest interval. A slow call can also include scheduling delays.
 static final class LaunchTiming {
  final long start=SystemClock.elapsedRealtime();
  long previous=start,longest;
  String label;
  long mark(String phase){
   long now=SystemClock.elapsedRealtime();
   if(now-previous>longest){longest=now-previous;label=phase;}
   previous=now;
   return now;
  }
 }
 void awaitForeground(String name,Intent launch,LaunchTiming timing)throws Exception{
  long start=timing.start;
  LaunchRule.Wait window=new LaunchRule.Wait(start);
  boolean waited=false;
  int retries=0;
  long lastRetryElapsed=-LaunchRule.MIN_RETRY_GAP_MS*2;
  LaunchRule.Seen last=LaunchRule.Seen.NONE;
  String home=window.expired(SystemClock.elapsedRealtime())?"":homePackage();
  timing.mark("系统检查");
  while(!window.expired(SystemClock.elapsedRealtime())){
   checkpoint();
   if(window.expired(timing.mark("系统检查")))break;
   Thread.sleep(180);
   timing.mark("轮询间隔");
   checkpoint();
   if(window.expired(timing.mark("系统检查")))break;
   if(active!=this){
    if("得力e+定位确认".equals(stage)||waited||active!=null||!Access.enabled(this))throw disconnected();
    waited=true;
    step(name+" 前台确认期间无障碍断连，等待最多 8 秒 · "+lifecycle);
    long lost=SystemClock.elapsedRealtime();
    while(active==null&&SystemClock.elapsedRealtime()-lost<8000){
     checkpoint();Thread.sleep(150);
    }
    checkpoint();
    if(active!=this)throw disconnected();
    window.recovered(SystemClock.elapsedRealtime()-lost);
    timing.previous=SystemClock.elapsedRealtime();
    step("原服务恢复，重新确认前台");
    continue;
   }
   AccessibilityNodeInfo root=getRootInActiveWindow();
   if(window.expired(timing.mark("活动窗口"))){
    window.seen|=Controls.belongs(root,pkg);
    break;
   }
   checkPermissionWindow(root);
   boolean visible=Controls.foreground(this,root);
   long sampled=timing.mark("备用窗口");
   if(window.expired(sampled)){window.seen|=visible;break;}
   if(active!=this){window.hits=0;continue;}
   if(!visible){
    LaunchRule.Seen seen=LaunchRule.classify(root==null?null:ControlRule.clean(root.getPackageName()),pkg,home);
    if(seen!=LaunchRule.Seen.TARGET&&seen!=LaunchRule.Seen.NONE)last=seen;
   }
   if(window.sample(visible,sampled)){step("已确认 "+name+" 进入前台");return;}
   if(window.seen||retries>=LaunchRule.RETRY_AT.length)continue;
   long elapsed=SystemClock.elapsedRealtime()-start;
   if(elapsed<LaunchRule.RETRY_AT[retries])continue;
   KeyguardManager keyguard=getSystemService(KeyguardManager.class);
   boolean unlocked=getSystemService(PowerManager.class).isInteractive()&&!keyguard.isDeviceLocked()&&!keyguard.isKeyguardLocked();
   if(window.expired(timing.mark("系统检查")))break;
   if(LaunchRule.retry(elapsed,lastRetryElapsed,retries,window.seen,false,unlocked)){
    checkpoint();
    if(active!=this)throw disconnected();
    if(window.expired(timing.mark("系统检查")))break;
    step("重新请求打开 "+name+"（第 "+(retries+1)+" 次）");
    if(window.expired(SystemClock.elapsedRealtime()))break;
    retries++;
    lastRetryElapsed=SystemClock.elapsedRealtime()-start;
    try{startActivity(launch);}catch(RuntimeException failed){step("重新请求打开 "+name+" 失败");}
    timing.mark("启动重试");
   }
  }
  if(active!=this)throw disconnected();
  if(window.seen)step("前台观察 · "+name+" 窗口已出现但未稳定在前台");
  else step("前台观察 · 未出现"+name+"窗口"+(last==LaunchRule.Seen.NONE?"，无前台窗口":"，前台为"+LaunchRule.label(last)));
  throw new LaunchTimeout(name,window.seen);
 }
 void gesture(int x,int y,int to,int duration)throws Exception{
  Path p=new Path();p.moveTo(x,y);if(to!=y)p.lineTo(x,to);
  checkpoint();
  java.util.concurrent.CountDownLatch done=new java.util.concurrent.CountDownLatch(1);
  AtomicBoolean completed=new AtomicBoolean();
  GestureResultCallback callback=new GestureResultCallback(){
   public void onCompleted(GestureDescription g){completed.set(true);done.countDown();}
   public void onCancelled(GestureDescription g){done.countDown();}
  };
  check(dispatchGesture(new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(p,0,duration)).build(),callback,new Handler(getMainLooper())),"系统拒绝手势");
  check(done.await(duration+2500,java.util.concurrent.TimeUnit.MILLISECONDS)&&completed.get(),"手势未完成");
  pause(150);
 }
 String label(AccessibilityNodeInfo n){return Controls.label(n);}
 Rect box(AccessibilityNodeInfo n){Rect r=new Rect();n.getBoundsInScreen(r);return r;}

 boolean front(AccessibilityNodeInfo root){return root!=null&&pkg.equals(String.valueOf(root.getPackageName()));}
 AccessibilityNodeInfo find(String re){
  return Controls.find(this,re);
 }
 static class Changed extends Exception{Changed(){this("前台应用已变化，已停止本次操作");} Changed(String message){super(message);}}
 AccessibilityNodeInfo byId(String id){
  return Controls.find(this,null,id);
 }
 void requireTarget()throws Exception{
  checkpoint();
  if(!getSystemService(PowerManager.class).isInteractive())throw new Changed("屏幕已熄灭，已停止本次操作");
  if(!Controls.foreground(this)){
   AccessibilityNodeInfo current=getRootInActiveWindow();
   if(current==null||front(current))throw new Changed("目标窗口暂时不可读，已停止本次操作");
   throw new Changed();
  }
  if(!"com.android.systemui".equals(pkg))check(!getSystemService(KeyguardManager.class).isDeviceLocked(),"屏幕重新锁定，已停止后续操作");
 }
 void tap(int x,int y)throws Exception{
  requireTarget();
  gesture(x,y,y,60);
 }
 void hit(AccessibilityNodeInfo n)throws Exception{
  requireTarget();
  check(n!=null&&n.refresh()&&Controls.usable(n,pkg)&&n.isEnabled(),"按钮不可用");
  AccessibilityNodeInfo button=Controls.clickable(this,n);
  if(button!=null){
   requireTarget();
   if(button.performAction(AccessibilityNodeInfo.ACTION_CLICK)){step("已请求控件点击");return;}
  }
  Rect r=box(n);
  check(r.intersect(new Rect(0,0,w,h))&&!r.isEmpty(),"控件越界");
  step("控件不支持直接点击，使用识别到的位置");tap(r.centerX(),r.centerY());
 }
 final java.util.HashMap<String,String> learned=new java.util.HashMap<>();
 int calibrated;
 void confirmPoint(String key)throws Exception{
  String point=learned.remove(key);
  if(point==null)return;
  requireTarget();
  if(ControlSettings.save(this,key,point)){
   calibrated++;step("已识别 · "+ControlSettings.titles[ControlSettings.index(key)]);
  }
 }
 void hitRelocate(AccessibilityNodeInfo n)throws Exception{
  learned.remove("relocate");
  String point=ControlSettings.sample(this,"relocate",n);
  hit(n);
  if(point!=null)learned.put("relocate",point);
 }
 AccessibilityNodeInfo digit(char digit){
  return Controls.find(this,Pattern.quote(String.valueOf(digit)),"key"+digit,"key_"+digit,"digit_"+digit,"keyguard_digit_"+digit,"num_pad_key_"+digit,"number_"+digit);
 }

 AccessibilityNodeInfo waitFor(String re,int ms)throws Exception{
  long end=SystemClock.elapsedRealtime()+ms;
  do{
   if(Preflight.DELI.equals(pkg))guardPage();
   AccessibilityNodeInfo n=find(re);if(n!=null)return n;
   pause(120);
  }while(SystemClock.elapsedRealtime()<end);
  return null;
 }
 AccessibilityNodeInfo need(String re,int ms,String what)throws Exception{
  long start=SystemClock.elapsedRealtime();
  AccessibilityNodeInfo n;
  try{n=waitFor(re,ms);}
  catch(Exception ex){pageCheck(what,"中断",start);throw ex;}
  pageCheck(what,n==null?"超时":"已识别",start);
  check(n!=null,"等待"+what+"超时");return n;
 }
 void pressPinKey(int x,int y,int index)throws Exception{
  Path point=new Path();point.moveTo(x,y);
  java.util.concurrent.CountDownLatch done=new java.util.concurrent.CountDownLatch(1);
  AtomicBoolean completed=new AtomicBoolean();
  GestureResultCallback callback=new GestureResultCallback(){
   public void onCompleted(GestureDescription g){completed.set(true);done.countDown();}
   public void onCancelled(GestureDescription g){done.countDown();}
  };
  GestureDescription g=new GestureDescription.Builder()
      .addStroke(new GestureDescription.StrokeDescription(point,0,95)).build();
  String prefix="锁屏按键";
  checkpoint();
  check(dispatchGesture(g,callback,new Handler(getMainLooper())),prefix+"被系统拒绝");
  check(done.await(2,java.util.concurrent.TimeUnit.SECONDS),prefix+"等待超时");
  check(completed.get(),prefix+"被取消");
 }
 AccessibilityNodeInfo patternNode(AccessibilityNodeInfo n,int depth){
  if(n==null||depth>35)return null;
  if(Controls.usable(n,pkg)&&String.valueOf(n.getClassName()).endsWith("LockPatternView"))return n;
  for(int i=0;i<n.getChildCount();i++){AccessibilityNodeInfo found=patternNode(n.getChild(i),depth+1);if(found!=null)return found;}
  return null;
 }
 AccessibilityNodeInfo patternView(){
  AccessibilityNodeInfo view=Controls.find(this,null,"lockPatternView","lock_pattern_view","keyguard_pattern_view","colorLockPatternView");
  if(view==null)for(AccessibilityNodeInfo root:Controls.roots(this)){
   view=patternNode(root,0);if(view!=null)break;
  }
  if(view==null)view=find("(?i).*(?:图案区域|Pattern area).*");
  return view;
 }
 boolean patternHint(){
  return find("(?i).*(?:绘制图案|解锁图案|绘制解锁图形|绘制图形|Draw pattern).*")!=null;
 }
 void swipeLockScreen(int style,boolean slideOnly)throws Exception{
  int x=UnlockRule.swipeX(w);
  if(slideOnly&&style==2)gesture(x,h*88/100,h*8/100,270);
  else gesture(x,h*85/100,h*(style==2?12:style==3?46:25)/100,400);
 }
 static final String ROUTE="patternRouteV1";
 static final String UNLOCK_PROMPT="(?i).*(?:上滑解锁|向上滑动解锁|上滑打开|向上滑动以解锁|Swipe up to unlock).*";
 String layout()throws Exception{
  Display display=getSystemService(WindowManager.class).getDefaultDisplay();
  Point size=new Point();display.getRealSize(size);
  check(size.x==w&&size.y==h&&w<h,"屏幕布局已变化，停止上滑");
  return w+"x"+h+":"+display.getRotation()+":"+Build.FINGERPRINT.hashCode();
 }
 void avoidButtons(AccessibilityNodeInfo n,UnlockRule.Routes routes,int depth,int[] count)throws Exception{
  if(n==null)return;
  check(depth<=40&&++count[0]<=512,"锁屏控件过多，停止上滑");
  if(count[0]%32==0)checkpoint();
  if(Controls.usable(n,pkg)){
   Rect r=box(n);
   String id=String.valueOf(n.getViewIdResourceName()).toLowerCase(java.util.Locale.ROOT);
   if(id.matches(".*(fingerprint|gxzw|udfps|shortcut|affordance|flashlight|camera_button).*")||
      n.isClickable()&&r.height()<h/3)routes.avoid(r.left,r.top,r.right,r.bottom);
  }
  for(int i=0;i<n.getChildCount();i++)avoidButtons(n.getChild(i),routes,depth+1,count);
 }
 int safePath(int preferred,int previous)throws Exception{
  UnlockRule.Routes routes=new UnlockRule.Routes(w,h);
  for(AccessibilityWindowInfo window:getWindows()){
   Rect r=new Rect();window.getBoundsInScreen(r);
   if(r.height()<h/3)routes.avoid(r.left,r.top,r.right,r.bottom);
  }
  AccessibilityNodeInfo root=getRootInActiveWindow();
  check(front(root),"锁屏首页已变化，停止上滑");
  avoidButtons(root,routes,0,new int[1]);
  return routes.choose(preferred,previous);
 }
 boolean explicitHome(KeyguardManager k)throws Exception{
  checkpoint();
  if(!k.isKeyguardLocked()||!k.isDeviceLocked()||!DisplayWake.on(this)||!front(getRootInActiveWindow()))return false;
  checkCredentialPage();
  return patternView()==null&&!patternHint()&&digit('0')==null&&digit('8')==null&&find(UNLOCK_PROMPT)!=null;
 }
 void patternSwipe(KeyguardManager k,int selected,long homeStart)throws Exception{
  SharedPreferences prefs=Timer.p(this);
  boolean auto=prefs.getInt("swipe",0)==0;
  String layout=layout();
  UnlockRule.Learned learned=auto?UnlockRule.Learned.read(prefs.getString(ROUTE,""),layout):null;
  int style=learned==null?selected:learned.style;
  int previous=0;
  for(int attempt=0;attempt<2;attempt++){
   int path=safePath(learned==null?30:learned.percent,previous);
   if(path==0){step("未找到安全上滑位置，已停止");throw new Exception("未找到安全上滑位置，已停止");}
   checkCredentialPage();
   if(patternView()!=null||patternHint())return;
   check(digit('0')==null&&digit('8')==null,"当前为数字键盘，停止上滑");
   if(attempt==0)check(SystemClock.elapsedRealtime()-homeStart<UnlockRule.HOME_WAIT_MS,"锁屏首页确认超时，未上滑");
   else if(!explicitHome(k)){
    if(patternView()!=null||patternHint())return;
    throw new Exception("锁屏首页已变化，取消备用上滑");
   }
   check(layout.equals(layout())&&front(getRootInActiveWindow())&&DisplayWake.on(this)
    &&k.isKeyguardLocked()&&k.isDeviceLocked(),"锁屏状态已变化，停止上滑");
   gesture(w*path/100,h*85/100,h*(style==2?12:style==3?46:25)/100,400);
   step(attempt==0?"锁屏上滑手势完成":"锁屏换侧上滑完成");
   long start=SystemClock.elapsedRealtime();
   boolean mayRetry=auto&&attempt==0;
   while(UnlockRule.patternInTime(SystemClock.elapsedRealtime()-start)){
    checkpoint();
    if(!k.isKeyguardLocked()&&!k.isDeviceLocked())return;
    check(k.isKeyguardLocked()&&k.isDeviceLocked()&&DisplayWake.on(this),"锁屏状态已变化");
    if(!front(getRootInActiveWindow())){mayRetry=false;pause(120);continue;}
    checkCredentialPage();
    AccessibilityNodeInfo node=patternView();
    if(node!=null){
     long delay=SystemClock.elapsedRealtime()-start;
     check(UnlockRule.patternInTime(delay),"等待图案控件超时");
     pause(300);
     check(layout.equals(layout())&&k.isKeyguardLocked()&&k.isDeviceLocked()&&front(getRootInActiveWindow()),"锁屏状态已变化");
     checkCredentialPage();
     AccessibilityNodeInfo stable=patternView();
     if(stable==null){mayRetry=false;continue;}
     Rect bounds=box(stable);
     if(auto&&bounds.width()>w/4&&bounds.height()>h/8&&new Rect(0,0,w,h).contains(bounds))
      prefs.edit().putString(ROUTE,new UnlockRule.Learned(path,style,(int)delay).encode(layout)).apply();
     step("已确认图案页");return;
    }
    if(patternHint())mayRetry=false;
    if(mayRetry&&SystemClock.elapsedRealtime()-start>=UnlockRule.retryAfter(learned)){
     mayRetry=false;
     boolean first=explicitHome(k);
     long sample=SystemClock.elapsedRealtime();
     if(first){
      pause(250);
      boolean second=explicitHome(k);
      long now=SystemClock.elapsedRealtime();
      if(UnlockRule.patternInTime(now-start)&&UnlockRule.retrySwipe(auto,attempt,first,second,now-sample)){
       previous=path;style=style==2?1:2;break;
      }
     }
    }
    pause(120);
   }
   if(previous==0||attempt==1)break;
  }
  step("等待图案控件超时");
  throw new Exception("上滑后未确认图案页，未输入图案");
 }
 void preparePatternPage(KeyguardManager k,int style)throws Exception{
  long start=SystemClock.elapsedRealtime();
  UnlockRule.HomeSamples home=new UnlockRule.HomeSamples();
  boolean observed=false;
  while(true){
   checkpoint();
   boolean locked=k.isKeyguardLocked()&&k.isDeviceLocked();
   boolean on=DisplayWake.on(this),system=front(getRootInActiveWindow());
   long elapsed=SystemClock.elapsedRealtime()-start;
   check(elapsed<UnlockRule.HOME_WAIT_MS,observed?"未识别系统锁屏首页，未上滑":"亮屏后系统锁屏窗口未就绪，未上滑");
   if(!UnlockRule.settled(elapsed,locked,on,system)){
    home.sample(elapsed,false);
    pause(120);continue;
   }
   checkCredentialPage();
   if(patternView()!=null||patternHint()){step("已在图案页，跳过上滑");return;}
   check(digit('0')==null||digit('8')==null,"当前为数字键盘，停止图案检测");
   // 系统窗口可能先于锁屏首页控件出现。只重复观察，不重复滑动。
   boolean visible=Controls.find(this,"(?i).*(?:上滑解锁|向上滑动|上滑打开|Swipe up).*","keyguard_status_view","keyguard_clock_container","keyguard_bottom_area","keyguard_indication_text","keyguard_clock_view","keyguard_status_bar")!=null;
   if(!observed&&!visible)step("等待锁屏首页控件");
   observed=true;
   if(home.sample(SystemClock.elapsedRealtime()-start,visible))break;
   pause(160);
  }
  checkCredentialPage();
  if(patternView()!=null||patternHint()){step("已在图案页，跳过上滑");return;}
  check(digit('0')==null||digit('8')==null,"当前为数字键盘，停止图案检测");
  requireTarget();
  check(k.isKeyguardLocked()&&k.isDeviceLocked()&&DisplayWake.on(this)&&front(getRootInActiveWindow()),"锁屏状态已变化");
  check(SystemClock.elapsedRealtime()-start<UnlockRule.HOME_WAIT_MS,"锁屏首页确认超时，未上滑");
  patternSwipe(k,style,start);
 }
 void probePatternPage()throws Exception{
  KeyguardManager k=getSystemService(KeyguardManager.class);
  check(!DisplayWake.on(this),"请先熄屏再检测");
  screen=DisplayWake.acquire(this,this::pause,this::step);
  android.util.Log.i("AutoCheckInProbe","display-on");
  check(stablePatternLock(k),"未进入密码锁定");
  pkg="com.android.systemui";
  SharedPreferences prefs=Timer.p(this);
  int choice=prefs.getInt("swipe",0);
  preparePatternPage(k,choice==0?prefs.getInt("lastSwipe",1):choice);
  android.util.Log.i("AutoCheckInProbe","page-prepared");
  awaitPattern(k);
  android.util.Log.i("AutoCheckInProbe","pattern-view-confirmed");
  step("已识别图案控件，检测结束，未输入");
 }
 void checkCredentialPage()throws Exception{
  requireTarget();
  check(find(SafetyRule.OTHER_CREDENTIAL)==null,"检测到 SIM 卡或其他认证页，已停止输入");
 }
 boolean stablePatternLock(KeyguardManager k)throws Exception{
  long end=SystemClock.elapsedRealtime()+1500;
  UnlockRule.LockSamples samples=new UnlockRule.LockSamples();
  while(SystemClock.elapsedRealtime()<end){
   checkpoint();
   UnlockRule.LockState state=samples.sample(k.isKeyguardLocked(),k.isDeviceLocked());
   if(SystemClock.elapsedRealtime()>=end)break;
   if(state!=UnlockRule.LockState.UNSTABLE)return state==UnlockRule.LockState.LOCKED;
   pause(120);
  }
  step("锁屏状态未稳定");
  throw new Exception("锁屏状态未稳定，已停止本次解锁");
 }
 AccessibilityNodeInfo awaitPattern(KeyguardManager k)throws Exception{
  long start=SystemClock.elapsedRealtime();
  while(UnlockRule.patternInTime(SystemClock.elapsedRealtime()-start)){
   checkpoint();
   check(k.isKeyguardLocked()&&k.isDeviceLocked(),"锁屏状态已变化");
   AccessibilityNodeInfo view=patternView();
   if(!UnlockRule.patternInTime(SystemClock.elapsedRealtime()-start))break;
   if(view!=null)return view;
   pause(120);
  }
  step(patternHint()?"已出现图案提示，但系统未提供图案控件":"等待图案控件超时，未识别图案页");
  throw new Exception("未确认图案锁屏，未执行图案手势");
 }
 void drawPattern(KeyguardManager k)throws Exception{
  SharedPreferences prefs=Timer.p(this);
  check(!prefs.getBoolean("unlockBlocked",false),"解锁已暂停，请重新配置解锁方式");
  check(w<h,"图案解锁请使用竖屏");
  requireTarget();check(k.isKeyguardLocked()&&k.isDeviceLocked(),"锁屏状态已变化");
  checkCredentialPage();
  float[] grid=UnlockRule.grid(prefs.getString("patternGrid",""));
  float left,top,right,bottom;
  AccessibilityNodeInfo view=awaitPattern(k);
  checkCredentialPage();
  check(digit('0')==null||digit('8')==null,"当前为数字键盘，停止图案输入");
  if(grid!=null){
   left=grid[0]*w/100;top=grid[1]*h/100;right=grid[2]*w/100;bottom=grid[3]*h/100;
  }else{
   Rect r=box(view);
   check(r.width()>w/4&&r.height()>h/8&&new Rect(0,0,w,h).contains(r),"九宫格位置异常，请校准");
   left=r.left+r.width()/6f;right=r.right-r.width()/6f;
   top=r.top+r.height()/6f;bottom=r.bottom-r.height()/6f;
  }
  String value=Vault.getPattern(this);
  Path path=new Path();
  for(int i=0;i<value.length();i++){
   int index=value.charAt(i)-'1';
   float x=left+(right-left)*(index%3)/2f,y=top+(bottom-top)*(index/3)/2f;
   if(i==0)path.moveTo(x,y);else path.lineTo(x,y);
  }
  checkpoint();checkCredentialPage();
  check(view.refresh()&&Controls.usable(view,pkg),"图案控件已变化，已停止输入");
  check(k.isKeyguardLocked()&&k.isDeviceLocked(),"锁屏状态已变化");
  check(prefs.edit().putBoolean("unlockBlocked",true).commit(),"无法保存解锁状态");
  java.util.concurrent.CountDownLatch done=new java.util.concurrent.CountDownLatch(1);
  AtomicBoolean completed=new AtomicBoolean();
  GestureResultCallback callback=new GestureResultCallback(){
   public void onCompleted(GestureDescription g){completed.set(true);done.countDown();}
   public void onCancelled(GestureDescription g){done.countDown();}
  };
  step("执行九宫格连线");
  GestureDescription g=new GestureDescription.Builder()
   .addStroke(new GestureDescription.StrokeDescription(path,0,Math.max(800,value.length()*150))).build();
  check(dispatchGesture(g,callback,new Handler(getMainLooper())),"系统拒绝图案手势，请重新配置");
  check(done.await(5,java.util.concurrent.TimeUnit.SECONDS)&&completed.get(),"图案手势未完成，请重新配置");
  for(int i=0;i<35&&(k.isKeyguardLocked()||k.isDeviceLocked());i++)pause(150);
  check(!k.isKeyguardLocked()&&!k.isDeviceLocked(),"图案解锁未成功，已暂停自动尝试，请核对图案和校准");
  prefs.edit().remove("unlockBlocked").apply();step("已确认图案解锁成功");
 }
 void slideOnly(KeyguardManager k,int choice)throws Exception{
  int style=choice==0?Timer.p(this).getInt("slideStyle",1):choice;
  for(int attempt=0;attempt<(choice==0?2:1);attempt++){
   if(attempt==1)style=style==2?1:2;
   for(int i=0;i<12&&k.isKeyguardLocked()&&!front(getRootInActiveWindow());i++)pause(120);
   if(!k.isKeyguardLocked()&&!k.isDeviceLocked())return;
   checkpoint();
   check(SafetyRule.canSlide(k.isKeyguardLocked(),k.isKeyguardSecure(),k.isDeviceLocked(),
     DisplayWake.on(this),front(getRootInActiveWindow())),"未确认无密码系统锁屏，已停止滑动");
   step(attempt==0?"滑动解锁":"仍在无密码锁屏，尝试备用上滑");
   swipeLockScreen(style,true);
   // 首滑常被刚亮屏的锁屏吞掉；首滑后只等约 0.9 秒就发备用上滑，备用后仍等 2.1 秒确认。
   for(int i=0;i<SafetyRule.swipeSettle(attempt)&&(k.isKeyguardLocked()||k.isDeviceLocked());i++)pause(150);
   if(!k.isKeyguardLocked()&&!k.isDeviceLocked()){
    if(choice==0)Timer.p(this).edit().putInt("slideStyle",style).apply();
    step("已确认滑动解锁");return;
   }
  }
  throw new Exception("滑动后仍在锁屏，请核对系统锁屏和上滑距离");
 }
 void wake(boolean unlock)throws Exception{
  SharedPreferences prefs=Timer.p(this);
  screen=DisplayWake.acquire(this,this::pause,this::step);
  if(!unlock)return;
  KeyguardManager k=getSystemService(KeyguardManager.class);
  String mode=UnlockSettings.mode(this);
  boolean pattern="pattern".equals(mode);
  if(pattern?stablePatternLock(k):(k.isKeyguardLocked()||k.isDeviceLocked())){
   check(!prefs.getBoolean("unlockBlocked",false),"解锁已暂停，请重新配置解锁方式");
   if("manual".equals(mode)){
    step("请手动解锁，最多等待 30 秒");
    for(int i=0;i<150&&(k.isKeyguardLocked()||k.isDeviceLocked());i++)pause(200);
    check(!k.isKeyguardLocked()&&!k.isDeviceLocked(),"等待手动解锁超时");return;
   }
   pkg="com.android.systemui";
   int choice=prefs.getInt("swipe",0),style=choice==0?prefs.getInt("lastSwipe",1):choice;
   if("swipe".equals(mode)){slideOnly(k,choice);return;}
   boolean swiped=false;
   if(pattern)preparePatternPage(k,style);
   else if(k.isKeyguardLocked()&&(digit('0')==null||digit('8')==null)){
    swipeLockScreen(style,false);swiped=true;pause(1300);
   }
   if(pattern){
    if(stablePatternLock(k))drawPattern(k);
    return;
   }
   if(k.isKeyguardLocked()&&k.isDeviceLocked()){
    check("pin".equals(mode),"解锁方式不可用，请重新选择");
    if(choice==0&&swiped&&digit('0')==null&&digit('8')==null&&front(getRootInActiveWindow())){
     style=style==2?1:2;
     swipeLockScreen(style,false);pause(1300);
     if(!k.isKeyguardLocked()&&!k.isDeviceLocked())return;
    }
    String pin=Vault.get(this);
    check(RunType.validPin(pin),"请重新设置本机数字密码");
    long keyboardEnd=SystemClock.elapsedRealtime()+3500;
    while((digit('0')==null||digit('8')==null)&&SystemClock.elapsedRealtime()<keyboardEnd)pause(120);
    pause(600);
    checkCredentialPage();
    for(char d='0';d<='9';d++)check(digit(d)!=null,"未识别系统数字键盘");
    if(swiped&&choice==0)prefs.edit().putInt("lastSwipe",style).apply();
    step("数字键盘已就绪");
    try{
     for(int i=0;i<pin.length();i++){
      if(!k.isKeyguardLocked()||!k.isDeviceLocked())break;
      AccessibilityNodeInfo key=digit(pin.charAt(i));
      check(key!=null&&key.isEnabled()&&key.isVisibleToUser(),"锁屏按键不可用");
      Rect r=box(key);
      check(r.centerX()>0&&r.centerX()<w&&r.centerY()>0&&r.centerY()<h,"数字键位置异常");
      if(i==pin.length()-1)pause(180);
      if(!k.isKeyguardLocked()||!k.isDeviceLocked())break;
      check(Controls.foreground(this),"锁屏键盘已离开前台");
      checkCredentialPage();
      AccessibilityNodeInfo control=Controls.clickable(this,key);
      if(control==null||!control.performAction(AccessibilityNodeInfo.ACTION_CLICK))pressPinKey(r.centerX(),r.centerY(),i+1);

      if(i<pin.length()-1)pause(350);
     }
     if(prefs.getInt("enter",0)==1){
      pause(450);
      if(k.isKeyguardLocked()&&k.isDeviceLocked()){
       checkCredentialPage();
       AccessibilityNodeInfo enter=byId("key_enter");
       if(enter==null)enter=byId("keyguard_enter");
       if(enter==null)enter=find("确认|确定|Enter|Done|OK");
       check(enter!=null,"未识别系统确认键");hit(enter);
      }
     }
    }catch(Exception error){
     checkpoint();
     if(k.isDeviceLocked()){
      Timer.p(this).edit().remove("pin").remove("iv").commit();
      throw new Exception(error.getMessage()+"，已清除保存的密码，未重试");
     }
    }
    pause(900);
   }
  }
  for(int i=0;i<20&&(k.isKeyguardLocked()||k.isDeviceLocked());i++)pause(150);
  if(k.isKeyguardLocked()||k.isDeviceLocked()){
   if("pin".equals(UnlockSettings.mode(this))&&prefs.contains("pin")){
    prefs.edit().remove("pin").remove("iv").apply();
    throw new Exception("未确认解锁，已清除本机保存的密码以防重复尝试");
   }
   throw new Exception("未确认解锁，请核对系统锁屏及解锁方式");
  }
  step("已确认解锁");
 }
 String resolve(String name)throws Exception{
  PackageManager pm=getPackageManager();
  String known=Preflight.DELI;
  if(!known.isEmpty()&&pm.getLaunchIntentForPackage(known)!=null)return known;
  throw new Exception("找不到 "+name);
 }

 void launch(String name)throws Exception{
  pkg=resolve(name);
  Intent i=getPackageManager().getLaunchIntentForPackage(pkg);check(i!=null,"无法启动 "+name);
  i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
  checkpoint();
  LaunchTiming timing=new LaunchTiming();
  long start=timing.start;
  try{
   startActivity(i);
   timing.mark("启动请求");
   step("已请求打开 "+name+"，等待前台稳定");
   awaitForeground(name,i,timing);
   pageCheck(name+"前台","已识别",start);
  }catch(Exception ex){
   boolean timeout=ex instanceof LaunchTimeout||(name+" 未稳定进入前台").equals(ex.getMessage());
   boolean seen=!(ex instanceof LaunchTimeout)||((LaunchTimeout)ex).seen;
   pageCheck(name+"前台",timeout?"超时":"中断",start);
   if(timeout&&timing.label!=null)step("前台耗时 · "+timing.label+" · "+Math.min(9999999,timing.longest)+" ms");
   if(timeout)throw new Exception(BackgroundGuide.timeout(Build.MANUFACTURER,Build.BRAND,seen),ex);
   throw ex;
  }
 }
 void checkPermissionWindow()throws Exception{
  checkPermissionWindow(getRootInActiveWindow());
 }
 void checkPermissionWindow(AccessibilityNodeInfo root)throws Exception{
  if(root!=null&&SafetyRule.permissionWindow(String.valueOf(root.getPackageName())))
   throw new Exception("更新或权限弹窗，请手动处理后重试");
 }
 void guardPage()throws Exception{
  check(!splashVisible(),"页面有启动广告遮挡，已停止操作");
 }
 boolean splashVisible()throws Exception{
  checkPermissionWindow();
  requireTarget();
  if(find(SafetyRule.SPLASH)!=null)return true;
  if(find(SafetyRule.LOGIN)!=null){
   Timer.p(this).edit().remove("loginChecked").apply();
   throw new Exception("登录失效，请重新登录得力e+并核验");
  }
  check(find(SafetyRule.DIALOG)==null,"更新或权限弹窗，请手动处理后重试");
  return false;
 }
 AccessibilityNodeInfo awaitPage()throws Exception{
  long start=SystemClock.elapsedRealtime(),end=start+SafetyRule.PAGE_WAIT;
  int attempts=0;
  boolean waitingAd=false;
  while(true){
   boolean ad=splashVisible();
   AccessibilityNodeInfo node=ad?null:find("我的位置|重新定位|已在打卡范围内|"+ok);
   if(node!=null){
    pause(350);
    ad=splashVisible();
    node=ad?null:find("我的位置|重新定位|已在打卡范围内|"+ok);
    if(node!=null){
     Timer.p(this).edit().putLong("loginChecked",System.currentTimeMillis()).apply();
     pageCheck("启动页","已识别",start);
     return node;
    }
   }
   if(ad){
    if(!waitingAd){
     step("启动广告 · 等待自动结束");
     waitingAd=true;end=start+SafetyRule.SLOW_PAGE_WAIT;
    }
    check(SystemClock.elapsedRealtime()<end,"启动广告未结束，已停止操作");
    pause(300);continue;
   }
   boolean startup=find(SafetyRule.LAUNCH)!=null;
   boolean workbench=find(SafetyRule.WORKBENCH)!=null;
   long wait=SafetyRule.waitMs(startup,workbench);
   if(wait>SafetyRule.PAGE_WAIT)end=start+wait;
   if(SystemClock.elapsedRealtime()>=end){
    pageCheck("启动页","超时",start);
    check(SafetyRule.retry(startup,attempts),"未知或超时页面，已安全停止");
    attempts++;waitingAd=false;step("启动页长时间无进展，重新打开一次");
    launch("得力e+");start=SystemClock.elapsedRealtime();end=start+SafetyRule.PAGE_WAIT;
   }
   pause(300);
  }
 }
 // Only a fresh run may navigate away from a receipt. Receipt verification never enters here.
 static final class PreviousReceipt extends Exception{
  PreviousReceipt(){super("仍停留在上次打卡成功页，未提交");}
 }
 String priorReceipt;
 long submittedAt;
 long wallNow(){return System.currentTimeMillis();}
 boolean freshReceipt(String stamp){
  return submittedAt>0&&SafetyRule.newReceipt(priorReceipt,stamp)
   &&SafetyRule.receiptInWindow(submittedAt,wallNow(),stamp);
 }
 void prepare(int mode)throws Exception{
  launch("得力e+");
  LocationPass pass=new LocationPass();
  while(true){
   try{location();readyLocation(pass);return;}
   catch(PreviousReceipt old){
    if(!SafetyRule.canLeaveReceipt(mode,ticket!=null&&ticket.verify,monitor==null||monitor.submitted,pass.returned))throw old;
    pass.returned=true;
    leaveReceipt();
   }
  }
 }
 void leaveReceipt()throws Exception{
  guardPage();
  AccessibilityNodeInfo receipt=find(ok);
  if(receipt==null)return;
  int window=receipt.getWindowId();
  String stamp=resultTime();
  pause(400);guardPage();
  AccessibilityNodeInfo current=find(ok);
  if(current==null)return;
  check(active==this&&Preflight.DELI.equals(pkg)&&current.getWindowId()==window
   &&java.util.Objects.equals(stamp,resultTime()),"成功页正在变化，未提交");
  AccessibilityNodeInfo root=getRootInActiveWindow();
  check(front(root)&&root.getWindowId()==window&&current.refresh()&&Controls.usable(current,pkg)
   &&label(current).matches(ok),"未确认得力e+成功页，未提交");
  priorReceipt=stamp;
  checkpoint();
  check(performGlobalAction(GLOBAL_ACTION_BACK),"无法返回考勤页，未提交");
  step("本轮尚未提交 · 已从上次成功页请求返回");
  String home=homePackage();
  long end=SystemClock.elapsedRealtime()+4000;
  while(SystemClock.elapsedRealtime()<end){
   pause(300);
   if(active!=this)throw disconnected();
   AccessibilityNodeInfo next=getRootInActiveWindow();
   if(next==null)continue;
   if(front(next)){
    if(find(ok)==null)return;
    continue;
   }
   String name=ControlRule.clean(next.getPackageName());
   if(!getPackageName().equals(name)&&LaunchRule.classify(name,pkg,home)!=LaunchRule.Seen.HOME)throw new Changed();
   pause(300);
   check(active==this&&Controls.belongs(getRootInActiveWindow(),name)&&DisplayWake.on(this)
    &&!getSystemService(KeyguardManager.class).isKeyguardLocked(),"返回后前台已变化，未提交");
   launch("得力e+");return;
  }
  throw new PreviousReceipt();
 }
 AccessibilityNodeInfo pointNode(String key){
  switch(key){
   case "relocate":return Controls.find(this,"重新定位","tv_map_check_in");
   default:return null;
  }
 }
 AccessibilityNodeInfo observe(String key)throws Exception{
  requireTarget();
  String lastPoint=null;
  for(int i=0;i<7;i++){
   if(i>0){pause(300);requireTarget();}
   AccessibilityNodeInfo n=pointNode(key);
   String point=ControlSettings.sample(this,key,n);
   if(point!=null&&point.equals(lastPoint)){
    if("relocate".equals(key)&&!"重新定位".equals(label(n)))return null;
    learned.put(key,point);
    return n;
   }
   lastPoint=point;
  }
  return null;
 }
 void calibrateControls()throws Exception{
  check(w<h&&DisplayWake.on(this)&&!getSystemService(KeyguardManager.class).isKeyguardLocked(),"请在解锁后竖屏检测");
  markStage("得力e+定位确认");
  try{
   launch("得力e+");awaitPage();
   if(find("重新定位")!=null&&observe("relocate")!=null)confirmPoint("relocate");
   else step("未显示可识别的重新定位控件，保留上次检测记录");
  }catch(Exception ex){
   checkpoint();
   if(active!=this||ex instanceof Changed||ex instanceof InterruptedException)throw ex;
   step("得力e+未完成 · "+ex.getMessage());
  }
  step("本次已识别 "+calibrated+" / 1 项");
  check(calibrated>0,"未确认按钮，请打开得力e+定位页后重试，或尝试增强模式");
 }
 String ok="(?:上班|下班)?打卡成功[！!。]?",action=SafetyRule.REPEAT_BUTTON+"|(?:上班|下班)?打卡(?:\\s*[0-9]{1,2}:[0-9]{2}(?::[0-9]{2})?)?";
 static final String RANGE_BAD=SafetyRule.OUTSIDE+"|"+SafetyRule.LOCATING;
 static final class LocationPass {
  boolean returned,relocated;
 }
 boolean relocateIfVisible(LocationPass pass)throws Exception{
  if(!pass.relocated&&find("重新定位")!=null){
   guardPage();
   AccessibilityNodeInfo relocate=find("重新定位");
   if(relocate==null||!"重新定位".equals(label(relocate))||!relocate.isEnabled())return false;
   AccessibilityNodeInfo repeat=repeatButton();
   if(repeat!=null){
    AccessibilityNodeInfo repeatTarget=Controls.clickable(this,repeat);
    check(repeatTarget!=null&&!repeatTarget.equals(Controls.clickable(this,relocate)),
     "重新定位与再次打卡控件无法区分，未提交");
   }
   if(repeat==null){
    AccessibilityNodeInfo punch=punchButton();
    if(punch!=null){
     AccessibilityNodeInfo target=Controls.clickable(this,punch);
     check(target!=null&&!target.equals(Controls.clickable(this,relocate)),"重新定位与打卡控件无法区分，未提交");
    }
   }
   check(!receiptBlocks()&&monitor!=null&&!monitor.submitted,"页面已变化，停止重新定位");
   pass.relocated=true;
   step("点击重新定位");hitRelocate(relocate);
   return true;
  }
  return false;
 }
 void location()throws Exception{
  AccessibilityNodeInfo item=awaitPage();
  if(label(item).matches(ok)||find(ok)!=null){
   // Some layouts keep the previous receipt beside a new, explicit repeat action.
   String previous=resultTime();
   if(previous==null||repeatButton()==null||find("我的位置|已在打卡范围内")==null)throw new PreviousReceipt();
   priorReceipt=previous;
   step("已识别再次打卡入口，重新检查定位");
  }
  // The map and action button can be replaced independently during a refresh.
  // Verify both within the same bounded wait, including an initially absent button.
 }
 String resultTime(){
  AccessibilityNodeInfo status=Controls.find(this,null,"tv_status","tv_check_in_status");
  AccessibilityNodeInfo time=Controls.find(this,null,"tv_time","tv_check_in_time");
  if(status==null||time==null||!label(status).matches(ok)||!label(time).matches("[0-9]{1,2}:[0-9]{2}:[0-9]{2}"))return null;
  return label(time);
 }
 AccessibilityNodeInfo repeatButton(){
  AccessibilityNodeInfo button=find(SafetyRule.REPEAT_BUTTON);
  if(button==null||!button.isEnabled()||!label(button).matches(SafetyRule.REPEAT_BUTTON))return null;
  return Controls.clickable(this,button)==null?null:button;
 }
 boolean receiptBlocks(){
  if(find(ok)==null&&resultTime()==null)return false;
  return priorReceipt==null||!priorReceipt.equals(resultTime())||repeatButton()==null;
 }
 String buttonIssue;
 AccessibilityNodeInfo punchButton(){
  return punchButton(find("我的位置")==null&&find("已在打卡范围内")!=null);
 }
 AccessibilityNodeInfo punchButton(boolean workbench){
  buttonIssue="未找到打卡控件";
  AccessibilityNodeInfo repeat=repeatButton();
  if(repeat!=null)return repeat;
  if(workbench){
   AccessibilityNodeInfo dashboard=byId(ControlRule.CIRCLE);
   if(dashboard!=null){
    if(Controls.pairedCircle(this,dashboard,byId(ControlRule.SHIFT_LABEL)))return dashboard;
    buttonIssue=!dashboard.isEnabled()?"打卡控件未启用":!dashboard.isClickable()?"打卡控件不可点击":"打卡控件无法确认";
    return null;
   }
   // Other layouts may expose the label itself or its parent as the button.
   AccessibilityNodeInfo shift=find(ControlRule.SHIFT);
   if(shift!=null&&ControlRule.shift(shift.getText(),shift.getContentDescription())){
    if(!shift.isEnabled()){buttonIssue="打卡控件未启用";return null;}
    if(Controls.clickable(this,shift)!=null)return shift;
    buttonIssue="打卡控件不可点击";
   }
   AccessibilityNodeInfo circle=Controls.find(this,null,"iv_map_check_in_out");
   if(circle!=null){
    if(!circle.isEnabled()){buttonIssue="打卡控件未启用";return null;}
    if(Controls.clickable(this,circle)!=null)return circle;
    buttonIssue="打卡控件不可点击";
   }
   if(shift!=null)return null;
  }
  AccessibilityNodeInfo button=Controls.find(this,action,"btn_check_in","btn_punch","check_in_button");
  if(button==null)return null;
  if(!button.isEnabled()){buttonIssue="打卡控件未启用";return null;}
  boolean exactId=ControlRule.id("btn_check_in",button.getViewIdResourceName())||
   ControlRule.id("btn_punch",button.getViewIdResourceName())||ControlRule.id("check_in_button",button.getViewIdResourceName());
  AccessibilityNodeInfo click=Controls.clickable(this,button);
  if(click==null){buttonIssue="打卡控件不可点击";return null;}
  if(exactId)return button;
  buttonIssue="打卡控件无法确认";
  if(!label(button).matches(action))return null;
  if(label(button).equals("打卡")&&!String.valueOf(click.getClassName()).endsWith("Button"))return null;
  return button;
 }
 void readyLocation(LocationPass pass)throws Exception{
  long start=SystemClock.elapsedRealtime();
  lastBlock="";
  try{verifyLocation(pass);pageCheck("定位就绪","已识别",start);}
  catch(Exception ex){
   if(!lastBlock.isEmpty())step("最近一次检查 · "+lastBlock);
   pageCheck("定位就绪","定位或打卡页面未稳定就绪，已停止后续操作".equals(ex.getMessage())?"超时":"中断",start);throw ex;
  }
 }
 String lastBlock="";
 boolean pageReady(){
  boolean map=find("我的位置")!=null,inRange=find("已在打卡范围内")!=null;
  boolean workbench=!map&&inRange;
  String expected=workbench?action+"|"+ControlRule.SHIFT:action;
  boolean button=punchButton(workbench)!=null;
  if(button&&find(expected)==null){
   button=false;
   buttonIssue="未找到打卡控件";
  }
  boolean blocked=find("重新定位|"+RANGE_BAD)!=null;
  boolean success=receiptBlocks();
  lastBlock=success?"已出现成功页面":blocked?"页面仍需重新定位":!map&&!inRange?"位置标志未出现":
   !button?buttonIssue:"已就绪，等待连续确认";
  return SafetyRule.ready(map,inRange,button,blocked,success);
 }
 void verifyLocation(LocationPass pass)throws Exception{
  int stable=0;
  boolean outside=false,locating=false,loggedWait=false,awaitRange=false;
  SafetyRule.RangeWait range=new SafetyRule.RangeWait(SystemClock.elapsedRealtime());
  while(stable<3&&!range.expired(SystemClock.elapsedRealtime())){
   guardPage();
   if(receiptBlocks())throw new PreviousReceipt();
   outside=find(SafetyRule.OUTSIDE)!=null;
   locating=find(SafetyRule.LOCATING)!=null;
   // Returning from a receipt can expose the previous range result before the map refreshes.
   if(pass.returned&&outside)awaitRange=true;
   if(!locating&&relocateIfVisible(pass)){
    awaitRange=false;stable=0;
    pause(300);continue;
   }
   if(locating||outside)lastBlock=locating?"仍在获取位置":"超出打卡范围";
   if(range.outside(SystemClock.elapsedRealtime(),outside,locating)){
    check(pass.returned,"超出打卡范围，已停止，未提交");
    if(!loggedWait){step("返回后仍在范围外，等待定位页刷新");loggedWait=true;}
   }
   boolean ready=!outside&&!locating&&(!awaitRange||find("已在打卡范围内")!=null)&&pageReady();
   if(range.expired(SystemClock.elapsedRealtime()))break;
   stable=ready?stable+1:0;
   if(stable<3)pause(300);
  }
  check(!outside||locating,"超出打卡范围，已停止，未提交");
  check(stable==3,"定位或打卡页面未稳定就绪，已停止后续操作");
  if(pass.relocated)confirmPoint("relocate");
  step("已确认定位页面与打卡控件持续就绪");
 }
 void unlockedStable()throws Exception{
  KeyguardManager k=getSystemService(KeyguardManager.class);int stable=0;
  for(int i=0;i<30&&stable<3;i++){
   boolean ready=getSystemService(PowerManager.class).isInteractive()&&!k.isDeviceLocked()&&!k.isKeyguardLocked();
   stable=ready?stable+1:0;pause(200);
  }
  check(stable==3,"解锁状态不稳定，已停止后续操作");
 }
 void punch()throws Exception{
  check(!receiptBlocks(),"成功页面已变化，未发起新提交");
  check(find("我的位置")!=null||find("已在打卡范围内")!=null,"定位页面不可用");
  pause(900);guardPage();
  check((find("我的位置")!=null||find("已在打卡范围内")!=null)&&!receiptBlocks(),"页面已变化，未提交");
  check(find(RANGE_BAD+"|重新定位")==null,"定位未就绪，未提交");
  AccessibilityNodeInfo b=punchButton();
  check(b!=null,"没有识别到打卡按钮，未提交");

  check(b.isEnabled(),"打卡按钮不可用");
  AccessibilityNodeInfo target=Controls.clickable(this,b);
  check(target!=null&&target.isEnabled()&&target.isClickable()&&target.isVisibleToUser(),"没有找到可用的打卡控件");
  guardPage();check(pageReady(),"页面已变化，未提交");
  check(Controls.foreground(this)&&target.refresh(),"页面变化，未提交");
  if(label(b).matches(SafetyRule.REPEAT_BUTTON)||find(ok)!=null){
   AccessibilityNodeInfo repeat=repeatButton();
   check(repeat!=null&&repeat.equals(b)&&target.equals(Controls.clickable(this,repeat))&&!receiptBlocks(),
    "再次打卡控件已变化，未提交");
  }else if(ControlRule.id(ControlRule.CIRCLE,b.getViewIdResourceName())){
   check(target.equals(b)&&find("我的位置")==null&&find("已在打卡范围内")!=null
    &&Controls.pairedCircle(this,target,byId(ControlRule.SHIFT_LABEL)),"工作台按钮已变化，未提交");
  }
  step("请求点击打卡控件");
  checkpoint();
  submittedAt=wallNow();
  if(ticket!=null)Retry.mark(this,ticket,"sent");
  checkpoint();
  if(monitor!=null)monitor.submitted=true;
  requireTarget();
  if(active!=this)throw disconnected();
  check(target.performAction(AccessibilityNodeInfo.ACTION_CLICK),"系统未接受点击请求，未重试");
  step("系统已接受请求，等待得力e+结果页");
  long until=SystemClock.elapsedRealtime()+20000;
  while(SystemClock.elapsedRealtime()<until){
   guardPage();String stamp=resultTime();
   if(freshReceipt(stamp)){if(ticket!=null)Retry.confirm(this,ticket);step("得力e+ 显示打卡成功 · "+stamp);pause(3000);return;}
   AccessibilityNodeInfo err=find("(?:上班|下班)?打卡失败.*|"+RANGE_BAD);
   if(err!=null)throw new Exception("页面提示打卡失败或位置不符");
   pause(200);
  }
  throw new Exception("未看到成功页及打卡时间，请核对考勤记录，未重试");
 }
 boolean recoveryUsed;
 volatile boolean mockStarted;
 void deli(int mode)throws Exception{
  stage("得力e+定位确认");
  try{
   prepare(mode);
   if(mode==0){stage("提交与结果确认");punch();}
   else step("连贯试运行通过，停在提交前");
  }catch(Exception failure){
   if(active==this&&!String.valueOf(failure.getMessage()).contains("服务已断开"))throw failure;
   checkpoint();
   Diagnosis.Resume kind=Diagnosis.resume(stage.equals("得力e+定位确认"),monitor!=null&&monitor.submitted,
     monitor==null||monitor.cancelled,recoveryUsed,Access.selected(this));
   if(kind==Diagnosis.Resume.STOP){Report.event(this,11);throw disconnected();}
   recoveryUsed=true;
   step("服务已断开 · "+lifecycle);
   try{recoverDeli(kind,mode);}catch(Exception ex){Report.event(this,11);throw ex;}
  }
 }
 void recoverDeli(Diagnosis.Resume kind,int mode)throws Exception{
  step("等待恢复 · 只核对当前得力e+页面");Report.event(this,6);
  long until=SystemClock.elapsedRealtime()+8000;
  while(active==null&&SystemClock.elapsedRealtime()<until){
   checkpoint();Thread.sleep(150);
  }
  checkpoint();
  Flow f=active;
  if(f==null){Report.event(this,9);throw new Exception("恢复超时 · "+Access.status(this));}
  check(Access.selected(this)&&!f.retired,"无障碍不可用，停止恢复");
  String target=resolve("得力e+");
  check(target.equals(pkg),"未处于得力e+检查阶段，停止恢复");
  step(f==this?"恢复原服务":"切换新服务");Report.event(this,f==this?7:8);
  // A single worker owns busy. Never reuse nodes, gestures or a previous app launch.
  String oldPkg=f.pkg;
  f.pkg=target;
  try{
   long end=SystemClock.elapsedRealtime()+10000;
   int hits=0;
   String lastStamp=null;
   while(SystemClock.elapsedRealtime()<end){
    checkpoint();
    if(active!=f||f.retired)throw disconnected();
    check(DisplayWake.on(f)&&!f.getSystemService(KeyguardManager.class).isKeyguardLocked()
      &&!f.getSystemService(KeyguardManager.class).isDeviceLocked(),"屏幕重新锁定，停止恢复");
    if(!Controls.foreground(f)){
     if(hits>0||f.getRootInActiveWindow()!=null)throw new Changed();
     Thread.sleep(250);continue;
    }
    f.guardPage();
    if(kind==Diagnosis.Resume.RECEIPT){
     String stamp=f.resultTime();
     hits=!freshReceipt(stamp)?0:stamp.equals(lastStamp)?hits+1:1;lastStamp=stamp;
    }else{
     check(f.find(ok)==null&&f.resultTime()==null,"已有成功页面，停止恢复");
     boolean ready=f.pageReady();
     hits=ready?hits+1:0;
    }
    if(hits>=3){
     checkpoint();
     if(active!=f||!Controls.foreground(f)||!Access.selected(this))throw new Changed();
     step("恢复核对通过 · "+(kind==Diagnosis.Resume.RECEIPT?"仅确认结果":"页面已稳定"));
     Report.event(this,10);
     if(kind==Diagnosis.Resume.RECEIPT){
      if(ticket!=null&&!ticket.confirmed)Retry.confirm(this,ticket);
     }else if(mode==0){
      check(f==this,"新服务已确认页面，原任务未提交，请核对记录");
      stage("提交与结果确认");punch();
     }else step("连贯试运行通过，停在提交前");
     return;
    }
    Thread.sleep(300);
   }
   Report.event(this,9);throw new Exception("恢复超时 · 页面未稳定，未重复操作");
  }finally{f.pkg=oldPkg;}
 }
 void runTask(int mode,String title){runTask(mode,title,null);}
 void runTask(int mode,String title,Retry.Ticket cycle){
  if(!busy.compareAndSet(false,true)){
   if(cycle!=null)Retry.finish(this,cycle,false,false,"已有任务执行中",RunHistory.capture(this,"准备",0,cycle.verify,cycle.job.optLong("delay",-1),new long[0]));
   else Timer.log(this,title+" · 已跳过","已有任务执行中",false);
   return;
  }
  markStage(mode==8?"进度测试":"准备");recoveryUsed=false;mockStarted=false;ticket=cycle;
  learned.clear();calibrated=0;priorReceipt=null;submittedAt=0;
  runningMonitor=monitor=(mode==0||mode==6||mode==8||mode==9||mode==Observation.MODE)?new Monitor(this,mode):null;
  new Thread(()->{
   trace=new StringBuilder();last=SystemClock.elapsedRealtime();stageStart=last;spans=new long[Diagnosis.STAGES.length];long started=last;boolean success=false,ownsLocation=true;
   String fp=mode==Observation.MODE?"":SetupCheck.fingerprint(this);
   boolean initiallyLocked=getSystemService(KeyguardManager.class).isDeviceLocked();
   boolean genuine=mode==1?!getSystemService(PowerManager.class).isInteractive():
    mode!=2||getSystemService(KeyguardManager.class).isKeyguardLocked()||getSystemService(KeyguardManager.class).isDeviceLocked();
   try{
    Point size=new Point();getSystemService(WindowManager.class).getDefaultDisplay().getRealSize(size);w=size.x;h=size.y;
    checkpoint();
    step("开始 "+title+"  "+w+"×"+h);
    step("起始锁屏状态 · "+(initiallyLocked?"已锁定":"未进入密码锁定"));
    check(Timer.p(this).getBoolean("privacy1",false),"请先阅读隐私说明");
    if(mode==0||mode==6||mode==Observation.MODE)step("启动前 · 得力e+ · "+DeliState.check(this));
    if(mode==WakeTest.PROBE){
     probePatternPage();
    }else if(mode==Observation.MODE){
     check(cycle==null,"仅测试定位只能手动启动");
     Observation.run(this);
    }else if(mode==10){
     check(!getSystemService(KeyguardManager.class).isKeyguardLocked(),"请手动解锁后核验");
     Timer.p(this).edit().remove("loginChecked").apply();
     launch("得力e+");awaitPage();step("已识别得力e+登录后页面");
    }
    else if(mode==9){calibrateControls();}
    else if(mode==8){
     step("模拟运行 · 不操作其他应用");
     for(int i=0;i<10;i++){monitor.update("进度测试 · 剩余 "+(10-i)+" 秒",i*10);pause(1000);}
    }
    else if(mode==5)check(performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN),"无法锁屏");
    else{
     if(mode==0||mode==6){
      String issues=Preflight.issues(this);if(cycle!=null&&!issues.isEmpty())cycle.alert=issues;check(issues.isEmpty(),issues);
     }
     if(mode==2||mode==4){String issue=Preflight.mismatch(this);check(issue.isEmpty(),issue);}
     stage("亮屏与解锁");wake(mode!=1);
     if(mode!=1){unlockedStable();if(initiallyLocked&&!"manual".equals(UnlockSettings.mode(this)))SetupCheck.record(this,"unlock",true,fp);}
     if(mode==4)launch("得力e+");
     if(cycle!=null&&!RunType.supported(cycle.kind,cycle.target))throw new Exception("未知任务类型，停止执行");
     if(mode==0||mode==6){
      check(w<h,"请使用竖屏");
      if(cycle!=null&&cycle.verify){
       pkg=resolve("得力e+");
       step("仅核对成功页面，不重复提交");
       String stamp=resultTime();
       check(SafetyRule.receiptInWindow(cycle.sentAt,System.currentTimeMillis(),stamp),"未确认本轮成功时间，继续等待核对");
       Retry.confirm(this,cycle);step("已核对打卡成功 · "+stamp);
      }else{
        stage("内置模拟定位");
        ownsLocation=MockLocation.acquireTask(this);
        mockStarted=true;
        step(ownsLocation?"已启动内置模拟定位":"使用手动开启的虚拟定位");
       deli(mode);
      }
     }
    }
    success=true;step("流程完成");
   }catch(Exception e){
    String reason=String.valueOf(e.getMessage());
    if(cycle!=null){
     if(active!=this||reason.contains("服务已断开"))cycle.alert=active!=null&&active!=this?"无障碍已重新连接，原任务停止":Access.message(this);
     else if(reason.contains("未稳定进入前台"))cycle.alert=reason;
     else if(reason.contains("登录"))cycle.alert="请登录得力e+后重新核验";
     else if(reason.matches(".*(密码|解锁|锁屏|数字键盘|按键不可用).*"))cycle.alert="解锁异常，请核对锁屏和密码设置";
     else if(reason.contains("模拟位置信息应用")||reason.contains("目标位置")||reason.contains("系统定位服务"))cycle.alert="内置定位未就绪，请检查设置";
     else if(monitor!=null&&monitor.submitted)cycle.alert="已请求提交，结果未确认，请查看记录";
     else if(e instanceof Changed)cycle.alert="前台应用变化，本次操作已暂停";
    }
    step("中止阶段 · "+stage+"\n原因 · "+reason);
   }
   finally{
    measure();
    org.json.JSONObject snapshot=RunHistory.capture(this,stage,stageStart-started,
     (monitor!=null&&monitor.submitted)||(cycle!=null&&cycle.verify),cycle==null?-1:cycle.job.optLong("delay",-1),spans);
    Retry.put(snapshot,"accepted",trace.indexOf("系统已接受请求，等待得力e+结果页")>=0);
    if(mockStarted&&ownsLocation){
     try{MockLocation.stop();step(MockLocation.pending(this)?"停止内置模拟定位失败，请恢复模拟权限后清理":"已停止内置模拟定位");}
     catch(Exception ex){try{MockLocation.stop();}catch(Exception ignored){}step("停止内置模拟定位失败");}
     if(mode==Observation.MODE&&MockLocation.pending(this))success=false;
    }
    mockStarted=false;
    Monitor m=monitor;
    boolean cancelled=m!=null&&m.cancelled;
    if(m!=null)m.close();
    if(cancelled){success=false;step(m.submitted?"手动停止 · 请求可能已提交，请核对记录":"手动停止");}
    String test=mode==1?"wake":mode==2?"unlock":mode==6?"chain":null;
    if(test!=null){
     if(mode==2&&"manual".equals(UnlockSettings.mode(this)))genuine=false;
     SetupCheck.record(this,test,success&&!cancelled&&genuine,fp);
     if(success&&!genuine)step("未验证自动操作，请选择自动解锁方式并熄屏后重新测试");
    }
    if(screen!=null&&screen.isHeld())screen.release();
    screen=null;
    int end=RunType.finishAction(mode,success,cancelled,cycle==null||(!cycle.stopped&&cycle.confirmed&&RunType.ORIGINAL.equals(cycle.kind)),
     Timer.p(this).getInt("end",0));
    if(end!=0){
     try{
      if(active!=this||!Controls.belongs(getRootInActiveWindow(),Preflight.DELI))step("前台已变化，跳过结束操作");
      else if(!performGlobalAction(end==1?GLOBAL_ACTION_HOME:GLOBAL_ACTION_LOCK_SCREEN))step("结束操作未成功");
      else step(end==1?"已返回桌面":"已请求熄屏锁屏");
     }catch(RuntimeException ignored){step("结束操作未成功");}
    }
    String detail=trace.toString();
    Timer.p(this).edit().remove("unfinishedStage").apply();
    runningMonitor=null;monitor=null;ticket=null;
    busy.set(false);
    if(cycle!=null){Retry.finish(this,cycle,success,cancelled,detail,snapshot);return;}
    String completion=mode==Observation.MODE?" · 观察结束":" · 完成";
    Timer.record(this,title+(cancelled?" · 已停止":success?completion:" · 失败"),detail,success,true,snapshot);
    if((mode==9||mode==10)&&!cancelled&&active==this&&Controls.foreground(this)&&DisplayWake.on(this)
       &&!getSystemService(KeyguardManager.class).isKeyguardLocked()){
     try{startActivity(new Intent(this,Main.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
       .putExtra("logs",true));}catch(RuntimeException ignored){}
    }
    Bell.outcome(this,mode,success,cancelled,title);
   }
  }).start();
 }
}
