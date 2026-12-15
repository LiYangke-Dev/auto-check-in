package com.autocheck.app;
import java.util.regex.Pattern;
final class ControlRule {
 // Workbench labels may wrap or expose a clock as a separate accessibility node.
 static final String SHIFT="(?:上班|下班)[\\s\\u3000]*打卡(?:[\\s\\u3000]*(?:[01]?[0-9]|2[0-3])[:：][0-5][0-9](?:[:：][0-5][0-9])?)?";
 static final Pattern SHIFT_PATTERN=Pattern.compile(SHIFT);
 static boolean shift(CharSequence text,CharSequence description){
  return score(SHIFT_PATTERN,text,description,null)>0;
 }
 static final String CIRCLE="iv_check_in_out",SHIFT_LABEL="tv_check_in";
 static boolean paired(String circleId,String labelId,CharSequence text,CharSequence description,
                       boolean sameWindow,boolean sameParent,boolean inside,boolean enabled,boolean clickable){
  return id(CIRCLE,circleId)&&id(SHIFT_LABEL,labelId)&&shift(text,description)
    &&sameWindow&&sameParent&&inside&&enabled&&clickable;
 }
 static String clean(CharSequence s){return s==null?"":s.toString().replace("\u200b","").replace("\u00a0"," ").trim();}
 static String label(CharSequence value){
  String s=clean(value);
  return s;
 }
 static int score(Pattern p,CharSequence text,CharSequence description,CharSequence hint){
  if(p.matcher(label(text)).matches()&&!clean(text).isEmpty())return 300;
  if(p.matcher(label(description)).matches()&&!clean(description).isEmpty())return 200;
  if(p.matcher(label(hint)).matches()&&!clean(hint).isEmpty())return 100;
  return 0;
 }
 static boolean id(String target,String actual){
  if(target==null||target.isEmpty()||actual==null)return false;
  return target.indexOf(":id/")>=0?target.equals(actual):actual.endsWith(":id/"+target);
 }
 static String center(int left,int top,int right,int bottom,int width,int height){
  if(width<=0||height<=width||left<0||top<0||right>width||bottom>height||
     right-left<2||bottom-top<2||bottom-top>height/3)return null;
  int x=left+(right-left)/2,y=top+(bottom-top)/2;
  return (100f*x/width)+","+(100f*y/height);
 }
 static float[] point(String text){
  if(text==null||text.trim().isEmpty())return null;
  String[] parts=text.trim().split("[,， ]+");
  if(parts.length!=2)throw new IllegalArgumentException();
  float[] result={Float.parseFloat(parts[0]),Float.parseFloat(parts[1])};
  for(float n:result)if(Float.isNaN(n)||Float.isInfinite(n)||n<=0||n>=100)throw new IllegalArgumentException();
  return result;
 }
}
