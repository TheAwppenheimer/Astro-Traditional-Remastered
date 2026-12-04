package local.astro.compass;

import android.app.Activity;
import android.app.ActivityOptions;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.Log;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.PathInterpolator;

public final class TapPulseActivity extends Activity {
    private static final long PULSE_MS = 450L;
    private static final String CALENDAR = "com.samsung.android.calendar";
    private final PathInterpolator easing = new PathInterpolator(0.33f, 0f, 0.2f, 1f);
    private Pulse pulse;
    private final Runnable launch = this::openTarget;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        pulse = new Pulse();
        setContentView(pulse);
    }

    @Override protected void onStop() {
        super.onStop();
        if (pulse != null) pulse.removeCallbacks(launch);
        finish();
    }

    private void openTarget() {
        String target = CALENDAR;
        Intent intent = getPackageManager().getLaunchIntentForPackage(target);
        if (intent != null) {
            Log.i("AstroTapPulse", "Opening " + target + " after "
                    + (SystemClock.uptimeMillis() - pulse.started) + " ms; frames=" + pulse.frames);
            intent.setFlags(0);
            ActivityOptions transition = ActivityOptions.makeCustomAnimation(
                    this, R.anim.pulse_target_enter, R.anim.pulse_source_exit);
            startActivity(intent, transition.toBundle());
            return;
        }
        finish();
    }

    private final class Pulse extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private long started = -1;
        private int frames;

        Pulse() { super(TapPulseActivity.this); }

        @Override protected void onDraw(Canvas canvas) {
            long now = SystemClock.uptimeMillis();
            if (started < 0) {
                started = now;
                post(launch);
                Log.i("AstroTapPulse", "First pulse frame for Calendar");
            }

            float elapsed = now - started;
            float growth = easing.getInterpolation(Math.min(1f, elapsed / 200f));
            float fade = easing.getInterpolation(Math.max(0f, Math.min(1f, (elapsed - 250f) / 200f)));
            float radius = getWidth() * (50f / 360f) * (0.4f + 0.7f * growth);
            paint.setARGB(Math.round(255f * 0.07f * (1f - fade)), 255, 255, 255);
            canvas.drawCircle(getWidth() * (100f / 360f),
                    getHeight() / 2f, radius, paint);
            frames++;
            if (elapsed < PULSE_MS) postInvalidateOnAnimation();
        }
    }
}
