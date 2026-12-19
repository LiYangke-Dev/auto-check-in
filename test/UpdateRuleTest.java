package com.autocheck.app;
import java.net.URL;
import java.io.*;

public class UpdateRuleTest {
 static final String HASH="sha256:ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad";
 static void reject(String data,String digest)throws Exception{
  try{
   UpdateRule.copy(new ByteArrayInputStream(data.getBytes("UTF-8")),new ByteArrayOutputStream(),3,digest,p->{});
   throw new AssertionError("accepted invalid download");
  }catch(IOException expected){}
 }
 public static void main(String[] args)throws Exception{
  String pkg="com.autocheck.app",tag="v1.2.0";
  String xml="<manifest package=\"com.autocheck.app\" android:versionCode=\"41\" android:versionName=\"1.2.0\">";
  assert UpdateRule.code(xml,tag,pkg)==41;
  try{UpdateRule.code(xml,"v1.2.1",pkg);throw new AssertionError();}catch(IOException expected){}
  assert UpdateRule.due(1,0)&&UpdateRule.due(86400001,1)&&!UpdateRule.due(86400000,1);
  assert !UpdateRule.stable("v1.2.0-test")&&!UpdateRule.stable("../v1.2.0");
  assert UpdateRule.validAsset(tag,UpdateRule.download(tag),3,HASH);
  assert !UpdateRule.validAsset(tag,"https://example.com/a.apk",3,HASH);
  assert !UpdateRule.validAsset(tag,UpdateRule.download(tag),3,"");
  assert !UpdateRule.trusted(new URL("https://github.com.example.net/file"));
  assert !UpdateRule.trusted(new URL("http://github.com/file"));
  assert UpdateRule.trusted(new URL("https://release-assets.githubusercontent.com/path"));
  assert UpdateRule.matches(pkg,pkg,"1.2.0",tag,41,41,37,true);
  assert !UpdateRule.matches(pkg,pkg,"1.2.0",tag,41,41,41,true);
  assert !UpdateRule.matches(pkg,pkg,"1.2.0",tag,41,41,42,true);
  assert !UpdateRule.matches(pkg,pkg,"1.2.0",tag,41,41,37,false);
  assert !UpdateRule.matches("other",pkg,"1.2.0",tag,41,41,37,true);
  assert !UpdateRule.matches(pkg,pkg,"1.2.0",tag,41,42,37,true);
  ByteArrayOutputStream out=new ByteArrayOutputStream();
  UpdateRule.copy(new ByteArrayInputStream("abc".getBytes("UTF-8")),out,3,HASH,p->{assert p==100;});
  assert "abc".equals(out.toString("UTF-8"));
  reject("ab",HASH);reject("abcd",HASH);reject("abd",HASH);
  try{
   UpdateRule.copy(new ByteArrayInputStream(new byte[3]),out,3,HASH,p->{throw new InterruptedIOException();});
   throw new AssertionError();
  }catch(InterruptedIOException cancelled){}
 }
}
