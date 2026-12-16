package android.accessibilityservice;
import android.view.accessibility.*;
import java.util.*;
public class AccessibilityService extends android.content.Context {
 public AccessibilityNodeInfo getRootInActiveWindow(){throw new AssertionError();}
 public boolean performGlobalAction(int action){throw new AssertionError();}
 public List<AccessibilityWindowInfo> getWindows(){return Collections.emptyList();}
}
