package com.autocheck.app;

import java.io.*;
import java.net.URL;
import java.security.MessageDigest;
import java.util.regex.*;

final class UpdateRule {
 static final String REPO="LiYangke-Dev/auto-check-in";
 static final String WEB="https://github.com/"+REPO+"/releases/";
 static final String API="https://api.github.com/repos/"+REPO+"/releases/latest";
 static final long MAX_APK=128L*1024*1024;

 static boolean due(long now,long last){
  return last<=0||now<last||now-last>=86400000L;
 }
 static boolean stable(String tag){
  return tag!=null&&tag.matches("v[0-9]{1,9}\\.[0-9]{1,9}\\.[0-9]{1,9}");
 }
 static String name(String tag){return "AutoCheckIn-"+tag+".apk";}
 static String download(String tag){return WEB+"download/"+tag+"/"+name(tag);}
 static boolean trusted(URL url){
  if(!"https".equals(url.getProtocol())||url.getUserInfo()!=null||
     (url.getPort()!=-1&&url.getPort()!=443))return false;
  String host=url.getHost();
  return "api.github.com".equals(host)||"github.com".equals(host)||
   "raw.githubusercontent.com".equals(host)||"release-assets.githubusercontent.com".equals(host)||
   "objects.githubusercontent.com".equals(host);
 }
 static String attribute(String xml,String key)throws IOException{
  Matcher m=Pattern.compile("\\s"+Pattern.quote(key)+"\\s*=\\s*\"([^\"]+)\"").matcher(xml);
  if(!m.find())throw new IOException("manifest attribute");
  return m.group(1);
 }
 static int code(String xml,String tag,String pkg)throws IOException{
  Matcher m=Pattern.compile("<manifest\\s[^>]*>").matcher(xml);
  if(!stable(tag)||!m.find())throw new IOException("manifest");
  String root=m.group();
  if(!pkg.equals(attribute(root,"package"))||!tag.equals("v"+attribute(root,"android:versionName")))
   throw new IOException("release mismatch");
  String value=attribute(root,"android:versionCode");
  if(!value.matches("[1-9][0-9]{0,8}"))throw new IOException("version");
  return Integer.parseInt(value);
 }
 static boolean validAsset(String tag,String url,long size,String digest){
  return stable(tag)&&download(tag).equals(url)&&size>0&&size<=MAX_APK&&
   digest!=null&&digest.matches("sha256:[0-9a-f]{64}");
 }
 static boolean matches(String pkg,String expectedPkg,String name,String tag,long code,long expected,
                        long current,boolean sameSigner){
  return sameSigner&&expectedPkg.equals(pkg)&&tag.equals("v"+name)&&code==expected&&code>current;
 }
 interface Progress {void update(int percent)throws IOException;}
 static void copy(InputStream in,OutputStream out,long size,String digest,Progress progress)throws Exception{
  if(size<=0||size>MAX_APK)throw new IOException("size");
  MessageDigest hash=MessageDigest.getInstance("SHA-256");
  byte[] block=new byte[32768];
  long total=0;
  int last=-1;
  for(int n;(n=in.read(block))!=-1;){
   total+=n;
   if(total>size)throw new IOException("oversize");
   int percent=(int)(total*100/size);
   if(percent!=last){progress.update(percent);last=percent;}
   hash.update(block,0,n);
   out.write(block,0,n);
  }
  StringBuilder actual=new StringBuilder("sha256:");
  for(byte b:hash.digest())actual.append(Integer.toHexString(256+(b&255)).substring(1));
  if(total!=size||!digest.equals(actual.toString()))throw new IOException("integrity");
 }
}
