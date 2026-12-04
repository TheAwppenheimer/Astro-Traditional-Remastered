package local.astro.compass;

import android.app.Activity;
import android.animation.ValueAnimator;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

abstract class CompanionActivity extends Activity {
    private ScrollView scroll;
    private LinearLayout panel;
    private boolean edgeGesture;
    private boolean edgeScrolling;
    private double edgeAngle;
    private double edgeTravel;

    @Override protected void onPostResume() {
        super.onPostResume();
        ((AstroApplication) getApplication()).onCompanionVisible();
    }

    final void createPage(String title) {
        scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.BLACK);
        scroll.setFocusableInTouchMode(true);
        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(29), dp(33), dp(29), dp(48));
        scroll.addView(panel);
        var heading = text(title, 23, Color.WHITE);
        heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        heading.setAccessibilityHeading(true);
        add(heading, 13);
        setContentView(scroll);
        scroll.requestFocus();
    }

    final TextView status() {
        var label = text("", 13, 0xffc2c6d2);
        label.setAccessibilityLiveRegion(TextView.ACCESSIBILITY_LIVE_REGION_POLITE);
        add(label, 13);
        return label;
    }

    final Button action(String label, boolean primary, Runnable activate) {
        var button = new Button(this);
        button.setAllCaps(false);
        button.setText(label);
        button.setTextSize(15);
        button.setTextColor(primary ? 0xff102042 : Color.WHITE);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setMinHeight(dp(48));
        button.setPadding(dp(10), dp(8), dp(10), dp(8));
        button.setStateListAnimator(null);
        var shape = new GradientDrawable();
        shape.setColor(primary ? 0xffa9c7ff : 0xff202229);
        shape.setCornerRadius(dp(23));
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x4099aacc), shape, null));
        button.setOnClickListener(view -> activate.run());
        add(button, 8);
        return button;
    }

    final void animatePage() {
        if (!ValueAnimator.areAnimatorsEnabled()) return;
        panel.setAlpha(0f);
        panel.setTranslationY(dp(12));
        panel.animate().alpha(1f).translationY(0f).setDuration(220)
                .setInterpolator(new DecelerateInterpolator()).start();
    }

    @Override public boolean dispatchGenericMotionEvent(MotionEvent event) {
        if (scroll != null && event.getActionMasked() == MotionEvent.ACTION_SCROLL
                && event.isFromSource(InputDevice.SOURCE_ROTARY_ENCODER)) {
            float factor = ViewConfiguration.get(this).getScaledVerticalScrollFactor();
            int distance = Math.round(-event.getAxisValue(MotionEvent.AXIS_SCROLL) * Math.max(dp(38), factor));
            scroll.smoothScrollBy(0, distance);
            return true;
        }
        return super.dispatchGenericMotionEvent(event);
    }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        if (scroll == null || !getResources().getConfiguration().isScreenRound()) {
            return super.dispatchTouchEvent(event);
        }
        float x = event.getX() - scroll.getWidth() / 2f;
        float y = event.getY() - scroll.getHeight() / 2f;
        double radius = Math.min(scroll.getWidth(), scroll.getHeight()) / 2.0;
        double angle = Math.atan2(y, x);
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                // Start on the right rim, away from the system back gesture.
                edgeGesture = x > 0 && radius > 0 && Math.hypot(x, y) > radius - dp(18);
                edgeScrolling = false;
                edgeAngle = angle;
                edgeTravel = 0;
                break;
            case MotionEvent.ACTION_MOVE:
                if (!edgeGesture) break;
                double delta = Math.IEEEremainder(angle - edgeAngle, 2 * Math.PI);
                edgeAngle = angle;
                edgeTravel += delta;
                if (!edgeScrolling && Math.hypot(x, y) < radius - dp(30)) {
                    edgeGesture = false;
                    break;
                }
                if (!edgeScrolling && Math.abs(edgeTravel) * radius
                        > ViewConfiguration.get(this).getScaledTouchSlop()) {
                    MotionEvent cancel = MotionEvent.obtain(event);
                    cancel.setAction(MotionEvent.ACTION_CANCEL);
                    super.dispatchTouchEvent(cancel);
                    cancel.recycle();
                    edgeScrolling = true;
                    delta = edgeTravel;
                }
                if (edgeScrolling) {
                    scroll.scrollBy(0, (int) Math.round(delta * radius * 1.35));
                    return true;
                }
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                edgeGesture = false;
                if (edgeScrolling) {
                    edgeScrolling = false;
                    return true;
                }
                break;
        }
        return super.dispatchTouchEvent(event);
    }

    private TextView text(String label, int size, int color) {
        var view = new TextView(this);
        view.setText(label);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.CENTER);
        return view;
    }

    private void add(TextView view, int bottom) {
        var layout = new LinearLayout.LayoutParams(-1, -2);
        layout.bottomMargin = dp(bottom);
        panel.addView(view, layout);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
