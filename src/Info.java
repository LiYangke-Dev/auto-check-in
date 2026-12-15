package com.autocheck.app;
import android.app.AlertDialog;
final class Info {
 static void show(Main m,boolean first){
  AlertDialog.Builder b=new AlertDialog.Builder(m).setTitle("隐私说明与使用风险")
   .setMessage("AutoCheckIn 仅供本人在获授权的设备和场景中使用。请遵守单位考勤规定。正式运行会产生真实记录，定位误差、页面变更或后台限制可能导致失败，请自行核对。\n\n"
    +"无障碍服务可读取屏幕并操作控件。自动解锁会使手机内容暴露给身边的人。数字密码和图案使用 Android Keystore 密钥在本机加密，任务、目标坐标和运行记录另存于本机。不要向他人提供解锁信息。\n\n"
    +"精确位置用于定位到我和运行检查。模拟定位可能影响其他应用，任务结束时会尝试移除。通知和闹钟用于运行提醒与定时唤醒。\n\n"
    +"加载地图时高德会收到可反映浏览区域的瓦片请求，搜索时 Photon 会收到关键词。服务方可见网络地址。兼容性检查会请求固定地图瓦片和固定测试词，不发送目标坐标。\n\n本应用不收集、不上传用户数据，无账号、无广告、无统计。报告只在本机生成，由你主动导出并保存，仅用于排查问题，不含设备信息、账号、任务名或地址。");
  if(first)b.setCancelable(false).setNegativeButton("退出",(d,i)->m.finish())
    .setPositiveButton("已阅读并同意",(d,i)->{Timer.p(m).edit().putBoolean("privacy1",true).apply();m.openGuide();});
  else b.setPositiveButton("关闭",null);
  b.show();
 }
 static String guide(){
  return BackgroundGuide.forDevice(android.os.Build.MANUFACTURER,android.os.Build.BRAND);
 }
 static void background(Main m){
  new AlertDialog.Builder(m).setTitle("后台与自启动")
   .setMessage(guide()+"\n\n被启动的是得力e+，它也要允许后台启动（vivo / iQOO 为「关联启动」）。应用无法读取这些厂商开关，需要手动核对。\n\n不同系统的入口可能不同。系统更新或覆盖安装后，请重新核对无障碍服务。\n\n验证时请先安排不提交的锁屏试运行，再返回桌面，手动熄屏。仅在本应用停留时测试，可能发现不了后台启动限制；重启后第一次验证不要先手动打开得力e+。")
   .setPositiveButton("打开应用信息",(d,i)->m.openDetails())
   .setNegativeButton("关闭",null).show();
 }
 static void compatibility(Main m){
  String guide="后台设置需手动核对\n"+BackgroundGuide.compatibility(android.os.Build.MANUFACTURER,android.os.Build.BRAND)
   +"\n请允许得力e+ 在后台启动。更新后请检查无障碍连接。";
  new AlertDialog.Builder(m).setTitle("兼容性检查 · 不提交")
   .setMessage(Preflight.summary(m)+"\n\n"+guide+"\n\n核验登录仅打开得力e+并观察页面。返回后可重新检查。")
   .setPositiveButton("核验登录",(d,i)->Timer.start(m,10,"核验得力e+登录"))
   .setNegativeButton("关闭",null)
   .setNeutralButton("检测地图网络",(d,i)->Preflight.probe(m)).show();
 }
}
