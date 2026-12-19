package com.autocheck.app;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;

final class UpdateSource {
 static HttpURLConnection open(String address)throws IOException{
  URL url=new URL(address);
  for(int redirects=0;redirects<=4;redirects++){
   if(!UpdateRule.trusted(url))throw new IOException("host");
   HttpURLConnection c=(HttpURLConnection)url.openConnection();
   c.setInstanceFollowRedirects(false);
   c.setConnectTimeout(10000);
   c.setReadTimeout(20000);
   c.setUseCaches(false);
   c.setRequestProperty("User-Agent","AutoCheckIn-updater");
   c.setRequestProperty("Accept-Encoding","identity");
   try{
    int status=c.getResponseCode();
    if(status==200)return c;
    String next=c.getHeaderField("Location");
    if(status<300||status>=400||next==null)throw new IOException("HTTP "+status);
    url=new URL(url,next);
   }catch(IOException ex){c.disconnect();throw ex;}
   c.disconnect();
  }
  throw new IOException("redirects");
 }
 static String text(String address)throws IOException{
  HttpURLConnection c=open(address);
  try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
   byte[] buffer=new byte[8192];
   for(int n;(n=in.read(buffer))!=-1;){
    if(out.size()+n>512*1024)throw new IOException("metadata size");
    out.write(buffer,0,n);
   }
   return new String(out.toByteArray(),StandardCharsets.UTF_8);
  }finally{c.disconnect();}
 }
 static int version(String tag,String pkg)throws IOException{
  if(!UpdateRule.stable(tag))throw new IOException("tag");
  String xml=text("https://raw.githubusercontent.com/"+UpdateRule.REPO+"/"+tag+"/AndroidManifest.xml");
  return UpdateRule.code(xml,tag,pkg);
 }
}
