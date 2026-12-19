package com.autocheck.app;

import android.app.AlertDialog;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.provider.Settings;
import android.widget.ProgressBar;
import org.json.*;
import java.io.*;
import java.net.HttpURLConnection;
import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

final class Updater {
 private static final ExecutorService WORK=Executors.newSingleThreadExecutor();
 private static final String CACHE="releaseInfo",LAST="releaseChecked",IGNORE="releaseIgnored";
 private final Main m;
 private final SharedPreferences prefs;
 private final PackageInfo installed;
 private Release latest;
 private boolean checking,manual,prompt,awaitPermission;
 private volatile AlertDialog progress;
 private static class Release {
  final String tag,digest,notes;
  final int code;
  final long size;
  Release(JSONObject data)throws JSONException{
   tag=data.getString("tag");
   code=data.getInt("code");
   notes=data.optString("notes","");
   digest=data.getString("digest");
   size=data.getLong("size");
   if(!UpdateRule.validAsset(tag,data.getString("url"),size,digest))throw new JSONException("asset");
  }
  String hash(){return digest.substring(7);}
 }
 Updater(Main owner){
  m=owner;
  prefs=Timer.p(m);
  try{
   installed=m.getPackageManager().getPackageInfo(m.getPackageName(),PackageManager.GET_SIGNING_CERTIFICATES);
  }catch(PackageManager.NameNotFoundException impossible){throw new IllegalStateException(impossible);}
  try{
   Release r=new Release(new JSONObject(prefs.getString(CACHE,"")));
   if(r.code>installed.getLongVersionCode())latest=r;
   else{
    prefs.edit().remove(CACHE).remove(LAST).remove(IGNORE).apply();
    File used=archive(r);
    WORK.execute(()->used.delete());
   }
  }catch(JSONException ignored){}
 }
 private File archive(Release r){return new File(m.getCacheDir(),r.hash()+".apk");}
 private boolean visible(){return Main.visible.get()==m&&!m.isFinishing()&&!m.isDestroyed();}
 private boolean busy(){return Flow.busy.get()||Retry.running!=null||!Retry.ids(m).isEmpty();}
 boolean badge(){return latest!=null&&latest.code!=prefs.getInt(IGNORE,0);}
 void bell(){
  if(prefs.getString("bulletinId","").isEmpty()){if(badge())offer(latest);else m.showNews();return;}
  new Popup(m).setTitle("通知").setItems(new String[]{Bulletin.unread(m)?"官方公告 · 未读":"官方公告","本次更新",badge()?"查看新版本":"检查更新"},(d,i)->{
   if(i==0)Bulletin.open(m);else if(i==1)m.showNews();else if(badge())offer(latest);else check(true);
  }).show();
 }
 void resume(){
  if(awaitPermission){
   awaitPermission=false;
   if(latest!=null&&m.getPackageManager().canRequestPackageInstalls())download(latest);
   else m.toast("安装授权尚未开启，可稍后在「检查更新」继续");
   return;
  }
  if(!prefs.getBoolean("privacy1",false)||busy()||m.setup!=null||progress!=null)return;
  Bulletin.fetch(m);
  if(badge()&&m.newsDialog!=null&&prefs.getInt("updatePrompted",0)!=latest.code)prompt=true;
  if(m.tab==0&&UpdateRule.due(System.currentTimeMillis(),prefs.getLong(LAST,0)))check(false);
 }
 void afterNews(){
  if(prompt&&visible()&&badge()&&!busy()&&m.setup==null){
   prompt=false;
   offer(latest);
  }
 }
 void check(boolean user){
  if(!prefs.getBoolean("privacy1",false))return;
  if(busy()){if(user)m.toast("请在任务和重试结束后检查更新");return;}
  manual|=user;
  if(user)m.toast("正在检查 GitHub 正式版…");
  if(checking)return;
  checking=true;
  prefs.edit().putLong(LAST,System.currentTimeMillis()).apply();
  WORK.execute(()->{
   try{
    JSONObject data=fetch();
    Release result=data==null?null:new Release(data);
    prefs.edit().putString(CACHE,data==null?null:data.toString()).putLong(LAST,System.currentTimeMillis()).apply();
    m.runOnUiThread(()->finish(result,false));
   }catch(Exception ex){m.runOnUiThread(()->finish(null,true));}
  });
 }
 private JSONObject fetch()throws Exception{
  JSONObject release=new JSONObject(UpdateSource.text(UpdateRule.API));
  String tag=release.getString("tag_name");
  if(release.getBoolean("draft")||release.getBoolean("prerelease")||!UpdateRule.stable(tag))
   throw new IOException("channel");
  int code=UpdateSource.version(tag,m.getPackageName());
  if(code<=installed.getLongVersionCode())return null;
  JSONArray files=release.getJSONArray("assets");
  for(int i=0;i<files.length();i++){
   JSONObject file=files.getJSONObject(i);
   if(!UpdateRule.name(tag).equals(file.optString("name"))||!"uploaded".equals(file.optString("state")))continue;
   String notes=release.optString("body","").trim();
   if(notes.length()>1600)notes=notes.substring(0,1600)+"…";
   return new JSONObject().put("tag",tag).put("code",code).put("notes",notes)
    .put("url",file.getString("browser_download_url")).put("digest",file.getString("digest")).put("size",file.getLong("size"));
  }
  throw new IOException("missing asset");
 }
 private void finish(Release result,boolean failed){
  boolean user=manual;
  checking=false;manual=false;
  boolean oldBadge=badge();
  if(!failed){
   if(latest!=null&&(result==null||!latest.digest.equals(result.digest))){
    File obsolete=archive(latest);
    WORK.execute(()->obsolete.delete());
   }
   latest=result;
  }
  if(!visible()||busy())return;
  if(failed){
   if(user)error("无法核对 GitHub 正式版，请检查网络或稍后重试。",()->check(true));
   return;
  }
  if(m.tab==0&&badge()!=oldBadge)m.draw();
  if(result==null){
   if(user)m.toast("当前 v"+installed.versionName+"，暂无更高版本");
   return;
  }
  if(user){offer(result);return;}
  prompt=badge()&&m.tab==0;
  if(m.newsDialog==null&&m.hasWindowFocus()&&m.tab==0)afterNews();
 }
 private void offer(Release r){
  if(busy()){m.toast("任务结束后可继续更新");return;}
  if(checking){manual=true;m.toast("正在确认最新版本…");return;}
  prompt=false;
  prefs.edit().putInt("updatePrompted",r.code).apply();
  String size=String.format(Locale.CHINA,"%.1f MB",r.size/1048576.0);
  String text="当前 v"+installed.versionName+"  ·  "+size+"\n\n"+r.notes+
   "\n\n校验通过后由系统确认覆盖安装，保留任务和配置。";
  new Popup(m).setTitle("发现新版本 "+r.tag).setMessage(text)
   .setPositiveButton("立即更新",(d,i)->download(r))
   .setNegativeButton("暂不更新",null)
   .setNeutralButton("忽略此版本",(d,i)->{
    prefs.edit().putInt(IGNORE,r.code).apply();
    m.draw();
   }).show();
 }
 private void error(String reason,Runnable retry){
  new Popup(m).setTitle("更新未完成").setMessage(reason)
   .setPositiveButton("重试",(d,i)->retry.run()).setNegativeButton("关闭",null)
   .setNeutralButton("浏览器查看",(d,i)->{
    try{m.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(UpdateRule.WEB+"latest")));}
    catch(ActivityNotFoundException e){m.toast("请使用浏览器访问 GitHub 发布页");}
   }).show();
 }
 void pause(){
  if(progress!=null){progress.dismiss();progress=null;}
 }
 private void download(Release r){
  if(!visible()||progress!=null)return;
  if(latest==null||!r.digest.equals(latest.digest)){check(true);return;}
  if(busy()){m.toast("任务结束后可继续更新");return;}
  ProgressBar bar=new ProgressBar(m,null,android.R.attr.progressBarStyleHorizontal);
  bar.setMax(100);
  bar.setPadding(m.dp(24),m.dp(20),m.dp(24),m.dp(12));
  AlertDialog dialog=new Popup(m).setTitle("准备更新 "+r.tag).setView(bar)
   .setNegativeButton("取消",(d,i)->pause()).setOnCancelListener(d->pause()).create();
  progress=dialog;
  dialog.show();
  WORK.execute(()->{
   File apk=archive(r);
   File part=new File(m.getCacheDir(),"update.part");
   boolean cached=apk.isFile();
   try{
    UpdateRule.Progress tick=percent->{
     if(progress!=dialog||Flow.busy.get()||Retry.running!=null)throw new InterruptedIOException();
     m.runOnUiThread(()->{
      if(progress!=dialog)return;
      bar.setProgress(percent);
      dialog.setTitle(percent==100?"正在校验安装包":(cached?"校验缓存 ":"下载 "+r.tag+"  ")+percent+"%");
     });
    };
    tick.update(0);
    if(cached){
     try(InputStream in=new FileInputStream(apk)){
      UpdateRule.copy(in,new OutputStream(){
       public void write(int b){}
       public void write(byte[] b,int off,int len){}
      },r.size,r.digest,tick);
     }
    }else{
     HttpURLConnection c=UpdateSource.open(UpdateRule.download(r.tag));
     try(InputStream in=c.getInputStream();OutputStream out=new FileOutputStream(part)){
      UpdateRule.copy(in,out,r.size,r.digest,tick);
     }finally{c.disconnect();}
     if(!part.renameTo(apk))throw new IOException("cache");
    }
    PackageInfo info=m.getPackageManager().getPackageArchiveInfo(apk.getPath(),PackageManager.GET_SIGNING_CERTIFICATES);
    if(info==null||!UpdateRule.matches(info.packageName,m.getPackageName(),info.versionName,r.tag,
      info.getLongVersionCode(),r.code,installed.getLongVersionCode(),sameSigner(info)))
     throw new SecurityException("package");
    m.runOnUiThread(()->complete(dialog,r,null));
   }catch(Exception ex){
    if(progress==dialog)apk.delete();
    String reason=ex instanceof SecurityException?"安装包的应用标识、版本或签名不匹配，已停止安装。":
      "下载或校验失败，请检查网络、存储空间和发布文件。";
    m.runOnUiThread(()->complete(dialog,r,reason));
   }finally{part.delete();}
  });
 }
 private boolean sameSigner(PackageInfo info){
  if(info.signingInfo==null||installed.signingInfo==null)return false;
  Signature[] current=installed.signingInfo.getApkContentsSigners();
  Signature[] incoming=info.signingInfo.getApkContentsSigners();
  return current!=null&&current.length==1&&incoming!=null&&incoming.length==1&&current[0].equals(incoming[0]);
 }
 private void complete(AlertDialog dialog,Release r,String reason){
  if(progress!=dialog)return;
  progress=null;
  dialog.dismiss();
  if(!visible())return;
  if(busy()){m.toast("任务运行中，稍后请从检查更新继续");return;}
  if(reason!=null){error(reason,()->download(r));return;}
  if(!m.getPackageManager().canRequestPackageInstalls()){
   new Popup(m).setTitle("允许安装更新")
    .setMessage("请在系统设置中允许 AutoCheckIn 安装应用。返回后将再次校验安装包，由你确认安装。")
    .setNegativeButton("稍后",null).setPositiveButton("去设置",(d,i)->{
     if(busy())return;
     awaitPermission=true;
     try{m.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+m.getPackageName())));}
     catch(ActivityNotFoundException|SecurityException e){awaitPermission=false;m.openDetails();}
    }).show();
   return;
  }
  Intent install=new Intent(Intent.ACTION_VIEW).setDataAndType(UpdateProvider.uri(m,r.hash()),UpdateProvider.MIME)
    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
  try{m.startActivity(install);}
  catch(ActivityNotFoundException|SecurityException e){error("无法打开系统安装器。",()->download(r));}
 }
}
