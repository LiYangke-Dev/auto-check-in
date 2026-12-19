package com.autocheck.app;

import android.content.SharedPreferences;
import org.json.JSONObject;

final class Bulletin {
 static final String URL="https://raw.githubusercontent.com/"+UpdateRule.REPO+"/main/announcements.json";
 static boolean unread(Main m){
  SharedPreferences p=Timer.p(m);
  return !p.getString("bulletinId","").equals(p.getString("bulletinRead",""));
 }
 static void fetch(Main m){
  SharedPreferences p=Timer.p(m);
  long now=System.currentTimeMillis();
  if(!p.getBoolean("privacy1",false)||!UpdateRule.due(now,p.getLong("bulletinCheck",0)))return;
  p.edit().putLong("bulletinCheck",now).apply();
  new Thread(()->{
   try{
    JSONObject json=new JSONObject(UpdateSource.text(URL));
    String id=json.getString("id"),title=json.getString("title"),body=json.getString("body");
    if(!InsightRule.bulletin(id,title,body)||id.equals(p.getString("bulletinId","")))return;
    p.edit().putString("bulletinId",id).putString("bulletinTitle",title).putString("bulletinBody",body).apply();
    m.runOnUiThread(()->{if(Main.visible.get()==m&&m.tab==0&&!Flow.busy.get())m.draw();});
   }catch(Exception ignored){} // Offline or unpublished: retain the last valid bulletin.
  },"Bulletin").start();
 }
 static void open(Main m){
  SharedPreferences p=Timer.p(m);
  new Popup(m).setTitle("公告 · "+p.getString("bulletinTitle",""))
   .setMessage(p.getString("bulletinBody","")).setPositiveButton("知道了",null).show();
  p.edit().putString("bulletinRead",p.getString("bulletinId","")).apply();m.draw();
 }
}
