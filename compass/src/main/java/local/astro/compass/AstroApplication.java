package local.astro.compass;

import android.Manifest;
import android.app.Application;
import android.app.ActivityManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.location.LocationManager;
import android.os.CancellationSignal;
import android.util.Log;

public final class AstroApplication extends Application {
    private static final long STARTUP_RETRY_MS = 6 * 60 * 60 * 1000L;
    private static final String SAW_LOCATION_OFF = "saw_location_off";
    private static final String LAST_AUTO_ATTEMPT = "last_auto_attempt";
    private static final String FOREGROUND_RETRY = "foreground_solar_retry";
    private boolean observedEnabled;
    private boolean registered;
    private CancellationSignal pending;

    private final BroadcastReceiver locationMode = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            var manager = getSystemService(LocationManager.class);
            boolean enabled = manager.isLocationEnabled();
            if (enabled == observedEnabled) return;
            observedEnabled = enabled;
            prefs().edit().putBoolean(SAW_LOCATION_OFF, !enabled).apply();
            if (enabled) refreshOnce(manager, "Location enabled");
            else cancelRequest();
        }
    };

    @Override public void onCreate() {
        super.onCreate();
        configureLocationRefresh(true);
    }

    boolean refreshWhenEnabled() {
        return prefs().getBoolean("refresh_when_enabled", false);
    }

    void setRefreshWhenEnabled(boolean enabled) {
        var edit = prefs().edit().putBoolean("refresh_when_enabled", enabled);
        if (!enabled) edit.remove(FOREGROUND_RETRY);
        edit.apply();
        configureLocationRefresh(false);
    }

    private SharedPreferences prefs() {
        return SolarLocation.preferences(this);
    }

    private void configureLocationRefresh(boolean startup) {
        if (refreshWhenEnabled() && !registered) {
            var manager = getSystemService(LocationManager.class);
            observedEnabled = manager.isLocationEnabled();
            registerReceiver(locationMode, new IntentFilter(LocationManager.MODE_CHANGED_ACTION), RECEIVER_NOT_EXPORTED);
            registered = true;
            if (!observedEnabled) {
                prefs().edit().putBoolean(SAW_LOCATION_OFF, true).apply();
            } else if (startup) {
                long ago = System.currentTimeMillis() - prefs().getLong(LAST_AUTO_ATTEMPT, 0);
                // Android has no toggle history for a process that was stopped.
                if (prefs().getBoolean(SAW_LOCATION_OFF, false) || ago >= STARTUP_RETRY_MS || ago < 0) {
                    refreshOnce(manager, "Astro startup");
                }
            }
        } else if (!refreshWhenEnabled() && registered) {
            unregisterReceiver(locationMode);
            registered = false;
            cancelRequest();
        }
    }

    void onCompanionVisible() {
        if (!refreshWhenEnabled() || pending != null || !prefs().getBoolean(FOREGROUND_RETRY, false)) return;
        var manager = getSystemService(LocationManager.class);
        if (manager.isLocationEnabled()) refreshOnce(manager, "Foreground catch-up");
    }

    private void refreshOnce(LocationManager manager, String reason) {
        if (!SolarLocation.hasPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                || !SolarLocation.hasPermission(this, Manifest.permission.ACCESS_BACKGROUND_LOCATION)) return;
        cancelRequest();
        var process = new ActivityManager.RunningAppProcessInfo();
        ActivityManager.getMyMemoryState(process);
        boolean startedInBackground = process.importance > ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
                && !reason.equals("Foreground catch-up");
        var signal = new CancellationSignal();
        pending = signal;
        prefs().edit().putBoolean(SAW_LOCATION_OFF, false)
                .putLong(LAST_AUTO_ATTEMPT, System.currentTimeMillis()).remove(FOREGROUND_RETRY).apply();
        Log.i("AstroSolar", reason + ", starting one solar location lookup");
        SolarFixRequest.start(this, manager, signal, startedInBackground, result -> {
            if (pending != signal) return;
            pending = null;
            if (startedInBackground && (result == null || result.reused()) && manager.isLocationEnabled()) {
                prefs().edit().putBoolean(FOREGROUND_RETRY, true).apply();
            }
            if (result == null) {
                Log.i("AstroSolar", "One-shot location unavailable");
                return;
            }
            SolarLocation.save(this, result, SolarLocation.Source.AUTOMATIC);
            SolarLocation.refresh(this);
            Log.i("AstroSolar", result.reused()
                    ? "One-shot refresh reused a recent location" : "One-shot solar location saved");
        });
    }

    private void cancelRequest() {
        if (pending == null) return;
        pending.cancel();
        pending = null;
    }
}
