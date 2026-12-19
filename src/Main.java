package com.autocheck.app;
import android.app.*;
import android.content.*;
import android.os.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import android.provider.Settings;
import android.net.Uri;
import org.json.*;
import java.util.Locale;
import static com.autocheck.app.Timer.*;

public class Main extends Activity {
 int bg,card,ink,muted,blue,pale,tab;
 boolean dark,calendarMode;
 int lastTab=-1,scene=-1,monthOffset;
 Typeface digits;
 android.animation.ObjectAnimator breath;
 int sceneNow(){return InsightRule.scene(java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY),p(this).getBoolean("dynamic",true),dark);}
 void buzz(View v){if(p(this).getBoolean("haptics",true))v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);}
 void spring(View v){
  v.setOnTouchListener((button,e)->{
   int action=e.getActionMasked();
   if(action==0)button.animate().scaleX(.96f).scaleY(.96f).setDuration(80).start();
   if(action==1||action==3)button.animate().scaleX(1).scaleY(1).setDuration(210).setInterpolator(new android.view.animation.OvershootInterpolator()).start();
   return false;
  });
 }
 void toggle(String key,String title){
  boolean on=p(this).getBoolean(key,true);
  option(title,on?"已开启":"已关闭",()->{
   p(this).edit().putBoolean(key,!on).apply();draw();
  });
 }
 void deleteTask(String uid){
  new Popup(this).setTitle("删除定时任务？").setMessage("本轮重试也将停止。").setNegativeButton("取消",null).setPositiveButton("删除",(d,w)->{
   synchronized(Timer.class){
    JSONArray a=list(this,"tasks");
    for(int i=0;i<a.length();i++)if(uid.equals(a.optJSONObject(i).optString("uid"))){
     Retry.cancel(this,uid);a.remove(i);save(this,a);refresh(this,false);break;
    }
   }
   draw();
  }).show();
 }
 Bitmap landscape;
 int logFilter;
 SpectrumBar taskProgress;
 ScrollView settingsScroll;int restoreSettingsY;
 final String[] themes={"跟随系统","白昼","黑夜","纯黑 OLED"};
 LinearLayout body,root,settingGroup;
 Updater updater;
 DeviceSetup setup;boolean homeBusy;long homeTrial,homeOnce;
 JSONArray tasks;
 final String[] ends={"保持当前页面","返回桌面","熄屏锁屏"};
 String[] notices={"关闭","仅失败","成功和失败"};
 int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
 LinearLayout stack(boolean row){
  LinearLayout v=new LinearLayout(this);v.setOrientation(row?0:1);v.setGravity(row?16:3);return v;
 }
 GradientDrawable shape(int c,int radius){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(radius));return d;}
 TextView txt(String s,int size,int color,boolean bold){
  TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);v.setTypeface(Typeface.create("sans-serif",bold?1:0));v.setIncludeFontPadding(false);v.setPadding(0,dp(4),0,dp(4));return v;
 }
 void flex(LinearLayout row,View v){row.addView(v,new LinearLayout.LayoutParams(0,-2,1));}
 TextView btn(String s,int color,int back,Runnable fn){
  TextView t=txt(s,15,color,true);t.setGravity(17);t.setMinHeight(dp(48));t.setPadding(dp(12),dp(10),dp(12),dp(10));
  t.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(dark?0x22ffffff:0x1883560f),shape(back,12),shape(-1,12)));
  spring(t);t.setOnClickListener(v->fn.run());return t;
 }
 void gap(LinearLayout a,int h){a.addView(new Space(this),dp(h),dp(h));}
 LinearLayout panel(){
  LinearLayout v=stack(false);GradientDrawable surface=shape(card,18);surface.setStroke(1,dark?0xff303036:0xffe5e1d8);v.setBackground(surface);v.setPadding(dp(18),dp(14),dp(18),dp(14));body.addView(v,-1,-2);gap(body,12);return v;
 }
 void row(String a,String b,Runnable fn){
  LinearLayout p;
  if(settingGroup==null)p=panel();
  else{
   if(settingGroup.getChildCount()>0){
    View line=new View(this);line.setBackgroundColor(dark?0xff303036:0xffeae6dd);
    settingGroup.addView(line,new LinearLayout.LayoutParams(-1,dp(1)));
   }
   p=stack(false);p.setPadding(dp(16),dp(12),dp(16),dp(12));p.setMinimumHeight(dp(64));settingGroup.addView(p);
  }
  LinearLayout r=stack(true),l=stack(false);if(settingGroup!=null)settingIcon(r,a);
  l.addView(txt(a,16,ink,true));if(!b.isEmpty())l.addView(txt(b,13,muted,false));flex(r,l);r.addView(txt(" ›",24,muted,false));p.addView(r);p.setOnClickListener(v->fn.run());
 }
 void section(String title){
  settingGroup=null;
  TextView heading=txt(title,16,ink,true);heading.setPadding(dp(4),dp(8),0,dp(10));body.addView(heading);
  settingGroup=panel();settingGroup.setPadding(0,0,0,0);
 }
 void toast(String t){Toast.makeText(this,t,Toast.LENGTH_LONG).show();}
 protected void onCreate(Bundle b){
  int theme=p(this).getInt("theme",0);
  dark=InsightRule.dark(theme,(getResources().getConfiguration().uiMode&48)==32);
  setTheme(dark?R.style.AppThemeDark:R.style.AppThemeLight);
  super.onCreate(b);
  updater=new Updater(this);
  bg=dark?0xff0c0d10:0xfff7f5ef;card=dark?0xff1a1b20:0xfffffefa;ink=dark?0xfff5f1e8:0xff29251f;
  muted=dark?0xffb2b3bc:0xff69655f;blue=dark?0xffe7c482:0xff85590e;pale=dark?0xff302713:0xfff7e8c8;
  if(theme==3){bg=0xff000000;card=0xff151515;blue=0xffedcf98;pale=0xff302818;}
  digits=Typeface.createFromAsset(getAssets(),"digits.ttf");
  getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(card);
  getWindow().getDecorView().setSystemUiVisibility(dark?0:8208);
  if(Build.VERSION.SDK_INT>=29)getWindow().getDecorView().setForceDarkAllowed(false);
  channel(this);tab=b!=null?b.getInt("tab"):getIntent().getBooleanExtra("logs",false)?1:0;
  if(b!=null)logFilter=b.getInt("logFilter");
  if(b!=null&&tab==2)restoreSettingsY=b.getInt("settingsY");
  newsPending=b==null&&launcher(getIntent());
  inspectPending=b==null&&getIntent().getBooleanExtra("inspect",false);
  if(!p(this).getBoolean("privacy1",false))Info.show(this,true);
 }
 boolean inspectPending,newsPending;
 static boolean launcher(Intent i){
  return Intent.ACTION_MAIN.equals(i.getAction())&&i.hasCategory(Intent.CATEGORY_LAUNCHER)
   &&!i.getBooleanExtra("logs",false)&&!i.getBooleanExtra("inspect",false);
 }
 void maybeNews(){
  if(!newsPending||isFinishing()||isDestroyed()||visible.get()!=this)return;
  if(Flow.busy.get()){newsPending=false;return;}
  if(setup!=null||!p(this).getBoolean("privacy1",false))return;
  newsPending=false;
  showNews();
 }
 AlertDialog newsDialog;
 protected void onNewIntent(Intent i){
  super.onNewIntent(i);
  newsPending=launcher(i);
  inspectPending=i.getBooleanExtra("inspect",false);
  if(inspectPending&&newsDialog!=null)newsDialog.dismiss();
  if(i.getBooleanExtra("logs",false)){
   if(newsDialog!=null)newsDialog.dismiss();
   tab=1;logFilter=0;
  }
 }
 void checkSetup(){
  if(!p(this).getBoolean("privacy1",false)||Flow.busy.get())return;
  if(inspectPending){inspectPending=false;openGuide();}
  if(Preflight.check(this).first==null)Protection.clear(this);
  probeWindow(0);
 }
 int probeGeneration;
 boolean windowUnclear;
 String displayedAccess="";
 void probeWindow(int attempt){
  int generation=++probeGeneration;
  statusHandler.postDelayed(()->{
   if(generation!=probeGeneration||visible.get()!=this||Flow.busy.get()||!hasWindowFocus())return;
   new Thread(()->{
    Flow f=Access.live();
    boolean readable=Access.readable(f,getPackageName());
    statusHandler.post(()->{
     if(generation!=probeGeneration||visible.get()!=this||Flow.busy.get()||!hasWindowFocus())return;
     if(!readable&&attempt<2){probeWindow(attempt+1);return;}
     if(f!=Flow.active&&f!=null)return;
     boolean unclear=f!=null&&!readable;
     if(unclear&&attempt==2&&DisplayWake.on(this)&&!getSystemService(KeyguardManager.class).isKeyguardLocked()){
      f.refreshConnection();probeWindow(3);return;
     }
     if(readable)Access.restored(this);
     else if(Access.selected(this)&&DisplayWake.on(this)&&!getSystemService(KeyguardManager.class).isKeyguardLocked()){
      if(attempt<5){probeWindow(attempt+1);return;}
      if(f==null)Access.missing(this);else Access.remind(this);
     }
     if(windowUnclear!=unclear){windowUnclear=unclear;if(tab==0||tab==2)draw();}
    });
   },"AccessProbe").start();
  },700);
 }
 protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putInt("tab",tab);b.putInt("logFilter",logFilter);if(settingsScroll!=null)b.putInt("settingsY",settingsScroll.getScrollY());}
 static java.lang.ref.WeakReference<Main> visible=new java.lang.ref.WeakReference<>(null);
 static void refreshRetryView(){
  Main m=visible.get();if(m!=null&&m.tab==0)m.draw();
 }
 long nextDay;
 boolean refreshCards;
 final SharedPreferences.OnSharedPreferenceChangeListener cardsChanged=(prefs,key)->{
  if("logs".equals(key)||"tasks".equals(key)||key!=null&&key.startsWith("month."))refreshCards=true;
  if("unreadFailure".equals(key)&&tab==2)Main.this.statusHandler.post(()->{if(visible.get()==this&&tab==2)draw();});
 };
 final Handler statusHandler=new Handler(android.os.Looper.getMainLooper());
 final Runnable statusTick=new Runnable(){public void run(){
  if(tab!=1&&scene!=sceneNow())draw();
  if(tab!=2&&(refreshCards||System.currentTimeMillis()>=nextDay))draw();
  if(tab==0&&(homeBusy!=Flow.busy.get()||homeTrial!=p(Main.this).getLong("trialDue",0)
     ||homeOnce!=p(Main.this).getLong("once",0)))draw();

  if(countdown!=null){if(InsightRule.seconds(deadline-System.currentTimeMillis())!=showSeconds)draw();else updateCountdown();}
  if(setup!=null)setup.update();
  else if((tab==0||tab==2)&&!Flow.busy.get()&&!displayedAccess.equals(Access.status(Main.this))){draw();probeWindow(0);}
  statusHandler.postDelayed(this,countdown!=null&&showSeconds?250:1000);
 }};
 @Override public void onWindowFocusChanged(boolean focused){
  super.onWindowFocusChanged(focused);
  if(focused&&visible.get()==this&&!Flow.busy.get()&&(windowUnclear||Access.live()==null&&Access.selected(this)))probeWindow(0);
  if(focused&&updater!=null&&tab==0&&!inspectPending&&newsDialog==null)updater.afterNews();
 }
 protected void onPause(){if(breath!=null)breath.cancel();updater.pause();p(this).unregisterOnSharedPreferenceChangeListener(cardsChanged);probeGeneration++;visible.clear();syncMonitor();statusHandler.removeCallbacks(statusTick);super.onPause();}
 protected void onResume(){super.onResume();p(this).registerOnSharedPreferenceChangeListener(cardsChanged);RunHistory.importLegacy(this);Trial.reconcile(this);MockLocation.recoverPending(this);refresh(this,false);draw();visible=new java.lang.ref.WeakReference<>(this);syncMonitor();statusHandler.removeCallbacks(statusTick);statusHandler.post(statusTick);if(setup!=null)setup.refresh();checkSetup();maybeNews();updater.resume();}
 void syncMonitor(){
  Monitor progress=Flow.runningMonitor;
  if(progress!=null&&!progress.closed)progress.render();
 }
 void chooseTheme(){choose("theme","外观主题",themes,0);}
 ImageButton headerIcon(int resource,String label,Runnable click){
  ImageButton button=new ImageButton(this);
  button.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(dark?0x22ffffff:0x1883560f),shape(card,24),shape(-1,24)));
  button.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
  button.setPadding(0,0,0,0);button.setImageResource(resource);
  button.setColorFilter(resource==R.drawable.guide_bulb?(dark?0xff7bcdb8:0xff167365):
   resource==R.drawable.theme_moon?0xff554691:blue);
  button.setContentDescription(label);button.setOnClickListener(v->click.run());
  return button;
 }
 void draw(){
  if(breath!=null){breath.cancel();breath=null;}
  int previous=lastTab;lastTab=tab;
  boolean slide=previous>=0&&previous!=tab;
  if(tab==1&&p(this).getBoolean("unreadFailure",false))p(this).edit().putBoolean("unreadFailure",false).apply();
  refreshCards=false;
  java.util.Calendar start=java.util.Calendar.getInstance();
  start.add(java.util.Calendar.DATE,1);start.set(java.util.Calendar.HOUR_OF_DAY,0);
  start.set(java.util.Calendar.MINUTE,0);start.set(java.util.Calendar.SECOND,0);start.set(java.util.Calendar.MILLISECOND,0);
  nextDay=start.getTimeInMillis();
  countdown=null;rolling=null;runningStage=null;taskProgress=null;settingGroup=null;root=stack(false);root.setBackgroundColor(bg);
  LinearLayout header=stack(true);header.setPadding(dp(16),dp(8),dp(8),dp(2));
  if(tab==0){
   ImageView brand=new ImageView(this);brand.setImageResource(R.drawable.ic_alarm);brand.setColorFilter(blue);
   header.addView(brand,dp(29),dp(29));gap(header,8);
  }
  String title=new String[]{"AutoCheckIn","运行记录","设置"}[tab];
  TextView heading=txt(title,26,ink,true);
  if(tab==0){
   heading.setTypeface(Typeface.create("serif",Typeface.BOLD));
   heading.setLetterSpacing(-.025f);
   heading.setIncludeFontPadding(true);
   heading.setPadding(0,dp(3),dp(6),dp(3));
   heading.setMaxLines(1);heading.setAutoSizeTextTypeUniformWithConfiguration(12,31,1,2);
   heading.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
    float width=heading.getPaint().measureText(title);
    if(width>0)heading.getPaint().setShader(new LinearGradient(0,0,width,0,
     dark?new int[]{0xffd7d4cc,0xffdfb362,0xffe7cd98}:new int[]{0xff493019,0xffa36a10,0xff674213},
     new float[]{0,.57f,1},Shader.TileMode.CLAMP));
   });
   flex(header,heading);
   boolean update=updater.badge()||Bulletin.unread(this);
   ImageButton notice=headerIcon(R.drawable.ic_bell,update?"有新消息，点此查看":"通知 · 更新内容与打赏",updater::bell);
   FrameLayout bell=new FrameLayout(this);
   bell.addView(notice,dp(48),dp(48));
   if(update){
    View dot=new View(this);
    dot.setBackground(shape(0xffdc4343,5));
    FrameLayout.LayoutParams pos=new FrameLayout.LayoutParams(dp(9),dp(9),Gravity.TOP|Gravity.END);
    pos.setMargins(0,dp(6),dp(7),0);
    bell.addView(dot,pos);
   }
   header.addView(bell,dp(48),dp(48));
  }else{
   flex(header,heading);
   if(tab==1){
    TextView menu=btn("•••",blue,0,this::diagnostics);
    menu.setContentDescription("故障排查、连接记录和诊断报告");
    header.addView(menu,dp(54),dp(48));
   }
  }
  root.addView(header);
  gap(root,6);
  int y=settingsScroll==null?restoreSettingsY:settingsScroll.getScrollY();
  restoreSettingsY=0;
  ScrollView scroll=new ScrollView(this);
  settingsScroll=tab==2?scroll:null;
  if(tab==2&&y>0)scroll.post(()->scroll.scrollTo(0,y));
  body=stack(false);body.setPadding(dp(16),dp(4),dp(16),dp(18));scroll.addView(body);
  root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  if(tab==0)home();else if(tab==1)logs();else settings();
  if(slide){
   body.setTranslationX(dp(tab>previous?48:-48));body.animate().translationX(0).setDuration(240).start();
   for(int i=0;i<Math.min(6,body.getChildCount());i++){
    View v=body.getChildAt(i);v.setAlpha(0);v.setTranslationY(dp(9));
    v.animate().translationY(0).alpha(1).setStartDelay(i*12).setDuration(220).start();
   }
  }
  LinearLayout nav=stack(true);nav.setBackgroundColor(card);nav.setPadding(dp(10),dp(6),dp(10),dp(6));
  String[] tabs={"任务","记录","设置"};
  int[] marks={R.drawable.ic_calendar,R.drawable.ic_list,R.drawable.ic_gear};
  for(int i=0;i<tabs.length;i++){
   final int t=i;boolean selected=tab==i;
   int tint=selected?blue:muted;
   LinearLayout slot=stack(false);slot.setGravity(Gravity.CENTER);
   LinearLayout pill=stack(false);pill.setGravity(Gravity.CENTER);
   if(selected){
    pill.setBackground(shape(pale,19));
    if(slide){
     pill.setTranslationX((previous-tab)*(getResources().getDisplayMetrics().widthPixels-dp(20))/3f);
     pill.animate().translationX(0).setDuration(240).start();
    }
   }
   ImageView mark=new ImageView(this);mark.setImageResource(marks[i]);mark.setColorFilter(tint);
   FrameLayout icon=new FrameLayout(this);
   icon.addView(mark,new FrameLayout.LayoutParams(dp(23),dp(23),Gravity.CENTER));
   if(i==1&&p(this).getBoolean("unreadFailure",false)){
    View red=new View(this);red.setBackground(shape(0xffed5548,5));icon.addView(red,new FrameLayout.LayoutParams(dp(8),dp(8),Gravity.END));
   }
   pill.addView(icon,dp(34),dp(23));
   if(selected&&slide){mark.setScaleX(.7f);mark.setScaleY(.7f);mark.animate().scaleX(1).scaleY(1).setDuration(270).setInterpolator(new android.view.animation.OvershootInterpolator(2)).start();}
   TextView label=txt(tabs[i],12,tint,selected);label.setGravity(Gravity.CENTER);label.setPadding(0,dp(2),0,0);pill.addView(label);
   slot.addView(pill,dp(72),dp(51));slot.setSelected(selected);slot.setContentDescription(tabs[i]);
   slot.setOnClickListener(v->{if(tab!=t){buzz(v);tab=t;draw();}});flex(nav,slot);
  }
  root.addView(nav);setContentView(root);if(setup!=null)setup.refresh();
 }
 String clock(int m){return String.format(Locale.CHINA,"%02d:%02d",m/60,m%60);}
 String days(int d){
  if(d==127)return "每天";if(d==31)return "周一至周五";if(d==96)return "周末";
  String s="周";for(int i=0;i<7;i++)if((d&(1<<i))!=0)s+=" "+"一二三四五六日".charAt(i);return s;
 }
 void fixFirst(Preflight.Fix fix){
  switch(fix){
   case PRIVACY:Info.show(this,false);break;
   case ACCESS:open(0);break;
   case TARGET:openMapPicker();break;
   case MOCK:openDevOptions();break;
   case FINE:locationAccess();break;
   case NOTICE:open(2);break;
   case EXACT:open(1);break;
   case BACKGROUND:open(3);break;
   case UNLOCK:new UnlockSettings(this).show();break;
   case LOCATION:case NETWORK:
    try{startActivity(new Intent(fix==Preflight.Fix.LOCATION?Settings.ACTION_LOCATION_SOURCE_SETTINGS:Settings.ACTION_WIRELESS_SETTINGS));}
    catch(Exception ex){toast("请在系统设置中检查"+(fix==Preflight.Fix.LOCATION?"定位":"网络"));}
    break;
   case CHECK:verifyLogin();break;
  }
 }
 ImageView symbol(int resource,int tint,int fill){
  ImageView icon=new ImageView(this);icon.setImageResource(resource);icon.setColorFilter(tint);
  icon.setBackground(shape(fill,15));int pad=dp(10);icon.setPadding(pad,pad,pad,pad);return icon;
 }
 LinearLayout shortcut(LinearLayout parent,int resource,String label,int tint,int fill,Runnable action){
  if(parent.getChildCount()>0)gap(parent,9);
  LinearLayout item=stack(false);item.setGravity(Gravity.CENTER);
  item.setPadding(dp(2),dp(13),dp(2),dp(10));
  ImageView icon=new ImageView(this);icon.setImageResource(resource);icon.setColorFilter(tint);
  item.addView(icon,dp(25),dp(25));gap(item,5);
  TextView name=txt(label,14,ink,true);name.setGravity(Gravity.CENTER);item.addView(name);
  item.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x26dbb570),shape(fill,16),shape(-1,16)));
  item.setContentDescription(label);item.setOnClickListener(v->action.run());flex(parent,item);return item;
 }
 TextView countdown,runningStage;
 TextSwitcher rolling;
 long deadline,shownMinute;
 boolean showSeconds;
 int good(){return dark?0xff87e5a2:0xff107147;}
 int caution(){return dark?0xffffc37f:0xff984f0e;}
 int negative(){return dark?0xffffa193:0xffad333a;}
 TextView numberText(String value,int size,int color){
  TextView t=txt(value,size,color,true);
  t.setTypeface(digits);
  t.setFontFeatureSettings("tnum");t.setMaxLines(1);
  t.setAutoSizeTextTypeUniformWithConfiguration(12,size,1,android.util.TypedValue.COMPLEX_UNIT_SP);
  return t;
 }
 LinearLayout mountains(boolean compact){
  int nextScene=sceneNow();
  if(landscape==null||(scene==3)!=(nextScene==3))landscape=BitmapFactory.decodeResource(getResources(),nextScene==3?R.drawable.moon_ridge:R.drawable.mountains);
  scene=nextScene;LinearLayout box=panel();box.setBackground(new MountainBanner(landscape,dark,dp(19),compact,scene));
  return box;
 }
 TimelineRule.Week week(JSONArray list){
  TimelineRule.Week stats=new TimelineRule.Week(System.currentTimeMillis());
  for(int i=0;i<list.length();i++){
   JSONArray row=list.optJSONArray(i);
   if(row!=null)stats.add(row.optString(1),row.optString(2),row.optBoolean(3));
  }
  return stats;
 }
 void updateCountdown(){
  long now=System.currentTimeMillis();
  long unit=showSeconds?1000:60000;
  long left=Math.max(0,(deadline-now+unit-1)/unit);
  if(left==shownMinute)return;
  shownMinute=left;
  if(rolling!=null)rolling.setText(String.format(Locale.CHINA,"%02d",left));
  else countdown.setText(TimelineRule.remaining(now,deadline));
 }
 void todayCard(TimelineRule.Week stats){
  TimelineRule.Result r=stats.today;
  int color=r==TimelineRule.Result.SUCCESS?good():r==TimelineRule.Result.FAILED?negative():r==TimelineRule.Result.NONE?muted:caution();
  LinearLayout box=panel(),line=stack(true);box.setPadding(dp(15),dp(9),dp(15),dp(9));line.setMinimumHeight(dp(38));
  int icon=r==TimelineRule.Result.SUCCESS?R.drawable.ic_check:r==TimelineRule.Result.NONE?R.drawable.ic_calendar:R.drawable.ic_alert;
  ImageView mark=symbol(icon,dark?bg:-1,color);mark.setPadding(dp(4),dp(4),dp(4),dp(4));
  line.addView(mark,dp(23),dp(23));gap(line,10);flex(line,txt("今日任务",15,ink,true));
  line.addView(numberText(stats.todayTime+"  "+TimelineRule.label(r),14,r==TimelineRule.Result.SUCCESS?ink:color));
  gap(line,9);line.addView(txt("›",22,muted,false));box.addView(line);
  box.setOnClickListener(v->{tab=1;calendarMode=false;logFilter=1;draw();});
 }
 void dashboard(long next,long once,long trial){
  boolean testing=trial>0&&trial<next;
  long time=testing?trial:next;
  boolean planned=time>0&&time!=Long.MAX_VALUE;
  boolean manual="manual".equals(UnlockSettings.mode(this));
  Preflight.Problems missing=Preflight.check(this);
  boolean ready=missing.first==null;
  Preflight.BatteryStatus battery=Preflight.batteryStatus(this);
  boolean batteryWarning=planned&&battery!=Preflight.BatteryStatus.EXEMPT;
  boolean warning=!ready||windowUnclear||batteryWarning;
  String state=homeBusy?"正在运行":!ready?"待处理 · "+missing.messages.size()+" 项":windowUnclear?"页面读取待确认":
   batteryWarning?"电池优化待检查":!planned?"基础检查通过":testing?"试运行 · 不提交":next==once?"正式倒计时":manual?"锁屏时需手动解锁":"自动任务已就绪";
  boolean soon=planned&&InsightRule.seconds(time-System.currentTimeMillis());
  if(soon&&!homeBusy&&!warning)state="即将执行 · "+(testing?"试运行":"正式任务");
  int tint=homeBusy?(dark?0xff88bfff:0xff165caa):soon&&!warning?blue:warning||manual&&planned?caution():good();
  LinearLayout hero=mountains(false);hero.setMinimumHeight(dp(180));hero.setGravity(Gravity.CENTER_VERTICAL);
  LinearLayout badge=stack(true);
  ImageView dot=symbol(homeBusy?R.drawable.pulse:warning||manual&&planned?R.drawable.ic_alert:R.drawable.ic_check,dark?bg:-1,tint);
  dot.setPadding(dp(3),dp(3),dp(3),dp(3));badge.addView(dot,dp(18),dp(18));gap(badge,7);
  badge.addView(txt(state,14,tint,true));hero.addView(badge);
  gap(hero,8);
  if(planned){
   long now=System.currentTimeMillis();
   java.util.Calendar tomorrow=java.util.Calendar.getInstance();tomorrow.add(java.util.Calendar.DATE,1);
   String day=fmt(time,"yyyyMMdd");
   String when=day.equals(fmt(now,"yyyyMMdd"))?"今天":day.equals(fmt(tomorrow.getTimeInMillis(),"yyyyMMdd"))?"明天":fmt(time,"M月d日 EEE");
   if(testing)when+=" · 锁屏试运行";
   else if(next==once)when+=" · 正式提交";
   hero.addView(txt(when,17,ink,true));
   showSeconds=soon;
   TextView value=numberText(fmt(time,testing||next==once?"HH:mm:ss":"HH:mm"),testing||next==once?42:56,blue);
   value.setPadding(0,0,0,0);value.setLetterSpacing(-.035f);hero.addView(value,-1,dp(65));
   deadline=time;shownMinute=-1;countdown=txt("",14,ink,false);
   if(soon){
    LinearLayout line=stack(true);hero.addView(line);countdown.setText("距执行 ");line.addView(countdown);
    rolling=new TextSwitcher(this);
    rolling.setFactory(()->{TextView v=txt("",18,blue,true);v.setTypeface(digits);v.setGravity(Gravity.CENTER);return v;});
    android.view.animation.TranslateAnimation enter=new android.view.animation.TranslateAnimation(0,0,dp(22),0);
    android.view.animation.TranslateAnimation exit=new android.view.animation.TranslateAnimation(0,0,0,-dp(22));
    enter.setDuration(230);exit.setDuration(230);rolling.setInAnimation(enter);rolling.setOutAnimation(exit);
    line.addView(rolling,dp(36),-2);line.addView(txt("秒",14,blue,true));
   }else hero.addView(countdown);
   updateCountdown();
   if(soon&&!homeBusy&&android.animation.ValueAnimator.areAnimatorsEnabled()){
    countdown.setTextColor(blue);
    breath=android.animation.ObjectAnimator.ofFloat(value,"alpha",1,.68f,1);
    breath.setDuration(1700);breath.setRepeatCount(-1);breath.start();
   }
  }else{
   hero.addView(txt(tasks.length()==0?"暂无任务":"全部已暂停",27,blue,true));
   hero.addView(txt(tasks.length()==0?"添加任务，设定运行时间":"打开任务开关即可恢复",14,ink,false));
  }
  hero.setOnClickListener(v->{if(!ready)openGuide();else if(windowUnclear)probeWindow(0);else new Health(this).show();});
  if(homeBusy&&Flow.runningMonitor!=null){
   Monitor monitor=Flow.runningMonitor;
   if(monitor!=null){runningStage=txt(monitor.label(),14,tint,true);hero.addView(runningStage);taskProgress=new SpectrumBar(this);gap(hero,8);hero.addView(taskProgress,-1,dp(7));taskProgress.update(monitor.percent,monitor.cancelled);}
  }else if(warning){
   LinearLayout alert=panel(),line=stack(true);
   String message,button;
   Runnable action;
   if(!ready){
    message=missing.messages.get(0);
    boolean access=missing.first==Preflight.Fix.ACCESS;
    button=access?"无障碍设置":"去处理";
    action=access?()->open(0):this::openGuide;
   }else if(windowUnclear){
    message="暂时无法读取当前页面";
    button="重新检测";
    action=()->probeWindow(0);
   }else{
    message=battery==Preflight.BatteryStatus.OPTIMIZED?"电池优化未豁免，熄屏时任务可能延迟":"无法读取电池优化状态，请手动核对";
    button="去设置";
    action=this::openBatterySettings;
   }
   flex(line,txt(message,14,ink,false));gap(line,8);
   line.addView(btn(button,blue,pale,action));
   alert.addView(line);
  }
  JSONArray recent=list(this,"logs");
  if(!homeBusy)for(int i=0;i<recent.length();i++){
   JSONArray row=recent.optJSONArray(i);if(row==null||!TimelineRule.include(1,row.optString(1),false))continue;
   if(InsightRule.newFailure(row.optString(1),row.optString(2),row.optBoolean(3))){
    LinearLayout error=panel();
    error.addView(txt("上次任务 · "+row.optString(1),15,negative(),true));
    error.addView(txt(RunHistory.advice(row),14,ink,false));
    error.addView(btn("查看记录  ›",negative(),card,()->{tab=1;calendarMode=false;logFilter=0;draw();}));
   }
   break;
  }
  todayCard(week(recent));
  LinearLayout actions=stack(true);body.addView(actions,-1,-2);gap(body,12);
  shortcut(actions,R.drawable.add_task,"添加任务",blue,card,()->editor(-1));
  boolean on=MockLocation.manual();
  LinearLayout location=shortcut(actions,on?R.drawable.pin_on:R.drawable.ic_pin,on?"关闭定位":"虚拟定位",on?good():blue,card,()->{
   if(MockLocation.manual())LocationSwitch.stop(this);else locationDialog(true);
  });
  location.setContentDescription(on?"虚拟定位已开启，点击关闭":"虚拟定位已关闭，点击开启");
  shortcut(actions,R.drawable.run_menu,"手动运行",blue,card,this::runMenu);
  if(on)body.addView(txt("虚拟定位已开启，会影响其他应用，用完请关闭",13,caution(),true));
  if(trial>0)body.addView(btn("取消锁屏试运行 · "+fmt(trial,"MM/dd HH:mm:ss"),good(),card,this::trialMenu));
 }
 void home(){
  displayedAccess=Access.status(this);
  long trialDue=p(this).getLong("trialDue",0);
  for(String uid:Retry.ids(this)){
   JSONObject job=Retry.get(this,uid);if(job==null)continue;
   long end=job.optLong("end"),due=job.optLong("next");
   boolean working=Retry.running!=null&&Retry.running.id.equals(uid);
   String status=working?"执行中":due>=end?"等待截止":(job.optBoolean("sent")?"下次核对 ":"下次重试 ")+fmt(due,"HH:mm:ss");
   row(job.optString("name")+" · "+status,"截止 "+fmt(end,"HH:mm:ss")+"   ·   点按停止本轮",()->new Popup(this).setMessage("停止本轮重试并取消后续响铃？后续日期仍按计划运行。").setNegativeButton("返回",null).setPositiveButton("停止本轮",(d,x)->{Retry.cancel(this,uid);draw();}).show());
  }
  if(Bell.tone!=null)row("停止响铃","点按立即关闭本次铃声",()->{Bell.stop(this);draw();});
  Monitor current=Flow.runningMonitor;
  if(Retry.running==null&&current!=null&&!current.closed)
   row("停止运行",current.mode==0?"停止后续步骤，已提交的操作无法撤回":"停止本次测试",current::cancel);
  tasks=list(this,"tasks");long once=p(this).getLong("once",0),next=once>0?once:Long.MAX_VALUE;
  for(int i=0;i<tasks.length();i++){JSONObject j=tasks.optJSONObject(i);if(j.optBoolean("on"))next=Math.min(next,j.optLong("next"));}
  homeBusy=Flow.busy.get();homeTrial=trialDue;homeOnce=once;
  dashboard(next,once,trialDue);
  if(once>0)row("取消倒计时",fmt(once,"HH:mm:ss")+" 执行正式任务",()->{p(this).edit().remove("once").commit();refresh(this,false);draw();});
  if(tasks.length()>0){body.addView(txt("定时任务   ·   左滑管理，长按排序",15,ink,true));gap(body,7);}
  for(int i=0;i<tasks.length();i++){
   final int idx=i;JSONObject j=tasks.optJSONObject(i);boolean on=j.optBoolean("on");
   LinearLayout a=panel(),r=stack(true);a.setPadding(dp(16),dp(9),dp(16),dp(8));int from=j.optInt("time"),until=Timer.finish(j);
   ImageView calendar=new ImageView(this);calendar.setImageResource(R.drawable.ic_calendar);calendar.setColorFilter(on?blue:muted);
   r.addView(calendar,dp(24),dp(24));gap(r,10);
   TextView time=txt(clock(from)+" – "+clock(until),24,on?ink:muted,false);
   time.setMaxLines(1);time.setAutoSizeTextTypeUniformWithConfiguration(16,27,1,2);
   time.setTypeface(digits);flex(r,time);
   Switch sw=new Switch(this);sw.setChecked(on);sw.setContentDescription(time.getText()+" 开关");sw.setMinHeight(dp(48));
   sw.setThumbTintList(android.content.res.ColorStateList.valueOf(on?0xfffff7e7:muted));
   sw.setTrackTintList(android.content.res.ColorStateList.valueOf(on?blue:dark?0xff49494e:0xffd8d5cf));
   sw.setOnCheckedChangeListener((v,b)->{try{if(!b)Retry.cancel(this,j.optString("uid"));j.remove("skip");j.put("on",b).put("next",0);commit(j,false);}catch(Exception e){toast(e.toString());}});
   r.addView(sw);a.addView(r);
   a.addView(txt("↻  "+days(j.optInt("days"))+(until<=from?"  ·  次日截止":""),14,on?blue:muted,false));
   a.addView(txt((j.optBoolean("retry")?"⟳  失败后等 "+j.optInt("gap",60)+" 秒重试":"仅运行一次")+(j.optBoolean("sound")?(j.optBoolean("soundFirst")?" · ♫ 首次失败响铃":" · ♫ 到期响铃")+Bell.taskSeconds(this,j)+" 秒":""),13,muted,false));
   if(on){
    long skip=j.optLong("skip");boolean undo=Plan.canUndo(System.currentTimeMillis(),skip);
    long when=undo?skip:j.optLong("next");
    TextView onceButton=btn(undo?"撤销跳过 · "+fmt(when,"MM月dd日 HH:mm"):"跳过下一次 · "+fmt(when,"MM月dd日"),blue,card,()->{
     String q=undo?"恢复 "+fmt(when,"MM月dd日 HH:mm")+" 的任务？":"仅跳过 "+fmt(when,"MM月dd日 HH:mm")+" 这一次？当天这轮不执行也不响铃，之后自动恢复。";
     new Popup(this).setTitle(undo?"撤销跳过":"跳过下一次").setMessage(q).setNegativeButton("取消",null).setPositiveButton(undo?"恢复":"确认跳过",(d,x)->{
      if(!Timer.skipOnce(this,j.optString("uid"),when,undo))toast("计划已变化，请查看最新时间");draw();
     }).show();
    });onceButton.setTextSize(13);onceButton.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);onceButton.setPadding(0,0,0,0);a.addView(onceButton,-1,-2);
   }
   a.setOnClickListener(v->editor(idx));
   new TaskSwipe(this,a,idx,j.optString("uid"));
  }
 }
 void commit(JSONObject edited,boolean adding)throws JSONException{
  synchronized(Timer.class){
   JSONArray latest=list(this,"tasks");int idx=-1;
   for(int i=0;i<latest.length();i++)if(latest.getJSONObject(i).getString("uid").equals(edited.getString("uid"))){idx=i;break;}
   if(adding&&idx<0)latest.put(edited);
   else if(!adding&&idx>=0)latest.put(idx,edited);
   else {toast("任务已变化，请重新编辑");draw();return;}
   save(this,latest);refresh(this,false);
  }
  draw();
 }
 EditText number(String value){EditText e=new EditText(this);e.setInputType(2);e.setText(value);e.setSelectAllOnFocus(true);return e;}
 void editor(int idx){
  JSONObject j=idx<0?new JSONObject():tasks.optJSONObject(idx);int[] m={j.optInt("time",405)};
  LinearLayout form=stack(false);form.setPadding(dp(20),dp(10),dp(20),0);
  int[] end={idx<0?420:Timer.finish(j)};
  LinearLayout times=stack(true),left=stack(false),right=stack(false);
  left.addView(txt("开始时间",14,muted,true));right.addView(txt("截止时间",14,muted,true));
  TextView t=btn(clock(m[0]),blue,pale,()->{}),u=btn(clock(end[0]),blue,pale,()->{});
  t.setTextSize(24);u.setTextSize(24);
  left.addView(t);right.addView(u);flex(times,left);gap(times,10);flex(times,right);form.addView(times);
  TextView tip=txt("",13,muted,false);form.addView(tip);
  boolean[] follow={idx<0};
  Runnable hint=()->tip.setText(end[0]==m[0]?"开始和截止时间不能相同":(end[0]<m[0]?"次日截止。":"")+"时段内恢复就补执行，晚启动不延后截止。");
  hint.run();
  t.setOnClickListener(v->new TimePickerDialog(this,(picker,h,min)->{m[0]=h*60+min;if(follow[0]){end[0]=(m[0]+15)%1440;u.setText(clock(end[0]));}t.setText(clock(m[0]));hint.run();},m[0]/60,m[0]%60,true).show());
  u.setOnClickListener(v->new TimePickerDialog(this,(picker,h,min)->{follow[0]=false;end[0]=h*60+min;u.setText(clock(end[0]));hint.run();},end[0]/60,end[0]%60,true).show());
  gap(form,16);form.addView(txt("重复星期",15,muted,true));LinearLayout line=stack(true);boolean[] selected=new boolean[7];
  LinearLayout presets=stack(true);
  String[] names={"每天","周一至五","周末"};
  int[] masks={127,31,96};
  TextView[] weekdays=new TextView[7];
  for(int i=0;i<3;i++){
   final int mask=masks[i];
   if(i>0)gap(presets,5);
   TextView preset=btn(names[i],blue,pale,()->{
    for(int d=0;d<7;d++)if(selected[d]!=((mask&(1<<d))!=0))weekdays[d].callOnClick();
   });
   preset.setTextSize(14);preset.setPadding(0,dp(8),0,dp(8));flex(presets,preset);
  }
  form.addView(presets);gap(form,6);
  for(int i=0;i<7;i++){
   if(i>0)gap(line,4);
   final int d=i;selected[i]=(j.optInt("days",127)&(1<<i))!=0;
   TextView b=btn(""+"一二三四五六日".charAt(i),selected[i]?(dark?bg:-1):muted,selected[i]?blue:pale,()->{});
   weekdays[d]=b;b.setPadding(0,dp(10),0,dp(10));
   b.setOnClickListener(v->{selected[d]=!selected[d];b.setTextColor(selected[d]?-1:muted);b.setBackground(shape(selected[d]?blue:pale,12));});flex(line,b);
  }
  form.addView(line);gap(form,10);
  LinearLayout extra=stack(false);
  TextView more=btn("",blue,pale,()->{});
  form.addView(more);form.addView(extra);extra.setVisibility(View.GONE);
  Switch retry=new Switch(this);retry.setText("失败后自动重试");retry.setTextSize(16);retry.setTextColor(ink);retry.setMinHeight(dp(48));retry.setChecked(j.optBoolean("retry",true));extra.addView(retry);
  LinearLayout options=stack(true);
  EditText secs=number(""+j.optInt("gap",60));
  flex(options,txt("重试间隔（秒）",14,muted,true));options.addView(secs,dp(90),-2);
  options.setVisibility(retry.isChecked()?0:8);extra.addView(options);
  Switch alarm=new Switch(this);alarm.setText("失败响铃");alarm.setTextSize(16);alarm.setTextColor(ink);alarm.setMinHeight(dp(48));alarm.setChecked(j.optBoolean("sound"));extra.addView(alarm);
  LinearLayout sounds=stack(false);
  int[] when={j.optBoolean("soundFirst")?1:0},length={j.optInt("soundSeconds",0)};
  int[] durations={0,10,30,60,120};
  String[] labels={"默认（"+p(this).getInt("seconds",30)+" 秒）","10 秒","30 秒","60 秒","120 秒"};
  TextView timing=btn("",blue,pale,()->{}),durationButton=btn("",blue,pale,()->{});
  TextView help=txt("",13,muted,false);
  Runnable updateSound=()->{
   timing.setText(when[0]==1?"首次失败就响":"截止仍未成功才响");
   durationButton.setText("响铃时长  ·  "+(length[0]==0?labels[0]:length[0]+" 秒"));
   help.setText(when[0]==1?"每轮只响一次，重试和截止时不再重复提醒。":"截止前未确认成功才响，重试期间不响。");
  };
  timing.setOnClickListener(v->new Popup(this).setTitle("响铃时机").setSingleChoiceItems(
   new String[]{"截止仍未成功才响","首次失败就响"},when[0],(d,i)->{when[0]=i;updateSound.run();d.dismiss();}).show());
  durationButton.setOnClickListener(v->{
   int current=0;for(int i=0;i<durations.length;i++)if(length[0]==durations[i])current=i;
   new Popup(this).setTitle("响铃时长").setSingleChoiceItems(labels,current,(d,i)->{
    length[0]=durations[i];updateSound.run();d.dismiss();
   }).show();
  });
  sounds.addView(timing);gap(sounds,6);sounds.addView(durationButton);sounds.addView(help);updateSound.run();
  sounds.setVisibility(alarm.isChecked()?View.VISIBLE:View.GONE);extra.addView(sounds);
  Runnable summary=()->more.setText(extra.getVisibility()==View.VISIBLE?"收起重试与响铃":
    (retry.isChecked()?"每 "+secs.getText()+" 秒重试":"不重试")+" · "+(alarm.isChecked()?"失败响铃":"静音")+"  ﹀");
  summary.run();
  more.setOnClickListener(v->{extra.setVisibility(extra.getVisibility()==View.VISIBLE?View.GONE:View.VISIBLE);summary.run();});
  form.addView(txt("启用后将按时正式提交",13,muted,false));
  ScrollView sc=new ScrollView(this);sc.addView(form);
  alarm.setOnCheckedChangeListener((v,on)->{
   sounds.setVisibility(on?View.VISIBLE:View.GONE);
   if(on)sc.post(()->sc.smoothScrollTo(0,form.getHeight()));
  });
  retry.setOnCheckedChangeListener((v,on)->options.setVisibility(on?0:8));
  AlertDialog.Builder b=new Popup(this).sheet().setTitle(idx<0?"添加任务":"编辑任务").setView(sc).setNegativeButton("取消",null).setPositiveButton("保存",null);
  if(idx>=0)b.setNeutralButton("删除",(d,x)->deleteTask(j.optString("uid")));
  AlertDialog dlg=b.show();
  dlg.getButton(-1).setOnClickListener(v->{
   try{
    int mask=0;for(int i=0;i<7;i++)if(selected[i])mask|=1<<i;
    if(mask==0){toast("至少选择一天");return;}

    int duration=Plan.span(m[0],end[0]);
    if(duration==0){toast("开始和截止时间不能相同");return;}
    int interval=j.optInt("gap",60);
    if(retry.isChecked()){
     try{interval=Integer.parseInt(secs.getText().toString());RetryPlan.next(0,Long.MAX_VALUE,interval);}
     catch(Exception e){extra.setVisibility(View.VISIBLE);summary.run();toast("重试间隔填 10–3600 秒");return;}
     if(interval>=duration*60){extra.setVisibility(View.VISIBLE);summary.run();toast("间隔需要短于执行时段");return;}
    }
    if(alarm.isChecked()&&!Bell.available(this)){toast("请先开启 AutoCheckIn 通知和失败响铃控制");open(2);return;}
    j.put("kind",RunType.ORIGINAL);j.remove("package");
    j.put("finish",end[0]).put("gap",interval).put("sound",alarm.isChecked())
     .put("soundFirst",when[0]==1).put("soundSeconds",length[0]);
    if(!j.has("uid"))j.put("uid",java.util.UUID.randomUUID().toString());
    Retry.cancel(this,j.optString("uid"));
    j.put("retry",retry.isChecked());
    j.remove("skip");j.put("time",m[0]).put("days",mask).put("on",j.optBoolean("on",true)).put("next",0);
    dlg.dismiss();commit(j,idx<0);
   }catch(Exception e){toast("无法保存，请检查时间设置");}
  });
 }
 void diagnostics(){
  new Popup(this).setTitle("检查与诊断").setItems(new String[]{"故障排查","连接记录","诊断报告"},(d,i)->{
   if(i==0)Report.troubleshoot(this);
   if(i==1)new Popup(this).setTitle("无障碍 · "+Access.status(this))
    .setMessage("连接记录 · 最新在前\n\n"+Report.timeline(this,40)).setPositiveButton("关闭",null).show();
   if(i==2)Report.preview(this);
  }).show();
 }
 void metric(LinearLayout row,String label,String value){
  LinearLayout cell=stack(false);
  cell.addView(numberText(value,25,blue),-1,dp(36));
  cell.addView(txt(label,13,ink,false));flex(row,cell);
 }
 void weekly(TimelineRule.Week stats){
  LinearLayout box=mountains(true),metrics=stack(true);
  box.addView(txt("最近 7 天 · 定时任务",16,ink,true));gap(box,6);
  metric(metrics,"成功",stats.success+" 次");
  metric(metrics,"失败",stats.failed+" 次");
  metric(metrics,"成功率",stats.rate());
  box.addView(metrics);gap(box,9);
  LinearLayout days=stack(true);
  for(int i=0;i<7;i++){
   TimelineRule.Result r=stats.daily[i];
   View dot=new View(this);
   dot.setBackground(shape(r==TimelineRule.Result.NONE?(dark?0xff777881:0xffada89f):r==TimelineRule.Result.SUCCESS?good():
     r==TimelineRule.Result.FAILED?negative():caution(),6));
   dot.setContentDescription(stats.dates[i]+" "+TimelineRule.label(r));
   days.addView(dot,dp(10),dp(10));gap(days,8);
  }
  if(stats.verify>0)days.addView(txt("待核对 "+stats.verify+" 次",12,caution(),true));
  box.addView(days);
  box.setOnClickListener(v->new Popup(this).setTitle("统计说明")
   .setMessage("仅统计最近 100 条记录中近 7 天的定时任务，按计划时间归类。重试不重复计数。成功率仅使用明确完成或失败的任务。\n\n圆点从左到右为六天前至今天。红色表示当天有失败，橙色表示待核对，绿色表示已完成，灰色表示暂无结果。")
   .setPositiveButton("知道了",null).show());
 }
 void logs(){
  JSONArray records=list(this,"logs");
  body.addView(btn(calendarMode?"切换至列表  ›":"日历与月报  ›",blue,pale,()->{calendarMode=!calendarMode;draw();}));gap(body,12);
  if(calendarMode){new MonthView(this);return;}
  weekly(week(records));
  LinearLayout filters=stack(true);filters.setBackground(shape(dark?card:0xffeadeca,14));
  filters.setPadding(dp(3),dp(3),dp(3),dp(3));
  String[] values={"全部","正式任务","试运行","异常"};
  for(int i=0;i<values.length;i++){
   final int choice=i;boolean selected=logFilter==i;
   TextView button=btn(values[i],selected?(dark?bg:-1):ink,selected?blue:0,()->{logFilter=choice;draw();});
   button.setSelected(selected);button.setTextSize(14);button.setMinHeight(dp(44));button.setPadding(dp(4),dp(6),dp(4),dp(6));flex(filters,button);
  }
  body.addView(filters);gap(body,10);
  java.util.Calendar date=java.util.Calendar.getInstance();
  String today=fmt(date.getTimeInMillis(),"MM/dd");
  date.add(java.util.Calendar.DAY_OF_MONTH,-1);
  String yesterday=fmt(date.getTimeInMillis(),"MM/dd"),last="";
  LinearLayout group=null;
  for(int i=0;i<records.length();i++){
   JSONArray entry=records.optJSONArray(i);
   if(entry==null||!TimelineRule.include(logFilter,entry.optString(1),entry.optBoolean(3)))continue;
   String stamp=Diagnosis.date(entry.optString(0));
   String day=TimelineRule.day(stamp,today,yesterday);
   if(!day.equals(last)){
    body.addView(txt(day,15,muted,true));gap(body,5);last=day;
    group=panel();group.setPadding(dp(12),dp(3),dp(12),dp(3));
   }
   if(group!=null)timelineEntry(group,entry,stamp);
  }
  if(group==null)panel().addView(txt(logFilter==0?"还没有运行记录":"暂无"+values[logFilter]+"记录",15,muted,false));
 }
 final class TimelineRail extends FrameLayout{
  final boolean first;boolean tail;
  final Paint paint=new Paint();
  TimelineRail(boolean first){
   super(Main.this);this.first=first;setWillNotDraw(false);
   paint.setColor(dark?0xff594725:0xffd8bf8d);paint.setStrokeWidth(dp(1));
  }
  protected void onDraw(Canvas canvas){
   float x=getWidth()/2f,y=getHeight()/2f;
   canvas.drawLine(x,first?y:0,x,tail?getHeight():y,paint);
  }
 }
 void timelineEntry(LinearLayout group,JSONArray entry,String stamp){
  boolean ok=entry.optBoolean(3),first=group.getChildCount()==0;
  boolean observed=ok&&entry.optString(1).equals("仅测试定位 · 观察结束");
  String title=entry.optString(1);
  TimelineRule.Result state=TimelineRule.result(title,entry.optString(2),ok);
  boolean pending=state==TimelineRule.Result.VERIFY||state==TimelineRule.Result.WAIT||state==TimelineRule.Result.STOPPED;
  String outcome=observed?ObservationRule.result(entry.optString(2)):pending?TimelineRule.label(state):ok?"成功":"失败";
  int tint=observed?("范围外".equals(outcome)?caution():blue):pending?caution():ok?good():negative();
  LinearLayout line=stack(true);line.setMinimumHeight(dp(62));
  if(!first){
   TimelineRail previous=(TimelineRail)((LinearLayout)group.getChildAt(group.getChildCount()-1)).getChildAt(0);
   previous.tail=true;previous.invalidate();
  }
  TimelineRail rail=new TimelineRail(first);
  ImageView marker=symbol(observed?R.drawable.ic_pin:pending?R.drawable.ic_alarm:ok?R.drawable.ic_check:R.drawable.ic_alert,dark?bg:-1,tint);
  marker.setPadding(dp(3),dp(3),dp(3),dp(3));
  rail.addView(marker,new FrameLayout.LayoutParams(dp(20),dp(20),Gravity.CENTER));
  line.addView(rail,dp(24),-1);gap(line,10);
  LinearLayout contents=stack(false);contents.setPadding(0,dp(6),0,dp(6));
  contents.addView(numberText(stamp.length()==14?stamp.substring(6):stamp,16,ink),-1,dp(25));
  TextView name=txt(title,13,muted,false);name.setMaxLines(2);name.setEllipsize(android.text.TextUtils.TruncateAt.END);
  contents.addView(name);flex(line,contents);gap(line,6);
  TextView result=txt(outcome,13,tint,true);line.addView(result);line.addView(txt(" ›",20,muted,false));
  line.setOnClickListener(v->{
   String detail=entry.optString(2);
   AlertDialog.Builder dialog=new Popup(this).setTitle(title).setPositiveButton("关闭",null);
   if(!ok){
    detail=RunHistory.advice(entry)+"\n\n现场状态\n"+RunHistory.safe(entry.optJSONObject(4))+"\n\n运行详情\n"+detail;
    dialog.setNegativeButton("复制诊断",(d,i)->RunHistory.copy(this,entry));
    dialog.setNeutralButton("检查当前设置",(d,i)->openGuide());
   }
   dialog.setMessage(detail).show();
  });
  group.addView(line);
 }
 void trialMenu(){
  if(p(this).getLong("trialDue",0)==0){Trial.choose(this);return;}
  new Popup(this).setMessage("取消这次锁屏试运行？")
   .setPositiveButton("取消试运行",(d,i)->{Trial.cancel(this);draw();if(setup!=null)setup.refresh();})
   .setNegativeButton("保留",null).show();
 }
 void runMenu(){
  String trial=p(this).getLong("trialDue",0)>0?"取消锁屏试运行":"锁屏试运行 · 不提交";
  new Popup(this).setTitle("手动运行").setItems(new String[]{"试运行至打卡页 · 不提交",trial,"立即运行 · 正式提交","倒计时 · 正式提交"},(d,i)->{
   if(i==1)trialMenu();else runItem(i==0?2:i-2);
  }).setNeutralButton("手动任务响铃",(d,i)->new BellSettings(this)).setNegativeButton("关闭",null).show();
 }
 boolean readyToRun(){
  Preflight.Problems issues=Preflight.check(this);
  if(issues.first==null)return true;
  new Popup(this).setTitle("运行前请先检查").setMessage(issues.messages.get(0))
   .setPositiveButton("去处理",(d,i)->fixFirst(issues.first)).setNegativeButton("取消",null).show();
  return false;
 }
 void verifyLogin(){
  if(getPackageManager().getLaunchIntentForPackage(Preflight.DELI)==null){toast("请先安装得力e+");return;}
  if(!Access.issue(this).isEmpty()){toast("请先连接无障碍服务");return;}
  start(this,10,"核验得力e+登录");
 }
 void testMenu(){
  String[] categories={"亮屏与解锁","应用与地图","通知与定时"};
  int[][] indices={{3,4,7,13},{6,12},{8,10,11}};
  String[][] labels={{"测试亮屏 · 5 秒后","测试解锁 · 5 秒后","测试熄屏","检测图案锁屏页 · 5 秒后上滑，不输入"},{"打开得力e+","检测地图网络"},{"测试通知","测试运行进度 · 10 秒","定时自检 · 15 秒"}};
  new Popup(this).setTitle("选择测试项目").setItems(categories,(d,i)->
   new Popup(this).setTitle(categories[i]).setItems(labels[i],(dd,k)->runItem(indices[i][k])).show()).show();
 }
 void runItem(final int i){
  if(i==13){WakeTest.plan(this,false,true);return;}
  if(i<=2&&!readyToRun())return;
  if(i==12){Preflight.probe(this);return;}
  String[] items={"立即运行","倒计时","试运行至打卡页面，不提交","测试亮屏","测试解锁",null,"打开得力e+","测试熄屏","测试通知",null,"测试运行进度（10 秒）","定时自检"};

   if(i==0)new Popup(this).setMessage("将正式提交打卡。即使此前已成功，本次也会尝试再次打卡。").setPositiveButton("立即运行",(dd,x)->start(this,0,"手动运行")).setNegativeButton("取消",null).show();
   else if(i==1){EditText e=number("5");new Popup(this).setTitle("倒计时 · 正式提交").setMessage("输入秒数，开始后将覆盖原倒计时。到时会正式提交，允许重复打卡。").setView(e).setPositiveButton("开始",(dd,x)->{
    try{int s=Integer.parseInt(e.getText().toString());if(s<1||s>86400)throw new Exception();p(this).edit().putLong("once",System.currentTimeMillis()+s*1000L).commit();refresh(this,false);draw();}catch(Exception ex){toast("请输入 1–86400 秒");}
   }).setNegativeButton("取消",null).show();}
   else if(i==11)AlarmCheck.test(this);
   else if(i==10){tab=0;start(this,8,items[i]);draw();}
   else if(i==8){if(!notifications())permissions();else notifyUser(this,"通知测试","AutoCheckIn 可以发送运行结果");}
   else if(i==3||i==4)WakeTest.plan(this,i==4);
   else if(i==2||i==6||i==7)start(this,i==2?6:i-2,items[i]);
 }
 void choose(String key,String name,String[] values,int def){
  new Popup(this).setTitle(name).setSingleChoiceItems(values,p(this).getInt(key,def),(d,x)->{
   p(this).edit().putInt(key,x).apply();
   if(key.equals("progressStyle")){
    if(!InsightRule.notifyProgress(x))getSystemService(NotificationManager.class).cancel(Monitor.NOTICE);
    for(String uid:Retry.ids(this)){
     JSONObject j=Retry.get(this,uid);
     if(j!=null&&(Retry.running==null||!Retry.running.id.equals(uid)))RetryNotice.show(this,uid,j);
    }
   }
   d.dismiss();if(key.equals("theme")){recreate();return;}draw();
   if(key.equals("notice")&&x!=0&&!notifications())open(2);
  }).show();
 }
 boolean notifications(){
  NotificationManager n=getSystemService(NotificationManager.class);
  NotificationChannel result=n.getNotificationChannel("result");
  return n.areNotificationsEnabled()&&result!=null&&result.getImportance()>0;
 }
 void viewMode(){
  new Popup(this).setTitle("控件兼容模式").setSingleChoiceItems(
   new String[]{"标准 · 默认范围","增强 · 更多控件，可能稍慢"},Flow.enhanced(this)?1:0,(d,i)->{
    d.dismiss();
    if(Flow.busy.get()){toast("请等任务结束后切换");return;}
    boolean extra=i==1;
    Flow f=Flow.active;
    if(f!=null&&!f.applyViews(extra)){
     f.applyViews(Flow.enhanced(this));Report.event(this,18);
     toast("系统未应用设置，已保留原选项");return;
    }
    p(this).edit().putBoolean("extraViews",extra).apply();
    toast(f==null?"无障碍连接后生效":"控件模式已更新");draw();
   }).setNegativeButton("取消",null).show();
 }
 void settings(){
  displayedAccess=Access.status(this);
  Preflight.Problems checks=Preflight.check(this);
  Preflight.BatteryStatus battery=Preflight.batteryStatus(this);
  boolean exempt=battery==Preflight.BatteryStatus.EXEMPT;
  boolean ready=checks.first==null&&!windowUnclear&&exempt;
  LinearLayout banner=mountains(true),line=stack(true),copy=stack(false);
  ImageView mark=symbol(ready?R.drawable.ic_check:R.drawable.ic_alert,dark?bg:-1,ready?good():caution());
  mark.setPadding(dp(7),dp(7),dp(7),dp(7));line.addView(mark,dp(36),dp(36));gap(line,12);
  copy.addView(txt(ready?"运行环境正常":checks.first!=null?"还有 "+checks.messages.size()+" 项待处理":windowUnclear?"页面读取待确认":"电池优化待检查",17,ink,true));
  copy.addView(txt(ready?"必要配置已完成":checks.first!=null?checks.messages.get(0):windowUnclear?"返回任务页重新检测":"电池优化"+battery.label+"，点此查看",13,ink,false));
  flex(line,copy);banner.addView(line);banner.setOnClickListener(v->{
   if(ready)new Health(this).show();else if(checks.first!=null)openGuide();else if(windowUnclear){tab=0;draw();probeWindow(0);}else openBatterySettings();
  });
  section("常用设置");
  boolean target=MockLocation.hasTarget(this);
  permissionRow("目标位置",target?"已设置":"去选点",target,this::openMapPicker);
  option("解锁与亮屏",UnlockSettings.summary(this),()->new UnlockSettings(this).show());
  option("通知与提醒",notices[p(this).getInt("notice",1)],()->settingsMenu("通知与提醒",
   new String[]{"何时通知","运行进度"},new Runnable[]{
    ()->choose("notice","运行结果通知",notices,1),
    ()->choose("progressStyle","运行进度",new String[]{"通知栏进度条","通知栏和顶部流动彩条（触摸穿透）","关闭运行进度通知"},ProgressRule.DEFAULT_STYLE)}));
  int end=p(this).getInt("end",0);
  option("签到成功后",ends[end>=0&&end<ends.length?end:0],()->choose("end","正式签到成功后",ends,0));
  section("自动化与安全");
  boolean[] granted=checks();
  permissionRow(names[0],Access.status(this),granted[0],()->open(0));
  permissionRow("电池优化",battery.label,exempt,this::openBatterySettings);
  option("后台健康检查","状态与建议",()->new Health(this).show());
  option("权限与后台",permissionsExpanded?"收起":"查看",()->{permissionsExpanded=!permissionsExpanded;draw();});
  if(permissionsExpanded)permissionDetails(granted);
  option("核验登录",ProtectionRule.verifiedBefore(System.currentTimeMillis(),p(this).getLong("loginChecked",0))?"自动复查":"首次核验",this::verifyLogin);
  section("更多");
  option("外观主题",themes[p(this).getInt("theme",0)],this::chooseTheme);
  toggle("dynamic","山景随时间变化");
  toggle("haptics","导航与排序触感");
  option("设备与流程测试","不提交",this::testMenu);
  option("高级设置","定位与控件",this::advancedSettings);
  option("使用帮助","引导与文档",()->settingsMenu("使用帮助",new String[]{"新手引导","使用文档","故障排查"},
   new Runnable[]{this::openGuide,()->Manual.show(this),()->Report.troubleshoot(this)}));
  option("关于 AutoCheckIn",AppVersion.NAME,()->settingsMenu("关于 AutoCheckIn",new String[]{"检查更新","更新内容","隐私说明与使用风险","支持开发者"},
   new Runnable[]{()->updater.check(true),this::showNews,()->Info.show(this,false),this::showSupport}));
  settingGroup=null;
  TextView footer=txt("LiYangke-Dev  ·  AAAsuperman",12,muted,false);footer.setGravity(Gravity.CENTER);body.addView(footer);
 }
 boolean permissionsExpanded;
 void settingsMenu(String title,String[] choices,Runnable[] actions){
  new Popup(this).setTitle(title).setItems(choices,(d,i)->actions[i].run()).setNegativeButton("关闭",null).show();
 }
 void permissionDetails(boolean[] granted){
  permissionRow(names[3],"按需查看",null,()->open(3));
  permissionRow(names[1],granted[1]?"已允许":"待设置",granted[1],()->open(1));
  permissionRow("通知权限",granted[2]?"已开启":"待设置",granted[2],()->open(2));
  if(Build.VERSION.SDK_INT>=34){
   boolean full=getSystemService(NotificationManager.class).canUseFullScreenIntent();
   permissionRow("全屏通知权限",full?"已允许":"增强亮屏可选",full?Boolean.TRUE:null,this::fullScreenAccess);
  }
  boolean fine=MockLocation.locationPermission(this),mock=MockLocation.mockAppAllowed(this),enabled=MockLocation.locationEnabled(this);
  permissionRow("精确位置",fine?"已允许":"待设置",fine,this::locationAccess);
  permissionRow("系统定位",enabled?"已开启":"待开启",enabled,()->fixFirst(Preflight.Fix.LOCATION));
  permissionRow("模拟位置应用",mock?"已选择":"待选择",mock,this::openDevOptions);
 }
 private static final String SUPPORT_URL="https://afdian.com/a/LiYangke-Dev";
 int supportInk(){return dark?0xffffbacd:0xffa52851;}
 int supportFill(){return dark?0xff402431:0xffffe7ef;}
 AlertDialog supportCard(String title,String message,String action,String close,Runnable next){
  ScrollView scroll=new ScrollView(this);
  LinearLayout content=stack(false);content.setGravity(Gravity.CENTER_HORIZONTAL);
  content.setPadding(dp(22),dp(12),dp(22),dp(4));scroll.addView(content);
  TextView copy=txt(message,15,ink,false);copy.setLineSpacing(dp(3),1);
  content.addView(copy,-1,-2);gap(content,14);
  AlertDialog dialog=new Popup(this).setTitle(title).setView(scroll).setNegativeButton(close,null).create();
  content.addView(btn(action,supportInk(),supportFill(),()->{dialog.dismiss();next.run();}),-2,-2);
  dialog.show();return dialog;
 }
 void newsItem(LinearLayout parent,int icon,int tint,int fill,String title,String detail){
  LinearLayout line=stack(true),copy=stack(false);
  line.setGravity(Gravity.TOP);
  line.addView(symbol(icon,tint,fill),dp(40),dp(40));gap(line,13);
  copy.addView(txt(title,16,ink,true));
  TextView text=txt(detail,14,muted,false);text.setLineSpacing(dp(2),1);
  copy.addView(text);flex(line,copy);parent.addView(line,-1,-2);
 }
 void showNews(){
  if(newsDialog!=null&&newsDialog.isShowing())return;
  LinearLayout shell=stack(false),head=stack(false),items=stack(false);
  shell.setPadding(dp(12),dp(12),dp(12),dp(10));
  head.setBackground(shape(pale,18));head.setPadding(dp(16),dp(11),dp(16),dp(12));
  LinearLayout line=stack(true);
  flex(line,txt("本次更新",22,ink,true));
  TextView version=txt("v"+AppVersion.NAME,12,blue,true);
  version.setBackground(shape(card,12));version.setPadding(dp(10),dp(5),dp(10),dp(5));
  line.addView(version);head.addView(line);
  View trace=new View(this);trace.setBackground(new GoldTrace(dark,false,getResources().getDisplayMetrics().density));
  head.addView(trace,-1,dp(13));
  shell.addView(head,-1,-2);
  ScrollView scroll=new ScrollView(this);scroll.addView(items);
  items.setPadding(dp(8),dp(18),dp(8),dp(8));
  newsItem(items,R.drawable.ic_calendar,blue,pale,"日历与月报","记录页可按天查看定时任务，失败详情支持复制脱敏诊断。");
  gap(items,12);
  newsItem(items,R.drawable.ic_bell,blue,pale,"应用内更新","每天打开应用时自动检查一次 GitHub 正式版。也可在设置的「关于 AutoCheckIn」中手动检查。");
  gap(items,12);
  newsItem(items,R.drawable.ic_alarm,blue,pale,"重新打卡时等待定位刷新","从上次成功页返回后，应用会等待定位刷新。仍在范围外时停止，不提交。");
  gap(items,12);
  newsItem(items,R.drawable.pulse,blue,pale,"快捷入口","点记录页右上角查看诊断工具。设置中的使用帮助提供新手引导和使用文档。");
  gap(items,16);
  LinearLayout thanks=stack(false);thanks.setGravity(Gravity.CENTER_HORIZONTAL);
  thanks.addView(btn("☕  打赏支持  ♡",supportInk(),supportFill(),()->{newsDialog.dismiss();showSupport();}),-2,-2);
  thanks.addView(txt("所有功能免费，感谢你的支持",12,muted,false));
  items.addView(thanks,-1,-2);
  shell.addView(scroll,new LinearLayout.LayoutParams(-1,-2,1));
  shell.addView(btn("知道了",dark?bg:card,blue,()->newsDialog.dismiss()),-1,-2);
  newsDialog=new Popup(this).setView(shell).create();
  newsDialog.setOnDismissListener(d->{
   if(newsDialog==d)newsDialog=null;
   if(visible.get()==this&&!isFinishing()&&!isDestroyed())probeWindow(0);
  });
  newsDialog.show();
 }
 void showSupport(){
  supportCard("感谢你的支持 ♡","如果 AutoCheckIn 帮到了你，欢迎请我们喝杯咖啡 (｡･ω･｡)ﾉ\n\n打赏完全自愿，所有功能均可免费使用。点击下方按钮将打开 LiYangke-Dev 的爱发电主页，支付由爱发电处理。",
   "☕  前往爱发电","暂时不了",()->{
    try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(SUPPORT_URL)));}
    catch(ActivityNotFoundException|SecurityException e){
     TextView link=txt(SUPPORT_URL,15,ink,false);
     link.setTextIsSelectable(true);
     link.setPadding(dp(24),dp(16),dp(24),dp(12));
     new Popup(this).setTitle("无法打开爱发电")
      .setMessage("请长按复制链接，在浏览器中打开。").setView(link)
      .setPositiveButton("关闭",null).show();
    }
   });
 }
 void openGuide(){
  if(setup!=null){setup.refresh();return;}
  setup=new DeviceSetup(this);setup.open();
 }
 void advancedSettings(){
  settingsMenu("高级设置",new String[]{"控件兼容模式 · "+(Flow.enhanced(this)?"增强":"标准"),"重新定位按钮检测 · 不点击",
    "仅测试定位 · 30 秒不提交","清除目标位置"},new Runnable[]{this::viewMode,()->ControlSettings.show(this),this::observeLocation,this::clearTarget});
 }
 void fullScreenAccess(){
  if(!getSystemService(NotificationManager.class).areNotificationsEnabled()){open(2);return;}
  try{startActivity(new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,Uri.parse("package:"+getPackageName())));}
  catch(RuntimeException ex){openDetails();}
 }
 void clearTarget(){
  if(!MockLocation.hasTarget(this)){toast("尚未设置目标位置");return;}
  new Popup(this)
   .setMessage("清除当前目标位置？未重新选点前，计划仍会触发检查，但不会进入打卡流程。")
   .setNegativeButton("取消",null).setPositiveButton("清除",(d,i)->{
    if(Flow.busy.get()||MockLocation.manual()){toast("请先结束任务或关闭虚拟定位");return;}
    if(!MockLocation.clearTarget(this))toast("清除失败，请重试");
    draw();
   }).show();
 }
 void option(String label,String value,Runnable action){
  permissionRow(label,value,null,action);
 }
 void settingIcon(LinearLayout line,String label){
  int resource,color;
  switch(label){
   case "通知与提醒":resource=R.drawable.ic_bell;color=0;break;
   case "后台健康检查":resource=R.drawable.pulse;color=2;break;
   case "山景随时间变化":resource=R.drawable.theme_sun;color=1;break;
   case "导航与排序触感":resource=R.drawable.ic_sliders;color=1;break;
   case "权限与后台":resource=R.drawable.ic_shield;color=0;break;
   case "使用帮助":resource=R.drawable.guide_bulb;color=0;break;
   case "关于 AutoCheckIn":resource=R.drawable.ic_alarm;color=0;break;
   case "无障碍服务":resource=R.drawable.ic_access;color=0;break;
   case "电池优化":resource=R.drawable.ic_shield;color=1;break;
   case "后台与自启动":resource=R.drawable.ic_layers;color=1;break;
   case "精确闹钟":resource=R.drawable.ic_alarm;color=3;break;
   case "全屏通知权限":case "通知权限":resource=R.drawable.ic_bell;color=0;break;
   case "何时通知":resource=R.drawable.ic_sliders;color=1;break;
   case "运行进度":resource=R.drawable.ic_list;color=0;break;
   case "目标位置":resource=R.drawable.ic_pin;color=2;break;
   case "精确位置":resource=R.drawable.ic_crosshair;color=0;break;
   case "系统定位":resource=R.drawable.ic_pin;color=1;break;
   case "模拟位置应用":resource=R.drawable.ic_map;color=2;break;
   case "仅测试定位":resource=R.drawable.pulse;color=2;break;
   case "清除目标位置":resource=R.drawable.ic_bin;color=4;break;
   case "签到成功后":resource=R.drawable.theme_moon;color=2;break;
   case "解锁与亮屏":resource=R.drawable.lock_trial;color=1;break;
   case "核验登录":resource=R.drawable.ic_shield;color=2;break;
   case "设备与流程测试":resource=R.drawable.pulse;color=0;break;
   case "控件兼容模式":resource=R.drawable.ic_display;color=1;break;
   case "重新定位按钮检测":resource=R.drawable.ic_crosshair;color=3;break;
   case "外观主题":resource=R.drawable.ic_contrast;color=1;break;
   case "隐私说明与使用风险":resource=R.drawable.ic_shield;color=0;break;
   case "高级设置":resource=R.drawable.ic_gear;color=5;break;
   default:resource=R.drawable.ic_gear;color=0;break;
  }
  ImageView mark=symbol(resource,color==4?negative():blue,0);
  int inset=dp(3);
  mark.setPadding(inset,inset,inset,inset);
  line.addView(mark,dp(27),dp(27));gap(line,10);
 }
 void permissionRow(String label,String state,Boolean ok,Runnable action){
  if(settingGroup.getChildCount()>0){
   View divider=new View(this);divider.setBackgroundColor(dark?0xff303036:0xffeae6dd);
   settingGroup.addView(divider,-1,dp(1));
  }
  LinearLayout line=stack(true);line.setMinimumHeight(dp(53));
  line.setPadding(dp(12),dp(3),dp(12),dp(3));
  settingIcon(line,label);flex(line,txt(label,15,ink,true));
  int color=ok==null?muted:ok?good():caution();
  TextView value=txt(state,13,color,false);
  value.setMaxWidth(dp(114));value.setGravity(Gravity.END);
  line.addView(value);gap(line,7);line.addView(txt("›",21,muted,false));
  line.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(dark?0x22ffffff:0x1883560f),null,shape(-1,12)));
  line.setOnClickListener(v->action.run());settingGroup.addView(line);
 }
 void locationAccess(){
  if(MockLocation.locationPermission(this)||p(this).getBoolean("askedLocation",false)){
   openDetails();return;
  }
  p(this).edit().putBoolean("askedLocation",true).apply();
  requestPermissions(new String[]{"android.permission.ACCESS_COARSE_LOCATION","android.permission.ACCESS_FINE_LOCATION"},3);
 }
 String locationFlowName(){return "内置定位 → 得力e+";}
 void openMapPicker(){
  if(MockLocation.manual()){toast("请先关闭虚拟定位再选点");return;}
  if(Flow.busy.get()){toast("请等任务结束后再修改目标位置");return;}
  try{startActivity(new Intent(this,MapPicker.class));}
  catch(Exception e){toast("无法打开地图选点");}
 }
 void openDevOptions(){
  try{startActivity(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS));}
  catch(Exception e){toast("请在系统设置中打开开发者选项");}
 }
 void observeLocation(){locationDialog(false);}
 void locationDialog(boolean standalone){
  if(Flow.busy.get()){toast("已有任务执行中，请稍后再试");return;}
  if(!standalone&&MockLocation.manual()){toast("请先在任务页关闭虚拟定位");return;}
  String issue=Observation.issue(this,standalone);
  if(!issue.isEmpty()){
   new Popup(this).setTitle("虚拟定位 · 准备").setMessage(issue)
    .setPositiveButton("去设置",(d,i)->{
     if(!standalone&&!Access.issue(this).isEmpty())open(0);
     else if(!MockLocation.hasTarget(this))openMapPicker();
     else if(!MockLocation.mockAppAllowed(this))openDevOptions();
     else if(!MockLocation.locationEnabled(this))fixFirst(Preflight.Fix.LOCATION);
     else if(!MockLocation.locationPermission(this))locationAccess();
     else toast(issue);
    }).setNegativeButton("取消",null).show();
   return;
  }
  if(standalone){
   try{
    LocationSwitch.start(this);
    toast("已开启虚拟定位，可能影响其他应用");
    draw();
   }catch(Exception failure){toast("开启失败，请检查定位权限和目标位置");draw();}
   return;
  }
  new Popup(this).setTitle("仅测试定位 · 观察得力e+")
   .setMessage(DeliState.hint(this)+"\n\n打开得力e+ 后只观察页面，不会点击重新定位或打卡。页面可能仍显示上次的位置。\n\n模拟定位会影响其他应用。请保持亮屏，不要操作打卡页面。30 秒后自动停止，也可在通知栏点「停止运行」。\n\n结束后到「记录」查看最后观察结果。观察结束不代表定位成功。")
   .setNegativeButton("取消",null)
   .setNeutralButton("地图选点",(d,i)->openMapPicker())
   .setPositiveButton("开始观察",(d,i)->start(this,Observation.MODE,"仅测试定位")).show();
 }
 String[] names={"无障碍服务","精确闹钟","通知","后台与自启动"};
 boolean[] checks(){return new boolean[]{Access.issue(this).isEmpty(),exact(this),notifications()};}
 void permissions(){
  String msg=Preflight.issues(this);
  new Popup(this).setTitle("检测结果")
   .setMessage((msg.isEmpty()?"可检测项已就绪":"待检查\n"+msg)+"\n\n"+Info.guide())
   .setPositiveButton("查看设置",(d,x)->{tab=2;draw();}).setNegativeButton("关闭",null).show();
 }
 void openBatterySettings(){
  toast("在全部应用中找到 AutoCheckIn，选择「不优化」或「无限制」");
  try{
   startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
  }catch(ActivityNotFoundException|SecurityException unavailable){
   openDetails();
  }
 }
 void openDetails(){
  try{startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));}
  catch(Exception ex){toast("请手动打开系统设置中的应用信息");}
 }
 void open(int i){
  if(i==3){Info.background(this);return;}
  if(i==1&&Build.VERSION.SDK_INT<31){toast("当前系统无需单独开启精确闹钟权限");return;}
  Uri u=Uri.parse("package:"+getPackageName());Intent app=new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,u);
  try{
   if(i==2&&Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0&&!p(this).getBoolean("asked",false)){
    p(this).edit().putBoolean("asked",true).apply();requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);return;}
   if(i==2){
    NotificationManager n=getSystemService(NotificationManager.class);
    NotificationChannel result=n.getNotificationChannel("result");
    if(n.areNotificationsEnabled()&&result!=null&&result.getImportance()==0){
     startActivity(new Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
       .putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()).putExtra(Settings.EXTRA_CHANNEL_ID,"result"));return;
    }
   }
   startActivity(i==0?new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS):i==1?new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,u):i==2?new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()):app);
  }catch(Exception e){openDetails();}
 }
}
