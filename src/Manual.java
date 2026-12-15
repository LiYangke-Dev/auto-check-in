package com.autocheck.app;

import android.app.AlertDialog;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.*;
import java.util.*;

final class Manual {
 static void show(Main m){
  List<String> titles=new ArrayList<>(),sections=new ArrayList<>();
  StringBuilder part=new StringBuilder();
  try(BufferedReader in=new BufferedReader(new InputStreamReader(m.getAssets().open("manual.md"),"UTF-8"))){
   for(String line;(line=in.readLine())!=null;){
    if(line.startsWith("## ")){
     if(!titles.isEmpty())sections.add(part.toString().trim());
     titles.add(line.substring(3));part.setLength(0);
    }else if(!titles.isEmpty())part.append(line).append('\n');
   }
   sections.add(part.toString().trim());
  }catch(IOException ex){m.toast("使用文档暂时无法打开");return;}
  new AlertDialog.Builder(m).setTitle("使用文档")
   .setItems(titles.toArray(new String[0]),(d,i)->read(m,titles.get(i),sections.get(i)))
   .setNegativeButton("关闭",null).show();
 }
 static void read(Main m,String title,String body){
  ScrollView scroll=new ScrollView(m);
  TextView text=m.txt(body,16,m.ink,false);
  text.setPadding(m.dp(24),m.dp(10),m.dp(24),m.dp(12));
  text.setLineSpacing(0,1.3f);text.setTextIsSelectable(true);scroll.addView(text);
  new AlertDialog.Builder(m).setTitle(title).setView(scroll)
   .setNeutralButton("返回目录",(d,i)->show(m)).setPositiveButton("关闭",null).show();
 }
}
