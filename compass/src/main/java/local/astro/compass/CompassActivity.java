package local.astro.compass;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

public final class CompassActivity extends CompanionActivity {
    private TextView compassState;
    private Button toggle;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        createPage("Astro Compass");
        compassState = status();
        toggle = action("", true, this::toggleCompass);
        action("Solar location", false,
                () -> startActivity(new Intent(this, SolarLocationActivity.class)));
        Intent samsung = getPackageManager().getLaunchIntentForPackage("com.samsung.android.watch.compass");
        if (samsung != null) action("Samsung Compass", false, () -> startActivity(samsung));
        if (state == null) animatePage();
    }

    @Override protected void onResume() {
        super.onResume();
        showState(HeadingSession.isEnabled());
    }

    private void toggleCompass() {
        var service = new Intent(this, HeadingSession.class);
        boolean enabled = !HeadingSession.isEnabled();
        if (enabled) startForegroundService(service);
        else stopService(service);
        showState(enabled);
    }

    private void showState(boolean enabled) {
        compassState.setText(enabled ? "Dial compass is on" : "Dial compass is off");
        toggle.setText(enabled ? "Turn compass off" : "Turn compass on");
    }
}
