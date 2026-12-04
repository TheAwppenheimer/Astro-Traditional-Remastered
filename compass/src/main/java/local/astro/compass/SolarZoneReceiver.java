package local.astro.compass;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public final class SolarZoneReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_TIMEZONE_CHANGED.equals(intent.getAction())
                || Intent.ACTION_TIME_CHANGED.equals(intent.getAction())) SolarLocation.refresh(context);
    }
}
