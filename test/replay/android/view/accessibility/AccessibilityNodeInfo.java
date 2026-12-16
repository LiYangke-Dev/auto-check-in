package android.view.accessibility;
import java.util.*;
import android.graphics.Rect;
public class AccessibilityNodeInfo {
 private final String text,id;
 private final Runnable click;
 private final List<AccessibilityNodeInfo> children=new ArrayList<>();
 private AccessibilityNodeInfo parent;
 public AccessibilityNodeInfo(String text,String id,Runnable click){
  this.text=text;this.id=id;this.click=click;
 }
 public void add(String label,String id,Runnable click){
  AccessibilityNodeInfo child=new AccessibilityNodeInfo(label,id,click);
  child.parent=this;children.add(child);
 }
 public int getChildCount(){return children.size();}
 public AccessibilityNodeInfo getChild(int i){return children.get(i);}
 public AccessibilityNodeInfo getParent(){return parent;}
 public CharSequence getText(){return text;}
 public CharSequence getContentDescription(){return null;}
 public CharSequence getHintText(){return null;}
 public CharSequence getPackageName(){return "com.delicloud.app.smartoffice";}
 public CharSequence getClassName(){return isClickable()?"android.widget.Button":"android.widget.TextView";}
 public String getViewIdResourceName(){return id==null?null:getPackageName()+":id/"+id;}
 public int getWindowId(){return 1;}
 public boolean isVisibleToUser(){return true;}
 public boolean isEnabled(){return true;}
 public boolean refresh(){return true;}
 public void getBoundsInScreen(Rect r){r.right=100;r.bottom=100;}
 public boolean isClickable(){return click!=null;}
 public boolean performAction(int action){
  if(action!=16||click==null)throw new AssertionError("Unexpected action");
  click.run();return true;
 }
}
