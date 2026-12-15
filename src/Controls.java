package com.autocheck.app;
import android.view.accessibility.*;
import android.graphics.Rect;
import java.util.*;
import java.util.regex.Pattern;

final class Controls {
 static boolean belongs(AccessibilityNodeInfo n,String pkg){return n!=null&&pkg!=null&&pkg.equals(String.valueOf(n.getPackageName()));}
 static boolean usable(AccessibilityNodeInfo n,String pkg){
  if(!belongs(n,pkg)||!n.isVisibleToUser())return false;
  Rect r=new Rect();n.getBoundsInScreen(r);return !r.isEmpty();
 }
 // Only the target's active/focused window can contribute nodes.
 static List<AccessibilityNodeInfo> roots(Flow f){
  return roots(f,f.getRootInActiveWindow());
 }
 static List<AccessibilityNodeInfo> roots(Flow f,AccessibilityNodeInfo active){
  List<AccessibilityNodeInfo> out=new ArrayList<>();
  if(belongs(active,f.pkg))out.add(active);
  String activePackage=active==null?"":ControlRule.clean(active.getPackageName());
  boolean permitted=activePackage.isEmpty()||activePackage.equals(f.pkg)||activePackage.equals(f.getPackageName());
  if(!permitted)return out;
  for(AccessibilityWindowInfo window:f.getWindows()){
   if(!(window.isActive()||window.isFocused()))continue;
   if(window.getType()!=AccessibilityWindowInfo.TYPE_APPLICATION&&window.getType()!=AccessibilityWindowInfo.TYPE_SYSTEM)continue;
   AccessibilityNodeInfo root=window.getRoot();
   if(belongs(root,f.pkg)&&!out.contains(root))out.add(root);
  }
  return out;
 }
 static boolean foreground(Flow f,AccessibilityNodeInfo active){
  return belongs(active,f.pkg)||!roots(f,active).isEmpty();
 }
 static boolean foreground(Flow f){return !roots(f).isEmpty();}
 static String label(AccessibilityNodeInfo n){
  for(CharSequence s:new CharSequence[]{n.getText(),n.getContentDescription(),n.getHintText()})
   if(!ControlRule.clean(s).isEmpty())return ControlRule.clean(s);
  return "";
 }
 static class Match {AccessibilityNodeInfo node;int score;}
 static void walk(AccessibilityNodeInfo n,String pkg,Pattern text,String[] ids,Match best,int depth){
  if(n==null||depth>40||best.score==1000+ids.length)return;
  if(usable(n,pkg)){
   int score=0;
   String actual=n.getViewIdResourceName();
   for(int i=0;i<ids.length;i++){
    if(ControlRule.id(ids[i],actual)){score=1000+ids.length-i;break;}
   }
   if(score==0&&best.score<300&&text!=null)
    score=ControlRule.score(text,n.getText(),n.getContentDescription(),n.getHintText());
   if(score>best.score){best.node=n;best.score=score;}
  }
  for(int i=0;i<n.getChildCount()&&best.score<1000+ids.length;i++)
   walk(n.getChild(i),pkg,text,ids,best,depth+1);
 }
 static AccessibilityNodeInfo find(Flow f,String regex,String... ids){
  return findIn(f,roots(f),regex,ids);
 }
 static AccessibilityNodeInfo findIn(Flow f,List<AccessibilityNodeInfo> windows,String regex,String... ids){
  Match match=new Match();
  Pattern pattern=regex==null?null:Pattern.compile(regex);
  for(AccessibilityNodeInfo root:windows)walk(root,f.pkg,pattern,ids,match,0);
  return match.node;
 }
 // On the workbench the text overlays a separate clickable image, not its parent.
 static boolean pairedCircle(Flow f,AccessibilityNodeInfo circle,AccessibilityNodeInfo label){
  if(circle==null||label==null||!circle.refresh()||!label.refresh()
     ||!usable(circle,f.pkg)||!usable(label,f.pkg))return false;
  Rect outer=new Rect(),inner=new Rect();
  circle.getBoundsInScreen(outer);label.getBoundsInScreen(inner);
  AccessibilityNodeInfo parent=circle.getParent();
  return ControlRule.paired(circle.getViewIdResourceName(),label.getViewIdResourceName(),
   label.getText(),label.getContentDescription(),circle.getWindowId()==label.getWindowId(),
   parent!=null&&parent.equals(label.getParent()),outer.contains(inner),
   circle.isEnabled()&&label.isEnabled(),circle.isClickable());
 }
 static AccessibilityNodeInfo clickable(Flow f,AccessibilityNodeInfo source){
  AccessibilityNodeInfo n=source;
  for(int i=0;i<6&&n!=null;i++,n=n.getParent()){
   if(!n.refresh()||!usable(n,f.pkg)||!n.isEnabled())return null;
   if(n.isClickable())return n;
  }
  return null;
 }
}
