package android.app;
public class AppOpsManager {
 public static final int MODE_ALLOWED=0;
 public static final String OPSTR_MOCK_LOCATION="mock";
 public volatile boolean allowed=true;
 public int checkOpNoThrow(String op,int uid,String pkg){return allowed?0:1;}
 public int unsafeCheckOpNoThrow(String op,int uid,String pkg){return allowed?0:1;}
}
