package com.example.focustime;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Toast;

/** Sends the user to the home screen when a blocked app is open during a locked period. */
public class BlockService extends AccessibilityService {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private String current = "";

    // Also catches an app that was already open when the study period started.
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            check();
            handler.postDelayed(this, 10000);
        }
    };

    @Override protected void onServiceConnected() {
        handler.removeCallbacks(tick);
        handler.post(tick);
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) {
        if (e.getPackageName() == null) return;
        String pkg = e.getPackageName().toString();
        // Ignore keyboards and system popups, which do not replace the open app.
        if (!isApp(pkg)) return;
        current = pkg;
        check();
    }

    private boolean isApp(String pkg) {
        if (getPackageManager().getLaunchIntentForPackage(pkg) != null) return true;
        Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        android.content.pm.ResolveInfo r = getPackageManager().resolveActivity(home, 0);
        return r != null && r.activityInfo.packageName.equals(pkg);
    }

    private void check() {
        if (Store.blocked(this).contains(current) && Store.lockedNow(this)) {
            current = "";
            performGlobalAction(GLOBAL_ACTION_HOME);
            Toast.makeText(this, "Focus time 💪 This app is blocked", Toast.LENGTH_SHORT).show();
        }
    }

    @Override public void onInterrupt() { }

    @Override public void onDestroy() {
        handler.removeCallbacks(tick);
        super.onDestroy();
    }
}
