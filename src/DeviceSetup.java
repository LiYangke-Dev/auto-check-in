package com.autocheck.app;
import android.app.*;
import android.widget.*;
import android.view.View;

final class DeviceSetup {
 static final int QUICK=-1;
 final Main m;AlertDialog dialog;LinearLayout form;int page;boolean moving;String lastKey="";
 void update(){
  if(dialog==null||!dialog.isShowing())return;
  boolean[] checks=m.checks();
  String key=Access.status(m)+"|"+UnlockSettings.summary(m)+"|"+checks[1]+"|"+checks[2]+"|"+Timer.p(m).getLong("loginChecked",0)+"|"+Timer.p(m).getLong("trialDue",0);
  key+="|"+m.getSystemService(ActivityManager.class).isBackgroundRestricted()+"|"+MockLocation.targetText(m)+"|"+MockLocation.mockAppAllowed(m)+"|"+MockLocation.locationEnabled(m)+"|"+MockLocation.locationPermission(m);
  for(String test:new String[]{"wake","unlock","chain","alarm"})key+="|"+SetupCheck.result(m,test);
  if(!key.equals(lastKey)){lastKey=key;refresh();}
 }
 final String[] titles={"连接无障碍","允许精确闹钟","允许通知","打开系统定位","允许精确位置","地图选点","选择模拟位置应用","核验登录","解锁方式","亮屏试运行","锁屏试运行（可选）","定时自检"};
 DeviceSetup(Main owner){m=owner;}
 void open(int n){
  page=n;
  if(dialog!=null){moving=true;dialog.dismiss();moving=false;}
  ScrollView scroll=new ScrollView(m);form=m.stack(false);form.setPadding(m.dp(20),0,m.dp(20),m.dp(12));scroll.addView(form);
  if(page==QUICK){
   dialog=new AlertDialog.Builder(m).setTitle("快速配置").setView(scroll)
    .setNegativeButton("关闭",null).setPositiveButton("新手引导",(d,i)->{m.setup=this;open(0);}).create();
   dialog.setOnDismissListener(d->{if(dialog==d&&m.setup==this)m.setup=null;});
   refresh();dialog.show();return;
  }
  dialog=new AlertDialog.Builder(m).setTitle((page+1)+" / "+titles.length+"  "+titles[page]).setView(scroll)
   .setNegativeButton("稍后再说",null).setNeutralButton(page==0?"使用文档":"上一步",null)
   .setPositiveButton(page==titles.length-1?"完成":"下一步",null).create();
  dialog.setOnDismissListener(d->{if(dialog==d&&!moving&&m.setup==this){m.setup=null;m.maybeNews();}});
  dialog.setOnShowListener(d->{
   dialog.getButton(-3).setOnClickListener(v->{if(page==0)Manual.show(m);else open(page-1);});
   dialog.getButton(-1).setOnClickListener(v->{if(page==titles.length-1)dialog.dismiss();else open(page+1);});
  });
  refresh();dialog.show();
 }
 void text(String s){form.addView(m.txt(s,14,m.muted,false));m.gap(form,8);}
 void action(String title,Runnable r){form.addView(m.btn(title,m.blue,m.pale,r));m.gap(form,8);}
 boolean missingStep(){
  Preflight.Problems missing=Preflight.check(m);
  if(missing.first==null)return false;
  text(missing.messages.get(0));
  action("立即处理",()->m.fixFirst(missing.first));
  return true;
 }
 void progress(){
  LinearLayout bar=m.stack(true);
  for(int i=0;i<titles.length;i++){
   View segment=new View(m);segment.setBackground(m.shape(i<=page?m.blue:m.pale,3));
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,m.dp(4),1);
   if(i>0)lp.leftMargin=m.dp(5);
   bar.addView(segment,lp);
  }
  form.addView(bar);m.gap(form,14);
 }
 void refresh(){
  if(form==null)return;form.removeAllViews();
  if(page==QUICK){
   Preflight.Problems pending=Preflight.check(m);
   Preflight.Fix first=pending.first;
   if(first!=null)text("待设置 "+pending.messages.size()+" 项 · "+pending.messages.get(0));
   action("无障碍服务 · "+Access.status(m),()->m.open(0));
   if(first!=null&&first!=Preflight.Fix.ACCESS&&first!=Preflight.Fix.TARGET
     &&first!=Preflight.Fix.UNLOCK)
    action(first==Preflight.Fix.CHECK?"检查应用与登录":"处理待设置项",()->m.fixFirst(first));
   action("目标位置",m::openMapPicker);
   action("解锁与亮屏",()->new UnlockSettings(m).show());
   text("重启后请先解锁一次，确认无障碍已连接。");
   return;
  }
  progress();
  if(page<=2){
   String[] hints={"先安装并登录得力e+。在系统无障碍设置中找到 AutoCheckIn 并开启，返回后确认显示「已连接」。向导不会创建正式任务。",
    "在系统设置里允许 AutoCheckIn 设置闹钟和提醒，让任务按时触发。",
    "允许 AutoCheckIn 发送通知，运行时可在通知栏查看进度和停止操作。"};
   text(hints[page]);
   final int n=page;
   boolean ready=m.checks()[n];
   if(ready)text("已完成，可以点下一步。");
   if(n!=1||android.os.Build.VERSION.SDK_INT>=31)
    action(new String[]{"打开无障碍设置","打开闹钟权限设置","打开通知权限设置"}[n],()->m.open(n));
   if(n==2&&android.os.Build.VERSION.SDK_INT>=34&&Timer.p(m).getInt("wake",0)==2
      &&!m.getSystemService(android.app.NotificationManager.class).canUseFullScreenIntent())
    action("增强亮屏 · 全屏通知权限",m::fullScreenAccess);
   if(n==0&&!ready)text(Access.status(m)+" · 开关已开但仍未连接时，请手动关掉再打开。");
  }else switch(page){
   case 3:
    text("打开手机的定位服务，然后返回这里。");
    if(MockLocation.locationEnabled(m))text("系统定位已开启。");
    action("打开定位设置",()->m.fixFirst(Preflight.Fix.LOCATION));
    break;
   case 4:
    text("为 AutoCheckIn 允许精确位置权限。");
    if(MockLocation.locationPermission(m))text("已允许精确位置。");
    action("设置位置权限",m::locationAccess);
    break;
   case 5:
    text("移动地图选好位置，点保存后返回。");
    action(MockLocation.hasTarget(m)?"已保存 · 重新选点":"打开地图",m::openMapPicker);
    break;
   case 6:
    text("在开发者选项中找到「选择模拟位置信息应用」，选择 AutoCheckIn。");
    if(MockLocation.mockAppAllowed(m))text("已选择 AutoCheckIn。");
    action("打开开发者选项",m::openDevOptions);
    break;
   case 7:
    text("确认得力e+ 已登录。核验只打开应用检查页面，不会提交。");
    if(SafetyRule.fresh(System.currentTimeMillis(),Timer.p(m).getLong("loginChecked",0)))text("近期已通过核验。");
    else if(!Access.issue(m).isEmpty())action("打开无障碍设置",()->m.open(0));
    else action("核验登录 · 不提交",m::verifyLogin);
    break;
   case 8:
    text("选与手机锁屏一致的方式。手动解锁需要你在场，自动解锁会暴露屏幕内容。");
    action("当前 · "+UnlockSettings.summary(m),()->new UnlockSettings(m).show());
    break;
   case 9:
    text("保持亮屏，等待流程停在提交前。不要触碰打卡按钮。缺少设置时会提示下一项。");
    text("流程测试 · "+SetupCheck.result(m,"chain"));
    if(!missingStep())action("亮屏试运行 · 不提交",()->m.runItem(2));
    break;
   case 10:
    text("需要验证锁屏运行时，选好延时后立即锁屏。不需要可直接点下一步。");
    if(Timer.p(m).getLong("trialDue",0)>0)action("取消锁屏试运行",m::trialMenu);
    else if(!missingStep())action("安排锁屏试运行 · 不提交",m::trialMenu);
    break;
   case 11:
    text("只检查闹钟，不会打开得力e+。完成向导不会创建任务。");
    text("闹钟 · "+SetupCheck.result(m,"alarm"));
    if(!Timer.exact(m))action("打开闹钟权限设置",()->m.open(1));
    else action("15 秒定时自检",()->AlarmCheck.test(m));
    text("当前状态 · "+SetupCheck.issue(m));
    break;
  }
 }
}
