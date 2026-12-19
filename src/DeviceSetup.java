package com.autocheck.app;
import android.app.*;
import android.widget.*;
import static com.autocheck.app.Timer.p;

// 只保留当前需要本人处理的一项。重新进入时根据实时状态继续。
final class DeviceSetup {
 final Main m;
 AlertDialog dialog;
 LinearLayout form;
 String lastKey;
 DeviceSetup(Main owner){m=owner;}
 void open(){
  ScrollView scroll=new ScrollView(m);
  form=m.stack(false);form.setPadding(m.dp(20),m.dp(8),m.dp(20),m.dp(12));scroll.addView(form);
  dialog=new Popup(m).setTitle("新手引导").setView(scroll)
   .setNegativeButton("关闭",null).setNeutralButton("使用文档",null).create();
  dialog.setOnDismissListener(d->{if(m.setup==this){m.setup=null;if(!m.isDestroyed()&&!m.isFinishing()){m.draw();m.probeWindow(0);m.maybeNews();if(Main.visible.get()==m)m.updater.resume();}}});
  dialog.show();
  dialog.getButton(-3).setOnClickListener(v->Manual.show(m));
  refresh();
 }
 void text(String s){form.addView(m.txt(s,15,m.muted,false));m.gap(form,12);}
 void action(String title,Runnable r){form.addView(m.btn(title,m.blue,m.pale,r));m.gap(form,8);}
 void refresh(){lastKey=null;update();}
 void update(){
  if(dialog==null||!dialog.isShowing())return;
  Preflight.Problems pending=Preflight.check(m);
  Preflight.Fix first=pending.first;
  String key=pending.messages.toString()+UnlockSettings.summary(m)+p(m).contains("unlockMode");
  if(key.equals(lastKey))return;
  lastKey=key;form.removeAllViews();
  if(first==null){
   Protection.clear(m);
   dialog.setTitle("基础设置已完成");
   text("任务会自动检查运行条件。首次使用建议先做一次不提交试运行。");
   Preflight.BatteryStatus battery=Preflight.batteryStatus(m);
   if(battery!=Preflight.BatteryStatus.EXEMPT){
    text("电池优化"+battery.label+"。为减少熄屏延迟，建议在系统中为 AutoCheckIn 选择「不优化」。");
    action("检查电池优化",m::openBatterySettings);
   }
   if("manual".equals(UnlockSettings.mode(m))){
    text("当前为手动解锁，锁屏运行时需要本人操作。");
    action("选择解锁方式",()->new UnlockSettings(m).show());
   }
   action("回到任务页",()->{m.tab=0;dialog.dismiss();});
   return;
  }
  dialog.setTitle("还需处理 "+pending.messages.size()+" 项");
  text(pending.messages.get(0));
  String label;
  switch(first){
   case ACCESS:label="打开无障碍设置";break;
   case TARGET:label="打开地图选点";break;
   case MOCK:label="打开开发者选项";text("在「选择模拟位置信息应用」中选择 AutoCheckIn。");break;
   case LOCATION:label="打开定位设置";break;
   case FINE:label="设置精确位置";break;
   case NOTICE:label="设置通知权限";break;
   case EXACT:label="设置闹钟权限";break;
   case UNLOCK:label="设置解锁方式";break;
   case BACKGROUND:label="查看后台设置";break;
   case NETWORK:label="打开网络设置";break;
   case CHECK:
    if(m.getPackageManager().getLaunchIntentForPackage(Preflight.DELI)==null){
     text("安装并登录得力e+ 后返回。");return;
    }
    label="核验登录 · 不提交";text("请先确认当前账号。核验会打开得力e+，仅检查页面。");break;
   default:label="查看说明";
  }
  action(label,()->m.fixFirst(first));
  text("返回后自动检查，已完成的项目会跳过。");
 }
}
