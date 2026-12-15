package com.autocheck.app;
import android.content.*;
public class StopProgress extends BroadcastReceiver {
 public void onReceive(Context c,Intent i){
  Monitor m=Flow.runningMonitor;
  if(m!=null&&m.token.equals(i.getAction()))m.cancel();
 }
}