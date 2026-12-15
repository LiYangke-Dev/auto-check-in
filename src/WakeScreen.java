package com.autocheck.app;
import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;

// Private fallback for devices that ignore the initial display wake request.
public final class WakeScreen extends Activity {
    protected void onCreate(Bundle b){
        super.onCreate(b);
        setShowWhenLocked(true);
        setTurnScreenOn(true);
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        new Handler(getMainLooper()).postDelayed(this::finish,1200);
    }
}