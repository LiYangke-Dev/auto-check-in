package com.autocheck.app;
import android.app.*;
import android.widget.*;
import android.view.View;

final class DeviceSetup {
 static final int QUICK=-1;
 final Main m;AlertDialog dialog;LinearLayout form;int page;boolean moving;String lastKey="";
 void update(){
  if(dialog==null||!dialog.isShowing())return;
  String key=Access.status(m)+"|"+UnlockSettings.summary(m)+"|"+m.checks()[1]+"|"+m.checks()[2]+"|"+m.checks()[3]+"|"+Timer.p(m).getLong("loginChecked",0)+"|"+Timer.p(m).getLong("trialDue",0);
  key+="|"+MockLocation.targetText(m)+"|"+MockLocation.mockAppAllowed(m)+"|"+MockLocation.locationEnabled(m)+"|"+MockLocation.locationPermission(m);
  for(String test:new String[]{"wake","unlock","chain","alarm"})key+="|"+SetupCheck.result(m,test);
  if(!key.equals(lastKey)){lastKey=key;refresh();}
 }
 final String[] titles={"连接与权限","设置定位","登录与解锁","亮屏与解锁测试","不提交试运行","核对结果"};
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
  dialog.setOnDismissListener(d->{if(dialog==d&&!moving&&m.setup==this)m.setup=null;});
  dialog.setOnShowListener(d->{
   dialog.getButton(-3).setOnClickListener(v->{if(page==0)Manual.show(m);else open(page-1);});
   dialog.getButton(-1).setOnClickListener(v->{if(page==titles.length-1)dialog.dismiss();else open(page+1);});
  });
  refresh();dialog.show();
 }
 void text(String s){form.addView(m.txt(s,14,m.muted,false));m.gap(form,8);}
 void action(String title,Runnable r){form.addView(m.btn(title,m.blue,m.pale,r));m.gap(form,8);}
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
     &&first!=Preflight.Fix.UNLOCK&&first!=Preflight.Fix.BACKGROUND)
    action(first==Preflight.Fix.CHECK?"检查应用与登录":"处理待设置项",()->m.fixFirst(first));
   action("目标位置",m::openMapPicker);
   action("解锁与亮屏",()->new UnlockSettings(m).show());
   text("重启后请先解锁一次，确认无障碍已连接。");
   return;
  }
  progress();
  if(page==0){
   text("先配置这台手机，再试运行。向导不会创建正式任务。中途退出后，可从设置 → 新手引导重新打开。");
   text("请先安装并登录得力e+。点下方各项进入系统设置，返回后检查状态。");
   boolean[] granted=m.checks();
   for(int i=0;i<5;i++){final int n=i;action(m.names[i]+" · "+(i==0?Access.status(m):i==4?"手动核对":granted[i]?"已开启":"待检查"),()->m.open(n));}
   text("无障碍应显示「已连接」。若已开启但未连接，请在系统里关闭后重新开启。");
  }else if(page==1){
   text("先开启系统定位并允许精确位置，再在内置地图选点并保存。");
   action("系统定位 · "+(MockLocation.locationEnabled(m)?"已开启":"待开启"),()->m.fixFirst(Preflight.Fix.LOCATION));
   action("精确位置 · "+(MockLocation.locationPermission(m)?"已允许":"待设置"),m::locationAccess);
   action("地图选点 · "+(MockLocation.hasTarget(m)?"已保存":"未设置"),m::openMapPicker);
   text("在开发者选项中找到「选择模拟位置信息应用」，选择 AutoCheckIn。同一时间只能选择一个应用。");
   action("模拟位置应用 · "+(MockLocation.mockAppAllowed(m)?"已选择":"待选择"),m::openDevOptions);
  }else if(page==2){
   text("点「核验登录」后，等待得力e+ 打开并完成检查，再返回这里。核验不会提交打卡。");
   action("登录核验 · "+(SafetyRule.fresh(System.currentTimeMillis(),Timer.p(m).getLong("loginChecked",0))?"近期已通过":"待核验"),()->Info.compatibility(m));
   text("选择与系统锁屏一致的方式。无密码锁屏可选滑动。手动解锁需要本人在场。自动解锁时请妥善保管手机。");
   action("解锁方式 · "+UnlockSettings.summary(m),()->new UnlockSettings(m).show());
  }else if(page==3){
   text("每次只测一项。点按钮后立即按电源键熄屏，等待 5 秒。回来查看结果，再测下一项。");
   action("测试亮屏 · "+SetupCheck.result(m,"wake"),()->m.runItem(3));
   action("测试解锁 · "+SetupCheck.result(m,"unlock"),()->m.runItem(4));
   text("如果熄屏后仍在免密期，解锁测试可能无效。手动解锁用户可跳过自动解锁测试。");
  }else if(page==4){
   text("先试亮屏流程。看到打卡页后不要切换应用，等运行结束再返回「记录」。模拟定位会自动停止。");
   String issue=Preflight.issues(m);
   if(!issue.isEmpty())text("先处理以下项目\n"+issue);
   action("亮屏试运行 · 不提交",()->m.runItem(2));
   text("再测锁屏流程。选择等待时间后立即锁屏，让手机自行唤醒。两种试运行都停在提交前。");
   if(Timer.p(m).getLong("trialDue",0)>0)text("已有锁屏试运行，请在任务页查看或取消。");
   else action("锁屏试运行 · 不提交",()->Trial.choose(m));
   text("连贯测试 · "+SetupCheck.result(m,"chain"));
  }else{
   text("定时自检只检查闹钟能否触发，不打开得力e+。");
   action("15 秒定时自检",()->AlarmCheck.test(m));
   text("定时触发 · "+SetupCheck.result(m,"alarm"));
   text("当前状态 · "+SetupCheck.issue(m));
   text("完成只会关闭向导。需要正式运行时，回到任务页核对账号和时间后再添加任务。正式任务可能产生真实考勤记录。");
   action("查看使用文档",()->Manual.show(m));
  }
 }
}
