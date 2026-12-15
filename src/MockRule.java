package com.autocheck.app;

import java.util.Locale;
import java.util.regex.Pattern;

// Pure coordinate rules for built-in mock location. Keep this file free of Android imports.
final class MockRule {
 // Decimal or scientific notation, ASCII only. Rejects NaN, Infinity, hex, suffixes and extra text.
 private static final Pattern DECIMAL=Pattern.compile("[+-]?(?:[0-9]+(?:\\.[0-9]*)?|\\.[0-9]+)(?:[eE][+-]?[0-9]+)?");

 static boolean valid(double lat,double lng){
  return !Double.isNaN(lat)&&!Double.isInfinite(lat)&&!Double.isNaN(lng)&&!Double.isInfinite(lng)
   &&lat>=-90.0&&lat<=90.0&&lng>=-180.0&&lng<=180.0;
 }

 static double[] parse(String lat,String lng){
  if(lat==null||lng==null)return null;
  String a=lat.trim(),b=lng.trim();
  if(!DECIMAL.matcher(a).matches()||!DECIMAL.matcher(b).matches())return null;
  try{
   double x=Double.parseDouble(a),y=Double.parseDouble(b);
   return valid(x,y)?new double[]{x,y}:null;
  }catch(NumberFormatException ex){
   return null;
  }
 }

 static String format(double lat,double lng){
  return String.format(Locale.ROOT,"%.6f, %.6f",lat,lng);
 }

}
