package com.autocheck.app;
import android.content.Context;
import android.security.keystore.*;
import android.util.Base64;
import java.security.KeyStore;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
class Vault {
 static SecretKey key()throws Exception{
  KeyStore s=KeyStore.getInstance("AndroidKeyStore");s.load(null);
  if(s.containsAlias("localPin"))return (SecretKey)s.getKey("localPin",null);
  KeyGenerator g=KeyGenerator.getInstance("AES","AndroidKeyStore");
  g.init(new KeyGenParameterSpec.Builder("localPin",3).setBlockModes("GCM").setEncryptionPaddings("NoPadding").build());
  return g.generateKey();
 }
 static void clear(Context c){Timer.p(c).edit().remove("pin").remove("iv").remove("pattern").remove("patternIv").remove("unlockBlocked").commit();}
 static void savePattern(Context c,String value)throws Exception{
  String normalized=UnlockRule.pattern(value);
  Cipher x=Cipher.getInstance("AES/GCM/NoPadding");x.init(1,key());
  if(!Timer.p(c).edit().putString("patternIv",Base64.encodeToString(x.getIV(),2))
    .putString("pattern",Base64.encodeToString(x.doFinal(normalized.getBytes("UTF-8")),2))
    .putString("unlockMode","pattern").remove("unlockBlocked").commit())throw new Exception("保存失败");
 }
 static String getPattern(Context c)throws Exception{
  Cipher x=Cipher.getInstance("AES/GCM/NoPadding");
  x.init(2,key(),new GCMParameterSpec(128,Base64.decode(Timer.p(c).getString("patternIv",""),2)));
  return UnlockRule.pattern(new String(x.doFinal(Base64.decode(Timer.p(c).getString("pattern",""),2)),"UTF-8"));
 }
 static void save(Context c,String v)throws Exception{
  if(v.isEmpty()){Timer.p(c).edit().remove("pin").remove("iv").apply();return;}
  if(!RunType.validPin(v))throw new Exception("数字密码格式不正确");
  Cipher x=Cipher.getInstance("AES/GCM/NoPadding");x.init(1,key());
  Timer.p(c).edit().putString("iv",Base64.encodeToString(x.getIV(),2)).putString("pin",Base64.encodeToString(x.doFinal(v.getBytes("UTF-8")),2)).putString("unlockMode","pin").remove("unlockBlocked").commit();
 }
 static String get(Context c)throws Exception{
  if(!Timer.p(c).contains("pin"))throw new Exception("请先在设置中配置锁屏密码");
  Cipher x=Cipher.getInstance("AES/GCM/NoPadding");
  x.init(2,key(),new GCMParameterSpec(128,Base64.decode(Timer.p(c).getString("iv",""),2)));
  return new String(x.doFinal(Base64.decode(Timer.p(c).getString("pin",""),2)),"UTF-8");
 }
}