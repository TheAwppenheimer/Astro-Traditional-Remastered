package local.astro.compass;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.Log;

public final class CompassToggleActivity extends Activity {
    private static final long DEBOUNCE_MS = 450;
    private static long lastTap = -DEBOUNCE_MS;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        long now = SystemClock.uptimeMillis();
        if (state == null && now - lastTap >= DEBOUNCE_MS
                && !getSystemService(KeyguardManager.class).isKeyguardLocked()) {
            lastTap = now;
            var service = new Intent(this, HeadingSession.class);
            boolean turnOn = !HeadingSession.isEnabled();
            if (turnOn) startForegroundService(service);
            else stopService(service);
            Log.i("AstroHeading", turnOn ? "Dial toggle: on" : "Dial toggle: off");
        } else {
            Log.d("AstroHeading", "Dial tap ignored: locked, restored, or duplicate");
        }
        finish();
    }
}
