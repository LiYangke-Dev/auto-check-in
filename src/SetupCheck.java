package com.autocheck.app;
import android.content.Context;
import android.os.Build;
import android.graphics.Point;
import android.hardware.display.DisplayManager;
import java.security.MessageDigest;

final class SetupCheck {
 static String fingerprint(Context c){
  android.content.SharedPreferences p=Timer.p(c);
  Point size=new Point();c.getSystemService(DisplayManager.class).getDisplay(android.view.Display.DEFAULT_DISPLAY).getRealSize(size);
  String source=Build.FINGERPRINT+"|"+size.x+"x"+size.y+"|"+UnlockSettings.mode(c)+"|"+
   p.getString("pin","")+"|"+p.getString("pattern","")+"|"+p.getString("patternGrid","")+"|"+
   p.getInt("swipe",0)+"|"+p.getInt("enter",0)+"|"+p.getInt("wake",0);
  for(String key:ControlSettings.keys)source+="|"+p.getString("control."+key+".point","")+"|"+p.getString("control."+key+".scope","");
  source+="|controls-v1"+(Flow.enhanced(c)?"|extra":"");
   double[] target=MockLocation.target(c);
   source+="|builtin|mock-1|"+(target==null?"none":MockRule.format(target[0],target[1]))
    +"|"+(MockLocation.mockAppAllowed(c)?1:0)+"|"+(MockLocation.locationEnabled(c)?1:0);
  try{
   byte[] d=MessageDigest.getInstance("SHA-256").digest(source.getBytes("UTF-8"));
   StringBuilder b=new StringBuilder();for(byte v:d)b.append(String.format("%02x",v&255));return b.toString();
  }catch(Exception e){throw new IllegalStateException(e);}
 }
 static void record(Context c,String test,boolean ok,String fp){
  Timer.p(c).edit().putBoolean("test."+test+".ok",ok).putString("test."+test+".fp",fp)
   .putLong("test."+test+".time",System.currentTimeMillis()).apply();
  Retry.main.post(()->{Main m=Main.visible.get();if(m!=null){if(m.setup!=null)m.setup.refresh();}});
 }
 static boolean passed(Context c,String test){
  return Timer.p(c).getBoolean("test."+test+".ok",false)&&fingerprint(c).equals(Timer.p(c).getString("test."+test+".fp",""));
 }
 static String result(Context c,String test){
  if(passed(c,test))return "已通过 · "+Timer.fmt(Timer.p(c).getLong("test."+test+".time",0),"MM/dd HH:mm");
  return Timer.p(c).contains("test."+test+".time")?"待重新测试":"尚未测试";
 }
 static String issue(Context c){
  String blockers=Preflight.issues(c);
  if(!blockers.isEmpty())return blockers.split("\n",2)[0];
  if("manual".equals(UnlockSettings.mode(c)))return "手动解锁 · 锁屏时需要本人操作";
  if(!passed(c,"unlock"))return "自动解锁尚未验证";
  if(!passed(c,"chain"))return "连贯流程尚未验证";
  if(!passed(c,"alarm"))return "定时触发尚未验证";
  return "关键测试已通过 · 后台限制需核对";
 }
}
