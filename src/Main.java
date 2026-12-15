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
 boolean dark;
 Bitmap landscape;
 int logFilter;
 ScrollView settingsScroll;int restoreSettingsY;
 final String[] themes={"跟随系统","白昼","黑夜"};
 LinearLayout body,root,settingGroup;
 DeviceSetup setup;boolean homeBusy;long homeTrial,homeOnce;
 JSONArray tasks;
 String[] ends={"保持当前页面","返回桌面","熄屏锁屏"},notices={"关闭","仅失败","成功和失败"};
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
  t.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(dark?0x22ffffff:0x18215edc),shape(back,12),shape(-1,12)));
  t.setOnClickListener(v->fn.run());return t;
 }
 void gap(LinearLayout a,int h){a.addView(new Space(this),dp(h),dp(h));}
 LinearLayout panel(){
  LinearLayout v=stack(false);GradientDrawable surface=shape(card,16);surface.setStroke(1,dark?0xff26384e:0xffdce4ef);v.setBackground(surface);v.setPadding(dp(18),dp(14),dp(18),dp(14));body.addView(v,-1,-2);gap(body,12);return v;
 }
 void row(String a,String b,Runnable fn){
  LinearLayout p;
  if(settingGroup==null)p=panel();
  else{
   if(settingGroup.getChildCount()>0){
    View line=new View(this);line.setBackgroundColor(dark?0xff303845:0xffedf0f5);
    settingGroup.addView(line,new LinearLayout.LayoutParams(-1,dp(1)));
   }
   p=stack(false);p.setPadding(dp(16),dp(12),dp(16),dp(12));p.setMinimumHeight(dp(64));settingGroup.addView(p);
  }
  LinearLayout r=stack(true),l=stack(false);if(settingGroup!=null)settingIcon(r,a);
  l.addView(txt(a,16,ink,true));if(!b.isEmpty())l.addView(txt(b,13,muted,false));flex(r,l);r.addView(txt(" ›",24,muted,false));p.addView(r);p.setOnClickListener(v->fn.run());
 }
 void section(String title){
  settingGroup=null;
  TextView heading=txt(title,13,muted,true);heading.setPadding(dp(4),dp(8),0,dp(10));body.addView(heading);
  settingGroup=panel();settingGroup.setPadding(0,0,0,0);
 }
 void toast(String t){Toast.makeText(this,t,Toast.LENGTH_LONG).show();}
 protected void onCreate(Bundle b){
  int theme=p(this).getInt("theme",0);
  dark=theme==2||(theme==0&&(getResources().getConfiguration().uiMode&48)==32);
  setTheme(dark?R.style.AppThemeDark:R.style.AppThemeLight);
  super.onCreate(b);
  bg=dark?0xff091323:0xfff6f8fc;card=dark?0xff152338:0xffffffff;ink=dark?0xfff1f5ff:0xff15223b;
  muted=dark?0xffa8b4c9:0xff596882;blue=dark?0xff91baff:0xff215edc;pale=dark?0xff223b5c:0xffe4efff;
  getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(card);
  getWindow().getDecorView().setSystemUiVisibility(dark?0:8208);
  if(Build.VERSION.SDK_INT>=29)getWindow().getDecorView().setForceDarkAllowed(false);
  channel(this);tab=b!=null?b.getInt("tab"):getIntent().getBooleanExtra("logs",false)?1:0;
  if(b!=null)logFilter=b.getInt("logFilter");
  if(b!=null&&tab==2)restoreSettingsY=b.getInt("settingsY");
  if(!p(this).getBoolean("privacy1",false))Info.show(this,true);
 }
 protected void onNewIntent(Intent i){super.onNewIntent(i);if(i.getBooleanExtra("logs",false)){tab=1;logFilter=0;}}
 protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putInt("tab",tab);b.putInt("logFilter",logFilter);if(settingsScroll!=null)b.putInt("settingsY",settingsScroll.getScrollY());}
 static java.lang.ref.WeakReference<Main> visible=new java.lang.ref.WeakReference<>(null);
 static void refreshRetryView(){
  Main m=visible.get();if(m!=null&&m.tab==0)m.draw();
 }
 final Handler statusHandler=new Handler(android.os.Looper.getMainLooper());
 final Runnable statusTick=new Runnable(){public void run(){
  if(tab==0&&(homeBusy!=Flow.busy.get()||homeTrial!=p(Main.this).getLong("trialDue",0)
     ||homeOnce!=p(Main.this).getLong("once",0)))draw();
  if(setup!=null)setup.update();
  statusHandler.postDelayed(this,1500);
 }};
 protected void onPause(){visible.clear();statusHandler.removeCallbacks(statusTick);super.onPause();}
 protected void onResume(){super.onResume();Trial.reconcile(this);MockLocation.recoverPending(this);refresh(this,false);draw();visible=new java.lang.ref.WeakReference<>(this);statusHandler.removeCallbacks(statusTick);statusHandler.post(statusTick);if(setup!=null)setup.refresh();}
 void chooseTheme(){choose("theme","外观主题",themes,0);}
 ImageButton headerIcon(int resource,String label,Runnable click){
  ImageButton button=new ImageButton(this);
  button.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(dark?0x22ffffff:0x18215edc),shape(card,24),shape(-1,24)));
  button.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
  button.setPadding(0,0,0,0);button.setImageResource(resource);
  button.setContentDescription(label);button.setOnClickListener(v->click.run());
  return button;
 }
 void draw(){
  settingGroup=null;root=stack(false);root.setBackgroundColor(bg);
  LinearLayout header=stack(true);header.setPadding(dp(18),dp(10),dp(18),dp(10));
  if(tab==0){
   ImageView brand=new ImageView(this);brand.setImageResource(R.drawable.ic_alarm);brand.setColorFilter(blue);
   header.addView(brand,dp(29),dp(29));gap(header,8);
  }
  String title=new String[]{"AutoCheckIn","运行记录","设置"}[tab];
  TextView heading=txt(title,26,ink,true);
  if(tab==0){
   heading.setMaxLines(1);heading.setAutoSizeTextTypeUniformWithConfiguration(15,26,1,2);
   flex(header,heading);gap(header,6);
   header.addView(headerIcon(R.drawable.guide_bulb,"快速配置",()->{
    setup=new DeviceSetup(this);setup.open(DeviceSetup.QUICK);
   }),dp(48),dp(48));
   gap(header,6);
   ImageButton theme=headerIcon(dark?R.drawable.theme_sun:R.drawable.theme_moon,
    (dark?"切换到白昼":"切换到黑夜")+"，长按选择主题",()->{
     p(this).edit().putInt("theme",dark?1:2).apply();recreate();
    });
   theme.setOnLongClickListener(v->{chooseTheme();return true;});
   header.addView(theme,dp(48),dp(48));
  }else flex(header,heading);

  root.addView(header);
  int y=settingsScroll==null?restoreSettingsY:settingsScroll.getScrollY();
  restoreSettingsY=0;
  ScrollView scroll=new ScrollView(this);
  settingsScroll=tab==2?scroll:null;
  if(tab==2&&y>0)scroll.post(()->scroll.scrollTo(0,y));
  body=stack(false);body.setPadding(dp(14),dp(4),dp(14),dp(18));scroll.addView(body);
  root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  if(tab==0)home();else if(tab==1)logs();else settings();
  LinearLayout nav=stack(true);nav.setBackgroundColor(card);nav.setPadding(dp(10),dp(6),dp(10),dp(6));
  String[] tabs={"任务","记录","设置"};
  int[] marks={R.drawable.ic_alarm,R.drawable.connection_history,R.drawable.ic_gear};
  for(int i=0;i<tabs.length;i++){
   final int t=i;boolean selected=tab==i;
   int tint=selected?(dark?Color.WHITE:blue):muted;
   LinearLayout slot=stack(false);slot.setGravity(Gravity.CENTER);
   LinearLayout pill=stack(false);pill.setGravity(Gravity.CENTER);
   if(selected)pill.setBackground(shape(dark?0xff1267cf:pale,21));
   ImageView mark=new ImageView(this);mark.setImageResource(marks[i]);mark.setColorFilter(tint);
   pill.addView(mark,dp(23),dp(23));
   TextView label=txt(tabs[i],12,tint,selected);label.setGravity(Gravity.CENTER);label.setPadding(0,dp(2),0,0);pill.addView(label);
   slot.addView(pill,dp(72),dp(51));slot.setSelected(selected);slot.setContentDescription(tabs[i]);
   slot.setOnClickListener(v->{tab=t;draw();});flex(nav,slot);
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
   case BACKGROUND:open(4);break;
   case BATTERY:open(3);break;
   case UNLOCK:new UnlockSettings(this).show();break;
   case LOCATION:case NETWORK:
    try{startActivity(new Intent(fix==Preflight.Fix.LOCATION?Settings.ACTION_LOCATION_SOURCE_SETTINGS:Settings.ACTION_WIRELESS_SETTINGS));}
    catch(Exception ex){toast("请在系统设置中检查"+(fix==Preflight.Fix.LOCATION?"定位":"网络"));}
    break;
   default:Info.compatibility(this);
  }
 }
 ImageView symbol(int resource,int tint,int fill){
  ImageView icon=new ImageView(this);icon.setImageResource(resource);icon.setColorFilter(tint);
  icon.setBackground(shape(fill,15));int pad=dp(10);icon.setPadding(pad,pad,pad,pad);return icon;
 }
 void shortcut(LinearLayout parent,int resource,String label,int tint,int fill,Runnable action){
  LinearLayout item=stack(false);item.setGravity(Gravity.CENTER_HORIZONTAL);
  ImageView mark=symbol(resource,dark?tint:-1,dark?0:tint);
  int inset=dp(6);mark.setPadding(inset,inset,inset,inset);mark.setBackground(shape(dark?fill:tint,10));
  item.addView(mark,dp(34),dp(34));gap(item,4);
  TextView name=txt(label,14,ink,true);name.setGravity(Gravity.CENTER);item.addView(name);
  item.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x22215edc),null,shape(-1,14)));
  item.setContentDescription(label);item.setOnClickListener(v->action.run());flex(parent,item);
 }
 void dashboard(long next,long once,long trial){
  boolean testing=trial>0&&trial<next;
  long time=testing?trial:next;
  boolean planned=time!=Long.MAX_VALUE;
  LinearLayout hero=panel();
  if(landscape==null)landscape=BitmapFactory.decodeResource(getResources(),R.drawable.mountains);
  hero.setBackground(new MountainBanner(landscape,dark,dp(19)));
  hero.setMinimumHeight(dp(142));hero.setGravity(Gravity.CENTER_VERTICAL);
  hero.setPadding(dp(18),dp(16),dp(14),dp(18));
  int subtitle=dark?0xffe3f1ff:0xff153c61;
  hero.addView(txt(testing?"下次试运行":next==once?"正式倒计时":"下次任务",15,subtitle,true));
  TextView value=txt(planned?fmt(time,testing||next==once?"HH:mm:ss":"HH:mm"):tasks.length()==0?"暂无任务":"全部已暂停",planned?40:28,dark?0xffc4f5ff:0xff093b81,true);
  value.setMaxLines(1);value.setAutoSizeTextTypeUniformWithConfiguration(16,planned?40:28,1,2);
  hero.addView(value);
  hero.addView(txt(planned?fmt(time,"MM月dd日  EEE")+(testing?" · 不提交":""):tasks.length()==0?"添加任务，设定运行时间":"打开任务开关即可恢复",13,subtitle,true));
  Preflight.Problems missing=Preflight.check(this);
  boolean ready=missing.first==null;
  int green=dark?0xff79e6ca:0xff087764,sea=dark?0xff163e39:0xffdef7f0;
  int accent=ready?green:dark?0xffffc287:0xffa74c00;
  LinearLayout status=panel(),line=stack(true),copy=stack(false);
  line.addView(symbol(R.drawable.pulse,accent,ready?sea:dark?0xff492d20:0xffffeddc),dp(42),dp(42));gap(line,12);
  copy.addView(txt(homeBusy?"正在运行":ready?"基础检查通过":"待设置 · "+missing.messages.size()+" 项",16,ink,true));
  copy.addView(txt(ready?"后台限制需核对":missing.messages.get(0),13,muted,false));
  flex(line,copy);gap(line,6);
  TextView night=btn("睡前检测",blue,pale,()->new Health(this).show());
  night.setTextSize(14);night.setPadding(dp(9),dp(8),dp(9),dp(8));
  line.addView(night,-2,-2);status.addView(line);
  if(!ready)status.setOnClickListener(v->fixFirst(missing.first));
  LinearLayout quick=panel(),actions=stack(true);
  quick.setPadding(dp(10),dp(12),dp(10),dp(8));
  shortcut(actions,R.drawable.add_task,"添加任务",blue,pale,()->editor(-1));
  shortcut(actions,R.drawable.lock_trial,trial>0?"取消试运行":"锁屏试运行",green,sea,()->{
   if(trial>0){new AlertDialog.Builder(this).setMessage("取消这次试运行？").setPositiveButton("取消试运行",(d,i)->{Trial.cancel(this);draw();}).setNegativeButton("保留",null).show();}else Trial.choose(this);
  });
  shortcut(actions,R.drawable.run_menu,"手动运行",dark?0xffc4afff:0xff6943bd,dark?0xff392f56:0xffefe9ff,this::runMenu);
  quick.addView(actions);
  if(trial>0&&!testing)quick.addView(txt("锁屏试运行 · "+fmt(trial,"MM/dd HH:mm:ss")+" · 不提交",13,muted,false));
 }
 void home(){
  long trialDue=p(this).getLong("trialDue",0);
  for(String uid:Retry.ids(this)){
   JSONObject job=Retry.get(this,uid);if(job==null)continue;
   long end=job.optLong("end"),due=job.optLong("next");
   boolean working=Retry.running!=null&&Retry.running.id.equals(uid);
   String status=working?"执行中":due>=end?"等待截止":(job.optBoolean("sent")?"下次核对 ":"下次重试 ")+fmt(due,"HH:mm:ss");
   row(job.optString("name")+" · "+status,"截止 "+fmt(end,"HH:mm:ss")+"   ·   点按停止本轮",()->new AlertDialog.Builder(this).setMessage("停止本轮重试并取消后续响铃？后续日期仍按计划运行。").setNegativeButton("返回",null).setPositiveButton("停止本轮",(d,x)->{Retry.cancel(this,uid);draw();}).show());
  }
  if(Bell.tone!=null)row("停止响铃","点按立即关闭本次铃声",()->{Bell.stop(this);draw();});
  if(Retry.running==null&&Flow.active!=null&&Flow.busy.get())row("停止运行","停止后续步骤，已提交的操作无法撤回",()->{if(Flow.active!=null)Flow.active.stopRun();});
  tasks=list(this,"tasks");long once=p(this).getLong("once",0),next=once>0?once:Long.MAX_VALUE;
  for(int i=0;i<tasks.length();i++){JSONObject j=tasks.optJSONObject(i);if(j.optBoolean("on"))next=Math.min(next,j.optLong("next"));}
  homeBusy=Flow.busy.get();homeTrial=trialDue;homeOnce=once;
  dashboard(next,once,trialDue);
  if(once>0)row("取消倒计时",fmt(once,"HH:mm:ss")+" 执行正式任务",()->{p(this).edit().remove("once").commit();refresh(this,false);draw();});
  if(tasks.length()>0){body.addView(txt("定时任务",15,muted,true));gap(body,8);}
  for(int i=0;i<tasks.length();i++){
   final int idx=i;JSONObject j=tasks.optJSONObject(i);boolean on=j.optBoolean("on");
   LinearLayout a=panel(),r=stack(true);int from=j.optInt("time"),until=Timer.finish(j);
   TextView time=txt(clock(from)+" – "+clock(until),27,on?ink:muted,false);
   time.setMaxLines(1);time.setAutoSizeTextTypeUniformWithConfiguration(16,27,1,2);
   time.setTypeface(Typeface.create("sans-serif-medium",0));flex(r,time);
   Switch sw=new Switch(this);sw.setChecked(on);sw.setContentDescription(time.getText()+" 开关");sw.setMinHeight(dp(48));
   sw.setThumbTintList(android.content.res.ColorStateList.valueOf(on?blue:muted));
   sw.setOnCheckedChangeListener((v,b)->{try{if(!b)Retry.cancel(this,j.optString("uid"));j.remove("skip");j.put("on",b).put("next",0);commit();}catch(Exception e){toast(e.toString());}});
   r.addView(sw);a.addView(r);
   a.addView(txt(days(j.optInt("days"))+(until<=from?"  ·  次日截止":""),14,on?blue:muted,false));
   a.addView(txt((j.optBoolean("retry")?"失败后等 "+j.optInt("gap",60)+" 秒重试":"仅运行一次")+(j.optBoolean("sound")?(j.optBoolean("soundFirst")?" · 首次失败响铃":" · 到期响铃")+Bell.taskSeconds(this,j)+" 秒":""),13,muted,false));
   if(on){
    long skip=j.optLong("skip");boolean undo=Plan.canUndo(System.currentTimeMillis(),skip);
    long when=undo?skip:j.optLong("next");
    gap(a,8);
    TextView onceButton=btn(undo?"撤销跳过 · "+fmt(when,"MM月dd日 HH:mm"):"跳过下一次 · "+fmt(when,"MM月dd日"),blue,card,()->{
     String q=undo?"恢复 "+fmt(when,"MM月dd日 HH:mm")+" 的任务？":"仅跳过 "+fmt(when,"MM月dd日 HH:mm")+" 这一次？当天这轮不执行也不响铃，之后自动恢复。";
     new AlertDialog.Builder(this).setTitle(undo?"撤销跳过":"跳过下一次").setMessage(q).setNegativeButton("取消",null).setPositiveButton(undo?"恢复":"确认跳过",(d,x)->{
      if(!Timer.skipOnce(this,j.optString("uid"),when,undo))toast("计划已变化，请查看最新时间");draw();
     }).show();
    });a.addView(onceButton);
   }
   a.setOnClickListener(v->editor(idx));
  }
 }
 void commit(){
  JSONArray current=list(this,"tasks");
  for(int i=0;i<tasks.length();i++){
   JSONObject j=tasks.optJSONObject(i);
   if(j.optLong("next")==0)continue;
   for(int k=0;k<current.length();k++){
    JSONObject other=current.optJSONObject(k);
    if(other.optString("uid").equals(j.optString("uid"))&&other.optLong("next")>j.optLong("next"))
     Retry.put(j,"next",other.optLong("next"));
   }
  }
  save(this,tasks);refresh(this,false);draw();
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
   TextView b=btn(""+"一二三四五六日".charAt(i),selected[i]?-1:muted,selected[i]?0xff2463df:pale,()->{});
   weekdays[d]=b;b.setPadding(0,dp(10),0,dp(10));
   b.setOnClickListener(v->{selected[d]=!selected[d];b.setTextColor(selected[d]?-1:muted);b.setBackground(shape(selected[d]?0xff2463df:pale,12));});flex(line,b);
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
  String[] labels={"跟随设置（"+p(this).getInt("seconds",30)+" 秒）","10 秒","30 秒","60 秒","120 秒"};
  TextView timing=btn("",blue,pale,()->{}),durationButton=btn("",blue,pale,()->{});
  TextView help=txt("",13,muted,false);
  Runnable updateSound=()->{
   timing.setText(when[0]==1?"首次失败就响":"截止仍未成功才响");
   durationButton.setText("响铃时长  ·  "+(length[0]==0?labels[0]:length[0]+" 秒"));
   help.setText(when[0]==1?"每轮只响一次，重试和截止时不再重复提醒。":"截止前未确认成功才响，重试期间不响。");
  };
  timing.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("响铃时机").setSingleChoiceItems(
   new String[]{"截止仍未成功才响","首次失败就响"},when[0],(d,i)->{when[0]=i;updateSound.run();d.dismiss();}).show());
  durationButton.setOnClickListener(v->{
   int current=0;for(int i=0;i<durations.length;i++)if(length[0]==durations[i])current=i;
   new AlertDialog.Builder(this).setTitle("响铃时长").setSingleChoiceItems(labels,current,(d,i)->{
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
  AlertDialog.Builder b=new AlertDialog.Builder(this).setTitle(idx<0?"添加任务":"编辑任务").setView(sc).setNegativeButton("取消",null).setPositiveButton("保存",null);
  if(idx>=0)b.setNeutralButton("删除",(d,x)->new AlertDialog.Builder(this).setMessage("删除这个任务？").setNegativeButton("取消",null).setPositiveButton("删除",(dd,xx)->{Retry.cancel(this,j.optString("uid"));tasks.remove(idx);commit();}).show());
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
    if(idx<0)tasks.put(j);dlg.dismiss();commit();
   }catch(Exception e){toast("无法保存，请检查时间设置");}
  });
 }
 protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  if(request==Report.SAVE&&result==RESULT_OK&&data!=null&&data.getData()!=null)Report.write(this,data.getData());
 }
 void logs(){
  LinearLayout tools=panel(),actions=stack(true);
  shortcut(actions,R.drawable.pulse,"运行环境",blue,pale,()->new AlertDialog.Builder(this)
   .setTitle("运行环境").setMessage(Report.environment(this)).setPositiveButton("关闭",null).show());
  shortcut(actions,R.drawable.connection_history,"连接记录",dark?0xff79e6ca:0xff087764,dark?0xff163e39:0xffdef7f0,
   ()->new AlertDialog.Builder(this).setTitle("无障碍 · "+Access.status(this))
   .setMessage("连接记录 · 最新在前\n\n"+Report.timeline(this,40)).setPositiveButton("关闭",null).show());
  shortcut(actions,R.drawable.export_report,"导出报告",dark?0xffc4afff:0xff6943bd,dark?0xff392f56:0xffefe9ff,()->Report.save(this));
  tools.addView(actions);
  TextView note=txt("脱敏报告在本机生成，由你选择保存位置",12,muted,false);
  note.setGravity(Gravity.CENTER);gap(tools,4);tools.addView(note);

  LinearLayout filters=stack(true);filters.setBackground(shape(dark?card:0xffe6ecf5,14));
  filters.setPadding(dp(3),dp(3),dp(3),dp(3));
  String[] values={"全部","成功","失败"};
  for(int i=0;i<values.length;i++){
   final int choice=i;boolean selected=logFilter==i;
   TextView button=btn(values[i],selected?-1:ink,selected?0xff1765dc:0,()->{logFilter=choice;draw();});
   button.setSelected(selected);button.setMinHeight(dp(40));button.setPadding(dp(4),dp(6),dp(4),dp(6));flex(filters,button);
  }
  body.addView(filters);gap(body,10);
  JSONArray records=list(this,"logs");
  java.util.Calendar date=java.util.Calendar.getInstance();
  String today=fmt(date.getTimeInMillis(),"MM/dd");
  date.add(java.util.Calendar.DAY_OF_MONTH,-1);
  String yesterday=fmt(date.getTimeInMillis(),"MM/dd"),last="";
  LinearLayout group=null;
  for(int i=0;i<records.length();i++){
   JSONArray entry=records.optJSONArray(i);
   if(entry==null||!TimelineRule.include(logFilter,entry.optBoolean(3)))continue;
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
   paint.setColor(dark?0xff354963:0xffdbe3ee);paint.setStrokeWidth(dp(1));
  }
  protected void onDraw(Canvas canvas){
   float x=getWidth()/2f,y=getHeight()/2f;
   canvas.drawLine(x,first?y:0,x,tail?getHeight():y,paint);
  }
 }
 void timelineEntry(LinearLayout group,JSONArray entry,String stamp){
  boolean ok=entry.optBoolean(3),first=group.getChildCount()==0;
  int tint=ok?(dark?0xff63e5aa:0xff078355):(dark?0xffff9393:0xffc02e37);
  LinearLayout line=stack(true);line.setMinimumHeight(dp(62));
  if(!first){
   TimelineRail previous=(TimelineRail)((LinearLayout)group.getChildAt(group.getChildCount()-1)).getChildAt(0);
   previous.tail=true;previous.invalidate();
  }
  TimelineRail rail=new TimelineRail(first);
  ImageView marker=symbol(ok?R.drawable.ic_check:R.drawable.ic_alert,-1,ok?0xff16ad70:0xffe34f53);
  marker.setPadding(dp(3),dp(3),dp(3),dp(3));
  rail.addView(marker,new FrameLayout.LayoutParams(dp(20),dp(20),Gravity.CENTER));
  line.addView(rail,dp(24),-1);gap(line,10);
  LinearLayout contents=stack(false);contents.setPadding(0,dp(6),0,dp(6));
  String title=entry.optString(1);
  contents.addView(txt(stamp.length()==14?stamp.substring(6):stamp,15,ink,true));
  TextView name=txt(title,13,muted,false);name.setMaxLines(2);name.setEllipsize(android.text.TextUtils.TruncateAt.END);
  contents.addView(name);flex(line,contents);gap(line,6);
  TextView result=txt(ok?"成功":"失败",13,tint,true);line.addView(result);line.addView(txt(" ›",20,muted,false));
  line.setOnClickListener(v->new AlertDialog.Builder(this).setTitle(title).setMessage(entry.optString(2)).setPositiveButton("关闭",null).show());
  group.addView(line);
 }
 void runMenu(){
  new AlertDialog.Builder(this).setTitle("手动运行").setItems(new String[]{"试运行至打卡页 · 不提交","立即运行 · 正式提交","倒计时 · 正式提交"},(d,i)->{
   runItem(new int[]{2,0,1}[i]);
  }).show();
 }
 void testMenu(){
  String[] categories={"亮屏与解锁","应用","通知与定时"};
  int[][] indices={{3,4,7},{6},{8,10,11}};
  String[][] labels={{"测试亮屏 · 5 秒后","测试解锁 · 5 秒后","测试熄屏"},{"打开得力e+"},{"测试通知","测试运行进度 · 10 秒","定时自检 · 15 秒"}};
  new AlertDialog.Builder(this).setTitle("选择测试项目").setItems(categories,(d,i)->
   new AlertDialog.Builder(this).setTitle(categories[i]).setItems(labels[i],(dd,k)->runItem(indices[i][k])).show()).show();
 }
 void runItem(final int i){
  if(i<=2&&!Preflight.issues(this).isEmpty()){Info.compatibility(this);return;}
  String[] items={"立即运行","倒计时","试运行至打卡页面，不提交","测试亮屏","测试解锁",null,"打开得力e+","测试熄屏","测试通知",null,"测试运行进度（10 秒）","定时自检"};

   if(i==0)new AlertDialog.Builder(this).setMessage("将运行完整流程并尝试提交打卡。").setPositiveButton("立即运行",(dd,x)->start(this,0,"手动运行")).setNegativeButton("取消",null).show();
   else if(i==1){EditText e=number("5");new AlertDialog.Builder(this).setTitle("倒计时 · 正式提交").setMessage("输入秒数，开始后将覆盖原倒计时。").setView(e).setPositiveButton("开始",(dd,x)->{
    try{int s=Integer.parseInt(e.getText().toString());if(s<1||s>86400)throw new Exception();p(this).edit().putLong("once",System.currentTimeMillis()+s*1000L).commit();refresh(this,false);draw();}catch(Exception ex){toast("请输入 1–86400 秒");}
   }).setNegativeButton("取消",null).show();}
   else if(i==11)AlarmCheck.test(this);
   else if(i==10)start(this,8,items[i]);
   else if(i==8){if(!notifications())permissions();else notifyUser(this,"通知测试","AutoCheckIn 可以发送运行结果");}
   else if(i==3||i==4)WakeTest.plan(this,i==4);
   else if(i==2||i==6||i==7)start(this,i==2?6:i-2,items[i]);
 }
 void choose(String key,String name,String[] values,int def){
  new AlertDialog.Builder(this).setTitle(name).setSingleChoiceItems(values,p(this).getInt(key,def),(d,x)->{
   p(this).edit().putInt(key,x).apply();d.dismiss();if(key.equals("theme")){recreate();return;}draw();
   if(key.equals("notice")&&x!=0&&!notifications())open(2);
  }).show();
 }
 boolean notifications(){NotificationManager n=getSystemService(NotificationManager.class);return n.areNotificationsEnabled()&&n.getNotificationChannel("result").getImportance()>0;}
 void viewMode(){
  new AlertDialog.Builder(this).setTitle("控件兼容模式").setSingleChoiceItems(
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
  section("权限与后台");
  boolean[] granted=checks();
  permissionRow(names[0],Access.status(this),granted[0],()->open(0));
  permissionRow(names[4],"手动核对",null,()->open(4));
  permissionRow(names[3],granted[3]?"已豁免":"待设置",granted[3],()->open(3));
  permissionRow(names[1],granted[1]?"已允许":"待设置",granted[1],()->open(1));
  section("通知与提醒");
  permissionRow("通知权限",granted[2]?"已开启":"待设置",granted[2],()->open(2));
  option("何时通知",notices[p(this).getInt("notice",1)],()->choose("notice","运行结果通知",notices,1));
  option("失败响铃",bellSummary(),()->new BellSettings(this));
  String[] styles={"仅通知栏","通知栏和顶部悬浮窗（触摸穿透）"};
  option("运行进度",p(this).getInt("progressStyle",0)==0?"仅通知栏":"通知栏和悬浮窗",
   ()->choose("progressStyle","运行进度",styles,0));
  locationSettings();
  section("任务执行");
  option("解锁与亮屏",UnlockSettings.summary(this),()->new UnlockSettings(this).show());
  option("正式提交成功后",ends[p(this).getInt("end",0)],()->choose("end","正式提交成功后",ends,0));
  section("测试与校准");
  option("兼容性检查","登录与地图网络",()->Info.compatibility(this));
  option("设备与流程测试","单项测试",this::testMenu);
  option("控件兼容模式",Flow.enhanced(this)?"增强":"标准",this::viewMode);
  option("界面点位校准","查看与调整",()->ControlSettings.show(this));
  section("帮助与关于");
  row("新手引导","逐步配置这台手机",this::openGuide);
  row("使用文档","操作步骤与常见问题 · 离线可读",()->Manual.show(this));
  option("外观主题",themes[p(this).getInt("theme",0)],this::chooseTheme);
  row("隐私说明与使用风险","权限、数据与第三方服务",()->Info.show(this,false));
  option("高级设置","暂未开放",this::advancedSettings);
  row("支持开发者","通过爱发电请我们喝杯咖啡",this::showSupport);
  settingGroup=null;
  body.addView(txt("软件作者：LiYangke-Dev AAAsuperman",14,ink,true));
  body.addView(txt("AutoCheckIn  "+AppVersion.NAME+"   ·   本机运行",13,muted,false));
 }
 private static final String SUPPORT_URL="https://afdian.com/a/LiYangke-Dev";
 void showSupport(){
  new AlertDialog.Builder(this).setTitle("感谢你的支持")
   .setMessage("如果 AutoCheckIn 帮到了你，欢迎请我们喝杯咖啡。赞助完全自愿，所有功能均可免费使用。\n\n将打开 LiYangke-Dev 的爱发电主页，支付由爱发电处理。")
   .setNegativeButton("暂时不了",null)
   .setPositiveButton("前往爱发电",(d,i)->{
    try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(SUPPORT_URL)));}
    catch(ActivityNotFoundException|SecurityException e){
     TextView link=txt(SUPPORT_URL,15,ink,false);
     link.setTextIsSelectable(true);
     link.setPadding(dp(24),dp(16),dp(24),dp(12));
     new AlertDialog.Builder(this).setTitle("无法打开爱发电")
      .setMessage("请长按复制链接，在浏览器中打开。").setView(link)
      .setPositiveButton("关闭",null).show();
    }
   }).show();
 }
 void openGuide(){
  setup=new DeviceSetup(this);setup.open(0);
 }
 void advancedSettings(){
  new AlertDialog.Builder(this).setTitle("高级设置")
   .setMessage("暂无设置项").setPositiveButton("返回",null).show();
 }
 void locationSettings(){
  section("定位");
  boolean target=MockLocation.hasTarget(this),enabled=MockLocation.locationEnabled(this);
  boolean fine=MockLocation.locationPermission(this),mock=MockLocation.mockAppAllowed(this);
  permissionRow("目标位置",target?"已设置":"去选点",target,this::openMapPicker);
  permissionRow("精确位置",fine?"已允许":"待设置",fine,this::locationAccess);
  permissionRow("系统定位",enabled?"已开启":"待开启",enabled,()->fixFirst(Preflight.Fix.LOCATION));
  permissionRow("模拟位置应用",mock?"已选择":"待选择",mock,this::openDevOptions);
  permissionRow("内置定位准备",mockPrepSummary(),null,this::mockHelp);
  option("仅测试定位","30 秒 · 不提交",this::observeLocation);
  if(target)row("清除目标位置","保留任务，重新选点前阻止运行",()->new AlertDialog.Builder(this)
   .setMessage("清除当前目标位置？未重新选点前，计划仍会触发检查，但不会进入打卡流程。")
   .setNegativeButton("取消",null).setPositiveButton("清除",(d,i)->{
    if(Flow.busy.get()){toast("请等当前任务结束");return;}
    if(!MockLocation.clearTarget(this))toast("清除失败，请重试");
    draw();
   }).show());
 }
 String bellSummary(){
  if(!Bell.enabled(this))return "关闭";
  JSONArray times=Bell.ranges(this),r=times.optJSONArray(0);
  if(r==null)return "未设置时段";
  if(times.length()>1)return times.length()+" 个时段";
  return clock(r.optInt(0))+" – "+(r.optInt(1)<r.optInt(0)?"次日 ":"")+clock(r.optInt(1));
 }
 void option(String label,String value,Runnable action){
  permissionRow(label,value,null,action);
 }
 void settingIcon(LinearLayout line,String label){
  int resource,color;
  switch(label){
   case "无障碍服务":resource=R.drawable.ic_access;color=0;break;
   case "后台与自启动":resource=R.drawable.ic_layers;color=1;break;
   case "电池优化豁免":resource=R.drawable.ic_battery;color=2;break;
   case "精确闹钟":resource=R.drawable.ic_alarm;color=3;break;
   case "通知权限":resource=R.drawable.ic_bell;color=0;break;
   case "何时通知":resource=R.drawable.ic_sliders;color=1;break;
   case "失败响铃":resource=R.drawable.ic_sound;color=4;break;
   case "运行进度":resource=R.drawable.ic_list;color=0;break;
   case "目标位置":resource=R.drawable.ic_pin;color=2;break;
   case "精确位置":resource=R.drawable.ic_crosshair;color=0;break;
   case "系统定位":resource=R.drawable.ic_pin;color=1;break;
   case "模拟位置应用":resource=R.drawable.ic_map;color=2;break;
   case "仅测试定位":resource=R.drawable.pulse;color=2;break;
   case "内置定位准备":resource=R.drawable.ic_check;color=0;break;
   case "清除目标位置":resource=R.drawable.ic_bin;color=4;break;
   case "解锁与亮屏":resource=R.drawable.lock_trial;color=1;break;
   case "正式提交成功后":resource=R.drawable.ic_check;color=2;break;
   case "兼容性检查":resource=R.drawable.ic_shield;color=2;break;
   case "设备与流程测试":resource=R.drawable.pulse;color=0;break;
   case "控件兼容模式":resource=R.drawable.ic_display;color=1;break;
   case "界面点位校准":resource=R.drawable.ic_crosshair;color=3;break;
   case "新手引导":resource=R.drawable.guide_bulb;color=3;break;
   case "使用文档":resource=R.drawable.ic_list;color=0;break;
   case "外观主题":resource=R.drawable.ic_contrast;color=1;break;
   case "隐私说明与使用风险":resource=R.drawable.ic_shield;color=0;break;
   case "高级设置":resource=R.drawable.ic_gear;color=5;break;
   case "支持开发者":resource=R.drawable.ic_heart;color=4;break;
   default:return;
  }
  int[] day={0xff2676ec,0xff7b57db,0xff16a471,0xffec8a1c,0xffe75252,0xff64758c};
  int[] night={0xff62bcff,0xffbba0ff,0xff64e4b6,0xffffbf69,0xffff8787,0xffb5c2d9};
  ImageView mark=symbol(resource,dark?night[color]:Color.WHITE,0);
  mark.setBackground(shape(dark?0:day[color],8));int inset=dp(dark?2:4);
  mark.setPadding(inset,inset,inset,inset);
  line.addView(mark,dp(27),dp(27));gap(line,10);
 }
 void permissionRow(String label,String state,Boolean ok,Runnable action){
  if(settingGroup.getChildCount()>0){
   View divider=new View(this);divider.setBackgroundColor(dark?0xff303845:0xffedf0f5);
   settingGroup.addView(divider,-1,dp(1));
  }
  LinearLayout line=stack(true);line.setMinimumHeight(dp(50));
  line.setPadding(dp(12),dp(3),dp(12),dp(3));
  settingIcon(line,label);flex(line,txt(label,15,ink,true));
  int color=ok==null?blue:ok?(dark?0xff79e6ca:0xff087764):(dark?0xffffc287:0xffa74c00);
  TextView value=txt(state,13,color,false);
  value.setMaxWidth(dp(114));value.setGravity(Gravity.END);
  line.addView(value);gap(line,7);line.addView(txt("›",21,muted,false));
  line.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(dark?0x22ffffff:0x18215edc),null,shape(-1,12)));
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
 String mockPrepSummary(){
  if(!MockLocation.hasTarget(this))return "目标位置未选择";
  if(!MockLocation.mockAppAllowed(this))return "模拟位置信息应用待设置";
  if(!MockLocation.locationEnabled(this))return "系统定位服务未开启";
  if(!MockLocation.locationPermission(this))return "缺少精确位置权限";
  return "已就绪";
 }
 void openMapPicker(){
  if(Flow.busy.get()){toast("请等任务结束后再修改目标位置");return;}
  try{startActivity(new Intent(this,MapPicker.class));}
  catch(Exception e){toast("无法打开地图选点");}
 }
 void openDevOptions(){
  try{startActivity(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS));}
  catch(Exception e){toast("请在系统设置中打开开发者选项");}
 }
 void observeLocation(){
  if(Flow.busy.get()){toast("已有任务执行中，请稍后再试");return;}
  String issue=Observation.issue(this);
  if(!issue.isEmpty()){toast(issue);return;}
  new AlertDialog.Builder(this).setTitle("仅测试定位 · 不提交")
   .setMessage("使用已保存的目标位置，打开得力e+ 观察页面。不会点击重新定位或打卡按钮。\n\n模拟定位会影响其他应用。请保持亮屏，不要操作打卡页面。30 秒后自动停止，也可在通知栏点「停止运行」。\n\n结束后到「记录」查看识别结果。")
   .setNegativeButton("取消",null)
   .setPositiveButton("开始观察",(d,i)->start(this,Observation.MODE,"仅测试定位")).show();
 }
 void mockHelp(){
  String s="目标位置 · "+MockLocation.targetText(this)+"\n"
   +"位置权限 · "+(MockLocation.locationPermission(this)?"已授权":"未授权，请开启精确位置")+"\n"
   +"系统定位 · "+(MockLocation.locationEnabled(this)?"已开启":"未开启")+"\n"
   +"模拟位置信息应用 · "+(MockLocation.mockAppAllowed(this)?"已选择 AutoCheckIn":"未选择")+"\n\n"
   +"内置模拟定位只在任务运行时启动，成功、失败或手动停止后自动结束。\n"
   +"首次使用需在开发者选项中选择 AutoCheckIn 为模拟位置信息应用。同一时间只能选择一个应用。";
  new AlertDialog.Builder(this).setTitle("内置定位准备").setMessage(s)
   .setPositiveButton("地图选点",(d,i)->openMapPicker())
   .setNeutralButton("开发者选项",(d,i)->openDevOptions())
   .setNegativeButton("关闭",null).show();
 }
 String[] names={"无障碍服务","精确闹钟","通知","电池优化豁免","后台与自启动"};
 String[] help={"在已安装的服务中开启 AutoCheckIn，允许读取界面和执行操作。","定时与重试使用系统闹钟，独立于响铃开关。关闭权限后任务可能延迟。","允许应用通知，并开启执行结果类别。","在全部应用中找到 AutoCheckIn，选择不优化。","查看本机后台弹出界面、自启动与电池设置指引。"};
 boolean[] checks(){return new boolean[]{Access.issue(this).isEmpty(),exact(this),notifications(),getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName()),false};}
 void permissions(){
  String msg=Preflight.issues(this);
  new AlertDialog.Builder(this).setTitle("检测结果")
   .setMessage((msg.isEmpty()?"可检测项已就绪":"待检查\n"+msg)+"\n\n"+Info.guide())
   .setPositiveButton("查看设置",(d,x)->{tab=2;draw();}).setNegativeButton("关闭",null).show();
 }
 void openDetails(){
  try{startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));}
  catch(Exception ex){toast("请手动打开系统设置中的应用信息");}
 }
 void open(int i){
  if(i==4){Info.background(this);return;}
  Uri u=Uri.parse("package:"+getPackageName());Intent app=new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,u);
  try{
   if(i==2&&Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0&&!p(this).getBoolean("asked",false)){
    p(this).edit().putBoolean("asked",true).apply();requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);return;}
   startActivity(i==0?new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS):i==1&&Build.VERSION.SDK_INT>=31?new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,u):i==2?new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()):i==3?new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS):app);
  }catch(Exception e){openDetails();}
 }
}
