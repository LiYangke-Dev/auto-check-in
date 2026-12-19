package com.autocheck.app;
import android.app.AlertDialog;
final class Info {
 static void show(Main m,boolean first){
  AlertDialog.Builder b=new Popup(m).setTitle("隐私说明与使用风险")
   .setMessage("AutoCheckIn 仅供本人在获授权的设备和场景中使用。请遵守单位考勤规定。正式运行会产生真实记录，定位误差、页面变更或后台限制可能导致失败，请自行核对。\n\n"
    +"无障碍服务可读取屏幕并操作控件。本机检查得力e+ 进程状态，最近的窗口事件时间只保留在内存中。自动解锁会使手机内容暴露给身边的人。数字密码和图案使用 Android Keystore 密钥在本机加密，任务、目标坐标和运行记录另存于本机。不要向他人提供解锁信息。\n\n"
    +"精确位置用于定位到我和运行检查。模拟定位会影响其他应用。任务临时开启的定位会在结束时清理，手动开启的定位请用完后自行关闭。通知和闹钟用于运行提醒与定时唤醒。\n\n"
    +"加载地图时高德会收到可反映浏览区域的瓦片请求，搜索时 Photon 会收到关键词。更新和公告检查会向 GitHub 请求公开版本信息和公告，确认下载后请求安装包。服务方可见网络地址。手动检测地图网络时会请求固定地图瓦片和固定测试词，不发送目标坐标。\n\n本应用不收集、不上传用户数据，无账号、无广告，任务统计仅保留在本机。报告只在本机生成，可手动复制到系统剪贴板，仅用于排查问题，不含设备信息、账号、任务名或地址。");
  if(first)b.setCancelable(false).setNegativeButton("退出",(d,i)->m.finish())
    .setPositiveButton("已阅读并同意",(d,i)->{Timer.p(m).edit().putBoolean("privacy1",true).apply();m.openGuide();});
  else b.setPositiveButton("关闭",null);
  b.show();
 }
 static String guide(){
  return "如果任务在后台无法启动，请在应用信息中核对后台运行和自启动。没有对应选项可跳过。";
 }
 static void background(Main m){
  new Popup(m).setTitle("后台与自启动")
   .setMessage(guide()+"\n\n重启后请先手动解锁一次，确认无障碍已连接。")
   .setPositiveButton("打开应用信息",(d,i)->m.openDetails())
   .setNegativeButton("关闭",null).show();
 }
}
